package io.github.lengsukq.opaldesk.ui

import android.view.Display
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.lengsukq.opaldesk.BridgeClient
import io.github.lengsukq.opaldesk.OfficialPluginState
import io.github.lengsukq.opaldesk.officialPluginState
import io.github.lengsukq.opaldesk.installOfficialPlugin
import io.github.lengsukq.opaldesk.uninstallOfficialPlugin
import io.github.lengsukq.opaldesk.plugins.OfficialPluginCatalog
import io.github.lengsukq.opaldesk.plugins.OfficialPluginDownloads
import io.github.lengsukq.opaldesk.plugins.OfficialPluginUpdateChecker
import io.github.lengsukq.opaldesk.plugins.OfficialPluginVersion
import io.github.lengsukq.opaldesk.prefs.OpalLocalePolicy
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Visible only on builds with a configured official trust key. */
@Composable
internal fun OfficialPluginsSection(connected: Boolean, isZh: Boolean, navController: ConsoleNavigationController? = null) {
    val ctx = LocalContext.current
    val onPhone = LocalView.current.display?.displayId == Display.DEFAULT_DISPLAY
    val scope = rememberCoroutineScope()
    var state by remember { mutableStateOf(OfficialPluginState()) }
    val busy by OfficialPluginUpdateChecker.activeOperation.collectAsState()
    val releases by OfficialPluginUpdateChecker.releaseFlow.collectAsState()
    var operationJob by remember { mutableStateOf<Job?>(null) }
    var installing by remember { mutableStateOf(false) }
    val remote by BridgeClient.remoteStatusFlow.collectAsState()
    var progress by remember { mutableStateOf<Int?>(null) }
    var message by remember { mutableStateOf("") }
    val plugins = OfficialPluginCatalog.entries
    var expanded by remember { mutableStateOf<String?>(null) }
    var confirmRemove by remember { mutableStateOf<String?>(null) }
    var checking by remember { mutableStateOf(false) }
    var checkRequest by remember { mutableIntStateOf(0) }
    LaunchedEffect(connected, state.supported, state.ipv6Supported, checkRequest) {
        if (!connected || (!state.supported && !state.ipv6Supported)) return@LaunchedEffect
        var manual = checkRequest > 0
        while (true) {
            checking = true
            try {
                plugins.filter { it.supported(state) }.forEach { OfficialPluginUpdateChecker.check(ctx, it.id, force = manual) }
            } finally { checking = false }
            manual = false
            val failed = plugins.filter { it.supported(state) }.any { OfficialPluginUpdateChecker.releaseFlow.value[it.id]?.version == OfficialPluginVersion.UNKNOWN }
            kotlinx.coroutines.delay(if (failed) 60_000L else 6 * 60 * 60 * 1000L)
        }
    }
    LaunchedEffect(connected) {
        if (!connected) { state = OfficialPluginState(); return@LaunchedEffect }
        while (true) {
            val latest = withContext(Dispatchers.IO) { BridgeClient.officialPluginState() }
            if (busy == null) state = latest
            kotlinx.coroutines.delay(3000)
        }
    }

    fun operation(id: String, remove: Boolean) {
        val descriptor = OfficialPluginCatalog.find(id) ?: return
        if (busy != null || !connected || !onPhone || !descriptor.supported(state) ||
            (if (remove) descriptor.removalBlocked(state) else descriptor.updateBlocked(state, remote))) return
        val header = if (remove) null else releases[id]?.header() ?: return
        if (!OfficialPluginUpdateChecker.tryBeginOperation(id)) return
        progress = null
        message = ""
        installing = remove
        operationJob = scope.launch(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) {
            try {
                val result = withContext(Dispatchers.IO) {
                    if (remove) BridgeClient.uninstallOfficialPlugin(id)
                    else {
                        val file = OfficialPluginDownloads.download(ctx, id) { progress = it }
                        try {
                            currentCoroutineContext().ensureActive()
                            installing = true
                            BridgeClient.installOfficialPlugin(id, file, requireNotNull(header))
                        }
                        finally { file.delete() }
                    }
                }
                message = when (result) {
                    "" -> OpalLocalePolicy.pick(ctx, vi = "Hoàn tất", en = "Completed")
                    "restart_required" -> OpalLocalePolicy.pick(ctx, vi = "Hãy khởi động lại động cơ trước", en = "Restart the engine first")
                    "disable_required" -> OpalLocalePolicy.pick(ctx, vi = "Hãy tắt truy cập từ xa công khai trước", en = "Disable public remote access first")
                    "release_changed" -> OpalLocalePolicy.pick(ctx, vi = "Bản phát hành đã thay đổi; hãy kiểm tra cập nhật lại", en = "Release changed; check for updates again")
                    else -> OpalLocalePolicy.pick(ctx, vi = "Xác minh hoặc cài đặt tiện ích thất bại", en = "Plugin verification or installation failed")
                }
                if (result == "release_changed") checkRequest++
            } catch (e: CancellationException) {
                message = OpalLocalePolicy.pick(ctx, vi = "Đã hủy tải xuống", en = "Download cancelled")
                throw e
            }
            catch (e: Exception) {
                message = if (e.message == "not_published") {
                    OpalLocalePolicy.pick(ctx, vi = "Tiện ích chính thức chưa được phát hành", en = "Official plugin has not been published")
                } else {
                    OpalLocalePolicy.pick(ctx, vi = "Tải xuống thất bại; hãy kiểm tra mạng", en = "Download failed; check the network")
                }
            } finally {
                OfficialPluginUpdateChecker.endOperation()
                progress = null
                installing = false
            }
            state = withContext(Dispatchers.IO) {
                BridgeClient.refreshRemoteStatus()
                BridgeClient.officialPluginState()
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth().consoleSearchAnchor(navController, ConsoleSectionKeys.PLUGINS),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val updateCount = plugins.count { it.supported(state) && OfficialPluginVersion.hasUpdate(it.version(state), releases[it.id]?.version ?: -1) }
        val isDark = OpalPalette.isDark

        // Header Frosted Glass Card
        MacGlassSectionCard(
            modifier = Modifier.fillMaxWidth(),
            accentBorder = if (updateCount > 0) OpalPalette.AccentBlue else null,
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                    ) {
                        OpalText(
                            text = OpalLocalePolicy.pick(ctx, vi = "Tiện ích chính thức", en = "Official plugins"),
                            fontSize = 16.sp,
                            fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                        )
                        if (updateCount > 0) {
                            PluginStatusPill(
                                text = OpalLocalePolicy.pick(ctx, vi = "$updateCount bản cập nhật", en = "$updateCount updates"),
                                tone = OpalPalette.AccentBlue,
                            )
                        }
                    }
                    OpalText(
                        text = OpalLocalePolicy.pick(ctx, vi = "Mở rộng truyền phát, truy cập từ xa và chẩn đoán theo nhu cầu", en = "Extend streaming, public access & diagnostics on demand"),
                        fontSize = 12.sp,
                        color = OpalPalette.TextSecondary,
                    )
                }
                OpalButton(
                    label = if (checking) {
                        OpalLocalePolicy.pick(ctx, vi = "Đang kiểm tra…", en = "Checking…")
                    } else {
                        OpalLocalePolicy.pick(ctx, vi = "Kiểm tra", en = "Check updates")
                    },
                    compact = true,
                    filled = updateCount > 0,
                    enabled = connected && plugins.any { it.supported(state) } && !checking && busy == null,
                    onClick = { checkRequest++ },
                )
            }
        }

        if (!connected || !onPhone) {
            MacGlassSectionCard(
                modifier = Modifier.fillMaxWidth(),
                accentBorder = OpalPalette.AccentAmber.copy(alpha = 0.45f),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (!connected) {
                        OpalText(
                            text = OpalLocalePolicy.pick(ctx, vi = "Kết nối động cơ máy chủ để quản lý tiện ích.", en = "Connect the host engine to manage plugins."),
                            fontSize = 12.5.sp,
                            color = OpalPalette.TextPrimary,
                        )
                    }
                    if (!onPhone) {
                        OpalText(
                            text = OpalLocalePolicy.pick(ctx, vi = "Hãy cài đặt, cập nhật hoặc gỡ tiện ích trên màn hình điện thoại.", en = "Install, update or uninstall plugins on the phone."),
                            fontSize = 12.5.sp,
                            color = OpalPalette.TextSecondary,
                        )
                    }
                }
            }
        }

        plugins.forEach { plugin ->
            key(plugin.id) {
                val version = plugin.version(state)
                val bundled = plugin.bundled(state)
                val supported = plugin.supported(state)
                val latest = releases[plugin.id]?.version ?: OfficialPluginVersion.UNKNOWN
                val hasUpdate = OfficialPluginVersion.hasUpdate(version, latest)
                val note = when {
                    plugin.id == "moonlight" && state.restartRequired ->
                        OpalLocalePolicy.pick(ctx, vi = "Thư viện gốc đã tải; hãy khởi động lại động cơ trước khi cập nhật hoặc gỡ.", en = "Restart the engine before updating or removing the loaded library.")
                    plugin.id == "ipv6" && remote.isPublicIpv6Enabled ->
                        OpalLocalePolicy.pick(ctx, vi = "Tắt truy cập công khai trước khi cập nhật; gỡ bỏ chỉ ngắt kết nối công khai.", en = "Disable public access before updating; uninstall disconnects public peers only.")
                    !supported && !bundled && connected ->
                        OpalLocalePolicy.pick(ctx, vi = "Bản dựng hoặc thiết bị này chưa hỗ trợ tiện ích này.", en = "This build or device does not support this plugin.")
                    else -> ""
                }
                MacGlassSectionCard(
                    modifier = Modifier.fillMaxWidth(),
                    accentBorder = when {
                        version == -2L -> OpalPalette.AccentDanger
                        hasUpdate -> OpalPalette.AccentBlue
                        else -> null
                    },
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OfficialPluginRow(
                            plugin.title(ctx), version, latest, plugin.description(ctx), note, isZh,
                            connected && onPhone && busy == null && supported && !plugin.updateBlocked(state, remote),
                            connected && onPhone && busy == null && supported && !plugin.removalBlocked(state),
                            { operation(plugin.id, false) }, { confirmRemove = plugin.id },
                            bundled = bundled, supported = supported,
                        )
                        if (connected && (version > 0 || bundled)) {
                            OpalButton(
                                label = if (expanded == plugin.id) {
                                    OpalLocalePolicy.pick(ctx, vi = "Ẩn cài đặt", en = "Hide settings")
                                } else {
                                    OpalLocalePolicy.pick(ctx, vi = "Cài đặt tiện ích", en = "Plugin settings")
                                },
                                compact = true,
                                filled = false,
                                modifier = Modifier.fillMaxWidth(),
                                onClick = { expanded = if (expanded == plugin.id) null else plugin.id },
                            )
                            if (expanded == plugin.id) {
                                RegisteredPluginSettings(plugin.id, version, bundled, connected, isZh)
                            }
                        }
                        if (confirmRemove == plugin.id && connected && supported && (version > 0 || version == -2L)) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(OpalShapes.control)
                                    .background(OpalPalette.AccentDanger.copy(alpha = if (isDark) 0.14f else 0.08f))
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OpalText(
                                    text = if (plugin.id == "ipv6" && remote.isPublicIpv6Enabled) {
                                        OpalLocalePolicy.pick(ctx, vi = "Gỡ cài đặt sẽ ngắt kết nối công khai; phát mạng LAN không bị ảnh hưởng.", en = "Uninstall disconnects public peers; LAN sharing stays available.")
                                    } else {
                                        OpalLocalePolicy.pick(ctx, vi = "Gỡ cài đặt tiện ích này?", en = "Uninstall this plugin?")
                                    },
                                    fontSize = 12.5.sp,
                                    color = OpalPalette.TextPrimary,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OpalButton(
                                        label = OpalLocalePolicy.pick(ctx, vi = "Hủy", en = "Cancel"),
                                        compact = true,
                                        filled = false,
                                        onClick = { confirmRemove = null },
                                    )
                                    OpalButton(
                                        label = OpalLocalePolicy.pick(ctx, vi = "Xác nhận gỡ", en = "Confirm uninstall"),
                                        compact = true,
                                        enabled = busy == null && onPhone && !plugin.removalBlocked(state),
                                        onClick = { confirmRemove = null; expanded = null; operation(plugin.id, true) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        if (busy != null) {
            MacGlassSectionCard(
                modifier = Modifier.fillMaxWidth(),
                accentBorder = OpalPalette.AccentBlue.copy(alpha = 0.5f),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                ) {
                    OpalText(
                        text = progress?.let { OpalLocalePolicy.pick(ctx, vi = "Đang tải… $it%", en = "Downloading… $it%") }
                            ?: OpalLocalePolicy.pick(ctx, vi = "Đang xử lý…", en = "Working…"),
                        fontSize = 12.5.sp,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Medium,
                    )
                    if (!installing && operationJob?.isActive == true) {
                        OpalButton(
                            label = OpalLocalePolicy.pick(ctx, vi = "Hủy tải", en = "Cancel download"),
                            compact = true,
                            filled = false,
                            onClick = { operationJob?.cancel() },
                        )
                    }
                }
            }
        }
        if (message.isNotBlank()) {
            MacGlassSectionCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            ) {
                OpalText(text = message, fontSize = 12.5.sp, color = OpalPalette.TextSecondary)
            }
        }
    }
}

@Composable
private fun PluginStatusPill(text: String, tone: androidx.compose.ui.graphics.Color) {
    val isDark = OpalPalette.isDark
    androidx.compose.foundation.layout.Box(
        modifier = Modifier
            .clip(androidx.compose.foundation.shape.CircleShape)
            .background(tone.copy(alpha = if (isDark) 0.18f else 0.11f))
            .padding(horizontal = 9.dp, vertical = 3.5.dp),
    ) {
        OpalText(
            text = text,
            fontSize = 11.sp,
            fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
            color = tone,
            maxLines = 1,
        )
    }
}

@Composable
private fun OfficialPluginRow(title: String, version: Long, latest: Long, description: String, note: String,
    isZh: Boolean, canInstall: Boolean, canRemove: Boolean, install: () -> Unit, remove: () -> Unit,
    bundled: Boolean, supported: Boolean) {
    val ctx = LocalContext.current
    val update = OfficialPluginVersion.hasUpdate(version, latest)
    val statusBadge: Pair<String, androidx.compose.ui.graphics.Color> = when {
        bundled -> OpalLocalePolicy.pick(ctx, vi = "Tích hợp", en = "Bundled") to OpalPalette.AccentCyan
        version == -2L -> OpalLocalePolicy.pick(ctx, vi = "Cần sửa", en = "Repair") to OpalPalette.AccentDanger
        version == -3L -> OpalLocalePolicy.pick(ctx, vi = "Không khả dụng", en = "Unavailable") to OpalPalette.AccentAmber
        version > 0 -> "v${OfficialPluginVersion.name(version)}" to OpalPalette.AccentEmerald
        else -> OpalLocalePolicy.pick(ctx, vi = "Chưa cài", en = "Not installed") to OpalPalette.TextMuted
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        ) {
            OpalText(
                text = title,
                fontSize = 15.5.sp,
                fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PluginStatusPill(text = statusBadge.first, tone = statusBadge.second)
                if (update && supported && !bundled) {
                    PluginStatusPill(
                        text = OpalLocalePolicy.pick(ctx, vi = "Cập nhật", en = "Update"),
                        tone = OpalPalette.AccentBlue,
                    )
                }
            }
        }
        OpalText(text = description, fontSize = 12.5.sp, color = OpalPalette.TextSecondary)
        val latestLabel = when {
            update -> OpalLocalePolicy.pick(ctx, vi = "Có bản mới · ${OfficialPluginVersion.name(latest)}", en = "Update available · ${OfficialPluginVersion.name(latest)}")
            latest > 0 && version == latest -> OpalLocalePolicy.pick(ctx, vi = "Đã là bản mới nhất", en = "Up to date")
            latest > 0 && latest < version -> OpalLocalePolicy.pick(ctx, vi = "Bản đã cài mới hơn bản phát hành", en = "Installed version is newer")
            latest > 0 -> OpalLocalePolicy.pick(ctx, vi = "Mới nhất · ${OfficialPluginVersion.name(latest)}", en = "Latest · ${OfficialPluginVersion.name(latest)}")
            latest == OfficialPluginVersion.NOT_PUBLISHED -> OpalLocalePolicy.pick(ctx, vi = "Chưa phát hành", en = "Not published")
            else -> OpalLocalePolicy.pick(ctx, vi = "Chưa xác minh bản mới nhất", en = "Latest version not verified")
        }
        if (supported && !bundled) OpalText(text = latestLabel, fontSize = 11.5.sp, color = OpalPalette.TextMuted)
        if (note.isNotEmpty()) OpalText(text = note, fontSize = 11.5.sp, color = OpalPalette.AccentAmber)
        if (supported && !bundled) Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OpalButton(label = if (version > 0) {
                if (update) {
                    OpalLocalePolicy.pick(ctx, vi = "Cập nhật ${OfficialPluginVersion.name(latest)}", en = "Update to ${OfficialPluginVersion.name(latest)}")
                } else {
                    OpalLocalePolicy.pick(ctx, vi = "Đã cài", en = "Installed")
                }
            } else if (version == -2L) {
                OpalLocalePolicy.pick(ctx, vi = "Sửa lỗi", en = "Repair")
            } else {
                OpalLocalePolicy.pick(ctx, vi = "Tải & cài", en = "Download & install")
            },
                compact = true, enabled = canInstall && latest > 0 && (version == 0L || version == -2L || update), onClick = install)
            if (version > 0 || version == -2L) OpalButton(label = OpalLocalePolicy.pick(ctx, vi = "Gỡ bỏ", en = "Uninstall"),
                compact = true, filled = false, enabled = canRemove, onClick = remove)
        }
    }
}
