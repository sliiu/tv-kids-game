package com.example.tvgame.game

import com.example.tvgame.ui.components.StorybookSymbolText
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tvgame.audio.KidsAudioManager
import com.example.tvgame.data.StickerId
import com.example.tvgame.i18n.AppLanguage
import com.example.tvgame.i18n.AppStringsProvider
import com.example.tvgame.i18n.LocalizedText
import com.example.tvgame.ui.components.CelebrationConfettiOverlay
import com.example.tvgame.ui.components.GuidedCardPointer
import com.example.tvgame.ui.components.GuidedPointerMode
import com.example.tvgame.ui.components.KidsLevelTopBar
import com.example.tvgame.ui.components.LocalDailySessionContext
import com.example.tvgame.ui.components.MascotPromptBubble
import com.example.tvgame.ui.components.RemoteGuideBar
import com.example.tvgame.ui.components.RotatingSunburst
import com.example.tvgame.ui.components.StickerRewardStage
import com.example.tvgame.ui.components.StorybookTvScaffold
import com.example.tvgame.ui.components.TeachStageStep
import com.example.tvgame.ui.components.TeachStageStrip
import com.example.tvgame.ui.components.ToyFocusCard
import com.example.tvgame.voice.VoiceChoiceGroup
import com.example.tvgame.ui.components.draw3DPinecone
import com.example.tvgame.ui.components.drawClayRoundBlock
import com.example.tvgame.ui.components.drawClaySphere
import com.example.tvgame.ui.components.drawFruitStemAndLeaf
import com.example.tvgame.ui.components.drawPictureBookGroundShadow
import com.example.tvgame.ui.theme.CreamBorder
import com.example.tvgame.ui.theme.CreamCard
import com.example.tvgame.ui.theme.FocusRingGold
import com.example.tvgame.ui.theme.IslandColorMain
import com.example.tvgame.ui.theme.IslandNumberMain
import com.example.tvgame.ui.theme.StarGold
import com.example.tvgame.ui.theme.TextWarmDark
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

enum class Age4NumberLessonMode {
    /** D4：5 与 6 的松果阵（圆阵、骰子阵、双排阵下总数不变） */
    PINECONE_5_6,
    /** D6：松果排宽还是一样多（皮亚杰数量守恒：一一对应连线破除长短错觉） */
    PIAGET_CONSERVATION,
    /** D10：7 与 8 的果子摊（5+n 五格果筐数群点数 + 两摊多少比较） */
    STALL_COMPARE_7_8,
    /** D16 综合：丰收五格果摊嘉年华（5+n 点数与两摊比多少 5 轮综合挑战） */
    NUMBER_MASTER_GALA
}

internal enum class LayoutPattern { CIRCLE, DICE, FIVE_FRAME }

internal data class ConservationChoiceRound(
    val id: String,
    val isGuided: Boolean,
    val topCount: Int,
    val bottomCount: Int,
    val topWide: Boolean,
    val bottomWide: Boolean,
    val correctChoice: Int, // 0 = 上排多, 1 = 一样多(=), 2 = 下排多
    val prompt: LocalizedText,
    val spoken: LocalizedText,
    val promptRawKey: String = "conserve_${id}_prompt"
)

internal sealed interface FruitStallRound {
    val id: String
    val isGuided: Boolean
    val titlePrompt: LocalizedText
    val spokenPrompt: LocalizedText
    val promptRawKey: String

    data class CompareStalls(
        override val id: String,
        override val isGuided: Boolean,
        val stalls: List<Triple<Int, Color, Pair<String, LocalizedText>>>,
        val targetCount: Int,
        override val titlePrompt: LocalizedText,
        override val spokenPrompt: LocalizedText,
        override val promptRawKey: String
    ) : FruitStallRound

    data class CountSingleStall(
        override val id: String,
        override val isGuided: Boolean,
        val count: Int,
        val fruitColor: Color,
        val options: List<Int>,
        override val titlePrompt: LocalizedText,
        override val spokenPrompt: LocalizedText,
        override val promptRawKey: String
    ) : FruitStallRound
}

internal fun buildPinecone56Rounds(
    seed: Int = 0,
    isQuickReview: Boolean = false
): List<Triple<Int, LayoutPattern, List<Int>>> {
    val rng = Random(seed xor 71821)
    val allQuizCombos = buildList {
        for (c in listOf(4, 5, 6)) {
            for (pat in LayoutPattern.entries) {
                add(c to pat)
            }
        }
    }
    val guidedPair = listOf(5, 6).random(rng) to LayoutPattern.DICE
    val pickedQuizzes = allQuizCombos.filter { it != guidedPair }.shuffled(rng).take(3)
    val seq = if (isQuickReview) pickedQuizzes else listOf(guidedPair) + pickedQuizzes
    return seq.map { (cnt, pat) ->
        Triple(cnt, pat, listOf(4, 5, 6).shuffled(rng))
    }
}

internal fun buildConservationRounds(
    seed: Int = 0,
    isQuickReview: Boolean = false
): List<ConservationChoiceRound> {
    val rng = Random(seed xor 82913)
    val guided = ConservationChoiceRound(
        id = "con_g1", isGuided = true,
        topCount = 5, bottomCount = 5, topWide = false, bottomWide = true, correctChoice = 1,
        prompt = LocalizedText("上排挤、下排宽，哪排多还是一样多？", "Tight row vs wide row—more, or EQUAL?"),
        spoken = LocalizedText("看连线！一颗对一颗正好连完，虽然下排拉得宽，其实两边一样多！", "One-to-one lines match! Even spread wide, both rows are EQUAL!")
    )
    val quizPool = listOf(
        ConservationChoiceRound(
            id = "con_q1", isGuided = false,
            topCount = 4, bottomCount = 4, topWide = true, bottomWide = false, correctChoice = 1,
            prompt = LocalizedText("仔细数一数，上排多、一样多、还是下排多？", "Count carefully: Top more, Equal (=), or Bottom more?"),
            spoken = LocalizedText("不要被长短骗到哦！数一数上排和下排，选出正确的答案吧！", "Don't be tricked by length—count both rows!")
        ),
        ConservationChoiceRound(
            id = "con_q2", isGuided = false,
            topCount = 5, bottomCount = 4, topWide = false, bottomWide = true, correctChoice = 0,
            prompt = LocalizedText("下排拉得很宽，到底哪一排真正更多？", "Bottom is wider, but which row TRULY has more?"),
            spoken = LocalizedText("下排拉得很宽，但上排有 5 颗、下排只有 4 颗，哪排真正更多呢？", "Count carefully—which row truly has more pinecones?")
        ),
        ConservationChoiceRound(
            id = "con_q3", isGuided = false,
            topCount = 6, bottomCount = 6, topWide = false, bottomWide = true, correctChoice = 1,
            prompt = LocalizedText("上排和下排都是 6 颗，哪排多还是一样多？", "6 on top and 6 below—more or EQUAL?"),
            spoken = LocalizedText("上排和下排都数一数，六颗和六颗，哪排多还是一样多？", "Count both rows carefully, six on top and six below, which is more or equal?")
        ),
        ConservationChoiceRound(
            id = "con_q4", isGuided = false,
            topCount = 4, bottomCount = 5, topWide = true, bottomWide = false, correctChoice = 2,
            prompt = LocalizedText("上排拉得宽、下排挤得紧，哪一排真正更多？", "Top is wide with 4, bottom tight with 5—which has more?"),
            spoken = LocalizedText("上排拉得很宽只有四颗，下排挤在一起有五颗，哪排真正更多？", "Top is spread wide with four, bottom is tight with five, which row truly has more?")
        )
    )
    val sampled = quizPool.shuffled(rng).take(3)
    return if (isQuickReview) sampled else listOf(guided) + sampled
}

internal fun buildFruitStallRounds(
    seed: Int = 0,
    isQuickReview: Boolean = false,
    quizCount: Int = 3
): List<FruitStallRound> {
    val rng = Random(seed xor 93179)
    val red = Color(0xFFEF5B5B)
    val orange = Color(0xFFFF8C42)
    val green = Color(0xFF57B868)

    val stall6Apples = Triple(6, red, "stall_opt_6_apples" to LocalizedText("六颗红苹果", "6 Red Apples"))
    val stall7Apples = Triple(7, red, "stall_opt_7_apples" to LocalizedText("七颗红苹果", "7 Red Apples"))
    val stall8Oranges = Triple(8, orange, "stall_opt_8_oranges" to LocalizedText("8颗甜橘子", "8 Sweet Oranges"))
    val stall7Pears = Triple(7, green, "stall_opt_7_pears" to LocalizedText("七颗绿小梨", "7 Green Pears"))
    val stall6Pears = Triple(6, green, "stall_opt_6_pears" to LocalizedText("六颗绿小梨", "6 Green Pears"))
    val stall8Apples = Triple(8, red, "stall_opt_8_apples" to LocalizedText("八颗红苹果", "8 Red Apples"))

    val guided = FruitStallRound.CompareStalls(
        id = "g1",
        isGuided = true,
        stalls = listOf(stall7Apples, stall8Oranges).shuffled(rng),
        targetCount = 8,
        titlePrompt = LocalizedText("比一比：哪一摊的果子【更多】？", "Which fruit stall has MORE?"),
        spokenPrompt = LocalizedText("比一比两个五格果摊：七颗苹果和八颗甜橘，哪一摊果子更多？", "Compare the two fruit stalls: 7 apples or 8 oranges, which stall has more?"),
        promptRawKey = "stall_78_g1_prompt"
    )

    val compareQuizPool = listOf(
        FruitStallRound.CompareStalls(
            id = "q1",
            isGuided = false,
            stalls = listOf(stall8Oranges, stall6Apples).shuffled(rng),
            targetCount = 8,
            titlePrompt = LocalizedText("数一数上下两排：哪一摊果子【更多】？", "Count both rows: Which stall has MORE?"),
            spokenPrompt = LocalizedText("仔细数数上下两排，八颗甜橘和六颗红果，哪一摊果子更多呢？", "Count both rows carefully: 8 oranges or 6 apples, which stall has more?"),
            promptRawKey = "stall_78_q1_prompt"
        ),
        FruitStallRound.CompareStalls(
            id = "q3",
            isGuided = false,
            stalls = listOf(stall7Pears, stall6Apples).shuffled(rng),
            targetCount = 7,
            titlePrompt = LocalizedText("7 颗小梨 vs 6 颗苹果：哪一摊【更多】？", "7 Pears vs 6 Apples: Which stall has MORE?"),
            spokenPrompt = LocalizedText("比一比两个果摊：七颗绿小梨和六颗红苹果，哪一摊果子更多？", "Compare the stalls: 7 green pears or 6 red apples, which stall has more?"),
            promptRawKey = "stall_78_q3_prompt"
        ),
        FruitStallRound.CompareStalls(
            id = "q1b",
            isGuided = false,
            stalls = listOf(stall8Apples, stall6Pears).shuffled(rng),
            targetCount = 8,
            titlePrompt = LocalizedText("数一数五格果摊：哪一摊【更多】？", "Count the five-frame stalls: Which has MORE?"),
            spokenPrompt = LocalizedText("比一比两个五格果摊：七颗苹果和八颗甜橘，哪一摊果子更多？", "Compare the two fruit stalls: 7 apples or 8 oranges, which stall has more?").let {
                LocalizedText("仔细数数上下两排，八颗甜橘和六颗红果，哪一摊果子更多呢？", "Count both rows carefully: 8 oranges or 6 apples, which stall has more?")
            },
            promptRawKey = "stall_78_q1_prompt"
        )
    )

    val countQuizPool = listOf(
        FruitStallRound.CountSingleStall(
            id = "q2",
            isGuided = false,
            count = 7,
            fruitColor = red,
            options = listOf(6, 7, 8).shuffled(rng),
            titlePrompt = LocalizedText("上排满 5 颗 + 下排 2 颗 = 一共几颗红苹果？", "5 on top + 2 below = How many red apples?"),
            spokenPrompt = LocalizedText("看这个果摊：上排满五颗，下排两颗，合起来一共是几颗红苹果？", "Five apples on top and two below, how many red apples altogether?"),
            promptRawKey = "stall_78_q2_prompt"
        ),
        FruitStallRound.CountSingleStall(
            id = "q4",
            isGuided = false,
            count = 8,
            fruitColor = orange,
            options = listOf(6, 7, 8).shuffled(rng),
            titlePrompt = LocalizedText("上排满 5 颗 + 下排 3 颗 = 一共几颗甜橘子？", "5 on top + 3 below = How many sweet oranges?"),
            spokenPrompt = LocalizedText("看这个甜橘摊：上排满五颗，下排三颗，合起来一共是几颗甜橘子？", "Five oranges on top and three below, how many sweet oranges altogether?"),
            promptRawKey = "stall_78_q4_prompt"
        ),
        FruitStallRound.CountSingleStall(
            id = "q5",
            isGuided = false,
            count = 6,
            fruitColor = green,
            options = listOf(5, 6, 7).shuffled(rng),
            titlePrompt = LocalizedText("上排满 5 颗 + 下排 1 颗 = 一共几颗绿小梨？", "5 on top + 1 below = How many green pears?"),
            spokenPrompt = LocalizedText("看这个小梨摊：上排满五颗，下排一颗，合起来一共是几颗绿小梨？", "Five pears on top and one below, how many green pears altogether?"),
            promptRawKey = "stall_78_q5_prompt"
        )
    )

    val pickedCompare = compareQuizPool.shuffled(rng).take((quizCount + 1) / 2)
    val pickedCount = countQuizPool.shuffled(rng).take(quizCount - pickedCompare.size)
    val quizzes = (pickedCompare + pickedCount).shuffled(rng)
    return if (isQuickReview) quizzes else listOf(guided) + quizzes
}

/**
 * 4 岁进阶数感与数量守恒引擎（覆盖 D4 松果阵、D6 皮亚杰守恒、D10 五格果摊比多少，均支持动态变式抽样）
 */
@Composable
fun PineconeConservationScreen(
    language: AppLanguage,
    audioManager: KidsAudioManager,
    lessonMode: Age4NumberLessonMode,
    levelTitle: LocalizedText,
    onLevelCompleted: (stars: Int) -> Unit,
    onBackToHome: () -> Unit
) {
    if (lessonMode == Age4NumberLessonMode.PIAGET_CONSERVATION) {
        PiagetRowConservationScreen(
            language = language,
            audioManager = audioManager,
            levelTitle = levelTitle,
            onLevelCompleted = onLevelCompleted,
            onBackToHome = onBackToHome
        )
        return
    }
    if (lessonMode == Age4NumberLessonMode.STALL_COMPARE_7_8 || lessonMode == Age4NumberLessonMode.NUMBER_MASTER_GALA) {
        FruitStallCompare78Screen(
            language = language,
            audioManager = audioManager,
            levelTitle = levelTitle,
            onLevelCompleted = onLevelCompleted,
            onBackToHome = onBackToHome,
            quizCount = if (lessonMode == Age4NumberLessonMode.NUMBER_MASTER_GALA) 4 else 3
        )
        return
    }

    val dailyCtx = LocalDailySessionContext.current
    val isQuickReview = dailyCtx?.quickReview == true
    val strings = AppStringsProvider.get(language)
    val scope = rememberCoroutineScope()
    var sessionSeed by remember(lessonMode) { mutableIntStateOf(Random.nextInt()) }

    val rounds = remember(isQuickReview, sessionSeed) {
        buildPinecone56Rounds(seed = sessionSeed, isQuickReview = isQuickReview)
    }
    val totalStars = remember(rounds, isQuickReview) {
        (if (isQuickReview) rounds.size else (rounds.size - 1)).coerceAtLeast(1)
    }

    var inIntro by remember(isQuickReview, lessonMode) {
        mutableStateOf(!isQuickReview)
    }
    var roundIdx by remember(lessonMode, isQuickReview, sessionSeed) { mutableIntStateOf(0) }
    var earnedStars by remember(lessonMode, sessionSeed) { mutableIntStateOf(0) }
    var isComplete by remember(lessonMode, sessionSeed) { mutableStateOf(false) }
    var isTransitioning by remember { mutableStateOf(false) }
    var celebratingNum by remember { mutableStateOf<Int?>(null) }
    var wrongAttempts by remember { mutableIntStateOf(0) }

    val (targetNum, layoutKind, optionsForRound) = rounds[roundIdx.coerceIn(0, rounds.lastIndex)]
    val isGuided = !isQuickReview && roundIdx == 0
    val showRescue = !isGuided && wrongAttempts >= 2

    val stageStrip: @Composable () -> Unit = {
        TeachStageStrip(
            current = when {
                inIntro -> TeachStageStep.WATCH
                isGuided -> TeachStageStep.FOLLOW
                else -> TeachStageStep.QUIZ
            },
            watchLabel = LocalizedText("认", "Meet", "みる", "보기").get(language),
            followLabel = LocalizedText("跟", "Try", "まね", "따라").get(language),
            quizLabel = LocalizedText("测", "Quiz", "テスト", "퀴즈").get(language),
            accentColor = IslandNumberMain,
            showWatchStep = !isQuickReview
        )
    }

    val promptVoice = remember(language) {
        LocalizedText("仔细数一数，草地上排着几颗松果？", "Count carefully—how many pinecones are there?").get(language)
    }
    val promptRawKey = "pinecone_56_round_prompt"

    BackHandler {
        audioManager.speakByKey(strings.backToHomeVoice, "back_to_home")
        onBackToHome()
    }

    LaunchedEffect(inIntro, roundIdx, isComplete, language, sessionSeed) {
        if (!isComplete) {
            if (inIntro) {
                audioManager.speakByKey(
                    LocalizedText(
                        "不管松果排成一排还是围成圆圈，总数都不会变哦！按确认键开始数松果吧！",
                        "Lined up or in a circle, the total count stays the same! Press OK to count pinecones!"
                    ).get(language),
                    "count_pinecone_intro"
                )
            } else {
                celebratingNum = null
                wrongAttempts = 0
                audioManager.speakByKey(promptVoice, promptRawKey)
            }
        }
    }

    StorybookTvScaffold {
        if (isComplete) {
            StickerRewardStage(
                language = language,
                audioManager = audioManager,
                sticker = StickerId.BERRY_HEDGEHOG,
                earnedStars = totalStars,
                accentColor = IslandNumberMain,
                onGrantReward = { onLevelCompleted(totalStars) },
                onBackToHome = onBackToHome,
                onReplay = {
                    sessionSeed += 1
                    inIntro = !isQuickReview
                    roundIdx = 0
                    earnedStars = 0
                    isComplete = false
                }
            )
        } else if (inIntro) {
            val focus = remember(sessionSeed) { FocusRequester() }
            LaunchedEffect(sessionSeed) {
                delay(80L)
                runCatching { focus.requestFocus() }
            }
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                KidsLevelTopBar(
                    islandTitle = levelTitle.get(language),
                    accentColor = IslandNumberMain,
                    earnedStars = earnedStars,
                    totalStars = totalStars,
                    centerContent = stageStrip
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    GuidedCardPointer(
                        mode = GuidedPointerMode.FULL_BOUNCE,
                        accentColor = IslandNumberMain,
                        isCardFocused = false
                    )
                    ToyFocusCard(
                        modifier = Modifier
                            .focusRequester(focus)
                            .width(720.dp)
                            .height(296.dp),
                        baseColor = CreamCard,
                        depthColor = IslandNumberMain,
                        cornerRadius = 36.dp,
                        focusedScale = 1.03f,
                        onSelected = {
                            audioManager.playSuccessChime()
                            inIntro = false
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PineconeConstellationCanvas(
                                count = 5,
                                pattern = LayoutPattern.FIVE_FRAME,
                                modifier = Modifier.size(210.dp)
                            )
                            Text(
                                text = "5",
                                fontSize = 72.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = IslandNumberMain
                            )
                        }
                    }
                }
                RemoteGuideBar(hints = listOf("● OK", "↩"))
            }
        } else {
            val firstFocus = remember(roundIdx, sessionSeed) { FocusRequester() }
            var suppressFirstVoice by remember(roundIdx, sessionSeed) { mutableStateOf(true) }
            LaunchedEffect(roundIdx, sessionSeed) {
                delay(110L)
                runCatching { firstFocus.requestFocus() }
            }

            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                KidsLevelTopBar(
                    islandTitle = levelTitle.get(language),
                    accentColor = IslandNumberMain,
                    earnedStars = earnedStars,
                    totalStars = totalStars,
                    centerContent = stageStrip
                )
                MascotPromptBubble(
                    title = promptVoice,
                    subtitle = null,
                    accentColor = IslandNumberMain
                )

                Box(
                    modifier = Modifier
                        .width(360.dp)
                        .height(142.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .background(Color(0xFFD9F0CA))
                        .border(3.dp, IslandNumberMain.copy(alpha = 0.5f), RoundedCornerShape(28.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    PineconeConstellationCanvas(
                        count = targetNum,
                        pattern = layoutKind,
                        modifier = Modifier.size(width = 280.dp, height = 128.dp)
                    )
                }

                key(sessionSeed, roundIdx) {
                    VoiceChoiceGroup(enabled = !isTransitioning) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        optionsForRound.forEachIndexed { idx, num ->
                            val isTarget = num == targetNum
                            val isCel = celebratingNum == num
                            var focused by remember { mutableStateOf(false) }
                            val pointer = when {
                                isCel -> GuidedPointerMode.CELEBRATE
                                isTarget && (isGuided || showRescue) -> GuidedPointerMode.FULL_BOUNCE
                                else -> GuidedPointerMode.NONE
                            }

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                GuidedCardPointer(
                                    mode = pointer,
                                    accentColor = IslandNumberMain,
                                    isCardFocused = focused
                                )
                                ToyFocusCard(
                                    modifier = (if (idx == 0) Modifier.focusRequester(firstFocus) else Modifier)
                                        .width(176.dp)
                                        .height(118.dp),
                                    baseColor = if (isCel) Color(0xFFFFF8DC) else CreamCard,
                                    depthColor = if (isCel) FocusRingGold else CreamBorder,
                                    cornerRadius = 26.dp,
                                    focusedScale = 1.10f,
                                    onFocusStateChanged = { focused = it },
                                    onFocused = {
                                        if (idx == 0 && suppressFirstVoice) {
                                            suppressFirstVoice = false
                                        } else if (!isTransitioning) {
                                            audioManager.playFocusTick()
                                            audioManager.speakByKey("$num", "num_$num")
                                        }
                                    },
                                    onSelected = {
                                        if (isTransitioning) return@ToyFocusCard
                                        if (isTarget) {
                                            isTransitioning = true
                                            celebratingNum = num
                                            if (!isGuided) earnedStars = (earnedStars + 1).coerceAtMost(totalStars)
                                            audioManager.playSuccessChime()
                                            audioManager.speakEncouragement(language)
                                            scope.launch {
                                                audioManager.awaitVoiceAndToddlerBuffer()
                                                if (roundIdx + 1 < rounds.size) {
                                                    roundIdx += 1
                                                } else {
                                                    isComplete = true
                                                }
                                                isTransitioning = false
                                            }
                                        } else {
                                            wrongAttempts += 1
                                            audioManager.speakWrongThenReplayQuestion(
                                                scope = scope,
                                                language = language,
                                                questionFallback = promptVoice,
                                                questionRawKey = promptRawKey
                                            )
                                        }
                                    }
                                ) {
                                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "$num",
                                            fontSize = 48.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = IslandNumberMain
                                        )
                                    }
                                }
                            }
                        }
                    }
                    }
                }

                RemoteGuideBar(hints = strings.guidePlayCompact)
            }
            CelebrationConfettiOverlay(burstKey = earnedStars)
        }
    }
}

/**
 * 4 岁 D10 专属交互剧场：《7 与 8 的果子摊》（支持苹果/甜橘/绿小梨 6~8 颗随机比多少与数群点数）
 */
@Composable
private fun FruitStallCompare78Screen(
    language: AppLanguage,
    audioManager: KidsAudioManager,
    levelTitle: LocalizedText,
    onLevelCompleted: (stars: Int) -> Unit,
    onBackToHome: () -> Unit,
    quizCount: Int = 3
) {
    val dailyCtx = LocalDailySessionContext.current
    val isQuickReview = dailyCtx?.quickReview == true
    val strings = AppStringsProvider.get(language)
    val scope = rememberCoroutineScope()
    var sessionSeed by remember(quizCount) { mutableIntStateOf(Random.nextInt()) }

    val rounds = remember(isQuickReview, sessionSeed, quizCount) {
        buildFruitStallRounds(seed = sessionSeed, isQuickReview = isQuickReview, quizCount = quizCount)
    }
    val totalStars = remember(rounds) { rounds.count { !it.isGuided }.coerceAtLeast(1) }

    var inIntro by remember(isQuickReview) { mutableStateOf(!isQuickReview) }
    var introCompared by remember(sessionSeed) { mutableStateOf(false) }
    var stepPtr by remember(isQuickReview, sessionSeed) { mutableIntStateOf(0) }
    var earnedStars by remember(sessionSeed) { mutableIntStateOf(0) }
    var isComplete by remember(sessionSeed) { mutableStateOf(false) }
    var isTransitioning by remember { mutableStateOf(false) }
    var celebratingIdx by remember { mutableStateOf<Int?>(null) }
    var wrongShakeIdx by remember { mutableStateOf<Int?>(null) }
    var wrongAttempts by remember { mutableIntStateOf(0) }

    val currentRound = rounds[stepPtr.coerceIn(0, rounds.lastIndex)]
    val showRescue = !currentRound.isGuided && wrongAttempts >= 2

    val stageStrip: @Composable () -> Unit = {
        TeachStageStrip(
            current = when {
                inIntro -> TeachStageStep.WATCH
                currentRound.isGuided -> TeachStageStep.FOLLOW
                else -> TeachStageStep.QUIZ
            },
            watchLabel = LocalizedText("认", "Meet", "みる", "보기").get(language),
            followLabel = LocalizedText("跟", "Try", "まね", "따라").get(language),
            quizLabel = LocalizedText("测", "Quiz", "テスト", "퀴즈").get(language),
            accentColor = IslandNumberMain,
            showWatchStep = !isQuickReview
        )
    }

    val introInvite = remember(language) {
        LocalizedText(
            "森林果子摊开张啦！左摊上五加下二是七颗红苹果，右摊上五加下三是八颗甜橘子！按确认键比一比谁更多！",
            "Welcome to the Fruit Stalls! Left has 5 plus 2, 7 apples; right has 5 plus 3, 8 oranges! Press OK to compare!"
        ).get(language)
    }
    val introDone = remember(language) {
        LocalizedText(
            "上面一排都是五颗，右摊下面多出一颗，所以八比七多！再按确认键开始逛果摊吧！",
            "Both top rows have 5, and the right stall has one extra below, so 8 is more than 7! Press OK to play!"
        ).get(language)
    }

    BackHandler {
        audioManager.speakByKey(strings.backToHomeVoice, "back_to_home")
        onBackToHome()
    }

    LaunchedEffect(inIntro, stepPtr, isComplete, language, sessionSeed) {
        if (!isComplete) {
            if (inIntro) {
                audioManager.speakByKey(introInvite, "stall_78_intro")
            } else {
                celebratingIdx = null
                wrongShakeIdx = null
                wrongAttempts = 0
                audioManager.speakByKey(currentRound.spokenPrompt.get(language), currentRound.promptRawKey)
            }
        }
    }

    StorybookTvScaffold {
        if (isComplete) {
            StickerRewardStage(
                language = language,
                audioManager = audioManager,
                sticker = StickerId.RAINBOW_BASKET,
                earnedStars = totalStars,
                accentColor = IslandNumberMain,
                onGrantReward = { onLevelCompleted(totalStars) },
                onBackToHome = onBackToHome,
                onReplay = {
                    sessionSeed += 1
                    inIntro = !isQuickReview
                    introCompared = false
                    stepPtr = 0
                    earnedStars = 0
                    isComplete = false
                }
            )
        } else if (inIntro) {
            val focus = remember(sessionSeed) { FocusRequester() }
            LaunchedEffect(sessionSeed) {
                delay(80L)
                runCatching { focus.requestFocus() }
            }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .onPreviewKeyEvent { ev ->
                        if (ev.type == KeyEventType.KeyUp && ev.key == Key.DirectionUp) {
                            audioManager.playFocusTick()
                            if (!introCompared) {
                                audioManager.speakByKey(introInvite, "stall_78_intro")
                            } else {
                                audioManager.speakByKey(introDone, "stall_78_intro_done")
                            }
                            true
                        } else {
                            false
                        }
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                KidsLevelTopBar(
                    islandTitle = levelTitle.get(language),
                    accentColor = IslandNumberMain,
                    earnedStars = earnedStars,
                    totalStars = totalStars,
                    centerContent = stageStrip
                )

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    GuidedCardPointer(
                        mode = if (!introCompared) GuidedPointerMode.FULL_BOUNCE else GuidedPointerMode.CELEBRATE,
                        accentColor = IslandNumberMain,
                        isCardFocused = false
                    )
                    ToyFocusCard(
                        modifier = Modifier
                            .focusRequester(focus)
                            .width(748.dp)
                            .height(304.dp),
                        baseColor = Color(0xFFFFFBF2),
                        depthColor = IslandNumberMain,
                        cornerRadius = 36.dp,
                        focusedScale = 1.03f,
                        onSelected = {
                            if (!introCompared) {
                                introCompared = true
                                audioManager.playSuccessChime()
                                audioManager.speakByKey(introDone, "stall_78_intro_done")
                            } else {
                                audioManager.playSuccessChime()
                                inIntro = false
                            }
                        }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 32.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FruitStallCrateCanvas(
                                count = 7,
                                fruitColor = Color(0xFFEF5B5B),
                                showNumberBadge = introCompared,
                                highlightExtra = false,
                                modifier = Modifier.size(width = 276.dp, height = 228.dp)
                            )
                            Text(
                                text = if (introCompared) "7 < 8" else "VS",
                                fontSize = 32.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (introCompared) IslandColorMain else IslandNumberMain
                            )
                            Box(contentAlignment = Alignment.Center) {
                                if (introCompared) {
                                    RotatingSunburst(color = StarGold, modifier = Modifier.size(236.dp))
                                }
                                FruitStallCrateCanvas(
                                    count = 8,
                                    fruitColor = Color(0xFFFF8C42),
                                    showNumberBadge = introCompared,
                                    highlightExtra = introCompared,
                                    modifier = Modifier.size(width = 276.dp, height = 228.dp)
                                )
                            }
                        }
                    }
                }
                RemoteGuideBar(hints = listOf("● OK", "▲ 🔊", "↩"))
            }
        } else if (currentRound is FruitStallRound.CompareStalls) {
            val firstFocus = remember(stepPtr, sessionSeed) { FocusRequester() }
            var suppressFirstVoice by remember(stepPtr, sessionSeed) { mutableStateOf(true) }
            LaunchedEffect(stepPtr, sessionSeed) {
                delay(110L)
                runCatching { firstFocus.requestFocus() }
            }

            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                KidsLevelTopBar(
                    islandTitle = levelTitle.get(language),
                    accentColor = IslandNumberMain,
                    earnedStars = earnedStars,
                    totalStars = totalStars,
                    centerContent = stageStrip
                )
                MascotPromptBubble(
                    title = currentRound.titlePrompt.get(language),
                    subtitle = null,
                    accentColor = IslandNumberMain
                )

                key(sessionSeed, stepPtr, currentRound.id) {
                    VoiceChoiceGroup(enabled = !isTransitioning) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(38.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        currentRound.stalls.forEachIndexed { idx, (cnt, fColor, voicePair) ->
                            val isTarget = cnt == currentRound.targetCount
                            val isCel = celebratingIdx == idx
                            val isShaking = wrongShakeIdx == idx
                            var focused by remember { mutableStateOf(false) }
                            val shakeX = remember { Animatable(0f) }

                            LaunchedEffect(isShaking) {
                                if (isShaking) {
                                    listOf(-15f, 15f, -9f, 9f, 0f).forEach { shakeX.animateTo(it, tween(68)) }
                                }
                            }

                            val pointer = when {
                                isCel -> GuidedPointerMode.CELEBRATE
                                isTarget && (currentRound.isGuided || showRescue) -> GuidedPointerMode.FULL_BOUNCE
                                else -> GuidedPointerMode.NONE
                            }

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                GuidedCardPointer(
                                    mode = pointer,
                                    accentColor = IslandNumberMain,
                                    isCardFocused = focused
                                )
                                ToyFocusCard(
                                    modifier = (if (idx == 0) Modifier.focusRequester(firstFocus) else Modifier)
                                        .width(292.dp)
                                        .height(222.dp)
                                        .offset { IntOffset(shakeX.value.roundToInt(), 0) },
                                    baseColor = if (isCel) Color(0xFFFFF8DC) else CreamCard,
                                    depthColor = if (isCel) FocusRingGold else CreamBorder,
                                    cornerRadius = 32.dp,
                                    focusedScale = 1.07f,
                                    selectedRingColor = when {
                                        isCel -> StarGold
                                        pointer == GuidedPointerMode.FULL_BOUNCE -> IslandNumberMain
                                        else -> null
                                    },
                                    onFocusStateChanged = { focused = it },
                                    onFocused = {
                                        if (idx == 0 && suppressFirstVoice) {
                                            suppressFirstVoice = false
                                        } else if (!isTransitioning) {
                                            audioManager.playFocusTick()
                                            audioManager.speakByKey(voicePair.second.get(language), voicePair.first)
                                        }
                                    },
                                    onSelected = {
                                        if (isTransitioning) return@ToyFocusCard
                                        if (isTarget) {
                                            isTransitioning = true
                                            celebratingIdx = idx
                                            if (!currentRound.isGuided) earnedStars = (earnedStars + 1).coerceAtMost(totalStars)
                                            audioManager.playSuccessChime()
                                            audioManager.speakEncouragement(language)
                                            scope.launch {
                                                audioManager.awaitVoiceAndToddlerBuffer()
                                                if (stepPtr + 1 < rounds.size) {
                                                    stepPtr += 1
                                                } else {
                                                    isComplete = true
                                                }
                                                isTransitioning = false
                                            }
                                        } else {
                                            wrongShakeIdx = idx
                                            wrongAttempts += 1
                                            audioManager.speakWrongThenReplayQuestion(
                                                scope = scope,
                                                language = language,
                                                questionFallback = currentRound.spokenPrompt.get(language),
                                                questionRawKey = currentRound.promptRawKey
                                            )
                                            scope.launch {
                                                delay(620L)
                                                wrongShakeIdx = null
                                            }
                                        }
                                    }
                                ) {
                                    Box(Modifier.fillMaxSize().padding(12.dp), contentAlignment = Alignment.Center) {
                                        FruitStallCrateCanvas(
                                            count = cnt,
                                            fruitColor = fColor,
                                            showNumberBadge = isCel,
                                            highlightExtra = isCel,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }
                            }
                        }
                    }
                    }
                }

                RemoteGuideBar(hints = strings.guidePlayCompact)
            }
            CelebrationConfettiOverlay(burstKey = earnedStars)
        } else if (currentRound is FruitStallRound.CountSingleStall) {
            val firstFocus = remember(stepPtr, sessionSeed) { FocusRequester() }
            var suppressFirstVoice by remember(stepPtr, sessionSeed) { mutableStateOf(true) }
            LaunchedEffect(stepPtr, sessionSeed) {
                delay(110L)
                runCatching { firstFocus.requestFocus() }
            }

            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                KidsLevelTopBar(
                    islandTitle = levelTitle.get(language),
                    accentColor = IslandNumberMain,
                    earnedStars = earnedStars,
                    totalStars = totalStars,
                    centerContent = stageStrip
                )
                MascotPromptBubble(
                    title = currentRound.titlePrompt.get(language),
                    subtitle = null,
                    accentColor = IslandNumberMain
                )

                FruitStallCrateCanvas(
                    count = currentRound.count,
                    fruitColor = currentRound.fruitColor,
                    showNumberBadge = celebratingIdx != null,
                    highlightExtra = false,
                    modifier = Modifier.size(width = 312.dp, height = 152.dp)
                )

                key(sessionSeed, stepPtr, currentRound.id) {
                    VoiceChoiceGroup(enabled = !isTransitioning) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        currentRound.options.forEachIndexed { idx, num ->
                            val isTarget = num == currentRound.count
                            val isCel = celebratingIdx == idx
                            var focused by remember { mutableStateOf(false) }
                            val pointer = when {
                                isCel -> GuidedPointerMode.CELEBRATE
                                isTarget && showRescue -> GuidedPointerMode.FULL_BOUNCE
                                else -> GuidedPointerMode.NONE
                            }

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                GuidedCardPointer(
                                    mode = pointer,
                                    accentColor = IslandNumberMain,
                                    isCardFocused = focused
                                )
                                ToyFocusCard(
                                    modifier = (if (idx == 0) Modifier.focusRequester(firstFocus) else Modifier)
                                        .width(176.dp)
                                        .height(114.dp),
                                    baseColor = if (isCel) Color(0xFFFFF8DC) else CreamCard,
                                    depthColor = if (isCel) FocusRingGold else CreamBorder,
                                    cornerRadius = 26.dp,
                                    focusedScale = 1.10f,
                                    onFocusStateChanged = { focused = it },
                                    onFocused = {
                                        if (idx == 0 && suppressFirstVoice) {
                                            suppressFirstVoice = false
                                        } else if (!isTransitioning) {
                                            audioManager.playFocusTick()
                                            audioManager.speakByKey("$num", "num_$num")
                                        }
                                    },
                                    onSelected = {
                                        if (isTransitioning) return@ToyFocusCard
                                        if (isTarget) {
                                            isTransitioning = true
                                            celebratingIdx = idx
                                            earnedStars = (earnedStars + 1).coerceAtMost(totalStars)
                                            audioManager.playSuccessChime()
                                            audioManager.speakEncouragement(language)
                                            scope.launch {
                                                audioManager.awaitVoiceAndToddlerBuffer()
                                                if (stepPtr + 1 < rounds.size) {
                                                    stepPtr += 1
                                                } else {
                                                    isComplete = true
                                                }
                                                isTransitioning = false
                                            }
                                        } else {
                                            wrongAttempts += 1
                                            audioManager.speakWrongThenReplayQuestion(
                                                scope = scope,
                                                language = language,
                                                questionFallback = currentRound.spokenPrompt.get(language),
                                                questionRawKey = currentRound.promptRawKey
                                            )
                                        }
                                    }
                                ) {
                                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "$num",
                                            fontSize = 46.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = IslandNumberMain
                                        )
                                    }
                                }
                            }
                        }
                    }
                    }
                }

                RemoteGuideBar(hints = strings.guidePlayCompact)
            }
            CelebrationConfettiOverlay(burstKey = earnedStars)
        }
    }
}

@Composable
private fun FruitStallCrateCanvas(
    count: Int,
    fruitColor: Color,
    showNumberBadge: Boolean,
    highlightExtra: Boolean,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val minDim = min(w, h)

            drawPictureBookGroundShadow(w * 0.50f, h * 0.96f, w * 0.86f, h * 0.08f, alpha = 0.18f)

            // 左右支撑木柱
            val postW = w * 0.036f
            drawRoundRect(Color(0xFFA66E3E), Offset(w * 0.10f, h * 0.16f), Size(postW, h * 0.14f), CornerRadius(postW, postW))
            drawRoundRect(Color(0xFFA66E3E), Offset(w * 0.864f, h * 0.16f), Size(postW, h * 0.14f), CornerRadius(postW, postW))

            // 3D 木质五格果筐外框与内衬底盘（全比例边距，兼容 30dp 小图标与 312dp 摊位）
            val crateLeft = w * 0.07f
            val crateTop = h * 0.25f
            val crateW = w * 0.86f
            val crateH = h * 0.69f
            drawClayRoundBlock(
                topLeft = Offset(crateLeft, crateTop),
                blockSize = Size(crateW, crateH),
                baseColor = Color(0xFFD99B5E),
                cornerRadius = minDim * 0.09f
            )
            val padX = crateW * 0.048f
            val padY = crateH * 0.068f
            drawRoundRect(
                color = Color(0xFFFFF7E5),
                topLeft = Offset(crateLeft + padX, crateTop + padY),
                size = Size(crateW - padX * 2f, crateH - padY * 2.2f),
                cornerRadius = CornerRadius(minDim * 0.06f, minDim * 0.06f)
            )

            // 立体波浪遮阳篷（红白条纹 + 底部圆弧垂边 + 顶部受光）
            val stripeCount = 6
            val awningLeft = w * 0.05f
            val sw = (w * 0.90f) / stripeCount
            val awningH = h * 0.16f
            for (i in 0 until stripeCount) {
                val base = if (i % 2 == 0) Color(0xFFE76F51) else Color(0xFFFFFBF0)
                val dark = if (i % 2 == 0) Color(0xFFC24D31) else Color(0xFFE5DAC4)
                val sx = awningLeft + i * sw
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(base, dark),
                        startY = h * 0.04f,
                        endY = h * 0.04f + awningH
                    ),
                    topLeft = Offset(sx, h * 0.04f),
                    size = Size(sw, awningH),
                    cornerRadius = CornerRadius(minDim * 0.04f, minDim * 0.04f)
                )
                drawCircle(
                    color = dark,
                    radius = sw * 0.48f,
                    center = Offset(sx + sw * 0.5f, h * 0.04f + awningH * 0.92f)
                )
            }

            val innerW = crateW - padX * 2.4f
            val innerH = crateH - padY * 2.5f
            val cellW = innerW / 5f
            val cellH = innerH / 2f
            val r = min(cellW, cellH) * 0.35f
            val gridStroke = (minDim * 0.014f).coerceIn(1f, 2.5f)
            val isPear = fruitColor.green > fruitColor.red
            val isOrange = !isPear && fruitColor.green > 0.46f

            for (slot in 0 until 10) {
                val row = slot / 5
                val col = slot % 5
                val cx = crateLeft + padX * 1.2f + cellW * (col + 0.5f)
                val cy = crateTop + padY * 1.15f + cellH * (row + 0.5f)

                drawRoundRect(
                    color = Color(0xFFE4D0B0),
                    topLeft = Offset(cx - cellW * 0.43f, cy - cellH * 0.42f),
                    size = Size(cellW * 0.86f, cellH * 0.84f),
                    cornerRadius = CornerRadius(minDim * 0.04f, minDim * 0.04f),
                    style = Stroke(width = gridStroke)
                )

                if (slot < count) {
                    if (highlightExtra && slot == count - 1) {
                        drawCircle(StarGold.copy(alpha = 0.45f), radius = r * 1.42f, center = Offset(cx, cy))
                        drawCircle(StarGold, radius = r * 1.25f, center = Offset(cx, cy), style = Stroke(width = gridStroke * 1.4f))
                    }
                    drawPictureBookGroundShadow(cx, cy + r * 0.92f, r * 1.4f, r * 0.32f, alpha = 0.15f)
                    when {
                        isPear -> {
                            drawFruitStemAndLeaf(
                                stemTop = Offset(cx, cy - r * 1.16f),
                                stemBottom = Offset(cx, cy - r * 0.72f),
                                leafTopLeft = Offset(cx + r * 0.05f, cy - r * 1.16f),
                                leafSize = Size(r * 0.65f, r * 0.36f)
                            )
                            drawClaySphere(Offset(cx, cy + r * 0.18f), r * 0.88f, fruitColor)
                            drawClaySphere(Offset(cx, cy - r * 0.36f), r * 0.58f, fruitColor)
                        }
                        isOrange -> {
                            drawClaySphere(Offset(cx, cy + r * 0.04f), r, fruitColor)
                            drawCircle(Color(0xFFD9641A), radius = r * 0.14f, center = Offset(cx, cy - r * 0.72f))
                            drawFruitStemAndLeaf(
                                stemTop = Offset(cx, cy - r * 1.06f),
                                stemBottom = Offset(cx, cy - r * 0.76f),
                                leafTopLeft = Offset(cx + r * 0.06f, cy - r * 1.10f),
                                leafSize = Size(r * 0.66f, r * 0.36f)
                            )
                        }
                        else -> {
                            drawFruitStemAndLeaf(
                                stemTop = Offset(cx, cy - r * 1.12f),
                                stemBottom = Offset(cx, cy - r * 0.72f),
                                leafTopLeft = Offset(cx + r * 0.06f, cy - r * 1.12f),
                                leafSize = Size(r * 0.68f, r * 0.38f)
                            )
                            drawClaySphere(Offset(cx, cy + r * 0.06f), r, fruitColor)
                        }
                    }
                }
            }
        }

        if (showNumberBadge) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(38.dp)
                    .clip(RoundedCornerShape(19.dp))
                    .background(StarGold)
                    .border(2.dp, Color.White, RoundedCornerShape(19.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "$count",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
            }
        }
    }
}

/**
 * D6 皮亚杰经典数量守恒交互剧场：「松果排宽还是一样多」
 */
@Composable
private fun PiagetRowConservationScreen(
    language: AppLanguage,
    audioManager: KidsAudioManager,
    levelTitle: LocalizedText,
    onLevelCompleted: (stars: Int) -> Unit,
    onBackToHome: () -> Unit
) {
    val dailyCtx = LocalDailySessionContext.current
    val isQuickReview = dailyCtx?.quickReview == true
    val strings = AppStringsProvider.get(language)
    val scope = rememberCoroutineScope()
    var sessionSeed by remember { mutableIntStateOf(Random.nextInt()) }

    val rounds = remember(isQuickReview, sessionSeed) {
        buildConservationRounds(seed = sessionSeed, isQuickReview = isQuickReview)
    }
    val totalStars = remember(rounds) { rounds.count { !it.isGuided }.coerceAtLeast(1) }

    var inIntro by remember(isQuickReview) { mutableStateOf(!isQuickReview) }
    var introLinked by remember(sessionSeed) { mutableStateOf(false) }
    var roundIdx by remember(isQuickReview, sessionSeed) { mutableIntStateOf(0) }
    var earnedStars by remember(sessionSeed) { mutableIntStateOf(0) }
    var isComplete by remember(sessionSeed) { mutableStateOf(false) }
    var isTransitioning by remember { mutableStateOf(false) }
    var showPairLines by remember { mutableStateOf(false) }
    var wrongAttempts by remember { mutableIntStateOf(0) }

    val currentRound = rounds[roundIdx.coerceIn(0, rounds.lastIndex)]
    val showRescue = !currentRound.isGuided && wrongAttempts >= 2

    val stageStrip: @Composable () -> Unit = {
        TeachStageStrip(
            current = when {
                inIntro -> TeachStageStep.WATCH
                currentRound.isGuided -> TeachStageStep.FOLLOW
                else -> TeachStageStep.QUIZ
            },
            watchLabel = LocalizedText("认", "Meet", "みる", "보기").get(language),
            followLabel = LocalizedText("跟", "Try", "まね", "따라").get(language),
            quizLabel = LocalizedText("测", "Quiz", "テスト", "퀴즈").get(language),
            accentColor = IslandNumberMain,
            showWatchStep = !isQuickReview
        )
    }

    BackHandler {
        audioManager.speakByKey(strings.backToHomeVoice, "back_to_home")
        onBackToHome()
    }

    LaunchedEffect(inIntro, roundIdx, isComplete, language, sessionSeed) {
        if (!isComplete) {
            if (inIntro) {
                audioManager.speakByKey(
                    LocalizedText(
                        "上排五颗挤在一起，下排五颗散得很开！按确认键连上线，看看是不是一样多！",
                        "Five tight on top, five spread wide below! Press OK to connect them one by one!"
                    ).get(language),
                    "count_conserve_intro"
                )
            } else {
                showPairLines = currentRound.isGuided
                wrongAttempts = 0
                audioManager.speakByKey(currentRound.spoken.get(language), currentRound.promptRawKey)
            }
        }
    }

    StorybookTvScaffold {
        if (isComplete) {
            StickerRewardStage(
                language = language,
                audioManager = audioManager,
                sticker = StickerId.BERRY_HEDGEHOG,
                earnedStars = totalStars,
                accentColor = IslandNumberMain,
                onGrantReward = { onLevelCompleted(totalStars) },
                onBackToHome = onBackToHome,
                onReplay = {
                    sessionSeed += 1
                    inIntro = !isQuickReview
                    introLinked = false
                    roundIdx = 0
                    earnedStars = 0
                    isComplete = false
                }
            )
        } else if (inIntro) {
            val focus = remember(sessionSeed) { FocusRequester() }
            LaunchedEffect(sessionSeed) {
                delay(80L)
                runCatching { focus.requestFocus() }
            }
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                KidsLevelTopBar(
                    islandTitle = levelTitle.get(language),
                    accentColor = IslandNumberMain,
                    earnedStars = earnedStars,
                    totalStars = totalStars,
                    centerContent = stageStrip
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    GuidedCardPointer(
                        mode = if (!introLinked) GuidedPointerMode.FULL_BOUNCE else GuidedPointerMode.CELEBRATE,
                        accentColor = IslandNumberMain,
                        isCardFocused = false
                    )
                    ToyFocusCard(
                        modifier = Modifier
                            .focusRequester(focus)
                            .width(736.dp)
                            .height(298.dp),
                        baseColor = CreamCard,
                        depthColor = IslandNumberMain,
                        cornerRadius = 36.dp,
                        focusedScale = 1.03f,
                        onSelected = {
                            if (!introLinked) {
                                introLinked = true
                                audioManager.playSuccessChime()
                                audioManager.speakByKey(
                                    LocalizedText(
                                        "哇！一颗连一颗正好连完，都是 5 颗，原来一样多！再按确认键开始挑战吧！",
                                        "Every pinecone has a partner—both have 5, they're EQUAL! Press OK!"
                                    ).get(language),
                                    "conserve_intro_done"
                                )
                            } else {
                                audioManager.playSuccessChime()
                                inIntro = false
                            }
                        }
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            if (introLinked) {
                                RotatingSunburst(color = StarGold, modifier = Modifier.size(220.dp))
                            }
                            ConservationDualRowsCanvas(
                                topCount = 5,
                                bottomCount = 5,
                                topWide = false,
                                bottomWide = true,
                                drawPairingLines = introLinked,
                                modifier = Modifier.size(width = 620.dp, height = 220.dp)
                            )
                        }
                    }
                }
                RemoteGuideBar(hints = listOf("● OK", "↩"))
            }
        } else {
            val firstFocus = remember(roundIdx, sessionSeed) { FocusRequester() }
            var suppressFirstVoice by remember(roundIdx, sessionSeed) { mutableStateOf(true) }
            LaunchedEffect(roundIdx, sessionSeed) {
                delay(110L)
                runCatching { firstFocus.requestFocus() }
            }

            val choiceLabels = listOf(
                LocalizedText("▲ 上排多", "▲ Top More", "▲ うえ", "▲ 위가 많음").get(language),
                LocalizedText("= 一样多", "= Equal", "= おなじ", "= 똑같음").get(language),
                LocalizedText("▼ 下排多", "▼ Bottom More", "▼ した", "▼ 아래가 많음").get(language)
            )

            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                KidsLevelTopBar(
                    islandTitle = levelTitle.get(language),
                    accentColor = IslandNumberMain,
                    earnedStars = earnedStars,
                    totalStars = totalStars,
                    centerContent = stageStrip
                )
                MascotPromptBubble(
                    title = currentRound.prompt.get(language),
                    subtitle = null,
                    accentColor = IslandNumberMain
                )

                Box(
                    modifier = Modifier
                        .width(620.dp)
                        .height(152.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .background(Color(0xFFE5F4DB))
                        .border(3.dp, IslandNumberMain.copy(alpha = 0.5f), RoundedCornerShape(28.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    ConservationDualRowsCanvas(
                        topCount = currentRound.topCount,
                        bottomCount = currentRound.bottomCount,
                        topWide = currentRound.topWide,
                        bottomWide = currentRound.bottomWide,
                        drawPairingLines = showPairLines || showRescue,
                        modifier = Modifier.size(width = 560.dp, height = 136.dp)
                    )
                }

                key(sessionSeed, roundIdx, currentRound.id) {
                    VoiceChoiceGroup(enabled = !isTransitioning) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (choice in 0..2) {
                            val isTarget = choice == currentRound.correctChoice
                            var focused by remember { mutableStateOf(false) }
                            val pointer = when {
                                isTransitioning && isTarget -> GuidedPointerMode.CELEBRATE
                                isTarget && (currentRound.isGuided || showRescue) -> GuidedPointerMode.FULL_BOUNCE
                                else -> GuidedPointerMode.NONE
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                GuidedCardPointer(
                                    mode = pointer,
                                    accentColor = IslandNumberMain,
                                    isCardFocused = focused
                                )
                                ToyFocusCard(
                                    modifier = (if (choice == 0) Modifier.focusRequester(firstFocus) else Modifier)
                                        .width(196.dp)
                                        .height(98.dp),
                                    baseColor = CreamCard,
                                    depthColor = CreamBorder,
                                    cornerRadius = 24.dp,
                                    focusedScale = 1.09f,
                                    onFocusStateChanged = { focused = it },
                                    onFocused = {
                                        if (choice == 0 && suppressFirstVoice) {
                                            suppressFirstVoice = false
                                        } else if (!isTransitioning) {
                                            audioManager.playFocusTick()
                                            val choiceKey = when (choice) {
                                                0 -> "conserve_opt_top_more"
                                                1 -> "conserve_opt_equal"
                                                else -> "conserve_opt_bottom_more"
                                            }
                                            audioManager.speakByKey(choiceLabels[choice], choiceKey)
                                        }
                                    },
                                    onSelected = {
                                        if (isTransitioning) return@ToyFocusCard
                                        if (isTarget) {
                                            isTransitioning = true
                                            showPairLines = true
                                            if (!currentRound.isGuided) {
                                                earnedStars = (earnedStars + 1).coerceAtMost(totalStars)
                                            }
                                            audioManager.playSuccessChime()
                                            audioManager.speakEncouragement(language)
                                            scope.launch {
                                                audioManager.awaitVoiceAndToddlerBuffer()
                                                if (roundIdx + 1 < rounds.size) {
                                                    roundIdx += 1
                                                } else {
                                                    isComplete = true
                                                }
                                                isTransitioning = false
                                            }
                                        } else {
                                            wrongAttempts += 1
                                            showPairLines = true
                                            audioManager.speakWrongThenReplayQuestion(
                                                scope = scope,
                                                language = language,
                                                questionFallback = currentRound.spoken.get(language),
                                                questionRawKey = currentRound.promptRawKey
                                            )
                                        }
                                    }
                                ) {
                                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        StorybookSymbolText(
                                            text = choiceLabels[choice],
                                            fontSize = 23.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = TextWarmDark
                                        )
                                    }
                                }
                            }
                        }
                    }
                    }
                }

                RemoteGuideBar(hints = strings.guidePlayCompact)
            }
            CelebrationConfettiOverlay(burstKey = earnedStars)
        }
    }
}

@Composable
private fun ConservationDualRowsCanvas(
    topCount: Int,
    bottomCount: Int,
    topWide: Boolean,
    bottomWide: Boolean,
    drawPairingLines: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val minDim = min(w, h)
        val topSpan = if (topWide) w * 0.78f else w * 0.40f
        val botSpan = if (bottomWide) w * 0.78f else w * 0.40f

        fun rowCenters(count: Int, span: Float, y: Float): List<Offset> {
            if (count <= 1) return listOf(Offset(w * 0.5f, y))
            val startX = (w - span) * 0.5f
            val step = span / (count - 1)
            return List(count) { i -> Offset(startX + i * step, y) }
        }

        val topPts = rowCenters(topCount, topSpan, h * 0.28f)
        val botPts = rowCenters(bottomCount, botSpan, h * 0.74f)

        if (drawPairingLines) {
            val lineW = (minDim * 0.032f).coerceIn(1.5f, 4.5f)
            val dashUnit = (minDim * 0.06f).coerceIn(3f, 9f)
            val dash = PathEffect.dashPathEffect(floatArrayOf(dashUnit, dashUnit * 0.75f), 0f)
            for (i in 0 until min(topPts.size, botPts.size)) {
                drawLine(
                    color = Color.White.copy(alpha = 0.72f),
                    start = topPts[i],
                    end = botPts[i],
                    strokeWidth = lineW * 1.55f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = IslandNumberMain,
                    start = topPts[i],
                    end = botPts[i],
                    strokeWidth = lineW,
                    pathEffect = dash,
                    cap = StrokeCap.Round
                )
            }
        }

        val r = h * 0.148f
        topPts.forEach { pt ->
            draw3DPinecone(pt, r, Color(0xFFB56E3B))
        }
        botPts.forEach { pt ->
            draw3DPinecone(pt, r, Color(0xFFD07A2E))
        }
    }
}

@Composable
fun Age4PineconeModeIcon(
    mode: Age4NumberLessonMode,
    modifier: Modifier = Modifier
) {
    when (mode) {
        Age4NumberLessonMode.PINECONE_5_6 -> PineconeConstellationCanvas(
            count = 5,
            pattern = LayoutPattern.DICE,
            modifier = modifier
        )
        Age4NumberLessonMode.PIAGET_CONSERVATION -> ConservationDualRowsCanvas(
            topCount = 4,
            bottomCount = 4,
            topWide = false,
            bottomWide = true,
            drawPairingLines = true,
            modifier = modifier
        )
        Age4NumberLessonMode.STALL_COMPARE_7_8,
        Age4NumberLessonMode.NUMBER_MASTER_GALA -> FruitStallCrateCanvas(
            count = 8,
            fruitColor = Color(0xFFFF8C42),
            showNumberBadge = false,
            highlightExtra = false,
            modifier = modifier
        )
    }
}

@Composable
private fun PineconeConstellationCanvas(
    count: Int,
    pattern: LayoutPattern,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val r = min(w, h) * 0.132f
        val centers: List<Offset> = when (pattern) {
            LayoutPattern.CIRCLE -> List(count) { i ->
                val a = (-90.0 + i * (360.0 / count)) * PI / 180.0
                Offset(w * 0.5f + (w * 0.28f * cos(a)).toFloat(), h * 0.5f + (h * 0.31f * sin(a)).toFloat())
            }
            LayoutPattern.DICE -> when (count) {
                4 -> listOf(
                    Offset(w * 0.32f, h * 0.28f),
                    Offset(w * 0.68f, h * 0.28f),
                    Offset(w * 0.32f, h * 0.72f),
                    Offset(w * 0.68f, h * 0.72f)
                )
                5 -> listOf(
                    Offset(w * 0.30f, h * 0.26f),
                    Offset(w * 0.70f, h * 0.26f),
                    Offset(w * 0.50f, h * 0.50f),
                    Offset(w * 0.30f, h * 0.74f),
                    Offset(w * 0.70f, h * 0.74f)
                )
                else -> listOf(
                    Offset(w * 0.28f, h * 0.28f),
                    Offset(w * 0.50f, h * 0.28f),
                    Offset(w * 0.72f, h * 0.28f),
                    Offset(w * 0.28f, h * 0.72f),
                    Offset(w * 0.50f, h * 0.72f),
                    Offset(w * 0.72f, h * 0.72f)
                ).take(count)
            }
            LayoutPattern.FIVE_FRAME -> {
                val top5 = List(min(5, count)) { i ->
                    Offset(w * (0.18f + i * 0.16f), h * 0.31f)
                }
                val rem = (count - 5).coerceAtLeast(0)
                val bot = List(rem) { i ->
                    Offset(w * (0.18f + i * 0.16f), h * 0.72f)
                }
                top5 + bot
            }
        }
        centers.forEach { pt ->
            draw3DPinecone(pt, r, Color(0xFFB56E3B))
        }
    }
}
