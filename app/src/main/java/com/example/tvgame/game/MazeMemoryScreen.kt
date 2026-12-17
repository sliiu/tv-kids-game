package com.example.tvgame.game

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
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
import com.example.tvgame.ui.components.LocalDailySessionContext
import com.example.tvgame.ui.components.MascotPromptBubble
import com.example.tvgame.ui.components.RemoteGuideBar
import com.example.tvgame.ui.components.RotatingSunburst
import com.example.tvgame.ui.components.StickerRewardStage
import com.example.tvgame.ui.components.StorybookSymbolText
import com.example.tvgame.ui.components.StorybookTvScaffold
import com.example.tvgame.ui.components.TeachStageStep
import com.example.tvgame.ui.components.TeachStageStrip
import com.example.tvgame.ui.components.ToyFocusCard
import com.example.tvgame.voice.VoiceChoiceGroup
import com.example.tvgame.ui.components.drawClayOval
import com.example.tvgame.ui.components.drawClayRoundBlock
import com.example.tvgame.ui.components.drawClaySphere
import com.example.tvgame.ui.components.drawFruitStemAndLeaf
import com.example.tvgame.ui.components.drawPictureBookGroundShadow
import com.example.tvgame.ui.theme.CreamBorder
import com.example.tvgame.ui.theme.CreamCard
import com.example.tvgame.ui.theme.FocusRingGold
import com.example.tvgame.ui.theme.LocalDeviceFormFactor
import com.example.tvgame.ui.theme.OutlineWarm
import com.example.tvgame.ui.theme.StarGold
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.random.Random

enum class Age56MazeMemoryMode {
    /** D2：森林寻宝走迷宫（遥控器 ▲ ▼ ◀ ▶ 直接操控小熊绕开岩石拿蜂蜜罐） */
    FOREST_DPAD_MAZE,
    /** D6：松鼠店员记订单（短时听觉+视觉工作记忆：幕布拉上后选出点单组合） */
    SHOP_MEMORY_ORDER,
    /** D11：小熊编程三步走（预排/补全 3 个方向指令，按 OK 自动逐步执行） */
    CODE_BEAR_3STEP
}

enum class StepDir(val symbol: String, val dr: Int, val dc: Int, val spoken: LocalizedText) {
    UP("▲", -1, 0, LocalizedText("向上", "Up", "うえ", "위로")),
    DOWN("▼", 1, 0, LocalizedText("向下", "Down", "した", "아래로")),
    LEFT("◀", 0, -1, LocalizedText("向左", "Left", "ひだり", "왼쪽")),
    RIGHT("▶", 0, 1, LocalizedText("向右", "Right", "みぎ", "오른쪽"));

    val audioKey: String
        get() = "maze_dir_${name.lowercase()}"
}

enum class ShopGood(val shortKey: String, val color: Color, val spoken: LocalizedText) {
    RED_APPLE("apple", Color(0xFFEF5B5B), LocalizedText("红苹果", "Apple", "りんご", "사과")),
    YELLOW_BANANA("banana", Color(0xFFF6C65B), LocalizedText("黄香蕉", "Banana", "バナナ", "바나나")),
    BLUE_MILK("milk", Color(0xFF3CAED8), LocalizedText("蓝牛奶", "Milk", "ミルク", "우유")),
    ORANGE_CARROT("carrot", Color(0xFFFF8C42), LocalizedText("胡萝卜", "Carrot", "にんじん", "당근"))
}

internal data class ForestMazeMap(
    val id: String,
    val isGuided: Boolean,
    val rows: Int = 4,
    val cols: Int = 4,
    val start: Pair<Int, Int>,
    val goal: Pair<Int, Int>,
    val rocks: Set<Pair<Int, Int>>,
    val hintFootprints: Set<Pair<Int, Int>> = emptySet()
)

internal data class ShopOrderRound(
    val id: String,
    val isGuided: Boolean,
    val targetOrder: List<ShopGood>,
    val trayOptions: List<List<ShopGood>>,
    val promptRawKey: String
)

internal data class CodeBearPuzzle(
    val id: String,
    val isGuided: Boolean,
    val start: Pair<Int, Int>,
    val goal: Pair<Int, Int>,
    val rocks: Set<Pair<Int, Int>>,
    val fullProgram: List<StepDir>,
    val missingIndex: Int,
    val options: List<StepDir>
)

private val MazeGreen = Color(0xFF43AA8B)

internal fun buildForestMazeMaps(
    seed: Int = 0,
    isQuickReview: Boolean = false
): List<ForestMazeMap> {
    val rng = Random(seed xor 104729)
    val guidedPool = listOf(
        ForestMazeMap(
            id = "mz_g1", isGuided = true,
            start = 0 to 0, goal = 2 to 2,
            rocks = setOf(0 to 2, 1 to 0, 2 to 1),
            hintFootprints = setOf(0 to 1, 1 to 1, 1 to 2)
        ),
        ForestMazeMap(
            id = "mz_g2", isGuided = true,
            start = 0 to 2, goal = 2 to 0,
            rocks = setOf(0 to 0, 1 to 2, 2 to 2),
            hintFootprints = setOf(0 to 1, 1 to 1, 1 to 0)
        )
    )
    val quizPool = listOf(
        ForestMazeMap(
            id = "mz_q1", isGuided = false,
            start = 0 to 0, goal = 3 to 3,
            rocks = setOf(0 to 2, 1 to 1, 2 to 3, 3 to 1)
        ),
        ForestMazeMap(
            id = "mz_q2", isGuided = false,
            start = 3 to 0, goal = 0 to 3,
            rocks = setOf(2 to 0, 2 to 2, 1 to 1, 0 to 2)
        ),
        ForestMazeMap(
            id = "mz_q3", isGuided = false,
            start = 0 to 3, goal = 3 to 0,
            rocks = setOf(0 to 1, 1 to 3, 2 to 1, 3 to 2)
        ),
        ForestMazeMap(
            id = "mz_q4", isGuided = false,
            start = 3 to 3, goal = 0 to 0,
            rocks = setOf(3 to 1, 2 to 2, 1 to 0, 0 to 2)
        ),
        ForestMazeMap(
            id = "mz_q5", isGuided = false,
            start = 1 to 0, goal = 2 to 3,
            rocks = setOf(1 to 1, 2 to 1, 0 to 3, 3 to 2)
        )
    )
    val sampled = quizPool.shuffled(rng).take(3)
    return if (isQuickReview) sampled else listOf(guidedPool.random(rng)) + sampled
}

internal fun buildShopOrderRounds(
    seed: Int = 0,
    isQuickReview: Boolean = false
): List<ShopOrderRound> {
    val rng = Random(seed xor 115249)
    val guided = ShopOrderRound(
        id = "shop_g1",
        isGuided = true,
        targetOrder = listOf(ShopGood.RED_APPLE, ShopGood.BLUE_MILK),
        trayOptions = listOf(
            listOf(ShopGood.RED_APPLE, ShopGood.BLUE_MILK),
            listOf(ShopGood.YELLOW_BANANA, ShopGood.BLUE_MILK),
            listOf(ShopGood.RED_APPLE, ShopGood.ORANGE_CARROT)
        ).shuffled(rng),
        promptRawKey = "maze_shop_g1_prompt"
    )
    val quizPool = listOf(
        ShopOrderRound(
            id = "shop_q1",
            isGuided = false,
            targetOrder = listOf(ShopGood.YELLOW_BANANA, ShopGood.ORANGE_CARROT),
            trayOptions = listOf(
                listOf(ShopGood.RED_APPLE, ShopGood.ORANGE_CARROT),
                listOf(ShopGood.YELLOW_BANANA, ShopGood.ORANGE_CARROT),
                listOf(ShopGood.YELLOW_BANANA, ShopGood.BLUE_MILK)
            ).shuffled(rng),
            promptRawKey = "maze_shop_q1_prompt"
        ),
        ShopOrderRound(
            id = "shop_q2",
            isGuided = false,
            targetOrder = listOf(ShopGood.RED_APPLE, ShopGood.YELLOW_BANANA, ShopGood.BLUE_MILK),
            trayOptions = listOf(
                listOf(ShopGood.RED_APPLE, ShopGood.ORANGE_CARROT, ShopGood.BLUE_MILK),
                listOf(ShopGood.YELLOW_BANANA, ShopGood.BLUE_MILK, ShopGood.ORANGE_CARROT),
                listOf(ShopGood.RED_APPLE, ShopGood.YELLOW_BANANA, ShopGood.BLUE_MILK)
            ).shuffled(rng),
            promptRawKey = "maze_shop_q2_prompt"
        ),
        ShopOrderRound(
            id = "shop_q3",
            isGuided = false,
            targetOrder = listOf(ShopGood.RED_APPLE, ShopGood.YELLOW_BANANA),
            trayOptions = listOf(
                listOf(ShopGood.RED_APPLE, ShopGood.YELLOW_BANANA),
                listOf(ShopGood.RED_APPLE, ShopGood.BLUE_MILK),
                listOf(ShopGood.YELLOW_BANANA, ShopGood.ORANGE_CARROT)
            ).shuffled(rng),
            promptRawKey = "maze_shop_q3_prompt"
        ),
        ShopOrderRound(
            id = "shop_q4",
            isGuided = false,
            targetOrder = listOf(ShopGood.ORANGE_CARROT, ShopGood.BLUE_MILK),
            trayOptions = listOf(
                listOf(ShopGood.ORANGE_CARROT, ShopGood.BLUE_MILK),
                listOf(ShopGood.RED_APPLE, ShopGood.ORANGE_CARROT),
                listOf(ShopGood.YELLOW_BANANA, ShopGood.BLUE_MILK)
            ).shuffled(rng),
            promptRawKey = "maze_shop_q4_prompt"
        ),
        ShopOrderRound(
            id = "shop_q5",
            isGuided = false,
            targetOrder = listOf(ShopGood.YELLOW_BANANA, ShopGood.ORANGE_CARROT, ShopGood.RED_APPLE),
            trayOptions = listOf(
                listOf(ShopGood.YELLOW_BANANA, ShopGood.ORANGE_CARROT, ShopGood.RED_APPLE),
                listOf(ShopGood.RED_APPLE, ShopGood.ORANGE_CARROT, ShopGood.BLUE_MILK),
                listOf(ShopGood.YELLOW_BANANA, ShopGood.BLUE_MILK, ShopGood.ORANGE_CARROT)
            ).shuffled(rng),
            promptRawKey = "maze_shop_q5_prompt"
        )
    )
    val sampled = quizPool.shuffled(rng).take(3)
    return if (isQuickReview) sampled else listOf(guided) + sampled
}

internal fun buildCodeBearPuzzles(
    seed: Int = 0,
    isQuickReview: Boolean = false
): List<CodeBearPuzzle> {
    val rng = Random(seed xor 126973)
    fun dirOpts(target: StepDir): List<StepDir> =
        (listOf(target) + StepDir.entries.filter { it != target }.shuffled(rng).take(2)).shuffled(rng)

    val guided = CodeBearPuzzle(
        id = "cb_g1", isGuided = true,
        start = 0 to 0, goal = 1 to 2, rocks = setOf(0 to 2, 1 to 0),
        fullProgram = listOf(StepDir.RIGHT, StepDir.DOWN, StepDir.RIGHT),
        missingIndex = 2,
        options = dirOpts(StepDir.RIGHT)
    )
    val quizPool = listOf(
        CodeBearPuzzle(
            id = "cb_q1", isGuided = false,
            start = 2 to 0, goal = 0 to 1, rocks = setOf(1 to 1, 2 to 1),
            fullProgram = listOf(StepDir.UP, StepDir.UP, StepDir.RIGHT),
            missingIndex = 2,
            options = dirOpts(StepDir.RIGHT)
        ),
        CodeBearPuzzle(
            id = "cb_q2", isGuided = false,
            start = 0 to 2, goal = 2 to 1, rocks = setOf(0 to 1, 1 to 1),
            fullProgram = listOf(StepDir.DOWN, StepDir.DOWN, StepDir.LEFT),
            missingIndex = 2,
            options = dirOpts(StepDir.LEFT)
        ),
        CodeBearPuzzle(
            id = "cb_q3", isGuided = false,
            start = 2 to 2, goal = 1 to 0, rocks = setOf(2 to 0, 1 to 2),
            fullProgram = listOf(StepDir.LEFT, StepDir.UP, StepDir.LEFT),
            missingIndex = 1,
            options = dirOpts(StepDir.UP)
        ),
        CodeBearPuzzle(
            id = "cb_q4", isGuided = false,
            start = 0 to 1, goal = 2 to 2, rocks = setOf(0 to 2, 2 to 1),
            fullProgram = listOf(StepDir.DOWN, StepDir.RIGHT, StepDir.DOWN),
            missingIndex = 2,
            options = dirOpts(StepDir.DOWN)
        ),
        CodeBearPuzzle(
            id = "cb_q5", isGuided = false,
            start = 1 to 2, goal = 0 to 0, rocks = setOf(0 to 2, 1 to 0),
            fullProgram = listOf(StepDir.LEFT, StepDir.UP, StepDir.LEFT),
            missingIndex = 1,
            options = dirOpts(StepDir.UP)
        )
    )
    val sampled = quizPool.shuffled(rng).take(3)
    return if (isQuickReview) sampled else listOf(guided) + sampled
}

/**
 * 5–6 岁核心引擎 `MAZE_MEMORY`（遥控器方向键迷宫、三步编程序列与松鼠超市工作记忆剧场）
 */
@Composable
fun MazeMemoryScreen(
    language: AppLanguage,
    audioManager: KidsAudioManager,
    mode: Age56MazeMemoryMode,
    levelTitle: LocalizedText,
    onLevelCompleted: (stars: Int) -> Unit,
    onBackToHome: () -> Unit
) {
    when (mode) {
        Age56MazeMemoryMode.FOREST_DPAD_MAZE -> ForestDpadMazeStage(
            language = language,
            audioManager = audioManager,
            levelTitle = levelTitle,
            onLevelCompleted = onLevelCompleted,
            onBackToHome = onBackToHome
        )
        Age56MazeMemoryMode.SHOP_MEMORY_ORDER -> SquirrelShopMemoryStage(
            language = language,
            audioManager = audioManager,
            levelTitle = levelTitle,
            onLevelCompleted = onLevelCompleted,
            onBackToHome = onBackToHome
        )
        Age56MazeMemoryMode.CODE_BEAR_3STEP -> CodingBearThreeStepStage(
            language = language,
            audioManager = audioManager,
            levelTitle = levelTitle,
            onLevelCompleted = onLevelCompleted,
            onBackToHome = onBackToHome
        )
    }
}

/**
 * 模式一（D2）：遥控器方向键 `▲ ▼ ◀ ▶` 原生操控小熊走 4×4 森林迷宫拿蜂蜜
 */
@Composable
private fun ForestDpadMazeStage(
    language: AppLanguage,
    audioManager: KidsAudioManager,
    levelTitle: LocalizedText,
    onLevelCompleted: (stars: Int) -> Unit,
    onBackToHome: () -> Unit
) {
    val dailyCtx = LocalDailySessionContext.current
    val isQuickReview = dailyCtx?.quickReview == true
    val strings = AppStringsProvider.get(language)
    val scope = rememberCoroutineScope()
    var sessionSeed by remember { mutableIntStateOf(Random.nextInt()) }

    val maps = remember(isQuickReview, sessionSeed) {
        buildForestMazeMaps(seed = sessionSeed, isQuickReview = isQuickReview)
    }
    val totalStars = remember(maps) { maps.count { !it.isGuided }.coerceAtLeast(1) }

    var inIntro by remember(isQuickReview) { mutableStateOf(!isQuickReview) }
    var introWalked by remember(sessionSeed) { mutableStateOf(false) }
    var roundIdx by remember(isQuickReview, sessionSeed) { mutableIntStateOf(0) }
    var earnedStars by remember(sessionSeed) { mutableIntStateOf(0) }
    var isComplete by remember(sessionSeed) { mutableStateOf(false) }
    var isTransitioning by remember { mutableStateOf(false) }

    val currentMap = maps[roundIdx.coerceIn(0, maps.lastIndex)]
    var bearPos by remember(roundIdx, sessionSeed) { mutableStateOf(currentMap.start) }
    val bumpShake = remember { Animatable(0f) }

    val stageStrip: @Composable () -> Unit = {
        TeachStageStrip(
            current = when {
                inIntro -> TeachStageStep.WATCH
                currentMap.isGuided -> TeachStageStep.FOLLOW
                else -> TeachStageStep.QUIZ
            },
            watchLabel = LocalizedText("认", "Meet", "みる", "보기").get(language),
            followLabel = LocalizedText("跟", "Try", "まね", "따라").get(language),
            quizLabel = LocalizedText("测", "Quiz", "テスト", "퀴즈").get(language),
            accentColor = MazeGreen,
            showWatchStep = !isQuickReview
        )
    }

    BackHandler {
        audioManager.speakByKey(strings.backToHomeVoice, "back_to_home")
        onBackToHome()
    }

    LaunchedEffect(inIntro, roundIdx, isComplete, language, sessionSeed) {
        if (!isComplete) {
            if (inIntro) {
                audioManager.speakByKey(
                    LocalizedText(
                        "欢迎来到森林迷宫！按遥控器上下左右方向键，就能带小熊绕开石头拿到蜂蜜！",
                        "Welcome to the forest maze! Use the D-pad arrows to guide Bear around rocks to the honey!"
                    ).get(language),
                    "maze_dpad_intro"
                )
            } else {
                bearPos = currentMap.start
                audioManager.speakByKey(
                    LocalizedText(
                        "按上下左右方向键，帮小熊避开灰石头，走到金灿灿的蜂蜜罐吧！",
                        "Press Up, Down, Left, or Right to walk Bear to the golden honey jar!"
                    ).get(language),
                    "maze_dpad_round_prompt"
                )
            }
        }
    }

    StorybookTvScaffold {
        if (isComplete) {
            StickerRewardStage(
                language = language,
                audioManager = audioManager,
                sticker = StickerId.MAZE_EXPLORER,
                earnedStars = totalStars,
                accentColor = MazeGreen,
                onGrantReward = { onLevelCompleted(totalStars) },
                onBackToHome = onBackToHome,
                onReplay = {
                    sessionSeed += 1
                    inIntro = !isQuickReview
                    introWalked = false
                    roundIdx = 0
                    earnedStars = 0
                    isComplete = false
                }
            )
        } else if (inIntro) {
            val focus = remember(sessionSeed) { FocusRequester() }
            var demoPos by remember(sessionSeed) { mutableStateOf(0 to 0) }
            LaunchedEffect(sessionSeed) {
                delay(80L)
                runCatching { focus.requestFocus() }
            }
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                KidsLevelTopBar(
                    islandTitle = levelTitle.get(language),
                    accentColor = MazeGreen,
                    earnedStars = earnedStars,
                    totalStars = totalStars,
                    centerContent = stageStrip
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    GuidedCardPointer(
                        mode = if (!introWalked) GuidedPointerMode.FULL_BOUNCE else GuidedPointerMode.CELEBRATE,
                        accentColor = MazeGreen,
                        isCardFocused = false
                    )
                    ToyFocusCard(
                        modifier = Modifier
                            .focusRequester(focus)
                            .width(720.dp)
                            .height(302.dp),
                        baseColor = CreamCard,
                        depthColor = MazeGreen,
                        cornerRadius = 36.dp,
                        focusedScale = 1.03f,
                        onSelected = {
                            if (!introWalked) {
                                scope.launch {
                                    for (pt in listOf(0 to 1, 1 to 1, 1 to 2, 2 to 2)) {
                                        demoPos = pt
                                        audioManager.playFocusTick()
                                        delay(260L)
                                    }
                                    introWalked = true
                                    audioManager.playSuccessChime()
                                    audioManager.speakByKey(
                                        LocalizedText(
                                            "耶！小熊吃到香甜的蜂蜜啦！再按一次确认键亲自用方向键走迷宫吧！",
                                            "Yum! Bear reached the honey! Press OK to steer with arrows!"
                                        ).get(language),
                                        "maze_dpad_intro_done"
                                    )
                                }
                            } else {
                                audioManager.playSuccessChime()
                                inIntro = false
                            }
                        }
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            if (introWalked) {
                                RotatingSunburst(color = StarGold, modifier = Modifier.size(236.dp))
                            }
                            ForestGridMazeCanvas(
                                rows = 3,
                                cols = 3,
                                bearPos = demoPos,
                                goalPos = 2 to 2,
                                rocks = setOf(0 to 2, 1 to 0, 2 to 1),
                                footprints = setOf(0 to 1, 1 to 1, 1 to 2),
                                modifier = Modifier.size(236.dp)
                            )
                        }
                    }
                }
                RemoteGuideBar(hints = listOf("● OK", "↩"))
            }
        } else {
            val formFactor = LocalDeviceFormFactor.current
            val boardFocus = remember(roundIdx, sessionSeed) { FocusRequester() }
            LaunchedEffect(roundIdx, sessionSeed) {
                delay(90L)
                runCatching { boardFocus.requestFocus() }
            }

            fun tryStepBear(dir: StepDir) {
                if (isTransitioning) return
                val nr = bearPos.first + dir.dr
                val nc = bearPos.second + dir.dc
                val next = nr to nc
                if (nr in 0 until currentMap.rows && nc in 0 until currentMap.cols && next !in currentMap.rocks) {
                    bearPos = next
                    audioManager.playFocusTick()
                    if (next == currentMap.goal) {
                        isTransitioning = true
                        if (!currentMap.isGuided) {
                            earnedStars = (earnedStars + 1).coerceAtMost(totalStars)
                        }
                        audioManager.playSuccessChime()
                        audioManager.speakEncouragement(language)
                        scope.launch {
                            audioManager.awaitVoiceAndToddlerBuffer()
                            if (roundIdx + 1 < maps.size) {
                                roundIdx += 1
                            } else {
                                isComplete = true
                            }
                            isTransitioning = false
                        }
                    }
                } else {
                    scope.launch {
                        listOf(-10f, 10f, -6f, 6f, 0f).forEach { bumpShake.animateTo(it, tween(55)) }
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                KidsLevelTopBar(
                    islandTitle = levelTitle.get(language),
                    accentColor = MazeGreen,
                    earnedStars = earnedStars,
                    totalStars = totalStars,
                    centerContent = stageStrip
                )

                MascotPromptBubble(
                    title = if (formFactor.isTouchDevice) {
                        LocalizedText(
                            "点格子、滑一滑或点方向键，带小熊走到蜂蜜罐！",
                            "Tap tiles, swipe, or tap arrows to guide Bear to the Honey Jar!"
                        ).get(language)
                    } else {
                        LocalizedText(
                            "按遥控器 ▲ ▼ ◀ ▶ 方向键，带小熊走到蜂蜜罐！",
                            "Press ▲ ▼ ◀ ▶ to guide Bear to the Honey Jar!"
                        ).get(language)
                    },
                    subtitle = null,
                    accentColor = MazeGreen
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(278.dp)
                            .offset { IntOffset(bumpShake.value.roundToInt(), 0) }
                            .clip(RoundedCornerShape(30.dp))
                            .background(Color(0xFFD8F3DC))
                            .border(4.dp, FocusRingGold, RoundedCornerShape(30.dp))
                            .focusRequester(boardFocus)
                            .focusable()
                            .pointerInput(roundIdx, sessionSeed, currentMap) {
                                val minSwipePx = 22.dp.toPx()
                                val padPx = 14.dp.toPx()
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    val startPos = down.position
                                    var lastPos = startPos
                                    var swiped = false
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                        lastPos = change.position
                                        val dx = lastPos.x - startPos.x
                                        val dy = lastPos.y - startPos.y
                                        if (!swiped && (abs(dx) >= minSwipePx || abs(dy) >= minSwipePx)) {
                                            swiped = true
                                            change.consume()
                                            val swipeDir = if (abs(dx) >= abs(dy)) {
                                                if (dx > 0f) StepDir.RIGHT else StepDir.LEFT
                                            } else {
                                                if (dy > 0f) StepDir.DOWN else StepDir.UP
                                            }
                                            tryStepBear(swipeDir)
                                        }
                                        if (!change.pressed) break
                                    }
                                    if (!swiped) {
                                        val gridW = (size.width - padPx * 2f).coerceAtLeast(1f)
                                        val gridH = (size.height - padPx * 2f).coerceAtLeast(1f)
                                        val tapCol = (((lastPos.x - padPx) / gridW) * currentMap.cols)
                                            .toInt()
                                            .coerceIn(0, currentMap.cols - 1)
                                        val tapRow = (((lastPos.y - padPx) / gridH) * currentMap.rows)
                                            .toInt()
                                            .coerceIn(0, currentMap.rows - 1)
                                        val cur = bearPos
                                        val dr = tapRow - cur.first
                                        val dc = tapCol - cur.second
                                        val tapDir = when {
                                            dr == 0 && dc == 0 -> null
                                            dr == 0 -> if (dc > 0) StepDir.RIGHT else StepDir.LEFT
                                            dc == 0 -> if (dr > 0) StepDir.DOWN else StepDir.UP
                                            else -> {
                                                val vDir = if (dr > 0) StepDir.DOWN else StepDir.UP
                                                val hDir = if (dc > 0) StepDir.RIGHT else StepDir.LEFT
                                                val vNext = (cur.first + dr.sign) to cur.second
                                                val hNext = cur.first to (cur.second + dc.sign)
                                                val vOpen = vNext.first in 0 until currentMap.rows && vNext !in currentMap.rocks
                                                val hOpen = hNext.second in 0 until currentMap.cols && hNext !in currentMap.rocks
                                                when {
                                                    vOpen && !hOpen -> vDir
                                                    hOpen && !vOpen -> hDir
                                                    abs(dc) >= abs(dr) -> hDir
                                                    else -> vDir
                                                }
                                            }
                                        }
                                        if (tapDir != null) {
                                            tryStepBear(tapDir)
                                        }
                                    }
                                }
                            }
                            .onKeyEvent { ev ->
                                if (ev.type != KeyEventType.KeyDown || isTransitioning) return@onKeyEvent false
                                val dir = when (ev.key) {
                                    Key.DirectionUp -> StepDir.UP
                                    Key.DirectionDown -> StepDir.DOWN
                                    Key.DirectionLeft -> StepDir.LEFT
                                    Key.DirectionRight -> StepDir.RIGHT
                                    else -> null
                                } ?: return@onKeyEvent false
                                tryStepBear(dir)
                                true
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        ForestGridMazeCanvas(
                            rows = currentMap.rows,
                            cols = currentMap.cols,
                            bearPos = bearPos,
                            goalPos = currentMap.goal,
                            rocks = currentMap.rocks,
                            footprints = currentMap.hintFootprints,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(14.dp)
                        )
                    }

                    if (formFactor.isTouchDevice) {
                        MazeTouchArrowPad(onStep = ::tryStepBear)
                    }
                }

                RemoteGuideBar(hints = listOf("▲ ▼ ◀ ▶ 走格", "↩"))
            }

            CelebrationConfettiOverlay(burstKey = earnedStars)
        }
    }
}

@Composable
private fun MazeTouchArrowPad(
    onStep: (StepDir) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        MazeArrowCapButton(symbol = "▲", onClick = { onStep(StepDir.UP) })
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MazeArrowCapButton(symbol = "◀", onClick = { onStep(StepDir.LEFT) })
            Spacer(modifier = Modifier.width(44.dp))
            MazeArrowCapButton(symbol = "▶", onClick = { onStep(StepDir.RIGHT) })
        }
        MazeArrowCapButton(symbol = "▼", onClick = { onStep(StepDir.DOWN) })
    }
}

@Composable
private fun MazeArrowCapButton(
    symbol: String,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    Surface(
        color = CreamCard,
        shape = RoundedCornerShape(20.dp),
        shadowElevation = 4.dp,
        modifier = Modifier
            .size(62.dp)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .border(3.dp, MazeGreen.copy(alpha = 0.72f), RoundedCornerShape(20.dp))
        ) {
            StorybookSymbolText(
                text = symbol,
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MazeGreen
            )
        }
    }
}

/**
 * 模式二（D6）：松鼠店员记订单（支持 6 组不同商品组合随机抽题与托盘洗牌）
 */
@Composable
private fun SquirrelShopMemoryStage(
    language: AppLanguage,
    audioManager: KidsAudioManager,
    levelTitle: LocalizedText,
    onLevelCompleted: (stars: Int) -> Unit,
    onBackToHome: () -> Unit
) {
    val dailyCtx = LocalDailySessionContext.current
    val isQuickReview = dailyCtx?.quickReview == true
    val strings = AppStringsProvider.get(language)
    val scope = rememberCoroutineScope()
    var sessionSeed by remember { mutableIntStateOf(Random.nextInt()) }

    val orders = remember(isQuickReview, sessionSeed) {
        buildShopOrderRounds(seed = sessionSeed, isQuickReview = isQuickReview)
    }
    val totalStars = remember(orders) { orders.count { !it.isGuided }.coerceAtLeast(1) }

    var inIntro by remember(isQuickReview) { mutableStateOf(!isQuickReview) }
    var roundIdx by remember(isQuickReview, sessionSeed) { mutableIntStateOf(0) }
    var earnedStars by remember(sessionSeed) { mutableIntStateOf(0) }
    var isComplete by remember(sessionSeed) { mutableStateOf(false) }
    var curtainClosed by remember { mutableStateOf(false) }
    var isTransitioning by remember { mutableStateOf(false) }
    var wrongAttempts by remember { mutableIntStateOf(0) }

    val currentOrder = orders[roundIdx.coerceIn(0, orders.lastIndex)]
    val showRescue = !currentOrder.isGuided && wrongAttempts >= 2

    val stageStrip: @Composable () -> Unit = {
        TeachStageStrip(
            current = when {
                inIntro -> TeachStageStep.WATCH
                currentOrder.isGuided -> TeachStageStep.FOLLOW
                else -> TeachStageStep.QUIZ
            },
            watchLabel = LocalizedText("认", "Meet", "みる", "보기").get(language),
            followLabel = LocalizedText("跟", "Try", "まね", "따라").get(language),
            quizLabel = LocalizedText("测", "Quiz", "テスト", "퀴즈").get(language),
            accentColor = Color(0xFFE76F51),
            showWatchStep = !isQuickReview
        )
    }

    BackHandler {
        audioManager.speakByKey(strings.backToHomeVoice, "back_to_home")
        onBackToHome()
    }

    LaunchedEffect(inIntro, roundIdx, isComplete, language, sessionSeed) {
        if (!isComplete) {
            if (inIntro) {
                audioManager.speakByKey(
                    LocalizedText(
                        "欢迎来到松鼠小超市！先看清小顾客点了哪几样商品，红帘子拉上后凭记忆拿对托盘吧！",
                        "Welcome to Squirrel Shop! Memorize the order before the curtain closes!"
                    ).get(language),
                    "maze_shop_intro"
                )
            } else {
                curtainClosed = false
                wrongAttempts = 0
                val names = currentOrder.targetOrder.joinToString("、") { it.spoken.get(language) }
                audioManager.speakByKey(
                    LocalizedText(
                        "快记住订单：$names！",
                        "Remember this order: $names!"
                    ).get(language),
                    currentOrder.promptRawKey
                )
                delay(2600L)
                curtainClosed = true
            }
        }
    }

    StorybookTvScaffold {
        if (isComplete) {
            StickerRewardStage(
                language = language,
                audioManager = audioManager,
                sticker = StickerId.MAZE_EXPLORER,
                earnedStars = totalStars,
                accentColor = Color(0xFFE76F51),
                onGrantReward = { onLevelCompleted(totalStars) },
                onBackToHome = onBackToHome,
                onReplay = {
                    sessionSeed += 1
                    inIntro = !isQuickReview
                    roundIdx = 0
                    earnedStars = 0
                    isComplete = false
                }
            )
        } else if (inIntro) {
            val focus = remember(sessionSeed) { FocusRequester() }
            LaunchedEffect(sessionSeed) {
                delay(80L)
                runCatching { focus.requestFocus() }
            }
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                KidsLevelTopBar(
                    islandTitle = levelTitle.get(language),
                    accentColor = Color(0xFFE76F51),
                    earnedStars = earnedStars,
                    totalStars = totalStars,
                    centerContent = stageStrip
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    GuidedCardPointer(
                        mode = GuidedPointerMode.FULL_BOUNCE,
                        accentColor = Color(0xFFE76F51),
                        isCardFocused = false
                    )
                    ToyFocusCard(
                        modifier = Modifier
                            .focusRequester(focus)
                            .width(720.dp)
                            .height(296.dp),
                        baseColor = CreamCard,
                        depthColor = Color(0xFFE76F51),
                        cornerRadius = 36.dp,
                        focusedScale = 1.03f,
                        onSelected = {
                            audioManager.playSuccessChime()
                            inIntro = false
                        }
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            ShopTrayItemsCanvas(
                                items = listOf(ShopGood.RED_APPLE, ShopGood.BLUE_MILK),
                                modifier = Modifier.size(width = 360.dp, height = 160.dp)
                            )
                        }
                    }
                }
                RemoteGuideBar(hints = listOf("● OK", "↩"))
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
                    accentColor = Color(0xFFE76F51),
                    earnedStars = earnedStars,
                    totalStars = totalStars,
                    centerContent = stageStrip
                )
                MascotPromptBubble(
                    title = if (!curtainClosed) {
                        LocalizedText("睁大眼睛记住顾客点的商品哦！", "Look closely and memorize the items!").get(language)
                    } else {
                        LocalizedText("帘子拉上啦！刚才顾客点了哪一盘？", "Curtain closed! Which tray matches the order?").get(language)
                    },
                    subtitle = null,
                    accentColor = Color(0xFFE76F51)
                )

                Box(
                    modifier = Modifier
                        .width(380.dp)
                        .height(132.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .background(if (curtainClosed && !showRescue && !isTransitioning) Color(0xFFD64550) else CreamCard)
                        .border(3.dp, Color(0xFFE76F51), RoundedCornerShape(28.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (curtainClosed && !showRescue && !isTransitioning) {
                        Text(
                            text = "?   ?",
                            fontSize = 42.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                    } else {
                        ShopTrayItemsCanvas(
                            items = currentOrder.targetOrder,
                            modifier = Modifier.size(width = 320.dp, height = 108.dp)
                        )
                    }
                }

                key(sessionSeed, roundIdx, currentOrder.id) {
                    VoiceChoiceGroup(enabled = !isTransitioning) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(26.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        currentOrder.trayOptions.forEachIndexed { idx, tray ->
                            val isTarget = tray == currentOrder.targetOrder
                            var focused by remember { mutableStateOf(false) }
                            val pointer = when {
                                isTransitioning && isTarget -> GuidedPointerMode.CELEBRATE
                                isTarget && (currentOrder.isGuided || showRescue) -> GuidedPointerMode.FULL_BOUNCE
                                else -> GuidedPointerMode.NONE
                            }

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                GuidedCardPointer(
                                    mode = pointer,
                                    accentColor = Color(0xFFE76F51),
                                    isCardFocused = focused
                                )
                                ToyFocusCard(
                                    modifier = (if (idx == 0) Modifier.focusRequester(firstFocus) else Modifier)
                                        .width(196.dp)
                                        .height(126.dp),
                                    baseColor = CreamCard,
                                    depthColor = CreamBorder,
                                    cornerRadius = 26.dp,
                                    focusedScale = 1.09f,
                                    onFocusStateChanged = { focused = it },
                                    onFocused = {
                                        if (idx == 0 && suppressFirstVoice) {
                                            suppressFirstVoice = false
                                        } else if (!isTransitioning) {
                                            audioManager.playFocusTick()
                                            val sep = if (language == AppLanguage.ZH || language == AppLanguage.ZH_TW) "、" else ", "
                                            val traySpoken = tray.joinToString(sep) { it.spoken.get(language) }
                                            val trayKey = "maze_tray_" + tray.joinToString("_") { it.shortKey }
                                            audioManager.speakByKey(traySpoken, trayKey)
                                        }
                                    },
                                    onSelected = {
                                        if (isTransitioning) return@ToyFocusCard
                                        if (isTarget) {
                                            isTransitioning = true
                                            curtainClosed = false
                                            if (!currentOrder.isGuided) earnedStars = (earnedStars + 1).coerceAtMost(totalStars)
                                            audioManager.playSuccessChime()
                                            audioManager.speakEncouragement(language)
                                            scope.launch {
                                                audioManager.awaitVoiceAndToddlerBuffer()
                                                if (roundIdx + 1 < orders.size) {
                                                    roundIdx += 1
                                                } else {
                                                    isComplete = true
                                                }
                                                isTransitioning = false
                                            }
                                        } else {
                                            wrongAttempts += 1
                                            audioManager.speakWrongThenReplayQuestion(
                                                scope = scope,
                                                language = language,
                                                questionFallback = LocalizedText(
                                                    "再回想一下刚才小顾客点的颜色和食物哦！",
                                                    "Think back to the items in the window!"
                                                ).get(language),
                                                questionRawKey = "maze_shop_retry_prompt"
                                            )
                                        }
                                    }
                                ) {
                                    Box(Modifier.fillMaxSize().padding(10.dp), contentAlignment = Alignment.Center) {
                                        ShopTrayItemsCanvas(
                                            items = tray,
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

/**
 * 模式三（D11）：小熊编程三步走（支持第 2 步或第 3 步缺空编程题池随机抽样）
 */
@Composable
private fun CodingBearThreeStepStage(
    language: AppLanguage,
    audioManager: KidsAudioManager,
    levelTitle: LocalizedText,
    onLevelCompleted: (stars: Int) -> Unit,
    onBackToHome: () -> Unit
) {
    val dailyCtx = LocalDailySessionContext.current
    val isQuickReview = dailyCtx?.quickReview == true
    val strings = AppStringsProvider.get(language)
    val scope = rememberCoroutineScope()
    var sessionSeed by remember { mutableIntStateOf(Random.nextInt()) }

    val puzzles = remember(isQuickReview, sessionSeed) {
        buildCodeBearPuzzles(seed = sessionSeed, isQuickReview = isQuickReview)
    }
    val totalStars = remember(puzzles) { puzzles.count { !it.isGuided }.coerceAtLeast(1) }

    var inIntro by remember(isQuickReview) { mutableStateOf(!isQuickReview) }
    var roundIdx by remember(isQuickReview, sessionSeed) { mutableIntStateOf(0) }
    var earnedStars by remember(sessionSeed) { mutableIntStateOf(0) }
    var isComplete by remember(sessionSeed) { mutableStateOf(false) }
    var isRunningCode by remember { mutableStateOf(false) }
    var wrongAttempts by remember { mutableIntStateOf(0) }

    val puzzle = puzzles[roundIdx.coerceIn(0, puzzles.lastIndex)]
    var bearPos by remember(roundIdx, sessionSeed) { mutableStateOf(puzzle.start) }
    var filledDir by remember(roundIdx, sessionSeed) { mutableStateOf<StepDir?>(null) }
    val showRescue = !puzzle.isGuided && wrongAttempts >= 2

    val stageStrip: @Composable () -> Unit = {
        TeachStageStrip(
            current = when {
                inIntro -> TeachStageStep.WATCH
                puzzle.isGuided -> TeachStageStep.FOLLOW
                else -> TeachStageStep.QUIZ
            },
            watchLabel = LocalizedText("认", "Meet", "みる", "보기").get(language),
            followLabel = LocalizedText("跟", "Try", "まね", "따라").get(language),
            quizLabel = LocalizedText("测", "Quiz", "テスト", "퀴즈").get(language),
            accentColor = MazeGreen,
            showWatchStep = !isQuickReview
        )
    }

    BackHandler {
        audioManager.speakByKey(strings.backToHomeVoice, "back_to_home")
        onBackToHome()
    }

    val (roundSpoken, roundRawKey) = remember(puzzle, language) {
        if (puzzle.missingIndex == 1) {
            LocalizedText(
                "仔细看小熊的起点和终点，中间第二步应该填哪个方向箭头？",
                "Look at Bear's start and the honey jar, which arrow belongs in step two?"
            ).get(language) to "maze_code_mid_prompt"
        } else {
            LocalizedText(
                "想一想小熊走完前两步到了哪一格？补上第 3 步箭头指令吧！",
                "Trace the first two steps in your head—which arrow finishes step 3?"
            ).get(language) to "maze_code_round_prompt"
        }
    }

    LaunchedEffect(inIntro, roundIdx, isComplete, language, sessionSeed) {
        if (!isComplete) {
            if (inIntro) {
                audioManager.speakByKey(
                    LocalizedText(
                        "小熊编程三步走！先排好三个箭头指令，小熊就会按顺序自动走到蜂蜜罐！",
                        "Coding Bear! Line up three arrow commands and watch Bear walk step by step!"
                    ).get(language),
                    "maze_code_intro"
                )
            } else {
                bearPos = puzzle.start
                filledDir = null
                wrongAttempts = 0
                audioManager.speakByKey(roundSpoken, roundRawKey)
            }
        }
    }

    StorybookTvScaffold {
        if (isComplete) {
            StickerRewardStage(
                language = language,
                audioManager = audioManager,
                sticker = StickerId.MAZE_EXPLORER,
                earnedStars = totalStars,
                accentColor = MazeGreen,
                onGrantReward = { onLevelCompleted(totalStars) },
                onBackToHome = onBackToHome,
                onReplay = {
                    sessionSeed += 1
                    inIntro = !isQuickReview
                    roundIdx = 0
                    earnedStars = 0
                    isComplete = false
                }
            )
        } else if (inIntro) {
            val focus = remember(sessionSeed) { FocusRequester() }
            LaunchedEffect(sessionSeed) {
                delay(80L)
                runCatching { focus.requestFocus() }
            }
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                KidsLevelTopBar(
                    islandTitle = levelTitle.get(language),
                    accentColor = MazeGreen,
                    earnedStars = earnedStars,
                    totalStars = totalStars,
                    centerContent = stageStrip
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    GuidedCardPointer(
                        mode = GuidedPointerMode.FULL_BOUNCE,
                        accentColor = MazeGreen,
                        isCardFocused = false
                    )
                    ToyFocusCard(
                        modifier = Modifier
                            .focusRequester(focus)
                            .width(720.dp)
                            .height(296.dp),
                        baseColor = CreamCard,
                        depthColor = MazeGreen,
                        cornerRadius = 36.dp,
                        focusedScale = 1.03f,
                        onSelected = {
                            audioManager.playSuccessChime()
                            inIntro = false
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ForestGridMazeCanvas(
                                rows = 3, cols = 3,
                                bearPos = 0 to 0, goalPos = 1 to 2,
                                rocks = setOf(0 to 2, 1 to 0),
                                footprints = setOf(0 to 1, 1 to 1),
                                modifier = Modifier.size(196.dp)
                            )
                            StorybookSymbolText(
                                text = "▶  →  ▼  →  ▶",
                                fontSize = 34.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MazeGreen
                            )
                        }
                    }
                }
                RemoteGuideBar(hints = listOf("● OK", "↩"))
            }
        } else {
            val firstFocus = remember(roundIdx, sessionSeed) { FocusRequester() }
            var suppressFirstVoice by remember(roundIdx, sessionSeed) { mutableStateOf(true) }
            LaunchedEffect(roundIdx, sessionSeed) {
                delay(110L)
                runCatching { firstFocus.requestFocus() }
            }

            val stepNum = puzzle.missingIndex + 1
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                KidsLevelTopBar(
                    islandTitle = levelTitle.get(language),
                    accentColor = MazeGreen,
                    earnedStars = earnedStars,
                    totalStars = totalStars,
                    centerContent = stageStrip
                )
                MascotPromptBubble(
                    title = LocalizedText(
                        "补全第 $stepNum 个方向指令，让小熊自动走完路线！",
                        "Pick arrow command #$stepNum to run Bear's program!"
                    ).get(language),
                    subtitle = null,
                    accentColor = MazeGreen
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(28.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(150.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(Color(0xFFD8F3DC))
                            .border(3.dp, MazeGreen, RoundedCornerShape(24.dp))
                            .padding(8.dp)
                    ) {
                        ForestGridMazeCanvas(
                            rows = 3,
                            cols = 3,
                            bearPos = bearPos,
                            goalPos = puzzle.goal,
                            rocks = puzzle.rocks,
                            footprints = emptySet(),
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        puzzle.fullProgram.forEachIndexed { i, stepDir ->
                            val shown = if (i == puzzle.missingIndex) filledDir else stepDir
                            Box(
                                modifier = Modifier
                                    .size(74.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(if (shown == null) Color.White else CreamCard)
                                    .border(3.dp, if (i == puzzle.missingIndex) StarGold else MazeGreen, RoundedCornerShape(18.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                StorybookSymbolText(
                                    text = shown?.symbol ?: "?",
                                    fontSize = 32.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MazeGreen
                                )
                            }
                        }
                    }
                }

                val targetDir = puzzle.fullProgram[puzzle.missingIndex]
                key(sessionSeed, roundIdx, puzzle.id) {
                    VoiceChoiceGroup(enabled = !isRunningCode && filledDir == null) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        puzzle.options.forEachIndexed { idx, optDir ->
                            val isTarget = optDir == targetDir
                            var focused by remember { mutableStateOf(false) }
                            val pointer = when {
                                isRunningCode && isTarget -> GuidedPointerMode.CELEBRATE
                                isTarget && (puzzle.isGuided || showRescue) -> GuidedPointerMode.FULL_BOUNCE
                                else -> GuidedPointerMode.NONE
                            }

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                GuidedCardPointer(
                                    mode = pointer,
                                    accentColor = MazeGreen,
                                    isCardFocused = focused
                                )
                                ToyFocusCard(
                                    modifier = (if (idx == 0) Modifier.focusRequester(firstFocus) else Modifier)
                                        .width(176.dp)
                                        .height(112.dp),
                                    baseColor = CreamCard,
                                    depthColor = CreamBorder,
                                    cornerRadius = 26.dp,
                                    focusedScale = 1.10f,
                                    onFocusStateChanged = { focused = it },
                                    onFocused = {
                                        if (idx == 0 && suppressFirstVoice) {
                                            suppressFirstVoice = false
                                        } else if (!isRunningCode) {
                                            audioManager.playFocusTick()
                                            audioManager.speakByKey(optDir.spoken.get(language), optDir.audioKey)
                                        }
                                    },
                                    onSelected = {
                                        if (isRunningCode) return@ToyFocusCard
                                        if (isTarget) {
                                            isRunningCode = true
                                            filledDir = optDir
                                            if (!puzzle.isGuided) earnedStars = (earnedStars + 1).coerceAtMost(totalStars)
                                            scope.launch {
                                                var cur = puzzle.start
                                                for (cmd in puzzle.fullProgram) {
                                                    cur = (cur.first + cmd.dr) to (cur.second + cmd.dc)
                                                    bearPos = cur
                                                    audioManager.playFocusTick()
                                                    delay(300L)
                                                }
                                                audioManager.playSuccessChime()
                                                audioManager.speakEncouragement(language)
                                                audioManager.awaitVoiceAndToddlerBuffer()
                                                if (roundIdx + 1 < puzzles.size) {
                                                    roundIdx += 1
                                                } else {
                                                    isComplete = true
                                                }
                                                isRunningCode = false
                                            }
                                        } else {
                                            wrongAttempts += 1
                                            audioManager.speakWrongThenReplayQuestion(
                                                scope = scope,
                                                language = language,
                                                questionFallback = LocalizedText(
                                                    "跟着箭头在格子里比划一下，该往哪边走才能拿到蜂蜜呢？",
                                                    "Follow the arrows on the map—which way reaches the honey?"
                                                ).get(language),
                                                questionRawKey = "maze_code_retry_prompt"
                                            )
                                        }
                                    }
                                ) {
                                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        StorybookSymbolText(
                                            text = optDir.symbol,
                                            fontSize = 44.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MazeGreen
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
fun Age56MazeMemoryIcon(
    mode: Age56MazeMemoryMode,
    modifier: Modifier = Modifier
) {
    when (mode) {
        Age56MazeMemoryMode.FOREST_DPAD_MAZE, Age56MazeMemoryMode.CODE_BEAR_3STEP -> ForestGridMazeCanvas(
            rows = 3,
            cols = 3,
            bearPos = 0 to 0,
            goalPos = 2 to 2,
            rocks = setOf(0 to 2, 1 to 1),
            footprints = setOf(1 to 0, 2 to 0, 2 to 1),
            modifier = modifier
        )
        Age56MazeMemoryMode.SHOP_MEMORY_ORDER -> ShopTrayItemsCanvas(
            items = listOf(ShopGood.RED_APPLE, ShopGood.BLUE_MILK),
            modifier = modifier
        )
    }
}

@Composable
private fun ForestGridMazeCanvas(
    rows: Int,
    cols: Int,
    bearPos: Pair<Int, Int>,
    goalPos: Pair<Int, Int>,
    rocks: Set<Pair<Int, Int>>,
    footprints: Set<Pair<Int, Int>>,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val gap = size.minDimension * 0.042f
        val cellW = (size.width - gap * (cols - 1)) / cols
        val cellH = (size.height - gap * (rows - 1)) / rows
        val cellMin = minOf(cellW, cellH)

        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val pt = r to c
                val left = c * (cellW + gap)
                val top = r * (cellH + gap)
                val center = Offset(left + cellW * 0.5f, top + cellH * 0.52f)
                val rad = cellMin * 0.34f
                val tileCr = cellMin * 0.20f

                // 立体森林草砖底板
                drawClayRoundBlock(
                    topLeft = Offset(left, top),
                    blockSize = Size(cellW, cellH),
                    baseColor = if (pt in rocks) Color(0xFFB4C2CC) else Color(0xFFECF9EC),
                    cornerRadius = tileCr,
                    depthRatio = 0.07f
                )

                when {
                    pt == bearPos -> {
                        drawPictureBookGroundShadow(center.x, center.y + rad * 0.95f, rad * 1.6f, rad * 0.32f, alpha = 0.18f)
                        val earL = Offset(center.x - rad * 0.64f, center.y - rad * 0.64f)
                        val earR = Offset(center.x + rad * 0.64f, center.y - rad * 0.64f)
                        drawClaySphere(earL, rad * 0.44f, Color(0xFFC5834B))
                        drawClaySphere(earR, rad * 0.44f, Color(0xFFC5834B))
                        drawCircle(Color(0xFFF3D5B5), radius = rad * 0.22f, center = earL)
                        drawCircle(Color(0xFFF3D5B5), radius = rad * 0.22f, center = earR)
                        drawClaySphere(center, rad, Color(0xFFC5834B))
                        drawClayOval(Offset(center.x - rad * 0.42f, center.y - rad * 0.04f), Size(rad * 0.84f, rad * 0.58f), Color(0xFFF7E2C6))
                        val eyeL = Offset(center.x - rad * 0.34f, center.y - rad * 0.14f)
                        val eyeR = Offset(center.x + rad * 0.34f, center.y - rad * 0.14f)
                        val eyeRad = rad * 0.15f
                        drawCircle(OutlineWarm, radius = eyeRad, center = eyeL)
                        drawCircle(OutlineWarm, radius = eyeRad, center = eyeR)
                        val catchR = (eyeRad * 0.40f).coerceAtLeast(0.5f)
                        drawCircle(Color.White, radius = catchR, center = eyeL + Offset(-eyeRad * 0.25f, -eyeRad * 0.25f))
                        drawCircle(Color.White, radius = catchR, center = eyeR + Offset(-eyeRad * 0.25f, -eyeRad * 0.25f))
                        drawClaySphere(Offset(center.x, center.y + rad * 0.10f), rad * 0.14f, OutlineWarm)
                        drawCircle(Color(0xFFFF8FAB).copy(alpha = 0.65f), radius = rad * 0.16f, center = Offset(center.x - rad * 0.54f, center.y + rad * 0.12f))
                        drawCircle(Color(0xFFFF8FAB).copy(alpha = 0.65f), radius = rad * 0.16f, center = Offset(center.x + rad * 0.54f, center.y + rad * 0.12f))
                    }

                    pt == goalPos -> {
                        // 3D 金灿灿蜂蜜罐（木盖 + 滴落蜂蜜边 + 琥珀罐身 + 暖白标签带）
                        drawPictureBookGroundShadow(center.x, center.y + rad * 0.94f, rad * 1.65f, rad * 0.34f, alpha = 0.20f)
                        drawClayRoundBlock(
                            topLeft = Offset(center.x - rad * 0.82f, center.y - rad * 0.65f),
                            blockSize = Size(rad * 1.64f, rad * 1.50f),
                            baseColor = Color(0xFFFFB703),
                            cornerRadius = rad * 0.45f
                        )
                        // 暖白蜂蜜肚带
                        drawRoundRect(
                            color = Color(0xFFFFF8DC),
                            topLeft = Offset(center.x - rad * 0.68f, center.y - rad * 0.04f),
                            size = Size(rad * 1.36f, rad * 0.44f),
                            cornerRadius = CornerRadius(rad * 0.16f, rad * 0.16f)
                        )
                        // 罐口垂滴金蜜球
                        drawClaySphere(Offset(center.x - rad * 0.36f, center.y - rad * 0.48f), rad * 0.20f, Color(0xFFFFD166))
                        drawClaySphere(Offset(center.x + rad * 0.08f, center.y - rad * 0.42f), rad * 0.22f, Color(0xFFFFCA3A))
                        drawClaySphere(Offset(center.x + rad * 0.46f, center.y - rad * 0.50f), rad * 0.17f, Color(0xFFFFD166))
                        // 立体软木罐盖
                        drawClayRoundBlock(
                            topLeft = Offset(center.x - rad * 0.88f, center.y - rad * 0.94f),
                            blockSize = Size(rad * 1.76f, rad * 0.38f),
                            baseColor = Color(0xFFB56E3B),
                            cornerRadius = rad * 0.18f
                        )
                    }

                    pt in rocks -> {
                        // 立体多面青灰岩石 + 底部青苔小簇
                        drawPictureBookGroundShadow(center.x, center.y + rad * 0.86f, rad * 1.6f, rad * 0.32f, alpha = 0.20f)
                        drawClayOval(
                            topLeft = Offset(center.x - rad * 0.92f, center.y - rad * 0.72f),
                            ovalSize = Size(rad * 1.84f, rad * 1.52f),
                            baseColor = Color(0xFF6B7280),
                            highlightAlpha = 0.32f
                        )
                        drawClayOval(
                            topLeft = Offset(center.x - rad * 0.48f, center.y - rad * 0.84f),
                            ovalSize = Size(rad * 1.12f, rad * 0.95f),
                            baseColor = Color(0xFF838E9C),
                            highlightAlpha = 0.36f
                        )
                        drawClaySphere(Offset(center.x - rad * 0.56f, center.y + rad * 0.54f), rad * 0.24f, Color(0xFF67C26F))
                    }

                    pt in footprints -> {
                        // 金色小熊梅花脚印
                        val padCenter = Offset(center.x, center.y + rad * 0.14f)
                        drawClayOval(
                            topLeft = Offset(padCenter.x - rad * 0.30f, padCenter.y - rad * 0.24f),
                            ovalSize = Size(rad * 0.60f, rad * 0.48f),
                            baseColor = StarGold,
                            highlightAlpha = 0.30f
                        )
                        val toes = listOf(
                            Offset(center.x - rad * 0.32f, center.y - rad * 0.22f),
                            Offset(center.x - rad * 0.11f, center.y - rad * 0.34f),
                            Offset(center.x + rad * 0.11f, center.y - rad * 0.34f),
                            Offset(center.x + rad * 0.32f, center.y - rad * 0.22f)
                        )
                        toes.forEach { toe ->
                            drawClaySphere(toe, rad * 0.115f, StarGold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShopTrayItemsCanvas(
    items: List<ShopGood>,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val n = items.size.coerceAtLeast(1)
        val slotW = w / n
        items.forEachIndexed { idx, item ->
            val cx = slotW * (idx + 0.5f)
            val cy = h * 0.54f
            val r = minOf(slotW * 0.34f, h * 0.34f)
            drawPictureBookGroundShadow(cx, cy + r * 1.02f, r * 1.55f, r * 0.30f, alpha = 0.17f)

            when (item) {
                ShopGood.RED_APPLE -> {
                    drawFruitStemAndLeaf(
                        stemTop = Offset(cx, cy - r * 1.16f),
                        stemBottom = Offset(cx, cy - r * 0.72f),
                        leafTopLeft = Offset(cx + r * 0.06f, cy - r * 1.16f),
                        leafSize = Size(r * 0.72f, r * 0.40f)
                    )
                    drawClaySphere(Offset(cx, cy + r * 0.05f), r * 0.96f, item.color)
                }

                ShopGood.YELLOW_BANANA -> {
                    // 立体雕塑新月香蕉（闭合立体渐变路径 + 顶部受光棱线 + 棕果柄）
                    val banana = Path().apply {
                        moveTo(cx - r * 0.88f, cy - r * 0.34f)
                        quadraticTo(cx - r * 0.15f, cy + r * 0.50f, cx + r * 0.86f, cy - r * 0.48f)
                        quadraticTo(cx + r * 0.98f, cy - r * 0.30f, cx + r * 0.82f, cy - r * 0.06f)
                        quadraticTo(cx - r * 0.08f, cy + r * 1.12f, cx - r * 0.92f, cy - r * 0.06f)
                        close()
                    }
                    drawPath(
                        path = banana,
                        brush = Brush.linearGradient(
                            colors = listOf(Color(0xFFFFF3B0), item.color, Color(0xFFE09F1F)),
                            start = Offset(cx - r * 0.8f, cy - r * 0.4f),
                            end = Offset(cx + r * 0.6f, cy + r * 0.9f)
                        )
                    )
                    drawArc(
                        color = Color.White.copy(alpha = 0.48f),
                        startAngle = 24f,
                        sweepAngle = 128f,
                        useCenter = false,
                        topLeft = Offset(cx - r * 0.74f, cy - r * 0.56f),
                        size = Size(r * 1.48f, r * 1.16f),
                        style = Stroke(width = (r * 0.14f).coerceIn(1.2f, 3.5f), cap = StrokeCap.Round)
                    )
                    drawClaySphere(Offset(cx + r * 0.86f, cy - r * 0.46f), r * 0.13f, Color(0xFF7D4F2B))
                    drawClaySphere(Offset(cx - r * 0.90f, cy - r * 0.22f), r * 0.10f, Color(0xFF7D4F2B))
                }

                ShopGood.BLUE_MILK -> {
                    // 3D 屋顶鲜奶盒（立体天蓝盒身 + 白色腰封与小奶滴 + 尖顶封边）
                    drawClayRoundBlock(
                        topLeft = Offset(cx - r * 0.72f, cy - r * 0.52f),
                        blockSize = Size(r * 1.44f, r * 1.48f),
                        baseColor = item.color,
                        cornerRadius = r * 0.24f
                    )
                    drawRoundRect(
                        color = Color(0xFFFFFBF5),
                        topLeft = Offset(cx - r * 0.68f, cy - r * 0.04f),
                        size = Size(r * 1.36f, r * 0.62f),
                        cornerRadius = CornerRadius(r * 0.14f, r * 0.14f)
                    )
                    drawClaySphere(Offset(cx, cy + r * 0.28f), r * 0.20f, Color(0xFF4CC9F0))
                    val gable = Path().apply {
                        moveTo(cx, cy - r * 1.06f)
                        lineTo(cx - r * 0.72f, cy - r * 0.48f)
                        lineTo(cx + r * 0.72f, cy - r * 0.48f)
                        close()
                    }
                    drawPath(
                        path = gable,
                        brush = Brush.linearGradient(
                            colors = listOf(Color(0xFFBAE6FD), Color(0xFF7DD3FC), item.color),
                            start = Offset(cx - r * 0.6f, cy - r * 1.05f),
                            end = Offset(cx + r * 0.7f, cy - r * 0.48f)
                        )
                    )
                    drawClayRoundBlock(
                        topLeft = Offset(cx - r * 0.34f, cy - r * 1.18f),
                        blockSize = Size(r * 0.68f, r * 0.18f),
                        baseColor = Color(0xFFE0F2FE),
                        cornerRadius = r * 0.08f
                    )
                }

                ShopGood.ORANGE_CARROT -> {
                    // 3D 三簇绿叶缨 + 圆润渐变胡萝卜 + 横向纹理
                    drawClayOval(Offset(cx - r * 0.42f, cy - r * 1.14f), Size(r * 0.34f, r * 0.52f), Color(0xFF57B868))
                    drawClayOval(Offset(cx + r * 0.08f, cy - r * 1.14f), Size(r * 0.34f, r * 0.52f), Color(0xFF57B868))
                    drawClayOval(Offset(cx - r * 0.18f, cy - r * 1.24f), Size(r * 0.36f, r * 0.58f), Color(0xFF67C26F))

                    val carrot = Path().apply {
                        moveTo(cx - r * 0.64f, cy - r * 0.52f)
                        quadraticTo(cx, cy - r * 0.80f, cx + r * 0.64f, cy - r * 0.52f)
                        quadraticTo(cx + r * 0.52f, cy + r * 0.40f, cx, cy + r * 1.04f)
                        quadraticTo(cx - r * 0.52f, cy + r * 0.40f, cx - r * 0.64f, cy - r * 0.52f)
                        close()
                    }
                    drawPath(
                        path = carrot,
                        brush = Brush.linearGradient(
                            colors = listOf(Color(0xFFFFB76B), item.color, Color(0xFFD9641A)),
                            start = Offset(cx - r * 0.6f, cy - r * 0.6f),
                            end = Offset(cx + r * 0.6f, cy + r * 1.0f)
                        )
                    )
                    val ridgeW = (r * 0.09f).coerceIn(1f, 2.8f)
                    drawLine(Color(0xFFD9641A).copy(alpha = 0.55f), Offset(cx - r * 0.34f, cy - r * 0.22f), Offset(cx + r * 0.12f, cy - r * 0.22f), strokeWidth = ridgeW, cap = StrokeCap.Round)
                    drawLine(Color(0xFFD9641A).copy(alpha = 0.55f), Offset(cx - r * 0.10f, cy + r * 0.14f), Offset(cx + r * 0.28f, cy + r * 0.14f), strokeWidth = ridgeW, cap = StrokeCap.Round)
                    drawLine(Color.White.copy(alpha = 0.45f), Offset(cx - r * 0.36f, cy - r * 0.40f), Offset(cx - r * 0.14f, cy + r * 0.48f), strokeWidth = ridgeW * 1.2f, cap = StrokeCap.Round)
                }
            }
        }
    }
}
