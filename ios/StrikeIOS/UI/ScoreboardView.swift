import SwiftUI

struct ScoreboardView: View {
    let hud: HudSnapshot
    let onClose: () -> Void

    private var ctRows: [ScoreboardRow] {
        hud.scoreboard.filter { $0.team == .counterTerrorist }
    }

    private var tRows: [ScoreboardRow] {
        hud.scoreboard.filter { $0.team == .terrorist }
    }

    var body: some View {
        ZStack {
            Color.black.opacity(0.72).ignoresSafeArea()
                .onTapGesture { onClose() }

            VStack(spacing: 10) {
                HStack {
                    VStack(alignment: .leading, spacing: 2) {
                        Text("\(hud.map.title.uppercased()) • \(hud.mode == .deathmatch ? "DEATHMATCH" : "VÒNG \(hud.roundNumber)/\(hud.maxRounds)")")
                            .font(.headline.bold())
                            .foregroundStyle(TacticalPalette.hlAmberGold)
                        Text(hud.isLanMultiplayer ? "LAN Wi-Fi: \(hud.lanRoleLabel)" : "Đấu Offline với Bot")
                            .font(.caption2)
                            .foregroundStyle(TacticalPalette.textSecondary)
                    }

                    Spacer()

                    HStack(spacing: 16) {
                        Label("CT: \(hud.ctScore)", systemImage: "shield.fill")
                            .font(.subheadline.bold())
                            .foregroundStyle(TacticalPalette.ctPoliceBlue)
                        Label("T: \(hud.tScore)", systemImage: "flame.fill")
                            .font(.subheadline.bold())
                            .foregroundStyle(TacticalPalette.terroristCrimson)
                    }

                    Button(action: onClose) {
                        Image(systemName: "xmark.circle.fill")
                            .font(.title3)
                            .foregroundStyle(.white.opacity(0.8))
                    }
                }

                Divider().background(Color.white.opacity(0.2))

                HStack(alignment: .top, spacing: 12) {
                    teamTable(title: "ĐẶC NHIỆM (CT)", accent: TacticalPalette.ctPoliceBlue, rows: ctRows)
                    teamTable(title: "KHỦNG BỐ (T)", accent: TacticalPalette.terroristCrimson, rows: tRows)
                }
            }
            .padding(16)
            .frame(maxWidth: 700, maxHeight: 390)
            .background(TacticalPalette.surface.opacity(0.96), in: RoundedRectangle(cornerRadius: 16))
            .overlay(RoundedRectangle(cornerRadius: 16).stroke(TacticalPalette.hlAmberGold.opacity(0.45), lineWidth: 1.2))
            .padding()
        }
    }

    private func teamTable(title: String, accent: Color, rows: [ScoreboardRow]) -> some View {
        VStack(alignment: .leading, spacing: 6) {
            HStack {
                Text(title)
                    .font(.caption.bold())
                    .foregroundStyle(accent)
                Spacer()
                Text("K / D / $")
                    .font(.caption2.bold())
                    .foregroundStyle(.white.opacity(0.6))
            }

            ScrollView {
                VStack(spacing: 4) {
                    ForEach(rows) { row in
                        HStack(spacing: 6) {
                            Circle()
                                .fill(row.alive ? Color.green : Color.red.opacity(0.7))
                                .frame(width: 7, height: 7)

                            Text(row.name)
                                .font(.caption.weight(row.isPlayer ? .bold : .regular))
                                .foregroundStyle(row.isPlayer ? .yellow : .white)
                                .lineLimit(1)

                            Spacer()

                            Text("\(row.kills)")
                                .font(.caption.monospacedDigit().bold())
                                .frame(width: 24, alignment: .trailing)
                            Text("\(row.deaths)")
                                .font(.caption.monospacedDigit())
                                .foregroundStyle(.white.opacity(0.75))
                                .frame(width: 24, alignment: .trailing)
                            Text("$\(row.money)")
                                .font(.caption2.monospacedDigit())
                                .foregroundStyle(.green)
                                .frame(width: 48, alignment: .trailing)
                        }
                        .padding(.horizontal, 8)
                        .padding(.vertical, 5)
                        .background(
                            row.isPlayer ? accent.opacity(0.22) : Color.white.opacity(0.06),
                            in: RoundedRectangle(cornerRadius: 6)
                        )
                    }
                }
            }
        }
        .frame(maxWidth: .infinity)
    }
}
