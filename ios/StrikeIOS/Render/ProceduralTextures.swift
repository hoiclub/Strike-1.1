import UIKit

enum ProceduralTextures {
    private static var objCache: [Int: UIImage] = [:]
    private static var blockCache: [BlockTexture: UIImage] = [:]

    static func image(forObjMatCode code: Int) -> UIImage {
        if let cached = objCache[code] { return cached }
        let img = renderObjMaterial(code: code)
        objCache[code] = img
        return img
    }

    static func image(forBlock tex: BlockTexture) -> UIImage {
        if let cached = blockCache[tex] { return cached }
        let img = renderBlockMaterial(tex: tex)
        blockCache[tex] = img
        return img
    }

    private static func renderObjMaterial(code: Int) -> UIImage {
        let size = CGSize(width: 256, height: 256)
        let renderer = UIGraphicsImageRenderer(size: size)
        return renderer.image { ctx in
            let g = ctx.cgContext
            switch code {
            case 2: // Terracotta roof tiles
                UIColor(red: 0.72, green: 0.34, blue: 0.21, alpha: 1).setFill()
                g.fill(CGRect(origin: .zero, size: size))
                UIColor(red: 0.56, green: 0.24, blue: 0.14, alpha: 0.65).setFill()
                for row in stride(from: 0, to: 256, by: 32) {
                    g.fill(CGRect(x: 0, y: row, width: 256, height: 4))
                    for col in stride(from: (row / 32) % 2 * 16, to: 256, by: 32) {
                        g.fill(CGRect(x: col, y: row, width: 3, height: 32))
                    }
                }
            case 3, 7: // Timber ceiling / hardwood floor
                UIColor(red: 0.52, green: 0.36, blue: 0.22, alpha: 1).setFill()
                g.fill(CGRect(origin: .zero, size: size))
                UIColor(red: 0.34, green: 0.22, blue: 0.13, alpha: 0.6).setFill()
                for y in stride(from: 0, to: 256, by: 32) {
                    g.fill(CGRect(x: 0, y: y, width: 256, height: 3))
                }
            case 4: // Cobblestone road
                UIColor(red: 0.56, green: 0.54, blue: 0.49, alpha: 1).setFill()
                g.fill(CGRect(origin: .zero, size: size))
                for y in stride(from: 0, to: 256, by: 32) {
                    let shift = ((y / 32) % 2) * 16
                    for x in stride(from: -16, to: 256, by: 32) {
                        let tone = CGFloat((x * 13 + y * 7) & 31) / 140.0
                        UIColor(red: 0.50 + tone, green: 0.48 + tone, blue: 0.44 + tone, alpha: 1).setFill()
                        g.fill(CGRect(x: x + shift + 2, y: y + 2, width: 28, height: 28))
                    }
                }
            case 5, 10: // Limestone plinth / stone steps
                UIColor(red: 0.64, green: 0.60, blue: 0.53, alpha: 1).setFill()
                g.fill(CGRect(origin: .zero, size: size))
                UIColor(red: 0.42, green: 0.39, blue: 0.34, alpha: 0.55).setFill()
                for y in stride(from: 0, to: 256, by: 42) {
                    g.fill(CGRect(x: 0, y: y, width: 256, height: 4))
                }
            case 6: // Wooden crate
                UIColor(red: 0.58, green: 0.43, blue: 0.27, alpha: 1).setFill()
                g.fill(CGRect(origin: .zero, size: size))
                UIColor(red: 0.36, green: 0.24, blue: 0.13, alpha: 1).setStroke()
                g.setLineWidth(14)
                g.stroke(CGRect(x: 10, y: 10, width: 236, height: 236))
                g.move(to: CGPoint(x: 14, y: 14))
                g.addLine(to: CGPoint(x: 242, y: 242))
                g.strokePath()
            case 8: // Market awning stripes
                for x in stride(from: 0, to: 256, by: 32) {
                    ((x / 32) % 2 == 0 ? UIColor(red: 0.72, green: 0.20, blue: 0.18, alpha: 1) : UIColor(red: 0.94, green: 0.90, blue: 0.82, alpha: 1)).setFill()
                    g.fill(CGRect(x: x, y: 0, width: 32, height: 256))
                }
            case 9: // Wrought iron
                UIColor(red: 0.20, green: 0.22, blue: 0.25, alpha: 1).setFill()
                g.fill(CGRect(origin: .zero, size: size))
            case 11: // Blue canopy
                UIColor(red: 0.19, green: 0.36, blue: 0.58, alpha: 1).setFill()
                g.fill(CGRect(origin: .zero, size: size))
            case 15: // Glowing wrought-iron sconce / lantern frosted glass
                UIColor(red: 0.16, green: 0.13, blue: 0.11, alpha: 1).setFill()
                g.fill(CGRect(origin: .zero, size: size))
                UIColor(red: 0.35, green: 0.26, blue: 0.18, alpha: 1).setFill()
                g.fill(CGRect(x: 8, y: 8, width: 240, height: 240))
                UIColor(red: 0.13, green: 0.10, blue: 0.08, alpha: 1).setFill()
                g.fill(CGRect(x: 18, y: 18, width: 220, height: 220))
                UIColor(red: 1.0, green: 0.88, blue: 0.54, alpha: 1).setFill()
                g.fill(CGRect(x: 28, y: 28, width: 200, height: 200))
                UIColor(red: 1.0, green: 0.98, blue: 0.88, alpha: 1).setFill()
                g.fillEllipse(in: CGRect(x: 56, y: 56, width: 144, height: 144))
                UIColor(red: 0.20, green: 0.16, blue: 0.13, alpha: 1).setFill()
                g.fill(CGRect(x: 124, y: 28, width: 8, height: 200))
                g.fill(CGRect(x: 28, y: 124, width: 200, height: 8))
            default: // Stucco wall (base white-warm so vertex color drives Mediterranean districts)
                UIColor(red: 0.96, green: 0.94, blue: 0.90, alpha: 1).setFill()
                g.fill(CGRect(origin: .zero, size: size))
                UIColor(red: 0.82, green: 0.78, blue: 0.72, alpha: 0.18).setFill()
                for i in 0..<180 {
                    let px = (i * 53) % 250
                    let py = (i * 97) % 250
                    g.fill(CGRect(x: px, y: py, width: 5, height: 4))
                }
            }
        }
    }

    private static func renderBlockMaterial(tex: BlockTexture) -> UIImage {
        switch tex {
        case .cobblestone: return renderObjMaterial(code: 4)
        case .italyStucco: return UIColor(red: 0.92, green: 0.80, blue: 0.58, alpha: 1).solidSquare()
        case .terracotta: return renderObjMaterial(code: 2)
        case .woodCrate: return renderObjMaterial(code: 6)
        case .stoneArch: return renderObjMaterial(code: 5)
        case .woodFloor: return renderObjMaterial(code: 7)
        case .awningRed: return renderObjMaterial(code: 8)
        case .awningBlue: return renderObjMaterial(code: 11)
        case .water: return UIColor(red: 0.16, green: 0.45, blue: 0.62, alpha: 0.85).solidSquare()
        case .sandstone: return UIColor(red: 0.82, green: 0.72, blue: 0.52, alpha: 1).solidSquare()
        case .sandFloor: return UIColor(red: 0.86, green: 0.77, blue: 0.57, alpha: 1).solidSquare()
        case .desertDoor: return UIColor(red: 0.48, green: 0.32, blue: 0.19, alpha: 1).solidSquare()
        case .brickWarehouse: return UIColor(red: 0.52, green: 0.28, blue: 0.22, alpha: 1).solidSquare()
        case .rollupDoor: return UIColor(red: 0.42, green: 0.47, blue: 0.52, alpha: 1).solidSquare()
        case .concreteFloor: return UIColor(red: 0.46, green: 0.47, blue: 0.48, alpha: 1).solidSquare()
        case .bunkerWall: return UIColor(red: 0.36, green: 0.38, blue: 0.35, alpha: 1).solidSquare()
        case .metalGrate: return UIColor(red: 0.32, green: 0.35, blue: 0.38, alpha: 1).solidSquare()
        case .iceFloor: return UIColor(red: 0.76, green: 0.90, blue: 0.98, alpha: 1).solidSquare()
        case .iceBlock: return UIColor(red: 0.58, green: 0.81, blue: 0.95, alpha: 1).solidSquare()
        case .snowWall: return UIColor(red: 0.90, green: 0.95, blue: 0.99, alpha: 1).solidSquare()
        case .rescuePad: return UIColor(red: 0.18, green: 0.62, blue: 0.34, alpha: 1).solidSquare()
        case .awningGreen: return UIColor(red: 0.20, green: 0.52, blue: 0.28, alpha: 1).solidSquare()
        case .hazardStripe:
            let renderer = UIGraphicsImageRenderer(size: CGSize(width: 128, height: 128))
            return renderer.image { ctx in
                UIColor(red: 0.88, green: 0.68, blue: 0.12, alpha: 1).setFill()
                ctx.fill(CGRect(x: 0, y: 0, width: 128, height: 128))
                UIColor(red: 0.14, green: 0.14, blue: 0.14, alpha: 1).setFill()
                for x in stride(from: 0, to: 128, by: 32) {
                    ctx.fill(CGRect(x: x, y: 0, width: 16, height: 128))
                }
            }
        }
    }
}

private extension UIColor {
    func solidSquare() -> UIImage {
        UIGraphicsImageRenderer(size: CGSize(width: 64, height: 64)).image { ctx in
            self.setFill()
            ctx.fill(CGRect(x: 0, y: 0, width: 64, height: 64))
        }
    }
}
