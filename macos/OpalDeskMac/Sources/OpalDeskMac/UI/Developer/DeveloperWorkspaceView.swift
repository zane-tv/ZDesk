import AppKit
import OpalDeskCore
import SwiftUI

/// Dedicated ZDesk Developer Mode workspace hosting Live Logcat, ADB Shell & Port Manager,
/// Apps & Deep Links, Android UI QA Debug toggles, and Real-Time Stream Telemetry charts.
public struct DeveloperWorkspaceView: View {
    @Bindable public var model: AppModel
    public var isStandaloneWindow: Bool = false

    public init(model: AppModel, isStandaloneWindow: Bool = false) {
        self.model = model
        self.isStandaloneWindow = isStandaloneWindow
    }

    public var body: some View {
        let _ = model.preferences.appLanguage
        @Bindable var dev = model.dev
        let readyDevices = model.developerReadyDevices
        let activeSerial = model.resolvedDeveloperSerial

        VStack(alignment: .leading, spacing: OpalSpacing.lg) {
            workspaceHeaderCard(readyDevices: readyDevices, activeSerial: activeSerial)

            if let errorMessage = dev.errorMessage, !errorMessage.isEmpty {
                OpalNoticeBanner(
                    tone: .error,
                    message: errorMessage,
                    isSelectable: true,
                    onDismiss: { dev.errorMessage = nil }
                )
            }

            if dev.selectedSubTab == .telemetry {
                DeveloperTelemetryPane(model: model)
            } else if model.discovery.adbBinaryPath == nil {
                adbMissingCard
            } else if readyDevices.isEmpty {
                noAdbDeviceCard
            } else {
                activeSubTabContent
            }
        }
        .onAppear {
            model.syncDeveloperTargetDevice()
            model.refreshCurrentDeveloperSubTab()
        }
        .onChange(of: model.discovery.usbDevices) { _, _ in
            model.syncDeveloperTargetDevice()
        }
        .onChange(of: dev.selectedSubTab) { _, _ in
            model.refreshCurrentDeveloperSubTab()
        }
        .confirmationDialog(
            dev.pendingDestructiveAction?.dialogTitle ?? "",
            isPresented: Binding(
                get: { dev.pendingDestructiveAction != nil },
                set: { if !$0 { dev.pendingDestructiveAction = nil } }
            ),
            titleVisibility: .visible
        ) {
            if let pending = dev.pendingDestructiveAction {
                Button(pending.confirmButtonTitle, role: .destructive) {
                    model.confirmPendingDeveloperDestructiveAction()
                }
                Button(OpalL10n.text("common.cancel"), role: .cancel) {
                    dev.pendingDestructiveAction = nil
                }
            }
        } message: {
            if let pending = dev.pendingDestructiveAction {
                Text(pending.dialogMessage)
            }
        }
    }

    // MARK: - Target Device Picker & Sub-Tab Header

    private func workspaceHeaderCard(readyDevices: [AdbDevice], activeSerial: String?) -> some View {
        @Bindable var dev = model.dev
        let selectedDevice = readyDevices.first { $0.serial == activeSerial }

        return VStack(alignment: .leading, spacing: OpalSpacing.md) {
            HStack(alignment: .center, spacing: OpalSpacing.md) {
                OpalIconBadge(
                    systemName: "hammer.fill",
                    tint: OpalFluidPalette.brandAmber,
                    size: 36,
                    iconSize: 16,
                    cornerRadius: 11
                )

                VStack(alignment: .leading, spacing: 2) {
                    HStack(spacing: OpalSpacing.sm) {
                        Text(OpalL10n.text("dev.header.target_device"))
                            .font(.system(size: 12, weight: .semibold))
                            .foregroundStyle(OpalFluidPalette.secondaryText)

                        if let device = selectedDevice {
                            StatusBadgeView(
                                text: device.isWirelessAdb ? OpalL10n.text("transport.wireless_adb") : OpalL10n.text("transport.usb"),
                                color: device.isWirelessAdb ? OpalFluidPalette.brandAmber : OpalFluidPalette.brandEmerald,
                                showDot: true
                            )
                        } else {
                            StatusBadgeView(
                                text: OpalL10n.text("dev.header.no_adb_device"),
                                color: OpalFluidPalette.brandAmber
                            )
                        }
                    }

                    if let device = selectedDevice {
                        Text(DeviceHubPrivacyMask.displaySubtitle(for: device, revealed: dev.revealPrivateSerials))
                            .font(.system(size: 11.5, design: .monospaced))
                            .foregroundStyle(OpalFluidPalette.secondaryText)
                            .lineLimit(1)
                    } else {
                        Text(OpalL10n.text("dev.header.connect_adb_hint"))
                            .font(.system(size: 11.5))
                            .foregroundStyle(OpalFluidPalette.secondaryText)
                            .lineLimit(1)
                    }
                }

                Spacer(minLength: OpalSpacing.sm)

                if !readyDevices.isEmpty {
                    targetDevicePickerMenu(readyDevices: readyDevices, selectedDevice: selectedDevice)

                    OpalGlassIconButton(
                        systemName: dev.revealPrivateSerials ? "eye" : "eye.slash",
                        tint: dev.revealPrivateSerials ? OpalFluidPalette.brandBlue : OpalFluidPalette.secondaryText,
                        isActive: dev.revealPrivateSerials,
                        helpText: dev.revealPrivateSerials
                            ? OpalL10n.text("hub.privacy.hide_help")
                            : OpalL10n.text("hub.privacy.show_help")
                    ) {
                        dev.revealPrivateSerials.toggle()
                    }
                }

                Button {
                    Task {
                        await model.refreshUSBDevices()
                        model.refreshCurrentDeveloperSubTab()
                    }
                } label: {
                    Label(OpalL10n.text("common.refresh"), systemImage: "arrow.clockwise")
                }
                .buttonStyle(OpalLiquidButtonStyle(variant: .secondary, size: .small, isPill: true))
                .disabled(model.discovery.isScanningUSB)
            }

            ScrollView(.horizontal, showsIndicators: false) {
                OpalSegmentedControl(
                    selection: $dev.selectedSubTab,
                    options: DeveloperSubTab.allCases.map { tab in
                        OpalSegmentOption(value: tab, label: tab.title, icon: tab.icon)
                    },
                    compact: true
                )
            }
        }
        .padding(OpalSpacing.lg)
        .opalGlassSurface(.panel)
    }

    private func targetDevicePickerMenu(readyDevices: [AdbDevice], selectedDevice: AdbDevice?) -> some View {
        let revealed = model.dev.revealPrivateSerials
        let currentTitle: String = {
            guard let device = selectedDevice else { return OpalL10n.text("dev.header.select_device") }
            return deviceMenuLabel(device, revealed: revealed)
        }()

        return Menu {
            ForEach(readyDevices) { device in
                Button {
                    model.selectDeveloperDevice(device.serial)
                } label: {
                    let label = deviceMenuLabel(device, revealed: revealed)
                    if device.serial == selectedDevice?.serial {
                        Label(label, systemImage: "checkmark")
                    } else {
                        Text(label)
                    }
                }
            }
        } label: {
            HStack(spacing: 6) {
                Image(systemName: selectedDevice?.isWirelessAdb == true ? "wifi" : "cable.connector")
                    .font(.system(size: 11, weight: .semibold))
                    .foregroundStyle(OpalFluidPalette.brandBlue)
                Text(currentTitle)
                    .font(.system(size: 12, weight: .medium))
                    .lineLimit(1)
                    .frame(maxWidth: 220, alignment: .leading)
                Image(systemName: "chevron.down")
                    .font(.system(size: 9, weight: .semibold))
                    .foregroundStyle(OpalFluidPalette.secondaryText)
            }
            .padding(.horizontal, 11)
            .frame(minHeight: 30)
            .opalGlassSurface(.inset, cornerRadius: OpalRadius.control)
        }
        .menuStyle(.borderlessButton)
        .fixedSize()
    }

    private func deviceMenuLabel(_ device: AdbDevice, revealed: Bool) -> String {
        let title = DeviceHubPrivacyMask.displayTitle(for: device, revealed: revealed)
        let transportTag = device.isWirelessAdb ? OpalL10n.text("transport.wireless_adb") : OpalL10n.text("transport.usb")
        if revealed {
            return "\(title) (\(device.serial))"
        }
        return "\(title) · \(transportTag)"
    }

    // MARK: - Sub-Tab Views & Empty States

    @ViewBuilder
    private var activeSubTabContent: some View {
        switch model.dev.selectedSubTab {
        case .logcat:
            DeveloperLogcatPane(model: model)
        case .shellAndPorts:
            DeveloperPortsShellPane(model: model)
        case .appsAndLinks:
            DeveloperAppsLinksPane(model: model)
        case .uiDebug:
            DeveloperUiDebugPane(model: model)
        case .telemetry:
            DeveloperTelemetryPane(model: model)
        }
    }

    private var adbMissingCard: some View {
        OpalEmptyStateRow(
            icon: "exclamationmark.triangle.fill",
            tint: OpalFluidPalette.brandAmber,
            title: OpalL10n.text("hub.adb.missing_title"),
            subtitle: OpalL10n.text("hub.adb.missing_subtitle")
        ) {
            Button(OpalL10n.text("hub.adb.pick_btn")) {
                guard let url = OpalFilePanels.pickAdbExecutable() else { return }
                model.preferences.customAdbPath = url.path
                model.refreshAdbPath()
                Task { await model.refreshUSBDevices() }
            }
            .buttonStyle(OpalLiquidButtonStyle(variant: .prominent, size: .small, isPill: true))
        }
        .opalGlassSurface(.panel)
    }

    private var noAdbDeviceCard: some View {
        OpalEmptyStateRow(
            icon: "cable.connector.horizontal",
            tint: OpalFluidPalette.brandBlue,
            title: OpalL10n.text("dev.empty.no_device_title"),
            subtitle: OpalL10n.text("dev.empty.no_device_sub")
        ) {
            Button(OpalL10n.text("common.refresh")) {
                Task { await model.refreshUSBDevices() }
            }
            .buttonStyle(OpalLiquidButtonStyle(variant: .secondary, size: .small, isPill: true))
        }
        .opalGlassSurface(.panel)
    }
}

/// Standalone Developer Tools window host (launched from Display Window Dev HUD or Menu Bar without
/// interrupting an active cast stream). Automatically dismisses if Developer Mode is turned OFF.
struct DeveloperWindowHostView: View {
    @Bindable var model: AppModel
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        let _ = model.preferences.appLanguage
        ZStack(alignment: .bottom) {
            ScrollView {
                DeveloperWorkspaceView(model: model, isStandaloneWindow: true)
                    .padding(OpalSpacing.xl)
            }
            .frame(minWidth: 820, minHeight: 560)
            .background(OpalAmbientBackdrop(intensity: 0.78, accent: OpalFluidPalette.brandAmber))

            if let toast = model.toastNotice {
                ToastPillView(
                    message: toast,
                    actionTitle: model.toastActionTitle,
                    onAction: model.toastActionURL.map { url in
                        { model.revealInFinder(url) }
                    }
                )
                .padding(.bottom, OpalSpacing.xl)
            }
        }
        .onChange(of: model.preferences.developerModeEnabled) { _, enabled in
            if !enabled {
                dismiss()
            }
        }
    }
}
