package io.github.lengsukq.opaldesk.service

import io.github.lengsukq.opaldesk.DesktopSessionPolicy
import io.github.lengsukq.opaldesk.prefs.OpalLocalePolicy
import io.github.lengsukq.opaldesk.protocol.CompositorScene
import io.github.lengsukq.opaldesk.protocol.DaemonStatus
import io.github.lengsukq.opaldesk.protocol.RemoteStreamStatus

/**
 * Pure JVM-testable policy rules for cold-launch auto-entering DeX mode and
 * resolving Android Quick Settings Tile states/subtitles without Android framework dependencies.
 */
object QuickEntryPolicy {
    const val EXISTING_DAEMON_WAIT_BUDGET_MS = 1500L
    const val SILENT_BOOTSTRAP_WAIT_BUDGET_MS = 5000L

    data class AutoEnterDexInput(
        val autoEnterEnabled: Boolean,
        val isColdLaunch: Boolean,
        val launchedFromDesktop: Boolean,
        val bypassAutoEnter: Boolean,
        val userManuallyCancelled: Boolean,
        val userStopping: Boolean,
        val engineConnected: Boolean,
        val remoteCastConnected: Boolean,
        val physicalExternalActive: Boolean,
        val hasPendingPairing: Boolean,
    )

    enum class AutoEnterDecision {
        ENTER_DEX,
        WAIT_FOR_ENGINE,
        STAY_ON_CONSOLE,
    }

    enum class QuickTileVisualState {
        ACTIVE,
        INACTIVE,
        UNAVAILABLE,
    }

    data class QuickTileSpec(
        val state: QuickTileVisualState,
        val subtitle: String,
    )

    fun evaluateAutoEnterDex(input: AutoEnterDexInput): AutoEnterDecision {
        if (!input.autoEnterEnabled ||
            !input.isColdLaunch ||
            input.launchedFromDesktop ||
            input.bypassAutoEnter ||
            input.userManuallyCancelled ||
            input.userStopping ||
            !DesktopSessionPolicy.canEnterLocal(DesktopSessionPolicy.resolve(
                remoteConnected = input.remoteCastConnected, remoteDesktop = true,
                moonlightActive = false, physicalActive = input.physicalExternalActive, wireless = false,
            )) ||
            input.hasPendingPairing
        ) {
            return AutoEnterDecision.STAY_ON_CONSOLE
        }
        return if (input.engineConnected) {
            AutoEnterDecision.ENTER_DEX
        } else {
            AutoEnterDecision.WAIT_FOR_ENGINE
        }
    }

    fun computeStartupWaitBudgetMs(
        autoShizukuCandidate: Boolean,
        autoRootCandidate: Boolean,
    ): Long = if (autoShizukuCandidate || autoRootCandidate) {
        SILENT_BOOTSTRAP_WAIT_BUDGET_MS
    } else {
        EXISTING_DAEMON_WAIT_BUDGET_MS
    }

    fun resolveEnterDexTileState(
        status: DaemonStatus,
        scene: CompositorScene,
        remote: RemoteStreamStatus,
        physicalExternalActive: Boolean = false,
    ): QuickTileSpec {
        if (!status.connected) {
            return QuickTileSpec(
                QuickTileVisualState.INACTIVE,
                OpalLocalePolicy.pick(vi = "Chưa kích hoạt · Chạm để bật", en = "Inactive · Tap to activate"),
            )
        }
        if (!DesktopSessionPolicy.canEnterLocal(DesktopSessionPolicy.resolve(
                remote.connected, remote.hasActiveDesktopCast, remote.moonlightActive,
                physicalExternalActive, wireless = false,
            ))) {
            return QuickTileSpec(
                QuickTileVisualState.UNAVAILABLE,
                OpalLocalePolicy.pick(vi = "Đang khóa do truyền màn hình", en = "Locked by active cast"),
            )
        }
        val winCount = scene.windows.size
        val subtitle = if (winCount > 0) {
            OpalLocalePolicy.pick(
                vi = "$winCount cửa sổ",
                en = if (winCount == 1) "1 window" else "$winCount windows",
            )
        } else {
            OpalLocalePolicy.pick(vi = "Động cơ sẵn sàng", en = "Engine ready")
        }
        return QuickTileSpec(QuickTileVisualState.ACTIVE, subtitle)
    }

    fun resolveHostScreenTileState(status: DaemonStatus): QuickTileSpec {
        if (!status.connected) {
            return QuickTileSpec(
                QuickTileVisualState.INACTIVE,
                OpalLocalePolicy.pick(vi = "Chưa kích hoạt", en = "Engine inactive"),
            )
        }
        return if (status.hostScreenOff) {
            QuickTileSpec(
                QuickTileVisualState.ACTIVE,
                OpalLocalePolicy.pick(vi = "Đã tắt màn hình", en = "Screen off"),
            )
        } else {
            QuickTileSpec(
                QuickTileVisualState.INACTIVE,
                OpalLocalePolicy.pick(vi = "Màn hình đang bật", en = "Screen on"),
            )
        }
    }

    fun resolveWifiShareTileState(
        status: DaemonStatus,
        remote: RemoteStreamStatus,
        isReceivingPeerCast: Boolean,
    ): QuickTileSpec {
        if (!status.connected) {
            return QuickTileSpec(
                QuickTileVisualState.INACTIVE,
                OpalLocalePolicy.pick(vi = "Chưa kích hoạt", en = "Engine inactive"),
            )
        }
        if (isReceivingPeerCast) {
            return QuickTileSpec(
                QuickTileVisualState.UNAVAILABLE,
                OpalLocalePolicy.pick(vi = "Đang nhận truyền hình", en = "Receiving cast"),
            )
        }
        if (!remote.wifiEnabled) {
            return QuickTileSpec(
                QuickTileVisualState.INACTIVE,
                OpalLocalePolicy.pick(vi = "Đang tắt", en = "Off"),
            )
        }
        val port = if (remote.wifiPort > 0) remote.wifiPort else 19878
        val subtitle = if (remote.lanIp.isNotEmpty()) {
            "${remote.lanIp}:$port"
        } else {
            OpalLocalePolicy.pick(vi = "Dịch vụ đang chạy", en = "Service active")
        }
        return QuickTileSpec(QuickTileVisualState.ACTIVE, subtitle)
    }
}
