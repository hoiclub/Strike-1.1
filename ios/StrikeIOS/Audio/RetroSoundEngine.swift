import AVFoundation
import Foundation

enum SfxType: Int, CaseIterable {
    case pistolShot = 0
    case silencedShot = 1
    case deagleShot = 2
    case smgShot = 3
    case rifleAkShot = 4
    case rifleM4Shot = 5
    case scoutShot = 6
    case awpShot = 7
    case shotgunShot = 8
    case knifeSlash = 9
    case reload = 10
    case dryFire = 11
    case buyItem = 12
    case headshot = 13
    case hitBody = 14
    case explosion = 15
    case smokeHiss = 16
    case grenadeBounce = 17
    case footstep = 18
    case roundStart = 19
    case roundWin = 20
    case hostageRescue = 21
    case operaAria = 22
}

final class RetroSoundEngine {
    var enabled: Bool = true
    var masterVolume: Float = 0.85

    private let engine = AVAudioEngine()
    private var players: [AVAudioPlayerNode] = []
    private var nextPlayerIndex = 0
    private var buffers: [SfxType: AVAudioPCMBuffer] = [:]
    private let sampleRate: Double = 22050
    private let format: AVAudioFormat

    init() {
        self.format = AVAudioFormat(standardFormatWithSampleRate: sampleRate, channels: 1)!
        for _ in 0..<12 {
            let node = AVAudioPlayerNode()
            engine.attach(node)
            engine.connect(node, to: engine.mainMixerNode, format: format)
            players.append(node)
        }
        generateClips()
    }

    func start() {
        try? AVAudioSession.sharedInstance().setCategory(.ambient, mode: .default, options: [.mixWithOthers])
        try? AVAudioSession.sharedInstance().setActive(true)
        if !engine.isRunning {
            try? engine.start()
        }
    }

    func playWeaponShot(_ weapon: WeaponType, silenced: Bool, volume: Float = 0.9) {
        if silenced {
            play(.silencedShot, volume: volume)
            return
        }
        switch weapon {
        case .knife: play(.knifeSlash, volume: volume)
        case .deagle: play(.deagleShot, volume: volume)
        case .m3Shotgun, .xm1014: play(.shotgunShot, volume: volume)
        case .tmp, .mac10, .mp5Navy, .ump45, .p90: play(.smgShot, volume: volume)
        case .ak47, .galil, .m249: play(.rifleAkShot, volume: volume)
        case .m4a1, .famas, .sg552, .aug: play(.rifleM4Shot, volume: volume)
        case .scout: play(.scoutShot, volume: volume)
        case .awp: play(.awpShot, volume: volume)
        case .heGrenade, .smokeGrenade: play(.knifeSlash, volume: volume * 0.6)
        default: play(.pistolShot, volume: volume)
        }
    }

    func play(_ type: SfxType, volume: Float = 0.85) {
        guard enabled, let buf = buffers[type] else { return }
        if !engine.isRunning {
            try? engine.start()
        }
        let node = players[nextPlayerIndex]
        nextPlayerIndex = (nextPlayerIndex + 1) % players.count
        node.stop()
        node.volume = min(max(volume * masterVolume, 0), 1)
        node.scheduleBuffer(buf, at: nil, options: .interrupts, completionHandler: nil)
        node.play()
    }

    private func generateClips() {
        buffers[.pistolShot] = makeNoiseSweep(duration: 0.14, freqStart: 520, freqEnd: 110, noiseMix: 0.55)
        buffers[.silencedShot] = makeNoiseSweep(duration: 0.09, freqStart: 900, freqEnd: 340, noiseMix: 0.35)
        buffers[.deagleShot] = makeNoiseSweep(duration: 0.22, freqStart: 420, freqEnd: 75, noiseMix: 0.65)
        buffers[.smgShot] = makeNoiseSweep(duration: 0.09, freqStart: 640, freqEnd: 190, noiseMix: 0.50)
        buffers[.rifleAkShot] = makeNoiseSweep(duration: 0.18, freqStart: 360, freqEnd: 90, noiseMix: 0.60)
        buffers[.rifleM4Shot] = makeNoiseSweep(duration: 0.15, freqStart: 490, freqEnd: 130, noiseMix: 0.50)
        buffers[.scoutShot] = makeNoiseSweep(duration: 0.26, freqStart: 560, freqEnd: 120, noiseMix: 0.58)
        buffers[.awpShot] = makeNoiseSweep(duration: 0.38, freqStart: 280, freqEnd: 52, noiseMix: 0.72)
        buffers[.shotgunShot] = makeNoiseSweep(duration: 0.28, freqStart: 240, freqEnd: 65, noiseMix: 0.78)
        buffers[.knifeSlash] = makeNoiseSweep(duration: 0.10, freqStart: 1200, freqEnd: 320, noiseMix: 0.70)
        buffers[.reload] = makeTone(duration: 0.12, freq: 620, decay: 16)
        buffers[.dryFire] = makeTone(duration: 0.05, freq: 1100, decay: 45)
        buffers[.buyItem] = makeTone(duration: 0.14, freq: 880, decay: 12)
        buffers[.headshot] = makeTone(duration: 0.16, freq: 1480, decay: 14)
        buffers[.hitBody] = makeNoiseSweep(duration: 0.07, freqStart: 300, freqEnd: 90, noiseMix: 0.45)
        buffers[.explosion] = makeNoiseSweep(duration: 0.55, freqStart: 160, freqEnd: 32, noiseMix: 0.85)
        buffers[.smokeHiss] = makeNoiseSweep(duration: 0.45, freqStart: 2000, freqEnd: 1600, noiseMix: 0.92)
        buffers[.grenadeBounce] = makeTone(duration: 0.06, freq: 440, decay: 35)
        buffers[.footstep] = makeNoiseSweep(duration: 0.06, freqStart: 160, freqEnd: 70, noiseMix: 0.65)
        buffers[.roundStart] = makeChord(duration: 0.35, freqs: [440, 554.37, 659.25])
        buffers[.roundWin] = makeChord(duration: 0.48, freqs: [523.25, 659.25, 783.99])
        buffers[.hostageRescue] = makeChord(duration: 0.40, freqs: [587.33, 739.99, 880.0])
        buffers[.operaAria] = makeChord(duration: 0.60, freqs: [392.0, 493.88, 587.33])
    }

    private func makeNoiseSweep(duration: Double, freqStart: Double, freqEnd: Double, noiseMix: Float) -> AVAudioPCMBuffer? {
        let count = Int(sampleRate * duration)
        guard let buf = AVAudioPCMBuffer(pcmFormat: format, frameCapacity: AVAudioFrameCount(count)) else { return nil }
        buf.frameLength = AVAudioFrameCount(count)
        guard let ch = buf.floatChannelData?[0] else { return nil }
        var phase = 0.0
        for i in 0..<count {
            let t = Double(i) / Double(count)
            let env = Float(exp(-t * 6.5))
            let f = freqStart + (freqEnd - freqStart) * t
            phase += 2.0 * .pi * f / sampleRate
            let tone = Float(sin(phase)) * (1.0 - noiseMix)
            let noise = Float.random(in: -1...1) * noiseMix
            ch[i] = (tone + noise) * env * 0.55
        }
        return buf
    }

    private func makeTone(duration: Double, freq: Double, decay: Double) -> AVAudioPCMBuffer? {
        let count = Int(sampleRate * duration)
        guard let buf = AVAudioPCMBuffer(pcmFormat: format, frameCapacity: AVAudioFrameCount(count)) else { return nil }
        buf.frameLength = AVAudioFrameCount(count)
        guard let ch = buf.floatChannelData?[0] else { return nil }
        for i in 0..<count {
            let t = Double(i) / sampleRate
            ch[i] = Float(sin(2.0 * .pi * freq * t) * exp(-t * decay)) * 0.45
        }
        return buf
    }

    private func makeChord(duration: Double, freqs: [Double]) -> AVAudioPCMBuffer? {
        let count = Int(sampleRate * duration)
        guard let buf = AVAudioPCMBuffer(pcmFormat: format, frameCapacity: AVAudioFrameCount(count)) else { return nil }
        buf.frameLength = AVAudioFrameCount(count)
        guard let ch = buf.floatChannelData?[0] else { return nil }
        for i in 0..<count {
            let t = Double(i) / sampleRate
            let env = Float(exp(-t * 4.5))
            var sum: Double = 0
            for f in freqs { sum += sin(2.0 * .pi * f * t) }
            ch[i] = Float(sum / Double(freqs.count)) * env * 0.45
        }
        return buf
    }
}
