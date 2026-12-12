import AVFoundation
import AudioToolbox
import Foundation
import os

/// Lightweight, lock-only live audio jitter-buffer telemetry snapshot for Developer Mode HUD and charts.
public struct AudioStreamMetrics: Sendable, Equatable {
    public let isConfigured: Bool
    public let isMuted: Bool
    public let isPrebuffering: Bool
    public let bufferedPackets: Int
    public let pendingScheduledBuffers: Int
    public let prebufferTargetPackets: Int
    public let decodedPackets: UInt64
    public let droppedPackets: UInt64
    public let underrunCount: UInt64

    public init(
        isConfigured: Bool = false,
        isMuted: Bool = false,
        isPrebuffering: Bool = true,
        bufferedPackets: Int = 0,
        pendingScheduledBuffers: Int = 0,
        prebufferTargetPackets: Int = AudioStreamPlayer.prebufferPackets,
        decodedPackets: UInt64 = 0,
        droppedPackets: UInt64 = 0,
        underrunCount: UInt64 = 0
    ) {
        self.isConfigured = isConfigured
        self.isMuted = isMuted
        self.isPrebuffering = isPrebuffering
        self.bufferedPackets = bufferedPackets
        self.pendingScheduledBuffers = pendingScheduledBuffers
        self.prebufferTargetPackets = prebufferTargetPackets
        self.decodedPackets = decodedPackets
        self.droppedPackets = droppedPackets
        self.underrunCount = underrunCount
    }
}

/// Real-time low-latency audio decoder and playback engine backed by `AVAudioEngine` + `AVAudioConverter`.
/// Decodes Android OpalCast AAC-LC (48kHz stereo) or PCM-16 audio streams with jitter pre-buffering,
/// mute support, and bounded overflow protection.
public final class AudioStreamPlayer: @unchecked Sendable {
    public static let maxScheduledBuffers = 24
    public static let prebufferPackets = 4
    static let prebufferFlushDelayMs = 90
    private static let aacFramesPerPacket: AVAudioFrameCount = 1024
    private static let minimumSampleRate: UInt32 = 8000

    /// Queue-confined jitter pre-buffer state machine (also unit-tested directly without audio hardware).
    struct JitterPrebuffer<Item> {
        enum EnqueueResult {
            case buffered(shouldArmFlushTimer: Bool)
            case scheduleNow([Item], shouldCancelFlushTimer: Bool)
        }

        let targetPackets: Int
        private(set) var isPriming: Bool = true
        private(set) var buffered: [Item] = []

        init(targetPackets: Int = AudioStreamPlayer.prebufferPackets) {
            self.targetPackets = max(1, targetPackets)
            self.buffered.reserveCapacity(self.targetPackets)
        }

        var bufferedCount: Int { buffered.count }

        mutating func resetToPriming() {
            buffered.removeAll(keepingCapacity: true)
            isPriming = true
        }

        /// Transitions from steady-state playback back into priming after an underrun/drain.
        /// Returns `true` when transitioning out of active playback so the caller can pause `playerNode`.
        @discardableResult
        mutating func enterPrimingOnDrain() -> Bool {
            guard !isPriming else { return false }
            buffered.removeAll(keepingCapacity: true)
            isPriming = true
            return true
        }

        mutating func push(_ item: Item) -> EnqueueResult {
            if !isPriming {
                return .scheduleNow([item], shouldCancelFlushTimer: false)
            }
            let wasEmpty = buffered.isEmpty
            buffered.append(item)
            if buffered.count >= targetPackets {
                let flushed = buffered
                buffered.removeAll(keepingCapacity: true)
                isPriming = false
                return .scheduleNow(flushed, shouldCancelFlushTimer: true)
            }
            return .buffered(shouldArmFlushTimer: wasEmpty)
        }

        mutating func flushOnTimeout() -> [Item] {
            guard isPriming, !buffered.isEmpty else { return [] }
            let flushed = buffered
            buffered.removeAll(keepingCapacity: true)
            isPriming = false
            return flushed
        }
    }

    private struct AtomicMetrics: Sendable {
        var isConfigured: Bool = false
        var isMuted: Bool = false
        var isPriming: Bool = true
        var primedBufferCount: Int = 0
        var pendingBufferCount: Int = 0
        var droppedPackets: UInt64 = 0
        var decodedPackets: UInt64 = 0
        var underrunCount: UInt64 = 0
        var playbackGeneration: UInt64 = 0
    }

    private let audioQueue = DispatchQueue(label: "io.github.lengsukq.opaldesk.mac.audio-decode", qos: .userInteractive)
    private let engine = AVAudioEngine()
    private let playerNode = AVAudioPlayerNode()
    private let metrics = OSAllocatedUnfairLock(initialState: AtomicMetrics())

    // Queue-confined properties (accessed exclusively on `audioQueue`).
    private var isConfigured: Bool = false
    private var currentConfig: AudioConfigPayload?
    private var inputFormat: AVAudioFormat?
    private var outputFormat: AVAudioFormat?
    private var converter: AVAudioConverter?
    private var configChangeObserver: NSObjectProtocol?
    private var prebuffer = JitterPrebuffer<AVAudioPCMBuffer>()
    private var prebufferFlushWorkItem: DispatchWorkItem?
    private var primingEpoch: UInt64 = 0

    public init() {
        engine.attach(playerNode)
        configChangeObserver = NotificationCenter.default.addObserver(
            forName: .AVAudioEngineConfigurationChange,
            object: engine,
            queue: nil
        ) { [weak self] _ in
            guard let self else { return }
            self.audioQueue.async { [weak self] in
                self?.handleConfigurationChangeOnQueue()
            }
        }
    }

    deinit {
        if let observer = configChangeObserver {
            NotificationCenter.default.removeObserver(observer)
        }
        // Never dispatch synchronously onto `audioQueue` in `deinit`: if the last strong
        // reference drops inside an `audioQueue` block, `audioQueue.sync` would deadlock.
        // At `deinit`, no other reference can touch `engine`, `playerNode`, or the flush timer.
        prebufferFlushWorkItem?.cancel()
        prebufferFlushWorkItem = nil
        playerNode.stop()
        if engine.isRunning {
            engine.stop()
        }
    }

    public var isMuted: Bool {
        metrics.withLock { $0.isMuted }
    }

    /// Returns a lock-only live audio jitter/buffer metrics snapshot safe to call from any thread without blocking `audioQueue`.
    public func telemetrySnapshot() -> AudioStreamMetrics {
        let m = metrics.withLock { $0 }
        return AudioStreamMetrics(
            isConfigured: m.isConfigured,
            isMuted: m.isMuted,
            isPrebuffering: m.isPriming,
            bufferedPackets: m.pendingBufferCount + m.primedBufferCount,
            pendingScheduledBuffers: m.pendingBufferCount,
            prebufferTargetPackets: Self.prebufferPackets,
            decodedPackets: m.decodedPackets,
            droppedPackets: m.droppedPackets,
            underrunCount: m.underrunCount
        )
    }

    private func syncPrebufferMetricsOnQueue(recordUnderrun: Bool = false) {
        let priming = prebuffer.isPriming
        let primed = prebuffer.bufferedCount
        metrics.withLock { s in
            s.isPriming = priming
            s.primedBufferCount = primed
            if recordUnderrun {
                s.underrunCount += 1
            }
        }
    }

    public func setMuted(_ muted: Bool) {
        metrics.withLock { $0.isMuted = muted }
        audioQueue.async { [weak self] in
            guard let self else { return }
            let currentlyMuted = self.metrics.withLock { $0.isMuted }
            self.playerNode.volume = currentlyMuted ? 0.0 : 1.0
            if currentlyMuted {
                self.cancelPrebufferFlushTimerOnQueue()
                if self.prebuffer.isPriming {
                    self.prebuffer.resetToPriming()
                    self.syncPrebufferMetricsOnQueue()
                }
            }
        }
    }

    public func configure(_ config: AudioConfigPayload) {
        audioQueue.async { [weak self] in
            self?.configureOnQueue(config)
        }
    }

    public func enqueuePacket(_ payload: Data) {
        guard !payload.isEmpty else { return }
        audioQueue.async { [weak self] in
            self?.decodeAndScheduleOnQueue(payload)
        }
    }

    public func stop() {
        audioQueue.async { [weak self] in
            self?.stopOnQueue()
        }
    }

    struct DebugSnapshot: Sendable {
        let isConfigured: Bool
        let isPriming: Bool
        let isPlayerPlaying: Bool
        let primedCount: Int
        let pendingCount: Int
        let decodedPackets: UInt64
        let droppedPackets: UInt64
        let hasFlushTimer: Bool
    }

    func debugSnapshot() -> DebugSnapshot {
        audioQueue.sync {
            let m = metrics.withLock { $0 }
            return DebugSnapshot(
                isConfigured: isConfigured,
                isPriming: prebuffer.isPriming,
                isPlayerPlaying: playerNode.isPlaying,
                primedCount: prebuffer.bufferedCount,
                pendingCount: m.pendingBufferCount,
                decodedPackets: m.decodedPackets,
                droppedPackets: m.droppedPackets,
                hasFlushTimer: prebufferFlushWorkItem != nil
            )
        }
    }

    func simulateRouteChangeForTesting() {
        audioQueue.async { [weak self] in
            self?.handleConfigurationChangeOnQueue()
        }
    }

    func simulateExternalEngineStopForTesting() {
        audioQueue.sync {
            engine.stop()
        }
    }

    /// Standalone synchronous converter builder (also used by unit tests to verify AAC-LC / PCM-16 decoding without opening audio hardware).
    public static func makeConverter(
        for config: AudioConfigPayload
    ) -> (inputFormat: AVAudioFormat, outputFormat: AVAudioFormat, converter: AVAudioConverter)? {
        guard config.codec == .aacLC || config.codec == .pcm16 else {
            OpalDeskLog.audio.warning("Unsupported OpalCast audio codec rawValue=\(config.codec.rawValue)")
            return nil
        }

        let ascInfo = config.codec == .aacLC ? AudioSpecificConfigInfo.parse(config.codecSpecificData) : nil
        let sampleRate = Double(ascInfo?.sampleRate ?? max(config.sampleRate, minimumSampleRate))
        let channels = AVAudioChannelCount(ascInfo?.channels ?? max(config.channels, 1))

        guard sampleRate >= 7350, sampleRate <= 192000, channels <= 8 else {
            OpalDeskLog.warn("audio", "Rejected unsupported audio format: rate=\(sampleRate), channels=\(channels)")
            return nil
        }

        guard let outputFormat = AVAudioFormat(
            commonFormat: .pcmFormatFloat32,
            sampleRate: sampleRate,
            channels: channels,
            interleaved: false
        ) else {
            OpalDeskLog.audio.error("Failed to create PCM Float32 output format (sr=\(sampleRate), ch=\(channels))")
            return nil
        }

        let esdsCookie: Data = (config.codec == .aacLC && !config.codecSpecificData.isEmpty)
            ? AudioSpecificConfigInfo.wrapInESDS(config.codecSpecificData)
            : Data()

        let inputFormat: AVAudioFormat?
        switch config.codec {
        case .aacLC:
            var asbd = AudioStreamBasicDescription(
                mSampleRate: sampleRate,
                mFormatID: kAudioFormatMPEG4AAC,
                mFormatFlags: UInt32(MPEG4ObjectID.AAC_LC.rawValue),
                mBytesPerPacket: 0,
                mFramesPerPacket: aacFramesPerPacket,
                mBytesPerFrame: 0,
                mChannelsPerFrame: channels,
                mBitsPerChannel: 0,
                mReserved: 0
            )
            let fmt = AVAudioFormat(streamDescription: &asbd)
            if !esdsCookie.isEmpty {
                fmt?.magicCookie = esdsCookie
            }
            inputFormat = fmt

        case .pcm16:
            inputFormat = AVAudioFormat(
                commonFormat: .pcmFormatInt16,
                sampleRate: sampleRate,
                channels: channels,
                interleaved: true
            )

        case .opus:
            return nil
        }

        guard let inFmt = inputFormat,
              let converter = AVAudioConverter(from: inFmt, to: outputFormat)
        else {
            OpalDeskLog.audio.error("Failed to create AVAudioConverter for codec rawValue=\(config.codec.rawValue)")
            return nil
        }

        if !esdsCookie.isEmpty {
            converter.magicCookie = esdsCookie
        }

        return (inFmt, outputFormat, converter)
    }

    public static func decodePacket(
        _ payload: Data,
        codec: OpalCastAudioCodec,
        inputFormat: AVAudioFormat,
        outputFormat: AVAudioFormat,
        converter: AVAudioConverter
    ) -> AVAudioPCMBuffer? {
        switch codec {
        case .pcm16:
            let bytesPerFrame = Int(inputFormat.streamDescription.pointee.mBytesPerFrame)
            guard bytesPerFrame > 0 else { return nil }
            let frameCount = AVAudioFrameCount(payload.count / bytesPerFrame)
            guard frameCount > 0,
                  let inputBuffer = AVAudioPCMBuffer(pcmFormat: inputFormat, frameCapacity: frameCount)
            else {
                return nil
            }
            inputBuffer.frameLength = frameCount
            if let dst = inputBuffer.int16ChannelData?[0] {
                payload.withUnsafeBytes { raw in
                    if let base = raw.baseAddress {
                        memcpy(dst, base, Int(frameCount) * bytesPerFrame)
                    }
                }
            }
            return convertSingleBuffer(inputBuffer, using: converter, outputFormat: outputFormat, frameCapacity: frameCount)

        case .aacLC:
            let compressed = AVAudioCompressedBuffer(
                format: inputFormat,
                packetCapacity: 1,
                maximumPacketSize: payload.count
            )
            compressed.byteLength = UInt32(payload.count)
            compressed.packetCount = 1
            payload.withUnsafeBytes { raw in
                if let base = raw.baseAddress {
                    memcpy(compressed.data, base, payload.count)
                }
            }
            compressed.packetDescriptions?.pointee = AudioStreamPacketDescription(
                mStartOffset: 0,
                mVariableFramesInPacket: 0,
                mDataByteSize: UInt32(payload.count)
            )
            return convertSingleBuffer(
                compressed,
                using: converter,
                outputFormat: outputFormat,
                frameCapacity: aacFramesPerPacket
            )

        case .opus:
            OpalDeskLog.audio.warning("Ignoring audio packet for unsupported codec: opus")
            return nil
        }
    }

    // MARK: - Private Decode & Playback Pipeline

    private static func convertSingleBuffer(
        _ inputBuffer: AVAudioBuffer,
        using converter: AVAudioConverter,
        outputFormat: AVAudioFormat,
        frameCapacity: AVAudioFrameCount
    ) -> AVAudioPCMBuffer? {
        guard let outputBuffer = AVAudioPCMBuffer(pcmFormat: outputFormat, frameCapacity: frameCapacity) else {
            return nil
        }
        var error: NSError?
        var supplied = false
        let status = converter.convert(to: outputBuffer, error: &error) { _, outStatus in
            if supplied {
                outStatus.pointee = .noDataNow
                return nil
            }
            supplied = true
            outStatus.pointee = .haveData
            return inputBuffer
        }
        if status == .error || error != nil {
            OpalDeskLog.audio.warning("AVAudioConverter failed: \(error?.localizedDescription ?? "status=\(status.rawValue)", privacy: .public)")
            return nil
        }
        guard outputBuffer.frameLength > 0 else {
            return nil
        }
        return outputBuffer
    }

    private func cancelPrebufferFlushTimerOnQueue() {
        primingEpoch &+= 1
        prebufferFlushWorkItem?.cancel()
        prebufferFlushWorkItem = nil
    }

    private func resetPrebufferOnQueue() {
        cancelPrebufferFlushTimerOnQueue()
        prebuffer.resetToPriming()
        syncPrebufferMetricsOnQueue()
    }

    private func armPrebufferFlushTimerOnQueue() {
        guard prebufferFlushWorkItem == nil else { return }
        primingEpoch &+= 1
        let epoch = primingEpoch
        let item = DispatchWorkItem { [weak self] in
            self?.handlePrebufferFlushTimeoutOnQueue(epoch: epoch)
        }
        prebufferFlushWorkItem = item
        audioQueue.asyncAfter(deadline: .now() + .milliseconds(Self.prebufferFlushDelayMs), execute: item)
    }

    private func handlePrebufferFlushTimeoutOnQueue(epoch: UInt64) {
        guard epoch == primingEpoch else { return }
        prebufferFlushWorkItem = nil
        guard isConfigured else { return }
        if metrics.withLock({ $0.isMuted }) {
            prebuffer.resetToPriming()
            syncPrebufferMetricsOnQueue()
            return
        }
        let buffers = prebuffer.flushOnTimeout()
        syncPrebufferMetricsOnQueue()
        guard !buffers.isEmpty else { return }
        if !scheduleBuffersOnQueue(buffers) {
            resetPrebufferOnQueue()
        }
    }

    private func handlePlaybackDrainedOnQueue(generation: UInt64) {
        guard isConfigured else { return }
        let trulyDrained = metrics.withLock { s in
            s.playbackGeneration == generation && s.pendingBufferCount == 0
        }
        guard trulyDrained else { return }
        if prebuffer.enterPrimingOnDrain() {
            syncPrebufferMetricsOnQueue(recordUnderrun: true)
            cancelPrebufferFlushTimerOnQueue()
            if playerNode.isPlaying {
                playerNode.pause()
            }
        }
    }

    private func stopOnQueue() {
        invalidateScheduledBuffers()
        resetPrebufferOnQueue()
        playerNode.stop()
        if engine.isRunning {
            engine.stop()
        }
        isConfigured = false
        metrics.withLock { $0.isConfigured = false }
        currentConfig = nil
        converter = nil
        inputFormat = nil
        outputFormat = nil
    }

    private func invalidateScheduledBuffers() {
        metrics.withLock {
            $0.playbackGeneration &+= 1
            $0.pendingBufferCount = 0
        }
    }

    private func hasUsableOutput() -> Bool {
        let format = engine.outputNode.outputFormat(forBus: 0)
        return format.sampleRate.isFinite && format.sampleRate > 0 && format.channelCount > 0
    }

    private func configureOnQueue(_ config: AudioConfigPayload) {
        // Hosts can retransmit the identical AUDIO_CONFIG during a video resize.
        // Do not tear down a healthy audio graph or invalidate pending buffers for it.
        if isConfigured && engine.isRunning && currentConfig == config {
            return
        }
        OpalDeskLog.info("audio", "Configuring playback: codec=\(config.codec.rawValue), rate=\(config.sampleRate), channels=\(config.channels)")
        stopOnQueue()

        guard let pipeline = Self.makeConverter(for: config) else {
            isConfigured = false
            return
        }

        currentConfig = config
        guard hasUsableOutput() else {
            OpalDeskLog.warn("audio", "Playback output unavailable; skipping audio initialization")
            return
        }
        engine.disconnectNodeOutput(playerNode)
        engine.connect(playerNode, to: engine.mainMixerNode, format: pipeline.outputFormat)

        let muted = metrics.withLock { $0.isMuted }
        playerNode.volume = muted ? 0.0 : 1.0

        do {
            engine.prepare()
            try engine.start()
            guard engine.isRunning else {
                OpalDeskLog.warn("audio", "Audio engine stopped during startup")
                return
            }
            // Remain in priming state until `prebufferPackets` arrive (or short-blip timer flushes).
        } catch {
            OpalDeskLog.error("audio", "Failed to start AVAudioEngine during configure: \(error.localizedDescription)")
            isConfigured = false
            return
        }

        currentConfig = config
        inputFormat = pipeline.inputFormat
        outputFormat = pipeline.outputFormat
        converter = pipeline.converter
        resetPrebufferOnQueue()
        isConfigured = true
        metrics.withLock { $0.isConfigured = true }
        OpalDeskLog.info("audio", "Playback initialized (jitter pre-buffer: \(Self.prebufferPackets) packets)")
    }

    private func handleConfigurationChangeOnQueue() {
        if !isConfigured, let config = currentConfig, hasUsableOutput() {
            configureOnQueue(config)
            return
        }
        guard isConfigured, let outFmt = outputFormat else { return }
        OpalDeskLog.info("audio", "Playback audio route changed; reconnecting output graph")

        invalidateScheduledBuffers()
        resetPrebufferOnQueue()
        playerNode.stop()
        if engine.isRunning {
            engine.stop()
        }
        guard hasUsableOutput() else {
            OpalDeskLog.warn("audio", "Playback output unavailable after route change")
            isConfigured = false
            metrics.withLock { $0.isConfigured = false }
            return
        }

        engine.disconnectNodeOutput(playerNode)
        engine.connect(playerNode, to: engine.mainMixerNode, format: outFmt)
        let muted = metrics.withLock { $0.isMuted }
        playerNode.volume = muted ? 0.0 : 1.0

        do {
            engine.prepare()
            try engine.start()
            guard engine.isRunning else {
                isConfigured = false
                metrics.withLock { $0.isConfigured = false }
                return
            }
            // Remain in priming state until `prebufferPackets` arrive (or short-blip timer flushes).
        } catch {
            isConfigured = false
            metrics.withLock { $0.isConfigured = false }
            OpalDeskLog.error("audio", "Failed to restart AVAudioEngine after audio route change: \(error.localizedDescription)")
        }
    }

    @discardableResult
    private func scheduleBuffersOnQueue(_ buffers: [AVAudioPCMBuffer]) -> Bool {
        guard !buffers.isEmpty else { return true }

        if !engine.isRunning {
            // CoreAudio leaves `playerNode.isPlaying == true` after an external `engine.stop()`,
            // which would otherwise skip `playerNode.play()` and stall newly scheduled buffers.
            invalidateScheduledBuffers()
            playerNode.stop()
            guard hasUsableOutput() else { return false }
            do {
                engine.prepare()
                try engine.start()
            } catch {
                OpalDeskLog.audio.error("Failed to restart AVAudioEngine for playback: \(error.localizedDescription, privacy: .public)")
                return false
            }
        }
        guard engine.isRunning else {
            invalidateScheduledBuffers()
            playerNode.stop()
            return false
        }

        let bufferCount = buffers.count
        let generation = metrics.withLock { s -> UInt64 in
            s.pendingBufferCount += bufferCount
            s.decodedPackets += UInt64(bufferCount)
            return s.playbackGeneration
        }

        for pcmBuffer in buffers {
            playerNode.scheduleBuffer(pcmBuffer, completionCallbackType: .dataPlayedBack) { [weak self] _ in
                guard let self else { return }
                let drained = self.metrics.withLock { s -> Bool in
                    guard s.playbackGeneration == generation else { return false }
                    s.pendingBufferCount = max(0, s.pendingBufferCount - 1)
                    return s.pendingBufferCount == 0
                }
                if drained {
                    self.audioQueue.async { [weak self] in
                        self?.handlePlaybackDrainedOnQueue(generation: generation)
                    }
                }
            }
        }

        guard engine.isRunning else {
            invalidateScheduledBuffers()
            playerNode.stop()
            return false
        }
        if !playerNode.isPlaying {
            playerNode.play()
        }
        return true
    }

    private func decodeAndScheduleOnQueue(_ payload: Data) {
        guard isConfigured,
              let config = currentConfig,
              let inFmt = inputFormat,
              let outFmt = outputFormat,
              let conv = converter
        else {
            return
        }

        // Short-circuit before AAC/PCM decode when muted so we avoid wasted CPU work.
        if metrics.withLock({ $0.isMuted }) {
            return
        }

        // If CoreAudio stopped the engine externally before the route-change notification ran,
        // invalidate stale in-flight buffers, stop the node, and re-enter priming before checking
        // the overflow cap so leaked pending counts cannot block recovery.
        if !engine.isRunning {
            invalidateScheduledBuffers()
            playerNode.stop()
            if prebuffer.enterPrimingOnDrain() {
                syncPrebufferMetricsOnQueue(recordUnderrun: true)
                cancelPrebufferFlushTimerOnQueue()
            }
        }

        let pending = metrics.withLock { $0.pendingBufferCount }

        // Overflow guard: drop excess packets when queue builds up so audio stays synced with live video.
        if pending + prebuffer.bufferedCount >= Self.maxScheduledBuffers {
            metrics.withLock { $0.droppedPackets += 1 }
            return
        }

        guard let pcmBuffer = Self.decodePacket(
            payload,
            codec: config.codec,
            inputFormat: inFmt,
            outputFormat: outFmt,
            converter: conv
        ) else {
            return
        }

        // If hardware playback drained to 0 before the async `.dataPlayedBack` callback ran on
        // `audioQueue`, pause and enter priming now so a post-stall burst rebuilds the jitter cushion.
        let currentPending = metrics.withLock { $0.pendingBufferCount }
        if !prebuffer.isPriming && currentPending == 0 {
            if prebuffer.enterPrimingOnDrain() {
                syncPrebufferMetricsOnQueue(recordUnderrun: true)
                cancelPrebufferFlushTimerOnQueue()
                if playerNode.isPlaying {
                    playerNode.pause()
                }
            }
        }

        let pushResult = prebuffer.push(pcmBuffer)
        syncPrebufferMetricsOnQueue()
        switch pushResult {
        case .buffered(let shouldArmFlushTimer):
            if shouldArmFlushTimer {
                armPrebufferFlushTimerOnQueue()
            }
        case .scheduleNow(let buffers, let shouldCancelFlushTimer):
            if shouldCancelFlushTimer {
                cancelPrebufferFlushTimerOnQueue()
            }
            if !scheduleBuffersOnQueue(buffers) {
                resetPrebufferOnQueue()
            }
        }
    }
}

extension AudioStreamPlayer.JitterPrebuffer.EnqueueResult: Equatable where Item: Equatable {}
