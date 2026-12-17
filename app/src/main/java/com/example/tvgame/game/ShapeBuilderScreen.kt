package com.example.tvgame.game

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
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
import com.example.tvgame.ui.theme.OutlineWarm
import com.example.tvgame.ui.theme.StarGold
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random
import com.example.tvgame.ui.components.drawClayRoundBlock
import com.example.tvgame.ui.components.drawProportionalCuteFace

enum class BasicShapeKind(
    val color: Color,
    val spokenLabel: LocalizedText
) {
    CIRCLE(
        color = Color(0xFFFF7A59),
        spokenLabel = LocalizedText("圆溜溜的圆形", "Round Circle", "まる", "동그라미")
    ),
    SQUARE(
        color = Color(0xFF4CA8E0),
        spokenLabel = LocalizedText("四四方方的正方形", "Four-cornered Square", "しかく", "네모")
    ),
    TRIANGLE(
        color = Color(0xFF59B872),
        spokenLabel = LocalizedText("尖尖角的三角形", "Pointy Triangle", "さんかく", "세모")
    )
}

enum class ShapeLifeItem {
    PURE_CIRCLE,
    PURE_SQUARE,
    PURE_TRIANGLE,
    LIFE_DONUT_RING,
    LIFE_CLOCK_CIRCLE,
    LIFE_BISCUIT_SQUARE,
    LIFE_WINDOW_SQUARE,
    LIFE_WATERMELON_SLICE,
    LIFE_PIZZA_TRIANGLE
}

internal data class ShapeCardOption(
    val id: String,
    val shape: BasicShapeKind,
    val art: ShapeLifeItem,
    val spokenName: LocalizedText,
    val audioKey: String = "shape_opt_$id"
)

internal data class ShapeRoundSpec(
    val id: String,
    val isGuided: Boolean,
    val targetShape: BasicShapeKind,
    val promptTitle: LocalizedText,
    val spokenPrompt: LocalizedText,
    val options: List<ShapeCardOption>,
    val correctId: String,
    val promptRawKey: String = "shape_${id}_prompt"
)

/**
 * 3 岁核心引擎 `SHAPE_BUILDER`（圆、方、三角森林修理铺交互剧场）：
 * - 支持纯几何积木 + 多组生活原型（甜甜圈/闹钟、饼干/花格窗、西瓜片/披萨块）按 `sessionSeed` 随机组合抽题。
 */
@Composable
fun ShapeBuilderScreen(
    language: AppLanguage,
    audioManager: KidsAudioManager,
    focusShape: BasicShapeKind,
    levelTitle: LocalizedText,
    onLevelCompleted: (stars: Int) -> Unit,
    onBackToHome: () -> Unit,
    mixAllShapes: Boolean = false
) {
    val dailyCtx = LocalDailySessionContext.current
    val isQuickReview = dailyCtx?.quickReview == true
    val strings = AppStringsProvider.get(language)
    var sessionSeed by remember(focusShape, mixAllShapes) { mutableIntStateOf(Random.nextInt()) }
    val rounds = remember(focusShape, mixAllShapes, isQuickReview, sessionSeed) {
        buildShapeRounds(focusShape, seed = sessionSeed, isQuickReview = isQuickReview, mixAllShapes = mixAllShapes)
    }
    val totalStars = remember(rounds) { rounds.count { !it.isGuided }.coerceAtLeast(1) }
    val scope = rememberCoroutineScope()

    var inIntro by remember(isQuickReview, focusShape) {
        mutableStateOf(!isQuickReview)
    }
    var roundIndex by remember(focusShape, isQuickReview, sessionSeed) { mutableIntStateOf(0) }
    var earnedStars by remember(focusShape, sessionSeed) { mutableIntStateOf(0) }
    var isComplete by remember(focusShape, sessionSeed) { mutableStateOf(false) }
    var isTransitioning by remember { mutableStateOf(false) }
    var celebratingId by remember { mutableStateOf<String?>(null) }
    var wrongShakeId by remember { mutableStateOf<String?>(null) }
    var wrongAttempts by remember { mutableIntStateOf(0) }

    val currentRound = rounds[roundIndex.coerceIn(0, rounds.lastIndex)]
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
            accentColor = focusShape.color,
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
                sticker = StickerId.SHAPE_CARPENTER,
                earnedStars = totalStars,
                accentColor = focusShape.color,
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
            InteractiveShapeRepairStage(
                language = language,
                audioManager = audioManager,
                focusShape = focusShape,
                topTitle = levelTitle.get(language),
                earnedStars = earnedStars,
                totalStars = totalStars,
                stageBadge = stageStrip,
                isInputLocked = isTransitioning,
                onFinishedIntro = { inIntro = false }
            )
        } else {
            val firstFocus = remember(roundIndex, sessionSeed) { FocusRequester() }
            var suppressFirstVoice by remember(roundIndex, sessionSeed) { mutableStateOf(true) }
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
                    accentColor = focusShape.color,
                    earnedStars = earnedStars,
                    totalStars = totalStars,
                    centerContent = stageStrip
                )

                MascotPromptBubble(
                    title = currentRound.promptTitle.get(language),
                    subtitle = null,
                    accentColor = focusShape.color,
                    leadingContent = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LittleBearAvatar(
                                cheer = celebratingId != null,
                                modifier = Modifier.size(52.dp)
                            )
                            ShapeOutlineSocketBadge(
                                shape = currentRound.targetShape,
                                filled = celebratingId != null,
                                modifier = Modifier.size(50.dp)
                            )
                        }
                    }
                )

                key(sessionSeed, roundIndex, currentRound.id) {
                    VoiceChoiceGroup(enabled = !isTransitioning && celebratingId == null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        currentRound.options.forEachIndexed { idx, opt ->
                            val isTarget = opt.id == currentRound.correctId
                            val isCelebrating = celebratingId == opt.id
                            val isShaking = wrongShakeId == opt.id
                            var isFocused by remember { mutableStateOf(false) }

                            val shakeX = remember { Animatable(0f) }
                            val hopY = remember { Animatable(0f) }
                            val dimmed = !isTarget && (currentRound.isGuided || celebratingId != null)
                            val alphaAnim by animateFloatAsState(
                                targetValue = if (dimmed) 0.45f else 1f,
                                animationSpec = tween(220),
                                label = "shape_dim"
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
                                    accentColor = focusShape.color,
                                    isCardFocused = isFocused
                                )

                                ToyFocusCard(
                                    modifier = (if (idx == 0) Modifier.focusRequester(firstFocus) else Modifier)
                                        .width(202.dp)
                                        .height(196.dp)
                                        .offset { IntOffset(shakeX.value.roundToInt(), hopY.value.roundToInt()) },
                                    baseColor = if (isCelebrating) Color(0xFFFFF8DC) else CreamCard,
                                    depthColor = if (isCelebrating) FocusRingGold else CreamBorder,
                                    cornerRadius = 34.dp,
                                    focusedScale = 1.10f,
                                    selectedRingColor = when {
                                        isCelebrating -> StarGold
                                        pointerMode == GuidedPointerMode.FULL_BOUNCE -> focusShape.color
                                        else -> null
                                    },
                                    voiceAliases = opt.spokenName.voiceAliases(language),
                                    onFocusStateChanged = { isFocused = it },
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
                                            celebratingId = opt.id
                                            audioManager.playSuccessChime()
                                            if (!currentRound.isGuided) {
                                                earnedStars = (earnedStars + 1).coerceAtMost(totalStars)
                                            }
                                            audioManager.speakEncouragement(language)
                                            scope.launch {
                                                audioManager.awaitVoiceAndToddlerBuffer()
                                                if (roundIndex + 1 < rounds.size) {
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
                                            val retry = LocalizedText(
                                                "看看边缘的形状，我们要找的是${currentRound.targetShape.spokenLabel.get(language)}哦！",
                                                "Look at the shape! Let's find the ${currentRound.targetShape.spokenLabel.get(language)}!"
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
                                                modifier = Modifier.size(164.dp)
                                            )
                                        }
                                        ShapeItemCanvas(
                                            item = opt.art,
                                            modifier = Modifier.size(138.dp)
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
private fun InteractiveShapeRepairStage(
    language: AppLanguage,
    audioManager: KidsAudioManager,
    focusShape: BasicShapeKind,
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
    val fitProgress = remember { Animatable(0f) }
    val celebrateMove = remember { Animatable(0f) }

    val inviteVoice = remember(focusShape, language) {
        when (focusShape) {
            BasicShapeKind.CIRCLE -> LocalizedText(
                "小熊的木推车少了一个圆轮子，走不动啦！按一下确认键，装上圆溜溜的轮子吧！",
                "Bear's wagon is missing a round wheel! Press OK to snap on the round circle wheel!"
            )
            BasicShapeKind.SQUARE -> LocalizedText(
                "森林小木屋少了一扇四四方方的窗户！按一下确认键，把正方形窗户装上去吧！",
                "The cabin needs a four-cornered square window! Press OK to fit the square in!"
            )
            BasicShapeKind.TRIANGLE -> LocalizedText(
                "小鸟木屋还没有屋顶呢！按一下确认键，盖上尖尖角的三角形屋顶吧！",
                "The birdhouse needs its pointy roof! Press OK to place the triangle roof!"
            )
        }.get(language)
    }

    val revealVoice = remember(focusShape, language) {
        when (focusShape) {
            BasicShapeKind.CIRCLE -> LocalizedText(
                "咔嗒装好啦！没有棱角圆溜溜，圆轮子咕噜噜转起来咯！再按确认键试试看！",
                "Click! Round and smooth—the circle wheel rolls right along! Press OK!"
            )
            BasicShapeKind.SQUARE -> LocalizedText(
                "严丝合缝！四条直边四个角，这就是正方形窗户！再按确认键继续吧！",
                "Perfect fit! Four straight sides and four corners—a square! Press OK!"
            )
            BasicShapeKind.TRIANGLE -> LocalizedText(
                "盖好啦！三条边、三个尖尖角，这就是三角形屋顶！再按确认键继续吧！",
                "Hooray! Three sides and three pointy corners—a triangle! Press OK!"
            )
        }.get(language)
    }

    val inviteRawKey = remember(focusShape) {
        when (focusShape) {
            BasicShapeKind.CIRCLE -> "shape_circle_intro"
            BasicShapeKind.SQUARE -> "shape_square_intro"
            BasicShapeKind.TRIANGLE -> "shape_triangle_intro"
        }
    }
    val revealRawKey = remember(focusShape) {
        when (focusShape) {
            BasicShapeKind.CIRCLE -> "shape_circle_reveal"
            BasicShapeKind.SQUARE -> "shape_square_reveal"
            BasicShapeKind.TRIANGLE -> "shape_triangle_reveal"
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
            accentColor = focusShape.color,
            earnedStars = earnedStars,
            totalStars = totalStars,
            centerContent = stageBadge
        )

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            GuidedCardPointer(
                mode = if (step == 0) GuidedPointerMode.FULL_BOUNCE else GuidedPointerMode.CELEBRATE,
                accentColor = focusShape.color,
                isCardFocused = false
            )

            ToyFocusCard(
                modifier = Modifier
                    .focusRequester(stageFocus)
                    .width(756.dp)
                    .height(314.dp),
                baseColor = Color(0xFFFFFAF0),
                depthColor = focusShape.color.copy(alpha = 0.55f),
                cornerRadius = 38.dp,
                focusedScale = 1.03f,
                selectedRingColor = focusShape.color,
                onSelected = {
                    if (isInputLocked || isAnimating) return@ToyFocusCard
                    if (step == 0) {
                        isAnimating = true
                        scope.launch {
                            audioManager.playFocusTick()
                            fitProgress.animateTo(
                                targetValue = 1f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            )
                            audioManager.playSuccessChime()
                            audioManager.speakByKey(revealVoice, revealRawKey)
                            celebrateMove.animateTo(1f, tween(520, easing = FastOutSlowInEasing))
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
                                colors = listOf(Color(0xFFEAF6FF), Color(0xFFFFFBF2), Color(0xFFD5EFC4))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    val fitT = fitProgress.value
                    val celT = celebrateMove.value
                    if (fitT > 0.7f) {
                        RotatingSunburst(
                            color = StarGold,
                            modifier = Modifier.size(230.dp)
                        )
                    }

                    Canvas(
                        modifier = Modifier
                            .width(620.dp)
                            .height(250.dp)
                    ) {
                        val w = size.width
                        val h = size.height
                        val dash = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)

                        when (focusShape) {
                            BasicShapeKind.CIRCLE -> {
                                val rollX = celT * 46f
                                drawRoundRect(
                                    color = Color(0xFFE85D56),
                                    topLeft = Offset(w * 0.20f + rollX, h * 0.34f),
                                    size = Size(w * 0.38f, h * 0.32f),
                                    cornerRadius = CornerRadius(24f, 24f)
                                )
                                val leftWheel = Offset(w * 0.28f + rollX, h * 0.70f)
                                drawClaySphere(leftWheel, h * 0.16f, BasicShapeKind.CIRCLE.color)
                                drawCircle(Color.White, radius = h * 0.05f, center = leftWheel)

                                val targetCenter = Offset(w * 0.50f + rollX, h * 0.70f)
                                drawCircle(
                                    color = BasicShapeKind.CIRCLE.color.copy(alpha = 0.55f),
                                    radius = h * 0.16f,
                                    center = targetCenter,
                                    style = Stroke(width = 5f, pathEffect = dash)
                                )

                                val startCenter = Offset(w * 0.80f, h * 0.36f)
                                val curX = startCenter.x + (targetCenter.x - startCenter.x) * fitT
                                val curY = startCenter.y + (targetCenter.y - startCenter.y) * fitT -
                                    36f * sin((fitT * Math.PI).toFloat())
                                drawClaySphere(Offset(curX, curY), h * 0.16f, BasicShapeKind.CIRCLE.color)
                                drawCircle(Color.White, radius = h * 0.05f, center = Offset(curX, curY))
                            }

                            BasicShapeKind.SQUARE -> {
                                drawRoundRect(
                                    color = Color(0xFFD9A066),
                                    topLeft = Offset(w * 0.20f, h * 0.32f),
                                    size = Size(w * 0.38f, h * 0.56f),
                                    cornerRadius = CornerRadius(16f, 16f)
                                )
                                val roof = Path().apply {
                                    moveTo(w * 0.39f, h * 0.08f)
                                    lineTo(w * 0.15f, h * 0.36f)
                                    lineTo(w * 0.63f, h * 0.36f)
                                    close()
                                }
                                drawPath(roof, Color(0xFFB85D43))

                                val winSize = h * 0.32f
                                val targetTopLeft = Offset(w * 0.39f - winSize / 2f, h * 0.44f)
                                drawRoundRect(
                                    color = Color(0xFF6B4423),
                                    topLeft = targetTopLeft,
                                    size = Size(winSize, winSize),
                                    cornerRadius = CornerRadius(8f, 8f),
                                    style = Stroke(width = 5f, pathEffect = dash)
                                )

                                val startTopLeft = Offset(w * 0.74f, h * 0.34f)
                                val curX = startTopLeft.x + (targetTopLeft.x - startTopLeft.x) * fitT
                                val curY = startTopLeft.y + (targetTopLeft.y - startTopLeft.y) * fitT -
                                    32f * sin((fitT * Math.PI).toFloat())
                                val sqColor = if (celT > 0.3f) Color(0xFFFFD166) else BasicShapeKind.SQUARE.color
                                drawRoundRect(
                                    color = sqColor,
                                    topLeft = Offset(curX, curY),
                                    size = Size(winSize, winSize),
                                    cornerRadius = CornerRadius(8f, 8f)
                                )
                                drawRoundRect(
                                    color = Color.White,
                                    topLeft = Offset(curX, curY),
                                    size = Size(winSize, winSize),
                                    cornerRadius = CornerRadius(8f, 8f),
                                    style = Stroke(width = 5f)
                                )
                            }

                            BasicShapeKind.TRIANGLE -> {
                                drawRoundRect(
                                    color = Color(0xFFE6B87D),
                                    topLeft = Offset(w * 0.24f, h * 0.46f),
                                    size = Size(w * 0.30f, h * 0.42f),
                                    cornerRadius = CornerRadius(14f, 14f)
                                )
                                drawCircle(Color(0xFF6B4423), radius = h * 0.09f, center = Offset(w * 0.39f, h * 0.66f))

                                val targetApex = Offset(w * 0.39f, h * 0.12f)
                                val triW = w * 0.36f
                                val triH = h * 0.36f
                                val slotTri = Path().apply {
                                    moveTo(targetApex.x, targetApex.y)
                                    lineTo(targetApex.x - triW / 2f, targetApex.y + triH)
                                    lineTo(targetApex.x + triW / 2f, targetApex.y + triH)
                                    close()
                                }
                                drawPath(
                                    slotTri,
                                    color = BasicShapeKind.TRIANGLE.color.copy(alpha = 0.6f),
                                    style = Stroke(width = 5f, pathEffect = dash, join = StrokeJoin.Round)
                                )

                                val startApex = Offset(w * 0.78f, h * 0.28f)
                                val curX = startApex.x + (targetApex.x - startApex.x) * fitT
                                val curY = startApex.y + (targetApex.y - startApex.y) * fitT -
                                    28f * sin((fitT * Math.PI).toFloat())
                                val movingTri = Path().apply {
                                    moveTo(curX, curY)
                                    lineTo(curX - triW / 2f, curY + triH)
                                    lineTo(curX + triW / 2f, curY + triH)
                                    close()
                                }
                                drawPath(movingTri, color = BasicShapeKind.TRIANGLE.color)
                                drawPath(movingTri, color = Color.White, style = Stroke(width = 4f, join = StrokeJoin.Round))
                            }
                        }
                    }

                    LittleBearAvatar(
                        cheer = step >= 1,
                        modifier = Modifier
                            .size(84.dp)
                            .align(Alignment.BottomStart)
                            .padding(start = 24.dp, bottom = 14.dp)
                    )
                }
            }
        }

        RemoteGuideBar(hints = listOf("● OK", "▲ 🔊", "↩"))
    }
}

@Composable
private fun ShapeOutlineSocketBadge(
    shape: BasicShapeKind,
    filled: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeW = (w * 0.08f).coerceAtLeast(2f)
        val style = if (filled) {
            null
        } else {
            Stroke(
                width = strokeW,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(w * 0.16f, w * 0.11f), 0f),
                join = StrokeJoin.Round
            )
        }
        when (shape) {
            BasicShapeKind.CIRCLE -> {
                if (style == null) {
                    drawClaySphere(Offset(w * 0.5f, h * 0.5f), w * 0.40f, shape.color)
                } else {
                    drawCircle(shape.color, radius = w * 0.40f, center = Offset(w * 0.5f, h * 0.5f), style = style)
                }
            }
            BasicShapeKind.SQUARE -> {
                val cr = CornerRadius(w * 0.14f, w * 0.14f)
                if (style == null) {
                    drawClayRoundBlock(Offset(w * 0.14f, h * 0.14f), Size(w * 0.72f, h * 0.72f), shape.color, w * 0.14f)
                } else {
                    drawRoundRect(shape.color, Offset(w * 0.14f, h * 0.14f), Size(w * 0.72f, h * 0.72f), cr, style = style)
                }
            }
            BasicShapeKind.TRIANGLE -> {
                val p = Path().apply {
                    moveTo(w * 0.50f, h * 0.12f)
                    lineTo(w * 0.12f, h * 0.86f)
                    lineTo(w * 0.88f, h * 0.86f)
                    close()
                }
                if (style == null) drawPath(p, shape.color) else drawPath(p, shape.color, style = style)
            }
        }
    }
}

@Composable
fun ShapeItemCanvas(
    item: ShapeLifeItem,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawPictureBookGroundShadow(w * 0.5f, h * 0.90f, w * 0.56f, h * 0.09f, alpha = 0.17f)
        when (item) {
            ShapeLifeItem.PURE_CIRCLE -> {
                drawClaySphere(Offset(w * 0.50f, h * 0.51f), w * 0.36f, BasicShapeKind.CIRCLE.color)
                drawProportionalCuteFace(
                    center = Offset(w * 0.50f, h * 0.53f),
                    radius = w * 0.13f,
                    eyeColor = Color.White
                )
            }

            ShapeLifeItem.PURE_SQUARE -> {
                drawClayRoundBlock(
                    topLeft = Offset(w * 0.16f, h * 0.17f),
                    blockSize = Size(w * 0.68f, h * 0.69f),
                    baseColor = BasicShapeKind.SQUARE.color,
                    cornerRadius = w * 0.11f,
                    depthRatio = 0.09f
                )
                drawProportionalCuteFace(
                    center = Offset(w * 0.50f, h * 0.51f),
                    radius = w * 0.13f,
                    eyeColor = Color.White
                )
            }

            ShapeLifeItem.PURE_TRIANGLE -> {
                val shadowTri = Path().apply {
                    moveTo(w * 0.50f, h * 0.17f)
                    lineTo(w * 0.13f, h * 0.85f)
                    lineTo(w * 0.87f, h * 0.85f)
                    close()
                }
                drawPath(shadowTri, Color(0xFF337A47))
                val tri = Path().apply {
                    moveTo(w * 0.50f, h * 0.13f)
                    lineTo(w * 0.14f, h * 0.81f)
                    lineTo(w * 0.86f, h * 0.81f)
                    close()
                }
                drawPath(
                    tri,
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFF8BE8A0), BasicShapeKind.TRIANGLE.color, Color(0xFF3E9454)),
                        start = Offset(w * 0.26f, h * 0.18f),
                        end = Offset(w * 0.74f, h * 0.82f)
                    )
                )
                drawPath(
                    tri,
                    color = Color.White.copy(alpha = 0.55f),
                    style = Stroke(width = (w * 0.026f).coerceAtLeast(1.2f), join = StrokeJoin.Round, cap = StrokeCap.Round)
                )
                drawProportionalCuteFace(
                    center = Offset(w * 0.50f, h * 0.60f),
                    radius = w * 0.11f,
                    eyeColor = Color.White
                )
            }

            ShapeLifeItem.LIFE_DONUT_RING -> {
                val center = Offset(w * 0.50f, h * 0.52f)
                drawClaySphere(center, w * 0.37f, Color(0xFFE9AF5B))
                drawClaySphere(center - Offset(0f, h * 0.015f), w * 0.335f, Color(0xFFFF85A9))
                drawCircle(Color(0xFFC88B3A), radius = w * 0.145f, center = center)
                drawCircle(CreamCard, radius = w * 0.125f, center = center + Offset(0f, h * 0.01f))
                val spW = (w * 0.032f).coerceAtLeast(1.3f)
                drawLine(Color(0xFFFFE066), Offset(w * 0.33f, h * 0.35f), Offset(w * 0.38f, h * 0.38f), spW, StrokeCap.Round)
                drawLine(Color(0xFF4CC9F0), Offset(w * 0.62f, h * 0.36f), Offset(w * 0.67f, h * 0.33f), spW, StrokeCap.Round)
                drawLine(Color.White, Offset(w * 0.56f, h * 0.70f), Offset(w * 0.62f, h * 0.72f), spW, StrokeCap.Round)
                drawLine(Color(0xFF7AE582), Offset(w * 0.32f, h * 0.66f), Offset(w * 0.37f, h * 0.69f), spW, StrokeCap.Round)
            }

            ShapeLifeItem.LIFE_CLOCK_CIRCLE -> {
                val center = Offset(w * 0.50f, h * 0.55f)
                val footStroke = (w * 0.055f).coerceAtLeast(1.8f)
                drawLine(Color(0xFFD4941C), Offset(w * 0.34f, h * 0.78f), Offset(w * 0.27f, h * 0.87f), footStroke, StrokeCap.Round)
                drawLine(Color(0xFFD4941C), Offset(w * 0.66f, h * 0.78f), Offset(w * 0.73f, h * 0.87f), footStroke, StrokeCap.Round)
                drawClaySphere(Offset(w * 0.28f, h * 0.24f), w * 0.105f, Color(0xFFFFB703))
                drawClaySphere(Offset(w * 0.72f, h * 0.24f), w * 0.105f, Color(0xFFFFB703))
                drawClaySphere(center, w * 0.33f, Color(0xFFFFCA3A))
                drawCircle(Color(0xFFFFFDF8), radius = w * 0.25f, center = center)
                val handW = (w * 0.038f).coerceAtLeast(1.4f)
                drawLine(OutlineWarm, center, Offset(center.x, center.y - w * 0.15f), strokeWidth = handW, cap = StrokeCap.Round)
                drawLine(Color(0xFFEF5B5B), center, Offset(center.x + w * 0.13f, center.y + w * 0.04f), strokeWidth = handW * 0.9f, cap = StrokeCap.Round)
                drawCircle(OutlineWarm, radius = w * 0.032f, center = center)
            }

            ShapeLifeItem.LIFE_BISCUIT_SQUARE -> {
                drawClayRoundBlock(
                    topLeft = Offset(w * 0.16f, h * 0.17f),
                    blockSize = Size(w * 0.68f, h * 0.68f),
                    baseColor = Color(0xFFECB462),
                    cornerRadius = w * 0.11f
                )
                drawRoundRect(
                    color = Color(0xFFC88732).copy(alpha = 0.45f),
                    topLeft = Offset(w * 0.23f, h * 0.24f),
                    size = Size(w * 0.54f, h * 0.52f),
                    cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
                    style = Stroke(
                        width = (w * 0.020f).coerceAtLeast(1f),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(w * 0.05f, w * 0.04f), 0f)
                    )
                )
                val holeR = w * 0.028f
                listOf(
                    0.33f to 0.34f, 0.50f to 0.34f, 0.67f to 0.34f,
                    0.33f to 0.50f, 0.50f to 0.50f, 0.67f to 0.50f,
                    0.33f to 0.66f, 0.50f to 0.66f, 0.67f to 0.66f
                ).forEach { (px, py) ->
                    drawCircle(Color(0xFF9C5E18), radius = holeR, center = Offset(w * px, h * py))
                }
            }

            ShapeLifeItem.LIFE_WINDOW_SQUARE -> {
                drawClayRoundBlock(
                    topLeft = Offset(w * 0.16f, h * 0.17f),
                    blockSize = Size(w * 0.68f, h * 0.68f),
                    baseColor = Color(0xFF9C6644),
                    cornerRadius = w * 0.09f
                )
                val paneCr = CornerRadius(w * 0.04f, w * 0.04f)
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFFD8F3FF), Color(0xFF8BD8FC)),
                        start = Offset(w * 0.22f, h * 0.23f),
                        end = Offset(w * 0.78f, h * 0.79f)
                    ),
                    topLeft = Offset(w * 0.22f, h * 0.23f),
                    size = Size(w * 0.56f, h * 0.54f),
                    cornerRadius = paneCr
                )
                val glintW = (w * 0.026f).coerceAtLeast(1.1f)
                drawLine(Color.White.copy(alpha = 0.65f), Offset(w * 0.27f, h * 0.38f), Offset(w * 0.39f, h * 0.26f), glintW, StrokeCap.Round)
                drawLine(Color.White.copy(alpha = 0.55f), Offset(w * 0.57f, h * 0.69f), Offset(w * 0.71f, h * 0.55f), glintW, StrokeCap.Round)
                val barW = (w * 0.052f).coerceAtLeast(1.8f)
                drawLine(Color(0xFF8D5B38), Offset(w * 0.50f, h * 0.21f), Offset(w * 0.50f, h * 0.79f), strokeWidth = barW)
                drawLine(Color(0xFF8D5B38), Offset(w * 0.21f, h * 0.50f), Offset(w * 0.79f, h * 0.50f), strokeWidth = barW)
            }

            ShapeLifeItem.LIFE_WATERMELON_SLICE -> {
                val rind = Path().apply {
                    moveTo(w * 0.50f, h * 0.13f)
                    lineTo(w * 0.13f, h * 0.83f)
                    lineTo(w * 0.87f, h * 0.83f)
                    close()
                }
                val pith = Path().apply {
                    moveTo(w * 0.50f, h * 0.15f)
                    lineTo(w * 0.17f, h * 0.77f)
                    lineTo(w * 0.83f, h * 0.77f)
                    close()
                }
                val flesh = Path().apply {
                    moveTo(w * 0.50f, h * 0.17f)
                    lineTo(w * 0.20f, h * 0.73f)
                    lineTo(w * 0.80f, h * 0.73f)
                    close()
                }
                drawPath(rind, Color(0xFF3E9454))
                drawPath(pith, Color(0xFFE9F7CA))
                drawPath(
                    flesh,
                    brush = Brush.verticalGradient(listOf(Color(0xFFFF7575), Color(0xFFE63946)))
                )
                val seedR = w * 0.026f
                listOf(
                    0.50f to 0.39f,
                    0.41f to 0.55f,
                    0.59f to 0.55f,
                    0.33f to 0.67f,
                    0.50f to 0.66f,
                    0.67f to 0.67f
                ).forEach { (sx, sy) ->
                    drawOval(Color(0xFF2B2118), Offset(w * sx - seedR * 0.75f, h * sy - seedR), Size(seedR * 1.5f, seedR * 2.1f))
                }
            }

            ShapeLifeItem.LIFE_PIZZA_TRIANGLE -> {
                val cheese = Path().apply {
                    moveTo(w * 0.50f, h * 0.14f)
                    lineTo(w * 0.16f, h * 0.76f)
                    lineTo(w * 0.84f, h * 0.76f)
                    close()
                }
                drawPath(
                    cheese,
                    brush = Brush.verticalGradient(listOf(Color(0xFFFFE585), Color(0xFFFFC43D)))
                )
                drawClayRoundBlock(
                    topLeft = Offset(w * 0.13f, h * 0.72f),
                    blockSize = Size(w * 0.74f, h * 0.12f),
                    baseColor = Color(0xFFD99036),
                    cornerRadius = w * 0.06f
                )
                drawClaySphere(Offset(w * 0.50f, h * 0.42f), w * 0.068f, Color(0xFFD62828))
                drawClaySphere(Offset(w * 0.39f, h * 0.61f), w * 0.068f, Color(0xFFD62828))
                drawClaySphere(Offset(w * 0.62f, h * 0.59f), w * 0.068f, Color(0xFFD62828))
                drawCircle(Color(0xFF52B788), radius = w * 0.024f, center = Offset(w * 0.49f, h * 0.56f))
            }
        }
    }
}

internal fun buildShapeRounds(
    focusShape: BasicShapeKind,
    seed: Int = 0,
    isQuickReview: Boolean = false,
    mixAllShapes: Boolean = false
): List<ShapeRoundSpec> {
    val rng = Random(seed xor focusShape.ordinal * 41233)

    val pureCircle = ShapeCardOption("c_pure", BasicShapeKind.CIRCLE, ShapeLifeItem.PURE_CIRCLE, BasicShapeKind.CIRCLE.spokenLabel)
    val pureSquare = ShapeCardOption("s_pure", BasicShapeKind.SQUARE, ShapeLifeItem.PURE_SQUARE, BasicShapeKind.SQUARE.spokenLabel)
    val pureTriangle = ShapeCardOption("t_pure", BasicShapeKind.TRIANGLE, ShapeLifeItem.PURE_TRIANGLE, BasicShapeKind.TRIANGLE.spokenLabel)

    val lifeDonut = ShapeCardOption("c_life", BasicShapeKind.CIRCLE, ShapeLifeItem.LIFE_DONUT_RING, LocalizedText("圆圆的甜甜圈", "Round Donut", "まるいドーナツ", "동그란 도넛"))
    val lifeClock = ShapeCardOption("c_clock", BasicShapeKind.CIRCLE, ShapeLifeItem.LIFE_CLOCK_CIRCLE, LocalizedText("圆圆的小闹钟", "Round Clock", "まるいとけい", "동그란 시계"))

    val lifeBiscuit = ShapeCardOption("s_life", BasicShapeKind.SQUARE, ShapeLifeItem.LIFE_BISCUIT_SQUARE, LocalizedText("方方的饼干", "Square Biscuit", "しかくいビスケット", "네모 비스킷"))
    val lifeWindow = ShapeCardOption("s_window", BasicShapeKind.SQUARE, ShapeLifeItem.LIFE_WINDOW_SQUARE, LocalizedText("方方的花格窗", "Square Window", "しかくいまど", "네모 창문"))

    val lifeMelon = ShapeCardOption("t_life", BasicShapeKind.TRIANGLE, ShapeLifeItem.LIFE_WATERMELON_SLICE, LocalizedText("三角形西瓜片", "Triangle Watermelon", "さんかくスイカ", "세모 수박"))
    val lifePizza = ShapeCardOption("t_pizza", BasicShapeKind.TRIANGLE, ShapeLifeItem.LIFE_PIZZA_TRIANGLE, LocalizedText("三角形披萨块", "Triangle Pizza Slice", "さんかくピザ", "세모 피자"))

    fun trio(target: ShapeCardOption, d1Pool: List<ShapeCardOption>, d2Pool: List<ShapeCardOption>): List<ShapeCardOption> =
        listOf(target, d1Pool.random(rng), d2Pool.random(rng)).shuffled(rng)

    val circleLifeList = listOf(lifeDonut, lifeClock)
    val squareLifeList = listOf(lifeBiscuit, lifeWindow)
    val triLifeList = listOf(lifeMelon, lifePizza)

    val (guided, quizPool) = when (focusShape) {
        BasicShapeKind.CIRCLE -> {
            val g = ShapeRoundSpec(
                id = "cir_g1", isGuided = true, targetShape = BasicShapeKind.CIRCLE,
                promptTitle = LocalizedText("跟着选：找出圆溜溜的圆形", "Follow: Pick the Circle"),
                spokenPrompt = LocalizedText("跟着小箭头，找出圆溜溜的圆形吧！", "Follow the arrow and pick the round circle!"),
                options = listOf(pureCircle, if (rng.nextBoolean()) pureSquare else pureTriangle).shuffled(rng),
                correctId = "c_pure"
            )
            val qPool = listOf(
                ShapeRoundSpec(
                    id = "cir_q1", isGuided = false, targetShape = BasicShapeKind.CIRCLE,
                    promptTitle = LocalizedText("哪一块是圆形积木？", "Which block is a Circle?"),
                    spokenPrompt = LocalizedText("仔细看，哪一块是没有尖角的圆形积木呀？", "Which block is a smooth round circle?"),
                    options = listOf(pureSquare, pureCircle, pureTriangle).shuffled(rng), correctId = "c_pure"
                ),
                ShapeRoundSpec(
                    id = "cir_q2", isGuided = false, targetShape = BasicShapeKind.CIRCLE,
                    promptTitle = LocalizedText("哪种点心也是圆圆的？", "Which snack is Round too?"),
                    spokenPrompt = LocalizedText("找一找，哪种好吃的点心也是圆圆的圆形？", "Which yummy snack is round like a circle?"),
                    options = trio(lifeDonut, squareLifeList, triLifeList), correctId = "c_life"
                ),
                ShapeRoundSpec(
                    id = "cir_q3", isGuided = false, targetShape = BasicShapeKind.CIRCLE,
                    promptTitle = LocalizedText("滴答滴答！哪件物品也是圆形？", "Tick-tock! Which item is Round?"),
                    spokenPrompt = LocalizedText("滴答滴答！找一找，哪件生活物品也是圆溜溜的圆形？", "Tick tock! Which everyday item is round like a circle?"),
                    options = trio(lifeClock, squareLifeList, triLifeList), correctId = "c_clock"
                )
            )
            g to qPool
        }
        BasicShapeKind.SQUARE -> {
            val g = ShapeRoundSpec(
                id = "sq_g1", isGuided = true, targetShape = BasicShapeKind.SQUARE,
                promptTitle = LocalizedText("跟着选：找出四四方方的正方形", "Follow: Pick the Square"),
                spokenPrompt = LocalizedText("跟着小箭头，找出四四方方的正方形窗户吧！", "Follow the arrow and pick the square!"),
                options = listOf(pureSquare, if (rng.nextBoolean()) pureCircle else pureTriangle).shuffled(rng),
                correctId = "s_pure"
            )
            val qPool = listOf(
                ShapeRoundSpec(
                    id = "sq_q1", isGuided = false, targetShape = BasicShapeKind.SQUARE,
                    promptTitle = LocalizedText("哪一块是正方形积木？", "Which block is a Square?"),
                    spokenPrompt = LocalizedText("找一找，哪一块是有四条直边的正方形呀？", "Which block is a four-sided square?"),
                    options = listOf(pureCircle, pureTriangle, pureSquare).shuffled(rng), correctId = "s_pure"
                ),
                ShapeRoundSpec(
                    id = "sq_q2", isGuided = false, targetShape = BasicShapeKind.SQUARE,
                    promptTitle = LocalizedText("哪块点心也是正方形的？", "Which snack is a Square?"),
                    spokenPrompt = LocalizedText("看一看，哪块点心也是四四方方的正方形？", "Which snack is shaped like a square?"),
                    options = trio(lifeBiscuit, circleLifeList, triLifeList), correctId = "s_life"
                ),
                ShapeRoundSpec(
                    id = "sq_q3", isGuided = false, targetShape = BasicShapeKind.SQUARE,
                    promptTitle = LocalizedText("哪扇小木窗是四四方方的正方形？", "Which little window is a Square?"),
                    spokenPrompt = LocalizedText("看一看，哪扇小窗户是四四方方的正方形？", "Look closely, which little window is a four sided square?"),
                    options = trio(lifeWindow, circleLifeList, triLifeList), correctId = "s_window"
                )
            )
            g to qPool
        }
        BasicShapeKind.TRIANGLE -> {
            val g = ShapeRoundSpec(
                id = "tri_g1", isGuided = true, targetShape = BasicShapeKind.TRIANGLE,
                promptTitle = LocalizedText("跟着选：找出尖尖角的三角形", "Follow: Pick the Triangle"),
                spokenPrompt = LocalizedText("跟着小箭头，找出三个尖尖角的三角形吧！", "Follow the arrow and pick the triangle!"),
                options = listOf(pureTriangle, if (rng.nextBoolean()) pureCircle else pureSquare).shuffled(rng),
                correctId = "t_pure"
            )
            val qPool = listOf(
                ShapeRoundSpec(
                    id = "tri_q1", isGuided = false, targetShape = BasicShapeKind.TRIANGLE,
                    promptTitle = LocalizedText("圆、方、三角，哪个是三角形？", "Which block is a Triangle?"),
                    spokenPrompt = LocalizedText("在圆形、正方形和三角形里，找出三角形积木吧！", "Find the pointy triangle block!"),
                    options = listOf(pureCircle, pureTriangle, pureSquare).shuffled(rng), correctId = "t_pure"
                ),
                ShapeRoundSpec(
                    id = "tri_q2", isGuided = false, targetShape = BasicShapeKind.TRIANGLE,
                    promptTitle = LocalizedText("哪块水果切成了三角形？", "Which fruit slice is a Triangle?"),
                    spokenPrompt = LocalizedText("找一找，哪块水果也是尖尖角的三角形呀？", "Which fruit slice is shaped like a triangle?"),
                    options = trio(lifeMelon, circleLifeList, squareLifeList), correctId = "t_life"
                ),
                ShapeRoundSpec(
                    id = "tri_q3", isGuided = false, targetShape = BasicShapeKind.TRIANGLE,
                    promptTitle = LocalizedText("香喷喷披萨，哪一块是三角形？", "Yummy pizza! Which slice is a Triangle?"),
                    spokenPrompt = LocalizedText("香喷喷的披萨来啦！哪一块是尖尖角的三角形？", "Yummy pizza time! Which slice is shaped like a pointy triangle?"),
                    options = trio(lifePizza, circleLifeList, squareLifeList), correctId = "t_pizza"
                )
            )
            g to qPool
        }
    }

    if (mixAllShapes) {
        val mixedPool = listOf(
            ShapeRoundSpec(
                id = "cir_q2", isGuided = false, targetShape = BasicShapeKind.CIRCLE,
                promptTitle = LocalizedText("哪种点心也是圆圆的？", "Which snack is Round too?"),
                spokenPrompt = LocalizedText("找一找，哪种好吃的点心也是圆圆的圆形？", "Which yummy snack is round like a circle?"),
                options = trio(lifeDonut, squareLifeList, triLifeList), correctId = "c_life"
            ),
            ShapeRoundSpec(
                id = "cir_q3", isGuided = false, targetShape = BasicShapeKind.CIRCLE,
                promptTitle = LocalizedText("滴答滴答！哪件物品也是圆形？", "Tick-tock! Which item is Round?"),
                spokenPrompt = LocalizedText("滴答滴答！找一找，哪件生活物品也是圆溜溜的圆形？", "Tick tock! Which everyday item is round like a circle?"),
                options = trio(lifeClock, squareLifeList, triLifeList), correctId = "c_clock"
            ),
            ShapeRoundSpec(
                id = "sq_q2", isGuided = false, targetShape = BasicShapeKind.SQUARE,
                promptTitle = LocalizedText("哪块点心也是正方形的？", "Which snack is a Square?"),
                spokenPrompt = LocalizedText("看一看，哪块点心也是四四方方的正方形？", "Which snack is shaped like a square?"),
                options = trio(lifeBiscuit, circleLifeList, triLifeList), correctId = "s_life"
            ),
            ShapeRoundSpec(
                id = "sq_q3", isGuided = false, targetShape = BasicShapeKind.SQUARE,
                promptTitle = LocalizedText("哪扇小木窗是四四方方的正方形？", "Which little window is a Square?"),
                spokenPrompt = LocalizedText("看一看，哪扇小窗户是四四方方的正方形？", "Look closely, which little window is a four sided square?"),
                options = trio(lifeWindow, circleLifeList, triLifeList), correctId = "s_window"
            ),
            ShapeRoundSpec(
                id = "tri_q2", isGuided = false, targetShape = BasicShapeKind.TRIANGLE,
                promptTitle = LocalizedText("哪块水果切成了三角形？", "Which fruit slice is a Triangle?"),
                spokenPrompt = LocalizedText("找一找，哪块水果也是尖尖角的三角形呀？", "Which fruit slice is shaped like a triangle?"),
                options = trio(lifeMelon, circleLifeList, squareLifeList), correctId = "t_life"
            ),
            ShapeRoundSpec(
                id = "tri_q3", isGuided = false, targetShape = BasicShapeKind.TRIANGLE,
                promptTitle = LocalizedText("香喷喷披萨，哪一块是三角形？", "Yummy pizza! Which slice is a Triangle?"),
                spokenPrompt = LocalizedText("香喷喷的披萨来啦！哪一块是尖尖角的三角形？", "Yummy pizza time! Which slice is shaped like a pointy triangle?"),
                options = trio(lifePizza, circleLifeList, squareLifeList), correctId = "t_pizza"
            )
        )
        val picked = mixedPool.shuffled(rng).take(4)
        return if (isQuickReview) picked else listOf(guided) + picked
    }

    val sampledQuizzes = quizPool.shuffled(rng).take(3)
    return if (isQuickReview) sampledQuizzes else listOf(guided) + sampledQuizzes
}
