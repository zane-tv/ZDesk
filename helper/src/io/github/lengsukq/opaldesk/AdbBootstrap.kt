package io.github.lengsukq.opaldesk

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import io.github.lengsukq.opaldesk.adb.AdbMdnsDiscovery
import io.github.lengsukq.opaldesk.adb.AdbPairingNotifier
import io.github.lengsukq.opaldesk.adb.AdbProcessRunner
import io.github.lengsukq.opaldesk.adb.DaemonBootstrapScripts
import io.github.lengsukq.opaldesk.adb.ShizukuBootstrap
import io.github.lengsukq.opaldesk.diagnostics.OpalLogStore
import io.github.lengsukq.opaldesk.prefs.AppPrefs
import io.github.lengsukq.opaldesk.prefs.OpalLocalePolicy
import java.io.File
import java.util.Locale
import java.util.concurrent.Executors

/**
 * Thin orchestrator for on-device Wireless ADB, Shizuku/Sui, and Root daemon activation,
 * delegating mDNS discovery, process execution, shell script construction, Shizuku IPC, and
 * RemoteInput notifications to package `io.github.lengsukq.opaldesk.adb`.
 */
object AdbBootstrap {
    private const val TAG = "OpalDeskAdb"
    const val ACTION_PAIR_REPLY = AdbPairingNotifier.ACTION_PAIR_REPLY
    const val KEY_PAIR_INPUT = AdbPairingNotifier.KEY_PAIR_INPUT

    private const val DIAG_WIRELESS = 0
    private const val DIAG_ROOT = 1
    private const val DIAG_SHIZUKU = 2

    @Volatile
    private var lastActivationMethod: Int = -1

    @Volatile
    private var lastWirelessHost: String = ""

    @Volatile
    private var lastWirelessPort: Int = 0

    fun wasRootActivatedRecently(): Boolean = lastActivationMethod == DIAG_ROOT

    private val PAIR_SPLIT_REGEX = Regex("[\\s:]+")
    private val exec = Executors.newSingleThreadExecutor()
    private val postmortemExec = Executors.newSingleThreadExecutor { r ->
        Thread(r, "OpalAdbPostmortem").apply { isDaemon = true }
    }
    private val bootstrapActiveCount = java.util.concurrent.atomic.AtomicInteger(0)
    private val mainHandler = Handler(Looper.getMainLooper())

    class DiscoveryState {
        var pairingHost: String = ""
        var pairingPort: Int = 0
        var connectHost: String = ""
        var connectPort: Int = 0
    }

    fun interface DiscoveryListener {
        fun onDiscoveryUpdated(state: DiscoveryState?)
    }

    interface ProgressListener {
        fun onStep(message: String?)
        fun onResult(success: Boolean, message: String?)
    }

    fun getDiscoveryState(): DiscoveryState = AdbMdnsDiscovery.getState()
    fun startDiscovery(ctx: Context, listener: DiscoveryListener?) = AdbMdnsDiscovery.start(ctx, listener)
    fun ensureDiscoveryStarted(ctx: Context) = AdbMdnsDiscovery.ensureStarted(ctx.applicationContext)
    fun stopDiscovery() = AdbMdnsDiscovery.stop()
    fun stopDiscoveryIfIdle() {
        if (AdbPairingNotifier.isShowing || io.github.lengsukq.opaldesk.web.WebActivationService.isRunning) {
            AdbMdnsDiscovery.clearListener()
        } else {
            AdbMdnsDiscovery.stop()
        }
    }

    fun showPairingNotification(ctx: Context, statusText: String?) {
        AdbMdnsDiscovery.ensureStarted(ctx.applicationContext)
        AdbPairingNotifier.show(ctx, statusText, AdbMdnsDiscovery.getState())
    }

    fun cancelPairingNotification(ctx: Context?) = AdbPairingNotifier.cancel(ctx)

    fun getLocalIpv4(): String = AdbProcessRunner.getLocalIpv4()
    fun buildPcAdbCommand(): String = DaemonBootstrapScripts.buildPcAdbCommand()
    fun isNativeAdbAvailable(ctx: Context): Boolean = AdbProcessRunner.isNativeAdbAvailable(ctx)
    fun hasSuBinaryHint(): Boolean = AdbProcessRunner.hasSuBinaryHint()
    fun isAutoRootEnabled(ctx: Context?): Boolean = AppPrefs.isAutoRootEnabled(ctx)
    fun setAutoRootEnabled(ctx: Context?, enabled: Boolean) = AppPrefs.setAutoRootEnabled(ctx, enabled)
    fun isAutoShizukuEnabled(ctx: Context?): Boolean = AppPrefs.isAutoShizukuEnabled(ctx)
    fun setAutoShizukuEnabled(ctx: Context?, enabled: Boolean) = AppPrefs.setAutoShizukuEnabled(ctx, enabled)

    internal fun tryRunPostmortemOverWirelessSync(ctx: Context, shellCmd: String): String? {
        val appCtx = ctx.applicationContext
        if (!AdbProcessRunner.isNativeAdbAvailable(appCtx) || bootstrapActiveCount.get() > 0) return null
        val ds = getDiscoveryState()
        val host = when {
            lastWirelessHost.isNotBlank() && lastWirelessPort > 0 -> lastWirelessHost
            ds.connectPort > 0 -> ds.connectHost.ifEmpty { getLocalIpv4() }
            else -> ""
        }
        val port = when {
            lastWirelessHost.isNotBlank() && lastWirelessPort > 0 -> lastWirelessPort
            ds.connectPort > 0 -> ds.connectPort
            else -> 0
        }
        if (port !in 1..65535 || !AdbProcessRunner.isAllowedLocalHost(host)) return null
        val fut = postmortemExec.submit<String?> {
            if (bootstrapActiveCount.get() > 0) return@submit null
            try {
                val startRes = AdbProcessRunner.runAdb(appCtx, 3000L, "start-server")
                if (startRes.code != 0 || bootstrapActiveCount.get() > 0) return@submit null
                val (target, _) = AdbProcessRunner.connectAdbTarget(appCtx, host, port, timeoutMs = 2500L)
                if (target == null || bootstrapActiveCount.get() > 0) return@submit null
                AdbProcessRunner.runAdb(appCtx, 3000L, "-s", target, "shell", shellCmd).output.takeIf { it.isNotBlank() }
            } catch (_: Throwable) {
                null
            } finally {
                if (bootstrapActiveCount.get() == 0) {
                    AdbProcessRunner.stopLocalAdbServerSync(appCtx)
                }
            }
        }
        return try {
            fut.get(8500L, java.util.concurrent.TimeUnit.MILLISECONDS)
        } catch (_: Throwable) {
            fut.cancel(true)
            null
        }
    }

    fun killLocalAdbServerAsync(ctx: Context?) {
        val appCtx = ctx?.applicationContext ?: return
        Thread({ AdbProcessRunner.stopLocalAdbServerSync(appCtx) }, "OpalAdbStop").start()
    }

    fun pairAndBootstrapAsync(
        ctx: Context,
        pairHost: String?,
        pairPort: Int,
        pairCode: String?,
        connectHost: String?,
        connectPort: Int,
        listener: ProgressListener?,
    ) = submitBootstrap(ctx, listener, "pairAndBootstrap") { appCtx ->
        pairAndBootstrapSync(appCtx, pairHost, pairPort, pairCode, connectHost, connectPort, listener)
    }

    fun connectAndBootstrapAsync(
        ctx: Context,
        connectHost: String?,
        connectPort: Int,
        listener: ProgressListener?,
    ) = submitBootstrap(ctx, listener, "connectAndBootstrap") { appCtx ->
        if (!AdbProcessRunner.isNativeAdbAvailable(appCtx)) {
            postResult(
                listener,
                false,
                OpalLocalePolicy.pick(
                    appCtx,
                    vi = "Mô-đun ADB tích hợp (libadb.so) không khả dụng",
                    en = "Built-in ADB module (libadb.so) is unavailable",
                ),
            )
            return@submitBootstrap
        }
        if (connectPort !in 1..65535) {
            postResult(
                listener,
                false,
                OpalLocalePolicy.pick(
                    appCtx,
                    vi = "Vui lòng nhập số cổng hiển thị trên trang Gỡ lỗi không dây",
                    en = "Please enter the port shown on the Wireless Debugging screen",
                ),
            )
            return@submitBootstrap
        }
        try { connectAndBootstrapCore(appCtx, connectHost, connectPort, listener, needStartServer = true) }
        finally { AdbProcessRunner.stopLocalAdbServerSync(appCtx) }
    }

    fun pairFromNotificationAsync(ctx: Context, rawInput: String?, listener: ProgressListener?) =
        submitBootstrap(ctx, listener, "pairFromNotification") { appCtx ->
            val ds = getDiscoveryState()
            val parts = rawInput?.trim()?.replace('：', ':').orEmpty().split(PAIR_SPLIT_REGEX).dropLastWhile { it.isEmpty() }
            var host = ds.pairingHost.ifEmpty { getLocalIpv4() }
            var pairPort = ds.pairingPort
            var code = ""
            when {
                parts.size == 1 -> code = parts[0]
                parts.size == 2 && parts[0].length == 6 && parts[1].length != 6 -> {
                    code = parts[0]; pairPort = parts[1].toIntOrNull() ?: pairPort
                }
                parts.size == 2 -> {
                    pairPort = parts[0].toIntOrNull() ?: pairPort; code = parts[1]
                }
                parts.size >= 3 -> {
                    host = parts[0]; pairPort = parts[1].toIntOrNull() ?: pairPort; code = parts[2]
                }
            }
            when {
                code.isEmpty() -> postResult(
                    listener,
                    false,
                    OpalLocalePolicy.pick(appCtx, vi = "Vui lòng nhập mã ghép nối 6 chữ số", en = "Please enter the 6-digit pairing code"),
                )
                !AdbProcessRunner.isAllowedLocalHost(host) -> postResult(
                    listener,
                    false,
                    OpalLocalePolicy.pick(
                        appCtx,
                        vi = "Chặn bảo mật: địa chỉ ghép nối chỉ cho phép IP nội bộ (đã từ chối $host)",
                        en = "Security block: pairing host must be a local device IP (rejected $host)",
                    ),
                )
                pairPort !in 1..65535 -> postResult(
                    listener,
                    false,
                    OpalLocalePolicy.pick(
                        appCtx,
                        vi = "Chưa tự tìm thấy cổng ghép nối, hãy nhập theo dạng \"mã:cổng\" (ví dụ 551857:36565)",
                        en = "Pairing port not auto-discovered; enter \"code:port\" (e.g. 551857:36565)",
                    ),
                )
                else -> pairAndBootstrapSync(appCtx, host, pairPort, code, ds.connectHost, ds.connectPort, listener)
            }
        }

    fun rootBootstrapAsync(
        ctx: Context,
        markAutoRoot: Boolean,
        rootEnhance: Boolean = AppPrefs.isRootEnhanceEnabled(ctx),
        listener: ProgressListener?,
    ) = submitBootstrap(ctx, listener, "rootBootstrap") { appCtx ->
        postStep(listener, OpalLocalePolicy.pick(appCtx, vi = "Đang yêu cầu quyền Root (su)…", en = "Requesting Root (su) permission…"))
        val staged = DaemonBootstrapScripts.stageBridgeJarWithSha256(appCtx)
        if (staged == null || staged.first.isEmpty() || staged.second.isEmpty()) {
            postResult(
                listener,
                false,
                OpalLocalePolicy.pick(appCtx, vi = "Không thể giải nén và kiểm tra opaldesk.jar từ APK", en = "Failed to extract and verify opaldesk.jar from APK"),
            )
            return@submitBootstrap
        }
        val script = DaemonBootstrapScripts.buildRootBootstrapScript(
            stagedPath = staged.first,
            expectedSha256 = staged.second,
            rootEnhance = rootEnhance,
        )
        val res = AdbProcessRunner.runSu(25000, script)
        val out = res.output.trim()
        if (res.code != 0 || !out.contains("LAUNCH_DONE")) {
            val hint = if (out.contains("NO_ROOT")) {
                OpalLocalePolicy.pick(
                    appCtx,
                    vi = "Không có quyền Root (hãy cấp quyền trong Magisk / KernelSU / APatch, hoặc dùng Gỡ lỗi không dây / Shizuku / ADB).",
                    en = "Root permission not granted (approve in Magisk / KernelSU / APatch, or use Wireless Debugging / Shizuku / ADB).",
                )
            } else {
                OpalLocalePolicy.pick(
                    appCtx,
                    vi = "Chạy Root thất bại (thiết bị chưa Root hoặc chưa cấp quyền Root cho ZDesk):\n$out",
                    en = "Root execution failed (device may not be rooted or ZDesk was not granted Root):\n$out",
                )
            }
            postResult(listener, false, hint); return@submitBootstrap
        }
        if (markAutoRoot) setAutoRootEnabled(appCtx, true)
        lastActivationMethod = DIAG_ROOT
        awaitDaemonBinderReady(
            appCtx,
            DIAG_ROOT,
            listener,
            OpalLocalePolicy.pick(appCtx, vi = "Kích hoạt bằng Root thành công, dịch vụ ZDesk đã sẵn sàng!", en = "Root activation succeeded; ZDesk engine is ready!"),
        )
    }

    fun shizukuBootstrapAsync(ctx: Context, markAutoShizuku: Boolean, listener: ProgressListener?) =
        submitBootstrap(ctx, listener, "shizukuBootstrap") { appCtx ->
            if (!ShizukuBootstrap.isBinderAlive()) {
                postResult(
                    listener,
                    false,
                    OpalLocalePolicy.pick(
                        appCtx,
                        vi = "Không phát hiện dịch vụ Shizuku đang chạy. Hãy bật Shizuku trước (hoặc dùng Gỡ lỗi không dây tích hợp).",
                        en = "No running Shizuku service detected. Please start Shizuku first (or use built-in Wireless Debugging).",
                    ),
                )
                return@submitBootstrap
            }
            if (ShizukuBootstrap.isPreV11()) {
                postResult(
                    listener,
                    false,
                    OpalLocalePolicy.pick(appCtx, vi = "Phiên bản Shizuku quá cũ (cần v11 trở lên).", en = "Shizuku version is too old (v11 or newer required)."),
                )
                return@submitBootstrap
            }
            if (!ShizukuBootstrap.isPermissionGranted()) {
                postResult(
                    listener,
                    false,
                    OpalLocalePolicy.pick(appCtx, vi = "Chưa cấp quyền Shizuku cho ZDesk. Hãy nhấn nút cấp quyền trước.", en = "ZDesk is not authorized in Shizuku yet. Please tap Authorize first."),
                )
                return@submitBootstrap
            }

            postStep(
                listener,
                OpalLocalePolicy.pick(appCtx, vi = "Đang triển khai opaldesk.jar và khởi động dịch vụ nền qua Shizuku…", en = "Staging opaldesk.jar and starting daemon via Shizuku…"),
            )
            val jarPair = DaemonBootstrapScripts.readAssetJarBytesWithSha256(appCtx)
            if (jarPair == null || jarPair.first.isEmpty() || jarPair.second.isEmpty()) {
                postResult(
                    listener,
                    false,
                    OpalLocalePolicy.pick(appCtx, vi = "Không thể đọc assets/opaldesk.jar tích hợp, vui lòng cài lại APK đầy đủ.", en = "Failed to read bundled assets/opaldesk.jar; please reinstall the full APK."),
                )
                return@submitBootstrap
            }
            val (jarBytes, expSha) = jarPair
            val tmpJar = "/data/local/tmp/opd_${DaemonBootstrapScripts.randomHex16()}.jar"
            val stageRes = ShizukuBootstrap.execShell(15000, jarBytes, DaemonBootstrapScripts.buildShizukuStageScript(tmpJar))
            val stdinStaged = stageRes.code == 0 && stageRes.output.contains("STAGE_OK")

            val launchCmd = DaemonBootstrapScripts.buildShizukuLaunchScript(tmpJar, stdinStaged, expSha)
            val res = ShizukuBootstrap.execShell(25000, null, launchCmd)
            if (res.code != 0 || !res.output.contains("LAUNCH_DONE")) {
                ShizukuBootstrap.execShell(2000, null, "rm -f '$tmpJar' 2>/dev/null")
                postResult(
                    listener,
                    false,
                    OpalLocalePolicy.pick(appCtx, vi = "Shizuku khởi động dịch vụ nền thất bại:\n${res.output}", en = "Shizuku failed to launch daemon:\n${res.output}"),
                )
                return@submitBootstrap
            }
            if (markAutoShizuku) setAutoShizukuEnabled(appCtx, true)
            lastActivationMethod = DIAG_SHIZUKU
            awaitDaemonBinderReady(
                appCtx,
                DIAG_SHIZUKU,
                listener,
                OpalLocalePolicy.pick(appCtx, vi = "Kích hoạt bằng Shizuku thành công, dịch vụ ZDesk đã sẵn sàng!", en = "Shizuku activation succeeded; ZDesk engine is ready!"),
            )
        }

    private fun submitBootstrap(ctx: Context, listener: ProgressListener?, label: String, block: (Context) -> Unit) {
        val appCtx = ctx.applicationContext
        // Reset user-stopping flag before any activation attempt so BridgeProvider accepts the
        // newly started daemon's Binder handshake even right after stopping the engine.
        BridgeService.sUserStopping = false
        BridgeService.ensureStarted(appCtx)
        OpalLogStore.i("ADB", "Bootstrap started: $label")
        bootstrapActiveCount.incrementAndGet()
        exec.execute {
            try { block(appCtx) }
            catch (t: Throwable) {
                Log.e(TAG, "$label failed", t)
                OpalLogStore.e("ADB", "$label threw exception", t)
                postResult(
                    listener,
                    false,
                    OpalLocalePolicy.pick(appCtx, vi = "Lỗi thực thi: ${t.message}", en = "Execution error: ${t.message}"),
                )
            } finally {
                bootstrapActiveCount.decrementAndGet()
            }
        }
    }

    private fun pairAndBootstrapSync(
        appCtx: Context, pairHost: String?, pairPort: Int, pairCode: String?,
        connectHost: String?, connectPort: Int, listener: ProgressListener?,
    ) {
        if (!AdbProcessRunner.isNativeAdbAvailable(appCtx)) {
            postResult(listener, false, OpalLocalePolicy.pick(appCtx, vi = "Mô-đun ADB tích hợp (libadb.so) không khả dụng", en = "Built-in ADB module (libadb.so) is unavailable"))
            return
        }
        val pHost = pairHost?.trim().orEmpty().ifEmpty { getLocalIpv4() }
        if (!AdbProcessRunner.isAllowedLocalHost(pHost)) {
            postResult(listener, false, OpalLocalePolicy.pick(appCtx, vi = "Chặn bảo mật: máy chủ ghép nối phải là loopback hoặc IP nội bộ", en = "Security block: pairing host must be loopback or local LAN IP"))
            return
        }
        val code = pairCode?.trim().orEmpty()
        if (pairPort !in 1..65535 || code.isEmpty()) {
            postResult(listener, false, OpalLocalePolicy.pick(appCtx, vi = "Vui lòng nhập đầy đủ cổng ghép nối và mã 6 chữ số", en = "Please enter both the pairing port and 6-digit pairing code"))
            return
        }

        try {
            postStep(listener, OpalLocalePolicy.pick(appCtx, vi = "Đang khởi động dịch vụ ADB tích hợp…", en = "Starting built-in ADB server…"))
            val startRes = AdbProcessRunner.runAdb(appCtx, 10000, "start-server")
            if (startRes.code != 0) {
                postResult(listener, false, OpalLocalePolicy.pick(appCtx, vi = "Khởi động dịch vụ ADB thất bại:\n${startRes.output}", en = "Failed to start ADB server:\n${startRes.output}"))
                return
            }

            val pairTarget = "$pHost:$pairPort"
            postStep(listener, OpalLocalePolicy.pick(appCtx, vi = "Đang ghép nối với $pairTarget…", en = "Pairing with $pairTarget…"))
            val pairRes = AdbProcessRunner.runAdb(appCtx, 15000, "pair", pairTarget, code)
            val pOut = pairRes.output.trim()
            val pLow = pOut.lowercase(Locale.ROOT)
            if (pairRes.code != 0 || pLow.contains("failed") || pLow.contains("error")) {
                postResult(
                    listener,
                    false,
                    OpalLocalePolicy.pick(
                        appCtx,
                        vi = "Ghép nối thất bại ($pairTarget):\n$pOut\nGợi ý: Không đóng hộp thoại \"Ghép nối với thiết bị\" của hệ thống để tránh mã bị làm mới.",
                        en = "Pairing failed ($pairTarget):\n$pOut\nTip: Keep the system \"Pair with device\" dialog open so the code does not refresh.",
                    ),
                )
                return
            }

            postStep(listener, OpalLocalePolicy.pick(appCtx, vi = "Ghép nối thành công! Đang chờ cổng kết nối Gỡ lỗi không dây…", en = "Paired! Waiting for Wireless Debugging connect port…"))
            val (cHost, cPort) = awaitConnectEndpoint(connectHost?.trim().orEmpty().ifEmpty { pHost }, connectPort)
            if (cPort <= 0) {
                postResult(
                    listener,
                    true,
                    OpalLocalePolicy.pick(
                        appCtx,
                        vi = "Đã ghép nối thiết bị thành công! Hãy đóng hộp thoại ghép nối của hệ thống, nhập cổng kết nối trên trang Gỡ lỗi không dây rồi nhấn \"Kết nối trực tiếp\".",
                        en = "Device paired successfully! Close the system pairing dialog, enter the connection port on the Wireless Debugging page, and tap Direct Connect.",
                    ),
                )
                return
            }
            connectAndBootstrapCore(appCtx, cHost, cPort, listener, needStartServer = false)
        } finally {
            AdbProcessRunner.stopLocalAdbServerSync(appCtx)
        }
    }

    private fun awaitConnectEndpoint(initialHost: String, initialPort: Int): Pair<String, Int> {
        if (initialPort > 0) return initialHost to initialPort
        val deadline = System.currentTimeMillis() + 4500
        while (System.currentTimeMillis() < deadline) {
            val ds = getDiscoveryState()
            if (ds.connectPort > 0) return ds.connectHost.ifEmpty { initialHost } to ds.connectPort
            try { Thread.sleep(250) } catch (_: InterruptedException) { Thread.currentThread().interrupt(); break }
        }
        return initialHost to 0
    }

    private fun connectAndBootstrapCore(
        appCtx: Context, connectHost: String?, connectPort: Int, listener: ProgressListener?, needStartServer: Boolean,
    ) {
        val host = connectHost?.trim().orEmpty().ifEmpty { getLocalIpv4() }
        if (!AdbProcessRunner.isAllowedLocalHost(host)) {
            postResult(listener, false, OpalLocalePolicy.pick(appCtx, vi = "Chặn bảo mật: địa chỉ Gỡ lỗi không dây chỉ cho phép IP nội bộ", en = "Security block: Wireless Debugging host must be a local device IP"))
            return
        }
        postStep(listener, OpalLocalePolicy.pick(appCtx, vi = "Đang kết nối Gỡ lỗi không dây $host:$connectPort…", en = "Connecting to Wireless Debugging $host:$connectPort…"))
        if (needStartServer) {
            val startRes = AdbProcessRunner.runAdb(appCtx, 8000, "start-server")
            if (startRes.code != 0) {
                postResult(listener, false, OpalLocalePolicy.pick(appCtx, vi = "Khởi động dịch vụ ADB thất bại:\n${startRes.output}", en = "Failed to start ADB server:\n${startRes.output}"))
                return
            }
        }
        val (target, errOut) = AdbProcessRunner.connectAdbTarget(appCtx, host, connectPort)
        if (target == null) {
            postResult(
                listener,
                false,
                OpalLocalePolicy.pick(
                    appCtx,
                    vi = "Kết nối Gỡ lỗi không dây thất bại ($host:$connectPort):\n$errOut\nNếu là thiết bị mới, hãy ghép nối bằng mã 6 số trước và kiểm tra lại cổng kết nối.",
                    en = "Wireless Debugging connection failed ($host:$connectPort):\n$errOut\nFor a new device, pair with a 6-digit code first and confirm the connect port.",
                ),
            )
            return
        }
        lastActivationMethod = DIAG_WIRELESS
        lastWirelessHost = host
        lastWirelessPort = connectPort

        postStep(listener, OpalLocalePolicy.pick(appCtx, vi = "Đã kết nối! Đang đẩy opaldesk.jar và khởi động dịch vụ nền…", en = "Connected! Pushing opaldesk.jar and launching daemon…"))
        val staged = DaemonBootstrapScripts.stageBridgeJarWithSha256(appCtx)
        val expectedSha = staged?.second ?: DaemonBootstrapScripts.computeAssetJarSha256(appCtx)
        val remoteTmp = "/data/local/tmp/opd_${DaemonBootstrapScripts.randomHex16()}.jar"
        var pushedOk = false

        if (staged != null && staged.first.isNotEmpty()) {
            val stageFile = File(staged.first)
            if (stageFile.isFile && stageFile.length() > 0L) {
                val pushRes = AdbProcessRunner.runAdb(appCtx, 15000, "-s", target, "push", staged.first, remoteTmp)
                if (pushRes.code == 0) {
                    pushedOk = true
                } else {
                    val pipeRes = AdbProcessRunner.runAdbWithStdinFile(
                        appCtx,
                        15000,
                        stageFile,
                        "-s", target, "shell",
                        "rm -f '$remoteTmp' 2>/dev/null; umask 022; set -C; cat > '$remoteTmp'",
                    )
                    if (pipeRes.code == 0) {
                        pushedOk = true
                    }
                }
            }
        }

        val script = DaemonBootstrapScripts.buildWirelessPostPushScript(remoteTmp, pushedOk, expectedSha256 = expectedSha)
        OpalLogStore.i("ADB", "Running wireless bootstrap script on $target (pushedOk=$pushedOk)")
        val previousBinder = BridgeClient.getService()
        try {
            val shRes = AdbProcessRunner.runAdb(appCtx, 24000, "-s", target, "shell", script)
            if (!DaemonBootstrapScripts.shouldVerifyWirelessLaunch(shRes.code, shRes.output)) {
                OpalLogStore.e("ADB", "Wireless shell launch failed rc=${shRes.code}: ${shRes.output.take(400)}")
                val tail = AdbProcessRunner.runAdb(appCtx, 3000, "-s", target, "shell",
                    DaemonBootstrapScripts.buildLogTailCommand()).output.trim()
                val logHeader = OpalLocalePolicy.pick(appCtx, vi = "\nNhật ký dịch vụ nền:\n", en = "\nDaemon log:\n")
                postResult(
                    listener,
                    false,
                    OpalLocalePolicy.pick(appCtx, vi = "Khởi chạy Shell từ xa thất bại:\n${shRes.output}", en = "Remote shell launch failed:\n${shRes.output}") +
                        tail.takeIf { it.isNotEmpty() }?.let { "$logHeader$it" }.orEmpty(),
                )
                return
            }
            if (shRes.output.lineSequence().any { it.trim() == "LAUNCH_DONE" }) {
                OpalLogStore.i("ADB", "Wireless shell returned LAUNCH_DONE")
            } else {
                OpalLogStore.w("ADB", "Wireless shell rc=0 without LAUNCH_DONE; verifying fresh Binder")
            }
            awaitDaemonBinderReady(
                appCtx,
                DIAG_WIRELESS,
                listener,
                OpalLocalePolicy.pick(appCtx, vi = "Kích hoạt Gỡ lỗi không dây thành công, dịch vụ ZDesk đã sẵn sàng!", en = "Wireless Debugging activation succeeded; ZDesk engine is ready!"),
                wirelessTarget = target,
                rejectedPreviousBinder = previousBinder,
            )
        } finally {
            // Wait until verification completes before deleting the unique staging path.
            try { AdbProcessRunner.runAdb(appCtx, 2000, "-s", target, "shell", "rm -f '$remoteTmp' 2>/dev/null") }
            catch (_: Throwable) {}
        }
    }

    internal fun formatBinderTimeoutMessage(tailDiag: String): String {
        val cleanTail = tailDiag.trim()
        val hints = StringBuilder()
        if (cleanTail.contains("offline", ignoreCase = true)) {
            hints.append(
                OpalLocalePolicy.pick(
                    vi = "\nGợi ý: Phát hiện kết nối Gỡ lỗi không dây đã ngắt; trên một số máy, tắt \"Gỡ lỗi không dây\" sẽ dừng dịch vụ nền. Hãy giữ \"Gỡ lỗi không dây\" luôn bật sau khi kích hoạt.",
                    en = "\nTip: Wireless Debugging disconnected; on some devices, turning off Wireless Debugging terminates the background daemon. Please keep Wireless Debugging enabled after activation.",
                ),
            )
        }
        val hasVisibilityBlocked = cleanTail.contains("OPALDESK_PUSH_BINDER_FAIL", ignoreCase = true) && (
            cleanTail.contains("pmNotFound", ignoreCase = true) ||
                cleanTail.contains("pmPathRc:1", ignoreCase = true) ||
                cleanTail.contains("helperUid=-1", ignoreCase = true) ||
                cleanTail.contains("providerOwnerMismatch", ignoreCase = true) ||
                cleanTail.contains("setBinderRejected", ignoreCase = true)
            ) || cleanTail.contains("OPALDESK_PROVIDER_EXT_WARN: holder=null", ignoreCase = true)
        if (hasVisibilityBlocked) {
            hints.append(
                OpalLocalePolicy.pick(
                    vi = "\nGợi ý: Dịch vụ nền (uid=2000) không thể truy cập gói ứng dụng hoặc Provider (pmNotFound / holder=null). " +
                        "Nếu đang dùng Hide My Applist / LSPosed, hãy bỏ ẩn ZDesk khỏi Shell hệ thống (com.android.shell) và đảm bảo ứng dụng không cài trong không gian nhân bản bị cô lập.",
                    en = "\nTip: The daemon (uid=2000) cannot access this app package or Provider (pmNotFound / holder=null). " +
                        "If Hide My Applist / LSPosed is enabled, unhide ZDesk from system shell (com.android.shell) and ensure it is not installed in an isolated clone profile.",
                ),
            )
        }
        if (cleanTail.contains("CERT_MISMATCH", ignoreCase = true) ||
            cleanTail.contains("OPALDESK_SECURITY_REJECT", ignoreCase = true)
        ) {
            hints.append(
                OpalLocalePolicy.pick(
                    vi = "\nGợi ý: Chữ ký gói cài đặt không khớp. Vui lòng cài lại bản ZDesk APK chính thức cùng chữ ký rồi thử lại.",
                    en = "\nTip: Package signature mismatch detected. Please reinstall an official ZDesk APK with a matching signature and retry.",
                ),
            )
        }
        val tailSection = if (cleanTail.isNotEmpty()) {
            OpalLocalePolicy.pick(vi = "\nTóm tắt nhật ký:\n$cleanTail", en = "\nLog summary:\n$cleanTail")
        } else {
            ""
        }
        return OpalLocalePolicy.pick(
            vi = "Đã gửi lệnh khởi chạy dịch vụ nền nhưng chưa nhận được bắt tay Binder. Hãy chờ vài giây hoặc kiểm tra /data/local/tmp/opaldesk/logs/opaldesk.log$hints$tailSection",
            en = "Daemon launch command was sent, but no Binder handshake was received yet. Wait a few seconds or inspect /data/local/tmp/opaldesk/logs/opaldesk.log$hints$tailSection",
        )
    }

    private fun awaitDaemonBinderReady(
        appCtx: Context,
        diagSource: Int,
        listener: ProgressListener?,
        successMsg: String,
        wirelessTarget: String? = null,
        rejectedPreviousBinder: android.os.IBinder? = null,
    ) {
        postStep(listener, OpalLocalePolicy.pick(appCtx, vi = "Đã khởi động dịch vụ nền, đang xác minh kết nối Binder…", en = "Daemon launched, verifying Binder connection…"))
        val deadline = System.currentTimeMillis() + 12000
        while (System.currentTimeMillis() < deadline) {
            BridgeClient.requestBinder(appCtx)
            val status = BridgeClient.getStatus()
            if (status.connected && !status.restartRequired &&
                (rejectedPreviousBinder == null || BridgeClient.getService() !== rejectedPreviousBinder)) {
                OpalLogStore.i("ADB", "Daemon Binder verified ready (source=$diagSource)")
                cancelPairingNotification(appCtx); postResult(listener, true, successMsg); return
            }
            try { Thread.sleep(250) } catch (_: InterruptedException) { Thread.currentThread().interrupt(); break }
        }
        val logTailCommand = DaemonBootstrapScripts.buildLogTailCommand()
        val rawTail = when (diagSource) {
            DIAG_ROOT -> AdbProcessRunner.runSu(3000, logTailCommand).output
            DIAG_SHIZUKU -> ShizukuBootstrap.execShell(3000, null, logTailCommand).output
            DIAG_WIRELESS -> if (!wirelessTarget.isNullOrBlank()) {
                AdbProcessRunner.runAdb(appCtx, 3000, "-s", wirelessTarget, "shell", logTailCommand).output
            } else ""
            else -> ""
        }
        val msg = formatBinderTimeoutMessage(rawTail)
        OpalLogStore.e("ADB", "Daemon Binder handshake timed out (source=$diagSource)${rawTail.trim().takeIf { it.isNotEmpty() }?.let { " | $it" }.orEmpty()}")
        postResult(listener, false, msg)
    }

    private fun postStep(l: ProgressListener?, msg: String?) {
        if (!msg.isNullOrBlank()) OpalLogStore.i("ADB", msg)
        l?.let { mainHandler.post { it.onStep(msg) } }
    }
    private fun postResult(l: ProgressListener?, ok: Boolean, msg: String?) {
        if (!msg.isNullOrBlank()) {
            if (ok) OpalLogStore.i("ADB", "Result OK: $msg") else OpalLogStore.w("ADB", "Result FAIL: $msg")
        }
        l?.let { mainHandler.post { it.onResult(ok, msg) } }
    }
}
