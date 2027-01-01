import SwiftUI

enum AppVersionInfo {
    static var shortVersion: String {
        (Bundle.main.object(forInfoDictionaryKey: "CFBundleShortVersionString") as? String) ?? "1.1.0"
    }

    static var buildNumber: String {
        (Bundle.main.object(forInfoDictionaryKey: "CFBundleVersion") as? String) ?? "1"
    }

    static var bundleId: String {
        Bundle.main.bundleIdentifier ?? "com.aistudio.strikeclassic.ios"
    }
}

enum ClassicMenuPalette {
    static let panelBg = Color(red: 0.114, green: 0.133, blue: 0.110).opacity(0.92)       // VGUI2 olive charcoal
    static let panelHeader = Color(red: 0.165, green: 0.192, blue: 0.153).opacity(0.96)
    static let fieldBg = Color(red: 0.067, green: 0.078, blue: 0.067).opacity(0.90)
    static let rowSelected = Color(red: 0.569, green: 0.431, blue: 0.094).opacity(0.45)
    static let borderLight = Color(red: 0.349, green: 0.396, blue: 0.329).opacity(0.75)
    static let borderDark = Color(red: 0.031, green: 0.039, blue: 0.031).opacity(0.92)
    static let accentAmber = Color(red: 1.0, green: 0.690, blue: 0.0)
    static let accentAmberSoft = Color(red: 0.961, green: 0.780, blue: 0.349)
    static let hudGreen = Color(red: 0.471, green: 0.839, blue: 0.294)
}

struct MenuMapPreviewView: View {
    let map: GameMap

    var body: some View {
        ZStack {
            switch map {
            case .csItaly:
                Image("map_italy")
                    .resizable()
                    .scaledToFill()
            case .deDust2:
                Canvas { ctx, size in
                    let w = size.width
                    let h = size.height
                    ctx.fill(
                        Path(CGRect(origin: .zero, size: size)),
                        with: .linearGradient(
                            Gradient(colors: [
                                Color(red: 0.302, green: 0.475, blue: 0.659),
                                Color(red: 0.839, green: 0.706, blue: 0.482),
                                Color(red: 0.710, green: 0.549, blue: 0.322)
                            ]),
                            startPoint: .zero,
                            endPoint: CGPoint(x: 0, y: h)
                        )
                    )
                    ctx.fill(Path(CGRect(x: 0, y: h * 0.36, width: w * 0.34, height: h * 0.64)), with: .color(Color(red: 0.761, green: 0.604, blue: 0.380)))
                    ctx.fill(Path(CGRect(x: w * 0.64, y: h * 0.28, width: w * 0.36, height: h * 0.72)), with: .color(Color(red: 0.706, green: 0.529, blue: 0.298)))
                    ctx.fill(Path(CGRect(x: w * 0.38, y: h * 0.44, width: w * 0.11, height: h * 0.42)), with: .color(Color(red: 0.365, green: 0.259, blue: 0.165)))
                    ctx.fill(Path(CGRect(x: w * 0.51, y: h * 0.44, width: w * 0.11, height: h * 0.42)), with: .color(Color(red: 0.365, green: 0.259, blue: 0.165)))
                    ctx.fill(Path(CGRect(x: w * 0.70, y: h * 0.58, width: w * 0.18, height: h * 0.32)), with: .color(Color(red: 0.545, green: 0.380, blue: 0.208)))
                }
            case .csAssault:
                Canvas { ctx, size in
                    let w = size.width
                    let h = size.height
                    ctx.fill(
                        Path(CGRect(origin: .zero, size: size)),
                        with: .linearGradient(
                            Gradient(colors: [
                                Color(red: 0.102, green: 0.133, blue: 0.176),
                                Color(red: 0.157, green: 0.188, blue: 0.227),
                                Color(red: 0.090, green: 0.102, blue: 0.125)
                            ]),
                            startPoint: .zero,
                            endPoint: CGPoint(x: 0, y: h)
                        )
                    )
                    ctx.fill(Path(CGRect(x: w * 0.12, y: h * 0.18, width: w * 0.76, height: h * 0.72)), with: .color(Color(red: 0.420, green: 0.196, blue: 0.157)))
                    ctx.fill(Path(CGRect(x: w * 0.34, y: h * 0.36, width: w * 0.32, height: h * 0.54)), with: .color(Color(red: 0.243, green: 0.290, blue: 0.337)))
                    for i in 1...4 {
                        let ly = h * (0.36 + CGFloat(i) * 0.10)
                        ctx.fill(Path(CGRect(x: w * 0.34, y: ly, width: w * 0.32, height: 2)), with: .color(Color(red: 0.137, green: 0.169, blue: 0.204)))
                    }
                    ctx.fill(Path(CGRect(x: 0, y: h * 0.28, width: w, height: h * 0.06)), with: .color(Color(red: 0.620, green: 0.667, blue: 0.722)))
                }
            case .fyIceworld:
                Canvas { ctx, size in
                    let w = size.width
                    let h = size.height
                    ctx.fill(
                        Path(CGRect(origin: .zero, size: size)),
                        with: .linearGradient(
                            Gradient(colors: [
                                Color(red: 0.102, green: 0.235, blue: 0.369),
                                Color(red: 0.349, green: 0.714, blue: 0.878),
                                Color(red: 0.620, green: 0.894, blue: 0.980)
                            ]),
                            startPoint: .zero,
                            endPoint: CGPoint(x: 0, y: h)
                        )
                    )
                    ctx.fill(Path(CGRect(x: w * 0.14, y: h * 0.24, width: w * 0.18, height: h * 0.56)), with: .color(Color(red: 0.357, green: 0.769, blue: 0.925).opacity(0.80)))
                    ctx.fill(Path(CGRect(x: w * 0.41, y: h * 0.32, width: w * 0.18, height: h * 0.48)), with: .color(Color(red: 0.490, green: 0.851, blue: 0.973).opacity(0.80)))
                    ctx.fill(Path(CGRect(x: w * 0.68, y: h * 0.24, width: w * 0.18, height: h * 0.56)), with: .color(Color(red: 0.357, green: 0.769, blue: 0.925).opacity(0.80)))
                }
            case .dmCrossfire:
                ZStack {
                    LinearGradient(
                        colors: [
                            Color(red: 0.122, green: 0.149, blue: 0.188),
                            Color(red: 0.227, green: 0.176, blue: 0.133),
                            Color(red: 0.086, green: 0.106, blue: 0.133)
                        ],
                        startPoint: .topLeading,
                        endPoint: .bottomTrailing
                    )
                    VStack(spacing: 4) {
                        Image(systemName: "shield.lefthalf.filled")
                            .font(.system(size: 24, weight: .bold))
                            .foregroundStyle(ClassicMenuPalette.accentAmber)
                        Text("BUNKER ARENA")
                            .font(.system(size: 11, weight: .heavy, design: .monospaced))
                            .foregroundStyle(ClassicMenuPalette.accentAmberSoft)
                    }
                }
            case .csMansion:
                Canvas { ctx, size in
                    let w = size.width
                    let h = size.height
                    ctx.fill(
                        Path(CGRect(origin: .zero, size: size)),
                        with: .linearGradient(
                            Gradient(colors: [
                                Color(red: 0.090, green: 0.153, blue: 0.259),
                                Color(red: 0.231, green: 0.310, blue: 0.420),
                                Color(red: 0.157, green: 0.180, blue: 0.220)
                            ]),
                            startPoint: .zero,
                            endPoint: CGPoint(x: 0, y: h)
                        )
                    )
                    ctx.fill(Path(CGRect(x: w * 0.14, y: h * 0.22, width: w * 0.72, height: h * 0.10)), with: .color(Color(red: 0.549, green: 0.243, blue: 0.169)))
                    ctx.fill(Path(CGRect(x: w * 0.18, y: h * 0.32, width: w * 0.64, height: h * 0.56)), with: .color(Color(red: 0.835, green: 0.769, blue: 0.631)))
                    ctx.fill(Path(CGRect(x: w * 0.43, y: h * 0.54, width: w * 0.14, height: h * 0.34)), with: .color(Color(red: 0.227, green: 0.169, blue: 0.133)))
                    ctx.fill(Path(CGRect(x: w * 0.26, y: h * 0.40, width: w * 0.08, height: h * 0.14)), with: .color(Color(red: 1.0, green: 0.757, blue: 0.369)))
                    ctx.fill(Path(CGRect(x: w * 0.46, y: h * 0.37, width: w * 0.08, height: h * 0.12)), with: .color(Color(red: 1.0, green: 0.757, blue: 0.369)))
                    ctx.fill(Path(CGRect(x: w * 0.66, y: h * 0.40, width: w * 0.08, height: h * 0.14)), with: .color(Color(red: 1.0, green: 0.757, blue: 0.369)))
                    ctx.fill(Path(CGRect(x: 0, y: h * 0.84, width: w, height: h * 0.16)), with: .color(Color(red: 0.078, green: 0.094, blue: 0.122)))
                    ctx.fill(Path(CGRect(x: w * 0.20, y: h * 0.89, width: w * 0.60, height: h * 0.05)), with: .color(Color(red: 0.247, green: 0.663, blue: 0.961)))
                }
            }
        }
        .clipped()
    }
}
