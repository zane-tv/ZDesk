import AppKit
import OpalDeskCore
import SwiftUI

/// Deep Link / Intent launcher, Foreground Activity Inspector, and Android Package Manager
/// with guarded destructive confirmations for Clear App Data and Uninstall.
struct DeveloperAppsLinksPane: View {
    @Bindable var model: AppModel

    var body: some View {
        VStack(alignment: .leading, spacing: OpalSpacing.lg) {
            foregroundActivityCard
            deepLinkLauncherCard
            packageManagerCard
        }
    }

    private var foregroundActivityCard: some View {
        let dev = model.dev
        return VStack(alignment: .leading, spacing: OpalSpacing.md) {
            OpalSectionHeader(
                title: OpalL10n.text("dev.apps.foreground_title"),
                systemImage: "macwindow.badge.plus"
            ) {
                if dev.isLoadingForeground {
                    ProgressView().controlSize(.small)
                }
                Button {
                    model.refreshDeveloperForegroundActivity()
                } label: {
                    Label(OpalL10n.text("common.refresh"), systemImage: "arrow.clockwise")
                }
                .buttonStyle(OpalLiquidButtonStyle(variant: .secondary, size: .small, isPill: true))
                .disabled(dev.isLoadingForeground)
            }

            if let fg = dev.foregroundActivity {
                HStack(alignment: .center, spacing: OpalSpacing.md) {
                    VStack(alignment: .leading, spacing: 3) {
                        Text(fg.packageName)
                            .font(.system(size: 13, weight: .semibold, design: .monospaced))
                            .textSelection(.enabled)
                        Text(fg.activityName)
                            .font(.system(size: 11.5, design: .monospaced))
                            .foregroundStyle(OpalFluidPalette.secondaryText)
                            .textSelection(.enabled)
                    }
                    Spacer()

                    Button {
                        let pb = NSPasteboard.general
                        pb.clearContents()
                        pb.setString(fg.componentName, forType: .string)
                        model.showToast(OpalL10n.text("dev.toast.copied"), durationSeconds: 1.8)
                    } label: {
                        Label(OpalL10n.text("dev.common.copy"), systemImage: "doc.on.doc")
                    }
                    .buttonStyle(OpalLiquidButtonStyle(variant: .secondary, size: .small, isPill: true))

                    Button {
                        model.filterLogcatByPackage(fg.packageName)
                    } label: {
                        Label(OpalL10n.text("dev.apps.filter_logcat"), systemImage: "text.alignleft")
                    }
                    .buttonStyle(OpalLiquidButtonStyle(variant: .secondary, size: .small, isPill: true))

                    Button {
                        model.forceStopDeveloperPackage(fg.packageName)
                    } label: {
                        Label(OpalL10n.text("dev.apps.force_stop"), systemImage: "stop.circle")
                    }
                    .buttonStyle(OpalLiquidButtonStyle(variant: .destructive, size: .small, isPill: true))
                }
                .padding(OpalSpacing.md)
                .opalGlassSurface(.inset, cornerRadius: OpalRadius.tile)
            } else {
                Text(OpalL10n.text("dev.apps.foreground_empty"))
                    .font(.caption)
                    .foregroundStyle(OpalFluidPalette.secondaryText)
            }
        }
        .padding(OpalSpacing.lg)
        .opalGlassSurface(.panel)
    }

    private var deepLinkLauncherCard: some View {
        @Bindable var dev = model.dev
        return VStack(alignment: .leading, spacing: OpalSpacing.md) {
            OpalSectionHeader(
                title: OpalL10n.text("dev.deeplink.title"),
                systemImage: "link.circle.fill"
            )

            HStack(spacing: OpalSpacing.sm) {
                TextField(OpalL10n.text("dev.deeplink.placeholder"), text: $dev.deepLinkUri)
                    .font(.system(size: 12.5, design: .monospaced))
                    .opalLiquidInput(cornerRadius: 10)
                    .onSubmit { model.launchDeveloperDeepLink() }

                Button {
                    model.launchDeveloperDeepLink()
                } label: {
                    Label(OpalL10n.text("dev.deeplink.open"), systemImage: "arrow.up.right.square")
                }
                .buttonStyle(OpalLiquidButtonStyle(variant: .prominent, size: .regular, isPill: true))
                .disabled(dev.deepLinkUri.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty)
            }

            if !dev.deepLinkHistory.isEmpty {
                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: OpalSpacing.xs) {
                        ForEach(dev.deepLinkHistory, id: \.self) { recent in
                            Button(recent) {
                                dev.deepLinkUri = recent
                                model.launchDeveloperDeepLink(recent)
                            }
                            .buttonStyle(OpalLiquidButtonStyle(variant: .secondary, size: .mini, isPill: true))
                        }
                    }
                }
            }
        }
        .padding(OpalSpacing.lg)
        .opalGlassSurface(.panel)
    }

    private var packageManagerCard: some View {
        @Bindable var dev = model.dev
        let visiblePackages = dev.filteredPackages

        return VStack(alignment: .leading, spacing: OpalSpacing.md) {
            OpalSectionHeader(
                title: OpalL10n.text("dev.apps.packages_title"),
                systemImage: "shippingbox.fill",
                badgeText: "\(visiblePackages.count)",
                badgeColor: OpalFluidPalette.brandBlue
            ) {
                Toggle(OpalL10n.text("dev.apps.third_party_only"), isOn: $dev.thirdPartyPackagesOnly)
                    .toggleStyle(.switch)
                    .controlSize(.mini)
                    .font(.caption)
                    .onChange(of: dev.thirdPartyPackagesOnly) { _, _ in
                        model.refreshDeveloperPackages()
                    }

                Button {
                    model.refreshDeveloperPackages()
                } label: {
                    Label(OpalL10n.text("common.refresh"), systemImage: "arrow.clockwise")
                }
                .buttonStyle(OpalLiquidButtonStyle(variant: .secondary, size: .small, isPill: true))
                .disabled(dev.isLoadingPackages)
            }

            OpalSearchField(
                placeholder: OpalL10n.text("dev.apps.search_placeholder"),
                text: $dev.packageSearchQuery
            )

            if dev.isLoadingPackages && visiblePackages.isEmpty {
                HStack(spacing: OpalSpacing.sm) {
                    ProgressView().controlSize(.small)
                    Text(OpalL10n.text("dev.apps.loading"))
                        .font(.caption)
                        .foregroundStyle(OpalFluidPalette.secondaryText)
                }
                .padding(.vertical, OpalSpacing.md)
            } else if visiblePackages.isEmpty {
                Text(OpalL10n.text("dev.apps.empty"))
                    .font(.caption)
                    .foregroundStyle(OpalFluidPalette.secondaryText)
                    .padding(.vertical, OpalSpacing.sm)
            } else {
                ScrollView {
                    LazyVStack(spacing: OpalSpacing.xs) {
                        ForEach(visiblePackages) { pkg in
                            packageRow(pkg)
                        }
                    }
                }
                .frame(minHeight: 200, maxHeight: 340)
            }
        }
        .padding(OpalSpacing.lg)
        .opalGlassSurface(.panel)
    }

    private func packageRow(_ pkg: AdbPackageSummary) -> some View {
        let isBusy = model.dev.busyPackageName == pkg.packageName
        return HStack(spacing: OpalSpacing.sm) {
            Text(pkg.packageName)
                .font(.system(size: 12, weight: .medium, design: .monospaced))
                .lineLimit(1)
                .textSelection(.enabled)

            Spacer(minLength: OpalSpacing.sm)

            if isBusy {
                ProgressView().controlSize(.small)
            } else {
                Button(OpalL10n.text("dev.apps.filter_logcat")) {
                    model.filterLogcatByPackage(pkg.packageName)
                }
                .buttonStyle(OpalLiquidButtonStyle(variant: .secondary, size: .mini, isPill: true))

                Button(OpalL10n.text("dev.apps.force_stop")) {
                    model.forceStopDeveloperPackage(pkg.packageName)
                }
                .buttonStyle(OpalLiquidButtonStyle(variant: .secondary, size: .mini, isPill: true))

                Button(OpalL10n.text("dev.apps.clear_data")) {
                    model.dev.pendingDestructiveAction = .clearAppData(packageName: pkg.packageName)
                }
                .buttonStyle(OpalLiquidButtonStyle(variant: .destructive, size: .mini, isPill: true))

                Button(OpalL10n.text("dev.apps.uninstall")) {
                    model.dev.pendingDestructiveAction = .uninstallApp(packageName: pkg.packageName)
                }
                .buttonStyle(OpalLiquidButtonStyle(variant: .destructive, size: .mini, isPill: true))
            }
        }
        .padding(.horizontal, OpalSpacing.md)
        .padding(.vertical, 7)
        .opalGlassSurface(.inset, cornerRadius: OpalRadius.control)
    }
}

// MARK: - Android UI & QA Debug Toggles Pane

struct DeveloperUiDebugPane: View {
    @Bindable var model: AppModel

    private static let animationScaleChoices: [Double] = [0.0, 0.5, 1.0]

    var body: some View {
        @Bindable var dev = model.dev

        VStack(alignment: .leading, spacing: OpalSpacing.lg) {
            HStack {
                OpalSectionHeader(
                    title: OpalL10n.text("dev.ui.title"),
                    systemImage: "square.dashed.inset.filled"
                ) {
                    if dev.isLoadingUiDebug || dev.isApplyingUiDebug {
                        ProgressView().controlSize(.small)
                    }
                    Button {
                        model.refreshDeveloperUiDebugState()
                    } label: {
                        Label(OpalL10n.text("common.refresh"), systemImage: "arrow.clockwise")
                    }
                    .buttonStyle(OpalLiquidButtonStyle(variant: .secondary, size: .small, isPill: true))
                    .disabled(dev.isLoadingUiDebug)
                }
            }

            OpalSettingsGroup(title: OpalL10n.text("dev.ui.visual_group")) {
                OpalSettingsRow(
                    title: OpalL10n.text("dev.ui.layout_bounds"),
                    subtitle: OpalL10n.text("dev.ui.layout_bounds_sub"),
                    icon: "viewfinder",
                    iconTint: OpalFluidPalette.brandCyan
                ) {
                    Toggle("", isOn: Binding(
                        get: { dev.uiDebug.layoutBounds },
                        set: { model.setDeveloperLayoutBounds($0) }
                    ))
                    .labelsHidden()
                    .toggleStyle(.switch)
                }

                OpalSettingsRow(
                    title: OpalL10n.text("dev.ui.show_taps"),
                    subtitle: OpalL10n.text("dev.ui.show_taps_sub"),
                    icon: "hand.tap.fill",
                    iconTint: OpalFluidPalette.brandBlue
                ) {
                    Toggle("", isOn: Binding(
                        get: { dev.uiDebug.showTaps },
                        set: { model.setDeveloperShowTaps($0) }
                    ))
                    .labelsHidden()
                    .toggleStyle(.switch)
                }

                OpalSettingsRow(
                    title: OpalL10n.text("dev.ui.pointer_location"),
                    subtitle: OpalL10n.text("dev.ui.pointer_location_sub"),
                    icon: "scope",
                    iconTint: OpalFluidPalette.brandViolet
                ) {
                    Toggle("", isOn: Binding(
                        get: { dev.uiDebug.pointerLocation },
                        set: { model.setDeveloperPointerLocation($0) }
                    ))
                    .labelsHidden()
                    .toggleStyle(.switch)
                }

                OpalSettingsRow(
                    title: OpalL10n.text("dev.ui.animation_scale"),
                    subtitle: OpalL10n.text("dev.ui.animation_scale_sub"),
                    icon: "speedometer",
                    iconTint: OpalFluidPalette.brandIndigo,
                    showsDivider: false
                ) {
                    OpalSegmentedControl(
                        selection: Binding(
                            get: { nearestScale(dev.uiDebug.animationScale) },
                            set: { model.setDeveloperAnimationScale($0) }
                        ),
                        options: Self.animationScaleChoices.map { scale in
                            OpalSegmentOption(
                                value: scale,
                                label: scale == 0 ? OpalL10n.text("dev.ui.anim_off") : String(format: "%.1fx", scale)
                            )
                        },
                        compact: true
                    )
                }
            }

            OpalSettingsGroup(title: OpalL10n.text("dev.ui.system_group")) {
                OpalSettingsRow(
                    title: OpalL10n.text("dev.ui.dark_mode"),
                    subtitle: OpalL10n.text("dev.ui.dark_mode_sub"),
                    icon: "moon.fill",
                    iconTint: OpalFluidPalette.brandIndigo
                ) {
                    Toggle("", isOn: Binding(
                        get: { dev.uiDebug.darkMode },
                        set: { model.setDeveloperDarkMode($0) }
                    ))
                    .labelsHidden()
                    .toggleStyle(.switch)
                }

                OpalSettingsRow(
                    title: OpalL10n.text("dev.ui.stay_awake"),
                    subtitle: OpalL10n.text("dev.ui.stay_awake_sub"),
                    icon: "sun.max.fill",
                    iconTint: OpalFluidPalette.brandAmber
                ) {
                    Toggle("", isOn: Binding(
                        get: { dev.uiDebug.stayAwake },
                        set: { model.setDeveloperStayAwake($0) }
                    ))
                    .labelsHidden()
                    .toggleStyle(.switch)
                }

                OpalSettingsRow(
                    title: OpalL10n.text("dev.ui.demo_status_bar"),
                    subtitle: OpalL10n.text("dev.ui.demo_status_bar_sub"),
                    icon: "clock.badge.checkmark.fill",
                    iconTint: OpalFluidPalette.brandEmerald,
                    showsDivider: false
                ) {
                    Toggle("", isOn: Binding(
                        get: { dev.uiDebug.demoStatusBar },
                        set: { model.setDeveloperDemoStatusBar($0) }
                    ))
                    .labelsHidden()
                    .toggleStyle(.switch)
                }
            }

            displayOverrideCard
        }
    }

    private var displayOverrideCard: some View {
        @Bindable var dev = model.dev
        let state = dev.uiDebug

        return VStack(alignment: .leading, spacing: OpalSpacing.md) {
            OpalSectionHeader(
                title: OpalL10n.text("dev.ui.display_override_title"),
                systemImage: "display.2"
            ) {
                Button(role: .destructive) {
                    dev.pendingDestructiveAction = .resetDisplayOverride
                } label: {
                    Label(OpalL10n.text("dev.ui.reset_override"), systemImage: "arrow.counterclockwise")
                }
                .buttonStyle(OpalLiquidButtonStyle(variant: .destructive, size: .small, isPill: true))
            }

            HStack(spacing: OpalSpacing.md) {
                Text(OpalL10n.format(
                    "dev.ui.physical_fmt",
                    state.physicalSize ?? "-",
                    state.physicalDensity.map(String.init) ?? "-"
                ))
                .font(.caption.monospaced())
                .foregroundStyle(OpalFluidPalette.secondaryText)

                if state.overrideSize != nil || state.overrideDensity != nil {
                    StatusBadgeView(
                        text: OpalL10n.format(
                            "dev.ui.override_active_fmt",
                            state.overrideSize ?? "-",
                            state.overrideDensity.map(String.init) ?? "-"
                        ),
                        color: OpalFluidPalette.brandAmber
                    )
                }
            }

            HStack(spacing: OpalSpacing.sm) {
                TextField(OpalL10n.text("dev.ui.width_placeholder"), text: $dev.overrideWidthText)
                    .opalLiquidInput(cornerRadius: 10)
                    .frame(width: 96)
                Text("×").foregroundStyle(OpalFluidPalette.secondaryText)
                TextField(OpalL10n.text("dev.ui.height_placeholder"), text: $dev.overrideHeightText)
                    .opalLiquidInput(cornerRadius: 10)
                    .frame(width: 96)
                TextField("DPI", text: $dev.overrideDpiText)
                    .opalLiquidInput(cornerRadius: 10)
                    .frame(width: 84)

                Button(OpalL10n.text("dev.ui.apply_override")) {
                    model.applyDeveloperDisplayOverride()
                }
                .buttonStyle(OpalLiquidButtonStyle(variant: .prominent, size: .small, isPill: true))
                .disabled(dev.isApplyingUiDebug)

                Spacer(minLength: 0)
            }

            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: OpalSpacing.xs) {
                    overridePresetButton(label: "720×1600 · 320 DPI", w: 720, h: 1600, dpi: 320)
                    overridePresetButton(label: "1080×2400 · 420 DPI", w: 1080, h: 2400, dpi: 420)
                    overridePresetButton(label: "1440×3120 · 560 DPI", w: 1440, h: 3120, dpi: 560)
                }
            }
        }
        .padding(OpalSpacing.lg)
        .opalGlassSurface(.panel)
    }

    private func overridePresetButton(label: String, w: Int, h: Int, dpi: Int) -> some View {
        Button(label) {
            model.dev.overrideWidthText = String(w)
            model.dev.overrideHeightText = String(h)
            model.dev.overrideDpiText = String(dpi)
            model.applyDeveloperDisplayOverride(width: w, height: h, dpi: dpi)
        }
        .buttonStyle(OpalLiquidButtonStyle(variant: .secondary, size: .mini, isPill: true))
    }

    private func nearestScale(_ value: Double) -> Double {
        Self.animationScaleChoices.min(by: { abs($0 - value) < abs($1 - value) }) ?? 1.0
    }
}
