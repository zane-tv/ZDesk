import AppKit
import OpalDeskCore
import SwiftUI

/// Collapsible translucent Obsidian-Sapphire Liquid Glass Dev HUD rendered inside `DisplayWindowView`
/// exclusively when `model.preferences.developerModeEnabled` is `true`.
struct DisplayDevHudOverlay: View {
    @Bindable var model: AppModel
    let onOpenLogcat: () -> Void
    let onClose: () -> Void

    var body: some View {
        let fps = model.videoMetrics.currentFPS
        let mbps = model.videoMetrics.bitrateKbps / 1000.0
        let rtt = model.rttMs
        let dropped = model.videoMetrics.droppedFrames
        let audio = model.dev.latestAudioMetrics
        let hasAdbTarget = model.resolvedDeveloperSerial != nil
        let layoutBoundsOn = model.dev.uiDebug.layoutBounds

        VStack(alignment: .leading, spacing: OpalSpacing.sm) {
            HStack(spacing: OpalSpacing.xs) {
                Image(systemName: "hammer.fill")
                    .font(.system(size: 11, weight: .semibold))
                    .foregroundStyle(OpalFluidPalette.brandAmber)
                Text(OpalL10n.text("dev.hud.title"))
                    .font(.system(size: 11.5, weight: .semibold))
                    .foregroundStyle(.white)

                Spacer(minLength: 6)

                if audio.isPrebuffering && audio.isConfigured && !audio.isMuted {
                    StatusBadgeView(
                        text: OpalL10n.text("dev.telemetry.audio_priming"),
                        color: OpalFluidPalette.brandAmber,
                        font: .system(size: 9.5, weight: .semibold)
                    )
                }

                OpalGlassIconButton(
                    systemName: "xmark",
                    tint: .white.opacity(0.75),
                    size: 20,
                    iconSize: 9.5,
                    helpText: OpalL10n.text("common.dismiss_tip"),
                    action: onClose
                )
            }

            HStack(spacing: 8) {
                hudMetric(label: "FPS", value: String(format: "%.0f", fps), tint: OpalFluidPalette.brandEmerald)
                hudMetric(label: "Mbps", value: String(format: "%.1f", mbps), tint: OpalFluidPalette.brandBlue)
                hudMetric(label: "RTT", value: String(format: "%.0fms", rtt), tint: OpalFluidPalette.brandViolet)
                hudMetric(label: "Drop", value: "\(dropped)", tint: dropped > 0 ? OpalFluidPalette.brandAmber : .white.opacity(0.85))
                hudMetric(
                    label: "Audio",
                    value: "\(audio.bufferedPackets)p/\(audio.underrunCount)u",
                    tint: OpalFluidPalette.brandCyan
                )
            }

            Divider().overlay(Color.white.opacity(0.14))

            HStack(spacing: 6) {
                Button {
                    model.setDeveloperLayoutBounds(!layoutBoundsOn)
                } label: {
                    HStack(spacing: 4) {
                        Image(systemName: "viewfinder")
                            .font(.system(size: 10.5, weight: .semibold))
                        Text(OpalL10n.text("dev.hud.layout_bounds"))
                            .font(.system(size: 10.5, weight: .semibold))
                            .lineLimit(1)
                    }
                    .padding(.horizontal, 9)
                    .frame(height: 24)
                    .background(
                        layoutBoundsOn ? OpalFluidPalette.brandCyan.opacity(0.28) : Color.white.opacity(0.12),
                        in: Capsule()
                    )
                    .foregroundStyle(layoutBoundsOn ? OpalFluidPalette.brandCyan : .white.opacity(0.92))
                }
                .buttonStyle(.plain)
                .disabled(!hasAdbTarget)
                .opacity(hasAdbTarget ? 1.0 : 0.45)
                .help(OpalL10n.text("dev.ui.layout_bounds_sub"))

                Button(action: onOpenLogcat) {
                    HStack(spacing: 4) {
                        Image(systemName: "terminal.fill")
                            .font(.system(size: 10.5, weight: .semibold))
                        Text(OpalL10n.text("dev.hud.open_logcat"))
                            .font(.system(size: 10.5, weight: .semibold))
                            .lineLimit(1)
                    }
                    .padding(.horizontal, 9)
                    .frame(height: 24)
                    .background(OpalFluidPalette.brandAmber.opacity(0.24), in: Capsule())
                    .foregroundStyle(OpalFluidPalette.brandAmber)
                }
                .buttonStyle(.plain)
                .help(OpalL10n.text("dev.hud.open_logcat_help"))
            }
        }
        .padding(.horizontal, 12)
        .padding(.vertical, 10)
        .frame(width: 312)
        .background(Color(red: 0.08, green: 0.11, blue: 0.16).opacity(0.88), in: RoundedRectangle(cornerRadius: 16, style: .continuous))
        .overlay(
            RoundedRectangle(cornerRadius: 16, style: .continuous)
                .strokeBorder(Color.white.opacity(0.18), lineWidth: 0.9)
        )
        .shadow(color: .black.opacity(0.35), radius: 14, y: 6)
        .onAppear {
            model.syncDeveloperTargetDevice()
            if model.resolvedDeveloperSerial != nil {
                model.refreshDeveloperUiDebugState()
            }
        }
    }

    private func hudMetric(label: String, value: String, tint: Color) -> some View {
        VStack(alignment: .leading, spacing: 1) {
            Text(label)
                .font(.system(size: 9, weight: .medium))
                .foregroundStyle(.white.opacity(0.55))
            Text(value)
                .font(.system(size: 11, weight: .bold, design: .monospaced))
                .foregroundStyle(tint)
                .lineLimit(1)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}
