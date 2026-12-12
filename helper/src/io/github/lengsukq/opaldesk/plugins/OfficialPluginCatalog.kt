package io.github.lengsukq.opaldesk.plugins

import android.content.Context
import io.github.lengsukq.opaldesk.OfficialPluginState
import io.github.lengsukq.opaldesk.prefs.OpalLocalePolicy
import io.github.lengsukq.opaldesk.protocol.RemoteStreamStatus

/** One registration for discovery, version lookup, installation and page presentation. */
internal data class OfficialPluginDescriptor(
    val id: String,
    val titleVi: String,
    val titleEn: String,
    val descriptionVi: String,
    val descriptionEn: String,
    val maxDownloadBytes: Long,
    val supported: (OfficialPluginState) -> Boolean,
    val version: (OfficialPluginState) -> Long,
    val bundled: (OfficialPluginState) -> Boolean,
    val updateBlocked: (OfficialPluginState, RemoteStreamStatus) -> Boolean,
    val removalBlocked: (OfficialPluginState) -> Boolean,
) {
    fun title(zh: Boolean = false) = OpalLocalePolicy.pick(vi = titleVi, en = titleEn)
    fun description(zh: Boolean = false) = OpalLocalePolicy.pick(vi = descriptionVi, en = descriptionEn)
    fun title(ctx: Context?): String = OpalLocalePolicy.pick(ctx, vi = titleVi, en = titleEn)
    fun description(ctx: Context?): String = OpalLocalePolicy.pick(ctx, vi = descriptionVi, en = descriptionEn)
    val releaseUrl: String get() = "https://github.com/lengsukq/OpalDesk/releases/download/plugins-$id/opaldesk-$id.oplugin"
}

internal object OfficialPluginCatalog {
    val entries = listOf(
        OfficialPluginDescriptor("moonlight", "Moonlight", "Moonlight",
            "Giao thức truyền LAN và bộ giải mã gốc", "LAN streaming protocol and native extensions",
            6L * 1024 * 1024 + 12 + 2048, { it.supported }, { it.version }, { it.moonlightBundled },
            { state, _ -> state.restartRequired }, { it.restartRequired }),
        OfficialPluginDescriptor("ipv6", "Điều khiển từ xa (IPv6)", "Public remote access (IPv6)",
            "Truy cập công khai, ghép nối QR và DDNS", "Public access, QR pairing and dynamic DNS",
            256L * 1024, { it.ipv6Supported }, { it.ipv6Version }, { it.ipv6Bundled },
            { _, remote -> remote.isPublicIpv6Enabled }, { false }),
    )
    private val byId = entries.associateBy { it.id }.also { require(it.size == entries.size) }
    fun find(id: String): OfficialPluginDescriptor? = byId[id]
}
