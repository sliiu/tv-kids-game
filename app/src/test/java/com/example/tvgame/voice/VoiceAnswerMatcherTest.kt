package com.example.tvgame.voice

import com.example.tvgame.i18n.AppLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VoiceAnswerMatcherTest {
    private fun match(
        raw: String,
        count: Int = 3,
        language: AppLanguage = AppLanguage.ZH,
        aliases: List<List<String>> = emptyList(),
        allowWeak: Boolean = true
    ): Int? = VoiceAnswerMatcher.match(raw, count, language, aliases, allowWeak)

    @Test
    fun ordinalChinese() {
        assertEquals(0, match("第一个"))
        assertEquals(1, match("第二个"))
        assertEquals(2, match("第三个"))
        assertEquals(0, match("第一"))
        assertEquals(1, match("第二"))
    }

    @Test
    fun positionChinese() {
        assertEquals(0, match("左边"))
        assertEquals(1, match("中间"))
        assertEquals(2, match("右边"))
        assertEquals(0, match("左"))
        assertEquals(2, match("右"))
    }

    @Test
    fun twoOptionsUseLeftAndRight() {
        assertEquals(0, match("左边", count = 2))
        assertEquals(1, match("右边", count = 2))
        assertEquals(0, match("第一个", count = 2))
        assertEquals(1, match("第二个", count = 2))
        assertNull(match("中间", count = 2))
        assertNull(match("第三个", count = 2))
    }

    @Test
    fun fillersAndAsrNoise() {
        assertEquals(0, match("我选左边"))
        assertEquals(2, match("嗯，那个右边"))
        assertEquals(0, match("地一个"))
        assertEquals(0, match("做边"))
        assertEquals(2, match("又边"))
        assertEquals(0, match("第1个"))
        assertEquals(1, match("第2个"))
        assertEquals(0, match("左邊"))
        assertEquals(0, match("我要选第一个那个"))
    }

    @Test
    fun traditionalChineseUsesSameLexicon() {
        assertEquals(0, match("左邊", language = AppLanguage.ZH_TW))
        assertEquals(2, match("右邊", language = AppLanguage.ZH_TW))
        assertEquals(1, match("中間", language = AppLanguage.ZH_TW))
        assertEquals(0, match("第一個", language = AppLanguage.ZH_TW))
    }

    @Test
    fun englishDoesNotAcceptChineseCues() {
        assertEquals(0, match("first", language = AppLanguage.EN))
        assertEquals(1, match("second", language = AppLanguage.EN))
        assertEquals(2, match("the third one", language = AppLanguage.EN))
        assertEquals(0, match("left", language = AppLanguage.EN))
        assertEquals(1, match("middle", language = AppLanguage.EN))
        assertEquals(2, match("right", language = AppLanguage.EN))
        assertEquals(0, match("I choose the left one", language = AppLanguage.EN))
        assertNull(match("左边", language = AppLanguage.EN))
        assertNull(match("第一个", language = AppLanguage.EN))
    }

    @Test
    fun otherUiLanguagesStayOnTheirPhrases() {
        assertEquals(0, match("ひだり", language = AppLanguage.JA))
        assertEquals(2, match("みぎ", language = AppLanguage.JA))
        assertNull(match("left", language = AppLanguage.JA))
        assertEquals(0, match("왼쪽", language = AppLanguage.KO))
        assertEquals(2, match("오른쪽", language = AppLanguage.KO))
        assertEquals(0, match("izquierda", language = AppLanguage.ES))
        assertEquals(2, match("droite", language = AppLanguage.FR))
        assertEquals(0, match("bên trái", language = AppLanguage.VI))
        assertEquals(2, match("direita", language = AppLanguage.PT))
    }

    @Test
    fun aliasesBeatBareNumbersAndSkipOrdinalSubstring() {
        val fruit = listOf(
            listOf("红色的苹果", "苹果", "红色"),
            listOf("黄色的香蕉", "香蕉", "黄色"),
            listOf("绿色的梨", "梨", "绿色")
        )
        assertEquals(0, match("苹果", aliases = fruit))
        assertEquals(1, match("我选香蕉", aliases = fruit))
        assertEquals(2, match("第三个", aliases = fruit))
        assertEquals(0, match("左边", aliases = fruit))
    }

    @Test
    fun numberThreeAliasIsNotThird() {
        val numbers = listOf(
            VoiceAnswerMatcher.numericAliases(2, AppLanguage.ZH),
            VoiceAnswerMatcher.numericAliases(3, AppLanguage.ZH),
            VoiceAnswerMatcher.numericAliases(5, AppLanguage.ZH)
        )
        assertEquals(1, match("三个", aliases = numbers))
        assertEquals(1, match("3", aliases = numbers))
        assertEquals(2, match("第三个", aliases = numbers))
        assertEquals(0, match("两个", aliases = numbers))
        assertEquals(
            1,
            match(
                "three",
                language = AppLanguage.EN,
                aliases = listOf(
                    VoiceAnswerMatcher.numericAliases(2, AppLanguage.EN),
                    VoiceAnswerMatcher.numericAliases(3, AppLanguage.EN),
                    VoiceAnswerMatcher.numericAliases(5, AppLanguage.EN)
                )
            )
        )
    }

    @Test
    fun weakBareTokensOnlyWhenFinal() {
        assertEquals(0, match("一", allowWeak = true))
        assertNull(match("一", allowWeak = false))
        assertEquals(2, match("3", allowWeak = true))
        assertNull(match("3", allowWeak = false))
        assertEquals(0, match("one", language = AppLanguage.EN, allowWeak = true))
        assertNull(match("one", language = AppLanguage.EN, allowWeak = false))
    }

    @Test
    fun ambiguousColorAliasIsRejected() {
        val reds = listOf(
            listOf("红色苹果", "红色", "苹果"),
            listOf("红色草莓", "红色", "草莓"),
            listOf("黄色香蕉", "黄色", "香蕉")
        )
        assertNull(match("红色", aliases = reds))
        assertEquals(1, match("草莓", aliases = reds))
    }

    @Test
    fun garbageDoesNotSelect() {
        assertNull(match(""))
        assertNull(match("嗯"))
        assertNull(match("今天天气真好"))
        assertNull(match("ok"))
        assertNull(match("专注"))
        assertNull(match("hello", language = AppLanguage.EN))
    }
}
