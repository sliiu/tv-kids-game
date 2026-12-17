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
import androidx.compose.ui.graphics.drawscope.rotate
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
import com.example.tvgame.ui.components.drawProportionalCuteFace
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
 * 恐龙岛 6 大分龄螺旋史前百科主题（2 岁认识温和长颈龙 → 3 岁恐龙蛋破壳与铠甲尖角 → 4 岁飞天翼龙深海沧龙与食性 → 5–6 岁恐龙化石考古）
 */
enum class DinoLessonMode(
    val accentColor: Color,
    val introRawKey: String,
    val revealRawKey: String,
    val showcaseArt: DinoArtKind
) {
    GENTLE_GIANTS(
        accentColor = Color(0xFF56A84B),
        introRawKey = "dino_giant_intro",
        revealRawKey = "dino_giant_reveal",
        showcaseArt = DinoArtKind.BRACHIOSAURUS
    ),
    HORNS_AND_ARMOR(
        accentColor = Color(0xFFD97925),
        introRawKey = "dino_armor_intro",
        revealRawKey = "dino_armor_reveal",
        showcaseArt = DinoArtKind.TRICERATOPS
    ),
    SKY_AND_SEA_DINO(
        accentColor = Color(0xFF2E95B8),
        introRawKey = "dino_skysea_intro",
        revealRawKey = "dino_skysea_reveal",
        showcaseArt = DinoArtKind.PTEROSAUR
    ),
    DINO_EGG_BABIES(
        accentColor = Color(0xFFE58C45),
        introRawKey = "dino_egg_intro",
        revealRawKey = "dino_egg_reveal",
        showcaseArt = DinoArtKind.BABY_DINO_EGG
    ),
    DINO_DIETS_TEETH(
        accentColor = Color(0xFF479A63),
        introRawKey = "dino_diet_intro",
        revealRawKey = "dino_diet_reveal",
        showcaseArt = DinoArtKind.TREX
    ),
    FOSSIL_DIGGERS(
        accentColor = Color(0xFFB57234),
        introRawKey = "dino_fossil_intro",
        revealRawKey = "dino_fossil_reveal",
        showcaseArt = DinoArtKind.FOSSIL_SKULL
    )
}

/**
 * 恐龙岛 28 种 3D 黏土绘本矢量图元（恐龙明星、恐龙蛋宝宝、史前栖息环境、食性线索与考古化石）
 */
enum class DinoArtKind(
    val shortTitle: LocalizedText
) {
    BRACHIOSAURUS(LocalizedText("长颈腕龙", "Brachiosaurus")),
    TREX(LocalizedText("霸王龙", "T-Rex")),
    TRICERATOPS(LocalizedText("三角龙", "Triceratops")),
    STEGOSAURUS(LocalizedText("背板剑龙", "Stegosaurus")),
    ANKYLOSAURUS(LocalizedText("锤尾甲龙", "Ankylosaurus")),
    PTEROSAUR(LocalizedText("飞天翼龙", "Pterosaur")),
    PLESIOSAUR(LocalizedText("长颈蛇颈龙", "Plesiosaur")),
    SPINOSAURUS(LocalizedText("背帆棘龙", "Spinosaurus")),
    PARASAUROLOPHUS(LocalizedText("冠顶副栉龙", "Parasaurolophus")),
    PACHYCEPHALOSAURUS(LocalizedText("铁头肿头龙", "Dome Dino")),
    MOSASAURUS(LocalizedText("深海沧龙", "Mosasaurus")),
    MAIA_MOM(LocalizedText("慈母龙妈妈", "Maiasaura Mom")),
    BABY_DINO_EGG(LocalizedText("破壳龙宝宝", "Hatching Dino")),
    SPOTTED_EGG_NEST(LocalizedText("斑点恐龙蛋", "Dino Egg Nest")),
    BABY_TRICERATOPS(LocalizedText("小三角龙", "Baby Triceratops")),
    BABY_BRACHIO(LocalizedText("小腕龙", "Baby Brachio")),
    FERN_TREE(LocalizedText("高大蕨树", "Tall Fern Tree")),
    TENDER_GRASS(LocalizedText("鲜嫩青草", "Fresh Leaves")),
    PREHISTORIC_FISH(LocalizedText("史前小鱼", "Ocean Fish")),
    MEAT_DRUMSTICK(LocalizedText("鲜美肉排", "Dino Meat")),
    VOLCANO_ISLAND(LocalizedText("冒烟火山", "Volcano")),
    BLUE_PREHISTORIC_SEA(LocalizedText("史前大海", "Ancient Sea")),
    HIGH_CLIFF_SKY(LocalizedText("悬崖蓝天", "Cliff Sky")),
    FOSSIL_SKULL(LocalizedText("恐龙头骨", "Skull Fossil")),
    FOSSIL_FOOTPRINT(LocalizedText("三趾足迹", "Footprint Fossil")),
    FOSSIL_SKELETON(LocalizedText("恐龙骨架", "Bone Fossil")),
    DIG_BRUSH(LocalizedText("考古小刷", "Digging Brush")),
    GOLDEN_AMBER(LocalizedText("金色琥珀", "Golden Amber"));

    val optionAudioKey: String
        get() = "dino_opt_${name.lowercase()}"
}

internal data class DinoCardOption(
    val id: String,
    val art: DinoArtKind,
    val label: LocalizedText = art.shortTitle,
    val spokenName: LocalizedText = art.shortTitle,
    val audioKey: String = art.optionAudioKey,
    val imageToken: String? = null
)

internal data class DinoRoundSpec(
    val id: String,
    val isGuided: Boolean,
    val badgeArt: DinoArtKind,
    val promptTitle: LocalizedText,
    val spokenPrompt: LocalizedText,
    val options: List<DinoCardOption>,
    val correctId: String,
    val promptRawKey: String = "dino_${id}_prompt",
    val badgeImage: String? = null
)

/**
 * 恐龙岛核心引擎 `DINO_WORLD`（三幕式蒙氏「认 → 跟 → 测」3D 黏土史前恐龙剧场）：
 * - 第一幕（认）：斑点恐龙蛋咔嚓破壳 / 拨开巨型蕨叶，亲手按 `OK` 唤醒恐龙朋友登场；
 * - 第二幕（跟）：弹跳引导箭头零挫败感示范观察恐龙特征；
 * - 第三幕（测）：按 `sessionSeed` 随机抽选 3–4 道正式题，题目语音永远先行，连续 2 次失误自动点亮救援箭头。
 */
@Composable
fun DinoWorldScreen(
    language: AppLanguage,
    audioManager: KidsAudioManager,
    mode: DinoLessonMode,
    levelTitle: LocalizedText,
    rewardSticker: StickerId = StickerId.DINO_EXPLORER,
    isCapstone: Boolean = false,
    contentManifest: String? = null,
    onLevelCompleted: (stars: Int) -> Unit,
    onBackToHome: () -> Unit
) {
    val context = LocalContext.current
    val externalPack = remember(contentManifest, mode) {
        contentManifest?.let { GameContentJsonLoader.loadDinoWorldPack(context, it, fallbackMode = mode) }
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
            buildDinoWorldRounds(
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
            watchLabel = LocalizedText("认", "Meet", "みる", "보기").get(language),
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
            InteractiveDinoDiscoveryStage(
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
                                DinoArtwork(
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
                                label = "dino_dim"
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
                                            DinoArtwork(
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
private fun InteractiveDinoDiscoveryStage(
    language: AppLanguage,
    audioManager: KidsAudioManager,
    mode: DinoLessonMode,
    introOverride: DinoExternalIntroSpec? = null,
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
            DinoLessonMode.GENTLE_GIANTS -> LocalizedText(
                "欢迎来到奇妙恐龙谷！高大的蕨树后面藏着温柔的大恐龙，按一下确认键，请它伸出长脖子打招呼吧！",
                "Welcome to Dinosaur Valley! Press OK to part the giant fern leaves and meet a gentle giant!"
            )
            DinoLessonMode.HORNS_AND_ARMOR -> LocalizedText(
                "恐龙们有神奇的防御铠甲！按一下确认键，敲开神秘恐龙蛋，看看头顶长三只角的是谁吧！",
                "Dinosaurs wear cool armor and horns! Press OK to hatch the egg and meet a three-horned friend!"
            )
            DinoLessonMode.SKY_AND_SEA_DINO -> LocalizedText(
                "史前天空和大海里也住着奇妙古生物！按一下确认键，看看张开大翅膀飞过悬崖的是谁吧！",
                "Ancient skies and seas had amazing creatures too! Press OK to meet a big-winged sky flyer!"
            )
            DinoLessonMode.DINO_EGG_BABIES -> LocalizedText(
                "咔嚓咔嚓，温暖的恐龙窝里蛋壳动起来啦！按一下确认键，帮恐龙小宝宝破壳出来吧！",
                "Crack crack! An egg is wiggling in the warm nest! Press OK to help the baby dinosaur hatch!"
            )
            DinoLessonMode.DINO_DIETS_TEETH -> LocalizedText(
                "恐龙开饭啦！有的恐龙吃树叶，有的恐龙嘴巴大牙齿尖，按一下确认键，认识威风的霸王龙吧！",
                "Dino mealtime! Some eat leaves and some have big sharp teeth! Press OK to meet mighty T-Rex!"
            )
            DinoLessonMode.FOSSIL_DIGGERS -> LocalizedText(
                "小小古生物学家出发！泥土层下面埋着千百万年前的秘密，按一下确认键，刷出恐龙化石吧！",
                "Little paleontologist time! Press OK to brush away the sand and uncover a dinosaur fossil!"
            )
        }.get(language)
    }

    val revealVoice = remember(mode, language) {
        when (mode) {
            DinoLessonMode.GENTLE_GIANTS -> LocalizedText(
                "哇！长脖子高个子的长颈腕龙出来啦，它最爱吃高树上的嫩叶！再按确认键认识更多恐龙吧！",
                "Wow! Tall long-necked Brachiosaurus says hello! Press OK to meet more gentle dinosaurs!"
            )
            DinoLessonMode.HORNS_AND_ARMOR -> LocalizedText(
                "太酷啦！头戴扇形大头盾、长着三只尖角的就是三角龙！再按确认键探索恐龙铠甲吧！",
                "So cool! Triceratops has a big frill shield and three horns! Press OK to explore dino armor!"
            )
            DinoLessonMode.SKY_AND_SEA_DINO -> LocalizedText(
                "呼呼展翅高飞！飞天翼龙在蓝天翱翔捕小鱼啦！再按确认键探索天空与海洋古生物吧！",
                "Whoosh! Pterosaur soars across the sky with wide wings! Press OK to explore sky and sea reptiles!"
            )
            DinoLessonMode.DINO_EGG_BABIES -> LocalizedText(
                "咔嚓破壳成功！可爱的绿恐龙宝宝从斑点蛋壳里探出头笑啦！再按确认键照顾恐龙宝宝吧！",
                "Peek-a-boo! Cute Baby Dino hatched from the spotted shell! Press OK to help dino babies!"
            )
            DinoLessonMode.DINO_DIETS_TEETH -> LocalizedText(
                "嗷呜！大脑袋小短手的霸王龙登场啦！再按确认键，分辨恐龙爱吃树叶还是爱吃肉吧！",
                "Roar! Mighty T-Rex has a big head and tiny arms! Press OK to match dinosaur favorite foods!"
            )
            DinoLessonMode.FOSSIL_DIGGERS -> LocalizedText(
                "考古大发现！完整的恐龙头骨化石显露出来啦！再按确认键，开启恐龙化石寻宝吧！",
                "Amazing discovery! You uncovered a dinosaur skull fossil! Press OK to start digging fossils!"
            )
        }.get(language)
    }

    val stageBanner = remember(step, language) {
        if (step == 0) {
            LocalizedText("🦕 按确认键孵化恐龙蛋揭晓惊喜！", "🦕 Press OK to hatch and reveal our dinosaur!").get(language)
        } else {
            LocalizedText("★ 恐龙登场！再按确认键开始探险吧！", "★ Dino friend is here! Press OK to play!").get(language)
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
                                colors = listOf(Color(0xFFE7F8DF), Color(0xFFFFFBF2), Color(0xFFD6EFC2))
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
                            DinoLessonMode.GENTLE_GIANTS -> DinoArtKind.FERN_TREE
                            DinoLessonMode.HORNS_AND_ARMOR -> DinoArtKind.VOLCANO_ISLAND
                            DinoLessonMode.SKY_AND_SEA_DINO -> DinoArtKind.HIGH_CLIFF_SKY
                            DinoLessonMode.DINO_EGG_BABIES -> DinoArtKind.SPOTTED_EGG_NEST
                            DinoLessonMode.DINO_DIETS_TEETH -> DinoArtKind.FERN_TREE
                            DinoLessonMode.FOSSIL_DIGGERS -> DinoArtKind.DIG_BRUSH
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
                            DinoArtwork(
                                art = companionArt,
                                imageToken = introOverride?.companionImage,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        // 中央：上下两半斑点巨型恐龙蛋随 t 咔嚓裂开，主角 3D 恐龙跃出
                        Box(
                            modifier = Modifier.size(196.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            DinoArtwork(
                                art = finalShowcaseArt,
                                imageToken = introOverride?.showcaseImage,
                                modifier = Modifier
                                    .size(164.dp)
                                    .graphicsLayer {
                                        val s = 0.68f + 0.36f * t
                                        scaleX = s
                                        scaleY = s
                                        alpha = 0.32f + 0.68f * t
                                    }
                            )

                            if (t < 0.96f) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val w = size.width
                                    val h = size.height
                                    val lift = h * 0.42f * t
                                    val shellCream = Color(0xFFFFFAF0)
                                    val shellWarm = Color(0xFFF0E1C2)
                                    // 上半枚斑点蛋壳向上弹起
                                    drawClayOval(
                                        topLeft = Offset(w * 0.16f, h * 0.12f - lift),
                                        ovalSize = Size(w * 0.68f, h * 0.46f),
                                        baseColor = shellCream
                                    )
                                    drawCircle(
                                        color = Color(0xFF74C66B),
                                        radius = w * 0.06f,
                                        center = Offset(w * 0.44f, h * 0.28f - lift)
                                    )
                                    // 下半枚斑点蛋壳向下敞开
                                    drawClayOval(
                                        topLeft = Offset(w * 0.14f, h * 0.46f + lift),
                                        ovalSize = Size(w * 0.72f, h * 0.44f),
                                        baseColor = shellWarm
                                    )
                                    drawCircle(
                                        color = Color(0xFFFFB703),
                                        radius = w * 0.055f,
                                        center = Offset(w * 0.58f, h * 0.68f + lift)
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
private fun DinoArtwork(
    art: DinoArtKind,
    imageToken: String? = null,
    modifier: Modifier = Modifier
) {
    if (!imageToken.isNullOrBlank()) {
        ExternalBitmapArtwork(
            tokenOrPath = imageToken,
            modifier = modifier,
            fallback = { DinoWorldArtCanvas(art = art, modifier = modifier) }
        )
    } else {
        DinoWorldArtCanvas(art = art, modifier = modifier)
    }
}

/**
 * 3D 黏土史前恐龙百科图元绘制画布（圆润友好不吓人，符合低龄儿童绘本审美）
 */
@Composable
fun DinoWorldArtCanvas(
    art: DinoArtKind,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawPictureBookGroundShadow(w * 0.50f, h * 0.90f, w * 0.66f, h * 0.09f, alpha = 0.16f)

        when (art) {
            DinoArtKind.BRACHIOSAURUS -> {
                val green = Color(0xFF63BE58)
                // 小尾巴 + 圆肚身躯 + 4 条小短柱腿 + 高高长脖子与头顶小冠
                val tail = Path().apply {
                    moveTo(w * 0.66f, h * 0.66f); lineTo(w * 0.90f, h * 0.74f); lineTo(w * 0.68f, h * 0.77f); close()
                }
                drawPath(tail, green)
                drawClayRoundBlock(Offset(w * 0.34f, h * 0.70f), Size(w * 0.11f, h * 0.17f), Color(0xFF4C9E42), cornerRadius = w * 0.04f)
                drawClayRoundBlock(Offset(w * 0.57f, h * 0.70f), Size(w * 0.11f, h * 0.17f), Color(0xFF4C9E42), cornerRadius = w * 0.04f)
                drawClayOval(Offset(w * 0.28f, h * 0.50f), Size(w * 0.46f, h * 0.28f), green)
                drawClayRoundBlock(Offset(w * 0.24f, h * 0.20f), Size(w * 0.15f, h * 0.42f), green, cornerRadius = w * 0.07f)
                drawClayOval(Offset(w * 0.13f, h * 0.13f), Size(w * 0.25f, h * 0.17f), Color(0xFF76CF6A))
                drawClaySphere(Offset(w * 0.29f, h * 0.12f), w * 0.055f, Color(0xFFFFB703))
                drawCircle(OutlineWarm, radius = w * 0.028f, center = Offset(w * 0.21f, h * 0.20f))
                drawCircle(Color.White, radius = w * 0.010f, center = Offset(w * 0.20f, h * 0.19f))
                drawCircle(Color(0xFFDFF7C8), radius = w * 0.048f, center = Offset(w * 0.52f, h * 0.60f))
                drawCircle(Color(0xFFDFF7C8), radius = w * 0.036f, center = Offset(w * 0.62f, h * 0.64f))
            }

            DinoArtKind.BABY_BRACHIO -> {
                val mint = Color(0xFF7BD389)
                drawClayOval(Offset(w * 0.30f, h * 0.54f), Size(w * 0.40f, h * 0.26f), mint)
                drawClayRoundBlock(Offset(w * 0.28f, h * 0.30f), Size(w * 0.14f, h * 0.32f), mint, cornerRadius = w * 0.07f)
                drawClaySphere(Offset(w * 0.33f, h * 0.27f), w * 0.14f, Color(0xFF90E39E))
                drawCircle(OutlineWarm, radius = w * 0.032f, center = Offset(w * 0.29f, h * 0.26f))
                drawCircle(Color.White, radius = w * 0.012f, center = Offset(w * 0.28f, h * 0.25f))
                drawCircle(Color(0xFFFF9EBB), radius = w * 0.034f, center = Offset(w * 0.34f, h * 0.31f))
            }

            DinoArtKind.TREX -> {
                val rexOrange = Color(0xFFE07A38)
                val belly = Color(0xFFFFE6BA)
                // 粗尾巴 + 强壮后腿 + 圆润大嘴巴 + 白亮小锯齿牙 + 萌萌小短手
                val tail = Path().apply {
                    moveTo(w * 0.60f, h * 0.62f); lineTo(w * 0.90f, h * 0.68f); lineTo(w * 0.62f, h * 0.77f); close()
                }
                drawPath(tail, rexOrange)
                drawClayRoundBlock(Offset(w * 0.38f, h * 0.72f), Size(w * 0.13f, h * 0.15f), Color(0xFFC25F22), cornerRadius = w * 0.05f)
                drawClayRoundBlock(Offset(w * 0.54f, h * 0.72f), Size(w * 0.13f, h * 0.15f), Color(0xFFC25F22), cornerRadius = w * 0.05f)
                drawClayOval(Offset(w * 0.32f, h * 0.42f), Size(w * 0.38f, h * 0.36f), rexOrange)
                drawClayOval(Offset(w * 0.36f, h * 0.50f), Size(w * 0.22f, h * 0.24f), belly)
                // 小短手
                drawClayOval(Offset(w * 0.25f, h * 0.52f), Size(w * 0.12f, h * 0.07f), rexOrange)
                // 大脑袋
                drawClayRoundBlock(Offset(w * 0.14f, h * 0.18f), Size(w * 0.44f, h * 0.28f), Color(0xFFEB8B4B), cornerRadius = w * 0.11f)
                for (tx in listOf(0.20f, 0.28f, 0.36f)) {
                    val tooth = Path().apply {
                        moveTo(w * tx, h * 0.45f); lineTo(w * (tx + 0.03f), h * 0.51f); lineTo(w * (tx + 0.06f), h * 0.45f); close()
                    }
                    drawPath(tooth, Color.White)
                }
                drawCircle(OutlineWarm, radius = w * 0.036f, center = Offset(w * 0.38f, h * 0.28f))
                drawCircle(Color.White, radius = w * 0.013f, center = Offset(w * 0.37f, h * 0.27f))
            }

            DinoArtKind.TRICERATOPS -> {
                val triBlue = Color(0xFF4BA3C7)
                // 扇形大头盾 + 3 只奶油白角 + 壮实四足身体
                drawClayOval(Offset(w * 0.34f, h * 0.46f), Size(w * 0.50f, h * 0.34f), triBlue)
                drawClaySphere(Offset(w * 0.38f, h * 0.38f), w * 0.24f, Color(0xFF64B8DA))
                for (i in 0..4) {
                    val a = (-140.0 + i * 28.0) * PI / 180.0
                    drawClaySphere(
                        Offset(w * 0.38f + (w * 0.24f * cos(a)).toFloat(), h * 0.38f + (h * 0.24f * sin(a)).toFloat()),
                        w * 0.042f,
                        StarGold
                    )
                }
                drawClaySphere(Offset(w * 0.26f, h * 0.48f), w * 0.18f, triBlue)
                listOf(
                    Triple(0.14f, 0.44f, 0.21f to 0.49f),
                    Triple(0.18f, 0.26f, 0.26f to 0.36f),
                    Triple(0.29f, 0.24f, 0.34f to 0.35f)
                ).forEach { (tipX, tipY, base) ->
                    val horn = Path().apply {
                        moveTo(w * tipX, h * tipY)
                        lineTo(w * (base.first - 0.03f), h * base.second)
                        lineTo(w * (base.first + 0.04f), h * (base.second + 0.04f))
                        close()
                    }
                    drawPath(horn, Color(0xFFFFF8E3))
                }
                drawCircle(OutlineWarm, radius = w * 0.032f, center = Offset(w * 0.26f, h * 0.46f))
                drawCircle(Color.White, radius = w * 0.012f, center = Offset(w * 0.25f, h * 0.45f))
            }

            DinoArtKind.BABY_TRICERATOPS -> {
                val babyBlue = Color(0xFF74C7E8)
                drawClayOval(Offset(w * 0.34f, h * 0.52f), Size(w * 0.42f, h * 0.28f), babyBlue)
                drawClaySphere(Offset(w * 0.38f, h * 0.45f), w * 0.20f, Color(0xFF93D8F5))
                drawClaySphere(Offset(w * 0.28f, h * 0.52f), w * 0.16f, babyBlue)
                drawClaySphere(Offset(w * 0.16f, h * 0.50f), w * 0.038f, Color(0xFFFFF8E3))
                drawClaySphere(Offset(w * 0.24f, h * 0.36f), w * 0.038f, Color(0xFFFFF8E3))
                drawClaySphere(Offset(w * 0.33f, h * 0.35f), w * 0.038f, Color(0xFFFFF8E3))
                drawCircle(OutlineWarm, radius = w * 0.030f, center = Offset(w * 0.26f, h * 0.50f))
                drawCircle(Color(0xFFFF8FAB), radius = w * 0.032f, center = Offset(w * 0.30f, h * 0.56f))
            }

            DinoArtKind.STEGOSAURUS -> {
                val stegoTeal = Color(0xFF3E9C84)
                val plateOrange = Color(0xFFFF8C42)
                // 背上一排五角菱形骨板
                listOf(0.32f to 0.30f, 0.46f to 0.22f, 0.60f to 0.25f, 0.73f to 0.34f).forEach { (px, py) ->
                    val plate = Path().apply {
                        moveTo(w * px, h * py)
                        lineTo(w * (px - 0.07f), h * (py + 0.14f))
                        lineTo(w * px, h * (py + 0.22f))
                        lineTo(w * (px + 0.07f), h * (py + 0.14f))
                        close()
                    }
                    drawPath(plate, plateOrange)
                }
                drawClayOval(Offset(w * 0.24f, h * 0.38f), Size(w * 0.58f, h * 0.40f), stegoTeal)
                drawClayOval(Offset(w * 0.10f, h * 0.50f), Size(w * 0.20f, h * 0.16f), Color(0xFF52B79B))
                drawCircle(OutlineWarm, radius = w * 0.028f, center = Offset(w * 0.17f, h * 0.56f))
            }

            DinoArtKind.ANKYLOSAURUS -> {
                val armorBrown = Color(0xFFB57B45)
                // 硬壳背甲 + 尾巴大骨锤
                drawLine(armorBrown, Offset(w * 0.68f, h * 0.62f), Offset(w * 0.86f, h * 0.50f), strokeWidth = w * 0.08f, cap = StrokeCap.Round)
                drawClaySphere(Offset(w * 0.88f, h * 0.48f), w * 0.095f, Color(0xFFD99B52))
                drawClayOval(Offset(w * 0.22f, h * 0.36f), Size(w * 0.52f, h * 0.38f), Color(0xFF8D5B32))
                for (sx in listOf(0.32f, 0.46f, 0.60f)) {
                    drawClaySphere(Offset(w * sx, h * 0.36f), w * 0.055f, Color(0xFFE6B87D))
                }
                drawClayOval(Offset(w * 0.10f, h * 0.50f), Size(w * 0.18f, h * 0.16f), armorBrown)
                drawCircle(OutlineWarm, radius = w * 0.028f, center = Offset(w * 0.16f, h * 0.56f))
            }

            DinoArtKind.PTEROSAUR -> {
                val wingPurple = Color(0xFF8C6FD1)
                val leftWing = Path().apply {
                    moveTo(w * 0.50f, h * 0.48f); lineTo(w * 0.08f, h * 0.24f); quadraticTo(w * 0.24f, h * 0.58f, w * 0.46f, h * 0.58f); close()
                }
                val rightWing = Path().apply {
                    moveTo(w * 0.50f, h * 0.48f); lineTo(w * 0.92f, h * 0.24f); quadraticTo(w * 0.76f, h * 0.58f, w * 0.54f, h * 0.58f); close()
                }
                drawPath(leftWing, wingPurple)
                drawPath(rightWing, wingPurple)
                drawClayOval(Offset(w * 0.40f, h * 0.42f), Size(w * 0.20f, h * 0.28f), Color(0xFFA589E8))
                val crest = Path().apply {
                    moveTo(w * 0.50f, h * 0.26f); lineTo(w * 0.66f, h * 0.16f); lineTo(w * 0.56f, h * 0.36f); close()
                }
                drawPath(crest, Color(0xFFFF9F1C))
                val beak = Path().apply {
                    moveTo(w * 0.46f, h * 0.32f); lineTo(w * 0.22f, h * 0.36f); lineTo(w * 0.46f, h * 0.41f); close()
                }
                drawPath(beak, Color(0xFFFFCA3A))
                drawCircle(OutlineWarm, radius = w * 0.028f, center = Offset(w * 0.46f, h * 0.34f))
            }

            DinoArtKind.PLESIOSAUR -> {
                val seaTeal = Color(0xFF219EBC)
                drawRoundRect(Color(0xFF90E0EF), Offset(w * 0.10f, h * 0.72f), Size(w * 0.80f, h * 0.12f), CornerRadius(w * 0.06f, w * 0.06f))
                drawClayOval(Offset(w * 0.32f, h * 0.52f), Size(w * 0.48f, h * 0.26f), seaTeal)
                drawClayOval(Offset(w * 0.36f, h * 0.68f), Size(w * 0.16f, h * 0.12f), Color(0xFF167891))
                drawClayOval(Offset(w * 0.58f, h * 0.68f), Size(w * 0.16f, h * 0.12f), Color(0xFF167891))
                drawClayRoundBlock(Offset(w * 0.24f, h * 0.22f), Size(w * 0.13f, h * 0.40f), seaTeal, cornerRadius = w * 0.06f)
                drawClayOval(Offset(w * 0.14f, h * 0.16f), Size(w * 0.22f, h * 0.14f), Color(0xFF4CC9F0))
                drawCircle(OutlineWarm, radius = w * 0.028f, center = Offset(w * 0.21f, h * 0.22f))
            }

            DinoArtKind.SPINOSAURUS -> {
                val spinoGreen = Color(0xFF3E8E68)
                // 背部巨大半圆彩帆
                drawArc(
                    brush = Brush.verticalGradient(listOf(Color(0xFFFF6B6B), Color(0xFFFFB703))),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(w * 0.30f, h * 0.18f),
                    size = Size(w * 0.48f, h * 0.52f)
                )
                drawClayOval(Offset(w * 0.28f, h * 0.44f), Size(w * 0.52f, h * 0.30f), spinoGreen)
                drawClayOval(Offset(w * 0.10f, h * 0.36f), Size(w * 0.28f, h * 0.18f), Color(0xFF52B788))
                drawCircle(OutlineWarm, radius = w * 0.028f, center = Offset(w * 0.22f, h * 0.42f))
            }

            DinoArtKind.PARASAUROLOPHUS -> {
                val paraCoral = Color(0xFFF28482)
                val hornCrest = Path().apply {
                    moveTo(w * 0.32f, h * 0.24f); lineTo(w * 0.58f, h * 0.14f); lineTo(w * 0.40f, h * 0.34f); close()
                }
                drawPath(hornCrest, Color(0xFFFFB703))
                drawClayOval(Offset(w * 0.32f, h * 0.48f), Size(w * 0.46f, h * 0.32f), paraCoral)
                drawClayRoundBlock(Offset(w * 0.26f, h * 0.28f), Size(w * 0.14f, h * 0.28f), paraCoral, cornerRadius = w * 0.06f)
                drawClayOval(Offset(w * 0.16f, h * 0.22f), Size(w * 0.24f, h * 0.16f), Color(0xFFF6A19E))
                drawCircle(OutlineWarm, radius = w * 0.028f, center = Offset(w * 0.26f, h * 0.28f))
            }

            DinoArtKind.PACHYCEPHALOSAURUS -> {
                val domeTan = Color(0xFFD99B52)
                drawClayOval(Offset(w * 0.32f, h * 0.48f), Size(w * 0.44f, h * 0.32f), domeTan)
                drawClaySphere(Offset(w * 0.32f, h * 0.36f), w * 0.18f, domeTan)
                // 厚实圆拱铁头盔
                drawArc(
                    color = Color(0xFFFFD166),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(w * 0.17f, h * 0.14f),
                    size = Size(w * 0.30f, h * 0.26f)
                )
                drawCircle(OutlineWarm, radius = w * 0.030f, center = Offset(w * 0.27f, h * 0.37f))
            }

            DinoArtKind.MOSASAURUS -> {
                val deepBlue = Color(0xFF1D6A96)
                val tail = Path().apply {
                    moveTo(w * 0.72f, h * 0.52f); lineTo(w * 0.92f, h * 0.38f); lineTo(w * 0.90f, h * 0.66f); close()
                }
                drawPath(tail, deepBlue)
                drawClayOval(Offset(w * 0.14f, h * 0.38f), Size(w * 0.64f, h * 0.28f), deepBlue)
                drawClayOval(Offset(w * 0.34f, h * 0.62f), Size(w * 0.16f, h * 0.14f), Color(0xFF2E8BC0))
                drawClayOval(Offset(w * 0.56f, h * 0.62f), Size(w * 0.14f, h * 0.12f), Color(0xFF2E8BC0))
                drawCircle(OutlineWarm, radius = w * 0.030f, center = Offset(w * 0.26f, h * 0.48f))
                drawCircle(Color.White, radius = w * 0.011f, center = Offset(w * 0.25f, h * 0.47f))
            }

            DinoArtKind.MAIA_MOM -> {
                val warmGreen = Color(0xFF6AB04C)
                drawClayOval(Offset(w * 0.28f, h * 0.44f), Size(w * 0.50f, h * 0.34f), warmGreen)
                drawClaySphere(Offset(w * 0.28f, h * 0.34f), w * 0.17f, Color(0xFF82CC62))
                drawProportionalCuteFace(Offset(w * 0.26f, h * 0.34f), w * 0.09f)
                // 身旁守护一颗小恐龙蛋
                drawClayOval(Offset(w * 0.16f, h * 0.62f), Size(w * 0.16f, h * 0.20f), Color(0xFFFFFAF0))
            }

            DinoArtKind.BABY_DINO_EGG -> {
                drawClaySphere(Offset(w * 0.50f, h * 0.36f), w * 0.20f, Color(0xFF63C75F))
                drawProportionalCuteFace(Offset(w * 0.50f, h * 0.35f), w * 0.11f)
                val shell = Path().apply {
                    moveTo(w * 0.20f, h * 0.52f)
                    lineTo(w * 0.32f, h * 0.60f)
                    lineTo(w * 0.44f, h * 0.50f)
                    lineTo(w * 0.56f, h * 0.60f)
                    lineTo(w * 0.68f, h * 0.50f)
                    lineTo(w * 0.80f, h * 0.54f)
                    quadraticTo(w * 0.80f, h * 0.86f, w * 0.50f, h * 0.86f)
                    quadraticTo(w * 0.20f, h * 0.86f, w * 0.20f, h * 0.52f)
                    close()
                }
                drawPath(shell, Color(0xFFFFF8E8))
                drawCircle(Color(0xFF74C66B), radius = w * 0.048f, center = Offset(w * 0.38f, h * 0.72f))
                drawCircle(Color(0xFFFFB703), radius = w * 0.042f, center = Offset(w * 0.60f, h * 0.73f))
            }

            DinoArtKind.SPOTTED_EGG_NEST -> {
                drawClayOval(Offset(w * 0.14f, h * 0.54f), Size(w * 0.72f, h * 0.28f), Color(0xFFB57B45))
                drawClayOval(Offset(w * 0.26f, h * 0.30f), Size(w * 0.24f, h * 0.34f), Color(0xFFFFFAF0))
                drawClayOval(Offset(w * 0.48f, h * 0.32f), Size(w * 0.24f, h * 0.32f), Color(0xFFFFF4DC))
                drawCircle(Color(0xFF63BE58), radius = w * 0.036f, center = Offset(w * 0.36f, h * 0.44f))
                drawCircle(Color(0xFFFF9F1C), radius = w * 0.036f, center = Offset(w * 0.60f, h * 0.46f))
            }

            DinoArtKind.FERN_TREE -> {
                drawClayRoundBlock(Offset(w * 0.44f, h * 0.40f), Size(w * 0.12f, h * 0.46f), Color(0xFF8D5B38), cornerRadius = w * 0.05f)
                listOf(
                    Offset(w * 0.18f, h * 0.26f) to Size(w * 0.34f, h * 0.14f),
                    Offset(w * 0.48f, h * 0.26f) to Size(w * 0.34f, h * 0.14f),
                    Offset(w * 0.24f, h * 0.14f) to Size(w * 0.28f, h * 0.14f),
                    Offset(w * 0.48f, h * 0.14f) to Size(w * 0.28f, h * 0.14f)
                ).forEach { (tl, sz) ->
                    drawClayOval(tl, sz, Color(0xFF52B765))
                }
            }

            DinoArtKind.TENDER_GRASS -> {
                for ((gx, gh) in listOf(0.24f to 0.36f, 0.42f to 0.24f, 0.60f to 0.32f)) {
                    val blade = Path().apply {
                        moveTo(w * gx, h * 0.80f)
                        quadraticTo(w * (gx + 0.06f), h * gh, w * (gx + 0.14f), h * (gh + 0.04f))
                        quadraticTo(w * (gx + 0.12f), h * 0.60f, w * (gx + 0.14f), h * 0.80f)
                        close()
                    }
                    drawPath(blade, Color(0xFF63C76A))
                }
            }

            DinoArtKind.PREHISTORIC_FISH -> {
                val tail = Path().apply {
                    moveTo(w * 0.68f, h * 0.52f); lineTo(w * 0.88f, h * 0.36f); lineTo(w * 0.88f, h * 0.68f); close()
                }
                drawPath(tail, Color(0xFFFF8C42))
                drawClayOval(Offset(w * 0.16f, h * 0.35f), Size(w * 0.56f, h * 0.34f), Color(0xFF38B6FF))
                drawCircle(OutlineWarm, radius = w * 0.034f, center = Offset(w * 0.28f, h * 0.49f))
            }

            DinoArtKind.MEAT_DRUMSTICK -> {
                drawClayRoundBlock(Offset(w * 0.58f, h * 0.46f), Size(w * 0.24f, h * 0.10f), Color(0xFFFFF8EB), cornerRadius = w * 0.04f)
                drawClaySphere(Offset(w * 0.82f, h * 0.46f), w * 0.065f, Color(0xFFFFF8EB))
                drawClaySphere(Offset(w * 0.82f, h * 0.56f), w * 0.065f, Color(0xFFFFF8EB))
                drawClayOval(Offset(w * 0.16f, h * 0.30f), Size(w * 0.50f, h * 0.42f), Color(0xFFD95D39))
                drawCircle(Color(0xFFFFB5A7), radius = w * 0.08f, center = Offset(w * 0.34f, h * 0.48f))
            }

            DinoArtKind.VOLCANO_ISLAND -> {
                drawClaySphere(Offset(w * 0.46f, h * 0.18f), w * 0.09f, Color(0xFFDAD7CD))
                drawClaySphere(Offset(w * 0.58f, h * 0.13f), w * 0.07f, Color(0xFFEDEDED))
                val cone = Path().apply {
                    moveTo(w * 0.38f, h * 0.32f)
                    lineTo(w * 0.62f, h * 0.32f)
                    lineTo(w * 0.84f, h * 0.82f)
                    lineTo(w * 0.16f, h * 0.82f)
                    close()
                }
                drawPath(cone, Brush.verticalGradient(listOf(Color(0xFF7D5A44), Color(0xFF5C3D2E))))
                drawClayOval(Offset(w * 0.38f, h * 0.28f), Size(w * 0.24f, h * 0.10f), Color(0xFFFF6B35))
            }

            DinoArtKind.BLUE_PREHISTORIC_SEA -> {
                drawClayRoundBlock(Offset(w * 0.12f, h * 0.36f), Size(w * 0.76f, h * 0.46f), Color(0xFF1D82B8), cornerRadius = w * 0.12f)
                drawClayOval(Offset(w * 0.18f, h * 0.48f), Size(w * 0.30f, h * 0.12f), Color(0xFF90E0EF))
                drawClayOval(Offset(w * 0.52f, h * 0.58f), Size(w * 0.30f, h * 0.12f), Color(0xFFCAF0F8))
            }

            DinoArtKind.HIGH_CLIFF_SKY -> {
                drawClayRoundBlock(Offset(w * 0.12f, h * 0.16f), Size(w * 0.76f, h * 0.66f), Color(0xFF90E0EF), cornerRadius = w * 0.14f)
                drawClaySphere(Offset(w * 0.34f, h * 0.32f), w * 0.11f, Color.White)
                drawClaySphere(Offset(w * 0.46f, h * 0.30f), w * 0.13f, Color.White)
                val cliff = Path().apply {
                    moveTo(w * 0.56f, h * 0.38f); lineTo(w * 0.88f, h * 0.38f); lineTo(w * 0.88f, h * 0.82f); lineTo(w * 0.46f, h * 0.82f); close()
                }
                drawPath(cliff, Color(0xFFB5835A))
            }

            DinoArtKind.FOSSIL_SKULL -> {
                drawClayRoundBlock(Offset(w * 0.16f, h * 0.20f), Size(w * 0.68f, h * 0.62f), Color(0xFFD4A373), cornerRadius = w * 0.12f)
                drawClayOval(Offset(w * 0.24f, h * 0.32f), Size(w * 0.50f, h * 0.34f), Color(0xFFFFFAF0))
                drawCircle(Color(0xFFB5835A), radius = w * 0.075f, center = Offset(w * 0.54f, h * 0.45f))
                drawCircle(Color(0xFFB5835A), radius = w * 0.038f, center = Offset(w * 0.33f, h * 0.46f))
            }

            DinoArtKind.FOSSIL_FOOTPRINT -> {
                drawClayRoundBlock(Offset(w * 0.16f, h * 0.18f), Size(w * 0.68f, h * 0.64f), Color(0xFFD8B08C), cornerRadius = w * 0.14f)
                val footprintColor = Color(0xFF7D5337)
                drawOval(footprintColor, Offset(w * 0.36f, h * 0.48f), Size(w * 0.28f, h * 0.24f))
                listOf(0.28f to 0.28f, 0.46f to 0.22f, 0.63f to 0.28f).forEach { (tx, ty) ->
                    drawOval(footprintColor, Offset(w * tx, h * ty), Size(w * 0.09f, h * 0.22f))
                }
            }

            DinoArtKind.FOSSIL_SKELETON -> {
                drawClayRoundBlock(Offset(w * 0.14f, h * 0.20f), Size(w * 0.72f, h * 0.60f), Color(0xFFC99E72), cornerRadius = w * 0.12f)
                val bone = Color(0xFFFFFCF5)
                drawLine(bone, Offset(w * 0.24f, h * 0.50f), Offset(w * 0.76f, h * 0.50f), strokeWidth = w * 0.055f, cap = StrokeCap.Round)
                for (rx in listOf(0.36f, 0.48f, 0.60f)) {
                    drawLine(bone, Offset(w * rx, h * 0.34f), Offset(w * rx, h * 0.66f), strokeWidth = w * 0.042f, cap = StrokeCap.Round)
                }
                drawClaySphere(Offset(w * 0.26f, h * 0.46f), w * 0.08f, bone)
            }

            DinoArtKind.DIG_BRUSH -> {
                rotate(-32f, pivot = Offset(w * 0.50f, h * 0.50f)) {
                    drawClayRoundBlock(Offset(w * 0.43f, h * 0.16f), Size(w * 0.14f, h * 0.40f), Color(0xFFC98A4B), cornerRadius = w * 0.06f)
                    drawRoundRect(Color(0xFFADB5BD), Offset(w * 0.39f, h * 0.52f), Size(w * 0.22f, h * 0.08f), CornerRadius(6f, 6f))
                    drawClayRoundBlock(Offset(w * 0.36f, h * 0.59f), Size(w * 0.28f, h * 0.24f), Color(0xFFF6C445), cornerRadius = w * 0.05f)
                }
            }

            DinoArtKind.GOLDEN_AMBER -> {
                drawClayOval(Offset(w * 0.22f, h * 0.18f), Size(w * 0.56f, h * 0.66f), Color(0xFFFF9F1C))
                drawClayOval(Offset(w * 0.30f, h * 0.26f), Size(w * 0.40f, h * 0.50f), Color(0xFFFFCA3A))
                drawCircle(Color(0xFF6C3B1C), radius = w * 0.055f, center = Offset(w * 0.50f, h * 0.52f))
                drawOval(Color.White.copy(alpha = 0.65f), Offset(w * 0.34f, h * 0.30f), Size(w * 0.12f, h * 0.22f))
            }
        }
    }
}

internal fun buildDinoWorldRounds(
    mode: DinoLessonMode,
    seed: Int = 0,
    isQuickReview: Boolean = false,
    isCapstone: Boolean = false
): List<DinoRoundSpec> {
    val rng = Random(seed xor (mode.ordinal * 61337))

    fun opt(art: DinoArtKind) = DinoCardOption(
        id = art.name.lowercase(),
        art = art
    )

    fun trio(target: DinoArtKind, d1: DinoArtKind, d2: DinoArtKind): List<DinoCardOption> =
        listOf(opt(target), opt(d1), opt(d2)).shuffled(rng)

    val (guided, quizPool) = when (mode) {
        DinoLessonMode.GENTLE_GIANTS -> {
            val g = DinoRoundSpec(
                id = "giant_g1",
                isGuided = true,
                badgeArt = DinoArtKind.FERN_TREE,
                promptTitle = LocalizedText("跟着选：找出长脖子的长颈腕龙", "Follow: Find long-necked Brachiosaurus"),
                spokenPrompt = LocalizedText("跟着小箭头，找出脖子长长、能够到高树嫩叶的长颈腕龙吧！", "Follow the arrow and pick tall Brachiosaurus with a super long neck!"),
                options = listOf(opt(DinoArtKind.BRACHIOSAURUS), opt(DinoArtKind.TRICERATOPS)).shuffled(rng),
                correctId = DinoArtKind.BRACHIOSAURUS.name.lowercase()
            )
            val pool = listOf(
                DinoRoundSpec(
                    id = "giant_q1",
                    isGuided = false,
                    badgeArt = DinoArtKind.BRACHIOSAURUS,
                    promptTitle = LocalizedText("谁长着高高长脖子，像滑梯一样？", "Who has a tall long neck?"),
                    spokenPrompt = LocalizedText("仔细看看，哪只温柔的大恐龙长着高高的长脖子呀？", "Look closely! Which gentle dinosaur has a tall long neck?"),
                    options = trio(DinoArtKind.BRACHIOSAURUS, DinoArtKind.ANKYLOSAURUS, DinoArtKind.PTEROSAUR),
                    correctId = DinoArtKind.BRACHIOSAURUS.name.lowercase()
                ),
                DinoRoundSpec(
                    id = "giant_q2",
                    isGuided = false,
                    badgeArt = DinoArtKind.PARASAUROLOPHUS,
                    promptTitle = LocalizedText("谁头顶长着像小喇叭一样的冠顶？", "Who wears a trumpet crest on top?"),
                    spokenPrompt = LocalizedText("有只温和的恐龙头顶长着长长的小喇叭头冠，会吹出响亮声音，它是谁？", "Which gentle dinosaur has a long trumpet-like crest on its head?"),
                    options = trio(DinoArtKind.PARASAUROLOPHUS, DinoArtKind.TREX, DinoArtKind.PLESIOSAUR),
                    correctId = DinoArtKind.PARASAUROLOPHUS.name.lowercase()
                ),
                DinoRoundSpec(
                    id = "giant_q3",
                    isGuided = false,
                    badgeArt = DinoArtKind.STEGOSAURUS,
                    promptTitle = LocalizedText("谁背上排着一排橙色三角形骨板？", "Who has orange plates along its back?"),
                    spokenPrompt = LocalizedText("哪只吃草恐龙背上长着一排像小山峰一样的骨板呀？", "Which plant-eating dinosaur has a row of kite-shaped plates on its back?"),
                    options = trio(DinoArtKind.STEGOSAURUS, DinoArtKind.PTEROSAUR, DinoArtKind.MOSASAURUS),
                    correctId = DinoArtKind.STEGOSAURUS.name.lowercase()
                ),
                DinoRoundSpec(
                    id = "giant_q4",
                    isGuided = false,
                    badgeArt = DinoArtKind.MAIA_MOM,
                    promptTitle = LocalizedText("哪位恐龙妈妈守在蛋宝宝身旁照顾孩子？", "Which dino mom cares for her egg?"),
                    spokenPrompt = LocalizedText("名字叫好妈妈蜥蜴、温柔守护恐龙蛋的是哪位慈母龙妈妈？", "Known as the good mother lizard, which gentle dino mom guards her egg?"),
                    options = trio(DinoArtKind.MAIA_MOM, DinoArtKind.TREX, DinoArtKind.PTEROSAUR),
                    correctId = DinoArtKind.MAIA_MOM.name.lowercase()
                )
            )
            g to pool
        }

        DinoLessonMode.HORNS_AND_ARMOR -> {
            val g = DinoRoundSpec(
                id = "armor_g1",
                isGuided = true,
                badgeArt = DinoArtKind.TRICERATOPS,
                promptTitle = LocalizedText("跟着选：找出头长三只角的三角龙", "Follow: Find three-horned Triceratops"),
                spokenPrompt = LocalizedText("跟着小箭头，找出头戴扇形大头盾、长着三只尖角的三角龙吧！", "Follow the arrow to find Triceratops with a big shield frill and three horns!"),
                options = listOf(opt(DinoArtKind.TRICERATOPS), opt(DinoArtKind.BRACHIOSAURUS)).shuffled(rng),
                correctId = DinoArtKind.TRICERATOPS.name.lowercase()
            )
            val pool = listOf(
                DinoRoundSpec(
                    id = "armor_q1",
                    isGuided = false,
                    badgeArt = DinoArtKind.ANKYLOSAURUS,
                    promptTitle = LocalizedText("谁披着硬壳背甲，尾巴上还有大骨锤？", "Who has a heavy club on its tail?"),
                    spokenPrompt = LocalizedText("全身披着坚硬铠甲，尾巴尖上长着圆圆大骨锤的是哪只恐龙？", "Which armored dinosaur swings a round heavy club at the tip of its tail?"),
                    options = trio(DinoArtKind.ANKYLOSAURUS, DinoArtKind.BRACHIOSAURUS, DinoArtKind.PTEROSAUR),
                    correctId = DinoArtKind.ANKYLOSAURUS.name.lowercase()
                ),
                DinoRoundSpec(
                    id = "armor_q2",
                    isGuided = false,
                    badgeArt = DinoArtKind.PACHYCEPHALOSAURUS,
                    promptTitle = LocalizedText("谁头顶戴着厚厚的圆拱安全帽？", "Who wears a thick dome helmet?"),
                    spokenPrompt = LocalizedText("头顶骨头又圆又厚，像戴着黄色安全头盔一样的是哪只恐龙？", "Which dinosaur has a super thick round dome on top of its head like a helmet?"),
                    options = trio(DinoArtKind.PACHYCEPHALOSAURUS, DinoArtKind.PLESIOSAUR, DinoArtKind.STEGOSAURUS),
                    correctId = DinoArtKind.PACHYCEPHALOSAURUS.name.lowercase()
                ),
                DinoRoundSpec(
                    id = "armor_q3",
                    isGuided = false,
                    badgeArt = DinoArtKind.STEGOSAURUS,
                    promptTitle = LocalizedText("谁背上竖着两排像风筝一样的骨板？", "Who has kite-shaped back plates?"),
                    spokenPrompt = LocalizedText("背上竖着一排橙色菱形大骨板，保护自己的是哪只剑龙？", "Which dinosaur carries orange diamond plates along its back for protection?"),
                    options = trio(DinoArtKind.STEGOSAURUS, DinoArtKind.TREX, DinoArtKind.PARASAUROLOPHUS),
                    correctId = DinoArtKind.STEGOSAURUS.name.lowercase()
                ),
                DinoRoundSpec(
                    id = "armor_q4",
                    isGuided = false,
                    badgeArt = DinoArtKind.TRICERATOPS,
                    promptTitle = LocalizedText("谁用三只尖角和扇形头盾保护自己？", "Who has a frill shield and 3 horns?"),
                    spokenPrompt = LocalizedText("鼻子上一只角、眼睛上两只角，一共三只角的是哪位恐龙勇士？", "One horn on the nose and two above the eyes! Who has three horns?"),
                    options = trio(DinoArtKind.TRICERATOPS, DinoArtKind.ANKYLOSAURUS, DinoArtKind.BRACHIOSAURUS),
                    correctId = DinoArtKind.TRICERATOPS.name.lowercase()
                )
            )
            g to pool
        }

        DinoLessonMode.SKY_AND_SEA_DINO -> {
            val g = DinoRoundSpec(
                id = "skysea_g1",
                isGuided = true,
                badgeArt = DinoArtKind.HIGH_CLIFF_SKY,
                promptTitle = LocalizedText("跟着选：谁张开大翅膀在蓝天飞翔？", "Follow: Who flies high in the sky?"),
                spokenPrompt = LocalizedText("跟着小箭头，找出张开宽宽翅膀、飞过悬崖蓝天的飞天翼龙吧！", "Follow the arrow and pick Pterosaur flying across the sky with wide wings!"),
                options = listOf(opt(DinoArtKind.PTEROSAUR), opt(DinoArtKind.TRICERATOPS)).shuffled(rng),
                correctId = DinoArtKind.PTEROSAUR.name.lowercase()
            )
            val pool = listOf(
                DinoRoundSpec(
                    id = "skysea_q1",
                    isGuided = false,
                    badgeArt = DinoArtKind.BLUE_PREHISTORIC_SEA,
                    promptTitle = LocalizedText("谁长着四只桨状鳍脚和长脖子在大海游？", "Who swims with a long neck and flippers?"),
                    spokenPrompt = LocalizedText("住在史前蔚蓝大海里，划着鳍脚、伸出长长脖子的是哪只蛇颈龙？", "Swimming in the ancient sea with four flippers and a long neck — who is it?"),
                    options = trio(DinoArtKind.PLESIOSAUR, DinoArtKind.ANKYLOSAURUS, DinoArtKind.TREX),
                    correctId = DinoArtKind.PLESIOSAUR.name.lowercase()
                ),
                DinoRoundSpec(
                    id = "skysea_q2",
                    isGuided = false,
                    badgeArt = DinoArtKind.PREHISTORIC_FISH,
                    promptTitle = LocalizedText("谁是深海里身体修长、摇尾疾游的海洋霸主？", "Who is the giant deep-sea swimmer?"),
                    spokenPrompt = LocalizedText("没有翅膀也没有长腿，用宽大尾鳍在深海里飞快游泳的是哪只沧龙？", "Who rules the deep ancient ocean with flippers and a powerful swimming tail?"),
                    options = trio(DinoArtKind.MOSASAURUS, DinoArtKind.STEGOSAURUS, DinoArtKind.BRACHIOSAURUS),
                    correctId = DinoArtKind.MOSASAURUS.name.lowercase()
                ),
                DinoRoundSpec(
                    id = "skysea_q3",
                    isGuided = false,
                    badgeArt = DinoArtKind.SPINOSAURUS,
                    promptTitle = LocalizedText("谁背上长着高高半圆彩帆，最爱下河捕鱼？", "Who has a tall back sail and catches fish?"),
                    spokenPrompt = LocalizedText("背上竖着像小船帆一样的高高背帆，擅长在河边抓鱼的是哪只棘龙？", "Which dinosaur has a giant colorful sail on its back and loves catching fish?"),
                    options = trio(DinoArtKind.SPINOSAURUS, DinoArtKind.TRICERATOPS, DinoArtKind.PACHYCEPHALOSAURUS),
                    correctId = DinoArtKind.SPINOSAURUS.name.lowercase()
                ),
                DinoRoundSpec(
                    id = "skysea_q4",
                    isGuided = false,
                    badgeArt = DinoArtKind.PTEROSAUR,
                    promptTitle = LocalizedText("飞天翼龙最喜欢飞到哪里建巢休息？", "Where does flying Pterosaur nest?"),
                    spokenPrompt = LocalizedText("张开大翅膀的飞天翼龙，最喜欢飞上高高的悬崖蓝天，快找出来吧！", "Where does flying Pterosaur soar and rest? Find the high cliff sky!"),
                    options = trio(DinoArtKind.HIGH_CLIFF_SKY, DinoArtKind.FOSSIL_FOOTPRINT, DinoArtKind.DIG_BRUSH),
                    correctId = DinoArtKind.HIGH_CLIFF_SKY.name.lowercase()
                )
            )
            g to pool
        }

        DinoLessonMode.DINO_EGG_BABIES -> {
            val g = DinoRoundSpec(
                id = "egg_g1",
                isGuided = true,
                badgeArt = DinoArtKind.SPOTTED_EGG_NEST,
                promptTitle = LocalizedText("跟着选：找出刚从蛋壳探头的破壳龙宝宝", "Follow: Find the hatching baby dino"),
                spokenPrompt = LocalizedText("恐龙都是从恐龙蛋里孵出来的！跟着小箭头，找出刚破壳的龙宝宝吧！", "Dinosaurs hatch from eggs! Follow the arrow to pick the hatching baby dino!"),
                options = listOf(opt(DinoArtKind.BABY_DINO_EGG), opt(DinoArtKind.VOLCANO_ISLAND)).shuffled(rng),
                correctId = DinoArtKind.BABY_DINO_EGG.name.lowercase()
            )
            val pool = listOf(
                DinoRoundSpec(
                    id = "egg_q1",
                    isGuided = false,
                    badgeArt = DinoArtKind.BABY_TRICERATOPS,
                    promptTitle = LocalizedText("长着迷你头盾的小三角龙，谁是它的妈妈？", "Who is Baby Triceratops's Mom?"),
                    spokenPrompt = LocalizedText("小三角龙长出了三只迷你小角，快帮它找到大头盾三角龙妈妈吧！", "Baby Triceratops has three tiny horns! Help it find big Triceratops Mom!"),
                    options = trio(DinoArtKind.TRICERATOPS, DinoArtKind.PTEROSAUR, DinoArtKind.PLESIOSAUR),
                    correctId = DinoArtKind.TRICERATOPS.name.lowercase()
                ),
                DinoRoundSpec(
                    id = "egg_q2",
                    isGuided = false,
                    badgeArt = DinoArtKind.BABY_BRACHIO,
                    promptTitle = LocalizedText("长脖子小腕龙在找妈妈，哪位是腕龙妈妈？", "Who is Baby Brachio's Mom?"),
                    spokenPrompt = LocalizedText("小腕龙伸着绿色长脖子呼唤妈妈，哪一位是高高长脖子的长颈腕龙？", "Little Baby Brachio is stretching its neck! Which tall dinosaur is its Mommy?"),
                    options = trio(DinoArtKind.BRACHIOSAURUS, DinoArtKind.ANKYLOSAURUS, DinoArtKind.TREX),
                    correctId = DinoArtKind.BRACHIOSAURUS.name.lowercase()
                ),
                DinoRoundSpec(
                    id = "egg_q3",
                    isGuided = false,
                    badgeArt = DinoArtKind.MAIA_MOM,
                    promptTitle = LocalizedText("慈母龙妈妈正在温暖的窝里守护什么？", "What does Maiasaura Mom guard in her nest?"),
                    spokenPrompt = LocalizedText("慈母龙妈妈围着泥窝转呀转，窝里躺着哪一篮圆圆的斑点恐龙蛋？", "Maiasaura Mom watches her cozy nest! Find the spotted dinosaur eggs!"),
                    options = trio(DinoArtKind.SPOTTED_EGG_NEST, DinoArtKind.DIG_BRUSH, DinoArtKind.VOLCANO_ISLAND),
                    correctId = DinoArtKind.SPOTTED_EGG_NEST.name.lowercase()
                ),
                DinoRoundSpec(
                    id = "egg_q4",
                    isGuided = false,
                    badgeArt = DinoArtKind.TRICERATOPS,
                    promptTitle = LocalizedText("三角龙妈妈身边，哪个是它的小宝宝？", "Which baby belongs to Triceratops Mom?"),
                    spokenPrompt = LocalizedText("三角龙妈妈低头蹭蹭孩子，哪只蓝色小恐龙是小三角龙宝宝？", "Triceratops Mom nuzzles her little one! Which baby dino is Baby Triceratops?"),
                    options = trio(DinoArtKind.BABY_TRICERATOPS, DinoArtKind.BABY_BRACHIO, DinoArtKind.PREHISTORIC_FISH),
                    correctId = DinoArtKind.BABY_TRICERATOPS.name.lowercase()
                )
            )
            g to pool
        }

        DinoLessonMode.DINO_DIETS_TEETH -> {
            val g = DinoRoundSpec(
                id = "diet_g1",
                isGuided = true,
                badgeArt = DinoArtKind.BRACHIOSAURUS,
                promptTitle = LocalizedText("跟着选：喂长颈腕龙吃高大蕨树嫩叶", "Follow: Feed tall fern leaves to Brachiosaurus"),
                spokenPrompt = LocalizedText("长颈腕龙是温柔的食草恐龙，跟着小箭头，喂它吃高大蕨树上的绿叶吧！", "Brachiosaurus is a plant-eater! Follow the arrow to feed it tall fern tree leaves!"),
                options = listOf(opt(DinoArtKind.FERN_TREE), opt(DinoArtKind.MEAT_DRUMSTICK)).shuffled(rng),
                correctId = DinoArtKind.FERN_TREE.name.lowercase()
            )
            val pool = listOf(
                DinoRoundSpec(
                    id = "diet_q1",
                    isGuided = false,
                    badgeArt = DinoArtKind.TREX,
                    promptTitle = LocalizedText("嘴巴大、牙齿尖尖的霸王龙爱吃什么？", "What does sharp-toothed T-Rex eat?"),
                    spokenPrompt = LocalizedText("霸王龙长着锋利的锯齿大牙，它是食肉恐龙，快选出它爱吃的肉排吧！", "Mighty T-Rex has sharp pointy teeth! Pick the meat that this carnivore eats!"),
                    options = trio(DinoArtKind.MEAT_DRUMSTICK, DinoArtKind.FERN_TREE, DinoArtKind.TENDER_GRASS),
                    correctId = DinoArtKind.MEAT_DRUMSTICK.name.lowercase()
                ),
                DinoRoundSpec(
                    id = "diet_q2",
                    isGuided = false,
                    badgeArt = DinoArtKind.TRICERATOPS,
                    promptTitle = LocalizedText("低着大脑袋走路的三角龙最爱吃什么？", "What does plant-eating Triceratops eat?"),
                    spokenPrompt = LocalizedText("三角龙是食草恐龙，嘴巴离地面很近，最爱吃哪丛鲜嫩青草？", "Triceratops is a low-browsing plant-eater! Find the fresh green leaves on the ground!"),
                    options = trio(DinoArtKind.TENDER_GRASS, DinoArtKind.MEAT_DRUMSTICK, DinoArtKind.PREHISTORIC_FISH),
                    correctId = DinoArtKind.TENDER_GRASS.name.lowercase()
                ),
                DinoRoundSpec(
                    id = "diet_q3",
                    isGuided = false,
                    badgeArt = DinoArtKind.SPINOSAURUS,
                    promptTitle = LocalizedText("背帆棘龙和飞天翼龙最爱去水里抓什么吃？", "What does Spinosaurus catch in the water?"),
                    spokenPrompt = LocalizedText("背帆棘龙站在河边盯着水面，它最喜欢捕食哪条游动的史前小鱼？", "Spinosaurus wades in the river watching the water! Pick the swimming fish it catches!"),
                    options = trio(DinoArtKind.PREHISTORIC_FISH, DinoArtKind.FERN_TREE, DinoArtKind.DIG_BRUSH),
                    correctId = DinoArtKind.PREHISTORIC_FISH.name.lowercase()
                ),
                DinoRoundSpec(
                    id = "diet_q4",
                    isGuided = false,
                    badgeArt = DinoArtKind.FERN_TREE,
                    promptTitle = LocalizedText("高高树顶的蕨叶，只有哪只长脖子恐龙吃得到？", "Who can reach the highest fern leaves?"),
                    spokenPrompt = LocalizedText("高大蕨树顶上的叶子太高啦，哪只恐龙伸长脖子就能轻松吃到？", "The fern tree leaves are way up high! Which dinosaur has a long neck to reach them?"),
                    options = trio(DinoArtKind.BRACHIOSAURUS, DinoArtKind.TREX, DinoArtKind.ANKYLOSAURUS),
                    correctId = DinoArtKind.BRACHIOSAURUS.name.lowercase()
                )
            )
            g to pool
        }

        DinoLessonMode.FOSSIL_DIGGERS -> {
            val g = DinoRoundSpec(
                id = "fossil_g1",
                isGuided = true,
                badgeArt = DinoArtKind.FOSSIL_SKULL,
                promptTitle = LocalizedText("跟着选：用哪件工具轻轻刷去化石上的泥沙？", "Follow: Pick the brush to clean fossils"),
                spokenPrompt = LocalizedText("化石很珍贵不能敲碎哦！跟着小箭头，选软软的考古小刷清理泥沙吧！", "Fossils are delicate! Follow the arrow and pick the soft digging brush to clean off sand!"),
                options = listOf(opt(DinoArtKind.DIG_BRUSH), opt(DinoArtKind.VOLCANO_ISLAND)).shuffled(rng),
                correctId = DinoArtKind.DIG_BRUSH.name.lowercase()
            )
            val pool = listOf(
                DinoRoundSpec(
                    id = "fossil_q1",
                    isGuided = false,
                    badgeArt = DinoArtKind.TREX,
                    promptTitle = LocalizedText("恐龙走过泥地变成石头，留下了哪块足迹化石？", "Which stone shows a 3-toed dino footprint?"),
                    spokenPrompt = LocalizedText("千万年前大恐龙踩在湿泥地上，变成了哪块三趾足迹化石？", "Millions of years ago a dinosaur stepped in mud! Which stone shows the three-toed footprint fossil?"),
                    options = trio(DinoArtKind.FOSSIL_FOOTPRINT, DinoArtKind.GOLDEN_AMBER, DinoArtKind.SPOTTED_EGG_NEST),
                    correctId = DinoArtKind.FOSSIL_FOOTPRINT.name.lowercase()
                ),
                DinoRoundSpec(
                    id = "fossil_q2",
                    isGuided = false,
                    badgeArt = DinoArtKind.DIG_BRUSH,
                    promptTitle = LocalizedText("哪一块是带一排肋骨与脊椎的恐龙骨架化石？", "Which fossil shows a dinosaur rib skeleton?"),
                    spokenPrompt = LocalizedText("博物馆要把恐龙骨头拼起来啦，哪一块是一节节肋骨组成的恐龙骨架化石？", "The museum is building a dino display! Find the fossil showing ribs and backbone!"),
                    options = trio(DinoArtKind.FOSSIL_SKELETON, DinoArtKind.FOSSIL_FOOTPRINT, DinoArtKind.FERN_TREE),
                    correctId = DinoArtKind.FOSSIL_SKELETON.name.lowercase()
                ),
                DinoRoundSpec(
                    id = "fossil_q3",
                    isGuided = false,
                    badgeArt = DinoArtKind.GOLDEN_AMBER,
                    promptTitle = LocalizedText("松树树脂滴落变硬，包裹小虫子变成了什么？", "What golden gem traps ancient bugs in tree resin?"),
                    spokenPrompt = LocalizedText("史前松树流下金黄色树脂，把小昆虫包在里面亮晶晶的，哪颗是金色琥珀？", "Golden pine resin hardened around a tiny ancient bug! Find the glowing golden amber!"),
                    options = trio(DinoArtKind.GOLDEN_AMBER, DinoArtKind.FOSSIL_FOOTPRINT, DinoArtKind.FOSSIL_SKELETON),
                    correctId = DinoArtKind.GOLDEN_AMBER.name.lowercase()
                ),
                DinoRoundSpec(
                    id = "fossil_q4",
                    isGuided = false,
                    badgeArt = DinoArtKind.FOSSIL_SKULL,
                    promptTitle = LocalizedText("看眼睛孔和大嘴巴轮廓，哪一块是恐龙头骨化石？", "Which fossil is the dinosaur skull?"),
                    spokenPrompt = LocalizedText("仔细观察岩石上的大眼眶和颌骨，哪一块是完整的恐龙头骨化石？", "Look for the big eye socket in the stone! Which piece is the dinosaur skull fossil?"),
                    options = trio(DinoArtKind.FOSSIL_SKULL, DinoArtKind.GOLDEN_AMBER, DinoArtKind.FOSSIL_FOOTPRINT),
                    correctId = DinoArtKind.FOSSIL_SKULL.name.lowercase()
                )
            )
            g to pool
        }
    }

    val quizCount = if (isCapstone) 4 else 3
    val picked = quizPool.shuffled(rng).take(quizCount.coerceAtMost(quizPool.size))
    return if (isQuickReview) picked else listOf(guided) + picked
}
