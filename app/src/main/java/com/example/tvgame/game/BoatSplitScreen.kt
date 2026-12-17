package com.example.tvgame.game

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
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
import com.example.tvgame.voice.VoiceAnswerMatcher
import com.example.tvgame.voice.VoiceChoiceGroup
import com.example.tvgame.ui.components.drawClayRoundBlock
import com.example.tvgame.ui.components.drawClaySphere
import com.example.tvgame.ui.theme.CreamBorder
import com.example.tvgame.ui.theme.CreamCard
import com.example.tvgame.ui.theme.FocusRingGold
import com.example.tvgame.ui.theme.IslandNumberMain
import com.example.tvgame.ui.theme.OutlineWarm
import com.example.tvgame.ui.theme.StarGold
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random

enum class Age56BoatMode {
    /** D1：5 座小木船凑满员（5 的全部分合组合：1+4, 2+3, 3+2, 4+1） */
    MAKE_5,
    /** D5：小木船下船减法记（5 与 6 的跳上岸减法题池） */
    SUBTRACT_ASHORE,
    /** D8：双层船凑 8 与凑 10（幼小衔接十格阵凑 8 与凑 10 全变式池） */
    MAKE_8_AND_10,
    /** D12：魔法学院毕业礼（凑十法 + 凑八 + 具象减法综合随机题池） */
    MAGIC_ACADEMY_GRAD,
    /** D14：十格大船靠岸减法（8 与 10 的双排木船跳上岸减法专场） */
    SUBTRACT_FROM_8_10
}

internal data class BoatMathRound(
    val id: String,
    val isGuided: Boolean,
    val isSubtraction: Boolean,
    val totalSeats: Int,
    val initialAboard: Int,
    val departedCount: Int = 0,
    val answer: Int,
    val options: List<Int>,
    val titleFormula: LocalizedText,
    val spokenPrompt: LocalizedText,
    val promptRawKey: String = "boat_${id}_prompt"
)

private val RiverAccent = Color(0xFF2A9D8F)

/**
 * 5–6 岁核心引擎 `BOAT_SPLIT`（渡河木船分合、十格阵凑十与下船减法互逆剧场）：
 * - 支持全量凑 5、凑 8、凑 10 与下船减法变式池按 `sessionSeed` 随机抽题及选项洗牌。
 */
@Composable
fun BoatSplitScreen(
    language: AppLanguage,
    audioManager: KidsAudioManager,
    boatMode: Age56BoatMode,
    levelTitle: LocalizedText,
    onLevelCompleted: (stars: Int) -> Unit,
    onBackToHome: () -> Unit
) {
    val dailyCtx = LocalDailySessionContext.current
    val isQuickReview = dailyCtx?.quickReview == true
    val strings = AppStringsProvider.get(language)
    var sessionSeed by remember(boatMode) { mutableIntStateOf(Random.nextInt()) }
    val rounds = remember(boatMode, isQuickReview, sessionSeed) {
        buildBoatMathRounds(boatMode, seed = sessionSeed, isQuickReview = isQuickReview)
    }
    val totalStars = remember(rounds) { rounds.count { !it.isGuided }.coerceAtLeast(1) }
    val scope = rememberCoroutineScope()

    var inIntro by remember(isQuickReview, boatMode) {
        mutableStateOf(!isQuickReview)
    }
    var roundIdx by remember(boatMode, isQuickReview, sessionSeed) { mutableIntStateOf(0) }
    var earnedStars by remember(boatMode, sessionSeed) { mutableIntStateOf(0) }
    var isComplete by remember(boatMode, sessionSeed) { mutableStateOf(false) }
    var isTransitioning by remember { mutableStateOf(false) }
    var solvedCurrent by remember { mutableStateOf(false) }
    var wrongChoice by remember { mutableStateOf<Int?>(null) }
    var wrongAttempts by remember { mutableIntStateOf(0) }
    val boatSailX = remember { Animatable(0f) }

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
            accentColor = RiverAccent,
            showWatchStep = !isQuickReview
        )
    }

    BackHandler {
        audioManager.speakByKey(strings.backToHomeVoice, "back_to_home")
        onBackToHome()
    }

    LaunchedEffect(inIntro, roundIdx, isComplete, language, sessionSeed) {
        if (!isComplete && !inIntro) {
            solvedCurrent = false
            wrongChoice = null
            wrongAttempts = 0
            boatSailX.snapTo(0f)
            audioManager.speakByKey(currentRound.spokenPrompt.get(language), currentRound.promptRawKey)
        }
    }

    StorybookTvScaffold {
        if (isComplete) {
            StickerRewardStage(
                language = language,
                audioManager = audioManager,
                sticker = StickerId.RIVER_CAPTAIN,
                earnedStars = totalStars,
                accentColor = RiverAccent,
                onGrantReward = { onLevelCompleted(totalStars) },
                onBackToHome = onBackToHome,
                onReplay = {
                    sessionSeed += 1
                    inIntro = !isQuickReview
                    roundIdx = 0
                    earnedStars = 0
                    isComplete = false
                    isTransitioning = false
                }
            )
        } else if (inIntro) {
            BoatSplitIntroTheater(
                language = language,
                audioManager = audioManager,
                boatMode = boatMode,
                topTitle = levelTitle.get(language),
                earnedStars = earnedStars,
                totalStars = totalStars,
                stageBadge = stageStrip,
                isInputLocked = isTransitioning,
                onFinishedIntro = { inIntro = false }
            )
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
                    accentColor = RiverAccent,
                    earnedStars = earnedStars,
                    totalStars = totalStars,
                    centerContent = stageStrip
                )

                MascotPromptBubble(
                    title = currentRound.titleFormula.get(language),
                    subtitle = null,
                    accentColor = RiverAccent
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.90f)
                        .height(144.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0xFFD8F3FA), Color(0xFF90E0EF))
                            )
                        )
                        .border(3.dp, RiverAccent.copy(alpha = 0.55f), RoundedCornerShape(28.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (solvedCurrent) {
                        RotatingSunburst(color = StarGold, modifier = Modifier.size(148.dp))
                    }
                    RiverBoatFrameCanvas(
                        totalSeats = currentRound.totalSeats,
                        seatedCount = if (currentRound.isSubtraction) {
                            currentRound.initialAboard - currentRound.departedCount
                        } else {
                            currentRound.initialAboard
                        },
                        addedCount = if (!currentRound.isSubtraction && solvedCurrent) currentRound.answer else 0,
                        departedAshore = if (currentRound.isSubtraction) currentRound.departedCount else 0,
                        modifier = Modifier
                            .size(width = 620.dp, height = 132.dp)
                            .offset { IntOffset((boatSailX.value * density).roundToInt(), 0) }
                    )
                }

                key(sessionSeed, roundIdx, currentRound.id) {
                    VoiceChoiceGroup(enabled = !isTransitioning && !solvedCurrent) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        currentRound.options.forEachIndexed { idx, num ->
                            val isTarget = num == currentRound.answer
                            val isCelebrating = solvedCurrent && isTarget
                            val isShaking = wrongChoice == num
                            var cardFocused by remember { mutableStateOf(false) }

                            val shakeX = remember { Animatable(0f) }
                            val dimmed = !isTarget && (currentRound.isGuided || solvedCurrent)
                            val alphaAnim by animateFloatAsState(
                                targetValue = if (dimmed) 0.45f else 1f,
                                animationSpec = tween(220),
                                label = "boat_opt_dim"
                            )

                            LaunchedEffect(isShaking) {
                                if (isShaking) {
                                    listOf(-15f, 15f, -9f, 9f, 0f).forEach { shakeX.animateTo(it, tween(68)) }
                                }
                            }

                            val pointerMode = when {
                                isCelebrating -> GuidedPointerMode.CELEBRATE
                                isTarget && (currentRound.isGuided || showRescue) -> GuidedPointerMode.FULL_BOUNCE
                                else -> GuidedPointerMode.NONE
                            }

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                GuidedCardPointer(
                                    mode = pointerMode,
                                    accentColor = RiverAccent,
                                    isCardFocused = cardFocused
                                )

                                ToyFocusCard(
                                    modifier = (if (idx == 0) Modifier.focusRequester(firstFocus) else Modifier)
                                        .width(184.dp)
                                        .height(126.dp)
                                        .offset { IntOffset(shakeX.value.roundToInt(), 0) },
                                    baseColor = if (isCelebrating) Color(0xFFFFF8DC) else CreamCard,
                                    depthColor = if (isCelebrating) FocusRingGold else CreamBorder,
                                    cornerRadius = 28.dp,
                                    focusedScale = 1.10f,
                                    selectedRingColor = when {
                                        isCelebrating -> StarGold
                                        pointerMode == GuidedPointerMode.FULL_BOUNCE -> RiverAccent
                                        else -> null
                                    },
                                    voiceAliases = VoiceAnswerMatcher.numericAliases(num, language),
                                    onFocusStateChanged = { cardFocused = it },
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
                                            solvedCurrent = true
                                            if (!currentRound.isGuided) {
                                                earnedStars = (earnedStars + 1).coerceAtMost(totalStars)
                                            }
                                            val celebrationStartMs = audioManager.nowMonoMs()
                                            audioManager.playSuccessChime()
                                            audioManager.speakEncouragement(language)
                                            scope.launch {
                                                delay(360L)
                                                if (!currentRound.isSubtraction) {
                                                    boatSailX.animateTo(110f, tween(620, easing = FastOutSlowInEasing))
                                                } else {
                                                    delay(560L)
                                                }
                                                audioManager.awaitVoiceAndToddlerBuffer(
                                                    startedAtMonoMs = celebrationStartMs
                                                )
                                                if (roundIdx + 1 < rounds.size) {
                                                    roundIdx += 1
                                                } else {
                                                    isComplete = true
                                                }
                                                isTransitioning = false
                                            }
                                        } else {
                                            wrongChoice = num
                                            wrongAttempts += 1
                                            val hint = if (currentRound.isSubtraction) {
                                                LocalizedText(
                                                    "数一数木船座位里还坐着几只小青蛙吧！",
                                                    "Count how many little frogs are still seated in the boat!"
                                                ).get(language)
                                            } else {
                                                LocalizedText(
                                                    "数一数木船上还有几个发光的空座位，就知道差几只啦！",
                                                    "Count the glowing empty seats on the boat!"
                                                ).get(language)
                                            }
                                            audioManager.speakWrongThenReplayQuestion(
                                                scope = scope,
                                                language = language,
                                                questionFallback = currentRound.spokenPrompt.get(language),
                                                questionRawKey = currentRound.promptRawKey,
                                                extraGentleHint = hint
                                            )
                                            scope.launch {
                                                delay(620L)
                                                wrongChoice = null
                                            }
                                        }
                                    }
                                ) { focusedNow ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 16.dp)
                                            .graphicsLayer {
                                                alpha = if (focusedNow && dimmed) 0.78f else alphaAnim
                                            },
                                        horizontalArrangement = Arrangement.SpaceEvenly,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "$num",
                                            fontSize = 46.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = IslandNumberMain
                                        )
                                        MiniFrogDotsCanvas(
                                            count = num,
                                            modifier = Modifier.size(64.dp)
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
private fun BoatSplitIntroTheater(
    language: AppLanguage,
    audioManager: KidsAudioManager,
    boatMode: Age56BoatMode,
    topTitle: String,
    earnedStars: Int,
    totalStars: Int,
    stageBadge: @Composable () -> Unit,
    isInputLocked: Boolean,
    onFinishedIntro: () -> Unit
) {
    val stageFocus = remember { FocusRequester() }
    val scope = rememberCoroutineScope()
    var step by remember { mutableIntStateOf(0) }
    var isAnimating by remember { mutableStateOf(false) }

    val inviteVoice = remember(boatMode, language) {
        when (boatMode) {
            Age56BoatMode.MAKE_5 -> LocalizedText(
                "5 座小木船已经坐了 3 只小青蛙，还空着 2 个座位！按确认键让它们跳上船凑满 5 只吧！",
                "The 5-seat boat has 3 frogs and 2 empty seats! Press OK to fill all 5!"
            )
            Age56BoatMode.SUBTRACT_ASHORE, Age56BoatMode.SUBTRACT_FROM_8_10 -> LocalizedText(
                "船上本来有 5 只小青蛙，按一下确认键，看 2 只跳上岸后船上还剩几只！",
                "5 frogs are on the boat! Press OK to watch 2 hop ashore and see how many stay!"
            )
            Age56BoatMode.MAKE_8_AND_10, Age56BoatMode.MAGIC_ACADEMY_GRAD -> LocalizedText(
                "10 格大木船已经坐了 7 只小青蛙，下排还空 3 格！按确认键凑满 10 只出发吧！",
                "The 10-seat boat has 7 frogs and 3 empty seats! Press OK to make 10!"
            )
        }.get(language)
    }

    val revealVoice = remember(boatMode, language) {
        when (boatMode) {
            Age56BoatMode.MAKE_5 -> LocalizedText(
                "3 加 2 等于 5！5 个座位全坐满啦！再按确认键亲自当小船长吧！",
                "3 plus 2 makes 5! Full boat! Press OK again to play!"
            )
            Age56BoatMode.SUBTRACT_ASHORE, Age56BoatMode.SUBTRACT_FROM_8_10 -> LocalizedText(
                "5 减 2 等于 3！跳上岸 2 只，船上还剩 3 只！再按确认键开始闯关吧！",
                "5 minus 2 leaves 3 frogs in the boat! Press OK to start!"
            )
            Age56BoatMode.MAKE_8_AND_10, Age56BoatMode.MAGIC_ACADEMY_GRAD -> LocalizedText(
                "7 加 3 等于 10！十格船满员开船咯！再按确认键开始挑战吧！",
                "7 plus 3 makes 10! Full ten-frame boat! Press OK to challenge!"
            )
        }.get(language)
    }

    val inviteRawKey = remember(boatMode) {
        when (boatMode) {
            Age56BoatMode.MAKE_5 -> "boat_make5_intro"
            Age56BoatMode.SUBTRACT_ASHORE, Age56BoatMode.SUBTRACT_FROM_8_10 -> "boat_subtract_intro"
            Age56BoatMode.MAKE_8_AND_10, Age56BoatMode.MAGIC_ACADEMY_GRAD -> "boat_make10_intro"
        }
    }
    val revealRawKey = remember(boatMode) {
        when (boatMode) {
            Age56BoatMode.MAKE_5 -> "boat_make5_reveal"
            Age56BoatMode.SUBTRACT_ASHORE, Age56BoatMode.SUBTRACT_FROM_8_10 -> "boat_subtract_reveal"
            Age56BoatMode.MAKE_8_AND_10, Age56BoatMode.MAGIC_ACADEMY_GRAD -> "boat_make10_reveal"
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
                    if (step == 0) {
                        audioManager.speakByKey(inviteVoice, inviteRawKey)
                    } else {
                        audioManager.speakByKey(revealVoice, revealRawKey)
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
            accentColor = RiverAccent,
            earnedStars = earnedStars,
            totalStars = totalStars,
            centerContent = stageBadge
        )

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            GuidedCardPointer(
                mode = if (step == 0) GuidedPointerMode.FULL_BOUNCE else GuidedPointerMode.CELEBRATE,
                accentColor = RiverAccent,
                isCardFocused = false
            )

            ToyFocusCard(
                modifier = Modifier
                    .focusRequester(stageFocus)
                    .width(756.dp)
                    .height(308.dp),
                baseColor = CreamCard,
                depthColor = RiverAccent.copy(alpha = 0.6f),
                cornerRadius = 38.dp,
                focusedScale = 1.03f,
                selectedRingColor = RiverAccent,
                onSelected = {
                    if (isInputLocked || isAnimating) return@ToyFocusCard
                    if (step == 0) {
                        isAnimating = true
                        scope.launch {
                            audioManager.playSuccessChime()
                            step = 1
                            audioManager.speakByKey(revealVoice, revealRawKey)
                            isAnimating = false
                        }
                    } else {
                        isAnimating = true
                        audioManager.playSuccessChime()
                        onFinishedIntro()
                    }
                }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0xFFE0F7FA), Color(0xFF90E0EF))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (step >= 1) {
                        RotatingSunburst(color = StarGold, modifier = Modifier.size(230.dp))
                    }
                    when (boatMode) {
                        Age56BoatMode.MAKE_5 -> RiverBoatFrameCanvas(
                            totalSeats = 5,
                            seatedCount = 3,
                            addedCount = if (step >= 1) 2 else 0,
                            departedAshore = 0,
                            modifier = Modifier.size(width = 640.dp, height = 210.dp)
                        )
                        Age56BoatMode.SUBTRACT_ASHORE, Age56BoatMode.SUBTRACT_FROM_8_10 -> RiverBoatFrameCanvas(
                            totalSeats = 5,
                            seatedCount = if (step >= 1) 3 else 5,
                            addedCount = 0,
                            departedAshore = if (step >= 1) 2 else 0,
                            modifier = Modifier.size(width = 640.dp, height = 210.dp)
                        )
                        Age56BoatMode.MAKE_8_AND_10, Age56BoatMode.MAGIC_ACADEMY_GRAD -> RiverBoatFrameCanvas(
                            totalSeats = 10,
                            seatedCount = 7,
                            addedCount = if (step >= 1) 3 else 0,
                            departedAshore = 0,
                            modifier = Modifier.size(width = 640.dp, height = 210.dp)
                        )
                    }
                }
            }
        }

        RemoteGuideBar(hints = listOf("● OK", "▲ 🔊", "↩"))
    }
}

@Composable
fun Age56BoatModeIcon(
    mode: Age56BoatMode,
    modifier: Modifier = Modifier
) {
    val seats = when (mode) {
        Age56BoatMode.MAKE_8_AND_10,
        Age56BoatMode.MAGIC_ACADEMY_GRAD,
        Age56BoatMode.SUBTRACT_FROM_8_10 -> 10
        else -> 5
    }
    val seated = when (mode) {
        Age56BoatMode.MAKE_5 -> 3
        Age56BoatMode.SUBTRACT_ASHORE -> 3
        Age56BoatMode.SUBTRACT_FROM_8_10 -> 7
        Age56BoatMode.MAKE_8_AND_10 -> 7
        Age56BoatMode.MAGIC_ACADEMY_GRAD -> 8
    }
    RiverBoatFrameCanvas(
        totalSeats = seats,
        seatedCount = seated,
        addedCount = 0,
        departedAshore = when (mode) {
            Age56BoatMode.SUBTRACT_ASHORE -> 2
            Age56BoatMode.SUBTRACT_FROM_8_10 -> 3
            else -> 0
        },
        modifier = modifier
    )
}

@Composable
fun RiverBoatFrameCanvas(
    totalSeats: Int,
    seatedCount: Int,
    addedCount: Int,
    departedAshore: Int,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val minDim = min(w, h)
        val hasDock = departedAshore > 0
        val boatRight = if (hasDock) w * 0.72f else w * 0.90f
        val boatLeft = w * 0.09f
        val boatW = boatRight - boatLeft

        // 水面波光倒影与涟漪线
        drawOval(
            color = Color(0xFF1E7E8C).copy(alpha = 0.22f),
            topLeft = Offset(boatLeft + boatW * 0.04f, h * 0.80f),
            size = Size(boatW * 0.92f, h * 0.14f)
        )
        val rippleW = (minDim * 0.022f).coerceIn(1.2f, 3.5f)
        drawLine(
            color = Color.White.copy(alpha = 0.65f),
            start = Offset(boatLeft + boatW * 0.10f, h * 0.91f),
            end = Offset(boatRight - boatW * 0.10f, h * 0.91f),
            strokeWidth = rippleW,
            cap = StrokeCap.Round
        )

        // 3D 木船外船体（立体渐变船舷 + 护舷上沿）
        val hullShadow = Path().apply {
            moveTo(boatLeft, h * 0.26f)
            lineTo(boatRight, h * 0.26f)
            lineTo(boatRight - boatW * 0.085f, h * 0.89f)
            lineTo(boatLeft + boatW * 0.085f, h * 0.89f)
            close()
        }
        drawPath(hullShadow, Color(0xFF75431E))

        val hull = Path().apply {
            moveTo(boatLeft, h * 0.22f)
            lineTo(boatRight, h * 0.22f)
            lineTo(boatRight - boatW * 0.085f, h * 0.85f)
            lineTo(boatLeft + boatW * 0.085f, h * 0.85f)
            close()
        }
        drawPath(
            path = hull,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFD68C4E), Color(0xFFB56E3B), Color(0xFF8C4F23)),
                startY = h * 0.22f,
                endY = h * 0.85f
            )
        )
        // 船舷顶部木栏高光条
        drawRoundRect(
            color = Color(0xFFF3BA82),
            topLeft = Offset(boatLeft, h * 0.20f),
            size = Size(boatW, h * 0.055f),
            cornerRadius = CornerRadius(minDim * 0.03f, minDim * 0.03f)
        )
        // 船舱甲板
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFE7B17D), Color(0xFFD2925A)),
                startY = h * 0.27f,
                endY = h * 0.78f
            ),
            topLeft = Offset(boatLeft + boatW * 0.068f, h * 0.27f),
            size = Size(boatW * 0.864f, h * 0.51f),
            cornerRadius = CornerRadius(minDim * 0.11f, minDim * 0.11f)
        )

        val rows = if (totalSeats <= 5) 1 else 2
        val cols = if (totalSeats <= 5) totalSeats else (totalSeats + 1) / 2
        val gridLeft = boatLeft + boatW * 0.125f
        val gridW = boatW * 0.75f
        val cellW = gridW / cols
        val dashW = (minDim * 0.022f).coerceIn(1.4f, 3.5f)
        val dashLen = (minDim * 0.05f).coerceIn(3f, 7f)
        val dash = Stroke(width = dashW, pathEffect = PathEffect.dashPathEffect(floatArrayOf(dashLen, dashLen * 0.75f), 0f))

        for (seatIdx in 0 until totalSeats) {
            val rIdx = if (rows == 1) 0 else seatIdx / cols
            val cIdx = if (rows == 1) seatIdx else seatIdx % cols
            val cx = gridLeft + cellW * (cIdx + 0.5f)
            val cy = if (rows == 1) h * 0.53f else h * (0.405f + rIdx * 0.245f)
            val rad = min(cellW * 0.34f, if (rows == 1) h * 0.18f else h * 0.102f)

            // 软垫座圈
            drawCircle(Color(0xFF9C6234).copy(alpha = 0.28f), radius = rad * 1.14f, center = Offset(cx, cy + rad * 0.08f))
            drawCircle(Color(0xFFFFF8E8), radius = rad * 1.08f, center = Offset(cx, cy))
            when {
                seatIdx < seatedCount -> drawCuteFrogToken(Offset(cx, cy), rad, Color(0xFF57B868))
                seatIdx < seatedCount + addedCount -> drawCuteFrogToken(Offset(cx, cy), rad, Color(0xFFFFCA3A))
                else -> drawCircle(RiverAccent, radius = rad * 0.96f, center = Offset(cx, cy), style = dash)
            }
        }

        if (hasDock) {
            // 3D 岸边小草坪码头与木桩
            val postW = w * 0.024f
            drawRoundRect(Color(0xFF7D4F2B), Offset(w * 0.78f, h * 0.76f), Size(postW, h * 0.16f), CornerRadius(postW, postW))
            drawRoundRect(Color(0xFF7D4F2B), Offset(w * 0.91f, h * 0.76f), Size(postW, h * 0.16f), CornerRadius(postW, postW))
            drawClayRoundBlock(
                topLeft = Offset(w * 0.755f, h * 0.30f),
                blockSize = Size(w * 0.205f, h * 0.53f),
                baseColor = Color(0xFF7EC868),
                cornerRadius = minDim * 0.10f
            )
            for (i in 0 until departedAshore) {
                val ax = w * (0.81f + (i % 2) * 0.095f)
                val ay = h * (0.45f + (i / 2) * 0.22f)
                drawCuteFrogToken(Offset(ax, ay), h * 0.092f, Color(0xFF57B868))
            }
        }
    }
}

private fun DrawScope.drawCuteFrogToken(center: Offset, radius: Float, bodyColor: Color) {
    val leftEyeBump = Offset(center.x - radius * 0.52f, center.y - radius * 0.62f)
    val rightEyeBump = Offset(center.x + radius * 0.52f, center.y - radius * 0.62f)
    val bumpR = radius * 0.42f

    // 3D 鼓鼓青蛙眼包与眼白高光
    drawClaySphere(leftEyeBump, bumpR, bodyColor)
    drawClaySphere(rightEyeBump, bumpR, bodyColor)
    drawClaySphere(center, radius, bodyColor)

    drawCircle(Color.White, radius = bumpR * 0.62f, center = leftEyeBump)
    drawCircle(Color.White, radius = bumpR * 0.62f, center = rightEyeBump)
    val pupilR = bumpR * 0.36f
    drawCircle(OutlineWarm, radius = pupilR, center = leftEyeBump + Offset(pupilR * 0.1f, pupilR * 0.1f))
    drawCircle(OutlineWarm, radius = pupilR, center = rightEyeBump + Offset(-pupilR * 0.1f, pupilR * 0.1f))
    val catchR = (pupilR * 0.42f).coerceAtLeast(0.6f)
    drawCircle(Color.White, radius = catchR, center = leftEyeBump + Offset(-pupilR * 0.22f, -pupilR * 0.22f))
    drawCircle(Color.White, radius = catchR, center = rightEyeBump + Offset(-pupilR * 0.22f, -pupilR * 0.22f))

    // 腮红与微笑弧线
    drawCircle(Color(0xFFFF8FAB).copy(alpha = 0.68f), radius = radius * 0.20f, center = Offset(center.x - radius * 0.54f, center.y + radius * 0.10f))
    drawCircle(Color(0xFFFF8FAB).copy(alpha = 0.68f), radius = radius * 0.20f, center = Offset(center.x + radius * 0.54f, center.y + radius * 0.10f))
    drawArc(
        color = OutlineWarm,
        startAngle = 20f,
        sweepAngle = 140f,
        useCenter = false,
        topLeft = Offset(center.x - radius * 0.36f, center.y - radius * 0.04f),
        size = Size(radius * 0.72f, radius * 0.44f),
        style = Stroke(width = (radius * 0.15f).coerceIn(1f, 3.5f), cap = StrokeCap.Round)
    )
}

@Composable
private fun MiniFrogDotsCanvas(count: Int, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cols = if (count <= 3) count.coerceAtLeast(1) else 3
        val rows = (count + cols - 1) / cols
        val r = min(w / (cols * 2.5f), h / (rows * 2.5f)).coerceAtMost(w * 0.18f)
        for (i in 0 until count) {
            val row = i / cols
            val col = i % cols
            val cx = w * ((col + 0.5f) / cols)
            val cy = h * ((row + 0.5f) / rows.coerceAtLeast(1))
            val c = Offset(cx, cy)
            drawCircle(RiverAccent, radius = r * 0.38f, center = Offset(cx - r * 0.48f, cy - r * 0.56f))
            drawCircle(RiverAccent, radius = r * 0.38f, center = Offset(cx + r * 0.48f, cy - r * 0.56f))
            drawClaySphere(c, r, RiverAccent)
        }
    }
}

internal fun buildBoatMathRounds(
    mode: Age56BoatMode,
    seed: Int = 0,
    isQuickReview: Boolean = false
): List<BoatMathRound> {
    val rng = Random(seed xor mode.ordinal * 88657)

    fun numOptions(ans: Int, maxVal: Int = 9): List<Int> {
        val candidates = ((ans - 2).coerceAtLeast(1)..(ans + 2).coerceAtMost(maxVal)).filter { it != ans }
        return (listOf(ans) + candidates.shuffled(rng).take(2)).shuffled(rng)
    }

    val (guided, quizPool) = when (mode) {
        Age56BoatMode.MAKE_5 -> {
            val g = BoatMathRound(
                id = "b5_g1", isGuided = true, isSubtraction = false,
                totalSeats = 5, initialAboard = 3, answer = 2, options = numOptions(2, 5),
                titleFormula = LocalizedText("5 座船已坐 3 只：3 + ? = 5", "5-Seat Boat: 3 + ? = 5"),
                spokenPrompt = LocalizedText("5 座小木船坐了 3 只青蛙，看空位还差 2 只坐满！", "3 frogs aboard—2 empty seats left to make 5!")
            )
            val qPool = listOf(
                BoatMathRound(
                    id = "b5_q1", isGuided = false, isSubtraction = false,
                    totalSeats = 5, initialAboard = 2, answer = 3, options = numOptions(3, 5),
                    titleFormula = LocalizedText("5 座船已坐 2 只：2 + ? = 5", "5-Seat Boat: 2 + ? = 5"),
                    spokenPrompt = LocalizedText("船上已经坐了 2 只小青蛙，还要再上几只才能坐满 5 个座位？", "2 frogs are on the boat—how many more to fill all 5 seats?")
                ),
                BoatMathRound(
                    id = "b5_q2", isGuided = false, isSubtraction = false,
                    totalSeats = 5, initialAboard = 4, answer = 1, options = numOptions(1, 5),
                    titleFormula = LocalizedText("5 座船已坐 4 只：4 + ? = 5", "5-Seat Boat: 4 + ? = 5"),
                    spokenPrompt = LocalizedText("4 只青蛙坐在船上，还差几只就能凑满 5 只开船啦？", "4 frogs aboard—how many more to make 5?")
                ),
                BoatMathRound(
                    id = "b5_q3", isGuided = false, isSubtraction = false,
                    totalSeats = 5, initialAboard = 1, answer = 4, options = numOptions(4, 5),
                    titleFormula = LocalizedText("5 座船已坐 1 只：1 + ? = 5", "5-Seat Boat: 1 + ? = 5"),
                    spokenPrompt = LocalizedText("五座小木船只坐了一只小青蛙，还要再上几只才能坐满五只？", "One frog is on the five seat boat, how many more to make five?")
                ),
                BoatMathRound(
                    id = "b5_q4", isGuided = false, isSubtraction = false,
                    totalSeats = 5, initialAboard = 3, answer = 2, options = numOptions(2, 5),
                    titleFormula = LocalizedText("5 座船已坐 3 只：3 + ? = 5", "5-Seat Boat: 3 + ? = 5"),
                    spokenPrompt = LocalizedText("三只小青蛙坐在五座木船上，还空着几个座位呢？", "Three frogs are on the five seat boat, how many empty seats are left?")
                )
            )
            g to qPool
        }

        Age56BoatMode.SUBTRACT_ASHORE -> {
            val g = BoatMathRound(
                id = "sub_g1", isGuided = true, isSubtraction = true,
                totalSeats = 5, initialAboard = 5, departedCount = 2, answer = 3, options = numOptions(3, 5),
                titleFormula = LocalizedText("5 只跳上岸 2 只：5 - 2 = ?", "2 Hopped Ashore: 5 - 2 = ?"),
                spokenPrompt = LocalizedText("原来 5 只小青蛙，跳上岸 2 只，船上还剩 3 只！", "5 frogs, 2 hopped ashore—3 are left on the boat!")
            )
            val qPool = listOf(
                BoatMathRound(
                    id = "sub_q1", isGuided = false, isSubtraction = true,
                    totalSeats = 5, initialAboard = 5, departedCount = 1, answer = 4, options = numOptions(4, 5),
                    titleFormula = LocalizedText("5 只跳上岸 1 只：5 - 1 = ?", "1 Hopped Ashore: 5 - 1 = ?"),
                    spokenPrompt = LocalizedText("5 只青蛙里有 1 只跳到岸上草地啦，木船上还剩几只？", "5 frogs, 1 hopped ashore—how many stay in the boat?")
                ),
                BoatMathRound(
                    id = "sub_q2", isGuided = false, isSubtraction = true,
                    totalSeats = 6, initialAboard = 6, departedCount = 4, answer = 2, options = numOptions(2, 6),
                    titleFormula = LocalizedText("6 只跳上岸 4 只：6 - 4 = ?", "4 Hopped Ashore: 6 - 4 = ?"),
                    spokenPrompt = LocalizedText("6 只小青蛙跳上岸 4 只，数数船舱里还剩几只呢？", "6 frogs, 4 hopped ashore—how many remain?")
                ),
                BoatMathRound(
                    id = "sub_q3", isGuided = false, isSubtraction = true,
                    totalSeats = 5, initialAboard = 5, departedCount = 3, answer = 2, options = numOptions(2, 5),
                    titleFormula = LocalizedText("5 只跳上岸 3 只：5 - 3 = ?", "3 Hopped Ashore: 5 - 3 = ?"),
                    spokenPrompt = LocalizedText("五只小青蛙跳上岸三只，木船上还剩几只小青蛙？", "Five frogs, three hopped ashore, how many frogs stay in the boat?")
                ),
                BoatMathRound(
                    id = "sub_q4", isGuided = false, isSubtraction = true,
                    totalSeats = 6, initialAboard = 6, departedCount = 3, answer = 3, options = numOptions(3, 6),
                    titleFormula = LocalizedText("6 只跳上岸 3 只：6 - 3 = ?", "3 Hopped Ashore: 6 - 3 = ?"),
                    spokenPrompt = LocalizedText("六只小青蛙跳上岸三只，数一数船舱里还剩几只？", "Six frogs, three hopped ashore, how many remain in the boat?")
                ),
                BoatMathRound(
                    id = "sub_q5", isGuided = false, isSubtraction = true,
                    totalSeats = 6, initialAboard = 6, departedCount = 1, answer = 5, options = numOptions(5, 6),
                    titleFormula = LocalizedText("6 只跳上岸 1 只：6 - 1 = ?", "1 Hopped Ashore: 6 - 1 = ?"),
                    spokenPrompt = LocalizedText("六只小青蛙有一只跳上岸啦，木船上还剩几只呢？", "Six frogs, one hopped ashore, how many stay on the boat?")
                )
            )
            g to qPool
        }

        Age56BoatMode.MAKE_8_AND_10 -> {
            val g = BoatMathRound(
                id = "b10_g1", isGuided = true, isSubtraction = false,
                totalSeats = 10, initialAboard = 7, answer = 3, options = numOptions(3, 8),
                titleFormula = LocalizedText("十格船凑十：7 + ? = 10", "Make 10 Boat: 7 + ? = 10"),
                spokenPrompt = LocalizedText("上排 5 只加下排 2 只是 7 只，还空 3 格，7 加 3 等于 10！", "7 aboard and 3 empty seats—7 plus 3 makes 10!")
            )
            val qPool = listOf(
                BoatMathRound(
                    id = "b8_q1", isGuided = false, isSubtraction = false,
                    totalSeats = 8, initialAboard = 5, answer = 3, options = numOptions(3, 8),
                    titleFormula = LocalizedText("8 座木船凑满：5 + ? = 8", "Make 8 Boat: 5 + ? = 8"),
                    spokenPrompt = LocalizedText("8 座木船已经坐了 5 只小青蛙，还差几只凑满 8 只？", "5 frogs in an 8-seat boat—how many more to make 8?")
                ),
                BoatMathRound(
                    id = "b10_q2", isGuided = false, isSubtraction = false,
                    totalSeats = 10, initialAboard = 6, answer = 4, options = numOptions(4, 8),
                    titleFormula = LocalizedText("十格船凑十：6 + ? = 10", "Make 10 Boat: 6 + ? = 10"),
                    spokenPrompt = LocalizedText("十格大船已经坐了 6 只青蛙，还要几只才能凑满 10 只？", "6 frogs in the 10-seat boat—how many more make 10?")
                ),
                BoatMathRound(
                    id = "b8_q3", isGuided = false, isSubtraction = false,
                    totalSeats = 8, initialAboard = 6, answer = 2, options = numOptions(2, 8),
                    titleFormula = LocalizedText("8 座木船凑满：6 + ? = 8", "Make 8 Boat: 6 + ? = 8"),
                    spokenPrompt = LocalizedText("八座木船已经坐了六只小青蛙，还差几只凑满八只？", "Six frogs in an eight seat boat, how many more to make eight?")
                ),
                BoatMathRound(
                    id = "b10_q4", isGuided = false, isSubtraction = false,
                    totalSeats = 10, initialAboard = 9, answer = 1, options = numOptions(1, 8),
                    titleFormula = LocalizedText("十格船凑十：9 + ? = 10", "Make 10 Boat: 9 + ? = 10"),
                    spokenPrompt = LocalizedText("十格大船已经坐了九只小青蛙，只差几只就凑满十只啦？", "Nine frogs in the ten seat boat, how many more to make ten?")
                ),
                BoatMathRound(
                    id = "b10_q5", isGuided = false, isSubtraction = false,
                    totalSeats = 10, initialAboard = 7, answer = 3, options = numOptions(3, 8),
                    titleFormula = LocalizedText("十格船凑十：7 + ? = 10", "Make 10 Boat: 7 + ? = 10"),
                    spokenPrompt = LocalizedText("十格大船坐了七只小青蛙，还要再上几只凑成十？", "Seven frogs in the ten seat boat, how many more make ten?")
                )
            )
            g to qPool
        }

        Age56BoatMode.MAGIC_ACADEMY_GRAD -> {
            val g = BoatMathRound(
                id = "grad_g1", isGuided = true, isSubtraction = false,
                totalSeats = 10, initialAboard = 8, answer = 2, options = numOptions(2, 8),
                titleFormula = LocalizedText("毕业挑战 · 凑十船：8 + ? = 10", "Graduation: 8 + ? = 10"),
                spokenPrompt = LocalizedText("十格大船坐了 8 只青蛙，还差 2 只凑成 10！", "8 aboard—add 2 more to make 10!")
            )
            val qPool = listOf(
                BoatMathRound(
                    id = "grad_q1", isGuided = false, isSubtraction = true,
                    totalSeats = 6, initialAboard = 6, departedCount = 2, answer = 4, options = numOptions(4, 6),
                    titleFormula = LocalizedText("下船减法：6 - 2 = ?", "Ashore Subtraction: 6 - 2 = ?"),
                    spokenPrompt = LocalizedText("6 只青蛙跳上岸 2 只，木船上还剩几只呢？", "6 frogs, 2 hopped ashore—how many remain?")
                ),
                BoatMathRound(
                    id = "grad_q2", isGuided = false, isSubtraction = false,
                    totalSeats = 10, initialAboard = 5, answer = 5, options = numOptions(5, 8),
                    titleFormula = LocalizedText("双五凑十：5 + ? = 10", "Make 10 Boat: 5 + ? = 10"),
                    spokenPrompt = LocalizedText("上排坐满 5 只，下排全空着，5 加几等于 10 呢？", "Top row has 5—how many more in the bottom row to make 10?")
                ),
                BoatMathRound(
                    id = "grad_q3", isGuided = false, isSubtraction = true,
                    totalSeats = 8, initialAboard = 8, departedCount = 3, answer = 5, options = numOptions(5, 8),
                    titleFormula = LocalizedText("8 只跳上岸 3 只：8 - 3 = ?", "3 Hopped Ashore: 8 - 3 = ?"),
                    spokenPrompt = LocalizedText("八只小青蛙跳上岸三只，大木船上还剩几只呢？", "Eight frogs, three hopped ashore, how many remain on the boat?")
                ),
                BoatMathRound(
                    id = "grad_q4", isGuided = false, isSubtraction = false,
                    totalSeats = 10, initialAboard = 8, answer = 2, options = numOptions(2, 8),
                    titleFormula = LocalizedText("十格船凑十：8 + ? = 10", "Make 10 Boat: 8 + ? = 10"),
                    spokenPrompt = LocalizedText("十格大船已经坐了八只青蛙，还要几只凑满十只？", "Eight frogs in the ten seat boat, how many more make ten?")
                ),
                BoatMathRound(
                    id = "b10_q2", isGuided = false, isSubtraction = false,
                    totalSeats = 10, initialAboard = 6, answer = 4, options = numOptions(4, 8),
                    titleFormula = LocalizedText("十格船凑十：6 + ? = 10", "Make 10 Boat: 6 + ? = 10"),
                    spokenPrompt = LocalizedText("十格大船已经坐了 6 只青蛙，还要几只才能凑满 10 只？", "6 frogs in the 10-seat boat—how many more make 10?")
                )
            )
            g to qPool
        }

        Age56BoatMode.SUBTRACT_FROM_8_10 -> {
            val g = BoatMathRound(
                id = "grad_q3", isGuided = true, isSubtraction = true,
                totalSeats = 8, initialAboard = 8, departedCount = 3, answer = 5, options = numOptions(5, 8),
                titleFormula = LocalizedText("8 只跳上岸 3 只：8 - 3 = ?", "3 Hopped Ashore: 8 - 3 = ?"),
                spokenPrompt = LocalizedText("八只小青蛙跳上岸三只，大木船上还剩几只呢？", "Eight frogs, three hopped ashore, how many remain on the boat?")
            )
            val qPool = listOf(
                BoatMathRound(
                    id = "sub10_q1", isGuided = false, isSubtraction = true,
                    totalSeats = 10, initialAboard = 10, departedCount = 3, answer = 7, options = numOptions(7, 9),
                    titleFormula = LocalizedText("10 只跳上岸 3 只：10 - 3 = ?", "3 Hopped Ashore: 10 - 3 = ?"),
                    spokenPrompt = LocalizedText("十格大船十只青蛙跳上岸三只，船上还剩几只？", "Ten frogs on the big boat, three hopped ashore, how many stay on the boat?")
                ),
                BoatMathRound(
                    id = "sub10_q2", isGuided = false, isSubtraction = true,
                    totalSeats = 10, initialAboard = 10, departedCount = 4, answer = 6, options = numOptions(6, 9),
                    titleFormula = LocalizedText("10 只跳上岸 4 只：10 - 4 = ?", "4 Hopped Ashore: 10 - 4 = ?"),
                    spokenPrompt = LocalizedText("十只小青蛙跳上岸四只，数一数大木船上还剩几只？", "Ten frogs, four hopped ashore, how many frogs remain on the boat?")
                ),
                BoatMathRound(
                    id = "sub8_q3", isGuided = false, isSubtraction = true,
                    totalSeats = 8, initialAboard = 8, departedCount = 2, answer = 6, options = numOptions(6, 8),
                    titleFormula = LocalizedText("8 只跳上岸 2 只：8 - 2 = ?", "2 Hopped Ashore: 8 - 2 = ?"),
                    spokenPrompt = LocalizedText("八只小青蛙跳上岸两只，木船上还剩几只小青蛙？", "Eight frogs, two hopped ashore, how many remain in the boat?")
                ),
                BoatMathRound(
                    id = "grad_q1", isGuided = false, isSubtraction = true,
                    totalSeats = 6, initialAboard = 6, departedCount = 2, answer = 4, options = numOptions(4, 6),
                    titleFormula = LocalizedText("下船减法：6 - 2 = ?", "Ashore Subtraction: 6 - 2 = ?"),
                    spokenPrompt = LocalizedText("6 只青蛙跳上岸 2 只，木船上还剩几只呢？", "6 frogs, 2 hopped ashore—how many remain?")
                )
            )
            g to qPool
        }
    }

    val takeCount = if (mode == Age56BoatMode.MAGIC_ACADEMY_GRAD) 4 else 3
    val sampledQuizzes = quizPool.shuffled(rng).take(takeCount)
    return if (isQuickReview) sampledQuizzes else listOf(guided) + sampledQuizzes
}
