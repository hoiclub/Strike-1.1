package com.example.game.model

enum class HudControlId(
    val labelVi: String,
    val defaultX: Float,
    val defaultY: Float,
    val defaultScale: Float = 1.0f,
    val defaultOpacity: Float = 0.85f,
    val canHide: Boolean = true
) {
    JOYSTICK("Cần Di Chuyển", 0.12f, 0.68f, 1.05f, 0.85f, canHide = false),
    FIRE_RIGHT("Nút Bắn (Phải)", 0.86f, 0.66f, 1.15f, 0.90f, canHide = false),
    FIRE_LEFT("Nút Bắn Phụ (Trái)", 0.10f, 0.36f, 0.88f, 0.75f, canHide = true),
    SCOPE_ALT("Ngắm (Scope / ADS)", 0.74f, 0.54f, 0.95f, 0.85f, canHide = true),
    RELOAD("Nạp Đạn (R)", 0.74f, 0.78f, 0.90f, 0.85f, canHide = true),
    JUMP("Nhảy", 0.90f, 0.42f, 0.92f, 0.85f, canHide = true),
    CROUCH("Ngồi (Crouch)", 0.90f, 0.86f, 0.90f, 0.85f, canHide = true),
    USE_ACTION("Tương Tác (E)", 0.63f, 0.57f, 0.95f, 0.90f, canHide = true),
    DROP_WEAPON("Vứt Súng (G)", 0.63f, 0.75f, 0.88f, 0.85f, canHide = true),
    SILENCER("Giảm Thanh (SIL)", 0.74f, 0.34f, 0.84f, 0.85f, canHide = true),
    BUY_BUTTON("Mua Súng (B)", 0.26f, 0.80f, 0.95f, 0.92f, canHide = false),
    WEAPON_BAR("Đổi Súng Nhanh", 0.50f, 0.88f, 0.95f, 0.88f, canHide = false),
    SCOREBOARD("Bảng Điểm (TAB)", 0.50f, 0.14f, 0.90f, 0.80f, canHide = true)
}

data class HudControlPlacement(
    val id: HudControlId,
    val xFraction: Float = id.defaultX,
    val yFraction: Float = id.defaultY,
    val scale: Float = id.defaultScale,
    val opacity: Float = id.defaultOpacity,
    val visible: Boolean = true
)

data class TouchHudConfig(
    val placements: Map<HudControlId, HudControlPlacement> = defaultPlacements(),
    val lookSensitivity: Float = 1.0f,
    val autoFire: Boolean = false,
    val aimAssist: Boolean = true,
    val autoAimLock: Boolean = true,
    val invertY: Boolean = false,
    val showFps: Boolean = true,
    val soundEnabled: Boolean = true,
    val masterVolume: Float = 0.85f,
    val leftHandedMode: Boolean = false
) {
    fun get(id: HudControlId): HudControlPlacement =
        placements[id] ?: HudControlPlacement(id)

    companion object {
        fun defaultPlacements(): Map<HudControlId, HudControlPlacement> =
            HudControlId.entries.associateWith { HudControlPlacement(it) }
    }
}
