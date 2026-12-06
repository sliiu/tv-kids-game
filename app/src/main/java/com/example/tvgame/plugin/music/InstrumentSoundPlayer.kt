package com.example.tvgame.plugin.music

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.SoundPool
import android.os.Build
import com.example.tvgame.audio.VoiceRawResources
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * 音乐岛乐器试听：优先 `res/raw/instrument_<drum|piano|bell>.ogg`（或 .mp3），
 * 无文件时用预缓存的短时 PCM 合成播放，并兼容 Android 5.0 (API 21+) 的 AudioTrack 构造方式。
 */
class InstrumentSoundPlayer(context: Context) {
    private val appContext = context.applicationContext

    private val soundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(3)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
        )
        .build()

    private val loaded = mutableMapOf<InstrumentType, Int>()
    private val ready = mutableSetOf<Int>()
    private var pendingType: InstrumentType? = null
    private var activeSynthJob: Job? = null

    init {
        soundPool.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0) {
                ready.add(sampleId)
                if (pendingType != null) {
                    val type = pendingType
                    pendingType = null
                    val id = type?.let { loaded[it] }
                    if (id == sampleId) soundPool.play(id, 1f, 1f, 1, 0, 1f)
                }
            }
        }
        InstrumentType.entries.forEach { type ->
            val resName = type.rawAssetName
            val mapped = VoiceRawResources.id(resName)
            val resId = if (mapped != 0) {
                mapped
            } else {
                appContext.resources.getIdentifier(resName, "raw", appContext.packageName)
            }
            if (resId != 0) {
                loaded[type] = soundPool.load(appContext, resId, 1)
            }
        }
    }

    fun play(scope: CoroutineScope, type: InstrumentType) {
        val soundId = loaded[type]
        if (soundId != null) {
            if (soundId in ready) {
                soundPool.play(soundId, 1f, 1f, 1, 0, 1f)
                return
            }
            pendingType = type
            return
        }
        activeSynthJob?.cancel()
        activeSynthJob = InstrumentSynth.play(scope, type)
    }

    fun release() {
        activeSynthJob?.cancel()
        activeSynthJob = null
        runCatching { soundPool.release() }
    }
}

private val InstrumentType.rawAssetName: String
    get() = when (this) {
        InstrumentType.DRUM -> "instrument_drum"
        InstrumentType.PIANO -> "instrument_piano"
        InstrumentType.BELL -> "instrument_bell"
    }

private object InstrumentSynth {
    private const val SAMPLE_RATE = 22050

    // 缓存已合成的短时 PCM 样本，避免低性能 TV 盒子每次点击重复做大量三角函数计算
    private val drumSamples: ShortArray by lazy { buildDrumPattern() }
    private val pianoSamples: ShortArray by lazy { buildPianoArpeggio() }
    private val bellSamples: ShortArray by lazy { buildBellRing() }

    fun play(scope: CoroutineScope, type: InstrumentType): Job = scope.launch(Dispatchers.Default) {
        val samples = when (type) {
            InstrumentType.DRUM -> drumSamples
            InstrumentType.PIANO -> pianoSamples
            InstrumentType.BELL -> bellSamples
        }
        playPcmBlocking(samples)
    }

    private fun buildDrumPattern(): ShortArray {
        val hitSamples = (SAMPLE_RATE * 0.14).toInt()
        val gap = (SAMPLE_RATE * 0.11).toInt()
        val total = hitSamples * 3 + gap * 2
        val out = ShortArray(total)
        var offset = 0
        repeat(3) {
            copyHit(out, offset, hitSamples, baseHz = 68.0, noiseMix = 0.55)
            offset += hitSamples + gap
        }
        return out
    }

    private fun buildPianoArpeggio(): ShortArray {
        val noteLen = (SAMPLE_RATE * 0.17).toInt()
        val freqs = doubleArrayOf(523.25, 659.25, 783.99, 1046.5)
        val out = ShortArray(noteLen * freqs.size)
        freqs.forEachIndexed { i, hz ->
            fillTone(
                dest = out,
                offset = i * noteLen,
                length = noteLen,
                frequencyHz = hz,
                harmonic = 0.22,
                decay = 7.5
            )
        }
        return out
    }

    private fun buildBellRing(): ShortArray {
        val length = (SAMPLE_RATE * 0.85).toInt()
        val out = ShortArray(length)
        for (i in 0 until length) {
            val t = i.toDouble() / SAMPLE_RATE
            val env = exp(-3.2 * t)
            val s = sin(2 * PI * 988.0 * t) * 0.72 +
                sin(2 * PI * 1482.0 * t) * 0.28
            out[i] = (s * env * Short.MAX_VALUE * 0.55).toInt().toShort()
        }
        return out
    }

    private fun copyHit(dest: ShortArray, offset: Int, length: Int, baseHz: Double, noiseMix: Double) {
        for (i in 0 until length) {
            val t = i.toDouble() / SAMPLE_RATE
            val env = exp(-18.0 * t)
            val tone = sin(2 * PI * baseHz * t) * (1.0 - noiseMix)
            val noise = (Random.nextDouble(-1.0, 1.0)) * noiseMix
            val s = (tone + noise) * env
            dest[offset + i] = (s * Short.MAX_VALUE * 0.7).toInt().toShort()
        }
    }

    private fun fillTone(
        dest: ShortArray,
        offset: Int,
        length: Int,
        frequencyHz: Double,
        harmonic: Double,
        decay: Double
    ) {
        for (i in 0 until length) {
            val t = i.toDouble() / SAMPLE_RATE
            val env = exp(-decay * t)
            val fundamental = sin(2 * PI * frequencyHz * t)
            val h2 = sin(2 * PI * frequencyHz * 2 * t) * harmonic
            val s = (fundamental + h2) * env
            dest[offset + i] = (s * Short.MAX_VALUE * 0.42).toInt().toShort()
        }
    }

    private suspend fun playPcmBlocking(samples: ShortArray) {
        val minBuf = AudioTrack.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(samples.size * 2)

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()
        val audioFormat = AudioFormat.Builder()
            .setSampleRate(SAMPLE_RATE)
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build()

        val track = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                AudioTrack.Builder()
                    .setAudioAttributes(audioAttributes)
                    .setAudioFormat(audioFormat)
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
            } else {
                AudioTrack(
                    audioAttributes,
                    audioFormat,
                    minBuf,
                    AudioTrack.MODE_STATIC,
                    AudioManager.AUDIO_SESSION_ID_GENERATE
                )
            }
        }.getOrNull() ?: return

        if (track.state != AudioTrack.STATE_INITIALIZED) {
            runCatching { track.release() }
            return
        }

        try {
            track.write(samples, 0, samples.size)
            track.play()
            val durationMs = (samples.size * 1000L) / SAMPLE_RATE + 80L
            delay(durationMs)
        } finally {
            runCatching {
                if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    track.stop()
                }
            }
            runCatching { track.release() }
        }
    }
}
