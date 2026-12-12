package io.github.lengsukq.opaldesk.ui

import android.content.Context
import android.view.inputmethod.InputMethodManager
import io.github.lengsukq.opaldesk.prefs.OpalLocalePolicy
import io.github.lengsukq.opaldesk.protocol.BridgeProtocol

/** Display-ready entry for an enabled (or previously locked) Android input method. */
data class DexImeOption(
    val id: String,
    val label: String,
    val packageName: String,
    val enabledInSystem: Boolean = true,
    val isBuiltInBridge: Boolean = false,
)

/**
 * Pure JVM-testable helpers for merging system-enumerated IMEs with daemon-reported IME IDs,
 * resolving display labels, and formatting user-facing status badges.
 */
object DexImeCatalog {
    val BUILT_IN_BRIDGE_LABEL: String
        get() = OpalLocalePolicy.pick(vi = "Kênh nhập trực tiếp ZDesk", en = "ZDesk Direct Input Bridge")

    fun isBuiltInBridgeIme(imeId: String): Boolean =
        imeId.trim() == BridgeProtocol.OPALDESK_BRIDGE_IME_ID

    fun isWeTypeIme(imeId: String): Boolean {
        val pkg = extractPackageName(imeId)
        return pkg == "com.tencent.wetype"
    }

    fun mergeOptions(
        localOptions: List<DexImeOption>,
        daemonEnabledIds: List<String>,
        lockedImeId: String,
        currentSystemImeId: String,
    ): List<DexImeOption> {
        val byId = LinkedHashMap<String, DexImeOption>()
        localOptions.forEach { opt ->
            val id = opt.id.trim()
            if (id.isNotEmpty() && !BridgeProtocol.isManagedOpalImeId(id)) {
                byId[id] = opt.copy(
                    id = id,
                    enabledInSystem = true,
                    isBuiltInBridge = false,
                )
            }
        }
        daemonEnabledIds.forEach { rawId ->
            val id = rawId.trim()
            if (id.isNotEmpty() && !BridgeProtocol.isManagedOpalImeId(id) && !byId.containsKey(id)) {
                byId[id] = DexImeOption(
                    id = id,
                    label = fallbackLabelForImeId(id),
                    packageName = extractPackageName(id),
                    enabledInSystem = true,
                )
            }
        }
        val cleanCur = currentSystemImeId.trim()
        if (cleanCur.isNotEmpty() && !BridgeProtocol.isManagedOpalImeId(cleanCur) && !byId.containsKey(cleanCur)) {
            byId[cleanCur] = DexImeOption(
                id = cleanCur,
                label = fallbackLabelForImeId(cleanCur),
                packageName = extractPackageName(cleanCur),
                enabledInSystem = true,
            )
        }
        val cleanLocked = lockedImeId.trim()
        if (cleanLocked.isNotEmpty() && !BridgeProtocol.isManagedOpalImeId(cleanLocked) && !byId.containsKey(cleanLocked)) {
            byId[cleanLocked] = DexImeOption(
                id = cleanLocked,
                label = fallbackLabelForImeId(cleanLocked),
                packageName = extractPackageName(cleanLocked),
                enabledInSystem = false,
            )
        }
        // Prioritize WeType at the top of the selectable list.
        return byId.values.sortedByDescending { isWeTypeIme(it.id) }
    }

    fun extractPackageName(imeId: String): String {
        val slash = imeId.indexOf('/')
        return if (slash > 0) imeId.substring(0, slash).trim() else imeId.trim()
    }

    fun fallbackLabelForImeId(imeId: String): String {
        val clean = imeId.trim()
        if (clean.isEmpty()) return OpalLocalePolicy.pick(vi = "Theo hệ thống", en = "Follow System")
        if (isBuiltInBridgeIme(clean)) return BUILT_IN_BRIDGE_LABEL
        val pkg = extractPackageName(clean)
        val service = clean.substringAfter('/', "").substringAfterLast('.')
        return if (service.isNotEmpty()) "$service ($pkg)" else pkg
    }

    fun resolveLabel(imeId: String, options: List<DexImeOption>): String {
        val clean = imeId.trim()
        if (clean.isEmpty()) return OpalLocalePolicy.pick(vi = "Theo hệ thống", en = "Follow System")
        return options.firstOrNull { it.id == clean }?.label ?: fallbackLabelForImeId(clean)
    }

    fun displayModeTitle(mode: Int): String = localizedDisplayModeTitle(mode, null)

    fun localizedDisplayModeTitle(mode: Int, ctx: Context? = null): String = when (mode) {
        BridgeProtocol.DexImeDisplayMode.ALWAYS_LOCAL ->
            OpalLocalePolicy.pick(ctx, vi = "Trong cửa sổ", en = "In Window")
        BridgeProtocol.DexImeDisplayMode.FALLBACK_HOST ->
            OpalLocalePolicy.pick(ctx, vi = "Màn hình máy", en = "Phone Screen")
        else ->
            OpalLocalePolicy.pick(ctx, vi = "Tự động", en = "Smart Auto")
    }

    fun localizedDisplayModeDescription(mode: Int, ctx: Context? = null): String = when (mode) {
        BridgeProtocol.DexImeDisplayMode.ALWAYS_LOCAL -> OpalLocalePolicy.pick(
            ctx,
            vi = "Luôn hiện bộ gõ hệ thống ngay trong cửa sổ ứng dụng trên Bàn làm việc và màn hình rời",
            en = "Always render the system IME natively inside app windows on local ZDesk and external displays",
        )
        BridgeProtocol.DexImeDisplayMode.FALLBACK_HOST -> OpalLocalePolicy.pick(
            ctx,
            vi = "Luôn chuyển bàn phím ảo về màn hình điện thoại (phù hợp gõ cùng Bàn di chuột)",
            en = "Always route soft keyboards back to the phone screen (ideal for phone trackpad typing)",
        )
        else -> OpalLocalePolicy.pick(
            ctx,
            vi = "Màn hình rời & bàn phím cứng tự hiện bộ gõ trong cửa sổ; cảm ứng dùng bàn phím toàn chiều rộng; truyền màn hình dùng bộ gõ máy nhận",
            en = "Auto: in-window IME on external displays & hardware keyboards, full-width on local touch, receiver IME on cast",
        )
    }

    fun localizedCompactEntrySubtitle(
        displayMode: Int,
        lockedImeId: String,
        options: List<DexImeOption>,
        ctx: Context? = null,
    ): String {
        val modeTitle = localizedDisplayModeTitle(displayMode, ctx)
        if (lockedImeId.isBlank()) {
            return "$modeTitle · ${OpalLocalePolicy.pick(ctx, vi = "Bộ gõ tự động", en = "Auto IME")}"
        }
        val label = resolveLabel(lockedImeId, options)
        return OpalLocalePolicy.pick(
            ctx,
            vi = "$modeTitle · Khóa $label",
            en = "$modeTitle · Locked $label",
        )
    }

    fun displayModeDescription(mode: Int): String = localizedDisplayModeDescription(mode, null)

    fun effectivePolicyBadge(policy: Int): String = when (policy) {
        BridgeProtocol.DisplayImePolicy.LOCAL -> OpalLocalePolicy.pick(vi = "Trong cửa sổ", en = "In-Window Native")
        BridgeProtocol.DisplayImePolicy.HIDE -> OpalLocalePolicy.pick(vi = "Đã ẩn bàn phím máy", en = "Host IME Hidden")
        else -> OpalLocalePolicy.pick(vi = "Màn hình máy", en = "Phone Screen")
    }

    fun formatCompactEntrySubtitle(
        displayMode: Int,
        lockedImeId: String,
        options: List<DexImeOption>,
    ): String {
        val modeTitle = displayModeTitle(displayMode)
        if (lockedImeId.isBlank()) {
            return if (displayMode == BridgeProtocol.DexImeDisplayMode.AUTO) {
                "$modeTitle · ${OpalLocalePolicy.pick(vi = "Gợi ý WeType", en = "WeType Recommended")}"
            } else {
                "$modeTitle · ${OpalLocalePolicy.pick(vi = "Bộ gõ tự động", en = "Auto IME")}"
            }
        }
        val lockedLabel = resolveLabel(lockedImeId, options)
        return if (displayMode == BridgeProtocol.DexImeDisplayMode.AUTO) {
            OpalLocalePolicy.pick(vi = "Khóa $lockedLabel", en = "Locked $lockedLabel")
        } else {
            OpalLocalePolicy.pick(vi = "$modeTitle · Khóa $lockedLabel", en = "$modeTitle · Locked $lockedLabel")
        }
    }

    fun hardKbdModeToIndex(mode: Int): Int = when (mode) {
        BridgeProtocol.HardKbdSoftIme.HIDE -> 1
        BridgeProtocol.HardKbdSoftIme.SHOW -> 2
        else -> 0
    }

    fun indexToHardKbdMode(index: Int): Int = when (index) {
        1 -> BridgeProtocol.HardKbdSoftIme.HIDE
        2 -> BridgeProtocol.HardKbdSoftIme.SHOW
        else -> BridgeProtocol.HardKbdSoftIme.SYSTEM
    }

    /** Queries enabled system IMEs with localized labels directly via Android [InputMethodManager]. */
    fun loadLocalEnabledImes(ctx: Context): List<DexImeOption> {
        val imm = ctx.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager ?: return emptyList()
        val pm = ctx.packageManager
        val list = try {
            imm.enabledInputMethodList.orEmpty()
        } catch (_: Throwable) {
            emptyList()
        }
        return list.mapNotNull { info ->
            val id = info.id?.trim().orEmpty()
            if (id.isEmpty()) return@mapNotNull null
            val label = try {
                info.loadLabel(pm)?.toString()?.trim().orEmpty()
            } catch (_: Throwable) {
                ""
            }.ifEmpty { fallbackLabelForImeId(id) }
            DexImeOption(
                id = id,
                label = label,
                packageName = info.packageName?.trim().orEmpty().ifEmpty { extractPackageName(id) },
                enabledInSystem = true,
            )
        }
    }
}
