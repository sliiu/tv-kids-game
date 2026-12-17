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
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.StrokeJoin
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.tvgame.audio.KidsAudioManager
import com.example.tvgame.data.StickerId
import com.example.tvgame.i18n.AppLanguage
import com.example.tvgame.i18n.AppStringsProvider
import com.example.tvgame.i18n.LocalizedText
import com.example.tvgame.ui.components.CelebrationConfettiOverlay
import com.example.tvgame.ui.components.CuteFruitIllustration
import com.example.tvgame.ui.components.ExternalBitmapArtwork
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
import com.example.tvgame.ui.theme.CreamBorder
import com.example.tvgame.ui.theme.CreamCard
import com.example.tvgame.ui.theme.FocusRingGold
import com.example.tvgame.ui.theme.IslandColorMain
import com.example.tvgame.ui.theme.LocalTvPerformanceProfile
import com.example.tvgame.ui.theme.StarGold
import com.example.tvgame.ui.theme.TextWarmMuted
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private enum class GuideBadgeStyle {
    NONE,
    SOFT_DOT,
    FULL_BOUNCE
}

@Composable
fun ColorMatchScreen(
    language: AppLanguage,
    audioManager: KidsAudioManager,
    onLevelCompleted: (stars: Int) -> Unit,
    onBackToHome: () -> Unit,
    assetFileName: String = ColorMatchJsonLoader.DEFAULT_ASSET_FILE,
    levelTitle: LocalizedText = LocalizedText(
        "颜色岛 · 第 1 关",
        "Color Island · Level 1",
        "いろの島 · レベル 1",
        "색깔 섬 · 1단계",
        "Isla Color · Nivel 1",
        "Île Couleurs · Niv. 1"
    )
) {
    val dailyCtx = LocalDailySessionContext.current
    val context = LocalContext.current
    val strings = AppStringsProvider.get(language)
    val pack = remember(context, assetFileName) {
        ColorMatchJsonLoader.loadPack(context, assetFileName)
    }
    var sessionSeed by remember(assetFileName) { mutableIntStateOf(Random.nextInt()) }
    var skipIntro by remember(dailyCtx?.quickReview) { mutableStateOf(dailyCtx?.quickReview == true) }
    val questions = remember(pack, skipIntro, sessionSeed) {
        enrichColorQuizQuestions(
            baseQuestions = pack.playableQuestions(skipIntro),
            shuffleQuizOrder = !pack.hasTutorialStages,
            seed = sessionSeed
        )
    }
    val totalStars = remember(pack) { pack.scoredQuestionCount.coerceAtLeast(1) }
    var currentIndex by remember { mutableIntStateOf(0) }
    val questionIndex = currentIndex.coerceIn(0, questions.lastIndex.coerceAtLeast(0))
    LaunchedEffect(questions.size, skipIntro) {
        if (currentIndex > questions.lastIndex) currentIndex = 0
    }
    var earnedStars by remember { mutableIntStateOf(0) }
    var isLevelComplete by remember { mutableStateOf(false) }
    var isTransitioning by remember { mutableStateOf(false) }
    var celebratingOptionId by remember { mutableStateOf<String?>(null) }
    var wrongShakeOptionId by remember { mutableStateOf<String?>(null) }
    var wrongTriedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var wrongAttemptsOnCurrent by remember { mutableIntStateOf(0) }

    val scope = rememberCoroutineScope()
    val currentQuestion = questions[questionIndex]
    val currentChapter = remember(pack, currentQuestion) { pack.chapterForQuestion(currentQuestion) }
    val chapterTitle = currentChapter?.title
    val topBarTitle = if (pack.chapters.size > 1 && chapterTitle != null) {
        chapterTitle.get(language)
    } else {
        levelTitle.get(language)
    }

    val currentScaffold = remember(questions, questionIndex) {
        practiceScaffoldFor(questions, questionIndex)
    }
    val showRescueGuide = shouldShowRescueHint(currentScaffold, wrongAttemptsOnCurrent)

    val stageBadge: (@Composable () -> Unit)? = if (pack.hasTutorialStages) {
        {
            TeachStageStrip(
                current = when (currentQuestion.mode) {
                    ColorQuestionMode.INTRO -> TeachStageStep.WATCH
                    ColorQuestionMode.PRACTICE -> TeachStageStep.FOLLOW
                    ColorQuestionMode.QUIZ -> TeachStageStep.QUIZ
                },
                watchLabel = LocalizedText("认", "Meet", "みる", "보기", "Ver", "Voir", "認", "Xem", "Ver").get(language),
                followLabel = LocalizedText("跟", "Try", "まね", "따라", "Seguir", "Suivre", "跟", "Theo", "Seguir").get(language),
                quizLabel = LocalizedText("测", "Quiz", "テスト", "퀴즈", "Quiz", "Quiz", "測", "Đố", "Quiz").get(language),
                accentColor = currentQuestion.targetColor,
                showWatchStep = !skipIntro
            )
        }
    } else {
        null
    }

    BackHandler {
        audioManager.speakByKey(strings.backToHomeVoice, "back_to_home")
        onBackToHome()
    }

    LaunchedEffect(currentIndex, isLevelComplete, language, currentQuestion.id) {
        if (!isLevelComplete) {
            wrongShakeOptionId = null
            celebratingOptionId = null
            wrongTriedIds = emptySet()
            wrongAttemptsOnCurrent = 0
            val previousChapterId = questions.getOrNull(questionIndex - 1)?.let {
                pack.chapterForQuestion(it)?.id
            }
            val isChapterStart = questionIndex == 0 || previousChapterId != currentChapter?.id
            if (isChapterStart && chapterTitle != null && questionIndex > 0) {
                audioManager.speakByKey(chapterTitle.get(language), null)
                delay(420L)
            }
            // INTRO 场景由交互剧场按动作节拍播报情境语音；跟练/测验在此直接播报
            if (currentQuestion.mode != ColorQuestionMode.INTRO) {
                audioManager.speakByKey(
                    fallbackText = currentQuestion.spokenPrompt.get(language),
                    rawKey = currentQuestion.promptAudioKey
                )
            }
        }
    }

    StorybookTvScaffold {
        if (isLevelComplete) {
            StickerRewardStage(
                language = language,
                audioManager = audioManager,
                sticker = StickerId.RAINBOW_BASKET,
                earnedStars = totalStars,
                accentColor = IslandColorMain,
                onGrantReward = { onLevelCompleted(totalStars) },
                onBackToHome = onBackToHome,
                onReplay = {
                    sessionSeed += 1
                    skipIntro = false
                    currentIndex = 0
                    earnedStars = 0
                    isLevelComplete = false
                    isTransitioning = false
                    celebratingOptionId = null
                    wrongTriedIds = emptySet()
                    wrongAttemptsOnCurrent = 0
                }
            )
        } else if (currentQuestion.mode == ColorQuestionMode.INTRO) {
            val introFruit = currentQuestion.options.firstOrNull {
                it.id == currentQuestion.correctOptionId
            } ?: currentQuestion.options.first()
            val lookKind = introLookKind(questions, questionIndex)
            key(questionIndex, currentQuestion.id) {
                InteractiveOrchardIntroStage(
                    language = language,
                    audioManager = audioManager,
                    title = topBarTitle,
                    earnedStars = earnedStars,
                    totalStars = totalStars,
                    stageBadge = stageBadge,
                    question = currentQuestion,
                    fruit = introFruit,
                    lookKind = lookKind,
                    isInputLocked = isTransitioning,
                    onNext = {
                        if (isTransitioning) return@InteractiveOrchardIntroStage
                        isTransitioning = true
                        scope.launch {
                            delay(240L)
                            if (currentIndex + 1 < questions.size) {
                                currentIndex += 1
                            } else {
                                isLevelComplete = true
                            }
                            isTransitioning = false
                        }
                    }
                )
            }
        } else {
            val pickedCorrectFruit = remember(celebratingOptionId, currentQuestion) {
                currentQuestion.options.firstOrNull { it.id == celebratingOptionId }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .onPreviewKeyEvent { ev ->
                        if (ev.type == KeyEventType.KeyUp && ev.key == Key.DirectionUp && !isTransitioning) {
                            audioManager.playFocusTick()
                            audioManager.speakByKey(
                                fallbackText = currentQuestion.spokenPrompt.get(language),
                                rawKey = currentQuestion.promptAudioKey
                            )
                            true
                        } else {
                            false
                        }
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                KidsLevelTopBar(
                    islandTitle = topBarTitle,
                    accentColor = currentQuestion.targetColor,
                    earnedStars = earnedStars,
                    totalStars = totalStars,
                    centerContent = stageBadge
                )

                MascotPromptBubble(
                    title = currentQuestion.promptText.get(language),
                    subtitle = null,
                    accentColor = currentQuestion.targetColor,
                    leadingContent = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            LittleBearAvatar(
                                cheer = pickedCorrectFruit != null,
                                modifier = Modifier.size(54.dp)
                            )
                            Box(
                                modifier = Modifier.size(58.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (pickedCorrectFruit != null) {
                                    ColorOptionArtwork(
                                        option = pickedCorrectFruit,
                                        modifier = Modifier
                                            .size(34.dp)
                                            .offset(y = (-11).dp)
                                    )
                                }
                                StorybookWovenBasket(
                                    ribbonColor = currentQuestion.targetColor,
                                    modifier = Modifier
                                        .size(52.dp)
                                        .align(Alignment.BottomCenter)
                                )
                            }
                        }
                    }
                )

                key(questionIndex, currentQuestion.id) {
                    OptionCardsRow(
                        question = currentQuestion,
                        language = language,
                        scaffold = currentScaffold,
                        showRescueGuide = showRescueGuide,
                        celebratingOptionId = celebratingOptionId,
                        wrongShakeOptionId = wrongShakeOptionId,
                        wrongTriedIds = wrongTriedIds,
                        isInputLocked = isTransitioning,
                        onOptionFocused = { option ->
                            audioManager.playFocusTick()
                            audioManager.speakByKey(
                                fallbackText = option.spokenLabel.get(language),
                                rawKey = option.audioKey
                            )
                        },
                        onOptionSelected = { option ->
                            if (isTransitioning) return@OptionCardsRow
                            if (option.id == currentQuestion.correctOptionId) {
                                val awardsStar = currentQuestion.awardsStar
                                isTransitioning = true
                                celebratingOptionId = option.id
                                audioManager.playSuccessChime()
                                if (awardsStar) {
                                    earnedStars = (earnedStars + 1).coerceAtMost(totalStars)
                                }
                                audioManager.speakEncouragement(language)
                                scope.launch {
                                    audioManager.awaitVoiceAndToddlerBuffer()
                                    if (currentIndex + 1 < questions.size) {
                                        currentIndex += 1
                                    } else {
                                        isLevelComplete = true
                                    }
                                    celebratingOptionId = null
                                    isTransitioning = false
                                }
                            } else {
                                wrongShakeOptionId = option.id
                                wrongAttemptsOnCurrent += 1
                                val retryMsg = buildGentleColorRetryMessage(
                                    language = language,
                                    pickedOption = option,
                                    targetColorName = currentQuestion.targetColorName
                                )
                                audioManager.speakWrongThenReplayQuestion(
                                    scope = scope,
                                    language = language,
                                    questionFallback = currentQuestion.spokenPrompt.get(language),
                                    questionRawKey = currentQuestion.promptAudioKey,
                                    extraGentleHint = retryMsg
                                )
                                scope.launch {
                                    delay(620L)
                                    wrongShakeOptionId = null
                                    wrongTriedIds = wrongTriedIds + option.id
                                }
                            }
                        }
                    )
                }

                RemoteGuideBar(hints = strings.guidePlayCompact)
            }
        }

        if (!isLevelComplete) {
            CelebrationConfettiOverlay(burstKey = earnedStars)
        }
    }
}

/**
 * 第一幕「先认」——果园情境微交互剧场（取代静态闪卡）：
 * - 全场只有 1 个大剧场焦点，幼儿只需按遥控器 OK 键即可触发神奇因果动画（不迷路、零阅读负担）
 * - [IntroLookKind.FIRST_MEET]：
 *     第 1 按 OK：大果树哗啦摇晃、树叶飘落，主角果子划出抛物线掉下来放大聚光，播报颜色与果名；
 *     第 2 按 OK：果子欢快飞进小熊藤编果篮，进入下一幕。
 * - [IntroLookKind.CONTRAST_LOOK]：
 *     树枝挂着两颗果子，按 OK 键帮小熊摘果子——异色果轻轻摇头退后打 ✕，主角果摘下飞入果篮打 ✓！
 */
@Composable
private fun InteractiveOrchardIntroStage(
    language: AppLanguage,
    audioManager: KidsAudioManager,
    title: String,
    earnedStars: Int,
    totalStars: Int,
    stageBadge: (@Composable () -> Unit)?,
    question: ColorQuestion,
    fruit: ColorOption,
    lookKind: IntroLookKind,
    isInputLocked: Boolean,
    onNext: () -> Unit
) {
    val perf = LocalTvPerformanceProfile.current
    val stageFocus = remember { FocusRequester() }
    val scope = rememberCoroutineScope()

    val contrastOther = remember(question.correctOptionId, fruit.id, question.options) {
        question.options.firstOrNull { it.id != fruit.id }
    }

    // 0 = 等待宝宝第一次按 OK 触发场景魔法；1 = 果子已落下/辨析完成，等待再按 OK 装篮进入下一幕
    var interactionStep by remember { mutableIntStateOf(0) }
    var isAnimating by remember { mutableStateOf(false) }

    val treeShake = remember { Animatable(0f) }
    val fruitDrop = remember { Animatable(0f) }
    val basketFly = remember { Animatable(0f) }
    val bearHop = remember { Animatable(0f) }
    val contrastReveal = remember { Animatable(0f) }

    val inviteShakePrompt = remember(language, fruit, lookKind) {
        if (lookKind == IntroLookKind.FIRST_MEET || contrastOther == null) {
            LocalizedText(
                zh = "小熊来到果园啦！按一下确认键，摇一摇大果树吧！",
                en = "Bear is in the orchard! Press OK to shake the fruit tree!",
                ja = "くまさんがきたよ！OK をおして、木をゆらしてみよう！",
                ko = "곰돌이가 과수원에 왔어요! 확인 버튼을 눌러 나무를 흔들어봐요!",
                es = "¡Pulsa OK para mover el árbol!",
                fr = "Appuie sur OK pour secouer l'arbre !",
                zhTw = "小熊來到果園啦！按一下確認鍵，搖一搖大果樹吧！",
                vi = "Bấm OK để rung cây xem có quả gì nhé!",
                pt = "Aperte OK para balançar a árvore!"
            ).get(language)
        } else {
            question.spokenPrompt.get(language)
        }
    }

    val inviteRawKey = if (lookKind == IntroLookKind.FIRST_MEET || contrastOther == null) {
        "color_orchard_shake_invite"
    } else {
        question.promptAudioKey
    }

    LaunchedEffect(Unit) {
        delay(80L)
        runCatching { stageFocus.requestFocus() }
        audioManager.speakByKey(inviteShakePrompt, inviteRawKey)
    }

    val canopySway = if (perf.enableAmbientAnimations) {
        val inf = rememberInfiniteTransition(label = "orchard_sway")
        val v by inf.animateFloat(
            initialValue = -3f,
            targetValue = 3f,
            animationSpec = infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "canopy_sway_deg"
        )
        v
    } else {
        0f
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .onPreviewKeyEvent { ev ->
                if (ev.type == KeyEventType.KeyUp && ev.key == Key.DirectionUp) {
                    audioManager.playFocusTick()
                    val replayLine = if (interactionStep == 0) inviteShakePrompt else question.spokenPrompt.get(language)
                    val replayKey = if (interactionStep == 0) inviteRawKey else question.promptAudioKey
                    audioManager.speakByKey(replayLine, replayKey)
                    true
                } else {
                    false
                }
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        KidsLevelTopBar(
            islandTitle = title,
            accentColor = question.targetColor,
            earnedStars = earnedStars,
            totalStars = totalStars,
            centerContent = stageBadge
        )

        // 中央大尺寸可交互绘本果园剧场（单焦点 OK 触发，绝不迷失焦点）
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            GuidedCardPointer(
                mode = if (interactionStep == 0) GuidedPointerMode.FULL_BOUNCE else GuidedPointerMode.CELEBRATE,
                accentColor = question.targetColor,
                isCardFocused = false
            )

            ToyFocusCard(
                modifier = Modifier
                    .focusRequester(stageFocus)
                    .width(748.dp)
                    .height(316.dp),
                baseColor = Color(0xFFF6FBF2),
                depthColor = question.targetColor.copy(alpha = 0.55f),
                cornerRadius = 38.dp,
                focusedScale = 1.03f,
                selectedRingColor = question.targetColor,
                onSelected = {
                    if (isInputLocked || isAnimating) return@ToyFocusCard
                    if (lookKind == IntroLookKind.FIRST_MEET || contrastOther == null) {
                        if (interactionStep == 0) {
                            isAnimating = true
                            scope.launch {
                                audioManager.playFocusTick()
                                // 1. 摇动大果树
                                listOf(-9f, 9f, -7f, 6f, -3f, 0f).forEach { deg ->
                                    treeShake.animateTo(deg, tween(65))
                                }
                                // 2. 果子从树冠抛物线落下放大展示 + 语音揭晓今天的颜色与果子
                                audioManager.playSuccessChime()
                                audioManager.speakByKey(
                                    fallbackText = question.spokenPrompt.get(language),
                                    rawKey = question.promptAudioKey
                                )
                                fruitDrop.animateTo(
                                    targetValue = 1f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                )
                                bearHop.animateTo(-12f, tween(120))
                                bearHop.animateTo(0f, tween(150))
                                interactionStep = 1
                                isAnimating = false
                            }
                        } else {
                            // 第 2 次按 OK：果子飞入小熊果篮，欢快收下进入下一幕
                            isAnimating = true
                            scope.launch {
                                audioManager.playSuccessChime()
                                basketFly.animateTo(1f, tween(340, easing = FastOutSlowInEasing))
                                bearHop.animateTo(-16f, tween(110))
                                bearHop.animateTo(0f, tween(140))
                                onNext()
                                isAnimating = false
                            }
                        }
                    } else {
                        // CONTRAST_LOOK：树枝双果辨色摘取交互
                        if (interactionStep == 0) {
                            isAnimating = true
                            scope.launch {
                                audioManager.playSuccessChime()
                                contrastReveal.animateTo(
                                    targetValue = 1f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                )
                                bearHop.animateTo(-14f, tween(120))
                                bearHop.animateTo(0f, tween(150))
                                audioManager.speakByKey(fruit.spokenLabel.get(language), fruit.audioKey)
                                interactionStep = 1
                                isAnimating = false
                            }
                        } else {
                            isAnimating = true
                            scope.launch {
                                audioManager.playFocusTick()
                                onNext()
                                isAnimating = false
                            }
                        }
                    }
                }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFFEAF7FF),
                                    Color(0xFFF7FCF2),
                                    Color(0xFFD6EFC7)
                                )
                            )
                        )
                ) {
                    // 底部绘本草坡衬底
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val hill = Path().apply {
                            moveTo(0f, size.height * 0.76f)
                            quadraticTo(
                                size.width * 0.45f,
                                size.height * 0.66f,
                                size.width,
                                size.height * 0.78f
                            )
                            lineTo(size.width, size.height)
                            lineTo(0f, size.height)
                            close()
                        }
                        drawPath(hill, color = Color(0xFFBBE3A8))
                    }

                    if (lookKind == IntroLookKind.FIRST_MEET || contrastOther == null) {
                        val dropT = fruitDrop.value
                        val flyT = basketFly.value

                        // 左侧可摇晃绘本大果树 + 飘落叶片
                        OrchardFruitTreeCanvas(
                            shakeDegrees = treeShake.value + canopySway * 0.5f,
                            leafFallProgress = dropT,
                            accentFruitColor = question.targetColor,
                            modifier = Modifier
                                .size(286.dp)
                                .align(Alignment.BottomStart)
                                .offset(x = 24.dp, y = (-6).dp)
                        )

                        // 右下角等待接果子的小熊 + 藤编果篮
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(end = 42.dp, bottom = 22.dp)
                                .graphicsLayer { translationY = bearHop.value }
                        ) {
                            StorybookWovenBasket(
                                ribbonColor = question.targetColor,
                                modifier = Modifier.size(84.dp)
                            )
                            LittleBearAvatar(
                                cheer = interactionStep >= 1,
                                modifier = Modifier.size(92.dp)
                            )
                        }

                        // 主角果子：从树冠位置 -> 中央聚光展示台 -> 飞入小熊果篮！
                        val startX = -152f
                        val startY = -54f
                        val showcaseX = 52f
                        val showcaseY = -18f
                        val basketX = 162f
                        val basketY = 68f

                        val curX = if (flyT <= 0.001f) {
                            startX + (showcaseX - startX) * dropT
                        } else {
                            showcaseX + (basketX - showcaseX) * flyT
                        }
                        val arcLift = if (flyT <= 0.001f) {
                            -58f * sin((dropT * Math.PI).toFloat())
                        } else {
                            -64f * sin((flyT * Math.PI).toFloat())
                        }
                        val curY = if (flyT <= 0.001f) {
                            startY + (showcaseY - startY) * dropT + arcLift
                        } else {
                            showcaseY + (basketY - showcaseY) * flyT + arcLift
                        }
                        val curScale = when {
                            flyT > 0.001f -> 1.22f - 0.65f * flyT
                            else -> 0.62f + 0.60f * dropT
                        }

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .offset {
                                    IntOffset(
                                        (curX * density).roundToInt(),
                                        (curY * density).roundToInt()
                                    )
                                }
                        ) {
                            if (dropT > 0.65f && flyT < 0.2f) {
                                RotatingSunburst(
                                    color = question.targetColor,
                                    modifier = Modifier.size(182.dp)
                                )
                                Box(
                                    modifier = Modifier
                                        .size(142.dp)
                                        .clip(CircleShape)
                                        .background(question.targetColor.copy(alpha = 0.22f))
                                        .border(4.dp, Color.White, CircleShape)
                                )
                            } else if (dropT < 0.1f) {
                                // 树上待摇落时的柔和呼吸光圈提示
                                Box(
                                    modifier = Modifier
                                        .size(96.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.38f))
                                        .border(3.dp, Color.White, CircleShape)
                                )
                            }

                            FloatingJoyBox(active = interactionStep == 0 && !perf.isLowPowerDevice) {
                                ColorOptionArtwork(
                                    option = fruit,
                                    modifier = Modifier
                                        .size(122.dp)
                                        .graphicsLayer {
                                            scaleX = curScale
                                            scaleY = curScale
                                        }
                                )
                            }
                        }
                    } else {
                        // 第二拍场景：果树横枝挂着两颗果子，按 OK 帮小熊把目标颜色果子摘进果篮！
                        val pickT = contrastReveal.value

                        // 顶部绘本树枝与绿叶
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(90.dp)
                                .align(Alignment.TopCenter)
                        ) {
                            drawLine(
                                color = Color(0xFF8B5E3C),
                                start = Offset(size.width * 0.08f, size.height * 0.36f),
                                end = Offset(size.width * 0.88f, size.height * 0.32f),
                                strokeWidth = 18f,
                                cap = StrokeCap.Round
                            )
                            drawLine(
                                color = Color(0xFF8B5E3C),
                                start = Offset(size.width * 0.30f, size.height * 0.35f),
                                end = Offset(size.width * 0.30f, size.height * 0.72f),
                                strokeWidth = 6f,
                                cap = StrokeCap.Round
                            )
                            if (pickT < 0.25f) {
                                drawLine(
                                    color = Color(0xFF8B5E3C),
                                    start = Offset(size.width * 0.62f, size.height * 0.34f),
                                    end = Offset(size.width * 0.62f, size.height * 0.72f),
                                    strokeWidth = 6f,
                                    cap = StrokeCap.Round
                                )
                            }
                            drawClaySphere(Offset(size.width * 0.18f, size.height * 0.28f), 22f, Color(0xFF6AB04C))
                            drawClaySphere(Offset(size.width * 0.46f, size.height * 0.24f), 20f, Color(0xFF78C257))
                            drawClaySphere(Offset(size.width * 0.76f, size.height * 0.26f), 22f, Color(0xFF6AB04C))
                        }

                        // 左枝异色果：按 OK 后轻轻变淡并浮现 ✕ 圆章
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .offset(x = 166.dp, y = 52.dp)
                                .size(118.dp)
                        ) {
                            ColorOptionArtwork(
                                option = contrastOther,
                                modifier = Modifier
                                    .size(98.dp)
                                    .graphicsLayer {
                                        alpha = 1f - 0.58f * pickT
                                        scaleX = 1f - 0.14f * pickT
                                        scaleY = 1f - 0.14f * pickT
                                    }
                            )
                            if (pickT > 0.4f) {
                                ContrastMarkCircle(
                                    isCheck = false,
                                    bgColor = TextWarmMuted.copy(alpha = 0.75f),
                                    modifier = Modifier
                                        .size(32.dp)
                                        .align(Alignment.BottomEnd)
                                )
                            }
                        }

                        // 右下角等待接果子的小熊与目标色果篮
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(end = 56.dp, bottom = 18.dp)
                                .graphicsLayer { translationY = bearHop.value }
                        ) {
                            StorybookWovenBasket(
                                ribbonColor = question.targetColor,
                                modifier = Modifier.size(88.dp)
                            )
                            LittleBearAvatar(
                                cheer = pickT > 0.5f,
                                modifier = Modifier.size(90.dp)
                            )
                        }

                        // 右枝主角果：按 OK 后从树枝脱落飞向小熊果篮上方聚光展示 + ✓ 圆章
                        val branchX = 412f
                        val branchY = 50f
                        val landedX = 436f
                        val landedY = 136f
                        val heroX = branchX + (landedX - branchX) * pickT
                        val heroY = branchY + (landedY - branchY) * pickT - 34f * sin((pickT * Math.PI).toFloat())

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .offset {
                                    IntOffset(
                                        (heroX * density).roundToInt(),
                                        (heroY * density).roundToInt()
                                    )
                                }
                                .size(136.dp)
                        ) {
                            if (pickT > 0.4f) {
                                RotatingSunburst(
                                    color = question.targetColor,
                                    modifier = Modifier.size(148.dp)
                                )
                            }
                            FloatingJoyBox(active = !perf.isLowPowerDevice) {
                                ColorOptionArtwork(
                                    option = fruit,
                                    modifier = Modifier
                                        .size(114.dp)
                                        .graphicsLayer {
                                            scaleX = 1f + 0.14f * pickT
                                            scaleY = 1f + 0.14f * pickT
                                        }
                                )
                            }
                            if (pickT > 0.5f) {
                                ContrastMarkCircle(
                                    isCheck = true,
                                    bgColor = question.targetColor,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .align(Alignment.BottomEnd)
                                )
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
 * 立体绘本大果树插画（支持摇树摆动与落叶动画）
 */
@Composable
private fun OrchardFruitTreeCanvas(
    shakeDegrees: Float,
    leafFallProgress: Float,
    accentFruitColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // 树底草地投影
        drawOval(
            color = Color(0xFF4A7856).copy(alpha = 0.18f),
            topLeft = Offset(w * 0.22f, h * 0.88f),
            size = Size(w * 0.56f, h * 0.08f)
        )

        rotate(degrees = shakeDegrees, pivot = Offset(w * 0.50f, h * 0.90f)) {
            // 温暖木纹树干
            val trunkPath = Path().apply {
                moveTo(w * 0.42f, h * 0.91f)
                quadraticTo(w * 0.45f, h * 0.66f, w * 0.44f, h * 0.46f)
                lineTo(w * 0.56f, h * 0.46f)
                quadraticTo(w * 0.55f, h * 0.66f, w * 0.58f, h * 0.91f)
                close()
            }
            drawPath(
                path = trunkPath,
                brush = Brush.horizontalGradient(
                    colors = listOf(Color(0xFFC48F61), Color(0xFF8D5B38))
                )
            )

            // 蓬松多层粘土树冠
            val foliageMain = Color(0xFF68B85D)
            val foliageLight = Color(0xFF82CF72)
            val foliageDeep = Color(0xFF529E49)
            drawClaySphere(Offset(w * 0.31f, h * 0.44f), w * 0.22f, foliageDeep)
            drawClaySphere(Offset(w * 0.69f, h * 0.45f), w * 0.21f, foliageDeep)
            drawClaySphere(Offset(w * 0.50f, h * 0.28f), w * 0.26f, foliageLight)
            drawClaySphere(Offset(w * 0.48f, h * 0.43f), w * 0.24f, foliageMain)

            // 树冠里若隐若现的小果子点缀
            drawClaySphere(Offset(w * 0.28f, h * 0.40f), w * 0.045f, accentFruitColor.copy(alpha = 0.85f))
            drawClaySphere(Offset(w * 0.68f, h * 0.36f), w * 0.040f, accentFruitColor.copy(alpha = 0.80f))
        }

        // 摇树时飘落的绘本小绿叶
        if (leafFallProgress in 0.02f..0.98f) {
            val leaves = listOf(
                Triple(0.28f, 0.48f, -25f),
                Triple(0.64f, 0.44f, 32f),
                Triple(0.45f, 0.52f, -15f)
            )
            leaves.forEachIndexed { idx, (sx, sy, rot) ->
                val swayX = sin((leafFallProgress * 5f + idx) * 1.4f) * w * 0.06f
                val lx = w * sx + swayX
                val ly = h * sy + leafFallProgress * h * 0.36f
                rotate(degrees = rot + leafFallProgress * 55f, pivot = Offset(lx, ly)) {
                    drawOval(
                        color = Color(0xFF74C365).copy(alpha = 1f - leafFallProgress * 0.7f),
                        topLeft = Offset(lx - 9f, ly - 5f),
                        size = Size(18f, 10f)
                    )
                }
            }
        }
    }
}

/**
 * 真实的绘本藤编果篮（梯形编织篮身 + 宽厚木色篮沿 + 前置彩色徽章），彻底取代原先易看成锁头的简笔画。
 */
@Composable
private fun StorybookWovenBasket(
    ribbonColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        drawWovenBasket(ribbonColor)
    }
}

private fun DrawScope.drawWovenBasket(ribbonColor: Color) {
    val w = size.width
    val h = size.height
    val wickerLight = Color(0xFFE6B57E)
    val wickerDark = Color(0xFFB57C46)
    val rimColor = Color(0xFFD49A5E)

    // 篮底柔和投影
    drawOval(
        color = Color(0xFF3E2A19).copy(alpha = 0.16f),
        topLeft = Offset(w * 0.16f, h * 0.88f),
        size = Size(w * 0.68f, h * 0.10f)
    )

    // 梯形藤编篮身（上宽下窄，绝不像挂锁）
    val body = Path().apply {
        moveTo(w * 0.10f, h * 0.42f)
        lineTo(w * 0.90f, h * 0.42f)
        lineTo(w * 0.77f, h * 0.88f)
        quadraticTo(w * 0.50f, h * 0.94f, w * 0.23f, h * 0.88f)
        close()
    }
    drawPath(
        path = body,
        brush = Brush.verticalGradient(
            colors = listOf(wickerLight, wickerDark),
            startY = h * 0.42f,
            endY = h * 0.92f
        )
    )

    // 藤编纹理横条
    drawLine(
        color = wickerDark.copy(alpha = 0.55f),
        start = Offset(w * 0.16f, h * 0.58f),
        end = Offset(w * 0.84f, h * 0.58f),
        strokeWidth = 2.6f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = wickerDark.copy(alpha = 0.55f),
        start = Offset(w * 0.20f, h * 0.74f),
        end = Offset(w * 0.80f, h * 0.74f),
        strokeWidth = 2.6f,
        cap = StrokeCap.Round
    )

    // 宽厚圆润木色篮口边缘
    drawRoundRect(
        color = rimColor,
        topLeft = Offset(w * 0.06f, h * 0.33f),
        size = Size(w * 0.88f, h * 0.14f),
        cornerRadius = CornerRadius(h * 0.07f, h * 0.07f)
    )
    drawRoundRect(
        color = lerp(rimColor, Color.White, 0.28f),
        topLeft = Offset(w * 0.10f, h * 0.35f),
        size = Size(w * 0.80f, h * 0.05f),
        cornerRadius = CornerRadius(h * 0.03f, h * 0.03f)
    )

    // 篮身正中央镶嵌大号立体目标色圆章（提示装什么颜色的果子）
    val badgeCenter = Offset(w * 0.50f, h * 0.66f)
    val badgeR = w * 0.19f
    drawCircle(color = Color.White, radius = badgeR + 3.5f, center = badgeCenter)
    drawClaySphere(center = badgeCenter, radius = badgeR, baseColor = ribbonColor)
}

@Composable
private fun ContrastMarkCircle(
    isCheck: Boolean,
    bgColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val c = Offset(size.width / 2f, size.height / 2f)
        val r = size.minDimension * 0.44f
        drawCircle(color = Color.White, radius = r + 3.5f, center = c)
        drawCircle(color = bgColor, radius = r, center = c)
        if (isCheck) {
            val check = Path().apply {
                moveTo(size.width * 0.29f, size.height * 0.52f)
                lineTo(size.width * 0.45f, size.height * 0.68f)
                lineTo(size.width * 0.72f, size.height * 0.35f)
            }
            drawPath(
                path = check,
                color = Color.White,
                style = Stroke(width = 4.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        } else {
            drawLine(
                color = Color.White,
                start = Offset(size.width * 0.34f, size.height * 0.34f),
                end = Offset(size.width * 0.66f, size.height * 0.66f),
                strokeWidth = 4f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color.White,
                start = Offset(size.width * 0.66f, size.height * 0.34f),
                end = Offset(size.width * 0.34f, size.height * 0.66f),
                strokeWidth = 4f,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun OptionCardsRow(
    question: ColorQuestion,
    language: AppLanguage,
    scaffold: PracticeScaffold,
    showRescueGuide: Boolean,
    celebratingOptionId: String?,
    wrongShakeOptionId: String?,
    wrongTriedIds: Set<String>,
    isInputLocked: Boolean,
    onOptionFocused: (ColorOption) -> Unit,
    onOptionSelected: (ColorOption) -> Unit
) {
    val firstFocusRequester = remember { FocusRequester() }
    var suppressInitialFocusSpeech by remember { mutableStateOf(true) }
    var isInitialFocusReady by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(120L)
        isInitialFocusReady = true
        runCatching { firstFocusRequester.requestFocus() }
    }

    VoiceChoiceGroup(enabled = !isInputLocked && celebratingOptionId == null) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        question.options.forEachIndexed { index, option ->
            val cardModifier = if (index == 0) {
                Modifier.focusRequester(firstFocusRequester)
            } else {
                Modifier
            }
            val isTarget = option.id == question.correctOptionId
            val guideStyle = when {
                !isTarget -> GuideBadgeStyle.NONE
                scaffold == PracticeScaffold.FULL_GUIDE || showRescueGuide -> GuideBadgeStyle.FULL_BOUNCE
                scaffold == PracticeScaffold.FADING_GUIDE -> GuideBadgeStyle.SOFT_DOT
                else -> GuideBadgeStyle.NONE
            }
            val dimDistractor = !isTarget && (
                scaffold == PracticeScaffold.FULL_GUIDE ||
                    option.id in wrongTriedIds ||
                    (celebratingOptionId != null && celebratingOptionId != option.id)
                )

            FruitToyCard(
                option = option,
                accentColor = question.targetColor,
                guideStyle = guideStyle,
                isCelebrating = celebratingOptionId == option.id,
                dimmed = dimDistractor,
                isShaking = wrongShakeOptionId == option.id,
                voiceAliases = option.spokenLabel.voiceAliases(language) +
                    option.itemName.voiceAliases(language) +
                    option.colorName.voiceAliases(language),
                modifier = cardModifier,
                onFocused = {
                    if (index == 0 && suppressInitialFocusSpeech) {
                        suppressInitialFocusSpeech = false
                    } else if (isInitialFocusReady) {
                        suppressInitialFocusSpeech = false
                        if (!isInputLocked) onOptionFocused(option)
                    }
                },
                onSelected = { if (isInitialFocusReady && !isInputLocked) onOptionSelected(option) }
            )
        }
    }
    }
}

@Composable
private fun FruitToyCard(
    option: ColorOption,
    accentColor: Color,
    guideStyle: GuideBadgeStyle,
    isCelebrating: Boolean,
    dimmed: Boolean,
    isShaking: Boolean,
    modifier: Modifier = Modifier,
    voiceAliases: List<String> = emptyList(),
    onFocused: () -> Unit,
    onSelected: () -> Unit
) {
    var isCardFocused by remember { mutableStateOf(false) }
    val shakeOffset = remember { Animatable(0f) }
    val celebrateHop = remember { Animatable(0f) }

    LaunchedEffect(isShaking) {
        if (isShaking) {
            listOf(-18f, 18f, -12f, 12f, 0f).forEach { target ->
                shakeOffset.animateTo(target, animationSpec = tween(72))
            }
        }
    }

    LaunchedEffect(isCelebrating) {
        if (isCelebrating) {
            celebrateHop.animateTo(-26f, tween(160))
            celebrateHop.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
        } else {
            celebrateHop.snapTo(0f)
        }
    }

    val contentAlpha by animateFloatAsState(
        targetValue = if (dimmed) 0.46f else 1f,
        animationSpec = tween(220),
        label = "card_dim_alpha"
    )

    val ringColor = when {
        isCelebrating -> StarGold
        guideStyle == GuideBadgeStyle.FULL_BOUNCE -> accentColor.copy(alpha = 0.88f)
        else -> null
    }

    val pointerMode = when {
        isCelebrating -> GuidedPointerMode.CELEBRATE
        guideStyle == GuideBadgeStyle.FULL_BOUNCE -> GuidedPointerMode.FULL_BOUNCE
        guideStyle == GuideBadgeStyle.SOFT_DOT -> GuidedPointerMode.SOFT_DOT
        else -> GuidedPointerMode.NONE
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        GuidedCardPointer(
            mode = pointerMode,
            accentColor = accentColor,
            isCardFocused = isCardFocused
        )

        ToyFocusCard(
            modifier = modifier
                .width(196.dp)
                .height(194.dp)
                .offset { IntOffset(shakeOffset.value.roundToInt(), celebrateHop.value.roundToInt()) },
            baseColor = if (isCelebrating) Color(0xFFFFF8DC) else CreamCard,
            depthColor = if (isCelebrating) FocusRingGold else CreamBorder,
            cornerRadius = 34.dp,
            focusedScale = 1.11f,
            selectedRingColor = ringColor,
            voiceAliases = voiceAliases,
            onFocusStateChanged = { isCardFocused = it },
            onFocused = onFocused,
            onSelected = onSelected
        ) { isFocused ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp)
                    .graphicsLayer {
                        alpha = if (isFocused && dimmed) 0.78f else contentAlpha
                    },
                contentAlignment = Alignment.Center
            ) {
                ColorOptionArtwork(
                    option = option,
                    modifier = Modifier.size(138.dp)
                )
            }
        }
    }
}

@Composable
private fun ColorOptionArtwork(
    option: ColorOption,
    modifier: Modifier = Modifier
) {
    if (!option.imageToken.isNullOrBlank()) {
        ExternalBitmapArtwork(
            tokenOrPath = option.imageToken,
            modifier = modifier,
            fallback = {
                CuteFruitIllustration(
                    fruitType = option.fruitType,
                    color = option.color,
                    modifier = modifier
                )
            }
        )
    } else {
        CuteFruitIllustration(
            fruitType = option.fruitType,
            color = option.color,
            modifier = modifier
        )
    }
}
