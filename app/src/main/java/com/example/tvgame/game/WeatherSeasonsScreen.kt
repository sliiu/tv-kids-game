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
 * 天气岛 6 大分龄螺旋气象与四季百科主题（2 岁认识晴雨风雪 → 3 岁春夏秋冬四季画卷与看天气穿衣 → 4 岁彩虹水循环与四季户外 → 5–6 岁小小气象播报员温度风向防雷）
 */
enum class WeatherLessonMode(
    val accentColor: Color,
    val introRawKey: String,
    val revealRawKey: String,
    val showcaseArt: WeatherArtKind
) {
    SKY_WEATHER(
        accentColor = Color(0xFF38A3D1),
        introRawKey = "weather_sky_intro",
        revealRawKey = "weather_sky_reveal",
        showcaseArt = WeatherArtKind.SUNNY_SUN
    ),
    FOUR_SEASONS(
        accentColor = Color(0xFF47A76A),
        introRawKey = "weather_season_intro",
        revealRawKey = "weather_season_reveal",
        showcaseArt = WeatherArtKind.SPRING_BLOSSOM
    ),
    WEATHER_OUTFITS(
        accentColor = Color(0xFFF28C28),
        introRawKey = "weather_outfit_intro",
        revealRawKey = "weather_outfit_reveal",
        showcaseArt = WeatherArtKind.YELLOW_UMBRELLA
    ),
    RAINBOW_WATER_SCIENCE(
        accentColor = Color(0xFF219EBC),
        introRawKey = "weather_science_intro",
        revealRawKey = "weather_science_reveal",
        showcaseArt = WeatherArtKind.RAINBOW_BRIDGE
    ),
    SEASON_ACTIVITIES(
        accentColor = Color(0xFFE06D53),
        introRawKey = "weather_play_intro",
        revealRawKey = "weather_play_reveal",
        showcaseArt = WeatherArtKind.SNOWMAN
    ),
    LITTLE_FORECASTER(
        accentColor = Color(0xFF3B82C4),
        introRawKey = "weather_forecast_intro",
        revealRawKey = "weather_forecast_reveal",
        showcaseArt = WeatherArtKind.THERMOMETER_WARM
    )
}

/**
 * 天气岛 28 种 3D 黏土绘本矢量图元（晴雨风雪雷彩虹、春夏秋冬自然景色、穿搭雨具、四季活动与气象科学仪器）
 */
enum class WeatherArtKind(
    val shortTitle: LocalizedText
) {
    SUNNY_SUN(LocalizedText("大太阳", "Sunny Sky")),
    RAINY_CLOUD(LocalizedText("下雨云", "Rainy Cloud")),
    SNOWFLAKE(LocalizedText("白雪花", "Snowflake")),
    WINDY_BREEZE(LocalizedText("呼呼大风", "Windy Sky")),
    FLUFFY_CLOUD(LocalizedText("软白云", "Cloudy Sky")),
    THUNDER_CLOUD(LocalizedText("闪电雷雨", "Thunderstorm")),
    RAINBOW_BRIDGE(LocalizedText("七彩彩虹", "Rainbow")),
    FOGGY_MIST(LocalizedText("白茫大雾", "Foggy Mist")),
    SPRING_BLOSSOM(LocalizedText("春暖花开", "Spring Blossom")),
    SUMMER_LOTUS(LocalizedText("夏日荷塘", "Summer Pond")),
    AUTUMN_MAPLE(LocalizedText("秋日红枫", "Autumn Maple")),
    WINTER_PINE(LocalizedText("冬日雪松", "Winter Snow")),
    YELLOW_UMBRELLA(LocalizedText("小黄雨伞", "Rain Umbrella")),
    RAIN_BOOTS(LocalizedText("防水雨靴", "Rain Boots")),
    SUN_STRAW_HAT(LocalizedText("遮阳草帽", "Sun Hat")),
    SUNGLASSES(LocalizedText("防晒墨镜", "Sunglasses")),
    WINTER_MITTENS(LocalizedText("保暖手套", "Warm Mittens")),
    WOOL_SCARF_HAT(LocalizedText("毛线帽围巾", "Scarf & Hat")),
    SPRING_KITE(LocalizedText("春风风筝", "Flying Kite")),
    SNOWMAN(LocalizedText("胡萝卜雪人", "Cute Snowman")),
    HARVEST_BASKET(LocalizedText("秋收果篮", "Autumn Harvest")),
    SUMMER_ICE_POP(LocalizedText("清凉冰棒", "Cool Popsicle")),
    WATER_VAPOR_SEA(LocalizedText("海水蒸发", "Rising Vapor")),
    ICE_CRYSTAL(LocalizedText("结冰冰块", "Ice Cube")),
    THERMOMETER_WARM(LocalizedText("高温温度计", "Hot Thermometer")),
    THERMOMETER_COLD(LocalizedText("低温温度计", "Cold Thermometer")),
    WIND_VANE(LocalizedText("风向标", "Weather Vane")),
    COZY_SAFE_HOUSE(LocalizedText("安全木屋", "Safe Indoors"));

    val optionAudioKey: String
        get() = "weather_opt_${name.lowercase()}"
}

internal data class WeatherCardOption(
    val id: String,
    val art: WeatherArtKind,
    val label: LocalizedText = art.shortTitle,
    val spokenName: LocalizedText = art.shortTitle,
    val audioKey: String = art.optionAudioKey,
    val imageToken: String? = null
)

internal data class WeatherRoundSpec(
    val id: String,
    val isGuided: Boolean,
    val badgeArt: WeatherArtKind,
    val promptTitle: LocalizedText,
    val spokenPrompt: LocalizedText,
    val options: List<WeatherCardOption>,
    val correctId: String,
    val promptRawKey: String = "weather_${id}_prompt",
    val badgeImage: String? = null
)

/**
 * 天气岛核心引擎 `WEATHER_SEASONS`（三幕式蒙氏「认 → 跟 → 测」3D 黏土四季与气象科学剧场）：
 * - 第一幕（认）：拨开软绵绵的天空白云层，亲手按 `OK` 点亮阳光、彩虹或四季窗口；
 * - 第二幕（跟）：弹跳引导箭头零挫败感示范观察天气现象与季节特征；
 * - 第三幕（测）：按 `sessionSeed` 随机抽选 3–4 道正式题，题目语音永远先行，连续 2 次失误自动点亮救援箭头。
 */
@Composable
fun WeatherSeasonsScreen(
    language: AppLanguage,
    audioManager: KidsAudioManager,
    mode: WeatherLessonMode,
    levelTitle: LocalizedText,
    rewardSticker: StickerId = StickerId.WEATHER_WIZARD,
    isCapstone: Boolean = false,
    contentManifest: String? = null,
    onLevelCompleted: (stars: Int) -> Unit,
    onBackToHome: () -> Unit
) {
    val context = LocalContext.current
    val externalPack = remember(contentManifest, mode) {
        contentManifest?.let { GameContentJsonLoader.loadWeatherSeasonsPack(context, it, fallbackMode = mode) }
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
            buildWeatherSeasonsRounds(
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
            watchLabel = LocalizedText("认", "Watch", "みる", "보기").get(language),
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
            InteractiveWeatherDiscoveryStage(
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
                                WeatherArtwork(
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
                                label = "weather_dim"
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
                                            WeatherArtwork(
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
private fun InteractiveWeatherDiscoveryStage(
    language: AppLanguage,
    audioManager: KidsAudioManager,
    mode: WeatherLessonMode,
    introOverride: WeatherExternalIntroSpec? = null,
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
            WeatherLessonMode.SKY_WEATHER -> LocalizedText(
                "欢迎来到奇妙气象台！软绵绵的白云后面藏着谁呢？按一下确认键，拨开云朵看看今天的天气吧！",
                "Welcome to Sky Weather Station! Press OK to part the fluffy clouds and see today's weather!"
            )
            WeatherLessonMode.FOUR_SEASONS -> LocalizedText(
                "一年有春夏秋冬四个美丽的季节！按一下确认键，推开云朵木窗迎接春暖花开吧！",
                "A year has four wonderful seasons! Press OK to open the sky window and welcome spring!"
            )
            WeatherLessonMode.WEATHER_OUTFITS -> LocalizedText(
                "出门前要先看天气穿衣服带装备哦！滴答滴答下雨啦，按一下确认键，撑开防雨小法宝吧！",
                "Check the weather before heading outside! Raindrops are falling — press OK to open our rain gear!"
            )
            WeatherLessonMode.RAINBOW_WATER_SCIENCE -> LocalizedText(
                "刚下完小雨，太阳公公出来啦！按一下确认键，看看阳光照在小水滴上会变出什么奇迹吧！",
                "The rain just stopped and the sun came out! Press OK to see the magic sky bridge!"
            )
            WeatherLessonMode.SEASON_ACTIVITIES -> LocalizedText(
                "每个季节都有最好玩的户外游戏！冬天下大雪啦，按一下确认键，滚出圆滚滚的可爱雪人吧！",
                "Every season brings fun outdoor play! Snow is falling — press OK to build a cute snowman!"
            )
            WeatherLessonMode.LITTLE_FORECASTER -> LocalizedText(
                "小小气象播报员准备就绪！按一下确认键，看看温度计红柱升得高高代表冷还是热吧！",
                "Little Weather Forecaster on air! Press OK to read the red rising thermometer!"
            )
        }.get(language)
    }

    val revealVoice = remember(mode, language) {
        when (mode) {
            WeatherLessonMode.SKY_WEATHER -> LocalizedText(
                "哇，暖洋洋的大太阳笑眯眯出来啦，今天是大晴天！再按确认键认识晴雨风雪吧！",
                "Yay! Warm smiling Sun is shining bright on a sunny day! Press OK to explore sky weather!"
            )
            WeatherLessonMode.FOUR_SEASONS -> LocalizedText(
                "粉粉桃花朵朵开，春天来啦！春夏秋冬轮流转，再按确认键一起探索四季变化吧！",
                "Pink blossoms bloom in warm Spring! Press OK to explore Spring, Summer, Autumn, and Winter!"
            )
            WeatherLessonMode.WEATHER_OUTFITS -> LocalizedText(
                "啪嗒撑开小黄雨伞，下雨也不怕淋湿啦！再按确认键，看天气挑选合适的衣物装备吧！",
                "Pop! Yellow Rain Umbrella keeps us dry! Press OK to dress right for every kind of weather!"
            )
            WeatherLessonMode.RAINBOW_WATER_SCIENCE -> LocalizedText(
                "太美啦！雨后阳光照亮小水滴，变出了弯弯的七彩彩虹桥！再按确认键探索天气小科学吧！",
                "Beautiful! Sunlight shining through raindrops makes a seven-color Rainbow! Press OK!"
            )
            WeatherLessonMode.SEASON_ACTIVITIES -> LocalizedText(
                "戴围巾插胡萝卜鼻子的雪人堆好啦！再按确认键，体验春夏秋冬最好玩的季节活动吧！",
                "Cute Snowman with a carrot nose is ready! Press OK to match fun activities across the seasons!"
            )
            WeatherLessonMode.LITTLE_FORECASTER -> LocalizedText(
                "学会啦！温度计红柱升得高代表天气炎热，蓝柱降得低代表寒冷！再按确认键开始播报天气吧！",
                "Got it! A high red thermometer means hot weather! Press OK to start forecasting!"
            )
        }.get(language)
    }

    val stageBanner = remember(step, language) {
        if (step == 0) {
            LocalizedText("🌈 按确认键拨开云朵探索天气与四季！", "🌈 Press OK to part the clouds and explore!").get(language)
        } else {
            LocalizedText("★ 天气揭晓！再按确认键开始气象挑战！", "★ Sky clear! Press OK to start the weather quiz!").get(language)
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
                                colors = listOf(Color(0xFFDFF4FF), Color(0xFFFFFBF2), Color(0xFFE5F6DF))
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
                            WeatherLessonMode.SKY_WEATHER -> WeatherArtKind.RAINY_CLOUD
                            WeatherLessonMode.FOUR_SEASONS -> WeatherArtKind.AUTUMN_MAPLE
                            WeatherLessonMode.WEATHER_OUTFITS -> WeatherArtKind.RAINY_CLOUD
                            WeatherLessonMode.RAINBOW_WATER_SCIENCE -> WeatherArtKind.SUNNY_SUN
                            WeatherLessonMode.SEASON_ACTIVITIES -> WeatherArtKind.WINTER_PINE
                            WeatherLessonMode.LITTLE_FORECASTER -> WeatherArtKind.WIND_VANE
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
                            WeatherArtwork(
                                art = companionArt,
                                imageToken = introOverride?.companionImage,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        // 中央：两朵蓬松软白云随 t 向左右飘散，露出灿烂天气或四季奇景
                        Box(
                            modifier = Modifier.size(196.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            WeatherArtwork(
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
                                    val slide = w * 0.50f * t
                                    val cloudLeft = Color(0xFFFFFEFA)
                                    val cloudRight = Color(0xFFEAF6FF)
                                    drawClaySphere(Offset(w * 0.32f - slide, h * 0.50f), w * 0.24f, cloudLeft)
                                    drawClaySphere(Offset(w * 0.44f - slide, h * 0.40f), w * 0.22f, cloudLeft)
                                    drawClaySphere(Offset(w * 0.68f + slide, h * 0.50f), w * 0.24f, cloudRight)
                                    drawClaySphere(Offset(w * 0.56f + slide, h * 0.40f), w * 0.22f, cloudRight)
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
private fun WeatherArtwork(
    art: WeatherArtKind,
    imageToken: String? = null,
    modifier: Modifier = Modifier
) {
    if (!imageToken.isNullOrBlank()) {
        ExternalBitmapArtwork(
            tokenOrPath = imageToken,
            modifier = modifier,
            fallback = { WeatherSeasonsArtCanvas(art = art, modifier = modifier) }
        )
    } else {
        WeatherSeasonsArtCanvas(art = art, modifier = modifier)
    }
}

/**
 * 3D 黏土四季流转与气象科学图元绘制画布
 */
@Composable
fun WeatherSeasonsArtCanvas(
    art: WeatherArtKind,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawPictureBookGroundShadow(w * 0.50f, h * 0.90f, w * 0.62f, h * 0.09f, alpha = 0.15f)

        when (art) {
            WeatherArtKind.SUNNY_SUN -> {
                val c = Offset(w * 0.50f, h * 0.50f)
                for (i in 0 until 10) {
                    val a = (i * 36.0) * PI / 180.0
                    drawLine(
                        color = Color(0xFFFF9F1C),
                        start = Offset(c.x + (w * 0.28f * cos(a)).toFloat(), c.y + (h * 0.28f * sin(a)).toFloat()),
                        end = Offset(c.x + (w * 0.39f * cos(a)).toFloat(), c.y + (h * 0.39f * sin(a)).toFloat()),
                        strokeWidth = (w * 0.048f).coerceAtLeast(1.6f),
                        cap = StrokeCap.Round
                    )
                }
                drawClaySphere(c, w * 0.25f, Color(0xFFFFD43B))
                drawProportionalCuteFace(c, w * 0.13f)
            }

            WeatherArtKind.FLUFFY_CLOUD -> {
                val white = Color(0xFFFFFEFA)
                drawClaySphere(Offset(w * 0.30f, h * 0.54f), w * 0.18f, white)
                drawClaySphere(Offset(w * 0.50f, h * 0.44f), w * 0.24f, white)
                drawClaySphere(Offset(w * 0.70f, h * 0.54f), w * 0.17f, white)
                drawClayRoundBlock(Offset(w * 0.24f, h * 0.52f), Size(w * 0.52f, h * 0.20f), white, cornerRadius = w * 0.10f)
                drawProportionalCuteFace(Offset(w * 0.50f, h * 0.54f), w * 0.11f)
            }

            WeatherArtKind.RAINY_CLOUD -> {
                val rainCloud = Color(0xFF8ECAE6)
                drawClaySphere(Offset(w * 0.30f, h * 0.42f), w * 0.17f, rainCloud)
                drawClaySphere(Offset(w * 0.50f, h * 0.34f), w * 0.22f, Color(0xFFA8DADC))
                drawClaySphere(Offset(w * 0.70f, h * 0.42f), w * 0.16f, rainCloud)
                for ((rx, ry) in listOf(0.32f to 0.66f, 0.50f to 0.70f, 0.68f to 0.66f)) {
                    drawClayOval(Offset(w * rx, h * ry), Size(w * 0.08f, h * 0.15f), Color(0xFF219EBC))
                }
            }

            WeatherArtKind.THUNDER_CLOUD -> {
                val storm = Color(0xFF5C677D)
                drawClaySphere(Offset(w * 0.30f, h * 0.38f), w * 0.17f, storm)
                drawClaySphere(Offset(w * 0.50f, h * 0.30f), w * 0.22f, Color(0xFF7D8597))
                drawClaySphere(Offset(w * 0.70f, h * 0.38f), w * 0.16f, storm)
                val bolt = Path().apply {
                    moveTo(w * 0.54f, h * 0.48f)
                    lineTo(w * 0.40f, h * 0.68f)
                    lineTo(w * 0.52f, h * 0.68f)
                    lineTo(w * 0.44f, h * 0.86f)
                    lineTo(w * 0.64f, h * 0.62f)
                    lineTo(w * 0.52f, h * 0.62f)
                    close()
                }
                drawPath(bolt, Color(0xFFFFD43B))
            }

            WeatherArtKind.SNOWFLAKE -> {
                val ice = Color(0xFF4CC9F0)
                val c = Offset(w * 0.50f, h * 0.50f)
                for (i in 0 until 6) {
                    val a = (i * 60.0) * PI / 180.0
                    val ex = c.x + (w * 0.34f * cos(a)).toFloat()
                    val ey = c.y + (h * 0.34f * sin(a)).toFloat()
                    drawLine(ice, c, Offset(ex, ey), strokeWidth = (w * 0.052f).coerceAtLeast(1.8f), cap = StrokeCap.Round)
                    drawClaySphere(Offset(ex, ey), w * 0.055f, Color(0xFF90E0EF))
                }
                drawClaySphere(c, w * 0.10f, Color.White)
            }

            WeatherArtKind.WINDY_BREEZE -> {
                drawClaySphere(Offset(w * 0.28f, h * 0.38f), w * 0.16f, Color(0xFFCAF0F8))
                drawClaySphere(Offset(w * 0.42f, h * 0.32f), w * 0.18f, Color(0xFFE0F7FA))
                for ((wy, wl) in listOf(0.42f to 0.84f, 0.56f to 0.78f, 0.70f to 0.68f)) {
                    drawLine(Color(0xFF48CAE4), Offset(w * 0.22f, h * wy), Offset(w * wl, h * wy), strokeWidth = (w * 0.045f).coerceAtLeast(1.5f), cap = StrokeCap.Round)
                }
                drawClayOval(Offset(w * 0.72f, h * 0.24f), Size(w * 0.14f, h * 0.09f), Color(0xFF74C69D))
            }

            WeatherArtKind.RAINBOW_BRIDGE -> {
                listOf(
                    Color(0xFFFF595E) to 0.00f,
                    Color(0xFFFFCA3A) to 0.06f,
                    Color(0xFF8AC926) to 0.12f,
                    Color(0xFF38B6FF) to 0.18f
                ).forEach { (col, inset) ->
                    drawArc(
                        color = col,
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = false,
                        topLeft = Offset(w * (0.12f + inset), h * (0.22f + inset)),
                        size = Size(w * (0.76f - inset * 2f), h * (0.68f - inset * 2f)),
                        style = Stroke(width = (w * 0.058f).coerceAtLeast(2f), cap = StrokeCap.Round)
                    )
                }
                drawClaySphere(Offset(w * 0.20f, h * 0.68f), w * 0.13f, Color.White)
                drawClaySphere(Offset(w * 0.80f, h * 0.68f), w * 0.13f, Color.White)
            }

            WeatherArtKind.FOGGY_MIST -> {
                drawClaySphere(Offset(w * 0.50f, h * 0.42f), w * 0.20f, Color(0xFFD8E2DC))
                for ((fy, fx) in listOf(0.44f to 0.16f, 0.58f to 0.22f, 0.72f to 0.14f)) {
                    drawRoundRect(Color(0xFFB7C4CF), Offset(w * fx, h * fy), Size(w * 0.68f, h * 0.08f), CornerRadius(12f, 12f))
                }
            }

            WeatherArtKind.SPRING_BLOSSOM -> {
                val c = Offset(w * 0.50f, h * 0.50f)
                for (i in 0 until 5) {
                    val a = (-90.0 + i * 72.0) * PI / 180.0
                    drawClaySphere(
                        Offset(c.x + (w * 0.21f * cos(a)).toFloat(), c.y + (h * 0.21f * sin(a)).toFloat()),
                        w * 0.15f,
                        Color(0xFFFF9EBB)
                    )
                }
                drawClaySphere(c, w * 0.12f, Color(0xFFFFD43B))
                drawClayOval(Offset(w * 0.68f, h * 0.68f), Size(w * 0.18f, h * 0.11f), Color(0xFF52B765))
            }

            WeatherArtKind.SUMMER_LOTUS -> {
                drawClayOval(Offset(w * 0.14f, h * 0.54f), Size(w * 0.72f, h * 0.28f), Color(0xFF47A75A))
                for ((lx, col) in listOf(0.36f to Color(0xFFFF8FAB), 0.64f to Color(0xFFFF8FAB), 0.50f to Color(0xFFFF5D8F))) {
                    drawClayOval(Offset(w * (lx - 0.10f), h * 0.24f), Size(w * 0.20f, h * 0.36f), col)
                }
                drawClaySphere(Offset(w * 0.76f, h * 0.22f), w * 0.10f, Color(0xFFFFD43B))
            }

            WeatherArtKind.AUTUMN_MAPLE -> {
                drawRoundRect(Color(0xFF8D5B38), Offset(w * 0.47f, h * 0.62f), Size(w * 0.06f, h * 0.24f), CornerRadius(4f, 4f))
                val leaf = Path().apply {
                    moveTo(w * 0.50f, h * 0.14f)
                    lineTo(w * 0.64f, h * 0.34f)
                    lineTo(w * 0.84f, h * 0.36f)
                    lineTo(w * 0.66f, h * 0.54f)
                    lineTo(w * 0.74f, h * 0.72f)
                    lineTo(w * 0.50f, h * 0.64f)
                    lineTo(w * 0.26f, h * 0.72f)
                    lineTo(w * 0.34f, h * 0.54f)
                    lineTo(w * 0.16f, h * 0.36f)
                    lineTo(w * 0.36f, h * 0.34f)
                    close()
                }
                drawPath(leaf, Brush.verticalGradient(listOf(Color(0xFFFF9F1C), Color(0xFFD62828))))
            }

            WeatherArtKind.WINTER_PINE -> {
                drawClayRoundBlock(Offset(w * 0.43f, h * 0.66f), Size(w * 0.14f, h * 0.20f), Color(0xFF7D4F2B), cornerRadius = w * 0.04f)
                listOf(0.50f to 0.36f, 0.34f to 0.28f, 0.18f to 0.22f).forEach { (topY, halfW) ->
                    val tier = Path().apply {
                        moveTo(w * 0.50f, h * (topY - 0.14f))
                        lineTo(w * (0.50f - halfW), h * (topY + 0.20f))
                        lineTo(w * (0.50f + halfW), h * (topY + 0.20f))
                        close()
                    }
                    drawPath(tier, Color(0xFF2D6A4F))
                }
                drawClaySphere(Offset(w * 0.50f, h * 0.15f), w * 0.07f, Color.White)
                drawClayOval(Offset(w * 0.32f, h * 0.48f), Size(w * 0.36f, h * 0.08f), Color.White)
            }

            WeatherArtKind.YELLOW_UMBRELLA -> {
                drawLine(Color(0xFF8D5B38), Offset(w * 0.50f, h * 0.22f), Offset(w * 0.50f, h * 0.78f), strokeWidth = w * 0.055f, cap = StrokeCap.Round)
                drawArc(
                    color = Color(0xFF8D5B38),
                    startAngle = 0f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(w * 0.36f, h * 0.70f),
                    size = Size(w * 0.14f, h * 0.14f),
                    style = Stroke(width = w * 0.055f, cap = StrokeCap.Round)
                )
                drawArc(
                    brush = Brush.verticalGradient(listOf(Color(0xFFFFE066), Color(0xFFFFB703))),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(w * 0.14f, h * 0.18f),
                    size = Size(w * 0.72f, h * 0.56f)
                )
            }

            WeatherArtKind.RAIN_BOOTS -> {
                val bootYellow = Color(0xFFFFCA3A)
                drawClayRoundBlock(Offset(w * 0.24f, h * 0.24f), Size(w * 0.22f, h * 0.54f), bootYellow, cornerRadius = w * 0.06f)
                drawClayRoundBlock(Offset(w * 0.24f, h * 0.60f), Size(w * 0.34f, h * 0.20f), bootYellow, cornerRadius = w * 0.08f)
                drawClayRoundBlock(Offset(w * 0.54f, h * 0.28f), Size(w * 0.20f, h * 0.50f), Color(0xFFF4A21D), cornerRadius = w * 0.06f)
                drawClayRoundBlock(Offset(w * 0.54f, h * 0.62f), Size(w * 0.30f, h * 0.18f), Color(0xFFF4A21D), cornerRadius = w * 0.08f)
            }

            WeatherArtKind.SUN_STRAW_HAT -> {
                drawClayOval(Offset(w * 0.10f, h * 0.48f), Size(w * 0.80f, h * 0.22f), Color(0xFFE9C46A))
                drawArc(Color(0xFFF4D35E), 180f, 180f, true, Offset(w * 0.24f, h * 0.22f), Size(w * 0.52f, h * 0.54f))
                drawRoundRect(Color(0xFFE63946), Offset(w * 0.25f, h * 0.45f), Size(w * 0.50f, h * 0.07f), CornerRadius(6f, 6f))
            }

            WeatherArtKind.SUNGLASSES -> {
                drawLine(Color(0xFFFF6B6B), Offset(w * 0.12f, h * 0.46f), Offset(w * 0.88f, h * 0.46f), strokeWidth = w * 0.06f, cap = StrokeCap.Round)
                drawClayRoundBlock(Offset(w * 0.14f, h * 0.36f), Size(w * 0.30f, h * 0.28f), Color(0xFF2B2D42), cornerRadius = w * 0.08f)
                drawClayRoundBlock(Offset(w * 0.56f, h * 0.36f), Size(w * 0.30f, h * 0.28f), Color(0xFF2B2D42), cornerRadius = w * 0.08f)
            }

            WeatherArtKind.WINTER_MITTENS -> {
                val mitRed = Color(0xFFE63946)
                drawClayOval(Offset(w * 0.22f, h * 0.24f), Size(w * 0.34f, h * 0.48f), mitRed)
                drawClayOval(Offset(w * 0.48f, h * 0.42f), Size(w * 0.16f, h * 0.20f), mitRed)
                drawClayRoundBlock(Offset(w * 0.20f, h * 0.66f), Size(w * 0.38f, h * 0.16f), Color(0xFFFFFAF0), cornerRadius = w * 0.06f)
            }

            WeatherArtKind.WOOL_SCARF_HAT -> {
                drawClaySphere(Offset(w * 0.50f, h * 0.18f), w * 0.09f, Color(0xFFFFFAF0))
                drawArc(Color(0xFF4CC9F0), 180f, 180f, true, Offset(w * 0.24f, h * 0.20f), Size(w * 0.52f, h * 0.52f))
                drawClayRoundBlock(Offset(w * 0.20f, h * 0.44f), Size(w * 0.60f, h * 0.12f), Color(0xFFFFFAF0), cornerRadius = w * 0.05f)
                drawClayRoundBlock(Offset(w * 0.24f, h * 0.62f), Size(w * 0.52f, h * 0.14f), Color(0xFFE63946), cornerRadius = w * 0.06f)
                drawClayRoundBlock(Offset(w * 0.56f, h * 0.66f), Size(w * 0.14f, h * 0.20f), Color(0xFFE63946), cornerRadius = w * 0.05f)
            }

            WeatherArtKind.SPRING_KITE -> {
                val kite = Path().apply {
                    moveTo(w * 0.50f, h * 0.14f)
                    lineTo(w * 0.78f, h * 0.44f)
                    lineTo(w * 0.50f, h * 0.74f)
                    lineTo(w * 0.22f, h * 0.44f)
                    close()
                }
                drawPath(kite, Brush.linearGradient(listOf(Color(0xFFFF595E), Color(0xFFFFCA3A), Color(0xFF38B6FF))))
                drawLine(Color(0xFF8D5B38), Offset(w * 0.50f, h * 0.74f), Offset(w * 0.68f, h * 0.88f), strokeWidth = (w * 0.025f).coerceAtLeast(1.1f))
            }

            WeatherArtKind.SNOWMAN -> {
                drawClaySphere(Offset(w * 0.50f, h * 0.64f), w * 0.24f, Color.White)
                drawClaySphere(Offset(w * 0.50f, h * 0.34f), w * 0.17f, Color.White)
                drawClayRoundBlock(Offset(w * 0.34f, h * 0.45f), Size(w * 0.32f, h * 0.08f), Color(0xFFE63946), cornerRadius = w * 0.04f)
                val nose = Path().apply {
                    moveTo(w * 0.50f, h * 0.33f); lineTo(w * 0.66f, h * 0.36f); lineTo(w * 0.50f, h * 0.39f); close()
                }
                drawPath(nose, Color(0xFFFF8C24))
                drawCircle(OutlineWarm, radius = w * 0.024f, center = Offset(w * 0.44f, h * 0.30f))
                drawCircle(OutlineWarm, radius = w * 0.024f, center = Offset(w * 0.56f, h * 0.30f))
            }

            WeatherArtKind.HARVEST_BASKET -> {
                drawClaySphere(Offset(w * 0.36f, h * 0.42f), w * 0.13f, Color(0xFFE63946))
                drawClaySphere(Offset(w * 0.52f, h * 0.38f), w * 0.14f, Color(0xFFFF9F1C))
                drawClaySphere(Offset(w * 0.66f, h * 0.44f), w * 0.12f, Color(0xFF8338EC))
                val basket = Path().apply {
                    moveTo(w * 0.18f, h * 0.52f); lineTo(w * 0.82f, h * 0.52f); lineTo(w * 0.72f, h * 0.84f); lineTo(w * 0.28f, h * 0.84f); close()
                }
                drawPath(basket, Color(0xFFC98A4B))
            }

            WeatherArtKind.SUMMER_ICE_POP -> {
                drawClayRoundBlock(Offset(w * 0.45f, h * 0.64f), Size(w * 0.10f, h * 0.22f), Color(0xFFE6BE8A), cornerRadius = w * 0.04f)
                drawClayRoundBlock(Offset(w * 0.30f, h * 0.16f), Size(w * 0.40f, h * 0.52f), Color(0xFFFF758F), cornerRadius = w * 0.18f)
                drawClayRoundBlock(Offset(w * 0.30f, h * 0.46f), Size(w * 0.40f, h * 0.22f), Color(0xFFFFD166), cornerRadius = w * 0.06f)
            }

            WeatherArtKind.WATER_VAPOR_SEA -> {
                drawClayRoundBlock(Offset(w * 0.14f, h * 0.58f), Size(w * 0.72f, h * 0.26f), Color(0xFF219EBC), cornerRadius = w * 0.10f)
                drawClaySphere(Offset(w * 0.74f, h * 0.22f), w * 0.11f, Color(0xFFFFD43B))
                for (vx in listOf(0.32f, 0.48f, 0.62f)) {
                    drawLine(Color(0xFF90E0EF), Offset(w * vx, h * 0.52f), Offset(w * vx, h * 0.26f), strokeWidth = (w * 0.04f).coerceAtLeast(1.4f), cap = StrokeCap.Round)
                }
            }

            WeatherArtKind.ICE_CRYSTAL -> {
                drawClayRoundBlock(Offset(w * 0.22f, h * 0.22f), Size(w * 0.56f, h * 0.56f), Color(0xFF90E0EF), cornerRadius = w * 0.12f)
                drawClayRoundBlock(Offset(w * 0.30f, h * 0.30f), Size(w * 0.22f, h * 0.14f), Color.White.copy(alpha = 0.75f), cornerRadius = w * 0.05f)
            }

            WeatherArtKind.THERMOMETER_WARM -> {
                drawClayRoundBlock(Offset(w * 0.41f, h * 0.14f), Size(w * 0.18f, h * 0.56f), Color(0xFFFFFAF0), cornerRadius = w * 0.09f)
                drawClaySphere(Offset(w * 0.50f, h * 0.72f), w * 0.16f, Color(0xFFE63946))
                drawRoundRect(Color(0xFFE63946), Offset(w * 0.46f, h * 0.22f), Size(w * 0.08f, h * 0.48f), CornerRadius(6f, 6f))
            }

            WeatherArtKind.THERMOMETER_COLD -> {
                drawClayRoundBlock(Offset(w * 0.41f, h * 0.14f), Size(w * 0.18f, h * 0.56f), Color(0xFFFFFAF0), cornerRadius = w * 0.09f)
                drawClaySphere(Offset(w * 0.50f, h * 0.72f), w * 0.16f, Color(0xFF38B6FF))
                drawRoundRect(Color(0xFF38B6FF), Offset(w * 0.46f, h * 0.52f), Size(w * 0.08f, h * 0.18f), CornerRadius(6f, 6f))
            }

            WeatherArtKind.WIND_VANE -> {
                drawLine(Color(0xFF5C677D), Offset(w * 0.50f, h * 0.22f), Offset(w * 0.50f, h * 0.84f), strokeWidth = w * 0.05f, cap = StrokeCap.Round)
                drawLine(Color(0xFFE63946), Offset(w * 0.20f, h * 0.40f), Offset(w * 0.80f, h * 0.40f), strokeWidth = w * 0.06f, cap = StrokeCap.Round)
                val arrow = Path().apply {
                    moveTo(w * 0.84f, h * 0.40f); lineTo(w * 0.70f, h * 0.30f); lineTo(w * 0.70f, h * 0.50f); close()
                }
                drawPath(arrow, Color(0xFFE63946))
                drawClaySphere(Offset(w * 0.50f, h * 0.24f), w * 0.08f, StarGold)
            }

            WeatherArtKind.COZY_SAFE_HOUSE -> {
                drawClayRoundBlock(Offset(w * 0.22f, h * 0.44f), Size(w * 0.56f, h * 0.40f), Color(0xFFFFE6BA), cornerRadius = w * 0.06f)
                val roof = Path().apply {
                    moveTo(w * 0.50f, h * 0.16f); lineTo(w * 0.14f, h * 0.46f); lineTo(w * 0.86f, h * 0.46f); close()
                }
                drawPath(roof, Color(0xFFD64550))
                drawClayRoundBlock(Offset(w * 0.42f, h * 0.56f), Size(w * 0.16f, h * 0.28f), Color(0xFFA66E38), cornerRadius = w * 0.04f)
            }
        }
    }
}

internal fun buildWeatherSeasonsRounds(
    mode: WeatherLessonMode,
    seed: Int = 0,
    isQuickReview: Boolean = false,
    isCapstone: Boolean = false
): List<WeatherRoundSpec> {
    val rng = Random(seed xor (mode.ordinal * 69827))

    fun opt(art: WeatherArtKind) = WeatherCardOption(
        id = art.name.lowercase(),
        art = art
    )

    fun trio(target: WeatherArtKind, d1: WeatherArtKind, d2: WeatherArtKind): List<WeatherCardOption> =
        listOf(opt(target), opt(d1), opt(d2)).shuffled(rng)

    val (guided, quizPool) = when (mode) {
        WeatherLessonMode.SKY_WEATHER -> {
            val g = WeatherRoundSpec(
                id = "sky_g1",
                isGuided = true,
                badgeArt = WeatherArtKind.SUNNY_SUN,
                promptTitle = LocalizedText("跟着选：暖洋洋的大晴天是谁在发光？", "Follow: Who shines on a warm Sunny Day?"),
                spokenPrompt = LocalizedText("跟着小箭头，找出光芒四射、暖洋洋的大太阳吧！", "Follow the arrow and pick the bright smiling Sun on a sunny day!"),
                options = listOf(opt(WeatherArtKind.SUNNY_SUN), opt(WeatherArtKind.RAINY_CLOUD)).shuffled(rng),
                correctId = WeatherArtKind.SUNNY_SUN.name.lowercase()
            )
            val pool = listOf(
                WeatherRoundSpec(
                    id = "sky_q1",
                    isGuided = false,
                    badgeArt = WeatherArtKind.RAINY_CLOUD,
                    promptTitle = LocalizedText("滴答滴答掉下小水滴，哪一个是下雨云？", "Pitter-patter raindrops! Which is Rainy Cloud?"),
                    spokenPrompt = LocalizedText("天空滴答滴答落下蓝色小雨滴，快找出正在下雨的下雨云吧！", "Blue raindrops are falling pitter-patter! Pick the rainy cloud!"),
                    options = trio(WeatherArtKind.RAINY_CLOUD, WeatherArtKind.SUNNY_SUN, WeatherArtKind.SNOWFLAKE),
                    correctId = WeatherArtKind.RAINY_CLOUD.name.lowercase()
                ),
                WeatherRoundSpec(
                    id = "sky_q2",
                    isGuided = false,
                    badgeArt = WeatherArtKind.SNOWFLAKE,
                    promptTitle = LocalizedText("冬天飘下来凉丝丝、六个角的白晶晶是什么？", "What white six-pointed crystal falls in winter?"),
                    spokenPrompt = LocalizedText("天气好冷呀，从天空轻飘飘落下来的六角冰晶是哪朵白雪花？", "Chilly winter air! Which crystal falling gently from the sky is the white snowflake?"),
                    options = trio(WeatherArtKind.SNOWFLAKE, WeatherArtKind.SUNNY_SUN, WeatherArtKind.THUNDER_CLOUD),
                    correctId = WeatherArtKind.SNOWFLAKE.name.lowercase()
                ),
                WeatherRoundSpec(
                    id = "sky_q3",
                    isGuided = false,
                    badgeArt = WeatherArtKind.WINDY_BREEZE,
                    promptTitle = LocalizedText("呼呼呼把小树叶吹得飞起来的是什么天气？", "Whoosh! What weather blows leaves through the air?"),
                    spokenPrompt = LocalizedText("呼呼呼，把树叶吹得飘呀飘的是哪张呼呼大风天气卡？", "Whoosh whoosh! Which weather card shows the breezy wind blowing green leaves?"),
                    options = trio(WeatherArtKind.WINDY_BREEZE, WeatherArtKind.SNOWFLAKE, WeatherArtKind.RAINY_CLOUD),
                    correctId = WeatherArtKind.WINDY_BREEZE.name.lowercase()
                ),
                WeatherRoundSpec(
                    id = "sky_q4",
                    isGuided = false,
                    badgeArt = WeatherArtKind.THUNDER_CLOUD,
                    promptTitle = LocalizedText("轰隆隆打雷还闪着金黄色闪电的是哪朵云？", "Boom! Which dark cloud flashes lightning?"),
                    spokenPrompt = LocalizedText("黑黑的乌云里亮起一道金黄色闪电，轰隆隆响的是哪朵闪电雷雨云？", "Rumble boom! Which dark storm cloud flashes a bright yellow lightning bolt?"),
                    options = trio(WeatherArtKind.THUNDER_CLOUD, WeatherArtKind.FLUFFY_CLOUD, WeatherArtKind.SUNNY_SUN),
                    correctId = WeatherArtKind.THUNDER_CLOUD.name.lowercase()
                )
            )
            g to pool
        }

        WeatherLessonMode.FOUR_SEASONS -> {
            val g = WeatherRoundSpec(
                id = "season_g1",
                isGuided = true,
                badgeArt = WeatherArtKind.SPRING_BLOSSOM,
                promptTitle = LocalizedText("跟着选：小草发芽粉花开是哪个季节？", "Follow: Flowers bloom and buds sprout in Spring!"),
                spokenPrompt = LocalizedText("天气变暖和、粉红花朵盛开是春天！跟着小箭头选春暖花开吧！", "Warm air and blooming pink flowers mean Spring! Follow the arrow to pick Spring Blossom!"),
                options = listOf(opt(WeatherArtKind.SPRING_BLOSSOM), opt(WeatherArtKind.WINTER_PINE)).shuffled(rng),
                correctId = WeatherArtKind.SPRING_BLOSSOM.name.lowercase()
            )
            val pool = listOf(
                WeatherRoundSpec(
                    id = "season_q1",
                    isGuided = false,
                    badgeArt = WeatherArtKind.SUMMER_LOTUS,
                    promptTitle = LocalizedText("天气最热、池塘大荷叶和粉荷花盛开是什么季节？", "Hot sunshine and blooming lotus ponds — which season?"),
                    spokenPrompt = LocalizedText("太阳火辣辣、知了叫不停，池塘里荷花盛开的是哪幅夏日荷塘？", "Bright hot sun and pink lotus flowers on green pads — pick the Summer Pond!"),
                    options = trio(WeatherArtKind.SUMMER_LOTUS, WeatherArtKind.WINTER_PINE, WeatherArtKind.AUTUMN_MAPLE),
                    correctId = WeatherArtKind.SUMMER_LOTUS.name.lowercase()
                ),
                WeatherRoundSpec(
                    id = "season_q2",
                    isGuided = false,
                    badgeArt = WeatherArtKind.AUTUMN_MAPLE,
                    promptTitle = LocalizedText("树叶变金黄火红、果子成熟飘落是什么季节？", "Leaves turn fiery red and gold in which season?"),
                    spokenPrompt = LocalizedText("凉爽的秋风吹过，枫叶变成漂亮橙红色，快找出秋日红枫吧！", "Cool autumn breeze turns maple leaves orange and red! Pick the Autumn Maple!"),
                    options = trio(WeatherArtKind.AUTUMN_MAPLE, WeatherArtKind.SUMMER_LOTUS, WeatherArtKind.SPRING_BLOSSOM),
                    correctId = WeatherArtKind.AUTUMN_MAPLE.name.lowercase()
                ),
                WeatherRoundSpec(
                    id = "season_q3",
                    isGuided = false,
                    badgeArt = WeatherArtKind.WINTER_PINE,
                    promptTitle = LocalizedText("天寒地冻下大雪，松树披上白雪衣是什么季节？", "Snow blankets the pine trees in which cold season?"),
                    spokenPrompt = LocalizedText("北风呼呼吹，大雪盖在松树枝头白茫茫一片，快找出冬日雪松吧！", "White snow covers the green pine tree in chilly winter! Pick Winter Snow!"),
                    options = trio(WeatherArtKind.WINTER_PINE, WeatherArtKind.SPRING_BLOSSOM, WeatherArtKind.SUMMER_LOTUS),
                    correctId = WeatherArtKind.WINTER_PINE.name.lowercase()
                ),
                WeatherRoundSpec(
                    id = "season_q4",
                    isGuided = false,
                    badgeArt = WeatherArtKind.WINTER_PINE,
                    promptTitle = LocalizedText("寒冷冬天过去、冰雪融化后，紧接着迎来哪个开花的季节？", "After cold Winter melts, which blooming season comes next?"),
                    spokenPrompt = LocalizedText("春夏秋冬轮流转，冬天冰雪融化以后，紧接着开满粉花的是哪个季节？", "Seasons go round and round! Right after cold Winter melts away, pick blooming Spring!"),
                    options = trio(WeatherArtKind.SPRING_BLOSSOM, WeatherArtKind.AUTUMN_MAPLE, WeatherArtKind.WINTER_PINE),
                    correctId = WeatherArtKind.SPRING_BLOSSOM.name.lowercase()
                )
            )
            g to pool
        }

        WeatherLessonMode.WEATHER_OUTFITS -> {
            val g = WeatherRoundSpec(
                id = "outfit_g1",
                isGuided = true,
                badgeArt = WeatherArtKind.RAINY_CLOUD,
                promptTitle = LocalizedText("跟着选：外面淅沥沥下雨啦，出门要带什么？", "Follow: It is raining outside! What should we bring?"),
                spokenPrompt = LocalizedText("下雨天出门别淋湿啦，跟着小箭头，带上挡雨的小黄雨伞吧！", "Raindrops are falling! Follow the arrow and bring the yellow rain umbrella!"),
                options = listOf(opt(WeatherArtKind.YELLOW_UMBRELLA), opt(WeatherArtKind.SUNGLASSES)).shuffled(rng),
                correctId = WeatherArtKind.YELLOW_UMBRELLA.name.lowercase()
            )
            val pool = listOf(
                WeatherRoundSpec(
                    id = "outfit_q1",
                    isGuided = false,
                    badgeArt = WeatherArtKind.SUNNY_SUN,
                    promptTitle = LocalizedText("夏天大太阳好晒呀，出门戴哪顶帽子防晒遮阳？", "Bright hot sun! Which hat shades our face?"),
                    spokenPrompt = LocalizedText("大晴天阳光好刺眼，戴上哪一顶宽边遮阳草帽最凉快防晒？", "The summer sun is super bright! Pick the wide-brim straw sun hat for shade!"),
                    options = trio(WeatherArtKind.SUN_STRAW_HAT, WeatherArtKind.WINTER_MITTENS, WeatherArtKind.RAIN_BOOTS),
                    correctId = WeatherArtKind.SUN_STRAW_HAT.name.lowercase()
                ),
                WeatherRoundSpec(
                    id = "outfit_q2",
                    isGuided = false,
                    badgeArt = WeatherArtKind.SNOWFLAKE,
                    promptTitle = LocalizedText("冬天下雪冻小手，出门要戴什么保暖？", "Freezing snowy day! What keeps our hands warm?"),
                    spokenPrompt = LocalizedText("外面飘着白雪花好冷呀，快给小手戴上哪只厚厚的保暖手套？", "Brrr, snowflakes are falling! Pick the cozy red mittens to keep little hands warm!"),
                    options = trio(WeatherArtKind.WINTER_MITTENS, WeatherArtKind.SUNGLASSES, WeatherArtKind.SUN_STRAW_HAT),
                    correctId = WeatherArtKind.WINTER_MITTENS.name.lowercase()
                ),
                WeatherRoundSpec(
                    id = "outfit_q3",
                    isGuided = false,
                    badgeArt = WeatherArtKind.RAINY_CLOUD,
                    promptTitle = LocalizedText("雨后地上有小水洼，穿哪双鞋子小脚不会湿？", "Puddles on the ground! Which shoes keep feet dry?"),
                    spokenPrompt = LocalizedText("下雨路上有积水，穿上哪一双高筒防水雨靴就能安全走过去？", "Splashy rain puddles everywhere! Pick the waterproof yellow rain boots!"),
                    options = trio(WeatherArtKind.RAIN_BOOTS, WeatherArtKind.SUN_STRAW_HAT, WeatherArtKind.WINTER_MITTENS),
                    correctId = WeatherArtKind.RAIN_BOOTS.name.lowercase()
                ),
                WeatherRoundSpec(
                    id = "outfit_q4",
                    isGuided = false,
                    badgeArt = WeatherArtKind.WINTER_PINE,
                    promptTitle = LocalizedText("寒风呼呼吹的冬天，出门护住耳朵和脖子要戴什么？", "Cold winter wind! What warms our head and neck?"),
                    spokenPrompt = LocalizedText("冬天北风冷飕飕，快选暖和的毛线帽围巾保护小耳朵和脖子吧！", "Chilly winter wind! Pick the warm wool hat and scarf set!"),
                    options = trio(WeatherArtKind.WOOL_SCARF_HAT, WeatherArtKind.SUNGLASSES, WeatherArtKind.YELLOW_UMBRELLA),
                    correctId = WeatherArtKind.WOOL_SCARF_HAT.name.lowercase()
                )
            )
            g to pool
        }

        WeatherLessonMode.RAINBOW_WATER_SCIENCE -> {
            val g = WeatherRoundSpec(
                id = "science_g1",
                isGuided = true,
                badgeArt = WeatherArtKind.SUNNY_SUN,
                promptTitle = LocalizedText("跟着选：刚下完雨太阳照在小水滴上，天空会出现什么？", "Follow: Sun shining after rain makes what in the sky?"),
                spokenPrompt = LocalizedText("雨后空气里飘着小水珠，太阳一照就会折射出七彩彩虹！跟着小箭头选吧！", "Sunlight shining through raindrops after a shower makes a colorful rainbow! Follow the arrow!"),
                options = listOf(opt(WeatherArtKind.RAINBOW_BRIDGE), opt(WeatherArtKind.ICE_CRYSTAL)).shuffled(rng),
                correctId = WeatherArtKind.RAINBOW_BRIDGE.name.lowercase()
            )
            val pool = listOf(
                WeatherRoundSpec(
                    id = "science_q1",
                    isGuided = false,
                    badgeArt = WeatherArtKind.WATER_VAPOR_SEA,
                    promptTitle = LocalizedText("太阳晒热大海，水蒸气升上天空抱在一起变成了什么？", "Rising water vapor cools high up to form what?"),
                    spokenPrompt = LocalizedText("海水被太阳晒暖变成水蒸气飘上高空，遇冷抱成一团，变成了哪朵软白云？", "Warm sea water rises as vapor into the cool sky and gathers into a fluffy white cloud! Pick the cloud!"),
                    options = trio(WeatherArtKind.FLUFFY_CLOUD, WeatherArtKind.SUNGLASSES, WeatherArtKind.AUTUMN_MAPLE),
                    correctId = WeatherArtKind.FLUFFY_CLOUD.name.lowercase()
                ),
                WeatherRoundSpec(
                    id = "science_q2",
                    isGuided = false,
                    badgeArt = WeatherArtKind.THERMOMETER_COLD,
                    promptTitle = LocalizedText("冬天冷空气来了，清澈的水冻得硬邦邦会变成什么？", "When water gets freezing cold, what does it turn into?"),
                    spokenPrompt = LocalizedText("气温降到零度以下好冷呀，液态的水结冰变硬，会变成哪块晶莹的结冰冰块？", "When temperatures drop below freezing, liquid water freezes solid into which ice cube?"),
                    options = trio(WeatherArtKind.ICE_CRYSTAL, WeatherArtKind.SPRING_BLOSSOM, WeatherArtKind.SUN_STRAW_HAT),
                    correctId = WeatherArtKind.ICE_CRYSTAL.name.lowercase()
                ),
                WeatherRoundSpec(
                    id = "science_q3",
                    isGuided = false,
                    badgeArt = WeatherArtKind.FLUFFY_CLOUD,
                    promptTitle = LocalizedText("云朵里的小水滴越聚越多、越来越重，掉下来就变成了什么？", "When cloud droplets grow heavy and fall, what weather happens?"),
                    spokenPrompt = LocalizedText("云朵里的小水珠越抱越多托不住啦，哗啦啦落回地面，哪一个是下雨云？", "When tiny droplets in a cloud grow too heavy, they fall back to Earth as rain! Pick the rainy cloud!"),
                    options = trio(WeatherArtKind.RAINY_CLOUD, WeatherArtKind.SUNNY_SUN, WeatherArtKind.SPRING_KITE),
                    correctId = WeatherArtKind.RAINY_CLOUD.name.lowercase()
                ),
                WeatherRoundSpec(
                    id = "science_q4",
                    isGuided = false,
                    badgeArt = WeatherArtKind.ICE_CRYSTAL,
                    promptTitle = LocalizedText("谁照在冰块和积雪上，能让冰块暖和起来慢慢融化成水？", "Who warms up ice and snow so they melt back into water?"),
                    spokenPrompt = LocalizedText("硬邦邦的冰块遇到暖洋洋的热量就会融化成水，天空中谁能把冰雪晒化呀？", "Warmth melts ice back into liquid water! Who shines in the sky to warm and melt the snow?"),
                    options = trio(WeatherArtKind.SUNNY_SUN, WeatherArtKind.SNOWFLAKE, WeatherArtKind.WINTER_MITTENS),
                    correctId = WeatherArtKind.SUNNY_SUN.name.lowercase()
                )
            )
            g to pool
        }

        WeatherLessonMode.SEASON_ACTIVITIES -> {
            val g = WeatherRoundSpec(
                id = "play_g1",
                isGuided = true,
                badgeArt = WeatherArtKind.WINTER_PINE,
                promptTitle = LocalizedText("跟着选：冬天下大雪啦，去雪地里玩什么最开心？", "Follow: What fun friend can we build in winter snow?"),
                spokenPrompt = LocalizedText("雪地白茫茫，跟着小箭头，一起滚雪球堆一个胡萝卜鼻子的可爱雪人吧！", "Fresh white winter snow! Follow the arrow to build a cute snowman with a carrot nose!"),
                options = listOf(opt(WeatherArtKind.SNOWMAN), opt(WeatherArtKind.SUMMER_ICE_POP)).shuffled(rng),
                correctId = WeatherArtKind.SNOWMAN.name.lowercase()
            )
            val pool = listOf(
                WeatherRoundSpec(
                    id = "play_q1",
                    isGuided = false,
                    badgeArt = WeatherArtKind.SPRING_BLOSSOM,
                    promptTitle = LocalizedText("春天微风轻轻吹，去草地上牵着线放飞什么最好玩？", "Gentle spring breeze! What can we fly on the meadow?"),
                    spokenPrompt = LocalizedText("春天草地绿油油、春风轻轻吹，最适合拉着长线把哪只彩色春风风筝放上天？", "A gentle breeze blows across the green spring grass! Pick the colorful flying kite!"),
                    options = trio(WeatherArtKind.SPRING_KITE, WeatherArtKind.SNOWMAN, WeatherArtKind.WOOL_SCARF_HAT),
                    correctId = WeatherArtKind.SPRING_KITE.name.lowercase()
                ),
                WeatherRoundSpec(
                    id = "play_q2",
                    isGuided = false,
                    badgeArt = WeatherArtKind.AUTUMN_MAPLE,
                    promptTitle = LocalizedText("秋天果园大丰收，小熊提着篮子能收获什么？", "Autumn orchard harvest! What fills Bear's basket?"),
                    spokenPrompt = LocalizedText("秋天果树结满甜甜的苹果橙子和葡萄，快找出满满一筐的秋收果篮吧！", "Autumn trees are full of ripe apples, oranges, and grapes! Find the autumn harvest basket!"),
                    options = trio(WeatherArtKind.HARVEST_BASKET, WeatherArtKind.SNOWMAN, WeatherArtKind.SUMMER_ICE_POP),
                    correctId = WeatherArtKind.HARVEST_BASKET.name.lowercase()
                ),
                WeatherRoundSpec(
                    id = "play_q3",
                    isGuided = false,
                    badgeArt = WeatherArtKind.SUMMER_LOTUS,
                    promptTitle = LocalizedText("炎热夏天满头汗，吃哪样水果冰点解暑最清凉？", "Hot summer afternoon! Which cool treat refreshes us?"),
                    spokenPrompt = LocalizedText("夏天太阳晒得好热呀，哪一根冰冰甜甜的清凉冰棒能帮我们降降温？", "So warm on a sunny summer day! Pick the cool fruity popsicle treat!"),
                    options = trio(WeatherArtKind.SUMMER_ICE_POP, WeatherArtKind.WOOL_SCARF_HAT, WeatherArtKind.SNOWMAN),
                    correctId = WeatherArtKind.SUMMER_ICE_POP.name.lowercase()
                ),
                WeatherRoundSpec(
                    id = "play_q4",
                    isGuided = false,
                    badgeArt = WeatherArtKind.WINDY_BREEZE,
                    promptTitle = LocalizedText("想让春风风筝飞得高高的，需要哪种天气帮忙？", "Which weather helps a kite soar high in the sky?"),
                    spokenPrompt = LocalizedText("彩色风筝想飞上蓝天，要有风托着它才行，快选呼呼大风来帮忙吧！", "A kite needs moving air to lift off! Pick the breezy windy sky to help it fly!"),
                    options = trio(WeatherArtKind.WINDY_BREEZE, WeatherArtKind.THUNDER_CLOUD, WeatherArtKind.FOGGY_MIST),
                    correctId = WeatherArtKind.WINDY_BREEZE.name.lowercase()
                )
            )
            g to pool
        }

        WeatherLessonMode.LITTLE_FORECASTER -> {
            val g = WeatherRoundSpec(
                id = "forecast_g1",
                isGuided = true,
                badgeArt = WeatherArtKind.SUNNY_SUN,
                promptTitle = LocalizedText("跟着选：炎热大晴天，哪支温度计液柱升得高高的？", "Follow: Which thermometer shows hot sunny weather?"),
                spokenPrompt = LocalizedText("天气越热温度计红柱升得越高！跟着小箭头选红色高温温度计吧！", "Hot weather makes the red thermometer rise high! Follow the arrow to pick the hot thermometer!"),
                options = listOf(opt(WeatherArtKind.THERMOMETER_WARM), opt(WeatherArtKind.THERMOMETER_COLD)).shuffled(rng),
                correctId = WeatherArtKind.THERMOMETER_WARM.name.lowercase()
            )
            val pool = listOf(
                WeatherRoundSpec(
                    id = "forecast_q1",
                    isGuided = false,
                    badgeArt = WeatherArtKind.SNOWFLAKE,
                    promptTitle = LocalizedText("冰天雪地的寒冷冬天，温度计会显示哪一支？", "Freezing snowy winter! Which thermometer matches?"),
                    spokenPrompt = LocalizedText("冬天下雪气温降得很低，哪一支蓝色液柱矮矮的低温温度计代表寒冷？", "Snowy days have low freezing temperatures! Pick the cold blue thermometer!"),
                    options = trio(WeatherArtKind.THERMOMETER_COLD, WeatherArtKind.THERMOMETER_WARM, WeatherArtKind.SUMMER_ICE_POP),
                    correctId = WeatherArtKind.THERMOMETER_COLD.name.lowercase()
                ),
                WeatherRoundSpec(
                    id = "forecast_q2",
                    isGuided = false,
                    badgeArt = WeatherArtKind.WINDY_BREEZE,
                    promptTitle = LocalizedText("气象站想知道风往哪边吹，要看屋顶旋转的什么仪器？", "Which rooftop tool points in the direction of the wind?"),
                    spokenPrompt = LocalizedText("风吹过来会转动红色小箭头指示方向，哪一件是气象站的风向标？", "Spinning on the roof to show which way the wind blows — pick the red arrow weather vane!"),
                    options = trio(WeatherArtKind.WIND_VANE, WeatherArtKind.THERMOMETER_WARM, WeatherArtKind.RAIN_BOOTS),
                    correctId = WeatherArtKind.WIND_VANE.name.lowercase()
                ),
                WeatherRoundSpec(
                    id = "forecast_q3",
                    isGuided = false,
                    badgeArt = WeatherArtKind.THUNDER_CLOUD,
                    promptTitle = LocalizedText("轰隆隆打雷闪电啦！不能躲大树下，去哪里避雨最安全？", "Thunder and lightning! Where is the safest place to stay?"),
                    spokenPrompt = LocalizedText("遇到闪电雷雨天不能站在空地和大树下，快躲进哪座温暖的安全木屋里吧！", "During a lightning storm, never stand under a tall tree! Pick the cozy safe house indoors!"),
                    options = trio(WeatherArtKind.COZY_SAFE_HOUSE, WeatherArtKind.SPRING_KITE, WeatherArtKind.SUMMER_LOTUS),
                    correctId = WeatherArtKind.COZY_SAFE_HOUSE.name.lowercase()
                ),
                WeatherRoundSpec(
                    id = "forecast_q4",
                    isGuided = false,
                    badgeArt = WeatherArtKind.FOGGY_MIST,
                    promptTitle = LocalizedText("清晨一片白茫茫看不清远方，气象员要播报哪种天气？", "Misty white morning with low visibility — which weather card?"),
                    spokenPrompt = LocalizedText("早上空气里飘着一层层白雾，远处的路看不清，快选白茫大雾提醒大家慢行吧！", "Thick white mist floats low so cars must drive slowly! Pick the foggy mist weather card!"),
                    options = trio(WeatherArtKind.FOGGY_MIST, WeatherArtKind.SUNNY_SUN, WeatherArtKind.RAINBOW_BRIDGE),
                    correctId = WeatherArtKind.FOGGY_MIST.name.lowercase()
                )
            )
            g to pool
        }
    }

    val quizCount = if (isCapstone) 4 else 3
    val picked = quizPool.shuffled(rng).take(quizCount.coerceAtMost(quizPool.size))
    return if (isQuickReview) picked else listOf(guided) + picked
}
