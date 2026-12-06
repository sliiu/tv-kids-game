package com.example.tvgame.audio

/**
 * Narration stack: bundled MP3 → Piper → system TTS.
 * Piper reporting "ready" must not skip TTS if it produced no audio.
 */
enum class SpeechRoute {
    RAW,
    PIPER,
    SYSTEM_TTS,
    SILENT
}

object SpeechRouteSelector {
    fun afterRawAttempt(
        rawPlayed: Boolean,
        piperReady: Boolean,
        fallbackTextBlank: Boolean
    ): SpeechRoute {
        if (rawPlayed) return SpeechRoute.RAW
        if (fallbackTextBlank) return SpeechRoute.SILENT
        if (piperReady) return SpeechRoute.PIPER
        return SpeechRoute.SYSTEM_TTS
    }

    fun afterPiperAttempt(
        producedAudio: Boolean,
        fallbackTextBlank: Boolean
    ): SpeechRoute {
        if (producedAudio) return SpeechRoute.PIPER
        if (fallbackTextBlank) return SpeechRoute.SILENT
        return SpeechRoute.SYSTEM_TTS
    }
}
