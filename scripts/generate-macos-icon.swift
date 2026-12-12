import AppKit
import CoreGraphics
import Foundation

enum IconGeneratorError: Error, CustomStringConvertible {
    case invalidArguments(program: String)
    case masterImageMissing(path: String)
    case bitmapCreationFailed(px: Int)
    case graphicsContextFailed(px: Int)
    case gradientCreationFailed
    case pngEncodingFailed(px: Int)

    var description: String {
        switch self {
        case .invalidArguments(let program):
            return """
            Usage:
              swift \(program) <output-iconset-dir>
              swift \(program) --android <helper-res-dir>
            """
        case .masterImageMissing(let path):
            return "Master ZDesk icon artwork not found at \(path)"
        case .bitmapCreationFailed(let px):
            return "Failed to allocate \(px)x\(px) RGBA bitmap buffer"
        case .graphicsContextFailed(let px):
            return "Failed to create NSGraphicsContext for \(px)x\(px) icon"
        case .gradientCreationFailed:
            return "Failed to create CGGradient"
        case .pngEncodingFailed(let px):
            return "Failed to encode \(px)x\(px) bitmap as PNG"
        }
    }
}

enum RenderStyle {
    case macOSSquircle
    case androidLegacyRounded
    case androidAdaptiveBackground
    case androidAdaptiveForeground
}

let macIconSpecs: [(px: Int, filename: String)] = [
    (16, "icon_16x16.png"),
    (32, "icon_16x16@2x.png"),
    (32, "icon_32x32.png"),
    (64, "icon_32x32@2x.png"),
    (128, "icon_128x128.png"),
    (256, "icon_128x128@2x.png"),
    (256, "icon_256x256.png"),
    (512, "icon_256x256@2x.png"),
    (512, "icon_512x512.png"),
    (1024, "icon_512x512@2x.png"),
]

let androidLegacySpecs: [(dir: String, px: Int)] = [
    ("mipmap-mdpi", 48),
    ("mipmap-hdpi", 72),
    ("mipmap-xhdpi", 96),
    ("mipmap-xxhdpi", 144),
    ("mipmap-xxxhdpi", 192),
]

let androidAdaptiveSpecs: [(dir: String, px: Int)] = [
    ("mipmap-mdpi", 108),
    ("mipmap-hdpi", 162),
    ("mipmap-xhdpi", 216),
    ("mipmap-xxhdpi", 324),
    ("mipmap-xxxhdpi", 432),
]

func makeRGBA(_ r: CGFloat, _ g: CGFloat, _ b: CGFloat, _ a: CGFloat) -> CGColor {
    CGColor(red: r, green: g, blue: b, alpha: a)
}

func roundedPath(_ rect: CGRect, radius: CGFloat) -> CGPath {
    NSBezierPath(roundedRect: rect, xRadius: radius, yRadius: radius).cgPath
}

func resolveAssetURL(_ relativePath: String) -> URL {
    let scriptURL = URL(fileURLWithPath: CommandLine.arguments[0]).standardizedFileURL
    let repoRoot = scriptURL.deletingLastPathComponent().deletingLastPathComponent()
    return repoRoot.appendingPathComponent(relativePath)
}

func loadOptionalCGImage(at relativePath: String) -> CGImage? {
    let url = resolveAssetURL(relativePath)
    guard let nsImage = NSImage(contentsOf: url) else { return nil }
    var rect = CGRect(origin: .zero, size: nsImage.size)
    return nsImage.cgImage(forProposedRect: &rect, context: nil, hints: nil)
}

func loadMasterCGImage() throws -> CGImage {
    let url = resolveAssetURL("site/assets/zdesk-icon-master.png")
    guard let nsImage = NSImage(contentsOf: url) else {
        throw IconGeneratorError.masterImageMissing(path: url.path)
    }
    var rect = CGRect(origin: .zero, size: nsImage.size)
    guard let cg = nsImage.cgImage(forProposedRect: &rect, context: nil, hints: nil) else {
        throw IconGeneratorError.masterImageMissing(path: url.path)
    }
    return cg
}

/// Extracts the Layered Glass Prism 'Z' cleanly with zero dark background halo using
/// border-seeded BFS flood-fill (the prism's glowing silver-blue glass rim forms a crisp closed boundary).
func makeForegroundCutout(from master: CGImage) -> CGImage? {
    let w = master.width
    let h = master.height
    let bytesPerPixel = 4
    let bytesPerRow = w * bytesPerPixel
    var data = [UInt8](repeating: 0, count: h * bytesPerRow)
    let colorSpace = CGColorSpaceCreateDeviceRGB()
    guard let ctx = CGContext(
        data: &data,
        width: w,
        height: h,
        bitsPerComponent: 8,
        bytesPerRow: bytesPerRow,
        space: colorSpace,
        bitmapInfo: CGImageAlphaInfo.premultipliedLast.rawValue
    ) else { return nil }
    ctx.draw(master, in: CGRect(x: 0, y: 0, width: w, height: h))

    let total = w * h
    var isBg = [Bool](repeating: false, count: total)
    var queue = [Int]()
    queue.reserveCapacity(total / 2)

    @inline(__always)
    func isDarkBackdrop(_ pixelIndex: Int) -> Bool {
        let i = pixelIndex * 4
        let r = Int(data[i])
        let g = Int(data[i + 1])
        let b = Int(data[i + 2])
        let mx = max(r, max(g, b))
        let mn = min(r, min(g, b))
        let chroma = mx - mn
        // Pure obsidian backdrop stays dark (b <= 72, r <= 42) and low-saturation (chroma <= 42)
        return r <= 42 && g <= 52 && b <= 74 && chroma <= 44
    }

    for x in 0..<w {
        for y in [0, h - 1] {
            let p = y * w + x
            if !isBg[p] && isDarkBackdrop(p) {
                isBg[p] = true
                queue.append(p)
            }
        }
    }
    for y in 0..<h {
        for x in [0, w - 1] {
            let p = y * w + x
            if !isBg[p] && isDarkBackdrop(p) {
                isBg[p] = true
                queue.append(p)
            }
        }
    }

    var head = 0
    while head < queue.count {
        let p = queue[head]
        head += 1
        let x = p % w
        let y = p / w
        if x > 0 {
            let n = p - 1
            if !isBg[n] && isDarkBackdrop(n) { isBg[n] = true; queue.append(n) }
        }
        if x + 1 < w {
            let n = p + 1
            if !isBg[n] && isDarkBackdrop(n) { isBg[n] = true; queue.append(n) }
        }
        if y > 0 {
            let n = p - w
            if !isBg[n] && isDarkBackdrop(n) { isBg[n] = true; queue.append(n) }
        }
        if y + 1 < h {
            let n = p + w
            if !isBg[n] && isDarkBackdrop(n) { isBg[n] = true; queue.append(n) }
        }
    }

    // Build smooth 1-pixel anti-aliased alpha along the prism perimeter
    var alphaMap = [Double](repeating: 1.0, count: total)
    for p in 0..<total where isBg[p] {
        alphaMap[p] = 0.0
    }
    var smoothAlpha = alphaMap
    for y in 1..<(h - 1) {
        for x in 1..<(w - 1) {
            let p = y * w + x
            if isBg[p] { continue }
            var bgNeighbors = 0
            for dy in -1...1 {
                for dx in -1...1 where !(dx == 0 && dy == 0) {
                    if isBg[(y + dy) * w + (x + dx)] { bgNeighbors += 1 }
                }
            }
            if bgNeighbors > 0 {
                smoothAlpha[p] = max(0.25, 1.0 - Double(bgNeighbors) * 0.09)
            }
        }
    }

    for p in 0..<total {
        let a = smoothAlpha[p]
        let i = p * 4
        if a <= 0.001 {
            data[i] = 0; data[i + 1] = 0; data[i + 2] = 0; data[i + 3] = 0
        } else if a < 0.999 {
            data[i] = UInt8((Double(data[i]) * a).rounded())
            data[i + 1] = UInt8((Double(data[i + 1]) * a).rounded())
            data[i + 2] = UInt8((Double(data[i + 2]) * a).rounded())
            data[i + 3] = UInt8((a * 255.0).rounded())
        }
    }
    return ctx.makeImage()
}

func drawObsidianBackdrop(in cg: CGContext, rect: CGRect, cornerRadius: CGFloat) throws {
    let colorSpace = CGColorSpaceCreateDeviceRGB()
    let path = cornerRadius > 0 ? roundedPath(rect, radius: cornerRadius) : CGPath(rect: rect, transform: nil)
    cg.saveGState()
    cg.addPath(path)
    cg.clip()

    // Base deep obsidian-navy radial atmosphere matching the ZDesk master artwork
    let colors = [
        makeRGBA(0.082, 0.125, 0.235, 1.0), // #15203C center glow
        makeRGBA(0.047, 0.071, 0.133, 1.0), // #0C1222 mid
        makeRGBA(0.024, 0.039, 0.075, 1.0), // #060A13 deep edge
    ] as CFArray
    guard let grad = CGGradient(colorsSpace: colorSpace, colors: colors, locations: [0.0, 0.56, 1.0]) else {
        throw IconGeneratorError.gradientCreationFailed
    }
    let center = CGPoint(x: rect.midX, y: rect.midY)
    cg.drawRadialGradient(
        grad,
        startCenter: center,
        startRadius: 0,
        endCenter: center,
        endRadius: rect.width * 0.72,
        options: [.drawsAfterEndLocation]
    )
    cg.restoreGState()
}

func drawSpecularBezel(in cg: CGContext, rect: CGRect, cornerRadius: CGFloat, lineWidth: CGFloat) throws {
    let colorSpace = CGColorSpaceCreateDeviceRGB()
    let insetRect = rect.insetBy(dx: lineWidth * 0.5, dy: lineWidth * 0.5)
    let strokePath = roundedPath(insetRect, radius: max(1, cornerRadius - lineWidth * 0.5))

    cg.saveGState()
    cg.addPath(strokePath)
    cg.setLineWidth(lineWidth)
    cg.replacePathWithStrokedPath()
    cg.clip()

    let rimColors = [
        makeRGBA(0.86, 0.94, 1.0, 0.58), // cool silver-ice top-left glint
        makeRGBA(0.38, 0.65, 0.98, 0.22), // cobalt mid
        makeRGBA(0.58, 0.77, 0.99, 0.36), // subtle lower reflection
    ] as CFArray
    guard let rimGrad = CGGradient(colorsSpace: colorSpace, colors: rimColors, locations: [0.0, 0.5, 1.0]) else {
        throw IconGeneratorError.gradientCreationFailed
    }
    cg.drawLinearGradient(
        rimGrad,
        start: CGPoint(x: rect.minX, y: rect.maxY),
        end: CGPoint(x: rect.maxX, y: rect.minY),
        options: []
    )
    cg.restoreGState()
}

func renderIcon(px: Int, style: RenderStyle, master: CGImage, foreground: CGImage?) throws -> Data {
    guard let rep = NSBitmapImageRep(
        bitmapDataPlanes: nil,
        pixelsWide: px,
        pixelsHigh: px,
        bitsPerSample: 8,
        samplesPerPixel: 4,
        hasAlpha: true,
        isPlanar: false,
        colorSpaceName: .deviceRGB,
        bytesPerRow: 0,
        bitsPerPixel: 0
    ) else {
        throw IconGeneratorError.bitmapCreationFailed(px: px)
    }

    guard let nsCtx = NSGraphicsContext(bitmapImageRep: rep) else {
        throw IconGeneratorError.graphicsContextFailed(px: px)
    }

    NSGraphicsContext.saveGraphicsState()
    NSGraphicsContext.current = nsCtx
    defer { NSGraphicsContext.restoreGraphicsState() }

    let cg = nsCtx.cgContext
    cg.interpolationQuality = .high
    cg.setAllowsAntialiasing(true)
    cg.setShouldAntialias(true)

    let size = CGFloat(px)
    let fullRect = CGRect(x: 0, y: 0, width: size, height: size)
    cg.clear(fullRect)

    switch style {
    case .macOSSquircle:
        // Apple macOS HIG icon geometry: 824/1024 continuous squircle centered with subtle drop shadow
        let inset = size * (100.0 / 1024.0)
        let cardRect = fullRect.insetBy(dx: inset, dy: inset)
        let radius = cardRect.width * 0.2237
        let cardPath = roundedPath(cardRect, radius: radius)

        // Subtle ambient macOS dock drop shadow
        cg.saveGState()
        cg.setShadow(
            offset: CGSize(width: 0, height: -size * 0.018),
            blur: size * 0.036,
            color: makeRGBA(0.01, 0.02, 0.05, 0.44)
        )
        cg.addPath(cardPath)
        cg.setFillColor(makeRGBA(0.03, 0.05, 0.09, 1.0))
        cg.fillPath()
        cg.restoreGState()

        // Draw master artwork clipped inside squircle (slightly zoomed 1.06x for bold Z presence)
        cg.saveGState()
        cg.addPath(cardPath)
        cg.clip()
        let zoomInset = -cardRect.width * 0.045
        let artRect = cardRect.insetBy(dx: zoomInset, dy: zoomInset)
        cg.draw(master, in: artRect)
        cg.restoreGState()

        // Crisp Liquid Glass specular rim bezel
        try drawSpecularBezel(in: cg, rect: cardRect, cornerRadius: radius, lineWidth: max(1.0, size * 0.0085))

    case .androidLegacyRounded:
        let inset = size * 0.04
        let cardRect = fullRect.insetBy(dx: inset, dy: inset)
        let radius = cardRect.width * 0.225
        let cardPath = roundedPath(cardRect, radius: radius)

        cg.saveGState()
        cg.addPath(cardPath)
        cg.clip()
        let artRect = cardRect.insetBy(dx: -cardRect.width * 0.04, dy: -cardRect.height * 0.04)
        cg.draw(master, in: artRect)
        cg.restoreGState()

        try drawSpecularBezel(in: cg, rect: cardRect, cornerRadius: radius, lineWidth: max(0.8, size * 0.011))

    case .androidAdaptiveBackground:
        try drawObsidianBackdrop(in: cg, rect: fullRect, cornerRadius: 0)

    case .androidAdaptiveForeground:
        // Fit Z prism cleanly inside Android adaptive safe zone (central 66/108 = 61.1%)
        // The Z in master occupies ~56% of master width, so scaling master to ~88% places Z nicely inside ~50% safe diameter.
        let fgImg = foreground ?? master
        let fgScale: CGFloat = 0.86
        let fgSize = size * fgScale
        let fgOffset = (size - fgSize) * 0.5
        let fgRect = CGRect(x: fgOffset, y: fgOffset, width: fgSize, height: fgSize)
        cg.draw(fgImg, in: fgRect)
    }

    guard let pngData = rep.representation(using: .png, properties: [:]) else {
        throw IconGeneratorError.pngEncodingFailed(px: px)
    }
    return pngData
}

func run() throws {
    let args = CommandLine.arguments
    let fm = FileManager.default
    let master = try loadMasterCGImage()

    if args.count == 2 && !args[1].hasPrefix("-") {
        let outDir = URL(fileURLWithPath: args[1], isDirectory: true)
        try fm.createDirectory(at: outDir, withIntermediateDirectories: true)
        for spec in macIconSpecs {
            let data = try renderIcon(px: spec.px, style: .macOSSquircle, master: master, foreground: nil)
            try data.write(to: outDir.appendingPathComponent(spec.filename), options: .atomic)
        }
        return
    }

    if args.count == 3 && args[1] == "--android" {
        let resDir = URL(fileURLWithPath: args[2], isDirectory: true)
        let fg = loadOptionalCGImage(at: "site/assets/zdesk-icon-foreground.png") ?? makeForegroundCutout(from: master)
        for spec in androidLegacySpecs {
            let dir = resDir.appendingPathComponent(spec.dir, isDirectory: true)
            try fm.createDirectory(at: dir, withIntermediateDirectories: true)
            let data = try renderIcon(px: spec.px, style: .androidLegacyRounded, master: master, foreground: fg)
            try data.write(to: dir.appendingPathComponent("ic_launcher.png"), options: .atomic)
        }
        for spec in androidAdaptiveSpecs {
            let dir = resDir.appendingPathComponent(spec.dir, isDirectory: true)
            try fm.createDirectory(at: dir, withIntermediateDirectories: true)
            let bgData = try renderIcon(px: spec.px, style: .androidAdaptiveBackground, master: master, foreground: fg)
            try bgData.write(to: dir.appendingPathComponent("ic_launcher_background.png"), options: .atomic)
            let fgData = try renderIcon(px: spec.px, style: .androidAdaptiveForeground, master: master, foreground: fg)
            try fgData.write(to: dir.appendingPathComponent("ic_launcher_foreground.png"), options: .atomic)
        }
        return
    }

    throw IconGeneratorError.invalidArguments(program: args.first ?? "generate-macos-icon.swift")
}

do {
    try run()
} catch {
    fputs("ERROR: \(error)\n", stderr)
    exit(1)
}
