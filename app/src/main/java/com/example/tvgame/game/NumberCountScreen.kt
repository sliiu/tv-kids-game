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
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tvgame.audio.KidsAudioManager
import com.example.tvgame.data.StickerId
import com.example.tvgame.i18n.AppLanguage
import com.example.tvgame.i18n.AppStringsProvider
import com.example.tvgame.i18n.LocalizedText
import com.example.tvgame.ui.components.CelebrationConfettiOverlay
import com.example.tvgame.ui.components.CuteSheepIllustration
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
import com.example.tvgame.voice.VoiceAnswerMatcher
import com.example.tvgame.voice.VoiceChoiceGroup
import com.example.tvgame.ui.theme.CreamBorder
import com.example.tvgame.ui.theme.CreamCard
import com.example.tvgame.ui.theme.FocusRingGold
import com.example.tvgame.ui.theme.IslandNumberMain
import com.example.tvgame.ui.theme.LocalTvPerformanceProfile
import com.example.tvgame.ui.theme.StarGold
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.random.Random

private enum class NumberGuideBadge {
    NONE,
    SOFT_DOT,
    FULL_BOUNCE
}

@Composable
fun NumberCountScreen(
    language: AppLanguage,
    audioManager: KidsAudioManager,
    onLevelCompleted: (stars: Int) -> Unit,
    onBackToHome: () -> Unit,
    contentManifest: String = GameContentIds.NUMBER_COUNT,
    levelTitlePrefix: LocalizedText = LocalizedText(
        "数小羊",
        "Count Sheep",
        "ひつじかぞえ",
        "양 세기",
        "Contar",
        "Compter",
        "數小羊",
        "Đếm Cừu",
        "Contar"
    )
) {
    val dailyCtx = LocalDailySessionContext.current
    val context = LocalContext.current
    var sessionSeed by remember(contentManifest) { mutableIntStateOf(Random.nextInt()) }
    val pack = remember(context, contentManifest) {
        NumberCountLessonPack(GameContentJsonLoader.loadNumberCount(context, contentManifest))
    }
    var skipIntro by remember(dailyCtx?.quickReview) { mutableStateOf(dailyCtx?.quickReview == true) }
    val questions = remember(pack, skipIntro, sessionSeed) {
        enrichNumberQuizQuestions(
            baseQuestions = pack.playableQuestions(skipIntro),
            seed = sessionSeed
        )
    }
    val totalStars = remember(pack) { pack.scoredQuestionCount.coerceAtLeast(1) }

    val strings = AppStringsProvider.get(language)
    var currentIndex by remember { mutableIntStateOf(0) }
    val questionIndex = currentIndex.coerceIn(0, questions.lastIndex.coerceAtLeast(0))
    LaunchedEffect(questions.size, skipIntro) {
        if (currentIndex > questions.lastIndex) currentIndex = 0
    }

    var earnedStars by remember { mutableIntStateOf(0) }
    var isLevelComplete by remember { mutableStateOf(false) }
    var isTransitioning by remember { mutableStateOf(false) }
    var celebratingNumber by remember { mutableStateOf<Int?>(null) }
    var wrongShakeNumber by remember { mutableStateOf<Int?>(null) }
    var wrongTriedNumbers by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var wrongAttemptsOnCurrent by remember { mutableIntStateOf(0) }

    val scope = rememberCoroutineScope()
    val currentQuestion = questions[questionIndex]
    val chapter = remember(pack, currentQuestion) { pack.chapterForQuestion(currentQuestion) }
    val countTopTitle = chapter?.title?.get(language) ?: levelTitlePrefix.get(language)

    val defaultVisualQuizPrompt = LocalizedText(
        "几只小羊？",
        "How many?",
        "なんびき？",
        "몇 마리?",
        "¿Cuántas?",
        "Combien ?",
        "幾隻小羊？",
        "Mấy chú cừu?",
        "Quantas?"
    )
    val defaultSpokenQuizPrompt = LocalizedText(
        "数一数，草地上有几只小羊呀？",
        "How many sheep are on the grass?",
        "ひつじはなんびきいるかな？",
        "풀밭에 양이 몇 마리 있을까요?",
        "¿Cuántas ovejas hay?",
        "Combien de moutons vois-tu ?",
        "數一數，草地上有幾隻小羊呀？",
        "Trên bãi cỏ có mấy chú cừu nhỉ?",
        "Quantas ovelhas estão na grama?"
    )
    val activePromptTitle = (currentQuestion.promptText ?: defaultVisualQuizPrompt).get(language)
    val activeSpokenPrompt = (currentQuestion.spokenPrompt ?: currentQuestion.promptText ?: defaultSpokenQuizPrompt).get(language)
    val activePromptRawKey = currentQuestion.promptAudioKey
        ?: if (currentQuestion.spokenPrompt == null && currentQuestion.promptText == null) "number_default_quiz_prompt" else null

    val currentScaffold = remember(questions, questionIndex) {
        numberPracticeScaffoldFor(questions, questionIndex)
    }
    val showRescueGuide = shouldShowNumberRescue(currentScaffold, wrongAttemptsOnCurrent)

    val stageBadge: (@Composable () -> Unit)? = if (pack.hasTutorialStages) {
        {
            TeachStageStrip(
                current = when (currentQuestion.mode) {
                    NumberQuestionMode.INTRO -> TeachStageStep.WATCH
                    NumberQuestionMode.PRACTICE -> TeachStageStep.FOLLOW
                    NumberQuestionMode.QUIZ -> TeachStageStep.QUIZ
                },
                watchLabel = LocalizedText("认", "Meet", "みる", "보기", "Ver", "Voir", "認", "Xem", "Ver").get(language),
                followLabel = LocalizedText("跟", "Try", "まね", "따라", "Seguir", "Suivre", "跟", "Theo", "Seguir").get(language),
                quizLabel = LocalizedText("测", "Quiz", "テスト", "퀴즈", "Quiz", "Quiz", "測", "Đố", "Quiz").get(language),
                accentColor = IslandNumberMain,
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
            wrongShakeNumber = null
            celebratingNumber = null
            wrongTriedNumbers = emptySet()
            wrongAttemptsOnCurrent = 0
            val previousChapter = questions.getOrNull(questionIndex - 1)?.let {
                pack.chapterForQuestion(it)
            }
            val isChapterStart = questionIndex == 0 || previousChapter?.title != chapter?.title
            if (isChapterStart && questionIndex > 0 && chapter != null) {
                audioManager.speakByKey(chapter.title.get(language), null)
                delay(420L)
            }
            if (currentQuestion.mode != NumberQuestionMode.INTRO) {
                audioManager.speakByKey(activeSpokenPrompt, activePromptRawKey)
            }
        }
    }

    StorybookTvScaffold {
        if (isLevelComplete) {
            StickerRewardStage(
                language = language,
                audioManager = audioManager,
                sticker = StickerId.FLUFFY_SHEEP,
                earnedStars = totalStars,
                accentColor = IslandNumberMain,
                onGrantReward = { onLevelCompleted(totalStars) },
                onBackToHome = onBackToHome,
                onReplay = {
                    sessionSeed += 1
                    skipIntro = false
                    currentIndex = 0
                    earnedStars = 0
                    isLevelComplete = false
                    isTransitioning = false
                    celebratingNumber = null
                    wrongTriedNumbers = emptySet()
                    wrongAttemptsOnCurrent = 0
                }
            )
        } else if (currentQuestion.mode == NumberQuestionMode.INTRO) {
            key(questionIndex, currentQuestion.id) {
                InteractiveBarnSheepIntroStage(
                    language = language,
                    audioManager = audioManager,
                    topBarTitle = countTopTitle,
                    earnedStars = earnedStars,
                    totalStars = totalStars,
                    stageBadge = stageBadge,
                    sheepCount = currentQuestion.sheepCount,
                    summaryVoice = activeSpokenPrompt,
                    summaryRawKey = activePromptRawKey,
                    isInputLocked = isTransitioning,
                    onNext = {
                        if (isTransitioning) return@InteractiveBarnSheepIntroStage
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
            val showSheepTags = currentScaffold == PracticeScaffold.FULL_GUIDE ||
                showRescueGuide ||
                celebratingNumber != null

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .onPreviewKeyEvent { ev ->
                        if (ev.type == KeyEventType.KeyUp && ev.key == Key.DirectionUp && !isTransitioning) {
                            audioManager.playFocusTick()
                            audioManager.speakByKey(activeSpokenPrompt, activePromptRawKey)
                            true
                        } else {
                            false
                        }
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                KidsLevelTopBar(
                    islandTitle = countTopTitle,
                    accentColor = IslandNumberMain,
                    earnedStars = earnedStars,
                    totalStars = totalStars,
                    centerContent = stageBadge
                )

                MascotPromptBubble(
                    title = activePromptTitle,
                    subtitle = null,
                    accentColor = IslandNumberMain,
                    leadingContent = {
                        LittleBearAvatar(
                            cheer = celebratingNumber != null,
                            modifier = Modifier.size(54.dp)
                        )
                    }
                )

                SheepMeadowStage(
                    sheepCount = currentQuestion.sheepCount,
                    showNumberBadges = showSheepTags,
                    celebrating = celebratingNumber != null
                )

                key(questionIndex, currentQuestion.id) {
                    NumberOptionRow(
                        question = currentQuestion,
                        language = language,
                        scaffold = currentScaffold,
                        showRescueGuide = showRescueGuide,
                        celebratingNumber = celebratingNumber,
                        wrongShakeNumber = wrongShakeNumber,
                        wrongTriedNumbers = wrongTriedNumbers,
                        isInputLocked = isTransitioning,
                        onNumberFocused = { num ->
                            audioManager.playFocusTick()
                            audioManager.speakByKey("$num", "num_$num")
                        },
                        onNumberSelected = { num ->
                            if (isTransitioning) return@NumberOptionRow
                            if (num == currentQuestion.sheepCount) {
                                isTransitioning = true
                                celebratingNumber = num
                                if (currentQuestion.awardsStar) {
                                    earnedStars = (earnedStars + 1).coerceAtMost(totalStars)
                                }
                                audioManager.playSuccessChime()
                                audioManager.speakEncouragement(language)
                                scope.launch {
                                    audioManager.awaitVoiceAndToddlerBuffer()
                                    if (currentIndex + 1 < questions.size) {
                                        currentIndex += 1
                                    } else {
                                        isLevelComplete = true
                                    }
                                    celebratingNumber = null
                                    isTransitioning = false
                                }
                            } else {
                                wrongShakeNumber = num
                                wrongAttemptsOnCurrent += 1
                                val retryMsg = buildGentleNumberRetryMessage(
                                    language = language,
                                    pickedNumber = num,
                                    targetCount = currentQuestion.sheepCount
                                )
                                audioManager.speakWrongThenReplayQuestion(
                                    scope = scope,
                                    language = language,
                                    questionFallback = activeSpokenPrompt,
                                    questionRawKey = activePromptRawKey,
                                    extraGentleHint = retryMsg
                                )
                                scope.launch {
                                    delay(620L)
                                    wrongShakeNumber = null
                                    wrongTriedNumbers = wrongTriedNumbers + num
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
 * 第一幕「先认」——敲木屋唤小羊具身点数剧场（Embodied 1-to-1 Counting）：
 * - 宝宝每按 1 次遥控器 OK 键 = 敲 1 下红色小羊屋 → 大声报数并蹦出 1 只小羊！
 * - 按键动作次数与小羊数量严格 1:1 绑定，全部跑出后自动弹出大号基数积木卡汇总，再按 OK 进入「跟练」。
 */
@Composable
private fun InteractiveBarnSheepIntroStage(
    language: AppLanguage,
    audioManager: KidsAudioManager,
    topBarTitle: String,
    earnedStars: Int,
    totalStars: Int,
    stageBadge: (@Composable () -> Unit)?,
    sheepCount: Int,
    summaryVoice: String,
    summaryRawKey: String?,
    isInputLocked: Boolean,
    onNext: () -> Unit
) {
    val perf = LocalTvPerformanceProfile.current
    val stageFocus = remember { FocusRequester() }
    val scope = rememberCoroutineScope()

    var calledCount by remember { mutableIntStateOf(0) }
    var isAnimating by remember { mutableStateOf(false) }
    val barnBounce = remember { Animatable(1f) }
    val cardScale = remember { Animatable(0f) }
    val groupHop = remember { Animatable(0f) }

    val inviteKnockVoice = remember(language) {
        LocalizedText(
            zh = "小羊躲在小木屋里啦！按一下确认键，叫一只小羊出来吧！",
            en = "The sheep are inside the barn! Press OK to call them out one by one!",
            ja = "ひつじさんがおうちにいるよ！OK をおしてよんでみよう！",
            ko = "양이 오두막 안에 있어요! 확인 버튼을 눌러 한 마리씩 불러봐요!",
            es = "¡Pulsa OK para llamar a las ovejas una por una!",
            fr = "Appuie sur OK pour appeler les moutons un par un !",
            zhTw = "小羊躲在小木屋裡啦！按一下確認鍵，叫一隻小羊出來吧！",
            vi = "Bấm OK để gọi từng chú cừu ra chơi nhé!",
            pt = "Aperte OK para chamar as ovelhas uma por uma!"
        ).get(language)
    }

    LaunchedEffect(Unit) {
        delay(80L)
        runCatching { stageFocus.requestFocus() }
        audioManager.speakByKey(inviteKnockVoice, "number_barn_knock_invite")
    }

    val isTwoRows = sheepCount > 5
    val sheepDrawSize = when {
        isTwoRows -> 54.dp
        sheepCount <= 3 -> 94.dp
        else -> 78.dp
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .onPreviewKeyEvent { ev ->
                if (ev.type == KeyEventType.KeyUp && ev.key == Key.DirectionUp) {
                    audioManager.playFocusTick()
                    if (calledCount < sheepCount) {
                        audioManager.speakByKey(inviteKnockVoice, "number_barn_knock_invite")
                    } else {
                        audioManager.speakByKey(summaryVoice, summaryRawKey)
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
            islandTitle = topBarTitle,
            accentColor = IslandNumberMain,
            earnedStars = earnedStars,
            totalStars = totalStars,
            centerContent = stageBadge
        )

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            GuidedCardPointer(
                mode = if (calledCount < sheepCount) GuidedPointerMode.FULL_BOUNCE else GuidedPointerMode.CELEBRATE,
                accentColor = IslandNumberMain,
                isCardFocused = false
            )

            ToyFocusCard(
                modifier = Modifier
                    .focusRequester(stageFocus)
                    .width(760.dp)
                    .height(314.dp),
                baseColor = Color(0xFFD5EFC8),
                depthColor = IslandNumberMain.copy(alpha = 0.55f),
                cornerRadius = 38.dp,
                focusedScale = 1.03f,
                selectedRingColor = IslandNumberMain,
                onSelected = {
                    if (isInputLocked || isAnimating) return@ToyFocusCard
                    if (calledCount < sheepCount) {
                        isAnimating = true
                        val nextNum = calledCount + 1
                        calledCount = nextNum
                        scope.launch {
                            audioManager.playFocusTick()
                            barnBounce.animateTo(1.13f, tween(90))
                            barnBounce.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                            if (nextNum < sheepCount) {
                                audioManager.speakByKey("$nextNum", "num_$nextNum")
                                delay(220L)
                            } else {
                                // 最后一只跑出：全体欢跳 + 弹出数字积木卡 + 播报总数总结！
                                audioManager.speakByKey("$nextNum", "num_$nextNum")
                                delay(420L)
                                audioManager.playSuccessChime()
                                groupHop.animateTo(-14f, tween(120))
                                groupHop.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                                cardScale.animateTo(
                                    targetValue = 1f,
                                    animationSpec = if (perf.isLowPowerDevice) {
                                        tween(220, easing = FastOutSlowInEasing)
                                    } else {
                                        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)
                                    }
                                )
                                audioManager.speakByKey(summaryVoice, summaryRawKey)
                            }
                            isAnimating = false
                        }
                    } else {
                        isAnimating = true
                        audioManager.playSuccessChime()
                        onNext()
                    }
                }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0xFFE7F7FF), Color(0xFFD2EEBF), Color(0xFFBCE3A6))
                            )
                        )
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // 1. 左侧红色绘本小羊木屋（按 OK 会 Q 弹开门）
                    StorybookSheepBarnCanvas(
                        modifier = Modifier
                            .size(142.dp)
                            .graphicsLayer {
                                scaleX = barnBounce.value
                                scaleY = barnBounce.value
                            }
                    )

                    // 2. 中央草地：按 1 次跑出 1 只小羊，大于 5 只自动切换双排五格阵（上5+下N-5）
                    val rows = if (isTwoRows) listOf(1..5, 6..sheepCount) else listOf(1..sheepCount)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
                        modifier = Modifier.weight(1f)
                    ) {
                        rows.forEach { range ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(if (isTwoRows) 10.dp else 12.dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                for (idx in range) {
                                    val appeared = idx <= calledCount
                                    val sheepPop by animateFloatAsState(
                                        targetValue = if (appeared) 1f else 0f,
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                            stiffness = Spring.StiffnessMediumLow
                                        ),
                                        label = "called_sheep_$idx"
                                    )
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.width(sheepDrawSize + 6.dp)
                                    ) {
                                        if (!appeared) {
                                            Box(
                                                modifier = Modifier
                                                    .size(if (isTwoRows) 32.dp else 42.dp)
                                                    .clip(CircleShape)
                                                    .background(Color.White.copy(alpha = 0.45f))
                                                    .border(2.dp, Color.White, CircleShape)
                                            )
                                        } else {
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                modifier = Modifier.graphicsLayer {
                                                    scaleX = sheepPop
                                                    scaleY = sheepPop
                                                    translationY = groupHop.value
                                                }
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(if (isTwoRows) 20.dp else 28.dp)
                                                        .clip(CircleShape)
                                                        .background(IslandNumberMain)
                                                        .border(1.5.dp, Color.White, CircleShape),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = "$idx",
                                                        fontSize = if (isTwoRows) 11.sp else 16.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = Color.White
                                                    )
                                                }
                                                CuteSheepIllustration(modifier = Modifier.size(sheepDrawSize))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 3. 右侧总数积木勋章（全部小羊叫出来后砰然绽放，6..10 支持双排五点阵）
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(152.dp)
                    ) {
                        if (calledCount >= sheepCount) {
                            RotatingSunburst(
                                color = IslandNumberMain,
                                modifier = Modifier.size(152.dp)
                            )
                        }
                        Surface(
                            color = CreamCard,
                            shape = RoundedCornerShape(28.dp),
                            shadowElevation = 4.dp,
                            modifier = Modifier
                                .width(126.dp)
                                .height(136.dp)
                                .graphicsLayer {
                                    val s = if (calledCount >= sheepCount) cardScale.value.coerceAtLeast(0.85f) else 0.78f
                                    scaleX = s
                                    scaleY = s
                                    alpha = if (calledCount >= sheepCount) 1f else 0.32f
                                }
                                .border(3.5.dp, IslandNumberMain, RoundedCornerShape(28.dp))
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Text(
                                    text = if (calledCount >= sheepCount) "$sheepCount" else "?",
                                    fontSize = if (sheepCount >= 10) 46.sp else 52.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = IslandNumberMain
                                )
                                if (calledCount >= sheepCount) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    val topDots = sheepCount.coerceAtMost(5)
                                    val botDots = (sheepCount - 5).coerceAtLeast(0)
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                            repeat(topDots) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(10.dp)
                                                        .clip(CircleShape)
                                                        .background(IslandNumberMain)
                                                )
                                            }
                                        }
                                        if (botDots > 0) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                                repeat(botDots) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(10.dp)
                                                            .clip(CircleShape)
                                                            .background(IslandNumberMain)
                                                    )
                                                }
                                            }
                                        }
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
private fun StorybookSheepBarnCanvas(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        drawOval(
            color = Color(0xFF4A7856).copy(alpha = 0.16f),
            topLeft = Offset(w * 0.12f, h * 0.86f),
            size = Size(w * 0.76f, h * 0.10f)
        )

        // 红色温暖木屋墙体
        drawRoundRect(
            color = Color(0xFFE55B5B),
            topLeft = Offset(w * 0.16f, h * 0.38f),
            size = Size(w * 0.68f, h * 0.50f),
            cornerRadius = CornerRadius(14f, 14f)
        )

        // 白色三角屋顶描边 + 深红屋顶
        val roof = Path().apply {
            moveTo(w * 0.50f, h * 0.12f)
            lineTo(w * 0.08f, h * 0.43f)
            lineTo(w * 0.92f, h * 0.43f)
            close()
        }
        drawPath(path = roof, color = Color(0xFFB83B3B))
        drawLine(
            color = Color(0xFFFFFDF8),
            start = Offset(w * 0.50f, h * 0.13f),
            end = Offset(w * 0.10f, h * 0.42f),
            strokeWidth = 7f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color(0xFFFFFDF8),
            start = Offset(w * 0.50f, h * 0.13f),
            end = Offset(w * 0.90f, h * 0.42f),
            strokeWidth = 7f,
            cap = StrokeCap.Round
        )

        // 木屋拱形小门
        drawRoundRect(
            color = Color(0xFFFFFDF8),
            topLeft = Offset(w * 0.34f, h * 0.52f),
            size = Size(w * 0.32f, h * 0.36f),
            cornerRadius = CornerRadius(18f, 18f)
        )
        drawRoundRect(
            color = Color(0xFF8D5B38),
            topLeft = Offset(w * 0.38f, h * 0.56f),
            size = Size(w * 0.24f, h * 0.32f),
            cornerRadius = CornerRadius(14f, 14f)
        )
    }
}

@Composable
private fun SheepMeadowStage(
    sheepCount: Int,
    showNumberBadges: Boolean,
    celebrating: Boolean
) {
    val isTwoRows = sheepCount > 5
    val sheepSize: Dp = when {
        isTwoRows -> 48.dp
        sheepCount <= 3 -> 96.dp
        sheepCount == 4 -> 88.dp
        else -> 80.dp
    }
    val hop = remember { Animatable(0f) }
    LaunchedEffect(celebrating) {
        if (celebrating) {
            hop.animateTo(-12f, tween(130))
            hop.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
        } else {
            hop.snapTo(0f)
        }
    }

    val rows = if (isTwoRows) listOf(1..5, 6..sheepCount) else listOf(1..sheepCount)

    Box(
        modifier = Modifier
            .fillMaxWidth(0.86f)
            .height(if (isTwoRows) 146.dp else 134.dp)
            .clip(RoundedCornerShape(34.dp))
            .background(Color(0xFFCDEAC0))
            .border(4.dp, Color(0xFF8CC084), RoundedCornerShape(34.dp)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)
        ) {
            rows.forEach { range ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(if (isTwoRows) 16.dp else 18.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (idx in range) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.graphicsLayer { translationY = hop.value }
                        ) {
                            if (showNumberBadges) {
                                Box(
                                    modifier = Modifier
                                        .size(if (isTwoRows) 18.dp else 24.dp)
                                        .clip(CircleShape)
                                        .background(if (celebrating) StarGold else IslandNumberMain),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "$idx",
                                        fontSize = if (isTwoRows) 10.sp else 14.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White
                                    )
                                }
                            }
                            CuteSheepIllustration(modifier = Modifier.size(sheepSize))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NumberOptionRow(
    question: NumberQuestion,
    language: AppLanguage,
    scaffold: PracticeScaffold,
    showRescueGuide: Boolean,
    celebratingNumber: Int?,
    wrongShakeNumber: Int?,
    wrongTriedNumbers: Set<Int>,
    isInputLocked: Boolean,
    onNumberFocused: (Int) -> Unit,
    onNumberSelected: (Int) -> Unit
) {
    val firstFocus = remember { FocusRequester() }
    var suppressInitialFocusSpeech by remember { mutableStateOf(true) }
    var isInitialFocusReady by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(120L)
        isInitialFocusReady = true
        runCatching { firstFocus.requestFocus() }
    }

    val badgeColors = listOf(Color(0xFFEF6C6C), Color(0xFF3CAED8), Color(0xFF49A87B))

    VoiceChoiceGroup(enabled = !isInputLocked && celebratingNumber == null) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        question.options.forEachIndexed { idx, num ->
            val isTarget = num == question.sheepCount
            val isCelebrating = celebratingNumber == num
            val guideStyle = when {
                !isTarget -> NumberGuideBadge.NONE
                scaffold == PracticeScaffold.FULL_GUIDE || showRescueGuide -> NumberGuideBadge.FULL_BOUNCE
                scaffold == PracticeScaffold.FADING_GUIDE -> NumberGuideBadge.SOFT_DOT
                else -> NumberGuideBadge.NONE
            }
            val dimmed = !isTarget && (
                scaffold == PracticeScaffold.FULL_GUIDE ||
                    num in wrongTriedNumbers ||
                    (celebratingNumber != null && !isCelebrating)
                )

            var isCardFocused by remember(question.id, num) { mutableStateOf(false) }
            val shakeOffset = remember(question.id, num) { Animatable(0f) }
            val celebrateHop = remember(question.id, num) { Animatable(0f) }
            val isShaking = wrongShakeNumber == num
            LaunchedEffect(isShaking) {
                if (isShaking) {
                    listOf(-16f, 16f, -10f, 10f, 0f).forEach { target ->
                        shakeOffset.animateTo(target, animationSpec = tween(72))
                    }
                }
            }
            LaunchedEffect(isCelebrating) {
                if (isCelebrating) {
                    celebrateHop.animateTo(-18f, tween(140))
                    celebrateHop.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                } else {
                    celebrateHop.snapTo(0f)
                }
            }

            val contentAlpha by animateFloatAsState(
                targetValue = if (dimmed) 0.48f else 1f,
                animationSpec = tween(220),
                label = "num_card_dim"
            )

            val cardAccent = badgeColors[idx % badgeColors.size]
            val ringColor = when {
                isCelebrating -> StarGold
                guideStyle == NumberGuideBadge.FULL_BOUNCE -> IslandNumberMain
                else -> null
            }

            val pointerMode = when {
                isCelebrating -> GuidedPointerMode.CELEBRATE
                guideStyle == NumberGuideBadge.FULL_BOUNCE -> GuidedPointerMode.FULL_BOUNCE
                guideStyle == NumberGuideBadge.SOFT_DOT -> GuidedPointerMode.SOFT_DOT
                else -> GuidedPointerMode.NONE
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                GuidedCardPointer(
                    mode = pointerMode,
                    accentColor = IslandNumberMain,
                    isCardFocused = isCardFocused
                )

                ToyFocusCard(
                    modifier = (if (idx == 0) Modifier.focusRequester(firstFocus) else Modifier)
                        .width(184.dp)
                        .height(132.dp)
                        .offset { IntOffset(shakeOffset.value.roundToInt(), celebrateHop.value.roundToInt()) },
                    baseColor = if (isCelebrating) Color(0xFFFFF8DC) else CreamCard,
                    depthColor = if (isCelebrating) FocusRingGold else CreamBorder,
                    cornerRadius = 30.dp,
                    focusedScale = 1.11f,
                    selectedRingColor = ringColor,
                    voiceAliases = VoiceAnswerMatcher.numericAliases(num, language),
                    onFocusStateChanged = { isCardFocused = it },
                    onFocused = {
                        if (idx == 0 && suppressInitialFocusSpeech) {
                            suppressInitialFocusSpeech = false
                        } else if (isInitialFocusReady) {
                            suppressInitialFocusSpeech = false
                            if (!isInputLocked) onNumberFocused(num)
                        }
                    },
                    onSelected = { if (isInitialFocusReady && !isInputLocked) onNumberSelected(num) }
                ) { isFocused ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                alpha = if (isFocused && dimmed) 0.78f else contentAlpha
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "$num",
                            fontSize = if (num > 5) 46.sp else 52.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = cardAccent
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        val topDots = num.coerceAtMost(5)
                        val botDots = (num - 5).coerceAtLeast(0)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                repeat(topDots) {
                                    Box(
                                        modifier = Modifier
                                            .size(if (num > 5) 9.dp else 11.dp)
                                            .clip(CircleShape)
                                            .background(cardAccent.copy(alpha = 0.85f))
                                    )
                                }
                            }
                            if (botDots > 0) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    repeat(botDots) {
                                        Box(
                                            modifier = Modifier
                                                .size(9.dp)
                                                .clip(CircleShape)
                                                .background(cardAccent.copy(alpha = 0.85f))
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    }
}

/**
 * 为数小羊关卡测验题（[NumberQuestionMode.QUIZ]）注入 1..6 邻数与随机干扰数字组合，
 * 让孩子重复刷同一节数感课或复习关时，每次都能遇到不同的数字卡片组合与槽位顺序。
 */
internal fun enrichNumberQuizQuestions(
    baseQuestions: List<NumberQuestion>,
    seed: Int
): List<NumberQuestion> {
    val rng = Random(seed xor 0x51E7B3)
    val maxDomain = maxOf(
        6,
        baseQuestions.maxOfOrNull { q -> maxOf(q.sheepCount, q.options.maxOrNull() ?: 0) } ?: 6
    ).coerceAtMost(10)
    val fullRange = (1..maxDomain).toList()

    return baseQuestions.map { q ->
        when {
            q.mode == NumberQuestionMode.INTRO || q.options.size <= 1 -> q
            q.mode == NumberQuestionMode.PRACTICE -> q.copy(options = q.options.shuffled(rng))
            else -> {
                val neededDistractors = (q.options.size - 1).coerceAtLeast(1)
                val target = q.sheepCount
                val neighbors = listOf(target - 1, target + 1).filter { it in fullRange && it != target }.shuffled(rng)
                val others = fullRange.filter { it != target && it !in neighbors }.shuffled(rng)
                val distractors = if (rng.nextBoolean() && neighbors.isNotEmpty()) {
                    (neighbors.take(1) + (neighbors.drop(1) + others).shuffled(rng)).take(neededDistractors)
                } else {
                    (neighbors + others).shuffled(rng).take(neededDistractors)
                }
                q.copy(options = (listOf(target) + distractors).distinct().shuffled(rng))
            }
        }
    }
}
