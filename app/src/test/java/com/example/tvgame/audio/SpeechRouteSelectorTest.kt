package com.example.tvgame.audio

import org.junit.Assert.assertEquals
import org.junit.Test

class SpeechRouteSelectorTest {
    @Test
    fun rawSuccessStopsTheStack() {
        assertEquals(
            SpeechRoute.RAW,
            SpeechRouteSelector.afterRawAttempt(
                rawPlayed = true,
                piperReady = true,
                fallbackTextBlank = false
            )
        )
    }

    @Test
    fun missingRawUsesPiperWhenThePackLooksReady() {
        assertEquals(
            SpeechRoute.PIPER,
            SpeechRouteSelector.afterRawAttempt(
                rawPlayed = false,
                piperReady = true,
                fallbackTextBlank = false
            )
        )
    }

    @Test
    fun missingRawAndNoPackGoesToSystemTts() {
        assertEquals(
            SpeechRoute.SYSTEM_TTS,
            SpeechRouteSelector.afterRawAttempt(
                rawPlayed = false,
                piperReady = false,
                fallbackTextBlank = false
            )
        )
    }

    @Test
    fun piperEmptyAudioFallsThroughToSystemTts() {
        assertEquals(
            SpeechRoute.SYSTEM_TTS,
            SpeechRouteSelector.afterPiperAttempt(
                producedAudio = false,
                fallbackTextBlank = false
            )
        )
    }

    @Test
    fun piperPcmKeepsPiper() {
        assertEquals(
            SpeechRoute.PIPER,
            SpeechRouteSelector.afterPiperAttempt(
                producedAudio = true,
                fallbackTextBlank = false
            )
        )
    }

    @Test
    fun blankFallbackIsSilent() {
        assertEquals(
            SpeechRoute.SILENT,
            SpeechRouteSelector.afterRawAttempt(
                rawPlayed = false,
                piperReady = true,
                fallbackTextBlank = true
            )
        )
        assertEquals(
            SpeechRoute.SILENT,
            SpeechRouteSelector.afterPiperAttempt(
                producedAudio = false,
                fallbackTextBlank = true
            )
        )
    }
}
