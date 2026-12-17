package com.example.tvgame.game

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.example.tvgame.ui.theme.IslandLogicMain
import com.example.tvgame.ui.theme.OutlineWarm
import com.example.tvgame.ui.theme.StarGold
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random
import com.example.tvgame.ui.components.drawClayOval
import com.example.tvgame.ui.components.drawClayRoundBlock
import com.example.tvgame.ui.components.drawProportionalCuteFace

enum class SortSpaceMode {
    /** 2岁 D5：大象的大雨伞（大与小显著二元视觉反差：大象配大伞/大凳/大帽，小老鼠配小伞/小凳） */
    BIG_SMALL_UMBRELLA,
    /** 3岁 D5：玩具水果分分家（按用途归入水果篮或玩具箱） */
    TOY_FRUIT_SORT,
    /** 3岁 D8：树上小鸟屋里狗（理解空间方位词 上面/下面、里面/外面） */
    UP_DOWN_IN_OUT,
    /** 3岁 D11：下雨天穿什么呀（晴天/雨天/雪天情境与雨具衣物配对） */
    WEATHER_OUTFIT,
    /** 3岁 D18 毕业秀：生活空间大管家（大小 + 水果玩具分类 + 上下里外 + 天气穿搭 4 合 1） */
    ALL_AROUND_GALA
}

enum class SortSpaceVisualToken(val spoken: LocalizedText) {
    ANIMAL_BIG_ELEPHANT(LocalizedText("大大的大象", "Big Elephant", "おおきなぞうさん", "커다란 코끼리")),
    ANIMAL_TINY_MOUSE(LocalizedText("小小的小老鼠", "Tiny Mouse", "ちいさなねずみさん", "작은 생쥐")),
    ITEM_GIANT_UMBRELLA(LocalizedText("大大蓝雨伞", "Giant Blue Umbrella", "おおきなかさ", "커다란 파란 우산")),
    ITEM_MINI_UMBRELLA(LocalizedText("小小黄雨伞", "Mini Yellow Umbrella", "ちいさなかさ", "조그만 노란 우산")),
    ITEM_GIANT_STOOL(LocalizedText("大大木圆凳", "Big Wooden Stool", "おおきないす", "커다란 나무 의자")),
    ITEM_MINI_STOOL(LocalizedText("小小木板凳", "Tiny Wooden Stool", "ちいさないす", "조그만 나무 의자")),
    ITEM_GIANT_HAT(LocalizedText("大大宽边帽", "Giant Sun Hat", "おおきな帽子", "커다란 모자")),
    ITEM_MINI_HAT(LocalizedText("小小迷你帽", "Tiny Mini Hat", "ちいさな帽子", "조그만 모자")),

    ITEM_RED_APPLE(LocalizedText("红苹果", "Red Apple", "りんご", "빨간 사과")),
    ITEM_YELLOW_BANANA(LocalizedText("黄香蕉", "Banana", "バナナ", "바나나")),
    ITEM_PURPLE_GRAPE(LocalizedText("紫葡萄", "Purple Grapes", "ぶどう", "포도")),
    ITEM_TOY_CAR(LocalizedText("玩具小汽车", "Toy Car", "おもちゃの車", "장난감 자동차")),
    ITEM_TOY_BLOCKS(LocalizedText("彩色积木", "Toy Blocks", "つみき", "블록 장난감")),
    ITEM_TEDDY_PLUSH(LocalizedText("毛绒玩具熊", "Plush Teddy Toy", "くまのぬいぐるみ", "곰 인형")),
    ITEM_TOY_DRUM(LocalizedText("玩具小花鼓", "Toy Drum", "おもちゃの太鼓", "장난감 북")),
    BIN_FRUIT_BASKET(LocalizedText("水果篮箱（能吃的）", "Fruit Basket", "くだものかご", "과일 바구니")),
    BIN_TOY_CHEST(LocalizedText("玩具木箱（能玩的）", "Toy Chest", "おもちゃばこ", "장난감 상자")),

    SCENE_BIRD_UP_TREE(LocalizedText("树上面的小鸟", "Bird UP in the Tree", "きのうえのとり", "나무 위 새")),
    SCENE_BIRD_UNDER_TREE(LocalizedText("树下面的小鸟", "Bird UNDER the Tree", "きのしたのとり", "나무 아래 새")),
    SCENE_DOG_INSIDE_HOUSE(LocalizedText("木屋里面的小狗", "Puppy INSIDE the House", "おうちのなかの犬", "집 안 강아지")),
    SCENE_DOG_OUTSIDE_HOUSE(LocalizedText("木屋平地外面的小狗", "Puppy OUTSIDE the House", "おうちのそとの犬", "집 밖 강아지")),
    SCENE_CAT_ON_TABLE(LocalizedText("木桌上面的小猫", "Kitty ON the Table", "つくえのうえの猫", "책상 위 고양이")),
    SCENE_CAT_UNDER_TABLE(LocalizedText("木桌下面的小猫", "Kitty UNDER the Table", "つくえのしたの猫", "책상 아래 고양이")),

    WEATHER_RAINY(LocalizedText("哗啦啦下雨天", "Rainy Day", "あめの日", "비 오는 날")),
    WEATHER_SUNNY(LocalizedText("暖洋洋大晴天", "Sunny Day", "はれの日", "맑은 날")),
    WEATHER_SNOWY(LocalizedText("白茫茫下雪天", "Snowy Day", "ゆきの日", "눈 오는 날")),
    WEATHER_PUDDLES(LocalizedText("雨后小水坑", "Rainy Puddles", "みずたまり", "물웅덩이")),
    GEAR_UMBRELLA(LocalizedText("小黄雨伞", "Rain Umbrella", "かさ", "노란 우산")),
    GEAR_SUN_HAT(LocalizedText("遮阳草帽", "Sunny Straw Hat", "むぎわら帽子", "밀짚모자")),
    GEAR_WARM_SCARF(LocalizedText("保暖红围巾", "Warm Winter Scarf", "あたたかいマフラー", "따뜻한 목도리")),
    GEAR_RAIN_BOOTS(LocalizedText("防水小雨靴", "Waterproof Rain Boots", "ながぐつ", "장화"));

    val audioKey: String
        get() = "sort_tok_${name.lowercase()}"
}

internal data class SortSpaceRound(
    val id: String,
    val isGuided: Boolean,
    val centerDisplay: SortSpaceVisualToken?,
    val targetOption: SortSpaceVisualToken,
    val options: List<SortSpaceVisualToken>,
    val titlePrompt: LocalizedText,
    val spokenPrompt: LocalizedText,
    val promptRawKey: String = "sort_${id}_prompt"
)

/**
 * 2–3 岁核心引擎 `SORT_SPACE`（大象大雨伞大小反差、用途分类箱、上下里外空间方位与天气生活因果剧场）
 * - 支持多组大小配对、8 种水果/玩具、6 组上下里外空间场景及天气穿搭按 `sessionSeed` 动态随机抽题。
 */
@Composable
fun SortSpaceScreen(
    language: AppLanguage,
    audioManager: KidsAudioManager,
    mode: SortSpaceMode,
    levelTitle: LocalizedText,
    onLevelCompleted: (stars: Int) -> Unit,
    onBackToHome: () -> Unit
) {
    val dailyCtx = LocalDailySessionContext.current
    val isQuickReview = dailyCtx?.quickReview == true
    val strings = AppStringsProvider.get(language)
    var sessionSeed by remember(mode) { mutableIntStateOf(Random.nextInt()) }
    val rounds = remember(mode, isQuickReview, sessionSeed) {
        buildSortSpaceRounds(mode, seed = sessionSeed, isQuickReview = isQuickReview)
    }
    val totalStars = remember(rounds) { rounds.count { !it.isGuided }.coerceAtLeast(1) }
    val scope = rememberCoroutineScope()

    var inIntro by remember(isQuickReview, mode) {
        mutableStateOf(!isQuickReview)
    }
    var introActed by remember(mode, sessionSeed) { mutableStateOf(false) }
    var roundIdx by remember(mode, isQuickReview, sessionSeed) { mutableIntStateOf(0) }
    var earnedStars by remember(mode, sessionSeed) { mutableIntStateOf(0) }
    var isComplete by remember(mode, sessionSeed) { mutableStateOf(false) }
    var isTransitioning by remember { mutableStateOf(false) }
    var solvedCurrent by remember { mutableStateOf(false) }
    var wrongToken by remember { mutableStateOf<SortSpaceVisualToken?>(null) }
    var wrongAttempts by remember { mutableIntStateOf(0) }

    val currentRound = rounds[roundIdx.coerceIn(0, rounds.lastIndex)]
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
            accentColor = IslandLogicMain,
            showWatchStep = !isQuickReview
        )
    }

    BackHandler {
        audioManager.speakByKey(strings.backToHomeVoice, "back_to_home")
        onBackToHome()
    }

    val introRawKey = remember(mode) {
        when (mode) {
            SortSpaceMode.BIG_SMALL_UMBRELLA -> "sort_umbrella_intro"
            SortSpaceMode.TOY_FRUIT_SORT, SortSpaceMode.ALL_AROUND_GALA -> "sort_toy_fruit_intro"
            SortSpaceMode.UP_DOWN_IN_OUT -> "sort_up_down_intro"
            SortSpaceMode.WEATHER_OUTFIT -> "sort_weather_intro"
        }
    }
    val introMsg = remember(mode, language) {
        when (mode) {
            SortSpaceMode.BIG_SMALL_UMBRELLA -> LocalizedText(
                "哗啦啦下雨啦！大象身体大大要撑大雨伞，小老鼠身体小小撑小雨伞！按确认键帮它们撑开伞吧！",
                "Pitter patter, it is raining! Big Elephant needs the giant umbrella, tiny Mouse needs the mini umbrella! Press OK!"
            )
            SortSpaceMode.TOY_FRUIT_SORT, SortSpaceMode.ALL_AROUND_GALA -> LocalizedText(
                "能吃的水果放果篮，能玩的玩具放木箱！按确认键帮红苹果找对家吧！",
                "Fruits go in the basket, toys go in the chest! Press OK to sort them!"
            )
            SortSpaceMode.UP_DOWN_IN_OUT -> LocalizedText(
                "一起来认上下和里外！按一下确认键，让蓝小鸟飞到大树最上面吧！",
                "Let us learn up, down, inside, and out! Press OK to fly Bird up into the tree!"
            )
            SortSpaceMode.WEATHER_OUTFIT -> LocalizedText(
                "哗啦啦下雨啦，出门要撑小雨伞才不会淋湿哦！按确认键撑开雨伞吧！",
                "Pitter patter, it is raining! Press OK to open the bright yellow umbrella!"
            )
        }.get(language)
    }

    LaunchedEffect(inIntro, roundIdx, isComplete, language, sessionSeed) {
        if (!isComplete) {
            if (inIntro) {
                audioManager.speakByKey(introMsg, introRawKey)
            } else {
                solvedCurrent = false
                wrongToken = null
                wrongAttempts = 0
                audioManager.speakByKey(currentRound.spokenPrompt.get(language), currentRound.promptRawKey)
            }
        }
    }

    StorybookTvScaffold {
        if (isComplete) {
            StickerRewardStage(
                language = language,
                audioManager = audioManager,
                sticker = when (mode) {
                    SortSpaceMode.BIG_SMALL_UMBRELLA,
                    SortSpaceMode.TOY_FRUIT_SORT,
                    SortSpaceMode.ALL_AROUND_GALA -> StickerId.BEAR_TRIO
                    SortSpaceMode.UP_DOWN_IN_OUT -> StickerId.MAZE_EXPLORER
                    SortSpaceMode.WEATHER_OUTFIT -> StickerId.PEEK_BUNNY
                },
                earnedStars = totalStars,
                accentColor = IslandLogicMain,
                onGrantReward = { onLevelCompleted(totalStars) },
                onBackToHome = onBackToHome,
                onReplay = {
                    sessionSeed += 1
                    inIntro = !isQuickReview
                    introActed = false
                    roundIdx = 0
                    earnedStars = 0
                    isComplete = false
                    isTransitioning = false
                }
            )
        } else if (inIntro) {
            val focus = remember(sessionSeed) { FocusRequester() }
            LaunchedEffect(sessionSeed) {
                delay(80L)
                runCatching { focus.requestFocus() }
            }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .onPreviewKeyEvent { ev ->
                        if (ev.type == KeyEventType.KeyUp && ev.key == Key.DirectionUp) {
                            audioManager.playFocusTick()
                            audioManager.speakByKey(introMsg, introRawKey)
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
                    totalStars = totalStars,
                    centerContent = stageStrip
                )

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    GuidedCardPointer(
                        mode = if (!introActed) GuidedPointerMode.FULL_BOUNCE else GuidedPointerMode.CELEBRATE,
                        accentColor = IslandLogicMain,
                        isCardFocused = false
                    )
                    ToyFocusCard(
                        modifier = Modifier
                            .focusRequester(focus)
                            .width(736.dp)
                            .height(302.dp),
                        baseColor = CreamCard,
                        depthColor = IslandLogicMain,
                        cornerRadius = 38.dp,
                        focusedScale = 1.03f,
                        onSelected = {
                            if (!introActed) {
                                introActed = true
                                audioManager.playSuccessChime()
                                audioManager.speakByKey(
                                    LocalizedText(
                                        "太棒啦！一眼就分清楚咯！再按一次确认键亲自来挑战吧！",
                                        "Awesome job! Press OK again to play!"
                                    ).get(language),
                                    "sort_intro_done"
                                )
                            } else {
                                audioManager.playSuccessChime()
                                inIntro = false
                            }
                        }
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(Color(0xFFEBF8FF), Color(0xFFFFFBF2))
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (introActed) {
                                RotatingSunburst(color = StarGold, modifier = Modifier.size(228.dp))
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(32.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                when (mode) {
                                    SortSpaceMode.BIG_SMALL_UMBRELLA -> {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            if (introActed) {
                                                SortSpaceTokenCanvas(SortSpaceVisualToken.ITEM_GIANT_UMBRELLA, Modifier.size(116.dp))
                                            }
                                            SortSpaceTokenCanvas(SortSpaceVisualToken.ANIMAL_BIG_ELEPHANT, Modifier.size(148.dp))
                                        }
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            if (introActed) {
                                                SortSpaceTokenCanvas(SortSpaceVisualToken.ITEM_MINI_UMBRELLA, Modifier.size(72.dp))
                                            }
                                            SortSpaceTokenCanvas(SortSpaceVisualToken.ANIMAL_TINY_MOUSE, Modifier.size(92.dp))
                                        }
                                    }
                                    SortSpaceMode.TOY_FRUIT_SORT, SortSpaceMode.ALL_AROUND_GALA -> {
                                        SortSpaceTokenCanvas(SortSpaceVisualToken.ITEM_RED_APPLE, Modifier.size(132.dp))
                                        SortSpaceTokenCanvas(SortSpaceVisualToken.BIN_FRUIT_BASKET, Modifier.size(156.dp))
                                    }
                                    SortSpaceMode.UP_DOWN_IN_OUT -> {
                                        SortSpaceTokenCanvas(
                                            if (introActed) SortSpaceVisualToken.SCENE_BIRD_UP_TREE else SortSpaceVisualToken.SCENE_BIRD_UNDER_TREE,
                                            Modifier.size(196.dp)
                                        )
                                    }
                                    SortSpaceMode.WEATHER_OUTFIT -> {
                                        SortSpaceTokenCanvas(SortSpaceVisualToken.WEATHER_RAINY, Modifier.size(152.dp))
                                        if (introActed) {
                                            SortSpaceTokenCanvas(SortSpaceVisualToken.GEAR_UMBRELLA, Modifier.size(152.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                RemoteGuideBar(hints = listOf("● OK", "▲ 🔊", "↩"))
            }
        } else {
            val firstFocus = remember(roundIdx, sessionSeed) { FocusRequester() }
            var suppressFirstVoice by remember(roundIdx, sessionSeed) { mutableStateOf(true) }
            LaunchedEffect(roundIdx, sessionSeed) {
                delay(110L)
                runCatching { firstFocus.requestFocus() }
            }

            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                KidsLevelTopBar(
                    islandTitle = levelTitle.get(language),
                    accentColor = IslandLogicMain,
                    earnedStars = earnedStars,
                    totalStars = totalStars,
                    centerContent = stageStrip
                )

                MascotPromptBubble(
                    title = currentRound.titlePrompt.get(language),
                    subtitle = null,
                    accentColor = IslandLogicMain
                )

                if (currentRound.centerDisplay != null) {
                    Box(
                        modifier = Modifier
                            .size(142.dp)
                            .clip(RoundedCornerShape(28.dp))
                            .background(CreamCard)
                            .border(3.dp, IslandLogicMain.copy(alpha = 0.55f), RoundedCornerShape(28.dp))
                            .padding(10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        SortSpaceTokenCanvas(
                            token = currentRound.centerDisplay,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                key(sessionSeed, roundIdx, currentRound.id) {
                    VoiceChoiceGroup(enabled = !isTransitioning && !solvedCurrent) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(36.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        currentRound.options.forEachIndexed { idx, opt ->
                            val isTarget = opt == currentRound.targetOption
                            val isCelebrating = solvedCurrent && isTarget
                            val isShaking = wrongToken == opt
                            var cardFocused by remember { mutableStateOf(false) }

                            val shakeX = remember { Animatable(0f) }
                            val dimmed = !isTarget && (currentRound.isGuided || solvedCurrent)
                            val alphaAnim by animateFloatAsState(
                                targetValue = if (dimmed) 0.45f else 1f,
                                animationSpec = tween(220),
                                label = "ss_opt_dim"
                            )

                            LaunchedEffect(isShaking) {
                                if (isShaking) {
                                    listOf(-15f, 15f, -9f, 9f, 0f).forEach { shakeX.animateTo(it, tween(68)) }
                                }
                            }

                            val pointerMode = when {
                                isCelebrating -> GuidedPointerMode.CELEBRATE
                                isTarget && (currentRound.isGuided || showRescue) -> GuidedPointerMode.FULL_BOUNCE
                                else -> GuidedPointerMode.NONE
                            }

                            val cardW = when {
                                mode == SortSpaceMode.BIG_SMALL_UMBRELLA -> 236.dp
                                currentRound.centerDisplay == null -> 224.dp
                                else -> 196.dp
                            }
                            val cardH = when {
                                mode == SortSpaceMode.BIG_SMALL_UMBRELLA -> 150.dp
                                currentRound.centerDisplay == null -> 186.dp
                                else -> 138.dp
                            }

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                GuidedCardPointer(
                                    mode = pointerMode,
                                    accentColor = IslandLogicMain,
                                    isCardFocused = cardFocused
                                )
                                ToyFocusCard(
                                    modifier = (if (idx == 0) Modifier.focusRequester(firstFocus) else Modifier)
                                        .width(cardW)
                                        .height(cardH)
                                        .offset { IntOffset(shakeX.value.roundToInt(), 0) },
                                    baseColor = if (isCelebrating) Color(0xFFFFF8DC) else CreamCard,
                                    depthColor = if (isCelebrating) FocusRingGold else CreamBorder,
                                    cornerRadius = 28.dp,
                                    focusedScale = 1.10f,
                                    selectedRingColor = when {
                                        isCelebrating -> StarGold
                                        pointerMode == GuidedPointerMode.FULL_BOUNCE -> IslandLogicMain
                                        else -> null
                                    },
                                    onFocusStateChanged = { cardFocused = it },
                                    onFocused = {
                                        if (idx == 0 && suppressFirstVoice) {
                                            suppressFirstVoice = false
                                        } else if (!isTransitioning) {
                                            audioManager.playFocusTick()
                                            audioManager.speakByKey(opt.spoken.get(language), opt.audioKey)
                                        }
                                    },
                                    onSelected = {
                                        if (isTransitioning) return@ToyFocusCard
                                        if (isTarget) {
                                            isTransitioning = true
                                            solvedCurrent = true
                                            if (!currentRound.isGuided) {
                                                earnedStars = (earnedStars + 1).coerceAtMost(totalStars)
                                            }
                                            audioManager.playSuccessChime()
                                            audioManager.speakEncouragement(language)
                                            scope.launch {
                                                audioManager.awaitVoiceAndToddlerBuffer()
                                                if (roundIdx + 1 < rounds.size) {
                                                    roundIdx += 1
                                                } else {
                                                    isComplete = true
                                                }
                                                isTransitioning = false
                                            }
                                        } else {
                                            wrongToken = opt
                                            wrongAttempts += 1
                                            audioManager.speakWrongThenReplayQuestion(
                                                scope = scope,
                                                language = language,
                                                questionFallback = currentRound.spokenPrompt.get(language),
                                                questionRawKey = currentRound.promptRawKey
                                            )
                                            scope.launch {
                                                delay(620L)
                                                wrongToken = null
                                            }
                                        }
                                    }
                                ) { focusedNow ->
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(10.dp)
                                            .graphicsLayer {
                                                alpha = if (focusedNow && dimmed) 0.78f else alphaAnim
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        SortSpaceTokenCanvas(
                                            token = opt,
                                            modifier = Modifier.fillMaxSize()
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
fun SortSpaceIcon(
    mode: SortSpaceMode,
    modifier: Modifier = Modifier
) {
    val tok = when (mode) {
        SortSpaceMode.BIG_SMALL_UMBRELLA -> SortSpaceVisualToken.ITEM_GIANT_UMBRELLA
        SortSpaceMode.TOY_FRUIT_SORT -> SortSpaceVisualToken.BIN_FRUIT_BASKET
        SortSpaceMode.UP_DOWN_IN_OUT -> SortSpaceVisualToken.SCENE_BIRD_UP_TREE
        SortSpaceMode.WEATHER_OUTFIT -> SortSpaceVisualToken.GEAR_UMBRELLA
        SortSpaceMode.ALL_AROUND_GALA -> SortSpaceVisualToken.BIN_TOY_CHEST
    }
    SortSpaceTokenCanvas(token = tok, modifier = modifier)
}

@Composable
fun SortSpaceTokenCanvas(
    token: SortSpaceVisualToken,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.54f
        val r = size.minDimension * 0.32f

        when (token) {
            SortSpaceVisualToken.ANIMAL_BIG_ELEPHANT -> {
                drawPictureBookGroundShadow(cx, h * 0.89f, w * 0.74f, h * 0.10f, alpha = 0.18f)
                val eleBlue = Color(0xFF7FA8C9)
                val eleEar = Color(0xFF6B96BA)
                drawClayOval(Offset(w * 0.08f, h * 0.24f), Size(w * 0.30f, h * 0.44f), eleEar)
                drawOval(Color(0xFFFFB5C5).copy(alpha = 0.58f), Offset(w * 0.14f, h * 0.31f), Size(w * 0.18f, h * 0.30f))
                drawClayOval(Offset(w * 0.62f, h * 0.24f), Size(w * 0.30f, h * 0.44f), eleEar)
                drawOval(Color(0xFFFFB5C5).copy(alpha = 0.58f), Offset(w * 0.68f, h * 0.31f), Size(w * 0.18f, h * 0.30f))
                drawClayRoundBlock(Offset(w * 0.24f, h * 0.50f), Size(w * 0.52f, h * 0.36f), eleBlue, w * 0.14f)
                drawClaySphere(Offset(cx, h * 0.42f), r * 0.90f, eleBlue)
                drawCircle(OutlineWarm, radius = r * 0.11f, center = Offset(w * 0.40f, h * 0.39f))
                drawCircle(OutlineWarm, radius = r * 0.11f, center = Offset(w * 0.60f, h * 0.39f))
                drawCircle(Color.White, radius = r * 0.045f, center = Offset(w * 0.39f, h * 0.38f))
                drawCircle(Color.White, radius = r * 0.045f, center = Offset(w * 0.59f, h * 0.38f))
                val trunk = Path().apply {
                    moveTo(cx, h * 0.46f)
                    quadraticTo(cx + w * 0.04f, h * 0.76f, cx + w * 0.22f, h * 0.66f)
                }
                drawPath(trunk, eleBlue, style = Stroke(width = r * 0.42f, cap = StrokeCap.Round))
            }

            SortSpaceVisualToken.ANIMAL_TINY_MOUSE -> {
                drawPictureBookGroundShadow(cx, h * 0.80f, w * 0.34f, h * 0.07f, alpha = 0.15f)
                val mouseGray = Color(0xFFB8B2A6)
                val tail = Path().apply {
                    moveTo(w * 0.58f, h * 0.66f)
                    quadraticTo(w * 0.75f, h * 0.70f, w * 0.73f, h * 0.54f)
                }
                drawPath(tail, Color(0xFFFF9EBB), style = Stroke(width = (w * 0.025f).coerceAtLeast(1.1f), cap = StrokeCap.Round))
                drawClaySphere(Offset(w * 0.39f, h * 0.42f), r * 0.34f, mouseGray)
                drawCircle(Color(0xFFFFB3C6), radius = r * 0.20f, center = Offset(w * 0.39f, h * 0.42f))
                drawClaySphere(Offset(w * 0.61f, h * 0.42f), r * 0.34f, mouseGray)
                drawCircle(Color(0xFFFFB3C6), radius = r * 0.20f, center = Offset(w * 0.61f, h * 0.42f))
                drawClaySphere(Offset(cx, h * 0.58f), r * 0.52f, mouseGray)
                drawCircle(OutlineWarm, radius = r * 0.085f, center = Offset(w * 0.45f, h * 0.55f))
                drawCircle(OutlineWarm, radius = r * 0.085f, center = Offset(w * 0.55f, h * 0.55f))
                drawCircle(Color.White, radius = r * 0.032f, center = Offset(w * 0.445f, h * 0.545f))
                drawCircle(Color.White, radius = r * 0.032f, center = Offset(w * 0.545f, h * 0.545f))
                drawClaySphere(Offset(cx, h * 0.62f), r * 0.10f, Color(0xFFFF758F))
            }

            SortSpaceVisualToken.ITEM_GIANT_UMBRELLA -> {
                val stickW = (w * 0.065f).coerceAtLeast(2f)
                drawLine(Color(0xFF7D4F2B), Offset(cx, h * 0.42f), Offset(cx, h * 0.84f), strokeWidth = stickW, cap = StrokeCap.Round)
                drawArc(
                    color = Color(0xFF7D4F2B),
                    startAngle = 0f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(cx, h * 0.77f),
                    size = Size(w * 0.13f, h * 0.13f),
                    style = Stroke(width = stickW * 0.88f, cap = StrokeCap.Round)
                )
                drawArc(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF7AE0FF), Color(0xFF3CAED8), Color(0xFF1D70B8)),
                        center = Offset(w * 0.38f, h * 0.26f),
                        radius = (w * 0.56f).coerceAtLeast(1f)
                    ),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(w * 0.06f, h * 0.10f),
                    size = Size(w * 0.88f, h * 0.68f)
                )
                drawArc(
                    color = Color.White.copy(alpha = 0.24f),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(w * 0.28f, h * 0.11f),
                    size = Size(w * 0.44f, h * 0.67f)
                )
                drawClaySphere(Offset(cx, h * 0.09f), r * 0.16f, StarGold)
            }

            SortSpaceVisualToken.ITEM_MINI_UMBRELLA -> {
                val stickW = (w * 0.036f).coerceAtLeast(1.4f)
                drawLine(Color(0xFF8D5B38), Offset(cx, h * 0.49f), Offset(cx, h * 0.70f), strokeWidth = stickW, cap = StrokeCap.Round)
                drawArc(
                    color = Color(0xFF8D5B38),
                    startAngle = 0f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(cx, h * 0.66f),
                    size = Size(w * 0.07f, h * 0.07f),
                    style = Stroke(width = stickW * 0.9f, cap = StrokeCap.Round)
                )
                drawArc(
                    brush = Brush.verticalGradient(listOf(Color(0xFFFFE585), Color(0xFFFFB703))),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(w * 0.33f, h * 0.36f),
                    size = Size(w * 0.34f, h * 0.28f)
                )
                drawCircle(Color(0xFFE76F51), radius = w * 0.022f, center = Offset(cx, h * 0.35f))
            }

            SortSpaceVisualToken.ITEM_GIANT_STOOL -> {
                drawPictureBookGroundShadow(cx, h * 0.90f, w * 0.78f, h * 0.09f, alpha = 0.17f)
                drawClayRoundBlock(Offset(w * 0.18f, h * 0.44f), Size(w * 0.16f, h * 0.42f), Color(0xFF9C6644), w * 0.05f)
                drawClayRoundBlock(Offset(w * 0.66f, h * 0.44f), Size(w * 0.16f, h * 0.42f), Color(0xFF9C6644), w * 0.05f)
                drawRoundRect(Color(0xFF8D5B38), Offset(w * 0.28f, h * 0.62f), Size(w * 0.44f, h * 0.08f), CornerRadius(w * 0.03f, w * 0.03f))
                drawClayRoundBlock(
                    topLeft = Offset(w * 0.08f, h * 0.24f),
                    blockSize = Size(w * 0.84f, h * 0.26f),
                    baseColor = Color(0xFFD99B66),
                    cornerRadius = w * 0.11f
                )
            }

            SortSpaceVisualToken.ITEM_MINI_STOOL -> {
                drawPictureBookGroundShadow(cx, h * 0.76f, w * 0.32f, h * 0.06f, alpha = 0.14f)
                drawRoundRect(Color(0xFF9C6644), Offset(w * 0.39f, h * 0.55f), Size(w * 0.06f, h * 0.19f), CornerRadius(w * 0.025f, w * 0.025f))
                drawRoundRect(Color(0xFF9C6644), Offset(w * 0.55f, h * 0.55f), Size(w * 0.06f, h * 0.19f), CornerRadius(w * 0.025f, w * 0.025f))
                drawClayRoundBlock(Offset(w * 0.35f, h * 0.45f), Size(w * 0.30f, h * 0.13f), Color(0xFFE6B87D), w * 0.05f)
            }

            SortSpaceVisualToken.ITEM_GIANT_HAT -> {
                drawClayOval(Offset(w * 0.05f, h * 0.56f), Size(w * 0.90f, h * 0.26f), Color(0xFFF6C65B), highlightAlpha = 0.25f)
                drawArc(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFFEA9F), Color(0xFFF6C65B), Color(0xFFD99826)),
                        center = Offset(w * 0.42f, h * 0.34f),
                        radius = (w * 0.44f).coerceAtLeast(1f)
                    ),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(w * 0.20f, h * 0.20f),
                    size = Size(w * 0.60f, h * 0.68f)
                )
                drawRoundRect(Color(0xFFEF5B5B), Offset(w * 0.21f, h * 0.50f), Size(w * 0.58f, h * 0.09f), CornerRadius(w * 0.04f, w * 0.04f))
            }

            SortSpaceVisualToken.ITEM_MINI_HAT -> {
                drawClayOval(Offset(w * 0.33f, h * 0.56f), Size(w * 0.34f, h * 0.11f), Color(0xFFF6C65B), highlightAlpha = 0.25f)
                drawArc(
                    brush = Brush.verticalGradient(listOf(Color(0xFFFFEA9F), Color(0xFFF6C65B))),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(w * 0.39f, h * 0.42f),
                    size = Size(w * 0.22f, h * 0.28f)
                )
                drawRoundRect(Color(0xFF3CAED8), Offset(w * 0.39f, h * 0.53f), Size(w * 0.22f, h * 0.05f), CornerRadius(w * 0.025f, w * 0.025f))
            }

            SortSpaceVisualToken.ITEM_RED_APPLE -> {
                drawPictureBookGroundShadow(cx, h * 0.89f, w * 0.54f, h * 0.09f, alpha = 0.16f)
                drawClaySphere(Offset(cx, cy + h * 0.03f), r, Color(0xFFEF5B5B))
                drawLine(
                    color = Color(0xFF8D5B38),
                    start = Offset(cx, cy - r * 0.82f),
                    end = Offset(cx, cy - r * 1.15f),
                    strokeWidth = (w * 0.048f).coerceAtLeast(1.6f),
                    cap = StrokeCap.Round
                )
                drawClayOval(
                    topLeft = Offset(cx + r * 0.06f, cy - r * 1.18f),
                    ovalSize = Size(r * 0.62f, r * 0.34f),
                    baseColor = Color(0xFF57C478)
                )
            }

            SortSpaceVisualToken.ITEM_YELLOW_BANANA -> {
                drawPictureBookGroundShadow(cx, h * 0.89f, w * 0.58f, h * 0.08f, alpha = 0.15f)
                val bananaPath = Path().apply {
                    moveTo(w * 0.18f, h * 0.66f)
                    cubicTo(w * 0.11f, h * 0.86f, w * 0.50f, h * 0.94f, w * 0.78f, h * 0.70f)
                    cubicTo(w * 0.94f, h * 0.52f, w * 0.94f, h * 0.28f, w * 0.77f, h * 0.22f)
                    cubicTo(w * 0.65f, h * 0.18f, w * 0.58f, h * 0.32f, w * 0.46f, h * 0.46f)
                    cubicTo(w * 0.33f, h * 0.60f, w * 0.23f, h * 0.56f, w * 0.18f, h * 0.66f)
                    close()
                }
                drawPath(
                    bananaPath,
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFFFFEA9F), Color(0xFFF6C65B), Color(0xFFD49726)),
                        start = Offset(w * 0.26f, h * 0.18f),
                        end = Offset(w * 0.66f, h * 0.88f)
                    )
                )
                drawLine(Color(0xFF8D5B38), Offset(w * 0.79f, h * 0.24f), Offset(w * 0.86f, h * 0.13f), (w * 0.062f).coerceAtLeast(2f), StrokeCap.Round)
            }

            SortSpaceVisualToken.ITEM_PURPLE_GRAPE -> {
                drawPictureBookGroundShadow(cx, h * 0.89f, w * 0.50f, h * 0.08f, alpha = 0.15f)
                val purple = Color(0xFF8C6FD1)
                drawLine(Color(0xFF8D5B38), Offset(cx, cy - r * 0.52f), Offset(cx, cy - r * 0.96f), (w * 0.044f).coerceAtLeast(1.5f), StrokeCap.Round)
                drawClayOval(Offset(cx + r * 0.04f, cy - r * 0.98f), Size(r * 0.56f, r * 0.32f), Color(0xFF57C478))
                val pts = listOf(
                    Offset(cx - r * 0.42f, cy - r * 0.24f),
                    Offset(cx, cy - r * 0.28f),
                    Offset(cx + r * 0.42f, cy - r * 0.24f),
                    Offset(cx - r * 0.22f, cy + r * 0.18f),
                    Offset(cx + r * 0.22f, cy + r * 0.18f),
                    Offset(cx, cy + r * 0.58f)
                )
                pts.forEach { drawClaySphere(it, r * 0.31f, purple) }
            }

            SortSpaceVisualToken.ITEM_TOY_CAR -> {
                drawPictureBookGroundShadow(cx, h * 0.89f, w * 0.72f, h * 0.09f, alpha = 0.17f)
                val carBlue = Color(0xFF3CAED8)
                drawClayRoundBlock(Offset(w * 0.26f, h * 0.26f), Size(w * 0.46f, h * 0.25f), carBlue, w * 0.10f)
                drawRoundRect(Color(0xFFDFF6FF), Offset(w * 0.31f, h * 0.30f), Size(w * 0.16f, h * 0.15f), CornerRadius(w * 0.04f, w * 0.04f))
                drawRoundRect(Color(0xFFDFF6FF), Offset(w * 0.51f, h * 0.30f), Size(w * 0.16f, h * 0.15f), CornerRadius(w * 0.04f, w * 0.04f))
                drawClayRoundBlock(Offset(w * 0.14f, h * 0.44f), Size(w * 0.72f, h * 0.28f), carBlue, w * 0.11f)
                drawClaySphere(Offset(w * 0.18f, h * 0.54f), w * 0.045f, StarGold)
                drawClaySphere(Offset(w * 0.30f, h * 0.76f), r * 0.38f, Color(0xFF3D405B))
                drawCircle(Color.White, radius = r * 0.15f, center = Offset(w * 0.30f, h * 0.76f))
                drawClaySphere(Offset(w * 0.70f, h * 0.76f), r * 0.38f, Color(0xFF3D405B))
                drawCircle(Color.White, radius = r * 0.15f, center = Offset(w * 0.70f, h * 0.76f))
            }

            SortSpaceVisualToken.ITEM_TOY_BLOCKS -> {
                drawPictureBookGroundShadow(cx, h * 0.88f, w * 0.68f, h * 0.08f, alpha = 0.16f)
                drawClayRoundBlock(Offset(w * 0.18f, h * 0.48f), Size(w * 0.29f, h * 0.30f), Color(0xFFEF5B5B), w * 0.06f)
                drawClayRoundBlock(Offset(w * 0.53f, h * 0.48f), Size(w * 0.29f, h * 0.30f), Color(0xFFF6C65B), w * 0.06f)
                val topTri = Path().apply {
                    moveTo(cx, h * 0.16f)
                    lineTo(w * 0.30f, h * 0.47f)
                    lineTo(w * 0.70f, h * 0.47f)
                    close()
                }
                drawPath(topTri, Brush.linearGradient(listOf(Color(0xFF7BE092), Color(0xFF40916C))))
            }

            SortSpaceVisualToken.ITEM_TEDDY_PLUSH -> {
                drawPictureBookGroundShadow(cx, h * 0.90f, w * 0.58f, h * 0.08f, alpha = 0.16f)
                val brown = Color(0xFFC5834B)
                val cream = Color(0xFFFFF1E0)
                drawClaySphere(Offset(cx - r * 0.58f, cy - r * 0.64f), r * 0.36f, brown)
                drawCircle(cream, radius = r * 0.18f, center = Offset(cx - r * 0.58f, cy - r * 0.64f))
                drawClaySphere(Offset(cx + r * 0.58f, cy - r * 0.64f), r * 0.36f, brown)
                drawCircle(cream, radius = r * 0.18f, center = Offset(cx + r * 0.58f, cy - r * 0.64f))
                drawClayOval(Offset(cx - r * 0.68f, cy + r * 0.18f), Size(r * 1.36f, r * 0.92f), brown)
                drawClaySphere(Offset(cx - r * 0.52f, cy + r * 0.92f), r * 0.26f, brown)
                drawClaySphere(Offset(cx + r * 0.52f, cy + r * 0.92f), r * 0.26f, brown)
                drawClaySphere(Offset(cx, cy - r * 0.20f), r * 0.68f, brown)
                drawProportionalCuteFace(Offset(cx, cy - r * 0.18f), r * 0.34f)
                drawClaySphere(Offset(cx, cy + r * 0.42f), r * 0.22f, Color(0xFFEF5B5B))
            }

            SortSpaceVisualToken.ITEM_TOY_DRUM -> {
                drawPictureBookGroundShadow(cx, h * 0.88f, w * 0.62f, h * 0.08f, alpha = 0.16f)
                drawClayRoundBlock(Offset(w * 0.21f, h * 0.36f), Size(w * 0.58f, h * 0.44f), Color(0xFFEF5B5B), w * 0.10f)
                drawOval(Color(0xFFFFF8DC), Offset(w * 0.21f, h * 0.29f), Size(w * 0.58f, h * 0.17f))
                drawOval(StarGold, Offset(w * 0.21f, h * 0.29f), Size(w * 0.58f, h * 0.17f), style = Stroke((w * 0.030f).coerceAtLeast(1.2f)))
                val stickW = (w * 0.042f).coerceAtLeast(1.5f)
                drawLine(Color(0xFF9C6B4E), Offset(w * 0.22f, h * 0.14f), Offset(w * 0.44f, h * 0.35f), strokeWidth = stickW, cap = StrokeCap.Round)
                drawLine(Color(0xFF9C6B4E), Offset(w * 0.78f, h * 0.14f), Offset(w * 0.56f, h * 0.35f), strokeWidth = stickW, cap = StrokeCap.Round)
                drawClaySphere(Offset(w * 0.44f, h * 0.36f), w * 0.052f, StarGold)
                drawClaySphere(Offset(w * 0.56f, h * 0.36f), w * 0.052f, StarGold)
            }

            SortSpaceVisualToken.BIN_FRUIT_BASKET -> {
                drawPictureBookGroundShadow(cx, h * 0.90f, w * 0.72f, h * 0.09f, alpha = 0.18f)
                drawArc(
                    color = Color(0xFFB87632),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(w * 0.24f, h * 0.12f),
                    size = Size(w * 0.52f, h * 0.52f),
                    style = Stroke(width = (w * 0.052f).coerceAtLeast(1.8f), cap = StrokeCap.Round)
                )
                drawClaySphere(Offset(w * 0.36f, h * 0.36f), r * 0.36f, Color(0xFF67C26F))
                drawClaySphere(Offset(w * 0.64f, h * 0.36f), r * 0.36f, Color(0xFFFF9F1C))
                val basketBody = Path().apply {
                    moveTo(w * 0.14f, h * 0.40f)
                    lineTo(w * 0.86f, h * 0.40f)
                    lineTo(w * 0.78f, h * 0.84f)
                    lineTo(w * 0.22f, h * 0.84f)
                    close()
                }
                drawPath(
                    basketBody,
                    brush = Brush.horizontalGradient(listOf(Color(0xFFF3B85B), Color(0xFFD99438), Color(0xFFAD6D1B)))
                )
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFFFFD485), Color(0xFFE09A38))),
                    topLeft = Offset(w * 0.11f, h * 0.36f),
                    size = Size(w * 0.78f, h * 0.10f),
                    cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
                )
                drawCircle(Color(0xFFFFF8E8), radius = r * 0.48f, center = Offset(cx, h * 0.64f))
                drawClaySphere(Offset(cx, h * 0.65f), r * 0.36f, Color(0xFFEF5B5B))
                drawCircle(Color(0xFF52B788), radius = r * 0.12f, center = Offset(cx + r * 0.12f, h * 0.65f - r * 0.36f))
            }

            SortSpaceVisualToken.BIN_TOY_CHEST -> {
                drawPictureBookGroundShadow(cx, h * 0.90f, w * 0.74f, h * 0.09f, alpha = 0.18f)
                drawClayRoundBlock(Offset(w * 0.28f, h * 0.23f), Size(w * 0.20f, h * 0.20f), Color(0xFFEF5B5B), w * 0.04f)
                val peekTri = Path().apply {
                    moveTo(w * 0.64f, h * 0.19f)
                    lineTo(w * 0.51f, h * 0.40f)
                    lineTo(w * 0.77f, h * 0.40f)
                    close()
                }
                drawPath(peekTri, Color(0xFF57B868))
                drawClayRoundBlock(
                    topLeft = Offset(w * 0.14f, h * 0.38f),
                    blockSize = Size(w * 0.72f, h * 0.47f),
                    baseColor = Color(0xFF5C7AEA),
                    cornerRadius = w * 0.10f
                )
                drawRoundRect(
                    brush = Brush.horizontalGradient(listOf(Color(0xFFFFE585), StarGold, Color(0xFFD4941C))),
                    topLeft = Offset(w * 0.12f, h * 0.35f),
                    size = Size(w * 0.76f, h * 0.09f),
                    cornerRadius = CornerRadius(w * 0.045f, w * 0.045f)
                )
                drawCircle(Color(0xFFFFF8E8), radius = r * 0.46f, center = Offset(cx, h * 0.63f))
                val starOuter = r * 0.36f
                val starInner = starOuter * 0.46f
                val star = Path().apply {
                    for (i in 0 until 10) {
                        val sr = if (i % 2 == 0) starOuter else starInner
                        val a = (-90.0 + i * 36.0) * PI / 180.0
                        val sx = cx + (sr * cos(a)).toFloat()
                        val sy = h * 0.63f + (sr * sin(a)).toFloat()
                        if (i == 0) moveTo(sx, sy) else lineTo(sx, sy)
                    }
                    close()
                }
                drawPath(star, StarGold)
            }

            SortSpaceVisualToken.SCENE_BIRD_UP_TREE, SortSpaceVisualToken.SCENE_BIRD_UNDER_TREE -> {
                drawPictureBookGroundShadow(cx, h * 0.91f, w * 0.66f, h * 0.08f, alpha = 0.16f)
                drawClayRoundBlock(Offset(w * 0.43f, h * 0.48f), Size(w * 0.14f, h * 0.42f), Color(0xFF8D5B38), w * 0.04f)
                drawClaySphere(Offset(cx - r * 0.45f, h * 0.43f), r * 0.62f, Color(0xFF40916C))
                drawClaySphere(Offset(cx + r * 0.45f, h * 0.43f), r * 0.62f, Color(0xFF40916C))
                drawClaySphere(Offset(cx, h * 0.35f), r * 0.78f, Color(0xFF57B868))
                val birdY = if (token == SortSpaceVisualToken.SCENE_BIRD_UP_TREE) h * 0.17f else h * 0.79f
                val birdX = if (token == SortSpaceVisualToken.SCENE_BIRD_UP_TREE) cx else w * 0.25f
                val br = r * 0.42f
                drawClaySphere(Offset(birdX, birdY), br, Color(0xFF3CAED8))
                val beak = Path().apply {
                    moveTo(birdX + br * 0.75f, birdY - br * 0.18f)
                    lineTo(birdX + br * 1.28f, birdY + br * 0.05f)
                    lineTo(birdX + br * 0.75f, birdY + br * 0.28f)
                    close()
                }
                drawPath(beak, Color(0xFFFFB703))
                drawCircle(OutlineWarm, radius = br * 0.18f, center = Offset(birdX + br * 0.26f, birdY - br * 0.15f))
                drawCircle(Color.White, radius = br * 0.07f, center = Offset(birdX + br * 0.22f, birdY - br * 0.19f))
            }

            SortSpaceVisualToken.SCENE_DOG_INSIDE_HOUSE, SortSpaceVisualToken.SCENE_DOG_OUTSIDE_HOUSE -> {
                drawPictureBookGroundShadow(w * 0.48f, h * 0.91f, w * 0.78f, h * 0.08f, alpha = 0.16f)
                drawClayRoundBlock(Offset(w * 0.16f, h * 0.45f), Size(w * 0.48f, h * 0.43f), Color(0xFFF6C65B), w * 0.05f)
                val roof = Path().apply {
                    moveTo(w * 0.40f, h * 0.13f)
                    lineTo(w * 0.10f, h * 0.47f)
                    lineTo(w * 0.70f, h * 0.47f)
                    close()
                }
                drawPath(roof, Brush.verticalGradient(listOf(Color(0xFFFF7575), Color(0xFFD64550))))
                drawRoundRect(Color(0xFF4A3B32), Offset(w * 0.29f, h * 0.55f), Size(w * 0.22f, h * 0.33f), CornerRadius(w * 0.07f, w * 0.07f))
                val dogX = if (token == SortSpaceVisualToken.SCENE_DOG_INSIDE_HOUSE) w * 0.40f else w * 0.80f
                val dr = r * 0.42f
                drawOval(Color(0xFF8D5B38), Offset(dogX - dr * 1.15f, h * 0.72f - dr * 0.5f), Size(dr * 0.55f, dr * 1.05f))
                drawOval(Color(0xFF8D5B38), Offset(dogX + dr * 0.60f, h * 0.72f - dr * 0.5f), Size(dr * 0.55f, dr * 1.05f))
                drawClaySphere(Offset(dogX, h * 0.72f), dr, Color(0xFFE6B88A))
                drawCircle(OutlineWarm, radius = dr * 0.16f, center = Offset(dogX - dr * 0.34f, h * 0.72f - dr * 0.12f))
                drawCircle(OutlineWarm, radius = dr * 0.16f, center = Offset(dogX + dr * 0.34f, h * 0.72f - dr * 0.12f))
                drawCircle(Color(0xFF4A3B32), radius = dr * 0.20f, center = Offset(dogX, h * 0.72f + dr * 0.18f))
            }

            SortSpaceVisualToken.SCENE_CAT_ON_TABLE, SortSpaceVisualToken.SCENE_CAT_UNDER_TABLE -> {
                drawPictureBookGroundShadow(cx, h * 0.91f, w * 0.72f, h * 0.08f, alpha = 0.16f)
                drawClayRoundBlock(Offset(w * 0.20f, h * 0.48f), Size(w * 0.10f, h * 0.40f), Color(0xFF9C6644), w * 0.03f)
                drawClayRoundBlock(Offset(w * 0.70f, h * 0.48f), Size(w * 0.10f, h * 0.40f), Color(0xFF9C6644), w * 0.03f)
                drawClayRoundBlock(Offset(w * 0.14f, h * 0.41f), Size(w * 0.72f, h * 0.12f), Color(0xFFD99B66), w * 0.05f)
                val catY = if (token == SortSpaceVisualToken.SCENE_CAT_ON_TABLE) h * 0.25f else h * 0.74f
                val catFur = Color(0xFFFF9F43)
                val cr = r * 0.46f
                val ears = Path().apply {
                    moveTo(cx - cr * 0.90f, catY - cr * 0.25f)
                    lineTo(cx - cr * 0.74f, catY - cr * 1.25f)
                    lineTo(cx - cr * 0.15f, catY - cr * 0.72f)
                    close()
                    moveTo(cx + cr * 0.90f, catY - cr * 0.25f)
                    lineTo(cx + cr * 0.74f, catY - cr * 1.25f)
                    lineTo(cx + cr * 0.15f, catY - cr * 0.72f)
                    close()
                }
                drawPath(ears, catFur)
                drawClaySphere(Offset(cx, catY), cr, catFur)
                drawCircle(OutlineWarm, radius = cr * 0.16f, center = Offset(cx - cr * 0.35f, catY - cr * 0.10f))
                drawCircle(OutlineWarm, radius = cr * 0.16f, center = Offset(cx + cr * 0.35f, catY - cr * 0.10f))
                drawCircle(Color(0xFFFF8FAB), radius = cr * 0.14f, center = Offset(cx, catY + cr * 0.12f))
            }

            SortSpaceVisualToken.WEATHER_RAINY -> {
                val cloudBlue = Color(0xFF74C0FC)
                drawClaySphere(Offset(cx - r * 0.64f, h * 0.40f), r * 0.54f, cloudBlue)
                drawClaySphere(Offset(cx + r * 0.64f, h * 0.40f), r * 0.52f, cloudBlue)
                drawClaySphere(Offset(cx, h * 0.31f), r * 0.68f, Color(0xFF99D6FF))
                val dropW = (w * 0.048f).coerceAtLeast(1.8f)
                for (i in -1..1) {
                    val sx = cx + i * r * 0.56f
                    drawLine(Color(0xFF3CAED8), Offset(sx, h * 0.61f), Offset(sx - w * 0.04f, h * 0.84f), strokeWidth = dropW, cap = StrokeCap.Round)
                }
            }

            SortSpaceVisualToken.WEATHER_SUNNY -> {
                val rayW = (w * 0.052f).coerceAtLeast(1.8f)
                for (i in 0 until 8) {
                    val a = (i * 45.0) * PI / 180.0
                    drawLine(
                        Color(0xFFFFCA3A),
                        Offset(cx + (r * 0.92f * cos(a)).toFloat(), h * 0.50f + (r * 0.92f * sin(a)).toFloat()),
                        Offset(cx + (r * 1.32f * cos(a)).toFloat(), h * 0.50f + (r * 1.32f * sin(a)).toFloat()),
                        strokeWidth = rayW,
                        cap = StrokeCap.Round
                    )
                }
                drawClaySphere(Offset(cx, h * 0.50f), r * 0.78f, Color(0xFFFFB703))
                drawProportionalCuteFace(Offset(cx, h * 0.52f), r * 0.38f)
            }

            SortSpaceVisualToken.WEATHER_SNOWY -> {
                val snowCloud = Color(0xFFAAB8C5)
                drawClaySphere(Offset(cx - r * 0.64f, h * 0.39f), r * 0.52f, snowCloud)
                drawClaySphere(Offset(cx + r * 0.64f, h * 0.39f), r * 0.50f, snowCloud)
                drawClaySphere(Offset(cx, h * 0.30f), r * 0.68f, Color(0xFFC5D1DC))
                listOf(Offset(w * 0.34f, h * 0.72f), Offset(w * 0.50f, h * 0.81f), Offset(w * 0.66f, h * 0.72f)).forEach { pt ->
                    drawClaySphere(pt, w * 0.056f, Color.White)
                }
            }

            SortSpaceVisualToken.WEATHER_PUDDLES -> {
                drawClayOval(Offset(w * 0.12f, h * 0.52f), Size(w * 0.76f, h * 0.32f), Color(0xFF4CC9F0), highlightAlpha = 0.25f)
                drawOval(Color(0xFFADE8F4), Offset(w * 0.25f, h * 0.58f), Size(w * 0.50f, h * 0.18f))
                drawClaySphere(Offset(w * 0.30f, h * 0.37f), w * 0.048f, Color(0xFF4CC9F0))
                drawClaySphere(Offset(w * 0.50f, h * 0.30f), w * 0.042f, Color(0xFF74C0FC))
                drawClaySphere(Offset(w * 0.70f, h * 0.36f), w * 0.048f, Color(0xFF4CC9F0))
            }

            SortSpaceVisualToken.GEAR_UMBRELLA -> {
                val stickW = (w * 0.055f).coerceAtLeast(1.8f)
                drawLine(Color(0xFF8D5B38), Offset(cx, h * 0.45f), Offset(cx, h * 0.81f), strokeWidth = stickW, cap = StrokeCap.Round)
                drawArc(
                    color = Color(0xFF8D5B38),
                    startAngle = 0f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(cx, h * 0.75f),
                    size = Size(w * 0.12f, h * 0.11f),
                    style = Stroke(width = stickW * 0.9f, cap = StrokeCap.Round)
                )
                drawArc(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFFEA9F), Color(0xFFFFCA3A), Color(0xFFE09F24)),
                        center = Offset(w * 0.40f, h * 0.28f),
                        radius = (w * 0.48f).coerceAtLeast(1f)
                    ),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(w * 0.14f, h * 0.18f),
                    size = Size(w * 0.72f, h * 0.58f)
                )
                drawArc(
                    color = Color.White.copy(alpha = 0.25f),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(w * 0.33f, h * 0.19f),
                    size = Size(w * 0.34f, h * 0.57f)
                )
                drawClaySphere(Offset(cx, h * 0.16f), w * 0.042f, Color(0xFFE76F51))
            }

            SortSpaceVisualToken.GEAR_SUN_HAT -> {
                drawPictureBookGroundShadow(cx, h * 0.84f, w * 0.72f, h * 0.08f, alpha = 0.15f)
                drawClayOval(Offset(w * 0.11f, h * 0.54f), Size(w * 0.78f, h * 0.22f), Color(0xFFF6C65B))
                drawArc(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFFE599), Color(0xFFF4A261), Color(0xFFD97932)),
                        center = Offset(w * 0.42f, h * 0.36f),
                        radius = (w * 0.38f).coerceAtLeast(1f)
                    ),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(w * 0.25f, h * 0.26f),
                    size = Size(w * 0.50f, h * 0.54f)
                )
                drawRoundRect(Color(0xFFEF5B5B), Offset(w * 0.26f, h * 0.49f), Size(w * 0.48f, h * 0.08f), CornerRadius(w * 0.04f, w * 0.04f))
            }

            SortSpaceVisualToken.GEAR_WARM_SCARF -> {
                drawPictureBookGroundShadow(cx, h * 0.90f, w * 0.62f, h * 0.08f, alpha = 0.15f)
                drawClayRoundBlock(Offset(w * 0.53f, h * 0.48f), Size(w * 0.21f, h * 0.34f), Color(0xFFD62828), w * 0.06f)
                val fringeW = (w * 0.024f).coerceAtLeast(1.1f)
                listOf(0.56f, 0.635f, 0.71f).forEach { fx ->
                    drawLine(Color(0xFFFFE599), Offset(w * fx, h * 0.80f), Offset(w * fx, h * 0.88f), fringeW, StrokeCap.Round)
                }
                drawClayRoundBlock(Offset(w * 0.17f, h * 0.33f), Size(w * 0.66f, h * 0.23f), Color(0xFFEF5B5B), w * 0.10f)
                drawRoundRect(Color(0xFFFFE599).copy(alpha = 0.55f), Offset(w * 0.23f, h * 0.42f), Size(w * 0.54f, h * 0.05f), CornerRadius(w * 0.025f, w * 0.025f))
            }

            SortSpaceVisualToken.GEAR_RAIN_BOOTS -> {
                drawPictureBookGroundShadow(cx, h * 0.86f, w * 0.72f, h * 0.08f, alpha = 0.16f)
                val bootYellow = Color(0xFFFFB703)
                val bootSole = Color(0xFFD97706)
                listOf(w * 0.16f, w * 0.54f).forEach { sx ->
                    drawClayRoundBlock(Offset(sx, h * 0.25f), Size(w * 0.21f, h * 0.48f), bootYellow, w * 0.07f)
                    drawClayRoundBlock(Offset(sx, h * 0.55f), Size(w * 0.32f, h * 0.22f), bootYellow, w * 0.09f)
                    drawRoundRect(Color(0xFFFFF3B0), Offset(sx - w * 0.01f, h * 0.23f), Size(w * 0.23f, h * 0.065f), CornerRadius(w * 0.03f, w * 0.03f))
                    drawRoundRect(bootSole, Offset(sx - w * 0.01f, h * 0.72f), Size(w * 0.34f, h * 0.065f), CornerRadius(w * 0.03f, w * 0.03f))
                }
            }
        }
    }
}

internal fun buildSortSpaceRounds(
    mode: SortSpaceMode,
    seed: Int = 0,
    isQuickReview: Boolean = false
): List<SortSpaceRound> {
    val rng = Random(seed xor mode.ordinal * 61717)

    val (guided, quizPool) = when (mode) {
        SortSpaceMode.BIG_SMALL_UMBRELLA -> {
            val g = SortSpaceRound(
                id = "bs_g1", isGuided = true,
                centerDisplay = SortSpaceVisualToken.ANIMAL_BIG_ELEPHANT,
                targetOption = SortSpaceVisualToken.ITEM_GIANT_UMBRELLA,
                options = listOf(SortSpaceVisualToken.ITEM_GIANT_UMBRELLA, SortSpaceVisualToken.ITEM_MINI_UMBRELLA).shuffled(rng),
                titlePrompt = LocalizedText("下大雨啦，帮大象选一把【大雨伞】！", "Pick the BIG Umbrella for Elephant!"),
                spokenPrompt = LocalizedText("跟着小箭头，给大大的大象选一把最大的大雨伞吧！", "Follow the arrow and pick the giant umbrella for Big Elephant!")
            )
            val qPool = listOf(
                SortSpaceRound(
                    id = "bs_q1", isGuided = false,
                    centerDisplay = SortSpaceVisualToken.ANIMAL_TINY_MOUSE,
                    targetOption = SortSpaceVisualToken.ITEM_MINI_UMBRELLA,
                    options = listOf(SortSpaceVisualToken.ITEM_GIANT_UMBRELLA, SortSpaceVisualToken.ITEM_MINI_UMBRELLA).shuffled(rng),
                    titlePrompt = LocalizedText("小老鼠出门啦，哪把是它的【小雨伞】？", "Which one is Tiny Mouse's MINI Umbrella?"),
                    spokenPrompt = LocalizedText("小小的小老鼠出门啦，哪一把才是它的小雨伞呢？", "Tiny Mouse is going out! Which one is the little mini umbrella?")
                ),
                SortSpaceRound(
                    id = "bs_q2", isGuided = false,
                    centerDisplay = SortSpaceVisualToken.ANIMAL_BIG_ELEPHANT,
                    targetOption = SortSpaceVisualToken.ITEM_GIANT_STOOL,
                    options = listOf(SortSpaceVisualToken.ITEM_MINI_STOOL, SortSpaceVisualToken.ITEM_GIANT_STOOL).shuffled(rng),
                    titlePrompt = LocalizedText("大象想坐下休息，选哪个【大木凳】？", "Pick the BIG Stool for Elephant!"),
                    spokenPrompt = LocalizedText("大象走累了想坐下，帮大象选一个大大的木凳子吧！", "Big Elephant wants to sit down! Pick the big wide stool for Elephant!")
                ),
                SortSpaceRound(
                    id = "bs_q3", isGuided = false,
                    centerDisplay = SortSpaceVisualToken.ANIMAL_TINY_MOUSE,
                    targetOption = SortSpaceVisualToken.ITEM_MINI_STOOL,
                    options = listOf(SortSpaceVisualToken.ITEM_GIANT_STOOL, SortSpaceVisualToken.ITEM_MINI_STOOL).shuffled(rng),
                    titlePrompt = LocalizedText("小老鼠也想坐板凳，选哪个【小木凳】？", "Pick the TINY Stool for Mouse!"),
                    spokenPrompt = LocalizedText("小老鼠也想坐板凳休息，哪个才是它的小小木板凳？", "Tiny Mouse wants to sit too! Which one is the tiny wooden stool?")
                ),
                SortSpaceRound(
                    id = "bs_q4", isGuided = false,
                    centerDisplay = SortSpaceVisualToken.ANIMAL_BIG_ELEPHANT,
                    targetOption = SortSpaceVisualToken.ITEM_GIANT_HAT,
                    options = listOf(SortSpaceVisualToken.ITEM_GIANT_HAT, SortSpaceVisualToken.ITEM_MINI_HAT).shuffled(rng),
                    titlePrompt = LocalizedText("出大太阳啦，帮大象选【大宽边帽】！", "Sunny day! Pick the GIANT Hat for Elephant!"),
                    spokenPrompt = LocalizedText("出大太阳啦，帮大大的大象选一顶大大的宽边帽吧！", "Sunny day! Pick the giant wide hat for Big Elephant!")
                )
            )
            g to qPool
        }

        SortSpaceMode.TOY_FRUIT_SORT -> {
            val bins = listOf(SortSpaceVisualToken.BIN_FRUIT_BASKET, SortSpaceVisualToken.BIN_TOY_CHEST)
            val g = SortSpaceRound(
                id = "sf_g1", isGuided = true,
                centerDisplay = SortSpaceVisualToken.ITEM_YELLOW_BANANA,
                targetOption = SortSpaceVisualToken.BIN_FRUIT_BASKET,
                options = bins.shuffled(rng),
                titlePrompt = LocalizedText("香甜的黄香蕉，该放进哪个箱子？", "Where does the Banana belong?"),
                spokenPrompt = LocalizedText("香蕉是能吃的水果，跟着小箭头放进水果篮箱吧！", "Banana is a fruit to eat—put it in the Fruit Basket!")
            )
            val qPool = listOf(
                SortSpaceRound(
                    id = "sf_q1", isGuided = false,
                    centerDisplay = SortSpaceVisualToken.ITEM_TOY_CAR,
                    targetOption = SortSpaceVisualToken.BIN_TOY_CHEST,
                    options = bins.shuffled(rng),
                    titlePrompt = LocalizedText("嘀嘀小汽车，该收进哪个箱子？", "Where does the Toy Car belong?"),
                    spokenPrompt = LocalizedText("玩具小汽车是用来玩的，应该收进水果篮还是玩具木箱呢？", "Where should we put the Toy Car?")
                ),
                SortSpaceRound(
                    id = "sf_q2", isGuided = false,
                    centerDisplay = SortSpaceVisualToken.ITEM_TOY_BLOCKS,
                    targetOption = SortSpaceVisualToken.BIN_TOY_CHEST,
                    options = bins.shuffled(rng),
                    titlePrompt = LocalizedText("彩色积木玩完啦，收进哪里？", "Where do the Toy Blocks go?"),
                    spokenPrompt = LocalizedText("把彩色积木收进正确的箱子里吧！", "Put the Toy Blocks away in the right box!")
                ),
                SortSpaceRound(
                    id = "sf_q3", isGuided = false,
                    centerDisplay = SortSpaceVisualToken.ITEM_RED_APPLE,
                    targetOption = SortSpaceVisualToken.BIN_FRUIT_BASKET,
                    options = bins.shuffled(rng),
                    titlePrompt = LocalizedText("脆脆的红苹果，应该放进哪个篮子？", "Where does the Red Apple go?"),
                    spokenPrompt = LocalizedText("甜甜的红苹果是水果，应该放进哪个篮子里呢？", "Sweet Red Apple is a fruit to eat, which basket does it go in?")
                ),
                SortSpaceRound(
                    id = "sf_q4", isGuided = false,
                    centerDisplay = SortSpaceVisualToken.ITEM_PURPLE_GRAPE,
                    targetOption = SortSpaceVisualToken.BIN_FRUIT_BASKET,
                    options = bins.shuffled(rng),
                    titlePrompt = LocalizedText("一串串紫葡萄，该放进哪个箱子？", "Where do the Purple Grapes belong?"),
                    spokenPrompt = LocalizedText("一串串紫葡萄洗干净啦，该放进水果篮还是玩具箱？", "Juicy purple grapes are ready, fruit basket or toy chest?")
                ),
                SortSpaceRound(
                    id = "sf_q5", isGuided = false,
                    centerDisplay = SortSpaceVisualToken.ITEM_TEDDY_PLUSH,
                    targetOption = SortSpaceVisualToken.BIN_TOY_CHEST,
                    options = bins.shuffled(rng),
                    titlePrompt = LocalizedText("毛绒玩具小熊玩完啦，收进哪里？", "Where does the Plush Teddy go?"),
                    spokenPrompt = LocalizedText("软乎乎的玩具小熊玩完啦，该收进哪个箱子？", "Playtime is over, where should we put the Plush Teddy Toy?")
                ),
                SortSpaceRound(
                    id = "sf_q6", isGuided = false,
                    centerDisplay = SortSpaceVisualToken.ITEM_TOY_DRUM,
                    targetOption = SortSpaceVisualToken.BIN_TOY_CHEST,
                    options = bins.shuffled(rng),
                    titlePrompt = LocalizedText("咚咚响的玩具小花鼓，收进哪里？", "Where does the Toy Drum belong?"),
                    spokenPrompt = LocalizedText("咚咚响的玩具小花鼓，应该收进哪个箱子里呢？", "Where does the little Toy Drum belong?")
                )
            )
            g to qPool
        }

        SortSpaceMode.UP_DOWN_IN_OUT -> {
            val g = SortSpaceRound(
                id = "sp_g1", isGuided = true, centerDisplay = null,
                targetOption = SortSpaceVisualToken.SCENE_BIRD_UP_TREE,
                options = listOf(SortSpaceVisualToken.SCENE_BIRD_UP_TREE, SortSpaceVisualToken.SCENE_BIRD_UNDER_TREE),
                titlePrompt = LocalizedText("找一找：哪只小鸟在大树【上面】？", "Which bird is UP in the tree?"),
                spokenPrompt = LocalizedText("看左边这幅画，小鸟停在高高的树冠上面！", "Pick the bird sitting UP on top of the tree!")
            )
            val qPool = listOf(
                SortSpaceRound(
                    id = "sp_q1", isGuided = false, centerDisplay = null,
                    targetOption = SortSpaceVisualToken.SCENE_DOG_INSIDE_HOUSE,
                    options = listOf(SortSpaceVisualToken.SCENE_DOG_OUTSIDE_HOUSE, SortSpaceVisualToken.SCENE_DOG_INSIDE_HOUSE).shuffled(rng),
                    titlePrompt = LocalizedText("找一找：哪只小狗躲在木屋【里面】？", "Which puppy is INSIDE the doghouse?"),
                    spokenPrompt = LocalizedText("仔细看，哪一幅图里的小狗躲在木屋门洞里面呢？", "Which picture shows Puppy INSIDE the house?")
                ),
                SortSpaceRound(
                    id = "sp_q2", isGuided = false, centerDisplay = null,
                    targetOption = SortSpaceVisualToken.SCENE_BIRD_UNDER_TREE,
                    options = listOf(SortSpaceVisualToken.SCENE_BIRD_UP_TREE, SortSpaceVisualToken.SCENE_BIRD_UNDER_TREE).shuffled(rng),
                    titlePrompt = LocalizedText("这次找：哪只小鸟在大树【下面】？", "Now find: Which bird is UNDER the tree?"),
                    spokenPrompt = LocalizedText("找一找，哪只蓝小鸟站在大树下面的草地上呢？", "Which bird is standing UNDER the tree?")
                ),
                SortSpaceRound(
                    id = "sp_q3", isGuided = false, centerDisplay = null,
                    targetOption = SortSpaceVisualToken.SCENE_DOG_OUTSIDE_HOUSE,
                    options = listOf(SortSpaceVisualToken.SCENE_DOG_INSIDE_HOUSE, SortSpaceVisualToken.SCENE_DOG_OUTSIDE_HOUSE).shuffled(rng),
                    titlePrompt = LocalizedText("找一找：哪只小狗在木屋【外面】？", "Which puppy is OUTSIDE the house?"),
                    spokenPrompt = LocalizedText("找一找：哪只小狗跑到木屋【外面】的草地玩啦？", "Which picture shows Puppy playing OUTSIDE the house?")
                ),
                SortSpaceRound(
                    id = "sp_q4", isGuided = false, centerDisplay = null,
                    targetOption = SortSpaceVisualToken.SCENE_CAT_ON_TABLE,
                    options = listOf(SortSpaceVisualToken.SCENE_CAT_ON_TABLE, SortSpaceVisualToken.SCENE_CAT_UNDER_TABLE).shuffled(rng),
                    titlePrompt = LocalizedText("喵呜！哪只小猫趴在木桌【上面】？", "Which kitty is ON TOP of the table?"),
                    spokenPrompt = LocalizedText("喵呜！哪只小猫咪趴在木桌【上面】晒太阳？", "Meow! Which kitty is resting ON TOP of the table?")
                ),
                SortSpaceRound(
                    id = "sp_q5", isGuided = false, centerDisplay = null,
                    targetOption = SortSpaceVisualToken.SCENE_CAT_UNDER_TABLE,
                    options = listOf(SortSpaceVisualToken.SCENE_CAT_ON_TABLE, SortSpaceVisualToken.SCENE_CAT_UNDER_TABLE).shuffled(rng),
                    titlePrompt = LocalizedText("找一找：哪只小猫躲在木桌【下面】？", "Which kitty is UNDER the table?"),
                    spokenPrompt = LocalizedText("找一找：哪只小猫咪钻到木桌【下面】捉迷藏啦？", "Which kitty is hiding UNDER the wooden table?")
                )
            )
            g to qPool
        }

        SortSpaceMode.WEATHER_OUTFIT -> {
            val allGears = listOf(
                SortSpaceVisualToken.GEAR_UMBRELLA,
                SortSpaceVisualToken.GEAR_SUN_HAT,
                SortSpaceVisualToken.GEAR_WARM_SCARF,
                SortSpaceVisualToken.GEAR_RAIN_BOOTS
            )
            fun gearTrio(target: SortSpaceVisualToken, banned: SortSpaceVisualToken? = null): List<SortSpaceVisualToken> {
                val others = allGears.filter { it != target && it != banned }.shuffled(rng).take(2)
                return (listOf(target) + others).shuffled(rng)
            }

            val g = SortSpaceRound(
                id = "wo_g1", isGuided = true,
                centerDisplay = SortSpaceVisualToken.WEATHER_RAINY,
                targetOption = SortSpaceVisualToken.GEAR_UMBRELLA,
                options = gearTrio(SortSpaceVisualToken.GEAR_UMBRELLA, banned = SortSpaceVisualToken.GEAR_RAIN_BOOTS),
                titlePrompt = LocalizedText("哗啦啦下雨啦，出门带什么？", "It's raining! What should we bring?"),
                spokenPrompt = LocalizedText("下雨天出门，要带小黄雨伞才不会淋湿哦！", "Bring the yellow umbrella on a rainy day!")
            )
            val qPool = listOf(
                SortSpaceRound(
                    id = "wo_q1", isGuided = false,
                    centerDisplay = SortSpaceVisualToken.WEATHER_SUNNY,
                    targetOption = SortSpaceVisualToken.GEAR_SUN_HAT,
                    options = gearTrio(SortSpaceVisualToken.GEAR_SUN_HAT),
                    titlePrompt = LocalizedText("大太阳晒得暖洋洋，戴什么遮阳？", "Bright sunny day! What should we wear?"),
                    spokenPrompt = LocalizedText("大晴天太阳好晒呀，选一顶遮阳草帽戴上吧！", "Pick the straw sun hat for a bright sunny day!")
                ),
                SortSpaceRound(
                    id = "wo_q2", isGuided = false,
                    centerDisplay = SortSpaceVisualToken.WEATHER_SNOWY,
                    targetOption = SortSpaceVisualToken.GEAR_WARM_SCARF,
                    options = gearTrio(SortSpaceVisualToken.GEAR_WARM_SCARF),
                    titlePrompt = LocalizedText("下雪天好冷呀，戴什么最暖和？", "Cold snowy day! What keeps us warm?"),
                    spokenPrompt = LocalizedText("飘雪花了好冷呀，快选暖和的红围巾围上吧！", "Pick the warm red scarf for a snowy day!")
                ),
                SortSpaceRound(
                    id = "wo_q3", isGuided = false,
                    centerDisplay = SortSpaceVisualToken.WEATHER_PUDDLES,
                    targetOption = SortSpaceVisualToken.GEAR_RAIN_BOOTS,
                    options = gearTrio(SortSpaceVisualToken.GEAR_RAIN_BOOTS, banned = SortSpaceVisualToken.GEAR_UMBRELLA),
                    titlePrompt = LocalizedText("地上有小水坑，穿什么鞋子踩水？", "Rain puddles! What boots keep feet dry?"),
                    spokenPrompt = LocalizedText("地上有好多小水坑，穿哪双防水雨靴去踩水最合适？", "Splashy rain puddles outside! Pick the waterproof rain boots!")
                ),
                SortSpaceRound(
                    id = "wo_q4", isGuided = false,
                    centerDisplay = SortSpaceVisualToken.WEATHER_RAINY,
                    targetOption = SortSpaceVisualToken.GEAR_UMBRELLA,
                    options = gearTrio(SortSpaceVisualToken.GEAR_UMBRELLA, banned = SortSpaceVisualToken.GEAR_RAIN_BOOTS),
                    titlePrompt = LocalizedText("哗啦啦又下雨啦，选哪把雨伞？", "Raining outside! Pick the umbrella!"),
                    spokenPrompt = LocalizedText("哗啦啦又下雨啦，选一把小黄雨伞带出门吧！", "It is raining outside! Pick the yellow umbrella to stay dry!")
                )
            )
            g to qPool
        }

        SortSpaceMode.ALL_AROUND_GALA -> {
            val bins = listOf(SortSpaceVisualToken.BIN_FRUIT_BASKET, SortSpaceVisualToken.BIN_TOY_CHEST)
            val g = SortSpaceRound(
                id = "sf_g1", isGuided = true,
                centerDisplay = SortSpaceVisualToken.ITEM_YELLOW_BANANA,
                targetOption = SortSpaceVisualToken.BIN_FRUIT_BASKET,
                options = bins.shuffled(rng),
                titlePrompt = LocalizedText("香甜的黄香蕉，该放进哪个箱子？", "Where does the Banana belong?"),
                spokenPrompt = LocalizedText("香蕉是能吃的水果，跟着小箭头放进水果篮箱吧！", "Banana is a fruit to eat—put it in the Fruit Basket!")
            )
            val qPool = listOf(
                SortSpaceRound(
                    id = "bs_q2", isGuided = false,
                    centerDisplay = SortSpaceVisualToken.ANIMAL_BIG_ELEPHANT,
                    targetOption = SortSpaceVisualToken.ITEM_GIANT_STOOL,
                    options = listOf(SortSpaceVisualToken.ITEM_MINI_STOOL, SortSpaceVisualToken.ITEM_GIANT_STOOL).shuffled(rng),
                    titlePrompt = LocalizedText("大象想坐下休息，选哪个【大木凳】？", "Pick the BIG Stool for Elephant!"),
                    spokenPrompt = LocalizedText("大象走累了想坐下，帮大象选一个大大的木凳子吧！", "Big Elephant wants to sit down! Pick the big wide stool for Elephant!")
                ),
                SortSpaceRound(
                    id = "sf_q5", isGuided = false,
                    centerDisplay = SortSpaceVisualToken.ITEM_TEDDY_PLUSH,
                    targetOption = SortSpaceVisualToken.BIN_TOY_CHEST,
                    options = bins.shuffled(rng),
                    titlePrompt = LocalizedText("毛绒玩具小熊玩完啦，收进哪里？", "Where does the Plush Teddy go?"),
                    spokenPrompt = LocalizedText("软乎乎的玩具小熊玩完啦，该收进哪个箱子？", "Playtime is over, where should we put the Plush Teddy Toy?")
                ),
                SortSpaceRound(
                    id = "sp_q4", isGuided = false, centerDisplay = null,
                    targetOption = SortSpaceVisualToken.SCENE_CAT_ON_TABLE,
                    options = listOf(SortSpaceVisualToken.SCENE_CAT_ON_TABLE, SortSpaceVisualToken.SCENE_CAT_UNDER_TABLE).shuffled(rng),
                    titlePrompt = LocalizedText("喵呜！哪只小猫趴在木桌【上面】？", "Which kitty is ON TOP of the table?"),
                    spokenPrompt = LocalizedText("喵呜！哪只小猫咪趴在木桌【上面】晒太阳？", "Meow! Which kitty is resting ON TOP of the table?")
                ),
                SortSpaceRound(
                    id = "sp_q1", isGuided = false, centerDisplay = null,
                    targetOption = SortSpaceVisualToken.SCENE_DOG_INSIDE_HOUSE,
                    options = listOf(SortSpaceVisualToken.SCENE_DOG_OUTSIDE_HOUSE, SortSpaceVisualToken.SCENE_DOG_INSIDE_HOUSE).shuffled(rng),
                    titlePrompt = LocalizedText("找一找：哪只小狗躲在木屋【里面】？", "Which puppy is INSIDE the doghouse?"),
                    spokenPrompt = LocalizedText("仔细看，哪一幅图里的小狗躲在木屋门洞里面呢？", "Which picture shows Puppy INSIDE the house?")
                ),
                SortSpaceRound(
                    id = "wo_q3", isGuided = false,
                    centerDisplay = SortSpaceVisualToken.WEATHER_PUDDLES,
                    targetOption = SortSpaceVisualToken.GEAR_RAIN_BOOTS,
                    options = listOf(SortSpaceVisualToken.GEAR_RAIN_BOOTS, SortSpaceVisualToken.GEAR_SUN_HAT, SortSpaceVisualToken.GEAR_WARM_SCARF).shuffled(rng),
                    titlePrompt = LocalizedText("地上有小水坑，穿什么鞋子踩水？", "Rain puddles! What boots keep feet dry?"),
                    spokenPrompt = LocalizedText("地上有好多小水坑，穿哪双防水雨靴去踩水最合适？", "Splashy rain puddles outside! Pick the waterproof rain boots!")
                )
            )
            g to qPool
        }
    }

    val takeCount = if (mode == SortSpaceMode.ALL_AROUND_GALA) 4 else 3
    val sampledQuizzes = quizPool.shuffled(rng).take(takeCount)
    return if (isQuickReview) sampledQuizzes else listOf(guided) + sampledQuizzes
}
