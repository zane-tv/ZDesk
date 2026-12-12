package io.github.lengsukq.opaldesk.web

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import io.github.lengsukq.opaldesk.AdbBootstrap
import io.github.lengsukq.opaldesk.BridgeClient
import io.github.lengsukq.opaldesk.MainActivity
import io.github.lengsukq.opaldesk.R
import io.github.lengsukq.opaldesk.adb.AdbProcessRunner
import io.github.lengsukq.opaldesk.adb.ShizukuBootstrap
import io.github.lengsukq.opaldesk.cast.OpalPeerDiscovery
import io.github.lengsukq.opaldesk.diagnostics.OpalLogStore
import io.github.lengsukq.opaldesk.prefs.OpalLocalePolicy
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Opt-in, short-lived (5 min auto-expire) foreground service that exposes a TLS + WebSocket
 * LAN activation bridge (`:19879`) for the GitHub Pages Web Receiver (`https://zane-tv.github.io/ZDesk/cast/`).
 *
 * Security invariants:
 * - OFF by default; starts only on explicit user action and auto-stops after timeout or activation handover.
 * - Protected by a 6-digit one-time session code ([WebActivationPolicy.SessionCodeGate]) + strict Origin allowlist.
 * - Never accepts arbitrary remote hosts or shell commands: all ADB operations strictly target this device via
 *   [AdbBootstrap] and [AdbProcessRunner.isAllowedLocalHost].
 */
class WebActivationService : Service(), MiniWebSocketServer.Listener {
    data class State(
        val running: Boolean = false,
        val lanIp: String = "",
        val port: Int = WebActivationPolicy.DEFAULT_ACTIVATION_PORT,
        val sessionCode: String = "",
        val shortCertFp: String = "",
        val connectedPeers: Int = 0,
        val expiresAtMs: Long = 0L,
        val busy: Boolean = false,
        val lastMessage: String = "",
        val lastError: Boolean = false,
        val pairingPort: Int = 0,
        val connectPort: Int = 0,
    ) {
        val activationUrl: String
            get() = if (running && lanIp.isNotEmpty() && port > 0 && sessionCode.isNotEmpty()) {
                WebActivationPolicy.buildWebActivationUrl(lanIp, port, WebActivationPolicy.DEFAULT_CAST_PORT, sessionCode)
            } else {
                ""
            }
    }

    companion object {
        private const val TAG = "OpalWebActSvc"
        private const val CHANNEL_ID = "opaldesk_web_activation"
        private const val NOTIF_ID = 3935
        private const val ACTION_START = "io.github.lengsukq.opaldesk.action.WEB_ACT_START"
        private const val ACTION_STOP = "io.github.lengsukq.opaldesk.action.WEB_ACT_STOP"
        private const val DISCOVERY_POLL_MS = 1000L
        private const val POST_ACTIVATION_GRACE_MS = 5000L

        private val _stateFlow = MutableStateFlow(State())
        val stateFlow: StateFlow<State> = _stateFlow.asStateFlow()

        @Volatile
        var isRunning: Boolean = false
            private set

        fun start(ctx: Context) {
            val appCtx = ctx.applicationContext
            if (!OpalPeerDiscovery.hasLocalNetworkPermission(appCtx)) {
                _stateFlow.value = _stateFlow.value.copy(
                    running = false,
                    lastError = true,
                    lastMessage = OpalLocalePolicy.pick(
                        appCtx,
                        vi = "Android 17 cần cấp quyền \"Mạng cục bộ\" trước khi nhận kết nối trình duyệt trong mạng LAN.",
                        en = "Android 17 requires Local Network permission before accepting LAN browser connections.",
                    ),
                )
                return
            }
            val intent = Intent(appCtx, WebActivationService::class.java).apply { action = ACTION_START }
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    appCtx.startForegroundService(intent)
                } else {
                    appCtx.startService(intent)
                }
            } catch (t: Throwable) {
                OpalLogStore.w(TAG, "Failed to start WebActivationService", t)
            }
        }

        fun stop(ctx: Context) {
            val appCtx = ctx.applicationContext
            try {
                appCtx.stopService(Intent(appCtx, WebActivationService::class.java))
            } catch (_: Throwable) {
            }
        }
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private val ioExec = Executors.newSingleThreadExecutor { r ->
        Thread(r, "OpalWebActIo").apply { isDaemon = true }
    }
    private val codeGate = WebActivationPolicy.SessionCodeGate()
    private val activationBusy = AtomicBoolean(false)

    @Volatile
    private var server: MiniWebSocketServer? = null

    @Volatile
    private var lastPushedDiscoveryKey: String = ""

    @Volatile
    private var autoStopScheduled: Boolean = false

    private val expireRunnable = Runnable {
        OpalLogStore.i(TAG, "WebActivationService auto-expired after 5 minutes")
        stopSelf()
    }

    private val discoveryPollRunnable = object : Runnable {
        override fun run() {
            if (!isRunning) return
            val ds = AdbBootstrap.getDiscoveryState()
            val curIp = AdbProcessRunner.getLocalIpv4()
            val daemonUp = BridgeClient.statusFlow.value.connected
            val key = "$curIp|${ds.pairingPort}|${ds.connectPort}|$daemonUp|${ShizukuBootstrap.isReadyAndGranted()}"
            if (key != lastPushedDiscoveryKey) {
                lastPushedDiscoveryKey = key
                _stateFlow.value = _stateFlow.value.copy(
                    lanIp = curIp,
                    pairingPort = ds.pairingPort,
                    connectPort = ds.connectPort,
                )
                broadcastState()
            }
            mainHandler.postDelayed(this, DISCOVERY_POLL_MS)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        startForegroundBanner(
            OpalLocalePolicy.pick(
                this,
                vi = "Đang khởi động dịch vụ kích hoạt Web LAN…",
                en = "Starting Web LAN activation service…",
            ),
        )
        if (server == null) {
            startActivationServerAsync()
        } else {
            resetAutoExpireTimer()
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        isRunning = false
        mainHandler.removeCallbacks(expireRunnable)
        mainHandler.removeCallbacks(discoveryPollRunnable)
        runCatching { server?.stop() }
        server = null
        AdbBootstrap.stopDiscoveryIfIdle()
        _stateFlow.value = State(running = false)
        super.onDestroy()
    }

    private fun startActivationServerAsync() {
        ioExec.execute {
            try {
                val lanIp = AdbProcessRunner.getLocalIpv4()
                val certFile = File(filesDir, "opaldesk_web_act_tls.p12")
                val devName = Build.MODEL?.trim().orEmpty().ifEmpty { "Android" }
                val identity = LocalTlsCert.loadOrCreate(certFile, devName, lanIp)
                val srv = MiniWebSocketServer(
                    identity = identity,
                    deviceName = devName,
                    lanIpProvider = { AdbProcessRunner.getLocalIpv4() },
                    listener = this,
                )
                val port = srv.start()
                server = srv
                isRunning = true
                autoStopScheduled = false
                val code = codeGate.rotate()
                val expiresAt = System.currentTimeMillis() + WebActivationPolicy.AUTO_EXPIRE_MS
                val ds = AdbBootstrap.getDiscoveryState()

                _stateFlow.value = State(
                    running = true,
                    lanIp = lanIp,
                    port = port,
                    sessionCode = code,
                    shortCertFp = identity.shortFingerprint,
                    connectedPeers = 0,
                    expiresAtMs = expiresAt,
                    busy = false,
                    lastMessage = OpalLocalePolicy.pick(
                        applicationContext,
                        vi = "Dịch vụ kích hoạt LAN đã sẵn sàng. Quét mã QR hoặc mở địa chỉ trên trình duyệt máy tính/máy tính bảng",
                        en = "LAN activation service is ready. Scan the QR code or open the address in a PC/tablet browser",
                    ),
                    lastError = false,
                    pairingPort = ds.pairingPort,
                    connectPort = ds.connectPort,
                )

                mainHandler.post {
                    AdbBootstrap.ensureDiscoveryStarted(applicationContext)
                    startForegroundBanner(
                        OpalLocalePolicy.pick(
                            applicationContext,
                            vi = "Địa chỉ $lanIp:$port · Mã $code (tự tắt sau 5 phút)",
                            en = "Address $lanIp:$port · Code $code (auto-stops in 5 min)",
                        ),
                    )
                    resetAutoExpireTimer()
                    mainHandler.removeCallbacks(discoveryPollRunnable)
                    mainHandler.postDelayed(discoveryPollRunnable, 500L)
                }
                OpalLogStore.i(TAG, "WebActivationService listening on https://$lanIp:$port fp=${identity.shortFingerprint}")
            } catch (t: Throwable) {
                OpalLogStore.e(TAG, "Failed to start WebActivationService", t)
                _stateFlow.value = State(
                    running = false,
                    lastMessage = OpalLocalePolicy.pick(
                        applicationContext,
                        vi = "Khởi động dịch vụ kích hoạt LAN thất bại: ${t.message}",
                        en = "Failed to start LAN activation service: ${t.message}",
                    ),
                    lastError = true,
                )
                mainHandler.post { stopSelf() }
            }
        }
    }

    private fun resetAutoExpireTimer() {
        mainHandler.removeCallbacks(expireRunnable)
        val expiresAt = System.currentTimeMillis() + WebActivationPolicy.AUTO_EXPIRE_MS
        _stateFlow.value = _stateFlow.value.copy(expiresAtMs = expiresAt)
        mainHandler.postDelayed(expireRunnable, WebActivationPolicy.AUTO_EXPIRE_MS)
    }

    // ---- MiniWebSocketServer.Listener ----

    override fun onClientConnected(client: MiniWebSocketServer.WsClient) {
        _stateFlow.value = _stateFlow.value.copy(connectedPeers = _stateFlow.value.connectedPeers + 1)
        val hello = JSONObject().apply {
            put("type", "hello")
            put("deviceName", Build.MODEL?.trim().orEmpty().ifEmpty { "Android" })
            put("requiresAuth", true)
        }
        client.sendText(hello.toString())
    }

    override fun onClientDisconnected(client: MiniWebSocketServer.WsClient) {
        val nextCount = (_stateFlow.value.connectedPeers - 1).coerceAtLeast(0)
        _stateFlow.value = _stateFlow.value.copy(connectedPeers = nextCount)
    }

    override fun onClientTextMessage(client: MiniWebSocketServer.WsClient, text: String) {
        val obj = runCatching { JSONObject(text) }.getOrNull() ?: run {
            sendError(client, OpalLocalePolicy.pick(applicationContext, vi = "Định dạng JSON không hợp lệ", en = "Invalid JSON message format"))
            return
        }
        val type = obj.optString("type", "").trim()
        if (type == "auth") {
            handleAuth(client, obj.optString("sessionCode", ""))
            return
        }
        if (!client.authenticated) {
            sendError(client, OpalLocalePolicy.pick(applicationContext, vi = "Chưa xác thực mã phiên 6 chữ số", en = "6-digit session code not authenticated yet"))
            return
        }

        mainHandler.post { resetAutoExpireTimer() }
        when (type) {
            "ping" -> client.sendText(JSONObject().put("type", "pong").toString())
            "refresh_state" -> client.sendText(buildStateJson())
            "pair_and_start" -> handlePairAndStart(client, obj)
            "direct_connect" -> handleDirectConnect(client, obj)
            "shizuku_activate" -> handleShizukuActivate(client, obj)
            else -> sendError(client, OpalLocalePolicy.pick(applicationContext, vi = "Thao tác không được hỗ trợ: $type", en = "Unsupported action type: $type"))
        }
    }

    private fun handleAuth(client: MiniWebSocketServer.WsClient, candidateCode: String) {
        val res = codeGate.verify(candidateCode)
        if (res.rotated) {
            _stateFlow.value = _stateFlow.value.copy(
                sessionCode = res.newCode,
                lastMessage = OpalLocalePolicy.pick(
                    applicationContext,
                    vi = "Phát hiện nhiều lần nhập sai mã, đã tự động làm mới mã mới",
                    en = "Too many invalid codes; generated a new session code",
                ),
                lastError = true,
            )
            val st = _stateFlow.value
            mainHandler.post {
                startForegroundBanner(
                    OpalLocalePolicy.pick(
                        applicationContext,
                        vi = "Địa chỉ ${st.lanIp}:${st.port} · Mã mới ${res.newCode}",
                        en = "Address ${st.lanIp}:${st.port} · New code ${res.newCode}",
                    ),
                )
            }
        }
        val reply = JSONObject().apply {
            put("type", "auth_result")
            put("ok", res.ok)
            put("rotated", res.rotated)
            put("message", res.message)
        }
        client.sendText(reply.toString())
        if (res.ok) {
            client.authenticated = true
            client.sendText(buildStateJson())
            updateUiStatus(
                OpalLocalePolicy.pick(
                    applicationContext,
                    vi = "Trình duyệt (${client.peerIp}) đã kết nối, đang chờ thao tác kích hoạt",
                    en = "Browser (${client.peerIp}) connected; waiting for activation action",
                ),
                isError = false,
            )
        }
    }

    private fun handlePairAndStart(client: MiniWebSocketServer.WsClient, obj: JSONObject) {
        val ds = AdbBootstrap.getDiscoveryState()
        val pairPort = obj.optInt("pairPort", ds.pairingPort)
        val connectPort = obj.optInt("connectPort", ds.connectPort)
        val pairCode = obj.optString("pairCode", "").trim()
        val autoEnableCast = obj.optBoolean("autoEnableCast", true)

        if (!WebActivationPolicy.isValidPort(pairPort)) {
            sendError(
                client,
                OpalLocalePolicy.pick(
                    applicationContext,
                    vi = "Cổng ghép nối không hợp lệ (1–65535). Hãy mở \"Gỡ lỗi không dây → Ghép nối bằng mã\" trên điện thoại",
                    en = "Invalid pairing port (1–65535). Ensure Wireless Debugging → Pair with pairing code is open on the phone",
                ),
            )
            return
        }
        if (!WebActivationPolicy.isValidSixDigitCode(pairCode)) {
            sendError(
                client,
                OpalLocalePolicy.pick(
                    applicationContext,
                    vi = "Vui lòng nhập mã ghép nối Gỡ lỗi không dây 6 chữ số trên điện thoại",
                    en = "Please enter the 6-digit Wireless Debugging pairing code shown on the phone",
                ),
            )
            return
        }
        if (!activationBusy.compareAndSet(false, true)) {
            sendError(client, OpalLocalePolicy.pick(applicationContext, vi = "Đang thực hiện tác vụ kích hoạt, vui lòng đợi", en = "An activation task is already running; please wait"))
            return
        }
        _stateFlow.value = _stateFlow.value.copy(busy = true)
        val localPairHost = ds.pairingHost.ifEmpty { AdbProcessRunner.getLocalIpv4() }
        val localConnectHost = ds.connectHost.ifEmpty { localPairHost }
        AdbBootstrap.pairAndBootstrapAsync(
            ctx = applicationContext,
            pairHost = localPairHost,
            pairPort = pairPort,
            pairCode = pairCode,
            connectHost = localConnectHost,
            connectPort = if (WebActivationPolicy.isValidPort(connectPort)) connectPort else 0,
            listener = createProgressBridge(autoEnableCast),
        )
    }

    private fun handleDirectConnect(client: MiniWebSocketServer.WsClient, obj: JSONObject) {
        val ds = AdbBootstrap.getDiscoveryState()
        val connectPort = obj.optInt("connectPort", ds.connectPort)
        val autoEnableCast = obj.optBoolean("autoEnableCast", true)

        if (!WebActivationPolicy.isValidPort(connectPort)) {
            sendError(
                client,
                OpalLocalePolicy.pick(
                    applicationContext,
                    vi = "Cổng kết nối không hợp lệ. Hãy bật Gỡ lỗi không dây và nhập cổng hiển thị trên trang chính",
                    en = "Invalid connection port. Enable Wireless Debugging and enter the port shown on its main page",
                ),
            )
            return
        }
        if (!activationBusy.compareAndSet(false, true)) {
            sendError(client, OpalLocalePolicy.pick(applicationContext, vi = "Đang thực hiện tác vụ kích hoạt, vui lòng đợi", en = "An activation task is already running; please wait"))
            return
        }
        _stateFlow.value = _stateFlow.value.copy(busy = true)
        val localHost = ds.connectHost.ifEmpty { AdbProcessRunner.getLocalIpv4() }
        AdbBootstrap.connectAndBootstrapAsync(
            ctx = applicationContext,
            connectHost = localHost,
            connectPort = connectPort,
            listener = createProgressBridge(autoEnableCast),
        )
    }

    private fun handleShizukuActivate(client: MiniWebSocketServer.WsClient, obj: JSONObject) {
        val autoEnableCast = obj.optBoolean("autoEnableCast", true)
        if (!ShizukuBootstrap.isReadyAndGranted()) {
            sendError(
                client,
                OpalLocalePolicy.pick(
                    applicationContext,
                    vi = "Shizuku chưa chạy hoặc chưa cấp quyền cho ZDesk trên điện thoại",
                    en = "Shizuku is not running or ZDesk has not been authorized on the phone",
                ),
            )
            return
        }
        if (!activationBusy.compareAndSet(false, true)) {
            sendError(client, OpalLocalePolicy.pick(applicationContext, vi = "Đang thực hiện tác vụ kích hoạt, vui lòng đợi", en = "An activation task is already running; please wait"))
            return
        }
        _stateFlow.value = _stateFlow.value.copy(busy = true)
        AdbBootstrap.shizukuBootstrapAsync(
            ctx = applicationContext,
            markAutoShizuku = false,
            listener = createProgressBridge(autoEnableCast),
        )
    }

    private fun createProgressBridge(autoEnableCast: Boolean): AdbBootstrap.ProgressListener =
        object : AdbBootstrap.ProgressListener {
            override fun onStep(message: String?) {
                val msg = message.orEmpty()
                updateUiStatus(msg, isError = false)
                broadcastJson(
                    JSONObject().apply {
                        put("type", "progress")
                        put("message", msg)
                    },
                )
            }

            override fun onResult(success: Boolean, message: String?) {
                activationBusy.set(false)
                val msg = message.orEmpty()
                _stateFlow.value = _stateFlow.value.copy(busy = false, lastMessage = msg, lastError = !success)
                val daemonUp = BridgeClient.statusFlow.value.connected
                broadcastJson(
                    JSONObject().apply {
                        put("type", "result")
                        put("ok", success)
                        put("daemonConnected", daemonUp)
                        put("message", msg)
                    },
                )
                broadcastState()
                if (success && daemonUp && autoEnableCast) {
                    enableWifiCastAndHandover()
                }
            }
        }

    private fun enableWifiCastAndHandover() {
        broadcastJson(
            JSONObject().apply {
                put("type", "progress")
                put(
                    "message",
                    OpalLocalePolicy.pick(
                        applicationContext,
                        vi = "Động cơ đã kích hoạt! Đang tự động bật dịch vụ truyền không dây (:19878)…",
                        en = "Engine activated! Starting wireless cast service (:19878)…",
                    ),
                )
            },
        )
        BridgeClient.setWifiStreamEnabledAsync(true, WebActivationPolicy.DEFAULT_CAST_PORT) {
            val remote = BridgeClient.remoteStatusFlow.value
            val lanIp = remote.lanIp.ifEmpty { AdbProcessRunner.getLocalIpv4() }
            val castPort = if (remote.wifiPort > 0) remote.wifiPort else WebActivationPolicy.DEFAULT_CAST_PORT
            OpalPeerDiscovery.syncAdvertise(applicationContext, remote.wifiEnabled, castPort, remote.shortCertFingerprint)
            broadcastJson(
                JSONObject().apply {
                    put("type", "ready_for_cast")
                    put("ok", remote.wifiEnabled)
                    put("host", lanIp)
                    put("castPort", castPort)
                    put("shortCertFp", remote.shortCertFingerprint)
                    put(
                        "message",
                        if (remote.wifiEnabled) {
                            OpalLocalePolicy.pick(
                                applicationContext,
                                vi = "Dịch vụ truyền không dây đã sẵn sàng, đang chuyển sang Web Cast",
                                en = "Wireless cast is ready; switching to Web Cast",
                            )
                        } else {
                            OpalLocalePolicy.pick(
                                applicationContext,
                                vi = "Động cơ đã kích hoạt; hãy bật chia sẻ không dây thủ công trên điện thoại",
                                en = "Engine activated; please enable wireless sharing manually on the phone",
                            )
                        },
                    )
                },
            )
            if (remote.wifiEnabled && !autoStopScheduled) {
                autoStopScheduled = true
                mainHandler.postDelayed({ stopSelf() }, POST_ACTIVATION_GRACE_MS)
            }
        }
    }

    private fun buildStateJson(): String {
        val ds = AdbBootstrap.getDiscoveryState()
        val lanIp = AdbProcessRunner.getLocalIpv4()
        val remote = BridgeClient.remoteStatusFlow.value
        val daemonUp = BridgeClient.statusFlow.value.connected
        return JSONObject().apply {
            put("type", "state")
            put("deviceName", Build.MODEL?.trim().orEmpty().ifEmpty { "Android" })
            put("lanIp", lanIp)
            put("daemonConnected", daemonUp)
            put("wifiCastEnabled", remote.wifiEnabled)
            put("castPort", if (remote.wifiPort > 0) remote.wifiPort else WebActivationPolicy.DEFAULT_CAST_PORT)
            put("nativeAdbAvailable", AdbBootstrap.isNativeAdbAvailable(applicationContext))
            put("shizukuAlive", ShizukuBootstrap.isBinderAlive())
            put("shizukuGranted", ShizukuBootstrap.isReadyAndGranted())
            put("busy", activationBusy.get())
            put(
                "discovery",
                JSONObject().apply {
                    put("pairingPort", ds.pairingPort)
                    put("connectPort", ds.connectPort)
                },
            )
            put("pcAdbCmd", AdbBootstrap.buildPcAdbCommand())
        }.toString()
    }

    private fun broadcastState() {
        ioExec.execute {
            server?.broadcastAuthenticated(buildStateJson())
        }
    }

    private fun broadcastJson(obj: JSONObject) {
        val payload = obj.toString()
        ioExec.execute {
            server?.broadcastAuthenticated(payload)
        }
    }

    private fun sendError(client: MiniWebSocketServer.WsClient, message: String) {
        val payload = JSONObject().apply {
            put("type", "error")
            put("message", message)
        }.toString()
        ioExec.execute {
            client.sendText(payload)
        }
    }

    private fun updateUiStatus(msg: String, isError: Boolean) {
        _stateFlow.value = _stateFlow.value.copy(lastMessage = msg, lastError = isError)
    }

    private fun startForegroundBanner(contentText: String) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        nm?.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                OpalLocalePolicy.pick(this, vi = "Dịch vụ kích hoạt Web LAN", en = "Web LAN Activation Service"),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = OpalLocalePolicy.pick(
                    this@WebActivationService,
                    vi = "Cầu kích hoạt mạng LAN tạm thời (tự tắt sau 5 phút)",
                    en = "Temporary LAN activation bridge (auto-stops after 5 minutes)",
                )
            },
        )
        val openPi = PendingIntent.getActivity(
            this,
            3931,
            Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val stopPi = PendingIntent.getService(
            this,
            3932,
            Intent(this, WebActivationService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notif = Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_opaldesk)
            .setContentTitle(
                OpalLocalePolicy.pick(
                    this,
                    vi = "Kích hoạt ZDesk qua Web LAN đang chạy",
                    en = "ZDesk Web LAN Activation Running",
                ),
            )
            .setContentText(contentText)
            .setContentIntent(openPi)
            .setOngoing(true)
            .addAction(
                Notification.Action.Builder(
                    null,
                    OpalLocalePolicy.pick(this, vi = "Dừng dịch vụ", en = "Stop Service"),
                    stopPi,
                ).build(),
            )
            .build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIF_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIF_ID, notif)
        }
    }
}
