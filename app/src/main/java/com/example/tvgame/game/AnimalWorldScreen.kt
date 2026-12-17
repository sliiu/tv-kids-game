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
import com.example.tvgame.ui.theme.CreamBorder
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
 * 动物岛 6 大分龄螺旋生态教学主题（覆盖 2 岁农场认知 → 3 岁母子/食性 → 4 岁栖息地/花纹 → 5–6 岁足迹追踪/动物本领百科）
 */
enum class AnimalLessonMode(
    val accentColor: Color,
    val introRawKey: String,
    val revealRawKey: String,
    val showcaseArt: AnimalArtKind
) {
    FARM_FRIENDS(
        accentColor = Color(0xFF47A76A),
        introRawKey = "animal_farm_intro",
        revealRawKey = "animal_farm_reveal",
        showcaseArt = AnimalArtKind.COW
    ),
    BABY_FIND_MOM(
        accentColor = Color(0xFFE58C45),
        introRawKey = "animal_baby_intro",
        revealRawKey = "animal_baby_reveal",
        showcaseArt = AnimalArtKind.FROG
    ),
    ANIMAL_FAVORITE_FOOD(
        accentColor = Color(0xFF56B365),
        introRawKey = "animal_food_intro",
        revealRawKey = "animal_food_reveal",
        showcaseArt = AnimalArtKind.PANDA
    ),
    ANIMAL_HOMES_HABITATS(
        accentColor = Color(0xFF2E95B8),
        introRawKey = "animal_home_intro",
        revealRawKey = "animal_home_reveal",
        showcaseArt = AnimalArtKind.WHALE
    ),
    COATS_AND_FOOTPRINTS(
        accentColor = Color(0xFFD97925),
        introRawKey = "animal_coat_intro",
        revealRawKey = "animal_coat_reveal",
        showcaseArt = AnimalArtKind.ZEBRA
    ),
    ANIMAL_SUPER_SKILLS(
        accentColor = Color(0xFF3E8E68),
        introRawKey = "animal_skill_intro",
        revealRawKey = "animal_skill_reveal",
        showcaseArt = AnimalArtKind.OWL
    )
}

/**
 * 动物岛 28 种 3D 黏土绘本矢量图元（小动物、幼崽、最爱食物、自然家园、花纹皮毛与脚印线索）
 */
enum class AnimalArtKind(
    val shortTitle: LocalizedText,
    val spokenName: LocalizedText
) {
    COW(
        shortTitle = LocalizedText("花奶牛", "Spotted Cow"),
        spokenName = LocalizedText("哞哞叫的花奶牛", "Mooing Spotted Cow")
    ),
    PIGGY(
        shortTitle = LocalizedText("粉小猪", "Pink Piggy"),
        spokenName = LocalizedText("呼噜噜的粉小猪", "Snorting Pink Piggy")
    ),
    DUCK(
        shortTitle = LocalizedText("黄小鸭", "Yellow Duck"),
        spokenName = LocalizedText("嘎嘎游水的黄小鸭", "Quacking Yellow Duck")
    ),
    SHEEP(
        shortTitle = LocalizedText("小绵羊", "Fluffy Sheep"),
        spokenName = LocalizedText("咩咩叫的卷毛绵羊", "Fluffy White Sheep")
    ),
    KITTY(
        shortTitle = LocalizedText("小猫咪", "Little Kitty"),
        spokenName = LocalizedText("喵喵叫的小猫咪", "Purring Little Kitty")
    ),
    PUPPY(
        shortTitle = LocalizedText("小狗狗", "Happy Puppy"),
        spokenName = LocalizedText("汪汪叫的小狗狗", "Friendly Little Puppy")
    ),
    HEN(
        shortTitle = LocalizedText("母鸡妈妈", "Mother Hen"),
        spokenName = LocalizedText("咯咯哒的母鸡妈妈", "Clucking Mother Hen")
    ),
    CHICK(
        shortTitle = LocalizedText("小鸡宝宝", "Baby Chick"),
        spokenName = LocalizedText("叽叽叫的黄绒毛小鸡", "Fluffy Baby Chick")
    ),
    FROG(
        shortTitle = LocalizedText("青蛙妈妈", "Green Frog"),
        spokenName = LocalizedText("呱呱跳的绿青蛙", "Hopping Green Frog")
    ),
    TADPOLE(
        shortTitle = LocalizedText("小蝌蚪", "Little Tadpole"),
        spokenName = LocalizedText("甩着尾巴游水的小蝌蚪", "Swimming Little Tadpole")
    ),
    LAMB(
        shortTitle = LocalizedText("小羊羔", "Baby Lamb"),
        spokenName = LocalizedText("找妈妈的小羊羔", "Little Baby Lamb")
    ),
    PANDA(
        shortTitle = LocalizedText("大熊猫", "Giant Panda"),
        spokenName = LocalizedText("圆滚滚的黑白大熊猫", "Black and White Giant Panda")
    ),
    BUNNY(
        shortTitle = LocalizedText("小白兔", "White Bunny"),
        spokenName = LocalizedText("长耳朵蹦蹦跳的小白兔", "Long-eared White Bunny")
    ),
    MONKEY(
        shortTitle = LocalizedText("小猴子", "Little Monkey"),
        spokenName = LocalizedText("机灵爬树的小猴子", "Playful Little Monkey")
    ),
    WHALE(
        shortTitle = LocalizedText("大鲸鱼", "Blue Whale"),
        spokenName = LocalizedText("头顶喷水柱的大鲸鱼", "Spouting Blue Whale")
    ),
    BEE(
        shortTitle = LocalizedText("小蜜蜂", "Busy Bee"),
        spokenName = LocalizedText("嗡嗡采蜜的小蜜蜂", "Buzzing Honey Bee")
    ),
    BIRD(
        shortTitle = LocalizedText("唱歌小鸟", "Songbird"),
        spokenName = LocalizedText("叽叽喳喳的蓝小鸟", "Singing Little Bird")
    ),
    OWL(
        shortTitle = LocalizedText("猫头鹰", "Night Owl"),
        spokenName = LocalizedText("大眼睛夜间守卫猫头鹰", "Big-eyed Night Owl")
    ),
    ZEBRA(
        shortTitle = LocalizedText("小斑马", "Striped Zebra"),
        spokenName = LocalizedText("穿黑白条纹衣的小斑马", "Black-and-white Striped Zebra")
    ),
    GIRAFFE(
        shortTitle = LocalizedText("长颈鹿", "Tall Giraffe"),
        spokenName = LocalizedText("长脖子高个子长颈鹿", "Long-necked Tall Giraffe")
    ),
    LADYBUG(
        shortTitle = LocalizedText("七星瓢虫", "Red Ladybug"),
        spokenName = LocalizedText("穿红衣黑圆点的七星瓢虫", "Spotted Red Ladybug")
    ),
    FOOD_BAMBOO(
        shortTitle = LocalizedText("翠绿竹子", "Green Bamboo"),
        spokenName = LocalizedText("清脆香甜的翠绿竹子", "Crunchy Green Bamboo")
    ),
    FOOD_FISH(
        shortTitle = LocalizedText("美味小鱼", "Little Fish"),
        spokenName = LocalizedText("鲜美的小鱼干", "Yummy Little Fish")
    ),
    FOOD_CARROT(
        shortTitle = LocalizedText("甜胡萝卜", "Sweet Carrot"),
        spokenName = LocalizedText("脆脆甜甜的红胡萝卜", "Crunchy Orange Carrot")
    ),
    FOOD_BANANA(
        shortTitle = LocalizedText("黄香蕉", "Yellow Banana"),
        spokenName = LocalizedText("香香软软的弯香蕉", "Sweet Yellow Banana")
    ),
    FOOD_BONE(
        shortTitle = LocalizedText("香骨头", "Yummy Bone"),
        spokenName = LocalizedText("小狗最爱的香骨头", "Crunchy Puppy Bone")
    ),
    HOME_OCEAN(
        shortTitle = LocalizedText("蔚蓝大海", "Blue Ocean"),
        spokenName = LocalizedText("浪花朵朵的蔚蓝大海", "Sparkling Blue Ocean")
    ),
    HOME_HIVE(
        shortTitle = LocalizedText("金色蜂巢", "Honeycomb Hive"),
        spokenName = LocalizedText("甜甜的金色蜂巢小屋", "Golden Honeycomb Hive")
    ),
    HOME_NEST(
        shortTitle = LocalizedText("树枝鸟窝", "Cozy Bird Nest"),
        spokenName = LocalizedText("树枝编成的温暖鸟窝", "Warm Twig Bird Nest")
    ),
    HOME_POND(
        shortTitle = LocalizedText("荷叶池塘", "Lotus Pond"),
        spokenName = LocalizedText("飘着大荷叶的清澈池塘", "Clear Green Lotus Pond")
    ),
    CLUE_ZEBRA_STRIPES(
        shortTitle = LocalizedText("黑白条纹", "Striped Coat"),
        spokenName = LocalizedText("黑白相间的条纹花衣", "Black and White Stripes")
    ),
    CLUE_GIRAFFE_SPOTS(
        shortTitle = LocalizedText("棕黄斑纹", "Giraffe Spots"),
        spokenName = LocalizedText("暖黄底棕色块斑纹", "Golden Brown Giraffe Spots")
    ),
    CLUE_LADYBUG_DOTS(
        shortTitle = LocalizedText("红底黑点", "Polka Shell"),
        spokenName = LocalizedText("红亮亮带黑圆点的外壳", "Red Shell with Black Dots")
    ),
    CLUE_DUCK_FOOTPRINT(
        shortTitle = LocalizedText("小鸭脚印", "Webbed Footprint"),
        spokenName = LocalizedText("像小扇子一样的连蹼脚印", "Fan-shaped Webbed Footprint")
    ),
    CLUE_CAT_PAW(
        shortTitle = LocalizedText("梅花脚印", "Plum Pawprint"),
        spokenName = LocalizedText("像小梅花一样的软肉垫脚印", "Plum-blossom Cat Pawprint")
    );

    val optionAudioKey: String
        get() = "animal_opt_${name.lowercase()}"
}

internal data class AnimalCardOption(
    val id: String,
    val art: AnimalArtKind,
    val label: LocalizedText = art.shortTitle,
    val spokenName: LocalizedText = art.shortTitle,
    val audioKey: String = art.optionAudioKey,
    val imageToken: String? = null
)

internal data class AnimalRoundSpec(
    val id: String,
    val isGuided: Boolean,
    val badgeArt: AnimalArtKind,
    val promptTitle: LocalizedText,
    val spokenPrompt: LocalizedText,
    val gentleRetry: LocalizedText,
    val options: List<AnimalCardOption>,
    val correctId: String,
    val promptRawKey: String = "animal_${id}_prompt",
    val badgeImage: String? = null
)

/**
 * 动物岛核心引擎 `ANIMAL_WORLD`（三幕式蒙氏「认 → 跟 → 测」3D 黏土动物生态剧场）：
 * - 第一幕（认）：推开木谷仓门 / 拨开竹林叶片，亲手按 `OK` 呼唤主角小动物蹦跳登场；
 * - 第二幕（跟）：弹跳引导箭头零挫败感示范配对；
 * - 第三幕（测）：按 `sessionSeed` 随机组合 3–4 道正式题，题目语音永远先行，连续 2 次失误自动点亮救援箭头。
 */
@Composable
fun AnimalWorldScreen(
    language: AppLanguage,
    audioManager: KidsAudioManager,
    mode: AnimalLessonMode,
    levelTitle: LocalizedText,
    rewardSticker: StickerId = StickerId.SAFARI_LION,
    isCapstone: Boolean = false,
    contentManifest: String? = null,
    onLevelCompleted: (stars: Int) -> Unit,
    onBackToHome: () -> Unit
) {
    val context = LocalContext.current
    val externalPack = remember(contentManifest, mode) {
        contentManifest?.let { GameContentJsonLoader.loadAnimalWorldPack(context, it, fallbackMode = mode) }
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
            buildAnimalWorldRounds(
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
            InteractiveAnimalDiscoveryStage(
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
                                AnimalArtwork(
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
                                label = "animal_dim"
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
                                            AnimalArtwork(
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
private fun InteractiveAnimalDiscoveryStage(
    language: AppLanguage,
    audioManager: KidsAudioManager,
    mode: AnimalLessonMode,
    introOverride: AnimalExternalIntroSpec? = null,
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
            AnimalLessonMode.FARM_FRIENDS -> LocalizedText(
                "欢迎来到阳光小农场！小动物藏在红木谷仓里啦，按一下确认键，敲开门认识它们吧！",
                "Welcome to Sunny Farm! Press OK to open the red barn door and meet our animal friends!"
            )
            AnimalLessonMode.BABY_FIND_MOM -> LocalizedText(
                "池塘边的小蝌蚪正在找妈妈呢！按一下确认键，看看它长大后会变成谁吧！",
                "Little Tadpole is looking for Mommy by the pond! Press OK to see who Mommy is!"
            )
            AnimalLessonMode.ANIMAL_FAVORITE_FOOD -> LocalizedText(
                "动物餐厅开饭啦！小动物肚子咕咕叫，按一下确认键，看看大熊猫最爱吃什么吧！",
                "Animal Cafe is open! Press OK to see Giant Panda's favorite crunchy snack!"
            )
            AnimalLessonMode.ANIMAL_HOMES_HABITATS -> LocalizedText(
                "每种小动物都有温暖的家！按一下确认键，看看喷水的大鲸鱼住在哪里吧！",
                "Every animal has a cozy home! Press OK to see where the big spouting whale lives!"
            )
            AnimalLessonMode.COATS_AND_FOOTPRINTS -> LocalizedText(
                "森林小侦探出发！小动物留下了漂亮花纹和脚印，按一下确认键，揭开条纹花衣的主人吧！",
                "Animal Detective time! Press OK to reveal who wears the black-and-white striped coat!"
            )
            AnimalLessonMode.ANIMAL_SUPER_SKILLS -> LocalizedText(
                "动物世界藏着许多神奇本领！按一下确认键，看看夜里睁大眼睛守护森林的是谁吧！",
                "Animals have amazing super skills! Press OK to meet the big-eyed night guardian!"
            )
        }.get(language)
    }

    val revealVoice = remember(mode, language) {
        when (mode) {
            AnimalLessonMode.FARM_FRIENDS -> LocalizedText(
                "哞哞哞！黑白花斑的花奶牛出来打招呼啦！再按确认键，一起认识更多农场朋友吧！",
                "Moo moo! Spotted Cow came out to say hello! Press OK to meet more farm friends!"
            )
            AnimalLessonMode.BABY_FIND_MOM -> LocalizedText(
                "呱呱呱！小蝌蚪长出四条腿，妈妈就是绿衣裳大眼睛的青蛙妈妈！再按确认键帮宝宝找妈妈吧！",
                "Ribbit ribbit! Tadpole grows up to look just like Green Frog Mommy! Press OK!"
            )
            AnimalLessonMode.ANIMAL_FAVORITE_FOOD -> LocalizedText(
                "咔嚓咔嚓！圆滚滚的大熊猫最爱吃翠绿竹子啦！再按确认键，给小动物们喂美食吧！",
                "Crunch crunch! Giant Panda loves fresh green bamboo! Press OK to feed our animal friends!"
            )
            AnimalLessonMode.ANIMAL_HOMES_HABITATS -> LocalizedText(
                "哗啦啦！大鲸鱼住在浪花朵朵的蔚蓝大海里！再按确认键，送小动物们回各自的家吧！",
                "Splash! Blue Whale lives in the wide blue ocean! Press OK to match animal homes!"
            )
            AnimalLessonMode.COATS_AND_FOOTPRINTS -> LocalizedText(
                "找到啦！穿黑白条纹漂亮衣服的就是小斑马！再按确认键，继续追踪花纹和脚印吧！",
                "Found it! Little Zebra wears the black-and-white stripes! Press OK to track more clues!"
            )
            AnimalLessonMode.ANIMAL_SUPER_SKILLS -> LocalizedText(
                "咕咕咕！猫头鹰夜里眼睛亮晶晶，本领真高强！再按确认键，探索更多动物本领吧！",
                "Hoot hoot! Night Owl sees clearly in the dark! Press OK to discover more animal skills!"
            )
        }.get(language)
    }

    val stageBanner = remember(mode, step, language) {
        if (step == 0) {
            LocalizedText("🐾 按确认键呼唤小动物登场！", "🐾 Press OK to meet our animal friend!").get(language)
        } else {
            LocalizedText("★ 认识啦！再按确认键开始互动吧！", "★ Awesome! Press OK to start playing!").get(language)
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
                                colors = listOf(Color(0xFFE9F8EC), Color(0xFFFFFBF2), Color(0xFFD8F1C8))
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

                    // 顶部轻巧情景标题条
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
                        // 左侧：关联线索图（幼崽 / 竹子 / 大海 / 条纹）
                        val defaultCompanionArt = when (mode) {
                            AnimalLessonMode.FARM_FRIENDS -> AnimalArtKind.DUCK
                            AnimalLessonMode.BABY_FIND_MOM -> AnimalArtKind.TADPOLE
                            AnimalLessonMode.ANIMAL_FAVORITE_FOOD -> AnimalArtKind.FOOD_BAMBOO
                            AnimalLessonMode.ANIMAL_HOMES_HABITATS -> AnimalArtKind.HOME_OCEAN
                            AnimalLessonMode.COATS_AND_FOOTPRINTS -> AnimalArtKind.CLUE_ZEBRA_STRIPES
                            AnimalLessonMode.ANIMAL_SUPER_SKILLS -> AnimalArtKind.BEE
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
                            AnimalArtwork(
                                art = companionArt,
                                imageToken = introOverride?.companionImage,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        // 中央：红屋顶木谷仓门随 t 向两侧滑开，主角 3D 小动物跃出
                        Box(
                            modifier = Modifier.size(196.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            AnimalArtwork(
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
                                    val bushGreen = Color(0xFF52B788)
                                    val bushDark = Color(0xFF388E63)
                                    drawClayOval(
                                        topLeft = Offset(w * 0.04f - slide, h * 0.24f),
                                        ovalSize = Size(w * 0.50f, h * 0.62f),
                                        baseColor = bushGreen
                                    )
                                    drawClayOval(
                                        topLeft = Offset(w * 0.46f + slide, h * 0.24f),
                                        ovalSize = Size(w * 0.50f, h * 0.62f),
                                        baseColor = bushDark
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
private fun AnimalArtwork(
    art: AnimalArtKind,
    imageToken: String? = null,
    modifier: Modifier = Modifier
) {
    if (!imageToken.isNullOrBlank()) {
        ExternalBitmapArtwork(
            tokenOrPath = imageToken,
            modifier = modifier,
            fallback = { AnimalWorldArtCanvas(art = art, modifier = modifier) }
        )
    } else {
        AnimalWorldArtCanvas(art = art, modifier = modifier)
    }
}

/**
 * 3D 黏土动物生态图元绘制画布（全部采用左上暖光球体/椭球体/圆角块与灵动表情）
 */
@Composable
fun AnimalWorldArtCanvas(
    art: AnimalArtKind,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawPictureBookGroundShadow(w * 0.50f, h * 0.90f, w * 0.64f, h * 0.09f, alpha = 0.16f)

        when (art) {
            AnimalArtKind.COW -> {
                // 暖黄小牛角 + 黑白奶牛斑耳朵 + 粉嫩大吻部
                drawClayOval(Offset(w * 0.20f, h * 0.14f), Size(w * 0.13f, h * 0.19f), Color(0xFFF3C677))
                drawClayOval(Offset(w * 0.67f, h * 0.14f), Size(w * 0.13f, h * 0.19f), Color(0xFFF3C677))
                drawClayOval(Offset(w * 0.09f, h * 0.28f), Size(w * 0.18f, h * 0.13f), Color(0xFF3D3A38))
                drawClayOval(Offset(w * 0.73f, h * 0.28f), Size(w * 0.18f, h * 0.13f), Color(0xFF3D3A38))
                drawClaySphere(Offset(w * 0.50f, h * 0.48f), w * 0.30f, Color(0xFFFFFDF8))
                drawCircle(Color(0xFF343231), radius = w * 0.10f, center = Offset(w * 0.35f, h * 0.34f))
                drawCircle(Color(0xFF343231), radius = w * 0.08f, center = Offset(w * 0.66f, h * 0.42f))
                drawClayOval(Offset(w * 0.25f, h * 0.53f), Size(w * 0.50f, h * 0.26f), Color(0xFFFFB5C5))
                drawProportionalCuteFace(Offset(w * 0.50f, h * 0.44f), w * 0.13f, showSmile = false)
                drawCircle(Color(0xFFD46A7E), radius = w * 0.032f, center = Offset(w * 0.40f, h * 0.65f))
                drawCircle(Color(0xFFD46A7E), radius = w * 0.032f, center = Offset(w * 0.60f, h * 0.65f))
            }

            AnimalArtKind.PIGGY -> {
                val pink = Color(0xFFFF9EBB)
                val deepPink = Color(0xFFF27396)
                drawClayOval(Offset(w * 0.16f, h * 0.16f), Size(w * 0.20f, h * 0.22f), deepPink)
                drawClayOval(Offset(w * 0.64f, h * 0.16f), Size(w * 0.20f, h * 0.22f), deepPink)
                drawClaySphere(Offset(w * 0.50f, h * 0.51f), w * 0.32f, pink)
                drawProportionalCuteFace(Offset(w * 0.50f, h * 0.44f), w * 0.14f, showSmile = true)
                drawClayOval(Offset(w * 0.35f, h * 0.53f), Size(w * 0.30f, h * 0.20f), deepPink)
                drawCircle(Color(0xFF8C354E), radius = w * 0.030f, center = Offset(w * 0.44f, h * 0.63f))
                drawCircle(Color(0xFF8C354E), radius = w * 0.030f, center = Offset(w * 0.56f, h * 0.63f))
            }

            AnimalArtKind.DUCK -> {
                val duckYellow = Color(0xFFFFD447)
                drawClayOval(Offset(w * 0.22f, h * 0.50f), Size(w * 0.58f, h * 0.34f), duckYellow)
                drawClaySphere(Offset(w * 0.44f, h * 0.36f), w * 0.22f, duckYellow)
                drawClayOval(Offset(w * 0.15f, h * 0.36f), Size(w * 0.20f, h * 0.12f), Color(0xFFFF8C38))
                drawClayOval(Offset(w * 0.40f, h * 0.57f), Size(w * 0.24f, h * 0.16f), Color(0xFFFFBE2E))
                drawCircle(OutlineWarm, radius = w * 0.035f, center = Offset(w * 0.37f, h * 0.33f))
                drawCircle(Color.White, radius = w * 0.013f, center = Offset(w * 0.36f, h * 0.32f))
                drawCircle(Color(0xFFFF8FAB).copy(alpha = 0.75f), radius = w * 0.038f, center = Offset(w * 0.44f, h * 0.41f))
            }

            AnimalArtKind.SHEEP -> {
                val wool = Color(0xFFFFFCF5)
                for (i in 0 until 8) {
                    val a = (i * 45.0) * PI / 180.0
                    drawClaySphere(
                        Offset(w * 0.50f + (w * 0.22f * cos(a)).toFloat(), h * 0.49f + (h * 0.22f * sin(a)).toFloat()),
                        w * 0.15f,
                        wool
                    )
                }
                drawClayOval(Offset(w * 0.15f, h * 0.41f), Size(w * 0.16f, h * 0.11f), Color(0xFFE6C7A8))
                drawClayOval(Offset(w * 0.69f, h * 0.41f), Size(w * 0.16f, h * 0.11f), Color(0xFFE6C7A8))
                drawClaySphere(Offset(w * 0.50f, h * 0.52f), w * 0.22f, Color(0xFFFFE8CF))
                drawClaySphere(Offset(w * 0.50f, h * 0.29f), w * 0.12f, wool)
                drawProportionalCuteFace(Offset(w * 0.50f, h * 0.54f), w * 0.12f)
            }

            AnimalArtKind.LAMB -> {
                val wool = Color(0xFFFFFDF8)
                for (i in 0 until 6) {
                    val a = (i * 60.0) * PI / 180.0
                    drawClaySphere(
                        Offset(w * 0.50f + (w * 0.16f * cos(a)).toFloat(), h * 0.54f + (h * 0.16f * sin(a)).toFloat()),
                        w * 0.12f,
                        wool
                    )
                }
                drawClayOval(Offset(w * 0.21f, h * 0.46f), Size(w * 0.14f, h * 0.10f), Color(0xFFFFC8D6))
                drawClayOval(Offset(w * 0.65f, h * 0.46f), Size(w * 0.14f, h * 0.10f), Color(0xFFFFC8D6))
                drawClaySphere(Offset(w * 0.50f, h * 0.56f), w * 0.18f, Color(0xFFFFEFE0))
                drawProportionalCuteFace(Offset(w * 0.50f, h * 0.57f), w * 0.10f)
            }

            AnimalArtKind.KITTY -> {
                val orangeCat = Color(0xFFFFB259)
                val leftEar = Path().apply {
                    moveTo(w * 0.22f, h * 0.15f); lineTo(w * 0.18f, h * 0.44f); lineTo(w * 0.42f, h * 0.30f); close()
                }
                val rightEar = Path().apply {
                    moveTo(w * 0.78f, h * 0.15f); lineTo(w * 0.58f, h * 0.30f); lineTo(w * 0.82f, h * 0.44f); close()
                }
                drawPath(leftEar, orangeCat)
                drawPath(rightEar, orangeCat)
                drawClaySphere(Offset(w * 0.50f, h * 0.53f), w * 0.30f, orangeCat)
                drawProportionalCuteFace(Offset(w * 0.50f, h * 0.53f), w * 0.135f)
                drawCircle(Color(0xFFFF7597), radius = w * 0.032f, center = Offset(w * 0.50f, h * 0.54f))
                val wk = (w * 0.020f).coerceAtLeast(1.1f)
                drawLine(OutlineWarm, Offset(w * 0.14f, h * 0.52f), Offset(w * 0.30f, h * 0.54f), wk, StrokeCap.Round)
                drawLine(OutlineWarm, Offset(w * 0.14f, h * 0.60f), Offset(w * 0.30f, h * 0.58f), wk, StrokeCap.Round)
                drawLine(OutlineWarm, Offset(w * 0.70f, h * 0.54f), Offset(w * 0.86f, h * 0.52f), wk, StrokeCap.Round)
                drawLine(OutlineWarm, Offset(w * 0.70f, h * 0.58f), Offset(w * 0.86f, h * 0.60f), wk, StrokeCap.Round)
            }

            AnimalArtKind.PUPPY -> {
                val tanFur = Color(0xFFE0A463)
                val darkEar = Color(0xFF9C5E31)
                drawClayOval(Offset(w * 0.11f, h * 0.32f), Size(w * 0.18f, h * 0.34f), darkEar)
                drawClayOval(Offset(w * 0.71f, h * 0.32f), Size(w * 0.18f, h * 0.34f), darkEar)
                drawClaySphere(Offset(w * 0.50f, h * 0.50f), w * 0.29f, tanFur)
                drawClayOval(Offset(w * 0.35f, h * 0.52f), Size(w * 0.30f, h * 0.21f), Color(0xFFFFF4E3))
                drawProportionalCuteFace(Offset(w * 0.50f, h * 0.47f), w * 0.13f)
                drawClayOval(Offset(w * 0.45f, h * 0.52f), Size(w * 0.10f, h * 0.07f), OutlineWarm)
                drawOval(Color(0xFFFF758F), Offset(w * 0.47f, h * 0.66f), Size(w * 0.07f, h * 0.10f))
            }

            AnimalArtKind.HEN -> {
                val creamHen = Color(0xFFFFF3D9)
                drawClaySphere(Offset(w * 0.44f, h * 0.19f), w * 0.065f, Color(0xFFE63946))
                drawClaySphere(Offset(w * 0.52f, h * 0.16f), w * 0.075f, Color(0xFFE63946))
                drawClaySphere(Offset(w * 0.60f, h * 0.20f), w * 0.060f, Color(0xFFE63946))
                drawClayOval(Offset(w * 0.20f, h * 0.42f), Size(w * 0.60f, h * 0.42f), creamHen)
                drawClaySphere(Offset(w * 0.48f, h * 0.36f), w * 0.21f, creamHen)
                val beak = Path().apply {
                    moveTo(w * 0.28f, h * 0.34f); lineTo(w * 0.14f, h * 0.39f); lineTo(w * 0.28f, h * 0.43f); close()
                }
                drawPath(beak, Color(0xFFFF9F1C))
                drawClaySphere(Offset(w * 0.29f, h * 0.47f), w * 0.045f, Color(0xFFE63946))
                drawClayOval(Offset(w * 0.43f, h * 0.54f), Size(w * 0.25f, h * 0.17f), Color(0xFFF3D5A5))
                drawCircle(OutlineWarm, radius = w * 0.034f, center = Offset(w * 0.39f, h * 0.34f))
                drawCircle(Color.White, radius = w * 0.012f, center = Offset(w * 0.38f, h * 0.33f))
            }

            AnimalArtKind.CHICK -> {
                drawClaySphere(Offset(w * 0.50f, h * 0.55f), w * 0.25f, Color(0xFFFFE055))
                val beak = Path().apply {
                    moveTo(w * 0.50f, h * 0.55f); lineTo(w * 0.43f, h * 0.62f); lineTo(w * 0.57f, h * 0.62f); close()
                }
                drawPath(beak, Color(0xFFFF8C38))
                drawProportionalCuteFace(Offset(w * 0.50f, h * 0.51f), w * 0.12f, showSmile = false)
                drawLine(Color(0xFFFF8C38), Offset(w * 0.43f, h * 0.79f), Offset(w * 0.39f, h * 0.87f), (w * 0.03f).coerceAtLeast(1.2f), StrokeCap.Round)
                drawLine(Color(0xFFFF8C38), Offset(w * 0.57f, h * 0.79f), Offset(w * 0.61f, h * 0.87f), (w * 0.03f).coerceAtLeast(1.2f), StrokeCap.Round)
            }

            AnimalArtKind.FROG -> {
                val frogGreen = Color(0xFF52B765)
                drawClaySphere(Offset(w * 0.33f, h * 0.28f), w * 0.11f, frogGreen)
                drawClaySphere(Offset(w * 0.67f, h * 0.28f), w * 0.11f, frogGreen)
                drawCircle(Color.White, radius = w * 0.068f, center = Offset(w * 0.33f, h * 0.28f))
                drawCircle(Color.White, radius = w * 0.068f, center = Offset(w * 0.67f, h * 0.28f))
                drawCircle(OutlineWarm, radius = w * 0.036f, center = Offset(w * 0.33f, h * 0.28f))
                drawCircle(OutlineWarm, radius = w * 0.036f, center = Offset(w * 0.67f, h * 0.28f))
                drawClayOval(Offset(w * 0.18f, h * 0.34f), Size(w * 0.64f, h * 0.48f), frogGreen)
                drawClayOval(Offset(w * 0.28f, h * 0.52f), Size(w * 0.44f, h * 0.26f), Color(0xFFD8F3DC))
                drawArc(
                    color = OutlineWarm,
                    startAngle = 18f,
                    sweepAngle = 144f,
                    useCenter = false,
                    topLeft = Offset(w * 0.36f, h * 0.44f),
                    size = Size(w * 0.28f, h * 0.14f),
                    style = Stroke(width = (w * 0.03f).coerceAtLeast(1.3f), cap = StrokeCap.Round)
                )
            }

            AnimalArtKind.TADPOLE -> {
                val tadDark = Color(0xFF3D405B)
                val tail = Path().apply {
                    moveTo(w * 0.54f, h * 0.52f)
                    quadraticTo(w * 0.76f, h * 0.38f, w * 0.89f, h * 0.50f)
                    quadraticTo(w * 0.75f, h * 0.64f, w * 0.54f, h * 0.54f)
                    close()
                }
                drawPath(tail, tadDark.copy(alpha = 0.78f))
                drawClayOval(Offset(w * 0.18f, h * 0.36f), Size(w * 0.42f, h * 0.32f), tadDark)
                drawCircle(Color.White, radius = w * 0.045f, center = Offset(w * 0.31f, h * 0.48f))
                drawCircle(OutlineWarm, radius = w * 0.024f, center = Offset(w * 0.30f, h * 0.48f))
                drawCircle(Color(0xFF90E0EF).copy(alpha = 0.7f), radius = w * 0.04f, center = Offset(w * 0.20f, h * 0.26f))
            }

            AnimalArtKind.PANDA -> {
                val dark = Color(0xFF2B2D42)
                drawClaySphere(Offset(w * 0.26f, h * 0.24f), w * 0.11f, dark)
                drawClaySphere(Offset(w * 0.74f, h * 0.24f), w * 0.11f, dark)
                drawClaySphere(Offset(w * 0.50f, h * 0.52f), w * 0.31f, Color(0xFFFFFDF9))
                drawOval(dark, Offset(w * 0.27f, h * 0.40f), Size(w * 0.16f, h * 0.19f))
                drawOval(dark, Offset(w * 0.57f, h * 0.40f), Size(w * 0.16f, h * 0.19f))
                drawCircle(Color.White, radius = w * 0.032f, center = Offset(w * 0.36f, h * 0.48f))
                drawCircle(Color.White, radius = w * 0.032f, center = Offset(w * 0.64f, h * 0.48f))
                drawClayOval(Offset(w * 0.45f, h * 0.56f), Size(w * 0.10f, h * 0.07f), dark)
                drawCircle(Color(0xFFFF9EBB).copy(alpha = 0.72f), radius = w * 0.048f, center = Offset(w * 0.26f, h * 0.60f))
                drawCircle(Color(0xFFFF9EBB).copy(alpha = 0.72f), radius = w * 0.048f, center = Offset(w * 0.74f, h * 0.60f))
            }

            AnimalArtKind.BUNNY -> {
                val white = Color(0xFFFFFCF7)
                rotate(-10f, pivot = Offset(w * 0.36f, h * 0.30f)) {
                    drawClayOval(Offset(w * 0.27f, h * 0.06f), Size(w * 0.16f, h * 0.38f), white)
                    drawOval(Color(0xFFFF9EBB), Offset(w * 0.31f, h * 0.12f), Size(w * 0.08f, h * 0.24f))
                }
                rotate(10f, pivot = Offset(w * 0.64f, h * 0.30f)) {
                    drawClayOval(Offset(w * 0.57f, h * 0.06f), Size(w * 0.16f, h * 0.38f), white)
                    drawOval(Color(0xFFFF9EBB), Offset(w * 0.61f, h * 0.12f), Size(w * 0.08f, h * 0.24f))
                }
                drawClaySphere(Offset(w * 0.50f, h * 0.57f), w * 0.27f, white)
                drawProportionalCuteFace(Offset(w * 0.50f, h * 0.56f), w * 0.13f)
                drawCircle(Color(0xFFFF7597), radius = w * 0.032f, center = Offset(w * 0.50f, h * 0.57f))
            }

            AnimalArtKind.MONKEY -> {
                val brown = Color(0xFFB56E3B)
                val peach = Color(0xFFFFDFBA)
                drawClaySphere(Offset(w * 0.18f, h * 0.50f), w * 0.11f, brown)
                drawClaySphere(Offset(w * 0.82f, h * 0.50f), w * 0.11f, brown)
                drawCircle(peach, radius = w * 0.06f, center = Offset(w * 0.18f, h * 0.50f))
                drawCircle(peach, radius = w * 0.06f, center = Offset(w * 0.82f, h * 0.50f))
                drawClaySphere(Offset(w * 0.50f, h * 0.50f), w * 0.29f, brown)
                drawClaySphere(Offset(w * 0.42f, h * 0.45f), w * 0.14f, peach)
                drawClaySphere(Offset(w * 0.58f, h * 0.45f), w * 0.14f, peach)
                drawClayOval(Offset(w * 0.31f, h * 0.51f), Size(w * 0.38f, h * 0.22f), peach)
                drawProportionalCuteFace(Offset(w * 0.50f, h * 0.50f), w * 0.13f)
            }

            AnimalArtKind.WHALE -> {
                val whaleBlue = Color(0xFF38A3D1)
                // 头顶水花喷泉
                drawArc(
                    color = Color(0xFF90E0EF),
                    startAngle = 180f,
                    sweepAngle = 130f,
                    useCenter = false,
                    topLeft = Offset(w * 0.26f, h * 0.12f),
                    size = Size(w * 0.20f, h * 0.22f),
                    style = Stroke(width = (w * 0.036f).coerceAtLeast(1.4f), cap = StrokeCap.Round)
                )
                drawArc(
                    color = Color(0xFF90E0EF),
                    startAngle = 230f,
                    sweepAngle = 130f,
                    useCenter = false,
                    topLeft = Offset(w * 0.46f, h * 0.12f),
                    size = Size(w * 0.20f, h * 0.22f),
                    style = Stroke(width = (w * 0.036f).coerceAtLeast(1.4f), cap = StrokeCap.Round)
                )
                val tail = Path().apply {
                    moveTo(w * 0.72f, h * 0.58f)
                    lineTo(w * 0.90f, h * 0.42f)
                    lineTo(w * 0.86f, h * 0.60f)
                    lineTo(w * 0.92f, h * 0.74f)
                    close()
                }
                drawPath(tail, whaleBlue)
                drawClayOval(Offset(w * 0.14f, h * 0.34f), Size(w * 0.64f, h * 0.44f), whaleBlue)
                drawClayOval(Offset(w * 0.20f, h * 0.58f), Size(w * 0.46f, h * 0.18f), Color(0xFFE0F7FF))
                drawCircle(OutlineWarm, radius = w * 0.036f, center = Offset(w * 0.30f, h * 0.52f))
                drawCircle(Color.White, radius = w * 0.013f, center = Offset(w * 0.29f, h * 0.51f))
            }

            AnimalArtKind.BEE -> {
                drawClayOval(Offset(w * 0.34f, h * 0.18f), Size(w * 0.18f, h * 0.26f), Color(0xFFD8F3FF))
                drawClayOval(Offset(w * 0.48f, h * 0.18f), Size(w * 0.18f, h * 0.26f), Color(0xFFE8F9FF))
                drawClayOval(Offset(w * 0.20f, h * 0.38f), Size(w * 0.60f, h * 0.40f), Color(0xFFFFD13B))
                drawRoundRect(Color(0xFF2B2D42), Offset(w * 0.42f, h * 0.39f), Size(w * 0.08f, h * 0.38f), CornerRadius(6f, 6f))
                drawRoundRect(Color(0xFF2B2D42), Offset(w * 0.58f, h * 0.41f), Size(w * 0.08f, h * 0.34f), CornerRadius(6f, 6f))
                drawCircle(OutlineWarm, radius = w * 0.034f, center = Offset(w * 0.30f, h * 0.54f))
                drawCircle(Color(0xFFFF8FAB), radius = w * 0.034f, center = Offset(w * 0.33f, h * 0.62f))
            }

            AnimalArtKind.BIRD -> {
                val skyBird = Color(0xFF4CC9F0)
                drawClayOval(Offset(w * 0.22f, h * 0.32f), Size(w * 0.56f, h * 0.46f), skyBird)
                drawClayOval(Offset(w * 0.30f, h * 0.52f), Size(w * 0.36f, h * 0.24f), Color(0xFFFFF8E7))
                drawClayOval(Offset(w * 0.44f, h * 0.42f), Size(w * 0.28f, h * 0.20f), Color(0xFF219EBC))
                val beak = Path().apply {
                    moveTo(w * 0.23f, h * 0.48f); lineTo(w * 0.10f, h * 0.53f); lineTo(w * 0.23f, h * 0.58f); close()
                }
                drawPath(beak, Color(0xFFFFB703))
                drawCircle(OutlineWarm, radius = w * 0.036f, center = Offset(w * 0.34f, h * 0.46f))
                drawCircle(Color.White, radius = w * 0.013f, center = Offset(w * 0.33f, h * 0.45f))
            }

            AnimalArtKind.OWL -> {
                val owlBrown = Color(0xFF8D5B38)
                drawClayOval(Offset(w * 0.20f, h * 0.24f), Size(w * 0.60f, h * 0.60f), owlBrown)
                drawClayOval(Offset(w * 0.31f, h * 0.54f), Size(w * 0.38f, h * 0.26f), Color(0xFFF3D5B5))
                drawClaySphere(Offset(w * 0.38f, h * 0.42f), w * 0.13f, Color(0xFFFFFDF8))
                drawClaySphere(Offset(w * 0.62f, h * 0.42f), w * 0.13f, Color(0xFFFFFDF8))
                drawCircle(OutlineWarm, radius = w * 0.065f, center = Offset(w * 0.38f, h * 0.42f))
                drawCircle(OutlineWarm, radius = w * 0.065f, center = Offset(w * 0.62f, h * 0.42f))
                drawCircle(Color.White, radius = w * 0.024f, center = Offset(w * 0.36f, h * 0.40f))
                drawCircle(Color.White, radius = w * 0.024f, center = Offset(w * 0.60f, h * 0.40f))
                val beak = Path().apply {
                    moveTo(w * 0.50f, h * 0.54f); lineTo(w * 0.44f, h * 0.46f); lineTo(w * 0.56f, h * 0.46f); close()
                }
                drawPath(beak, Color(0xFFFFB703))
            }

            AnimalArtKind.ZEBRA -> {
                val white = Color(0xFFFFFDF9)
                val dark = Color(0xFF2B2D42)
                drawClayOval(Offset(w * 0.22f, h * 0.16f), Size(w * 0.13f, h * 0.20f), white)
                drawClayOval(Offset(w * 0.65f, h * 0.16f), Size(w * 0.13f, h * 0.20f), white)
                drawClaySphere(Offset(w * 0.50f, h * 0.48f), w * 0.29f, white)
                for (sy in listOf(0.28f, 0.37f, 0.46f)) {
                    drawRoundRect(dark, Offset(w * 0.23f, h * sy), Size(w * 0.16f, h * 0.045f), CornerRadius(4f, 4f))
                    drawRoundRect(dark, Offset(w * 0.61f, h * sy), Size(w * 0.16f, h * 0.045f), CornerRadius(4f, 4f))
                }
                drawClayOval(Offset(w * 0.33f, h * 0.55f), Size(w * 0.34f, h * 0.21f), dark)
                drawCircle(Color.White, radius = w * 0.024f, center = Offset(w * 0.43f, h * 0.65f))
                drawCircle(Color.White, radius = w * 0.024f, center = Offset(w * 0.57f, h * 0.65f))
                drawProportionalCuteFace(Offset(w * 0.50f, h * 0.45f), w * 0.125f, showSmile = false)
            }

            AnimalArtKind.GIRAFFE -> {
                val gold = Color(0xFFFFCC4D)
                val spot = Color(0xFFB56527)
                // 长脖子 + 小鹿角
                drawClayRoundBlock(Offset(w * 0.41f, h * 0.44f), Size(w * 0.18f, h * 0.40f), gold, cornerRadius = w * 0.07f)
                drawCircle(spot, radius = w * 0.045f, center = Offset(w * 0.47f, h * 0.62f))
                drawCircle(spot, radius = w * 0.042f, center = Offset(w * 0.53f, h * 0.74f))
                drawLine(spot, Offset(w * 0.42f, h * 0.12f), Offset(w * 0.44f, h * 0.24f), (w * 0.035f).coerceAtLeast(1.4f), StrokeCap.Round)
                drawLine(spot, Offset(w * 0.58f, h * 0.12f), Offset(w * 0.56f, h * 0.24f), (w * 0.035f).coerceAtLeast(1.4f), StrokeCap.Round)
                drawClaySphere(Offset(w * 0.42f, h * 0.11f), w * 0.045f, spot)
                drawClaySphere(Offset(w * 0.58f, h * 0.11f), w * 0.045f, spot)
                drawClaySphere(Offset(w * 0.50f, h * 0.35f), w * 0.21f, gold)
                drawClayOval(Offset(w * 0.36f, h * 0.38f), Size(w * 0.28f, h * 0.16f), Color(0xFFFFE6A7))
                drawProportionalCuteFace(Offset(w * 0.50f, h * 0.34f), w * 0.105f)
            }

            AnimalArtKind.LADYBUG -> {
                drawClaySphere(Offset(w * 0.50f, h * 0.27f), w * 0.15f, Color(0xFF2B2D42))
                drawClaySphere(Offset(w * 0.50f, h * 0.55f), w * 0.29f, Color(0xFFE63946))
                drawLine(Color(0xFF2B2D42), Offset(w * 0.50f, h * 0.28f), Offset(w * 0.50f, h * 0.83f), (w * 0.03f).coerceAtLeast(1.3f))
                listOf(
                    0.36f to 0.45f, 0.64f to 0.45f,
                    0.34f to 0.62f, 0.66f to 0.62f,
                    0.42f to 0.74f, 0.58f to 0.74f
                ).forEach { (dx, dy) ->
                    drawCircle(Color(0xFF2B2D42), radius = w * 0.042f, center = Offset(w * dx, h * dy))
                }
            }

            AnimalArtKind.FOOD_BAMBOO -> {
                val green = Color(0xFF52B765)
                for ((bx, topY) in listOf(0.38f to 0.16f, 0.58f to 0.22f)) {
                    drawClayRoundBlock(Offset(w * bx, h * topY), Size(w * 0.11f, h * 0.62f), green, cornerRadius = w * 0.04f)
                    drawLine(Color(0xFFD8F3DC), Offset(w * bx, h * (topY + 0.20f)), Offset(w * (bx + 0.11f), h * (topY + 0.20f)), (w * 0.025f).coerceAtLeast(1.1f))
                    drawLine(Color(0xFFD8F3DC), Offset(w * bx, h * (topY + 0.40f)), Offset(w * (bx + 0.11f), h * (topY + 0.40f)), (w * 0.025f).coerceAtLeast(1.1f))
                }
                drawClayOval(Offset(w * 0.20f, h * 0.30f), Size(w * 0.20f, h * 0.09f), Color(0xFF74C69D))
                drawClayOval(Offset(w * 0.66f, h * 0.38f), Size(w * 0.20f, h * 0.09f), Color(0xFF74C69D))
            }

            AnimalArtKind.FOOD_FISH -> {
                val coral = Color(0xFFFF7A59)
                val tail = Path().apply {
                    moveTo(w * 0.68f, h * 0.52f); lineTo(w * 0.88f, h * 0.36f); lineTo(w * 0.88f, h * 0.68f); close()
                }
                drawPath(tail, coral)
                drawClayOval(Offset(w * 0.16f, h * 0.35f), Size(w * 0.56f, h * 0.34f), Color(0xFF4CC9F0))
                drawCircle(OutlineWarm, radius = w * 0.036f, center = Offset(w * 0.29f, h * 0.49f))
                drawCircle(Color.White, radius = w * 0.013f, center = Offset(w * 0.28f, h * 0.48f))
            }

            AnimalArtKind.FOOD_CARROT -> {
                drawClayOval(Offset(w * 0.38f, h * 0.12f), Size(w * 0.11f, h * 0.18f), Color(0xFF52B765))
                drawClayOval(Offset(w * 0.50f, h * 0.12f), Size(w * 0.11f, h * 0.18f), Color(0xFF40916C))
                val body = Path().apply {
                    moveTo(w * 0.32f, h * 0.28f)
                    lineTo(w * 0.68f, h * 0.28f)
                    lineTo(w * 0.50f, h * 0.85f)
                    close()
                }
                drawPath(body, Brush.verticalGradient(listOf(Color(0xFFFF9F1C), Color(0xFFE85D04))))
            }

            AnimalArtKind.FOOD_BANANA -> {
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

            AnimalArtKind.FOOD_BONE -> {
                val cream = Color(0xFFFFF8EB)
                listOf(
                    0.24f to 0.42f, 0.24f to 0.58f,
                    0.76f to 0.42f, 0.76f to 0.58f
                ).forEach { (bx, by) ->
                    drawClaySphere(Offset(w * bx, h * by), w * 0.11f, cream)
                }
                drawClayRoundBlock(Offset(w * 0.25f, h * 0.43f), Size(w * 0.50f, h * 0.14f), cream, cornerRadius = w * 0.05f)
            }

            AnimalArtKind.HOME_OCEAN -> {
                drawClayRoundBlock(Offset(w * 0.12f, h * 0.36f), Size(w * 0.76f, h * 0.44f), Color(0xFF219EBC), cornerRadius = w * 0.12f)
                drawClayOval(Offset(w * 0.16f, h * 0.46f), Size(w * 0.32f, h * 0.13f), Color(0xFF90E0EF))
                drawClayOval(Offset(w * 0.50f, h * 0.56f), Size(w * 0.34f, h * 0.13f), Color(0xFFCAF0F8))
                drawClaySphere(Offset(w * 0.72f, h * 0.24f), w * 0.10f, StarGold)
            }

            AnimalArtKind.HOME_HIVE -> {
                val honey = Color(0xFFFFB703)
                drawClayOval(Offset(w * 0.26f, h * 0.20f), Size(w * 0.48f, h * 0.18f), honey)
                drawClayOval(Offset(w * 0.18f, h * 0.34f), Size(w * 0.64f, h * 0.22f), Color(0xFFF4A21D))
                drawClayOval(Offset(w * 0.24f, h * 0.52f), Size(w * 0.52f, h * 0.22f), honey)
                drawCircle(Color(0xFF5C3A18), radius = w * 0.085f, center = Offset(w * 0.50f, h * 0.58f))
            }

            AnimalArtKind.HOME_NEST -> {
                drawClayOval(Offset(w * 0.14f, h * 0.44f), Size(w * 0.72f, h * 0.34f), Color(0xFFA66E38))
                drawClayOval(Offset(w * 0.22f, h * 0.48f), Size(w * 0.56f, h * 0.18f), Color(0xFF7D4F2B))
                drawClayOval(Offset(w * 0.33f, h * 0.36f), Size(w * 0.15f, h * 0.19f), Color(0xFFE0F7FA))
                drawClayOval(Offset(w * 0.50f, h * 0.36f), Size(w * 0.15f, h * 0.19f), Color(0xFFFFF8E7))
            }

            AnimalArtKind.HOME_POND -> {
                drawClayOval(Offset(w * 0.12f, h * 0.44f), Size(w * 0.76f, h * 0.36f), Color(0xFF4CC9F0))
                drawClayOval(Offset(w * 0.22f, h * 0.48f), Size(w * 0.38f, h * 0.22f), Color(0xFF52B765))
                drawClaySphere(Offset(w * 0.64f, h * 0.46f), w * 0.09f, Color(0xFFFF8FAB))
            }

            AnimalArtKind.CLUE_ZEBRA_STRIPES -> {
                drawClayRoundBlock(Offset(w * 0.16f, h * 0.18f), Size(w * 0.68f, h * 0.64f), Color(0xFFFFFDF8), cornerRadius = w * 0.12f)
                for (sx in listOf(0.26f, 0.44f, 0.62f)) {
                    drawRoundRect(Color(0xFF2B2D42), Offset(w * sx, h * 0.22f), Size(w * 0.10f, h * 0.54f), CornerRadius(8f, 8f))
                }
            }

            AnimalArtKind.CLUE_GIRAFFE_SPOTS -> {
                drawClayRoundBlock(Offset(w * 0.16f, h * 0.18f), Size(w * 0.68f, h * 0.64f), Color(0xFFFFD166), cornerRadius = w * 0.12f)
                listOf(0.32f to 0.36f, 0.62f to 0.38f, 0.46f to 0.58f, 0.30f to 0.66f, 0.66f to 0.66f).forEach { (px, py) ->
                    drawClaySphere(Offset(w * px, h * py), w * 0.085f, Color(0xFFB56527))
                }
            }

            AnimalArtKind.CLUE_LADYBUG_DOTS -> {
                drawClayRoundBlock(Offset(w * 0.16f, h * 0.18f), Size(w * 0.68f, h * 0.64f), Color(0xFFE63946), cornerRadius = w * 0.14f)
                listOf(0.34f to 0.36f, 0.66f to 0.36f, 0.50f to 0.52f, 0.34f to 0.66f, 0.66f to 0.66f).forEach { (px, py) ->
                    drawCircle(Color(0xFF2B2D42), radius = w * 0.062f, center = Offset(w * px, h * py))
                }
            }

            AnimalArtKind.CLUE_DUCK_FOOTPRINT -> {
                val webOrange = Color(0xFFFF8C38)
                val fan = Path().apply {
                    moveTo(w * 0.50f, h * 0.78f)
                    lineTo(w * 0.22f, h * 0.28f)
                    quadraticTo(w * 0.36f, h * 0.38f, w * 0.50f, h * 0.22f)
                    quadraticTo(w * 0.64f, h * 0.38f, w * 0.78f, h * 0.28f)
                    close()
                }
                drawPath(fan, webOrange)
            }

            AnimalArtKind.CLUE_CAT_PAW -> {
                val paw = Color(0xFFE07A9A)
                drawClayOval(Offset(w * 0.32f, h * 0.48f), Size(w * 0.36f, h * 0.28f), paw)
                listOf(0.26f to 0.38f, 0.41f to 0.28f, 0.59f to 0.28f, 0.74f to 0.38f).forEach { (px, py) ->
                    drawClaySphere(Offset(w * px, h * py), w * 0.075f, paw)
                }
            }
        }
    }
}

internal fun buildAnimalWorldRounds(
    mode: AnimalLessonMode,
    seed: Int = 0,
    isQuickReview: Boolean = false,
    isCapstone: Boolean = false
): List<AnimalRoundSpec> {
    val rng = Random(seed xor (mode.ordinal * 57139))

    fun opt(art: AnimalArtKind) = AnimalCardOption(
        id = art.name.lowercase(),
        art = art
    )

    fun trio(target: AnimalArtKind, d1: AnimalArtKind, d2: AnimalArtKind): List<AnimalCardOption> =
        listOf(opt(target), opt(d1), opt(d2)).shuffled(rng)

    val (guided, quizPool) = when (mode) {
        AnimalLessonMode.FARM_FRIENDS -> {
            val g = AnimalRoundSpec(
                id = "farm_g1",
                isGuided = true,
                badgeArt = AnimalArtKind.COW,
                promptTitle = LocalizedText("跟着选：找出哞哞叫的花奶牛", "Follow: Find Spotted Cow"),
                spokenPrompt = LocalizedText("跟着小箭头，找出哞哞叫的黑白花奶牛吧！", "Follow the arrow and pick the mooing spotted cow!"),
                gentleRetry = LocalizedText("看看谁身上有黑白花斑，还会哞哞叫呀？", "Look for the cow with black-and-white spots!"),
                options = listOf(opt(AnimalArtKind.COW), opt(AnimalArtKind.DUCK)).shuffled(rng),
                correctId = AnimalArtKind.COW.name.lowercase()
            )
            val pool = listOf(
                AnimalRoundSpec(
                    id = "farm_q1",
                    isGuided = false,
                    badgeArt = AnimalArtKind.PIGGY,
                    promptTitle = LocalizedText("呼噜噜大鼻子，谁是粉小猪？", "Oink oink! Who is Pink Piggy?"),
                    spokenPrompt = LocalizedText("呼噜噜，顶着圆圆粉鼻子的是哪只粉小猪呀？", "Oink oink! Which friend is the pink piggy with a round snout?"),
                    gentleRetry = LocalizedText("找一找全身粉嘟嘟、有圆鼻孔的粉小猪哦！", "Look for the chubby pink piggy!"),
                    options = trio(AnimalArtKind.PIGGY, AnimalArtKind.SHEEP, AnimalArtKind.DUCK),
                    correctId = AnimalArtKind.PIGGY.name.lowercase()
                ),
                AnimalRoundSpec(
                    id = "farm_q2",
                    isGuided = false,
                    badgeArt = AnimalArtKind.DUCK,
                    promptTitle = LocalizedText("嘎嘎嘎扁嘴巴，谁是黄小鸭？", "Quack quack! Who is Yellow Duck?"),
                    spokenPrompt = LocalizedText("嘎嘎嘎，长着橙色扁嘴巴、爱游水的是哪只黄小鸭？", "Quack quack! Who has an orange bill and loves to swim?"),
                    gentleRetry = LocalizedText("看看谁披着黄羽毛、长着扁扁嘴巴呀？", "Find the bright yellow duck with an orange bill!"),
                    options = trio(AnimalArtKind.DUCK, AnimalArtKind.COW, AnimalArtKind.KITTY),
                    correctId = AnimalArtKind.DUCK.name.lowercase()
                ),
                AnimalRoundSpec(
                    id = "farm_q3",
                    isGuided = false,
                    badgeArt = AnimalArtKind.SHEEP,
                    promptTitle = LocalizedText("咩咩咩白卷毛，谁是小绵羊？", "Baa baa! Who is Fluffy Sheep?"),
                    spokenPrompt = LocalizedText("咩咩咩，像白云一样披着蓬松卷毛的是哪只小绵羊？", "Baa baa! Which animal wears fluffy white wool like a cloud?"),
                    gentleRetry = LocalizedText("找一找身上像白棉花糖一样蓬松的小绵羊吧！", "Look for the sheep covered in fluffy white wool!"),
                    options = trio(AnimalArtKind.SHEEP, AnimalArtKind.PIGGY, AnimalArtKind.PUPPY),
                    correctId = AnimalArtKind.SHEEP.name.lowercase()
                ),
                AnimalRoundSpec(
                    id = "farm_q4",
                    isGuided = false,
                    badgeArt = AnimalArtKind.KITTY,
                    promptTitle = LocalizedText("喵喵叫长胡须，谁是小猫咪？", "Meow! Who is Little Kitty?"),
                    spokenPrompt = LocalizedText("喵喵喵，长着尖尖耳朵和翘胡须的是哪只小猫咪？", "Meow meow! Who has pointy ears and cute whiskers?"),
                    gentleRetry = LocalizedText("看看谁脸颊两边长着细细的猫咪小胡须呀？", "Find the kitty with pointy ears and whiskers!"),
                    options = trio(AnimalArtKind.KITTY, AnimalArtKind.COW, AnimalArtKind.DUCK),
                    correctId = AnimalArtKind.KITTY.name.lowercase()
                ),
                AnimalRoundSpec(
                    id = "farm_q5",
                    isGuided = false,
                    badgeArt = AnimalArtKind.PUPPY,
                    promptTitle = LocalizedText("汪汪叫垂耳朵，谁是小狗狗？", "Woof woof! Who is Happy Puppy?"),
                    spokenPrompt = LocalizedText("汪汪汪，摇着尾巴吐着粉舌头的是哪只小狗狗？", "Woof woof! Which friend is the happy puppy with floppy ears?"),
                    gentleRetry = LocalizedText("找一找垂着棕色大耳朵、吐粉舌头的小狗狗哦！", "Look for the friendly brown puppy with floppy ears!"),
                    options = trio(AnimalArtKind.PUPPY, AnimalArtKind.SHEEP, AnimalArtKind.HEN),
                    correctId = AnimalArtKind.PUPPY.name.lowercase()
                )
            )
            g to pool
        }

        AnimalLessonMode.BABY_FIND_MOM -> {
            val g = AnimalRoundSpec(
                id = "baby_g1",
                isGuided = true,
                badgeArt = AnimalArtKind.TADPOLE,
                promptTitle = LocalizedText("跟着选：帮小蝌蚪找到青蛙妈妈", "Follow: Help Tadpole find Frog Mom"),
                spokenPrompt = LocalizedText("小蝌蚪游呀游，跟着小箭头，帮它找到绿衣裳的青蛙妈妈吧！", "Little Tadpole is swimming! Follow the arrow to find Green Frog Mommy!"),
                gentleRetry = LocalizedText("小蝌蚪长大后就是呱呱叫的绿青蛙妈妈哦！", "Tadpole grows up to be Green Frog Mommy!"),
                options = listOf(opt(AnimalArtKind.FROG), opt(AnimalArtKind.HEN)).shuffled(rng),
                correctId = AnimalArtKind.FROG.name.lowercase()
            )
            val pool = listOf(
                AnimalRoundSpec(
                    id = "baby_q1",
                    isGuided = false,
                    badgeArt = AnimalArtKind.CHICK,
                    promptTitle = LocalizedText("叽叽叫的小鸡宝宝，谁是它的妈妈？", "Peep peep! Who is Baby Chick's Mom?"),
                    spokenPrompt = LocalizedText("黄绒毛小鸡叽叽叫，快帮小鸡宝宝找到头戴红冠的母鸡妈妈吧！", "Peep peep! Help fluffy Baby Chick find Mother Hen with a red comb!"),
                    gentleRetry = LocalizedText("看看谁头顶有红红鸡冠、会咯咯哒照顾小鸡呀？", "Look for Mother Hen wearing a bright red comb!"),
                    options = trio(AnimalArtKind.HEN, AnimalArtKind.FROG, AnimalArtKind.COW),
                    correctId = AnimalArtKind.HEN.name.lowercase()
                ),
                AnimalRoundSpec(
                    id = "baby_q2",
                    isGuided = false,
                    badgeArt = AnimalArtKind.LAMB,
                    promptTitle = LocalizedText("咩咩小羊羔，哪位是绵羊妈妈？", "Who is Baby Lamb's Mommy?"),
                    spokenPrompt = LocalizedText("小羊羔想妈妈啦，哪一位是披着厚厚白卷毛的绵羊妈妈？", "Little Lamb misses Mommy! Which one is fluffy Mother Sheep?"),
                    gentleRetry = LocalizedText("小羊羔和绵羊妈妈一样，都有白白的蓬松卷毛哦！", "Baby Lamb matches Mother Sheep's fluffy white wool!"),
                    options = trio(AnimalArtKind.SHEEP, AnimalArtKind.PIGGY, AnimalArtKind.DUCK),
                    correctId = AnimalArtKind.SHEEP.name.lowercase()
                ),
                AnimalRoundSpec(
                    id = "baby_q3",
                    isGuided = false,
                    badgeArt = AnimalArtKind.FROG,
                    promptTitle = LocalizedText("池塘青蛙妈妈在找哪个小宝宝？", "Which baby belongs to Frog Mommy?"),
                    spokenPrompt = LocalizedText("青蛙妈妈在荷叶边呼唤，哪个在水里甩尾巴的是它的宝宝呀？", "Frog Mommy is calling by the pond! Which swimming baby is hers?"),
                    gentleRetry = LocalizedText("青蛙妈妈的小宝宝是黑溜溜甩尾巴的小蝌蚪哦！", "Frog Mommy's baby is the swimming little tadpole!"),
                    options = trio(AnimalArtKind.TADPOLE, AnimalArtKind.CHICK, AnimalArtKind.LAMB),
                    correctId = AnimalArtKind.TADPOLE.name.lowercase()
                ),
                AnimalRoundSpec(
                    id = "baby_q4",
                    isGuided = false,
                    badgeArt = AnimalArtKind.HEN,
                    promptTitle = LocalizedText("母鸡妈妈翅膀下，藏着哪个小宝宝？", "Which baby hides under Mother Hen?"),
                    spokenPrompt = LocalizedText("母鸡妈妈张开温暖的翅膀，哪只黄绒毛宝宝是它的孩子呀？", "Mother Hen opens her warm wings! Which yellow baby belongs to her?"),
                    gentleRetry = LocalizedText("找一找圆滚滚、叽叽叫的黄色小鸡宝宝吧！", "Pick the round yellow baby chick!"),
                    options = trio(AnimalArtKind.CHICK, AnimalArtKind.TADPOLE, AnimalArtKind.LAMB),
                    correctId = AnimalArtKind.CHICK.name.lowercase()
                )
            )
            g to pool
        }

        AnimalLessonMode.ANIMAL_FAVORITE_FOOD -> {
            val g = AnimalRoundSpec(
                id = "food_g1",
                isGuided = true,
                badgeArt = AnimalArtKind.PANDA,
                promptTitle = LocalizedText("跟着选：喂大熊猫吃翠绿竹子", "Follow: Feed Bamboo to Panda"),
                spokenPrompt = LocalizedText("大熊猫饿啦，跟着小箭头，喂它吃清脆的翠绿竹子吧！", "Giant Panda is hungry! Follow the arrow to feed Panda green bamboo!"),
                gentleRetry = LocalizedText("大熊猫最爱吃一节一节的翠绿竹子哦！", "Giant Panda loves crunchy green bamboo stalks!"),
                options = listOf(opt(AnimalArtKind.FOOD_BAMBOO), opt(AnimalArtKind.FOOD_BONE)).shuffled(rng),
                correctId = AnimalArtKind.FOOD_BAMBOO.name.lowercase()
            )
            val pool = listOf(
                AnimalRoundSpec(
                    id = "food_q1",
                    isGuided = false,
                    badgeArt = AnimalArtKind.BUNNY,
                    promptTitle = LocalizedText("长耳朵小白兔最爱吃什么？", "What does White Bunny love to eat?"),
                    spokenPrompt = LocalizedText("长耳朵小白兔蹦蹦跳，哪一样是它最爱吃的甜胡萝卜？", "Hop hop! Which yummy food is White Bunny's favorite sweet carrot?"),
                    gentleRetry = LocalizedText("找一找橙红色、头顶长绿叶的甜胡萝卜吧！", "Look for the orange carrot with green leaves!"),
                    options = trio(AnimalArtKind.FOOD_CARROT, AnimalArtKind.FOOD_FISH, AnimalArtKind.FOOD_BONE),
                    correctId = AnimalArtKind.FOOD_CARROT.name.lowercase()
                ),
                AnimalRoundSpec(
                    id = "food_q2",
                    isGuided = false,
                    badgeArt = AnimalArtKind.KITTY,
                    promptTitle = LocalizedText("喵喵小猫咪最爱吃哪盘美食？", "What is Little Kitty's favorite food?"),
                    spokenPrompt = LocalizedText("小猫咪喵喵叫，快给小猫咪挑一条鲜美的小鱼吧！", "Meow meow! Pick the yummy little fish for Little Kitty!"),
                    gentleRetry = LocalizedText("小猫咪最喜欢吃水里游的小鱼啦！", "Little Kitty loves to eat yummy fish!"),
                    options = trio(AnimalArtKind.FOOD_FISH, AnimalArtKind.FOOD_BAMBOO, AnimalArtKind.FOOD_CARROT),
                    correctId = AnimalArtKind.FOOD_FISH.name.lowercase()
                ),
                AnimalRoundSpec(
                    id = "food_q3",
                    isGuided = false,
                    badgeArt = AnimalArtKind.MONKEY,
                    promptTitle = LocalizedText("机灵小猴子最爱吃哪种水果？", "Which fruit does Little Monkey love?"),
                    spokenPrompt = LocalizedText("小猴子爬上树梢，哪一样是它最爱吃的弯弯黄香蕉？", "Little Monkey climbed up high! Which snack is the curved yellow banana?"),
                    gentleRetry = LocalizedText("找一找像小月牙一样弯弯的黄色香蕉哦！", "Find the curved yellow banana!"),
                    options = trio(AnimalArtKind.FOOD_BANANA, AnimalArtKind.FOOD_BONE, AnimalArtKind.FOOD_FISH),
                    correctId = AnimalArtKind.FOOD_BANANA.name.lowercase()
                ),
                AnimalRoundSpec(
                    id = "food_q4",
                    isGuided = false,
                    badgeArt = AnimalArtKind.PUPPY,
                    promptTitle = LocalizedText("汪汪小狗狗最喜欢啃什么？", "What does Happy Puppy love to chew?"),
                    spokenPrompt = LocalizedText("小狗狗摇着尾巴跑来啦，哪一样是它最爱啃的香骨头？", "Happy Puppy is wagging its tail! Which treat is the crunchy bone?"),
                    gentleRetry = LocalizedText("看看哪一样是两头圆圆的白骨头呀？", "Pick the white crunchy puppy bone!"),
                    options = trio(AnimalArtKind.FOOD_BONE, AnimalArtKind.FOOD_BAMBOO, AnimalArtKind.FOOD_BANANA),
                    correctId = AnimalArtKind.FOOD_BONE.name.lowercase()
                )
            )
            g to pool
        }

        AnimalLessonMode.ANIMAL_HOMES_HABITATS -> {
            val g = AnimalRoundSpec(
                id = "home_g1",
                isGuided = true,
                badgeArt = AnimalArtKind.WHALE,
                promptTitle = LocalizedText("跟着选：送大鲸鱼回蔚蓝大海", "Follow: Send Whale to the Blue Ocean"),
                spokenPrompt = LocalizedText("跟着小箭头，把喷水的大鲸鱼送回浪花朵朵的蔚蓝大海吧！", "Follow the arrow and send Blue Whale home to the sparkling ocean!"),
                gentleRetry = LocalizedText("大鲸鱼要在宽广的蔚蓝大海里游泳哦！", "Blue Whale swims in the blue ocean waves!"),
                options = listOf(opt(AnimalArtKind.HOME_OCEAN), opt(AnimalArtKind.HOME_NEST)).shuffled(rng),
                correctId = AnimalArtKind.HOME_OCEAN.name.lowercase()
            )
            val pool = listOf(
                AnimalRoundSpec(
                    id = "home_q1",
                    isGuided = false,
                    badgeArt = AnimalArtKind.BEE,
                    promptTitle = LocalizedText("嗡嗡采蜜的小蜜蜂住在哪里？", "Where does Busy Bee live?"),
                    spokenPrompt = LocalizedText("小蜜蜂采满花粉要回家酿蜜啦，哪一个是金色蜂巢小屋？", "Busy Bee is flying home to make honey! Which home is the golden hive?"),
                    gentleRetry = LocalizedText("小蜜蜂住在金灿灿、挂在树上的蜂巢里哦！", "Busy Bee lives inside the golden honeycomb hive!"),
                    options = trio(AnimalArtKind.HOME_HIVE, AnimalArtKind.HOME_OCEAN, AnimalArtKind.HOME_POND),
                    correctId = AnimalArtKind.HOME_HIVE.name.lowercase()
                ),
                AnimalRoundSpec(
                    id = "home_q2",
                    isGuided = false,
                    badgeArt = AnimalArtKind.BIRD,
                    promptTitle = LocalizedText("叽叽喳喳的小鸟住在哪个家？", "Which home belongs to Songbird?"),
                    spokenPrompt = LocalizedText("天快黑啦，快送唱歌小鸟回树枝编成的温暖鸟窝吧！", "Evening is coming! Help Songbird fly back to its cozy twig nest!"),
                    gentleRetry = LocalizedText("小鸟的家是用细树枝编成、装着鸟蛋的鸟窝哦！", "Look for the warm twig nest holding little eggs!"),
                    options = trio(AnimalArtKind.HOME_NEST, AnimalArtKind.HOME_HIVE, AnimalArtKind.HOME_OCEAN),
                    correctId = AnimalArtKind.HOME_NEST.name.lowercase()
                ),
                AnimalRoundSpec(
                    id = "home_q3",
                    isGuided = false,
                    badgeArt = AnimalArtKind.FROG,
                    promptTitle = LocalizedText("呱呱绿青蛙最喜欢住在哪个家园？", "Where does Green Frog love to live?"),
                    spokenPrompt = LocalizedText("绿青蛙最爱跳上大荷叶唱歌，哪一个是荷叶池塘家园？", "Green Frog loves singing on lily pads! Which home is the lotus pond?"),
                    gentleRetry = LocalizedText("找一找飘着圆圆绿荷叶和粉荷花的池塘吧！", "Find the clear pond with a green lily pad and pink lotus!"),
                    options = trio(AnimalArtKind.HOME_POND, AnimalArtKind.HOME_NEST, AnimalArtKind.HOME_HIVE),
                    correctId = AnimalArtKind.HOME_POND.name.lowercase()
                ),
                AnimalRoundSpec(
                    id = "home_q4",
                    isGuided = false,
                    badgeArt = AnimalArtKind.HOME_OCEAN,
                    promptTitle = LocalizedText("蔚蓝大海是谁的家园？", "Who lives in the Blue Ocean?"),
                    spokenPrompt = LocalizedText("浪花翻滚的蔚蓝大海，是下面哪位动物朋友的家呀？", "The wide blue ocean is home to which animal friend below?"),
                    gentleRetry = LocalizedText("头顶会喷水柱的大鲸鱼就住在大海里哦！", "Spouting Blue Whale lives in the ocean!"),
                    options = trio(AnimalArtKind.WHALE, AnimalArtKind.BEE, AnimalArtKind.PANDA),
                    correctId = AnimalArtKind.WHALE.name.lowercase()
                )
            )
            g to pool
        }

        AnimalLessonMode.COATS_AND_FOOTPRINTS -> {
            val g = AnimalRoundSpec(
                id = "coat_g1",
                isGuided = true,
                badgeArt = AnimalArtKind.CLUE_ZEBRA_STRIPES,
                promptTitle = LocalizedText("跟着选：黑白条纹花衣属于谁？", "Follow: Who wears black-and-white stripes?"),
                spokenPrompt = LocalizedText("跟着小箭头，找出穿黑白相间条纹衣服的小斑马吧！", "Follow the arrow to find Little Zebra wearing black-and-white stripes!"),
                gentleRetry = LocalizedText("小斑马身上有黑白相间的漂亮条纹哦！", "Little Zebra wears black-and-white stripes!"),
                options = listOf(opt(AnimalArtKind.ZEBRA), opt(AnimalArtKind.GIRAFFE)).shuffled(rng),
                correctId = AnimalArtKind.ZEBRA.name.lowercase()
            )
            val pool = listOf(
                AnimalRoundSpec(
                    id = "coat_q1",
                    isGuided = false,
                    badgeArt = AnimalArtKind.CLUE_GIRAFFE_SPOTS,
                    promptTitle = LocalizedText("暖黄底棕色斑块，是谁的花衣裳？", "Who wears golden brown spots?"),
                    spokenPrompt = LocalizedText("仔细看这块暖黄底棕色斑纹，它是哪位高个子朋友的衣裳？", "Look at the golden coat with brown spots! Which tall friend wears it?"),
                    gentleRetry = LocalizedText("长着长脖子的长颈鹿，身上就是棕黄斑纹哦！", "Tall Giraffe with a long neck wears golden brown spots!"),
                    options = trio(AnimalArtKind.GIRAFFE, AnimalArtKind.ZEBRA, AnimalArtKind.LADYBUG),
                    correctId = AnimalArtKind.GIRAFFE.name.lowercase()
                ),
                AnimalRoundSpec(
                    id = "coat_q2",
                    isGuided = false,
                    badgeArt = AnimalArtKind.CLUE_LADYBUG_DOTS,
                    promptTitle = LocalizedText("红亮亮带黑圆点，是谁的外壳？", "Whose red shell has black dots?"),
                    spokenPrompt = LocalizedText("红彤彤的外壳上点缀着小黑圆点，这是哪只小昆虫呀？", "A shiny red shell with black polka dots belongs to which little bug?"),
                    gentleRetry = LocalizedText("找一找穿红衣带黑圆点的七星瓢虫吧！", "Pick the red ladybug with black dots!"),
                    options = trio(AnimalArtKind.LADYBUG, AnimalArtKind.BEE, AnimalArtKind.ZEBRA),
                    correctId = AnimalArtKind.LADYBUG.name.lowercase()
                ),
                AnimalRoundSpec(
                    id = "coat_q3",
                    isGuided = false,
                    badgeArt = AnimalArtKind.CLUE_DUCK_FOOTPRINT,
                    promptTitle = LocalizedText("沙滩上的小扇子连蹼脚印是谁留下的？", "Who left the webbed footprint?"),
                    spokenPrompt = LocalizedText("泥地上留下了像小扇子一样的连蹼脚印，是谁走过去啦？", "Fan-shaped webbed footprints on the sand! Who walked by here?"),
                    gentleRetry = LocalizedText("会游水的黄小鸭长着像小扇子一样的脚蹼哦！", "Swimming Yellow Duck has fan-shaped webbed feet!"),
                    options = trio(AnimalArtKind.DUCK, AnimalArtKind.KITTY, AnimalArtKind.SHEEP),
                    correctId = AnimalArtKind.DUCK.name.lowercase()
                ),
                AnimalRoundSpec(
                    id = "coat_q4",
                    isGuided = false,
                    badgeArt = AnimalArtKind.CLUE_CAT_PAW,
                    promptTitle = LocalizedText("软软的小梅花脚印是谁踩出来的？", "Who left the plum-blossom pawprint?"),
                    spokenPrompt = LocalizedText("地板上有几朵像小梅花一样的肉垫脚印，是哪只小动物留下的？", "Cute plum-blossom pawprints on the floor! Which furry friend left them?"),
                    gentleRetry = LocalizedText("走路轻轻的小猫咪，脚底有粉嫩的梅花肉垫哦！", "Little Kitty walks softly on plum-blossom paw pads!"),
                    options = trio(AnimalArtKind.KITTY, AnimalArtKind.DUCK, AnimalArtKind.LADYBUG),
                    correctId = AnimalArtKind.KITTY.name.lowercase()
                )
            )
            g to pool
        }

        AnimalLessonMode.ANIMAL_SUPER_SKILLS -> {
            val g = AnimalRoundSpec(
                id = "skill_g1",
                isGuided = true,
                badgeArt = AnimalArtKind.HOME_HIVE,
                promptTitle = LocalizedText("跟着选：谁会采花粉酿香甜蜂蜜？", "Follow: Who makes sweet honey?"),
                spokenPrompt = LocalizedText("跟着小箭头，找出飞在花丛里采花粉、酿香甜蜂蜜的小能手吧！", "Follow the arrow to pick the little flyer that gathers pollen and makes honey!"),
                gentleRetry = LocalizedText("嗡嗡飞的小蜜蜂最擅长采花粉酿蜂蜜啦！", "Buzzing Busy Bee makes sweet golden honey!"),
                options = listOf(opt(AnimalArtKind.BEE), opt(AnimalArtKind.PIGGY)).shuffled(rng),
                correctId = AnimalArtKind.BEE.name.lowercase()
            )
            val pool = listOf(
                AnimalRoundSpec(
                    id = "skill_q1",
                    isGuided = false,
                    badgeArt = AnimalArtKind.OWL,
                    promptTitle = LocalizedText("谁大眼睛夜里不睡觉，守护森林？", "Who guards the forest at night?"),
                    spokenPrompt = LocalizedText("天黑以后大家睡着了，谁睁着大眼睛在夜里巡逻捉害兽？", "When night falls, who stays awake with big bright eyes to guard the woods?"),
                    gentleRetry = LocalizedText("长着两只大圆眼睛的猫头鹰是夜间森林小卫士哦！", "Big-eyed Night Owl sees clearly in the dark!"),
                    options = trio(AnimalArtKind.OWL, AnimalArtKind.HEN, AnimalArtKind.SHEEP),
                    correctId = AnimalArtKind.OWL.name.lowercase()
                ),
                AnimalRoundSpec(
                    id = "skill_q2",
                    isGuided = false,
                    badgeArt = AnimalArtKind.GIRAFFE,
                    promptTitle = LocalizedText("谁脖子长长，能吃到最高树顶的嫩叶？", "Who reaches leaves on tall treetops?"),
                    spokenPrompt = LocalizedText("大树顶上的嫩叶子好高呀，谁伸长脖子就能轻松吃到？", "The tender leaves are way up high! Who has a long neck to reach them?"),
                    gentleRetry = LocalizedText("找一找脖子最长的高个子长颈鹿吧！", "Tall Giraffe uses its long neck to reach high leaves!"),
                    options = trio(AnimalArtKind.GIRAFFE, AnimalArtKind.BUNNY, AnimalArtKind.PANDA),
                    correctId = AnimalArtKind.GIRAFFE.name.lowercase()
                ),
                AnimalRoundSpec(
                    id = "skill_q3",
                    isGuided = false,
                    badgeArt = AnimalArtKind.WHALE,
                    promptTitle = LocalizedText("谁能在大海里游泳，头顶还会喷水柱？", "Who spouts water fountains at sea?"),
                    spokenPrompt = LocalizedText("在大海深处游泳，浮出水面时头顶喷出高高水柱的是谁呀？", "Who swims deep in the sea and spouts a tall water fountain on top?"),
                    gentleRetry = LocalizedText("蓝色的大鲸鱼换气时头顶会喷出漂亮水花哦！", "Blue Whale spouts a water fountain from its blowhole!"),
                    options = trio(AnimalArtKind.WHALE, AnimalArtKind.MONKEY, AnimalArtKind.KITTY),
                    correctId = AnimalArtKind.WHALE.name.lowercase()
                ),
                AnimalRoundSpec(
                    id = "skill_q4",
                    isGuided = false,
                    badgeArt = AnimalArtKind.HOME_POND,
                    promptTitle = LocalizedText("谁蹲在荷叶上伸长舌头捉害虫？", "Who catches bugs on lily pads?"),
                    spokenPrompt = LocalizedText("荷花池塘里，谁蹲在绿荷叶上呱呱叫，帮农夫捉害虫？", "Sitting on a green lily pad, who hops and catches pesky bugs?"),
                    gentleRetry = LocalizedText("穿绿衣裳的青蛙是池塘捉虫小卫士哦！", "Hopping Green Frog is the pond's bug-catching hero!"),
                    options = trio(AnimalArtKind.FROG, AnimalArtKind.COW, AnimalArtKind.PUPPY),
                    correctId = AnimalArtKind.FROG.name.lowercase()
                )
            )
            g to pool
        }
    }

    val quizCount = if (isCapstone) 4 else 3
    val picked = quizPool.shuffled(rng).take(quizCount.coerceAtMost(quizPool.size))
    return if (isQuickReview) picked else listOf(guided) + picked
}
