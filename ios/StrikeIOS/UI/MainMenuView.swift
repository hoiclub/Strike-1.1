import SwiftUI

private enum MenuDialogTab: String, CaseIterable, Identifiable {
    case mapMode = "Bản Đồ"
    case teamBots = "Phe & Bot"
    case options = "Tùy Chọn"

    var id: String { rawValue }
    var icon: String {
        switch self {
        case .mapMode: return "map.fill"
        case .teamBots: return "person.2.fill"
        case .options: return "gearshape.fill"
        }
    }
}

struct MainMenuView: View {
    @ObservedObject var coordinator: StrikeCoordinator
    @State private var activeTab: MenuDialogTab = .mapMode

    var body: some View {
        ZStack {
            // Full-bleed PC-style hero backdrop with dark vignette & subtle CRT scanlines
            backgroundLayer

            HStack(spacing: 14) {
                leftCommandRail
                classicDialogWindow
            }
            .padding(.horizontal, 14)
            .padding(.vertical, 10)
        }
        .foregroundStyle(TacticalPalette.textPrimary)
    }

    // MARK: - Backdrop

    private var backgroundLayer: some View {
        ZStack {
            Image("menu_hero")
                .resizable()
                .scaledToFill()
                .ignoresSafeArea()
                .opacity(0.68)

            LinearGradient(
                colors: [
                    Color.black.opacity(0.90),
                    Color.black.opacity(0.62),
                    Color(red: 0.05, green: 0.06, blue: 0.05).opacity(0.82)
                ],
                startPoint: .leading,
                endPoint: .trailing
            )
            .ignoresSafeArea()

            // Subtle classic GoldSrc CRT scanlines
            Canvas { ctx, size in
                var y: CGFloat = 0
                while y < size.height {
                    ctx.fill(
                        Path(CGRect(x: 0, y: y, width: size.width, height: 1)),
                        with: .color(Color.black.opacity(0.18))
                    )
                    y += 3
                }
            }
            .ignoresSafeArea()
            .allowsHitTesting(false)
        }
    }

    // MARK: - Left Command Rail (Classic CS 1.6 Menu Style)

    private var leftCommandRail: some View {
        VStack(alignment: .leading, spacing: 6) {
            // Emblem & Title
            HStack(spacing: 9) {
                ZStack {
                    RoundedRectangle(cornerRadius: 4)
                        .fill(Color.black.opacity(0.85))
                        .frame(width: 40, height: 40)
                        .overlay(
                            RoundedRectangle(cornerRadius: 4)
                                .stroke(ClassicMenuPalette.accentAmber.opacity(0.85), lineWidth: 1.5)
                        )
                    Text("λ")
                        .font(.system(size: 24, weight: .black, design: .rounded))
                        .foregroundStyle(ClassicMenuPalette.accentAmber)
                }
                VStack(alignment: .leading, spacing: 1) {
                    Text("STRIKE 1.1")
                        .font(.system(size: 21, weight: .black, design: .default))
                        .tracking(1.2)
                        .foregroundStyle(ClassicMenuPalette.accentAmber)
                    Text("CLASSIC PC EDITION")
                        .font(.system(size: 9, weight: .bold, design: .monospaced))
                        .foregroundStyle(TacticalPalette.textSecondary)
                }
            }
            .padding(.bottom, 8)

            Rectangle()
                .fill(ClassicMenuPalette.borderLight)
                .frame(height: 1)
                .padding(.bottom, 6)

            // Primary Classic Menu Items
            classicRailButton(
                title: "VÀO TRẬN MỚI",
                subtitle: "Create Server / Bot",
                icon: "play.fill",
                isActive: activeTab == .mapMode || activeTab == .teamBots,
                accent: ClassicMenuPalette.accentAmber
            ) {
                if activeTab == .options {
                    activeTab = .mapMode
                } else {
                    coordinator.startSinglePlayerMatch()
                }
            }

            classicRailButton(
                title: "TÌM PHÒNG LAN",
                subtitle: "Find Servers (iOS ↔ Android)",
                icon: "wifi",
                isActive: false,
                accent: ClassicMenuPalette.hudGreen
            ) {
                coordinator.lanManager.startDiscovery()
                coordinator.currentScreen = .wifiLobby
            }

            classicRailButton(
                title: "TÙY CHỈNH PHÍM",
                subtitle: "Touch HUD Layout",
                icon: "slider.horizontal.3",
                isActive: false,
                accent: TacticalPalette.ctPoliceBlue
            ) {
                coordinator.currentScreen = .touchCustomizer
            }

            classicRailButton(
                title: "CÀI ĐẶT GAME",
                subtitle: "Options & Update Info",
                icon: "gearshape.fill",
                isActive: activeTab == .options,
                accent: ClassicMenuPalette.accentAmberSoft
            ) {
                activeTab = .options
            }

            Spacer()

            Rectangle()
                .fill(ClassicMenuPalette.borderLight.opacity(0.6))
                .frame(height: 1)

            // Live Version / Update Status Footer
            VStack(alignment: .leading, spacing: 3) {
                HStack(spacing: 5) {
                    Circle()
                        .fill(ClassicMenuPalette.hudGreen)
                        .frame(width: 6, height: 6)
                    Text("v\(AppVersionInfo.shortVersion) • Build \(AppVersionInfo.buildNumber)")
                        .font(.system(size: 10, weight: .bold, design: .monospaced))
                        .foregroundStyle(TacticalPalette.textPrimary)
                }
                Text("Hỗ trợ cài đè giữ dữ liệu")
                    .font(.system(size: 9))
                    .foregroundStyle(TacticalPalette.textSecondary)
            }
            .padding(.top, 2)
        }
        .padding(12)
        .frame(width: 218)
        .background(Color.black.opacity(0.42), in: RoundedRectangle(cornerRadius: 6))
        .overlay(
            RoundedRectangle(cornerRadius: 6)
                .stroke(ClassicMenuPalette.borderLight.opacity(0.55), lineWidth: 1)
        )
    }

    private func classicRailButton(
        title: String,
        subtitle: String,
        icon: String,
        isActive: Bool,
        accent: Color,
        action: @escaping () -> Void
    ) -> some View {
        Button(action: action) {
            HStack(spacing: 8) {
                Rectangle()
                    .fill(isActive ? accent : Color.clear)
                    .frame(width: 3, height: 28)

                Image(systemName: icon)
                    .font(.system(size: 13, weight: .bold))
                    .foregroundStyle(isActive ? accent : TacticalPalette.textSecondary)
                    .frame(width: 18)

                VStack(alignment: .leading, spacing: 1) {
                    Text(title)
                        .font(.system(size: 12, weight: .heavy))
                        .tracking(0.4)
                        .foregroundStyle(isActive ? accent : TacticalPalette.textPrimary)
                    Text(subtitle)
                        .font(.system(size: 9, design: .monospaced))
                        .foregroundStyle(TacticalPalette.textSecondary)
                }
                Spacer(minLength: 0)
            }
            .padding(.vertical, 6)
            .padding(.horizontal, 6)
            .background(
                isActive ? accent.opacity(0.14) : Color.white.opacity(0.03),
                in: RoundedRectangle(cornerRadius: 3)
            )
            .overlay(
                RoundedRectangle(cornerRadius: 3)
                    .stroke(isActive ? accent.opacity(0.55) : Color.clear, lineWidth: 1)
            )
        }
        .buttonStyle(.plain)
    }

    // MARK: - Classic PC VGUI2 Framed Dialog Window

    private var classicDialogWindow: some View {
        VStack(spacing: 0) {
            // Window Title Bar
            HStack(spacing: 8) {
                Image(systemName: "scope")
                    .font(.system(size: 11, weight: .bold))
                    .foregroundStyle(ClassicMenuPalette.accentAmber)
                Text(activeTab == .options ? "OPTIONS — CÀI ĐẶT" : "CREATE SERVER — THIẾT LẬP TRẬN ĐẤU")
                    .font(.system(size: 11, weight: .bold, design: .monospaced))
                    .foregroundStyle(TacticalPalette.textPrimary)
                Spacer()
                HStack(spacing: 4) {
                    ForEach(MenuDialogTab.allCases) { tab in
                        Button {
                            activeTab = tab
                        } label: {
                            HStack(spacing: 4) {
                                Image(systemName: tab.icon)
                                    .font(.system(size: 10))
                                Text(tab.rawValue)
                                    .font(.system(size: 11, weight: activeTab == tab ? .bold : .medium))
                            }
                            .padding(.horizontal, 10)
                            .padding(.vertical, 5)
                            .background(
                                activeTab == tab ? ClassicMenuPalette.panelBg : Color.black.opacity(0.32),
                                in: RoundedRectangle(cornerRadius: 3)
                            )
                            .overlay(
                                RoundedRectangle(cornerRadius: 3)
                                    .stroke(
                                        activeTab == tab ? ClassicMenuPalette.accentAmber.opacity(0.85) : ClassicMenuPalette.borderLight.opacity(0.4),
                                        lineWidth: 1
                                    )
                            )
                            .foregroundStyle(activeTab == tab ? ClassicMenuPalette.accentAmber : TacticalPalette.textSecondary)
                        }
                        .buttonStyle(.plain)
                    }
                }
            }
            .padding(.horizontal, 10)
            .padding(.vertical, 7)
            .background(ClassicMenuPalette.panelHeader)

            Rectangle()
                .fill(ClassicMenuPalette.borderLight)
                .frame(height: 1)

            // Tab Content Area
            Group {
                switch activeTab {
                case .mapMode:
                    mapAndModeTab
                case .teamBots:
                    teamAndBotsTab
                case .options:
                    optionsTab
                }
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .padding(10)

            Rectangle()
                .fill(ClassicMenuPalette.borderLight.opacity(0.7))
                .frame(height: 1)

            // Footer Bar with Live Briefing & Start CTA
            HStack(spacing: 10) {
                HStack(spacing: 6) {
                    Circle()
                        .fill(coordinator.setup.playerTeam == .counterTerrorist ? TacticalPalette.ctPoliceBlue : TacticalPalette.terroristCrimson)
                        .frame(width: 7, height: 7)
                    Text(matchSummaryLine)
                        .font(.system(size: 11, weight: .semibold, design: .monospaced))
                        .foregroundStyle(TacticalPalette.textPrimary)
                        .lineLimit(1)
                }
                Spacer()
                Button {
                    coordinator.startSinglePlayerMatch()
                } label: {
                    HStack(spacing: 6) {
                        Image(systemName: "play.fill")
                            .font(.system(size: 12, weight: .bold))
                        Text("BẮT ĐẦU (START)")
                            .font(.system(size: 13, weight: .black))
                            .tracking(0.6)
                    }
                    .foregroundStyle(Color.black)
                    .padding(.horizontal, 20)
                    .padding(.vertical, 9)
                    .background(
                        LinearGradient(
                            colors: [ClassicMenuPalette.accentAmberSoft, ClassicMenuPalette.accentAmber],
                            startPoint: .top,
                            endPoint: .bottom
                        ),
                        in: RoundedRectangle(cornerRadius: 3)
                    )
                    .overlay(
                        RoundedRectangle(cornerRadius: 3)
                            .stroke(Color.white.opacity(0.35), lineWidth: 1)
                    )
                }
                .buttonStyle(.plain)
            }
            .padding(.horizontal, 12)
            .padding(.vertical, 8)
            .background(ClassicMenuPalette.panelHeader)
        }
        .background(ClassicMenuPalette.panelBg)
        .clipShape(RoundedRectangle(cornerRadius: 5))
        .overlay(
            RoundedRectangle(cornerRadius: 5)
                .stroke(ClassicMenuPalette.borderLight, lineWidth: 1.2)
        )
    }

    private var matchSummaryLine: String {
        let s = coordinator.setup
        let modeShort = s.mode == .classicRescue ? "Classic" : "DM"
        return "\(s.map.title)  •  \(modeShort)  •  \(s.playerTeam.shortCode)  •  CT:\(s.ctBots) / T:\(s.terroristBots)  •  $\(s.startingMoney)"
    }

    // MARK: - Tab 1: Map & Mode (Classic PC Server List + Preview)

    private var mapAndModeTab: some View {
        HStack(spacing: 12) {
            // Left: Map List Table
            VStack(alignment: .leading, spacing: 6) {
                Text("DANH SÁCH BẢN ĐỒ (\(GameMap.allCases.count))")
                    .font(.system(size: 10, weight: .bold, design: .monospaced))
                    .foregroundStyle(ClassicMenuPalette.accentAmberSoft)

                ScrollView {
                    VStack(spacing: 3) {
                        ForEach(GameMap.allCases) { map in
                            let selected = coordinator.setup.map == map
                            Button {
                                coordinator.setup.map = map
                                coordinator.setup.mode = map.defaultMode
                            } label: {
                                HStack(spacing: 8) {
                                    Text(map.title)
                                        .font(.system(size: 12, weight: selected ? .heavy : .semibold, design: .monospaced))
                                        .foregroundStyle(selected ? ClassicMenuPalette.accentAmber : TacticalPalette.textPrimary)
                                    Spacer()
                                    Text(map.defaultMode == .deathmatch ? "DM" : "CS")
                                        .font(.system(size: 9, weight: .bold, design: .monospaced))
                                        .padding(.horizontal, 5)
                                        .padding(.vertical, 2)
                                        .background(
                                            (map.defaultMode == .deathmatch ? ClassicMenuPalette.hudGreen : ClassicMenuPalette.accentAmber).opacity(0.20),
                                            in: RoundedRectangle(cornerRadius: 2)
                                        )
                                        .foregroundStyle(map.defaultMode == .deathmatch ? ClassicMenuPalette.hudGreen : ClassicMenuPalette.accentAmber)
                                }
                                .padding(.horizontal, 9)
                                .padding(.vertical, 7)
                                .background(selected ? ClassicMenuPalette.rowSelected : Color.white.opacity(0.02), in: RoundedRectangle(cornerRadius: 2))
                                .overlay(
                                    RoundedRectangle(cornerRadius: 2)
                                        .stroke(selected ? ClassicMenuPalette.accentAmber.opacity(0.8) : Color.clear, lineWidth: 1)
                                )
                            }
                            .buttonStyle(.plain)
                        }
                    }
                    .padding(4)
                }
                .background(ClassicMenuPalette.fieldBg, in: RoundedRectangle(cornerRadius: 3))
                .overlay(RoundedRectangle(cornerRadius: 3).stroke(ClassicMenuPalette.borderDark, lineWidth: 1))
            }
            .frame(maxWidth: 215)

            // Right: Selected Map Preview + Mode Selector
            VStack(alignment: .leading, spacing: 8) {
                MenuMapPreviewView(map: coordinator.setup.map)
                    .frame(maxWidth: .infinity)
                    .frame(height: 138)
                    .clipShape(RoundedRectangle(cornerRadius: 3))
                    .overlay(
                        RoundedRectangle(cornerRadius: 3)
                            .stroke(ClassicMenuPalette.borderLight, lineWidth: 1)
                    )
                    .overlay(alignment: .bottomLeading) {
                        HStack {
                            Text(coordinator.setup.map.title.uppercased())
                                .font(.system(size: 13, weight: .black, design: .monospaced))
                                .foregroundStyle(ClassicMenuPalette.accentAmber)
                            Spacer()
                            Text(coordinator.setup.map.defaultMode == .deathmatch ? "GỢI Ý: DEATHMATCH" : "GỢI Ý: CLASSIC 1.0")
                                .font(.system(size: 9, weight: .bold, design: .monospaced))
                                .foregroundStyle(TacticalPalette.textPrimary)
                        }
                        .padding(.horizontal, 8)
                        .padding(.vertical, 5)
                        .background(Color.black.opacity(0.72))
                    }

                Text(coordinator.setup.map.subtitleVi)
                    .font(.system(size: 11))
                    .foregroundStyle(TacticalPalette.textSecondary)
                    .lineLimit(2)

                Spacer(minLength: 0)

                Text("CHẾ ĐỘ CHƠI")
                    .font(.system(size: 10, weight: .bold, design: .monospaced))
                    .foregroundStyle(ClassicMenuPalette.accentAmberSoft)

                HStack(spacing: 8) {
                    ForEach(GameMode.allCases) { mode in
                        let selected = coordinator.setup.mode == mode
                        Button {
                            coordinator.setup.mode = mode
                        } label: {
                            VStack(alignment: .leading, spacing: 2) {
                                Text(mode == .classicRescue ? "CỔ ĐIỂN 1.0" : "DEATHMATCH")
                                    .font(.system(size: 11, weight: .heavy))
                                    .foregroundStyle(selected ? ClassicMenuPalette.accentAmber : TacticalPalette.textPrimary)
                                Text(mode == .classicRescue ? "Round & Mua súng" : "Hồi sinh liên tục")
                                    .font(.system(size: 9))
                                    .foregroundStyle(TacticalPalette.textSecondary)
                            }
                            .frame(maxWidth: .infinity, alignment: .leading)
                            .padding(.horizontal, 9)
                            .padding(.vertical, 7)
                            .background(selected ? ClassicMenuPalette.rowSelected : ClassicMenuPalette.fieldBg, in: RoundedRectangle(cornerRadius: 3))
                            .overlay(
                                RoundedRectangle(cornerRadius: 3)
                                    .stroke(selected ? ClassicMenuPalette.accentAmber : ClassicMenuPalette.borderLight.opacity(0.5), lineWidth: 1)
                            )
                        }
                        .buttonStyle(.plain)
                    }
                }
            }
            .frame(maxWidth: .infinity)
        }
    }

    // MARK: - Tab 2: Team Portraits & Bot Setup

    private var teamAndBotsTab: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 10) {
                HStack(spacing: 10) {
                    teamPortraitCard(
                        team: .counterTerrorist,
                        imageName: "faction_ct",
                        accent: TacticalPalette.ctPoliceBlue,
                        weaponLine: "M4A1 • USP .45"
                    )
                    teamPortraitCard(
                        team: .terrorist,
                        imageName: "faction_t",
                        accent: TacticalPalette.terroristCrimson,
                        weaponLine: "AK-47 • Glock-18"
                    )
                }

                HStack(spacing: 10) {
                    compactStepperBox(label: "BOT CT", value: coordinator.setup.ctBots, accent: TacticalPalette.ctPoliceBlue) { delta in
                        coordinator.setup.ctBots = min(8, max(0, coordinator.setup.ctBots + delta))
                    }
                    compactStepperBox(label: "BOT T", value: coordinator.setup.terroristBots, accent: TacticalPalette.terroristCrimson) { delta in
                        coordinator.setup.terroristBots = min(8, max(0, coordinator.setup.terroristBots + delta))
                    }
                }

                VStack(alignment: .leading, spacing: 4) {
                    Text("ĐỘ KHÓ BOT")
                        .font(.system(size: 10, weight: .bold, design: .monospaced))
                        .foregroundStyle(ClassicMenuPalette.accentAmberSoft)
                    HStack(spacing: 6) {
                        ForEach(BotDifficulty.allCases) { diff in
                            let active = coordinator.setup.difficulty == diff
                            Button {
                                coordinator.setup.difficulty = diff
                            } label: {
                                Text(diff.labelVi)
                                    .font(.system(size: 10, weight: active ? .bold : .medium))
                                    .frame(maxWidth: .infinity)
                                    .padding(.vertical, 6)
                                    .background(active ? ClassicMenuPalette.rowSelected : ClassicMenuPalette.fieldBg, in: RoundedRectangle(cornerRadius: 3))
                                    .overlay(
                                        RoundedRectangle(cornerRadius: 3)
                                            .stroke(active ? ClassicMenuPalette.accentAmber : ClassicMenuPalette.borderLight.opacity(0.4), lineWidth: 1)
                                    )
                                    .foregroundStyle(active ? ClassicMenuPalette.accentAmber : TacticalPalette.textPrimary)
                            }
                            .buttonStyle(.plain)
                        }
                    }
                }

                HStack(spacing: 12) {
                    VStack(alignment: .leading, spacing: 4) {
                        Text("TIỀN KHỞI ĐẦU")
                            .font(.system(size: 10, weight: .bold, design: .monospaced))
                            .foregroundStyle(ClassicMenuPalette.accentAmberSoft)
                        HStack(spacing: 5) {
                            ForEach([800, 1600, 16000], id: \.self) { cash in
                                let active = coordinator.setup.startingMoney == cash
                                Button {
                                    coordinator.setup.startingMoney = cash
                                } label: {
                                    Text("$\(cash)")
                                        .font(.system(size: 10, weight: .bold, design: .monospaced))
                                        .frame(maxWidth: .infinity)
                                        .padding(.vertical, 6)
                                        .background(active ? ClassicMenuPalette.hudGreen.opacity(0.24) : ClassicMenuPalette.fieldBg, in: RoundedRectangle(cornerRadius: 3))
                                        .overlay(
                                            RoundedRectangle(cornerRadius: 3)
                                                .stroke(active ? ClassicMenuPalette.hudGreen : ClassicMenuPalette.borderLight.opacity(0.4), lineWidth: 1)
                                        )
                                        .foregroundStyle(active ? ClassicMenuPalette.hudGreen : TacticalPalette.textPrimary)
                                }
                                .buttonStyle(.plain)
                            }
                        }
                    }

                    VStack(alignment: .leading, spacing: 4) {
                        Text(coordinator.setup.mode == .classicRescue ? "SỐ VÒNG ĐẤU" : "GIỚI HẠN FRAG")
                            .font(.system(size: 10, weight: .bold, design: .monospaced))
                            .foregroundStyle(ClassicMenuPalette.accentAmberSoft)
                        if coordinator.setup.mode == .classicRescue {
                            HStack(spacing: 5) {
                                ForEach([7, 15, 25], id: \.self) { r in
                                    let active = coordinator.setup.maxRounds == r
                                    Button {
                                        coordinator.setup.maxRounds = r
                                    } label: {
                                        Text("\(r)")
                                            .font(.system(size: 10, weight: .bold, design: .monospaced))
                                            .frame(maxWidth: .infinity)
                                            .padding(.vertical, 6)
                                            .background(active ? ClassicMenuPalette.rowSelected : ClassicMenuPalette.fieldBg, in: RoundedRectangle(cornerRadius: 3))
                                            .overlay(
                                                RoundedRectangle(cornerRadius: 3)
                                                    .stroke(active ? ClassicMenuPalette.accentAmber : ClassicMenuPalette.borderLight.opacity(0.4), lineWidth: 1)
                                            )
                                            .foregroundStyle(active ? ClassicMenuPalette.accentAmber : TacticalPalette.textPrimary)
                                    }
                                    .buttonStyle(.plain)
                                }
                            }
                        } else {
                            HStack(spacing: 5) {
                                ForEach([20, 30, 50], id: \.self) { f in
                                    let active = coordinator.setup.fragLimit == f
                                    Button {
                                        coordinator.setup.fragLimit = f
                                    } label: {
                                        Text("\(f)")
                                            .font(.system(size: 10, weight: .bold, design: .monospaced))
                                            .frame(maxWidth: .infinity)
                                            .padding(.vertical, 6)
                                            .background(active ? ClassicMenuPalette.rowSelected : ClassicMenuPalette.fieldBg, in: RoundedRectangle(cornerRadius: 3))
                                            .overlay(
                                                RoundedRectangle(cornerRadius: 3)
                                                    .stroke(active ? ClassicMenuPalette.accentAmber : ClassicMenuPalette.borderLight.opacity(0.4), lineWidth: 1)
                                            )
                                            .foregroundStyle(active ? ClassicMenuPalette.accentAmber : TacticalPalette.textPrimary)
                                    }
                                    .buttonStyle(.plain)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private func teamPortraitCard(team: Team, imageName: String, accent: Color, weaponLine: String) -> some View {
        let selected = coordinator.setup.playerTeam == team
        return Button {
            coordinator.setup.playerTeam = team
        } label: {
            HStack(spacing: 10) {
                Image(imageName)
                    .resizable()
                    .scaledToFill()
                    .frame(width: 58, height: 74)
                    .clipShape(RoundedRectangle(cornerRadius: 3))
                    .overlay(RoundedRectangle(cornerRadius: 3).stroke(accent.opacity(0.8), lineWidth: 1))

                VStack(alignment: .leading, spacing: 3) {
                    Text(team == .counterTerrorist ? "ĐẶC NHIỆM (CT)" : "KHỦNG BỐ (T)")
                        .font(.system(size: 12, weight: .black))
                        .foregroundStyle(selected ? accent : TacticalPalette.textPrimary)
                    Text(team.squadSubtitleVi)
                        .font(.system(size: 9))
                        .foregroundStyle(TacticalPalette.textSecondary)
                        .lineLimit(2)
                    Text(weaponLine)
                        .font(.system(size: 9, weight: .bold, design: .monospaced))
                        .foregroundStyle(accent)
                }
                Spacer(minLength: 0)
            }
            .padding(7)
            .background(selected ? accent.opacity(0.16) : ClassicMenuPalette.fieldBg, in: RoundedRectangle(cornerRadius: 3))
            .overlay(
                RoundedRectangle(cornerRadius: 3)
                    .stroke(selected ? accent : ClassicMenuPalette.borderLight.opacity(0.45), lineWidth: selected ? 1.5 : 1)
            )
        }
        .buttonStyle(.plain)
    }

    private func compactStepperBox(label: String, value: Int, accent: Color, onDelta: @escaping (Int) -> Void) -> some View {
        HStack {
            VStack(alignment: .leading, spacing: 1) {
                Text(label)
                    .font(.system(size: 9, weight: .bold, design: .monospaced))
                    .foregroundStyle(accent)
                Text("\(value) Bot")
                    .font(.system(size: 13, weight: .heavy))
                    .foregroundStyle(TacticalPalette.textPrimary)
            }
            Spacer()
            Button { onDelta(-1) } label: {
                Image(systemName: "minus")
                    .font(.system(size: 12, weight: .bold))
                    .frame(width: 34, height: 34)
                    .background(Color.white.opacity(0.08), in: RoundedRectangle(cornerRadius: 3))
            }
            .buttonStyle(.plain)
            Button { onDelta(1) } label: {
                Image(systemName: "plus")
                    .font(.system(size: 12, weight: .bold))
                    .foregroundStyle(accent)
                    .frame(width: 34, height: 34)
                    .background(accent.opacity(0.18), in: RoundedRectangle(cornerRadius: 3))
            }
            .buttonStyle(.plain)
        }
        .padding(.horizontal, 10)
        .padding(.vertical, 6)
        .background(ClassicMenuPalette.fieldBg, in: RoundedRectangle(cornerRadius: 3))
        .overlay(RoundedRectangle(cornerRadius: 3).stroke(accent.opacity(0.4), lineWidth: 1))
    }

    // MARK: - Tab 3: Options & Update Metadata

    private var optionsTab: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 10) {
                HStack(spacing: 12) {
                    Text("Độ nhạy xoay:")
                        .font(.system(size: 11, weight: .bold))
                    Text(String(format: "%.1fx", coordinator.touchHudConfig.lookSensitivity))
                        .font(.system(size: 11, weight: .heavy, design: .monospaced))
                        .foregroundStyle(ClassicMenuPalette.accentAmber)
                    Slider(
                        value: Binding(
                            get: { coordinator.touchHudConfig.lookSensitivity },
                            set: { v in
                                coordinator.touchHudConfig.lookSensitivity = v
                                coordinator.sensitivity = Float(v)
                                coordinator.saveTouchConfig(coordinator.touchHudConfig)
                            }
                        ),
                        in: 0.4...2.2,
                        step: 0.1
                    )
                    .tint(ClassicMenuPalette.accentAmber)
                }
                .padding(.horizontal, 10)
                .padding(.vertical, 6)
                .background(ClassicMenuPalette.fieldBg, in: RoundedRectangle(cornerRadius: 3))

                HStack(spacing: 12) {
                    Toggle("Hỗ trợ khóa mục tiêu", isOn: Binding(
                        get: { coordinator.autoAimEnabled },
                        set: { v in
                            coordinator.autoAimEnabled = v
                            coordinator.touchHudConfig.autoAimLock = v
                            coordinator.saveTouchConfig(coordinator.touchHudConfig)
                        }
                    ))
                    Toggle("Âm thanh hiệu ứng", isOn: Binding(
                        get: { coordinator.soundEnabled },
                        set: { v in
                            coordinator.soundEnabled = v
                            coordinator.soundEngine.enabled = v
                            coordinator.touchHudConfig.soundEnabled = v
                            coordinator.saveTouchConfig(coordinator.touchHudConfig)
                        }
                    ))
                }
                .font(.system(size: 11, weight: .medium))
                .tint(ClassicMenuPalette.hudGreen)
                .padding(.horizontal, 10)
                .padding(.vertical, 6)
                .background(ClassicMenuPalette.fieldBg, in: RoundedRectangle(cornerRadius: 3))

                HStack(spacing: 12) {
                    Toggle("Hiển thị FPS", isOn: Binding(
                        get: { coordinator.showFps },
                        set: { v in
                            coordinator.showFps = v
                            coordinator.touchHudConfig.showFps = v
                            coordinator.saveTouchConfig(coordinator.touchHudConfig)
                        }
                    ))
                    Toggle("Chế độ tay trái", isOn: Binding(
                        get: { coordinator.touchHudConfig.leftHandedMode },
                        set: { v in
                            coordinator.touchHudConfig.leftHandedMode = v
                            coordinator.saveTouchConfig(coordinator.touchHudConfig)
                        }
                    ))
                }
                .font(.system(size: 11, weight: .medium))
                .tint(ClassicMenuPalette.hudGreen)
                .padding(.horizontal, 10)
                .padding(.vertical, 6)
                .background(ClassicMenuPalette.fieldBg, in: RoundedRectangle(cornerRadius: 3))

                VStack(alignment: .leading, spacing: 3) {
                    Text("THÔNG TIN BẢN CẬP NHẬT (IN-PLACE UPDATE)")
                        .font(.system(size: 10, weight: .bold, design: .monospaced))
                        .foregroundStyle(ClassicMenuPalette.hudGreen)
                    Text("Phiên bản: \(AppVersionInfo.shortVersion) (Build \(AppVersionInfo.buildNumber))")
                        .font(.system(size: 11, design: .monospaced))
                    Text("Bundle ID cố định: \(AppVersionInfo.bundleId)")
                        .font(.system(size: 10, design: .monospaced))
                        .foregroundStyle(TacticalPalette.textSecondary)
                    Text("Cài bản IPA mới cùng Bundle ID và cùng chữ ký/Apple ID sẽ tự động ghi đè lên bản cũ và giữ nguyên nút bấm, cài đặt.")
                        .font(.system(size: 9))
                        .foregroundStyle(TacticalPalette.textSecondary)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                .padding(9)
                .background(ClassicMenuPalette.fieldBg, in: RoundedRectangle(cornerRadius: 3))
                .overlay(
                    RoundedRectangle(cornerRadius: 3)
                        .stroke(ClassicMenuPalette.hudGreen.opacity(0.4), lineWidth: 1)
                )
            }
        }
    }
}
