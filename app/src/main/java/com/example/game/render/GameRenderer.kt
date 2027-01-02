package com.example.game.render

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.game.engine.ChickenEntity
import com.example.game.engine.GameEngine
import com.example.game.engine.HudSnapshot
import com.example.game.map.BlockTexture
import com.example.game.model.WeaponType
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class GameRenderer(
    private val engine: GameEngine,
    private val onHudSnapshot: (HudSnapshot) -> Unit
) : GLSurfaceView.Renderer {

    private var programId = 0
    private var aPosLoc = 0
    private var aNormalLoc = 0
    private var aTexCoordLoc = 0
    private var aVertexColorLoc = 0
    private var uMvpLoc = 0
    private var uModelLoc = 0
    private var uColorLoc = 0
    private var uEmissiveLoc = 0
    private var uSpecularLoc = 0
    private var uFogColorLoc = 0
    private var uFogDensityLoc = 0
    private var uTexLoc = 0
    private var uIsObjMapLoc = 0

    private var textures: Map<BlockTexture, Int> = emptyMap()
    private var italyObjTextures: Map<Int, Int> = emptyMap()
    private var faceTextures: Map<FaceVariant, Int> = emptyMap()
    private var hairTextures: Map<HairVariant, Int> = emptyMap()
    private var bodyTextures: Map<BodyVariant, Int> = emptyMap()
    private var weaponTextures: Map<WeaponTexVariant, Int> = emptyMap()
    private var whiteTexId = 0
    private var staticBatches: List<TextureBatch> = emptyList()
    private var objVboId = 0
    private var objVertexCount = 0
    private var objMaterialBatches: List<com.example.game.map.ObjMaterialBatch> = emptyList()
    private var objPaintingVboId = 0
    private var objPaintingBatches: List<com.example.game.map.ObjMaterialBatch> = emptyList()

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)
    private val identityMat = FloatArray(16).also { Matrix.setIdentityM(it, 0) }
    private val tempMat = FloatArray(16)
    private val chickenMat = FloatArray(16)

    private var aspectRatio = 1.6f
    private var lastFrameNs = System.nanoTime()
    private var lastHudEmitMs = 0L
    private var elapsedSec = 0f

    private val charRenderer = CharacterMeshRenderer { shape, model, r, g, b, a, emissive, specular, faceVariant, hairVariant, bodyVariant ->
        val customTex = when {
            faceVariant != null -> faceTextures[faceVariant]
            hairVariant != null -> hairTextures[hairVariant]
            bodyVariant != null -> bodyTextures[bodyVariant]
            else -> null
        }
        if (customTex != null) {
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, customTex)
            drawDynamicMesh(shape, model, vpMatrix, r, g, b, a, emissive, specular)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, whiteTexId)
        } else {
            drawDynamicMesh(shape, model, vpMatrix, r, g, b, a, emissive, specular)
        }
    }

    private val viewModelRenderer = WeaponViewModelRenderer { shape, model, r, g, b, a, emissive, specular, weaponTex, bodyTex ->
        val customTex = when {
            weaponTex != null -> weaponTextures[weaponTex]
            bodyTex != null -> bodyTextures[bodyTex]
            else -> null
        }
        if (customTex != null) {
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, customTex)
            drawDynamicMesh(shape, model, projMatrix, r, g, b, a, emissive, specular)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, whiteTexId)
        } else {
            drawDynamicMesh(shape, model, projMatrix, r, g, b, a, emissive, specular)
        }
    }

    private val worldPickupRenderer = WorldPickupRenderer { shape, model, r, g, b, a, emissive, specular, weaponTex, bodyTex ->
        val customTex = when {
            weaponTex != null -> weaponTextures[weaponTex]
            bodyTex != null -> bodyTextures[bodyTex]
            else -> null
        }
        if (customTex != null) {
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, customTex)
            drawDynamicMesh(shape, model, vpMatrix, r, g, b, a, emissive, specular)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, whiteTexId)
        } else {
            drawDynamicMesh(shape, model, vpMatrix, r, g, b, a, emissive, specular)
        }
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        val sky = engine.mapData.skyHorizonColor
        GLES20.glClearColor(sky[0], sky[1], sky[2], 1f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glCullFace(GLES20.GL_BACK)

        programId = createShaderProgram(VERTEX_SHADER, FRAGMENT_SHADER)
        aPosLoc = GLES20.glGetAttribLocation(programId, "aPosition")
        aNormalLoc = GLES20.glGetAttribLocation(programId, "aNormal")
        aTexCoordLoc = GLES20.glGetAttribLocation(programId, "aTexCoord")
        aVertexColorLoc = GLES20.glGetAttribLocation(programId, "aVertexColor")
        uMvpLoc = GLES20.glGetUniformLocation(programId, "uMvpMatrix")
        uModelLoc = GLES20.glGetUniformLocation(programId, "uModelMatrix")
        uColorLoc = GLES20.glGetUniformLocation(programId, "uColor")
        uEmissiveLoc = GLES20.glGetUniformLocation(programId, "uEmissive")
        uSpecularLoc = GLES20.glGetUniformLocation(programId, "uSpecular")
        uFogColorLoc = GLES20.glGetUniformLocation(programId, "uFogColor")
        uFogDensityLoc = GLES20.glGetUniformLocation(programId, "uFogDensity")
        uTexLoc = GLES20.glGetUniformLocation(programId, "uTexture")
        uIsObjMapLoc = GLES20.glGetUniformLocation(programId, "uIsObjMap")

        textures = TextureAtlasBuilder.buildAllTextures()
        italyObjTextures = TextureAtlasBuilder.buildItalyObjTextures()
        faceTextures = TextureAtlasBuilder.buildFaceTextures()
        hairTextures = TextureAtlasBuilder.buildHairTextures()
        bodyTextures = TextureAtlasBuilder.buildBodyTextures()
        weaponTextures = TextureAtlasBuilder.buildWeaponTextures()
        whiteTexId = TextureAtlasBuilder.buildWhiteTexture()
        staticBatches = MeshPrimitives.buildStaticMapBatches(engine.mapData.blocks)

        val objMesh = engine.mapData.objMesh
        if (objMesh != null && objMesh.vertexCount > 0) {
            val vbos = IntArray(1)
            GLES20.glGenBuffers(1, vbos, 0)
            objVboId = vbos[0]
            val buf = objMesh.createRenderBuffer()
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, objVboId)
            GLES20.glBufferData(
                GLES20.GL_ARRAY_BUFFER,
                buf.capacity() * 4,
                buf,
                GLES20.GL_STATIC_DRAW
            )
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
            objVertexCount = objMesh.vertexCount
            objMaterialBatches = objMesh.materialBatches

            val paintBuf = objMesh.createPaintingBuffer()
            if (paintBuf != null && objMesh.paintingBatches.isNotEmpty()) {
                val pVbos = IntArray(1)
                GLES20.glGenBuffers(1, pVbos, 0)
                objPaintingVboId = pVbos[0]
                GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, objPaintingVboId)
                GLES20.glBufferData(
                    GLES20.GL_ARRAY_BUFFER,
                    paintBuf.capacity() * 4,
                    paintBuf,
                    GLES20.GL_STATIC_DRAW
                )
                GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
                objPaintingBatches = objMesh.paintingBatches
            } else {
                objPaintingVboId = 0
                objPaintingBatches = emptyList()
            }
        } else {
            objVboId = 0
            objVertexCount = 0
            objMaterialBatches = emptyList()
            objPaintingVboId = 0
            objPaintingBatches = emptyList()
        }
        lastFrameNs = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        aspectRatio = width.toFloat() / height.coerceAtLeast(1).toFloat()
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastFrameNs) / 1_000_000_000.0f).coerceIn(0.001f, 0.05f)
        lastFrameNs = now
        elapsedSec += dt

        var hudSnap: HudSnapshot? = null
        var fov = 72f
        var eyeX = 0f
        var eyeY = 1.7f
        var eyeZ = 0f
        var camYawDeg = 0f
        var camPitchDeg = 0f
        engine.runWithStateLock {
            engine.step(dt)

            val nowMs = System.currentTimeMillis()
            if (nowMs - lastHudEmitMs >= 33L) {
                lastHudEmitMs = nowMs
                hudSnap = engine.buildHudSnapshot()
            }

            val player = engine.player
            fov = if (!player.alive) {
                76f
            } else {
                val wType = player.activeWeapon().type
                when (player.scopeLevel) {
                    1 -> if (wType.hasScope) wType.scopeFov1 else 52f
                    2 -> if (wType.hasScope) wType.scopeFov2 else 52f
                    else -> 72f
                }
            }

            if (player.alive) {
                val camBobY = if (player.onGround) kotlin.math.abs(sin(player.walkCycle)) * 0.026f * player.moveBlend else 0f
                eyeX = player.x
                eyeY = player.visualY + (1.70f - 0.58f * player.crouchBlend) + camBobY
                eyeZ = player.z
                camYawDeg = player.yawDeg
                camPitchDeg = player.pitchDeg + player.recoilPitchOffset * 0.5f
            } else {
                eyeX = engine.spectatorCamX
                eyeY = engine.spectatorCamY
                eyeZ = engine.spectatorCamZ
                camYawDeg = engine.spectatorCamYawDeg
                camPitchDeg = engine.spectatorCamPitchDeg
            }
        }
        hudSnap?.let(onHudSnapshot)

        val sky = engine.mapData.skyHorizonColor
        GLES20.glClearColor(sky[0], sky[1], sky[2], 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        Matrix.perspectiveM(projMatrix, 0, fov, aspectRatio, 0.08f, 240f)
        val yawRad = Math.toRadians(camYawDeg.toDouble())
        val pitchRad = Math.toRadians(camPitchDeg.toDouble())
        val fx = (sin(yawRad) * cos(pitchRad)).toFloat()
        val fy = sin(pitchRad).toFloat()
        val fz = (cos(yawRad) * cos(pitchRad)).toFloat()

        Matrix.setLookAtM(
            viewMatrix, 0,
            eyeX, eyeY, eyeZ,
            eyeX + fx, eyeY + fy, eyeZ + fz,
            0f, 1f, 0f
        )
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        GLES20.glUseProgram(programId)
        val fog = engine.mapData.fogColor
        GLES20.glUniform3f(uFogColorLoc, fog[0], fog[1], fog[2])
        GLES20.glUniform1f(uFogDensityLoc, engine.mapData.fogDensity)
        GLES20.glUniform1i(uTexLoc, 0)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)

        // 1. Static Map Geometry (OBJ VBO and/or block batches)
        GLES20.glDisableVertexAttribArray(aVertexColorLoc)
        GLES20.glVertexAttrib4f(aVertexColorLoc, 1f, 1f, 1f, 0f)
        GLES20.glUniform1f(uSpecularLoc, 0f)
        if (objVboId != 0 && objVertexCount > 0) {
            GLES20.glUniform1f(uIsObjMapLoc, 1.0f)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, whiteTexId)
            GLES20.glUniformMatrix4fv(uMvpLoc, 1, false, vpMatrix, 0)
            GLES20.glUniformMatrix4fv(uModelLoc, 1, false, identityMat, 0)
            GLES20.glUniform4f(uColorLoc, 1f, 1f, 1f, 1f)
            GLES20.glUniform1f(uEmissiveLoc, 0f)
            GLES20.glDisable(GLES20.GL_CULL_FACE)
            bindAndDrawObjVbo()
            GLES20.glEnable(GLES20.GL_CULL_FACE)
            GLES20.glUniform1f(uIsObjMapLoc, 0f)
        }

        GLES20.glUniform1f(uIsObjMapLoc, 0f)
        for (batch in staticBatches) {
            val texId = textures[batch.texture] ?: whiteTexId
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
            GLES20.glUniformMatrix4fv(uMvpLoc, 1, false, vpMatrix, 0)
            GLES20.glUniformMatrix4fv(uModelLoc, 1, false, identityMat, 0)
            GLES20.glUniform4f(uColorLoc, 1f, 1f, 1f, 1f)
            val batchEmissive = when (batch.texture) {
                BlockTexture.RESCUE_PAD -> 0.25f
                BlockTexture.ITALY_RADIO -> 0.22f
                else -> 0f
            }
            GLES20.glUniform1f(uEmissiveLoc, batchEmissive)
            bindAndDrawBuffer(batch.buffer, batch.vertexCount)
        }

        // 2. Dynamic Entities & ViewModel synchronized against UI mutations (e.g. restartMatch)
        engine.runWithStateLock {
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, whiteTexId)

            for (c in engine.combatants) {
                charRenderer.drawCombatant(c, elapsedSec)
            }
            for (h in engine.hostages) {
                charRenderer.drawHostage(h, elapsedSec)
            }
            for (ch in engine.chickens) {
                drawChicken(ch)
            }

            // Ground Pickups & Dropped Weapons (realistic 3D models resting on floor)
            for (p in engine.pickups) {
                if (p.cooldownSec > 0f) continue
                worldPickupRenderer.drawPickup(p)
            }

            // Thrown Grenades (HE vs Smoke canister)
            for (g in engine.grenades) {
                Matrix.setIdentityM(tempMat, 0)
                Matrix.translateM(tempMat, 0, g.x, g.y, g.z)
                if (g.type == WeaponType.SMOKE_GRENADE) {
                    Matrix.rotateM(tempMat, 0, elapsedSec * 240f, 1f, 0.6f, 0f)
                    Matrix.scaleM(tempMat, 0, 0.14f, 0.24f, 0.14f)
                    drawDynamicMesh(DynamicMeshShape.CYLINDER, tempMat, vpMatrix, 0.48f, 0.54f, 0.60f, 1f, 0.22f)
                } else {
                    Matrix.scaleM(tempMat, 0, 0.16f, 0.20f, 0.16f)
                    drawDynamicMesh(DynamicMeshShape.SMOOTH_SPHERE, tempMat, vpMatrix, 0.25f, 0.42f, 0.22f, 1f, 0.2f)
                }
            }

            // Bullet Tracers
            for (t in engine.tracers) {
                val dx = t.endX - t.startX
                val dy = t.endY - t.startY
                val dz = t.endZ - t.startZ
                val len = sqrt(dx * dx + dy * dy + dz * dz).coerceAtLeast(0.05f)
                val mx = (t.startX + t.endX) * 0.5f
                val my = (t.startY + t.endY) * 0.5f
                val mz = (t.startZ + t.endZ) * 0.5f
                val yaw = Math.toDegrees(kotlin.math.atan2(dx.toDouble(), dz.toDouble())).toFloat()
                val horiz = sqrt(dx * dx + dz * dz).coerceAtLeast(0.001f)
                val pitch = -Math.toDegrees(kotlin.math.atan2(dy.toDouble(), horiz.toDouble())).toFloat()

                Matrix.setIdentityM(tempMat, 0)
                Matrix.translateM(tempMat, 0, mx, my, mz)
                Matrix.rotateM(tempMat, 0, yaw, 0f, 1f, 0f)
                Matrix.rotateM(tempMat, 0, pitch, 1f, 0f, 0f)
                Matrix.scaleM(tempMat, 0, 0.025f, 0.025f, len)
                if (t.isTeamBlue) {
                    drawDynamicMesh(DynamicMeshShape.UNIT_CUBE, tempMat, vpMatrix, 0.45f, 0.88f, 1.0f, 1f, 0.95f)
                } else {
                    drawDynamicMesh(DynamicMeshShape.UNIT_CUBE, tempMat, vpMatrix, 1.0f, 0.82f, 0.30f, 1f, 0.95f)
                }
            }

            // Hit Particles
            for (p in engine.particles) {
                Matrix.setIdentityM(tempMat, 0)
                Matrix.translateM(tempMat, 0, p.x, p.y, p.z)
                Matrix.scaleM(tempMat, 0, p.size, p.size, p.size)
                drawDynamicMesh(DynamicMeshShape.SMOOTH_SPHERE, tempMat, vpMatrix, p.r, p.g, p.b, 1f, 0.65f)
            }

            // Translucent Billowing 3D Smoke Clouds
            if (engine.smokeClouds.isNotEmpty()) {
                GLES20.glEnable(GLES20.GL_BLEND)
                GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
                GLES20.glDepthMask(false)
                for (s in engine.smokeClouds) {
                    val age = (s.maxLifeSec - s.lifeSec).coerceAtLeast(0f)
                    val expand = (age / 1.15f).coerceIn(0.25f, 1f)
                    val fade = (s.lifeSec / 2.5f).coerceIn(0f, 1f)
                    val baseAlpha = (0.76f * expand * fade).coerceIn(0f, 0.82f)
                    if (baseAlpha <= 0.02f) continue

                    val puffCount = 5
                    for (i in 0 until puffCount) {
                        val ang = i * 1.2566f + elapsedSec * 0.28f + s.id * 0.7f
                        val dist = if (i == 0) 0f else s.radius * 0.34f * expand
                        val ox = cos(ang) * dist
                        val oz = sin(ang) * dist
                        val oy = if (i == 0) s.radius * 0.30f else s.radius * (0.26f + (i % 2) * 0.14f)
                        val d = s.radius * (if (i == 0) 1.48f else 1.15f) * expand

                        Matrix.setIdentityM(tempMat, 0)
                        Matrix.translateM(tempMat, 0, s.x + ox, s.y + oy, s.z + oz)
                        Matrix.scaleM(tempMat, 0, d, d * 0.74f, d)
                        val shade = 0.78f + (i % 3) * 0.05f
                        drawDynamicMesh(
                            DynamicMeshShape.SMOOTH_SPHERE,
                            tempMat,
                            vpMatrix,
                            shade, shade * 1.02f, shade * 1.05f,
                            baseAlpha * (if (i == 0) 0.92f else 0.72f),
                            0.10f
                        )
                    }
                }
                GLES20.glDepthMask(true)
                GLES20.glDisable(GLES20.GL_BLEND)
            }

            // 3. First-Person Weapon ViewModel (only when alive)
            val player = engine.player
            if (player.alive) {
                GLES20.glClear(GLES20.GL_DEPTH_BUFFER_BIT)
                GLES20.glUniform1f(uFogDensityLoc, 0f)
                viewModelRenderer.drawViewModel(player)
            }
        }
    }

    private fun drawDynamicMesh(
        shape: DynamicMeshShape,
        modelMat: FloatArray,
        vpOrProjMat: FloatArray,
        r: Float, g: Float, b: Float, a: Float,
        emissive: Float,
        specular: Float = 0f
    ) {
        val info = MeshPrimitives.dynamicMeshes[shape] ?: return
        Matrix.multiplyMM(mvpMatrix, 0, vpOrProjMat, 0, modelMat, 0)
        GLES20.glUniformMatrix4fv(uMvpLoc, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(uModelLoc, 1, false, modelMat, 0)
        GLES20.glUniform4f(uColorLoc, r, g, b, a)
        GLES20.glUniform1f(uEmissiveLoc, emissive)
        GLES20.glUniform1f(uSpecularLoc, specular)
        bindAndDrawBuffer(info.buffer, info.vertexCount)
    }

    private fun drawChicken(ch: ChickenEntity) {
        val isPecking = ch.pauseSec > 0f
        val walkSwing = if (isPecking) 0f else sin(ch.walkCycle) * 26f
        val bobY = if (isPecking) 0f else kotlin.math.abs(sin(ch.walkCycle)) * 0.025f
        val peckAngle = if (isPecking) kotlin.math.abs(sin(ch.peckPhase)) * 34f else 0f

        fun drawPart(
            lx: Float, ly: Float, lz: Float,
            sx: Float, sy: Float, sz: Float,
            pitchDeg: Float,
            r: Float, g: Float, b: Float
        ) {
            Matrix.setIdentityM(chickenMat, 0)
            Matrix.translateM(chickenMat, 0, ch.x, ch.y + bobY, ch.z)
            Matrix.rotateM(chickenMat, 0, ch.yawDeg, 0f, 1f, 0f)
            Matrix.translateM(chickenMat, 0, lx, ly, lz)
            if (pitchDeg != 0f) Matrix.rotateM(chickenMat, 0, pitchDeg, 1f, 0f, 0f)
            Matrix.scaleM(chickenMat, 0, sx, sy, sz)
            drawDynamicMesh(DynamicMeshShape.UNIT_CUBE, chickenMat, vpMatrix, r, g, b, 1f, 0.06f)
        }

        // Legs
        drawPart(-0.07f, 0.11f, 0.0f, 0.035f, 0.22f, 0.035f, walkSwing, 0.92f, 0.62f, 0.14f)
        drawPart(0.07f, 0.11f, 0.0f, 0.035f, 0.22f, 0.035f, -walkSwing, 0.92f, 0.62f, 0.14f)
        // Plump white body & wings
        drawPart(0f, 0.28f, -0.02f, 0.24f, 0.22f, 0.34f, 0f, 0.96f, 0.95f, 0.92f)
        drawPart(-0.14f, 0.28f, -0.02f, 0.05f, 0.16f, 0.24f, 0f, 0.90f, 0.89f, 0.85f)
        drawPart(0.14f, 0.28f, -0.02f, 0.05f, 0.16f, 0.24f, 0f, 0.90f, 0.89f, 0.85f)
        // Tail feathers
        drawPart(0f, 0.39f, -0.20f, 0.14f, 0.14f, 0.12f, -24f, 0.95f, 0.94f, 0.90f)
        // Head, comb, and orange beak (animated pecking when paused)
        val headY = 0.44f - (peckAngle / 34f) * 0.16f
        val headZ = 0.16f + (peckAngle / 34f) * 0.10f
        drawPart(0f, headY, headZ, 0.14f, 0.16f, 0.15f, peckAngle, 0.98f, 0.97f, 0.94f)
        drawPart(0f, headY + 0.10f, headZ + 0.01f, 0.04f, 0.07f, 0.10f, peckAngle, 0.86f, 0.14f, 0.14f)
        drawPart(0f, headY - 0.01f, headZ + 0.10f, 0.05f, 0.04f, 0.09f, peckAngle, 0.96f, 0.58f, 0.10f)
    }

    private fun bindAndDrawObjVbo() {
        val stride = com.example.game.map.ObjMapMesh.OBJ_STRIDE_BYTES
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, objVboId)
        GLES20.glEnableVertexAttribArray(aPosLoc)
        GLES20.glVertexAttribPointer(aPosLoc, 3, GLES20.GL_FLOAT, false, stride, 0)

        GLES20.glEnableVertexAttribArray(aNormalLoc)
        GLES20.glVertexAttribPointer(aNormalLoc, 3, GLES20.GL_FLOAT, false, stride, 3 * 4)

        GLES20.glEnableVertexAttribArray(aTexCoordLoc)
        GLES20.glVertexAttribPointer(aTexCoordLoc, 2, GLES20.GL_FLOAT, false, stride, 6 * 4)

        GLES20.glEnableVertexAttribArray(aVertexColorLoc)
        GLES20.glVertexAttribPointer(aVertexColorLoc, 4, GLES20.GL_FLOAT, false, stride, 8 * 4)

        if (objMaterialBatches.isNotEmpty()) {
            for (batch in objMaterialBatches) {
                val texId = italyObjTextures[batch.matCode] ?: whiteTexId
                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
                GLES20.glDrawArrays(GLES20.GL_TRIANGLES, batch.startVertex, batch.vertexCount)
            }
        } else {
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, whiteTexId)
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, objVertexCount)
        }

        if (objPaintingVboId != 0 && objPaintingBatches.isNotEmpty()) {
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, objPaintingVboId)
            GLES20.glVertexAttribPointer(aPosLoc, 3, GLES20.GL_FLOAT, false, stride, 0)
            GLES20.glVertexAttribPointer(aNormalLoc, 3, GLES20.GL_FLOAT, false, stride, 3 * 4)
            GLES20.glVertexAttribPointer(aTexCoordLoc, 2, GLES20.GL_FLOAT, false, stride, 6 * 4)
            GLES20.glVertexAttribPointer(aVertexColorLoc, 4, GLES20.GL_FLOAT, false, stride, 8 * 4)
            for (batch in objPaintingBatches) {
                val texId = italyObjTextures[batch.matCode] ?: whiteTexId
                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
                GLES20.glDrawArrays(GLES20.GL_TRIANGLES, batch.startVertex, batch.vertexCount)
            }
        }

        GLES20.glDisableVertexAttribArray(aVertexColorLoc)
        GLES20.glVertexAttrib4f(aVertexColorLoc, 1f, 1f, 1f, 0f)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
    }

    private fun bindAndDrawBuffer(buffer: FloatBuffer, vertexCount: Int) {
        buffer.position(0)
        GLES20.glEnableVertexAttribArray(aPosLoc)
        GLES20.glVertexAttribPointer(aPosLoc, 3, GLES20.GL_FLOAT, false, MeshPrimitives.STRIDE_BYTES, buffer)

        buffer.position(3)
        GLES20.glEnableVertexAttribArray(aNormalLoc)
        GLES20.glVertexAttribPointer(aNormalLoc, 3, GLES20.GL_FLOAT, false, MeshPrimitives.STRIDE_BYTES, buffer)

        buffer.position(6)
        GLES20.glEnableVertexAttribArray(aTexCoordLoc)
        GLES20.glVertexAttribPointer(aTexCoordLoc, 2, GLES20.GL_FLOAT, false, MeshPrimitives.STRIDE_BYTES, buffer)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vertexCount)
    }

    private fun createShaderProgram(vsSrc: String, fsSrc: String): Int {
        val vs = compileShader(GLES20.GL_VERTEX_SHADER, vsSrc)
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fsSrc)
        val prog = GLES20.glCreateProgram()
        GLES20.glAttachShader(prog, vs)
        GLES20.glAttachShader(prog, fs)
        GLES20.glLinkProgram(prog)
        return prog
    }

    private fun compileShader(type: Int, src: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, src)
        GLES20.glCompileShader(shader)
        return shader
    }

    companion object {
        private const val VERTEX_SHADER = """
            uniform mat4 uMvpMatrix;
            uniform mat4 uModelMatrix;
            attribute vec3 aPosition;
            attribute vec3 aNormal;
            attribute vec2 aTexCoord;
            attribute vec4 aVertexColor;
            varying vec3 vNormal;
            varying vec2 vTexCoord;
            varying vec4 vVertexColor;
            varying float vDist;
            varying vec3 vViewPos;
            void main() {
                vec4 worldPos = uModelMatrix * vec4(aPosition, 1.0);
                vNormal = normalize((uModelMatrix * vec4(aNormal, 0.0)).xyz);
                vTexCoord = aTexCoord;
                vVertexColor = aVertexColor;
                vViewPos = worldPos.xyz;
                vec4 clipPos = uMvpMatrix * vec4(aPosition, 1.0);
                vDist = clipPos.w;
                gl_Position = clipPos;
            }
        """

        private const val FRAGMENT_SHADER = """
            precision mediump float;
            uniform sampler2D uTexture;
            uniform vec4 uColor;
            uniform float uEmissive;
            uniform float uSpecular;
            uniform vec3 uFogColor;
            uniform float uFogDensity;
            uniform float uIsObjMap;
            varying vec3 vNormal;
            varying vec2 vTexCoord;
            varying vec4 vVertexColor;
            varying float vDist;
            varying vec3 vViewPos;
            void main() {
                vec4 texel = texture2D(uTexture, vTexCoord);
                vec3 n = normalize(vNormal);
                vec3 sunDir = normalize(vec3(0.55, 0.72, 0.42));
                vec3 litColor;
                if (uIsObjMap > 0.5) {
                    // DoubleSide normal flip so neither side of any mesh triangle turns black
                    if (!gl_FrontFacing) {
                        n = -n;
                    }
                    // HemisphereLight (cool sky-blue #DBE9FF vs warm earth bounce #594F42, intensity 0.82)
                    vec3 skyHemi = vec3(0.86, 0.93, 1.0);
                    vec3 groundHemi = vec3(0.35, 0.31, 0.26);
                    float hemiMix = clamp(n.y * 0.5 + 0.5, 0.0, 1.0);
                    vec3 hemiLight = mix(groundHemi, skyHemi, hemiMix) * 0.82;

                    // DirectionalLight (crisp sunlit Mediterranean daylight, intensity 1.22) + cool-warm reverse bounce fill
                    float sunLambert = max(dot(n, sunDir), 0.0);
                    vec3 dirLight = vec3(1.0, 0.95, 0.86) * (sunLambert * 1.22);
                    vec3 fillDir = normalize(vec3(-0.55, 0.35, -0.42));
                    vec3 bounceFill = vec3(0.83, 0.86, 0.92) * (0.25 + 0.22 * max(dot(n, fillDir), 0.0));

                    vec3 matAlbedo = texel.rgb * vVertexColor.rgb * uColor.rgb;
                    float matKind = vVertexColor.a;
                    // Alpha-cutout wrought-iron railings & grilles (MAT_IRON = 0.9) so gaps are truly open
                    if (abs(matKind - 0.9) < 0.04 && texel.a < 0.45) {
                        discard;
                    }
                    // CS 1.6 low irregular drystone wainscot (0.62m) + sculpted two-tone limestone cornice (0.06m) = 0.68m total
                    // Elevation-gated across flat street-level plateaus (y=0.00, y=2.03, y=6.10) so double-decker tunnels and upper terraces
                    // both get crisp wainscots without overlapping, while sloped ramps stay clean.
                    if (abs(matKind) < 0.06 && abs(n.y) < 0.35) {
                        float baseY = -999.0;
                        if (vViewPos.y >= -0.25 && vViewPos.y <= 0.72 &&
                            vViewPos.x >= -24.5 && vViewPos.x <= -3.5 && vViewPos.z >= 27.5) {
                            baseY = 0.0;
                        } else if (vViewPos.y >= 1.78 && vViewPos.y <= 2.75 && (
                            (vViewPos.x >= -28.5 && vViewPos.x <= 28.5 && vViewPos.z >= -29.0 && vViewPos.z <= 21.0) ||
                            (vViewPos.x >= -28.5 && vViewPos.x <= 14.5 && vViewPos.z >= -60.5 && vViewPos.z < -29.0) ||
                            (vViewPos.x >= -28.5 && vViewPos.x <= -3.5 && vViewPos.z > 21.0 && vViewPos.z <= 32.5) ||
                            (vViewPos.x >= -28.5 && vViewPos.x <= -19.5 && vViewPos.z > 32.5 && vViewPos.z <= 53.0) ||
                            (vViewPos.x >= -36.5 && vViewPos.x < -28.5 && vViewPos.z >= -52.5 && vViewPos.z <= -3.0)
                        )) {
                            baseY = 2.03;
                        } else if (vViewPos.y >= 5.85 && vViewPos.y <= 6.82 && (
                            (vViewPos.x >= -24.5 && vViewPos.x <= 28.5 && vViewPos.z >= -68.0 && vViewPos.z <= -44.0) ||
                            (vViewPos.x >= -40.5 && vViewPos.x <= -3.5 && vViewPos.z > -44.0 && vViewPos.z <= -3.5) ||
                            (vViewPos.x >= 1.5 && vViewPos.x <= 24.5 && vViewPos.z >= -10.0 && vViewPos.z <= 4.5)
                        )) {
                            baseY = 6.10;
                        }
                        if (baseY > -100.0) {
                            vec3 baseWall = matAlbedo;
                            float h = vViewPos.y - baseY;
                            if (h >= -0.25 && h <= 0.62) {
                                float rowF = h * 4.8;
                                float row = floor(rowF);
                                float rowFrac = fract(rowF);
                                float rowSeed = fract(sin(row * 91.73) * 43758.5453);
                                float widthScale = 1.15 + rowSeed * 0.75;
                                float uCoord = vTexCoord.x * widthScale + rowSeed * 3.7;
                                float edgeWobble = (fract(sin(uCoord * 7.3 + row * 19.1) * 43758.5453) - 0.5) * 0.08;
                                float by = clamp(rowFrac + edgeWobble, 0.0, 1.0);
                                float col = floor(uCoord);
                                float seamJitter = (fract(sin((col + row * 17.0) * 12.9898) * 43758.5453) - 0.5) * 0.14;
                                float bx = fract(uCoord + seamJitter);
                                float mortarX = smoothstep(0.03, 0.09, bx) * smoothstep(0.03, 0.09, 1.0 - bx);
                                float mortarY = smoothstep(0.05, 0.13, by) * smoothstep(0.05, 0.13, 1.0 - by);
                                float mortar = mortarX * mortarY;
                                float tone = fract(sin(dot(vec2(col, row), vec2(12.9898, 78.233))) * 43758.5453);
                                vec3 stoneCol = vec3(0.75, 0.72, 0.67);
                                if (tone < 0.22) stoneCol = vec3(0.51, 0.49, 0.45);
                                else if (tone < 0.45) stoneCol = vec3(0.59, 0.57, 0.52);
                                else if (tone < 0.68) stoneCol = vec3(0.66, 0.64, 0.59);
                                else if (tone < 0.86) stoneCol = vec3(0.71, 0.66, 0.60);
                                stoneCol *= mix(vec3(1.0), clamp(baseWall * 1.12, vec3(0.80), vec3(1.08)), 0.30);
                                float topHi = smoothstep(0.72, 0.92, by) * 0.08;
                                float botSh = (1.0 - smoothstep(0.08, 0.28, by)) * 0.11;
                                float grain = (fract(sin(dot(vec2(uCoord * 9.0, h * 21.0), vec2(41.13, 289.7))) * 43758.5453) - 0.5) * 0.06;
                                stoneCol = clamp(stoneCol + vec3(topHi - botSh + grain), 0.0, 1.0);
                                vec3 mortarCol = vec3(0.32, 0.30, 0.27);
                                matAlbedo = mix(mortarCol, stoneCol, mortar);
                            } else if (h > 0.62 && h <= 0.68) {
                                vec3 capCol = (h <= 0.65) ? vec3(0.82, 0.80, 0.76) : vec3(0.90, 0.88, 0.84);
                                matAlbedo = capCol * mix(vec3(1.0), clamp(baseWall * 1.10, vec3(0.84), vec3(1.06)), 0.22);
                            }
                        }
                    }
                    vec3 totalLight = (hemiLight + dirLight) * 0.62 + bounceFill * 0.45;
                    // Lift dark cellar/tunnel surfaces (cellar floor 0.1, ceiling 0.3, stone plinth/cellar wall 0.5)
                    float isDarkInterior = (abs(matKind - 0.1) < 0.06 || abs(matKind - 0.3) < 0.06 || abs(matKind - 0.5) < 0.06) ? 1.0 : 0.0;
                    vec3 minLightFloor = mix(vec3(0.42, 0.40, 0.37), vec3(0.60, 0.57, 0.53), isDarkInterior);
                    totalLight = max(totalLight, minLightFloor);
                    litColor = matAlbedo * totalLight;
                    // Warm self-illuminating glow on decorative sconce & ceiling lamp glass (MAT_LAMP = 1.5)
                    float lampLuma = dot(texel.rgb, vec3(0.299, 0.587, 0.114));
                    float lampGlow = (abs(matKind - 1.5) < 0.06) ? smoothstep(0.45, 0.78, lampLuma) : 0.0;
                    litColor = mix(litColor, texel.rgb * vec3(1.18, 1.08, 0.88), lampGlow * 0.92);
                } else {
                    float halfLambert = dot(n, sunDir) * 0.5 + 0.5;
                    float hemi = n.y * 0.10;
                    float light = clamp(0.46 + halfLambert * 0.54 + hemi + uEmissive, 0.0, 1.38);
                    litColor = texel.rgb * uColor.rgb * light;
                    if (uSpecular > 0.001) {
                        vec3 viewDir = normalize(-vViewPos);
                        vec3 halfVec = normalize(sunDir + viewDir);
                        float spec = pow(max(dot(n, halfVec), 0.0), 28.0) * uSpecular;
                        vec3 fillDir = normalize(vec3(-0.62, 0.36, 0.72));
                        vec3 halfFill = normalize(fillDir + viewDir);
                        float specFill = pow(max(dot(n, halfFill), 0.0), 18.0) * uSpecular * 0.36;
                        litColor += vec3(0.95, 0.97, 1.0) * (spec + specFill);
                    }
                }
                float fogFactor = 1.0 - exp(-pow(max(vDist, 0.0) * uFogDensity, 2.0));
                float lampGlowMask = (uIsObjMap > 0.5 && abs(vVertexColor.a - 1.5) < 0.06)
                    ? smoothstep(0.45, 0.78, dot(texel.rgb, vec3(0.299, 0.587, 0.114)))
                    : 0.0;
                vec3 finalRgb = mix(litColor, uFogColor, clamp(fogFactor, 0.0, 0.85) * (1.0 - lampGlowMask * 0.65));
                gl_FragColor = vec4(finalRgb, texel.a * uColor.a);
            }
        """
    }
}
