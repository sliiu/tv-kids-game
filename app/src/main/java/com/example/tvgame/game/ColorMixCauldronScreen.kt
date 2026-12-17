package com.example.tvgame.game

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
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
import com.example.tvgame.ui.components.LittleBearAvatar
import com.example.tvgame.ui.components.LocalDailySessionContext
import com.example.tvgame.ui.components.MagicCauldronIllustration
import com.example.tvgame.ui.components.MascotPromptBubble
import com.example.tvgame.ui.components.PaintBottleIllustration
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
import com.example.tvgame.ui.theme.TextWarmDark
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * 颜色岛 · 颜料魔法锅三幕式交互剧场（认 → 跟 → 测）：
 * 1. 第一幕「先认」：宝宝亲手按 OK 先倒第 1 瓶颜料、再倒第 2 瓶颜料，亲眼见证锅水冒泡融合变出新颜色
 * 2. 第二幕「再跟」：防遮挡弹跳箭头指路 -> 渐隐圆点提示，跟选合成色颜料瓶
 * 3. 第三幕「再测」：独立看配方选结果色（连错 2 次自动亮起救援箭头）
 */
@Composable
fun ColorMixCauldronScreen(
    language: AppLanguage,
    audioManager: KidsAudioManager,
    onLevelCompleted: (stars: Int) -> Unit,
    onBack: () -> Unit,
    contentManifest: String = GameContentIds.COLOR_MIX,
    levelTitle: LocalizedText? = null
) {
    val context = LocalContext.current
    var sessionSeed by remember(contentManifest) { mutableIntStateOf(Random.nextInt()) }
    val rawMixRounds = remember(contentManifest) {
        GameContentJsonLoader.loadColorMix(context, contentManifest)
    }
    val colorMixRounds = remember(rawMixRounds, sessionSeed) {
        val rng = Random(sessionSeed)
        val ordered = if (rawMixRounds.size > 2) {
            rawMixRounds.take(2) + rawMixRounds.drop(2).shuffled(rng)
        } else {
            rawMixRounds.shuffled(rng)
        }
        ordered.map { r -> r.copy(options = r.options.shuffled(rng)) }
    }
    val introRecipes = remember(rawMixRounds) {
        rawMixRounds.distinctBy { it.resultId }
    }
    val strings = AppStringsProvider.get(language)
    val dailyCtx = LocalDailySessionContext.current

    var inIntroStage by remember(dailyCtx?.quickReview) { mutableStateOf(dailyCtx?.quickReview != true) }
    var introIndex by remember { mutableIntStateOf(0) }
    var roundIndex by remember { mutableIntStateOf(0) }
    var earnedStars by remember { mutableIntStateOf(0) }
    var isComplete by remember { mutableStateOf(false) }
    var isMixedSuccess by remember { mutableStateOf(false) }
    var isTransitioning by remember { mutableStateOf(false) }
    var wrongShakeId by remember { mutableStateOf<String?>(null) }
    var wrongTriedIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var wrongAttemptsOnCurrent by remember { mutableIntStateOf(0) }

    val scope = rememberCoroutineScope()
    val currentRound = colorMixRounds[roundIndex.coerceIn(0, colorMixRounds.lastIndex.coerceAtLeast(0))]
    val firstFocus = remember(currentRound.id, inIntroStage) { FocusRequester() }
    var suppressInitialFocusSpeech by remember(roundIndex, inIntroStage) { mutableStateOf(true) }

    val enableAmbient = LocalTvPerformanceProfile.current.enableAmbientAnimations
    val bubbleLift = if (enableAmbient) {
        val bubbleTransition = rememberInfiniteTransition(label = "cauldron_bubble")
        val anim by bubbleTransition.animateFloat(
            initialValue = 0f,
            targetValue = 16f,
            animationSpec = infiniteRepeatable(
                animation = tween(1100, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "bubble_y"
        )
        anim
    } else {
        8f
    }

    val currentStepKind = when {
        inIntroStage -> TeachStageStep.WATCH
        roundIndex < 2 -> TeachStageStep.FOLLOW
        else -> TeachStageStep.QUIZ
    }

    val stageStrip: @Composable () -> Unit = {
        TeachStageStrip(
            current = currentStepKind,
            watchLabel = LocalizedText("认", "Meet", "みる", "보기", "Ver", "Voir", "認", "Xem", "Ver").get(language),
            followLabel = LocalizedText("跟", "Try", "まね", "따라", "Seguir", "Suivre", "跟", "Theo", "Seguir").get(language),
            quizLabel = LocalizedText("测", "Quiz", "テスト", "퀴즈", "Quiz", "Quiz", "測", "Đố", "Quiz").get(language),
            accentColor = Color(0xFFFF8C42)
        )
    }

    val animatedPotColor by animateColorAsState(
        targetValue = if (isMixedSuccess) currentRound.resultColor else Color(0xFFCFD8DC),
        animationSpec = tween(durationMillis = 520),
        label = "pot_liquid_color"
    )

    BackHandler {
        audioManager.speakByKey(strings.backToHomeVoice, "back_to_home")
        onBack()
    }

    LaunchedEffect(inIntroStage, roundIndex, isComplete, language) {
        if (!isComplete && !inIntroStage) {
            isMixedSuccess = false
            wrongShakeId = null
            wrongTriedIds = emptySet()
            wrongAttemptsOnCurrent = 0
            audioManager.speak(
                strings.mixVoice(currentRound.leftName(language), currentRound.rightName(language)),
                currentRound.voiceCue
            )
            delay(120L)
            runCatching { firstFocus.requestFocus() }
        }
    }

    StorybookTvScaffold {
        if (isComplete) {
            StickerRewardStage(
                language = language,
                audioManager = audioManager,
                sticker = StickerId.MAGIC_CAULDRON,
                earnedStars = colorMixRounds.size,
                accentColor = Color(0xFFFF8C42),
                onGrantReward = { onLevelCompleted(colorMixRounds.size) },
                onBackToHome = onBack,
                onReplay = {
                    sessionSeed += 1
                    inIntroStage = true
                    introIndex = 0
                    roundIndex = 0
                    earnedStars = 0
                    isComplete = false
                    isMixedSuccess = false
                    isTransitioning = false
                    wrongTriedIds = emptySet()
                    wrongAttemptsOnCurrent = 0
                }
            )
        } else if (inIntroStage && introRecipes.isNotEmpty()) {
            val recipe = introRecipes[introIndex.coerceIn(0, introRecipes.lastIndex)]
            key(introIndex, recipe.resultId) {
                InteractiveCauldronPourStage(
                    language = language,
                    audioManager = audioManager,
                    topBarTitle = levelTitle?.get(language) ?: strings.mixTitle,
                    earnedStars = earnedStars,
                    totalStars = colorMixRounds.size,
                    stageBadge = stageStrip,
                    recipe = recipe,
                    bubbleLift = bubbleLift,
                    isInputLocked = isTransitioning,
                    onFinishedRecipe = {
                        if (isTransitioning) return@InteractiveCauldronPourStage
                        isTransitioning = true
                        scope.launch {
                            delay(220L)
                            if (introIndex + 1 < introRecipes.size) {
                                introIndex += 1
                            } else {
                                inIntroStage = false
                            }
                            isTransitioning = false
                        }
                    }
                )
            }
        } else {
            val scaffold = when {
                roundIndex == 0 -> PracticeScaffold.FULL_GUIDE
                roundIndex == 1 -> PracticeScaffold.FADING_GUIDE
                else -> PracticeScaffold.NONE
            }
            val showRescue = scaffold == PracticeScaffold.NONE && wrongAttemptsOnCurrent >= 2

            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                KidsLevelTopBar(
                    islandTitle = levelTitle?.get(language) ?: strings.mixTitle,
                    accentColor = Color(0xFFFF8C42),
                    earnedStars = earnedStars,
                    totalStars = colorMixRounds.size,
                    centerContent = stageStrip
                )

                MascotPromptBubble(
                    title = "${currentRound.leftName(language)} + ${currentRound.rightName(language)} = ?",
                    subtitle = null,
                    accentColor = Color(0xFFFF8C42),
                    leadingContent = {
                        LittleBearAvatar(
                            cheer = isMixedSuccess,
                            modifier = Modifier.size(52.dp)
                        )
                    }
                )

                // 中央冒泡魔法混色台（纯图形色球 + 魔法大锅）
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    ColorOrbSwatch(color = currentRound.leftColor)
                    Text(
                        text = "+",
                        fontSize = 34.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = TextWarmDark
                    )
                    ColorOrbSwatch(color = currentRound.rightColor)
                    Text(
                        text = "=",
                        fontSize = 34.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = TextWarmDark
                    )
                    Box(contentAlignment = Alignment.Center) {
                        if (isMixedSuccess) {
                            RotatingSunburst(
                                color = currentRound.resultColor,
                                modifier = Modifier.size(152.dp)
                            )
                        }
                        MagicCauldronIllustration(
                            liquidColor = animatedPotColor,
                            bubbleLift = bubbleLift,
                            modifier = Modifier.size(132.dp)
                        )
                    }
                }

                // 底部 3 个纯图形颜料瓶选项（防遮挡指针 + 无冗余文字）
                VoiceChoiceGroup(enabled = !isTransitioning && !isMixedSuccess) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    currentRound.options.forEachIndexed { idx, choice ->
                        val isTarget = choice.id == currentRound.resultId
                        val isCelebrating = isMixedSuccess && isTarget
                        var isCardFocused by remember(currentRound.id, choice.id) { mutableStateOf(false) }
                        val shakeOffset = remember(currentRound.id, choice.id) { Animatable(0f) }
                        val celebrateHop = remember(currentRound.id, choice.id) { Animatable(0f) }
                        val isShaking = wrongShakeId == choice.id

                        LaunchedEffect(isShaking) {
                            if (isShaking) {
                                listOf(-16f, 16f, -10f, 10f, 0f).forEach { target ->
                                    shakeOffset.animateTo(target, animationSpec = tween(75))
                                }
                            }
                        }
                        LaunchedEffect(isCelebrating) {
                            if (isCelebrating) {
                                celebrateHop.animateTo(-20f, tween(140))
                                celebrateHop.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                            } else {
                                celebrateHop.snapTo(0f)
                            }
                        }

                        val dimmed = !isTarget && (
                            scaffold == PracticeScaffold.FULL_GUIDE ||
                                choice.id in wrongTriedIds ||
                                (isMixedSuccess && !isCelebrating)
                            )
                        val contentAlpha by animateFloatAsState(
                            targetValue = if (dimmed) 0.46f else 1f,
                            animationSpec = tween(220),
                            label = "bottle_dim"
                        )

                        val pointerMode = when {
                            isCelebrating -> GuidedPointerMode.CELEBRATE
                            !isTarget -> GuidedPointerMode.NONE
                            scaffold == PracticeScaffold.FULL_GUIDE || showRescue -> GuidedPointerMode.FULL_BOUNCE
                            scaffold == PracticeScaffold.FADING_GUIDE -> GuidedPointerMode.SOFT_DOT
                            else -> GuidedPointerMode.NONE
                        }
                        val ringColor = when {
                            isCelebrating -> StarGold
                            pointerMode == GuidedPointerMode.FULL_BOUNCE -> choice.color
                            else -> null
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            GuidedCardPointer(
                                mode = pointerMode,
                                accentColor = choice.color,
                                isCardFocused = isCardFocused
                            )

                            ToyFocusCard(
                                modifier = (if (idx == 0) Modifier.focusRequester(firstFocus) else Modifier)
                                    .width(192.dp)
                                    .height(152.dp)
                                    .offset { IntOffset(shakeOffset.value.roundToInt(), celebrateHop.value.roundToInt()) },
                                baseColor = if (isCelebrating) Color(0xFFFFF8DC) else CreamCard,
                                depthColor = if (isCelebrating) FocusRingGold else CreamBorder,
                                cornerRadius = 32.dp,
                                focusedScale = 1.11f,
                                selectedRingColor = ringColor,
                                voiceAliases = listOf(choice.name(language)),
                                onFocusStateChanged = { isCardFocused = it },
                                onFocused = {
                                    if (idx == 0 && suppressInitialFocusSpeech) {
                                        suppressInitialFocusSpeech = false
                                    } else if (!isTransitioning) {
                                        suppressInitialFocusSpeech = false
                                        audioManager.playFocusTick()
                                        audioManager.speakByKey(choice.name(language), choice.audioKey ?: "paint_opt_${choice.id}")
                                    }
                                },
                                onSelected = {
                                    if (isTransitioning) return@ToyFocusCard
                                    if (isTarget) {
                                        isTransitioning = true
                                        isMixedSuccess = true
                                        earnedStars = (roundIndex + 1).coerceAtMost(colorMixRounds.size)
                                        audioManager.playSuccessChime()
                                        audioManager.speakByKey(
                                            strings.mixSuccessVoice(
                                                currentRound.leftName(language),
                                                currentRound.rightName(language),
                                                choice.name(language)
                                            ),
                                            "mix_success_${choice.id}"
                                        )
                                        scope.launch {
                                            audioManager.awaitVoiceAndToddlerBuffer()
                                            if (roundIndex + 1 < colorMixRounds.size) {
                                                roundIndex += 1
                                            } else {
                                                isComplete = true
                                            }
                                            isTransitioning = false
                                        }
                                    } else {
                                        wrongShakeId = choice.id
                                        wrongAttemptsOnCurrent += 1
                                        val mixVoice = strings.mixVoice(
                                            currentRound.leftName(language),
                                            currentRound.rightName(language)
                                        )
                                        audioManager.speakWrongThenReplayQuestion(
                                            scope = scope,
                                            language = language,
                                            questionFallback = mixVoice,
                                            questionRawKey = currentRound.voiceCue.rawKey
                                        )
                                        scope.launch {
                                            delay(650L)
                                            wrongShakeId = null
                                            wrongTriedIds = wrongTriedIds + choice.id
                                        }
                                    }
                                }
                            ) { isFocused ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(10.dp)
                                        .graphicsLayer {
                                            alpha = if (isFocused && dimmed) 0.78f else contentAlpha
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    PaintBottleIllustration(
                                        paintColor = choice.color,
                                        modifier = Modifier.size(114.dp)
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

/**
 * 第一幕「先认」——亲手倒两瓶颜料看变色炼金剧场（单焦点 OK 逐步触发）：
 * - 第 1 次按 OK：左瓶倾斜 46° 倒出彩色液流 -> 魔法锅变成第 1 种颜色
 * - 第 2 次按 OK：右瓶倾斜倒出第 2 股液流 -> 锅水咕嘟冒泡平滑融合成新颜色 + 升起新颜料泡泡！
 * - 第 3 次按 OK：收下新配方进入下一幕
 */
@Composable
private fun InteractiveCauldronPourStage(
    language: AppLanguage,
    audioManager: KidsAudioManager,
    topBarTitle: String,
    earnedStars: Int,
    totalStars: Int,
    stageBadge: @Composable () -> Unit,
    recipe: ColorMixRound,
    bubbleLift: Float,
    isInputLocked: Boolean,
    onFinishedRecipe: () -> Unit
) {
    val strings = AppStringsProvider.get(language)
    val stageFocus = remember { FocusRequester() }
    val scope = rememberCoroutineScope()

    // 0 = 待倒左瓶, 1 = 左瓶已倒待倒右瓶, 2 = 两瓶融合变色完成！
    var pourStep by remember { mutableIntStateOf(0) }
    var isAnimating by remember { mutableStateOf(false) }

    val leftTilt = remember { Animatable(0f) }
    val rightTilt = remember { Animatable(0f) }
    val leftStream = remember { Animatable(0f) }
    val rightStream = remember { Animatable(0f) }
    val resultPop = remember { Animatable(0f) }
    val bearHop = remember { Animatable(0f) }

    val resultName = remember(recipe, language) {
        recipe.options.firstOrNull { it.id == recipe.resultId }?.name(language) ?: ""
    }

    val inviteFirstPour = remember(language, recipe) {
        val lName = recipe.leftName(language)
        LocalizedText(
            zh = "一起来做变色实验！按一下确认键，先把${lName}倒进魔法锅吧！",
            en = "Let's mix magic paint! Press OK to pour $lName into the pot!",
            ja = "まほうの実験だよ！OK をおして、${lName}をなべに入れよう！",
            ko = "마법 물감 실험이에요! 확인을 눌러 ${lName} 물감을 부어봐요!",
            es = "¡Pulsa OK para verter $lName en el caldero!",
            fr = "Appuie sur OK pour verser $lName dans le chaudron !",
            zhTw = "一起來做變色實驗！按一下確認鍵，先把${lName}倒進魔法鍋吧！",
            vi = "Cùng pha màu nhé! Bấm OK để đổ màu $lName vào nồi!",
            pt = "Vamos misturar! Aperte OK para colocar $lName no caldeirão!"
        ).get(language)
    }

    val inviteSecondPour = remember(language, recipe) {
        val rName = recipe.rightName(language)
        LocalizedText(
            zh = "哇！再按一下确认键，把${rName}也倒进去，看看会变成什么颜色！",
            en = "Great! Now press OK to pour $rName in and watch the magic!",
            ja = "つぎは OK をおして、${rName}も入れてみよう！なにいろになるかな？",
            ko = "한 번 더 확인을 눌러 ${rName} 물감도 넣어봐요!",
            es = "¡Ahora pulsa OK para añadir $rName!",
            fr = "Appuie encore sur OK pour ajouter $rName !",
            zhTw = "哇！再按一下確認鍵，把${rName}也倒進去，看看會變成什麼顏色！",
            vi = "Bấm OK thêm lần nữa để đổ màu $rName vào xem sao nhé!",
            pt = "Agora aperte OK para misturar $rName!"
        ).get(language)
    }

    val firstPourKey = if (recipe.resultId == "green") "mix_pour_blue_1" else "mix_pour_red_1"
    val secondPourKey = if (recipe.resultId == "purple") "mix_pour_blue_2" else "mix_pour_yellow_2"
    val mixSuccessKey = "mix_success_${recipe.resultId}"

    LaunchedEffect(Unit) {
        delay(80L)
        runCatching { stageFocus.requestFocus() }
        audioManager.speakByKey(inviteFirstPour, firstPourKey)
    }

    val liquidTarget = when (pourStep) {
        0 -> Color(0xFFCFD8DC)
        1 -> recipe.leftColor
        else -> recipe.resultColor
    }
    val potColor by animateColorAsState(
        targetValue = liquidTarget,
        animationSpec = tween(durationMillis = 620, easing = FastOutSlowInEasing),
        label = "alchemy_pot_liquid"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .onPreviewKeyEvent { ev ->
                if (ev.type == KeyEventType.KeyUp && ev.key == Key.DirectionUp) {
                    audioManager.playFocusTick()
                    val (line, key) = when (pourStep) {
                        0 -> inviteFirstPour to firstPourKey
                        1 -> inviteSecondPour to secondPourKey
                        else -> strings.mixSuccessVoice(recipe.leftName(language), recipe.rightName(language), resultName) to mixSuccessKey
                    }
                    audioManager.speakByKey(line, key)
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
            accentColor = Color(0xFFFF8C42),
            earnedStars = earnedStars,
            totalStars = totalStars,
            centerContent = stageBadge
        )

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            GuidedCardPointer(
                mode = if (pourStep < 2) GuidedPointerMode.FULL_BOUNCE else GuidedPointerMode.CELEBRATE,
                accentColor = when (pourStep) {
                    0 -> recipe.leftColor
                    1 -> recipe.rightColor
                    else -> recipe.resultColor
                },
                isCardFocused = false
            )

            ToyFocusCard(
                modifier = Modifier
                    .focusRequester(stageFocus)
                    .width(756.dp)
                    .height(314.dp),
                baseColor = Color(0xFFFFFBF4),
                depthColor = Color(0xFFFF8C42).copy(alpha = 0.55f),
                cornerRadius = 38.dp,
                focusedScale = 1.03f,
                selectedRingColor = if (pourStep < 2) IslandColorMain else StarGold,
                onSelected = {
                    if (isInputLocked || isAnimating) return@ToyFocusCard
                    when (pourStep) {
                        0 -> {
                            isAnimating = true
                            scope.launch {
                                audioManager.playFocusTick()
                                leftTilt.animateTo(48f, tween(220, easing = FastOutSlowInEasing))
                                leftStream.animateTo(1f, tween(180))
                                pourStep = 1
                                delay(360L)
                                leftStream.animateTo(0f, tween(160))
                                leftTilt.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                                audioManager.speakByKey(inviteSecondPour, secondPourKey)
                                isAnimating = false
                            }
                        }
                        1 -> {
                            isAnimating = true
                            scope.launch {
                                audioManager.playFocusTick()
                                rightTilt.animateTo(-48f, tween(220, easing = FastOutSlowInEasing))
                                rightStream.animateTo(1f, tween(180))
                                pourStep = 2
                                delay(320L)
                                audioManager.playSuccessChime()
                                rightStream.animateTo(0f, tween(160))
                                rightTilt.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                                resultPop.animateTo(
                                    targetValue = 1f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioLowBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                )
                                bearHop.animateTo(-16f, tween(120))
                                bearHop.animateTo(0f, tween(150))
                                audioManager.speakByKey(
                                    strings.mixSuccessVoice(
                                        recipe.leftName(language),
                                        recipe.rightName(language),
                                        resultName
                                    ),
                                    mixSuccessKey
                                )
                                isAnimating = false
                            }
                        }
                        else -> {
                            isAnimating = true
                            audioManager.playFocusTick()
                            onFinishedRecipe()
                        }
                    }
                }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0xFFFFF8EE), Color(0xFFFBEEDB), Color(0xFFEED7BA))
                            )
                        )
                ) {
                    // 木质魔法实验台桌面
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawRoundRect(
                            color = Color(0xFFD9A979),
                            topLeft = Offset(0f, size.height * 0.78f),
                            size = Size(size.width, size.height * 0.22f)
                        )
                        drawLine(
                            color = Color(0xFFB6804E),
                            start = Offset(0f, size.height * 0.78f),
                            end = Offset(size.width, size.height * 0.78f),
                            strokeWidth = 6f
                        )

                        // 左瓶倾倒颜料液流
                        if (leftStream.value > 0.02f) {
                            val s = leftStream.value
                            drawLine(
                                color = recipe.leftColor,
                                start = Offset(size.width * 0.36f, size.height * 0.30f),
                                end = Offset(size.width * 0.46f, size.height * (0.30f + 0.36f * s)),
                                strokeWidth = 18f * s,
                                cap = StrokeCap.Round
                            )
                        }
                        // 右瓶倾倒颜料液流
                        if (rightStream.value > 0.02f) {
                            val s = rightStream.value
                            drawLine(
                                color = recipe.rightColor,
                                start = Offset(size.width * 0.64f, size.height * 0.30f),
                                end = Offset(size.width * 0.54f, size.height * (0.30f + 0.36f * s)),
                                strokeWidth = 18f * s,
                                cap = StrokeCap.Round
                            )
                        }
                    }

                    // 左上方第 1 瓶颜料（待倒时高亮放大光环）
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .offset(x = (-168).dp, y = 26.dp)
                            .size(124.dp)
                    ) {
                        if (pourStep == 0) {
                            Box(
                                modifier = Modifier
                                    .size(114.dp)
                                    .clip(CircleShape)
                                    .background(recipe.leftColor.copy(alpha = 0.20f))
                                    .border(3.5.dp, recipe.leftColor, CircleShape)
                            )
                        }
                        PaintBottleIllustration(
                            paintColor = recipe.leftColor,
                            modifier = Modifier
                                .size(106.dp)
                                .graphicsLayer {
                                    rotationZ = leftTilt.value
                                    alpha = if (pourStep >= 1 && leftTilt.value == 0f) 0.55f else 1f
                                }
                        )
                    }

                    // 右上方第 2 瓶颜料（第 2 步高亮光环）
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .offset(x = 168.dp, y = 26.dp)
                            .size(124.dp)
                    ) {
                        if (pourStep == 1) {
                            Box(
                                modifier = Modifier
                                    .size(114.dp)
                                    .clip(CircleShape)
                                    .background(recipe.rightColor.copy(alpha = 0.22f))
                                    .border(3.5.dp, recipe.rightColor, CircleShape)
                            )
                        }
                        PaintBottleIllustration(
                            paintColor = recipe.rightColor,
                            modifier = Modifier
                                .size(106.dp)
                                .graphicsLayer {
                                    rotationZ = rightTilt.value
                                    alpha = if (pourStep >= 2 && rightTilt.value == 0f) 0.55f else 1f
                                }
                        )
                    }

                    // 中央大号冒泡魔法锅 + 变色完成后升起的立体结果色球与光芒
                    Box(
                        contentAlignment = Alignment.BottomCenter,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 22.dp)
                            .size(width = 220.dp, height = 258.dp)
                    ) {
                        if (resultPop.value > 0.05f) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .size(122.dp)
                                    .graphicsLayer {
                                        scaleX = resultPop.value
                                        scaleY = resultPop.value
                                    }
                            ) {
                                RotatingSunburst(
                                    color = recipe.resultColor,
                                    modifier = Modifier.size(122.dp)
                                )
                                ColorOrbSwatch(
                                    color = recipe.resultColor,
                                    sizeDp = 76
                                )
                            }
                        }

                        MagicCauldronIllustration(
                            liquidColor = potColor,
                            bubbleLift = if (pourStep == 2) bubbleLift * 1.3f else bubbleLift,
                            modifier = Modifier.size(164.dp)
                        )
                    }

                    // 右下角陪宝宝一起做实验的小熊
                    LittleBearAvatar(
                        cheer = pourStep == 2,
                        modifier = Modifier
                            .size(88.dp)
                            .align(Alignment.BottomEnd)
                            .padding(end = 28.dp, bottom = 18.dp)
                            .graphicsLayer { translationY = bearHop.value }
                    )
                }
            }
        }

        RemoteGuideBar(hints = listOf("● OK", "▲ 🔊", "↩"))
    }
}

@Composable
private fun ColorOrbSwatch(
    color: Color,
    sizeDp: Int = 68
) {
    Canvas(modifier = Modifier.size(sizeDp.dp)) {
        val c = Offset(size.width / 2f, size.height / 2f)
        val r = size.minDimension * 0.44f
        drawCircle(color = Color.White, radius = r + 4.5f, center = c)
        drawClaySphere(center = c, radius = r, baseColor = color)
    }
}
