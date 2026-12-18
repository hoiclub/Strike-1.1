package com.example.game.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.game.model.WeaponType
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

enum class SfxType {
    PISTOL_SHOT,
    SILENCED_SHOT,
    DEAGLE_SHOT,
    SMG_SHOT,
    RIFLE_AK_SHOT,
    RIFLE_M4_SHOT,
    SCOUT_SHOT,
    AWP_SHOT,
    SHOTGUN_SHOT,
    KNIFE_SLASH,
    RELOAD,
    DRY_FIRE,
    BUY_ITEM,
    HEADSHOT,
    HIT_BODY,
    EXPLOSION,
    SMOKE_HISS,
    GRENADE_BOUNCE,
    FOOTSTEP,
    ROUND_START,
    ROUND_WIN,
    HOSTAGE_RESCUE,
    OPERA_ARIA
}

class RetroSoundEngine {
    private val sampleRate = 22050
    private val clips = HashMap<SfxType, ShortArray>()
    private val activeVoices = ConcurrentLinkedQueue<ActiveVoice>()

    @Volatile
    private var running = false

    @Volatile
    var enabled: Boolean = true

    @Volatile
    var masterVolume: Float = 0.85f

    private var audioThread: Thread? = null
    private var audioTrack: AudioTrack? = null

    private class ActiveVoice(
        val data: ShortArray,
        var index: Int = 0,
        val gain: Float = 1.0f
    )

    init {
        generateAllClips()
    }

    fun start() {
        if (running) return
        running = true
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(2048)

        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(minBuf)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        audioTrack = track
        runCatching { track.play() }

        audioThread = Thread({
            val mixBuffer = ShortArray(512)
            val floatMix = FloatArray(512)
            while (running) {
                if (activeVoices.isEmpty()) {
                    try {
                        Thread.sleep(8)
                    } catch (_: InterruptedException) {
                        break
                    }
                    continue
                }

                floatMix.fill(0f)
                val iterator = activeVoices.iterator()
                while (iterator.hasNext()) {
                    val voice = iterator.next()
                    val data = voice.data
                    var pos = voice.index
                    val gain = voice.gain * masterVolume
                    var i = 0
                    while (i < 512 && pos < data.size) {
                        floatMix[i] += data[pos] * gain
                        pos++
                        i++
                    }
                    voice.index = pos
                    if (pos >= data.size) {
                        iterator.remove()
                    }
                }

                for (i in 0 until 512) {
                    val clamped = floatMix[i].coerceIn(-32767f, 32767f)
                    mixBuffer[i] = clamped.toInt().toShort()
                }
                runCatching {
                    audioTrack?.write(mixBuffer, 0, mixBuffer.size)
                }
            }
        }, "StrikeAudioMixer").apply {
            isDaemon = true
            priority = Thread.MAX_PRIORITY
            start()
        }
    }

    fun stop() {
        running = false
        audioThread?.interrupt()
        audioThread = null
        runCatching {
            audioTrack?.pause()
            audioTrack?.flush()
            audioTrack?.release()
        }
        audioTrack = null
        activeVoices.clear()
    }

    fun playWeaponFire(weapon: WeaponType, silenced: Boolean, distanceFactor: Float = 1.0f) {
        val type = when {
            weapon == WeaponType.KNIFE -> SfxType.KNIFE_SLASH
            weapon == WeaponType.AWP -> SfxType.AWP_SHOT
            weapon == WeaponType.SCOUT -> SfxType.SCOUT_SHOT
            weapon == WeaponType.M3_SHOTGUN || weapon == WeaponType.XM1014 -> SfxType.SHOTGUN_SHOT
            weapon == WeaponType.DEAGLE -> SfxType.DEAGLE_SHOT
            weapon == WeaponType.TMP || ((weapon == WeaponType.USP45 || weapon == WeaponType.M4A1) && silenced) -> SfxType.SILENCED_SHOT
            weapon == WeaponType.AK47 || weapon == WeaponType.SG552 || weapon == WeaponType.GALIL -> SfxType.RIFLE_AK_SHOT
            weapon == WeaponType.M4A1 || weapon == WeaponType.AUG || weapon == WeaponType.FAMAS || weapon == WeaponType.M249 -> SfxType.RIFLE_M4_SHOT
            weapon == WeaponType.MP5_NAVY || weapon == WeaponType.P90 || weapon == WeaponType.MAC10 || weapon == WeaponType.UMP45 -> SfxType.SMG_SHOT
            else -> SfxType.PISTOL_SHOT
        }
        play(type, distanceFactor.coerceIn(0.15f, 1.0f))
    }

    fun play(type: SfxType, gain: Float = 1.0f) {
        if (!enabled) return
        val clip = clips[type] ?: return
        if (activeVoices.size > 14) {
            activeVoices.poll()
        }
        activeVoices.add(ActiveVoice(clip, 0, gain))
    }

    private fun generateAllClips() {
        clips[SfxType.PISTOL_SHOT] = synthGunshot(0.16f, 220f, 55f, 0.75f, 26f)
        clips[SfxType.SILENCED_SHOT] = synthGunshot(0.11f, 440f, 140f, 0.42f, 38f)
        clips[SfxType.DEAGLE_SHOT] = synthGunshot(0.28f, 180f, 40f, 1.0f, 16f)
        clips[SfxType.SMG_SHOT] = synthGunshot(0.12f, 280f, 80f, 0.65f, 32f)
        clips[SfxType.RIFLE_AK_SHOT] = synthGunshot(0.22f, 165f, 48f, 0.95f, 20f)
        clips[SfxType.RIFLE_M4_SHOT] = synthGunshot(0.19f, 210f, 65f, 0.85f, 22f)
        clips[SfxType.SCOUT_SHOT] = synthGunshot(0.36f, 195f, 44f, 1.02f, 14f)
        clips[SfxType.AWP_SHOT] = synthGunshot(0.55f, 125f, 28f, 1.15f, 9f)
        clips[SfxType.SHOTGUN_SHOT] = synthGunshot(0.35f, 140f, 36f, 1.05f, 13f)
        clips[SfxType.KNIFE_SLASH] = synthWhoosh(0.14f)
        clips[SfxType.RELOAD] = synthClickSequence(floatArrayOf(0.02f, 0.18f), floatArrayOf(780f, 520f))
        clips[SfxType.DRY_FIRE] = synthClickSequence(floatArrayOf(0.01f), floatArrayOf(1150f))
        clips[SfxType.BUY_ITEM] = synthChime(floatArrayOf(980f, 1320f), 0.18f)
        clips[SfxType.HEADSHOT] = synthHeadshot()
        clips[SfxType.HIT_BODY] = synthGunshot(0.07f, 130f, 60f, 0.4f, 42f)
        clips[SfxType.EXPLOSION] = synthExplosion(0.70f)
        clips[SfxType.SMOKE_HISS] = synthSmokeHiss(1.15f)
        clips[SfxType.GRENADE_BOUNCE] = synthClickSequence(floatArrayOf(0.0f), floatArrayOf(640f))
        clips[SfxType.FOOTSTEP] = synthGunshot(0.06f, 95f, 40f, 0.22f, 48f)
        clips[SfxType.ROUND_START] = synthChime(floatArrayOf(523f, 659f, 784f), 0.34f)
        clips[SfxType.ROUND_WIN] = synthChime(floatArrayOf(587f, 784f, 987f, 1175f), 0.50f)
        clips[SfxType.HOSTAGE_RESCUE] = synthChime(floatArrayOf(659f, 880f, 1046f), 0.38f)
        clips[SfxType.OPERA_ARIA] = synthOperaAria()
    }

    private fun synthGunshot(
        durationSec: Float,
        startFreq: Float,
        endFreq: Float,
        punch: Float,
        decayRate: Float
    ): ShortArray {
        val count = (sampleRate * durationSec).toInt()
        val out = ShortArray(count)
        var phase = 0.0
        val rnd = Random(startFreq.toInt())
        for (i in 0 until count) {
            val t = i.toFloat() / sampleRate
            val env = exp(-decayRate * t)
            val freq = endFreq + (startFreq - endFreq) * exp(-32f * t)
            phase += 2.0 * PI * freq / sampleRate
            val body = sin(phase).toFloat()
            val noise = (rnd.nextFloat() * 2f - 1f) * exp(-18f * t)
            val sample = (body * 0.55f + noise * 0.65f) * env * punch
            out[i] = (sample.coerceIn(-1f, 1f) * 28000f).toInt().toShort()
        }
        return out
    }

    private fun synthExplosion(durationSec: Float): ShortArray {
        val count = (sampleRate * durationSec).toInt()
        val out = ShortArray(count)
        val rnd = Random(991)
        var lp = 0f
        for (i in 0 until count) {
            val t = i.toFloat() / sampleRate
            val env = exp(-4.8f * t)
            val raw = rnd.nextFloat() * 2f - 1f
            lp = lp * 0.86f + raw * 0.14f
            val sub = sin(2.0 * PI * 46.0 * t).toFloat() * exp(-6f * t)
            val sample = (lp * 1.6f + sub * 0.7f) * env
            out[i] = (sample.coerceIn(-1f, 1f) * 30000f).toInt().toShort()
        }
        return out
    }

    private fun synthSmokeHiss(durationSec: Float): ShortArray {
        val count = (sampleRate * durationSec).toInt()
        val out = ShortArray(count)
        val rnd = Random(443)
        var prev = 0f
        for (i in 0 until count) {
            val t = i.toFloat() / sampleRate
            val attack = (t / 0.08f).coerceIn(0f, 1f)
            val env = attack * exp(-1.9f * t)
            val raw = rnd.nextFloat() * 2f - 1f
            // High-pass filtered hiss for pressurized smoke canister discharge
            val hp = raw - prev * 0.78f
            prev = raw
            val pop = sin(2.0 * PI * 190.0 * t).toFloat() * exp(-42f * t) * 0.45f
            val sample = (hp * 0.62f + pop) * env
            out[i] = (sample.coerceIn(-1f, 1f) * 24000f).toInt().toShort()
        }
        return out
    }

    private fun synthWhoosh(durationSec: Float): ShortArray {
        val count = (sampleRate * durationSec).toInt()
        val out = ShortArray(count)
        val rnd = Random(77)
        var lp = 0f
        for (i in 0 until count) {
            val t = i.toFloat() / sampleRate
            val env = sin(PI * (i.toDouble() / count)).toFloat()
            val raw = rnd.nextFloat() * 2f - 1f
            lp = lp * 0.65f + raw * 0.35f
            out[i] = (lp * env * 18000f).toInt().toShort()
        }
        return out
    }

    private fun synthHeadshot(): ShortArray {
        val count = (sampleRate * 0.16f).toInt()
        val out = ShortArray(count)
        val rnd = Random(313)
        for (i in 0 until count) {
            val t = i.toFloat() / sampleRate
            val env = exp(-22f * t)
            val ping = sin(2.0 * PI * 1420.0 * t).toFloat() + 0.5f * sin(2.0 * PI * 2120.0 * t).toFloat()
            val crunch = (rnd.nextFloat() * 2f - 1f) * exp(-40f * t)
            val s = (ping * 0.45f + crunch * 0.6f) * env
            out[i] = (s.coerceIn(-1f, 1f) * 26000f).toInt().toShort()
        }
        return out
    }

    private fun synthClickSequence(offsets: FloatArray, freqs: FloatArray): ShortArray {
        val totalSec = (offsets.lastOrNull() ?: 0.1f) + 0.08f
        val count = (sampleRate * totalSec).toInt()
        val out = ShortArray(count)
        for (k in offsets.indices) {
            val startIdx = (offsets[k] * sampleRate).toInt()
            val len = (0.045f * sampleRate).toInt()
            for (i in 0 until len) {
                val idx = startIdx + i
                if (idx >= count) break
                val t = i.toFloat() / sampleRate
                val env = exp(-75f * t)
                val v = sin(2.0 * PI * freqs[k] * t).toFloat() * env * 20000f
                out[idx] = (out[idx] + v.toInt()).coerceIn(-32767, 32767).toShort()
            }
        }
        return out
    }

    private fun synthChime(freqs: FloatArray, durationSec: Float): ShortArray {
        val count = (sampleRate * durationSec).toInt()
        val out = ShortArray(count)
        val step = count / freqs.size.coerceAtLeast(1)
        for (k in freqs.indices) {
            val start = k * step
            for (i in 0 until (count - start)) {
                val t = i.toFloat() / sampleRate
                val env = exp(-10f * t)
                val v = sin(2.0 * PI * freqs[k] * t).toFloat() * env * 13000f
                out[start + i] = (out[start + i] + v.toInt()).coerceIn(-32767, 32767).toShort()
            }
        }
        return out
    }

    private fun synthOperaAria(): ShortArray {
        // Warm vintage Italian bel-canto vocal phrase with subtle vibrato & radio bandpass feel
        val notes = floatArrayOf(392.0f, 440.0f, 493.88f, 523.25f, 587.33f, 523.25f, 440.0f, 392.0f)
        val noteDur = 0.42f
        val totalSamples = (sampleRate * notes.size * noteDur).toInt()
        val out = ShortArray(totalSamples)
        var phase = 0.0
        for (i in 0 until totalSamples) {
            val t = i.toFloat() / sampleRate
            val idx = (t / noteDur).toInt().coerceIn(0, notes.lastIndex)
            val localT = t - idx * noteDur
            val vibrato = 1.0 + 0.012 * sin(2.0 * PI * 5.6 * t)
            val freq = notes[idx] * vibrato
            phase += 2.0 * PI * freq / sampleRate
            val env = sin((localT / noteDur).coerceIn(0f, 1f) * PI).toFloat()
            val tone = (sin(phase) * 0.65 + sin(phase * 2.0) * 0.25 + sin(phase * 3.0) * 0.10).toFloat()
            out[i] = (tone * env * 9500f).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }
}
