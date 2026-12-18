import SwiftUI

struct BuyMenuView: View {
    let hud: HudSnapshot
    let onBuyWeapon: (WeaponType) -> Void
    let onBuyKevlar: (Bool) -> Void
    let onBuyAmmo: (Bool) -> Void
    let onAutoBuy: () -> Void
    let onClose: () -> Void

    @State private var selectedCategory: WeaponCategory = .rifle

    private var canBuyNow: Bool {
        hud.mode == .deathmatch || (hud.inBuyZone && hud.buyTimeLeftSec > 0)
    }

    private var filteredWeapons: [WeaponType] {
        WeaponType.allCases.filter {
            $0.spec.category == selectedCategory &&
            $0.isAvailableFor(team: hud.playerTeam, isDeathmatch: hud.mode == .deathmatch)
        }
    }

    var body: some View {
        ZStack {
            Color.black.opacity(0.78).ignoresSafeArea()
                .onTapGesture { onClose() }

            VStack(spacing: 12) {
                // Header
                HStack {
                    VStack(alignment: .leading, spacing: 2) {
                        Text("CỬA HÀNG VŨ KHÍ (\(hud.playerTeam.shortCode))")
                            .font(.headline.bold())
                            .foregroundStyle(TacticalPalette.hlAmberGold)
                        Text(
                            canBuyNow
                            ? (hud.mode == .deathmatch ? "Deathmatch: Mua mọi lúc" : "Thời gian mua còn: \(hud.buyTimeLeftSec)s")
                            : "Chỉ được mua tại khu vực xuất phát (Buy Zone)"
                        )
                        .font(.caption)
                        .foregroundStyle(canBuyNow ? TacticalPalette.csHudGreen : TacticalPalette.dangerRed)
                    }

                    Spacer()

                    Text("$\(hud.money)")
                        .font(.title3.monospacedDigit().bold())
                        .foregroundStyle(TacticalPalette.csHudGreen)
                        .padding(.horizontal, 12)
                        .padding(.vertical, 6)
                        .background(TacticalPalette.csHudGreen.opacity(0.16), in: Capsule())

                    Button {
                        onAutoBuy()
                        onClose()
                    } label: {
                        Label("Mua nhanh", systemImage: "bolt.fill")
                            .font(.caption.bold())
                    }
                    .buttonStyle(.borderedProminent)
                    .tint(TacticalPalette.hlAmberGold)
                    .foregroundStyle(TacticalPalette.background)
                    .disabled(!canBuyNow)

                    Button(action: onClose) {
                        Image(systemName: "xmark.circle.fill")
                            .font(.title2)
                            .foregroundStyle(.white.opacity(0.8))
                    }
                }

                Divider().background(Color.white.opacity(0.2))

                HStack(spacing: 12) {
                    // Categories column
                    VStack(spacing: 6) {
                        ForEach(WeaponCategory.allCases) { cat in
                            Button {
                                selectedCategory = cat
                            } label: {
                                Text(cat.labelVi)
                                    .font(.caption.bold())
                                    .frame(maxWidth: .infinity, alignment: .leading)
                                    .padding(.horizontal, 10)
                                    .padding(.vertical, 9)
                                    .background(
                                        selectedCategory == cat ? TacticalPalette.hlAmberGold.opacity(0.28) : TacticalPalette.surfaceElevated.opacity(0.75),
                                        in: RoundedRectangle(cornerRadius: 8)
                                    )
                                    .overlay(
                                        RoundedRectangle(cornerRadius: 8)
                                            .stroke(selectedCategory == cat ? TacticalPalette.hlAmberGold : TacticalPalette.surfaceBorder, lineWidth: 1.2)
                                    )
                            }
                            .foregroundStyle(selectedCategory == cat ? TacticalPalette.hlAmberGold : TacticalPalette.textPrimary)
                        }

                        Spacer()

                        Button {
                            onBuyAmmo(true)
                        } label: {
                            Label("Đạn Súng Chính", systemImage: "plus.square.fill")
                                .font(.caption2.bold())
                                .frame(maxWidth: .infinity)
                        }
                        .buttonStyle(.bordered)
                        .tint(.cyan)
                        .disabled(!canBuyNow || !hud.hasPrimary)

                        Button {
                            onBuyAmmo(false)
                        } label: {
                            Label("Đạn Súng Lục", systemImage: "plus.square")
                                .font(.caption2.bold())
                                .frame(maxWidth: .infinity)
                        }
                        .buttonStyle(.bordered)
                        .tint(.cyan)
                        .disabled(!canBuyNow || !hud.hasSecondary)
                    }
                    .frame(width: 185)

                    // Weapons list
                    ScrollView {
                        LazyVGrid(columns: [GridItem(.adaptive(minimum: 220), spacing: 8)], spacing: 8) {
                            if selectedCategory == .equipment {
                                equipmentCard(
                                    title: "Áo Giáp (Kevlar Vest)",
                                    subtitle: "Giảm sát thương vào thân • Giáp hiện tại: \(hud.armor)",
                                    price: 650,
                                    affordable: hud.money >= 650 && canBuyNow
                                ) {
                                    onBuyKevlar(false)
                                }

                                equipmentCard(
                                    title: "Áo Giáp + Mũ Chống Đạn",
                                    subtitle: "Bảo vệ toàn thân & đầu (\(hud.hasHelmet ? "Đã có mũ" : "Chưa có mũ"))",
                                    price: 1000,
                                    affordable: hud.money >= 1000 && canBuyNow
                                ) {
                                    onBuyKevlar(true)
                                }
                            }

                            ForEach(filteredWeapons) { weapon in
                                let spec = weapon.spec
                                let owned = (hud.primaryType == weapon || hud.secondaryType == weapon)
                                let affordable = hud.money >= spec.price && canBuyNow

                                Button {
                                    onBuyWeapon(weapon)
                                    if weapon.spec.slot != .grenade {
                                        onClose()
                                    }
                                } label: {
                                    HStack {
                                        VStack(alignment: .leading, spacing: 3) {
                                            HStack(spacing: 6) {
                                                Text(spec.shortCode)
                                                    .font(.subheadline.bold())
                                                    .foregroundStyle(owned ? .green : .white)
                                                if owned {
                                                    Text("ĐANG CÓ")
                                                        .font(.system(size: 9, weight: .bold))
                                                        .padding(.horizontal, 5)
                                                        .padding(.vertical, 2)
                                                        .background(Color.green.opacity(0.25), in: Capsule())
                                                        .foregroundStyle(.green)
                                                }
                                            }
                                            Text(spec.displayName)
                                                .font(.caption2)
                                                .foregroundStyle(.white.opacity(0.75))
                                                .lineLimit(1)
                                            Text("DMG \(spec.damage) • Băng \(spec.clipSize)/\(spec.maxReserve)")
                                                .font(.system(size: 10))
                                                .foregroundStyle(.white.opacity(0.55))
                                        }

                                        Spacer()

                                        Text("$\(spec.price)")
                                            .font(.subheadline.monospacedDigit().bold())
                                            .foregroundStyle(affordable ? .green : .red)
                                    }
                                    .padding(10)
                                    .background(Color.white.opacity(0.08), in: RoundedRectangle(cornerRadius: 10))
                                    .overlay(
                                        RoundedRectangle(cornerRadius: 10)
                                            .stroke(owned ? Color.green.opacity(0.6) : Color.white.opacity(0.1), lineWidth: 1)
                                    )
                                }
                                .disabled(!affordable)
                            }
                        }
                    }
                }
            }
            .padding(16)
            .frame(maxWidth: 740, maxHeight: 410)
            .background(TacticalPalette.surface.opacity(0.97), in: RoundedRectangle(cornerRadius: 16))
            .overlay(RoundedRectangle(cornerRadius: 16).stroke(TacticalPalette.hlAmberGold.opacity(0.55), lineWidth: 1.5))
            .padding()
        }
    }

    private func equipmentCard(
        title: String,
        subtitle: String,
        price: Int,
        affordable: Bool,
        action: @escaping () -> Void
    ) -> some View {
        Button(action: action) {
            HStack {
                VStack(alignment: .leading, spacing: 3) {
                    Text(title)
                        .font(.subheadline.bold())
                        .foregroundStyle(.white)
                    Text(subtitle)
                        .font(.caption2)
                        .foregroundStyle(.white.opacity(0.72))
                        .lineLimit(2)
                }
                Spacer()
                Text("$\(price)")
                    .font(.subheadline.monospacedDigit().bold())
                    .foregroundStyle(affordable ? .green : .red)
            }
            .padding(10)
            .background(Color.blue.opacity(0.16), in: RoundedRectangle(cornerRadius: 10))
            .overlay(RoundedRectangle(cornerRadius: 10).stroke(Color.blue.opacity(0.4), lineWidth: 1))
        }
        .disabled(!affordable)
    }
}
