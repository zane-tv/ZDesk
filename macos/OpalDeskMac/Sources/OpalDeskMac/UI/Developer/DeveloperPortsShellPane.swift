import AppKit
import OpalDeskCore
import SwiftUI

/// ADB Shell runner, 1-click Quick Actions (including guarded Reboot / Recovery),
/// and Port Reverse / Forward Manager with developer presets.
struct DeveloperPortsShellPane: View {
    @Bindable var model: AppModel

    @State private var portDirection: AdbPortRule.Direction = .reverse
    @State private var sourcePortText: String = "8081"
    @State private var targetPortText: String = "8081"

    var body: some View {
        VStack(alignment: .leading, spacing: OpalSpacing.lg) {
            portsManagerCard
            quickCommandsCard
            interactiveShellCard
        }
    }

    // MARK: - 1. Port Reverse & Forward Manager

    private var portsManagerCard: some View {
        let dev = model.dev
        let totalRules = dev.reverseRules.count + dev.forwardRules.count

        return VStack(alignment: .leading, spacing: OpalSpacing.md) {
            OpalSectionHeader(
                title: OpalL10n.text("dev.ports.title"),
                systemImage: "arrow.left.arrow.right.circle.fill",
                badgeText: "\(totalRules)",
                badgeColor: OpalFluidPalette.brandCyan
            ) {
                if dev.isLoadingPorts {
                    ProgressView().controlSize(.small)
                }
                Button {
                    model.refreshDeveloperPorts()
                } label: {
                    Label(OpalL10n.text("common.refresh"), systemImage: "arrow.clockwise")
                }
                .buttonStyle(OpalLiquidButtonStyle(variant: .secondary, size: .small, isPill: true))
                .disabled(dev.isLoadingPorts)
            }

            VStack(alignment: .leading, spacing: OpalSpacing.xs) {
                Text(OpalL10n.text("dev.ports.presets_label"))
                    .font(.caption.weight(.semibold))
                    .foregroundStyle(OpalFluidPalette.secondaryText)

                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: OpalSpacing.xs) {
                        ForEach(AdbPortPreset.reversePresets) { preset in
                            Button {
                                model.applyDeveloperPortPreset(preset)
                            } label: {
                                Label(preset.title, systemImage: "bolt.horizontal.fill")
                            }
                            .buttonStyle(OpalLiquidButtonStyle(variant: .secondary, size: .small, isPill: true))
                        }
                    }
                }
            }

            HStack(spacing: OpalSpacing.sm) {
                OpalSegmentedControl(
                    selection: $portDirection,
                    options: [
                        OpalSegmentOption(value: AdbPortRule.Direction.reverse, label: OpalL10n.text("dev.ports.reverse")),
                        OpalSegmentOption(value: AdbPortRule.Direction.forward, label: OpalL10n.text("dev.ports.forward")),
                    ],
                    compact: true
                )

                TextField(
                    portDirection == .reverse
                        ? OpalL10n.text("dev.ports.device_port")
                        : OpalL10n.text("dev.ports.mac_port"),
                    text: $sourcePortText
                )
                .opalLiquidInput(cornerRadius: 10)
                .frame(width: 118)

                Image(systemName: "arrow.right")
                    .font(.caption.weight(.semibold))
                    .foregroundStyle(OpalFluidPalette.secondaryText)

                TextField(
                    portDirection == .reverse
                        ? OpalL10n.text("dev.ports.mac_port")
                        : OpalL10n.text("dev.ports.device_port"),
                    text: $targetPortText
                )
                .opalLiquidInput(cornerRadius: 10)
                .frame(width: 118)

                Button {
                    submitCustomPortRule()
                } label: {
                    Label(OpalL10n.text("dev.ports.add"), systemImage: "plus")
                }
                .buttonStyle(OpalLiquidButtonStyle(variant: .prominent, size: .small, isPill: true))
                .disabled(parsedPorts == nil)

                Spacer(minLength: 0)
            }

            if dev.reverseRules.isEmpty && dev.forwardRules.isEmpty {
                Text(OpalL10n.text("dev.ports.empty"))
                    .font(.caption)
                    .foregroundStyle(OpalFluidPalette.secondaryText)
                    .padding(.vertical, OpalSpacing.xs)
            } else {
                VStack(alignment: .leading, spacing: OpalSpacing.xs) {
                    ForEach(dev.reverseRules) { rule in
                        portRuleRow(rule)
                    }
                    ForEach(dev.forwardRules) { rule in
                        portRuleRow(rule)
                    }
                }
            }
        }
        .padding(OpalSpacing.lg)
        .opalGlassSurface(.panel)
    }

    private var parsedPorts: (UInt16, UInt16)? {
        guard let src = UInt16(sourcePortText.trimmingCharacters(in: .whitespaces)),
              let dst = UInt16(targetPortText.trimmingCharacters(in: .whitespaces)),
              src > 0, dst > 0
        else {
            return nil
        }
        return (src, dst)
    }

    private func submitCustomPortRule() {
        guard let (src, dst) = parsedPorts else { return }
        model.addDeveloperPortRule(direction: portDirection, sourcePort: src, targetPort: dst)
    }

    private func portRuleRow(_ rule: AdbPortRule) -> some View {
        let isReverse = rule.direction == .reverse
        return HStack(spacing: OpalSpacing.sm) {
            StatusBadgeView(
                text: isReverse ? OpalL10n.text("dev.ports.reverse") : OpalL10n.text("dev.ports.forward"),
                color: isReverse ? OpalFluidPalette.brandCyan : OpalFluidPalette.brandIndigo
            )

            Text(rule.sourceSpec)
                .font(.system(size: 12, weight: .semibold, design: .monospaced))
            Image(systemName: "arrow.right")
                .font(.caption2)
                .foregroundStyle(OpalFluidPalette.secondaryText)
            Text(rule.targetSpec)
                .font(.system(size: 12, design: .monospaced))
                .foregroundStyle(OpalFluidPalette.secondaryText)

            Spacer()

            OpalGlassIconButton(
                systemName: "trash",
                tint: OpalFluidPalette.brandRed,
                size: 26,
                iconSize: 11,
                helpText: OpalL10n.text("dev.ports.remove_help")
            ) {
                model.removeDeveloperPortRule(rule)
            }
        }
        .padding(.horizontal, OpalSpacing.md)
        .padding(.vertical, 7)
        .opalGlassSurface(.inset, cornerRadius: OpalRadius.control)
    }

    // MARK: - 2. Quick Device Commands

    private var quickCommandsCard: some View {
        VStack(alignment: .leading, spacing: OpalSpacing.md) {
            OpalSectionHeader(
                title: OpalL10n.text("dev.quick.title"),
                systemImage: "bolt.circle.fill"
            )

            LazyVGrid(
                columns: [GridItem(.adaptive(minimum: 180), spacing: OpalSpacing.sm)],
                spacing: OpalSpacing.sm
            ) {
                quickActionButton(
                    title: OpalL10n.text("dev.quick.restart_daemon"),
                    icon: "arrow.triangle.2.circlepath",
                    variant: .secondary
                ) { model.runDeveloperQuickCommand(.restartDaemon) }

                quickActionButton(
                    title: OpalL10n.text("dev.quick.wifi_adb"),
                    icon: "wifi",
                    variant: .secondary
                ) { model.runDeveloperQuickCommand(.enableWifiAdb) }

                quickActionButton(
                    title: OpalL10n.text("dev.quick.dump_activity"),
                    icon: "rectangle.stack.badge.play",
                    variant: .secondary
                ) { model.runDeveloperQuickCommand(.dumpForegroundActivity) }

                quickActionButton(
                    title: OpalL10n.text("dev.quick.screenshot"),
                    icon: "camera.fill",
                    variant: .secondary
                ) { model.runDeveloperQuickCommand(.screenshotToDesktop) }

                quickActionButton(
                    title: OpalL10n.text("dev.quick.reboot"),
                    icon: "restart.circle",
                    variant: .destructive
                ) { model.runDeveloperQuickCommand(.reboot) }

                quickActionButton(
                    title: OpalL10n.text("dev.quick.reboot_recovery"),
                    icon: "wrench.and.screwdriver",
                    variant: .destructive
                ) { model.runDeveloperQuickCommand(.rebootRecovery) }
            }
        }
        .padding(OpalSpacing.lg)
        .opalGlassSurface(.panel)
    }

    private func quickActionButton(
        title: String,
        icon: String,
        variant: OpalButtonVariant,
        action: @escaping () -> Void
    ) -> some View {
        Button(action: action) {
            Label(title, systemImage: icon)
                .frame(maxWidth: .infinity, alignment: .leading)
        }
        .buttonStyle(OpalLiquidButtonStyle(variant: variant, size: .regular))
        .disabled(model.dev.isRunningShell)
    }

    // MARK: - 3. Interactive ADB Shell

    private var interactiveShellCard: some View {
        @Bindable var dev = model.dev

        return VStack(alignment: .leading, spacing: OpalSpacing.md) {
            OpalSectionHeader(
                title: OpalL10n.text("dev.shell.title"),
                systemImage: "terminal.fill"
            ) {
                if !dev.shellCommandHistory.isEmpty {
                    Menu {
                        ForEach(dev.shellCommandHistory, id: \.self) { recent in
                            Button(recent) {
                                dev.shellInput = recent
                            }
                        }
                    } label: {
                        Label(OpalL10n.text("dev.shell.history"), systemImage: "clock.arrow.circlepath")
                            .font(.caption.weight(.medium))
                    }
                    .menuStyle(.borderlessButton)
                    .fixedSize()
                }

                if !dev.shellHistory.isEmpty {
                    Button {
                        dev.shellHistory.removeAll()
                    } label: {
                        Label(OpalL10n.text("dev.logcat.clear"), systemImage: "trash")
                    }
                    .buttonStyle(OpalLiquidButtonStyle(variant: .secondary, size: .small, isPill: true))
                }
            }

            HStack(spacing: OpalSpacing.sm) {
                Text("adb shell")
                    .font(.system(size: 12, weight: .semibold, design: .monospaced))
                    .foregroundStyle(OpalFluidPalette.brandCyan)

                TextField(OpalL10n.text("dev.shell.placeholder"), text: $dev.shellInput)
                    .font(.system(size: 12.5, design: .monospaced))
                    .opalLiquidInput(cornerRadius: 10)
                    .onSubmit { model.runDeveloperShellCommand() }

                Button {
                    model.runDeveloperShellCommand()
                } label: {
                    if dev.isRunningShell {
                        ProgressView().controlSize(.small)
                    } else {
                        Label(OpalL10n.text("dev.shell.run"), systemImage: "play.fill")
                    }
                }
                .buttonStyle(OpalLiquidButtonStyle(variant: .prominent, size: .regular, isPill: true))
                .disabled(dev.isRunningShell || dev.shellInput.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty)
            }

            if dev.shellHistory.isEmpty {
                Text(OpalL10n.text("dev.shell.empty"))
                    .font(.caption)
                    .foregroundStyle(OpalFluidPalette.secondaryText)
            } else {
                VStack(alignment: .leading, spacing: OpalSpacing.sm) {
                    ForEach(dev.shellHistory.prefix(12)) { res in
                        shellResultCard(res)
                    }
                }
            }
        }
        .padding(OpalSpacing.lg)
        .opalGlassSurface(.panel)
    }

    private func shellResultCard(_ res: DevCommandResult) -> some View {
        VStack(alignment: .leading, spacing: OpalSpacing.xs) {
            HStack(spacing: OpalSpacing.sm) {
                Text("$ \(res.command)")
                    .font(.system(size: 11.5, weight: .semibold, design: .monospaced))
                    .foregroundStyle(OpalFluidPalette.brandCyan)
                    .lineLimit(1)

                Spacer()

                StatusBadgeView(
                    text: "exit \(res.exitCode)",
                    color: res.succeeded ? OpalFluidPalette.brandEmerald : OpalFluidPalette.brandRed,
                    font: .system(size: 10, weight: .semibold, design: .monospaced)
                )

                Text("\(res.durationMs) ms")
                    .font(.system(size: 10.5, design: .monospaced))
                    .foregroundStyle(.white.opacity(0.55))

                OpalGlassIconButton(
                    systemName: "doc.on.doc",
                    tint: .white.opacity(0.8),
                    size: 22,
                    iconSize: 10,
                    helpText: OpalL10n.text("dev.common.copy")
                ) {
                    let pb = NSPasteboard.general
                    pb.clearContents()
                    pb.setString(res.combinedOutput, forType: .string)
                    model.showToast(OpalL10n.text("dev.toast.copied"), durationSeconds: 1.8)
                }
            }

            if !res.combinedOutput.isEmpty {
                ScrollView(.horizontal, showsIndicators: false) {
                    Text(res.combinedOutput)
                        .font(.system(size: 11, design: .monospaced))
                        .foregroundStyle(res.succeeded ? Color.white.opacity(0.88) : OpalFluidPalette.brandRed.opacity(0.92))
                        .textSelection(.enabled)
                        .frame(maxWidth: .infinity, alignment: .leading)
                }
                .frame(maxHeight: 180)
            }
        }
        .padding(OpalSpacing.md)
        .background(Color.black.opacity(0.82), in: RoundedRectangle(cornerRadius: OpalRadius.tile, style: .continuous))
        .overlay(
            RoundedRectangle(cornerRadius: OpalRadius.tile, style: .continuous)
                .strokeBorder(Color.white.opacity(0.12), lineWidth: 0.8)
        )
    }
}
