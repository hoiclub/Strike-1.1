package com.example.game.render

import android.content.Context
import android.opengl.GLSurfaceView
import android.os.Build
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import com.example.game.engine.GameEngine
import com.example.game.engine.HudSnapshot
import com.example.game.model.WeaponSlot

class GameGLSurfaceView(
    context: Context,
    private val engine: GameEngine,
    onHudSnapshot: (HudSnapshot) -> Unit
) : GLSurfaceView(context) {

    private var wDown = false
    private var sDown = false
    private var aDown = false
    private var dDown = false
    private var spaceDown = false
    private var ctrlDown = false

    init {
        setEGLContextClientVersion(2)
        preserveEGLContextOnPause = true
        isFocusable = true
        isFocusableInTouchMode = true
        setRenderer(GameRenderer(engine, onHudSnapshot))
        renderMode = RENDERMODE_CONTINUOUSLY
    }

    fun lockPointer() {
        requestFocus()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !hasPointerCapture()) {
            requestPointerCapture()
        }
    }

    fun releasePointerCaptureCompat() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && hasPointerCapture()) {
            releasePointerCapture()
        }
        clearKeyboardInput()
    }

    fun isPointerCapturedCompat(): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && hasPointerCapture()

    fun clearKeyboardInput() {
        val hadAny = wDown || sDown || aDown || dDown || spaceDown || ctrlDown
        wDown = false
        sDown = false
        aDown = false
        dDown = false
        spaceDown = false
        ctrlDown = false
        if (hadAny) {
            engine.inputMoveX = 0f
            engine.inputMoveY = 0f
            engine.spectatorMoveVertical = 0f
        }
        engine.inputFireHeld = false
    }

    private fun syncKeyboardMoveVector() {
        val mx = (if (dDown) 1f else 0f) - (if (aDown) 1f else 0f)
        val my = (if (wDown) 1f else 0f) - (if (sDown) 1f else 0f)
        engine.inputMoveX = mx
        engine.inputMoveY = my
    }

    fun handleKeyDown(keyCode: Int, repeatCount: Int): Boolean {
        when (keyCode) {
            KeyEvent.KEYCODE_W, KeyEvent.KEYCODE_DPAD_UP -> {
                wDown = true
                syncKeyboardMoveVector()
                return true
            }
            KeyEvent.KEYCODE_S, KeyEvent.KEYCODE_DPAD_DOWN -> {
                sDown = true
                syncKeyboardMoveVector()
                return true
            }
            KeyEvent.KEYCODE_A, KeyEvent.KEYCODE_DPAD_LEFT -> {
                aDown = true
                syncKeyboardMoveVector()
                return true
            }
            KeyEvent.KEYCODE_D, KeyEvent.KEYCODE_DPAD_RIGHT -> {
                dDown = true
                syncKeyboardMoveVector()
                return true
            }
            KeyEvent.KEYCODE_SPACE -> {
                spaceDown = true
                if (engine.player.alive) {
                    if (repeatCount == 0) engine.inputJumpQueued = true
                } else {
                    engine.spectatorMoveVertical = 1f
                }
                return true
            }
            KeyEvent.KEYCODE_C, KeyEvent.KEYCODE_CTRL_LEFT, KeyEvent.KEYCODE_CTRL_RIGHT -> {
                ctrlDown = true
                if (repeatCount == 0) {
                    if (engine.player.alive) {
                        engine.inputCrouchToggled = !engine.inputCrouchToggled
                    } else {
                        engine.spectatorMoveVertical = -1f
                    }
                }
                return true
            }
            KeyEvent.KEYCODE_R -> {
                if (repeatCount == 0) engine.startReload()
                return true
            }
            KeyEvent.KEYCODE_E -> {
                if (repeatCount == 0) engine.triggerUseAction()
                return true
            }
            KeyEvent.KEYCODE_G -> {
                if (repeatCount == 0) engine.dropActiveWeapon()
                return true
            }
            KeyEvent.KEYCODE_1 -> {
                if (repeatCount == 0) engine.switchWeaponSlot(WeaponSlot.PRIMARY)
                return true
            }
            KeyEvent.KEYCODE_2 -> {
                if (repeatCount == 0) engine.switchWeaponSlot(WeaponSlot.SECONDARY)
                return true
            }
            KeyEvent.KEYCODE_3 -> {
                if (repeatCount == 0) engine.switchWeaponSlot(WeaponSlot.KNIFE)
                return true
            }
            KeyEvent.KEYCODE_4 -> {
                if (repeatCount == 0) engine.switchWeaponSlot(WeaponSlot.GRENADE)
                return true
            }
            KeyEvent.KEYCODE_Q -> {
                if (repeatCount == 0) engine.toggleSilencer()
                return true
            }
        }
        return false
    }

    fun handleKeyUp(keyCode: Int): Boolean {
        when (keyCode) {
            KeyEvent.KEYCODE_W, KeyEvent.KEYCODE_DPAD_UP -> {
                wDown = false
                syncKeyboardMoveVector()
                return true
            }
            KeyEvent.KEYCODE_S, KeyEvent.KEYCODE_DPAD_DOWN -> {
                sDown = false
                syncKeyboardMoveVector()
                return true
            }
            KeyEvent.KEYCODE_A, KeyEvent.KEYCODE_DPAD_LEFT -> {
                aDown = false
                syncKeyboardMoveVector()
                return true
            }
            KeyEvent.KEYCODE_D, KeyEvent.KEYCODE_DPAD_RIGHT -> {
                dDown = false
                syncKeyboardMoveVector()
                return true
            }
            KeyEvent.KEYCODE_SPACE -> {
                spaceDown = false
                if (!engine.player.alive) {
                    engine.spectatorMoveVertical = if (ctrlDown) -1f else 0f
                }
                return true
            }
            KeyEvent.KEYCODE_C, KeyEvent.KEYCODE_CTRL_LEFT, KeyEvent.KEYCODE_CTRL_RIGHT -> {
                ctrlDown = false
                if (!engine.player.alive) {
                    engine.spectatorMoveVertical = if (spaceDown) 1f else 0f
                }
                return true
            }
        }
        return false
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        if (handleKeyDown(keyCode, event.repeatCount)) return true
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean {
        if (handleKeyUp(keyCode)) return true
        return super.onKeyUp(keyCode, event)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.isFromSource(InputDevice.SOURCE_MOUSE) ||
            (event.pointerCount > 0 && event.getToolType(0) == MotionEvent.TOOL_TYPE_MOUSE)
        ) {
            if (event.actionMasked == MotionEvent.ACTION_DOWN) {
                lockPointer()
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    override fun onCapturedPointerEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_MOVE, MotionEvent.ACTION_HOVER_MOVE -> {
                val dx = event.getAxisValue(MotionEvent.AXIS_RELATIVE_X).let { rel ->
                    if (rel != 0f) rel else event.x
                }
                val dy = event.getAxisValue(MotionEvent.AXIS_RELATIVE_Y).let { rel ->
                    if (rel != 0f) rel else event.y
                }
                if (dx != 0f || dy != 0f) {
                    engine.rotatePlayer(dx * 1.15f, dy * 1.15f)
                }
                return true
            }
            MotionEvent.ACTION_BUTTON_PRESS, MotionEvent.ACTION_DOWN -> {
                if (event.actionButton == MotionEvent.BUTTON_SECONDARY) {
                    engine.toggleScopeOrSilencer()
                } else {
                    engine.inputFireHeld = true
                }
                return true
            }
            MotionEvent.ACTION_BUTTON_RELEASE, MotionEvent.ACTION_UP -> {
                if (event.actionButton != MotionEvent.BUTTON_SECONDARY) {
                    engine.inputFireHeld = false
                }
                return true
            }
            MotionEvent.ACTION_SCROLL -> {
                val scroll = event.getAxisValue(MotionEvent.AXIS_VSCROLL)
                if (scroll != 0f) {
                    val slots = listOf(WeaponSlot.PRIMARY, WeaponSlot.SECONDARY, WeaponSlot.KNIFE, WeaponSlot.GRENADE)
                    val curIdx = slots.indexOf(engine.player.activeSlot).coerceAtLeast(0)
                    val nextIdx = if (scroll > 0f) (curIdx + 1) % slots.size else (curIdx + slots.size - 1) % slots.size
                    engine.switchWeaponSlot(slots[nextIdx])
                }
                return true
            }
        }
        return super.onCapturedPointerEvent(event)
    }

    override fun onWindowFocusChanged(hasWindowFocus: Boolean) {
        super.onWindowFocusChanged(hasWindowFocus)
        if (!hasWindowFocus) {
            clearKeyboardInput()
        }
    }
}

