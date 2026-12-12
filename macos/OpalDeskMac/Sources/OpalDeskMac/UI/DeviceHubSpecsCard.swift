import OpalDeskCore
import SwiftUI

// MARK: - AppModel Hardware Specs Accessors

extension AppModel {
    /// Active `DeviceStatePayload` supplying live hardware telemetry:
    /// prefers authenticated main cast session, then primary companion, then any connected background device.
    public var activeDeviceStateForSpecs: DeviceStatePayload {
        if isAuthenticated, let s = deviceState.specs, s.hasAnySpecs {
            return deviceState
        }
        if let s = companionDeviceState.specs, s.hasAnySpecs {
            return companionDeviceState
        }
        if let s = deviceState.specs, s.hasAnySpecs {
            return deviceState
        }
        for id in deviceConnections.fingerprints {
            if let manager = deviceConnections.existing(id),
               manager.isAuthenticated,
               let s = manager.latestDeviceState.specs,
               s.hasAnySpecs
            {
                return manager.latestDeviceState
            }
        }
        return isAuthenticated ? deviceState : companionDeviceState
    }

    /// Latest non-empty `DeviceHardwareSpecs` from the connected Android host, if reported.
    public var activeDeviceSpecs: DeviceHardwareSpecs? {
        guard let specs = activeDeviceStateForSpecs.specs, specs.hasAnySpecs else { return nil }
        return specs
    }
}

// MARK: - Device Hardware Specifications Card

/// Collapsible Liquid Glass hardware specification panel displayed in the macOS Device Hub
/// whenever the connected Android device reports `DEVICE_STATE.specs`.
struct DeviceHardwareSpecsCard: View {
    let specs: DeviceHardwareSpecs
    let deviceState: DeviceStatePayload
    let isCasting: Bool
    let streamWidth: Int
    let streamHeight: Int
    let streamFps: Int

    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var isExpanded: Bool = true

    private struct SpecTile: Identifiable {
        let id: String
        let icon: String
        let tint: Color
        let label: String
        let value: String
    }

    private var specTiles: [SpecTile] {
        var tiles: [SpecTile] = []

        let modelText = specs.displayModelName.isEmpty ? deviceState.deviceName : specs.displayModelName
        if !modelText.isEmpty {
            tiles.append(SpecTile(
                id: "model",
                icon: "iphone.gen3",
                tint: OpalFluidPalette.brandBlue,
                label: OpalL10n.text("hub.specs.model"),
                value: modelText
            ))
        }

        if let osText = formattedOsSummary {
            tiles.append(SpecTile(
                id: "os",
                icon: "gearshape.2.fill",
                tint: OpalFluidPalette.brandEmerald,
                label: OpalL10n.text("hub.specs.os"),
                value: osText
            ))
        }

        if let cpuText = formattedProcessorSummary {
            tiles.append(SpecTile(
                id: "cpu",
                icon: "cpu",
                tint: OpalFluidPalette.brandViolet,
                label: OpalL10n.text("hub.specs.processor"),
                value: cpuText
            ))
        }

        if let displayText = formattedDisplaySummary {
            tiles.append(SpecTile(
                id: "display",
                icon: "display",
                tint: OpalFluidPalette.brandCyan,
                label: OpalL10n.text("hub.specs.display"),
                value: displayText
            ))
        }

        if let batteryText = formattedBatterySummary {
            let lowBattery = deviceState.batteryPct >= 0 && deviceState.batteryPct <= 20 && !specs.batteryCharging
            let batteryTint: Color = specs.batteryCharging
                ? OpalFluidPalette.brandEmerald
                : (lowBattery ? OpalFluidPalette.brandRed : OpalFluidPalette.brandAmber)
            tiles.append(SpecTile(
                id: "battery",
                icon: specs.batteryCharging ? "battery.100percent.bolt" : "battery.75percent",
                tint: batteryTint,
                label: OpalL10n.text("hub.specs.battery"),
                value: batteryText
            ))
        }

        if isCasting, streamWidth > 0, streamHeight > 0 {
            let fpsPart = streamFps > 0 ? " · \(streamFps) FPS" : ""
            tiles.append(SpecTile(
                id: "stream",
                icon: "dot.radiowaves.left.and.right",
                tint: OpalFluidPalette.brandIndigo,
                label: OpalL10n.text("hub.specs.stream"),
                value: "\(streamWidth)×\(streamHeight)\(fpsPart)"
            ))
        } else {
            tiles.append(SpecTile(
                id: "link",
                icon: "dot.radiowaves.left.and.right",
                tint: OpalFluidPalette.brandIndigo,
                label: OpalL10n.text("hub.specs.link"),
                value: OpalL10n.text("hub.specs.companion_link")
            ))
        }

        return tiles
    }

    var body: some View {
        VStack(alignment: .leading, spacing: OpalSpacing.md) {
            Button {
                withAnimation(OpalMotion.animation(OpalMotion.smooth, reduceMotion: reduceMotion)) {
                    isExpanded.toggle()
                }
            } label: {
                HStack(spacing: OpalSpacing.sm) {
                    OpalIconBadge(
                        systemName: "cpu.fill",
                        tint: OpalFluidPalette.brandCyan,
                        size: 30,
                        iconSize: 13.5,
                        cornerRadius: 9
                    )

                    Text(OpalL10n.text("hub.specs.title"))
                        .font(.subheadline.weight(.semibold))
                        .foregroundStyle(.primary)
                        .lineLimit(1)

                    if !specs.androidRelease.isEmpty {
                        StatusBadgeView(
                            text: OpalL10n.format("hub.specs.android_badge_fmt", specs.androidRelease),
                            color: OpalFluidPalette.brandCyan,
                            horizontalPadding: 7,
                            verticalPadding: 2
                        )
                    }

                    Spacer(minLength: OpalSpacing.xs)

                    Image(systemName: "chevron.down")
                        .font(.system(size: 11, weight: .semibold))
                        .foregroundStyle(OpalFluidPalette.secondaryText)
                        .rotationEffect(.degrees(isExpanded ? 0 : -90))
                }
                .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .help(OpalL10n.text("hub.specs.expand_help"))

            if isExpanded {
                if !specTiles.isEmpty {
                    LazyVGrid(
                        columns: [
                            GridItem(.flexible(), spacing: OpalSpacing.sm),
                            GridItem(.flexible(), spacing: OpalSpacing.sm),
                        ],
                        spacing: OpalSpacing.sm
                    ) {
                        ForEach(specTiles) { tile in
                            specTileView(tile)
                        }
                    }
                }

                if specs.ramTotalMb > 0 || specs.storageTotalMb > 0 {
                    VStack(spacing: OpalSpacing.sm) {
                        if specs.ramTotalMb > 0 {
                            capacityBarRow(
                                icon: "memorychip",
                                label: OpalL10n.text("hub.specs.ram"),
                                usedMb: specs.ramUsedMb,
                                totalMb: specs.ramTotalMb,
                                fraction: specs.ramUsedFraction,
                                startColor: OpalFluidPalette.brandBlue,
                                endColor: OpalFluidPalette.brandCyan
                            )
                        }
                        if specs.storageTotalMb > 0 {
                            capacityBarRow(
                                icon: "internaldrive",
                                label: OpalL10n.text("hub.specs.storage"),
                                usedMb: specs.storageUsedMb,
                                totalMb: specs.storageTotalMb,
                                fraction: specs.storageUsedFraction,
                                startColor: OpalFluidPalette.brandIndigo,
                                endColor: OpalFluidPalette.brandViolet
                            )
                        }
                    }
                    .padding(.top, 2)
                }
            }
        }
        .padding(OpalSpacing.md)
        .opalGlassSurface(.inset, cornerRadius: OpalRadius.card, tint: OpalFluidPalette.brandCyan)
    }

    // MARK: - Subviews

    private func specTileView(_ tile: SpecTile) -> some View {
        VStack(alignment: .leading, spacing: 4) {
            HStack(spacing: 5) {
                Image(systemName: tile.icon)
                    .font(.system(size: 10.5, weight: .semibold))
                    .foregroundStyle(tile.tint)
                    .frame(width: 13)
                Text(tile.label)
                    .font(.system(size: 10.5, weight: .medium))
                    .foregroundStyle(OpalFluidPalette.secondaryText)
                    .lineLimit(1)
            }
            Text(tile.value)
                .font(.system(size: 12, weight: .semibold))
                .monospacedDigit()
                .foregroundStyle(.primary)
                .lineLimit(2)
                .minimumScaleFactor(0.84)
                .fixedSize(horizontal: false, vertical: true)
        }
        .frame(maxWidth: .infinity, minHeight: 42, alignment: .topLeading)
        .padding(.horizontal, 10)
        .padding(.vertical, 8)
        .opalGlassSurface(.card, cornerRadius: OpalRadius.control)
    }

    private func capacityBarRow(
        icon: String,
        label: String,
        usedMb: Int64,
        totalMb: Int64,
        fraction: Double,
        startColor: Color,
        endColor: Color
    ) -> some View {
        let clamped = min(max(fraction, 0), 1)
        let pct = Int((clamped * 100).rounded())
        let barColors: [Color] = {
            if clamped >= 0.92 { return [OpalFluidPalette.brandRed, OpalFluidPalette.brandAmber] }
            if clamped >= 0.80 { return [OpalFluidPalette.brandAmber, OpalFluidPalette.brandAmber.opacity(0.82)] }
            return [startColor, endColor]
        }()

        return VStack(alignment: .leading, spacing: 5) {
            HStack(spacing: OpalSpacing.xs) {
                Image(systemName: icon)
                    .font(.system(size: 11, weight: .semibold))
                    .foregroundStyle(barColors[0])
                    .frame(width: 14)
                Text(label)
                    .font(.system(size: 11.5, weight: .semibold))
                    .foregroundStyle(.primary)
                    .lineLimit(1)
                Spacer(minLength: OpalSpacing.xs)
                Text("\(Self.formatCapacityMb(usedMb)) / \(Self.formatCapacityMb(totalMb)) · \(pct)%")
                    .font(.system(size: 11, weight: .medium))
                    .monospacedDigit()
                    .foregroundStyle(OpalFluidPalette.secondaryText)
                    .lineLimit(1)
                    .minimumScaleFactor(0.85)
            }

            GeometryReader { geo in
                ZStack(alignment: .leading) {
                    Capsule(style: .continuous)
                        .fill(Color.primary.opacity(0.08))
                    Capsule(style: .continuous)
                        .fill(LinearGradient(colors: barColors, startPoint: .leading, endPoint: .trailing))
                        .frame(width: max(clamped > 0 ? 6 : 0, geo.size.width * clamped))
                }
            }
            .frame(height: 6)
        }
        .padding(.horizontal, 10)
        .padding(.vertical, 8)
        .opalGlassSurface(.card, cornerRadius: OpalRadius.control)
    }

    // MARK: - Formatting Helpers

    private var formattedOsSummary: String? {
        let rel = specs.androidRelease.trimmingCharacters(in: .whitespacesAndNewlines)
        if !rel.isEmpty && specs.androidSdk > 0 {
            return OpalL10n.format("hub.specs.os_value_fmt", rel, specs.androidSdk)
        }
        if !rel.isEmpty {
            return OpalL10n.format("hub.specs.android_badge_fmt", rel)
        }
        if specs.androidSdk > 0 {
            return OpalL10n.format("hub.specs.os_sdk_only_fmt", specs.androidSdk)
        }
        return nil
    }

    private var formattedProcessorSummary: String? {
        var parts: [String] = []
        let chip = specs.displayProcessorName
        if !chip.isEmpty { parts.append(chip) }
        if specs.cpuCores > 0 {
            parts.append(OpalL10n.format("hub.specs.cores_fmt", specs.cpuCores))
        }
        let abi = specs.abi.trimmingCharacters(in: .whitespacesAndNewlines)
        if !abi.isEmpty { parts.append(abi) }
        return parts.isEmpty ? nil : parts.joined(separator: " · ")
    }

    private var formattedDisplaySummary: String? {
        guard specs.screenWidth > 0, specs.screenHeight > 0 else { return nil }
        let base = "\(specs.screenWidth)×\(specs.screenHeight)"
        return specs.screenRefreshHz > 0 ? "\(base) · \(specs.screenRefreshHz)Hz" : base
    }

    private var formattedBatterySummary: String? {
        var parts: [String] = []
        if deviceState.batteryPct >= 0 {
            parts.append("\(deviceState.batteryPct)%")
        }
        if let temp = specs.validBatteryTempC {
            parts.append(String(format: "%.1f°C", temp))
        }
        if specs.batteryCharging {
            parts.append(OpalL10n.text("hub.specs.charging"))
        }
        return parts.isEmpty ? nil : parts.joined(separator: " · ")
    }

    private static func formatCapacityMb(_ mb: Int64) -> String {
        let safeMb = max(0, mb)
        if safeMb < 1024 {
            return "\(safeMb) MB"
        }
        let gb = Double(safeMb) / 1024.0
        return String(format: "%.1f GB", gb)
    }
}
