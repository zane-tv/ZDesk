package io.github.lengsukq.opaldesk.adb

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.RemoteInput
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import io.github.lengsukq.opaldesk.AdbBootstrap
import io.github.lengsukq.opaldesk.AdbPairingReceiver
import io.github.lengsukq.opaldesk.MainActivity
import io.github.lengsukq.opaldesk.prefs.OpalLocalePolicy

/**
 * Manages the inline RemoteInput notification allowing users to submit the 6-digit Wireless Debugging
 * pairing code from the notification shade without dismissing Android's pairing code popup.
 */
internal object AdbPairingNotifier {
    const val ACTION_PAIR_REPLY = "io.github.lengsukq.opaldesk.ACTION_PAIR_REPLY"
    const val KEY_PAIR_INPUT = "pair_input"

    private const val PAIR_CHANNEL_ID = "opaldesk_adb_pair"
    private const val PAIR_NOTIF_ID = 3901

    @Volatile
    var isShowing: Boolean = false
        private set

    fun show(ctx: Context, statusText: String?, discoveryState: AdbBootstrap.DiscoveryState) {
        isShowing = true
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val channel = NotificationChannel(
            PAIR_CHANNEL_ID,
            OpalLocalePolicy.pick(ctx, vi = "Ghép nối nhanh Gỡ lỗi không dây", en = "Quick Wireless Debugging Pairing"),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = OpalLocalePolicy.pick(
                ctx,
                vi = "Nhập trực tiếp mã ghép nối 6 chữ số từ thanh thông báo để kích hoạt",
                en = "Enter the 6-digit pairing code directly from the notification shade",
            )
        }
        nm.createNotificationChannel(channel)

        val remoteInput = RemoteInput.Builder(KEY_PAIR_INPUT)
            .setLabel(
                OpalLocalePolicy.pick(
                    ctx,
                    vi = "Nhập mã 6 số (hoặc mã:cổng)",
                    en = "Enter 6-digit code (or code:port)",
                ),
            )
            .build()
        val replyIntent = Intent(ctx, AdbPairingReceiver::class.java).apply { action = ACTION_PAIR_REPLY }
        val mutFlag = if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0
        val replyPi = PendingIntent.getBroadcast(
            ctx,
            2001,
            replyIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or mutFlag,
        )
        val replyAction = Notification.Action.Builder(
            Icon.createWithResource(ctx, android.R.drawable.ic_menu_send),
            OpalLocalePolicy.pick(ctx, vi = "Nhập mã ghép nối", en = "Enter Pairing Code"),
            replyPi,
        ).addRemoteInput(remoteInput).build()

        val openIntent = Intent(ctx, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        val openPi = PendingIntent.getActivity(
            ctx,
            2002,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val body = when {
            !statusText.isNullOrEmpty() -> statusText
            discoveryState.pairingPort > 0 -> OpalLocalePolicy.pick(
                ctx,
                vi = "Đã phát hiện cổng ghép nối ${discoveryState.pairingPort}. Kéo xuống và nhấn \"Nhập mã ghép nối\" để nhập 6 chữ số",
                en = "Found pairing port ${discoveryState.pairingPort}. Expand and tap \"Enter Pairing Code\" to enter the 6-digit code",
            )
            else -> OpalLocalePolicy.pick(
                ctx,
                vi = "Mở \"Ghép nối thiết bị bằng mã\" trong hệ thống, rồi nhấn \"Nhập mã ghép nối\" bên dưới (dạng: mã hoặc mã:cổng)",
                en = "Open system \"Pair device with pairing code\", then tap \"Enter Pairing Code\" below (format: code or code:port)",
            )
        }

        val notif = Notification.Builder(ctx, PAIR_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.stat_sys_data_bluetooth)
            .setContentTitle(OpalLocalePolicy.pick(ctx, vi = "Trợ lý ghép nối Gỡ lỗi không dây ZDesk", en = "ZDesk Wireless Debugging Pairing Helper"))
            .setContentText(body)
            .setStyle(Notification.BigTextStyle().bigText(body))
            .setContentIntent(openPi)
            .addAction(replyAction)
            .setOnlyAlertOnce(true)
            .setAutoCancel(false)
            .build()

        nm.notify(PAIR_NOTIF_ID, notif)
    }

    fun cancel(ctx: Context?) {
        isShowing = false
        val nm = ctx?.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        nm?.cancel(PAIR_NOTIF_ID)
    }
}
