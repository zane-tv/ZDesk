import AppKit
import OpalDeskCore
import SwiftUI

// MARK: - Fluid Palette (LightIsle / iOS 26-Inspired Cool Alabaster & Deep Twilight Slate)

/// Single-source adaptive color palette bridging LightIsle's crisp luminous content cards
/// with Apple Liquid Glass floating navigation and chrome.
enum OpalFluidPalette {
    private static func adaptive(
        light: (Double, Double, Double),
        dark: (Double, Double, Double)
    ) -> Color {
        Color(nsColor: NSColor(name: nil) { appearance in
            let isDark = appearance.bestMatch(from: [.darkAqua, .aqua]) == .darkAqua
            let c = isDark ? dark : light
            return NSColor(
                srgbRed: c.0 / 255.0,
                green: c.1 / 255.0,
                blue: c.2 / 255.0,
                alpha: 1.0
            )
        })
    }

    // ZDesk Liquid Glass — Cool Alabaster & Deep Obsidian-Sapphire
    static let canvasTop = adaptive(light: (242, 246, 252), dark: (11, 16, 27))
    static let canvasBottom = adaptive(light: (234, 240, 250), dark: (16, 24, 42))

    static let cardTop = adaptive(light: (255, 255, 255), dark: (22, 31, 49))
    static let cardBottom = adaptive(light: (247, 250, 255), dark: (17, 24, 39))
    static let cardHover = adaptive(light: (233, 240, 252), dark: (31, 43, 66))

    static let cardItemTop = adaptive(light: (251, 253, 255), dark: (26, 37, 57))
    static let cardItemBottom = adaptive(light: (243, 247, 253), dark: (20, 29, 45))

    static let rim = adaptive(light: (200, 213, 236), dark: (66, 86, 122))
    static let divider = adaptive(light: (213, 222, 238), dark: (52, 68, 96))

    static let brandBlue = adaptive(light: (37, 99, 235), dark: (96, 165, 250))
    static let brandCyan = adaptive(light: (8, 145, 178), dark: (56, 189, 248))
    static let brandViolet = adaptive(light: (124, 58, 237), dark: (167, 139, 250))
    static let brandIndigo = adaptive(light: (79, 70, 229), dark: (129, 140, 248))
    static let brandEmerald = adaptive(light: (16, 138, 96), dark: (52, 211, 153))
    static let brandAmber = adaptive(light: (217, 119, 6), dark: (251, 191, 36))
    static let brandRed = adaptive(light: (220, 38, 38), dark: (248, 113, 113))

    /// Saturated iOS phone-banner green & red for circular call controls.
    static let iosCallGreen = Color(red: 52.0 / 255.0, green: 199.0 / 255.0, blue: 89.0 / 255.0)
    static let iosCallRed = Color(red: 255.0 / 255.0, green: 59.0 / 255.0, blue: 48.0 / 255.0)

    static let secondaryText = adaptive(light: (62, 75, 96), dark: (195, 208, 226))
    static let tertiaryText = adaptive(light: (95, 110, 132), dark: (158, 173, 196))

    static let onAccent = Color.white

    static let cardShadowOpacity: Double = 0.06
    static let cardShadowRadius: CGFloat = 14
    static let cardShadowY: CGFloat = 4
}

// MARK: - Section Accent Environment Key

private struct OpalSectionAccentKey: EnvironmentKey {
    static let defaultValue: Color = OpalFluidPalette.brandBlue
}

extension EnvironmentValues {
    var opalAccent: Color {
        get { self[OpalSectionAccentKey.self] }
        set { self[OpalSectionAccentKey.self] = newValue }
    }
}

// MARK: - Spatial & Geometric Tokens (Single Source of Truth)

/// Continuous squircle corner radius scale shared across all macOS OpalDesk windows, cards, and controls.
enum OpalRadius {
    /// Immersive overlay dialogs & floating call HUD banner.
    static let stageOverlay: CGFloat = 30
    /// Primary elevated content panels & floating sidebar rail.
    static let panel: CGFloat = 26
    /// Floating standalone popout window outer corner radius.
    static let popoutWindow: CGFloat = 26
    /// Nested luminous cards, sheet hero blocks, grouped settings containers.
    static let card: CGFloat = 22
    /// Interactive tiles, history cards, file grid tiles, inline callout banners.
    static let tile: CGFloat = 18
    /// Controls, buttons, search inputs, text editors, sidebar selection pills.
    static let control: CGFloat = 14
    /// Compact thumbnails, artwork icons, small inner indicators.
    static let thumbnail: CGFloat = 10
}

/// Consistent spacing rhythm derived from a 4pt layout grid.
enum OpalSpacing {
    static let xxs: CGFloat = 4
    static let xs: CGFloat = 6
    static let sm: CGFloat = 8
    static let md: CGFloat = 12
    static let lg: CGFloat = 16
    static let xl: CGFloat = 20
    static let xxl: CGFloat = 24
}

/// Standard hit-target and icon dimensions respecting Apple HIG minimum targets.
enum OpalControlSize {
    static let iconButtonCompact: CGFloat = 28
    static let iconButtonRegular: CGFloat = 32
    static let badgeIconSmall: CGFloat = 32
    static let badgeIconMedium: CGFloat = 38
    static let badgeIconHero: CGFloat = 46
    static let appIconLarge: CGFloat = 56
}

/// Fluid spring motion curves aligned with LightIsle; helpers collapse cleanly under Reduce Motion.
enum OpalMotion {
    static let quick: Animation = .easeOut(duration: 0.16)
    static let hover: Animation = .easeOut(duration: 0.15)
    static let smooth: Animation = .spring(response: 0.30, dampingFraction: 0.86)
    static let fluid: Animation = .spring(response: 0.28, dampingFraction: 0.86)
    static let navigation: Animation = .spring(response: 0.36, dampingFraction: 0.88)

    static func animation(_ preferred: Animation, reduceMotion: Bool) -> Animation? {
        reduceMotion ? nil : preferred
    }
}

/// Semantic color and deterministic identity palette tokens (Light/Dark + High Contrast adaptive).
enum OpalPalette {
    static let appMonogramColors: [Color] = [
        OpalFluidPalette.brandBlue,
        OpalFluidPalette.brandCyan,
        OpalFluidPalette.brandIndigo,
        OpalFluidPalette.brandAmber,
        OpalFluidPalette.brandViolet,
        OpalFluidPalette.brandEmerald,
        .pink,
        .teal,
    ]

    static func monogramColor(for key: String) -> Color {
        let stableHash = key.unicodeScalars.reduce(UInt64(5381)) { acc, scalar in
            ((acc << 5) &+ acc) &+ UInt64(scalar.value)
        }
        return appMonogramColors[Int(stableHash % UInt64(appMonogramColors.count))]
    }
}

extension ActiveTransportKind {
    var badgeColor: Color {
        switch self {
        case .wiredUSB: return OpalFluidPalette.brandBlue
        case .wirelessADB: return OpalFluidPalette.brandAmber
        case .wirelessWiFi: return OpalFluidPalette.brandEmerald
        }
    }
}

/// Minimal dark canvas chrome color matching the projected Android display stage.
enum CanvasTheme {
    /// Deep slate-obsidian canvas `#0B0E14` matching dark projected display chrome.
    static let canvasBackground = Color(red: 0.043, green: 0.055, blue: 0.078)
    static let canvasNSColor = NSColor(calibratedRed: 0.043, green: 0.055, blue: 0.078, alpha: 1.0)
}

/// Unified native macOS `NSOpenPanel` helper for selecting an `adb` binary without duplicating dialog setup.
@MainActor
enum OpalFilePanels {
    static func pickAdbExecutable() -> URL? {
        let panel = NSOpenPanel()
        panel.title = OpalL10n.text("app.adb.panel_title")
        panel.canChooseFiles = true
        panel.canChooseDirectories = false
        panel.allowsMultipleSelection = false
        panel.showsHiddenFiles = true
        return panel.runModal() == .OK ? panel.url : nil
    }
}
