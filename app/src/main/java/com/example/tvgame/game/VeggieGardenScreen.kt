package com.example.tvgame.game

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tvgame.audio.KidsAudioManager
import com.example.tvgame.data.StickerId
import com.example.tvgame.i18n.AppLanguage
import com.example.tvgame.i18n.AppStringsProvider
import com.example.tvgame.i18n.LocalizedText
import com.example.tvgame.ui.components.CelebrationConfettiOverlay
import com.example.tvgame.ui.components.ExternalBitmapArtwork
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
import com.example.tvgame.ui.components.drawClayOval
import com.example.tvgame.ui.components.drawClayRoundBlock
import com.example.tvgame.ui.components.drawClaySphere
import com.example.tvgame.ui.components.drawPictureBookGroundShadow
import com.example.tvgame.ui.theme.CreamCard
import com.example.tvgame.ui.theme.FocusRingGold
import com.example.tvgame.ui.theme.OutlineWarm
import com.example.tvgame.ui.theme.StarGold
import com.example.tvgame.ui.theme.TextWarmDark
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * 蔬果岛 6 大分龄螺旋植物与饮食百科主题（2 岁认识蔬菜与水果 → 3 岁地上地下藤蔓生长与切面果核 → 4 岁彩虹营养分类 → 5–6 岁从农田到餐桌食物来源）
 */
enum class GardenLessonMode(
    val accentColor: Color,
    val introRawKey: String,
    val revealRawKey: String,
    val showcaseArt: GardenArtKind
) {
    CRUNCHY_VEGGIES(
        accentColor = Color(0xFF52A853),
        introRawKey = "garden_veggie_intro",
        revealRawKey = "garden_veggie_reveal",
        showcaseArt = GardenArtKind.TOMATO
    ),
    SWEET_FRUITS(
        accentColor = Color(0xFFE65C7B),
        introRawKey = "garden_fruit_intro",
        revealRawKey = "garden_fruit_reveal",
        showcaseArt = GardenArtKind.STRAWBERRY
    ),
    WHERE_THEY_GROW(
        accentColor = Color(0xFFD97D2B),
        introRawKey = "garden_grow_intro",
        revealRawKey = "garden_grow_reveal",
        showcaseArt = GardenArtKind.CARROT
    ),
    SLICED_SECRETS(
        accentColor = Color(0xFFE0575B),
        introRawKey = "garden_slice_intro",
        revealRawKey = "garden_slice_reveal",
        showcaseArt = GardenArtKind.SLICE_WATERMELON
    ),
    RAINBOW_NUTRITION(
        accentColor = Color(0xFF3E9C66),
        introRawKey = "garden_color_intro",
        revealRawKey = "garden_color_reveal",
        showcaseArt = GardenArtKind.BROCCOLI
    ),
    FARM_TO_TABLE(
        accentColor = Color(0xFFE09F24),
        introRawKey = "garden_cook_intro",
        revealRawKey = "garden_cook_reveal",
        showcaseArt = GardenArtKind.CORN
    )
}

/**
 * 蔬果岛 28 种 3D 黏土绘本矢量图元（新鲜蔬菜、香甜水果、果肉横切面、生长环境与农田餐桌美食）
 */
enum class GardenArtKind(
    val shortTitle: LocalizedText
) {
    TOMATO(LocalizedText("红番茄", "Red Tomato")),
    CARROT(LocalizedText("胡萝卜", "Carrot")),
    BROCCOLI(LocalizedText("西兰花", "Broccoli")),
    CORN(LocalizedText("甜玉米", "Sweet Corn")),
    EGGPLANT(LocalizedText("紫茄子", "Eggplant")),
    CUCUMBER(LocalizedText("脆黄瓜", "Cucumber")),
    POTATO(LocalizedText("圆土豆", "Potato")),
    PUMPKIN(LocalizedText("大南瓜", "Pumpkin")),
    PEA_POD(LocalizedText("青豌豆", "Green Peas")),
    WHITE_RADISH(LocalizedText("白萝卜", "White Radish")),
    STRAWBERRY(LocalizedText("甜草莓", "Strawberry")),
    WATERMELON(LocalizedText("大西瓜", "Watermelon")),
    APPLE(LocalizedText("红苹果", "Red Apple")),
    BANANA(LocalizedText("黄香蕉", "Banana")),
    GRAPES(LocalizedText("紫葡萄", "Grapes")),
    ORANGE(LocalizedText("甜橙子", "Sweet Orange")),
    PINEAPPLE(LocalizedText("金菠萝", "Pineapple")),
    KIWI(LocalizedText("猕猴桃", "Kiwi Fruit")),
    SLICE_WATERMELON(LocalizedText("红瓤西瓜", "Watermelon Slice")),
    SLICE_APPLE_STAR(LocalizedText("星星苹果心", "Apple Core")),
    SLICE_KIWI(LocalizedText("绿心猕猴桃", "Sliced Kiwi")),
    SLICE_ORANGE(LocalizedText("多汁橙瓣", "Orange Slice")),
    GROW_UNDERGROUND(LocalizedText("泥土地下", "Underground Soil")),
    GROW_ORCHARD_TREE(LocalizedText("高高果树", "Fruit Tree")),
    GROW_GARDEN_VINE(LocalizedText("田园藤架", "Garden Vine")),
    FOOD_POPCORN(LocalizedText("香脆爆米花", "Popcorn")),
    FOOD_TOMATO_SAUCE(LocalizedText("酸甜番茄酱", "Tomato Sauce")),
    FOOD_FRUIT_JUICE(LocalizedText("鲜榨果汁", "Fresh Juice"));

    val optionAudioKey: String
        get() = "garden_opt_${name.lowercase()}"
}

internal data class GardenCardOption(
    val id: String,
    val art: GardenArtKind,
    val label: LocalizedText = art.shortTitle,
    val spokenName: LocalizedText = art.shortTitle,
    val audioKey: String = art.optionAudioKey,
    val imageToken: String? = null
)

internal data class GardenRoundSpec(
    val id: String,
    val isGuided: Boolean,
    val badgeArt: GardenArtKind,
    val promptTitle: LocalizedText,
    val spokenPrompt: LocalizedText,
    val options: List<GardenCardOption>,
    val correctId: String,
    val promptRawKey: String = "garden_${id}_prompt",
    val badgeImage: String? = null
)

/**
 * 蔬果岛核心引擎 `VEGGIE_GARDEN`（三幕式蒙氏「认 → 跟 → 测」3D 黏土田园蔬果百科剧场）：
 * - 第一幕（认）：拨开菜园绿叶或轻轻拔起泥土果实，亲手按 `OK` 采摘今日主角蔬果；
 * - 第二幕（跟）：弹跳引导箭头零挫败感示范观察颜色、切面或生长位置；
 * - 第三幕（测）：按 `sessionSeed` 随机抽选 3–4 道正式题，题目语音永远先行，连续 2 次失误自动点亮救援箭头。
 */
@Composable
fun VeggieGardenScreen(
    language: AppLanguage,
    audioManager: KidsAudioManager,
    mode: GardenLessonMode,
    levelTitle: LocalizedText,
    rewardSticker: StickerId = StickerId.VEGGIE_GARDENER,
    isCapstone: Boolean = false,
    contentManifest: String? = null,
    onLevelCompleted: (stars: Int) -> Unit,
    onBackToHome: () -> Unit
) {
    val context = LocalContext.current
    val externalPack = remember(contentManifest, mode) {
        contentManifest?.let { GameContentJsonLoader.loadVeggieGardenPack(context, it, fallbackMode = mode) }
    }
    val effectiveMode = externalPack?.mode ?: mode
    val dailyCtx = LocalDailySessionContext.current
    val isQuickReview = dailyCtx?.quickReview == true
    val strings = AppStringsProvider.get(language)
    var sessionSeed by remember(effectiveMode, contentManifest, isCapstone) { mutableIntStateOf(Random.nextInt()) }
    val rounds = remember(effectiveMode, externalPack, isCapstone, isQuickReview, sessionSeed) {
        if (externalPack != null) {
            val base = if (isQuickReview) {
                externalPack.rounds.filter { !it.isGuided }.ifEmpty { externalPack.rounds }
            } else {
                externalPack.rounds
            }
            val rng = Random(sessionSeed)
            base.map { spec -> spec.copy(options = spec.options.shuffled(rng)) }
        } else {
            buildVeggieGardenRounds(
                mode = effectiveMode,
                seed = sessionSeed,
                isQuickReview = isQuickReview,
                isCapstone = isCapstone
            )
        }
    }
    val totalStars = remember(rounds) { rounds.count { !it.isGuided }.coerceAtLeast(1) }
    val scope = rememberCoroutineScope()

    var inIntro by remember(isQuickReview, effectiveMode, contentManifest) { mutableStateOf(!isQuickReview) }
    var roundIndex by remember(effectiveMode, contentManifest, isQuickReview, sessionSeed) { mutableIntStateOf(0) }
    var earnedStars by remember(effectiveMode, contentManifest, sessionSeed) { mutableIntStateOf(0) }
    var isComplete by remember(effectiveMode, contentManifest, sessionSeed) { mutableStateOf(false) }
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
            watchLabel = LocalizedText("认", "Harvest", "みる", "보기").get(language),
            followLabel = LocalizedText("跟", "Try", "まね", "따라").get(language),
            quizLabel = LocalizedText("测", "Quiz", "テスト", "퀴즈").get(language),
            accentColor = effectiveMode.accentColor,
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
                sticker = rewardSticker,
                earnedStars = totalStars,
                accentColor = effectiveMode.accentColor,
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
            InteractiveGardenDiscoveryStage(
                language = language,
                audioManager = audioManager,
                mode = effectiveMode,
                introOverride = externalPack?.intro,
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
                modifier = Modifier
                    .fillMaxSize()
                    .onPreviewKeyEvent { ev ->
                        if (ev.type == KeyEventType.KeyUp && ev.key == Key.DirectionUp) {
                            audioManager.playFocusTick()
                            audioManager.speakByKey(
                                currentRound.spokenPrompt.get(language),
                                currentRound.promptRawKey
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
                    islandTitle = levelTitle.get(language),
                    accentColor = effectiveMode.accentColor,
                    earnedStars = earnedStars,
                    totalStars = totalStars,
                    centerContent = stageStrip
                )

                MascotPromptBubble(
                    title = currentRound.promptTitle.get(language),
                    subtitle = null,
                    accentColor = effectiveMode.accentColor,
                    leadingContent = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LittleBearAvatar(
                                cheer = celebratingId != null,
                                modifier = Modifier.size(52.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFFFFAF0))
                                    .border(2.5.dp, effectiveMode.accentColor.copy(alpha = 0.72f), CircleShape)
                                    .padding(4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                GardenArtwork(
                                    art = currentRound.badgeArt,
                                    imageToken = currentRound.badgeImage,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                )

                key(sessionSeed, roundIndex, currentRound.id) {
                    VoiceChoiceGroup(enabled = !isTransitioning && celebratingId == null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(26.dp, Alignment.CenterHorizontally),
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
                                label = "garden_dim"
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
                                    accentColor = effectiveMode.accentColor,
                                    isCardFocused = isFocused
                                )

                                ToyFocusCard(
                                    modifier = (if (idx == 0) Modifier.focusRequester(firstFocus) else Modifier)
                                        .width(210.dp)
                                        .height(202.dp)
                                        .offset { IntOffset(shakeX.value.roundToInt(), hopY.value.roundToInt()) },
                                    baseColor = if (isCelebrating) Color(0xFFFFF8DC) else CreamCard,
                                    depthColor = if (isCelebrating) FocusRingGold else effectiveMode.accentColor.copy(alpha = 0.45f),
                                    cornerRadius = 32.dp,
                                    focusedScale = 1.09f,
                                    selectedRingColor = when {
                                        isCelebrating -> StarGold
                                        pointerMode == GuidedPointerMode.FULL_BOUNCE -> effectiveMode.accentColor
                                        else -> null
                                    },
                                    voiceAliases = opt.spokenName.voiceAliases(language) + opt.label.voiceAliases(language),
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
                                            audioManager.speakWrongThenReplayQuestion(
                                                scope = scope,
                                                language = language,
                                                questionFallback = currentRound.spokenPrompt.get(language),
                                                questionRawKey = currentRound.promptRawKey
                                            )
                                            scope.launch {
                                                delay(620L)
                                                wrongShakeId = null
                                            }
                                        }
                                    }
                                ) { cardFocused ->
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 12.dp, vertical = 10.dp)
                                            .graphicsLayer {
                                                alpha = if (cardFocused && dimmed) 0.78f else alphaAnim
                                            },
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxWidth(),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (isCelebrating) {
                                                RotatingSunburst(
                                                    color = StarGold,
                                                    modifier = Modifier.size(148.dp)
                                                )
                                            }
                                            GardenArtwork(
                                                art = opt.art,
                                                imageToken = opt.imageToken,
                                                modifier = Modifier.size(124.dp)
                                            )
                                        }

                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(
                                                    if (cardFocused) effectiveMode.accentColor
                                                    else effectiveMode.accentColor.copy(alpha = 0.13f)
                                                )
                                                .padding(horizontal = 8.dp, vertical = 4.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = opt.label.get(language),
                                                fontSize = 17.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (cardFocused) Color.White else TextWarmDark,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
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
private fun InteractiveGardenDiscoveryStage(
    language: AppLanguage,
    audioManager: KidsAudioManager,
    mode: GardenLessonMode,
    introOverride: GardenExternalIntroSpec? = null,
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
    val revealProgress = remember { Animatable(0f) }

    val inviteVoice = remember(mode, language) {
        when (mode) {
            GardenLessonMode.CRUNCHY_VEGGIES -> LocalizedText(
                "欢迎来到阳光菜园！翠绿的菜叶下面结满了新鲜蔬菜，按一下确认键，拨开叶子摘菜吧！",
                "Welcome to Sunny Veggie Patch! Press OK to part the green leaves and harvest fresh veggies!"
            )
            GardenLessonMode.SWEET_FRUITS -> LocalizedText(
                "果园里飘来甜甜的果香啦！按一下确认键，拨开绿叶看看熟透了什么香甜水果吧！",
                "Sweet smells fill the orchard! Press OK to part the leaves and pick a juicy fruit!"
            )
            GardenLessonMode.WHERE_THEY_GROW -> LocalizedText(
                "植物生长真奇妙！有的长在树上，有的藏在泥土里，按一下确认键，拔出地下的小宝贝吧！",
                "Plants grow in amazing places! Press OK to pull a crunchy root veggie right out of the soil!"
            )
            GardenLessonMode.SLICED_SECRETS -> LocalizedText(
                "蔬果切开里面藏着什么秘密呢？按一下确认键，切开圆滚滚的大西瓜看看里面的果肉吧！",
                "What hides inside fruits? Press OK to slice open the round watermelon and peek inside!"
            )
            GardenLessonMode.RAINBOW_NUTRITION -> LocalizedText(
                "红橙黄绿紫，彩虹蔬果营养多！按一下确认键，请出像绿色小树一样的健康蔬菜小卫士吧！",
                "Rainbow veggies and fruits make us strong! Press OK to meet the little green tree veggie!"
            )
            GardenLessonMode.FARM_TO_TABLE -> LocalizedText(
                "餐桌上的美味是从哪儿来的呢？按一下确认键，剥开玉米苞叶看看金灿灿的甜玉米吧！",
                "Where does yummy table food come from? Press OK to husk the golden sweet corn!"
            )
        }.get(language)
    }

    val revealVoice = remember(mode, language) {
        when (mode) {
            GardenLessonMode.CRUNCHY_VEGGIES -> LocalizedText(
                "哇！红彤彤、戴绿叶小帽子的红番茄摘下来啦！再按确认键认识更多新鲜蔬菜吧！",
                "Yay! Bright Red Tomato with a green leaf cap is ready! Press OK to meet more veggies!"
            )
            GardenLessonMode.SWEET_FRUITS -> LocalizedText(
                "好香甜呀！红亮亮缀满小芝麻点的甜草莓熟透啦！再按确认键采摘更多美味水果吧！",
                "So sweet! Juicy Red Strawberry is ripe and ready! Press OK to pick more yummy fruits!"
            )
            GardenLessonMode.WHERE_THEY_GROW -> LocalizedText(
                "嘿哟拔出来啦！橙红脆甜的胡萝卜原来长在泥土下面！再按确认键探索蔬果生长的家吧！",
                "Heave-ho! Crunchy orange Carrot grows underground in the soil! Press OK to explore!"
            )
            GardenLessonMode.SLICED_SECRETS -> LocalizedText(
                "咔嚓切开啦！绿皮大西瓜里面是红红的果瓤和黑黑的西瓜籽！再按确认键猜猜果肉切面吧！",
                "Slice! Inside green Watermelon is bright red flesh and black seeds! Press OK to match slices!"
            )
            GardenLessonMode.RAINBOW_NUTRITION -> LocalizedText(
                "找到啦！像绿色蓬松小树一样的西兰花营养超丰富！再按确认键搭配彩虹营养餐盘吧！",
                "Found it! Green Broccoli looks like a tiny tree packed with vitamins! Press OK to play!"
            )
            GardenLessonMode.FARM_TO_TABLE -> LocalizedText(
                "金灿灿的甜玉米登场啦！它还能爆成香脆爆米花呢！再按确认键体验农田到餐桌吧！",
                "Golden Sweet Corn is here, ready to pop into crunchy popcorn! Press OK to match farm foods!"
            )
        }.get(language)
    }

    val stageBanner = remember(step, language) {
        if (step == 0) {
            LocalizedText("🥕 按确认键亲手采摘田园蔬果！", "🥕 Press OK to harvest from the garden!").get(language)
        } else {
            LocalizedText("★ 丰收啦！再按确认键开始蔬果互动！", "★ Fresh harvest! Press OK to start playing!").get(language)
        }
    }

    val finalInviteVoice = introOverride?.inviteVoice?.get(language) ?: inviteVoice
    val finalIntroRawKey = introOverride?.inviteAudioKey ?: mode.introRawKey
    val finalRevealVoice = introOverride?.revealVoice?.get(language) ?: revealVoice
    val finalRevealRawKey = introOverride?.revealAudioKey ?: mode.revealRawKey
    val finalShowcaseArt = introOverride?.showcaseArt ?: mode.showcaseArt

    LaunchedEffect(Unit) {
        delay(80L)
        runCatching { stageFocus.requestFocus() }
        audioManager.speakByKey(finalInviteVoice, finalIntroRawKey)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .onPreviewKeyEvent { ev ->
                if (ev.type == KeyEventType.KeyUp && ev.key == Key.DirectionUp) {
                    audioManager.playFocusTick()
                    if (step == 0) {
                        audioManager.speakByKey(finalInviteVoice, finalIntroRawKey)
                    } else {
                        audioManager.speakByKey(finalRevealVoice, finalRevealRawKey)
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
            accentColor = mode.accentColor,
            earnedStars = earnedStars,
            totalStars = totalStars,
            centerContent = stageBadge
        )

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            GuidedCardPointer(
                mode = if (step == 0) GuidedPointerMode.FULL_BOUNCE else GuidedPointerMode.CELEBRATE,
                accentColor = mode.accentColor,
                isCardFocused = false
            )

            ToyFocusCard(
                modifier = Modifier
                    .focusRequester(stageFocus)
                    .width(756.dp)
                    .height(314.dp),
                baseColor = Color(0xFFFFFAF0),
                depthColor = mode.accentColor.copy(alpha = 0.58f),
                cornerRadius = 38.dp,
                focusedScale = 1.03f,
                selectedRingColor = mode.accentColor,
                onSelected = {
                    if (isInputLocked || isAnimating) return@ToyFocusCard
                    if (step == 0) {
                        isAnimating = true
                        scope.launch {
                            audioManager.playFocusTick()
                            revealProgress.animateTo(
                                targetValue = 1f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            )
                            audioManager.playSuccessChime()
                            audioManager.speakByKey(finalRevealVoice, finalRevealRawKey)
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
                                colors = listOf(Color(0xFFFFF4DC), Color(0xFFFFFBF2), Color(0xFFE0F4CB))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    val t = revealProgress.value
                    if (t > 0.55f) {
                        RotatingSunburst(
                            color = StarGold,
                            modifier = Modifier.size(236.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 14.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color.White.copy(alpha = 0.92f))
                            .border(2.dp, mode.accentColor.copy(alpha = 0.65f), RoundedCornerShape(20.dp))
                            .padding(horizontal = 20.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = stageBanner,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = TextWarmDark,
                            maxLines = 1
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 42.dp, vertical = 20.dp)
                            .padding(top = 24.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val defaultCompanionArt = when (mode) {
                            GardenLessonMode.CRUNCHY_VEGGIES -> GardenArtKind.CUCUMBER
                            GardenLessonMode.SWEET_FRUITS -> GardenArtKind.APPLE
                            GardenLessonMode.WHERE_THEY_GROW -> GardenArtKind.GROW_UNDERGROUND
                            GardenLessonMode.SLICED_SECRETS -> GardenArtKind.WATERMELON
                            GardenLessonMode.RAINBOW_NUTRITION -> GardenArtKind.TOMATO
                            GardenLessonMode.FARM_TO_TABLE -> GardenArtKind.FOOD_POPCORN
                        }
                        val companionArt = introOverride?.companionArt ?: defaultCompanionArt
                        Box(
                            modifier = Modifier
                                .size(132.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.88f))
                                .border(3.dp, mode.accentColor.copy(alpha = 0.45f), CircleShape)
                                .padding(14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            GardenArtwork(
                                art = companionArt,
                                imageToken = introOverride?.companionImage,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        // 中央：田园菜畦绿叶与松软泥土随 t 向两侧拨开，新鲜 3D 蔬果跃出
                        Box(
                            modifier = Modifier.size(196.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            GardenArtwork(
                                art = finalShowcaseArt,
                                imageToken = introOverride?.showcaseImage,
                                modifier = Modifier
                                    .size(164.dp)
                                    .graphicsLayer {
                                        val s = 0.68f + 0.36f * t
                                        scaleX = s
                                        scaleY = s
                                        alpha = 0.35f + 0.65f * t
                                    }
                            )

                            if (t < 0.96f) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val w = size.width
                                    val h = size.height
                                    val slide = w * 0.48f * t
                                    drawClayOval(
                                        topLeft = Offset(w * 0.04f - slide, h * 0.24f),
                                        ovalSize = Size(w * 0.50f, h * 0.54f),
                                        baseColor = Color(0xFF5DBE54)
                                    )
                                    drawClayOval(
                                        topLeft = Offset(w * 0.46f + slide, h * 0.24f),
                                        ovalSize = Size(w * 0.50f, h * 0.54f),
                                        baseColor = Color(0xFF439A46)
                                    )
                                    drawClayOval(
                                        topLeft = Offset(w * 0.14f, h * 0.62f + slide * 0.6f),
                                        ovalSize = Size(w * 0.72f, h * 0.26f),
                                        baseColor = Color(0xFF9C6644)
                                    )
                                }
                            }
                        }

                        LittleBearAvatar(
                            cheer = step >= 1,
                            modifier = Modifier.size(88.dp)
                        )
                    }
                }
            }
        }

        RemoteGuideBar(hints = listOf("● OK", "▲ 🔊", "↩"))
    }
}

@Composable
private fun GardenArtwork(
    art: GardenArtKind,
    imageToken: String? = null,
    modifier: Modifier = Modifier
) {
    if (!imageToken.isNullOrBlank()) {
        ExternalBitmapArtwork(
            tokenOrPath = imageToken,
            modifier = modifier,
            fallback = { VeggieGardenArtCanvas(art = art, modifier = modifier) }
        )
    } else {
        VeggieGardenArtCanvas(art = art, modifier = modifier)
    }
}

/**
 * 3D 黏土田园蔬菜水果与生长切面图元绘制画布
 */
@Composable
fun VeggieGardenArtCanvas(
    art: GardenArtKind,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawPictureBookGroundShadow(w * 0.50f, h * 0.90f, w * 0.62f, h * 0.09f, alpha = 0.16f)

        when (art) {
            GardenArtKind.TOMATO -> {
                drawClaySphere(Offset(w * 0.50f, h * 0.55f), w * 0.31f, Color(0xFFE63946))
                for (aDeg in listOf(-40.0, 0.0, 40.0, 140.0, -140.0)) {
                    val a = aDeg * PI / 180.0
                    drawOval(
                        color = Color(0xFF47A75A),
                        topLeft = Offset(w * 0.44f + (w * 0.08f * cos(a)).toFloat(), h * 0.24f + (h * 0.04f * sin(a)).toFloat()),
                        size = Size(w * 0.12f, h * 0.07f)
                    )
                }
                drawRoundRect(Color(0xFF2D8A4E), Offset(w * 0.48f, h * 0.16f), Size(w * 0.045f, h * 0.11f), CornerRadius(4f, 4f))
            }

            GardenArtKind.CARROT -> {
                drawClayOval(Offset(w * 0.36f, h * 0.10f), Size(w * 0.12f, h * 0.19f), Color(0xFF52B765))
                drawClayOval(Offset(w * 0.49f, h * 0.10f), Size(w * 0.12f, h * 0.19f), Color(0xFF3E9C59))
                val body = Path().apply {
                    moveTo(w * 0.30f, h * 0.28f)
                    lineTo(w * 0.70f, h * 0.28f)
                    lineTo(w * 0.50f, h * 0.86f)
                    close()
                }
                drawPath(body, Brush.verticalGradient(listOf(Color(0xFFFF9F1C), Color(0xFFE85D04))))
                drawLine(Color(0xFFC84B00), Offset(w * 0.40f, h * 0.44f), Offset(w * 0.54f, h * 0.44f), (w * 0.024f).coerceAtLeast(1.1f), StrokeCap.Round)
                drawLine(Color(0xFFC84B00), Offset(w * 0.44f, h * 0.60f), Offset(w * 0.56f, h * 0.60f), (w * 0.024f).coerceAtLeast(1.1f), StrokeCap.Round)
            }

            GardenArtKind.BROCCOLI -> {
                drawClayRoundBlock(Offset(w * 0.40f, h * 0.50f), Size(w * 0.20f, h * 0.34f), Color(0xFF8BD37B), cornerRadius = w * 0.07f)
                drawClaySphere(Offset(w * 0.32f, h * 0.42f), w * 0.17f, Color(0xFF3E9C59))
                drawClaySphere(Offset(w * 0.68f, h * 0.42f), w * 0.17f, Color(0xFF3E9C59))
                drawClaySphere(Offset(w * 0.50f, h * 0.32f), w * 0.21f, Color(0xFF52B765))
            }

            GardenArtKind.CORN -> {
                drawClayOval(Offset(w * 0.34f, h * 0.14f), Size(w * 0.32f, h * 0.66f), Color(0xFFFFD43B))
                for (cy in listOf(0.28f, 0.40f, 0.52f)) {
                    for (cx in listOf(0.43f, 0.50f, 0.57f)) {
                        drawCircle(Color(0xFFF4A21D), radius = w * 0.028f, center = Offset(w * cx, h * cy))
                    }
                }
                val leftHusk = Path().apply {
                    moveTo(w * 0.50f, h * 0.84f); quadraticTo(w * 0.20f, h * 0.62f, w * 0.24f, h * 0.36f); quadraticTo(w * 0.38f, h * 0.58f, w * 0.50f, h * 0.84f); close()
                }
                val rightHusk = Path().apply {
                    moveTo(w * 0.50f, h * 0.84f); quadraticTo(w * 0.80f, h * 0.62f, w * 0.76f, h * 0.36f); quadraticTo(w * 0.62f, h * 0.58f, w * 0.50f, h * 0.84f); close()
                }
                drawPath(leftHusk, Color(0xFF52B765))
                drawPath(rightHusk, Color(0xFF3E9C59))
            }

            GardenArtKind.EGGPLANT -> {
                drawClayOval(Offset(w * 0.28f, h * 0.24f), Size(w * 0.44f, h * 0.60f), Color(0xFF7B2CBF))
                drawClayOval(Offset(w * 0.36f, h * 0.16f), Size(w * 0.28f, h * 0.14f), Color(0xFF52B765))
                drawRoundRect(Color(0xFF3E9C59), Offset(w * 0.47f, h * 0.08f), Size(w * 0.06f, h * 0.11f), CornerRadius(4f, 4f))
            }

            GardenArtKind.CUCUMBER -> {
                drawClayRoundBlock(Offset(w * 0.36f, h * 0.14f), Size(w * 0.28f, h * 0.70f), Color(0xFF47A75A), cornerRadius = w * 0.14f)
                listOf(0.45f to 0.28f, 0.55f to 0.44f, 0.44f to 0.60f, 0.56f to 0.72f).forEach { (px, py) ->
                    drawCircle(Color(0xFF95D5B2), radius = w * 0.025f, center = Offset(w * px, h * py))
                }
                drawClaySphere(Offset(w * 0.50f, h * 0.13f), w * 0.048f, Color(0xFFFFD43B))
            }

            GardenArtKind.POTATO -> {
                drawClayOval(Offset(w * 0.18f, h * 0.28f), Size(w * 0.64f, h * 0.48f), Color(0xFFD4A373))
                listOf(0.34f to 0.44f, 0.58f to 0.40f, 0.48f to 0.60f, 0.66f to 0.58f).forEach { (px, py) ->
                    drawCircle(Color(0xFF9C6644), radius = w * 0.024f, center = Offset(w * px, h * py))
                }
            }

            GardenArtKind.PUMPKIN -> {
                drawRoundRect(Color(0xFF52B765), Offset(w * 0.46f, h * 0.16f), Size(w * 0.08f, h * 0.16f), CornerRadius(6f, 6f))
                drawClayOval(Offset(w * 0.14f, h * 0.30f), Size(w * 0.32f, h * 0.52f), Color(0xFFE8711A))
                drawClayOval(Offset(w * 0.54f, h * 0.30f), Size(w * 0.32f, h * 0.52f), Color(0xFFE8711A))
                drawClayOval(Offset(w * 0.30f, h * 0.28f), Size(w * 0.40f, h * 0.56f), Color(0xFFFF8C24))
            }

            GardenArtKind.PEA_POD -> {
                drawClayOval(Offset(w * 0.14f, h * 0.34f), Size(w * 0.72f, h * 0.34f), Color(0xFF47A75A))
                for (px in listOf(0.32f, 0.50f, 0.68f)) {
                    drawClaySphere(Offset(w * px, h * 0.51f), w * 0.095f, Color(0xFF95E06C))
                }
            }

            GardenArtKind.WHITE_RADISH -> {
                drawClayOval(Offset(w * 0.36f, h * 0.10f), Size(w * 0.12f, h * 0.19f), Color(0xFF52B765))
                drawClayOval(Offset(w * 0.50f, h * 0.10f), Size(w * 0.12f, h * 0.19f), Color(0xFF3E9C59))
                drawClayOval(Offset(w * 0.30f, h * 0.26f), Size(w * 0.40f, h * 0.58f), Color(0xFFFFFDF8))
            }

            GardenArtKind.STRAWBERRY -> {
                val berry = Path().apply {
                    moveTo(w * 0.50f, h * 0.86f)
                    quadraticTo(w * 0.16f, h * 0.56f, w * 0.26f, h * 0.30f)
                    quadraticTo(w * 0.50f, h * 0.22f, w * 0.74f, h * 0.30f)
                    quadraticTo(w * 0.84f, h * 0.56f, w * 0.50f, h * 0.86f)
                    close()
                }
                drawPath(berry, Brush.verticalGradient(listOf(Color(0xFFFF4D6D), Color(0xFFD90429))))
                drawClayOval(Offset(w * 0.32f, h * 0.18f), Size(w * 0.36f, h * 0.13f), Color(0xFF52B765))
                listOf(0.38f to 0.42f, 0.58f to 0.42f, 0.50f to 0.54f, 0.42f to 0.66f, 0.58f to 0.64f).forEach { (sx, sy) ->
                    drawCircle(Color(0xFFFFE680), radius = w * 0.020f, center = Offset(w * sx, h * sy))
                }
            }

            GardenArtKind.WATERMELON -> {
                drawClaySphere(Offset(w * 0.50f, h * 0.52f), w * 0.33f, Color(0xFF3E9C59))
                for (dx in listOf(-0.14f, 0.0f, 0.14f)) {
                    drawArc(
                        color = Color(0xFF1E5631),
                        startAngle = -75f,
                        sweepAngle = 150f,
                        useCenter = false,
                        topLeft = Offset(w * (0.34f + dx), h * 0.23f),
                        size = Size(w * 0.32f, h * 0.58f),
                        style = Stroke(width = (w * 0.036f).coerceAtLeast(1.4f), cap = StrokeCap.Round)
                    )
                }
            }

            GardenArtKind.APPLE -> {
                drawClaySphere(Offset(w * 0.43f, h * 0.55f), w * 0.24f, Color(0xFFE63946))
                drawClaySphere(Offset(w * 0.57f, h * 0.55f), w * 0.24f, Color(0xFFEF476F))
                drawRoundRect(Color(0xFF7D4F2B), Offset(w * 0.48f, h * 0.16f), Size(w * 0.05f, h * 0.16f), CornerRadius(4f, 4f))
                drawClayOval(Offset(w * 0.53f, h * 0.18f), Size(w * 0.18f, h * 0.10f), Color(0xFF52B765))
            }

            GardenArtKind.BANANA -> {
                drawArc(
                    color = Color(0xFFFFD43B),
                    startAngle = 20f,
                    sweepAngle = 140f,
                    useCenter = false,
                    topLeft = Offset(w * 0.18f, h * 0.18f),
                    size = Size(w * 0.64f, h * 0.58f),
                    style = Stroke(width = w * 0.18f, cap = StrokeCap.Round)
                )
                drawCircle(Color(0xFF8D5B38), radius = w * 0.04f, center = Offset(w * 0.22f, h * 0.57f))
            }

            GardenArtKind.GRAPES -> {
                drawClayOval(Offset(w * 0.44f, h * 0.14f), Size(w * 0.18f, h * 0.10f), Color(0xFF52B765))
                listOf(
                    0.36f to 0.34f, 0.50f to 0.34f, 0.64f to 0.34f,
                    0.42f to 0.49f, 0.58f to 0.49f,
                    0.50f to 0.65f
                ).forEach { (gx, gy) ->
                    drawClaySphere(Offset(w * gx, h * gy), w * 0.105f, Color(0xFF8338EC))
                }
            }

            GardenArtKind.ORANGE -> {
                drawClaySphere(Offset(w * 0.50f, h * 0.54f), w * 0.31f, Color(0xFFFF8C24))
                drawClayOval(Offset(w * 0.50f, h * 0.18f), Size(w * 0.18f, h * 0.10f), Color(0xFF52B765))
                drawCircle(Color(0xFFE06D06), radius = w * 0.022f, center = Offset(w * 0.60f, h * 0.52f))
                drawCircle(Color(0xFFE06D06), radius = w * 0.022f, center = Offset(w * 0.54f, h * 0.64f))
            }

            GardenArtKind.PINEAPPLE -> {
                drawClayOval(Offset(w * 0.34f, h * 0.10f), Size(w * 0.12f, h * 0.22f), Color(0xFF3E9C59))
                drawClayOval(Offset(w * 0.54f, h * 0.10f), Size(w * 0.12f, h * 0.22f), Color(0xFF3E9C59))
                drawClayOval(Offset(w * 0.44f, h * 0.08f), Size(w * 0.12f, h * 0.24f), Color(0xFF52B765))
                drawClayOval(Offset(w * 0.26f, h * 0.28f), Size(w * 0.48f, h * 0.56f), Color(0xFFFFB703))
                drawLine(Color(0xFFD97706), Offset(w * 0.34f, h * 0.42f), Offset(w * 0.66f, h * 0.68f), (w * 0.022f).coerceAtLeast(1.1f))
                drawLine(Color(0xFFD97706), Offset(w * 0.66f, h * 0.42f), Offset(w * 0.34f, h * 0.68f), (w * 0.022f).coerceAtLeast(1.1f))
            }

            GardenArtKind.KIWI -> {
                drawClayOval(Offset(w * 0.22f, h * 0.26f), Size(w * 0.56f, h * 0.52f), Color(0xFFA67C52))
                drawCircle(Color(0xFF7D5A38), radius = w * 0.045f, center = Offset(w * 0.50f, h * 0.28f))
            }

            GardenArtKind.SLICE_WATERMELON -> {
                drawArc(Color(0xFF3E9C59), 0f, 180f, true, Offset(w * 0.12f, h * 0.16f), Size(w * 0.76f, h * 0.68f))
                drawArc(Color(0xFFFF4D6D), 0f, 180f, true, Offset(w * 0.18f, h * 0.22f), Size(w * 0.64f, h * 0.56f))
                listOf(0.38f to 0.58f, 0.50f to 0.64f, 0.62f to 0.58f).forEach { (sx, sy) ->
                    drawCircle(OutlineWarm, radius = w * 0.024f, center = Offset(w * sx, h * sy))
                }
            }

            GardenArtKind.SLICE_APPLE_STAR -> {
                drawClaySphere(Offset(w * 0.50f, h * 0.52f), w * 0.33f, Color(0xFFE63946))
                drawCircle(Color(0xFFFFF8E3), radius = w * 0.28f, center = Offset(w * 0.50f, h * 0.52f))
                for (i in 0 until 5) {
                    val a = (-90.0 + i * 72.0) * PI / 180.0
                    drawOval(
                        color = Color(0xFF6C3B1C),
                        topLeft = Offset(w * 0.47f + (w * 0.08f * cos(a)).toFloat(), h * 0.49f + (h * 0.08f * sin(a)).toFloat()),
                        size = Size(w * 0.06f, h * 0.06f)
                    )
                }
            }

            GardenArtKind.SLICE_KIWI -> {
                drawClaySphere(Offset(w * 0.50f, h * 0.52f), w * 0.32f, Color(0xFF9C6F44))
                drawCircle(Color(0xFF80ED99), radius = w * 0.27f, center = Offset(w * 0.50f, h * 0.52f))
                drawCircle(Color(0xFFFFF8E8), radius = w * 0.10f, center = Offset(w * 0.50f, h * 0.52f))
                for (i in 0 until 8) {
                    val a = (i * 45.0) * PI / 180.0
                    drawCircle(
                        OutlineWarm,
                        radius = w * 0.018f,
                        center = Offset(w * 0.50f + (w * 0.15f * cos(a)).toFloat(), h * 0.52f + (h * 0.15f * sin(a)).toFloat())
                    )
                }
            }

            GardenArtKind.SLICE_ORANGE -> {
                drawClaySphere(Offset(w * 0.50f, h * 0.52f), w * 0.32f, Color(0xFFFF8C24))
                drawCircle(Color(0xFFFFF3D6), radius = w * 0.27f, center = Offset(w * 0.50f, h * 0.52f))
                drawCircle(Color(0xFFFFA94D), radius = w * 0.23f, center = Offset(w * 0.50f, h * 0.52f))
                for (i in 0 until 3) {
                    val a = (i * 60.0) * PI / 180.0
                    drawLine(
                        Color(0xFFFFF3D6),
                        Offset(w * 0.50f - (w * 0.24f * cos(a)).toFloat(), h * 0.52f - (h * 0.24f * sin(a)).toFloat()),
                        Offset(w * 0.50f + (w * 0.24f * cos(a)).toFloat(), h * 0.52f + (h * 0.24f * sin(a)).toFloat()),
                        strokeWidth = (w * 0.025f).coerceAtLeast(1.1f)
                    )
                }
            }

            GardenArtKind.GROW_UNDERGROUND -> {
                drawClayRoundBlock(Offset(w * 0.14f, h * 0.42f), Size(w * 0.72f, h * 0.40f), Color(0xFF8D5B38), cornerRadius = w * 0.10f)
                drawClayOval(Offset(w * 0.36f, h * 0.24f), Size(w * 0.14f, h * 0.20f), Color(0xFF52B765))
                drawClayOval(Offset(w * 0.50f, h * 0.24f), Size(w * 0.14f, h * 0.20f), Color(0xFF3E9C59))
                drawCircle(Color(0xFFD4A373), radius = w * 0.045f, center = Offset(w * 0.34f, h * 0.62f))
                drawCircle(Color(0xFFD4A373), radius = w * 0.038f, center = Offset(w * 0.64f, h * 0.66f))
            }

            GardenArtKind.GROW_ORCHARD_TREE -> {
                drawClayRoundBlock(Offset(w * 0.42f, h * 0.48f), Size(w * 0.16f, h * 0.36f), Color(0xFF8D5B38), cornerRadius = w * 0.05f)
                drawClaySphere(Offset(w * 0.34f, h * 0.38f), w * 0.18f, Color(0xFF47A75A))
                drawClaySphere(Offset(w * 0.66f, h * 0.38f), w * 0.18f, Color(0xFF47A75A))
                drawClaySphere(Offset(w * 0.50f, h * 0.28f), w * 0.22f, Color(0xFF5DBE54))
                drawClaySphere(Offset(w * 0.38f, h * 0.34f), w * 0.055f, Color(0xFFE63946))
                drawClaySphere(Offset(w * 0.60f, h * 0.36f), w * 0.055f, Color(0xFFE63946))
            }

            GardenArtKind.GROW_GARDEN_VINE -> {
                drawRoundRect(Color(0xFFB57B45), Offset(w * 0.20f, h * 0.24f), Size(w * 0.07f, h * 0.58f), CornerRadius(6f, 6f))
                drawRoundRect(Color(0xFFB57B45), Offset(w * 0.73f, h * 0.24f), Size(w * 0.07f, h * 0.58f), CornerRadius(6f, 6f))
                drawRoundRect(Color(0xFFC98A4B), Offset(w * 0.16f, h * 0.30f), Size(w * 0.68f, h * 0.07f), CornerRadius(6f, 6f))
                drawArc(
                    color = Color(0xFF47A75A),
                    startAngle = 0f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(w * 0.26f, h * 0.28f),
                    size = Size(w * 0.48f, h * 0.26f),
                    style = Stroke(width = (w * 0.045f).coerceAtLeast(1.6f), cap = StrokeCap.Round)
                )
            }

            GardenArtKind.FOOD_POPCORN -> {
                for ((px, py) in listOf(0.34f to 0.34f, 0.50f to 0.26f, 0.66f to 0.34f, 0.42f to 0.40f, 0.58f to 0.40f)) {
                    drawClaySphere(Offset(w * px, h * py), w * 0.105f, Color(0xFFFFF6D6))
                }
                val cup = Path().apply {
                    moveTo(w * 0.24f, h * 0.44f); lineTo(w * 0.76f, h * 0.44f); lineTo(w * 0.68f, h * 0.84f); lineTo(w * 0.32f, h * 0.84f); close()
                }
                drawPath(cup, Color(0xFFE63946))
                drawRoundRect(Color.White, Offset(w * 0.46f, h * 0.44f), Size(w * 0.08f, h * 0.40f), CornerRadius(3f, 3f))
            }

            GardenArtKind.FOOD_TOMATO_SAUCE -> {
                drawClayRoundBlock(Offset(w * 0.28f, h * 0.30f), Size(w * 0.44f, h * 0.54f), Color(0xFFD92B3A), cornerRadius = w * 0.10f)
                drawClayRoundBlock(Offset(w * 0.34f, h * 0.18f), Size(w * 0.32f, h * 0.13f), Color(0xFF52B765), cornerRadius = w * 0.05f)
                drawClayRoundBlock(Offset(w * 0.34f, h * 0.46f), Size(w * 0.32f, h * 0.22f), Color(0xFFFFFAF0), cornerRadius = w * 0.05f)
                drawClaySphere(Offset(w * 0.50f, h * 0.57f), w * 0.068f, Color(0xFFE63946))
            }

            GardenArtKind.FOOD_FRUIT_JUICE -> {
                drawLine(Color(0xFFFF4D6D), Offset(w * 0.58f, h * 0.14f), Offset(w * 0.50f, h * 0.42f), strokeWidth = w * 0.055f, cap = StrokeCap.Round)
                drawClayRoundBlock(Offset(w * 0.28f, h * 0.30f), Size(w * 0.44f, h * 0.54f), Color(0xFFD8F3FF), cornerRadius = w * 0.09f)
                drawClayRoundBlock(Offset(w * 0.31f, h * 0.40f), Size(w * 0.38f, h * 0.41f), Color(0xFFFF758F), cornerRadius = w * 0.07f)
            }
        }
    }
}

internal fun buildVeggieGardenRounds(
    mode: GardenLessonMode,
    seed: Int = 0,
    isQuickReview: Boolean = false,
    isCapstone: Boolean = false
): List<GardenRoundSpec> {
    val rng = Random(seed xor (mode.ordinal * 65521))

    fun opt(art: GardenArtKind) = GardenCardOption(
        id = art.name.lowercase(),
        art = art
    )

    fun trio(target: GardenArtKind, d1: GardenArtKind, d2: GardenArtKind): List<GardenCardOption> =
        listOf(opt(target), opt(d1), opt(d2)).shuffled(rng)

    val (guided, quizPool) = when (mode) {
        GardenLessonMode.CRUNCHY_VEGGIES -> {
            val g = GardenRoundSpec(
                id = "veggie_g1",
                isGuided = true,
                badgeArt = GardenArtKind.TOMATO,
                promptTitle = LocalizedText("跟着选：摘下红彤彤的红番茄", "Follow: Pick the bright Red Tomato"),
                spokenPrompt = LocalizedText("跟着小箭头，摘下圆溜溜、头戴绿叶小帽子的红番茄吧！", "Follow the arrow and pick the round red tomato wearing a green leaf cap!"),
                options = listOf(opt(GardenArtKind.TOMATO), opt(GardenArtKind.CORN)).shuffled(rng),
                correctId = GardenArtKind.TOMATO.name.lowercase()
            )
            val pool = listOf(
                GardenRoundSpec(
                    id = "veggie_q1",
                    isGuided = false,
                    badgeArt = GardenArtKind.CARROT,
                    promptTitle = LocalizedText("小兔子最爱吃，哪根是橙红胡萝卜？", "Which veggie is the crunchy orange Carrot?"),
                    spokenPrompt = LocalizedText("头顶长绿叶、身体尖尖橙红色，哪一根是脆脆的胡萝卜？", "Pointy and orange with green leafy hair — which veggie is the carrot?"),
                    options = trio(GardenArtKind.CARROT, GardenArtKind.EGGPLANT, GardenArtKind.BROCCOLI),
                    correctId = GardenArtKind.CARROT.name.lowercase()
                ),
                GardenRoundSpec(
                    id = "veggie_q2",
                    isGuided = false,
                    badgeArt = GardenArtKind.BROCCOLI,
                    promptTitle = LocalizedText("像一棵绿色蓬松小树的是哪种蔬菜？", "Which veggie looks like a little green tree?"),
                    spokenPrompt = LocalizedText("仔细看看，哪一种蔬菜像一棵绿油油的蓬松小树呀？", "Look closely! Which healthy vegetable looks just like a fluffy green tree?"),
                    options = trio(GardenArtKind.BROCCOLI, GardenArtKind.TOMATO, GardenArtKind.CORN),
                    correctId = GardenArtKind.BROCCOLI.name.lowercase()
                ),
                GardenRoundSpec(
                    id = "veggie_q3",
                    isGuided = false,
                    badgeArt = GardenArtKind.CORN,
                    promptTitle = LocalizedText("裹着绿苞叶、排满金黄颗粒的是什么？", "Which veggie has rows of golden kernels?"),
                    spokenPrompt = LocalizedText("剥开绿衣裳，里面排着整整齐齐金黄颗粒的是哪根甜玉米？", "Peel back the green husk to see golden kernels! Find the sweet corn!"),
                    options = trio(GardenArtKind.CORN, GardenArtKind.EGGPLANT, GardenArtKind.CUCUMBER),
                    correctId = GardenArtKind.CORN.name.lowercase()
                ),
                GardenRoundSpec(
                    id = "veggie_q4",
                    isGuided = false,
                    badgeArt = GardenArtKind.EGGPLANT,
                    promptTitle = LocalizedText("披着紫亮亮外衣的是哪种蔬菜？", "Which vegetable wears a shiny purple coat?"),
                    spokenPrompt = LocalizedText("圆润修长、穿着紫色亮晶晶外衣的是哪一个紫茄子？", "Smooth and wearing a shiny purple coat — pick the eggplant!"),
                    options = trio(GardenArtKind.EGGPLANT, GardenArtKind.CARROT, GardenArtKind.PEA_POD),
                    correctId = GardenArtKind.EGGPLANT.name.lowercase()
                )
            )
            g to pool
        }

        GardenLessonMode.SWEET_FRUITS -> {
            val g = GardenRoundSpec(
                id = "fruit_g1",
                isGuided = true,
                badgeArt = GardenArtKind.STRAWBERRY,
                promptTitle = LocalizedText("跟着选：摘下缀满小点的红甜草莓", "Follow: Pick the sweet Red Strawberry"),
                spokenPrompt = LocalizedText("跟着小箭头，摘下红亮亮、带黄色小籽点的甜草莓吧！", "Follow the arrow to pick the bright red strawberry dotted with tiny seeds!"),
                options = listOf(opt(GardenArtKind.STRAWBERRY), opt(GardenArtKind.BANANA)).shuffled(rng),
                correctId = GardenArtKind.STRAWBERRY.name.lowercase()
            )
            val pool = listOf(
                GardenRoundSpec(
                    id = "fruit_q1",
                    isGuided = false,
                    badgeArt = GardenArtKind.WATERMELON,
                    promptTitle = LocalizedText("穿深浅绿条纹球衣的大水果是谁？", "Which big round fruit wears green stripes?"),
                    spokenPrompt = LocalizedText("圆滚滚像皮球，穿着深绿浅绿条纹衣服的是哪个大西瓜？", "Big and round like a ball with dark green stripes — find the watermelon!"),
                    options = trio(GardenArtKind.WATERMELON, GardenArtKind.BANANA, GardenArtKind.GRAPES),
                    correctId = GardenArtKind.WATERMELON.name.lowercase()
                ),
                GardenRoundSpec(
                    id = "fruit_q2",
                    isGuided = false,
                    badgeArt = GardenArtKind.GRAPES,
                    promptTitle = LocalizedText("一串串紫宝石一样抱在一起的是什么水果？", "Which fruit grows in a purple bunch?"),
                    spokenPrompt = LocalizedText("一颗颗圆溜溜的紫色小果子抱成一串，哪一串是紫葡萄？", "Little round purple berries hanging together in a bunch — pick the grapes!"),
                    options = trio(GardenArtKind.GRAPES, GardenArtKind.APPLE, GardenArtKind.PINEAPPLE),
                    correctId = GardenArtKind.GRAPES.name.lowercase()
                ),
                GardenRoundSpec(
                    id = "fruit_q3",
                    isGuided = false,
                    badgeArt = GardenArtKind.PINEAPPLE,
                    promptTitle = LocalizedText("头戴绿叶皇冠、身披金黄菱格的是谁？", "Which golden fruit wears a leafy crown?"),
                    spokenPrompt = LocalizedText("头顶长着绿叶小皇冠，外皮金黄带花纹的是哪个金菠萝？", "Wearing a spiky green leaf crown and golden checkered skin — find the pineapple!"),
                    options = trio(GardenArtKind.PINEAPPLE, GardenArtKind.STRAWBERRY, GardenArtKind.WATERMELON),
                    correctId = GardenArtKind.PINEAPPLE.name.lowercase()
                ),
                GardenRoundSpec(
                    id = "fruit_q4",
                    isGuided = false,
                    badgeArt = GardenArtKind.BANANA,
                    promptTitle = LocalizedText("弯弯像黄色小月亮的是哪种水果？", "Which yellow fruit curves like a moon?"),
                    spokenPrompt = LocalizedText("像弯弯的小月亮一样黄澄澄、剥开皮软软香甜的是哪根黄香蕉？", "Curved like a bright yellow crescent moon — pick the banana!"),
                    options = trio(GardenArtKind.BANANA, GardenArtKind.ORANGE, GardenArtKind.APPLE),
                    correctId = GardenArtKind.BANANA.name.lowercase()
                )
            )
            g to pool
        }

        GardenLessonMode.WHERE_THEY_GROW -> {
            val g = GardenRoundSpec(
                id = "grow_g1",
                isGuided = true,
                badgeArt = GardenArtKind.CARROT,
                promptTitle = LocalizedText("跟着选：甜胡萝卜长在哪里？", "Follow: Where does crunchy Carrot grow?"),
                spokenPrompt = LocalizedText("胡萝卜只露绿叶在外面，身体藏在泥土地下！跟着小箭头选泥土地下吧！", "Carrots hide their orange roots underground! Follow the arrow to pick underground soil!"),
                options = listOf(opt(GardenArtKind.GROW_UNDERGROUND), opt(GardenArtKind.GROW_ORCHARD_TREE)).shuffled(rng),
                correctId = GardenArtKind.GROW_UNDERGROUND.name.lowercase()
            )
            val pool = listOf(
                GardenRoundSpec(
                    id = "grow_q1",
                    isGuided = false,
                    badgeArt = GardenArtKind.APPLE,
                    promptTitle = LocalizedText("红彤彤的红苹果挂在哪里长大？", "Where do red apples grow?"),
                    spokenPrompt = LocalizedText("红苹果高高挂在枝头晒太阳，它是长在哪个高高果树上的？", "Red apples hang high on branches in the sunshine! Pick the tall fruit tree!"),
                    options = trio(GardenArtKind.GROW_ORCHARD_TREE, GardenArtKind.GROW_UNDERGROUND, GardenArtKind.POTATO),
                    correctId = GardenArtKind.GROW_ORCHARD_TREE.name.lowercase()
                ),
                GardenRoundSpec(
                    id = "grow_q2",
                    isGuided = false,
                    badgeArt = GardenArtKind.GROW_UNDERGROUND,
                    promptTitle = LocalizedText("下面哪一种蔬菜和胡萝卜一样藏在泥土地下长？", "Which veggie also grows underground in soil?"),
                    spokenPrompt = LocalizedText("挖开松软的泥土，下面哪一种圆溜溜的蔬菜也是藏在地下长大的？", "Dig into the soft soil! Which round brown veggie grows underground just like carrots?"),
                    options = trio(GardenArtKind.POTATO, GardenArtKind.GRAPES, GardenArtKind.APPLE),
                    correctId = GardenArtKind.POTATO.name.lowercase()
                ),
                GardenRoundSpec(
                    id = "grow_q3",
                    isGuided = false,
                    badgeArt = GardenArtKind.GRAPES,
                    promptTitle = LocalizedText("一串串紫葡萄顺着什么爬架子生长？", "Where do bunches of purple grapes hang?"),
                    spokenPrompt = LocalizedText("紫葡萄有弯弯的绿色藤蔓，要爬在哪个田园藤架上结果子？", "Purple grapes grow on climbing green vines! Pick the wooden garden vine trellis!"),
                    options = trio(GardenArtKind.GROW_GARDEN_VINE, GardenArtKind.GROW_UNDERGROUND, GardenArtKind.WHITE_RADISH),
                    correctId = GardenArtKind.GROW_GARDEN_VINE.name.lowercase()
                ),
                GardenRoundSpec(
                    id = "grow_q4",
                    isGuided = false,
                    badgeArt = GardenArtKind.GROW_UNDERGROUND,
                    promptTitle = LocalizedText("白白胖胖的白萝卜要从泥土里拔出来，找出白萝卜吧！", "Pull the chubby White Radish from the soil!"),
                    spokenPrompt = LocalizedText("白白胖胖、头顶绿叶的白萝卜也长在泥土里，快把它找出来吧！", "Plump White Radish grows underground with green leaves on top! Find the white radish!"),
                    options = trio(GardenArtKind.WHITE_RADISH, GardenArtKind.BANANA, GardenArtKind.PINEAPPLE),
                    correctId = GardenArtKind.WHITE_RADISH.name.lowercase()
                )
            )
            g to pool
        }

        GardenLessonMode.SLICED_SECRETS -> {
            val g = GardenRoundSpec(
                id = "slice_g1",
                isGuided = true,
                badgeArt = GardenArtKind.WATERMELON,
                promptTitle = LocalizedText("跟着选：切开绿条纹大西瓜，里面是什么样子？", "Follow: What is inside green Watermelon?"),
                spokenPrompt = LocalizedText("跟着小箭头，找出绿皮红瓤带黑籽的红瓤西瓜切面吧！", "Follow the arrow to find the red juicy watermelon slice with black seeds!"),
                options = listOf(opt(GardenArtKind.SLICE_WATERMELON), opt(GardenArtKind.SLICE_KIWI)).shuffled(rng),
                correctId = GardenArtKind.SLICE_WATERMELON.name.lowercase()
            )
            val pool = listOf(
                GardenRoundSpec(
                    id = "slice_q1",
                    isGuided = false,
                    badgeArt = GardenArtKind.KIWI,
                    promptTitle = LocalizedText("毛茸茸的棕色猕猴桃切开，里面是哪块绿果肉？", "What looks inside fuzzy brown Kiwi?"),
                    spokenPrompt = LocalizedText("猕猴桃外皮棕毛茸茸，切开却是翡翠绿还围着一圈小黑籽，快找出来吧！", "Fuzzy brown outside, emerald green with a ring of tiny black seeds inside — pick sliced kiwi!"),
                    options = trio(GardenArtKind.SLICE_KIWI, GardenArtKind.SLICE_WATERMELON, GardenArtKind.SLICE_ORANGE),
                    correctId = GardenArtKind.SLICE_KIWI.name.lowercase()
                ),
                GardenRoundSpec(
                    id = "slice_q2",
                    isGuided = false,
                    badgeArt = GardenArtKind.APPLE,
                    promptTitle = LocalizedText("把红苹果横着切开，果核藏着哪颗小五角星？", "Which slice shows the star inside Red Apple?"),
                    spokenPrompt = LocalizedText("红苹果横着切一刀，白果肉正中间的苹果籽会排成小星星，找出来吧！", "Slice an apple across the middle and its seeds make a five-point star! Find the apple core!"),
                    options = trio(GardenArtKind.SLICE_APPLE_STAR, GardenArtKind.SLICE_KIWI, GardenArtKind.SLICE_ORANGE),
                    correctId = GardenArtKind.SLICE_APPLE_STAR.name.lowercase()
                ),
                GardenRoundSpec(
                    id = "slice_q3",
                    isGuided = false,
                    badgeArt = GardenArtKind.ORANGE,
                    promptTitle = LocalizedText("圆圆的甜橙子切开，里面像小太阳车轮的是哪块？", "Which slice belongs to juicy Sweet Orange?"),
                    spokenPrompt = LocalizedText("甜橙子切开一瓣一瓣像金色小车轮，快找出多汁橙瓣切面吧！", "Slice open a sweet orange to see bright segments like a sunny wheel! Pick the orange slice!"),
                    options = trio(GardenArtKind.SLICE_ORANGE, GardenArtKind.SLICE_APPLE_STAR, GardenArtKind.SLICE_WATERMELON),
                    correctId = GardenArtKind.SLICE_ORANGE.name.lowercase()
                ),
                GardenRoundSpec(
                    id = "slice_q4",
                    isGuided = false,
                    badgeArt = GardenArtKind.PEA_POD,
                    promptTitle = LocalizedText("轻轻剥开绿绿的豆荚小船，哪个里面躺着一排圆青豆？", "Which green pod holds a row of round peas?"),
                    spokenPrompt = LocalizedText("像绿色小船一样的豆荚打开啦，里面整整齐齐躺着圆豆子的是哪个青豌豆？", "Open the green pod boat to find round green peas lined up inside! Pick the green peas!"),
                    options = trio(GardenArtKind.PEA_POD, GardenArtKind.SLICE_APPLE_STAR, GardenArtKind.SLICE_ORANGE),
                    correctId = GardenArtKind.PEA_POD.name.lowercase()
                )
            )
            g to pool
        }

        GardenLessonMode.RAINBOW_NUTRITION -> {
            val g = GardenRoundSpec(
                id = "color_g1",
                isGuided = true,
                badgeArt = GardenArtKind.BROCCOLI,
                promptTitle = LocalizedText("跟着选：给绿色健康餐盘挑一种绿色蔬菜", "Follow: Pick a green veggie for our plate"),
                spokenPrompt = LocalizedText("绿色蔬菜富含维生素！跟着小箭头，挑一朵翠绿的西兰花吧！", "Green veggies help us grow strong! Follow the arrow and pick green broccoli!"),
                options = listOf(opt(GardenArtKind.BROCCOLI), opt(GardenArtKind.BANANA)).shuffled(rng),
                correctId = GardenArtKind.BROCCOLI.name.lowercase()
            )
            val pool = listOf(
                GardenRoundSpec(
                    id = "color_q1",
                    isGuided = false,
                    badgeArt = GardenArtKind.PUMPKIN,
                    promptTitle = LocalizedText("橙色食物保护小眼睛，找出圆圆的橙色大南瓜！", "Orange veggies help our eyes! Find Pumpkin!"),
                    spokenPrompt = LocalizedText("胡萝卜和大南瓜都是亮亮的橙色，保护眼睛最棒啦，快找出大南瓜吧！", "Orange veggies keep our eyes bright! Pick the big round orange pumpkin!"),
                    options = trio(GardenArtKind.PUMPKIN, GardenArtKind.GRAPES, GardenArtKind.CUCUMBER),
                    correctId = GardenArtKind.PUMPKIN.name.lowercase()
                ),
                GardenRoundSpec(
                    id = "color_q2",
                    isGuided = false,
                    badgeArt = GardenArtKind.TOMATO,
                    promptTitle = LocalizedText("下面三个里面，哪一个是做菜吃的蔬菜而不是水果？", "Which one is a garden vegetable for dinner?"),
                    spokenPrompt = LocalizedText("香蕉和紫葡萄是水果盘里的水果，哪一个是蔬菜篮里的脆黄瓜？", "Banana and grapes are sweet fruits! Which one is the crunchy green cucumber vegetable?"),
                    options = trio(GardenArtKind.CUCUMBER, GardenArtKind.BANANA, GardenArtKind.GRAPES),
                    correctId = GardenArtKind.CUCUMBER.name.lowercase()
                ),
                GardenRoundSpec(
                    id = "color_q3",
                    isGuided = false,
                    badgeArt = GardenArtKind.EGGPLANT,
                    promptTitle = LocalizedText("凑齐彩虹紫色营养！找出和紫葡萄同色的紫茄子", "Match purple nutrition! Find purple Eggplant"),
                    spokenPrompt = LocalizedText("彩虹餐盘还缺一种紫色蔬菜，快把穿紫衣裳的紫茄子放进盘子吧！", "Our rainbow plate needs a purple vegetable! Pick the shiny purple eggplant!"),
                    options = trio(GardenArtKind.EGGPLANT, GardenArtKind.CORN, GardenArtKind.WHITE_RADISH),
                    correctId = GardenArtKind.EGGPLANT.name.lowercase()
                ),
                GardenRoundSpec(
                    id = "color_q4",
                    isGuided = false,
                    badgeArt = GardenArtKind.STRAWBERRY,
                    promptTitle = LocalizedText("土豆和西兰花是蔬菜，哪一个是酸甜多汁的水果？", "Which one is a sweet juicy fruit?"),
                    spokenPrompt = LocalizedText("饭后吃点甜水果吧！圆土豆和西兰花是蔬菜，哪一颗是香甜草莓水果？", "Potato and broccoli are vegetables! Pick the sweet red strawberry for fruit time!"),
                    options = trio(GardenArtKind.STRAWBERRY, GardenArtKind.POTATO, GardenArtKind.BROCCOLI),
                    correctId = GardenArtKind.STRAWBERRY.name.lowercase()
                )
            )
            g to pool
        }

        GardenLessonMode.FARM_TO_TABLE -> {
            val g = GardenRoundSpec(
                id = "cook_g1",
                isGuided = true,
                badgeArt = GardenArtKind.CORN,
                promptTitle = LocalizedText("跟着选：金黄甜玉米加热砰的一声会变成什么？", "Follow: What does Sweet Corn pop into?"),
                spokenPrompt = LocalizedText("干玉米粒放进锅里加热，砰砰开花！跟着小箭头选香脆爆米花吧！", "Heat corn kernels and pop! Follow the arrow to pick crunchy popcorn!"),
                options = listOf(opt(GardenArtKind.FOOD_POPCORN), opt(GardenArtKind.FOOD_TOMATO_SAUCE)).shuffled(rng),
                correctId = GardenArtKind.FOOD_POPCORN.name.lowercase()
            )
            val pool = listOf(
                GardenRoundSpec(
                    id = "cook_q1",
                    isGuided = false,
                    badgeArt = GardenArtKind.TOMATO,
                    promptTitle = LocalizedText("新鲜红番茄洗干净熬一熬，能做成哪瓶美味酱料？", "What yummy sauce is made from Red Tomatoes?"),
                    spokenPrompt = LocalizedText("红彤彤的番茄果肉酸甜多汁，能做成哪一瓶酸甜番茄酱？", "Juicy red tomatoes cook down into which bottle of sweet-and-tangy tomato sauce?"),
                    options = trio(GardenArtKind.FOOD_TOMATO_SAUCE, GardenArtKind.FOOD_POPCORN, GardenArtKind.PEA_POD),
                    correctId = GardenArtKind.FOOD_TOMATO_SAUCE.name.lowercase()
                ),
                GardenRoundSpec(
                    id = "cook_q2",
                    isGuided = false,
                    badgeArt = GardenArtKind.STRAWBERRY,
                    promptTitle = LocalizedText("新鲜甜草莓放进榨汁杯，会榨出哪杯粉红饮品？", "What fresh drink is blended from Strawberries?"),
                    spokenPrompt = LocalizedText("把新鲜甜草莓洗净榨汁，能做成哪一杯插着吸管的鲜榨果汁？", "Blend fresh sweet strawberries to make which cup of pink fresh juice?"),
                    options = trio(GardenArtKind.FOOD_FRUIT_JUICE, GardenArtKind.FOOD_POPCORN, GardenArtKind.POTATO),
                    correctId = GardenArtKind.FOOD_FRUIT_JUICE.name.lowercase()
                ),
                GardenRoundSpec(
                    id = "cook_q3",
                    isGuided = false,
                    badgeArt = GardenArtKind.FOOD_POPCORN,
                    promptTitle = LocalizedText("反过来想一想：香脆爆米花是用田里哪种农作物做的？", "Which farm crop makes crunchy Popcorn?"),
                    spokenPrompt = LocalizedText("电影院里香香脆脆的爆米花，原来是农田里哪根金黄植物变出来的？", "Crunchy white popcorn starts on the farm! Which golden crop makes popcorn?"),
                    options = trio(GardenArtKind.CORN, GardenArtKind.EGGPLANT, GardenArtKind.WATERMELON),
                    correctId = GardenArtKind.CORN.name.lowercase()
                ),
                GardenRoundSpec(
                    id = "cook_q4",
                    isGuided = false,
                    badgeArt = GardenArtKind.FOOD_TOMATO_SAUCE,
                    promptTitle = LocalizedText("红红的酸甜番茄酱，是用菜园里哪种蔬菜做出来的？", "Which garden veggie makes Tomato Sauce?"),
                    spokenPrompt = LocalizedText("意面上的酸甜番茄酱，是用菜园里哪颗红彤彤的蔬菜熬出来的？", "Sweet red tomato sauce comes from the garden! Pick the vegetable it is made from!"),
                    options = trio(GardenArtKind.TOMATO, GardenArtKind.CUCUMBER, GardenArtKind.BANANA),
                    correctId = GardenArtKind.TOMATO.name.lowercase()
                )
            )
            g to pool
        }
    }

    val quizCount = if (isCapstone) 4 else 3
    val picked = quizPool.shuffled(rng).take(quizCount.coerceAtMost(quizPool.size))
    return if (isQuickReview) picked else listOf(guided) + picked
}
