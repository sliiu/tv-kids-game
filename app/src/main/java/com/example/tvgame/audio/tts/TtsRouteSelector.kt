package com.example.tvgame.audio.tts

import android.content.Context
import java.util.Locale

/**
 * Picks the voice-pack URL that answers first. China object storage and GitHub are raced with a
 * small ranged read; proxy mirrors stay as fallbacks and are not raced. The winner is remembered
 * on this TV so the next language pack skips the probe.
 */
class TtsRouteSelector(
    context: Context,
    private val nowMillis: () -> Long = { System.currentTimeMillis() }
) {
    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun order(urls: List<String>): List<String> {
        val distinct = urls.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        if (distinct.size < 2) return distinct
        val remembered = rememberedUrl(distinct)
        val china = distinct.filter { isChinaDirect(it) }
        val github = distinct.filter { isGitHubOrigin(it) }
        val proxies = distinct.filter { !isChinaDirect(it) && !isGitHubOrigin(it) }
        val probe = (china + github).distinct()
        val orderedProbe = if (preferChinaFirst()) probe else probe.reversed()
        val tail = proxies
        val full = (orderedProbe + tail).distinct()
        return if (remembered != null) listOf(remembered) + full.filterNot { it == remembered } else full
    }

    fun probeCandidates(urls: List<String>): List<String> {
        if (rememberedUrl(urls) != null) return emptyList()
        return urls.filter { isChinaDirect(it) || isGitHubOrigin(it) }.distinct()
    }

    fun remember(url: String) {
        prefs.edit()
            .putString(KEY_URL, url)
            .putLong(KEY_AT, nowMillis())
            .apply()
    }

    fun forget() {
        prefs.edit().remove(KEY_URL).remove(KEY_AT).apply()
    }

    private fun rememberedUrl(urls: List<String>): String? {
        val saved = prefs.getString(KEY_URL, null)?.trim().orEmpty()
        if (saved.isBlank() || saved !in urls) return null
        val age = nowMillis() - prefs.getLong(KEY_AT, 0L)
        return if (age in 0..REMEMBER_MS) saved else null
    }

    private fun preferChinaFirst(): Boolean =
        Locale.getDefault().country.equals("CN", ignoreCase = true)

    companion object {
        const val PROBE_BYTES = 32 * 1024
        const val REMEMBER_MS = 7L * 24 * 60 * 60 * 1000
        private const val PREFS = "tv_kids_tts_route"
        private const val KEY_URL = "fast_url"
        private const val KEY_AT = "fast_url_at"

        fun isGitHubOrigin(url: String): Boolean {
            val host = hostOf(url)
            return host == "github.com" || host.endsWith(".github.com")
        }

        fun isChinaDirect(url: String): Boolean {
            val host = hostOf(url)
            if (isGitHubOrigin(url)) return false
            if (host.contains("gh-proxy") || host.contains("ghproxy")) return false
            return host.endsWith(".aliyuncs.com") ||
                host.endsWith(".myqcloud.com") ||
                host.endsWith(".qiniucdn.com") ||
                host.endsWith(".cloudn.com")
        }

        private fun hostOf(url: String): String =
            url.substringAfter("://").substringBefore('/').substringBefore(':').lowercase()
    }
}
