package io.github.lengsukq.opaldesk

import android.app.RemoteInput
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.Toast
import io.github.lengsukq.opaldesk.diagnostics.OpalLogStore
import io.github.lengsukq.opaldesk.service.DisplayLaunchHelper

/**
 * Handles inline 6-digit Wireless Debugging pairing code input from the notification shade,
 * allowing users to pair without dismissing Android's pairing code popup.
 */
class AdbPairingReceiver : BroadcastReceiver() {
    companion object {
        private const val TAG = "ExtAdbPairingRx"
    }

    override fun onReceive(context: Context?, intent: Intent?) {
        if (context == null || intent == null) return
        if (AdbBootstrap.ACTION_PAIR_REPLY != intent.action) return

        val input = RemoteInput.getResultsFromIntent(intent) ?: return
        val text = input.getCharSequence(AdbBootstrap.KEY_PAIR_INPUT)?.toString()?.trim().orEmpty()
        if (text.isEmpty()) {
            AdbBootstrap.showPairingNotification(
                context,
                io.github.lengsukq.opaldesk.prefs.OpalLocalePolicy.pick(
                    context,
                    vi = "Chưa nhập mã ghép nối, vui lòng nhập lại 6 chữ số",
                    en = "No pairing code entered; please enter the 6-digit code",
                ),
            )
            return
        }

        val appCtx = context.applicationContext
        OpalLogStore.init(appCtx)
        OpalLogStore.i("ADB", "Notification pairing reply received (len=${text.length})")
        // Keep app process alive via ForegroundService instead of holding PendingResult >10s (ANR)
        BridgeService.ensureStarted(appCtx)
        AdbBootstrap.showPairingNotification(
            appCtx,
            io.github.lengsukq.opaldesk.prefs.OpalLocalePolicy.pick(
                appCtx,
                vi = "Đang xác minh mã ghép nối và khởi động ZDesk…",
                en = "Verifying pairing code and starting ZDesk…",
            ),
        )
        AdbBootstrap.pairFromNotificationAsync(appCtx, text, object : AdbBootstrap.ProgressListener {
            override fun onStep(message: String?) {
                AdbBootstrap.showPairingNotification(appCtx, message)
            }

            override fun onResult(success: Boolean, message: String?) {
                Toast.makeText(appCtx, message.orEmpty(), Toast.LENGTH_LONG).show()
                if (!success) {
                    AdbBootstrap.showPairingNotification(appCtx, message)
                    return
                }
                Thread({
                    val connected = BridgeClient.getStatus().connected
                    Handler(Looper.getMainLooper()).post {
                        if (connected) {
                            AdbBootstrap.cancelPairingNotification(appCtx)
                            val launch = Intent(appCtx, MainActivity::class.java).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                            }
                            if (!DisplayLaunchHelper.launchOnDisplay0(appCtx, launch)) {
                                Log.w(TAG, "Failed to bring MainActivity to front on Display 0 after pairing")
                            }
                        } else {
                            AdbBootstrap.showPairingNotification(appCtx, message)
                        }
                    }
                }, "ExtPairCheck").start()
            }
        })
    }
}
