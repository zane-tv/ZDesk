import AppKit
import OpalDeskCore
import SwiftUI

/// Live `adb logcat` viewer with 2,000-entry rolling buffer, level/package/keyword filters,
/// pause/resume, clear, copy, and `NSSavePanel` file export.
struct DeveloperLogcatPane: View {
    @Bindable var model: AppModel

    var body: some View {
        @Bindable var dev = model.dev
        let entries = dev.filteredLogcatEntries

        VStack(alignment: .leading, spacing: OpalSpacing.md) {
            headerToolbar(filteredCount: entries.count, totalCount: dev.logcatEntries.count)
            filterBar
            logTerminalSurface(entries: entries)
        }
        .padding(OpalSpacing.lg)
        .opalGlassSurface(.panel)
    }

    private func headerToolbar(filteredCount: Int, totalCount: Int) -> some View {
        @Bindable var dev = model.dev

        return HStack(spacing: OpalSpacing.sm) {
            OpalSectionHeader(
                title: OpalL10n.text("dev.logcat.title"),
                systemImage: "text.alignleft",
                badgeText: "\(filteredCount)/\(totalCount)",
                badgeColor: dev.isLogcatRunning ? OpalFluidPalette.brandEmerald : OpalFluidPalette.secondaryText
            ) {
                HStack(spacing: OpalSpacing.xs) {
                    if dev.isLogcatRunning {
                        Button {
                            model.stopDeveloperLogcat()
                        } label: {
                            Label(OpalL10n.text("dev.logcat.stop"), systemImage: "stop.fill")
                        }
                        .buttonStyle(OpalLiquidButtonStyle(variant: .destructive, size: .small, isPill: true))
                    } else {
                        Button {
                            model.startDeveloperLogcat()
                        } label: {
                            Label(OpalL10n.text("dev.logcat.start"), systemImage: "play.fill")
                        }
                        .buttonStyle(OpalLiquidButtonStyle(variant: .emerald, size: .small, isPill: true))
                    }

                    Button {
                        dev.isLogcatPaused.toggle()
                    } label: {
                        Label(
                            dev.isLogcatPaused ? OpalL10n.text("dev.logcat.resume") : OpalL10n.text("dev.logcat.pause"),
                            systemImage: dev.isLogcatPaused ? "play.circle" : "pause.circle"
                        )
                    }
                    .buttonStyle(OpalLiquidButtonStyle(variant: .secondary, size: .small, isPill: true))
                    .disabled(!dev.isLogcatRunning)

                    Button {
                        model.clearDeveloperLogcat()
                    } label: {
                        Label(OpalL10n.text("dev.logcat.clear"), systemImage: "trash")
                    }
                    .buttonStyle(OpalLiquidButtonStyle(variant: .secondary, size: .small, isPill: true))

                    Button {
                        copyVisibleLogcat()
                    } label: {
                        Label(OpalL10n.text("dev.common.copy"), systemImage: "doc.on.doc")
                    }
                    .buttonStyle(OpalLiquidButtonStyle(variant: .secondary, size: .small, isPill: true))
                    .disabled(dev.filteredLogcatEntries.isEmpty)

                    Button {
                        model.exportDeveloperLogcat()
                    } label: {
                        Label(OpalL10n.text("dev.logcat.save"), systemImage: "square.and.arrow.down")
                    }
                    .buttonStyle(OpalLiquidButtonStyle(variant: .secondary, size: .small, isPill: true))
                    .disabled(dev.filteredLogcatEntries.isEmpty)
                }
            }
        }
    }

    private var filterBar: some View {
        @Bindable var dev = model.dev

        return ViewThatFits(in: .horizontal) {
            HStack(spacing: OpalSpacing.sm) {
                levelSegmentedPicker
                OpalSearchField(
                    placeholder: OpalL10n.text("dev.logcat.package_placeholder"),
                    text: $dev.logcatPackageFilter
                )
                .frame(minWidth: 160, maxWidth: 230)
                OpalSearchField(
                    placeholder: OpalL10n.text("dev.logcat.keyword_placeholder"),
                    text: $dev.logcatKeywordFilter
                )
                .frame(minWidth: 160)
                Toggle(OpalL10n.text("dev.logcat.autoscroll"), isOn: $dev.logcatAutoScroll)
                    .toggleStyle(.switch)
                    .controlSize(.mini)
                    .font(.caption)
                    .fixedSize()
            }

            VStack(alignment: .leading, spacing: OpalSpacing.sm) {
                HStack(spacing: OpalSpacing.sm) {
                    levelSegmentedPicker
                    Spacer()
                    Toggle(OpalL10n.text("dev.logcat.autoscroll"), isOn: $dev.logcatAutoScroll)
                        .toggleStyle(.switch)
                        .controlSize(.mini)
                        .font(.caption)
                }
                HStack(spacing: OpalSpacing.sm) {
                    OpalSearchField(
                        placeholder: OpalL10n.text("dev.logcat.package_placeholder"),
                        text: $dev.logcatPackageFilter
                    )
                    OpalSearchField(
                        placeholder: OpalL10n.text("dev.logcat.keyword_placeholder"),
                        text: $dev.logcatKeywordFilter
                    )
                }
            }
        }
    }

    private var levelSegmentedPicker: some View {
        @Bindable var dev = model.dev
        return OpalSegmentedControl(
            selection: $dev.logcatMinLevel,
            options: LogcatLevel.allCases.map { lvl in
                OpalSegmentOption(value: lvl, label: lvl.shortCode, accessibilityLabel: lvl.displayName)
            },
            compact: true
        )
    }

    private func logTerminalSurface(entries: [LogcatEntry]) -> some View {
        VStack(alignment: .leading, spacing: 0) {
            if entries.isEmpty {
                VStack(spacing: OpalSpacing.xs) {
                    Image(systemName: model.dev.isLogcatRunning ? "waveform" : "terminal")
                        .font(.system(size: 22, weight: .medium))
                        .foregroundStyle(.white.opacity(0.42))
                    Text(
                        model.dev.isLogcatRunning
                            ? OpalL10n.text("dev.logcat.empty_running")
                            : OpalL10n.text("dev.logcat.empty_idle")
                    )
                    .font(.caption)
                    .foregroundStyle(.white.opacity(0.62))
                }
                .frame(maxWidth: .infinity, minHeight: 280)
            } else {
                ScrollViewReader { proxy in
                    ScrollView([.vertical, .horizontal]) {
                        LazyVStack(alignment: .leading, spacing: 3) {
                            ForEach(entries) { entry in
                                logRow(entry)
                                    .id(entry.id)
                            }
                        }
                        .padding(OpalSpacing.md)
                    }
                    .frame(minHeight: 320, maxHeight: 460)
                    .onChange(of: entries.last?.id) { _, lastId in
                        guard model.dev.logcatAutoScroll, !model.dev.isLogcatPaused, let lastId else { return }
                        proxy.scrollTo(lastId, anchor: .bottom)
                    }
                }
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(Color.black.opacity(0.86), in: RoundedRectangle(cornerRadius: OpalRadius.card, style: .continuous))
        .overlay(
            RoundedRectangle(cornerRadius: OpalRadius.card, style: .continuous)
                .strokeBorder(Color.white.opacity(0.14), lineWidth: 0.9)
        )
    }

    private func logRow(_ entry: LogcatEntry) -> some View {
        HStack(alignment: .top, spacing: 7) {
            Text(entry.timestamp)
                .foregroundStyle(.white.opacity(0.46))
                .fixedSize()

            Text(entry.level.shortCode)
                .font(.system(size: 10, weight: .bold, design: .monospaced))
                .foregroundStyle(color(for: entry.level))
                .frame(width: 16, alignment: .center)
                .background(color(for: entry.level).opacity(0.18), in: RoundedRectangle(cornerRadius: 4, style: .continuous))

            Text("\(entry.pid)")
                .foregroundStyle(.white.opacity(0.42))
                .frame(width: 44, alignment: .trailing)

            if !entry.tag.isEmpty {
                Text(entry.tag)
                    .foregroundStyle(OpalFluidPalette.brandCyan.opacity(0.92))
                    .frame(minWidth: 90, alignment: .leading)
            }

            Text(entry.message)
                .foregroundStyle(messageColor(for: entry.level))
                .textSelection(.enabled)
        }
        .font(.system(size: 11, design: .monospaced))
    }

    private func color(for level: LogcatLevel) -> Color {
        switch level {
        case .verbose: return Color.white.opacity(0.55)
        case .debug: return OpalFluidPalette.brandCyan
        case .info: return OpalFluidPalette.brandEmerald
        case .warn: return OpalFluidPalette.brandAmber
        case .error: return OpalFluidPalette.brandRed
        case .fatal: return Color.pink
        }
    }

    private func messageColor(for level: LogcatLevel) -> Color {
        switch level {
        case .error, .fatal: return OpalFluidPalette.brandRed.opacity(0.95)
        case .warn: return OpalFluidPalette.brandAmber.opacity(0.95)
        default: return Color.white.opacity(0.90)
        }
    }

    private func copyVisibleLogcat() {
        let text = model.dev.filteredLogcatEntries.map { $0.formattedLine() }.joined(separator: "\n")
        let pb = NSPasteboard.general
        pb.clearContents()
        pb.setString(text, forType: .string)
        model.showToast(OpalL10n.text("dev.toast.copied"), durationSeconds: 2.0)
    }
}
