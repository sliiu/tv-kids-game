package com.example.tvgame.voice

import com.example.tvgame.i18n.AppLanguage
import java.util.Locale

/**
 * Maps a child's spoken answer onto a left-to-right option index,
 * using only the phrases of the currently selected [AppLanguage].
 */
object VoiceAnswerMatcher {
    fun match(
        raw: String,
        optionCount: Int,
        language: AppLanguage,
        aliases: List<List<String>> = emptyList(),
        allowWeak: Boolean = true
    ): Int? {
        if (optionCount < 2) return null
        val pack = VoiceLexicon.forLanguage(language)
        val remaining = pack.stripFillers(pack.soften(normalize(raw, language)))
        if (remaining.isEmpty()) return null

        val positional = matchPositional(remaining, optionCount, pack)
        val aliasHit = matchAliases(remaining, optionCount, aliases, pack)

        val scored = buildList {
            if (positional != null) add(positional)
            if (aliasHit != null) add(aliasHit)
            if (allowWeak) {
                matchWeakBareToken(remaining, optionCount, pack)?.let { add(it) }
            }
        }
        if (scored.isEmpty()) return null
        val best = scored.maxBy { it.score }
        val rival = scored.filter { it.index != best.index }.maxByOrNull { it.score }
        if (rival != null && best.score - rival.score < 15) return null
        return best.index.takeIf { it in 0 until optionCount }
    }

    fun numericAliases(n: Int, language: AppLanguage): List<String> {
        val digit = n.toString()
        if (n !in 0..10) return listOf(digit)
        return (listOf(digit) + VoiceLexicon.forLanguage(language).numberWords(n))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
    }

    internal fun normalize(raw: String, language: AppLanguage): String {
        val compacted = StringBuilder(raw.length)
        for (ch in raw.trim()) {
            val mapped = when {
                ch.isWhitespace() -> continue
                ch in PUNCT -> continue
                ch in '０'..'９' -> ('0' + (ch - '０'))
                language.isChinese -> TRAD_TO_SIMP[ch] ?: ch
                else -> ch
            }
            compacted.append(mapped.lowercaseChar())
        }
        return compacted.toString().lowercase(Locale.ROOT)
    }

    private fun matchPositional(text: String, optionCount: Int, pack: VoiceLexicon): Scored? {
        val cues = pack.positionalCues(optionCount).sortedByDescending { it.phrase.length }
        var best: Scored? = null
        for (cue in cues) {
            if (containsPhrase(text, cue.phrase)) {
                val index = cue.resolve(optionCount) ?: continue
                val score = 80 + cue.phrase.length.coerceAtMost(12) * 2
                if (best == null || score > best.score) {
                    best = Scored(index, score)
                }
            }
        }
        return best
    }

    private fun matchAliases(
        text: String,
        optionCount: Int,
        aliases: List<List<String>>,
        pack: VoiceLexicon
    ): Scored? {
        var best: Scored? = null
        var second = 0
        for (index in 0 until optionCount) {
            val optionAliases = aliases.getOrNull(index).orEmpty()
            var optionBest = 0
            for (alias in optionAliases) {
                val needle = pack.soften(normalize(alias, pack.language))
                if (needle.isEmpty()) continue
                val hit = when {
                    text == needle -> 70 + needle.length.coerceAtMost(16)
                    needle.length >= 2 && containsAlias(text, needle) ->
                        55 + needle.length.coerceAtMost(16)
                    needle.length == 1 && (text == needle || text == needle + pack.unitSuffix) -> 58
                    else -> 0
                }
                if (hit > optionBest) optionBest = hit
            }
            if (optionBest <= 0) continue
            when {
                best == null || optionBest > best.score -> {
                    second = best?.score ?: 0
                    best = Scored(index, optionBest)
                }
                optionBest == best.score -> second = optionBest
                optionBest > second -> second = optionBest
            }
        }
        if (best != null && best.score - second < 15) return null
        return best
    }

    private fun matchWeakBareToken(text: String, optionCount: Int, pack: VoiceLexicon): Scored? {
        val index = pack.bareOrdinals[text] ?: UNIVERSAL_DIGIT_ORDINAL[text] ?: return null
        if (index !in 0 until optionCount) return null
        return Scored(index, 50)
    }

    private fun containsPhrase(text: String, phrase: String): Boolean {
        if (phrase.isEmpty()) return false
        if (phrase.length == 1) {
            return text == phrase || (text.startsWith(phrase) && text.length <= 2)
        }
        return text.contains(phrase)
    }

    private fun containsAlias(text: String, alias: String): Boolean {
        var from = 0
        while (from <= text.length - alias.length) {
            val at = text.indexOf(alias, from)
            if (at < 0) return false
            val before = if (at > 0) text[at - 1] else null
            if (before != '第') return true
            from = at + 1
        }
        return false
    }

    private data class Scored(val index: Int, val score: Int)

    private val AppLanguage.isChinese: Boolean
        get() = this == AppLanguage.ZH || this == AppLanguage.ZH_TW

    private val UNIVERSAL_DIGIT_ORDINAL = mapOf(
        "1" to 0, "2" to 1, "3" to 2, "4" to 3, "5" to 4
    )

    private val PUNCT = setOf(
        ',', '.', '!', '?', ';', ':', '"', '\'', '`', '~',
        '，', '。', '！', '？', '、', '；', '：', '“', '”', '‘', '’',
        '…', '—', '-', '_', '/', '\\', '|', '(', ')', '[', ']', '{', '}',
        '（', '）', '【', '】', '《', '》', '·', '•'
    )

    private val TRAD_TO_SIMP = mapOf(
        '邊' to '边',
        '個' to '个',
        '間' to '间',
        '東' to '东',
        '這' to '这',
        '麼' to '么',
        '選' to '选',
        '裡' to '里',
        '兩' to '两',
        '貳' to '贰',
        '參' to '叁',
        '第' to '第'
    )
}

private data class PositionalCue(
    val phrase: String,
    val resolve: (Int) -> Int?
)

private class VoiceLexicon(
    val language: AppLanguage,
    val left: List<String>,
    val right: List<String>,
    val middle: List<String>,
    val ordinals: List<List<String>>,
    val fillers: List<String>,
    val replacements: List<Pair<String, String>>,
    val bareOrdinals: Map<String, Int>,
    val unitSuffix: String,
    private val numbers: List<List<String>>
) {
    fun numberWords(n: Int): List<String> = numbers.getOrNull(n).orEmpty()

    fun soften(text: String): String {
        var s = text
        replacements.forEach { (from, to) ->
            if (s.contains(from)) s = s.replace(from, to)
        }
        return s
    }

    fun stripFillers(text: String): String {
        var s = text
        var changed = true
        while (changed && s.isNotEmpty()) {
            changed = false
            for (filler in fillers) {
                if (s.startsWith(filler)) {
                    s = s.substring(filler.length)
                    changed = true
                    break
                }
            }
        }
        return s
    }

    fun positionalCues(optionCount: Int): List<PositionalCue> {
        val last = optionCount - 1
        val middleIndex = if (optionCount % 2 == 1) optionCount / 2 else null
        return buildList {
            addAll(left.map { PositionalCue(it) { 0 } })
            addAll(right.map { PositionalCue(it) { last } })
            if (middleIndex != null) {
                addAll(middle.map { PositionalCue(it) { middleIndex } })
            }
            ordinals.forEachIndexed { idx, phrases ->
                if (idx < optionCount) {
                    addAll(phrases.map { PositionalCue(it) { idx } })
                }
            }
        }
    }

    companion object {
        fun forLanguage(language: AppLanguage): VoiceLexicon = when (language) {
            AppLanguage.ZH, AppLanguage.ZH_TW -> ZH
            AppLanguage.EN -> EN
            AppLanguage.JA -> JA
            AppLanguage.KO -> KO
            AppLanguage.ES -> ES
            AppLanguage.FR -> FR
            AppLanguage.VI -> VI
            AppLanguage.PT -> PT
        }

        private val ZH = VoiceLexicon(
            language = AppLanguage.ZH,
            left = listOf("左边", "左面", "左手", "左侧", "左"),
            right = listOf("右边", "右面", "右手", "右侧", "右"),
            middle = listOf("中间", "当中", "中央", "中"),
            ordinals = listOf(
                listOf("第一个", "第一", "一号", "壹个"),
                listOf("第二个", "第二", "二号"),
                listOf("第三个", "第三", "三号"),
                listOf("第四个", "第四", "四号"),
                listOf("第五个", "第五", "五号")
            ),
            fillers = listOf(
                "答案是", "应该是", "好像是", "我要选", "我想选", "我选", "我要", "我想",
                "那就", "那么", "那个", "这个", "就是", "选", "是", "嗯", "啊", "呃", "请", "答"
            ),
            replacements = listOf(
                "第1个" to "第一个",
                "第2个" to "第二个",
                "第3个" to "第三个",
                "第4个" to "第四个",
                "第5个" to "第五个",
                "地一个" to "第一个",
                "低一个" to "第一个",
                "的一个" to "第一个",
                "地1个" to "第一个",
                "第一哥" to "第一个",
                "第1哥" to "第一个",
                "地二个" to "第二个",
                "地三个" to "第三个",
                "第2哥" to "第二个",
                "第3哥" to "第三个",
                "左手边" to "左边",
                "右手边" to "右边",
                "左面" to "左边",
                "右面" to "右边",
                "做边" to "左边",
                "作边" to "左边",
                "坐边" to "左边",
                "又边" to "右边",
                "有边" to "右边",
                "友边" to "右边",
                "钟间" to "中间",
                "中间那个" to "中间",
                "中间的" to "中间",
                "最左边" to "左边",
                "最右边" to "右边"
            ),
            bareOrdinals = mapOf(
                "一" to 0, "壹" to 0,
                "二" to 1, "两" to 1, "俩" to 1, "贰" to 1,
                "三" to 2, "叁" to 2,
                "四" to 3,
                "五" to 4
            ),
            unitSuffix = "个",
            numbers = listOf(
                listOf("零"),
                listOf("一", "壹", "一个", "1个"),
                listOf("二", "两", "俩", "两个", "2个"),
                listOf("三", "叁", "三个", "3个"),
                listOf("四", "四个", "4个"),
                listOf("五", "五个", "5个"),
                listOf("六", "六个", "6个"),
                listOf("七", "七个", "7个"),
                listOf("八", "八个", "8个"),
                listOf("九", "九个", "9个"),
                listOf("十", "十个", "10个")
            )
        )

        private val EN = VoiceLexicon(
            language = AppLanguage.EN,
            left = listOf("left", "leftside"),
            right = listOf("right", "rightside"),
            middle = listOf("middle", "center", "centre"),
            ordinals = listOf(
                listOf("first", "numberone", "no1", "1st"),
                listOf("second", "numbertwo", "no2", "2nd"),
                listOf("third", "numberthree", "no3", "3rd"),
                listOf("fourth", "numberfour", "no4", "4th"),
                listOf("fifth", "numberfive", "no5", "5th")
            ),
            fillers = listOf(
                "ithinkits", "ithink", "ichoose", "ipick", "iselect", "itis", "its",
                "theansweris", "answeris", "please", "um", "uh", "the"
            ),
            replacements = listOf(
                "theleft" to "left",
                "theright" to "right",
                "themiddle" to "middle",
                "thecenter" to "center",
                "thefirst" to "first",
                "thesecond" to "second",
                "thethird" to "third",
                "leftone" to "left",
                "rightone" to "right",
                "middleone" to "middle",
                "firstone" to "first",
                "secondone" to "second",
                "thirdone" to "third",
                "no.1" to "first",
                "no.2" to "second",
                "no.3" to "third"
            ),
            bareOrdinals = mapOf(
                "one" to 0,
                "two" to 1,
                "three" to 2,
                "four" to 3,
                "five" to 4
            ),
            unitSuffix = "",
            numbers = listOf(
                listOf("zero"),
                listOf("one"),
                listOf("two"),
                listOf("three"),
                listOf("four"),
                listOf("five"),
                listOf("six"),
                listOf("seven"),
                listOf("eight"),
                listOf("nine"),
                listOf("ten")
            )
        )

        private val JA = VoiceLexicon(
            language = AppLanguage.JA,
            left = listOf("ひだり", "左"),
            right = listOf("みぎ", "右"),
            middle = listOf("まんなか", "なか", "中央"),
            ordinals = listOf(
                listOf("ひとつめ", "いちばん", "一番", "第一"),
                listOf("ふたつめ", "にばん", "二番", "第二"),
                listOf("みっつめ", "さんばん", "三番", "第三"),
                listOf("よっつめ", "四番", "第四"),
                listOf("いつつめ", "五番", "第五")
            ),
            fillers = listOf("えっと", "あの", "わたしは", "ぼくは", "えらぶ", "これが"),
            replacements = emptyList(),
            bareOrdinals = mapOf(
                "いち" to 0, "ひと" to 0,
                "に" to 1, "ふた" to 1,
                "さん" to 2
            ),
            unitSuffix = "つ",
            numbers = listOf(
                listOf("ゼロ"),
                listOf("いち", "ひとつ"),
                listOf("に", "ふたつ"),
                listOf("さん", "みっつ"),
                listOf("よん", "よっつ"),
                listOf("ご", "いつつ"),
                listOf("ろく"),
                listOf("なな"),
                listOf("はち"),
                listOf("きゅう"),
                listOf("じゅう")
            )
        )

        private val KO = VoiceLexicon(
            language = AppLanguage.KO,
            left = listOf("왼쪽", "왼편"),
            right = listOf("오른쪽", "오른편"),
            middle = listOf("가운데", "중간"),
            ordinals = listOf(
                listOf("첫번째", "첫째", "일번"),
                listOf("두번째", "둘째", "이번"),
                listOf("세번째", "셋째", "삼번"),
                listOf("네번째", "넷째"),
                listOf("다섯번째", "다섯째")
            ),
            fillers = listOf("음", "그", "나는", "저요", "이거"),
            replacements = emptyList(),
            bareOrdinals = mapOf(
                "하나" to 0, "일" to 0,
                "둘" to 1, "이" to 1,
                "셋" to 2, "삼" to 2
            ),
            unitSuffix = "개",
            numbers = listOf(
                listOf("영"),
                listOf("하나", "일"),
                listOf("둘", "이"),
                listOf("셋", "삼"),
                listOf("넷"),
                listOf("다섯"),
                listOf("여섯"),
                listOf("일곱"),
                listOf("여덟"),
                listOf("아홉"),
                listOf("열")
            )
        )

        private val ES = VoiceLexicon(
            language = AppLanguage.ES,
            left = listOf("izquierda", "izquierdo"),
            right = listOf("derecha", "derecho"),
            middle = listOf("medio", "centro", "enmedio"),
            ordinals = listOf(
                listOf("primero", "primera", "primer"),
                listOf("segundo", "segunda"),
                listOf("tercero", "tercera"),
                listOf("cuarto", "cuarta"),
                listOf("quinto", "quinta")
            ),
            fillers = listOf("elijo", "escojo", "es", "la", "el", "pues"),
            replacements = emptyList(),
            bareOrdinals = mapOf(
                "uno" to 0,
                "dos" to 1,
                "tres" to 2
            ),
            unitSuffix = "",
            numbers = listOf(
                listOf("cero"),
                listOf("uno", "una"),
                listOf("dos"),
                listOf("tres"),
                listOf("cuatro"),
                listOf("cinco"),
                listOf("seis"),
                listOf("siete"),
                listOf("ocho"),
                listOf("nueve"),
                listOf("diez")
            )
        )

        private val FR = VoiceLexicon(
            language = AppLanguage.FR,
            left = listOf("gauche"),
            right = listOf("droite", "droit"),
            middle = listOf("milieu", "centre"),
            ordinals = listOf(
                listOf("premier", "première", "premiere"),
                listOf("deuxième", "deuxieme", "second"),
                listOf("troisième", "troisieme"),
                listOf("quatrième", "quatrieme"),
                listOf("cinquième", "cinquieme")
            ),
            fillers = listOf("jechoisis", "cest", "c'est", "le", "la"),
            replacements = listOf("àgauche" to "gauche", "àdroite" to "droite"),
            bareOrdinals = mapOf(
                "un" to 0, "une" to 0,
                "deux" to 1,
                "trois" to 2
            ),
            unitSuffix = "",
            numbers = listOf(
                listOf("zéro", "zero"),
                listOf("un", "une"),
                listOf("deux"),
                listOf("trois"),
                listOf("quatre"),
                listOf("cinq"),
                listOf("six"),
                listOf("sept"),
                listOf("huit"),
                listOf("neuf"),
                listOf("dix")
            )
        )

        private val VI = VoiceLexicon(
            language = AppLanguage.VI,
            left = listOf("bêntrái", "bentrai", "trái", "trai"),
            right = listOf("bênphải", "benphai", "phải", "phai"),
            middle = listOf("ởgiữa", "ogiua", "giữa", "giua"),
            ordinals = listOf(
                listOf("thứnhất", "thunhat", "thứ1"),
                listOf("thứhai", "thuhai", "thứ2"),
                listOf("thứba", "thuba", "thứ3"),
                listOf("thứtư", "thutu", "thứ4"),
                listOf("thứnăm", "thunam", "thứ5")
            ),
            fillers = listOf("tôichọn", "toichon", "là", "la"),
            replacements = emptyList(),
            bareOrdinals = mapOf(
                "một" to 0, "mot" to 0,
                "hai" to 1,
                "ba" to 2
            ),
            unitSuffix = "",
            numbers = listOf(
                listOf("không"),
                listOf("một", "mot"),
                listOf("hai"),
                listOf("ba"),
                listOf("bốn", "bon"),
                listOf("năm", "nam"),
                listOf("sáu", "sau"),
                listOf("bảy", "bay"),
                listOf("tám", "tam"),
                listOf("chín", "chin"),
                listOf("mười", "muoi")
            )
        )

        private val PT = VoiceLexicon(
            language = AppLanguage.PT,
            left = listOf("esquerda"),
            right = listOf("direita"),
            middle = listOf("meio", "centro"),
            ordinals = listOf(
                listOf("primeiro", "primeira"),
                listOf("segundo", "segunda"),
                listOf("terceiro", "terceira"),
                listOf("quarto", "quarta"),
                listOf("quinto", "quinta")
            ),
            fillers = listOf("euescolho", "é", "e", "o", "a"),
            replacements = emptyList(),
            bareOrdinals = mapOf(
                "um" to 0, "uma" to 0,
                "dois" to 1, "duas" to 1,
                "três" to 2, "tres" to 2
            ),
            unitSuffix = "",
            numbers = listOf(
                listOf("zero"),
                listOf("um", "uma"),
                listOf("dois", "duas"),
                listOf("três", "tres"),
                listOf("quatro"),
                listOf("cinco"),
                listOf("seis"),
                listOf("sete"),
                listOf("oito"),
                listOf("nove"),
                listOf("dez")
            )
        )
    }
}
