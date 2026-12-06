package com.example.tvgame.audio

import com.example.tvgame.R

/**
 * Static [R.raw] references for every bundled cue.
 *
 * [KidsAudioManager] looks these up by `<lang>_<key>` at runtime. Resource shrinking
 * would otherwise delete files that are only reached via [android.content.res.Resources.getIdentifier].
 */
object VoiceRawResources {
    private val ids: Map<String, Int> = mapOf(
        "zh_home_welcome" to R.raw.zh_home_welcome,
        "zh_island_color" to R.raw.zh_island_color,
        "zh_island_number" to R.raw.zh_island_number,
        "zh_island_logic" to R.raw.zh_island_logic,
        "zh_island_home" to R.raw.zh_island_home,
        "zh_color_hub_welcome" to R.raw.zh_color_hub_welcome,
        "zh_mix_red_yellow" to R.raw.zh_mix_red_yellow,
        "zh_mix_blue_yellow" to R.raw.zh_mix_blue_yellow,
        "zh_mix_red_blue" to R.raw.zh_mix_red_blue,
        "zh_feedback_great" to R.raw.zh_feedback_great,
        "zh_feedback_retry" to R.raw.zh_feedback_retry,
        "zh_eye_care_sleep" to R.raw.zh_eye_care_sleep,
        "zh_exit_confirm" to R.raw.zh_exit_confirm,
        "en_home_welcome" to R.raw.en_home_welcome,
        "en_island_color" to R.raw.en_island_color,
        "en_island_number" to R.raw.en_island_number,
        "en_island_logic" to R.raw.en_island_logic,
        "en_island_home" to R.raw.en_island_home,
        "en_color_hub_welcome" to R.raw.en_color_hub_welcome,
        "en_mix_red_yellow" to R.raw.en_mix_red_yellow,
        "en_mix_blue_yellow" to R.raw.en_mix_blue_yellow,
        "en_mix_red_blue" to R.raw.en_mix_red_blue,
        "en_feedback_great" to R.raw.en_feedback_great,
        "en_feedback_retry" to R.raw.en_feedback_retry,
        "en_eye_care_sleep" to R.raw.en_eye_care_sleep,
        "en_exit_confirm" to R.raw.en_exit_confirm,
        "instrument_drum" to R.raw.instrument_drum,
        "instrument_piano" to R.raw.instrument_piano,
        "instrument_bell" to R.raw.instrument_bell
    )

    fun id(resourceName: String): Int = ids[resourceName] ?: 0

    fun allNames(): Set<String> = ids.keys
}
