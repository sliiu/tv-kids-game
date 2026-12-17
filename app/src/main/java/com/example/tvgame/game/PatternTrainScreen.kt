package com.example.tvgame.game

import com.example.tvgame.ui.components.StorybookSymbolText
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
import com.example.tvgame.ui.components.drawPictureBookGroundShadow
import com.example.tvgame.ui.components.drawProportionalCuteFace
import com.example.tvgame.ui.theme.CreamBorder
import com.example.tvgame.ui.theme.CreamCard
import com.example.tvgame.ui.theme.FocusRingGold
import com.example.tvgame.ui.theme.OutlineWarm
import com.example.tvgame.ui.theme.StarGold
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

enum class PatternTrainTheme {
    /** D3：ABAB 双元素交替规律小火车 */
    TRAIN_AB,
    /** D7：AABB / ABB / AAB 进阶周期规律小火车 */
    TRAIN_AABB,
    /** D9：小种子发芽记（三幕时间因果排序：种子发芽、小鸡破壳、蝴蝶破茧） */
    STORY_SEED_ORDER,
    /** D12：彩虹列车长毕业秀（ABC 三元素规律 + 故事排序综合） */
    RAINBOW_CAPTAIN,
    /** D15：生命成长三部曲（种子开花 + 小鸡破壳 + 蝴蝶破茧 5 轮故事推理） */
    LIFE_CYCLE_STORIES
}

enum class TrainToken(
    val primaryColor: Color,
    val spokenName: LocalizedText
) {
    CAR_RED(Color(0xFFEF5B5B), LocalizedText("红车厢", "Red Car", "あか", "빨간 칸")),
    CAR_BLUE(Color(0xFF3CAED8), LocalizedText("蓝车厢", "Blue Car", "あお", "파란 칸")),
    CAR_YELLOW(Color(0xFFF6C65B), LocalizedText("黄车厢", "Yellow Car", "きいろ", "노란 칸")),
    CAR_GREEN(Color(0xFF57B868), LocalizedText("绿车厢", "Green Car", "みどり", "초록 칸")),

    STORY_SEED_1(Color(0xFFB07D4F), LocalizedText("播下小种子", "Plant the Seed", "たねをまく", "씨앗 심기")),
    STORY_SEED_2(Color(0xFF67C26F), LocalizedText("长出小绿芽", "Little Green Sprout", "めがでる", "새싹 돋기")),
    STORY_SEED_3(Color(0xFFFFB703), LocalizedText("开出太阳花", "Blooming Sunflower", "はながさく", "꽃 피기")),

    STORY_EGG_1(Color(0xFFF4E4C9), LocalizedText("圆圆的鸡蛋", "Whole Egg", "たまご", "달걀")),
    STORY_EGG_2(Color(0xFFF6C65B), LocalizedText("咔嚓破壳啦", "Cracking Shell", "ひびわれた", "껍질 깨기")),
    STORY_EGG_3(Color(0xFFFF9F1C), LocalizedText("毛茸茸小鸡", "Fluffy Chick", "ひよこ", "병아리")),

    STORY_CATERPILLAR_1(Color(0xFF74C69D), LocalizedText("圆滚滚毛毛虫", "Little Caterpillar", "あおむし", "애벌레")),
    STORY_CATERPILLAR_2(Color(0xFFD4A373), LocalizedText("安静的小茧蛹", "Cozy Chrysalis", "さなぎ", "번데기")),
    STORY_CATERPILLAR_3(Color(0xFFFF8FAB), LocalizedText("美丽花蝴蝶", "Colorful Butterfly", "ちょうちょ", "예쁜 나비"));

    val audioKey: String
        get() = "train_tok_${name.lowercase()}"
}

internal data class PatternSequenceRound(
    val id: String,
    val isGuided: Boolean,
    val isTrainMode: Boolean,
    val visibleSlots: List<TrainToken?>,
    val answer: TrainToken,
    val options: List<TrainToken>,
    val titlePrompt: LocalizedText,
    val spokenPrompt: LocalizedText,
    val promptRawKey: String = "train_${id}_prompt"
)

private val TrainAccent = Color(0xFFE76F51)

/**
 * 4 岁核心引擎 `PATTERN_TRAIN`（嘟嘟规律小火车 & 三幕故事排序交互剧场）：
 * - 支持多种颜色车厢周期组合（AB / AABB / ABB / AAB / ABC）与三组自然生长故事按 `sessionSeed` 动态抽样与洗牌。
 */
@Composable
fun PatternTrainScreen(
    language: AppLanguage,
    audioManager: KidsAudioManager,
    theme: PatternTrainTheme,
    levelTitle: LocalizedText,
    onLevelCompleted: (stars: Int) -> Unit,
    onBackToHome: () -> Unit
) {
    val dailyCtx = LocalDailySessionContext.current
    val isQuickReview = dailyCtx?.quickReview == true
    val strings = AppStringsProvider.get(language)
    var sessionSeed by remember(theme) { mutableIntStateOf(Random.nextInt()) }
    val rounds = remember(theme, isQuickReview, sessionSeed) {
        buildPatternRounds(theme, seed = sessionSeed, isQuickReview = isQuickReview)
    }
    val totalStars = remember(rounds) { rounds.count { !it.isGuided }.coerceAtLeast(1) }
    val scope = rememberCoroutineScope()

    var inIntro by remember(isQuickReview, theme) {
        mutableStateOf(!isQuickReview)
    }
    var roundIdx by remember(theme, isQuickReview, sessionSeed) { mutableIntStateOf(0) }
    var earnedStars by remember(theme, sessionSeed) { mutableIntStateOf(0) }
    var isComplete by remember(theme, sessionSeed) { mutableStateOf(false) }
    var isTransitioning by remember { mutableStateOf(false) }
    var solvedCurrent by remember { mutableStateOf(false) }
    var wrongShakeToken by remember { mutableStateOf<TrainToken?>(null) }
    var wrongAttempts by remember { mutableIntStateOf(0) }
    val trainDepartX = remember { Animatable(0f) }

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
            accentColor = TrainAccent,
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
            wrongShakeToken = null
            wrongAttempts = 0
            trainDepartX.snapTo(0f)
            audioManager.speakByKey(currentRound.spokenPrompt.get(language), currentRound.promptRawKey)
        }
    }

    StorybookTvScaffold {
        if (isComplete) {
            StickerRewardStage(
                language = language,
                audioManager = audioManager,
                sticker = StickerId.PATTERN_CAPTAIN,
                earnedStars = totalStars,
                accentColor = TrainAccent,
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
            PatternTrainIntroTheater(
                language = language,
                audioManager = audioManager,
                theme = theme,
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
                    accentColor = TrainAccent,
                    earnedStars = earnedStars,
                    totalStars = totalStars,
                    centerContent = stageStrip
                )

                MascotPromptBubble(
                    title = currentRound.titlePrompt.get(language),
                    subtitle = null,
                    accentColor = TrainAccent
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.92f)
                        .height(126.dp)
                        .clip(RoundedCornerShape(30.dp))
                        .background(if (currentRound.isTrainMode) Color(0xFFE7F5FF) else Color(0xFFFFF8E8))
                        .border(3.dp, CreamBorder, RoundedCornerShape(30.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.offset {
                            IntOffset((trainDepartX.value * density).roundToInt(), 0)
                        }
                    ) {
                        if (currentRound.isTrainMode) {
                            LocomotiveHeadCanvas(modifier = Modifier.size(width = 86.dp, height = 88.dp))
                        }

                        currentRound.visibleSlots.forEachIndexed { slotIdx, slotToken ->
                            val actualToken = slotToken ?: if (solvedCurrent) currentRound.answer else null
                            val isMysterySlot = slotToken == null

                            Box(
                                modifier = Modifier
                                    .size(if (currentRound.isTrainMode) 86.dp else 108.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(
                                        if (isMysterySlot && !solvedCurrent) Color.White else CreamCard
                                    )
                                    .border(
                                        width = if (isMysterySlot) 3.5.dp else 2.dp,
                                        color = when {
                                            isMysterySlot && solvedCurrent -> StarGold
                                            isMysterySlot -> TrainAccent
                                            else -> CreamBorder
                                        },
                                        shape = RoundedCornerShape(20.dp)
                                    )
                                    .padding(6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (actualToken != null) {
                                    PatternTokenCanvas(
                                        token = actualToken,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Text(
                                        text = "?",
                                        fontSize = 40.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = TrainAccent
                                    )
                                }
                            }

                            if (!currentRound.isTrainMode && slotIdx < currentRound.visibleSlots.lastIndex) {
                                StorybookSymbolText(
                                    text = "▶",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = TrainAccent
                                )
                            }
                        }
                    }
                }

                key(sessionSeed, roundIdx, currentRound.id) {
                    VoiceChoiceGroup(enabled = !isTransitioning && !solvedCurrent) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        currentRound.options.forEachIndexed { idx, opt ->
                            val isTarget = opt == currentRound.answer
                            val isCelebrating = solvedCurrent && isTarget
                            val isShaking = wrongShakeToken == opt
                            var cardFocused by remember { mutableStateOf(false) }

                            val shakeX = remember { Animatable(0f) }
                            val dimmed = !isTarget && (currentRound.isGuided || solvedCurrent)
                            val alphaAnim by animateFloatAsState(
                                targetValue = if (dimmed) 0.45f else 1f,
                                animationSpec = tween(220),
                                label = "train_opt_dim"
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
                                    accentColor = TrainAccent,
                                    isCardFocused = cardFocused
                                )

                                ToyFocusCard(
                                    modifier = (if (idx == 0) Modifier.focusRequester(firstFocus) else Modifier)
                                        .width(188.dp)
                                        .height(142.dp)
                                        .offset { IntOffset(shakeX.value.roundToInt(), 0) },
                                    baseColor = if (isCelebrating) Color(0xFFFFF8DC) else CreamCard,
                                    depthColor = if (isCelebrating) FocusRingGold else CreamBorder,
                                    cornerRadius = 28.dp,
                                    focusedScale = 1.10f,
                                    selectedRingColor = when {
                                        isCelebrating -> StarGold
                                        pointerMode == GuidedPointerMode.FULL_BOUNCE -> TrainAccent
                                        else -> null
                                    },
                                    onFocusStateChanged = { cardFocused = it },
                                    onFocused = {
                                        if (idx == 0 && suppressFirstVoice) {
                                            suppressFirstVoice = false
                                        } else if (!isTransitioning) {
                                            audioManager.playFocusTick()
                                            audioManager.speakByKey(opt.spokenName.get(language), opt.audioKey)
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
                                                if (currentRound.isTrainMode) {
                                                    delay(380L)
                                                    trainDepartX.animateTo(-160f, tween(620, easing = FastOutSlowInEasing))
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
                                            wrongShakeToken = opt
                                            wrongAttempts += 1
                                            val retry = LocalizedText(
                                                "跟着前面的顺序念一念，看看问号该排谁呀？",
                                                "Say the pattern out loud from the start—what comes next?"
                                            ).get(language)
                                            audioManager.speakWrongThenReplayQuestion(
                                                scope = scope,
                                                language = language,
                                                questionFallback = currentRound.spokenPrompt.get(language),
                                                questionRawKey = currentRound.promptRawKey,
                                                extraGentleHint = retry
                                            )
                                            scope.launch {
                                                delay(620L)
                                                wrongShakeToken = null
                                            }
                                        }
                                    }
                                ) { focusedNow ->
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(14.dp)
                                            .graphicsLayer {
                                                alpha = if (focusedNow && dimmed) 0.78f else alphaAnim
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        PatternTokenCanvas(
                                            token = opt,
                                            modifier = Modifier.size(106.dp)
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
private fun PatternTrainIntroTheater(
    language: AppLanguage,
    audioManager: KidsAudioManager,
    theme: PatternTrainTheme,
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
    var highlightIdx by remember { mutableIntStateOf(-1) }
    var isAnimating by remember { mutableStateOf(false) }

    val demoTokens = remember(theme) {
        when (theme) {
            PatternTrainTheme.TRAIN_AB -> listOf(
                TrainToken.CAR_RED, TrainToken.CAR_BLUE, TrainToken.CAR_RED, TrainToken.CAR_BLUE, TrainToken.CAR_RED
            )
            PatternTrainTheme.TRAIN_AABB -> listOf(
                TrainToken.CAR_RED, TrainToken.CAR_RED, TrainToken.CAR_YELLOW, TrainToken.CAR_YELLOW, TrainToken.CAR_RED
            )
            PatternTrainTheme.STORY_SEED_ORDER -> listOf(
                TrainToken.STORY_SEED_1, TrainToken.STORY_SEED_2, TrainToken.STORY_SEED_3
            )
            PatternTrainTheme.LIFE_CYCLE_STORIES -> listOf(
                TrainToken.STORY_CATERPILLAR_1, TrainToken.STORY_CATERPILLAR_2, TrainToken.STORY_CATERPILLAR_3
            )
            PatternTrainTheme.RAINBOW_CAPTAIN -> listOf(
                TrainToken.CAR_RED, TrainToken.CAR_YELLOW, TrainToken.CAR_BLUE, TrainToken.CAR_RED, TrainToken.CAR_YELLOW, TrainToken.CAR_BLUE
            )
        }
    }

    val inviteVoice = remember(theme, language) {
        when (theme) {
            PatternTrainTheme.STORY_SEED_ORDER, PatternTrainTheme.LIFE_CYCLE_STORIES -> LocalizedText(
                "小种子是怎么长成太阳花的呢？按一下确认键，看它一步步长大吧！",
                "How does a little seed grow into a sunflower? Press OK to watch!"
            )
            else -> LocalizedText(
                "呜呜！规律小火车进站啦！按一下确认键，听听车厢是怎么按规律排队的吧！",
                "Choo-choo! The pattern train is here! Press OK to see how the cars line up!"
            )
        }.get(language)
    }

    val revealVoice = remember(theme, language) {
        when (theme) {
            PatternTrainTheme.TRAIN_AB -> LocalizedText(
                "红、蓝、红、蓝、红！一红一蓝轮流排，规律找出来啦！再按确认键当列车长吧！",
                "Red, Blue, Red, Blue, Red! They take turns! Press OK to be the captain!"
            )
            PatternTrainTheme.TRAIN_AABB -> LocalizedText(
                "红、红、黄、黄！两个红再接两个黄，真整齐！再按确认键试试吧！",
                "Red, Red, Yellow, Yellow! Two by two! Press OK to play!"
            )
            PatternTrainTheme.STORY_SEED_ORDER, PatternTrainTheme.LIFE_CYCLE_STORIES -> LocalizedText(
                "先播下小种子，再长出小绿芽，最后开出大太阳花！再按确认键开始排故事吧！",
                "First plant the seed, then sprout leaves, then bloom a flower! Press OK!"
            )
            PatternTrainTheme.RAINBOW_CAPTAIN -> LocalizedText(
                "红、黄、蓝，红、黄、蓝！三种颜色循环排！再按确认键出发吧！",
                "Red, Yellow, Blue—three colors repeating! Press OK to start!"
            )
        }.get(language)
    }

    val inviteRawKey = remember(theme) {
        if (theme == PatternTrainTheme.STORY_SEED_ORDER || theme == PatternTrainTheme.LIFE_CYCLE_STORIES) {
            "train_story_intro"
        } else {
            "train_pattern_intro"
        }
    }
    val revealRawKey = remember(theme) {
        if (theme == PatternTrainTheme.LIFE_CYCLE_STORIES) {
            "train_reveal_story_seed_order"
        } else {
            "train_reveal_${theme.name.lowercase()}"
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
            accentColor = TrainAccent,
            earnedStars = earnedStars,
            totalStars = totalStars,
            centerContent = stageBadge
        )

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            GuidedCardPointer(
                mode = if (step == 0) GuidedPointerMode.FULL_BOUNCE else GuidedPointerMode.CELEBRATE,
                accentColor = TrainAccent,
                isCardFocused = false
            )

            ToyFocusCard(
                modifier = Modifier
                    .focusRequester(stageFocus)
                    .width(768.dp)
                    .height(312.dp),
                baseColor = Color(0xFFFFFBF2),
                depthColor = TrainAccent.copy(alpha = 0.55f),
                cornerRadius = 38.dp,
                focusedScale = 1.03f,
                selectedRingColor = TrainAccent,
                onSelected = {
                    if (isInputLocked || isAnimating) return@ToyFocusCard
                    if (step == 0) {
                        isAnimating = true
                        scope.launch {
                            for (i in demoTokens.indices) {
                                highlightIdx = i
                                audioManager.playFocusTick()
                                delay(280L)
                            }
                            audioManager.playSuccessChime()
                            audioManager.speakByKey(revealVoice, revealRawKey)
                            step = 1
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
                                colors = listOf(Color(0xFFE8F7FF), Color(0xFFFFFBF2), Color(0xFFD6EFC7))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (step >= 1) {
                        RotatingSunburst(color = StarGold, modifier = Modifier.size(230.dp))
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val isStoryIntro = theme == PatternTrainTheme.STORY_SEED_ORDER || theme == PatternTrainTheme.LIFE_CYCLE_STORIES
                        if (!isStoryIntro) {
                            LocomotiveHeadCanvas(modifier = Modifier.size(92.dp))
                        }
                        demoTokens.forEachIndexed { i, tok ->
                            val revealed = step >= 1 || i < demoTokens.lastIndex || highlightIdx == i
                            val activeGlow = highlightIdx == i
                            Surface(
                                color = CreamCard,
                                shape = RoundedCornerShape(22.dp),
                                modifier = Modifier
                                    .size(if (isStoryIntro) 136.dp else 94.dp)
                                    .border(
                                        width = if (activeGlow) 4.dp else 2.5.dp,
                                        color = if (activeGlow) StarGold else CreamBorder,
                                        shape = RoundedCornerShape(22.dp)
                                    )
                            ) {
                                Box(Modifier.fillMaxSize().padding(8.dp), contentAlignment = Alignment.Center) {
                                    if (revealed) {
                                        PatternTokenCanvas(token = tok, modifier = Modifier.fillMaxSize())
                                    } else {
                                        Text(
                                            text = "?",
                                            fontSize = 42.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = TrainAccent
                                        )
                                    }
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

@Composable
fun LocomotiveHeadCanvas(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawPictureBookGroundShadow(w * 0.50f, h * 0.92f, w * 0.78f, h * 0.10f, alpha = 0.20f)

        // 3D 黏土蒸汽云团
        drawClaySphere(Offset(w * 0.30f, h * 0.14f), w * 0.105f, Color(0xFFFDFBF7))
        drawClaySphere(Offset(w * 0.44f, h * 0.08f), w * 0.075f, Color(0xFFF8F9FA))

        // 烟囱与黄铜帽檐
        drawClayRoundBlock(Offset(w * 0.23f, h * 0.23f), Size(w * 0.14f, h * 0.22f), Color(0xFF4A5568), cornerRadius = w * 0.04f)
        drawClayRoundBlock(Offset(w * 0.20f, h * 0.20f), Size(w * 0.20f, h * 0.07f), StarGold, cornerRadius = w * 0.03f)

        // 驾驶室与突出车顶
        drawClayRoundBlock(Offset(w * 0.46f, h * 0.25f), Size(w * 0.44f, h * 0.47f), Color(0xFFE76F51), cornerRadius = w * 0.10f)
        drawClayRoundBlock(Offset(w * 0.43f, h * 0.20f), Size(w * 0.50f, h * 0.09f), Color(0xFFC84B31), cornerRadius = w * 0.04f)

        // 立体圆锅炉、前车灯与金色排障器
        val cowcatcher = Path().apply {
            moveTo(w * 0.13f, h * 0.56f)
            lineTo(w * 0.03f, h * 0.74f)
            lineTo(w * 0.17f, h * 0.74f)
            close()
        }
        drawPath(cowcatcher, StarGold)
        drawClayRoundBlock(Offset(w * 0.13f, h * 0.40f), Size(w * 0.44f, h * 0.32f), Color(0xFFF4A261), cornerRadius = w * 0.10f)
        drawClaySphere(Offset(w * 0.13f, h * 0.49f), w * 0.06f, Color(0xFFFFEA85))

        // 天蓝玻璃车窗与斜向高光
        drawClayRoundBlock(Offset(w * 0.56f, h * 0.32f), Size(w * 0.24f, h * 0.20f), Color(0xFFBAE6FD), cornerRadius = w * 0.06f)
        drawLine(
            color = Color.White.copy(alpha = 0.75f),
            start = Offset(w * 0.60f, h * 0.47f),
            end = Offset(w * 0.73f, h * 0.35f),
            strokeWidth = (w * 0.032f).coerceIn(1.2f, 3.5f),
            cap = StrokeCap.Round
        )

        // 底盘横梁与金轴芯车轮
        drawRoundRect(Color(0xFF3D405B), Offset(w * 0.12f, h * 0.69f), Size(w * 0.80f, h * 0.07f), CornerRadius(w * 0.03f, w * 0.03f))
        drawClaySphere(Offset(w * 0.30f, h * 0.79f), w * 0.14f, Color(0xFF3D405B))
        drawClaySphere(Offset(w * 0.30f, h * 0.79f), w * 0.055f, StarGold)
        drawClaySphere(Offset(w * 0.70f, h * 0.79f), w * 0.14f, Color(0xFF3D405B))
        drawClaySphere(Offset(w * 0.70f, h * 0.79f), w * 0.055f, StarGold)
    }
}

@Composable
fun PatternTokenCanvas(
    token: TrainToken,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val minDim = minOf(w, h)
        drawPictureBookGroundShadow(w * 0.50f, h * 0.90f, w * 0.66f, h * 0.10f, alpha = 0.17f)

        when (token) {
            TrainToken.CAR_RED, TrainToken.CAR_BLUE, TrainToken.CAR_YELLOW, TrainToken.CAR_GREEN -> {
                // 左右车钩
                drawRoundRect(Color(0xFF4A5568), Offset(w * 0.03f, h * 0.54f), Size(w * 0.10f, h * 0.08f), CornerRadius(minDim * 0.03f, minDim * 0.03f))
                drawRoundRect(Color(0xFF4A5568), Offset(w * 0.87f, h * 0.54f), Size(w * 0.10f, h * 0.08f), CornerRadius(minDim * 0.03f, minDim * 0.03f))
                // 3D 车厢体 + 顶部檐边
                drawClayRoundBlock(
                    topLeft = Offset(w * 0.10f, h * 0.24f),
                    blockSize = Size(w * 0.80f, h * 0.48f),
                    baseColor = token.primaryColor,
                    cornerRadius = minDim * 0.14f
                )
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.28f),
                    topLeft = Offset(w * 0.18f, h * 0.36f),
                    size = Size(w * 0.64f, h * 0.22f),
                    cornerRadius = CornerRadius(minDim * 0.07f, minDim * 0.07f)
                )
                drawRoundRect(Color(0xFF3D405B), Offset(w * 0.14f, h * 0.68f), Size(w * 0.72f, h * 0.06f), CornerRadius(minDim * 0.03f, minDim * 0.03f))
                drawClaySphere(Offset(w * 0.28f, h * 0.78f), w * 0.13f, Color(0xFF3D405B))
                drawClaySphere(Offset(w * 0.28f, h * 0.78f), w * 0.05f, StarGold)
                drawClaySphere(Offset(w * 0.72f, h * 0.78f), w * 0.13f, Color(0xFF3D405B))
                drawClaySphere(Offset(w * 0.72f, h * 0.78f), w * 0.05f, StarGold)
            }

            TrainToken.STORY_SEED_1 -> {
                // 立体松软泥土丘 + 发光金种子
                drawClayOval(Offset(w * 0.16f, h * 0.56f), Size(w * 0.68f, h * 0.30f), Color(0xFF9C6639), highlightAlpha = 0.25f)
                drawClayOval(Offset(w * 0.26f, h * 0.62f), Size(w * 0.48f, h * 0.22f), Color(0xFFB07D4F), highlightAlpha = 0.22f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFFF3B0).copy(alpha = 0.55f), Color.Transparent),
                        center = Offset(w * 0.50f, h * 0.50f),
                        radius = w * 0.22f
                    ),
                    radius = w * 0.22f,
                    center = Offset(w * 0.50f, h * 0.50f)
                )
                drawClayOval(Offset(w * 0.41f, h * 0.40f), Size(w * 0.18f, h * 0.25f), Color(0xFFF6C65B))
            }

            TrainToken.STORY_SEED_2 -> {
                val stemW = (minDim * 0.075f).coerceIn(2.5f, 8f)
                drawClayOval(Offset(w * 0.16f, h * 0.62f), Size(w * 0.68f, h * 0.24f), Color(0xFFA46D3F), highlightAlpha = 0.25f)
                drawLine(
                    color = Color(0xFF3D9E50),
                    start = Offset(w * 0.50f, h * 0.68f),
                    end = Offset(w * 0.50f, h * 0.34f),
                    strokeWidth = stemW,
                    cap = StrokeCap.Round
                )
                drawClayOval(Offset(w * 0.22f, h * 0.27f), Size(w * 0.28f, h * 0.17f), Color(0xFF67C26F))
                drawClayOval(Offset(w * 0.50f, h * 0.27f), Size(w * 0.28f, h * 0.17f), Color(0xFF57B868))
                val veinW = (minDim * 0.022f).coerceIn(1f, 2.5f)
                drawLine(Color(0xFFD8F3DC), Offset(w * 0.47f, h * 0.36f), Offset(w * 0.30f, h * 0.34f), strokeWidth = veinW, cap = StrokeCap.Round)
                drawLine(Color(0xFFD8F3DC), Offset(w * 0.53f, h * 0.36f), Offset(w * 0.70f, h * 0.34f), strokeWidth = veinW, cap = StrokeCap.Round)
            }

            TrainToken.STORY_SEED_3 -> {
                val stemW = (minDim * 0.075f).coerceIn(2.5f, 8f)
                drawLine(
                    color = Color(0xFF3D9E50),
                    start = Offset(w * 0.50f, h * 0.85f),
                    end = Offset(w * 0.50f, h * 0.42f),
                    strokeWidth = stemW,
                    cap = StrokeCap.Round
                )
                drawClayOval(Offset(w * 0.28f, h * 0.63f), Size(w * 0.21f, h * 0.12f), Color(0xFF67C26F))
                drawClayOval(Offset(w * 0.51f, h * 0.66f), Size(w * 0.21f, h * 0.12f), Color(0xFF57B868))
                for (i in 0 until 10) {
                    val a = (i * 36.0) * PI / 180.0
                    val px = w * 0.50f + (w * 0.225f * cos(a)).toFloat()
                    val py = h * 0.37f + (h * 0.225f * sin(a)).toFloat()
                    drawClaySphere(Offset(px, py), w * 0.095f, if (i % 2 == 0) Color(0xFFFFCA3A) else Color(0xFFFFB703))
                }
                drawClaySphere(Offset(w * 0.50f, h * 0.37f), w * 0.155f, Color(0xFF8D5B38))
                drawProportionalCuteFace(Offset(w * 0.50f, h * 0.38f), w * 0.085f, eyeColor = Color(0xFFFFF8E8), showBlush = false)
            }

            TrainToken.STORY_EGG_1 -> {
                drawClayOval(
                    topLeft = Offset(w * 0.26f, h * 0.17f),
                    ovalSize = Size(w * 0.48f, h * 0.67f),
                    baseColor = Color(0xFFF7E4C6),
                    highlightAlpha = 0.48f
                )
                drawCircle(Color(0xFFD9B88F).copy(alpha = 0.45f), radius = w * 0.025f, center = Offset(w * 0.58f, h * 0.58f))
                drawCircle(Color(0xFFD9B88F).copy(alpha = 0.40f), radius = w * 0.018f, center = Offset(w * 0.43f, h * 0.66f))
            }

            TrainToken.STORY_EGG_2 -> {
                // 破壳缝隙里透出小鸡黄绒毛与发亮双眼
                drawClayOval(Offset(w * 0.29f, h * 0.32f), Size(w * 0.42f, h * 0.36f), Color(0xFFFFD166))
                val eyeR = w * 0.032f
                val leftEye = Offset(w * 0.43f, h * 0.48f)
                val rightEye = Offset(w * 0.57f, h * 0.48f)
                drawCircle(OutlineWarm, radius = eyeR, center = leftEye)
                drawCircle(OutlineWarm, radius = eyeR, center = rightEye)
                drawCircle(Color.White, radius = (eyeR * 0.42f).coerceAtLeast(0.7f), center = leftEye + Offset(-eyeR * 0.25f, -eyeR * 0.25f))
                drawCircle(Color.White, radius = (eyeR * 0.42f).coerceAtLeast(0.7f), center = rightEye + Offset(-eyeR * 0.25f, -eyeR * 0.25f))

                // 上下裂开的立体蛋壳
                drawClayOval(Offset(w * 0.27f, h * 0.15f), Size(w * 0.46f, h * 0.26f), Color(0xFFF7E4C6))
                drawClayOval(Offset(w * 0.25f, h * 0.55f), Size(w * 0.50f, h * 0.30f), Color(0xFFF5DEC0))
                val crackW = (minDim * 0.038f).coerceIn(1.5f, 4.5f)
                val crack = Path().apply {
                    moveTo(w * 0.27f, h * 0.56f)
                    lineTo(w * 0.39f, h * 0.50f)
                    lineTo(w * 0.50f, h * 0.59f)
                    lineTo(w * 0.61f, h * 0.50f)
                    lineTo(w * 0.73f, h * 0.56f)
                }
                drawPath(crack, OutlineWarm, style = Stroke(width = crackW, cap = StrokeCap.Round))
            }

            TrainToken.STORY_EGG_3 -> {
                val footW = (minDim * 0.045f).coerceIn(1.6f, 4.5f)
                drawLine(Color(0xFFFF7A2F), Offset(w * 0.42f, h * 0.78f), Offset(w * 0.38f, h * 0.86f), strokeWidth = footW, cap = StrokeCap.Round)
                drawLine(Color(0xFFFF7A2F), Offset(w * 0.58f, h * 0.78f), Offset(w * 0.62f, h * 0.86f), strokeWidth = footW, cap = StrokeCap.Round)

                drawClayOval(Offset(w * 0.16f, h * 0.48f), Size(w * 0.20f, h * 0.24f), Color(0xFFFFBE3D))
                drawClayOval(Offset(w * 0.64f, h * 0.48f), Size(w * 0.20f, h * 0.24f), Color(0xFFFFBE3D))
                drawClaySphere(Offset(w * 0.50f, h * 0.58f), w * 0.26f, Color(0xFFFFD166))
                drawClayOval(Offset(w * 0.45f, h * 0.10f), Size(w * 0.10f, h * 0.10f), Color(0xFFFFD166))
                drawClaySphere(Offset(w * 0.50f, h * 0.32f), w * 0.20f, Color(0xFFFFDF75))
                drawProportionalCuteFace(Offset(w * 0.50f, h * 0.31f), w * 0.12f, eyeColor = OutlineWarm, showSmile = false)
                val beak = Path().apply {
                    moveTo(w * 0.50f, h * 0.32f)
                    lineTo(w * 0.57f, h * 0.37f)
                    lineTo(w * 0.50f, h * 0.42f)
                    lineTo(w * 0.43f, h * 0.37f)
                    close()
                }
                drawPath(beak, Color(0xFFFF7A2F))
            }

            TrainToken.STORY_CATERPILLAR_1 -> {
                val antW = (minDim * 0.032f).coerceIn(1.4f, 3.5f)
                val segColors = listOf(Color(0xFF95D5B2), Color(0xFF74C69D), Color(0xFF52B788), Color(0xFF40916C))
                segColors.forEachIndexed { idx, col ->
                    val sx = w * (0.22f + idx * 0.18f)
                    val sy = h * (0.61f - (idx % 2) * 0.06f)
                    drawClaySphere(Offset(sx, sy + w * 0.11f), w * 0.038f, Color(0xFF2D6A4F))
                    drawClaySphere(Offset(sx, sy), if (idx == 3) w * 0.145f else w * 0.13f, col)
                }
                val headC = Offset(w * 0.76f, h * 0.55f)
                drawLine(OutlineWarm, Offset(headC.x - w * 0.03f, headC.y - w * 0.12f), Offset(headC.x - w * 0.07f, headC.y - w * 0.23f), strokeWidth = antW, cap = StrokeCap.Round)
                drawLine(OutlineWarm, Offset(headC.x + w * 0.04f, headC.y - w * 0.12f), Offset(headC.x + w * 0.09f, headC.y - w * 0.23f), strokeWidth = antW, cap = StrokeCap.Round)
                drawClaySphere(Offset(headC.x - w * 0.07f, headC.y - w * 0.24f), w * 0.03f, Color(0xFFFFCA3A))
                drawClaySphere(Offset(headC.x + w * 0.09f, headC.y - w * 0.24f), w * 0.03f, Color(0xFFFFCA3A))
                drawProportionalCuteFace(Offset(headC.x + w * 0.02f, headC.y + w * 0.01f), w * 0.075f, eyeColor = OutlineWarm)
            }

            TrainToken.STORY_CATERPILLAR_2 -> {
                val branchW = (minDim * 0.07f).coerceIn(2.5f, 7.5f)
                val silkW = (minDim * 0.035f).coerceIn(1.4f, 4f)
                drawLine(Color(0xFF6B4423), Offset(w * 0.18f, h * 0.22f), Offset(w * 0.82f, h * 0.22f), strokeWidth = branchW, cap = StrokeCap.Round)
                drawClayOval(Offset(w * 0.62f, h * 0.10f), Size(w * 0.20f, h * 0.11f), Color(0xFF67C26F))
                drawLine(Color(0xFFE6D5B8), Offset(w * 0.50f, h * 0.23f), Offset(w * 0.50f, h * 0.35f), strokeWidth = silkW, cap = StrokeCap.Round)
                drawClayOval(Offset(w * 0.34f, h * 0.33f), Size(w * 0.32f, h * 0.49f), Color(0xFFD4A373))
                val ribW = (minDim * 0.022f).coerceIn(1f, 2.5f)
                for (rIdx in 1..3) {
                    val ry = h * (0.39f + rIdx * 0.09f)
                    drawArc(
                        color = Color(0xFF9C6B3F).copy(alpha = 0.45f),
                        startAngle = 20f,
                        sweepAngle = 140f,
                        useCenter = false,
                        topLeft = Offset(w * 0.37f, ry),
                        size = Size(w * 0.26f, h * 0.06f),
                        style = Stroke(width = ribW, cap = StrokeCap.Round)
                    )
                }
            }

            TrainToken.STORY_CATERPILLAR_3 -> {
                // 双叶立体彩蝶（前翅 + 后翅 + 黏土圆斑 + 触角）
                drawClayOval(Offset(w * 0.16f, h * 0.48f), Size(w * 0.28f, h * 0.30f), Color(0xFFFFAFCC))
                drawClayOval(Offset(w * 0.56f, h * 0.48f), Size(w * 0.28f, h * 0.30f), Color(0xFFFFAFCC))
                drawClayOval(Offset(w * 0.10f, h * 0.20f), Size(w * 0.36f, h * 0.36f), Color(0xFFFF8FAB))
                drawClayOval(Offset(w * 0.54f, h * 0.20f), Size(w * 0.36f, h * 0.36f), Color(0xFFFF8FAB))

                drawClaySphere(Offset(w * 0.28f, h * 0.37f), w * 0.072f, Color(0xFFFFCA3A))
                drawClaySphere(Offset(w * 0.72f, h * 0.37f), w * 0.072f, Color(0xFFFFCA3A))
                drawClaySphere(Offset(w * 0.30f, h * 0.62f), w * 0.048f, Color(0xFF4CC9F0))
                drawClaySphere(Offset(w * 0.70f, h * 0.62f), w * 0.048f, Color(0xFF4CC9F0))

                val antW = (minDim * 0.028f).coerceIn(1.2f, 3.2f)
                drawLine(Color(0xFF4A3B32), Offset(w * 0.48f, h * 0.24f), Offset(w * 0.40f, h * 0.12f), strokeWidth = antW, cap = StrokeCap.Round)
                drawLine(Color(0xFF4A3B32), Offset(w * 0.52f, h * 0.24f), Offset(w * 0.60f, h * 0.12f), strokeWidth = antW, cap = StrokeCap.Round)
                drawClaySphere(Offset(w * 0.40f, h * 0.12f), w * 0.026f, StarGold)
                drawClaySphere(Offset(w * 0.60f, h * 0.12f), w * 0.026f, StarGold)
                drawClayOval(Offset(w * 0.455f, h * 0.28f), Size(w * 0.09f, h * 0.46f), Color(0xFF4A3B32), highlightAlpha = 0.25f)
                drawClaySphere(Offset(w * 0.50f, h * 0.25f), w * 0.06f, Color(0xFF4A3B32))
            }
        }
    }
}

internal fun buildPatternRounds(
    theme: PatternTrainTheme,
    seed: Int = 0,
    isQuickReview: Boolean = false
): List<PatternSequenceRound> {
    val rng = Random(seed xor theme.ordinal * 74561)
    val allCars = listOf(TrainToken.CAR_RED, TrainToken.CAR_BLUE, TrainToken.CAR_YELLOW, TrainToken.CAR_GREEN)

    fun carOptions(answer: TrainToken, requiredOther: TrainToken): List<TrainToken> {
        val third = allCars.filter { it != answer && it != requiredOther }.random(rng)
        return listOf(answer, requiredOther, third).shuffled(rng)
    }

    val (guided, quizPool) = when (theme) {
        PatternTrainTheme.TRAIN_AB -> {
            val g = PatternSequenceRound(
                id = "ab_g1", isGuided = true, isTrainMode = true,
                visibleSlots = listOf(TrainToken.CAR_RED, TrainToken.CAR_BLUE, TrainToken.CAR_RED, TrainToken.CAR_BLUE, null),
                answer = TrainToken.CAR_RED, options = carOptions(TrainToken.CAR_RED, TrainToken.CAR_BLUE),
                titlePrompt = LocalizedText("红、蓝、红、蓝……下一节挂哪节车厢？", "Red, Blue, Red, Blue... what comes next?"),
                spokenPrompt = LocalizedText("跟着小箭头，红、蓝、红、蓝，下一节应该挂红车厢！", "Red, Blue, Red, Blue—pick the Red car next!")
            )
            val qPool = listOf(
                PatternSequenceRound(
                    id = "ab_q1", isGuided = false, isTrainMode = true,
                    visibleSlots = listOf(TrainToken.CAR_YELLOW, TrainToken.CAR_GREEN, TrainToken.CAR_YELLOW, null),
                    answer = TrainToken.CAR_GREEN, options = carOptions(TrainToken.CAR_GREEN, TrainToken.CAR_YELLOW),
                    titlePrompt = LocalizedText("黄、绿、黄……问号挂哪节车厢？", "Yellow, Green, Yellow... which car is next?"),
                    spokenPrompt = LocalizedText("黄车厢、绿车厢、黄车厢，接下来轮到哪种颜色的车厢呢？", "Yellow, Green, Yellow—which car comes next?")
                ),
                PatternSequenceRound(
                    id = "ab_q2", isGuided = false, isTrainMode = true,
                    visibleSlots = listOf(TrainToken.CAR_BLUE, TrainToken.CAR_YELLOW, TrainToken.CAR_BLUE, TrainToken.CAR_YELLOW, null),
                    answer = TrainToken.CAR_BLUE, options = carOptions(TrainToken.CAR_BLUE, TrainToken.CAR_YELLOW),
                    titlePrompt = LocalizedText("蓝、黄、蓝、黄……最后一节选谁？", "Blue, Yellow, Blue, Yellow... pick the last car!"),
                    spokenPrompt = LocalizedText("蓝、黄、蓝、黄，帮小火车挂好最后一节车厢发车吧！", "Blue, Yellow, Blue, Yellow—pick the next car!")
                ),
                PatternSequenceRound(
                    id = "ab_q3", isGuided = false, isTrainMode = true,
                    visibleSlots = listOf(TrainToken.CAR_RED, TrainToken.CAR_GREEN, TrainToken.CAR_RED, TrainToken.CAR_GREEN, null),
                    answer = TrainToken.CAR_RED, options = carOptions(TrainToken.CAR_RED, TrainToken.CAR_GREEN),
                    titlePrompt = LocalizedText("红、绿、红、绿……下一节轮到谁？", "Red, Green, Red, Green... which car is next?"),
                    spokenPrompt = LocalizedText("红车厢、绿车厢、红车厢、绿车厢，下一节轮到谁啦？", "Red, Green, Red, Green, which car comes next?")
                ),
                PatternSequenceRound(
                    id = "ab_q4", isGuided = false, isTrainMode = true,
                    visibleSlots = listOf(TrainToken.CAR_BLUE, TrainToken.CAR_GREEN, TrainToken.CAR_BLUE, null),
                    answer = TrainToken.CAR_GREEN, options = carOptions(TrainToken.CAR_GREEN, TrainToken.CAR_BLUE),
                    titlePrompt = LocalizedText("蓝、绿、蓝……接下来挂哪节车厢？", "Blue, Green, Blue... which car comes next?"),
                    spokenPrompt = LocalizedText("蓝车厢、绿车厢、蓝车厢，接下来该挂哪节车厢呢？", "Blue, Green, Blue, which car comes next?")
                ),
                PatternSequenceRound(
                    id = "ab_q5", isGuided = false, isTrainMode = true,
                    visibleSlots = listOf(TrainToken.CAR_RED, TrainToken.CAR_YELLOW, TrainToken.CAR_RED, TrainToken.CAR_YELLOW, null),
                    answer = TrainToken.CAR_RED, options = carOptions(TrainToken.CAR_RED, TrainToken.CAR_YELLOW),
                    titlePrompt = LocalizedText("红、黄、红、黄……问号挂哪一节？", "Red, Yellow, Red, Yellow... pick the next car!"),
                    spokenPrompt = LocalizedText("红车厢、黄车厢、红车厢、黄车厢，问号挂哪一节？", "Red, Yellow, Red, Yellow, pick the next car!")
                )
            )
            g to qPool
        }

        PatternTrainTheme.TRAIN_AABB -> {
            val g = PatternSequenceRound(
                id = "aabb_g1", isGuided = true, isTrainMode = true,
                visibleSlots = listOf(TrainToken.CAR_RED, TrainToken.CAR_RED, TrainToken.CAR_YELLOW, TrainToken.CAR_YELLOW, TrainToken.CAR_RED, null),
                answer = TrainToken.CAR_RED, options = carOptions(TrainToken.CAR_RED, TrainToken.CAR_YELLOW),
                titlePrompt = LocalizedText("红红、黄黄、红……再接哪一节？", "Red-Red, Yellow-Yellow, Red... what next?"),
                spokenPrompt = LocalizedText("两个红、两个黄，现在只有一个红，还要再接一节红车厢哦！", "Two Reds, two Yellows—add the second Red car!")
            )
            val qPool = listOf(
                PatternSequenceRound(
                    id = "aabb_q1", isGuided = false, isTrainMode = true,
                    visibleSlots = listOf(TrainToken.CAR_BLUE, TrainToken.CAR_BLUE, TrainToken.CAR_GREEN, null),
                    answer = TrainToken.CAR_GREEN, options = carOptions(TrainToken.CAR_GREEN, TrainToken.CAR_BLUE),
                    titlePrompt = LocalizedText("蓝蓝、绿……凑成两个绿要挂谁？", "Blue-Blue, Green... complete the pair!"),
                    spokenPrompt = LocalizedText("蓝蓝、绿绿！两个蓝后面应该配两个绿车厢，快选出来吧！", "Blue-Blue, Green-Green! Pick the Green car!")
                ),
                PatternSequenceRound(
                    id = "abb_q2", isGuided = false, isTrainMode = true,
                    visibleSlots = listOf(TrainToken.CAR_RED, TrainToken.CAR_YELLOW, TrainToken.CAR_YELLOW, TrainToken.CAR_RED, TrainToken.CAR_YELLOW, null),
                    answer = TrainToken.CAR_YELLOW, options = carOptions(TrainToken.CAR_YELLOW, TrainToken.CAR_RED),
                    titlePrompt = LocalizedText("红黄黄、红黄……下一节是谁？", "Red-Yellow-Yellow, Red-Yellow... what next?"),
                    spokenPrompt = LocalizedText("一红配两黄：红、黄、黄，红、黄，再挂哪一节呢？", "One Red, two Yellows! Which car finishes it?")
                ),
                PatternSequenceRound(
                    id = "aabb_q3", isGuided = false, isTrainMode = true,
                    visibleSlots = listOf(TrainToken.CAR_YELLOW, TrainToken.CAR_YELLOW, TrainToken.CAR_BLUE, TrainToken.CAR_BLUE, TrainToken.CAR_YELLOW, null),
                    answer = TrainToken.CAR_YELLOW, options = carOptions(TrainToken.CAR_YELLOW, TrainToken.CAR_BLUE),
                    titlePrompt = LocalizedText("黄黄、蓝蓝、黄……凑成两个黄选谁？", "Yellow-Yellow, Blue-Blue, Yellow... what next?"),
                    spokenPrompt = LocalizedText("黄黄、蓝蓝、黄，按两个两个排，再挂哪一节车厢？", "Yellow Yellow, Blue Blue, Yellow, which car completes the pair?")
                ),
                PatternSequenceRound(
                    id = "aab_q4", isGuided = false, isTrainMode = true,
                    visibleSlots = listOf(TrainToken.CAR_GREEN, TrainToken.CAR_GREEN, TrainToken.CAR_RED, TrainToken.CAR_GREEN, TrainToken.CAR_GREEN, null),
                    answer = TrainToken.CAR_RED, options = carOptions(TrainToken.CAR_RED, TrainToken.CAR_GREEN),
                    titlePrompt = LocalizedText("绿绿红、绿绿……下一节挂谁？", "Green-Green-Red, Green-Green... what next?"),
                    spokenPrompt = LocalizedText("两节绿配一节红：绿、绿、红，绿、绿，下一节是谁？", "Two Greens and one Red: Green, Green, Red, Green, Green, what next?")
                )
            )
            g to qPool
        }

        PatternTrainTheme.STORY_SEED_ORDER -> {
            val seedTrio = listOf(TrainToken.STORY_SEED_1, TrainToken.STORY_SEED_2, TrainToken.STORY_SEED_3)
            val eggTrio = listOf(TrainToken.STORY_EGG_1, TrainToken.STORY_EGG_2, TrainToken.STORY_EGG_3)
            val catTrio = listOf(TrainToken.STORY_CATERPILLAR_1, TrainToken.STORY_CATERPILLAR_2, TrainToken.STORY_CATERPILLAR_3)

            val g = PatternSequenceRound(
                id = "seed_g1", isGuided = true, isTrainMode = false,
                visibleSlots = listOf(TrainToken.STORY_SEED_1, TrainToken.STORY_SEED_2, null),
                answer = TrainToken.STORY_SEED_3,
                options = seedTrio.shuffled(rng),
                titlePrompt = LocalizedText("播种 → 长出绿芽 → 最后会怎样？", "Plant seed → Sprout → What happens last?"),
                spokenPrompt = LocalizedText("先播下种子，再长出嫩芽，最后会开出漂亮的太阳花！", "After the sprout grows, the sunflower blooms!")
            )
            val qPool = listOf(
                PatternSequenceRound(
                    id = "seed_q1", isGuided = false, isTrainMode = false,
                    visibleSlots = listOf(TrainToken.STORY_SEED_1, null, TrainToken.STORY_SEED_3),
                    answer = TrainToken.STORY_SEED_2,
                    options = seedTrio.shuffled(rng),
                    titlePrompt = LocalizedText("播种和开花中间，发生了什么？", "Between seed and flower, what happens?"),
                    spokenPrompt = LocalizedText("想一想，小种子种下之后、开花之前，中间那一步是什么呢？", "What happens after planting the seed, before it blooms?")
                ),
                PatternSequenceRound(
                    id = "egg_q2", isGuided = false, isTrainMode = false,
                    visibleSlots = listOf(TrainToken.STORY_EGG_1, TrainToken.STORY_EGG_2, null),
                    answer = TrainToken.STORY_EGG_3,
                    options = eggTrio.shuffled(rng),
                    titlePrompt = LocalizedText("鸡蛋 → 咔嚓破壳 → 孵出了谁？", "Egg → Cracking shell → Who hatches out?"),
                    spokenPrompt = LocalizedText("圆鸡蛋咔嚓破壳之后，最后钻出来的是谁呀？", "After the egg cracks open, who hatches out?")
                ),
                PatternSequenceRound(
                    id = "egg_q5", isGuided = false, isTrainMode = false,
                    visibleSlots = listOf(TrainToken.STORY_EGG_1, null, TrainToken.STORY_EGG_3),
                    answer = TrainToken.STORY_EGG_2,
                    options = eggTrio.shuffled(rng),
                    titlePrompt = LocalizedText("圆鸡蛋和小鸡中间，发生了什么？", "Between whole egg and chick, what happens?"),
                    spokenPrompt = LocalizedText("圆圆的鸡蛋和毛茸茸小鸡中间，发生了什么呀？", "Between the whole egg and the fluffy chick, what happens?")
                ),
                PatternSequenceRound(
                    id = "cat_q3", isGuided = false, isTrainMode = false,
                    visibleSlots = listOf(TrainToken.STORY_CATERPILLAR_1, TrainToken.STORY_CATERPILLAR_2, null),
                    answer = TrainToken.STORY_CATERPILLAR_3,
                    options = catTrio.shuffled(rng),
                    titlePrompt = LocalizedText("毛毛虫 → 结茧蛹 → 最后变成谁？", "Caterpillar → Chrysalis → Who flies out?"),
                    spokenPrompt = LocalizedText("毛毛虫结成小茧蛹之后，最后会变成谁飞出来呢？", "After the caterpillar rests in its chrysalis, who flies out?")
                ),
                PatternSequenceRound(
                    id = "cat_q4", isGuided = false, isTrainMode = false,
                    visibleSlots = listOf(TrainToken.STORY_CATERPILLAR_1, null, TrainToken.STORY_CATERPILLAR_3),
                    answer = TrainToken.STORY_CATERPILLAR_2,
                    options = catTrio.shuffled(rng),
                    titlePrompt = LocalizedText("毛毛虫变成花蝴蝶之前，中间是谁？", "Between caterpillar and butterfly, what is step 2?"),
                    spokenPrompt = LocalizedText("毛毛虫变成花蝴蝶之前，中间要先变成什么呢？", "Between little caterpillar and butterfly, what comes in the middle?")
                )
            )
            g to qPool
        }

        PatternTrainTheme.RAINBOW_CAPTAIN -> {
            val eggTrio = listOf(TrainToken.STORY_EGG_1, TrainToken.STORY_EGG_2, TrainToken.STORY_EGG_3)
            val catTrio = listOf(TrainToken.STORY_CATERPILLAR_1, TrainToken.STORY_CATERPILLAR_2, TrainToken.STORY_CATERPILLAR_3)

            val g = PatternSequenceRound(
                id = "abc_g1", isGuided = true, isTrainMode = true,
                visibleSlots = listOf(TrainToken.CAR_RED, TrainToken.CAR_YELLOW, TrainToken.CAR_BLUE, TrainToken.CAR_RED, TrainToken.CAR_YELLOW, null),
                answer = TrainToken.CAR_BLUE,
                options = listOf(TrainToken.CAR_RED, TrainToken.CAR_YELLOW, TrainToken.CAR_BLUE).shuffled(rng),
                titlePrompt = LocalizedText("红、黄、蓝、红、黄……接哪节？", "Red, Yellow, Blue, Red, Yellow... what next?"),
                spokenPrompt = LocalizedText("红、黄、蓝三种颜色轮流排，红、黄后面该挂蓝车厢啦！", "Red, Yellow, Blue—pick the Blue car!")
            )
            val qPool = listOf(
                PatternSequenceRound(
                    id = "abc_q1", isGuided = false, isTrainMode = true,
                    visibleSlots = listOf(TrainToken.CAR_GREEN, TrainToken.CAR_RED, TrainToken.CAR_YELLOW, TrainToken.CAR_GREEN, null),
                    answer = TrainToken.CAR_RED,
                    options = listOf(TrainToken.CAR_GREEN, TrainToken.CAR_RED, TrainToken.CAR_YELLOW).shuffled(rng),
                    titlePrompt = LocalizedText("绿、红、黄、绿……下一节挂谁？", "Green, Red, Yellow, Green... what next?"),
                    spokenPrompt = LocalizedText("仔细看三种颜色的规律：绿、红、黄，绿后面跟哪一节？", "Green, Red, Yellow, Green—what comes next?")
                ),
                PatternSequenceRound(
                    id = "abc_q3", isGuided = false, isTrainMode = true,
                    visibleSlots = listOf(TrainToken.CAR_BLUE, TrainToken.CAR_YELLOW, TrainToken.CAR_GREEN, TrainToken.CAR_BLUE, TrainToken.CAR_YELLOW, null),
                    answer = TrainToken.CAR_GREEN,
                    options = listOf(TrainToken.CAR_BLUE, TrainToken.CAR_YELLOW, TrainToken.CAR_GREEN).shuffled(rng),
                    titlePrompt = LocalizedText("蓝、黄、绿、蓝、黄……下一节挂谁？", "Blue, Yellow, Green, Blue, Yellow... what next?"),
                    spokenPrompt = LocalizedText("蓝、黄、绿，蓝、黄，三种颜色轮流排，下一节挂谁？", "Blue, Yellow, Green, Blue, Yellow, which car comes next?")
                ),
                PatternSequenceRound(
                    id = "abc_q4", isGuided = false, isTrainMode = true,
                    visibleSlots = listOf(TrainToken.CAR_RED, TrainToken.CAR_GREEN, TrainToken.CAR_BLUE, TrainToken.CAR_RED, null),
                    answer = TrainToken.CAR_GREEN,
                    options = listOf(TrainToken.CAR_RED, TrainToken.CAR_GREEN, TrainToken.CAR_BLUE).shuffled(rng),
                    titlePrompt = LocalizedText("红、绿、蓝、红……问号挂哪节车厢？", "Red, Green, Blue, Red... what next?"),
                    spokenPrompt = LocalizedText("红、绿、蓝，红，问号这节车厢应该是什么颜色？", "Red, Green, Blue, Red, which color car belongs at the question mark?")
                ),
                PatternSequenceRound(
                    id = "abc_story_q2", isGuided = false, isTrainMode = false,
                    visibleSlots = listOf(null, TrainToken.STORY_EGG_2, TrainToken.STORY_EGG_3),
                    answer = TrainToken.STORY_EGG_1,
                    options = eggTrio.shuffled(rng),
                    titlePrompt = LocalizedText("最开始第 1 步是什么样子？", "What comes FIRST at the very beginning?"),
                    spokenPrompt = LocalizedText("破壳孵出小鸡之前，最开始第 1 步是什么样子呢？", "Before the shell cracks, what comes first?")
                ),
                PatternSequenceRound(
                    id = "cat_q3", isGuided = false, isTrainMode = false,
                    visibleSlots = listOf(TrainToken.STORY_CATERPILLAR_1, TrainToken.STORY_CATERPILLAR_2, null),
                    answer = TrainToken.STORY_CATERPILLAR_3,
                    options = catTrio.shuffled(rng),
                    titlePrompt = LocalizedText("毛毛虫 → 结茧蛹 → 最后变成谁？", "Caterpillar → Chrysalis → Who flies out?"),
                    spokenPrompt = LocalizedText("毛毛虫结成小茧蛹之后，最后会变成谁飞出来呢？", "After the caterpillar rests in its chrysalis, who flies out?")
                )
            )
            g to qPool
        }

        PatternTrainTheme.LIFE_CYCLE_STORIES -> {
            val seedTrio = listOf(TrainToken.STORY_SEED_1, TrainToken.STORY_SEED_2, TrainToken.STORY_SEED_3)
            val eggTrio = listOf(TrainToken.STORY_EGG_1, TrainToken.STORY_EGG_2, TrainToken.STORY_EGG_3)
            val catTrio = listOf(TrainToken.STORY_CATERPILLAR_1, TrainToken.STORY_CATERPILLAR_2, TrainToken.STORY_CATERPILLAR_3)
            val g = PatternSequenceRound(
                id = "cat_q3", isGuided = true, isTrainMode = false,
                visibleSlots = listOf(TrainToken.STORY_CATERPILLAR_1, TrainToken.STORY_CATERPILLAR_2, null),
                answer = TrainToken.STORY_CATERPILLAR_3,
                options = catTrio.shuffled(rng),
                titlePrompt = LocalizedText("毛毛虫 → 结茧蛹 → 最后变成谁？", "Caterpillar → Chrysalis → Who flies out?"),
                spokenPrompt = LocalizedText("毛毛虫结成小茧蛹之后，最后会变成谁飞出来呢？", "After the caterpillar rests in its chrysalis, who flies out?")
            )
            val qPool = listOf(
                PatternSequenceRound(
                    id = "cat_q4", isGuided = false, isTrainMode = false,
                    visibleSlots = listOf(TrainToken.STORY_CATERPILLAR_1, null, TrainToken.STORY_CATERPILLAR_3),
                    answer = TrainToken.STORY_CATERPILLAR_2,
                    options = catTrio.shuffled(rng),
                    titlePrompt = LocalizedText("毛毛虫变成花蝴蝶之前，中间是谁？", "Between caterpillar and butterfly, what is step 2?"),
                    spokenPrompt = LocalizedText("毛毛虫变成花蝴蝶之前，中间要先变成什么呢？", "Between little caterpillar and butterfly, what comes in the middle?")
                ),
                PatternSequenceRound(
                    id = "egg_q2", isGuided = false, isTrainMode = false,
                    visibleSlots = listOf(TrainToken.STORY_EGG_1, TrainToken.STORY_EGG_2, null),
                    answer = TrainToken.STORY_EGG_3,
                    options = eggTrio.shuffled(rng),
                    titlePrompt = LocalizedText("鸡蛋 → 咔嚓破壳 → 孵出了谁？", "Egg → Cracking shell → Who hatches out?"),
                    spokenPrompt = LocalizedText("圆鸡蛋咔嚓破壳之后，最后钻出来的是谁呀？", "After the egg cracks open, who hatches out?")
                ),
                PatternSequenceRound(
                    id = "egg_q5", isGuided = false, isTrainMode = false,
                    visibleSlots = listOf(TrainToken.STORY_EGG_1, null, TrainToken.STORY_EGG_3),
                    answer = TrainToken.STORY_EGG_2,
                    options = eggTrio.shuffled(rng),
                    titlePrompt = LocalizedText("圆鸡蛋和小鸡中间，发生了什么？", "Between whole egg and chick, what happens?"),
                    spokenPrompt = LocalizedText("圆圆的鸡蛋和毛茸茸小鸡中间，发生了什么呀？", "Between the whole egg and the fluffy chick, what happens?")
                ),
                PatternSequenceRound(
                    id = "abc_story_q2", isGuided = false, isTrainMode = false,
                    visibleSlots = listOf(null, TrainToken.STORY_EGG_2, TrainToken.STORY_EGG_3),
                    answer = TrainToken.STORY_EGG_1,
                    options = eggTrio.shuffled(rng),
                    titlePrompt = LocalizedText("最开始第 1 步是什么样子？", "What comes FIRST at the very beginning?"),
                    spokenPrompt = LocalizedText("破壳孵出小鸡之前，最开始第 1 步是什么样子呢？", "Before the shell cracks, what comes first?")
                ),
                PatternSequenceRound(
                    id = "seed_q1", isGuided = false, isTrainMode = false,
                    visibleSlots = listOf(TrainToken.STORY_SEED_1, null, TrainToken.STORY_SEED_3),
                    answer = TrainToken.STORY_SEED_2,
                    options = seedTrio.shuffled(rng),
                    titlePrompt = LocalizedText("播种和开花中间，发生了什么？", "Between seed and flower, what happens?"),
                    spokenPrompt = LocalizedText("想一想，小种子种下之后、开花之前，中间那一步是什么呢？", "What happens after planting the seed, before it blooms?")
                )
            )
            g to qPool
        }
    }

    val takeCount = if (theme == PatternTrainTheme.RAINBOW_CAPTAIN || theme == PatternTrainTheme.LIFE_CYCLE_STORIES) 4 else 3
    val sampledQuizzes = quizPool.shuffled(rng).take(takeCount)
    return if (isQuickReview) sampledQuizzes else listOf(guided) + sampledQuizzes
}
