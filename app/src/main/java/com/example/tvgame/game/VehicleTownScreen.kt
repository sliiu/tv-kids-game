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
import com.example.tvgame.ui.theme.CreamCard
import com.example.tvgame.ui.theme.FocusRingGold
import com.example.tvgame.ui.theme.OutlineWarm
import com.example.tvgame.ui.theme.StarGold
import com.example.tvgame.ui.theme.TextWarmDark
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * 交通岛 6 大分龄螺旋车船交通教学主题（覆盖 2 岁常见车车 → 3 岁陆海空/救援 → 4 岁工程车/红绿灯安全 → 5–6 岁深海太空全能调度）
 */
enum class VehicleLessonMode(
    val accentColor: Color,
    val introRawKey: String,
    val revealRawKey: String,
    val showcaseArt: VehicleArtKind
) {
    EVERYDAY_WHEELS(
        accentColor = Color(0xFFE86F3A),
        introRawKey = "vehicle_road_intro",
        revealRawKey = "vehicle_road_reveal",
        showcaseArt = VehicleArtKind.SCHOOL_BUS
    ),
    LAND_SEA_AIR(
        accentColor = Color(0xFF2D93C8),
        introRawKey = "vehicle_lsa_intro",
        revealRawKey = "vehicle_lsa_reveal",
        showcaseArt = VehicleArtKind.AIRPLANE
    ),
    RESCUE_HERO_SQUAD(
        accentColor = Color(0xFFE63946),
        introRawKey = "vehicle_rescue_intro",
        revealRawKey = "vehicle_rescue_reveal",
        showcaseArt = VehicleArtKind.FIRE_TRUCK
    ),
    BUILDER_TRUCK_TEAM(
        accentColor = Color(0xFFE9A820),
        introRawKey = "vehicle_builder_intro",
        revealRawKey = "vehicle_builder_reveal",
        showcaseArt = VehicleArtKind.EXCAVATOR
    ),
    TRAFFIC_LIGHT_SAFETY(
        accentColor = Color(0xFF3E9C66),
        introRawKey = "vehicle_safety_intro",
        revealRawKey = "vehicle_safety_reveal",
        showcaseArt = VehicleArtKind.LIGHT_GREEN_GO
    ),
    SPECIAL_MISSION_DISPATCH(
        accentColor = Color(0xFF4361EE),
        introRawKey = "vehicle_mission_intro",
        revealRawKey = "vehicle_mission_reveal",
        showcaseArt = VehicleArtKind.ROCKET
    )
}

/**
 * 交通岛 26 种 3D 黏土绘本矢量图元（日常车辆、轮船帆船、飞机直升机、消防救护警车、工程车队、红绿灯斑马线与火箭潜艇）
 */
enum class VehicleArtKind(
    val shortTitle: LocalizedText,
    val spokenName: LocalizedText
) {
    CAR(
        shortTitle = LocalizedText("小轿车", "Little Car"),
        spokenName = LocalizedText("滴滴跑的红色小轿车", "Beep-beep Red Car")
    ),
    SCHOOL_BUS(
        shortTitle = LocalizedText("大巴士", "Yellow Bus"),
        spokenName = LocalizedText("接小朋友的黄色大巴士", "Big Yellow School Bus")
    ),
    BICYCLE(
        shortTitle = LocalizedText("小自行车", "Bicycle"),
        spokenName = LocalizedText("叮铃铃两个轮子的小自行车", "Two-wheeled Bicycle")
    ),
    BULLET_TRAIN(
        shortTitle = LocalizedText("高铁动车", "Bullet Train"),
        spokenName = LocalizedText("铁轨上飞驰的白色高铁列车", "Fast Bullet Train")
    ),
    DELIVERY_TRUCK(
        shortTitle = LocalizedText("运货卡车", "Cargo Truck"),
        spokenName = LocalizedText("装满货物的大卡车", "Big Cargo Delivery Truck")
    ),
    AIRPLANE(
        shortTitle = LocalizedText("大飞机", "Airplane"),
        spokenName = LocalizedText("张开大翅膀飞上蓝天的大飞机", "High-flying Airplane")
    ),
    HELICOPTER(
        shortTitle = LocalizedText("直升机", "Helicopter"),
        spokenName = LocalizedText("头顶螺旋桨呼呼转的直升机", "Spinning-rotor Helicopter")
    ),
    SAILBOAT(
        shortTitle = LocalizedText("小帆船", "Sailboat"),
        spokenName = LocalizedText("挂着白帆乘风破浪的小帆船", "Wind-powered Sailboat")
    ),
    STEAM_SHIP(
        shortTitle = LocalizedText("大轮船", "Ocean Ship"),
        spokenName = LocalizedText("呜呜鸣笛航行的大轮船", "Big Ocean Ship")
    ),
    SUBMARINE(
        shortTitle = LocalizedText("潜水艇", "Submarine"),
        spokenName = LocalizedText("潜入深深海底探险的黄色潜水艇", "Deep-sea Yellow Submarine")
    ),
    ROCKET(
        shortTitle = LocalizedText("太空火箭", "Space Rocket"),
        spokenName = LocalizedText("喷着火焰飞向太空的火箭", "Blasting Space Rocket")
    ),
    FIRE_TRUCK(
        shortTitle = LocalizedText("消防车", "Fire Truck"),
        spokenName = LocalizedText("架起云梯喷水救火的红消防车", "Red Fire Rescue Truck")
    ),
    AMBULANCE(
        shortTitle = LocalizedText("救护车", "Ambulance"),
        spokenName = LocalizedText("印着红十字护送病人的白救护车", "White Medical Ambulance")
    ),
    POLICE_CAR(
        shortTitle = LocalizedText("巡逻警车", "Police Car"),
        spokenName = LocalizedText("闪着蓝红警灯守护平安的警车", "Patrol Police Car")
    ),
    SWEEPER_TRUCK(
        shortTitle = LocalizedText("清扫车", "Street Sweeper"),
        spokenName = LocalizedText("转着大圆刷把马路扫干净的清扫车", "Clean-street Sweeper Truck")
    ),
    EXCAVATOR(
        shortTitle = LocalizedText("挖掘机", "Excavator"),
        spokenName = LocalizedText("挥动长长机械臂挖土的挖掘机", "Big-arm Digger Excavator")
    ),
    DUMP_TRUCK(
        shortTitle = LocalizedText("翻斗车", "Dump Truck"),
        spokenName = LocalizedText("翘起大车斗哗啦卸沙石的翻斗车", "Tilting-bed Dump Truck")
    ),
    CRANE_TRUCK(
        shortTitle = LocalizedText("大吊车", "Crane Truck"),
        spokenName = LocalizedText("伸出高高吊臂吊起大梁的大吊车", "Tall-boom Crane Truck")
    ),
    ROAD_ROLLER(
        shortTitle = LocalizedText("压路机", "Road Roller"),
        spokenName = LocalizedText("推着大铁滚筒把马路压平的压路机", "Heavy Drum Road Roller")
    ),
    MIXER_TRUCK(
        shortTitle = LocalizedText("搅拌车", "Cement Mixer"),
        spokenName = LocalizedText("背着旋转大滚筒拌水泥的搅拌车", "Spinning-drum Cement Mixer")
    ),
    LIGHT_RED_STOP(
        shortTitle = LocalizedText("红灯停", "Red Light Stop"),
        spokenName = LocalizedText("红灯亮起停一停", "Red Traffic Light Means Stop")
    ),
    LIGHT_YELLOW_WAIT(
        shortTitle = LocalizedText("黄灯等", "Yellow Light Wait"),
        spokenName = LocalizedText("黄灯闪烁等一等", "Yellow Traffic Light Means Wait")
    ),
    LIGHT_GREEN_GO(
        shortTitle = LocalizedText("绿灯行", "Green Light Go"),
        spokenName = LocalizedText("绿灯亮起安全向前走", "Green Traffic Light Means Go")
    ),
    ZEBRA_CROSSWALK(
        shortTitle = LocalizedText("斑马线", "Zebra Crosswalk"),
        spokenName = LocalizedText("过马路要走的一条条白斑马线", "Safe White Zebra Crosswalk")
    ),
    SAFETY_HELMET(
        shortTitle = LocalizedText("安全头盔", "Safety Helmet"),
        spokenName = LocalizedText("骑车保护小脑袋的安全头盔", "Protective Riding Helmet")
    ),
    SCENE_SKY_CLOUDS(
        shortTitle = LocalizedText("蓝天白云", "Blue Sky"),
        spokenName = LocalizedText("飘着朵朵白云的蓝天航道", "Blue Sky with Fluffy Clouds")
    ),
    SCENE_BLUE_SEA(
        shortTitle = LocalizedText("蔚蓝海面", "Ocean Waves"),
        spokenName = LocalizedText("浪花朵朵的蔚蓝海上航道", "Blue Ocean Water")
    ),
    SCENE_ASPHALT_ROAD(
        shortTitle = LocalizedText("宽宽马路", "City Road"),
        spokenName = LocalizedText("画着白色虚线的宽宽马路", "Wide City Road")
    ),
    SCENE_OUTER_SPACE(
        shortTitle = LocalizedText("璀璨星空", "Outer Space"),
        spokenName = LocalizedText("闪着星球与星星的太空轨道", "Starry Outer Space")
    );

    val optionAudioKey: String
        get() = "vehicle_opt_${name.lowercase()}"
}

internal data class VehicleCardOption(
    val id: String,
    val art: VehicleArtKind,
    val label: LocalizedText = art.shortTitle,
    val spokenName: LocalizedText = art.shortTitle,
    val audioKey: String = art.optionAudioKey,
    val imageToken: String? = null
)

internal data class VehicleRoundSpec(
    val id: String,
    val isGuided: Boolean,
    val badgeArt: VehicleArtKind,
    val promptTitle: LocalizedText,
    val spokenPrompt: LocalizedText,
    val gentleRetry: LocalizedText,
    val options: List<VehicleCardOption>,
    val correctId: String,
    val promptRawKey: String = "vehicle_${id}_prompt",
    val badgeImage: String? = null
)

/**
 * 交通岛核心引擎 `VEHICLE_TOWN`（三幕式蒙氏「认 → 跟 → 测」3D 黏土车船飞机与交通安全剧场）：
 * - 第一幕（认）：车库卷帘门升起 / 指挥塔绿灯放行，按 `OK` 启动主角交通工具欢快出动；
 * - 第二幕（跟）：防遮挡弹跳箭头引导完成首次调度配对；
 * - 第三幕（测）：按 `sessionSeed` 抽取 3–4 道正式题，题目语音永远先行，连续 2 次失误自动触发防挫败救援指引。
 */
@Composable
fun VehicleTownScreen(
    language: AppLanguage,
    audioManager: KidsAudioManager,
    mode: VehicleLessonMode,
    levelTitle: LocalizedText,
    rewardSticker: StickerId = StickerId.RESCUE_FIRETRUCK,
    isCapstone: Boolean = false,
    contentManifest: String? = null,
    onLevelCompleted: (stars: Int) -> Unit,
    onBackToHome: () -> Unit
) {
    val context = LocalContext.current
    val externalPack = remember(contentManifest, mode) {
        contentManifest?.let { GameContentJsonLoader.loadVehicleTownPack(context, it, fallbackMode = mode) }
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
            buildVehicleTownRounds(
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
            InteractiveVehicleDispatchStage(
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
                                VehicleArtwork(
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
                                label = "vehicle_dim"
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
                                            VehicleArtwork(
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
private fun InteractiveVehicleDispatchStage(
    language: AppLanguage,
    audioManager: KidsAudioManager,
    mode: VehicleLessonMode,
    introOverride: VehicleExternalIntroSpec? = null,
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
    val driveProgress = remember { Animatable(0f) }

    val inviteVoice = remember(mode, language) {
        when (mode) {
            VehicleLessonMode.EVERYDAY_WHEELS -> LocalizedText(
                "滴滴叭叭！小镇车库准备发车啦！按一下确认键，打开车库门认识马路上的车车吧！",
                "Beep beep! Town Garage is ready! Press OK to open the door and meet road vehicles!"
            )
            VehicleLessonMode.LAND_SEA_AIR -> LocalizedText(
                "陆地、大海和蓝天都有交通工具！按一下确认键，看大飞机张开翅膀飞上蓝天吧！",
                "Vehicles travel on land, sea, and sky! Press OK to watch Airplane soar into the clouds!"
            )
            VehicleLessonMode.RESCUE_HERO_SQUAD -> LocalizedText(
                "城市救援站响起铃声啦！按一下确认键，派红彤彤的消防车亮起警灯出动吧！",
                "The Rescue Station bell is ringing! Press OK to dispatch the bright red Fire Truck!"
            )
            VehicleLessonMode.BUILDER_TRUCK_TEAM -> LocalizedText(
                "森林游乐园要动工建造啦！按一下确认键，启动挥动长手臂的黄色挖掘机吧！",
                "Construction site is ready to build! Press OK to start the mighty yellow Excavator!"
            )
            VehicleLessonMode.TRAFFIC_LIGHT_SAFETY -> LocalizedText(
                "过马路要看红绿灯指挥官！按一下确认键，点亮绿灯学习安全出行规则吧！",
                "Watch the traffic lights before crossing! Press OK to light up Green Go and learn road safety!"
            )
            VehicleLessonMode.SPECIAL_MISSION_DISPATCH -> LocalizedText(
                "海陆空全能调度中心就位！按一下确认键，点燃太空火箭冲向闪亮星空吧！",
                "Mission Control is ready! Press OK to launch the Space Rocket toward the stars!"
            )
        }.get(language)
    }

    val revealVoice = remember(mode, language) {
        when (mode) {
            VehicleLessonMode.EVERYDAY_WHEELS -> LocalizedText(
                "嘟嘟出发！黄色大巴士有许多座位，接送小朋友最稳当！再按确认键认识更多车车吧！",
                "Honk honk! Big Yellow Bus carries lots of kids safely! Press OK to meet more vehicles!"
            )
            VehicleLessonMode.LAND_SEA_AIR -> LocalizedText(
                "呼——飞起来啦！大飞机在蓝天飞，轮船在大海游，汽车在马路跑！再按确认键开始配对吧！",
                "Whoosh! Airplanes fly in the sky, boats sail at sea, and cars roll on roads! Press OK!"
            )
            VehicleLessonMode.RESCUE_HERO_SQUAD -> LocalizedText(
                "哔呜哔呜！消防车背着长云梯救火，救护车和警车也随时待命！再按确认键指挥救援吧！",
                "Wee-oo! Fire Truck carries a tall ladder to fight fires! Press OK to lead the rescue squad!"
            )
            VehicleLessonMode.BUILDER_TRUCK_TEAM -> LocalizedText(
                "轰隆隆！挖掘机挖土、翻斗车运沙、大吊车吊横梁！再按确认键指挥工程车队吧！",
                "Rumble! Excavator digs, Dump Truck hauls, and Crane lifts high! Press OK to build!"
            )
            VehicleLessonMode.TRAFFIC_LIGHT_SAFETY -> LocalizedText(
                "记牢啦！红灯停、绿灯行，过马路走白色斑马线，骑车戴好头盔！再按确认键当安全小交警吧！",
                "Red means stop, green means go, and always walk on the zebra crosswalk! Press OK!"
            )
            VehicleLessonMode.SPECIAL_MISSION_DISPATCH -> LocalizedText(
                "点火成功！太空有火箭，深海有潜水艇，铁轨有高铁！再按确认键开始全能调度吧！",
                "Liftoff! Rockets explore space and submarines dive deep! Press OK to dispatch missions!"
            )
        }.get(language)
    }

    val stageBanner = remember(step, language) {
        if (step == 0) {
            LocalizedText("🚒 按确认键启动车队出发！", "🚒 Press OK to launch the vehicle!").get(language)
        } else {
            LocalizedText("★ 出发成功！再按确认键开始调度挑战！", "★ Ready to roll! Press OK to play!").get(language)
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
                            driveProgress.animateTo(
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
                                colors = listOf(Color(0xFFE7F5FF), Color(0xFFFFFBF2), Color(0xFFECE6D8))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    val t = driveProgress.value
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
                        val defaultSceneBadge = when (mode) {
                            VehicleLessonMode.EVERYDAY_WHEELS -> VehicleArtKind.SCENE_ASPHALT_ROAD
                            VehicleLessonMode.LAND_SEA_AIR -> VehicleArtKind.SCENE_SKY_CLOUDS
                            VehicleLessonMode.RESCUE_HERO_SQUAD -> VehicleArtKind.AMBULANCE
                            VehicleLessonMode.BUILDER_TRUCK_TEAM -> VehicleArtKind.CRANE_TRUCK
                            VehicleLessonMode.TRAFFIC_LIGHT_SAFETY -> VehicleArtKind.ZEBRA_CROSSWALK
                            VehicleLessonMode.SPECIAL_MISSION_DISPATCH -> VehicleArtKind.SCENE_OUTER_SPACE
                        }
                        val sceneBadge = introOverride?.companionArt ?: defaultSceneBadge
                        Box(
                            modifier = Modifier
                                .size(132.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.90f))
                                .border(3.dp, mode.accentColor.copy(alpha = 0.45f), CircleShape)
                                .padding(14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            VehicleArtwork(
                                art = sceneBadge,
                                imageToken = introOverride?.companionImage,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        Box(
                            modifier = Modifier.size(198.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            VehicleArtwork(
                                art = finalShowcaseArt,
                                imageToken = introOverride?.showcaseImage,
                                modifier = Modifier
                                    .size(170.dp)
                                    .graphicsLayer {
                                        val s = 0.72f + 0.32f * t
                                        scaleX = s
                                        scaleY = s
                                        translationX = (-26f) * (1f - t)
                                    }
                            )

                            // 车库卷帘门随 t 向上卷起打开
                            if (t < 0.95f) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val w = size.width
                                    val h = size.height * (1f - t)
                                    if (h > 4f) {
                                        drawRoundRect(
                                            color = Color(0xFFE0D6C6),
                                            topLeft = Offset(w * 0.08f, 0f),
                                            size = Size(w * 0.84f, h),
                                            cornerRadius = CornerRadius(18f, 18f)
                                        )
                                        drawRoundRect(
                                            color = mode.accentColor,
                                            topLeft = Offset(w * 0.08f, (h - 14f).coerceAtLeast(0f)),
                                            size = Size(w * 0.84f, 14f.coerceAtMost(h)),
                                            cornerRadius = CornerRadius(8f, 8f)
                                        )
                                    }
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
private fun VehicleArtwork(
    art: VehicleArtKind,
    imageToken: String? = null,
    modifier: Modifier = Modifier
) {
    if (!imageToken.isNullOrBlank()) {
        ExternalBitmapArtwork(
            tokenOrPath = imageToken,
            modifier = modifier,
            fallback = { VehicleTownArtCanvas(art = art, modifier = modifier) }
        )
    } else {
        VehicleTownArtCanvas(art = art, modifier = modifier)
    }
}

/**
 * 3D 黏土车船飞机、工程车与交通安全图元绘制画布
 */
@Composable
fun VehicleTownArtCanvas(
    art: VehicleArtKind,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawPictureBookGroundShadow(w * 0.50f, h * 0.89f, w * 0.72f, h * 0.09f, alpha = 0.17f)

        fun drawWheel(cx: Float, cy: Float, r: Float) {
            drawClaySphere(Offset(cx, cy), r, Color(0xFF343A40))
            drawCircle(Color(0xFFFFFDF8), radius = r * 0.44f, center = Offset(cx, cy))
        }

        when (art) {
            VehicleArtKind.CAR -> {
                val red = Color(0xFFEF5B5B)
                drawClayRoundBlock(Offset(w * 0.24f, h * 0.28f), Size(w * 0.48f, h * 0.26f), red, cornerRadius = w * 0.11f)
                drawClayRoundBlock(Offset(w * 0.12f, h * 0.46f), Size(w * 0.76f, h * 0.26f), red, cornerRadius = w * 0.10f)
                drawRoundRect(Color(0xFFD8F3FF), Offset(w * 0.29f, h * 0.33f), Size(w * 0.18f, h * 0.15f), CornerRadius(8f, 8f))
                drawRoundRect(Color(0xFFD8F3FF), Offset(w * 0.51f, h * 0.33f), Size(w * 0.17f, h * 0.15f), CornerRadius(8f, 8f))
                drawClaySphere(Offset(w * 0.84f, h * 0.57f), w * 0.045f, StarGold)
                drawWheel(w * 0.30f, h * 0.73f, w * 0.115f)
                drawWheel(w * 0.70f, h * 0.73f, w * 0.115f)
            }

            VehicleArtKind.SCHOOL_BUS -> {
                val busYellow = Color(0xFFFFCA3A)
                drawClayRoundBlock(Offset(w * 0.10f, h * 0.26f), Size(w * 0.80f, h * 0.46f), busYellow, cornerRadius = w * 0.09f)
                drawRoundRect(Color(0xFF3D405B), Offset(w * 0.12f, h * 0.55f), Size(w * 0.76f, h * 0.055f), CornerRadius(4f, 4f))
                for (wx in listOf(0.17f, 0.36f, 0.55f, 0.72f)) {
                    drawRoundRect(Color(0xFFD8F3FF), Offset(w * wx, h * 0.33f), Size(w * 0.13f, h * 0.16f), CornerRadius(6f, 6f))
                }
                drawWheel(w * 0.28f, h * 0.74f, w * 0.115f)
                drawWheel(w * 0.72f, h * 0.74f, w * 0.115f)
            }

            VehicleArtKind.BICYCLE -> {
                val frame = Color(0xFF2EC4B6)
                val sw = (w * 0.045f).coerceAtLeast(1.8f)
                drawCircle(Color(0xFF343A40), radius = w * 0.17f, center = Offset(w * 0.26f, h * 0.66f), style = Stroke(sw))
                drawCircle(Color(0xFF343A40), radius = w * 0.17f, center = Offset(w * 0.74f, h * 0.66f), style = Stroke(sw))
                drawLine(frame, Offset(w * 0.26f, h * 0.66f), Offset(w * 0.48f, h * 0.66f), sw, StrokeCap.Round)
                drawLine(frame, Offset(w * 0.48f, h * 0.66f), Offset(w * 0.38f, h * 0.42f), sw, StrokeCap.Round)
                drawLine(frame, Offset(w * 0.26f, h * 0.66f), Offset(w * 0.38f, h * 0.42f), sw, StrokeCap.Round)
                drawLine(frame, Offset(w * 0.38f, h * 0.42f), Offset(w * 0.66f, h * 0.42f), sw, StrokeCap.Round)
                drawLine(frame, Offset(w * 0.74f, h * 0.66f), Offset(w * 0.64f, h * 0.32f), sw, StrokeCap.Round)
                drawRoundRect(Color(0xFF8D5B38), Offset(w * 0.30f, h * 0.36f), Size(w * 0.16f, h * 0.06f), CornerRadius(6f, 6f))
                drawLine(Color(0xFF8D5B38), Offset(w * 0.58f, h * 0.30f), Offset(w * 0.70f, h * 0.30f), sw, StrokeCap.Round)
            }

            VehicleArtKind.BULLET_TRAIN -> {
                drawRoundRect(Color(0xFF7D8597), Offset(w * 0.08f, h * 0.75f), Size(w * 0.84f, h * 0.06f), CornerRadius(4f, 4f))
                val body = Path().apply {
                    moveTo(w * 0.10f, h * 0.36f)
                    lineTo(w * 0.64f, h * 0.36f)
                    quadraticTo(w * 0.90f, h * 0.44f, w * 0.90f, h * 0.68f)
                    lineTo(w * 0.10f, h * 0.68f)
                    close()
                }
                drawPath(body, Color(0xFFFFFDF9))
                drawRoundRect(Color(0xFF219EBC), Offset(w * 0.10f, h * 0.56f), Size(w * 0.76f, h * 0.06f), CornerRadius(4f, 4f))
                drawRoundRect(Color(0xFF3D405B), Offset(w * 0.62f, h * 0.41f), Size(w * 0.18f, h * 0.11f), CornerRadius(8f, 8f))
                drawRoundRect(Color(0xFFD8F3FF), Offset(w * 0.20f, h * 0.42f), Size(w * 0.14f, h * 0.10f), CornerRadius(5f, 5f))
                drawRoundRect(Color(0xFFD8F3FF), Offset(w * 0.40f, h * 0.42f), Size(w * 0.14f, h * 0.10f), CornerRadius(5f, 5f))
            }

            VehicleArtKind.DELIVERY_TRUCK -> {
                drawClayRoundBlock(Offset(w * 0.10f, h * 0.26f), Size(w * 0.50f, h * 0.44f), Color(0xFF4CC9F0), cornerRadius = w * 0.07f)
                drawClayRoundBlock(Offset(w * 0.58f, h * 0.36f), Size(w * 0.30f, h * 0.34f), Color(0xFFFF9F1C), cornerRadius = w * 0.08f)
                drawRoundRect(Color(0xFFD8F3FF), Offset(w * 0.66f, h * 0.41f), Size(w * 0.17f, h * 0.14f), CornerRadius(6f, 6f))
                drawWheel(w * 0.26f, h * 0.74f, w * 0.11f)
                drawWheel(w * 0.72f, h * 0.74f, w * 0.11f)
            }

            VehicleArtKind.AIRPLANE -> {
                val wingColor = Color(0xFF38A3D1)
                val topWing = Path().apply {
                    moveTo(w * 0.42f, h * 0.44f); lineTo(w * 0.32f, h * 0.18f); lineTo(w * 0.52f, h * 0.44f); close()
                }
                val botWing = Path().apply {
                    moveTo(w * 0.40f, h * 0.56f); lineTo(w * 0.30f, h * 0.82f); lineTo(w * 0.56f, h * 0.56f); close()
                }
                val tailFin = Path().apply {
                    moveTo(w * 0.14f, h * 0.46f); lineTo(w * 0.08f, h * 0.26f); lineTo(w * 0.28f, h * 0.46f); close()
                }
                drawPath(topWing, wingColor)
                drawPath(tailFin, Color(0xFFEF5B5B))
                drawClayOval(Offset(w * 0.12f, h * 0.38f), Size(w * 0.76f, h * 0.26f), Color(0xFFFFFDF9))
                drawPath(botWing, wingColor)
                drawRoundRect(Color(0xFFD8F3FF), Offset(w * 0.68f, h * 0.43f), Size(w * 0.14f, h * 0.10f), CornerRadius(8f, 8f))
                for (wx in listOf(0.34f, 0.46f, 0.58f)) {
                    drawCircle(Color(0xFFD8F3FF), radius = w * 0.032f, center = Offset(w * wx, h * 0.50f))
                }
            }

            VehicleArtKind.HELICOPTER -> {
                val sw = (w * 0.038f).coerceAtLeast(1.5f)
                drawLine(Color(0xFF343A40), Offset(w * 0.18f, h * 0.20f), Offset(w * 0.86f, h * 0.20f), sw, StrokeCap.Round)
                drawLine(Color(0xFF343A40), Offset(w * 0.54f, h * 0.20f), Offset(w * 0.54f, h * 0.32f), sw, StrokeCap.Round)
                drawRoundRect(Color(0xFFFF7A59), Offset(w * 0.12f, h * 0.48f), Size(w * 0.28f, h * 0.08f), CornerRadius(6f, 6f))
                drawClaySphere(Offset(w * 0.12f, h * 0.52f), w * 0.065f, Color(0xFFFFCA3A))
                drawClayOval(Offset(w * 0.32f, h * 0.32f), Size(w * 0.52f, h * 0.38f), Color(0xFFFF7A59))
                drawClayOval(Offset(w * 0.54f, h * 0.37f), Size(w * 0.25f, h * 0.22f), Color(0xFFD8F3FF))
                drawLine(Color(0xFF495057), Offset(w * 0.34f, h * 0.78f), Offset(w * 0.80f, h * 0.78f), sw, StrokeCap.Round)
                drawLine(Color(0xFF495057), Offset(w * 0.46f, h * 0.68f), Offset(w * 0.46f, h * 0.78f), sw * 0.8f)
                drawLine(Color(0xFF495057), Offset(w * 0.68f, h * 0.68f), Offset(w * 0.68f, h * 0.78f), sw * 0.8f)
            }

            VehicleArtKind.SAILBOAT -> {
                drawLine(Color(0xFF8D5B38), Offset(w * 0.48f, h * 0.14f), Offset(w * 0.48f, h * 0.62f), (w * 0.036f).coerceAtLeast(1.4f))
                val leftSail = Path().apply {
                    moveTo(w * 0.45f, h * 0.16f); lineTo(w * 0.18f, h * 0.56f); lineTo(w * 0.45f, h * 0.56f); close()
                }
                val rightSail = Path().apply {
                    moveTo(w * 0.51f, h * 0.22f); lineTo(w * 0.80f, h * 0.56f); lineTo(w * 0.51f, h * 0.56f); close()
                }
                drawPath(leftSail, Color(0xFFFFFDF9))
                drawPath(rightSail, Color(0xFFFF9F1C))
                val hull = Path().apply {
                    moveTo(w * 0.14f, h * 0.60f); lineTo(w * 0.86f, h * 0.60f); lineTo(w * 0.72f, h * 0.78f); lineTo(w * 0.28f, h * 0.78f); close()
                }
                drawPath(hull, Color(0xFFD64550))
                drawRoundRect(Color(0xFF4CC9F0), Offset(w * 0.12f, h * 0.76f), Size(w * 0.76f, h * 0.08f), CornerRadius(10f, 10f))
            }

            VehicleArtKind.STEAM_SHIP -> {
                drawClaySphere(Offset(w * 0.36f, h * 0.15f), w * 0.055f, Color(0xFFE9ECEF))
                drawClayRoundBlock(Offset(w * 0.38f, h * 0.22f), Size(w * 0.12f, h * 0.18f), Color(0xFFE63946), cornerRadius = w * 0.03f)
                drawClayRoundBlock(Offset(w * 0.26f, h * 0.36f), Size(w * 0.48f, h * 0.20f), Color(0xFFFFFDF8), cornerRadius = w * 0.05f)
                val hull = Path().apply {
                    moveTo(w * 0.10f, h * 0.52f); lineTo(w * 0.90f, h * 0.52f); lineTo(w * 0.78f, h * 0.76f); lineTo(w * 0.20f, h * 0.76f); close()
                }
                drawPath(hull, Color(0xFF1D3557))
                for (px in listOf(0.34f, 0.50f, 0.66f)) {
                    drawCircle(StarGold, radius = w * 0.035f, center = Offset(w * px, h * 0.62f))
                }
                drawRoundRect(Color(0xFF4CC9F0), Offset(w * 0.12f, h * 0.75f), Size(w * 0.76f, h * 0.08f), CornerRadius(10f, 10f))
            }

            VehicleArtKind.SUBMARINE -> {
                val subYellow = Color(0xFFFFCA3A)
                val sw = (w * 0.042f).coerceAtLeast(1.6f)
                drawLine(subYellow, Offset(w * 0.52f, h * 0.18f), Offset(w * 0.52f, h * 0.34f), sw, StrokeCap.Round)
                drawLine(subYellow, Offset(w * 0.52f, h * 0.18f), Offset(w * 0.62f, h * 0.18f), sw, StrokeCap.Round)
                drawClayRoundBlock(Offset(w * 0.40f, h * 0.28f), Size(w * 0.24f, h * 0.16f), subYellow, cornerRadius = w * 0.06f)
                drawClayOval(Offset(w * 0.14f, h * 0.38f), Size(w * 0.72f, h * 0.36f), subYellow)
                for (wx in listOf(0.34f, 0.52f, 0.70f)) {
                    drawClaySphere(Offset(w * wx, h * 0.56f), w * 0.068f, Color(0xFF4CC9F0))
                }
                drawClayOval(Offset(w * 0.08f, h * 0.46f), Size(w * 0.08f, h * 0.20f), Color(0xFFE85D04))
            }

            VehicleArtKind.ROCKET -> {
                val flame = Path().apply {
                    moveTo(w * 0.40f, h * 0.72f); lineTo(w * 0.50f, h * 0.90f); lineTo(w * 0.60f, h * 0.72f); close()
                }
                drawPath(flame, Color(0xFFFF9F1C))
                val leftFin = Path().apply {
                    moveTo(w * 0.34f, h * 0.54f); lineTo(w * 0.18f, h * 0.76f); lineTo(w * 0.36f, h * 0.72f); close()
                }
                val rightFin = Path().apply {
                    moveTo(w * 0.66f, h * 0.54f); lineTo(w * 0.82f, h * 0.76f); lineTo(w * 0.64f, h * 0.72f); close()
                }
                drawPath(leftFin, Color(0xFFE63946))
                drawPath(rightFin, Color(0xFFE63946))
                drawClayOval(Offset(w * 0.32f, h * 0.16f), Size(w * 0.36f, h * 0.60f), Color(0xFFFFFDF9))
                val nose = Path().apply {
                    moveTo(w * 0.50f, h * 0.10f); lineTo(w * 0.35f, h * 0.30f); lineTo(w * 0.65f, h * 0.30f); close()
                }
                drawPath(nose, Color(0xFFE63946))
                drawClaySphere(Offset(w * 0.50f, h * 0.46f), w * 0.095f, Color(0xFF4CC9F0))
            }

            VehicleArtKind.FIRE_TRUCK -> {
                drawRoundRect(Color(0xFFFFFDF8), Offset(w * 0.14f, h * 0.21f), Size(w * 0.46f, h * 0.09f), CornerRadius(6f, 6f))
                drawClaySphere(Offset(w * 0.70f, h * 0.24f), w * 0.06f, Color(0xFF38B6FF))
                drawClayRoundBlock(Offset(w * 0.10f, h * 0.32f), Size(w * 0.50f, h * 0.40f), Color(0xFFE63946), cornerRadius = w * 0.07f)
                drawClayRoundBlock(Offset(w * 0.56f, h * 0.30f), Size(w * 0.33f, h * 0.42f), Color(0xFFF2545B), cornerRadius = w * 0.08f)
                drawRoundRect(StarGold, Offset(w * 0.12f, h * 0.54f), Size(w * 0.75f, h * 0.06f), CornerRadius(4f, 4f))
                drawRoundRect(Color(0xFFD8F3FF), Offset(w * 0.64f, h * 0.37f), Size(w * 0.19f, h * 0.15f), CornerRadius(6f, 6f))
                drawWheel(w * 0.28f, h * 0.74f, w * 0.115f)
                drawWheel(w * 0.70f, h * 0.74f, w * 0.115f)
            }

            VehicleArtKind.AMBULANCE -> {
                drawClaySphere(Offset(w * 0.66f, h * 0.24f), w * 0.058f, Color(0xFFE63946))
                drawClayRoundBlock(Offset(w * 0.10f, h * 0.30f), Size(w * 0.78f, h * 0.42f), Color(0xFFFFFDF9), cornerRadius = w * 0.09f)
                drawRoundRect(Color(0xFFE63946), Offset(w * 0.12f, h * 0.57f), Size(w * 0.74f, h * 0.055f), CornerRadius(4f, 4f))
                // 红十字医疗标志
                drawRoundRect(Color(0xFFE63946), Offset(w * 0.31f, h * 0.36f), Size(w * 0.07f, h * 0.19f), CornerRadius(3f, 3f))
                drawRoundRect(Color(0xFFE63946), Offset(w * 0.25f, h * 0.42f), Size(w * 0.19f, h * 0.07f), CornerRadius(3f, 3f))
                drawRoundRect(Color(0xFFD8F3FF), Offset(w * 0.62f, h * 0.36f), Size(w * 0.20f, h * 0.15f), CornerRadius(6f, 6f))
                drawWheel(w * 0.28f, h * 0.74f, w * 0.115f)
                drawWheel(w * 0.70f, h * 0.74f, w * 0.115f)
            }

            VehicleArtKind.POLICE_CAR -> {
                drawClaySphere(Offset(w * 0.46f, h * 0.23f), w * 0.05f, Color(0xFF38B6FF))
                drawClaySphere(Offset(w * 0.54f, h * 0.23f), w * 0.05f, Color(0xFFE63946))
                drawClayRoundBlock(Offset(w * 0.24f, h * 0.28f), Size(w * 0.50f, h * 0.24f), Color(0xFFFFFDF9), cornerRadius = w * 0.10f)
                drawClayRoundBlock(Offset(w * 0.12f, h * 0.46f), Size(w * 0.76f, h * 0.26f), Color(0xFF1D3557), cornerRadius = w * 0.10f)
                drawClayRoundBlock(Offset(w * 0.36f, h * 0.46f), Size(w * 0.28f, h * 0.24f), Color(0xFFFFFDF9), cornerRadius = w * 0.04f)
                drawCircle(StarGold, radius = w * 0.045f, center = Offset(w * 0.50f, h * 0.58f))
                drawWheel(w * 0.30f, h * 0.74f, w * 0.115f)
                drawWheel(w * 0.70f, h * 0.74f, w * 0.115f)
            }

            VehicleArtKind.SWEEPER_TRUCK -> {
                drawClayRoundBlock(Offset(w * 0.12f, h * 0.30f), Size(w * 0.48f, h * 0.40f), Color(0xFF52B788), cornerRadius = w * 0.08f)
                drawClayRoundBlock(Offset(w * 0.56f, h * 0.36f), Size(w * 0.28f, h * 0.34f), Color(0xFFFFFDF9), cornerRadius = w * 0.07f)
                drawRoundRect(Color(0xFFD8F3FF), Offset(w * 0.64f, h * 0.41f), Size(w * 0.16f, h * 0.13f), CornerRadius(5f, 5f))
                // 前方旋转清扫圆刷
                drawClayOval(Offset(w * 0.74f, h * 0.68f), Size(w * 0.18f, h * 0.12f), Color(0xFF4CC9F0))
                drawWheel(w * 0.28f, h * 0.74f, w * 0.11f)
                drawWheel(w * 0.66f, h * 0.74f, w * 0.11f)
            }

            VehicleArtKind.EXCAVATOR -> {
                val catYellow = Color(0xFFFFB703)
                val arm = (w * 0.075f).coerceAtLeast(2.4f)
                drawLine(catYellow, Offset(w * 0.52f, h * 0.44f), Offset(w * 0.74f, h * 0.22f), arm, StrokeCap.Round)
                drawLine(catYellow, Offset(w * 0.74f, h * 0.22f), Offset(w * 0.86f, h * 0.48f), arm, StrokeCap.Round)
                val bucket = Path().apply {
                    moveTo(w * 0.82f, h * 0.46f); lineTo(w * 0.94f, h * 0.56f); lineTo(w * 0.80f, h * 0.64f); close()
                }
                drawPath(bucket, Color(0xFF495057))
                drawClayRoundBlock(Offset(w * 0.16f, h * 0.34f), Size(w * 0.42f, h * 0.32f), catYellow, cornerRadius = w * 0.08f)
                drawRoundRect(Color(0xFFD8F3FF), Offset(w * 0.36f, h * 0.39f), Size(w * 0.16f, h * 0.15f), CornerRadius(6f, 6f))
                drawClayRoundBlock(Offset(w * 0.14f, h * 0.66f), Size(w * 0.50f, h * 0.16f), Color(0xFF343A40), cornerRadius = w * 0.08f)
            }

            VehicleArtKind.DUMP_TRUCK -> {
                rotate(-14f, pivot = Offset(w * 0.22f, h * 0.62f)) {
                    drawClayRoundBlock(Offset(w * 0.12f, h * 0.30f), Size(w * 0.46f, h * 0.30f), Color(0xFFFF9F1C), cornerRadius = w * 0.06f)
                }
                drawClayRoundBlock(Offset(w * 0.58f, h * 0.36f), Size(w * 0.28f, h * 0.34f), Color(0xFFFFCA3A), cornerRadius = w * 0.08f)
                drawRoundRect(Color(0xFFD8F3FF), Offset(w * 0.66f, h * 0.41f), Size(w * 0.16f, h * 0.14f), CornerRadius(6f, 6f))
                drawWheel(w * 0.28f, h * 0.74f, w * 0.115f)
                drawWheel(w * 0.72f, h * 0.74f, w * 0.115f)
            }

            VehicleArtKind.CRANE_TRUCK -> {
                val sw = (w * 0.06f).coerceAtLeast(2.2f)
                drawLine(Color(0xFFFF9F1C), Offset(w * 0.32f, h * 0.52f), Offset(w * 0.78f, h * 0.16f), sw, StrokeCap.Round)
                drawLine(Color(0xFF495057), Offset(w * 0.78f, h * 0.16f), Offset(w * 0.78f, h * 0.42f), (w * 0.025f).coerceAtLeast(1.2f))
                drawArc(
                    color = Color(0xFF343A40),
                    startAngle = 0f,
                    sweepAngle = 220f,
                    useCenter = false,
                    topLeft = Offset(w * 0.73f, h * 0.42f),
                    size = Size(w * 0.10f, h * 0.10f),
                    style = Stroke(width = (w * 0.03f).coerceAtLeast(1.3f), cap = StrokeCap.Round)
                )
                drawClayRoundBlock(Offset(w * 0.12f, h * 0.48f), Size(w * 0.50f, h * 0.22f), Color(0xFFFFCA3A), cornerRadius = w * 0.07f)
                drawClayRoundBlock(Offset(w * 0.54f, h * 0.38f), Size(w * 0.26f, h * 0.32f), Color(0xFFFF9F1C), cornerRadius = w * 0.07f)
                drawWheel(w * 0.26f, h * 0.74f, w * 0.11f)
                drawWheel(w * 0.66f, h * 0.74f, w * 0.11f)
            }

            VehicleArtKind.ROAD_ROLLER -> {
                drawClayRoundBlock(Offset(w * 0.16f, h * 0.30f), Size(w * 0.40f, h * 0.40f), Color(0xFFFFB703), cornerRadius = w * 0.08f)
                drawRoundRect(Color(0xFFD8F3FF), Offset(w * 0.24f, h * 0.36f), Size(w * 0.22f, h * 0.16f), CornerRadius(6f, 6f))
                drawWheel(w * 0.28f, h * 0.73f, w * 0.125f)
                // 前方大铁压路滚筒
                drawClaySphere(Offset(w * 0.72f, h * 0.66f), w * 0.18f, Color(0xFF6C757D))
                drawCircle(Color(0xFFADB5BD), radius = w * 0.07f, center = Offset(w * 0.72f, h * 0.66f))
            }

            VehicleArtKind.MIXER_TRUCK -> {
                rotate(-12f, pivot = Offset(w * 0.34f, h * 0.48f)) {
                    drawClayOval(Offset(w * 0.12f, h * 0.28f), Size(w * 0.46f, h * 0.34f), Color(0xFF4CC9F0))
                }
                drawClayRoundBlock(Offset(w * 0.58f, h * 0.38f), Size(w * 0.28f, h * 0.32f), Color(0xFFFF9F1C), cornerRadius = w * 0.07f)
                drawRoundRect(Color(0xFFD8F3FF), Offset(w * 0.66f, h * 0.43f), Size(w * 0.15f, h * 0.13f), CornerRadius(5f, 5f))
                drawWheel(w * 0.28f, h * 0.74f, w * 0.11f)
                drawWheel(w * 0.72f, h * 0.74f, w * 0.11f)
            }

            VehicleArtKind.LIGHT_RED_STOP,
            VehicleArtKind.LIGHT_YELLOW_WAIT,
            VehicleArtKind.LIGHT_GREEN_GO -> {
                drawRoundRect(Color(0xFF495057), Offset(w * 0.46f, h * 0.72f), Size(w * 0.08f, h * 0.18f), CornerRadius(4f, 4f))
                drawClayRoundBlock(Offset(w * 0.30f, h * 0.12f), Size(w * 0.40f, h * 0.64f), Color(0xFF2B2D42), cornerRadius = w * 0.12f)
                val redOn = art == VehicleArtKind.LIGHT_RED_STOP
                val yelOn = art == VehicleArtKind.LIGHT_YELLOW_WAIT
                val grnOn = art == VehicleArtKind.LIGHT_GREEN_GO
                drawClaySphere(Offset(w * 0.50f, h * 0.25f), w * 0.095f, if (redOn) Color(0xFFFF4D4D) else Color(0xFF593232))
                drawClaySphere(Offset(w * 0.50f, h * 0.44f), w * 0.095f, if (yelOn) Color(0xFFFFD13B) else Color(0xFF5C522C))
                drawClaySphere(Offset(w * 0.50f, h * 0.63f), w * 0.095f, if (grnOn) Color(0xFF38D368) else Color(0xFF2A4D36))
            }

            VehicleArtKind.ZEBRA_CROSSWALK -> {
                drawClayRoundBlock(Offset(w * 0.12f, h * 0.24f), Size(w * 0.76f, h * 0.56f), Color(0xFF495057), cornerRadius = w * 0.10f)
                for (sy in listOf(0.30f, 0.43f, 0.56f, 0.69f)) {
                    drawRoundRect(Color(0xFFFFFDF9), Offset(w * 0.22f, h * sy), Size(w * 0.56f, h * 0.075f), CornerRadius(4f, 4f))
                }
            }

            VehicleArtKind.SAFETY_HELMET -> {
                drawArc(
                    brush = Brush.verticalGradient(listOf(Color(0xFF4CC9F0), Color(0xFF219EBC))),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(w * 0.16f, h * 0.20f),
                    size = Size(w * 0.68f, h * 0.56f)
                )
                drawRoundRect(StarGold, Offset(w * 0.14f, h * 0.46f), Size(w * 0.72f, h * 0.08f), CornerRadius(8f, 8f))
                drawArc(
                    color = OutlineWarm,
                    startAngle = 10f,
                    sweepAngle = 160f,
                    useCenter = false,
                    topLeft = Offset(w * 0.30f, h * 0.46f),
                    size = Size(w * 0.40f, h * 0.34f),
                    style = Stroke(width = (w * 0.035f).coerceAtLeast(1.4f), cap = StrokeCap.Round)
                )
            }

            VehicleArtKind.SCENE_SKY_CLOUDS -> {
                drawClayRoundBlock(Offset(w * 0.12f, h * 0.20f), Size(w * 0.76f, h * 0.60f), Color(0xFF72CEF7), cornerRadius = w * 0.14f)
                drawClaySphere(Offset(w * 0.36f, h * 0.52f), w * 0.13f, Color.White)
                drawClaySphere(Offset(w * 0.50f, h * 0.48f), w * 0.16f, Color.White)
                drawClaySphere(Offset(w * 0.64f, h * 0.53f), w * 0.12f, Color.White)
            }

            VehicleArtKind.SCENE_BLUE_SEA -> {
                drawClayRoundBlock(Offset(w * 0.12f, h * 0.32f), Size(w * 0.76f, h * 0.48f), Color(0xFF1D7EB8), cornerRadius = w * 0.14f)
                drawClayOval(Offset(w * 0.18f, h * 0.44f), Size(w * 0.30f, h * 0.12f), Color(0xFF90E0EF))
                drawClayOval(Offset(w * 0.52f, h * 0.56f), Size(w * 0.30f, h * 0.12f), Color(0xFFCAF0F8))
            }

            VehicleArtKind.SCENE_ASPHALT_ROAD -> {
                drawClayRoundBlock(Offset(w * 0.12f, h * 0.32f), Size(w * 0.76f, h * 0.44f), Color(0xFF495057), cornerRadius = w * 0.12f)
                for (dx in listOf(0.20f, 0.44f, 0.68f)) {
                    drawRoundRect(Color(0xFFFFFDF9), Offset(w * dx, h * 0.51f), Size(w * 0.14f, h * 0.06f), CornerRadius(4f, 4f))
                }
            }

            VehicleArtKind.SCENE_OUTER_SPACE -> {
                drawClayRoundBlock(Offset(w * 0.12f, h * 0.18f), Size(w * 0.76f, h * 0.64f), Color(0xFF1D2440), cornerRadius = w * 0.14f)
                drawClaySphere(Offset(w * 0.54f, h * 0.50f), w * 0.16f, Color(0xFFFF9F1C))
                drawOval(StarGold, Offset(w * 0.30f, h * 0.45f), Size(w * 0.48f, h * 0.12f), style = Stroke((w * 0.03f).coerceAtLeast(1.3f)))
                drawCircle(StarGold, radius = w * 0.035f, center = Offset(w * 0.28f, h * 0.32f))
                drawCircle(Color.White, radius = w * 0.026f, center = Offset(w * 0.72f, h * 0.28f))
            }
        }
    }
}

internal fun buildVehicleTownRounds(
    mode: VehicleLessonMode,
    seed: Int = 0,
    isQuickReview: Boolean = false,
    isCapstone: Boolean = false
): List<VehicleRoundSpec> {
    val rng = Random(seed xor (mode.ordinal * 63949))

    fun opt(art: VehicleArtKind) = VehicleCardOption(
        id = art.name.lowercase(),
        art = art
    )

    fun trio(target: VehicleArtKind, d1: VehicleArtKind, d2: VehicleArtKind): List<VehicleCardOption> =
        listOf(opt(target), opt(d1), opt(d2)).shuffled(rng)

    val (guided, quizPool) = when (mode) {
        VehicleLessonMode.EVERYDAY_WHEELS -> {
            val g = VehicleRoundSpec(
                id = "road_g1",
                isGuided = true,
                badgeArt = VehicleArtKind.SCHOOL_BUS,
                promptTitle = LocalizedText("跟着选：找出接小朋友的黄色大巴士", "Follow: Pick the Yellow Bus"),
                spokenPrompt = LocalizedText("跟着小箭头，找出有许多车窗、接送小朋友的黄色大巴士吧！", "Follow the arrow and pick the big yellow bus with lots of windows!"),
                gentleRetry = LocalizedText("找一找长长的、黄颜色的大巴士哦！", "Look for the long yellow school bus!"),
                options = listOf(opt(VehicleArtKind.SCHOOL_BUS), opt(VehicleArtKind.BICYCLE)).shuffled(rng),
                correctId = VehicleArtKind.SCHOOL_BUS.name.lowercase()
            )
            val pool = listOf(
                VehicleRoundSpec(
                    id = "road_q1",
                    isGuided = false,
                    badgeArt = VehicleArtKind.CAR,
                    promptTitle = LocalizedText("滴滴叭叭，哪辆是红色小轿车？", "Beep beep! Which one is Little Car?"),
                    spokenPrompt = LocalizedText("爸爸妈妈开车带宝宝出门，哪一辆是四个轮子的红色小轿车？", "Beep beep! Which four-wheeled vehicle is the little red car?"),
                    gentleRetry = LocalizedText("看看哪一辆是矮矮圆圆的红色小轿车呀？", "Pick the cute little red car!"),
                    options = trio(VehicleArtKind.CAR, VehicleArtKind.BICYCLE, VehicleArtKind.BULLET_TRAIN),
                    correctId = VehicleArtKind.CAR.name.lowercase()
                ),
                VehicleRoundSpec(
                    id = "road_q2",
                    isGuided = false,
                    badgeArt = VehicleArtKind.BICYCLE,
                    promptTitle = LocalizedText("叮铃铃！哪辆是两个轮子的小自行车？", "Ring ring! Which is the Bicycle?"),
                    spokenPrompt = LocalizedText("叮铃铃，用脚蹬着骑、只有前后两个轮子的是哪辆小自行车？", "Ring ring! Which one has two wheels and pedals you push with your feet?"),
                    gentleRetry = LocalizedText("小自行车没有车厢，只有两个大圆轮子哦！", "The bicycle has two wheels and handlebars!"),
                    options = trio(VehicleArtKind.BICYCLE, VehicleArtKind.SCHOOL_BUS, VehicleArtKind.DELIVERY_TRUCK),
                    correctId = VehicleArtKind.BICYCLE.name.lowercase()
                ),
                VehicleRoundSpec(
                    id = "road_q3",
                    isGuided = false,
                    badgeArt = VehicleArtKind.BULLET_TRAIN,
                    promptTitle = LocalizedText("嗖——铁轨上飞驰的是哪列高铁动车？", "Whoosh! Which is the Bullet Train?"),
                    spokenPrompt = LocalizedText("在长长铁轨上飞快奔跑、车头尖尖的白色列车是哪一列？", "Which sleek white train zooms super fast along the railway tracks?"),
                    gentleRetry = LocalizedText("高铁动车穿着白衣裳、长着尖尖流线型车头哦！", "Find the white streamlined bullet train!"),
                    options = trio(VehicleArtKind.BULLET_TRAIN, VehicleArtKind.CAR, VehicleArtKind.BICYCLE),
                    correctId = VehicleArtKind.BULLET_TRAIN.name.lowercase()
                ),
                VehicleRoundSpec(
                    id = "road_q4",
                    isGuided = false,
                    badgeArt = VehicleArtKind.DELIVERY_TRUCK,
                    promptTitle = LocalizedText("背着方方大货箱运货物的是哪辆卡车？", "Which truck carries a big cargo box?"),
                    spokenPrompt = LocalizedText("要把满满一箱水果运到超市，哪一辆是背着大货箱的运货卡车？", "Which big truck carries a tall blue cargo box on its back?"),
                    gentleRetry = LocalizedText("运货卡车后面背着一个方方正正的蓝色大货箱哦！", "Look for the truck carrying a big blue cargo box!"),
                    options = trio(VehicleArtKind.DELIVERY_TRUCK, VehicleArtKind.BICYCLE, VehicleArtKind.CAR),
                    correctId = VehicleArtKind.DELIVERY_TRUCK.name.lowercase()
                )
            )
            g to pool
        }

        VehicleLessonMode.LAND_SEA_AIR -> {
            val g = VehicleRoundSpec(
                id = "lsa_g1",
                isGuided = true,
                badgeArt = VehicleArtKind.SCENE_SKY_CLOUDS,
                promptTitle = LocalizedText("跟着选：谁张开大翅膀在蓝天飞翔？", "Follow: What flies high in the sky?"),
                spokenPrompt = LocalizedText("看朵朵白云的蓝天！跟着小箭头，选出张开翅膀飞翔的大飞机吧！", "Look at the blue sky! Follow the arrow to pick the flying Airplane!"),
                gentleRetry = LocalizedText("大飞机长着两只大翅膀，能在蓝天白云间飞翔哦！", "Airplane spreads its big wings to fly in the sky!"),
                options = listOf(opt(VehicleArtKind.AIRPLANE), opt(VehicleArtKind.CAR)).shuffled(rng),
                correctId = VehicleArtKind.AIRPLANE.name.lowercase()
            )
            val pool = listOf(
                VehicleRoundSpec(
                    id = "lsa_q1",
                    isGuided = false,
                    badgeArt = VehicleArtKind.SCENE_BLUE_SEA,
                    promptTitle = LocalizedText("浪花朵朵的海面上，谁挂着白帆航行？", "What sails across the ocean waves?"),
                    spokenPrompt = LocalizedText("蔚蓝的大海起风啦，哪一艘是挂着高高船帆在水面航行的小帆船？", "Breezy ocean waves! Which one raises tall sails to glide across the sea?"),
                    gentleRetry = LocalizedText("小帆船没有车轮，头顶挂着三角形船帆在水上走哦！", "Pick the sailboat with triangle sails on the water!"),
                    options = trio(VehicleArtKind.SAILBOAT, VehicleArtKind.SCHOOL_BUS, VehicleArtKind.CAR),
                    correctId = VehicleArtKind.SAILBOAT.name.lowercase()
                ),
                VehicleRoundSpec(
                    id = "lsa_q2",
                    isGuided = false,
                    badgeArt = VehicleArtKind.SCENE_SKY_CLOUDS,
                    promptTitle = LocalizedText("头顶螺旋桨呼呼转，谁能悬停在空中？", "What hovers in the sky with a rotor?"),
                    spokenPrompt = LocalizedText("不用跑道也能直直飞上天空，头顶竹蜻蜓螺旋桨的是哪架直升机？", "Which aircraft spins a big top rotor to hover right up into the sky?"),
                    gentleRetry = LocalizedText("找一找头顶有长长旋转桨叶的橙色直升机吧！", "Look for the helicopter with a spinning rotor on top!"),
                    options = trio(VehicleArtKind.HELICOPTER, VehicleArtKind.STEAM_SHIP, VehicleArtKind.BICYCLE),
                    correctId = VehicleArtKind.HELICOPTER.name.lowercase()
                ),
                VehicleRoundSpec(
                    id = "lsa_q3",
                    isGuided = false,
                    badgeArt = VehicleArtKind.SCENE_ASPHALT_ROAD,
                    promptTitle = LocalizedText("画着白虚线的宽马路上，谁在奔跑？", "What rolls along the city road?"),
                    spokenPrompt = LocalizedText("平坦的柏油大马路上，哪一辆车转着四个圆轮胎向前跑？", "On the wide city road, which vehicle rolls along on four round tires?"),
                    gentleRetry = LocalizedText("飞机在天上、帆船在水里，只有小轿车在马路上跑哦！", "Cars roll on the road with four rubber tires!"),
                    options = trio(VehicleArtKind.CAR, VehicleArtKind.SAILBOAT, VehicleArtKind.AIRPLANE),
                    correctId = VehicleArtKind.CAR.name.lowercase()
                ),
                VehicleRoundSpec(
                    id = "lsa_q4",
                    isGuided = false,
                    badgeArt = VehicleArtKind.SCENE_BLUE_SEA,
                    promptTitle = LocalizedText("呜——谁在辽阔大海上鸣笛远航？", "Whoo! What big ship cruises the sea?"),
                    spokenPrompt = LocalizedText("呜——冒着白烟、载着许多旅客跨越大海的是哪艘大轮船？", "Whoo whoo! Which big ship with a red chimney cruises across the ocean?"),
                    gentleRetry = LocalizedText("大轮船有高高的红烟囱和深蓝大船身哦！", "Find the big ocean ship with a red funnel!"),
                    options = trio(VehicleArtKind.STEAM_SHIP, VehicleArtKind.HELICOPTER, VehicleArtKind.DELIVERY_TRUCK),
                    correctId = VehicleArtKind.STEAM_SHIP.name.lowercase()
                )
            )
            g to pool
        }

        VehicleLessonMode.RESCUE_HERO_SQUAD -> {
            val g = VehicleRoundSpec(
                id = "res_g1",
                isGuided = true,
                badgeArt = VehicleArtKind.FIRE_TRUCK,
                promptTitle = LocalizedText("跟着选：着火啦，派红消防车去灭火！", "Follow: Send Fire Truck to put out fire!"),
                spokenPrompt = LocalizedText("小木屋冒烟着火啦！跟着小箭头，快派背着云梯的红色消防车去灭火吧！", "Smoke at the cabin! Follow the arrow to send the red Fire Truck!"),
                gentleRetry = LocalizedText("灭火要找红彤彤、背着白色云梯的消防车哦！", "Pick the bright red fire truck with a white ladder!"),
                options = listOf(opt(VehicleArtKind.FIRE_TRUCK), opt(VehicleArtKind.SCHOOL_BUS)).shuffled(rng),
                correctId = VehicleArtKind.FIRE_TRUCK.name.lowercase()
            )
            val pool = listOf(
                VehicleRoundSpec(
                    id = "res_q1",
                    isGuided = false,
                    badgeArt = VehicleArtKind.AMBULANCE,
                    promptTitle = LocalizedText("有人生病受伤了，快派哪辆车去医院？", "Someone is sick! Which vehicle helps?"),
                    spokenPrompt = LocalizedText("有人受伤需要医生帮忙，快派哪辆印着红十字的白色救护车出发？", "Someone needs a doctor! Dispatch the white ambulance with a red cross!"),
                    gentleRetry = LocalizedText("救护车穿着白衣裳，车身上有醒目的红十字标志哦！", "Look for the white ambulance marked with a red cross!"),
                    options = trio(VehicleArtKind.AMBULANCE, VehicleArtKind.DUMP_TRUCK, VehicleArtKind.CAR),
                    correctId = VehicleArtKind.AMBULANCE.name.lowercase()
                ),
                VehicleRoundSpec(
                    id = "res_q2",
                    isGuided = false,
                    badgeArt = VehicleArtKind.POLICE_CAR,
                    promptTitle = LocalizedText("守护城市街道安全，哪辆是巡逻警车？", "Which vehicle patrols to keep us safe?"),
                    spokenPrompt = LocalizedText("在街道上巡逻抓坏人、保护大家平安的是哪辆蓝白巡逻警车？", "Which blue-and-white vehicle flashes lights to patrol and keep town safe?"),
                    gentleRetry = LocalizedText("巡逻警车头顶有红蓝双色警灯，车门上有金徽章哦！", "Find the blue-and-white police car with a gold star badge!"),
                    options = trio(VehicleArtKind.POLICE_CAR, VehicleArtKind.SCHOOL_BUS, VehicleArtKind.SAILBOAT),
                    correctId = VehicleArtKind.POLICE_CAR.name.lowercase()
                ),
                VehicleRoundSpec(
                    id = "res_q3",
                    isGuided = false,
                    badgeArt = VehicleArtKind.SWEEPER_TRUCK,
                    promptTitle = LocalizedText("马路上落满树叶，派谁把街道扫干净？", "Fallen leaves on the road! Who cleans up?"),
                    spokenPrompt = LocalizedText("大风吹落了好多树叶，派哪辆带旋转圆刷的清扫车把马路扫干净？", "Leaves are everywhere! Send the green street sweeper with a spinning brush!"),
                    gentleRetry = LocalizedText("绿色清扫车车头下面装着蓝色旋转大圆刷哦！", "Pick the green sweeper truck with a round blue brush!"),
                    options = trio(VehicleArtKind.SWEEPER_TRUCK, VehicleArtKind.POLICE_CAR, VehicleArtKind.AIRPLANE),
                    correctId = VehicleArtKind.SWEEPER_TRUCK.name.lowercase()
                ),
                VehicleRoundSpec(
                    id = "res_q4",
                    isGuided = false,
                    badgeArt = VehicleArtKind.FIRE_TRUCK,
                    promptTitle = LocalizedText("高楼需要架云梯喷水救援，该派谁？", "Who brings a tall ladder and water hose?"),
                    spokenPrompt = LocalizedText("大树顶上需要架起长云梯救援，哪一辆是随时出动的红消防车？", "We need a tall ladder right away! Which rescue hero is the Fire Truck?"),
                    gentleRetry = LocalizedText("找一找亮红色车身、车顶架着白色长梯子的消防车吧！", "Pick the red fire truck carrying a white ladder!"),
                    options = trio(VehicleArtKind.FIRE_TRUCK, VehicleArtKind.AMBULANCE, VehicleArtKind.SWEEPER_TRUCK),
                    correctId = VehicleArtKind.FIRE_TRUCK.name.lowercase()
                )
            )
            g to pool
        }

        VehicleLessonMode.BUILDER_TRUCK_TEAM -> {
            val g = VehicleRoundSpec(
                id = "bld_g1",
                isGuided = true,
                badgeArt = VehicleArtKind.EXCAVATOR,
                promptTitle = LocalizedText("跟着选：谁伸出长机械臂和大铲斗挖土？", "Follow: Pick the digging Excavator!"),
                spokenPrompt = LocalizedText("工地要挖大土坑啦！跟着小箭头，选出挥动长机械臂的挖掘机吧！", "Time to dig! Follow the arrow and pick the yellow Excavator with a bucket arm!"),
                gentleRetry = LocalizedText("挖掘机脚踩黑履带，前面伸出弯弯的长手臂和大铲斗哦！", "Excavator has tracks and a long jointed digging arm!"),
                options = listOf(opt(VehicleArtKind.EXCAVATOR), opt(VehicleArtKind.CAR)).shuffled(rng),
                correctId = VehicleArtKind.EXCAVATOR.name.lowercase()
            )
            val pool = listOf(
                VehicleRoundSpec(
                    id = "bld_q1",
                    isGuided = false,
                    badgeArt = VehicleArtKind.DUMP_TRUCK,
                    promptTitle = LocalizedText("谁能把车斗翘起来，哗啦啦卸下沙石？", "Which truck tilts its bed to dump sand?"),
                    spokenPrompt = LocalizedText("要把挖出来的沙石运走倒出来，哪辆是能翘起大车斗的翻斗车？", "Which builder truck tilts its big orange bed up to dump rocks and sand?"),
                    gentleRetry = LocalizedText("翻斗车后面有一个斜斜翘起来的橙色大车斗哦！", "Look for the dump truck with its orange bed tilted up!"),
                    options = trio(VehicleArtKind.DUMP_TRUCK, VehicleArtKind.ROAD_ROLLER, VehicleArtKind.POLICE_CAR),
                    correctId = VehicleArtKind.DUMP_TRUCK.name.lowercase()
                ),
                VehicleRoundSpec(
                    id = "bld_q2",
                    isGuided = false,
                    badgeArt = VehicleArtKind.CRANE_TRUCK,
                    promptTitle = LocalizedText("要把重重的大横梁吊到高处，该找谁？", "Who lifts heavy beams high in the air?"),
                    spokenPrompt = LocalizedText("造大桥要把重重的钢梁吊上高空，哪辆是伸出高吊臂和大铁钩的大吊车？", "To lift a heavy bridge beam up high, pick the Crane Truck with a tall boom and hook!"),
                    gentleRetry = LocalizedText("大吊车伸出一根斜向天空的长吊臂，下面挂着弯铁钩哦！", "Find the crane truck with a tall boom and hanging hook!"),
                    options = trio(VehicleArtKind.CRANE_TRUCK, VehicleArtKind.MIXER_TRUCK, VehicleArtKind.BICYCLE),
                    correctId = VehicleArtKind.CRANE_TRUCK.name.lowercase()
                ),
                VehicleRoundSpec(
                    id = "bld_q3",
                    isGuided = false,
                    badgeArt = VehicleArtKind.ROAD_ROLLER,
                    promptTitle = LocalizedText("新铺的马路凹凸不平，派谁把它压平平？", "Who rolls a bumpy new road smooth?"),
                    spokenPrompt = LocalizedText("新修的马路还不平整，派哪辆推着大铁滚筒的压路机把路面压平？", "The new road is bumpy! Which machine pushes a heavy steel drum to roll it flat?"),
                    gentleRetry = LocalizedText("压路机车头前面装着一个又大又沉的灰色圆滚筒哦！", "Pick the road roller with a huge gray drum in front!"),
                    options = trio(VehicleArtKind.ROAD_ROLLER, VehicleArtKind.EXCAVATOR, VehicleArtKind.CRANE_TRUCK),
                    correctId = VehicleArtKind.ROAD_ROLLER.name.lowercase()
                ),
                VehicleRoundSpec(
                    id = "bld_q4",
                    isGuided = false,
                    badgeArt = VehicleArtKind.MIXER_TRUCK,
                    promptTitle = LocalizedText("谁背着咕噜噜转的大滚筒搅拌水泥？", "Who spins a big drum to mix cement?"),
                    spokenPrompt = LocalizedText("盖房子需要新鲜水泥，哪辆车背着蓝色大圆筒一路转着拌水泥？", "We need fresh cement! Which truck spins a round blue drum on its back?"),
                    gentleRetry = LocalizedText("搅拌车背上驮着一个斜斜的蓝色椭球大滚筒哦！", "Look for the mixer truck carrying a tilted blue drum!"),
                    options = trio(VehicleArtKind.MIXER_TRUCK, VehicleArtKind.DUMP_TRUCK, VehicleArtKind.ROAD_ROLLER),
                    correctId = VehicleArtKind.MIXER_TRUCK.name.lowercase()
                )
            )
            g to pool
        }

        VehicleLessonMode.TRAFFIC_LIGHT_SAFETY -> {
            val g = VehicleRoundSpec(
                id = "saf_g1",
                isGuided = true,
                badgeArt = VehicleArtKind.LIGHT_GREEN_GO,
                promptTitle = LocalizedText("跟着选：哪种颜色的信号灯亮了可以通行？", "Follow: Which traffic light means Go?"),
                spokenPrompt = LocalizedText("红灯停，绿灯行！跟着小箭头，找出亮起绿灯可以安全通行的信号灯吧！", "Red means stop, green means go! Follow the arrow to pick Green Light Go!"),
                gentleRetry = LocalizedText("最下面亮起翠绿色的信号灯代表安全通行哦！", "The bright green light at the bottom means safe to go!"),
                options = listOf(opt(VehicleArtKind.LIGHT_GREEN_GO), opt(VehicleArtKind.LIGHT_RED_STOP)).shuffled(rng),
                correctId = VehicleArtKind.LIGHT_GREEN_GO.name.lowercase()
            )
            val pool = listOf(
                VehicleRoundSpec(
                    id = "saf_q1",
                    isGuided = false,
                    badgeArt = VehicleArtKind.LIGHT_RED_STOP,
                    promptTitle = LocalizedText("看到哪盏信号灯亮起，必须马上停下来？", "Which light means Stop and wait?"),
                    spokenPrompt = LocalizedText("走到路口啦，看到哪一盏信号灯亮起时，车子和行人都要停下来？", "At the intersection, which glowing light tells cars and walkers to stop right away?"),
                    gentleRetry = LocalizedText("最上面亮起红彤彤的红灯，代表停一停不能走哦！", "The glowing red light on top means stop!"),
                    options = trio(VehicleArtKind.LIGHT_RED_STOP, VehicleArtKind.LIGHT_GREEN_GO, VehicleArtKind.LIGHT_YELLOW_WAIT),
                    correctId = VehicleArtKind.LIGHT_RED_STOP.name.lowercase()
                ),
                VehicleRoundSpec(
                    id = "saf_q2",
                    isGuided = false,
                    badgeArt = VehicleArtKind.ZEBRA_CROSSWALK,
                    promptTitle = LocalizedText("牵着妈妈的手过马路，应该走哪里最安全？", "Where should we walk across the street?"),
                    spokenPrompt = LocalizedText("绿灯亮了要过马路，我们应该踩着哪一条白色条纹通道安全走过去？", "Green light is on! Which striped road path keeps pedestrians safe while crossing?"),
                    gentleRetry = LocalizedText("过马路要走画着一条条白线的斑马线人行横道哦！", "Always cross on the white-striped zebra crosswalk!"),
                    options = trio(VehicleArtKind.ZEBRA_CROSSWALK, VehicleArtKind.SCENE_BLUE_SEA, VehicleArtKind.SCENE_OUTER_SPACE),
                    correctId = VehicleArtKind.ZEBRA_CROSSWALK.name.lowercase()
                ),
                VehicleRoundSpec(
                    id = "saf_q3",
                    isGuided = false,
                    badgeArt = VehicleArtKind.BICYCLE,
                    promptTitle = LocalizedText("骑小自行车出门，头上要戴好什么保护自己？", "What protects your head when riding a bike?"),
                    spokenPrompt = LocalizedText("骑小自行车去公园玩，小脑袋上要戴好哪件护具才安全？", "Before riding your bicycle, what should you wear on your head to stay safe?"),
                    gentleRetry = LocalizedText("骑车要戴好圆圆硬硬、带扣带的安全头盔哦！", "Wear the blue safety helmet with a chin strap!"),
                    options = trio(VehicleArtKind.SAFETY_HELMET, VehicleArtKind.SAILBOAT, VehicleArtKind.LIGHT_RED_STOP),
                    correctId = VehicleArtKind.SAFETY_HELMET.name.lowercase()
                ),
                VehicleRoundSpec(
                    id = "saf_q4",
                    isGuided = false,
                    badgeArt = VehicleArtKind.LIGHT_YELLOW_WAIT,
                    promptTitle = LocalizedText("信号灯变色前提示慢下来等一等，是哪盏灯？", "Which light says Slow down and wait?"),
                    spokenPrompt = LocalizedText("红绿灯中间亮起暖黄色光芒，提醒大家慢下来等一等的是哪盏灯？", "Glowing in the middle, which light tells drivers to slow down and wait?"),
                    gentleRetry = LocalizedText("中间亮起黄颜色的就是黄灯等一等哦！", "Pick the traffic light with the yellow middle lamp lit!"),
                    options = trio(VehicleArtKind.LIGHT_YELLOW_WAIT, VehicleArtKind.LIGHT_RED_STOP, VehicleArtKind.LIGHT_GREEN_GO),
                    correctId = VehicleArtKind.LIGHT_YELLOW_WAIT.name.lowercase()
                )
            )
            g to pool
        }

        VehicleLessonMode.SPECIAL_MISSION_DISPATCH -> {
            val g = VehicleRoundSpec(
                id = "mis_g1",
                isGuided = true,
                badgeArt = VehicleArtKind.SCENE_OUTER_SPACE,
                promptTitle = LocalizedText("跟着选：飞向太空星星探险，该派谁出发？", "Follow: Launch to Outer Space!"),
                spokenPrompt = LocalizedText("要去遥远的太空看星星和行星啦！跟着小箭头，派喷火的太空火箭出发吧！", "Mission to outer space! Follow the arrow to launch the Space Rocket!"),
                gentleRetry = LocalizedText("只有尾部喷火的太空火箭能飞出地球去星空哦！", "Only the Space Rocket can blast off into starry space!"),
                options = listOf(opt(VehicleArtKind.ROCKET), opt(VehicleArtKind.SCHOOL_BUS)).shuffled(rng),
                correctId = VehicleArtKind.ROCKET.name.lowercase()
            )
            val pool = listOf(
                VehicleRoundSpec(
                    id = "mis_q1",
                    isGuided = false,
                    badgeArt = VehicleArtKind.SCENE_BLUE_SEA,
                    promptTitle = LocalizedText("要潜入深深的海底观察珊瑚鱼群，派谁去？", "Who dives deep underwater to explore?"),
                    spokenPrompt = LocalizedText("任务升级！要潜到深海海底看发光小鱼，该派哪艘带潜望镜的交通工具？", "Deep-sea mission! Which vessel dives underwater with a periscope on top?"),
                    gentleRetry = LocalizedText("黄色潜水艇能潜进深深的海水下面探险哦！", "Yellow Submarine dives deep beneath the ocean waves!"),
                    options = trio(VehicleArtKind.SUBMARINE, VehicleArtKind.AIRPLANE, VehicleArtKind.CAR),
                    correctId = VehicleArtKind.SUBMARINE.name.lowercase()
                ),
                VehicleRoundSpec(
                    id = "mis_q2",
                    isGuided = false,
                    badgeArt = VehicleArtKind.SCENE_SKY_CLOUDS,
                    promptTitle = LocalizedText("山顶没有跑道，需要悬停在空中救援派谁？", "No runway on the mountain! Who hovers to rescue?"),
                    spokenPrompt = LocalizedText("高山顶上没有长跑道，派哪架能在半空稳稳停住的飞机去救援？", "There is no runway on the mountain peak! Which aircraft can hover in place?"),
                    gentleRetry = LocalizedText("头顶转着大螺旋桨的直升机可以悬停在半空中哦！", "Helicopter hovers right over the mountain with its top rotor!"),
                    options = trio(VehicleArtKind.HELICOPTER, VehicleArtKind.STEAM_SHIP, VehicleArtKind.ROAD_ROLLER),
                    correctId = VehicleArtKind.HELICOPTER.name.lowercase()
                ),
                VehicleRoundSpec(
                    id = "mis_q3",
                    isGuided = false,
                    badgeArt = VehicleArtKind.CRANE_TRUCK,
                    promptTitle = LocalizedText("海港码头要把重集装箱吊上高处，派谁出动？", "Who lifts heavy containers high at the port?"),
                    spokenPrompt = LocalizedText("码头上有好重的大箱子要吊起来，该派哪辆长吊臂工程车帮忙？", "Heavy containers at the harbor! Which engineering truck lifts them high with a hook?"),
                    gentleRetry = LocalizedText("伸出高高橙色吊臂和铁钩的大吊车力气最大啦！", "Crane Truck lifts heavy loads with its tall boom and hook!"),
                    options = trio(VehicleArtKind.CRANE_TRUCK, VehicleArtKind.BICYCLE, VehicleArtKind.SUBMARINE),
                    correctId = VehicleArtKind.CRANE_TRUCK.name.lowercase()
                ),
                VehicleRoundSpec(
                    id = "mis_q4",
                    isGuided = false,
                    badgeArt = VehicleArtKind.SCENE_OUTER_SPACE,
                    promptTitle = LocalizedText("要把宇航员送到太空空间站，派谁点火升空？", "What blasts astronauts up to the space station?"),
                    spokenPrompt = LocalizedText("倒计时三二一！要把宇航员送上太空轨道，派谁点火冲上云霄？", "Three, two, one, liftoff! Which vehicle blasts astronauts into orbit?"),
                    gentleRetry = LocalizedText("找一找红尖头、喷着火焰竖直飞上天的太空火箭吧！", "Pick the red-nosed Space Rocket with fiery thrusters!"),
                    options = trio(VehicleArtKind.ROCKET, VehicleArtKind.SAILBOAT, VehicleArtKind.DUMP_TRUCK),
                    correctId = VehicleArtKind.ROCKET.name.lowercase()
                )
            )
            g to pool
        }
    }

    val quizCount = if (isCapstone) 4 else 3
    val picked = quizPool.shuffled(rng).take(quizCount.coerceAtMost(quizPool.size))
    return if (isQuickReview) picked else listOf(guided) + picked
}
