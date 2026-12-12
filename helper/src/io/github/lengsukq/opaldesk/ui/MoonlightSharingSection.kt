package io.github.lengsukq.opaldesk.ui

import android.widget.Toast
import android.view.Display
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.lengsukq.opaldesk.BridgeClient
import io.github.lengsukq.opaldesk.MoonlightHostState
import io.github.lengsukq.opaldesk.readMoonlightHostState
import io.github.lengsukq.opaldesk.moonlightCommand
import io.github.lengsukq.opaldesk.cast.OpalPeerCastMutex
import io.github.lengsukq.opaldesk.prefs.OpalLocalePolicy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The Android device sends only. This entry is hidden in non-preview distributions. */
@Composable
internal fun MoonlightSharingSection(connected: Boolean, isZh: Boolean, showDiagnostics: Boolean = true) {
    val ctx = LocalContext.current
    val onPhone = LocalView.current.display?.displayId == Display.DEFAULT_DISPLAY
    val scope = rememberCoroutineScope()
    var state by remember { mutableStateOf(MoonlightHostState()) }
    var busy by remember { mutableStateOf(false) }
    val role by OpalPeerCastMutex.roleFlow.collectAsState()
    LaunchedEffect(connected) {
        if (!connected) { state = MoonlightHostState(); return@LaunchedEffect }
        while (true) {
            val latest = withContext(Dispatchers.IO) { BridgeClient.readMoonlightHostState() }
            if (!busy) state = latest
            delay(if (latest.enabled) 1000 else 3000)
        }
    }
    if (!state.available) return
    fun command(op: Int, id: String = "", pin: String = "") {
        if (busy) return
        busy = true
        scope.launch {
            try {
                val result = withContext(Dispatchers.IO) { BridgeClient.moonlightCommand(op, id, pin) }
                state = withContext(Dispatchers.IO) { BridgeClient.readMoonlightHostState() }
                if (result.isNotEmpty()) {
                    val message = when (result) {
                        "lan_unavailable" -> OpalLocalePolicy.pick(ctx, vi = "Hãy kết nối Wi-Fi hoặc mạng LAN", en = "Connect to a local Wi-Fi or Ethernet network")
                        "expired" -> OpalLocalePolicy.pick(ctx, vi = "Yêu cầu ghép nối đã hết hạn, vui lòng thử lại", en = "Pairing expired; try again")
                        else -> OpalLocalePolicy.pick(ctx, vi = "Thao tác thất bại, hãy kiểm tra động cơ, LAN và nhật ký", en = "Operation failed; check engine, LAN and logs")
                    }
                    Toast.makeText(ctx, message, Toast.LENGTH_LONG).show()
                }
            } finally { busy = false }
        }
    }
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
            .background(OpalPalette.ChipFill).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OpalSwitchRow(
            title = OpalLocalePolicy.pick(ctx, vi = "Phát qua Moonlight (Thử nghiệm)", en = "Moonlight streaming (experimental)"),
            subtitle = OpalLocalePolicy.pick(ctx, vi = "Phát Bàn làm việc ZDesk này tới máy khách Moonlight trong mạng LAN", en = "Send this ZDesk desktop to Moonlight clients on the LAN"),
            checked = state.enabled,
            enabled = connected && onPhone && !busy && (!role.isReceiving || state.enabled),
            onCheckedChange = { enabled -> if (!enabled || !OpalPeerCastMutex.isReceivingActive) command(if (enabled) 1 else 2) },
        )
        if (!onPhone) OpalText(
            text = OpalLocalePolicy.pick(ctx, vi = "Hãy bật dịch vụ và phê duyệt ghép nối trên màn hình điện thoại.", en = "Enable and approve pairing on the phone screen."),
            fontSize = 11.sp,
            color = OpalPalette.TextMuted,
        )
        if (state.enabled) {
            OpalText(
                text = if (state.playing) {
                    OpalLocalePolicy.pick(ctx, vi = "Đang phát", en = "Streaming")
                } else if (state.active) {
                    OpalLocalePolicy.pick(ctx, vi = "Đang khởi tạo phiên Bàn làm việc", en = "Starting desktop session")
                } else {
                    OpalLocalePolicy.pick(ctx, vi = "Đang chờ kết nối Moonlight", en = "Waiting for Moonlight")
                },
                fontSize = 12.sp,
                color = OpalPalette.TextSecondary,
            )
            OpalText(text = state.address, fontSize = 15.sp)
            if (showDiagnostics) state.stats?.let { s ->
                if (s.width > 0 && s.height > 0) OpalText(
                    text = "${s.width}×${s.height} @ ${s.fps} Hz · ${s.dpi} DPI",
                    fontSize = 12.sp,
                    color = OpalPalette.TextSecondary,
                )
                OpalText(
                    text = OpalLocalePolicy.pick(
                        ctx,
                        vi = "Gửi TB ${s.avgFps.toInt()} FPS · ${s.wireKbps.toInt()} kbps · Mục tiêu mã hóa ${s.encoderKbps} kbps",
                        en = "Avg sent ${s.avgFps.toInt()} FPS · ${s.wireKbps.toInt()} kbps · Encoder target ${s.encoderKbps} kbps",
                    ),
                    fontSize = 11.sp,
                    color = OpalPalette.TextMuted,
                )
                OpalText(
                    text = OpalLocalePolicy.pick(
                        ctx,
                        vi = "Codec ${s.audioBackend} · Khóa Wi-Fi ${if (s.wifiLatencyLockHeld) "Đang giữ" else "Không"} · Đồng hồ HW ${s.audioCaptureClockPpm}ppm (${s.audioCaptureClockObservations})",
                        en = "Codec ${s.audioBackend} · Wi-Fi lock ${s.wifiLatencyLockHeld} · HW clock ${s.audioCaptureClockPpm}ppm (${s.audioCaptureClockObservations})",
                    ),
                    fontSize = 11.sp,
                    color = OpalPalette.TextMuted,
                )
                OpalText(
                    text = OpalLocalePolicy.pick(
                        ctx,
                        vi = "Thu tối đa ${s.audioCaptureMaxUs}μs · Mã hóa TB ${s.audioEncodeAvgUs}μs · Gửi TB/Max ${s.audioWireAvgUs}/${s.audioWireMaxUs}μs · Hàng đợi Max ${s.audioQueueMaxUs}μs",
                        en = "Capture max ${s.audioCaptureMaxUs}us · Encode avg ${s.audioEncodeAvgUs}us · Wire avg/max ${s.audioWireAvgUs}/${s.audioWireMaxUs}us · Queue max ${s.audioQueueMaxUs}us",
                    ),
                    fontSize = 11.sp,
                    color = OpalPalette.TextMuted,
                )
                OpalText(
                    text = OpalLocalePolicy.pick(
                        ctx,
                        vi = "Âm thanh ${s.audioPacketsPerSecond.toInt()} gói/s · Khoảng cách Max ${s.audioMaxSendGapMs}ms · Mã hóa Max ${s.audioMaxEncodeMs}ms",
                        en = "Audio ${s.audioPacketsPerSecond.toInt()} packets/s · Max gap ${s.audioMaxSendGapMs}ms · Max encode ${s.audioMaxEncodeMs}ms",
                    ),
                    fontSize = 11.sp,
                    color = OpalPalette.TextMuted,
                )
                OpalText(
                    text = OpalLocalePolicy.pick(
                        ctx,
                        vi = "Đệm mã hóa ${s.audioEncodedBufferedMs}ms · Thiếu đệm ${s.audioEncoderStarvations} · Chỉnh đồng hồ ${s.audioClockCorrectedSamples} mẫu",
                        en = "Encoded buffer ${s.audioEncodedBufferedMs}ms · Encoder starvation ${s.audioEncoderStarvations} · Clock correction ${s.audioClockCorrectedSamples} samples",
                    ),
                    fontSize = 11.sp,
                    color = OpalPalette.TextMuted,
                )
                OpalText(
                    text = OpalLocalePolicy.pick(
                        ctx,
                        vi = "Độ trễ âm thanh >10/20/40ms: ${s.audioGapsOver10Ms}/${s.audioGapsOver20Ms}/${s.audioGapsOver40Ms}",
                        en = "Audio gaps >10/20/40ms: ${s.audioGapsOver10Ms}/${s.audioGapsOver20Ms}/${s.audioGapsOver40Ms}",
                    ),
                    fontSize = 11.sp,
                    color = OpalPalette.TextMuted,
                )
                OpalText(
                    text = OpalLocalePolicy.pick(
                        ctx,
                        vi = "Đệm âm thanh ${s.audioBufferedMs}ms · Thiếu ${s.audioUnderflows} · Trễ ${s.audioLatePackets} · Rớt ${s.audioDroppedFrames} · Lặng ${s.audioSilentFrames}",
                        en = "Audio buffer ${s.audioBufferedMs}ms · Underruns ${s.audioUnderflows} · Late ${s.audioLatePackets} · Dropped ${s.audioDroppedFrames} · Silent ${s.audioSilentFrames}",
                    ),
                    fontSize = 11.sp,
                    color = OpalPalette.TextMuted,
                )
                OpalText(
                    text = OpalLocalePolicy.pick(
                        ctx,
                        vi = "Khung rớt ${s.droppedFrames} · Báo cáo FEC ${s.fecReports} · ${if (s.audioCaptureActive) "Thu âm thanh" else "Chế độ im lặng"}",
                        en = "Dropped ${s.droppedFrames} · FEC reports ${s.fecReports} · ${if (s.audioCaptureActive) "Audio capture" else "Silent fallback"}",
                    ),
                    fontSize = 11.sp,
                    color = OpalPalette.TextMuted,
                )
            }
            OpalText(
                text = OpalLocalePolicy.pick(
                    ctx,
                    vi = "Thêm IP này trong Moonlight và chọn ZDesk. Lần đầu kết nối, nhập mã PIN 4 chữ số từ máy khách trên điện thoại.",
                    en = "Add this IP in Moonlight and select ZDesk. Enter the client's four-digit PIN on the phone.",
                ),
                fontSize = 11.sp,
                color = OpalPalette.TextMuted,
            )
            if (!state.discovered) OpalText(
                text = OpalLocalePolicy.pick(ctx, vi = "Tự động tìm chưa sẵn sàng; có thể thêm IP thủ công.", en = "Discovery unavailable; add IP manually."),
                fontSize = 11.sp,
                color = OpalPalette.TextMuted,
            )
            OpalText(
                text = OpalLocalePolicy.pick(
                    ctx,
                    vi = "Bản thử nghiệm: độ phân giải và codec phụ thuộc thiết bị. Hình ảnh, âm thanh và điều khiển đều được mã hóa; chỉ dùng trên mạng LAN tin cậy.",
                    en = "Preview: resolution and codec depend on device capabilities. Encrypted video, audio and control; use trusted LANs.",
                ),
                fontSize = 11.sp,
                color = OpalPalette.TextMuted,
            )
            if (state.active && onPhone) OpalButton(
                label = OpalLocalePolicy.pick(ctx, vi = "Ngắt phiên", en = "Disconnect"),
                enabled = !busy,
                compact = true,
                filled = false,
                onClick = { command(5) },
            )
            state.pending?.let { request ->
                var pin by remember(request.id) { mutableStateOf("") }
                OpalText(
                    text = OpalLocalePolicy.pick(ctx, vi = "Yêu cầu ghép nối · ${request.peer}", en = "Pairing request · ${request.peer}"),
                    fontSize = 13.sp,
                )
                OpalText(text = request.fingerprint.take(16), fontSize = 11.sp, color = OpalPalette.TextMuted)
                if (onPhone) {
                    OpalTextInput(
                        value = pin,
                        onValueChange = { pin = it.filter { c -> c in '0'..'9' }.take(4) },
                        placeholder = OpalLocalePolicy.pick(ctx, vi = "Nhập mã PIN 4 số từ Moonlight", en = "Moonlight 4-digit PIN"),
                        modifier = Modifier.fillMaxWidth(),
                        password = true,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OpalButton(
                            label = OpalLocalePolicy.pick(ctx, vi = "Từ chối", en = "Reject"),
                            compact = true,
                            filled = false,
                            enabled = !busy,
                            onClick = { pin = ""; command(4, request.id) },
                        )
                        OpalButton(
                            label = OpalLocalePolicy.pick(ctx, vi = "Ghép & tin cậy", en = "Pair & trust"),
                            compact = true,
                            enabled = pin.length == 4 && !busy,
                            onClick = { val code = pin; pin = ""; command(3, request.id, code) },
                        )
                    }
                }
            }
            if (state.pins.isNotEmpty()) {
                OpalText(
                    text = OpalLocalePolicy.pick(ctx, vi = "Thiết bị tin cậy", en = "Trusted clients"),
                    fontSize = 12.sp,
                    color = OpalPalette.TextSecondary,
                )
                state.pins.forEach { fingerprint ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        OpalText(text = fingerprint.take(16), fontSize = 12.sp)
                        if (onPhone) OpalButton(
                            label = OpalLocalePolicy.pick(ctx, vi = "Thu hồi", en = "Revoke"),
                            compact = true,
                            filled = false,
                            enabled = !busy,
                            onClick = { command(6, fingerprint) },
                        )
                    }
                }
            }
        }
    }
}
