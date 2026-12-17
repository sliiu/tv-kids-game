package com.example.tvgame.game

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.tvgame.audio.KidsAudioManager
import com.example.tvgame.data.StickerId
import com.example.tvgame.i18n.AppLanguage
import com.example.tvgame.i18n.AppStringsProvider
import com.example.tvgame.i18n.LocalizedText
import com.example.tvgame.ui.components.CelebrationConfettiOverlay
import com.example.tvgame.ui.components.FloatingJoyBox
import com.example.tvgame.ui.components.GuidedCardPointer
import com.example.tvgame.ui.components.GuidedPointerMode
import com.example.tvgame.ui.components.KidsLevelTopBar
import com.example.tvgame.ui.components.LittleBearAvatar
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
import com.example.tvgame.ui.components.drawClaySphere
import com.example.tvgame.ui.components.drawPictureBookGroundShadow
import com.example.tvgame.ui.theme.CreamBorder
import com.example.tvgame.ui.theme.CreamCard
import com.example.tvgame.ui.theme.FocusRingGold
import com.example.tvgame.ui.theme.IslandLogicMain
import com.example.tvgame.ui.theme.LocalTvPerformanceProfile
import com.example.tvgame.ui.theme.OutlineWarm
import com.example.tvgame.ui.theme.StarGold
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random
import com.example.tvgame.ui.components.draw3DPinecone
import com.example.tvgame.ui.components.drawClayOval
import com.example.tvgame.ui.components.drawClayRoundBlock
import com.example.tvgame.ui.components.drawProportionalCuteFace

enum class PeekPairLessonTheme {
    /** D1：长耳朵躲猫猫（客体永久性与耳部局部特征） */
    PEEK_EARS,
    /** D3：小兔子吃胡萝卜（动物与食物一一对应） */
    FEED_ANIMALS,
    /** D7：大尾巴藏哪儿了（蓬松尾、花纹尾与绒球尾局部特征） */
    PEEK_TAILS,
    /** D10：宝宝穿鞋戴帽（身体部位与穿戴物一一对应） */
    WEAR_OUTFIT,
    /** D12：森林周岁游园会（躲猫猫 + 喂食 + 穿戴综合复习） */
    TODDLER_GALA,
    /** D15/进阶：森林野餐与小衣橱（喂食 + 穿戴生活配对大闯关） */
    FOREST_TREATS
}

enum class PeekVisualToken {
    BUSH_RABBIT_EARS,
    BUSH_BEAR_EARS,
    BUSH_KITTY_EARS,
    BUSH_SQUIRREL_TAIL,
    BUSH_CAT_TAIL,
    BUSH_BUNNY_TAIL,
    ANIMAL_RABBIT,
    ANIMAL_BEAR,
    ANIMAL_MONKEY,
    ANIMAL_SQUIRREL,
    ANIMAL_CAT,
    ANIMAL_PUPPY,
    ITEM_CARROT,
    ITEM_BANANA,
    ITEM_BONE,
    ITEM_PINECONE,
    ITEM_WOOD_BLOCK,
    ITEM_SUN_HAT,
    ITEM_RED_SHOES,
    ITEM_WARM_MITTENS,
    TARGET_BEAR_HEAD,
    TARGET_BEAR_FEET,
    TARGET_BEAR_HANDS
}

internal data class PeekOptionSpec(
    val id: String,
    val token: PeekVisualToken,
    val revealedToken: PeekVisualToken? = null,
    val spokenName: LocalizedText,
    val audioKey: String = "peek_opt_$id"
)

internal data class PeekRoundSpec(
    val id: String,
    val isGuided: Boolean,
    val stagePrompt: LocalizedText,
    val spokenPrompt: LocalizedText,
    val stageTargetToken: PeekVisualToken,
    val options: List<PeekOptionSpec>,
    val correctId: String,
    val promptRawKey: String = "peek_${id}_prompt"
)

internal data class PeekLessonConfig(
    val accentColor: Color,
    val introInviteRawKey: String,
    val introRevealRawKey: String = "peek_reveal_done",
    val introInviteVoice: LocalizedText,
    val introRevealVoice: LocalizedText,
    val introLeftToken: PeekVisualToken,
    val introActionToken: PeekVisualToken,
    val isBushPeekIntro: Boolean,
    val rounds: List<PeekRoundSpec>
)

private val PeekGreenAccent = Color(0xFF56B881)
private val PeekCoralAccent = Color(0xFFFF8559)

/**
 * 2 岁核心引擎 `PEEK_PAIR`（拨草躲猫猫 & 喂食穿戴一一配对剧场）：
 * - 严格遵守 2 岁认知规律：零文字卡片、每次仅 2 个超大选项（236×206dp）、强因果拨草/喂食动画；
 * - 支持多变式题库按 `sessionSeed` 随机抽样与左右选项洗牌，重复刷课或复习每次遇到不同小动物、食物与穿戴组合。
 */
@Composable
fun PeekPairScreen(
    language: AppLanguage,
    audioManager: KidsAudioManager,
    lessonTheme: PeekPairLessonTheme,
    levelTitle: LocalizedText,
    onLevelCompleted: (stars: Int) -> Unit,
    onBackToHome: () -> Unit
) {
    val dailyCtx = LocalDailySessionContext.current
    val isQuickReview = dailyCtx?.quickReview == true
    val strings = AppStringsProvider.get(language)
    var sessionSeed by remember(lessonTheme) { mutableIntStateOf(Random.nextInt()) }
    val config = remember(lessonTheme, isQuickReview, sessionSeed) {
        buildPeekLessonConfig(lessonTheme, seed = sessionSeed, isQuickReview = isQuickReview)
    }
    val scope = rememberCoroutineScope()

    var inIntro by remember(isQuickReview, lessonTheme) {
        mutableStateOf(!isQuickReview)
    }
    var roundIndex by remember(lessonTheme, isQuickReview, sessionSeed) { mutableIntStateOf(0) }
    var earnedStars by remember(lessonTheme, sessionSeed) { mutableIntStateOf(0) }
    var isComplete by remember(lessonTheme, sessionSeed) { mutableStateOf(false) }
    var isTransitioning by remember { mutableStateOf(false) }
    var celebratingId by remember { mutableStateOf<String?>(null) }
    var wrongShakeId by remember { mutableStateOf<String?>(null) }
    var wrongAttempts by remember { mutableIntStateOf(0) }

    val totalStars = remember(config) { config.rounds.count { !it.isGuided }.coerceAtLeast(1) }
    val currentRound = config.rounds[roundIndex.coerceIn(0, config.rounds.lastIndex)]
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
            accentColor = config.accentColor,
            showWatchStep = !isQuickReview
        )
    }

    BackHandler {
        audioManager.speakByKey(strings.backToHomeVoice, "back_to_home")
        onBackToHome()
    }

    LaunchedEffect(inIntro, roundIndex, isComplete, language, sessionSeed) {
        if (!isComplete && !inIntro) {
            wrongShakeId = null
            celebratingId = null
            wrongAttempts = 0
            audioManager.speakByKey(currentRound.spokenPrompt.get(language), currentRound.promptRawKey)
        }
    }

    StorybookTvScaffold {
        if (isComplete) {
            StickerRewardStage(
                language = language,
                audioManager = audioManager,
                sticker = if (lessonTheme == PeekPairLessonTheme.PEEK_TAILS) {
                    StickerId.FOREST_DETECTIVE
                } else {
                    StickerId.PEEK_BUNNY
                },
                earnedStars = totalStars,
                accentColor = config.accentColor,
                onGrantReward = { onLevelCompleted(totalStars) },
                onBackToHome = onBackToHome,
                onReplay = {
                    sessionSeed += 1
                    inIntro = !isQuickReview
                    roundIndex = 0
                    earnedStars = 0
                    isComplete = false
                    isTransitioning = false
                    celebratingId = null
                    wrongAttempts = 0
                }
            )
        } else if (inIntro) {
            PeekPairIntroTheater(
                language = language,
                audioManager = audioManager,
                topTitle = levelTitle.get(language),
                earnedStars = earnedStars,
                totalStars = totalStars,
                stageBadge = stageStrip,
                config = config,
                isInputLocked = isTransitioning,
                onFinishedIntro = { inIntro = false }
            )
        } else {
            val firstFocus = remember(roundIndex, sessionSeed) { FocusRequester() }
            var suppressFirstFocusVoice by remember(roundIndex, sessionSeed) { mutableStateOf(true) }
            LaunchedEffect(roundIndex, sessionSeed) {
                delay(120L)
                runCatching { firstFocus.requestFocus() }
            }

            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                KidsLevelTopBar(
                    islandTitle = levelTitle.get(language),
                    accentColor = config.accentColor,
                    earnedStars = earnedStars,
                    totalStars = totalStars,
                    centerContent = stageStrip
                )

                MascotPromptBubble(
                    title = currentRound.stagePrompt.get(language),
                    subtitle = null,
                    accentColor = config.accentColor,
                    leadingContent = {
                        PeekPairTokenArtwork(
                            token = currentRound.stageTargetToken,
                            revealProgress = if (celebratingId != null) 1f else 0f,
                            modifier = Modifier.size(62.dp)
                        )
                    }
                )

                key(sessionSeed, roundIndex, currentRound.id) {
                    VoiceChoiceGroup(enabled = !isTransitioning && celebratingId == null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(42.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        currentRound.options.forEachIndexed { idx, opt ->
                            val isTarget = opt.id == currentRound.correctId
                            val isCelebrating = celebratingId == opt.id
                            val isShaking = wrongShakeId == opt.id
                            var isFocused by remember { mutableStateOf(false) }

                            val shakeX = remember { Animatable(0f) }
                            val hopY = remember { Animatable(0f) }
                            val revealAnim by animateFloatAsState(
                                targetValue = if (isCelebrating) 1f else 0f,
                                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                                label = "peek_reveal"
                            )
                            val dimmed = !isTarget && (currentRound.isGuided || celebratingId != null)
                            val alphaAnim by animateFloatAsState(
                                targetValue = if (dimmed) 0.46f else 1f,
                                animationSpec = tween(220),
                                label = "peek_dim"
                            )

                            LaunchedEffect(isShaking) {
                                if (isShaking) {
                                    listOf(-16f, 16f, -10f, 10f, 0f).forEach { dx ->
                                        shakeX.animateTo(dx, tween(70))
                                    }
                                }
                            }
                            LaunchedEffect(isCelebrating) {
                                if (isCelebrating) {
                                    hopY.animateTo(-22f, tween(150))
                                    hopY.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                                } else {
                                    hopY.snapTo(0f)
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
                                    accentColor = config.accentColor,
                                    isCardFocused = isFocused
                                )

                                ToyFocusCard(
                                    modifier = (if (idx == 0) Modifier.focusRequester(firstFocus) else Modifier)
                                        .width(236.dp)
                                        .height(206.dp)
                                        .offset { IntOffset(shakeX.value.roundToInt(), hopY.value.roundToInt()) },
                                    baseColor = if (isCelebrating) Color(0xFFFFF8DC) else CreamCard,
                                    depthColor = if (isCelebrating) FocusRingGold else CreamBorder,
                                    cornerRadius = 36.dp,
                                    focusedScale = 1.10f,
                                    selectedRingColor = when {
                                        isCelebrating -> StarGold
                                        pointerMode == GuidedPointerMode.FULL_BOUNCE -> config.accentColor
                                        else -> null
                                    },
                                    voiceAliases = opt.spokenName.voiceAliases(language),
                                    onFocusStateChanged = { isFocused = it },
                                    onFocused = {
                                        if (idx == 0 && suppressFirstFocusVoice) {
                                            suppressFirstFocusVoice = false
                                        } else if (!isTransitioning) {
                                            audioManager.playFocusTick()
                                            audioManager.speakByKey(opt.spokenName.get(language), opt.audioKey)
                                        }
                                    },
                                    onSelected = {
                                        if (isTransitioning) return@ToyFocusCard
                                        if (isTarget) {
                                            isTransitioning = true
                                            celebratingId = opt.id
                                            audioManager.playSuccessChime()
                                            if (!currentRound.isGuided) {
                                                earnedStars = (earnedStars + 1).coerceAtMost(totalStars)
                                            }
                                            audioManager.speakEncouragement(language)
                                            scope.launch {
                                                audioManager.awaitVoiceAndToddlerBuffer()
                                                if (roundIndex + 1 < config.rounds.size) {
                                                    roundIndex += 1
                                                } else {
                                                    isComplete = true
                                                }
                                                celebratingId = null
                                                isTransitioning = false
                                            }
                                        } else {
                                            wrongShakeId = opt.id
                                            wrongAttempts += 1
                                            val gentleHint = LocalizedText(
                                                "再仔细看一看另一边哦！",
                                                "Let's look closely at the other one!",
                                                "もうかたほうをみてみよう！",
                                                "다른 쪽을 한번 볼까요?"
                                            ).get(language)
                                            audioManager.speakWrongThenReplayQuestion(
                                                scope = scope,
                                                language = language,
                                                questionFallback = currentRound.spokenPrompt.get(language),
                                                questionRawKey = currentRound.promptRawKey,
                                                extraGentleHint = gentleHint
                                            )
                                            scope.launch {
                                                delay(620L)
                                                wrongShakeId = null
                                            }
                                        }
                                    }
                                ) { cardFocused ->
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(16.dp)
                                            .graphicsLayer {
                                                alpha = if (cardFocused && dimmed) 0.78f else alphaAnim
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isCelebrating) {
                                            RotatingSunburst(
                                                color = StarGold,
                                                modifier = Modifier.size(172.dp)
                                            )
                                        }
                                        val displayToken = if (isCelebrating && opt.revealedToken != null) {
                                            opt.revealedToken
                                        } else {
                                            opt.token
                                        }
                                        PeekPairTokenArtwork(
                                            token = displayToken,
                                            revealProgress = revealAnim,
                                            modifier = Modifier.size(152.dp)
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
private fun PeekPairIntroTheater(
    language: AppLanguage,
    audioManager: KidsAudioManager,
    topTitle: String,
    earnedStars: Int,
    totalStars: Int,
    stageBadge: @Composable () -> Unit,
    config: PeekLessonConfig,
    isInputLocked: Boolean,
    onFinishedIntro: () -> Unit
) {
    val perf = LocalTvPerformanceProfile.current
    val stageFocus = remember { FocusRequester() }
    val scope = rememberCoroutineScope()

    var step by remember { mutableIntStateOf(0) }
    var isAnimating by remember { mutableStateOf(false) }
    val actionProgress = remember { Animatable(0f) }
    val bushRustle = remember { Animatable(0f) }

    val sway = if (perf.enableAmbientAnimations) {
        val inf = rememberInfiniteTransition(label = "peek_sway")
        val deg by inf.animateFloat(
            initialValue = -4f,
            targetValue = 4f,
            animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "sway_deg"
        )
        deg
    } else {
        0f
    }

    LaunchedEffect(Unit) {
        delay(80L)
        runCatching { stageFocus.requestFocus() }
        audioManager.speakByKey(config.introInviteVoice.get(language), config.introInviteRawKey)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .onPreviewKeyEvent { ev ->
                if (ev.type == KeyEventType.KeyUp && ev.key == Key.DirectionUp) {
                    audioManager.playFocusTick()
                    val line = if (step == 0) config.introInviteVoice else config.introRevealVoice
                    val key = if (step == 0) config.introInviteRawKey else config.introRevealRawKey
                    audioManager.speakByKey(line.get(language), key)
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
            accentColor = config.accentColor,
            earnedStars = earnedStars,
            totalStars = totalStars,
            centerContent = stageBadge
        )

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            GuidedCardPointer(
                mode = if (step == 0) GuidedPointerMode.FULL_BOUNCE else GuidedPointerMode.CELEBRATE,
                accentColor = config.accentColor,
                isCardFocused = false
            )

            ToyFocusCard(
                modifier = Modifier
                    .focusRequester(stageFocus)
                    .width(748.dp)
                    .height(314.dp),
                baseColor = Color(0xFFF5FBF0),
                depthColor = config.accentColor.copy(alpha = 0.55f),
                cornerRadius = 38.dp,
                focusedScale = 1.03f,
                selectedRingColor = config.accentColor,
                onSelected = {
                    if (isInputLocked || isAnimating) return@ToyFocusCard
                    if (step == 0) {
                        isAnimating = true
                        scope.launch {
                            audioManager.playFocusTick()
                            listOf(-8f, 8f, -5f, 5f, 0f).forEach { r ->
                                bushRustle.animateTo(r, tween(60))
                            }
                            audioManager.playSuccessChime()
                            audioManager.speakByKey(config.introRevealVoice.get(language), config.introRevealRawKey)
                            actionProgress.animateTo(
                                targetValue = 1f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            )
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
                                colors = listOf(Color(0xFFE8F7FF), Color(0xFFF6FCEF), Color(0xFFCDEBB9))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    val t = actionProgress.value
                    if (t > 0.5f) {
                        RotatingSunburst(
                            color = StarGold,
                            modifier = Modifier.size(220.dp)
                        )
                    }

                    if (config.isBushPeekIntro) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(240.dp)
                                .graphicsLayer {
                                    rotationZ = if (step == 0) sway + bushRustle.value else 0f
                                }
                        ) {
                            if (t < 0.45f) {
                                PeekPairTokenArtwork(
                                    token = config.introLeftToken,
                                    revealProgress = t,
                                    modifier = Modifier.size(210.dp)
                                )
                            } else {
                                FloatingJoyBox(active = true) {
                                    PeekPairTokenArtwork(
                                        token = config.introActionToken,
                                        revealProgress = 1f,
                                        modifier = Modifier
                                            .size(196.dp)
                                            .graphicsLayer {
                                                val s = 0.75f + 0.25f * t
                                                scaleX = s
                                                scaleY = s
                                            }
                                    )
                                }
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 72.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FloatingJoyBox(active = true) {
                                PeekPairTokenArtwork(
                                    token = config.introLeftToken,
                                    revealProgress = t,
                                    modifier = Modifier.size(182.dp)
                                )
                            }

                            val flyX = (-240f * t)
                            val flyY = -56f * sin((t * Math.PI).toFloat())
                            PeekPairTokenArtwork(
                                token = config.introActionToken,
                                revealProgress = t,
                                modifier = Modifier
                                    .size(142.dp)
                                    .offset {
                                        IntOffset(
                                            (flyX * density).roundToInt(),
                                            (flyY * density).roundToInt()
                                        )
                                    }
                                    .graphicsLayer {
                                        val s = 1f - 0.18f * t
                                        scaleX = s
                                        scaleY = s
                                    }
                            )
                        }
                    }
                }
            }
        }

        RemoteGuideBar(hints = listOf("● OK", "▲ 🔊", "↩"))
    }
}

/**
 * 统一的绘本立体插画渲染器（小兔、小熊、小狗、松鼠、小猫、小猴、灌木丛露耳朵/露尾巴、胡萝卜、骨头、松果、太阳帽、小红鞋、小手套）
 */
@Composable
fun PeekPairTokenArtwork(
    token: PeekVisualToken,
    revealProgress: Float = 0f,
    modifier: Modifier = Modifier
) {
    when (token) {
        PeekVisualToken.TARGET_BEAR_HEAD,
        PeekVisualToken.TARGET_BEAR_FEET,
        PeekVisualToken.TARGET_BEAR_HANDS -> {
            Box(modifier = modifier, contentAlignment = Alignment.Center) {
                LittleBearAvatar(cheer = revealProgress > 0.5f, modifier = Modifier.fillMaxSize(0.88f))
            }
        }
        else -> {
            Canvas(modifier = modifier) {
                val w = size.width
                val h = size.height
                drawPictureBookGroundShadow(w * 0.5f, h * 0.90f, w * 0.58f, h * 0.10f, alpha = 0.17f)
                when (token) {
                    PeekVisualToken.BUSH_RABBIT_EARS -> {
                        drawRabbitEarsOnly(w, h, topY = h * 0.07f)
                        drawLushShrub(w, h)
                    }
                    PeekVisualToken.BUSH_BEAR_EARS -> {
                        drawClaySphere(Offset(w * 0.33f, h * 0.32f), w * 0.135f, Color(0xFFB87642))
                        drawCircle(Color(0xFFFFD8BE), radius = w * 0.070f, center = Offset(w * 0.33f, h * 0.32f))
                        drawClaySphere(Offset(w * 0.67f, h * 0.32f), w * 0.135f, Color(0xFFB87642))
                        drawCircle(Color(0xFFFFD8BE), radius = w * 0.070f, center = Offset(w * 0.67f, h * 0.32f))
                        drawLushShrub(w, h)
                    }
                    PeekVisualToken.BUSH_KITTY_EARS -> {
                        val fur = Color(0xFFF6AD55)
                        val furDark = Color(0xFFD6862C)
                        val pink = Color(0xFFFF9EBB)
                        val leftEar = Path().apply {
                            moveTo(w * 0.23f, h * 0.46f)
                            lineTo(w * 0.29f, h * 0.13f)
                            lineTo(w * 0.45f, h * 0.40f)
                            close()
                        }
                        val rightEar = Path().apply {
                            moveTo(w * 0.77f, h * 0.46f)
                            lineTo(w * 0.71f, h * 0.13f)
                            lineTo(w * 0.55f, h * 0.40f)
                            close()
                        }
                        drawPath(leftEar, Brush.verticalGradient(listOf(fur, furDark)))
                        drawPath(rightEar, Brush.verticalGradient(listOf(fur, furDark)))
                        val leftInner = Path().apply {
                            moveTo(w * 0.28f, h * 0.41f)
                            lineTo(w * 0.31f, h * 0.21f)
                            lineTo(w * 0.40f, h * 0.38f)
                            close()
                        }
                        val rightInner = Path().apply {
                            moveTo(w * 0.72f, h * 0.41f)
                            lineTo(w * 0.69f, h * 0.21f)
                            lineTo(w * 0.60f, h * 0.38f)
                            close()
                        }
                        drawPath(leftInner, pink)
                        drawPath(rightInner, pink)
                        drawLushShrub(w, h)
                    }
                    PeekVisualToken.BUSH_SQUIRREL_TAIL -> {
                        drawFluffySquirrelTail(w, h, Offset(w * 0.72f, h * 0.38f))
                        drawLushShrub(w, h)
                    }
                    PeekVisualToken.BUSH_CAT_TAIL -> {
                        drawStripedCatTail(w, h)
                        drawLushShrub(w, h)
                    }
                    PeekVisualToken.BUSH_BUNNY_TAIL -> {
                        drawClaySphere(Offset(w * 0.72f, h * 0.42f), w * 0.145f, Color(0xFFFFFCF7))
                        drawCircle(
                            Color(0xFFE5D8CC),
                            radius = w * 0.145f,
                            center = Offset(w * 0.72f, h * 0.42f),
                            style = Stroke((w * 0.020f).coerceAtLeast(1.1f))
                        )
                        drawLushShrub(w, h)
                    }
                    PeekVisualToken.ANIMAL_RABBIT -> drawCuteBunny(w, h)
                    PeekVisualToken.ANIMAL_BEAR -> drawCuteBearFace(w, h)
                    PeekVisualToken.ANIMAL_SQUIRREL -> drawCuteSquirrel(w, h)
                    PeekVisualToken.ANIMAL_CAT -> drawCuteKitty(w, h)
                    PeekVisualToken.ANIMAL_MONKEY -> drawCuteMonkey(w, h)
                    PeekVisualToken.ANIMAL_PUPPY -> drawCutePuppy(w, h)
                    PeekVisualToken.ITEM_CARROT -> drawClayCarrot(w, h)
                    PeekVisualToken.ITEM_BANANA -> drawSculptedBanana(w, h)
                    PeekVisualToken.ITEM_BONE -> drawTastyBone(w, h)
                    PeekVisualToken.ITEM_PINECONE -> draw3DPinecone(
                        center = Offset(w * 0.50f, h * 0.52f),
                        radius = w * 0.32f,
                        baseColor = Color(0xFFB56E3B)
                    )
                    PeekVisualToken.ITEM_WOOD_BLOCK -> drawToyWoodBlock(w, h)
                    PeekVisualToken.ITEM_SUN_HAT -> drawSunHat(w, h)
                    PeekVisualToken.ITEM_RED_SHOES -> drawRedShoes(w, h)
                    PeekVisualToken.ITEM_WARM_MITTENS -> drawWarmMittens(w, h)
                    else -> Unit
                }
            }
        }
    }
}

private fun DrawScope.drawLushShrub(w: Float, h: Float) {
    val dark = Color(0xFF3E8E53)
    val mid = Color(0xFF56B870)
    val light = Color(0xFF72CE86)
    drawClaySphere(Offset(w * 0.27f, h * 0.69f), w * 0.22f, dark)
    drawClaySphere(Offset(w * 0.73f, h * 0.69f), w * 0.22f, dark)
    drawClaySphere(Offset(w * 0.50f, h * 0.56f), w * 0.26f, light)
    drawClaySphere(Offset(w * 0.50f, h * 0.71f), w * 0.24f, mid)
    drawClaySphere(Offset(w * 0.33f, h * 0.66f), w * 0.038f, Color(0xFFFFE066))
    drawClaySphere(Offset(w * 0.67f, h * 0.62f), w * 0.038f, Color(0xFFFF9EBB))
}

private fun DrawScope.drawRabbitEarsOnly(w: Float, h: Float, topY: Float) {
    val whiteFur = Color(0xFFFFFAF5)
    val pinkInner = Color(0xFFFFAFC5)
    val earStroke = (w * 0.020f).coerceAtLeast(1.1f)
    rotate(-10f, pivot = Offset(w * 0.38f, topY + h * 0.22f)) {
        drawClayOval(Offset(w * 0.30f, topY), Size(w * 0.16f, h * 0.38f), whiteFur, highlightAlpha = 0.28f)
        drawOval(Color(0xFFE5D8CC), Offset(w * 0.30f, topY), Size(w * 0.16f, h * 0.38f), style = Stroke(earStroke))
        drawOval(pinkInner, Offset(w * 0.34f, topY + h * 0.06f), Size(w * 0.08f, h * 0.25f))
    }
    rotate(10f, pivot = Offset(w * 0.62f, topY + h * 0.22f)) {
        drawClayOval(Offset(w * 0.54f, topY), Size(w * 0.16f, h * 0.38f), whiteFur, highlightAlpha = 0.28f)
        drawOval(Color(0xFFE5D8CC), Offset(w * 0.54f, topY), Size(w * 0.16f, h * 0.38f), style = Stroke(earStroke))
        drawOval(pinkInner, Offset(w * 0.58f, topY + h * 0.06f), Size(w * 0.08f, h * 0.25f))
    }
}

private fun DrawScope.drawCuteBunny(w: Float, h: Float) {
    drawRabbitEarsOnly(w, h, topY = h * 0.05f)
    drawClaySphere(Offset(w * 0.50f, h * 0.60f), w * 0.31f, Color(0xFFFFFAF5))
    drawCircle(
        Color(0xFFE6DCD0),
        radius = w * 0.31f,
        center = Offset(w * 0.50f, h * 0.60f),
        style = Stroke((w * 0.016f).coerceAtLeast(1f))
    )
    drawProportionalCuteFace(Offset(w * 0.50f, h * 0.60f), w * 0.15f)
    drawCircle(Color(0xFFFF8FAB), radius = w * 0.038f, center = Offset(w * 0.50f, h * 0.60f))
}

private fun DrawScope.drawCuteBearFace(w: Float, h: Float) {
    val fur = Color(0xFFC27D48)
    val furDark = Color(0xFF9C5E30)
    drawClaySphere(Offset(w * 0.27f, h * 0.31f), w * 0.135f, furDark)
    drawCircle(Color(0xFFFFD8BE), radius = w * 0.070f, center = Offset(w * 0.27f, h * 0.31f))
    drawClaySphere(Offset(w * 0.73f, h * 0.31f), w * 0.135f, furDark)
    drawCircle(Color(0xFFFFD8BE), radius = w * 0.070f, center = Offset(w * 0.73f, h * 0.31f))
    drawClaySphere(Offset(w * 0.50f, h * 0.58f), w * 0.31f, fur)
    drawClayOval(Offset(w * 0.36f, h * 0.57f), Size(w * 0.28f, h * 0.19f), Color(0xFFFFEBD2), highlightAlpha = 0.32f)
    drawProportionalCuteFace(Offset(w * 0.50f, h * 0.56f), w * 0.148f)
    drawOval(OutlineWarm, Offset(w * 0.456f, h * 0.585f), Size(w * 0.088f, h * 0.056f))
}

private fun DrawScope.drawCutePuppy(w: Float, h: Float) {
    val ear = Color(0xFF8D5B38)
    val coat = Color(0xFFE6B88A)
    rotate(14f, pivot = Offset(w * 0.22f, h * 0.40f)) {
        drawClayOval(Offset(w * 0.11f, h * 0.35f), Size(w * 0.18f, h * 0.38f), ear, highlightAlpha = 0.22f)
    }
    rotate(-14f, pivot = Offset(w * 0.78f, h * 0.40f)) {
        drawClayOval(Offset(w * 0.71f, h * 0.35f), Size(w * 0.18f, h * 0.38f), ear, highlightAlpha = 0.22f)
    }
    drawClaySphere(Offset(w * 0.50f, h * 0.56f), w * 0.30f, coat)
    drawClayOval(Offset(w * 0.35f, h * 0.55f), Size(w * 0.30f, h * 0.21f), Color(0xFFFFF5EB), highlightAlpha = 0.3f)
    drawOval(Color(0xFFFF85A1), Offset(w * 0.46f, h * 0.68f), Size(w * 0.08f, h * 0.08f))
    drawProportionalCuteFace(Offset(w * 0.50f, h * 0.53f), w * 0.145f)
    drawClaySphere(Offset(w * 0.50f, h * 0.58f), w * 0.044f, Color(0xFF4A3B32))
}

private fun DrawScope.drawFluffySquirrelTail(w: Float, h: Float, base: Offset) {
    val tailColor = Color(0xFFD97941)
    drawClaySphere(base, w * 0.18f, tailColor)
    drawClaySphere(base + Offset(w * 0.05f, -h * 0.14f), w * 0.16f, lerp(tailColor, Color.White, 0.16f))
    drawClaySphere(base + Offset(w * 0.01f, -h * 0.24f), w * 0.10f, lerp(tailColor, Color(0xFFFFE6C7), 0.34f))
}

private fun DrawScope.drawStripedCatTail(w: Float, h: Float) {
    val tail = Path().apply {
        moveTo(w * 0.62f, h * 0.55f)
        quadraticTo(w * 0.88f, h * 0.32f, w * 0.72f, h * 0.14f)
    }
    drawPath(tail, color = Color(0xFFF4A261), style = Stroke(width = w * 0.105f, cap = StrokeCap.Round))
    drawCircle(Color(0xFFBC6C25), radius = w * 0.036f, center = Offset(w * 0.76f, h * 0.35f))
    drawCircle(Color(0xFFBC6C25), radius = w * 0.036f, center = Offset(w * 0.77f, h * 0.23f))
}

private fun DrawScope.drawCuteSquirrel(w: Float, h: Float) {
    drawFluffySquirrelTail(w, h, Offset(w * 0.74f, h * 0.56f))
    val fur = Color(0xFFD97941)
    val furDark = Color(0xFFB55D28)
    drawClaySphere(Offset(w * 0.33f, h * 0.31f), w * 0.10f, furDark)
    drawCircle(Color(0xFFFFD8BE), radius = w * 0.048f, center = Offset(w * 0.33f, h * 0.31f))
    drawClaySphere(Offset(w * 0.59f, h * 0.31f), w * 0.10f, furDark)
    drawCircle(Color(0xFFFFD8BE), radius = w * 0.048f, center = Offset(w * 0.59f, h * 0.31f))
    drawClaySphere(Offset(w * 0.46f, h * 0.58f), w * 0.28f, fur)
    drawClayOval(Offset(w * 0.33f, h * 0.57f), Size(w * 0.26f, h * 0.20f), Color(0xFFFFF1E0), highlightAlpha = 0.3f)
    drawProportionalCuteFace(Offset(w * 0.46f, h * 0.56f), w * 0.13f)
    drawClaySphere(Offset(w * 0.46f, h * 0.60f), w * 0.036f, OutlineWarm)
}

private fun DrawScope.drawCuteKitty(w: Float, h: Float) {
    val fur = Color(0xFFF6AD55)
    val furDark = Color(0xFFD6862C)
    val pink = Color(0xFFFF9EBB)
    val leftEar = Path().apply {
        moveTo(w * 0.23f, h * 0.44f)
        lineTo(w * 0.27f, h * 0.17f)
        lineTo(w * 0.44f, h * 0.34f)
        close()
    }
    val rightEar = Path().apply {
        moveTo(w * 0.77f, h * 0.44f)
        lineTo(w * 0.73f, h * 0.17f)
        lineTo(w * 0.56f, h * 0.34f)
        close()
    }
    drawPath(leftEar, Brush.verticalGradient(listOf(fur, furDark)))
    drawPath(rightEar, Brush.verticalGradient(listOf(fur, furDark)))
    val leftInner = Path().apply {
        moveTo(w * 0.27f, h * 0.40f)
        lineTo(w * 0.29f, h * 0.24f)
        lineTo(w * 0.40f, h * 0.34f)
        close()
    }
    val rightInner = Path().apply {
        moveTo(w * 0.73f, h * 0.40f)
        lineTo(w * 0.71f, h * 0.24f)
        lineTo(w * 0.60f, h * 0.34f)
        close()
    }
    drawPath(leftInner, pink)
    drawPath(rightInner, pink)
    drawClaySphere(Offset(w * 0.50f, h * 0.58f), w * 0.30f, fur)
    val stripeW = (w * 0.024f).coerceAtLeast(1.1f)
    drawLine(furDark, Offset(w * 0.50f, h * 0.31f), Offset(w * 0.50f, h * 0.39f), stripeW, StrokeCap.Round)
    drawLine(furDark, Offset(w * 0.44f, h * 0.33f), Offset(w * 0.45f, h * 0.39f), stripeW, StrokeCap.Round)
    drawLine(furDark, Offset(w * 0.56f, h * 0.33f), Offset(w * 0.55f, h * 0.39f), stripeW, StrokeCap.Round)
    val whiskerW = (w * 0.016f).coerceAtLeast(1f)
    drawLine(OutlineWarm.copy(alpha = 0.65f), Offset(w * 0.15f, h * 0.59f), Offset(w * 0.30f, h * 0.60f), whiskerW, StrokeCap.Round)
    drawLine(OutlineWarm.copy(alpha = 0.65f), Offset(w * 0.16f, h * 0.65f), Offset(w * 0.30f, h * 0.64f), whiskerW, StrokeCap.Round)
    drawLine(OutlineWarm.copy(alpha = 0.65f), Offset(w * 0.85f, h * 0.59f), Offset(w * 0.70f, h * 0.60f), whiskerW, StrokeCap.Round)
    drawLine(OutlineWarm.copy(alpha = 0.65f), Offset(w * 0.84f, h * 0.65f), Offset(w * 0.70f, h * 0.64f), whiskerW, StrokeCap.Round)
    drawProportionalCuteFace(Offset(w * 0.50f, h * 0.58f), w * 0.145f)
    drawCircle(pink, radius = w * 0.034f, center = Offset(w * 0.50f, h * 0.59f))
}

private fun DrawScope.drawCuteMonkey(w: Float, h: Float) {
    val fur = Color(0xFFA46B46)
    val face = Color(0xFFFFDFC4)
    drawClaySphere(Offset(w * 0.19f, h * 0.54f), w * 0.135f, fur)
    drawCircle(face, radius = w * 0.078f, center = Offset(w * 0.19f, h * 0.54f))
    drawClaySphere(Offset(w * 0.81f, h * 0.54f), w * 0.135f, fur)
    drawCircle(face, radius = w * 0.078f, center = Offset(w * 0.81f, h * 0.54f))
    drawClaySphere(Offset(w * 0.50f, h * 0.56f), w * 0.30f, fur)
    drawCircle(face, radius = w * 0.14f, center = Offset(w * 0.40f, h * 0.50f))
    drawCircle(face, radius = w * 0.14f, center = Offset(w * 0.60f, h * 0.50f))
    drawClayOval(Offset(w * 0.30f, h * 0.53f), Size(w * 0.40f, h * 0.24f), face, highlightAlpha = 0.25f)
    drawProportionalCuteFace(Offset(w * 0.50f, h * 0.55f), w * 0.14f)
    drawOval(OutlineWarm, Offset(w * 0.468f, h * 0.555f), Size(w * 0.064f, h * 0.042f))
}

private fun DrawScope.drawClayCarrot(w: Float, h: Float) {
    listOf(-24f, 0f, 24f).forEach { deg ->
        rotate(deg, pivot = Offset(w * 0.50f, h * 0.30f)) {
            drawClayOval(
                topLeft = Offset(w * 0.44f, h * 0.08f),
                ovalSize = Size(w * 0.12f, h * 0.23f),
                baseColor = Color(0xFF52B788),
                highlightAlpha = 0.30f
            )
        }
    }
    val body = Path().apply {
        moveTo(w * 0.30f, h * 0.32f)
        quadraticTo(w * 0.50f, h * 0.23f, w * 0.70f, h * 0.32f)
        quadraticTo(w * 0.65f, h * 0.62f, w * 0.53f, h * 0.85f)
        quadraticTo(w * 0.50f, h * 0.90f, w * 0.47f, h * 0.85f)
        quadraticTo(w * 0.35f, h * 0.62f, w * 0.30f, h * 0.32f)
        close()
    }
    drawPath(
        body,
        brush = Brush.horizontalGradient(
            colors = listOf(Color(0xFFFFBA6A), Color(0xFFFF8533), Color(0xFFD95B16)),
            startX = w * 0.30f,
            endX = w * 0.70f
        )
    )
    val ridgeStroke = (w * 0.022f).coerceAtLeast(1.1f)
    drawLine(Color(0xFFD95B16).copy(alpha = 0.55f), Offset(w * 0.39f, h * 0.44f), Offset(w * 0.53f, h * 0.44f), ridgeStroke, StrokeCap.Round)
    drawLine(Color(0xFFD95B16).copy(alpha = 0.55f), Offset(w * 0.46f, h * 0.57f), Offset(w * 0.60f, h * 0.57f), ridgeStroke, StrokeCap.Round)
    drawLine(Color(0xFFD95B16).copy(alpha = 0.55f), Offset(w * 0.43f, h * 0.70f), Offset(w * 0.53f, h * 0.70f), ridgeStroke, StrokeCap.Round)
    drawLine(Color.White.copy(alpha = 0.42f), Offset(w * 0.37f, h * 0.36f), Offset(w * 0.45f, h * 0.72f), (w * 0.034f).coerceAtLeast(1.4f), StrokeCap.Round)
}

private fun DrawScope.drawSculptedBanana(w: Float, h: Float) {
    val bananaYellow = Color(0xFFF6C65B)
    val peelLit = Color(0xFFFFEA9F)
    val peelShade = Color(0xFFD49726)
    val outer = Path().apply {
        moveTo(w * 0.18f, h * 0.66f)
        cubicTo(w * 0.11f, h * 0.86f, w * 0.50f, h * 0.94f, w * 0.78f, h * 0.70f)
        cubicTo(w * 0.94f, h * 0.52f, w * 0.94f, h * 0.28f, w * 0.77f, h * 0.22f)
        cubicTo(w * 0.65f, h * 0.18f, w * 0.58f, h * 0.32f, w * 0.46f, h * 0.46f)
        cubicTo(w * 0.33f, h * 0.60f, w * 0.23f, h * 0.56f, w * 0.18f, h * 0.66f)
        close()
    }
    drawPath(
        outer,
        brush = Brush.linearGradient(
            colors = listOf(peelLit, bananaYellow, peelShade),
            start = Offset(w * 0.26f, h * 0.18f),
            end = Offset(w * 0.66f, h * 0.88f)
        )
    )
    drawPath(outer, color = Color(0xFFB87F1B), style = Stroke((w * 0.020f).coerceAtLeast(1.2f)))
    val rib = Path().apply {
        moveTo(w * 0.30f, h * 0.68f)
        cubicTo(w * 0.46f, h * 0.76f, w * 0.68f, h * 0.56f, w * 0.78f, h * 0.36f)
    }
    drawPath(rib, Color.White.copy(alpha = 0.42f), style = Stroke((w * 0.038f).coerceAtLeast(1.4f), cap = StrokeCap.Round))
    drawLine(
        color = Color(0xFF8D5B38),
        start = Offset(w * 0.79f, h * 0.24f),
        end = Offset(w * 0.86f, h * 0.13f),
        strokeWidth = (w * 0.068f).coerceAtLeast(2.2f),
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawToyWoodBlock(w: Float, h: Float) {
    drawClayRoundBlock(
        topLeft = Offset(w * 0.20f, h * 0.20f),
        blockSize = Size(w * 0.60f, h * 0.62f),
        baseColor = Color(0xFF4CA8E0),
        cornerRadius = w * 0.13f,
        depthRatio = 0.10f
    )
    val insetCr = CornerRadius(w * 0.08f, w * 0.08f)
    drawRoundRect(
        color = Color(0xFFFFF8E8).copy(alpha = 0.90f),
        topLeft = Offset(w * 0.29f, h * 0.28f),
        size = Size(w * 0.42f, h * 0.41f),
        cornerRadius = insetCr
    )
    val cx = w * 0.50f
    val cy = h * 0.485f
    val outerR = w * 0.14f
    val innerR = outerR * 0.46f
    val star = Path().apply {
        for (i in 0 until 10) {
            val r = if (i % 2 == 0) outerR else innerR
            val a = (-90.0 + i * 36.0) * PI / 180.0
            val sx = cx + (r * cos(a)).toFloat()
            val sy = cy + (r * sin(a)).toFloat()
            if (i == 0) moveTo(sx, sy) else lineTo(sx, sy)
        }
        close()
    }
    drawPath(star, StarGold)
}

private fun DrawScope.drawTastyBone(w: Float, h: Float) {
    val cream = Color(0xFFFFFAF0)
    val shade = Color(0xFFE0D2BD)
    val ends = listOf(
        Offset(w * 0.22f, h * 0.42f),
        Offset(w * 0.22f, h * 0.62f),
        Offset(w * 0.78f, h * 0.42f),
        Offset(w * 0.78f, h * 0.62f)
    )
    ends.forEach { pt ->
        drawCircle(shade, radius = w * 0.118f, center = pt + Offset(0f, h * 0.025f))
    }
    drawRoundRect(
        color = shade,
        topLeft = Offset(w * 0.20f, h * 0.455f),
        size = Size(w * 0.60f, h * 0.18f),
        cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
    )
    ends.forEach { pt ->
        drawClaySphere(pt, w * 0.112f, cream)
    }
    drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color.White, cream, shade)),
        topLeft = Offset(w * 0.20f, h * 0.43f),
        size = Size(w * 0.60f, h * 0.18f),
        cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
    )
}

private fun DrawScope.drawSunHat(w: Float, h: Float) {
    val brimDark = Color(0xFFE09F24)
    val brimMid = Color(0xFFF6C65B)
    val crownLit = Color(0xFFFFE599)
    drawOval(brimDark, Offset(w * 0.09f, h * 0.56f), Size(w * 0.82f, h * 0.23f))
    drawClayOval(Offset(w * 0.09f, h * 0.53f), Size(w * 0.82f, h * 0.22f), brimMid, highlightAlpha = 0.28f)
    drawArc(
        brush = Brush.radialGradient(
            colors = listOf(crownLit, brimMid, brimDark),
            center = Offset(w * 0.42f, h * 0.36f),
            radius = (w * 0.40f).coerceAtLeast(1f)
        ),
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = true,
        topLeft = Offset(w * 0.23f, h * 0.24f),
        size = Size(w * 0.54f, h * 0.58f)
    )
    val ribbonCr = CornerRadius(w * 0.04f, w * 0.04f)
    drawRoundRect(Color(0xFFEF5B5B), Offset(w * 0.24f, h * 0.49f), Size(w * 0.52f, h * 0.085f), ribbonCr)
    drawClaySphere(Offset(w * 0.66f, h * 0.53f), w * 0.052f, Color(0xFFFF8585))
}

private fun DrawScope.drawRedShoes(w: Float, h: Float) {
    val shoeRed = Color(0xFFEF5B5B)
    val laceStroke = (w * 0.020f).coerceAtLeast(1f)
    listOf(w * 0.12f, w * 0.53f).forEach { startX ->
        drawClayRoundBlock(
            topLeft = Offset(startX, h * 0.38f),
            blockSize = Size(w * 0.22f, h * 0.30f),
            baseColor = shoeRed,
            cornerRadius = w * 0.09f
        )
        drawClayRoundBlock(
            topLeft = Offset(startX, h * 0.47f),
            blockSize = Size(w * 0.35f, h * 0.24f),
            baseColor = shoeRed,
            cornerRadius = w * 0.12f
        )
        drawArc(
            color = Color(0xFFFFFCF7),
            startAngle = -90f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(startX + w * 0.19f, h * 0.49f),
            size = Size(w * 0.16f, h * 0.19f)
        )
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(startX - w * 0.01f, h * 0.65f),
            size = Size(w * 0.37f, h * 0.08f),
            cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
        )
        drawLine(Color.White, Offset(startX + w * 0.16f, h * 0.46f), Offset(startX + w * 0.22f, h * 0.49f), laceStroke, StrokeCap.Round)
        drawLine(Color.White, Offset(startX + w * 0.20f, h * 0.50f), Offset(startX + w * 0.26f, h * 0.53f), laceStroke, StrokeCap.Round)
    }
}

private fun DrawScope.drawWarmMittens(w: Float, h: Float) {
    val blue = Color(0xFF4CA8E0)
    listOf(w * 0.15f to 1f, w * 0.55f to -1f).forEach { (sx, thumbSide) ->
        val thumbX = if (thumbSide > 0) sx + w * 0.22f else sx - w * 0.08f
        drawClayOval(
            topLeft = Offset(thumbX, h * 0.43f),
            ovalSize = Size(w * 0.14f, h * 0.18f),
            baseColor = blue,
            highlightAlpha = 0.25f
        )
        drawClayRoundBlock(
            topLeft = Offset(sx, h * 0.24f),
            blockSize = Size(w * 0.30f, h * 0.45f),
            baseColor = blue,
            cornerRadius = w * 0.15f
        )
        drawCircle(Color.White.copy(alpha = 0.75f), radius = w * 0.026f, center = Offset(sx + w * 0.15f, h * 0.44f))
        drawClayRoundBlock(
            topLeft = Offset(sx - w * 0.015f, h * 0.63f),
            blockSize = Size(w * 0.33f, h * 0.12f),
            baseColor = Color(0xFFFFFAF2),
            cornerRadius = w * 0.06f
        )
    }
}

internal fun buildPeekLessonConfig(
    theme: PeekPairLessonTheme,
    seed: Int = 0,
    isQuickReview: Boolean = false
): PeekLessonConfig {
    val rng = Random(seed xor theme.ordinal * 31337)

    val rabbitName = LocalizedText("长耳朵小兔子", "Little Bunny", "うさぎさん", "아기 토끼")
    val bearName = LocalizedText("圆耳朵小熊", "Little Bear", "くまさん", "아기 곰")
    val squirrelName = LocalizedText("大尾巴小松鼠", "Fluffy Squirrel", "りすさん", "다람쥐")
    val catName = LocalizedText("花尾巴小猫咪", "Little Kitty", "ねこさん", "고양이")
    val puppyName = LocalizedText("摇尾巴小花狗", "Happy Puppy", "こいぬさん", "강아지")

    val carrotName = LocalizedText("香脆胡萝卜", "Crunchy Carrot", "にんじん", "당근")
    val bananaName = LocalizedText("甜甜黄香蕉", "Sweet Banana", "バナナ", "바나나")
    val boneName = LocalizedText("香香肉骨头", "Tasty Bone", "ほね", "뼈다귀")
    val pineconeName = LocalizedText("香脆小松果", "Crunchy Pinecone", "まつぼっくり", "솔방울")
    val blockName = LocalizedText("硬硬的木积木", "Wooden Block", "つみき", "나무 블록")

    val hatName = LocalizedText("遮阳小黄帽", "Sunny Hat", "ぼうし", "모자")
    val shoesName = LocalizedText("漂亮小红鞋", "Red Shoes", "くつ", "신발")
    val mittensName = LocalizedText("暖和小手套", "Warm Mittens", "てぶくろ", "장갑")

    val optBushRabbit = PeekOptionSpec("rabbit", PeekVisualToken.BUSH_RABBIT_EARS, PeekVisualToken.ANIMAL_RABBIT, rabbitName)
    val optBushBear = PeekOptionSpec("bear", PeekVisualToken.BUSH_BEAR_EARS, PeekVisualToken.ANIMAL_BEAR, bearName)
    val optBushKitty = PeekOptionSpec("cat", PeekVisualToken.BUSH_KITTY_EARS, PeekVisualToken.ANIMAL_CAT, catName)

    val optTailSquirrel = PeekOptionSpec("squirrel", PeekVisualToken.BUSH_SQUIRREL_TAIL, PeekVisualToken.ANIMAL_SQUIRREL, squirrelName)
    val optTailCat = PeekOptionSpec("cat", PeekVisualToken.BUSH_CAT_TAIL, PeekVisualToken.ANIMAL_CAT, catName)
    val optTailBunny = PeekOptionSpec("rabbit", PeekVisualToken.BUSH_BUNNY_TAIL, PeekVisualToken.ANIMAL_RABBIT, rabbitName)

    val optCarrot = PeekOptionSpec("carrot", PeekVisualToken.ITEM_CARROT, null, carrotName)
    val optBanana = PeekOptionSpec("banana", PeekVisualToken.ITEM_BANANA, null, bananaName)
    val optBone = PeekOptionSpec("bone", PeekVisualToken.ITEM_BONE, null, boneName)
    val optPinecone = PeekOptionSpec("pinecone", PeekVisualToken.ITEM_PINECONE, null, pineconeName)
    val optBlock = PeekOptionSpec("block", PeekVisualToken.ITEM_WOOD_BLOCK, null, blockName)

    val optHat = PeekOptionSpec("hat", PeekVisualToken.ITEM_SUN_HAT, null, hatName)
    val optShoes = PeekOptionSpec("shoes", PeekVisualToken.ITEM_RED_SHOES, null, shoesName)
    val optMittens = PeekOptionSpec("mittens", PeekVisualToken.ITEM_WARM_MITTENS, null, mittensName)

    fun shufflePair(a: PeekOptionSpec, b: PeekOptionSpec): List<PeekOptionSpec> =
        if (rng.nextBoolean()) listOf(a, b) else listOf(b, a)

    // --- 1. PEEK_EARS Pool ---
    val earsGuided = PeekRoundSpec(
        id = "ears_g1",
        isGuided = true,
        stagePrompt = LocalizedText("找一找：长耳朵小兔藏在哪丛草后？", "Where are Bunny's long ears?"),
        spokenPrompt = LocalizedText("跟着小箭头，按确认键把长耳朵小兔子找出来吧！", "Follow the arrow and find Bunny's long ears!"),
        stageTargetToken = PeekVisualToken.ANIMAL_RABBIT,
        options = shufflePair(optBushRabbit, if (rng.nextBoolean()) optBushBear else optBushKitty),
        correctId = "rabbit",
        promptRawKey = "peek_ears_g1_prompt"
    )
    val earsQuizPool = listOf(
        PeekRoundSpec(
            id = "ears_q1",
            isGuided = false,
            stagePrompt = LocalizedText("小兔子又躲起来啦，哪边是长耳朵？", "Bunny hid again! Which bush has long ears?"),
            spokenPrompt = LocalizedText("小兔子又躲起来啦，找找哪丛草露出了长耳朵？", "Which bush shows Bunny's long ears?"),
            stageTargetToken = PeekVisualToken.ANIMAL_RABBIT,
            options = shufflePair(optBushRabbit, if (rng.nextBoolean()) optBushBear else optBushKitty),
            correctId = "rabbit",
            promptRawKey = "peek_ears_q1_prompt"
        ),
        PeekRoundSpec(
            id = "ears_q2",
            isGuided = false,
            stagePrompt = LocalizedText("圆圆的小耳朵露出来啦，哪边藏着小熊？", "Round ears peeking out! Which bush hides Little Bear?"),
            spokenPrompt = LocalizedText("圆圆的小耳朵露出来啦，哪丛草后藏着小熊？", "Round little ears are peeking out! Which bush hides Little Bear?"),
            stageTargetToken = PeekVisualToken.ANIMAL_BEAR,
            options = shufflePair(optBushBear, if (rng.nextBoolean()) optBushRabbit else optBushKitty),
            correctId = "bear",
            promptRawKey = "peek_ears_q2_prompt"
        ),
        PeekRoundSpec(
            id = "ears_q3",
            isGuided = false,
            stagePrompt = LocalizedText("尖尖的三角耳朵动呀动，哪边是小猫咪？", "Pointy ears wiggling! Which bush hides Kitty?"),
            spokenPrompt = LocalizedText("尖尖的三角耳朵动呀动，哪丛草后是小猫咪？", "Pointy triangle ears are wiggling! Which bush hides Little Kitty?"),
            stageTargetToken = PeekVisualToken.ANIMAL_CAT,
            options = shufflePair(optBushKitty, if (rng.nextBoolean()) optBushRabbit else optBushBear),
            correctId = "cat",
            promptRawKey = "peek_ears_q3_prompt"
        )
    )

    // --- 2. FEED_ANIMALS Pool ---
    val feedDistractorsForCarrot = listOf(optBlock, optBone, optPinecone)
    val feedGuided = PeekRoundSpec(
        id = "feed_g1",
        isGuided = true,
        stagePrompt = LocalizedText("小兔子饿啦，给它吃胡萝卜吧！", "Bunny is hungry! Pick the carrot!"),
        spokenPrompt = LocalizedText("小兔子肚子咕咕叫，按确认键喂它吃香脆胡萝卜吧！", "Feed hungry Bunny the crunchy carrot!"),
        stageTargetToken = PeekVisualToken.ANIMAL_RABBIT,
        options = shufflePair(optCarrot, feedDistractorsForCarrot.random(rng)),
        correctId = "carrot",
        promptRawKey = "peek_feed_g1_prompt"
    )
    val feedQuizPool = listOf(
        PeekRoundSpec(
            id = "feed_q0",
            isGuided = false,
            stagePrompt = LocalizedText("小兔子想吃脆脆的蔬菜，选哪一个？", "Bunny is hungry! Pick the crunchy carrot!"),
            spokenPrompt = LocalizedText("小兔子肚子咕咕叫，按确认键喂它吃香脆胡萝卜吧！", "Feed hungry Bunny the crunchy carrot!"),
            stageTargetToken = PeekVisualToken.ANIMAL_RABBIT,
            options = shufflePair(optCarrot, listOf(optBlock, optBanana, optBone).random(rng)),
            correctId = "carrot",
            promptRawKey = "peek_feed_g1_prompt"
        ),
        PeekRoundSpec(
            id = "feed_q1",
            isGuided = false,
            stagePrompt = LocalizedText("小猴子想吃水果，选哪一个呀？", "Monkey is hungry! Pick its yummy fruit!"),
            spokenPrompt = LocalizedText("小猴子来啦，它最爱吃黄澄澄的香蕉，快选给它吧！", "Monkey loves yellow bananas! Pick the banana!"),
            stageTargetToken = PeekVisualToken.ANIMAL_MONKEY,
            options = shufflePair(optBanana, listOf(optBlock, optBone, optPinecone).random(rng)),
            correctId = "banana",
            promptRawKey = "peek_feed_q1_prompt"
        ),
        PeekRoundSpec(
            id = "feed_q2",
            isGuided = false,
            stagePrompt = LocalizedText("汪汪！小花狗饿啦，选什么喂它？", "Woof! Puppy is hungry! Pick its tasty treat!"),
            spokenPrompt = LocalizedText("汪汪！小花狗饿啦，快把香香的肉骨头喂给它吧！", "Woof! Puppy is hungry! Pick the tasty bone for Puppy!"),
            stageTargetToken = PeekVisualToken.ANIMAL_PUPPY,
            options = shufflePair(optBone, listOf(optBlock, optCarrot, optBanana).random(rng)),
            correctId = "bone",
            promptRawKey = "peek_feed_q2_prompt"
        ),
        PeekRoundSpec(
            id = "feed_q3",
            isGuided = false,
            stagePrompt = LocalizedText("小松鼠来找吃的啦，它最爱啃什么？", "Fluffy Squirrel is hungry! Pick the pinecone!"),
            spokenPrompt = LocalizedText("小松鼠来找吃的啦，它最爱啃哪颗小松果呢？", "Fluffy Squirrel is hungry! Pick the crunchy pinecone for Squirrel!"),
            stageTargetToken = PeekVisualToken.ANIMAL_SQUIRREL,
            options = shufflePair(optPinecone, listOf(optBlock, optBone, optBanana).random(rng)),
            correctId = "pinecone",
            promptRawKey = "peek_feed_q3_prompt"
        )
    )

    // --- 3. PEEK_TAILS Pool ---
    val tailsGuided = PeekRoundSpec(
        id = "tails_g1",
        isGuided = true,
        stagePrompt = LocalizedText("谁露出了蓬松的大尾巴？", "Whose big fluffy tail is peeking out?"),
        spokenPrompt = LocalizedText("看！蓬松的大尾巴是小松鼠的，按确认键找它出来吧！", "Find the squirrel's big fluffy tail!"),
        stageTargetToken = PeekVisualToken.ANIMAL_SQUIRREL,
        options = shufflePair(optTailSquirrel, if (rng.nextBoolean()) optTailCat else optTailBunny),
        correctId = "squirrel",
        promptRawKey = "peek_tails_g1_prompt"
    )
    val tailsQuizPool = listOf(
        PeekRoundSpec(
            id = "tails_q0",
            isGuided = false,
            stagePrompt = LocalizedText("蓬松的大尾巴又出现啦，找小松鼠！", "Find Fluffy Squirrel's big bushy tail!"),
            spokenPrompt = LocalizedText("看！蓬松的大尾巴是小松鼠的，按确认键找它出来吧！", "Find the squirrel's big fluffy tail!"),
            stageTargetToken = PeekVisualToken.ANIMAL_SQUIRREL,
            options = shufflePair(optTailSquirrel, if (rng.nextBoolean()) optTailCat else optTailBunny),
            correctId = "squirrel",
            promptRawKey = "peek_tails_g1_prompt"
        ),
        PeekRoundSpec(
            id = "tails_q1",
            isGuided = false,
            stagePrompt = LocalizedText("细细的花纹尾巴是小猫咪，找找看！", "Find Little Kitty's striped tail!"),
            spokenPrompt = LocalizedText("喵呜！哪丛草后面藏着小猫咪的花纹尾巴呀？", "Meow! Which bush has Kitty's striped tail?"),
            stageTargetToken = PeekVisualToken.ANIMAL_CAT,
            options = shufflePair(optTailCat, if (rng.nextBoolean()) optTailSquirrel else optTailBunny),
            correctId = "cat",
            promptRawKey = "peek_tails_q1_prompt"
        ),
        PeekRoundSpec(
            id = "tails_q2",
            isGuided = false,
            stagePrompt = LocalizedText("圆滚滚像雪球的短尾巴，是谁藏起来啦？", "Round fluffy cotton tail! Who is hiding?"),
            spokenPrompt = LocalizedText("圆滚滚像雪球一样的短尾巴，是哪只小兔子藏起来啦？", "A fluffy white cotton tail is peeking out! Which bush hides Little Bunny?"),
            stageTargetToken = PeekVisualToken.ANIMAL_RABBIT,
            options = shufflePair(optTailBunny, if (rng.nextBoolean()) optTailSquirrel else optTailCat),
            correctId = "rabbit",
            promptRawKey = "peek_tails_q2_prompt"
        )
    )

    // --- 4. WEAR_OUTFIT Pool ---
    val wearHatGuided = PeekRoundSpec(
        id = "wear_g1",
        isGuided = true,
        stagePrompt = LocalizedText("太阳出来啦，给小熊头上戴什么？", "It's sunny! What goes on Bear's head?"),
        spokenPrompt = LocalizedText("大太阳出来啦，给小熊头上戴好小黄帽吧！", "Put the sunny hat on Bear's head!"),
        stageTargetToken = PeekVisualToken.TARGET_BEAR_HEAD,
        options = shufflePair(optHat, if (rng.nextBoolean()) optShoes else optMittens),
        correctId = "hat",
        promptRawKey = "peek_wear_g1_prompt"
    )
    val wearQuizPool = listOf(
        PeekRoundSpec(
            id = "wear_q0",
            isGuided = false,
            stagePrompt = LocalizedText("大太阳好晒呀，小熊头上该戴什么？", "Sunny outside! What goes on Bear's head?"),
            spokenPrompt = LocalizedText("大太阳出来啦，给小熊头上戴好小黄帽吧！", "Put the sunny hat on Bear's head!"),
            stageTargetToken = PeekVisualToken.TARGET_BEAR_HEAD,
            options = shufflePair(optHat, if (rng.nextBoolean()) optShoes else optMittens),
            correctId = "hat",
            promptRawKey = "peek_wear_g1_prompt"
        ),
        PeekRoundSpec(
            id = "wear_q1",
            isGuided = false,
            stagePrompt = LocalizedText("要出门散步啦，小脚丫穿什么？", "Time for a walk! What goes on Bear's feet?"),
            spokenPrompt = LocalizedText("要出门踩草地啦，小脚丫应该穿哪双小红鞋呢？", "Pick the red shoes for Bear's feet!"),
            stageTargetToken = PeekVisualToken.TARGET_BEAR_FEET,
            options = shufflePair(optShoes, if (rng.nextBoolean()) optHat else optMittens),
            correctId = "shoes",
            promptRawKey = "peek_wear_q1_prompt"
        ),
        PeekRoundSpec(
            id = "wear_q2",
            isGuided = false,
            stagePrompt = LocalizedText("小手冷飕飕，给小熊小手戴什么？", "Chilly paws! What keeps Bear's hands warm?"),
            spokenPrompt = LocalizedText("小手有点冷飕飕，快给小熊戴上暖和的小手套吧！", "Bear's paws feel chilly! Pick the warm mittens for Bear's hands!"),
            stageTargetToken = PeekVisualToken.TARGET_BEAR_HANDS,
            options = shufflePair(optMittens, if (rng.nextBoolean()) optHat else optShoes),
            correctId = "mittens",
            promptRawKey = "peek_wear_q2_prompt"
        )
    )

    fun assembleRounds(
        guidedPool: List<PeekRoundSpec>,
        quizPool: List<PeekRoundSpec>,
        quizCount: Int = 3
    ): List<PeekRoundSpec> {
        val pickedQuizzes = quizPool.shuffled(rng).take(quizCount)
        return if (isQuickReview) {
            pickedQuizzes
        } else {
            listOf(guidedPool.random(rng)) + pickedQuizzes
        }
    }

    return when (theme) {
        PeekPairLessonTheme.PEEK_EARS -> PeekLessonConfig(
            accentColor = PeekGreenAccent,
            introInviteRawKey = "peek_ears_intro",
            introInviteVoice = LocalizedText("草丛动呀动，露出一对长耳朵！按一下确认键，拨开草丛看看是谁藏在里面吧！", "The bush is wiggling with two long ears! Press OK to peek inside!"),
            introRevealVoice = LocalizedText("哇！找到了！再按一次确认键，轮到你来找好朋友咯！", "Yay, found you! Press OK again, now it is your turn to play!"),
            introLeftToken = PeekVisualToken.BUSH_RABBIT_EARS,
            introActionToken = PeekVisualToken.ANIMAL_RABBIT,
            isBushPeekIntro = true,
            rounds = assembleRounds(listOf(earsGuided), earsQuizPool)
        )
        PeekPairLessonTheme.FEED_ANIMALS -> PeekLessonConfig(
            accentColor = PeekCoralAccent,
            introInviteRawKey = "peek_feed_intro",
            introInviteVoice = LocalizedText("小兔子的肚子咕噜噜叫啦！按一下确认键，喂它吃香甜的大胡萝卜吧！", "Little Bunny is hungry! Press OK to feed Bunny a sweet orange carrot!"),
            introRevealVoice = LocalizedText("哇！找到了！再按一次确认键，轮到你来找好朋友咯！", "Yay, found you! Press OK again, now it is your turn to play!"),
            introLeftToken = PeekVisualToken.ANIMAL_RABBIT,
            introActionToken = PeekVisualToken.ITEM_CARROT,
            isBushPeekIntro = false,
            rounds = assembleRounds(listOf(feedGuided), feedQuizPool)
        )
        PeekPairLessonTheme.PEEK_TAILS -> PeekLessonConfig(
            accentColor = PeekGreenAccent,
            introInviteRawKey = "peek_tails_intro",
            introInviteVoice = LocalizedText("咦，大树后面露出一条蓬松的大尾巴！按确认键看看是谁藏起来啦！", "Look, a big fluffy tail is peeking out! Press OK to see who is hiding!"),
            introRevealVoice = LocalizedText("哇！找到了！再按一次确认键，轮到你来找好朋友咯！", "Yay, found you! Press OK again, now it is your turn to play!"),
            introLeftToken = PeekVisualToken.BUSH_SQUIRREL_TAIL,
            introActionToken = PeekVisualToken.ANIMAL_SQUIRREL,
            isBushPeekIntro = true,
            rounds = assembleRounds(listOf(tailsGuided), tailsQuizPool)
        )
        PeekPairLessonTheme.WEAR_OUTFIT -> PeekLessonConfig(
            accentColor = PeekCoralAccent,
            introInviteRawKey = "peek_wear_intro",
            introInviteVoice = LocalizedText("太阳出来啦，按一下确认键，帮小熊戴好漂亮的小太阳帽出门玩吧！", "The sun is shining! Press OK to put the cute sun hat on Little Bear!"),
            introRevealVoice = LocalizedText("哇！找到了！再按一次确认键，轮到你来找好朋友咯！", "Yay, found you! Press OK again, now it is your turn to play!"),
            introLeftToken = PeekVisualToken.TARGET_BEAR_HEAD,
            introActionToken = PeekVisualToken.ITEM_SUN_HAT,
            isBushPeekIntro = false,
            rounds = assembleRounds(listOf(wearHatGuided), wearQuizPool)
        )
        PeekPairLessonTheme.TODDLER_GALA -> {
            val galaGuidedPool = listOf(earsGuided, feedGuided, tailsGuided, wearHatGuided)
            val galaQuizBuckets = (earsQuizPool + feedQuizPool + tailsQuizPool + wearQuizPool)
            PeekLessonConfig(
                accentColor = IslandLogicMain,
                introInviteRawKey = "peek_gala_intro",
                introInviteVoice = LocalizedText("森林游园会开始啦！按一下确认键，跟小动物好朋友们打个招呼吧！", "Welcome to the Forest Gala! Press OK to say hello to our animal friends!"),
                introRevealVoice = LocalizedText("哇！找到了！再按一次确认键，轮到你来找好朋友咯！", "Yay, found you! Press OK again, now it is your turn to play!"),
                introLeftToken = PeekVisualToken.BUSH_RABBIT_EARS,
                introActionToken = PeekVisualToken.ANIMAL_RABBIT,
                isBushPeekIntro = true,
                rounds = assembleRounds(galaGuidedPool, galaQuizBuckets, quizCount = 4)
            )
        }
        PeekPairLessonTheme.FOREST_TREATS -> {
            val treatsGuidedPool = listOf(feedGuided, wearHatGuided)
            val treatsQuizPool = feedQuizPool + wearQuizPool
            PeekLessonConfig(
                accentColor = PeekCoralAccent,
                introInviteRawKey = "peek_feed_intro",
                introInviteVoice = LocalizedText("小兔子的肚子咕噜噜叫啦！按一下确认键，喂它吃香甜的大胡萝卜吧！", "Little Bunny is hungry! Press OK to feed Bunny a sweet orange carrot!"),
                introRevealVoice = LocalizedText("哇！找到了！再按一次确认键，轮到你来找好朋友咯！", "Yay, found you! Press OK again, now it is your turn to play!"),
                introLeftToken = PeekVisualToken.ANIMAL_RABBIT,
                introActionToken = PeekVisualToken.ITEM_CARROT,
                isBushPeekIntro = false,
                rounds = assembleRounds(treatsGuidedPool, treatsQuizPool, quizCount = 4)
            )
        }
    }
}
