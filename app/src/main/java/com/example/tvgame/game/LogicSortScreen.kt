package com.example.tvgame.game

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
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
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.tvgame.audio.KidsAudioManager
import com.example.tvgame.data.StickerId
import com.example.tvgame.i18n.AppLanguage
import com.example.tvgame.i18n.AppStringsProvider
import com.example.tvgame.i18n.LocalizedText
import com.example.tvgame.ui.components.CelebrationConfettiOverlay
import com.example.tvgame.ui.components.CuteBearDollIllustration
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
import com.example.tvgame.ui.theme.CreamBorder
import com.example.tvgame.ui.theme.CreamCard
import com.example.tvgame.ui.theme.FocusRingGold
import com.example.tvgame.ui.theme.IslandLogicMain
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private enum class SortStep { PICK_DOLL, PLACE_SLOT }

private val BearSize.chairDrawSize: Dp
    get() = when (this) {
        BearSize.LARGE -> 108.dp
        BearSize.MEDIUM -> 84.dp
        BearSize.SMALL -> 62.dp
    }

/**
 * 逻辑岛 · 三只小熊坐大中小木椅三幕式交互剧场（认 → 跟 → 测）：
 * 1. 第一幕「先认」：木屋客厅摆着大、中、小三把木椅——第 1 按 OK 看大熊试坐小椅子摇晃坐不下（✕），再欢快跳上大椅子（✓）；第 2 按 OK 中熊坐中椅、小熊坐小椅整齐入座！
 * 2. 第二幕「再跟」：首轮由防遮挡弹跳箭头依次指路「选哪只小熊 -> 坐哪把木椅」，无需识字理解两步摆放
 * 3. 第三幕「再测」：独立对比小熊与木椅视觉尺寸完成入座（连错 2 次自动亮起救援箭头）
 */
@Composable
fun LogicSortScreen(
    language: AppLanguage,
    audioManager: KidsAudioManager,
    onLevelCompleted: (stars: Int) -> Unit,
    onBackToHome: () -> Unit,
    contentManifest: String = GameContentIds.LOGIC_BEAR_SORT,
    roundRange: IntRange? = null,
    levelTitle: LocalizedText = LocalizedText(
        "大中小排排队",
        "Sort by Size",
        "おおきさならべ",
        "크기 순서",
        "Ordenar tamaños",
        "Trier par taille"
    )
) {
    val context = LocalContext.current
    var sessionSeed by remember(contentManifest, roundRange) { mutableIntStateOf(Random.nextInt()) }
    val loadedPack = remember(contentManifest) {
        GameContentJsonLoader.loadLogicSortPack(context, contentManifest)
    }
    val logicRounds = remember(loadedPack, roundRange, sessionSeed) {
        val rng = Random(sessionSeed)
        val rounds = loadedPack.rounds
        val range = roundRange ?: rounds.indices
        val base = rounds.slice(range.intersect(rounds.indices)).ifEmpty { rounds }
        val orderedBase = if (roundRange == null && base.size > 1 && base.first().spokenPrompt != null) {
            listOf(base.first()) + base.drop(1).shuffled(rng)
        } else {
            base.shuffled(rng)
        }
        orderedBase.map { r ->
            var shuffledOrder = BearSize.entries.shuffled(rng)
            if (shuffledOrder == BearSize.entries) {
                shuffledOrder = listOf(BearSize.MEDIUM, BearSize.SMALL, BearSize.LARGE)
            }
            r.copy(initialOrder = shuffledOrder)
        }
    }
    val dailyCtx = LocalDailySessionContext.current
    val strings = AppStringsProvider.get(language)

    var inIntroStage by remember(dailyCtx?.quickReview) { mutableStateOf(dailyCtx?.quickReview != true) }
    var roundIndex by remember { mutableIntStateOf(0) }
    var earnedStars by remember { mutableIntStateOf(0) }
    var isLevelComplete by remember { mutableStateOf(false) }

    var currentStep by remember { mutableStateOf(SortStep.PICK_DOLL) }
    var heldBear by remember { mutableStateOf<BearSize?>(null) }
    var placedBears by remember { mutableStateOf<Set<BearSize>>(emptySet()) }
    var wrongShakeSlot by remember { mutableStateOf<BearSize?>(null) }
    var wrongAttemptsOnSlot by remember { mutableIntStateOf(0) }
    var isTransitioning by remember { mutableStateOf(false) }

    val sortRoundVoice = LocalizedText(
        "帮三只小熊找到合适大小的木椅子坐好吧！",
        "Help the three bears sit on the right-sized wooden chairs!",
        "くまさんにぴったりのいすをみつけてあげよう！",
        "곰돌이들에게 딱 맞는 크기의 의자를 찾아주세요!",
        "¡Ayuda a los osos a sentarse en su silla!",
        "Aide les ours à trouver la bonne chaise !",
        "幫三隻小熊找到合適大小的木椅子坐好吧！",
        "Giúp ba chú gấu ngồi đúng chiếc ghế vừa cỡ nhé!",
        "Ajude os ursinhos a sentarem na cadeira certa!"
    )

    val scope = rememberCoroutineScope()
    val currentRound = logicRounds[roundIndex.coerceIn(0, logicRounds.lastIndex.coerceAtLeast(0))]
    val activeRoundVoice = (currentRound.spokenPrompt ?: sortRoundVoice).get(language)
    val activeRoundPromptKey = currentRound.promptAudioKey ?: "logic_sort_round_prompt"

    val isGuidedPractice = roundIndex == 0
    val showRescuePointer = !isGuidedPractice && wrongAttemptsOnSlot >= 2
    val nextGuidedBearToPick = remember(placedBears) {
        BearSize.entries.firstOrNull { it !in placedBears }
    }

    val dollRequesters = remember(roundIndex, sessionSeed) { BearSize.entries.associateWith { FocusRequester() } }
    val slotRequesters = remember(roundIndex, sessionSeed) { BearSize.entries.associateWith { FocusRequester() } }
    var suppressAutoDollVoice by remember(inIntroStage, roundIndex, sessionSeed) { mutableStateOf(true) }
    var suppressAutoSlotVoice by remember(inIntroStage, roundIndex, sessionSeed) { mutableStateOf(false) }

    fun placeStepPromptFor(bear: BearSize): Pair<String, String> = when (bear) {
        BearSize.LARGE -> LocalizedText(
            "选好大熊啦！按左右键找一把最大的大木椅，再按确认键坐下吧！",
            "Big Bear is ready! Use Left and Right to pick the Big Chair, then press OK!",
            "おおきいくまだよ！左右でおおきいいすをえらんでOKをおそう！",
            "큰 곰이에요! 좌우로 가장 큰 의자를 골라 확인을 눌러요!"
        ).get(language) to "logic_sort_place_large"
        BearSize.MEDIUM -> LocalizedText(
            "选好中熊啦！按左右键找一把大小正合适的中木椅，按确认键坐下吧！",
            "Medium Bear is ready! Pick the Medium Chair and press OK!",
            "ちゅうくらいのくまだよ！ぴったりのいすをえらんでOKをおそう！",
            "중간 곰이에요! 딱 맞는 중간 의자를 골라 확인을 눌러요!"
        ).get(language) to "logic_sort_place_medium"
        BearSize.SMALL -> LocalizedText(
            "选好小熊啦！按左右键找一把最小的小木椅，再按确认键坐下吧！",
            "Small Bear is ready! Pick the Small Chair and press OK!",
            "ちいさいくまだよ！ちいさいいすをえらんでOKをおそう！",
            "작은 곰이에요! 가장 작은 의자를 골라 확인을 눌러요!"
        ).get(language) to "logic_sort_place_small"
    }

    val stageStrip: @Composable () -> Unit = {
        TeachStageStrip(
            current = when {
                inIntroStage -> TeachStageStep.WATCH
                isGuidedPractice -> TeachStageStep.FOLLOW
                else -> TeachStageStep.QUIZ
            },
            watchLabel = LocalizedText("认", "Meet", "みる", "보기", "Ver", "Voir", "認", "Xem", "Ver").get(language),
            followLabel = LocalizedText("跟", "Try", "まね", "따라", "Seguir", "Suivre", "跟", "Theo", "Seguir").get(language),
            quizLabel = LocalizedText("测", "Quiz", "テスト", "퀴즈", "Quiz", "Quiz", "測", "Đố", "Quiz").get(language),
            accentColor = IslandLogicMain
        )
    }

    BackHandler {
        if (!isLevelComplete && !inIntroStage && currentStep == SortStep.PLACE_SLOT && heldBear != null) {
            heldBear = null
            suppressAutoDollVoice = true
            currentStep = SortStep.PICK_DOLL
            audioManager.speakByKey(activeRoundVoice, activeRoundPromptKey)
        } else {
            audioManager.speakByKey(strings.backToHomeVoice, "back_to_home")
            onBackToHome()
        }
    }

    LaunchedEffect(inIntroStage, roundIndex, currentStep, placedBears, isLevelComplete) {
        if (isLevelComplete || inIntroStage) return@LaunchedEffect
        delay(110L)
        if (currentStep == SortStep.PICK_DOLL) {
            val preferred = if (isGuidedPractice && nextGuidedBearToPick != null) {
                nextGuidedBearToPick
            } else {
                currentRound.initialOrder.firstOrNull { it !in placedBears }
            }
            preferred?.let { runCatching { dollRequesters[it]?.requestFocus() } }
        } else {
            val preferredSlot = if ((isGuidedPractice || showRescuePointer) && heldBear != null && heldBear !in placedBears) {
                heldBear
            } else {
                BearSize.entries.firstOrNull { it !in placedBears }
            }
            preferredSlot?.let { runCatching { slotRequesters[it]?.requestFocus() } }
        }
    }

    LaunchedEffect(inIntroStage, roundIndex, isLevelComplete, language, sessionSeed) {
        if (!isLevelComplete && !inIntroStage) {
            wrongAttemptsOnSlot = 0
            suppressAutoDollVoice = true
            audioManager.speakByKey(activeRoundVoice, activeRoundPromptKey)
        }
    }

    StorybookTvScaffold {
        if (isLevelComplete) {
            StickerRewardStage(
                language = language,
                audioManager = audioManager,
                sticker = StickerId.BEAR_TRIO,
                earnedStars = logicRounds.size,
                accentColor = IslandLogicMain,
                onGrantReward = { onLevelCompleted(logicRounds.size) },
                onBackToHome = onBackToHome,
                onReplay = {
                    sessionSeed += 1
                    inIntroStage = true
                    roundIndex = 0
                    earnedStars = 0
                    isLevelComplete = false
                    placedBears = emptySet()
                    heldBear = null
                    wrongAttemptsOnSlot = 0
                    currentStep = SortStep.PICK_DOLL
                    isTransitioning = false
                }
            )
        } else if (inIntroStage) {
            InteractiveBearChairsIntroStage(
                language = language,
                audioManager = audioManager,
                introOverride = loadedPack.intro,
                topBarTitle = levelTitle.get(language),
                earnedStars = earnedStars,
                totalStars = logicRounds.size,
                stageBadge = stageStrip,
                bodyColor = currentRound.bodyColor,
                bellyColor = currentRound.bellyColor,
                isInputLocked = isTransitioning,
                onFinishedIntro = {
                    inIntroStage = false
                }
            )
        } else {
            val shortBubbleTitle = if (currentStep == SortStep.PICK_DOLL) {
                (currentRound.promptTitle ?: LocalizedText(
                    "第一步：按左右键选一只小熊，按 OK 抱起它",
                    "Step 1: Pick a Bear and press OK",
                    "くまをえらんでOKをおそう",
                    "곰돌이를 골라 확인을 눌러요",
                    "Elige un oso y pulsa OK",
                    "Choisis un ours et appuie sur OK"
                )).get(language)
            } else {
                val bearLbl = heldBear?.label?.get(language) ?: ""
                LocalizedText(
                    "第二步：帮${bearLbl}选一把合适的木椅子坐下吧！",
                    "Step 2: Pick the right chair for $bearLbl!",
                    "${bearLbl}にぴったりのいすをえらぼう！",
                    "${bearLbl}에게 맞는 의자를 골라주세요!"
                ).get(language)
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .onPreviewKeyEvent { ev ->
                        if (ev.type == KeyEventType.KeyUp && ev.key == Key.DirectionUp && !isTransitioning) {
                            audioManager.playFocusTick()
                            val activeHeld = heldBear
                            if (currentStep == SortStep.PLACE_SLOT && activeHeld != null) {
                                val (line, key) = placeStepPromptFor(activeHeld)
                                audioManager.speakByKey(line, key)
                            } else {
                                audioManager.speakByKey(activeRoundVoice, activeRoundPromptKey)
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
                    accentColor = IslandLogicMain,
                    earnedStars = earnedStars,
                    totalStars = logicRounds.size,
                    centerContent = stageStrip
                )

                MascotPromptBubble(
                    title = shortBubbleTitle,
                    subtitle = null,
                    accentColor = IslandLogicMain
                )

                // 上排：大 → 中 → 小 三把真实比例木椅子（落座后显示小熊稳稳坐在木椅上）
                VoiceChoiceGroup(enabled = currentStep == SortStep.PLACE_SLOT && !isTransitioning) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(26.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.Bottom
                ) {
                    BearSize.entries.forEach { slotSize ->
                        val isFilled = slotSize in placedBears
                        var isChairFocused by remember(roundIndex, slotSize) { mutableStateOf(false) }
                        val shakeOffset = remember(roundIndex, slotSize) { Animatable(0f) }
                        val isShaking = wrongShakeSlot == slotSize
                        LaunchedEffect(isShaking) {
                            if (isShaking) {
                                listOf(-16f, 16f, -10f, 10f, 0f).forEach { target ->
                                    shakeOffset.animateTo(target, animationSpec = tween(75))
                                }
                            }
                        }

                        val chairPointer = when {
                            isFilled -> GuidedPointerMode.CELEBRATE
                            currentStep == SortStep.PLACE_SLOT &&
                                heldBear == slotSize &&
                                (isGuidedPractice || showRescuePointer) -> GuidedPointerMode.FULL_BOUNCE
                            else -> GuidedPointerMode.NONE
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            GuidedCardPointer(
                                mode = chairPointer,
                                accentColor = IslandLogicMain,
                                isCardFocused = isChairFocused
                            )

                            val slotFocus = slotRequesters.getValue(slotSize)
                            ToyFocusCard(
                                modifier = Modifier
                                    .focusRequester(slotFocus)
                                    .focusProperties {
                                        up = slotFocus
                                        down = slotFocus
                                    }
                                    .width(196.dp)
                                    .height(136.dp)
                                    .offset { IntOffset(shakeOffset.value.roundToInt(), 0) },
                                baseColor = if (isFilled) Color(0xFFEDF8F0) else CreamCard,
                                depthColor = if (isFilled) Color(0xFF9ED4B2) else CreamBorder,
                                cornerRadius = 28.dp,
                                focusedScale = if (currentStep == SortStep.PLACE_SLOT && !isFilled) 1.09f else 1.02f,
                                selectedRingColor = if (chairPointer == GuidedPointerMode.FULL_BOUNCE) IslandLogicMain else null,
                                voiceAliases = slotSize.slotLabel.voiceAliases(language) + slotSize.label.voiceAliases(language),
                                onFocusStateChanged = { isChairFocused = it },
                                onFocused = {
                                    if (currentStep == SortStep.PLACE_SLOT && !isTransitioning) {
                                        if (suppressAutoSlotVoice) {
                                            suppressAutoSlotVoice = false
                                        } else {
                                            audioManager.playFocusTick()
                                            audioManager.speakByKey(slotSize.slotLabel.get(language), slotSize.slotAudioKey)
                                        }
                                    }
                                },
                                onSelected = {
                                    if (currentStep != SortStep.PLACE_SLOT || isTransitioning || isFilled) return@ToyFocusCard
                                    val picking = heldBear ?: return@ToyFocusCard
                                    if (picking == slotSize) {
                                        val updatedPlaced = placedBears + slotSize
                                        placedBears = updatedPlaced
                                        heldBear = null
                                        wrongAttemptsOnSlot = 0
                                        audioManager.playSuccessChime()

                                        if (updatedPlaced.size == BearSize.entries.size) {
                                            isTransitioning = true
                                            earnedStars = (roundIndex + 1).coerceAtMost(logicRounds.size)
                                            audioManager.speakEncouragement(language)
                                            scope.launch {
                                                audioManager.awaitVoiceAndToddlerBuffer()
                                                if (roundIndex + 1 < logicRounds.size) {
                                                    roundIndex += 1
                                                    placedBears = emptySet()
                                                    currentStep = SortStep.PICK_DOLL
                                                } else {
                                                    isLevelComplete = true
                                                }
                                                isTransitioning = false
                                            }
                                        } else {
                                            currentStep = SortStep.PICK_DOLL
                                        }
                                    } else {
                                        wrongShakeSlot = slotSize
                                        wrongAttemptsOnSlot += 1
                                        val (placeLine, placeKey) = placeStepPromptFor(picking)
                                        audioManager.speakWrongThenReplayQuestion(
                                            scope = scope,
                                            language = language,
                                            questionFallback = placeLine,
                                            questionRawKey = placeKey
                                        )
                                        scope.launch {
                                            delay(650L)
                                            wrongShakeSlot = null
                                        }
                                    }
                                }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(bottom = 8.dp),
                                    contentAlignment = Alignment.BottomCenter
                                ) {
                                    StorybookWoodenChairCanvas(
                                        accentColor = IslandLogicMain,
                                        modifier = Modifier.size(slotSize.chairDrawSize)
                                    )
                                    if (isFilled) {
                                        CuteBearDollIllustration(
                                            bodyColor = currentRound.bodyColor,
                                            bellyColor = currentRound.bellyColor,
                                            modifier = Modifier
                                                .size(slotSize.dollSize)
                                                .offset(y = (-8).dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                }

                // 下排：地毯上等待入座的三只小熊（零文字标签，纯靠大中小视觉感知）
                VoiceChoiceGroup(enabled = currentStep == SortStep.PICK_DOLL && !isTransitioning) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(26.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.Bottom
                ) {
                    currentRound.initialOrder.forEach { bearSize ->
                        val isPlaced = bearSize in placedBears
                        val isHeld = heldBear == bearSize
                        var isBearFocused by remember(roundIndex, bearSize) { mutableStateOf(false) }
                        val liftOffset by animateDpAsState(
                            targetValue = if (isHeld) (-12).dp else 0.dp,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                            label = "bear_lift"
                        )

                        val bearPointer = when {
                            isPlaced -> GuidedPointerMode.NONE
                            currentStep == SortStep.PICK_DOLL &&
                                isGuidedPractice &&
                                bearSize == nextGuidedBearToPick -> GuidedPointerMode.FULL_BOUNCE
                            else -> GuidedPointerMode.NONE
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            GuidedCardPointer(
                                mode = bearPointer,
                                accentColor = IslandLogicMain,
                                isCardFocused = isBearFocused
                            )

                            val dollFocus = dollRequesters.getValue(bearSize)
                            ToyFocusCard(
                                modifier = Modifier
                                    .focusRequester(dollFocus)
                                    .focusProperties {
                                        up = dollFocus
                                        down = dollFocus
                                    }
                                    .width(196.dp)
                                    .height(126.dp)
                                    .offset(y = liftOffset)
                                    .alpha(if (isPlaced) 0.24f else 1f),
                                baseColor = if (isHeld) Color(0xFFFFF4D1) else CreamCard,
                                depthColor = if (isHeld) FocusRingGold else CreamBorder,
                                cornerRadius = 28.dp,
                                focusedScale = if (!isPlaced && currentStep == SortStep.PICK_DOLL) 1.10f else 1.0f,
                                selectedRingColor = when {
                                    isHeld -> FocusRingGold
                                    bearPointer == GuidedPointerMode.FULL_BOUNCE -> IslandLogicMain
                                    else -> null
                                },
                                voiceAliases = bearSize.label.voiceAliases(language),
                                onFocusStateChanged = { isBearFocused = it },
                                onFocused = {
                                    if (!isPlaced && currentStep == SortStep.PICK_DOLL && !isTransitioning) {
                                        if (suppressAutoDollVoice) {
                                            suppressAutoDollVoice = false
                                        } else {
                                            audioManager.playFocusTick()
                                            audioManager.speakByKey(bearSize.label.get(language), bearSize.bearAudioKey)
                                        }
                                    }
                                },
                                onSelected = {
                                    if (isPlaced || isTransitioning) return@ToyFocusCard
                                    heldBear = bearSize
                                    wrongAttemptsOnSlot = 0
                                    suppressAutoSlotVoice = true
                                    currentStep = SortStep.PLACE_SLOT
                                    audioManager.playFocusTick()
                                    val (placeVoice, placeKey) = placeStepPromptFor(bearSize)
                                    audioManager.speakByKey(placeVoice, placeKey)
                                }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(bottom = 8.dp),
                                    contentAlignment = Alignment.BottomCenter
                                ) {
                                    if (!isPlaced) {
                                        CuteBearDollIllustration(
                                            bodyColor = currentRound.bodyColor,
                                            bellyColor = currentRound.bellyColor,
                                            modifier = Modifier.size(bearSize.dollSize)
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
 * 第一幕「先认」——《三只小熊找椅子》趣味因果情景剧场（单焦点按 OK 推进）：
 * - 第 1 次按 OK：大熊先好奇去坐最小的小木椅 -> 小椅子咯吱乱晃坐不下（✕），随后欢跳坐上左边大木椅（✓）！
 * - 第 2 次按 OK：中熊跳上中木椅、小熊跳上小木椅，三只小熊按「大 → 中 → 小」整齐排座欢呼！
 * - 第 3 次按 OK：进入第二幕跟着排座！
 */
@Composable
private fun InteractiveBearChairsIntroStage(
    language: AppLanguage,
    audioManager: KidsAudioManager,
    introOverride: LogicSortExternalIntroSpec? = null,
    topBarTitle: String,
    earnedStars: Int,
    totalStars: Int,
    stageBadge: @Composable () -> Unit,
    bodyColor: Color,
    bellyColor: Color,
    isInputLocked: Boolean,
    onFinishedIntro: () -> Unit
) {
    val stageFocus = remember { FocusRequester() }
    val scope = rememberCoroutineScope()

    // 0 = 待试坐；1 = 大熊试错小椅后坐稳大椅；2 = 三只小熊全部对号入座！
    var sceneStep by remember { mutableIntStateOf(0) }
    var isAnimating by remember { mutableStateOf(false) }

    val smallChairWobble = remember { Animatable(0f) }
    val bigBearTryWrong = remember { Animatable(0f) }
    val bigBearSeated = remember { Animatable(0f) }
    val restBearsSeated = remember { Animatable(0f) }
    val allHop = remember { Animatable(0f) }
    var showWrongMarkOnSmall by remember { mutableStateOf(false) }

    val inviteVoice = remember(language) {
        LocalizedText(
            zh = "房间里有大、中、小三把木椅子！按一下确认键，看看大熊坐哪把椅子呢？",
            en = "Look at the Big, Medium, and Small chairs! Press OK to see where Big Bear sits!",
            ja = "おおきいいす、ちゅうくらいのいす、ちいさいいすがあるよ！OK をおしてみてね！",
            ko = "큰 의자, 중간 의자, 작은 의자가 있어요! 확인 버튼을 눌러 큰 곰이 어디 앉는지 봐요!",
            es = "¡Mira las sillas grande, mediana y pequeña! Pulsa OK.",
            fr = "Regarde la grande, la moyenne et la petite chaise ! Appuie sur OK.",
            zhTw = "房間裡有大、中、小三把木椅子！按一下確認鍵，看看大熊坐哪把椅子呢？",
            vi = "Có ghế to, ghế vừa và ghế nhỏ! Bấm OK xem Gấu Lớn ngồi ghế nào nhé!",
            pt = "Olha a cadeira grande, média e pequena! Aperte OK!"
        ).get(language)
    }

    val wrongThenBigVoice = remember(language) {
        LocalizedText(
            zh = "哎呀，小椅子太小啦，坐不下！大熊要坐最大的大椅子，刚刚好！再按一下确认键吧！",
            en = "Oops, the small chair is too tiny! Big Bear fits right on the Big Chair! Press OK again!",
            ja = "ちいさいいすにはすわれないね！おおきいくまはおおきいいすにぴったり！もういちど OK をおそう！",
            ko = "아이코, 작은 의자는 너무 작아요! 큰 곰은 큰 의자에 딱 맞아요! 한 번 더 확인을 눌러요!",
            es = "¡La silla pequeña es muy chica! ¡El oso grande va en la silla grande!",
            fr = "La petite chaise est trop petite ! Le grand ours va sur la grande chaise !",
            zhTw = "哎呀，小椅子太小啦，坐不下！大熊要坐最大的大椅子，剛剛好！再按一下確認鍵吧！",
            vi = "Ghế nhỏ chật quá! Gấu Lớn ngồi ghế to vừa xinh! Bấm OK tiếp nhé!",
            pt = "A cadeira pequena é muito pequenininha! O Urso Grande senta na cadeira grande!"
        ).get(language)
    }

    val allSeatedVoice = remember(language) {
        LocalizedText(
            zh = "中熊坐中椅子，小熊坐小椅子！大、中、小排得真整齐！",
            en = "Medium Bear on the medium chair, Small Bear on the small chair! Big, medium, small!",
            ja = "ちゅうくらいのいすと、ちいさいいすにもすわれたね！じゅんばんにぴったり！",
            ko = "중간 곰은 중간 의자, 작은 곰은 작은 의자에 앉았어요! 참 잘했어요!",
            es = "¡Grande, mediano y pequeño en orden!",
            fr = "Grand, moyen et petit, bien rangés !",
            zhTw = "中熊坐中椅子，小熊坐小椅子！大、中、小排得真整齊！",
            vi = "Gấu Vừa ngồi ghế vừa, Gấu Nhỏ ngồi ghế nhỏ! Đúng thứ tự rồi!",
            pt = "Grande, médio e pequeno, todos sentadinhos!"
        ).get(language)
    }

    val finalBodyColor = introOverride?.bodyColor ?: bodyColor
    val finalBellyColor = introOverride?.bellyColor ?: bellyColor
    val finalInviteVoice = introOverride?.inviteVoice?.get(language) ?: inviteVoice
    val finalInviteKey = introOverride?.inviteAudioKey ?: "logic_sort_intro_invite"
    val finalStep1Voice = introOverride?.step1Voice?.get(language) ?: wrongThenBigVoice
    val finalStep1Key = introOverride?.step1AudioKey ?: "logic_sort_intro_step1"
    val finalStep2Voice = introOverride?.step2Voice?.get(language) ?: allSeatedVoice
    val finalStep2Key = introOverride?.step2AudioKey ?: "logic_sort_intro_step2"

    LaunchedEffect(Unit) {
        delay(80L)
        runCatching { stageFocus.requestFocus() }
        audioManager.speakByKey(finalInviteVoice, finalInviteKey)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .onPreviewKeyEvent { ev ->
                if (ev.type == KeyEventType.KeyUp && ev.key == Key.DirectionUp) {
                    audioManager.playFocusTick()
                    val (replay, key) = when (sceneStep) {
                        0 -> finalInviteVoice to finalInviteKey
                        1 -> finalStep1Voice to finalStep1Key
                        else -> finalStep2Voice to finalStep2Key
                    }
                    audioManager.speakByKey(replay, key)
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
            accentColor = IslandLogicMain,
            earnedStars = earnedStars,
            totalStars = totalStars,
            centerContent = stageBadge
        )

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            GuidedCardPointer(
                mode = if (sceneStep < 2) GuidedPointerMode.FULL_BOUNCE else GuidedPointerMode.CELEBRATE,
                accentColor = IslandLogicMain,
                isCardFocused = false
            )

            ToyFocusCard(
                modifier = Modifier
                    .focusRequester(stageFocus)
                    .width(760.dp)
                    .height(314.dp),
                baseColor = Color(0xFFFDF8FF),
                depthColor = IslandLogicMain.copy(alpha = 0.55f),
                cornerRadius = 38.dp,
                focusedScale = 1.03f,
                selectedRingColor = IslandLogicMain,
                onSelected = {
                    if (isInputLocked || isAnimating) return@ToyFocusCard
                    when (sceneStep) {
                        0 -> {
                            isAnimating = true
                            scope.launch {
                                audioManager.playFocusTick()
                                audioManager.speakByKey(finalStep1Voice, finalStep1Key)
                                // 1. 大熊先凑到右边小椅子试坐 -> 小椅子滑稽摇晃打 ✕
                                bigBearTryWrong.animateTo(1f, tween(280, easing = FastOutSlowInEasing))
                                showWrongMarkOnSmall = true
                                listOf(-12f, 12f, -9f, 9f, 0f).forEach { deg ->
                                    smallChairWobble.animateTo(deg, tween(65))
                                }
                                delay(260L)
                                // 2. 大熊欢快跳回左边大木椅稳稳坐下！
                                showWrongMarkOnSmall = false
                                bigBearTryWrong.snapTo(0f)
                                audioManager.playSuccessChime()
                                bigBearSeated.animateTo(
                                    targetValue = 1f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                )
                                sceneStep = 1
                                isAnimating = false
                            }
                        }
                        1 -> {
                            isAnimating = true
                            scope.launch {
                                audioManager.playSuccessChime()
                                restBearsSeated.animateTo(
                                    targetValue = 1f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                )
                                allHop.animateTo(-12f, tween(120))
                                allHop.animateTo(0f, tween(150))
                                audioManager.speakByKey(finalStep2Voice, finalStep2Key)
                                sceneStep = 2
                                isAnimating = false
                            }
                        }
                        else -> {
                            isAnimating = true
                            audioManager.playFocusTick()
                            onFinishedIntro()
                        }
                    }
                }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0xFFF6F1FF), Color(0xFFFFF8EE), Color(0xFFEBD7BE))
                            )
                        )
                ) {
                    // 木屋地板与温暖椭圆编织地毯
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawRect(
                            color = Color(0xFFDAB084),
                            topLeft = Offset(0f, size.height * 0.76f),
                            size = Size(size.width, size.height * 0.24f)
                        )
                        drawOval(
                            color = IslandLogicMain.copy(alpha = 0.18f),
                            topLeft = Offset(size.width * 0.10f, size.height * 0.79f),
                            size = Size(size.width * 0.80f, size.height * 0.16f)
                        )
                    }

                    // 三把按「大 → 中 → 小」排列的木椅子舞台
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 54.dp, vertical = 28.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        // 1. 左：大木椅 + 大熊
                        Box(
                            contentAlignment = Alignment.BottomCenter,
                            modifier = Modifier
                                .width(172.dp)
                                .height(228.dp)
                        ) {
                            if (bigBearSeated.value > 0.6f) {
                                RotatingSunburst(
                                    color = IslandLogicMain,
                                    modifier = Modifier
                                        .size(168.dp)
                                        .align(Alignment.Center)
                                )
                            }
                            StorybookWoodenChairCanvas(
                                accentColor = IslandLogicMain,
                                modifier = Modifier.size(134.dp)
                            )
                            if (bigBearSeated.value > 0.01f) {
                                val hopArc = -36f * sin((bigBearSeated.value * Math.PI).toFloat())
                                CuteBearDollIllustration(
                                    bodyColor = finalBodyColor,
                                    bellyColor = finalBellyColor,
                                    modifier = Modifier
                                        .size(124.dp)
                                        .offset {
                                            IntOffset(0, ((hopArc + allHop.value - 12f) * density).roundToInt())
                                        }
                                )
                            }
                        }

                        // 2. 中：中木椅 + 中熊
                        Box(
                            contentAlignment = Alignment.BottomCenter,
                            modifier = Modifier
                                .width(156.dp)
                                .height(228.dp)
                        ) {
                            if (restBearsSeated.value > 0.6f) {
                                RotatingSunburst(
                                    color = IslandLogicMain,
                                    modifier = Modifier
                                        .size(144.dp)
                                        .align(Alignment.BottomCenter)
                                )
                            }
                            StorybookWoodenChairCanvas(
                                accentColor = IslandLogicMain,
                                modifier = Modifier.size(102.dp)
                            )
                            if (restBearsSeated.value > 0.01f) {
                                val hopArc = -32f * sin((restBearsSeated.value * Math.PI).toFloat())
                                CuteBearDollIllustration(
                                    bodyColor = finalBodyColor,
                                    bellyColor = finalBellyColor,
                                    modifier = Modifier
                                        .size(96.dp)
                                        .graphicsLayer {
                                            scaleX = restBearsSeated.value
                                            scaleY = restBearsSeated.value
                                        }
                                        .offset {
                                            IntOffset(0, ((hopArc + allHop.value - 10f) * density).roundToInt())
                                        }
                                )
                            }
                        }

                        // 3. 右：小木椅（大熊试坐时摇晃打 ✕；第 2 拍小熊稳稳坐上）
                        Box(
                            contentAlignment = Alignment.BottomCenter,
                            modifier = Modifier
                                .width(148.dp)
                                .height(228.dp)
                        ) {
                            if (restBearsSeated.value > 0.6f) {
                                RotatingSunburst(
                                    color = IslandLogicMain,
                                    modifier = Modifier
                                        .size(124.dp)
                                        .align(Alignment.BottomCenter)
                                )
                            }
                            StorybookWoodenChairCanvas(
                                accentColor = IslandLogicMain,
                                modifier = Modifier
                                    .size(76.dp)
                                    .graphicsLayer { rotationZ = smallChairWobble.value }
                            )

                            // 第 0 拍尚未按键或试坐小椅的大熊
                            if (bigBearSeated.value == 0f) {
                                val wrongT = bigBearTryWrong.value
                                CuteBearDollIllustration(
                                    bodyColor = finalBodyColor,
                                    bellyColor = finalBellyColor,
                                    modifier = Modifier
                                        .size(122.dp)
                                        .offset {
                                            IntOffset(
                                                ((28f - 28f * wrongT) * density).roundToInt(),
                                                ((-10f * wrongT) * density).roundToInt()
                                            )
                                        }
                                        .graphicsLayer { rotationZ = smallChairWobble.value * 0.6f }
                                )
                            }

                            if (showWrongMarkOnSmall) {
                                ChairStatusBadge(
                                    isWrong = true,
                                    modifier = Modifier
                                        .size(34.dp)
                                        .align(Alignment.TopEnd)
                                        .offset(y = 36.dp)
                                )
                            }

                            if (restBearsSeated.value > 0.01f) {
                                val hopArc = -28f * sin((restBearsSeated.value * Math.PI).toFloat())
                                CuteBearDollIllustration(
                                    bodyColor = finalBodyColor,
                                    bellyColor = finalBellyColor,
                                    modifier = Modifier
                                        .size(72.dp)
                                        .graphicsLayer {
                                            scaleX = restBearsSeated.value
                                            scaleY = restBearsSeated.value
                                        }
                                        .offset {
                                            IntOffset(0, ((hopArc + allHop.value - 8f) * density).roundToInt())
                                        }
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
 * 立体绘本木椅子插画（圆润木靠背 + 彩色软坐垫 + 四条稳固木椅腿），不同尺寸下一眼可辨大、中、小。
 */
@Composable
private fun StorybookWoodenChairCanvas(
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val woodLight = Color(0xFFD99B62)
        val woodDark = Color(0xFFA26735)
        val cushion = lerp(accentColor, Color.White, 0.35f)

        // 落地阴影
        drawOval(
            color = Color(0xFF3E2A19).copy(alpha = 0.16f),
            topLeft = Offset(w * 0.14f, h * 0.89f),
            size = Size(w * 0.72f, h * 0.09f)
        )

        // 椅子圆拱高靠背
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(woodLight, woodDark)),
            topLeft = Offset(w * 0.20f, h * 0.08f),
            size = Size(w * 0.60f, h * 0.56f),
            cornerRadius = CornerRadius(w * 0.18f, w * 0.18f)
        )
        drawRoundRect(
            color = lerp(woodLight, Color.White, 0.25f),
            topLeft = Offset(w * 0.28f, h * 0.16f),
            size = Size(w * 0.44f, h * 0.34f),
            cornerRadius = CornerRadius(w * 0.12f, w * 0.12f)
        )

        // 四条木椅腿
        drawRoundRect(woodDark, Offset(w * 0.18f, h * 0.62f), Size(w * 0.11f, h * 0.30f), CornerRadius(6f, 6f))
        drawRoundRect(woodDark, Offset(w * 0.71f, h * 0.62f), Size(w * 0.11f, h * 0.30f), CornerRadius(6f, 6f))
        drawRoundRect(woodLight, Offset(w * 0.27f, h * 0.64f), Size(w * 0.09f, h * 0.24f), CornerRadius(5f, 5f))
        drawRoundRect(woodLight, Offset(w * 0.64f, h * 0.64f), Size(w * 0.09f, h * 0.24f), CornerRadius(5f, 5f))

        // 柔软绘本坐垫 + 木座框
        drawRoundRect(
            color = woodDark,
            topLeft = Offset(w * 0.12f, h * 0.58f),
            size = Size(w * 0.76f, h * 0.13f),
            cornerRadius = CornerRadius(12f, 12f)
        )
        drawRoundRect(
            color = cushion,
            topLeft = Offset(w * 0.15f, h * 0.53f),
            size = Size(w * 0.70f, h * 0.10f),
            cornerRadius = CornerRadius(12f, 12f)
        )
    }
}

@Composable
private fun ChairStatusBadge(
    isWrong: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val c = Offset(size.width / 2f, size.height / 2f)
        val r = size.minDimension * 0.44f
        drawCircle(color = Color.White, radius = r + 3.5f, center = c)
        drawCircle(color = if (isWrong) Color(0xFFEF5B5B) else IslandLogicMain, radius = r, center = c)
        if (isWrong) {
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
        } else {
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
        }
    }
}
