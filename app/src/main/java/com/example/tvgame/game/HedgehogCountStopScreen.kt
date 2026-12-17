package com.example.tvgame.game

import com.example.tvgame.ui.components.StorybookSymbolText
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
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
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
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
import com.example.tvgame.ui.components.drawClayOval
import com.example.tvgame.ui.components.drawClayRoundBlock
import com.example.tvgame.ui.components.drawClaySphere
import com.example.tvgame.ui.components.drawFruitStemAndLeaf
import com.example.tvgame.ui.components.drawPictureBookGroundShadow
import com.example.tvgame.ui.components.drawProportionalCuteFace
import com.example.tvgame.ui.theme.CreamCard
import com.example.tvgame.ui.theme.IslandHomeMain
import com.example.tvgame.ui.theme.IslandNumberMain
import com.example.tvgame.ui.theme.OutlineWarm
import com.example.tvgame.ui.theme.StarGold
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

enum class HedgehogLessonMode {
    /** 2 岁 D9：一颗与许多（不数数，直观感知 1 个 vs 许多集合差异） */
    ONE_AND_MANY,
    /** 3 岁 D2：敲木屋叫 1 和 2（手口一致敲门点数 1 与 2 + 够数按铃停止） */
    CABIN_KNOCK_1_2,
    /** 3 岁 D6：小刺猬背 3 颗果（按数取物 + 够数停手发车） */
    TAKE_UP_TO_3,
    /** 3 岁 D10：4 只小鸭排成行（池塘鸭妈妈唤 2–4 只小黄鸭排队 + 停止控制） */
    TAKE_UP_TO_4
}

internal fun buildHedgehogTargetSequence(
    lessonMode: HedgehogLessonMode,
    seed: Int = 0,
    isQuickReview: Boolean = false
): List<Int> {
    val rng = Random(seed xor lessonMode.ordinal * 19457)
    val (introGuided, quizPool) = when (lessonMode) {
        HedgehogLessonMode.CABIN_KNOCK_1_2 -> 2 to (listOf(1, 2).shuffled(rng) + listOf(if (rng.nextBoolean()) 1 else 2))
        HedgehogLessonMode.TAKE_UP_TO_3 -> 3 to listOf(1, 2, 3).shuffled(rng)
        HedgehogLessonMode.TAKE_UP_TO_4 -> 4 to listOf(2, 3, 4).shuffled(rng)
        HedgehogLessonMode.ONE_AND_MANY -> 1 to listOf(1, 1, 1)
    }
    return if (isQuickReview) quizPool else listOf(introGuided) + quizPool
}

/**
 * 2–3 岁数感核心引擎 `COUNT_STOP`：
 * - 每次进入或重玩按 `sessionSeed` 随机生成目标数量序列（1~2 小兔、1~3 红果子、2~4 小黄鸭、随机左右星空）。
 */
@Composable
fun HedgehogCountStopScreen(
    language: AppLanguage,
    audioManager: KidsAudioManager,
    lessonMode: HedgehogLessonMode,
    levelTitle: LocalizedText,
    onLevelCompleted: (stars: Int) -> Unit,
    onBackToHome: () -> Unit
) {
    if (lessonMode == HedgehogLessonMode.ONE_AND_MANY) {
        OneAndManyStarsScreen(
            language = language,
            audioManager = audioManager,
            levelTitle = levelTitle,
            onLevelCompleted = onLevelCompleted,
            onBackToHome = onBackToHome
        )
        return
    }

    val dailyCtx = LocalDailySessionContext.current
    val isQuickReview = dailyCtx?.quickReview == true
    val strings = AppStringsProvider.get(language)
    val scope = rememberCoroutineScope()
    var sessionSeed by remember(lessonMode) { mutableIntStateOf(Random.nextInt()) }

    val targetSequence = remember(lessonMode, isQuickReview, sessionSeed) {
        buildHedgehogTargetSequence(lessonMode, seed = sessionSeed, isQuickReview = isQuickReview)
    }
    val introTarget = remember(lessonMode) {
        when (lessonMode) {
            HedgehogLessonMode.CABIN_KNOCK_1_2 -> 2
            HedgehogLessonMode.TAKE_UP_TO_3 -> 3
            HedgehogLessonMode.TAKE_UP_TO_4 -> 4
            HedgehogLessonMode.ONE_AND_MANY -> 1
        }
    }
    val totalStars = (if (isQuickReview) targetSequence.size else targetSequence.size - 1).coerceAtLeast(1)

    var inIntro by remember(isQuickReview, lessonMode) {
        mutableStateOf(!isQuickReview)
    }
    var roundIdx by remember(lessonMode, isQuickReview, sessionSeed) { mutableIntStateOf(0) }
    var currentCount by remember(lessonMode, sessionSeed) { mutableIntStateOf(0) }
    var earnedStars by remember(lessonMode, sessionSeed) { mutableIntStateOf(0) }
    var isComplete by remember(lessonMode, sessionSeed) { mutableStateOf(false) }
    var isTransitioning by remember { mutableStateOf(false) }
    var mistakesInRound by remember { mutableIntStateOf(0) }
    var wrongShakeBtn by remember { mutableStateOf<Int?>(null) }
    val runAwayX = remember { Animatable(0f) }

    val isGuidedRound = !isQuickReview && roundIdx == 0
    val targetCount = targetSequence[roundIdx.coerceIn(0, targetSequence.lastIndex)]
    val showRescue = !isGuidedRound && mistakesInRound >= 2

    val stageStrip: @Composable () -> Unit = {
        TeachStageStrip(
            current = when {
                inIntro -> TeachStageStep.WATCH
                isGuidedRound -> TeachStageStep.FOLLOW
                else -> TeachStageStep.QUIZ
            },
            watchLabel = LocalizedText("认", "Meet", "みる", "보기").get(language),
            followLabel = LocalizedText("跟", "Try", "まね", "따라").get(language),
            quizLabel = LocalizedText("测", "Quiz", "テスト", "퀴즈").get(language),
            accentColor = IslandNumberMain,
            showWatchStep = !isQuickReview
        )
    }

    val (roundVoice, roundRawKey) = remember(language, lessonMode, targetCount) {
        when (lessonMode) {
            HedgehogLessonMode.CABIN_KNOCK_1_2 -> {
                val txt = if (targetCount == 1) {
                    LocalizedText(
                        "敲一下木屋门，只叫出一只小兔子，就按右边小铃铛开始玩吧！",
                        "Knock once to call 1 bunny out, then press the green bell!"
                    )
                } else {
                    LocalizedText(
                        "敲两下木屋门，叫出两只小兔子，够两只就按右边小铃铛吧！",
                        "Knock twice to call 2 bunnies out, then press the green bell!"
                    )
                }
                txt.get(language) to "cabin_round_${targetCount}_prompt"
            }
            HedgehogLessonMode.TAKE_UP_TO_4 -> {
                LocalizedText(
                    "唤来 $targetCount 只小黄鸭排成行，排满 $targetCount 只就按绿色小旗子游走吧！",
                    "Call $targetCount little ducks into a row, then press the green flag to swim!"
                ).get(language) to "ducks_round_${targetCount}_prompt"
            }
            else -> {
                LocalizedText(
                    "帮小刺猬背上 $targetCount 颗红果子，装够 $targetCount 颗就按绿色小旗子出发吧！",
                    "Give Hedgehog $targetCount red berries, then press the green flag to go!"
                ).get(language) to "hedgehog_round_${targetCount}_prompt"
            }
        }
    }

    val rewardSticker = remember(lessonMode) {
        when (lessonMode) {
            HedgehogLessonMode.CABIN_KNOCK_1_2 -> StickerId.PEEK_BUNNY
            HedgehogLessonMode.TAKE_UP_TO_4 -> StickerId.FLUFFY_SHEEP
            else -> StickerId.BERRY_HEDGEHOG
        }
    }

    BackHandler {
        audioManager.speakByKey(strings.backToHomeVoice, "back_to_home")
        onBackToHome()
    }

    LaunchedEffect(inIntro, roundIdx, isComplete, language, sessionSeed) {
        if (!isComplete && !inIntro) {
            currentCount = 0
            mistakesInRound = 0
            wrongShakeBtn = null
            runAwayX.snapTo(0f)
            audioManager.speakByKey(roundVoice, roundRawKey)
        }
    }

    StorybookTvScaffold {
        if (isComplete) {
            StickerRewardStage(
                language = language,
                audioManager = audioManager,
                sticker = rewardSticker,
                earnedStars = totalStars,
                accentColor = IslandNumberMain,
                onGrantReward = { onLevelCompleted(totalStars) },
                onBackToHome = onBackToHome,
                onReplay = {
                    sessionSeed += 1
                    inIntro = !isQuickReview
                    roundIdx = 0
                    currentCount = 0
                    earnedStars = 0
                    isComplete = false
                    isTransitioning = false
                }
            )
        } else if (inIntro) {
            CountStopIntroTheater(
                language = language,
                audioManager = audioManager,
                lessonMode = lessonMode,
                targetCount = introTarget,
                topTitle = levelTitle.get(language),
                earnedStars = earnedStars,
                totalStars = totalStars,
                stageBadge = stageStrip,
                isInputLocked = isTransitioning,
                onFinishedIntro = { inIntro = false }
            )
        } else {
            val addFocus = remember(roundIdx, sessionSeed) { FocusRequester() }
            val goFocus = remember(roundIdx, sessionSeed) { FocusRequester() }
            var addFocused by remember { mutableStateOf(false) }
            var goFocused by remember { mutableStateOf(false) }
            var suppressInitialAddTick by remember(roundIdx, sessionSeed) { mutableStateOf(true) }

            val addShake = remember(roundIdx, sessionSeed) { Animatable(0f) }
            val goShake = remember(roundIdx, sessionSeed) { Animatable(0f) }

            LaunchedEffect(roundIdx, sessionSeed) {
                delay(110L)
                runCatching { addFocus.requestFocus() }
            }

            LaunchedEffect(currentCount, isGuidedRound) {
                if (isGuidedRound && currentCount == targetCount && !isTransitioning) {
                    delay(180L)
                    runCatching { goFocus.requestFocus() }
                }
            }

            LaunchedEffect(wrongShakeBtn) {
                if (wrongShakeBtn == 0) {
                    listOf(-14f, 14f, -9f, 9f, 0f).forEach { addShake.animateTo(it, tween(65)) }
                    wrongShakeBtn = null
                } else if (wrongShakeBtn == 1) {
                    listOf(-14f, 14f, -9f, 9f, 0f).forEach { goShake.animateTo(it, tween(65)) }
                    wrongShakeBtn = null
                }
            }

            val needMore = currentCount < targetCount
            val exactMatch = currentCount == targetCount

            val bubblePromptTitle = when (lessonMode) {
                HedgehogLessonMode.CABIN_KNOCK_1_2 -> LocalizedText(
                    "敲门叫出 $targetCount 只小兔子",
                    "Call Out $targetCount Bunnies",
                    "うさぎさん $targetCount ひき",
                    "아기 토끼 ${targetCount}마리 부르기"
                ).get(language)
                HedgehogLessonMode.TAKE_UP_TO_4 -> LocalizedText(
                    "排满 $targetCount 只小黄鸭",
                    "Line Up $targetCount Ducks",
                    "あひるさん $targetCount わ",
                    "아기 오리 ${targetCount}마리 줄서기"
                ).get(language)
                else -> LocalizedText(
                    "需要 $targetCount 颗红果子",
                    "Need $targetCount Berries",
                    "あと ${(targetCount - currentCount).coerceAtLeast(0)} / $targetCount こ",
                    "열매 ${targetCount}개 모으기"
                ).get(language)
            }

            val dotActiveColor = when (lessonMode) {
                HedgehogLessonMode.CABIN_KNOCK_1_2 -> Color(0xFFFF8FAB)
                HedgehogLessonMode.TAKE_UP_TO_4 -> Color(0xFFFFB703)
                else -> Color(0xFFEF5B5B)
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .onPreviewKeyEvent { ev ->
                        if (ev.type == KeyEventType.KeyUp && ev.key == Key.DirectionUp && !isTransitioning) {
                            audioManager.playFocusTick()
                            audioManager.speakByKey(roundVoice, roundRawKey)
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

                MascotPromptBubble(
                    title = bubblePromptTitle,
                    subtitle = null,
                    accentColor = IslandNumberMain,
                    leadingContent = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(18.dp))
                                .background(IslandNumberMain.copy(alpha = 0.16f))
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "$targetCount",
                                fontSize = 28.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = IslandNumberMain
                            )
                            repeat(targetCount) { i ->
                                Box(
                                    modifier = Modifier
                                        .size(13.dp)
                                        .clip(CircleShape)
                                        .background(if (i < currentCount) dotActiveColor else Color(0xFFD5CCB8))
                                )
                            }
                        }
                    }
                )

                val stageBg = when (lessonMode) {
                    HedgehogLessonMode.CABIN_KNOCK_1_2 -> Color(0xFFF6EBD8)
                    HedgehogLessonMode.TAKE_UP_TO_4 -> Color(0xFFD6F2FF)
                    else -> Color(0xFFD6F0C6)
                }
                val stageBorder = when (lessonMode) {
                    HedgehogLessonMode.CABIN_KNOCK_1_2 -> Color(0xFFC89B6E)
                    HedgehogLessonMode.TAKE_UP_TO_4 -> Color(0xFF56B4E9)
                    else -> Color(0xFF8CC482)
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.86f)
                        .height(142.dp)
                        .clip(RoundedCornerShape(32.dp))
                        .background(stageBg)
                        .border(3.5.dp, stageBorder, RoundedCornerShape(32.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    when (lessonMode) {
                        HedgehogLessonMode.CABIN_KNOCK_1_2 -> StorybookCabinKnockCanvas(
                            bunnyCount = currentCount,
                            modifier = Modifier
                                .width(520.dp)
                                .height(130.dp)
                                .offset { IntOffset((runAwayX.value * 0.4f * density).roundToInt(), 0) }
                        )
                        HedgehogLessonMode.TAKE_UP_TO_4 -> StorybookDuckRowPondCanvas(
                            duckCount = currentCount,
                            modifier = Modifier
                                .width(560.dp)
                                .height(130.dp)
                                .offset { IntOffset((runAwayX.value * 0.7f * density).roundToInt(), 0) }
                        )
                        else -> StorybookHedgehogCanvas(
                            berryCount = currentCount,
                            modifier = Modifier
                                .width(230.dp)
                                .height(126.dp)
                                .offset { IntOffset((runAwayX.value * density).roundToInt(), 0) }
                        )
                    }
                }

                key(sessionSeed, roundIdx) {
                    VoiceChoiceGroup(enabled = !isTransitioning) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(38.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val addPointer = if ((isGuidedRound || showRescue) && needMore) {
                            GuidedPointerMode.FULL_BOUNCE
                        } else {
                            GuidedPointerMode.NONE
                        }
                        val goPointer = when {
                            isTransitioning && exactMatch -> GuidedPointerMode.CELEBRATE
                            (isGuidedRound || showRescue) && exactMatch -> GuidedPointerMode.FULL_BOUNCE
                            else -> GuidedPointerMode.NONE
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            GuidedCardPointer(
                                mode = addPointer,
                                accentColor = dotActiveColor,
                                isCardFocused = addFocused
                            )
                            ToyFocusCard(
                                modifier = Modifier
                                    .focusRequester(addFocus)
                                    .focusProperties { right = goFocus }
                                    .width(228.dp)
                                    .height(122.dp)
                                    .offset { IntOffset(addShake.value.roundToInt(), 0) },
                                baseColor = CreamCard,
                                depthColor = dotActiveColor.copy(alpha = 0.55f),
                                cornerRadius = 30.dp,
                                focusedScale = 1.09f,
                                selectedRingColor = if (addPointer == GuidedPointerMode.FULL_BOUNCE) dotActiveColor else null,
                                onFocusStateChanged = { addFocused = it },
                                onFocused = {
                                    if (suppressInitialAddTick) {
                                        suppressInitialAddTick = false
                                    } else if (!isTransitioning) {
                                        audioManager.playFocusTick()
                                        if (currentCount > 0) {
                                            val (lbl, key) = when (lessonMode) {
                                                HedgehogLessonMode.CABIN_KNOCK_1_2 ->
                                                    LocalizedText("再敲一下门", "Knock once more").get(language) to "cabin_opt_knock_door"
                                                HedgehogLessonMode.TAKE_UP_TO_4 ->
                                                    LocalizedText("再唤一只小鸭", "Call one duckling").get(language) to "ducks_opt_call_duck"
                                                else ->
                                                    LocalizedText("再放一颗红果子", "Add one berry").get(language) to "hedgehog_opt_add_berry"
                                            }
                                            audioManager.speakByKey(lbl, key)
                                        }
                                    }
                                },
                                onSelected = {
                                    if (isTransitioning) return@ToyFocusCard
                                    if (currentCount < targetCount) {
                                        val next = currentCount + 1
                                        currentCount = next
                                        audioManager.playFocusTick()
                                        if (next == targetCount) {
                                            audioManager.playSuccessChime()
                                            val (enoughLine, enoughKey) = when (lessonMode) {
                                                HedgehogLessonMode.CABIN_KNOCK_1_2 -> LocalizedText(
                                                    "$next！出来 $targetCount 只小兔子啦，快按右边绿色小铃铛吧！",
                                                    "$next! $targetCount bunnies are out! Now press the green bell!"
                                                ).get(language) to "cabin_enough_$targetCount"
                                                HedgehogLessonMode.TAKE_UP_TO_4 -> LocalizedText(
                                                    "$next！$targetCount 只小鸭排好队啦，快按右边绿色小旗子出发吧！",
                                                    "$next! $targetCount ducklings in a row! Press the green flag to swim!"
                                                ).get(language) to "ducks_enough_$targetCount"
                                                else -> LocalizedText(
                                                    "$next！够 $targetCount 颗啦，快按右边绿色小旗子出发吧！",
                                                    "$next! That's $targetCount berries! Press the green flag to go!"
                                                ).get(language) to "hedgehog_enough_$targetCount"
                                            }
                                            audioManager.speakByKey(enoughLine, enoughKey)
                                        } else {
                                            audioManager.speakByKey("$next", "num_$next")
                                        }
                                    } else {
                                        mistakesInRound += 1
                                        wrongShakeBtn = 0
                                        audioManager.playGentleRetry()
                                        val (overLine, overKey) = when (lessonMode) {
                                            HedgehogLessonMode.CABIN_KNOCK_1_2 -> LocalizedText(
                                                "已经出来 $targetCount 只啦，不用再敲咯，快按右边绿色小铃铛吧！",
                                                "$targetCount bunnies are already out! Stop knocking and press the green bell!"
                                            ).get(language) to "cabin_over_$targetCount"
                                            HedgehogLessonMode.TAKE_UP_TO_4 -> LocalizedText(
                                                "已经有 $targetCount 只小鸭啦，不用再唤咯，快按右边小旗子游走吧！",
                                                "Already $targetCount ducklings in line! Press the green flag to swim!"
                                            ).get(language) to "ducks_over_$targetCount"
                                            else -> LocalizedText(
                                                "已经有 $targetCount 颗果子啦，不能再多装咯，快按右边绿色小旗子出发吧！",
                                                "Already $targetCount berries! Stop adding and press the green flag to go!"
                                            ).get(language) to "hedgehog_over_$targetCount"
                                        }
                                        audioManager.speakByKey(overLine, overKey)
                                    }
                                }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AddActionBadgeGlyph(
                                        lessonMode = lessonMode,
                                        modifier = Modifier.size(60.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "+1",
                                        fontSize = 38.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (lessonMode == HedgehogLessonMode.TAKE_UP_TO_4) Color(0xFFE08E00) else Color(0xFFEF5B5B)
                                    )
                                }
                            }
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            GuidedCardPointer(
                                mode = goPointer,
                                accentColor = IslandHomeMain,
                                isCardFocused = goFocused
                            )
                            ToyFocusCard(
                                modifier = Modifier
                                    .focusRequester(goFocus)
                                    .focusProperties { left = addFocus }
                                    .width(228.dp)
                                    .height(122.dp)
                                    .offset { IntOffset(goShake.value.roundToInt(), 0) },
                                baseColor = if (exactMatch) Color(0xFFE6F8EE) else CreamCard,
                                depthColor = IslandHomeMain.copy(alpha = 0.55f),
                                cornerRadius = 30.dp,
                                focusedScale = 1.09f,
                                selectedRingColor = if (exactMatch) IslandHomeMain else null,
                                onFocusStateChanged = { goFocused = it },
                                onFocused = {
                                    if (!isTransitioning) {
                                        audioManager.playFocusTick()
                                        if (!isGuidedRound || currentCount != targetCount) {
                                            val (goLbl, goKey) = if (lessonMode == HedgehogLessonMode.CABIN_KNOCK_1_2) {
                                                LocalizedText("够啦出来玩", "Come out and play").get(language) to "cabin_opt_ring_bell"
                                            } else {
                                                LocalizedText("够啦出发", "Ready to go").get(language) to "hedgehog_opt_go_flag"
                                            }
                                            audioManager.speakByKey(goLbl, goKey)
                                        }
                                    }
                                },
                                onSelected = {
                                    if (isTransitioning) return@ToyFocusCard
                                    if (currentCount == targetCount) {
                                        isTransitioning = true
                                        if (!isGuidedRound) {
                                            earnedStars = (earnedStars + 1).coerceAtMost(totalStars)
                                        }
                                        val celebrationStartMs = audioManager.nowMonoMs()
                                        audioManager.playSuccessChime()
                                        audioManager.speakEncouragement(language)
                                        scope.launch {
                                            runAwayX.animateTo(220f, tween(700))
                                            audioManager.awaitVoiceAndToddlerBuffer(
                                                startedAtMonoMs = celebrationStartMs
                                            )
                                            if (roundIdx + 1 < targetSequence.size) {
                                                roundIdx += 1
                                            } else {
                                                isComplete = true
                                            }
                                            isTransitioning = false
                                        }
                                    } else {
                                        mistakesInRound += 1
                                        wrongShakeBtn = 1
                                        audioManager.playGentleRetry()
                                        val (underLine, underKey) = when (lessonMode) {
                                            HedgehogLessonMode.CABIN_KNOCK_1_2 -> LocalizedText(
                                                "还不够哦，需要敲出 $targetCount 只小兔子才能开始玩！",
                                                "Not enough yet! Call out $targetCount bunnies first!"
                                            ).get(language) to "cabin_under_${currentCount}_of_${targetCount}"
                                            HedgehogLessonMode.TAKE_UP_TO_4 -> LocalizedText(
                                                "还不够哦，需要排满 $targetCount 只小鸭才能出发！",
                                                "Not enough yet! Line up $targetCount ducklings first!"
                                            ).get(language) to "ducks_under_${currentCount}_of_${targetCount}"
                                            else -> LocalizedText(
                                                "还不够哦，现在只有 $currentCount 颗，需要装满 $targetCount 颗才能出发！",
                                                "Not enough yet! Only $currentCount—Hedgehog needs $targetCount berries!"
                                            ).get(language) to "hedgehog_under_${currentCount}_of_${targetCount}"
                                        }
                                        audioManager.speakByKey(underLine, underKey)
                                    }
                                }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    GoFlagGlyph(
                                        tint = IslandHomeMain,
                                        modifier = Modifier.size(56.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    StorybookSymbolText(
                                        text = "GO ▶",
                                        fontSize = 28.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = IslandHomeMain
                                    )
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
private fun CountStopIntroTheater(
    language: AppLanguage,
    audioManager: KidsAudioManager,
    lessonMode: HedgehogLessonMode,
    targetCount: Int,
    topTitle: String,
    earnedStars: Int,
    totalStars: Int,
    stageBadge: @Composable () -> Unit,
    isInputLocked: Boolean,
    onFinishedIntro: () -> Unit
) {
    val stageFocus = remember { FocusRequester() }
    val scope = rememberCoroutineScope()
    var count by remember { mutableIntStateOf(0) }
    var isAnimating by remember { mutableStateOf(false) }

    val (inviteVoice, inviteRawKey) = remember(language, lessonMode, targetCount) {
        when (lessonMode) {
            HedgehogLessonMode.CABIN_KNOCK_1_2 -> LocalizedText(
                "小兔子躲在森林木屋里啦！每按一次确认键敲一下门，叫出两只小兔子吧！",
                "Little bunnies are inside the log cabin! Press OK to knock and call out 2 bunnies!"
            ).get(language) to "cabin_knock_12_intro"
            HedgehogLessonMode.TAKE_UP_TO_4 -> LocalizedText(
                "鸭妈妈要去池塘游泳啦！每按一次确认键唤来一只小黄鸭，排满四只出发吧！",
                "Mama Duck is going for a swim! Press OK one by one to line up 4 little ducks!"
            ).get(language) to "ducks_row_4_intro"
            else -> LocalizedText(
                "小刺猬肚子饿啦！每按一次确认键就扎一粒果子，装满数字就停手出发哦！",
                "Hungry Hedgehog! Press OK to pick one berry at a time, and stop on the target number!"
            ).get(language) to "count_hedgehog_intro"
        }
    }

    val (doneVoice, doneRawKey) = remember(language, lessonMode, targetCount) {
        when (lessonMode) {
            HedgehogLessonMode.CABIN_KNOCK_1_2 -> LocalizedText(
                "咚咚两下，跑出来两只小兔子！再按一次确认键亲自来敲门吧！",
                "Knock knock, 2 little bunnies hopped out! Press OK again to try it yourself!"
            ).get(language) to "cabin_intro_done_2"
            HedgehogLessonMode.TAKE_UP_TO_4 -> LocalizedText(
                "一二三四！四只小黄鸭排成整齐一排啦！再按确认键亲自唤小鸭吧！",
                "One, two, three, four! 4 little ducks in a neat row! Press OK to play!"
            ).get(language) to "ducks_intro_done_4"
            else -> LocalizedText(
                "太棒啦！不多不少正好 $targetCount 颗红果子！再按一次确认键亲自试试吧！",
                "Awesome! Exactly $targetCount red berries! Press OK again to try it yourself!"
            ).get(language) to "hedgehog_intro_done_$targetCount"
        }
    }

    LaunchedEffect(Unit) {
        delay(80L)
        runCatching { stageFocus.requestFocus() }
        audioManager.speakByKey(inviteVoice, inviteRawKey)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .onPreviewKeyEvent { ev ->
                if (ev.type == KeyEventType.KeyUp && ev.key == Key.DirectionUp) {
                    audioManager.playFocusTick()
                    if (count < targetCount) {
                        audioManager.speakByKey(inviteVoice, inviteRawKey)
                    } else {
                        audioManager.speakByKey(doneVoice, doneRawKey)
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
            islandTitle = topTitle,
            accentColor = IslandNumberMain,
            earnedStars = earnedStars,
            totalStars = totalStars,
            centerContent = stageBadge
        )

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            GuidedCardPointer(
                mode = if (count < targetCount) GuidedPointerMode.FULL_BOUNCE else GuidedPointerMode.CELEBRATE,
                accentColor = IslandNumberMain,
                isCardFocused = false
            )

            ToyFocusCard(
                modifier = Modifier
                    .focusRequester(stageFocus)
                    .width(752.dp)
                    .height(312.dp),
                baseColor = Color(0xFFF3FBE9),
                depthColor = IslandNumberMain.copy(alpha = 0.55f),
                cornerRadius = 38.dp,
                focusedScale = 1.03f,
                selectedRingColor = IslandNumberMain,
                onSelected = {
                    if (isInputLocked || isAnimating) return@ToyFocusCard
                    if (count < targetCount) {
                        isAnimating = true
                        val next = count + 1
                        count = next
                        scope.launch {
                            audioManager.playFocusTick()
                            audioManager.speakByKey("$next", "num_$next")
                            if (next >= targetCount) {
                                delay(420L)
                                audioManager.playSuccessChime()
                                audioManager.speakByKey(doneVoice, doneRawKey)
                            } else {
                                delay(200L)
                            }
                            isAnimating = false
                        }
                    } else {
                        isAnimating = true
                        audioManager.playSuccessChime()
                        onFinishedIntro()
                    }
                }
            ) {
                val bgColors = when (lessonMode) {
                    HedgehogLessonMode.CABIN_KNOCK_1_2 ->
                        listOf(Color(0xFFFFF4E0), Color(0xFFF5E6CC), Color(0xFFD6EBC2))
                    HedgehogLessonMode.TAKE_UP_TO_4 ->
                        listOf(Color(0xFFE6F7FF), Color(0xFFBFE8FF), Color(0xFF8CD3F8))
                    else ->
                        listOf(Color(0xFFE7F7FF), Color(0xFFDDF3CB), Color(0xFFBDE4A5))
                }

                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(colors = bgColors))
                        .padding(horizontal = 36.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (count >= targetCount) {
                            RotatingSunburst(color = StarGold, modifier = Modifier.size(220.dp))
                        }
                        when (lessonMode) {
                            HedgehogLessonMode.CABIN_KNOCK_1_2 -> StorybookCabinKnockCanvas(
                                bunnyCount = count,
                                modifier = Modifier
                                    .width(420.dp)
                                    .height(190.dp)
                            )
                            HedgehogLessonMode.TAKE_UP_TO_4 -> StorybookDuckRowPondCanvas(
                                duckCount = count,
                                modifier = Modifier
                                    .width(440.dp)
                                    .height(186.dp)
                            )
                            else -> StorybookHedgehogCanvas(
                                berryCount = count,
                                modifier = Modifier
                                    .width(280.dp)
                                    .height(168.dp)
                            )
                        }
                    }

                    Surface(
                        color = CreamCard,
                        shape = RoundedCornerShape(30.dp),
                        modifier = Modifier
                            .width(152.dp)
                            .height(160.dp)
                            .border(4.dp, IslandNumberMain, RoundedCornerShape(30.dp))
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "$count / $targetCount",
                                fontSize = 38.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = IslandNumberMain
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                repeat(targetCount) { idx ->
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (idx < count) Color(0xFFEF5B5B) else Color(0xFFD8D0C1)
                                            )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        RemoteGuideBar(hints = listOf("● OK", "▲ 🔊", "↩"))
    }
}

/**
 * 2 岁 D9「一颗星与许多星」（每次进入随机提问顺序与左右夜空位置）
 */
@Composable
private fun OneAndManyStarsScreen(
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

    val roundsData = remember(isQuickReview, sessionSeed) {
        val rng = Random(sessionSeed)
        val quizAsks = listOf(true, false, rng.nextBoolean()).shuffled(rng)
        val asks = if (isQuickReview) quizAsks else listOf(rng.nextBoolean()) + quizAsks
        asks.map { askOne -> askOne to rng.nextBoolean() }
    }
    val totalStars = (if (isQuickReview) roundsData.size else (roundsData.size - 1)).coerceAtLeast(1)

    var inIntro by remember(isQuickReview) { mutableStateOf(!isQuickReview) }
    var roundIdx by remember(isQuickReview, sessionSeed) { mutableIntStateOf(0) }
    var earnedStars by remember(sessionSeed) { mutableIntStateOf(0) }
    var isComplete by remember(sessionSeed) { mutableStateOf(false) }
    var isTransitioning by remember { mutableStateOf(false) }
    var celebratingSide by remember { mutableStateOf<Int?>(null) }

    val isGuided = !isQuickReview && roundIdx == 0
    val (askSingle, oneOnLeft) = roundsData[roundIdx.coerceIn(0, roundsData.lastIndex)]

    val promptText = if (askSingle) {
        LocalizedText("找一找：哪边只有「1 颗」小星星？", "Which sky has ONLY ONE star?")
    } else {
        LocalizedText("找一找：哪边有「许多」小星星？", "Which sky has MANY stars?")
    }
    val promptRawKey = if (askSingle) "one_many_ask_one_prompt" else "one_many_ask_many_prompt"

    BackHandler {
        audioManager.speakByKey(strings.backToHomeVoice, "back_to_home")
        onBackToHome()
    }

    LaunchedEffect(inIntro, roundIdx, isComplete, language, sessionSeed) {
        if (!isComplete) {
            if (inIntro) {
                audioManager.speakByKey(
                    LocalizedText(
                        "看夜空里，左边只有一颗大星星，右边有许多小星星！按确认键找一找吧！",
                        "Look at the night sky! One big star on one side, and many stars on the other! Press OK to play!"
                    ).get(language),
                    "count_one_many_intro"
                )
            } else {
                celebratingSide = null
                audioManager.speakByKey(promptText.get(language), promptRawKey)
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
                    totalStars = totalStars
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    GuidedCardPointer(
                        mode = GuidedPointerMode.FULL_BOUNCE,
                        accentColor = StarGold,
                        isCardFocused = false
                    )
                    ToyFocusCard(
                        modifier = Modifier
                            .focusRequester(focus)
                            .width(720.dp)
                            .height(296.dp),
                        baseColor = Color(0xFF233554),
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
                            StarClusterSkyCanvas(isSingle = true, modifier = Modifier.size(210.dp))
                            StarClusterSkyCanvas(isSingle = false, modifier = Modifier.size(210.dp))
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
                    totalStars = totalStars
                )
                MascotPromptBubble(
                    title = promptText.get(language),
                    subtitle = null,
                    accentColor = IslandNumberMain
                )

                key(sessionSeed, roundIdx) {
                    VoiceChoiceGroup(enabled = !isTransitioning && celebratingSide == null) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(40.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (side in 0..1) {
                            val sideIsSingle = if (side == 0) oneOnLeft else !oneOnLeft
                            val isTarget = sideIsSingle == askSingle
                            var focused by remember(roundIdx, side) { mutableStateOf(false) }
                            val pointer = when {
                                celebratingSide == side -> GuidedPointerMode.CELEBRATE
                                isGuided && isTarget -> GuidedPointerMode.FULL_BOUNCE
                                else -> GuidedPointerMode.NONE
                            }

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                GuidedCardPointer(
                                    mode = pointer,
                                    accentColor = StarGold,
                                    isCardFocused = focused
                                )
                                ToyFocusCard(
                                    modifier = (if (side == 0) Modifier.focusRequester(firstFocus) else Modifier)
                                        .width(248.dp)
                                        .height(210.dp),
                                    baseColor = Color(0xFF243757),
                                    depthColor = if (celebratingSide == side) StarGold else IslandNumberMain,
                                    cornerRadius = 34.dp,
                                    focusedScale = 1.09f,
                                    onFocusStateChanged = { focused = it },
                                    onFocused = {
                                        if (side == 0 && suppressFirstVoice) {
                                            suppressFirstVoice = false
                                        } else if (!isTransitioning) {
                                            audioManager.playFocusTick()
                                            val optLabel = if (sideIsSingle) {
                                                LocalizedText("一颗大星星", "One big star")
                                            } else {
                                                LocalizedText("许多小星星", "Many little stars")
                                            }
                                            val optKey = if (sideIsSingle) "one_many_opt_one" else "one_many_opt_many"
                                            audioManager.speakByKey(optLabel.get(language), optKey)
                                        }
                                    },
                                    onSelected = {
                                        if (isTransitioning) return@ToyFocusCard
                                        if (isTarget) {
                                            isTransitioning = true
                                            celebratingSide = side
                                            if (!isGuided) earnedStars = (earnedStars + 1).coerceAtMost(totalStars)
                                            audioManager.playSuccessChime()
                                            audioManager.speakEncouragement(language)
                                            scope.launch {
                                                audioManager.awaitVoiceAndToddlerBuffer()
                                                if (roundIdx + 1 < roundsData.size) {
                                                    roundIdx += 1
                                                } else {
                                                    isComplete = true
                                                }
                                                isTransitioning = false
                                            }
                                        } else {
                                            audioManager.speakWrongThenReplayQuestion(
                                                scope = scope,
                                                language = language,
                                                questionFallback = promptText.get(language),
                                                questionRawKey = promptRawKey
                                            )
                                        }
                                    }
                                ) {
                                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        StarClusterSkyCanvas(isSingle = sideIsSingle, modifier = Modifier.size(176.dp))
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
fun CountStopModeIcon(
    mode: HedgehogLessonMode,
    modifier: Modifier = Modifier
) {
    when (mode) {
        HedgehogLessonMode.ONE_AND_MANY -> StorybookHedgehogCanvas(berryCount = 1, modifier = modifier)
        HedgehogLessonMode.CABIN_KNOCK_1_2 -> StorybookCabinKnockCanvas(bunnyCount = 2, modifier = modifier)
        HedgehogLessonMode.TAKE_UP_TO_3 -> StorybookHedgehogCanvas(berryCount = 3, modifier = modifier)
        HedgehogLessonMode.TAKE_UP_TO_4 -> StorybookDuckRowPondCanvas(duckCount = 4, modifier = modifier)
    }
}

@Composable
fun StorybookCabinKnockCanvas(
    bunnyCount: Int,
    modifier: Modifier = Modifier
) {
    val popAnim by animateFloatAsState(
        targetValue = bunnyCount.toFloat(),
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "cabin_bunnies"
    )
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cabinLeft = w * 0.07f
        val cabinW = w * 0.35f

        drawPictureBookGroundShadow(cabinLeft + cabinW * 0.5f, h * 0.91f, cabinW * 1.12f, h * 0.11f, alpha = 0.20f)

        // 3D 烟囱与小烟团
        drawClayRoundBlock(
            topLeft = Offset(cabinLeft + cabinW * 0.72f, h * 0.12f),
            blockSize = Size(cabinW * 0.16f, h * 0.22f),
            baseColor = Color(0xFFB55D44),
            cornerRadius = h * 0.03f
        )
        drawClaySphere(Offset(cabinLeft + cabinW * 0.82f, h * 0.07f), h * 0.042f, Color(0xFFFDFBF7))

        // 3D 原木小屋墙体 + 原木横纹
        drawClayRoundBlock(
            topLeft = Offset(cabinLeft, h * 0.37f),
            blockSize = Size(cabinW, h * 0.53f),
            baseColor = Color(0xFFD99B66),
            cornerRadius = h * 0.08f
        )
        val grooveStroke = (h * 0.016f).coerceIn(1f, 3f)
        for (row in 1..2) {
            val gy = h * (0.37f + row * 0.16f)
            drawLine(
                color = Color(0xFFA86F40).copy(alpha = 0.55f),
                start = Offset(cabinLeft + cabinW * 0.06f, gy),
                end = Offset(cabinLeft + cabinW * 0.94f, gy),
                strokeWidth = grooveStroke,
                cap = StrokeCap.Round
            )
        }

        // 立体双坡红瓦屋顶（阴影层 + 渐变主体 + 屋檐高光）
        val roofShadow = Path().apply {
            moveTo(cabinLeft + cabinW * 0.5f, h * 0.09f)
            lineTo(cabinLeft - w * 0.042f, h * 0.425f)
            lineTo(cabinLeft + cabinW + w * 0.042f, h * 0.425f)
            close()
        }
        drawPath(roofShadow, Color(0xFF9C3323))
        val roof = Path().apply {
            moveTo(cabinLeft + cabinW * 0.5f, h * 0.07f)
            lineTo(cabinLeft - w * 0.042f, h * 0.40f)
            lineTo(cabinLeft + cabinW + w * 0.042f, h * 0.40f)
            close()
        }
        drawPath(
            path = roof,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFF2735B), Color(0xFFD6533D), Color(0xFFB33C29)),
                start = Offset(cabinLeft, h * 0.08f),
                end = Offset(cabinLeft + cabinW, h * 0.40f)
            )
        )
        drawLine(
            color = Color.White.copy(alpha = 0.38f),
            start = Offset(cabinLeft + cabinW * 0.48f, h * 0.11f),
            end = Offset(cabinLeft + w * 0.01f, h * 0.37f),
            strokeWidth = (h * 0.025f).coerceIn(1.4f, 4f),
            cap = StrokeCap.Round
        )

        // 3D 橡木拱门与金色门环
        drawClayRoundBlock(
            topLeft = Offset(cabinLeft + cabinW * 0.31f, h * 0.49f),
            blockSize = Size(cabinW * 0.38f, h * 0.41f),
            baseColor = Color(0xFF7D4F2B),
            cornerRadius = h * 0.09f
        )
        val knockerCenter = Offset(cabinLeft + cabinW * 0.56f, h * 0.69f)
        drawCircle(
            color = StarGold,
            radius = h * 0.042f,
            center = knockerCenter,
            style = Stroke(width = (h * 0.022f).coerceIn(1.5f, 4f))
        )
        drawClaySphere(Offset(knockerCenter.x, knockerCenter.y - h * 0.038f), h * 0.022f, StarGold)

        // 蹦出的立体黏土小白兔
        val slots = listOf(w * 0.60f, w * 0.82f)
        for (i in 0 until bunnyCount.coerceIn(0, slots.size)) {
            val sc = (popAnim - i).coerceIn(0.3f, 1f)
            val bx = slots[i]
            val by = h * 0.66f
            val r = h * 0.185f * sc

            drawPictureBookGroundShadow(bx, by + r * 1.32f, r * 1.9f, r * 0.38f, alpha = 0.18f)
            // 立体兔耳朵
            drawClayOval(Offset(bx - r * 0.78f, by - r * 2.12f), Size(r * 0.60f, r * 1.38f), Color(0xFFFFFCF7))
            drawClayOval(Offset(bx - r * 0.62f, by - r * 1.86f), Size(r * 0.28f, r * 0.86f), Color(0xFFFFAFCC), highlightAlpha = 0.22f)
            drawClayOval(Offset(bx + r * 0.18f, by - r * 2.12f), Size(r * 0.60f, r * 1.38f), Color(0xFFFFFCF7))
            drawClayOval(Offset(bx + r * 0.34f, by - r * 1.86f), Size(r * 0.28f, r * 0.86f), Color(0xFFFFAFCC), highlightAlpha = 0.22f)
            // 圆滚滚小身体 + 兔头
            drawClayOval(Offset(bx - r * 0.72f, by + r * 0.52f), Size(r * 1.44f, r * 0.84f), Color(0xFFFFF8EE))
            drawClaySphere(Offset(bx, by), r, Color(0xFFFFFCF7))
            drawProportionalCuteFace(Offset(bx, by + r * 0.05f), r * 0.52f, eyeColor = OutlineWarm)
            drawClaySphere(Offset(bx, by + r * 0.06f), r * 0.14f, Color(0xFFFF7597))
        }
    }
}

@Composable
fun StorybookDuckRowPondCanvas(
    duckCount: Int,
    modifier: Modifier = Modifier
) {
    val duckPop by animateFloatAsState(
        targetValue = duckCount.toFloat(),
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "pond_ducks"
    )
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val rippleStroke = (h * 0.024f).coerceIn(1.4f, 4f)

        // 池塘水波底光与立体睡莲叶
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFB5ECFF).copy(alpha = 0.55f), Color.Transparent),
                center = Offset(w * 0.52f, h * 0.80f),
                radius = w * 0.46f
            ),
            topLeft = Offset(w * 0.06f, h * 0.64f),
            size = Size(w * 0.88f, h * 0.28f)
        )
        drawClayOval(Offset(w * 0.02f, h * 0.71f), Size(w * 0.14f, h * 0.16f), Color(0xFF52B788))
        drawClaySphere(Offset(w * 0.08f, h * 0.72f), h * 0.045f, Color(0xFFFF8FAB))
        drawLine(
            color = Color.White.copy(alpha = 0.70f),
            start = Offset(w * 0.14f, h * 0.85f),
            end = Offset(w * 0.92f, h * 0.85f),
            strokeWidth = rippleStroke,
            cap = StrokeCap.Round
        )

        fun drawCuteDuck(cx: Float, cy: Float, bodyR: Float, isMama: Boolean) {
            val yellow = if (isMama) Color(0xFFFFB703) else Color(0xFFFFD166)
            val wingYellow = if (isMama) Color(0xFFF49D00) else Color(0xFFFFBE3D)

            // 水面倒影阴影
            drawOval(
                color = Color(0xFF2B8CBE).copy(alpha = 0.22f),
                topLeft = Offset(cx - bodyR * 1.15f, cy + bodyR * 0.62f),
                size = Size(bodyR * 2.25f, bodyR * 0.36f)
            )
            // 翘起的小鸭尾羽
            val tail = Path().apply {
                moveTo(cx - bodyR * 0.92f, cy - bodyR * 0.10f)
                lineTo(cx - bodyR * 1.38f, cy - bodyR * 0.58f)
                lineTo(cx - bodyR * 0.72f, cy - bodyR * 0.46f)
                close()
            }
            drawPath(tail, wingYellow)

            // 3D 黏土鸭身与侧翼
            drawClayOval(
                topLeft = Offset(cx - bodyR * 1.15f, cy - bodyR * 0.54f),
                ovalSize = Size(bodyR * 2.20f, bodyR * 1.36f),
                baseColor = yellow
            )
            drawClayOval(
                topLeft = Offset(cx - bodyR * 0.66f, cy - bodyR * 0.18f),
                ovalSize = Size(bodyR * 1.12f, bodyR * 0.68f),
                baseColor = wingYellow,
                highlightAlpha = 0.32f
            )

            // 3D 鸭头、呆毛与立体扁扁橘嘴
            val headCenter = Offset(cx + bodyR * 0.56f, cy - bodyR * 0.76f)
            val headR = bodyR * 0.72f
            if (isMama) {
                drawClayOval(
                    topLeft = Offset(headCenter.x - headR * 0.35f, headCenter.y - headR * 1.24f),
                    ovalSize = Size(headR * 0.52f, headR * 0.38f),
                    baseColor = yellow
                )
            }
            val beak = Path().apply {
                moveTo(headCenter.x + headR * 0.68f, headCenter.y - headR * 0.24f)
                quadraticTo(headCenter.x + headR * 1.56f, headCenter.y + headR * 0.04f, headCenter.x + headR * 0.68f, headCenter.y + headR * 0.34f)
                close()
            }
            drawPath(
                path = beak,
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFFFF8533), Color(0xFFFB5607), Color(0xFFD94100)),
                    start = Offset(headCenter.x + headR * 0.65f, headCenter.y - headR * 0.25f),
                    end = Offset(headCenter.x + headR * 1.45f, headCenter.y + headR * 0.35f)
                )
            )
            drawClaySphere(headCenter, headR, yellow)

            val eyeCenter = Offset(headCenter.x + headR * 0.24f, headCenter.y - headR * 0.15f)
            val eyeR = headR * 0.19f
            drawCircle(OutlineWarm, radius = eyeR, center = eyeCenter)
            drawCircle(Color.White, radius = (eyeR * 0.40f).coerceAtLeast(0.8f), center = eyeCenter + Offset(-eyeR * 0.26f, -eyeR * 0.28f))
            drawCircle(Color(0xFFFF8FAB).copy(alpha = 0.68f), radius = headR * 0.19f, center = Offset(headCenter.x + headR * 0.08f, headCenter.y + headR * 0.20f))
        }

        drawCuteDuck(cx = w * 0.18f, cy = h * 0.59f, bodyR = h * 0.21f, isMama = true)

        val duckSlots = listOf(w * 0.39f, w * 0.54f, w * 0.69f, w * 0.84f)
        for (i in 0 until duckCount.coerceIn(0, duckSlots.size)) {
            val sc = (duckPop - i).coerceIn(0.3f, 1f)
            drawCuteDuck(
                cx = duckSlots[i],
                cy = h * 0.64f,
                bodyR = h * 0.145f * sc,
                isMama = false
            )
        }
    }
}

@Composable
private fun AddActionBadgeGlyph(
    lessonMode: HedgehogLessonMode,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawPictureBookGroundShadow(w * 0.50f, h * 0.90f, w * 0.58f, h * 0.10f, alpha = 0.16f)
        when (lessonMode) {
            HedgehogLessonMode.CABIN_KNOCK_1_2 -> {
                drawClayRoundBlock(
                    topLeft = Offset(w * 0.18f, h * 0.12f),
                    blockSize = Size(w * 0.64f, h * 0.76f),
                    baseColor = Color(0xFFC98850),
                    cornerRadius = w * 0.18f
                )
                val ringStroke = (w * 0.085f).coerceIn(2f, 6f)
                drawCircle(
                    color = Color(0xFF7D4F2B).copy(alpha = 0.35f),
                    radius = w * 0.14f,
                    center = Offset(w * 0.50f, h * 0.55f),
                    style = Stroke(width = ringStroke)
                )
                drawCircle(
                    color = StarGold,
                    radius = w * 0.14f,
                    center = Offset(w * 0.50f, h * 0.52f),
                    style = Stroke(width = ringStroke)
                )
                drawClaySphere(Offset(w * 0.50f, h * 0.38f), w * 0.075f, StarGold)
            }
            HedgehogLessonMode.TAKE_UP_TO_4 -> {
                val beak = Path().apply {
                    moveTo(w * 0.68f, h * 0.43f)
                    quadraticTo(w * 0.98f, h * 0.53f, w * 0.68f, h * 0.63f)
                    close()
                }
                drawPath(beak, Color(0xFFFB5607))
                drawClaySphere(Offset(w * 0.46f, h * 0.53f), w * 0.32f, Color(0xFFFFD166))
                val eyeC = Offset(w * 0.56f, h * 0.46f)
                val eyeR = w * 0.058f
                drawCircle(OutlineWarm, radius = eyeR, center = eyeC)
                drawCircle(Color.White, radius = (eyeR * 0.40f).coerceAtLeast(0.8f), center = eyeC + Offset(-eyeR * 0.26f, -eyeR * 0.26f))
                drawCircle(Color(0xFFFF8FAB).copy(alpha = 0.7f), radius = w * 0.06f, center = Offset(w * 0.50f, h * 0.58f))
            }
            else -> {
                drawFruitStemAndLeaf(
                    stemTop = Offset(w * 0.50f, h * 0.12f),
                    stemBottom = Offset(w * 0.50f, h * 0.28f),
                    leafTopLeft = Offset(w * 0.51f, h * 0.12f),
                    leafSize = Size(w * 0.26f, h * 0.15f)
                )
                drawClaySphere(Offset(w * 0.50f, h * 0.56f), w * 0.33f, Color(0xFFEF5B5B))
            }
        }
    }
}

@Composable
fun StorybookHedgehogCanvas(
    berryCount: Int,
    modifier: Modifier = Modifier
) {
    val berryPop by animateFloatAsState(
        targetValue = berryCount.toFloat(),
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "hedgehog_berries"
    )
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawPictureBookGroundShadow(w * 0.50f, h * 0.90f, w * 0.70f, h * 0.13f, alpha = 0.20f)

        // 3D 小脚丫
        drawClayOval(Offset(w * 0.28f, h * 0.78f), Size(w * 0.13f, h * 0.10f), Color(0xFFE6C39E))
        drawClayOval(Offset(w * 0.54f, h * 0.78f), Size(w * 0.13f, h * 0.10f), Color(0xFFE6C39E))

        // 立体层叠刺球簇
        val spineDark = Color(0xFF7D5337)
        val spineMid = Color(0xFF9C6B49)
        for (i in 0..8) {
            val angle = (-158.0 + i * 17.5) * PI / 180.0
            val cx = w * 0.44f + (w * 0.25f * cos(angle)).toFloat()
            val cy = h * 0.61f + (h * 0.34f * sin(angle)).toFloat()
            drawClaySphere(Offset(cx, cy), w * 0.084f, if (i % 2 == 0) spineDark else spineMid)
        }
        drawClayOval(Offset(w * 0.18f, h * 0.34f), Size(w * 0.54f, h * 0.49f), spineMid, highlightAlpha = 0.26f)

        // 立体暖肤色尖吻与小耳朵
        drawClaySphere(Offset(w * 0.60f, h * 0.45f), w * 0.048f, Color(0xFFEBC8A4))
        val snout = Path().apply {
            moveTo(w * 0.57f, h * 0.43f)
            quadraticTo(w * 0.88f, h * 0.55f, w * 0.86f, h * 0.68f)
            quadraticTo(w * 0.72f, h * 0.84f, w * 0.53f, h * 0.80f)
            close()
        }
        drawPath(
            path = snout,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFFFF5E6), Color(0xFFFFE5C4), Color(0xFFE5C198)),
                start = Offset(w * 0.58f, h * 0.44f),
                end = Offset(w * 0.86f, h * 0.80f)
            )
        )
        val eyeC = Offset(w * 0.70f, h * 0.58f)
        val eyeR = w * 0.027f
        drawCircle(OutlineWarm, radius = eyeR, center = eyeC)
        drawCircle(Color.White, radius = (eyeR * 0.40f).coerceAtLeast(0.7f), center = eyeC + Offset(-eyeR * 0.25f, -eyeR * 0.25f))
        drawClaySphere(Offset(w * 0.855f, h * 0.66f), w * 0.036f, OutlineWarm)
        drawCircle(Color(0xFFFF9EBB).copy(alpha = 0.74f), radius = w * 0.032f, center = Offset(w * 0.66f, h * 0.68f))
        drawArc(
            color = OutlineWarm,
            startAngle = 15f,
            sweepAngle = 120f,
            useCenter = false,
            topLeft = Offset(w * 0.71f, h * 0.67f),
            size = Size(w * 0.08f, h * 0.07f),
            style = Stroke(width = (w * 0.012f).coerceIn(1.2f, 3f), cap = StrokeCap.Round)
        )

        // 背上的 3D 红浆果（带小绿叶与高光衬圈）
        val slots = listOf(
            Offset(w * 0.30f, h * 0.34f),
            Offset(w * 0.46f, h * 0.27f),
            Offset(w * 0.60f, h * 0.37f),
            Offset(w * 0.37f, h * 0.48f)
        )
        for (idx in 0 until berryCount.coerceAtMost(slots.size)) {
            val scale = (berryPop - idx).coerceIn(0.25f, 1f)
            val pt = slots[idx]
            val r = w * 0.068f * scale
            drawCircle(Color.White.copy(alpha = 0.85f), radius = r * 1.15f, center = pt)
            drawClayOval(
                topLeft = Offset(pt.x + r * 0.05f, pt.y - r * 1.32f),
                ovalSize = Size(r * 0.82f, r * 0.50f),
                baseColor = Color(0xFF57C478)
            )
            drawClaySphere(pt, r, Color(0xFFEF5B5B))
        }
    }
}

@Composable
private fun StarClusterSkyCanvas(
    isSingle: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        fun draw3DGoldStar(cx: Float, cy: Float, outerR: Float, withFace: Boolean) {
            // 柔和星光晕
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFEA85).copy(alpha = 0.42f), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = (outerR * 1.55f).coerceAtLeast(1f)
                ),
                radius = outerR * 1.55f,
                center = Offset(cx, cy)
            )
            val innerR = outerR * 0.48f
            fun starPath(offsetY: Float): Path = Path().apply {
                for (i in 0 until 10) {
                    val r = if (i % 2 == 0) outerR else innerR
                    val a = (-90.0 + i * 36.0) * PI / 180.0
                    val x = cx + (r * cos(a)).toFloat()
                    val y = cy + offsetY + (r * sin(a)).toFloat()
                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                }
                close()
            }
            // 底部琥珀金厚度边
            drawPath(starPath(outerR * 0.10f), Color(0xFFD98A00))
            // 立体暖金渐变星体
            drawPath(
                path = starPath(0f),
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFFFFF3B0), StarGold, Color(0xFFF59E0B)),
                    start = Offset(cx - outerR * 0.6f, cy - outerR * 0.7f),
                    end = Offset(cx + outerR * 0.6f, cy + outerR * 0.7f)
                )
            )
            // 左上高光斑
            drawCircle(
                color = Color.White.copy(alpha = 0.58f),
                radius = outerR * 0.14f,
                center = Offset(cx - outerR * 0.18f, cy - outerR * 0.28f)
            )
            if (withFace) {
                drawProportionalCuteFace(Offset(cx, cy + outerR * 0.08f), outerR * 0.30f, eyeColor = OutlineWarm)
            }
        }

        if (isSingle) {
            draw3DGoldStar(w * 0.50f, h * 0.50f, w * 0.28f, withFace = true)
        } else {
            val pts = listOf(
                Triple(0.25f, 0.27f, 0.115f),
                Triple(0.56f, 0.21f, 0.105f),
                Triple(0.77f, 0.35f, 0.115f),
                Triple(0.36f, 0.53f, 0.125f),
                Triple(0.65f, 0.55f, 0.115f),
                Triple(0.23f, 0.76f, 0.105f),
                Triple(0.50f, 0.78f, 0.115f),
                Triple(0.76f, 0.74f, 0.105f)
            )
            pts.forEach { (sx, sy, sr) ->
                draw3DGoldStar(w * sx, h * sy, w * sr, withFace = false)
            }
        }
    }
}

@Composable
private fun GoFlagGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawPictureBookGroundShadow(w * 0.30f, h * 0.91f, w * 0.42f, h * 0.09f, alpha = 0.18f)
        val poleStroke = (w * 0.11f).coerceIn(2.5f, 9f)
        drawLine(
            color = Color(0xFF7D4F2B),
            start = Offset(w * 0.26f, h * 0.17f),
            end = Offset(w * 0.26f, h * 0.87f),
            strokeWidth = poleStroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color(0xFFD99B66),
            start = Offset(w * 0.245f, h * 0.19f),
            end = Offset(w * 0.245f, h * 0.85f),
            strokeWidth = poleStroke * 0.36f,
            cap = StrokeCap.Round
        )
        val flagShadow = Path().apply {
            moveTo(w * 0.29f, h * 0.20f)
            quadraticTo(w * 0.58f, h * 0.24f, w * 0.86f, h * 0.39f)
            quadraticTo(w * 0.58f, h * 0.50f, w * 0.29f, h * 0.60f)
            close()
        }
        drawPath(flagShadow, Color(0xFF1E5E3A).copy(alpha = 0.28f))
        val flag = Path().apply {
            moveTo(w * 0.28f, h * 0.17f)
            quadraticTo(w * 0.56f, h * 0.21f, w * 0.85f, h * 0.36f)
            quadraticTo(w * 0.56f, h * 0.47f, w * 0.28f, h * 0.57f)
            close()
        }
        drawPath(
            path = flag,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF7AE582), tint, Color(0xFF238654)),
                start = Offset(w * 0.28f, h * 0.17f),
                end = Offset(w * 0.85f, h * 0.55f)
            )
        )
        drawLine(
            color = Color.White.copy(alpha = 0.42f),
            start = Offset(w * 0.33f, h * 0.24f),
            end = Offset(w * 0.68f, h * 0.34f),
            strokeWidth = (w * 0.045f).coerceIn(1.2f, 3.5f),
            cap = StrokeCap.Round
        )
        drawClaySphere(Offset(w * 0.26f, h * 0.13f), w * 0.085f, StarGold)
    }
}
