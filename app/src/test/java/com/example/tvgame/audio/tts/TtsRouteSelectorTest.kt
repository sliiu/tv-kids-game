package com.example.tvgame.audio.tts

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class TtsRouteSelectorTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val oss = "https://tv-kids.oss-cn-hangzhou.aliyuncs.com/tts/tts_zh_v1.zip"
    private val github = "https://github.com/sliiu/tv-kids-game/releases/download/tts-packs-v1/tts_zh_v1.zip"
    private val proxy = "https://gh-proxy.com/https://github.com/sliiu/tv-kids-game/releases/download/tts-packs-v1/tts_zh_v1.zip"

    @Before
    fun reset() {
        context.getSharedPreferences("tv_kids_tts_route", Context.MODE_PRIVATE).edit().clear().commit()
        Locale.setDefault(Locale.US)
    }

    @Test
    fun racesChinaAndGitHub_andLeavesProxyAsFallback() {
        val order = TtsRouteSelector(context).order(listOf(proxy, oss, github))
        assertEquals(listOf(github, oss), order.take(2))
        assertEquals(proxy, order.last())
        assertEquals(listOf(github, oss), TtsRouteSelector(context).probeCandidates(order))
    }

    @Test
    fun chinaLocaleStartsTheChinaUrlFirst() {
        Locale.setDefault(Locale.CHINA)
        val order = TtsRouteSelector(context).order(listOf(proxy, github, oss))
        assertEquals(oss, order.first())
        assertEquals(proxy, order.last())
    }

    @Test
    fun rememberedWinnerStaysFirstForSevenDays() {
        var now = 1_000L
        val selector = TtsRouteSelector(context) { now }
        selector.remember(oss)
        val urls = listOf(github, oss, proxy)
        assertEquals(oss, selector.order(urls).first())
        assertTrue(selector.probeCandidates(selector.order(urls)).isEmpty())

        now += TtsRouteSelector.REMEMBER_MS + 1
        assertEquals(github, selector.order(urls).first())
    }

    @Test
    fun failedDownloadForgetsTheWinner() {
        val selector = TtsRouteSelector(context)
        selector.remember(oss)
        selector.forget()
        assertEquals(github, selector.order(listOf(github, oss)).first())
    }
}
