import OpalDeskCore
import SwiftUI

/// Live Stream Telemetry dashboard featuring SwiftUI `Canvas` sparkline charts for FPS,
/// Video Bitrate, Latency/RTT, Dropped Frames, Audio Jitter Buffer, and 1-click Diagnostics Bundle export.
struct DeveloperTelemetryPane: View {
    @Bindable var model: AppModel

    var body: some View {
        let history = model.dev.telemetryHistory
        let audio = model.dev.latestAudioMetrics
        let samples = history.samples

        VStack(alignment: .leading, spacing: OpalSpacing.lg) {
            summaryHeaderCard(history: history, audio: audio)

            LazyVGrid(
                columns: [GridItem(.adaptive(minimum: 320), spacing: OpalSpacing.md)],
                spacing: OpalSpacing.md
            ) {
                sparklineCard(
                    title: OpalL10n.text("dev.telemetry.fps"),
                    icon: "speedometer",
                    tint: OpalFluidPalette.brandEmerald,
                    primaryValue: String(format: "%.1f fps", history.latest?.fps ?? model.videoMetrics.currentFPS),
                    secondaryValue: OpalL10n.format("dev.telemetry.avg_fps_fmt", history.averageFPS),
                    values: samples.map(\.fps),
                    suggestedMax: max(60.0, Double(model.preferences.targetFPS))
                )

                sparklineCard(
                    title: OpalL10n.text("dev.telemetry.bitrate"),
                    icon: "waveform.path",
                    tint: OpalFluidPalette.brandBlue,
                    primaryValue: String(format: "%.2f Mbps", history.latest?.bitrateMbps ?? (model.videoMetrics.bitrateKbps / 1000.0)),
                    secondaryValue: OpalL10n.format("dev.telemetry.avg_mbps_fmt", history.averageBitrateMbps),
                    values: samples.map(\.bitrateMbps),
                    suggestedMax: 24.0
                )

                sparklineCard(
                    title: OpalL10n.text("dev.telemetry.rtt"),
                    icon: "timer",
                    tint: OpalFluidPalette.brandViolet,
                    primaryValue: String(format: "%.0f ms", history.latest?.rttMs ?? model.rttMs),
                    secondaryValue: OpalL10n.format("dev.telemetry.peak_rtt_fmt", history.peakRttMs),
                    values: samples.map(\.rttMs),
                    suggestedMax: 40.0
                )

                sparklineCard(
                    title: OpalL10n.text("dev.telemetry.dropped"),
                    icon: "exclamationmark.triangle.fill",
                    tint: OpalFluidPalette.brandAmber,
                    primaryValue: "\(model.videoMetrics.droppedFrames)",
                    secondaryValue: OpalL10n.format(
                        "dev.telemetry.decoded_fmt",
                        Int(model.videoMetrics.totalFramesDecoded)
                    ),
                    values: samples.map { Double($0.droppedFramesDelta) },
                    suggestedMax: 5.0
                )

                audioBufferCard(samples: samples, audio: audio)
            }
        }
    }

    private func summaryHeaderCard(history: StreamTelemetryHistory, audio: AudioStreamMetrics) -> some View {
        let codecName = model.videoMetrics.codec?.displayName ?? model.preferences.preferredCodec.displayName
        let transportText = model.activeConnection?.transport.shortBadge ?? OpalL10n.text("common.disconnected")

        return VStack(alignment: .leading, spacing: OpalSpacing.md) {
            OpalSectionHeader(
                title: OpalL10n.text("dev.telemetry.title"),
                systemImage: "chart.xyaxis.line",
                badgeText: model.isAuthenticated ? OpalL10n.text("dev.telemetry.live") : OpalL10n.text("dev.telemetry.idle"),
                badgeColor: model.isAuthenticated ? OpalFluidPalette.brandEmerald : OpalFluidPalette.brandAmber
            ) {
                Button {
                    model.dev.telemetryHistory.clear()
                } label: {
                    Label(OpalL10n.text("dev.logcat.clear"), systemImage: "trash")
                }
                .buttonStyle(OpalLiquidButtonStyle(variant: .secondary, size: .small, isPill: true))
                .disabled(history.isEmpty)

                Button {
                    model.exportDeveloperDiagnosticsBundle()
                } label: {
                    Label(OpalL10n.text("dev.telemetry.export_bundle"), systemImage: "square.and.arrow.up")
                }
                .buttonStyle(OpalLiquidButtonStyle(variant: .prominent, size: .small, isPill: true))
            }

            HStack(spacing: OpalSpacing.sm) {
                telemetryStatPill(
                    label: OpalL10n.text("dev.telemetry.resolution"),
                    value: model.isAuthenticated ? "\(model.currentVideoWidth)×\(model.currentVideoHeight)" : "-"
                )
                telemetryStatPill(
                    label: OpalL10n.text("dev.telemetry.codec"),
                    value: model.isAuthenticated ? codecName : "-"
                )
                telemetryStatPill(
                    label: OpalL10n.text("dev.telemetry.transport"),
                    value: transportText
                )
                telemetryStatPill(
                    label: OpalL10n.text("dev.telemetry.samples"),
                    value: "\(history.count)/\(history.capacity)"
                )
                telemetryStatPill(
                    label: OpalL10n.text("dev.telemetry.audio_underruns"),
                    value: "\(audio.underrunCount)"
                )
            }
        }
        .padding(OpalSpacing.lg)
        .opalGlassSurface(.panel)
    }

    private func telemetryStatPill(label: String, value: String) -> some View {
        VStack(alignment: .leading, spacing: 2) {
            Text(label)
                .font(.caption2)
                .foregroundStyle(OpalFluidPalette.secondaryText)
            Text(value)
                .font(.caption.weight(.semibold).monospacedDigit())
                .lineLimit(1)
        }
        .padding(.horizontal, OpalSpacing.md)
        .padding(.vertical, 8)
        .frame(maxWidth: .infinity, alignment: .leading)
        .opalGlassSurface(.inset, cornerRadius: OpalRadius.tile)
    }

    private func sparklineCard(
        title: String,
        icon: String,
        tint: Color,
        primaryValue: String,
        secondaryValue: String,
        values: [Double],
        suggestedMax: Double
    ) -> some View {
        VStack(alignment: .leading, spacing: OpalSpacing.sm) {
            HStack(spacing: OpalSpacing.sm) {
                OpalIconBadge(systemName: icon, tint: tint, size: 28, iconSize: 12.5, cornerRadius: 8)
                VStack(alignment: .leading, spacing: 1) {
                    Text(title)
                        .font(.subheadline.weight(.semibold))
                    Text(secondaryValue)
                        .font(.caption2.monospacedDigit())
                        .foregroundStyle(OpalFluidPalette.secondaryText)
                }
                Spacer()
                Text(primaryValue)
                    .font(.system(size: 16, weight: .bold, design: .monospaced))
                    .foregroundStyle(tint)
            }

            TelemetrySparklineCanvas(values: values, tint: tint, suggestedMax: suggestedMax)
                .frame(height: 68)
                .padding(.top, 2)
        }
        .padding(OpalSpacing.lg)
        .opalGlassSurface(.panel)
    }

    private func audioBufferCard(samples: [StreamTelemetrySample], audio: AudioStreamMetrics) -> some View {
        let statusLabel: String = {
            if !audio.isConfigured { return OpalL10n.text("dev.telemetry.audio_idle") }
            if audio.isMuted { return OpalL10n.text("dev.telemetry.audio_muted") }
            return audio.isPrebuffering
                ? OpalL10n.text("dev.telemetry.audio_priming")
                : OpalL10n.text("dev.telemetry.audio_playing")
        }()
        let statusColor: Color = {
            if !audio.isConfigured || audio.isMuted { return OpalFluidPalette.secondaryText }
            return audio.isPrebuffering ? OpalFluidPalette.brandAmber : OpalFluidPalette.brandEmerald
        }()

        return VStack(alignment: .leading, spacing: OpalSpacing.sm) {
            HStack(spacing: OpalSpacing.sm) {
                OpalIconBadge(
                    systemName: "waveform.badge.mic",
                    tint: OpalFluidPalette.brandCyan,
                    size: 28,
                    iconSize: 12.5,
                    cornerRadius: 8
                )
                VStack(alignment: .leading, spacing: 1) {
                    HStack(spacing: OpalSpacing.xs) {
                        Text(OpalL10n.text("dev.telemetry.audio_buffer"))
                            .font(.subheadline.weight(.semibold))
                        StatusBadgeView(text: statusLabel, color: statusColor)
                    }
                    Text(OpalL10n.format(
                        "dev.telemetry.audio_detail_fmt",
                        Int(audio.underrunCount),
                        Int(audio.droppedPackets),
                        audio.prebufferTargetPackets
                    ))
                    .font(.caption2.monospacedDigit())
                    .foregroundStyle(OpalFluidPalette.secondaryText)
                }
                Spacer()
                Text("\(audio.bufferedPackets) pkt")
                    .font(.system(size: 16, weight: .bold, design: .monospaced))
                    .foregroundStyle(OpalFluidPalette.brandCyan)
            }

            TelemetrySparklineCanvas(
                values: samples.map { Double($0.audioBufferedPackets) },
                tint: OpalFluidPalette.brandCyan,
                suggestedMax: 12.0
            )
            .frame(height: 68)
            .padding(.top, 2)
        }
        .padding(OpalSpacing.lg)
        .opalGlassSurface(.panel)
    }
}

/// Hardware-accelerated SwiftUI `Canvas` sparkline with gradient fill and subtle baseline grid.
struct TelemetrySparklineCanvas: View {
    let values: [Double]
    let tint: Color
    let suggestedMax: Double

    var body: some View {
        Canvas { context, size in
            guard size.width > 4, size.height > 4 else { return }

            // Subtle horizontal reference lines
            for frac in [0.25, 0.5, 0.75] {
                let y = size.height * frac
                var grid = Path()
                grid.move(to: CGPoint(x: 0, y: y))
                grid.addLine(to: CGPoint(x: size.width, y: y))
                context.stroke(grid, with: .color(Color.primary.opacity(0.08)), lineWidth: 0.6)
            }

            guard !values.isEmpty else { return }
            let maxVal = max(suggestedMax, values.max() ?? 1.0, 1.0)
            let count = values.count
            let stepX = count > 1 ? size.width / CGFloat(count - 1) : size.width

            var linePath = Path()
            var areaPath = Path()

            for (index, rawValue) in values.enumerated() {
                let x = count > 1 ? CGFloat(index) * stepX : size.width * 0.5
                let normalized = min(max(rawValue / maxVal, 0), 1)
                let y = size.height - (CGFloat(normalized) * (size.height - 6)) - 3
                let pt = CGPoint(x: x, y: y)
                if index == 0 {
                    linePath.move(to: pt)
                    areaPath.move(to: CGPoint(x: x, y: size.height))
                    areaPath.addLine(to: pt)
                } else {
                    linePath.addLine(to: pt)
                    areaPath.addLine(to: pt)
                }
                if index == count - 1 {
                    areaPath.addLine(to: CGPoint(x: x, y: size.height))
                    areaPath.closeSubpath()
                }
            }

            context.fill(
                areaPath,
                with: .linearGradient(
                    Gradient(colors: [tint.opacity(0.26), tint.opacity(0.02)]),
                    startPoint: CGPoint(x: 0, y: 0),
                    endPoint: CGPoint(x: 0, y: size.height)
                )
            )
            context.stroke(
                linePath,
                with: .color(tint),
                style: StrokeStyle(lineWidth: 1.8, lineCap: .round, lineJoin: .round)
            )

            if let lastVal = values.last {
                let lastX = count > 1 ? size.width : size.width * 0.5
                let norm = min(max(lastVal / maxVal, 0), 1)
                let lastY = size.height - (CGFloat(norm) * (size.height - 6)) - 3
                let dotRect = CGRect(x: lastX - 3, y: lastY - 3, width: 6, height: 6)
                context.fill(Path(ellipseIn: dotRect), with: .color(tint))
            }
        }
        .background(Color.primary.opacity(0.03), in: RoundedRectangle(cornerRadius: 10, style: .continuous))
        .overlay(
            RoundedRectangle(cornerRadius: 10, style: .continuous)
                .strokeBorder(OpalFluidPalette.rim.opacity(0.32), lineWidth: 0.7)
        )
    }
}
