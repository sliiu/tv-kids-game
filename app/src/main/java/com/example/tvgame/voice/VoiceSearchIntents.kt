package com.example.tvgame.voice

import android.app.SearchManager
import android.content.Intent

object VoiceSearchIntents {
    fun extractQuery(intent: Intent?): String? {
        if (intent == null) return null
        val action = intent.action ?: return null
        if (action != Intent.ACTION_SEARCH &&
            action != Intent.ACTION_WEB_SEARCH &&
            action != Intent.ACTION_VOICE_COMMAND
        ) {
            return extraQuery(intent)
        }
        return extraQuery(intent)
    }

    private fun extraQuery(intent: Intent): String? {
        val keys = listOf(
            SearchManager.QUERY,
            Intent.EXTRA_TEXT,
            "query",
            "voice_query",
            "android.intent.extra.VOICE_QUERY"
        )
        for (key in keys) {
            val value = intent.getStringExtra(key)?.trim()
            if (!value.isNullOrEmpty()) return value
        }
        return null
    }
}
