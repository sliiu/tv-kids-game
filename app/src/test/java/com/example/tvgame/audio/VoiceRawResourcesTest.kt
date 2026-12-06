package com.example.tvgame.audio

import com.example.tvgame.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class VoiceRawResourcesTest {
    @Test
    fun mapsEveryVoiceCueForZhAndEn() {
        val names = VoiceRawResources.allNames()
        VoiceCue.entries.forEach { cue ->
            assertTrue("missing zh_${cue.rawKey}", "zh_${cue.rawKey}" in names)
            assertTrue("missing en_${cue.rawKey}", "en_${cue.rawKey}" in names)
        }
        assertTrue("instrument_drum" in names)
        assertTrue("instrument_piano" in names)
        assertTrue("instrument_bell" in names)
    }

    @Test
    fun staticIdsMatchGeneratedR() {
        assertEquals(R.raw.zh_home_welcome, VoiceRawResources.id("zh_home_welcome"))
        assertEquals(R.raw.en_home_welcome, VoiceRawResources.id("en_home_welcome"))
        assertEquals(R.raw.instrument_drum, VoiceRawResources.id("instrument_drum"))
        assertEquals(0, VoiceRawResources.id("missing_cue"))
        assertNotEquals(0, VoiceRawResources.id("zh_feedback_great"))
    }
}
