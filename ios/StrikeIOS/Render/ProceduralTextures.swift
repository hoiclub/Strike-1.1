import UIKit

enum FaceVariant: Int, CaseIterable {
    case terroristModel = 0
    case terroristMasked = 1
    case terroristFemale = 2
    case ctPoliceModel = 3
    case hostage = 4
}

enum HairVariant: Int, CaseIterable {
    case silkyRaven = 0
    case chestnutSilk = 1
    case crimsonOmbre = 2
}

enum BodyVariant: Int, CaseIterable {
    case skinWarm = 0
    case cosplayCloth = 1
    case tacticalWeave = 2
    case matteLeather = 3
    case urbanCamoGrey = 4
}

enum WeaponTexVariant: Int, CaseIterable {
    case gunmetal = 0
    case brushedSteel = 1
    case walnutWood = 2
    case polymerMatte = 3
    case brassAmmo = 4
}

private struct DetRng {
    private var state: UInt64
    init(seed: Int) {
        self.state = UInt64(bitPattern: Int64(seed == 0 ? 1 : seed)) &* 6364136223846793005 &+ 1442695040888963407
    }
    mutating func nextUInt() -> UInt64 {
        state = state &* 6364136223846793005 &+ 1442695040888963407
        return state
    }
    mutating func nextFloat() -> CGFloat {
        CGFloat((nextUInt() >> 40) & 0xFFFFFF) / CGFloat(0xFFFFFF)
    }
    mutating func nextInt(_ upper: Int) -> Int {
        guard upper > 0 else { return 0 }
        return Int((nextUInt() >> 32) % UInt64(upper))
    }
    mutating func nextRange(_ low: Int, _ highExclusive: Int) -> Int {
        guard highExclusive > low else { return low }
        return low + nextInt(highExclusive - low)
    }
    mutating func nextBool() -> Bool {
        (nextUInt() & 1) == 0
    }
}

enum ProceduralTextures {
    private static var objCache: [Int: UIImage] = [:]
    private static var blockCache: [BlockTexture: UIImage] = [:]
    private static var faceCache: [FaceVariant: UIImage] = [:]
    private static var hairCache: [HairVariant: UIImage] = [:]
    private static var bodyCache: [BodyVariant: UIImage] = [:]
    private static var weaponCache: [WeaponTexVariant: UIImage] = [:]
    private static let whiteImg: UIImage = UIColor.white.solidSquare(size: 8)

    static func whiteImage() -> UIImage { whiteImg }

    static func image(forObjMatCode code: Int) -> UIImage {
        let baseCode = (code >= 22 && code <= 24) ? 0 : code
        if let cached = objCache[baseCode] { return cached }
        let img = renderObjMaterial(code: baseCode)
        objCache[baseCode] = img
        return img
    }

    static func image(forBlock tex: BlockTexture) -> UIImage {
        if let cached = blockCache[tex] { return cached }
        let img = renderBlockMaterial(tex: tex)
        blockCache[tex] = img
        return img
    }

    static func image(forFace variant: FaceVariant) -> UIImage {
        if let cached = faceCache[variant] { return cached }
        let img = renderFace(variant: variant)
        faceCache[variant] = img
        return img
    }

    static func image(forHair variant: HairVariant) -> UIImage {
        if let cached = hairCache[variant] { return cached }
        let img = renderHair(variant: variant)
        hairCache[variant] = img
        return img
    }

    static func image(forBody variant: BodyVariant) -> UIImage {
        if let cached = bodyCache[variant] { return cached }
        let img = renderBody(variant: variant)
        bodyCache[variant] = img
        return img
    }

    static func image(forWeapon variant: WeaponTexVariant) -> UIImage {
        if let cached = weaponCache[variant] { return cached }
        let img = renderWeapon(variant: variant)
        weaponCache[variant] = img
        return img
    }

    // MARK: - Character Face Textures

    private static func renderFace(variant: FaceVariant) -> UIImage {
        let size = CGSize(width: 256, height: 256)
        return UIGraphicsImageRenderer(size: size).image { ctx in
            let g = ctx.cgContext
            let isMasked = (variant == .ctPoliceModel || variant == .terroristMasked)

            let baseSkin: UIColor
            let warmShadow: UIColor
            switch variant {
            case .terroristModel:
                baseSkin = rgb(218, 174, 144); warmShadow = rgb(174, 128, 102)
            case .terroristMasked:
                baseSkin = rgb(216, 172, 142); warmShadow = rgb(170, 124, 98)
            case .terroristFemale:
                baseSkin = rgb(248, 214, 198); warmShadow = rgb(224, 176, 158)
            case .ctPoliceModel:
                baseSkin = rgb(226, 184, 156); warmShadow = rgb(180, 134, 108)
            case .hostage:
                baseSkin = rgb(234, 196, 170); warmShadow = rgb(192, 148, 124)
            }

            if isMasked {
                let maskDark = variant == .ctPoliceModel ? rgb(22, 25, 30) : rgb(26, 26, 30)
                let maskMid = variant == .ctPoliceModel ? rgb(38, 42, 50) : rgb(42, 42, 48)
                maskDark.setFill()
                g.fill(CGRect(origin: .zero, size: size))
                fillRadial(g, center: CGPoint(x: 128, y: 124), radius: 96, colors: [maskMid, maskDark], rect: CGRect(x: 44, y: 40, width: 168, height: 200), oval: true)

                g.setLineWidth(1.2)
                for y in stride(from: 44, to: 236, by: 5) {
                    let c = ((y / 5) % 2 == 0) ? rgba(0, 0, 0, 38) : rgba(255, 255, 255, 22)
                    c.setStroke()
                    g.move(to: CGPoint(x: 46, y: CGFloat(y)))
                    g.addLine(to: CGPoint(x: 210, y: CGFloat(y)))
                    g.strokePath()
                }

                rgb(16, 16, 20).setFill()
                UIBezierPath(roundedRect: CGRect(x: 86, y: 104, width: 84, height: 37), cornerRadius: 14).fill()
                let eyeWindow = UIBezierPath(roundedRect: CGRect(x: 89, y: 107, width: 78, height: 31), cornerRadius: 11)
                g.saveGState()
                eyeWindow.addClip()
                fillRadial(g, center: CGPoint(x: 128, y: 122), radius: 44, colors: [baseSkin, warmShadow], rect: CGRect(x: 88, y: 106, width: 80, height: 33), oval: false)
                g.restoreGState()

                rgba(120, 74, 52, 64).setFill()
                g.fill(CGRect(x: 124, y: 118, width: 8, height: 19))
            } else if variant == .terroristFemale {
                warmShadow.setFill()
                g.fill(CGRect(origin: .zero, size: size))
                fillRadial(g, center: CGPoint(x: 128, y: 128), radius: 92, colors: [rgb(255, 228, 216), baseSkin, warmShadow], rect: CGRect(x: 56, y: 52, width: 144, height: 182), oval: true)
                fillRadial(g, center: CGPoint(x: 92, y: 148), radius: 22, colors: [rgba(228, 120, 126, 62), .clear], rect: CGRect(x: 70, y: 126, width: 44, height: 44), oval: true)
                fillRadial(g, center: CGPoint(x: 164, y: 148), radius: 22, colors: [rgba(228, 120, 126, 62), .clear], rect: CGRect(x: 142, y: 126, width: 44, height: 44), oval: true)
                rgba(255, 242, 232, 80).setFill()
                UIBezierPath(roundedRect: CGRect(x: 125.5, y: 118, width: 5, height: 30), cornerRadius: 2).fill()
                rgba(150, 96, 82, 38).setFill()
                g.fillEllipse(in: CGRect(x: 122, y: 146, width: 12, height: 8))
            } else {
                warmShadow.setFill()
                g.fill(CGRect(origin: .zero, size: size))
                fillRadial(g, center: CGPoint(x: 128, y: 130), radius: 90, colors: [rgb(236, 198, 172), baseSkin, warmShadow], rect: CGRect(x: 56, y: 52, width: 144, height: 182), oval: true)
                rgba(124, 76, 56, 56).setFill()
                g.fill(CGRect(x: 78, y: 186, width: 100, height: 46))
                rgba(120, 72, 54, 40).setFill()
                g.fillEllipse(in: CGRect(x: 62, y: 108, width: 22, height: 64))
                g.fillEllipse(in: CGRect(x: 172, y: 108, width: 22, height: 64))
                rgba(255, 236, 218, 40).setFill()
                UIBezierPath(roundedRect: CGRect(x: 94, y: 98, width: 68, height: 12), cornerRadius: 4).fill()
                rgba(255, 236, 220, 72).setFill()
                UIBezierPath(roundedRect: CGRect(x: 124.5, y: 116, width: 7, height: 34), cornerRadius: 2.5).fill()
                rgba(136, 82, 62, 54).setFill()
                g.fillEllipse(in: CGRect(x: 119.5, y: 148, width: 17, height: 9))
                rgba(92, 52, 42, 145).setFill()
                g.fillEllipse(in: CGRect(x: 121.2, y: 151.2, width: 3.6, height: 3.6))
                g.fillEllipse(in: CGRect(x: 131.2, y: 151.2, width: 3.6, height: 3.6))
            }

            // Eyes
            for (idx, ex) in [CGFloat(112), CGFloat(144)].enumerated() {
                fillRadial(g, center: CGPoint(x: ex, y: 120), radius: 11, colors: [rgba(110, 66, 52, 58), .clear], rect: CGRect(x: ex - 11, y: 109, width: 22, height: 22), oval: true)

                let sclera = UIBezierPath()
                sclera.move(to: CGPoint(x: ex - 7.4, y: 123.0))
                sclera.addQuadCurve(to: CGPoint(x: ex + 7.4, y: 123.0), controlPoint: CGPoint(x: ex, y: 119.4))
                sclera.addQuadCurve(to: CGPoint(x: ex - 7.4, y: 123.0), controlPoint: CGPoint(x: ex, y: 125.8))
                sclera.close()
                rgb(236, 234, 232).setFill()
                sclera.fill()

                let irisColor: UIColor
                switch variant {
                case .terroristModel, .terroristMasked: irisColor = rgb(54, 42, 32)
                case .terroristFemale: irisColor = rgb(56, 98, 124)
                case .ctPoliceModel: irisColor = rgb(46, 64, 82)
                case .hostage: irisColor = rgb(66, 54, 42)
                }
                irisColor.setFill()
                g.fillEllipse(in: CGRect(x: ex - 3.0, y: 119.8, width: 6.0, height: 6.0))
                rgb(16, 14, 14).setFill()
                g.fillEllipse(in: CGRect(x: ex - 1.5, y: 121.3, width: 3.0, height: 3.0))

                let lid = UIBezierPath()
                lid.move(to: CGPoint(x: ex - 7.5, y: 122.8))
                lid.addQuadCurve(to: CGPoint(x: ex + 7.5, y: 122.8), controlPoint: CGPoint(x: ex, y: 119.0))
                lid.lineWidth = 1.6
                rgb(34, 24, 20).setStroke()
                lid.stroke()

                let brow = UIBezierPath()
                if idx == 0 {
                    brow.move(to: CGPoint(x: ex - 8.5, y: 113.8))
                    brow.addLine(to: CGPoint(x: ex + 6.5, y: 114.8))
                } else {
                    brow.move(to: CGPoint(x: ex - 6.5, y: 114.8))
                    brow.addLine(to: CGPoint(x: ex + 8.5, y: 113.8))
                }
                brow.lineWidth = 3.2
                brow.lineCapStyle = .round
                rgb(38, 26, 20).setStroke()
                brow.stroke()
            }

            if !isMasked {
                if variant == .terroristFemale {
                    let lip = UIBezierPath()
                    lip.move(to: CGPoint(x: 116, y: 173))
                    lip.addQuadCurve(to: CGPoint(x: 140, y: 173), controlPoint: CGPoint(x: 128, y: 169))
                    lip.addQuadCurve(to: CGPoint(x: 116, y: 173), controlPoint: CGPoint(x: 128, y: 181))
                    lip.close()
                    rgb(206, 98, 108).setFill()
                    lip.fill()
                    rgba(255, 224, 228, 90).setFill()
                    g.fillEllipse(in: CGRect(x: 122, y: 174, width: 12, height: 3))
                } else {
                    if variant == .terroristModel {
                        rgba(48, 36, 30, 66).setFill()
                        g.fillEllipse(in: CGRect(x: 86, y: 166, width: 84, height: 60))
                        rgba(32, 24, 20, 148).setFill()
                        UIBezierPath(roundedRect: CGRect(x: 114, y: 164, width: 28, height: 6), cornerRadius: 3).fill()
                        g.fillEllipse(in: CGRect(x: 116, y: 180, width: 24, height: 30))
                    }
                    rgb(154, 106, 94).setFill()
                    UIBezierPath(roundedRect: CGRect(x: 115, y: 172, width: 26, height: 5.5), cornerRadius: 3).fill()
                    rgb(92, 54, 46).setStroke()
                    g.setLineWidth(1.4)
                    g.move(to: CGPoint(x: 115, y: 174.5))
                    g.addLine(to: CGPoint(x: 141, y: 174.5))
                    g.strokePath()
                }
            }
        }
    }

    // MARK: - Hair Textures

    private static func renderHair(variant: HairVariant) -> UIImage {
        let size = CGSize(width: 256, height: 256)
        return UIGraphicsImageRenderer(size: size).image { ctx in
            let g = ctx.cgContext
            var rnd = DetRng(seed: variant.rawValue * 4099 + 77)

            let (rootC, midC, tipC, hiC): ((Int, Int, Int), (Int, Int, Int), (Int, Int, Int), (Int, Int, Int))
            switch variant {
            case .silkyRaven:
                rootC = (18, 16, 22); midC = (36, 32, 42); tipC = (26, 24, 34); hiC = (122, 128, 152)
            case .chestnutSilk:
                rootC = (42, 24, 18); midC = (88, 52, 34); tipC = (118, 72, 46); hiC = (198, 144, 96)
            case .crimsonOmbre:
                rootC = (34, 14, 22); midC = (112, 26, 46); tipC = (174, 42, 72); hiC = (245, 132, 164)
            }

            fillLinearV(g, rect: CGRect(origin: .zero, size: size), colors: [rgb(rootC.0, rootC.1, rootC.2), rgb(midC.0, midC.1, midC.2), rgb(tipC.0, tipC.1, tipC.2)], locations: [0, 0.45, 1])

            g.setLineCap(.round)
            for _ in 0..<380 {
                let baseX = rnd.nextFloat() * 256
                let sway1 = (rnd.nextFloat() * 2 - 1) * 5.5
                let sway2 = (rnd.nextFloat() * 2 - 1) * 6.5
                let isDark = rnd.nextFloat() < 0.45
                let isBright = !isDark && rnd.nextFloat() < 0.35
                g.setLineWidth(0.7 + rnd.nextFloat() * 1.6)
                if isDark {
                    rgba(rootC.0, rootC.1, rootC.2, 120 + rnd.nextInt(80)).setStroke()
                } else if isBright {
                    rgba(hiC.0, hiC.1, hiC.2, 65 + rnd.nextInt(70)).setStroke()
                } else {
                    rgba(tipC.0, tipC.1, tipC.2, 95 + rnd.nextInt(80)).setStroke()
                }
                for dxWrap in [CGFloat(0), -256, 256] {
                    let sx = baseX + dxWrap
                    if sx < -16 || sx > 272 { continue }
                    g.move(to: CGPoint(x: sx, y: -4))
                    g.addCurve(to: CGPoint(x: sx + sway1 * 0.4, y: 260), control1: CGPoint(x: sx + sway1, y: 84), control2: CGPoint(x: sx + sway2, y: 174))
                    g.strokePath()
                }
            }

            fillLinearV(g, rect: CGRect(x: 0, y: 58, width: 256, height: 74), colors: [
                .clear,
                rgba(hiC.0, hiC.1, hiC.2, 82),
                rgba(255, 245, 248, 128),
                rgba(hiC.0, hiC.1, hiC.2, 72),
                .clear
            ], locations: [0, 0.28, 0.5, 0.72, 1])

            for _ in 0..<140 {
                let sx = rnd.nextFloat() * 256
                let sway = (rnd.nextFloat() * 2 - 1) * 3.5
                g.setLineWidth(0.8 + rnd.nextFloat() * 1.1)
                rgba(rootC.0, rootC.1, rootC.2, 115).setStroke()
                g.move(to: CGPoint(x: sx, y: 54))
                g.addQuadCurve(to: CGPoint(x: sx, y: 138), control: CGPoint(x: sx + sway, y: 95))
                g.strokePath()
            }

            fillLinearV(g, rect: CGRect(x: 0, y: 0, width: 256, height: 44), colors: [rgba(8, 6, 10, 145), .clear], locations: [0, 1])
        }
    }

    // MARK: - Body Cloth & Skin Textures

    private static func renderBody(variant: BodyVariant) -> UIImage {
        let size = CGSize(width: 256, height: 256)
        return UIGraphicsImageRenderer(size: size).image { ctx in
            let g = ctx.cgContext
            var rnd = DetRng(seed: variant.rawValue * 3191 + 19)

            switch variant {
            case .skinWarm:
                fillLinearV(g, rect: CGRect(origin: .zero, size: size), colors: [rgb(242, 224, 216), rgb(252, 242, 238), rgb(248, 232, 226), rgb(236, 216, 208)], locations: [0, 0.30, 0.72, 1])
                for i in 0..<220 {
                    let px = rnd.nextFloat() * 256
                    let py = rnd.nextFloat() * 256
                    let r = 1.5 + rnd.nextFloat() * 2.5
                    (i % 2 == 0 ? rgba(214, 152, 138, 10) : rgba(255, 246, 242, 8)).setFill()
                    g.fillEllipse(in: CGRect(x: px - r, y: py - r, width: r * 2, height: r * 2))
                }

            case .cosplayCloth:
                fillLinearV(g, rect: CGRect(origin: .zero, size: size), colors: [rgb(242, 244, 246), rgb(255, 255, 255), rgb(238, 240, 244), rgb(222, 226, 232)], locations: [0, 0.28, 0.72, 1])
                g.setLineWidth(1.4)
                for x in stride(from: 0, to: 256, by: 10) {
                    let alpha = ((x / 10) % 2 == 0) ? 14 : 7
                    rgba(160, 170, 184, alpha).setStroke()
                    g.move(to: CGPoint(x: CGFloat(x), y: 0))
                    g.addLine(to: CGPoint(x: CGFloat(x), y: 256))
                    g.strokePath()
                }

            case .tacticalWeave:
                rgb(236, 238, 242).setFill()
                g.fill(CGRect(origin: .zero, size: size))
                for y in stride(from: 0, to: 256, by: 6) {
                    ((y / 6) % 2 == 0 ? rgba(40, 48, 60, 22) : rgba(255, 255, 255, 12)).setFill()
                    g.fill(CGRect(x: 0, y: y, width: 256, height: 3))
                }
                rgba(30, 36, 48, 14).setFill()
                for x in stride(from: 0, to: 256, by: 6) {
                    g.fill(CGRect(x: CGFloat(x), y: 0, width: 1.5, height: 256))
                }
                fillLinearV(g, rect: CGRect(origin: .zero, size: size), colors: [rgba(255, 255, 255, 46), rgba(24, 28, 36, 52)], locations: [0, 1])

            case .matteLeather:
                fillLinearV(g, rect: CGRect(origin: .zero, size: size), colors: [rgb(220, 220, 228), rgb(254, 254, 255), rgb(198, 198, 208)], locations: [0, 0.34, 1])
                rgba(30, 30, 38, 16).setFill()
                for _ in 0..<120 {
                    let gx = rnd.nextFloat() * 256
                    let gy = rnd.nextFloat() * 256
                    let r = 1.8 + rnd.nextFloat() * 1.8
                    g.fillEllipse(in: CGRect(x: gx - r, y: gy - r, width: r * 2, height: r * 2))
                }

            case .urbanCamoGrey:
                rgb(226, 230, 234).setFill()
                g.fill(CGRect(origin: .zero, size: size))
                let camo = [
                    rgb(156, 162, 170),
                    rgb(92, 98, 108),
                    rgb(242, 245, 248),
                    rgb(62, 68, 76),
                    rgb(184, 190, 198)
                ]
                for i in 0..<44 {
                    camo[i % camo.count].setFill()
                    let cx = rnd.nextFloat() * 256
                    let cy = rnd.nextFloat() * 256
                    let rx = 18 + rnd.nextFloat() * 32
                    let ry = 10 + rnd.nextFloat() * 20
                    let angle = (rnd.nextFloat() - 0.5) * 45 * .pi / 180
                    for dxW in [CGFloat(0), -256, 256] {
                        for dyW in [CGFloat(0), -256, 256] {
                            let px = cx + dxW
                            let py = cy + dyW
                            if px < -rx || px > 256 + rx || py < -ry || py > 256 + ry { continue }
                            g.saveGState()
                            g.translateBy(x: px, y: py)
                            g.rotate(by: angle)
                            UIBezierPath(roundedRect: CGRect(x: -rx, y: -ry, width: rx * 2, height: ry * 2), cornerRadius: 8).fill()
                            g.restoreGState()
                        }
                    }
                }
                fillLinearV(g, rect: CGRect(origin: .zero, size: size), colors: [rgba(255, 255, 255, 24), rgba(20, 24, 30, 46)], locations: [0, 1])
            }
        }
    }

    // MARK: - Weapon Material Textures

    private static func renderWeapon(variant: WeaponTexVariant) -> UIImage {
        let size = CGSize(width: 256, height: 256)
        return UIGraphicsImageRenderer(size: size).image { ctx in
            let g = ctx.cgContext
            var rnd = DetRng(seed: variant.rawValue * 4817 + 73)

            switch variant {
            case .gunmetal:
                fillLinearV(g, rect: CGRect(origin: .zero, size: size), colors: [rgb(218, 222, 230), rgb(248, 250, 255), rgb(210, 215, 224), rgb(235, 238, 245)], locations: [0, 0.28, 0.68, 1])
                for i in 0..<260 {
                    let y = rnd.nextFloat() * 256
                    g.setLineWidth(0.7 + rnd.nextFloat() * 1.1)
                    (i % 3 == 0 ? rgba(255, 255, 255, 30) : rgba(65, 72, 84, 34)).setStroke()
                    g.move(to: CGPoint(x: 0, y: y))
                    g.addLine(to: CGPoint(x: 256, y: y + (rnd.nextFloat() - 0.5) * 2.5))
                    g.strokePath()
                }
                rgba(255, 255, 255, 56).setStroke()
                g.setLineWidth(2.5)
                g.move(to: CGPoint(x: 0, y: 2)); g.addLine(to: CGPoint(x: 256, y: 2)); g.strokePath()
                g.move(to: CGPoint(x: 0, y: 254)); g.addLine(to: CGPoint(x: 256, y: 254)); g.strokePath()

            case .brushedSteel:
                fillLinearDiag(g, size: size, colors: [rgb(214, 220, 228), rgb(255, 255, 255), rgb(198, 206, 216), rgb(246, 250, 255), rgb(218, 224, 232)], locations: [0, 0.24, 0.52, 0.78, 1])
                for i in 0..<320 {
                    let y = rnd.nextFloat() * 256
                    g.setLineWidth(0.6 + rnd.nextFloat() * 0.9)
                    (i % 2 == 0 ? rgba(255, 255, 255, 38) : rgba(90, 102, 118, 30)).setStroke()
                    g.move(to: CGPoint(x: 0, y: y)); g.addLine(to: CGPoint(x: 256, y: y)); g.strokePath()
                }
                fillLinearH(g, rect: CGRect(origin: .zero, size: size), colors: [.clear, rgba(255, 255, 255, 60), .clear], locations: [0.25, 0.5, 0.75])

            case .walnutWood:
                fillLinearV(g, rect: CGRect(origin: .zero, size: size), colors: [rgb(244, 226, 206), rgb(228, 198, 172), rgb(248, 230, 210), rgb(214, 184, 156)], locations: [0, 0.35, 0.68, 1])
                for i in 0..<130 {
                    let baseY = rnd.nextFloat() * 256
                    let amp = 3 + rnd.nextFloat() * 8
                    g.setLineWidth(0.9 + rnd.nextFloat() * 2.2)
                    (i % 4 == 0 ? rgba(112, 62, 28, 62) : rgba(148, 86, 42, 38)).setStroke()
                    g.move(to: CGPoint(x: 0, y: baseY))
                    g.addCurve(to: CGPoint(x: 256, y: baseY), control1: CGPoint(x: 84, y: baseY + amp), control2: CGPoint(x: 168, y: baseY - amp))
                    g.strokePath()
                }

            case .polymerMatte:
                rgb(232, 235, 240).setFill()
                g.fill(CGRect(origin: .zero, size: size))
                for y in stride(from: 0, to: 256, by: 4) {
                    for x in stride(from: 0, to: 256, by: 4) {
                        let s = (((x / 4) + (y / 4)) % 2 == 0) ? 244 : 210
                        rgb(s, s + 2, s + 4).setFill()
                        g.fill(CGRect(x: x, y: y, width: 3, height: 3))
                    }
                }
                rgba(20, 24, 30, 26).setFill()
                for _ in 0..<320 {
                    let px = rnd.nextFloat() * 256
                    let py = rnd.nextFloat() * 256
                    let r = 1.0 + rnd.nextFloat() * 1.4
                    g.fillEllipse(in: CGRect(x: px - r, y: py - r, width: r * 2, height: r * 2))
                }

            case .brassAmmo:
                fillLinearH(g, rect: CGRect(origin: .zero, size: size), colors: [rgb(218, 198, 142), rgb(255, 246, 205), rgb(238, 214, 150), rgb(206, 180, 122)], locations: [0, 0.35, 0.65, 1])
            }
        }
    }

    // MARK: - cs_italy OBJ Material Textures (0..15)

    private static func renderObjMaterial(code: Int) -> UIImage {
        let size = 256
        let cgSize = CGSize(width: size, height: size)
        let fmt = UIGraphicsImageRendererFormat()
        fmt.scale = 1
        fmt.opaque = (code != 9)
        return UIGraphicsImageRenderer(size: cgSize, format: fmt).image { ctx in
            let g = ctx.cgContext
            if code == 9 { g.clear(CGRect(origin: .zero, size: cgSize)) }
            var rnd = DetRng(seed: code * 7919 + 1616)

            switch code {
            case 4: // Rounded River-Cobblestone Street & Plaza (CS 1.6 cs_italy)
                hex(0x2D2721).setFill()
                g.fill(CGRect(origin: .zero, size: cgSize))
                let cobblePalette = [0x7A7D80, 0x8E7F6D, 0x9B9183, 0x685C50, 0xA8A194, 0x58524B, 0x7F766B, 0x858A8C]
                let rows = 10, cols = 6
                let cellH = CGFloat(size) / CGFloat(rows)
                let cellW = CGFloat(size) / CGFloat(cols)
                for r in 0..<rows {
                    let shift: CGFloat = (r % 2 == 0) ? 0 : cellW * 0.5
                    for c in -1...cols {
                        let cx = CGFloat(c) * cellW + shift + cellW * 0.5 + CGFloat(rnd.nextRange(-3, 4))
                        let cy = CGFloat(r) * cellH + cellH * 0.5 + CGFloat(rnd.nextRange(-2, 3))
                        let rx = cellW * (0.41 + CGFloat(rnd.nextFloat()) * 0.07)
                        let ry = cellH * (0.39 + CGFloat(rnd.nextFloat()) * 0.07)
                        let hx = cobblePalette[rnd.nextInt(cobblePalette.count)]
                        let j = rnd.nextRange(-10, 11)
                        let br = ((hx >> 16) & 0xFF) + j, bg = ((hx >> 8) & 0xFF) + j, bb = (hx & 0xFF) + j
                        for ox in [0, -size, size] {
                            for oy in [0, -size, size] {
                                let px = cx + CGFloat(ox), py = cy + CGFloat(oy)
                                if px + rx < 0 || px - rx > CGFloat(size) || py + ry < 0 || py - ry > CGFloat(size) { continue }
                                rgb(br - 28, bg - 26, bb - 24).setFill()
                                UIBezierPath(roundedRect: CGRect(x: px - rx, y: py - ry + 1.5, width: rx * 2, height: ry * 2), cornerRadius: 7).fill()
                                rgb(br, bg, bb).setFill()
                                UIBezierPath(roundedRect: CGRect(x: px - rx, y: py - ry, width: rx * 2, height: ry * 2), cornerRadius: 7).fill()
                                rgb(br + 24, bg + 22, bb + 18).setFill()
                                g.fillEllipse(in: CGRect(x: px - rx * 0.68, y: py - ry * 0.68, width: rx * 1.02, height: ry * 0.92))
                                rgba(38, 32, 26, 65).setFill()
                                g.fillEllipse(in: CGRect(x: px - rx * 0.15, y: py + ry * 0.15, width: rx * 0.87, height: ry * 0.61))
                            }
                        }
                    }
                }
                addPixelNoise(g, size: size, pixelSize: 2, count: 1800, amplitude: 13, rnd: &rnd)

            case 1: // Wine Cellar Floor (warm weathered terracotta-umber brick)
                hex(0x3B2F26).setFill()
                g.fill(CGRect(origin: .zero, size: cgSize))
                let bPal = [0x926C53, 0x7D5B47, 0xA37C60, 0x6B5040]
                let rows = 8, cols = 4
                let brickH = size / rows, brickW = size / cols
                for r in 0..<rows {
                    let shift = (r % 2 == 0) ? 0 : brickW / 2
                    for c in -1...cols {
                        let x0 = c * brickW + shift + 2, y0 = r * brickH + 2
                        let x1 = (c + 1) * brickW + shift - 2, y1 = (r + 1) * brickH - 2
                        let hx = bPal[rnd.nextInt(bPal.count)], j = rnd.nextRange(-10, 11)
                        let br = ((hx >> 16) & 0xFF) + j, bg = ((hx >> 8) & 0xFF) + j, bb = (hx & 0xFF) + j
                        rgb(br, bg, bb).setFill(); g.fill(CGRect(x: x0, y: y0, width: x1 - x0, height: y1 - y0))
                        rgb(br + 18, bg + 14, bb + 10).setFill(); g.fill(CGRect(x: x0, y: y0, width: x1 - x0, height: 2))
                        rgb(br - 22, bg - 18, bb - 14).setFill(); g.fill(CGRect(x: x0, y: y1 - 3, width: x1 - x0, height: 3))
                    }
                }
                addPixelNoise(g, size: size, pixelSize: 2, count: 1800, amplitude: 15, rnd: &rnd)

            case 10: // Weathered Amber-Terracotta Flagstone & Dark Timber Stairs (ref #1)
                hex(0x2B2118).setFill()
                g.fill(CGRect(origin: .zero, size: cgSize))
                let steps = 4, stepH = size / steps, cols = 4, treadW = size / cols
                let tones = [0xB88446, 0xCC9E5E, 0x746945, 0xD1BC95, 0x9C7343]
                for s in 0..<steps {
                    let yTop = s * stepH, yBot = yTop + stepH
                    let shift = (s % 2 == 0) ? 0 : treadW / 2
                    for c in -1...cols {
                        let x0 = c * treadW + shift + 2, x1 = (c + 1) * treadW + shift - 2
                        let hx = tones[(s * 3 + c + 12) % tones.count], j = rnd.nextRange(-10, 11)
                        let br = ((hx >> 16) & 0xFF) + j, bg = ((hx >> 8) & 0xFF) + j, bb = (hx & 0xFF) + j
                        rgb(br, bg, bb).setFill()
                        g.fill(CGRect(x: x0, y: yTop + 10, width: x1 - x0, height: yBot - yTop - 12))
                        for gr in 0..<7 {
                            let px = CGFloat(x0 + rnd.nextInt(max(4, x1 - x0 - 12)))
                            let py = CGFloat(yTop + 12 + rnd.nextInt(max(4, stepH - 22)))
                            if gr % 3 == 0 { rgba(92, 82, 46, 95).setFill() }
                            else if gr % 3 == 1 { rgba(224, 200, 152, 80).setFill() }
                            else { rgba(168, 92, 42, 85).setFill() }
                            g.fillEllipse(in: CGRect(x: px, y: py, width: CGFloat(16 + rnd.nextInt(18)), height: CGFloat(8 + rnd.nextInt(10))))
                        }
                    }
                    hex(0x2A1F16).setFill(); g.fill(CGRect(x: 0, y: yTop, width: size, height: 3))
                    hex(0x4C3929).setFill(); g.fill(CGRect(x: 0, y: yTop + 3, width: size, height: 7))
                    hex(0x775D45).setFill(); g.fill(CGRect(x: 0, y: yTop + 3, width: size, height: 2))
                }
                addPixelNoise(g, size: size, pixelSize: 2, count: 1800, amplitude: 14, rnd: &rnd)

            case 0: // Organic Troweled Italian Stucco Plaster (clean pale limestone)
                hex(0xF0ECE4).setFill()
                g.fill(CGRect(origin: .zero, size: cgSize))
                for i in 0..<220 {
                    let px = CGFloat(rnd.nextInt(size)), py = CGFloat(rnd.nextInt(size))
                    let pw = CGFloat(12 + rnd.nextInt(34)), ph = CGFloat(10 + rnd.nextInt(26))
                    let sh = rnd.nextRange(-8, 9)
                    switch i % 4 {
                    case 0: rgba(0xF7 + sh, 0xF4 + sh, 0xED + sh, 92).setFill()
                    case 1: rgba(0xE2 + sh, 0xDC + sh, 0xD1 + sh, 88).setFill()
                    case 2: rgba(0xCE + sh, 0xC6 + sh, 0xB8 + sh, 72).setFill()
                    default: rgba(0xD6 + sh, 0xD4 + sh, 0xCC + sh, 60).setFill()
                    }
                    for ox in [0, -size, size] {
                        for oy in [0, -size, size] {
                            let rx = px + CGFloat(ox), ry = py + CGFloat(oy)
                            if rx + pw >= 0 && rx < CGFloat(size) && ry + ph >= 0 && ry < CGFloat(size) {
                                g.fillEllipse(in: CGRect(x: rx, y: ry, width: pw, height: ph))
                            }
                        }
                    }
                }
                g.setStrokeColor(rgba(118, 102, 82, 54).cgColor)
                g.setLineWidth(1.4)
                for _ in 0..<8 {
                    var cx = CGFloat(rnd.nextInt(size)), cy = CGFloat(rnd.nextInt(size))
                    g.beginPath(); g.move(to: CGPoint(x: cx, y: cy))
                    for _ in 0..<5 {
                        cx += CGFloat(rnd.nextRange(-14, 15))
                        cy += CGFloat(rnd.nextRange(4, 16))
                        g.addLine(to: CGPoint(x: cx, y: cy))
                    }
                    g.strokePath()
                }
                rgba(128, 112, 92, 26).setFill()
                for _ in 0..<28 {
                    let sx = rnd.nextInt(size), sy = rnd.nextInt(size), sh = 20 + rnd.nextInt(48)
                    g.fill(CGRect(x: sx, y: sy, width: 3, height: sh))
                }
                addPixelNoise(g, size: size, pixelSize: 2, count: 2400, amplitude: 12, rnd: &rnd)

            case 5: // Harmonized Stacked Limestone Rubble Masonry (blends with pale stucco walls & cobblestone road)
                hex(0x524D45).setFill()
                g.fill(CGRect(origin: .zero, size: cgSize))
                let sPal = [0xA8A298, 0x8F8A80, 0xB3ABA0, 0x7A756C, 0x99948B, 0xBFB8AC, 0x857E74, 0xA29B8F]
                let rows = 6, rowH = size / rows
                for r in 0..<rows {
                    let yBase = r * rowH
                    let yEnd = (r == rows - 1) ? size : yBase + rowH
                    var x = (r % 2 == 0) ? 0 : -18
                    while x < size {
                        let w = 28 + rnd.nextInt(32)
                        let hJ = rnd.nextRange(-2, 3)
                        let x0 = x + 2, x1 = x + w - 2
                        let y0 = yBase + 2 + hJ, y1 = yEnd - 2 - rnd.nextInt(2)
                        let hx = sPal[rnd.nextInt(sPal.count)], j = rnd.nextRange(-10, 11)
                        let br = ((hx >> 16) & 0xFF) + j, bg = ((hx >> 8) & 0xFF) + j, bb = (hx & 0xFF) + j
                        rgb(br, bg, bb).setFill()
                        UIBezierPath(roundedRect: CGRect(x: x0, y: y0, width: max(6, x1 - x0), height: max(6, y1 - y0)), cornerRadius: 4).fill()
                        rgb(br + 18, bg + 16, bb + 14).setFill()
                        g.fill(CGRect(x: x0 + 2, y: y0, width: max(2, x1 - x0 - 4), height: 3))
                        rgb(br - 20, bg - 18, bb - 16).setFill()
                        g.fill(CGRect(x: x0 + 1, y: y1 - 3, width: max(2, x1 - x0 - 2), height: 3))
                        rgba(66, 62, 56, 38).setFill()
                        g.fill(CGRect(x: x0 + 5, y: y0 + 8, width: max(1, x1 - x0 - 11), height: 3))
                        x += w
                    }
                }
                addPixelNoise(g, size: size, pixelSize: 2, count: 2200, amplitude: 15, rnd: &rnd)

            case 6: // Sunlit Natural Pine Wooden Crates (slats + Z-brace + mitered frame + knots + iron nails)
                hex(0xCFA266).setFill()
                g.fill(CGRect(origin: .zero, size: cgSize))
                let slats = 5, slatH = size / slats
                let baseTones = [0xD8AE74, 0xCE9E5F, 0xDFB77E, 0xC9985A, 0xD4A76C]
                for s in 0..<slats {
                    let y0 = s * slatH
                    let y1 = (s == slats - 1) ? size : y0 + slatH
                    let hx = baseTones[s % baseTones.count]
                    let br = (hx >> 16) & 0xFF, bg = (hx >> 8) & 0xFF, bb = hx & 0xFF
                    rgb(br, bg, bb).setFill()
                    g.fill(CGRect(x: 0, y: y0, width: size, height: y1 - y0))

                    for grIdx in 0..<26 {
                        let gy = y0 + 5 + rnd.nextInt(max(4, y1 - y0 - 8))
                        let gx = rnd.nextInt(size), gw = 20 + rnd.nextInt(110)
                        if grIdx % 3 == 0 {
                            rgba(min(255, br + 24), min(255, bg + 20), min(255, bb + 16), 68).setFill()
                        } else {
                            rgba(max(0, br - 36), max(0, bg - 30), max(0, bb - 24), 74).setFill()
                        }
                        g.fill(CGRect(x: gx, y: gy, width: gw, height: 2))
                    }
                    if s == 1 || s == 3 {
                        let kx: CGFloat = (s == 1) ? 82 : 172
                        let ky = CGFloat(y0 + (y1 - y0) / 2)
                        rgba(118, 76, 36, 120).setFill()
                        g.fillEllipse(in: CGRect(x: kx - 10, y: ky - 5, width: 20, height: 10))
                        rgba(86, 52, 22, 145).setFill()
                        g.fillEllipse(in: CGRect(x: kx - 5, y: ky - 2.5, width: 10, height: 5))
                    }
                    hex(0x543617).setFill()
                    g.fill(CGRect(x: 0, y: y0, width: size, height: 3))
                    hex(0xE8C895).setFill()
                    g.fill(CGRect(x: 0, y: y0 + 3, width: size, height: 2))
                }

                let frameW = 22, innerMin = frameW, innerMax = size - frameW, braceHalf = 11
                for y in innerMin..<innerMax {
                    let bx0 = max(innerMin, y - braceHalf)
                    let bx1 = min(innerMax, y + braceHalf)
                    rgba(62, 38, 16, 125).setFill()
                    g.fill(CGRect(x: bx1, y: y + 2, width: min(innerMax, bx1 + 4) - bx1, height: 2))
                    let grain = ((y * 7) % 11) - 5
                    rgb(0xC6 + grain, 0x93 + grain, 0x54 + grain / 2).setFill()
                    g.fill(CGRect(x: bx0, y: y, width: bx1 - bx0, height: 1))
                    hex(0xE6C38E).setFill()
                    g.fill(CGRect(x: bx0, y: y, width: min(bx1, bx0 + 2) - bx0, height: 1))
                    hex(0x583918).setFill()
                    let ex0 = max(bx0, bx1 - 2)
                    g.fill(CGRect(x: ex0, y: y, width: bx1 - ex0, height: 1))
                }

                let fw = frameW
                hex(0xBD8B4E).setFill()
                g.fill(CGRect(x: 0, y: 0, width: size, height: fw))
                g.fill(CGRect(x: 0, y: size - fw, width: size, height: fw))
                g.fill(CGRect(x: 0, y: fw, width: fw, height: size - fw * 2))
                g.fill(CGRect(x: size - fw, y: fw, width: fw, height: size - fw * 2))

                hex(0x4D3014).setFill()
                g.fill(CGRect(x: 0, y: 0, width: size, height: 3))
                g.fill(CGRect(x: 0, y: size - 3, width: size, height: 3))
                g.fill(CGRect(x: 0, y: 0, width: 3, height: size))
                g.fill(CGRect(x: size - 3, y: 0, width: 3, height: size))

                hex(0x563616).setFill()
                g.fill(CGRect(x: fw - 3, y: fw - 3, width: size - fw * 2 + 6, height: 3))
                g.fill(CGRect(x: fw - 3, y: size - fw, width: size - fw * 2 + 6, height: 3))
                g.fill(CGRect(x: fw - 3, y: fw, width: 3, height: size - fw * 2))
                g.fill(CGRect(x: size - fw, y: fw, width: 3, height: size - fw * 2))

                hex(0xE8C996).setFill()
                g.fill(CGRect(x: 3, y: 3, width: size - 6, height: 2))
                g.fill(CGRect(x: 3, y: 3, width: 2, height: size - 6))

                hex(0x5A3918).setFill()
                for d in stride(from: 3, to: frameW, by: 2) {
                    g.fill(CGRect(x: d, y: d, width: 2, height: 2))
                    g.fill(CGRect(x: size - d - 2, y: d, width: 2, height: 2))
                    g.fill(CGRect(x: d, y: size - d - 2, width: 2, height: 2))
                    g.fill(CGRect(x: size - d - 2, y: size - d - 2, width: 2, height: 2))
                }

                let nails = [11, 16, 16, 11, size - 15, 11, size - 11, 16, 11, size - 15, 16, size - 11, size - 15, size - 11, size - 11, size - 15, 29, 29, size - 33, size - 33, 126, 10, 126, size - 14, 10, 126, size - 14, 126]
                for i in stride(from: 0, to: nails.count, by: 2) {
                    let nx = nails[i], ny = nails[i + 1]
                    hex(0x35261B).setFill(); g.fill(CGRect(x: nx, y: ny, width: 4, height: 4))
                    hex(0x75604F).setFill(); g.fill(CGRect(x: nx, y: ny, width: 2, height: 2))
                }
                addPixelNoise(g, size: size, pixelSize: 2, count: 1600, amplitude: 11, rnd: &rnd)

            case 7: // Warm Aged Indoor Hardwood Floorboards
                hex(0x8A5B36).setFill()
                g.fill(CGRect(origin: .zero, size: cgSize))
                let planks = 8, plankH = size / planks
                let pTones = [0x8F613B, 0x7E5230, 0x996942, 0x845734]
                for p in 0..<planks {
                    let y0 = p * plankH, y1 = y0 + plankH
                    let hx = pTones[p % pTones.count]
                    let br = (hx >> 16) & 0xFF, bg = (hx >> 8) & 0xFF, bb = hx & 0xFF
                    rgb(br, bg, bb).setFill()
                    g.fill(CGRect(x: 0, y: y0, width: size, height: plankH))
                    rgba(max(0, br - 26), max(0, bg - 20), max(0, bb - 14), 56).setFill()
                    for _ in 0..<20 {
                        let gy = y0 + 3 + rnd.nextInt(max(3, plankH - 6))
                        let gx = rnd.nextInt(size), gw = 18 + rnd.nextInt(96)
                        g.fill(CGRect(x: gx, y: gy, width: gw, height: 2))
                    }
                    let jointX = ((p * 97 + 41) % (size - 24)) + 12
                    hex(0x472C17).setFill()
                    g.fill(CGRect(x: 0, y: y0, width: size, height: 2))
                    g.fill(CGRect(x: jointX, y: y0, width: 2, height: plankH))
                }
                addPixelNoise(g, size: size, pixelSize: 2, count: 1400, amplitude: 10, rnd: &rnd)

            case 2: // Terracotta Sloped Roof Tiles (rich sun-baked clay)
                hex(0xC24E32).setFill()
                g.fill(CGRect(origin: .zero, size: cgSize))
                let courses = 4, courseH = size / courses, barrelW = 32
                for row in 0..<courses {
                    let y0 = row * courseH
                    for x in stride(from: 0, to: size, by: 2) {
                        let barrelIdx = x / barrelW
                        let tileShift = ((row * 5 + barrelIdx * 7) % 15) - 7
                        let phase = Float(x % barrelW) / Float(barrelW) * Float.pi * 2
                        let shade = Int(sin(phase) * 30)
                        let j = rnd.nextRange(-5, 6)
                        rgb(0xC8 + shade + tileShift + j, 0x54 + shade / 2 + tileShift / 2 + j, 0x35 + shade / 3 + j).setFill()
                        g.fill(CGRect(x: x, y: y0, width: 2, height: courseH))
                    }
                    hex(0x5B1D12).setFill()
                    for x in stride(from: 0, to: size, by: 2) {
                        let lx = Float((x % barrelW) - barrelW / 2)
                        let half = Float(barrelW / 2)
                        let drop = Int(6 * (1 - (lx * lx) / (half * half)))
                        g.fill(CGRect(x: x, y: y0 + courseH - 6 - drop, width: 2, height: 6 + drop))
                    }
                }
                addPixelNoise(g, size: size, pixelSize: 2, count: 1500, amplitude: 14, rnd: &rnd)

            case 3: // Ceiling Timber / Plaster
                hex(0x786C61).setFill()
                g.fill(CGRect(origin: .zero, size: cgSize))
                let planks = 4, plankH = size / planks
                for p in 0..<planks {
                    let y0 = p * plankH, j = rnd.nextRange(-6, 7)
                    rgb(0x78 + j, 0x6C + j, 0x61 + j).setFill()
                    g.fill(CGRect(x: 0, y: y0, width: size, height: plankH))
                    hex(0x574E46).setFill()
                    g.fill(CGRect(x: 0, y: y0, width: size, height: 4))
                }
                addPixelNoise(g, size: size, pixelSize: 2, count: 1400, amplitude: 10, rnd: &rnd)

            case 8: // Woven Market Awning Fabric
                hex(0xE6DFD2).setFill()
                g.fill(CGRect(origin: .zero, size: cgSize))
                let panelW = 64
                for x in stride(from: 0, to: size, by: 2) {
                    let lx = Float(x % panelW) / Float(panelW)
                    let sag = sin(lx * Float.pi)
                    let shade = Int((sag - 0.45) * 24)
                    let weft = ((x / 2) % 2 == 0) ? 4 : -4
                    rgb(228 + shade + weft, 222 + shade + weft, 209 + shade + weft).setFill()
                    g.fill(CGRect(x: x, y: 0, width: 2, height: size))
                }
                for y in stride(from: 0, to: size, by: 4) {
                    rgba(80, 72, 62, ((y / 4) % 2 == 0) ? 24 : 10).setFill()
                    g.fill(CGRect(x: 0, y: y, width: size, height: 2))
                }
                rgba(95, 84, 70, 96).setFill()
                for sx in stride(from: 0, to: size, by: panelW) {
                    g.fill(CGRect(x: sx, y: 0, width: 3, height: size))
                }
                addPixelNoise(g, size: size, pixelSize: 2, count: 1600, amplitude: 10, rnd: &rnd)

            case 11: // Iconic Cerulean-Cobalt Market Tarpaulin Canopy (ref #4)
                hex(0x325EB8).setFill()
                g.fill(CGRect(origin: .zero, size: cgSize))
                let panelW = 64
                for x in stride(from: 0, to: size, by: 2) {
                    let lx = Float(x % panelW) / Float(panelW)
                    let fold = sin(lx * Float.pi)
                    let lift = Int((fold - 0.35) * 32)
                    let thread = ((x / 2) % 2 == 0) ? 5 : -4
                    rgb(0x36 + lift / 2 + thread, 0x66 + lift + thread, 0xC4 + lift + thread).setFill()
                    g.fill(CGRect(x: x, y: 0, width: 2, height: size))
                }
                rgba(16, 30, 78, 26).setFill()
                for y in stride(from: 0, to: size, by: 4) {
                    g.fill(CGRect(x: 0, y: y, width: size, height: 2))
                }
                rgba(22, 42, 98, 120).setFill()
                for sx in stride(from: 0, to: size, by: panelW) {
                    g.fill(CGRect(x: sx, y: 0, width: 3, height: size))
                }
                rgba(138, 174, 240, 92).setFill()
                g.fill(CGRect(x: 0, y: 3, width: size, height: 3))
                addPixelNoise(g, size: size, pixelSize: 2, count: 1600, amplitude: 10, rnd: &rnd)

            case 12: // Tall Arched Renaissance Fresco
                hex(0xE8D9B5).setFill()
                g.fill(CGRect(origin: .zero, size: cgSize))
                hex(0x8A806C).setFill()
                UIBezierPath(roundedRect: CGRect(x: 6, y: 6, width: 244, height: 244), cornerRadius: 116).fill()
                g.fill(CGRect(x: 6, y: 122, width: 244, height: 128))

                hex(0x3B352A).setFill()
                UIBezierPath(roundedRect: CGRect(x: 14, y: 14, width: 228, height: 230), cornerRadius: 108).fill()
                g.fill(CGRect(x: 14, y: 120, width: 228, height: 124))

                let skyShape = UIBezierPath(roundedRect: CGRect(x: 18, y: 18, width: 220, height: 222), cornerRadius: 102)
                skyShape.append(UIBezierPath(rect: CGRect(x: 18, y: 120, width: 220, height: 120)))
                g.saveGState()
                skyShape.addClip()
                fillLinearV(g, rect: CGRect(x: 18, y: 18, width: 220, height: 222), colors: [hex(0xA67D3F), hex(0x5C4C35), hex(0x2E281F)], locations: [0, 0.55, 1])
                g.restoreGState()

                hex(0x735D3E).setFill(); g.fill(CGRect(x: 18, y: 196, width: 220, height: 44))
                hex(0xB89864).setFill(); g.fill(CGRect(x: 58, y: 182, width: 140, height: 16))
                rgba(212, 168, 78, 180).setFill(); g.fillEllipse(in: CGRect(x: 108, y: 56, width: 40, height: 40))
                hex(0x2D4F7A).setFill(); g.fillEllipse(in: CGRect(x: 94, y: 92, width: 68, height: 96))
                hex(0xB84534).setFill(); g.fillEllipse(in: CGRect(x: 108, y: 96, width: 40, height: 69))
                hex(0xE3BC8E).setFill(); g.fillEllipse(in: CGRect(x: 117, y: 66, width: 22, height: 22))
                hex(0xB83B2E).setFill(); g.fillEllipse(in: CGRect(x: 36, y: 134, width: 48, height: 90))
                hex(0xE0B98B).setFill(); g.fillEllipse(in: CGRect(x: 51, y: 117, width: 18, height: 18))
                hex(0xC79238).setFill(); g.fillEllipse(in: CGRect(x: 172, y: 136, width: 48, height: 88))
                hex(0xE0B98B).setFill(); g.fillEllipse(in: CGRect(x: 187, y: 119, width: 18, height: 18))
                hex(0xA39982).setFill(); g.fill(CGRect(x: 4, y: 240, width: 248, height: 16))
                addPixelNoise(g, size: size, pixelSize: 2, count: 1800, amplitude: 14, rnd: &rnd)

            case 13: // Ornate Gilt-Framed Tuscan Cypress & Hillside Villa Oil Painting
                hex(0x6B4A1A).setFill(); g.fill(CGRect(origin: .zero, size: cgSize))
                hex(0xB88934).setFill(); g.fill(CGRect(x: 4, y: 4, width: 248, height: 248))
                hex(0xE0B962).setFill(); g.fill(CGRect(x: 10, y: 10, width: 236, height: 236))
                hex(0x543A14).setFill(); g.fill(CGRect(x: 18, y: 18, width: 220, height: 220))

                g.saveGState()
                g.clip(to: CGRect(x: 24, y: 24, width: 208, height: 208))
                fillLinearV(g, rect: CGRect(x: 24, y: 24, width: 208, height: 126), colors: [hex(0x6C9BC4), hex(0xCBD9C8), hex(0xF2D299)], locations: [0, 0.55, 1])
                hex(0x6D824E).setFill(); g.fillEllipse(in: CGRect(x: -10, y: 118, width: 205, height: 114))
                hex(0x8A9B5A).setFill(); g.fillEllipse(in: CGRect(x: 78, y: 128, width: 182, height: 118))
                hex(0x586B3E).setFill(); g.fill(CGRect(x: 24, y: 162, width: 208, height: 70))
                hex(0xE2CEAA).setFill(); g.fill(CGRect(x: 128, y: 128, width: 46, height: 30))
                hex(0xB54B34).setFill()
                let roof = UIBezierPath()
                roof.move(to: CGPoint(x: 123, y: 128))
                roof.addLine(to: CGPoint(x: 151, y: 112))
                roof.addLine(to: CGPoint(x: 179, y: 128))
                roof.close()
                roof.fill()
                hex(0x2A4A28).setFill()
                g.fillEllipse(in: CGRect(x: 56, y: 82, width: 20, height: 104))
                g.fillEllipse(in: CGRect(x: 80, y: 96, width: 18, height: 92))
                g.fillEllipse(in: CGRect(x: 190, y: 94, width: 18, height: 90))
                g.restoreGState()
                addPixelNoise(g, size: size, pixelSize: 2, count: 1400, amplitude: 11, rnd: &rnd)

            case 14: // Venetian Carved Walnut Frame with Mediterranean Harbor Arch & Citrus
                hex(0x3D2714).setFill(); g.fill(CGRect(origin: .zero, size: cgSize))
                hex(0x593B1F).setFill(); g.fill(CGRect(x: 5, y: 5, width: 246, height: 246))
                hex(0xC79B44).setFill(); g.fill(CGRect(x: 16, y: 16, width: 224, height: 224))
                hex(0x2C1C0E).setFill(); g.fill(CGRect(x: 21, y: 21, width: 214, height: 214))

                fillLinearV(g, rect: CGRect(x: 25, y: 25, width: 206, height: 113), colors: [hex(0x88B4D6), hex(0xEED6A8)], locations: [0, 1])
                hex(0x33658A).setFill(); g.fill(CGRect(x: 25, y: 134, width: 206, height: 44))
                hex(0xBFA984).setFill(); g.fill(CGRect(x: 25, y: 174, width: 206, height: 57))
                hex(0x8C6E4B).setFill(); g.fill(CGRect(x: 25, y: 174, width: 206, height: 8))
                hex(0xA3462D).setFill()
                g.fillEllipse(in: CGRect(x: 62, y: 134, width: 46, height: 64))
                g.fill(CGRect(x: 78, y: 118, width: 14, height: 22))
                hex(0x735334).setFill(); g.fillEllipse(in: CGRect(x: 126, y: 168, width: 66, height: 28))
                hex(0xE88623).setFill()
                g.fillEllipse(in: CGRect(x: 135, y: 155, width: 22, height: 22))
                g.fillEllipse(in: CGRect(x: 161, y: 156, width: 22, height: 22))
                hex(0xE8CE38).setFill()
                g.fillEllipse(in: CGRect(x: 149, y: 148, width: 20, height: 20))
                addPixelNoise(g, size: size, pixelSize: 2, count: 1300, amplitude: 11, rnd: &rnd)

            case 9: // Wrought Iron Railings (warm chestnut-bronze, transparent open gaps between forged vertical bars)
                g.clear(CGRect(origin: .zero, size: cgSize))
                for x in stride(from: 0, to: size, by: 16) {
                    hex(0x2A1810).setFill(); g.fill(CGRect(x: x, y: 0, width: 1, height: size))
                    hex(0x56321D).setFill(); g.fill(CGRect(x: x + 1, y: 0, width: 3, height: size))
                    hex(0x7D4B2B).setFill(); g.fill(CGRect(x: x + 2, y: 0, width: 1, height: size))
                    hex(0x311C11).setFill(); g.fill(CGRect(x: x + 4, y: 0, width: 1, height: size))
                }

            case 15: // Luminous Warm Amber-Gold Frosted Glass Lantern
                hex(0x2B241E).setFill(); g.fill(CGRect(origin: .zero, size: cgSize))
                hex(0x5A442E).setFill(); g.fill(CGRect(x: 8, y: 8, width: 240, height: 240))
                hex(0x221C17).setFill(); g.fill(CGRect(x: 18, y: 18, width: 220, height: 220))
                let glowRect = CGRect(x: 28, y: 28, width: 200, height: 200)
                fillRadial(g, center: CGPoint(x: 128, y: 128), radius: 112, colors: [hex(0xFFFBE6), hex(0xFFE08A), hex(0xE89C3C)], locations: [0, 0.58, 1], rect: glowRect, oval: false)
                hex(0x352B22).setFill()
                g.fill(CGRect(x: 28, y: 28, width: 16, height: 16))
                g.fill(CGRect(x: size - 44, y: 28, width: 16, height: 16))
                g.fill(CGRect(x: 28, y: size - 44, width: 16, height: 16))
                g.fill(CGRect(x: size - 44, y: size - 44, width: 16, height: 16))
                g.fill(CGRect(x: 124, y: 28, width: 8, height: 200))
                g.fill(CGRect(x: 28, y: 124, width: 200, height: 8))
                addPixelNoise(g, size: size, pixelSize: 2, count: 500, amplitude: 6, rnd: &rnd)

            case 16, 17: // Classic CS 1.6 Italian Shuttered Faux Window (17 adds white flower box with red geraniums)
                let hasFlowers = (code == 17)
                hex(0x8C7A62).setFill(); g.fill(CGRect(origin: .zero, size: cgSize))
                hex(0x3B2C20).setFill(); g.fill(CGRect(x: 3, y: 8, width: 250, height: 232))

                for sx in [6, 204] {
                    hex(0x473323).setFill(); g.fill(CGRect(x: sx, y: 12, width: 46, height: 218))
                    hex(0x5C432F).setFill()
                    g.fill(CGRect(x: sx, y: 12, width: 46, height: 6))
                    g.fill(CGRect(x: sx, y: 222, width: 46, height: 8))
                    g.fill(CGRect(x: sx, y: 114, width: 46, height: 10))
                    for ly in stride(from: 24, to: 216, by: 9) where !(110...126).contains(ly) {
                        hex(0x2A1D13).setFill(); g.fill(CGRect(x: sx + 5, y: ly, width: 36, height: 4))
                        hex(0x654B35).setFill(); g.fill(CGRect(x: sx + 5, y: ly + 4, width: 36, height: 2))
                    }
                    let hx = sx < 100 ? sx + 40 : sx
                    hex(0x1D1916).setFill()
                    g.fill(CGRect(x: hx, y: 38, width: 6, height: 8))
                    g.fill(CGRect(x: hx, y: 192, width: 6, height: 8))
                }

                hex(0x291E15).setFill(); g.fill(CGRect(x: 54, y: 12, width: 148, height: 218))
                fillLinearV(g, rect: CGRect(x: 62, y: 20, width: 132, height: 202), colors: [hex(0x3E4B57), hex(0x20272E), hex(0x2F2721)], locations: [0, 0.55, 1])

                hex(0xD4C29E, 0.26).setFill()
                g.fill(CGRect(x: 62, y: 20, width: 22, height: 202))
                g.fill(CGRect(x: 172, y: 20, width: 22, height: 202))

                hex(0xBEDAF5, 0.18).setFill()
                g.beginPath()
                g.move(to: CGPoint(x: 74, y: 20)); g.addLine(to: CGPoint(x: 106, y: 20))
                g.addLine(to: CGPoint(x: 62, y: 108)); g.addLine(to: CGPoint(x: 62, y: 66)); g.closePath(); g.fillPath()
                hex(0xD2E2F5, 0.11).setFill()
                g.beginPath()
                g.move(to: CGPoint(x: 126, y: 20)); g.addLine(to: CGPoint(x: 148, y: 20))
                g.addLine(to: CGPoint(x: 76, y: 178)); g.addLine(to: CGPoint(x: 62, y: 178)); g.closePath(); g.fillPath()

                hex(0x3A281A).setFill()
                g.fill(CGRect(x: 58, y: 16, width: 140, height: 10))
                g.fill(CGRect(x: 58, y: 216, width: 140, height: 10))
                g.fill(CGRect(x: 58, y: 16, width: 10, height: 210))
                g.fill(CGRect(x: 188, y: 16, width: 10, height: 210))
                g.fill(CGRect(x: 123, y: 16, width: 10, height: 210))
                g.fill(CGRect(x: 58, y: 84, width: 140, height: 8))
                g.fill(CGRect(x: 58, y: 152, width: 140, height: 8))
                hex(0x6B5038).setFill()
                g.fill(CGRect(x: 68, y: 84, width: 120, height: 2))
                g.fill(CGRect(x: 68, y: 152, width: 120, height: 2))

                hex(0xDED6C5).setFill(); g.fill(CGRect(x: 40, y: 226, width: 176, height: 12))
                hex(0xF0E9DA).setFill(); g.fill(CGRect(x: 40, y: 226, width: 176, height: 4))
                hex(0x8A8070).setFill(); g.fill(CGRect(x: 44, y: 238, width: 168, height: 8))

                if hasFlowers {
                    hex(0xC9C0AF).setFill(); g.fill(CGRect(x: 58, y: 198, width: 140, height: 30))
                    hex(0xECE4D4).setFill(); g.fill(CGRect(x: 54, y: 192, width: 148, height: 8))
                    hex(0x8A8072).setFill(); g.fill(CGRect(x: 58, y: 222, width: 140, height: 6))
                    for i in 0..<24 {
                        let lx = CGFloat(64 + rnd.nextInt(128))
                        let ly = CGFloat(166 + rnd.nextInt(28))
                        let lr = CGFloat(7 + rnd.nextInt(5))
                        hex(i % 2 == 0 ? 0x35682F : 0x518B3E).setFill()
                        g.fillEllipse(in: CGRect(x: lx - lr, y: ly - lr, width: lr * 2, height: lr * 2))
                    }
                    let flowerCols = [0xD9332D, 0xEE594A, 0xB8211E]
                    for i in 0..<22 {
                        let fx = CGFloat(66 + rnd.nextInt(124))
                        let fy = CGFloat(162 + rnd.nextInt(28))
                        let fr = CGFloat(4.5) + CGFloat(rnd.nextInt(3))
                        hex(flowerCols[i % flowerCols.count]).setFill()
                        g.fillEllipse(in: CGRect(x: fx - fr, y: fy - fr, width: fr * 2, height: fr * 2))
                    }
                }
                addPixelNoise(g, size: size, pixelSize: 2, count: 1200, amplitude: 9, rnd: &rnd)

            case 18: // Market CS 1.6 Tactical Poster A — "COUNTER-STRIKE / 1.6 CLASSIC"
                hex(0xCFC7B4).setFill(); g.fill(CGRect(origin: .zero, size: cgSize))
                hex(0x1D2229).setFill(); g.fill(CGRect(x: 8, y: 8, width: 240, height: 240))
                hex(0xE39D25).setFill(); g.fill(CGRect(x: 13, y: 13, width: 230, height: 230))
                fillLinearV(g, rect: CGRect(x: 17, y: 17, width: 222, height: 222), colors: [hex(0x17202A), hex(0x253445), hex(0x14191F)], locations: [0, 0.56, 1])

                hex(0xAAC8E0, 0.11).setStroke()
                g.setLineWidth(1)
                for gr in stride(from: 36, to: 236, by: 20) {
                    g.move(to: CGPoint(x: gr, y: 17)); g.addLine(to: CGPoint(x: gr, y: 239))
                    g.move(to: CGPoint(x: 17, y: gr)); g.addLine(to: CGPoint(x: 239, y: gr))
                }
                g.strokePath()

                fillRadial(g, center: CGPoint(x: 128, y: 134), radius: 76, colors: [hex(0xF5AE2E, 0.88), hex(0xD68016, 0.47), hex(0xD68016, 0.0)], locations: [0, 0.58, 1], rect: CGRect(x: 52, y: 58, width: 152, height: 152), oval: true)
                hex(0xF0B441).setStroke(); g.setLineWidth(5); g.strokeEllipse(in: CGRect(x: 70, y: 76, width: 116, height: 116))

                // CT operator silhouette aiming rifle
                hex(0x0F141A).setFill()
                g.fillEllipse(in: CGRect(x: 98, y: 78, width: 40, height: 36))
                g.fill(CGRect(x: 94, y: 94, width: 48, height: 12))
                hex(0x5EC2F2).setFill()
                UIBezierPath(roundedRect: CGRect(x: 118, y: 93, width: 19, height: 9), cornerRadius: 3).fill()
                hex(0x0F141A).setFill()
                let opBody = UIBezierPath()
                opBody.move(to: CGPoint(x: 76, y: 198))
                opBody.addLine(to: CGPoint(x: 84, y: 132))
                opBody.addLine(to: CGPoint(x: 100, y: 114))
                opBody.addLine(to: CGPoint(x: 140, y: 114))
                opBody.addLine(to: CGPoint(x: 158, y: 136))
                opBody.addLine(to: CGPoint(x: 168, y: 198))
                opBody.close(); opBody.fill()
                hex(0x35453C).setFill()
                g.fill(CGRect(x: 98, y: 122, width: 10, height: 56))
                g.fill(CGRect(x: 132, y: 122, width: 10, height: 56))

                hex(0x11161C).setFill()
                let rifle = UIBezierPath()
                rifle.move(to: CGPoint(x: 86, y: 162))
                rifle.addLine(to: CGPoint(x: 198, y: 116))
                rifle.addLine(to: CGPoint(x: 203, y: 124))
                rifle.addLine(to: CGPoint(x: 92, y: 172))
                rifle.close(); rifle.fill()
                g.fill(CGRect(x: 142, y: 124, width: 24, height: 8))
                g.fill(CGRect(x: 194, y: 112, width: 6, height: 10))
                g.fill(CGRect(x: 128, y: 152, width: 10, height: 24))
                hex(0xF7CB6A).setStroke(); g.setLineWidth(2)
                g.move(to: CGPoint(x: 90, y: 162)); g.addLine(to: CGPoint(x: 200, y: 116)); g.strokePath()

                // Tactical crosshair reticle upper-right
                let rx: CGFloat = 196, ry: CGFloat = 88
                hex(0xF7BE38).setStroke(); g.setLineWidth(2.5)
                g.strokeEllipse(in: CGRect(x: rx - 18, y: ry - 18, width: 36, height: 36))
                g.move(to: CGPoint(x: rx - 26, y: ry)); g.addLine(to: CGPoint(x: rx - 10, y: ry))
                g.move(to: CGPoint(x: rx + 10, y: ry)); g.addLine(to: CGPoint(x: rx + 26, y: ry))
                g.move(to: CGPoint(x: rx, y: ry - 26)); g.addLine(to: CGPoint(x: rx, y: ry - 10))
                g.move(to: CGPoint(x: rx, y: ry + 10)); g.addLine(to: CGPoint(x: rx, y: ry + 26))
                g.strokePath()
                hex(0xFF5733).setFill(); g.fillEllipse(in: CGRect(x: rx - 3, y: ry - 3, width: 6, height: 6))

                // Corner masking tape strips
                hex(0xE0D6BC, 0.75).setFill()
                g.saveGState(); g.translateBy(x: 22, y: 22); g.rotate(by: -42 * .pi / 180); g.fill(CGRect(x: -18, y: -7, width: 38, height: 14)); g.restoreGState()
                g.saveGState(); g.translateBy(x: 234, y: 22); g.rotate(by: 42 * .pi / 180); g.fill(CGRect(x: -20, y: -7, width: 38, height: 14)); g.restoreGState()

                let pStyle = NSMutableParagraphStyle(); pStyle.alignment = .center
                let topAttrs: [NSAttributedString.Key: Any] = [.font: UIFont.boldSystemFont(ofSize: 10.5), .foregroundColor: hex(0xF2A829), .paragraphStyle: pStyle]
                ("STRIKE 1.0 · SPECIAL EDITION" as NSString).draw(in: CGRect(x: 16, y: 26, width: 224, height: 16), withAttributes: topAttrs)
                let shAttrs: [NSAttributedString.Key: Any] = [.font: UIFont.boldSystemFont(ofSize: 21.5), .foregroundColor: hex(0x0D1217), .paragraphStyle: pStyle]
                ("COUNTER-STRIKE" as NSString).draw(in: CGRect(x: 17, y: 44, width: 224, height: 30), withAttributes: shAttrs)
                let titleAttrs: [NSAttributedString.Key: Any] = [.font: UIFont.boldSystemFont(ofSize: 21.5), .foregroundColor: hex(0xF5F1E6), .paragraphStyle: pStyle]
                ("COUNTER-STRIKE" as NSString).draw(in: CGRect(x: 16, y: 43, width: 224, height: 30), withAttributes: titleAttrs)
                hex(0xE39D25).setFill(); UIBezierPath(roundedRect: CGRect(x: 42, y: 198, width: 172, height: 22), cornerRadius: 4).fill()
                let subAttrs: [NSAttributedString.Key: Any] = [.font: UIFont.boldSystemFont(ofSize: 13.5), .foregroundColor: hex(0x181E24), .paragraphStyle: pStyle]
                ("1.6 CLASSIC" as NSString).draw(in: CGRect(x: 42, y: 201, width: 172, height: 18), withAttributes: subAttrs)
                let footAttrs: [NSAttributedString.Key: Any] = [.font: UIFont.boldSystemFont(ofSize: 9.2), .foregroundColor: hex(0xD8DEE6), .paragraphStyle: pStyle]
                ("CT vs T · TACTICAL SHOOTER" as NSString).draw(in: CGRect(x: 18, y: 225, width: 220, height: 14), withAttributes: footAttrs)
                addPixelNoise(g, size: size, pixelSize: 2, count: 1100, amplitude: 9, rnd: &rnd)

            case 19: // Market CS 1.6 Poster B — "CS_ITALY / HOSTAGE RESCUE"
                hex(0xCBBFA9).setFill(); g.fill(CGRect(origin: .zero, size: cgSize))
                hex(0x1E252D).setFill(); g.fill(CGRect(x: 8, y: 8, width: 240, height: 240))
                hex(0xD96E32).setFill(); g.fill(CGRect(x: 13, y: 13, width: 230, height: 230))
                fillLinearV(g, rect: CGRect(x: 17, y: 17, width: 222, height: 168), colors: [hex(0x1C2F4A), hex(0x3B5E82), hex(0xD49B6A)], locations: [0, 0.58, 1])

                // Stylized Italian village archway & terracotta rooflines
                hex(0x2A211B).setFill()
                g.fill(CGRect(x: 17, y: 142, width: 222, height: 97))
                g.fill(CGRect(x: 30, y: 114, width: 58, height: 34))
                g.fill(CGRect(x: 166, y: 102, width: 58, height: 46))
                g.fillEllipse(in: CGRect(x: 108, y: 128, width: 40, height: 58))
                hex(0xB54B32).setFill()
                let lRoof = UIBezierPath()
                lRoof.move(to: CGPoint(x: 24, y: 115)); lRoof.addLine(to: CGPoint(x: 59, y: 94)); lRoof.addLine(to: CGPoint(x: 94, y: 115)); lRoof.close(); lRoof.fill()
                let rRoof = UIBezierPath()
                rRoof.move(to: CGPoint(x: 160, y: 103)); rRoof.addLine(to: CGPoint(x: 195, y: 82)); rRoof.addLine(to: CGPoint(x: 230, y: 103)); rRoof.close(); rRoof.fill()

                fillRadial(g, center: CGPoint(x: 128, y: 116), radius: 48, colors: [hex(0xEE7C34, 0.71), hex(0xEE7C34, 0.0)], locations: [0, 1], rect: CGRect(x: 80, y: 68, width: 96, height: 96), oval: true)
                hex(0xF2B84B).setStroke(); g.setLineWidth(4.5); g.strokeEllipse(in: CGRect(x: 90, y: 78, width: 76, height: 76))
                hex(0xFFFFFF).setStroke(); g.setLineWidth(2.5)
                g.move(to: CGPoint(x: 78, y: 116)); g.addLine(to: CGPoint(x: 106, y: 116))
                g.move(to: CGPoint(x: 150, y: 116)); g.addLine(to: CGPoint(x: 178, y: 116))
                g.move(to: CGPoint(x: 128, y: 66)); g.addLine(to: CGPoint(x: 128, y: 94))
                g.move(to: CGPoint(x: 128, y: 138)); g.addLine(to: CGPoint(x: 128, y: 166))
                g.strokePath()
                hex(0x141920).setStroke(); g.setLineWidth(5)
                g.move(to: CGPoint(x: 104, y: 138)); g.addLine(to: CGPoint(x: 152, y: 94))
                g.move(to: CGPoint(x: 104, y: 94)); g.addLine(to: CGPoint(x: 152, y: 138))
                g.strokePath()
                hex(0xFFE094).setStroke(); g.setLineWidth(2)
                g.move(to: CGPoint(x: 105, y: 137)); g.addLine(to: CGPoint(x: 151, y: 95))
                g.move(to: CGPoint(x: 105, y: 95)); g.addLine(to: CGPoint(x: 151, y: 137))
                g.strokePath()
                hex(0xE3432D).setFill(); g.fillEllipse(in: CGRect(x: 123, y: 111, width: 10, height: 10))

                hex(0xE0D6BC, 0.75).setFill()
                g.saveGState(); g.translateBy(x: 22, y: 22); g.rotate(by: -42 * .pi / 180); g.fill(CGRect(x: -18, y: -7, width: 38, height: 14)); g.restoreGState()
                g.saveGState(); g.translateBy(x: 234, y: 22); g.rotate(by: 42 * .pi / 180); g.fill(CGRect(x: -20, y: -7, width: 38, height: 14)); g.restoreGState()

                let pStyle = NSMutableParagraphStyle(); pStyle.alignment = .center
                let topAttrs: [NSAttributedString.Key: Any] = [.font: UIFont.boldSystemFont(ofSize: 10.5), .foregroundColor: hex(0xF5C36A), .paragraphStyle: pStyle]
                ("MAP BRIEFING · MARKET" as NSString).draw(in: CGRect(x: 16, y: 24, width: 224, height: 16), withAttributes: topAttrs)
                let shAttrs: [NSAttributedString.Key: Any] = [.font: UIFont.boldSystemFont(ofSize: 30), .foregroundColor: hex(0x0D1218), .paragraphStyle: pStyle]
                ("CS_ITALY" as NSString).draw(in: CGRect(x: 17, y: 40, width: 224, height: 36), withAttributes: shAttrs)
                let titleAttrs: [NSAttributedString.Key: Any] = [.font: UIFont.boldSystemFont(ofSize: 30), .foregroundColor: hex(0xFFF8E8), .paragraphStyle: pStyle]
                ("CS_ITALY" as NSString).draw(in: CGRect(x: 16, y: 39, width: 224, height: 36), withAttributes: titleAttrs)
                hex(0xD96E32).setFill(); UIBezierPath(roundedRect: CGRect(x: 36, y: 192, width: 184, height: 24), cornerRadius: 4).fill()
                let subAttrs: [NSAttributedString.Key: Any] = [.font: UIFont.boldSystemFont(ofSize: 13), .foregroundColor: hex(0xFFF8EE), .paragraphStyle: pStyle]
                ("HOSTAGE RESCUE" as NSString).draw(in: CGRect(x: 36, y: 196, width: 184, height: 18), withAttributes: subAttrs)
                let footAttrs: [NSAttributedString.Key: Any] = [.font: UIFont.boldSystemFont(ofSize: 9.2), .foregroundColor: hex(0xE6D3B3), .paragraphStyle: pStyle]
                ("COUNTER-STRIKE · PLAY NOW" as NSString).draw(in: CGRect(x: 18, y: 222, width: 220, height: 14), withAttributes: footAttrs)
                addPixelNoise(g, size: size, pixelSize: 2, count: 1100, amplitude: 9, rnd: &rnd)

            case 20: // Classic Italian Arched Closed Double Oak Street Door
                hex(0x6B6357).setFill(); g.fill(CGRect(origin: .zero, size: cgSize))
                hex(0xBFB5A2).setFill()
                g.fill(CGRect(x: 14, y: 68, width: 228, height: 176))
                g.fillEllipse(in: CGRect(x: 14, y: 8, width: 228, height: 156))
                hex(0x544B3F).setStroke(); g.setLineWidth(2)
                for i in 0...8 {
                    let ang = Double(180.0 + Double(i) * 22.5) * Double.pi / 180.0
                    g.move(to: CGPoint(x: 128 + cos(ang) * 86, y: 86 + sin(ang) * 56))
                    g.addLine(to: CGPoint(x: 128 + cos(ang) * 114, y: 86 + sin(ang) * 78))
                }
                g.strokePath()
                hex(0xDCD3C1).setFill(); g.fill(CGRect(x: 114, y: 6, width: 28, height: 28))

                hex(0x1D1610).setFill()
                g.fill(CGRect(x: 36, y: 76, width: 184, height: 168))
                g.fillEllipse(in: CGRect(x: 36, y: 28, width: 184, height: 116))

                hex(0x2A3540).setFill()
                g.fillEllipse(in: CGRect(x: 44, y: 34, width: 168, height: 100))
                hex(0x1E1915).setStroke(); g.setLineWidth(3)
                for i in 0...6 {
                    let ang = Double(180.0 + Double(i) * 30.0) * Double.pi / 180.0
                    g.move(to: CGPoint(x: 128, y: 84))
                    g.addLine(to: CGPoint(x: 128 + cos(ang) * 84, y: 84 + sin(ang) * 50))
                }
                g.strokePath()

                hex(0x3D2717).setFill(); g.fill(CGRect(x: 38, y: 82, width: 180, height: 12))
                hex(0x5C3D25).setFill(); g.fill(CGRect(x: 38, y: 82, width: 180, height: 3))

                for dx in [44, 130] {
                    hex(0x52341D).setFill(); g.fill(CGRect(x: dx, y: 94, width: 82, height: 146))
                    for px in stride(from: 0, to: 82, by: 16) {
                        let tone = ((px / 16) % 2 == 0) ? 6 : -6
                        rgb(0x56 + tone, 0x37 + tone / 2, 0x20 + tone / 2).setFill()
                        g.fill(CGRect(x: dx + px, y: 94, width: 14, height: 146))
                        hex(0x2B1A0E).setFill(); g.fill(CGRect(x: dx + px + 14, y: 94, width: 2, height: 146))
                    }
                    for py in [108, 174] {
                        let ph = (py == 108) ? 54 : 52
                        hex(0x2E1C0F).setFill(); g.fill(CGRect(x: dx + 12, y: py, width: 58, height: ph))
                        hex(0x6A472B).setFill(); g.fill(CGRect(x: dx + 16, y: py + 4, width: 50, height: ph - 8))
                        hex(0x472C19).setFill(); g.fill(CGRect(x: dx + 20, y: py + 8, width: 42, height: ph - 16))
                    }
                }
                hex(0x1D120A).setFill(); g.fill(CGRect(x: 126, y: 94, width: 4, height: 146))

                hex(0x1F1C1A).setFill()
                for hy in [112, 210] {
                    g.fill(CGRect(x: 44, y: hy, width: 34, height: 8))
                    g.fill(CGRect(x: 178, y: hy, width: 34, height: 8))
                }
                hex(0xC99E46).setStroke(); g.setLineWidth(3)
                g.strokeEllipse(in: CGRect(x: 101, y: 159, width: 14, height: 14))
                g.strokeEllipse(in: CGRect(x: 141, y: 159, width: 14, height: 14))
                hex(0xF0CE74).setFill()
                g.fillEllipse(in: CGRect(x: 105, y: 157, width: 6, height: 6))
                g.fillEllipse(in: CGRect(x: 145, y: 157, width: 6, height: 6))

                hex(0xD9D0BE).setFill(); g.fill(CGRect(x: 10, y: 240, width: 236, height: 10))
                hex(0x8A8070).setFill(); g.fill(CGRect(x: 10, y: 250, width: 236, height: 6))
                addPixelNoise(g, size: size, pixelSize: 2, count: 1300, amplitude: 10, rnd: &rnd)

            case 21: // Classic Rectangular Italian Paneled Wooden Street Door with Transom Light
                hex(0x6B6357).setFill(); g.fill(CGRect(origin: .zero, size: cgSize))
                hex(0xCBC1AE).setFill(); g.fill(CGRect(x: 18, y: 14, width: 220, height: 228))
                hex(0xEAE2D1).setFill(); g.fill(CGRect(x: 14, y: 10, width: 228, height: 18))
                hex(0x8D8372).setFill(); g.fill(CGRect(x: 18, y: 28, width: 220, height: 7))

                hex(0x241911).setFill(); g.fill(CGRect(x: 38, y: 35, width: 180, height: 205))
                hex(0x2F3B45).setFill(); g.fill(CGRect(x: 46, y: 41, width: 164, height: 39))
                hex(0x201812).setFill()
                g.fill(CGRect(x: 98, y: 41, width: 6, height: 39))
                g.fill(CGRect(x: 152, y: 41, width: 6, height: 39))
                hex(0x442B18).setFill(); g.fill(CGRect(x: 38, y: 80, width: 180, height: 12))

                hex(0x5C331E).setFill(); g.fill(CGRect(x: 44, y: 92, width: 168, height: 148))
                for x in stride(from: 44, to: 212, by: 14) {
                    let shift = ((x / 14) % 2 == 0) ? 5 : -5
                    rgb(0x5E + shift, 0x35 + shift / 2, 0x20 + shift / 2).setFill()
                    g.fill(CGRect(x: x, y: 92, width: 12, height: 148))
                    hex(0x2E180C).setFill(); g.fill(CGRect(x: x + 12, y: 92, width: 2, height: 148))
                }
                for px in [56, 136] {
                    for py in [104, 150, 194] {
                        let ph = (py == 194) ? 36 : 34
                        hex(0x2C170B).setFill(); g.fill(CGRect(x: px, y: py, width: 64, height: ph))
                        hex(0x754428).setFill(); g.fill(CGRect(x: px + 4, y: py + 4, width: 56, height: ph - 8))
                        hex(0x4A2816).setFill(); g.fill(CGRect(x: px + 8, y: py + 8, width: 48, height: ph - 16))
                    }
                }
                hex(0x1D1916).setFill()
                for sy in [100, 144, 188, 232] {
                    g.fill(CGRect(x: 47, y: sy, width: 4, height: 4))
                    g.fill(CGRect(x: 205, y: sy, width: 4, height: 4))
                }
                hex(0xC79B42).setFill(); g.fill(CGRect(x: 190, y: 158, width: 10, height: 30))
                hex(0xF0CF78).setFill(); g.fill(CGRect(x: 192, y: 166, width: 6, height: 6))
                hex(0x291E10).setFill(); g.fill(CGRect(x: 194, y: 178, width: 2, height: 5))

                hex(0xDDD4C2).setFill(); g.fill(CGRect(x: 10, y: 240, width: 236, height: 10))
                hex(0x8A8070).setFill(); g.fill(CGRect(x: 10, y: 250, width: 236, height: 6))
                addPixelNoise(g, size: size, pixelSize: 2, count: 1300, amplitude: 10, rnd: &rnd)

            default:
                hex(0xF0E8D8).setFill()
                g.fill(CGRect(origin: .zero, size: cgSize))
            }
        }
    }

    // MARK: - Block Textures (de_dust2, cs_assault, fy_iceworld, dm_crossfire, cs_mansion)

    private static func renderBlockMaterial(tex: BlockTexture) -> UIImage {
        let size = 64
        let scale = 2
        let imgSize = CGSize(width: size * scale, height: size * scale)
        var rnd = DetRng(seed: tex.rawValue * 917 + 13)
        return UIGraphicsImageRenderer(size: imgSize).image { ctx in
            let g = ctx.cgContext
            for y in 0..<size {
                for x in 0..<size {
                    let n = rnd.nextRange(-10, 11)
                    let c: UIColor
                    switch tex {
                    case .cobblestone:
                        let row = y / 8, shift = (row % 2 == 0) ? 0 : 5
                        let bx = (x + shift) % 10, by = y % 8
                        let st = (((x + shift) / 10 + row * 7) % 4) * 9
                        c = (bx == 0 || by == 0) ? rgb(62 + n, 58 + n, 55 + n) : rgb(118 + st + n, 112 + st + n, 106 + st + n)
                    case .italyStucco:
                        let grit = rnd.nextRange(-6, 7), bw = (y > 54) ? -12 : 0
                        c = rgb(228 + grit + bw, 222 + grit + bw, 210 + grit + bw)
                    case .terracotta:
                        let ridge = x % 8
                        let sh = ridge < 2 ? -24 : (ridge > 6 ? 14 : 0)
                        let row = (y % 16 == 0) ? -28 : 0
                        c = rgb(186 + sh + row + n / 2, 82 + sh / 2 + row + n / 2, 52 + row + n / 2)
                    case .woodCrate:
                        let border = x < 5 || x >= size - 5 || y < 5 || y >= size - 5
                        let diag = abs(x - y) <= 3 && x >= 6 && x <= size - 7
                        let plank = (y % 16 == 0)
                        let grain = ((x * 3 + y) % 9 == 0)
                        if border || diag { c = rgb(146 + n, 104 + n, 62 + n) }
                        else if plank { c = rgb(96 + n, 68 + n, 38 + n) }
                        else if grain { c = rgb(162 + n, 120 + n, 72 + n) }
                        else { c = rgb(178 + n, 134 + n, 82 + n) }
                    case .stoneArch:
                        let row = y / 16, shift = (row % 2 == 0) ? 0 : 16
                        let bx = (x + shift) % 32, by = y % 16
                        c = (bx <= 1 || by <= 1) ? rgb(122 + n, 114 + n, 100 + n) : rgb(176 + n, 166 + n, 146 + n)
                    case .water:
                        let w = (((x + y * 2) % 16) < 4) ? 24 : 0
                        c = rgb(38 + w, 128 + w, 186 + w)
                    case .awningRed:
                        c = ((x / 8) % 2 == 0) ? rgb(198 + n, 44 + n, 44 + n) : rgb(242 + n / 2, 236 + n / 2, 224 + n / 2)
                    case .awningGreen:
                        c = ((x / 8) % 2 == 0) ? rgb(42 + n, 142 + n, 68 + n) : rgb(242 + n / 2, 236 + n / 2, 224 + n / 2)
                    case .concreteFloor:
                        c = (x % 32 == 0 || y % 32 == 0) ? rgb(64, 68, 72) : rgb(108 + n, 112 + n, 116 + n)
                    case .bunkerWall:
                        let panel = (x % 32 == 0 || y % 32 == 0)
                        let rivet = (x % 32 == 4 || x % 32 == 28) && (y % 32 == 4 || y % 32 == 28)
                        c = rivet ? rgb(54, 58, 64) : (panel ? rgb(70, 76, 82) : rgb(96 + n / 2, 102 + n / 2, 108 + n / 2))
                    case .hazardStripe:
                        let stripe = ((x + y) / 10) % 2 == 0
                        c = stripe ? rgb(235 + n / 2, 180 + n / 2, 16) : rgb(28 + n / 2, 30 + n / 2, 34 + n / 2)
                    case .metalGrate:
                        let hole = (x % 8 >= 2 && x % 8 <= 5) && (y % 8 >= 2 && y % 8 <= 5)
                        c = hole ? rgb(42 + n / 2, 48 + n / 2, 54 + n / 2) : rgb(118 + n / 2, 126 + n / 2, 134 + n / 2)
                    case .woodFloor:
                        let plank = (y % 12 == 0), endJoint = (x + (y / 12) * 23) % 48 == 0
                        c = (plank || endJoint) ? rgb(78 + n, 52 + n, 32 + n) : rgb(138 + n, 96 + n, 58 + n)
                    case .rescuePad:
                        let border = x < 4 || x >= size - 4 || y < 4 || y >= size - 4
                        let cross = (abs(x - 32) < 6 && y >= 16 && y <= 48) || (abs(y - 32) < 6 && x >= 16 && x <= 48)
                        c = border ? rgb(245, 185, 20) : (cross ? rgb(80, 235, 120) : rgb(32, 92, 54))
                    case .sandstone:
                        let row = y / 16, shift = (row % 2 == 0) ? 0 : 16
                        let seam = ((x + shift) % 32 == 0) || (y % 16 == 0)
                        let w = (y > 52) ? -14 : 0
                        c = seam ? rgb(164 + n, 134 + n, 92 + n) : rgb(216 + w + n, 184 + w + n, 132 + w + n)
                    case .sandFloor:
                        let ripple = (((x + y * 2) % 14) < 3) ? 8 : 0
                        c = rgb(220 + ripple + n, 194 + ripple + n, 142 + ripple + n)
                    case .desertDoor:
                        let frame = x < 4 || x >= size - 4 || y < 4 || y >= size - 4
                        let panel = ((x >= 10 && x <= 26) || (x >= 38 && x <= 54)) && (y >= 10 && y <= 54)
                        let plank = (x % 8 == 0)
                        c = frame ? rgb(66 + n, 44 + n, 26 + n) : (plank ? rgb(86 + n, 58 + n, 34 + n) : (panel ? rgb(124 + n, 86 + n, 50 + n) : rgb(104 + n, 70 + n, 40 + n)))
                    case .brickWarehouse:
                        let row = y / 8, shift = (row % 2 == 0) ? 0 : 8
                        let mortar = ((x + shift) % 16 == 0) || (y % 8 == 0)
                        let tint = (((x + shift) / 16 + row * 5) % 3) * 8
                        c = mortar ? rgb(88 + n / 2, 84 + n / 2, 80 + n / 2) : rgb(148 + tint + n, 74 + tint / 2 + n, 58 + n)
                    case .rollupDoor:
                        let rib = (y % 6 < 2), frame = (x < 3 || x >= size - 3)
                        c = frame ? rgb(54, 60, 68) : (rib ? rgb(74 + n / 2, 84 + n / 2, 96 + n / 2) : rgb(108 + n / 2, 118 + n / 2, 130 + n / 2))
                    case .iceFloor:
                        let tile = (x % 32 == 0 || y % 32 == 0), glint = (((x * 3 + y * 5) % 29) < 3) ? 18 : 0
                        c = tile ? rgb(146, 198, 224) : rgb(206 + glint + n / 2, 234 + glint + n / 2, 248)
                    case .iceBlock:
                        let border = x < 3 || x >= size - 3 || y < 3 || y >= size - 3
                        let diag = abs((x - y + 64) % 32 - 16) <= 1
                        c = border ? rgb(198, 236, 252) : (diag ? rgb(172 + n / 2, 222 + n / 2, 246) : rgb(124 + n / 2, 196 + n / 2, 232))
                    case .snowWall:
                        let drift = (y < 14) ? 14 : 0
                        c = rgb(224 + drift + n / 2, 234 + drift + n / 2, 246)
                    case .awningBlue:
                        c = ((x / 8) % 2 == 0) ? rgb(44 + n, 92 + n, 178 + n) : rgb(236 + n / 2, 236 + n / 2, 230 + n / 2)
                    }
                    c.setFill()
                    g.fill(CGRect(x: x * scale, y: y * scale, width: scale, height: scale))
                }
            }
        }
    }

    // MARK: - CoreGraphics Helpers

    private static func rgb(_ r: Int, _ g: Int, _ b: Int) -> UIColor {
        UIColor(
            red: CGFloat(min(max(r, 0), 255)) / 255.0,
            green: CGFloat(min(max(g, 0), 255)) / 255.0,
            blue: CGFloat(min(max(b, 0), 255)) / 255.0,
            alpha: 1.0
        )
    }

    private static func rgba(_ r: Int, _ g: Int, _ b: Int, _ a: Int) -> UIColor {
        UIColor(
            red: CGFloat(min(max(r, 0), 255)) / 255.0,
            green: CGFloat(min(max(g, 0), 255)) / 255.0,
            blue: CGFloat(min(max(b, 0), 255)) / 255.0,
            alpha: CGFloat(min(max(a, 0), 255)) / 255.0
        )
    }

    private static func hex(_ value: Int) -> UIColor {
        rgb((value >> 16) & 0xFF, (value >> 8) & 0xFF, value & 0xFF)
    }

    private static func hex(_ value: Int, _ alpha: CGFloat) -> UIColor {
        hex(value).withAlphaComponent(alpha)
    }

    private static func addPixelNoise(_ g: CGContext, size: Int, pixelSize: Int, count: Int, amplitude: Int, rnd: inout DetRng) {
        let cells = max(1, size / pixelSize)
        for _ in 0..<count {
            let px = rnd.nextInt(cells) * pixelSize
            let py = rnd.nextInt(cells) * pixelSize
            let dark = rnd.nextBool()
            let alpha = 18 + rnd.nextInt(max(1, amplitude * 2))
            (dark ? rgba(18, 16, 14, alpha) : rgba(245, 242, 236, alpha)).setFill()
            g.fill(CGRect(x: px, y: py, width: pixelSize, height: pixelSize))
        }
    }

    private static func fillRadial(_ g: CGContext, center: CGPoint, radius: CGFloat, colors: [UIColor], locations: [CGFloat]? = nil, rect: CGRect, oval: Bool) {
        let cs = CGColorSpaceCreateDeviceRGB()
        let cgColors = colors.map(\.cgColor) as CFArray
        guard let grad = CGGradient(colorsSpace: cs, colors: cgColors, locations: locations) else { return }
        g.saveGState()
        if oval {
            g.addEllipse(in: rect)
            g.clip()
        } else {
            g.clip(to: rect)
        }
        g.drawRadialGradient(grad, startCenter: center, startRadius: 0, endCenter: center, endRadius: radius, options: [.drawsAfterEndLocation])
        g.restoreGState()
    }

    private static func fillLinearV(_ g: CGContext, rect: CGRect, colors: [UIColor], locations: [CGFloat]? = nil) {
        let cs = CGColorSpaceCreateDeviceRGB()
        let cgColors = colors.map(\.cgColor) as CFArray
        guard let grad = CGGradient(colorsSpace: cs, colors: cgColors, locations: locations) else { return }
        g.saveGState()
        g.clip(to: rect)
        g.drawLinearGradient(grad, start: CGPoint(x: rect.minX, y: rect.minY), end: CGPoint(x: rect.minX, y: rect.maxY), options: [.drawsBeforeStartLocation, .drawsAfterEndLocation])
        g.restoreGState()
    }

    private static func fillLinearH(_ g: CGContext, rect: CGRect, colors: [UIColor], locations: [CGFloat]? = nil) {
        let cs = CGColorSpaceCreateDeviceRGB()
        let cgColors = colors.map(\.cgColor) as CFArray
        guard let grad = CGGradient(colorsSpace: cs, colors: cgColors, locations: locations) else { return }
        g.saveGState()
        g.clip(to: rect)
        g.drawLinearGradient(grad, start: CGPoint(x: rect.minX, y: rect.minY), end: CGPoint(x: rect.maxX, y: rect.minY), options: [.drawsBeforeStartLocation, .drawsAfterEndLocation])
        g.restoreGState()
    }

    private static func fillLinearDiag(_ g: CGContext, size: CGSize, colors: [UIColor], locations: [CGFloat]? = nil) {
        let cs = CGColorSpaceCreateDeviceRGB()
        let cgColors = colors.map(\.cgColor) as CFArray
        guard let grad = CGGradient(colorsSpace: cs, colors: cgColors, locations: locations) else { return }
        g.saveGState()
        g.clip(to: CGRect(origin: .zero, size: size))
        g.drawLinearGradient(grad, start: .zero, end: CGPoint(x: size.width, y: size.height), options: [.drawsBeforeStartLocation, .drawsAfterEndLocation])
        g.restoreGState()
    }
}

private extension UIColor {
    func solidSquare(size: CGFloat = 64) -> UIImage {
        UIGraphicsImageRenderer(size: CGSize(width: size, height: size)).image { ctx in
            self.setFill()
            ctx.fill(CGRect(x: 0, y: 0, width: size, height: size))
        }
    }
}
