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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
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
import com.example.tvgame.ui.components.drawClayOval
import com.example.tvgame.ui.components.drawClayRoundBlock
import com.example.tvgame.ui.components.drawClaySphere
import com.example.tvgame.ui.components.drawPictureBookGroundShadow
import com.example.tvgame.ui.theme.CreamBorder
import com.example.tvgame.ui.theme.CreamCard
import com.example.tvgame.ui.theme.FocusRingGold
import com.example.tvgame.ui.theme.OutlineWarm
import com.example.tvgame.ui.theme.StarGold
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.random.Random

enum class Age56GridMode {
    /** D3：树屋 2×2 捉迷藏（矩阵数独启蒙：每行每列不重复） */
    SUDOKU_2X2,
    /** D4：蝴蝶翅膀画对称（左右中轴镜像变换，区分平移陷阱） */
    BUTTERFLY_MIRROR,
    /** D7：树屋 3×3 大推理（九宫格行列交叉排除） */
    SUDOKU_3X3,
    /** D9：积木翻转拼新形（2 个半圆拼圆、2 个直角三角拼正方、方+三角拼小屋、2 个正方拼长方） */
    SHAPE_COMPOSE,
    /** D10：神秘朋友排除法（双否定视觉线索排除推理） */
    CLUE_ELIMINATION,
    /** D17 综合赛：树屋逻辑大师赛（数独 + 蝴蝶对称 + 图形合成 + 线索排除 4 合 1） */
    GRAND_LOGIC_MIX
}

enum class TreehouseCritter(val spoken: LocalizedText, val mainColor: Color) {
    BUNNY(LocalizedText("小白兔", "Bunny", "うさぎ", "토끼"), Color(0xFFFFFAF2)),
    BEAR(LocalizedText("棕小熊", "Bear", "くま", "곰돌이"), Color(0xFFC5834B)),
    FROG(LocalizedText("绿青蛙", "Frog", "かえる", "개구리"), Color(0xFF57B868));

    val audioKey: String
        get() = "grid_opt_${name.lowercase()}"
}

data class WingSpotPattern(
    val innerDotColor: Color,
    val outerDotColor: Color,
    val mirroredCorrectly: Boolean = true
) {
    private fun dotKey(c: Color): String = when (c) {
        Color(0xFFFFCA3A) -> "yellow"
        Color(0xFF3CAED8) -> "blue"
        Color(0xFF57B868) -> "green"
        else -> "red"
    }

    private fun dotName(c: Color): LocalizedText = when (c) {
        Color(0xFFFFCA3A) -> LocalizedText("黄", "yellow")
        Color(0xFF3CAED8) -> LocalizedText("蓝", "blue")
        Color(0xFF57B868) -> LocalizedText("绿", "green")
        else -> LocalizedText("红", "red")
    }

    fun spokenDesc(lang: AppLanguage): String {
        val inN = dotName(innerDotColor).get(lang)
        val outN = dotName(outerDotColor).get(lang)
        return if (mirroredCorrectly) {
            LocalizedText("内侧大${inN}点、外侧小${outN}点", "Big $inN inside, small $outN outside").get(lang)
        } else {
            LocalizedText("外侧大${inN}点、内侧小${outN}点", "Big $inN outside, small $outN inside").get(lang)
        }
    }

    val audioKey: String
        get() = "wing_opt_${dotKey(innerDotColor)}_${dotKey(outerDotColor)}_${if (mirroredCorrectly) "mir" else "shift"}"
}

enum class ComposeBlueprint(val spokenTarget: LocalizedText) {
    TWO_SEMICIRCLES_TO_CIRCLE(LocalizedText("拼成大圆球", "Full Circle", "まる", "동그라미")),
    TWO_TRIANGLES_TO_SQUARE(LocalizedText("拼成正方形", "Square Block", "しかく", "네모")),
    SQUARE_TRIANGLE_TO_HOUSE(LocalizedText("拼成尖顶小屋", "Pointy House", "おうち", "뾰족집")),
    TWO_SQUARES_TO_RECTANGLE(LocalizedText("拼成长方形", "Long Rectangle", "ながしかく", "직사각형"));

    val audioKey: String
        get() = "grid_cmp_${name.lowercase()}"
}

data class DressedSuspect(
    val critter: TreehouseCritter,
    val hatColor: Color?,
    val hatSpoken: LocalizedText
) {
    fun spokenLabel(lang: AppLanguage): String =
        "${hatSpoken.get(lang)}${critter.spoken.get(lang)}"

    val audioKey: String
        get() {
            val hKey = when (hatColor) {
                Color(0xFFEF5B5B) -> "red"
                Color(0xFF3CAED8) -> "blue"
                Color(0xFFFFCA3A) -> "yellow"
                else -> "none"
            }
            return "grid_sus_${hKey}_${critter.name.lowercase()}"
        }
}

internal sealed interface GridLogicRound {
    val id: String
    val isGuided: Boolean
    val promptTitle: LocalizedText
    val spokenPrompt: LocalizedText

    val promptRawKey: String
        get() = "grid_${id}_prompt"

    data class SudokuRound(
        override val id: String,
        override val isGuided: Boolean,
        val gridSize: Int,
        val cells: List<TreehouseCritter?>,
        val answer: TreehouseCritter,
        val options: List<TreehouseCritter>,
        override val promptTitle: LocalizedText,
        override val spokenPrompt: LocalizedText
    ) : GridLogicRound

    data class MirrorRound(
        override val id: String,
        override val isGuided: Boolean,
        val wingBaseColor: Color,
        val leftPattern: WingSpotPattern,
        val rightOptions: List<WingSpotPattern>,
        val correctIndex: Int,
        override val promptTitle: LocalizedText,
        override val spokenPrompt: LocalizedText
    ) : GridLogicRound

    data class ComposeRound(
        override val id: String,
        override val isGuided: Boolean,
        val blueprint: ComposeBlueprint,
        val options: List<ComposeBlueprint>,
        override val promptTitle: LocalizedText,
        override val spokenPrompt: LocalizedText
    ) : GridLogicRound

    data class EliminationRound(
        override val id: String,
        override val isGuided: Boolean,
        val bannedCritter: TreehouseCritter,
        val bannedHatColor: Color,
        val suspects: List<DressedSuspect>,
        val correctIndex: Int,
        override val promptTitle: LocalizedText,
        override val spokenPrompt: LocalizedText
    ) : GridLogicRound
}

private val LogicPurple = Color(0xFF7B61FF)

/**
 * 5–6 岁核心引擎 `GRID_SYMMETRY`（树屋数独、蝴蝶镜像对称、图形拼合与多条件排除推理剧场）
 * - 支持全矩阵盘面变式、蝴蝶斑点色组、图形拼合蓝图与多组侦探排除案按 `sessionSeed` 随机抽样和选项重排。
 */
@Composable
fun GridSymmetryScreen(
    language: AppLanguage,
    audioManager: KidsAudioManager,
    gridMode: Age56GridMode,
    levelTitle: LocalizedText,
    onLevelCompleted: (stars: Int) -> Unit,
    onBackToHome: () -> Unit
) {
    val dailyCtx = LocalDailySessionContext.current
    val isQuickReview = dailyCtx?.quickReview == true
    val strings = AppStringsProvider.get(language)
    var sessionSeed by remember(gridMode) { mutableIntStateOf(Random.nextInt()) }
    val rounds = remember(gridMode, isQuickReview, sessionSeed) {
        buildGridLogicRounds(gridMode, seed = sessionSeed, isQuickReview = isQuickReview)
    }
    val totalStars = remember(rounds) { rounds.count { !it.isGuided }.coerceAtLeast(1) }
    val scope = rememberCoroutineScope()

    var inIntro by remember(isQuickReview, gridMode) {
        mutableStateOf(!isQuickReview)
    }
    var roundIdx by remember(gridMode, isQuickReview, sessionSeed) { mutableIntStateOf(0) }
    var earnedStars by remember(gridMode, sessionSeed) { mutableIntStateOf(0) }
    var isComplete by remember(gridMode, sessionSeed) { mutableStateOf(false) }
    var isTransitioning by remember { mutableStateOf(false) }
    var solvedCurrent by remember { mutableStateOf(false) }
    var wrongIdx by remember { mutableStateOf<Int?>(null) }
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
            accentColor = LogicPurple,
            showWatchStep = !isQuickReview
        )
    }

    BackHandler {
        audioManager.speakByKey(strings.backToHomeVoice, "back_to_home")
        onBackToHome()
    }

    LaunchedEffect(inIntro, roundIdx, isComplete, language, sessionSeed) {
        if (!isComplete && !inIntro) {
            solvedCurrent = false
            wrongIdx = null
            wrongAttempts = 0
            audioManager.speakByKey(currentRound.spokenPrompt.get(language), currentRound.promptRawKey)
        }
    }

    StorybookTvScaffold {
        if (isComplete) {
            StickerRewardStage(
                language = language,
                audioManager = audioManager,
                sticker = when (gridMode) {
                    Age56GridMode.SUDOKU_2X2,
                    Age56GridMode.SUDOKU_3X3,
                    Age56GridMode.CLUE_ELIMINATION,
                    Age56GridMode.GRAND_LOGIC_MIX -> StickerId.FOREST_DETECTIVE
                    Age56GridMode.BUTTERFLY_MIRROR,
                    Age56GridMode.SHAPE_COMPOSE -> StickerId.SHAPE_CARPENTER
                },
                earnedStars = totalStars,
                accentColor = LogicPurple,
                onGrantReward = { onLevelCompleted(totalStars) },
                onBackToHome = onBackToHome,
                onReplay = {
                    sessionSeed += 1
                    inIntro = !isQuickReview
                    roundIdx = 0
                    earnedStars = 0
                    isComplete = false
                    isTransitioning = false
                }
            )
        } else if (inIntro) {
            GridSymmetryIntroTheater(
                language = language,
                audioManager = audioManager,
                gridMode = gridMode,
                topTitle = levelTitle.get(language),
                earnedStars = earnedStars,
                totalStars = totalStars,
                stageBadge = stageStrip,
                isInputLocked = isTransitioning,
                onFinishedIntro = { inIntro = false }
            )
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
                    accentColor = LogicPurple,
                    earnedStars = earnedStars,
                    totalStars = totalStars,
                    centerContent = stageStrip
                )

                MascotPromptBubble(
                    title = currentRound.promptTitle.get(language),
                    subtitle = null,
                    accentColor = LogicPurple
                )

                Box(
                    modifier = Modifier
                        .width(420.dp)
                        .height(148.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .background(CreamCard)
                        .border(3.dp, LogicPurple.copy(alpha = 0.55f), RoundedCornerShape(28.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (solvedCurrent) {
                        RotatingSunburst(color = StarGold, modifier = Modifier.size(144.dp))
                    }
                    when (currentRound) {
                        is GridLogicRound.SudokuRound -> TreehouseSudokuBoardCanvas(
                            gridSize = currentRound.gridSize,
                            cells = currentRound.cells,
                            solvedAnswer = if (solvedCurrent) currentRound.answer else null,
                            modifier = Modifier.size(if (currentRound.gridSize == 2) 132.dp else 138.dp)
                        )
                        is GridLogicRound.MirrorRound -> ButterflySymmetryCanvas(
                            wingBaseColor = currentRound.wingBaseColor,
                            leftSpot = currentRound.leftPattern,
                            rightSpot = if (solvedCurrent) currentRound.rightOptions[currentRound.correctIndex] else null,
                            modifier = Modifier.size(width = 240.dp, height = 132.dp)
                        )
                        is GridLogicRound.ComposeRound -> ShapePartsSplitCanvas(
                            blueprint = currentRound.blueprint,
                            fused = solvedCurrent,
                            modifier = Modifier.size(width = 260.dp, height = 128.dp)
                        )
                        is GridLogicRound.EliminationRound -> EliminationCluesBoardCanvas(
                            bannedCritter = currentRound.bannedCritter,
                            bannedHatColor = currentRound.bannedHatColor,
                            modifier = Modifier.size(width = 300.dp, height = 124.dp)
                        )
                    }
                }

                val optionCount = when (currentRound) {
                    is GridLogicRound.SudokuRound -> currentRound.options.size
                    is GridLogicRound.MirrorRound -> currentRound.rightOptions.size
                    is GridLogicRound.ComposeRound -> currentRound.options.size
                    is GridLogicRound.EliminationRound -> currentRound.suspects.size
                }

                key(sessionSeed, roundIdx, currentRound.id) {
                    VoiceChoiceGroup(enabled = !isTransitioning && !solvedCurrent) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (idx in 0 until optionCount) {
                            val isCorrect = when (currentRound) {
                                is GridLogicRound.SudokuRound -> currentRound.options[idx] == currentRound.answer
                                is GridLogicRound.MirrorRound -> idx == currentRound.correctIndex
                                is GridLogicRound.ComposeRound -> currentRound.options[idx] == currentRound.blueprint
                                is GridLogicRound.EliminationRound -> idx == currentRound.correctIndex
                            }
                            val isCelebrating = solvedCurrent && isCorrect
                            val isShaking = wrongIdx == idx
                            var cardFocused by remember { mutableStateOf(false) }

                            val shakeX = remember { Animatable(0f) }
                            val dimmed = !isCorrect && (currentRound.isGuided || solvedCurrent)
                            val alphaAnim by animateFloatAsState(
                                targetValue = if (dimmed) 0.45f else 1f,
                                animationSpec = tween(220),
                                label = "grid_opt_dim"
                            )

                            LaunchedEffect(isShaking) {
                                if (isShaking) {
                                    listOf(-15f, 15f, -9f, 9f, 0f).forEach { shakeX.animateTo(it, tween(68)) }
                                }
                            }

                            val pointerMode = when {
                                isCelebrating -> GuidedPointerMode.CELEBRATE
                                isCorrect && (currentRound.isGuided || showRescue) -> GuidedPointerMode.FULL_BOUNCE
                                else -> GuidedPointerMode.NONE
                            }

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                GuidedCardPointer(
                                    mode = pointerMode,
                                    accentColor = LogicPurple,
                                    isCardFocused = cardFocused
                                )

                                ToyFocusCard(
                                    modifier = (if (idx == 0) Modifier.focusRequester(firstFocus) else Modifier)
                                        .width(184.dp)
                                        .height(128.dp)
                                        .offset { IntOffset(shakeX.value.roundToInt(), 0) },
                                    baseColor = if (isCelebrating) Color(0xFFFFF8DC) else CreamCard,
                                    depthColor = if (isCelebrating) FocusRingGold else CreamBorder,
                                    cornerRadius = 28.dp,
                                    focusedScale = 1.10f,
                                    selectedRingColor = when {
                                        isCelebrating -> StarGold
                                        pointerMode == GuidedPointerMode.FULL_BOUNCE -> LogicPurple
                                        else -> null
                                    },
                                    onFocusStateChanged = { cardFocused = it },
                                    onFocused = {
                                        if (idx == 0 && suppressFirstVoice) {
                                            suppressFirstVoice = false
                                        } else if (!isTransitioning) {
                                            audioManager.playFocusTick()
                                            val (spoken, optKey) = when (currentRound) {
                                                is GridLogicRound.SudokuRound -> {
                                                    val c = currentRound.options[idx]
                                                    c.spoken.get(language) to c.audioKey
                                                }
                                                is GridLogicRound.ComposeRound -> {
                                                    val b = currentRound.options[idx]
                                                    b.spokenTarget.get(language) to b.audioKey
                                                }
                                                is GridLogicRound.EliminationRound -> {
                                                    val s = currentRound.suspects[idx]
                                                    s.spokenLabel(language) to s.audioKey
                                                }
                                                is GridLogicRound.MirrorRound -> {
                                                    val w = currentRound.rightOptions[idx]
                                                    w.spokenDesc(language) to w.audioKey
                                                }
                                            }
                                            if (spoken.isNotBlank()) audioManager.speakByKey(spoken, optKey)
                                        }
                                    },
                                    onSelected = {
                                        if (isTransitioning) return@ToyFocusCard
                                        if (isCorrect) {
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
                                            wrongIdx = idx
                                            wrongAttempts += 1
                                            audioManager.speakWrongThenReplayQuestion(
                                                scope = scope,
                                                language = language,
                                                questionFallback = currentRound.spokenPrompt.get(language),
                                                questionRawKey = currentRound.promptRawKey
                                            )
                                            scope.launch {
                                                delay(620L)
                                                wrongIdx = null
                                            }
                                        }
                                    }
                                ) { focusedNow ->
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(12.dp)
                                            .graphicsLayer {
                                                alpha = if (focusedNow && dimmed) 0.78f else alphaAnim
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        when (currentRound) {
                                            is GridLogicRound.SudokuRound -> CritterAvatarCanvas(
                                                critter = currentRound.options[idx],
                                                modifier = Modifier.size(92.dp)
                                            )
                                            is GridLogicRound.MirrorRound -> RightWingCandidateCanvas(
                                                wingBaseColor = currentRound.wingBaseColor,
                                                spot = currentRound.rightOptions[idx],
                                                modifier = Modifier.size(96.dp)
                                            )
                                            is GridLogicRound.ComposeRound -> ComposedShapeTargetCanvas(
                                                blueprint = currentRound.options[idx],
                                                modifier = Modifier.size(92.dp)
                                            )
                                            is GridLogicRound.EliminationRound -> DressedSuspectCanvas(
                                                suspect = currentRound.suspects[idx],
                                                modifier = Modifier.size(98.dp)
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
private fun GridSymmetryIntroTheater(
    language: AppLanguage,
    audioManager: KidsAudioManager,
    gridMode: Age56GridMode,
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

    val inviteVoice = remember(gridMode, language) {
        when (gridMode) {
            Age56GridMode.SUDOKU_2X2, Age56GridMode.SUDOKU_3X3, Age56GridMode.GRAND_LOGIC_MIX -> LocalizedText(
                "动物树屋捉迷藏：每一横排、每一竖列的小动物都不能重复哦！按确认键揭晓问号窗是谁！",
                "In the Treehouse Sudoku, each row and column has every friend once! Press OK!"
            )
            Age56GridMode.BUTTERFLY_MIRROR -> LocalizedText(
                "蝴蝶左右两片翅膀像照镜子一样对称！靠近身体的斑点还在里面，按确认键合上对称右翅吧！",
                "Butterfly wings are mirror images! Press OK to mirror the left wing onto the right!"
            )
            Age56GridMode.SHAPE_COMPOSE -> LocalizedText(
                "看这两块弯弯的半圆积木，按一下确认键把它们面对面拼起来会变成什么呢？",
                "Press OK to slide the two semicircles together into a brand-new shape!"
            )
            Age56GridMode.CLUE_ELIMINATION -> LocalizedText(
                "侦探排除法：打叉的线索代表不是它！按确认键排除干扰，抓出真正的神秘朋友吧！",
                "Crossed-out clues tell us what to rule out! Press OK to find the mystery friend!"
            )
        }.get(language)
    }

    val doneVoice = remember(language) {
        LocalizedText(
            "推理完全正确！再按一次确认键亲自开始大闯关吧！",
            "Brilliant deduction! Press OK again to start the challenge!"
        ).get(language)
    }

    val inviteRawKey = remember(gridMode) {
        when (gridMode) {
            Age56GridMode.SUDOKU_2X2, Age56GridMode.SUDOKU_3X3, Age56GridMode.GRAND_LOGIC_MIX -> "grid_sudoku_intro"
            Age56GridMode.BUTTERFLY_MIRROR -> "grid_mirror_intro"
            Age56GridMode.SHAPE_COMPOSE -> "grid_compose_intro"
            Age56GridMode.CLUE_ELIMINATION -> "grid_clue_intro"
        }
    }

    LaunchedEffect(Unit) {
        delay(80L)
        runCatching { stageFocus.requestFocus() }
        audioManager.speakByKey(inviteVoice, inviteRawKey)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .onPreviewKeyEvent { ev ->
                if (ev.type == KeyEventType.KeyUp && ev.key == Key.DirectionUp) {
                    audioManager.playFocusTick()
                    if (step == 0) {
                        audioManager.speakByKey(inviteVoice, inviteRawKey)
                    } else {
                        audioManager.speakByKey(doneVoice, "grid_intro_done")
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
            accentColor = LogicPurple,
            earnedStars = earnedStars,
            totalStars = totalStars,
            centerContent = stageBadge
        )

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            GuidedCardPointer(
                mode = if (step == 0) GuidedPointerMode.FULL_BOUNCE else GuidedPointerMode.CELEBRATE,
                accentColor = LogicPurple,
                isCardFocused = false
            )

            ToyFocusCard(
                modifier = Modifier
                    .focusRequester(stageFocus)
                    .width(748.dp)
                    .height(306.dp),
                baseColor = CreamCard,
                depthColor = LogicPurple.copy(alpha = 0.55f),
                cornerRadius = 38.dp,
                focusedScale = 1.03f,
                selectedRingColor = LogicPurple,
                onSelected = {
                    if (isInputLocked || isAnimating) return@ToyFocusCard
                    if (step == 0) {
                        isAnimating = true
                        scope.launch {
                            audioManager.playSuccessChime()
                            step = 1
                            audioManager.speakByKey(doneVoice, "grid_intro_done")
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
                                colors = listOf(Color(0xFFF3EEFF), Color(0xFFFFFBF2))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (step >= 1) {
                        RotatingSunburst(color = StarGold, modifier = Modifier.size(228.dp))
                    }
                    when (gridMode) {
                        Age56GridMode.SUDOKU_2X2 -> TreehouseSudokuBoardCanvas(
                            gridSize = 2,
                            cells = listOf(TreehouseCritter.BUNNY, TreehouseCritter.BEAR, TreehouseCritter.BEAR, null),
                            solvedAnswer = if (step >= 1) TreehouseCritter.BUNNY else null,
                            modifier = Modifier.size(204.dp)
                        )
                        Age56GridMode.SUDOKU_3X3, Age56GridMode.GRAND_LOGIC_MIX -> TreehouseSudokuBoardCanvas(
                            gridSize = 3,
                            cells = listOf(
                                TreehouseCritter.BUNNY, TreehouseCritter.BEAR, TreehouseCritter.FROG,
                                TreehouseCritter.BEAR, TreehouseCritter.FROG, TreehouseCritter.BUNNY,
                                TreehouseCritter.FROG, TreehouseCritter.BUNNY, null
                            ),
                            solvedAnswer = if (step >= 1) TreehouseCritter.BEAR else null,
                            modifier = Modifier.size(214.dp)
                        )
                        Age56GridMode.BUTTERFLY_MIRROR -> ButterflySymmetryCanvas(
                            wingBaseColor = Color(0xFFFF8FAB),
                            leftSpot = WingSpotPattern(Color(0xFFFFCA3A), Color(0xFF3CAED8), mirroredCorrectly = true),
                            rightSpot = if (step >= 1) WingSpotPattern(Color(0xFFFFCA3A), Color(0xFF3CAED8), mirroredCorrectly = true) else null,
                            modifier = Modifier.size(width = 340.dp, height = 204.dp)
                        )
                        Age56GridMode.SHAPE_COMPOSE -> ShapePartsSplitCanvas(
                            blueprint = ComposeBlueprint.TWO_SEMICIRCLES_TO_CIRCLE,
                            fused = step >= 1,
                            modifier = Modifier.size(width = 340.dp, height = 200.dp)
                        )
                        Age56GridMode.CLUE_ELIMINATION -> {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(24.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                EliminationCluesBoardCanvas(
                                    bannedCritter = TreehouseCritter.BUNNY,
                                    bannedHatColor = Color(0xFF3CAED8),
                                    modifier = Modifier.size(width = 240.dp, height = 150.dp)
                                )
                                if (step >= 1) {
                                    DressedSuspectCanvas(
                                        suspect = DressedSuspect(TreehouseCritter.BEAR, Color(0xFFEF5B5B), LocalizedText("红帽", "Red Hat ")),
                                        modifier = Modifier.size(144.dp)
                                    )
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
fun Age56GridModeIcon(
    mode: Age56GridMode,
    modifier: Modifier = Modifier
) {
    when (mode) {
        Age56GridMode.SUDOKU_2X2 -> TreehouseSudokuBoardCanvas(
            gridSize = 2,
            cells = listOf(TreehouseCritter.BUNNY, TreehouseCritter.BEAR, TreehouseCritter.BEAR, null),
            solvedAnswer = null,
            modifier = modifier
        )
        Age56GridMode.SUDOKU_3X3, Age56GridMode.GRAND_LOGIC_MIX -> TreehouseSudokuBoardCanvas(
            gridSize = 3,
            cells = listOf(
                TreehouseCritter.BUNNY, TreehouseCritter.BEAR, TreehouseCritter.FROG,
                TreehouseCritter.BEAR, null, TreehouseCritter.BUNNY,
                TreehouseCritter.FROG, TreehouseCritter.BUNNY, TreehouseCritter.BEAR
            ),
            solvedAnswer = null,
            modifier = modifier
        )
        Age56GridMode.BUTTERFLY_MIRROR -> ButterflySymmetryCanvas(
            wingBaseColor = Color(0xFFFF8FAB),
            leftSpot = WingSpotPattern(Color(0xFFFFCA3A), Color(0xFF3CAED8), true),
            rightSpot = WingSpotPattern(Color(0xFFFFCA3A), Color(0xFF3CAED8), true),
            modifier = modifier
        )
        Age56GridMode.SHAPE_COMPOSE -> ComposedShapeTargetCanvas(
            blueprint = ComposeBlueprint.SQUARE_TRIANGLE_TO_HOUSE,
            modifier = modifier
        )
        Age56GridMode.CLUE_ELIMINATION -> DressedSuspectCanvas(
            suspect = DressedSuspect(TreehouseCritter.BEAR, Color(0xFFEF5B5B), LocalizedText("红帽", "Red Hat ")),
            modifier = modifier
        )
    }
}

@Composable
private fun TreehouseSudokuBoardCanvas(
    gridSize: Int,
    cells: List<TreehouseCritter?>,
    solvedAnswer: TreehouseCritter?,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val minDim = size.minDimension
        drawClayRoundBlock(
            topLeft = Offset.Zero,
            blockSize = size,
            baseColor = Color(0xFF9C663F),
            cornerRadius = minDim * 0.13f
        )
        val pad = w * 0.062f
        val cellSpan = (w - pad * (gridSize + 1)) / gridSize
        val cellCr = CornerRadius(cellSpan * 0.20f, cellSpan * 0.20f)
        val dashW = (cellSpan * 0.075f).coerceIn(1.4f, 4f)
        val dashStep = (cellSpan * 0.13f).coerceIn(2.5f, 7f)

        for (r in 0 until gridSize) {
            for (c in 0 until gridSize) {
                val idx = r * gridSize + c
                val left = pad + c * (cellSpan + pad)
                val top = pad + r * (cellSpan + pad)
                val critter = cells.getOrNull(idx) ?: solvedAnswer

                // 内凹木窗暗影框 + 暖白窗底
                drawRoundRect(
                    color = Color(0xFF6B4226).copy(alpha = 0.35f),
                    topLeft = Offset(left, top),
                    size = Size(cellSpan, cellSpan),
                    cornerRadius = cellCr
                )
                drawRoundRect(
                    color = if (cells.getOrNull(idx) == null) Color(0xFFFFF8DC) else Color(0xFFFFFBF4),
                    topLeft = Offset(left, top + cellSpan * 0.04f),
                    size = Size(cellSpan, cellSpan * 0.96f),
                    cornerRadius = cellCr
                )
                if (critter != null) {
                    drawMiniCritterInBox(critter, Offset(left + cellSpan * 0.5f, top + cellSpan * 0.57f), cellSpan * 0.33f)
                } else {
                    drawCircle(
                        color = LogicPurple,
                        radius = cellSpan * 0.28f,
                        center = Offset(left + cellSpan * 0.5f, top + cellSpan * 0.52f),
                        style = Stroke(width = dashW, pathEffect = PathEffect.dashPathEffect(floatArrayOf(dashStep, dashStep * 0.8f), 0f))
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawMiniCritterInBox(critter: TreehouseCritter, center: Offset, r: Float) {
    drawPictureBookGroundShadow(center.x, center.y + r * 0.96f, r * 1.55f, r * 0.30f, alpha = 0.16f)
    when (critter) {
        TreehouseCritter.BUNNY -> {
            drawClayOval(Offset(center.x - r * 0.68f, center.y - r * 1.52f), Size(r * 0.54f, r * 1.18f), critter.mainColor)
            drawClayOval(Offset(center.x - r * 0.54f, center.y - r * 1.32f), Size(r * 0.26f, r * 0.76f), Color(0xFFFFAFCC), highlightAlpha = 0.2f)
            drawClayOval(Offset(center.x + r * 0.14f, center.y - r * 1.52f), Size(r * 0.54f, r * 1.18f), critter.mainColor)
            drawClayOval(Offset(center.x + r * 0.28f, center.y - r * 1.32f), Size(r * 0.26f, r * 0.76f), Color(0xFFFFAFCC), highlightAlpha = 0.2f)
            drawCircle(Color(0xFFD6C2AE), radius = r * 1.03f, center = center)
            drawClaySphere(center, r, critter.mainColor)
        }
        TreehouseCritter.BEAR -> {
            val earL = Offset(center.x - r * 0.68f, center.y - r * 0.68f)
            val earR = Offset(center.x + r * 0.68f, center.y - r * 0.68f)
            drawClaySphere(earL, r * 0.42f, critter.mainColor)
            drawClaySphere(earR, r * 0.42f, critter.mainColor)
            drawCircle(Color(0xFFF3D5B5), radius = r * 0.22f, center = earL)
            drawCircle(Color(0xFFF3D5B5), radius = r * 0.22f, center = earR)
            drawClaySphere(center, r, critter.mainColor)
            drawClayOval(Offset(center.x - r * 0.42f, center.y - r * 0.04f), Size(r * 0.84f, r * 0.58f), Color(0xFFF7E2C6))
        }
        TreehouseCritter.FROG -> {
            val bumpL = Offset(center.x - r * 0.52f, center.y - r * 0.70f)
            val bumpR = Offset(center.x + r * 0.52f, center.y - r * 0.70f)
            drawClaySphere(bumpL, r * 0.44f, critter.mainColor)
            drawClaySphere(bumpR, r * 0.44f, critter.mainColor)
            drawClaySphere(center, r, critter.mainColor)
            drawCircle(Color.White, radius = r * 0.26f, center = bumpL)
            drawCircle(Color.White, radius = r * 0.26f, center = bumpR)
            drawCircle(OutlineWarm, radius = r * 0.15f, center = bumpL)
            drawCircle(OutlineWarm, radius = r * 0.15f, center = bumpR)
            val cR = (r * 0.06f).coerceAtLeast(0.5f)
            drawCircle(Color.White, radius = cR, center = bumpL + Offset(-r * 0.04f, -r * 0.04f))
            drawCircle(Color.White, radius = cR, center = bumpR + Offset(-r * 0.04f, -r * 0.04f))
        }
    }

    if (critter != TreehouseCritter.FROG) {
        val eyeL = Offset(center.x - r * 0.36f, center.y - r * 0.14f)
        val eyeR = Offset(center.x + r * 0.36f, center.y - r * 0.14f)
        val eyeRad = r * 0.155f
        drawCircle(OutlineWarm, radius = eyeRad, center = eyeL)
        drawCircle(OutlineWarm, radius = eyeRad, center = eyeR)
        val catchRad = (eyeRad * 0.40f).coerceAtLeast(0.5f)
        drawCircle(Color.White, radius = catchRad, center = eyeL + Offset(-eyeRad * 0.25f, -eyeRad * 0.25f))
        drawCircle(Color.White, radius = catchRad, center = eyeR + Offset(-eyeRad * 0.25f, -eyeRad * 0.25f))
        val noseColor = if (critter == TreehouseCritter.BUNNY) Color(0xFFFF7597) else OutlineWarm
        drawClaySphere(Offset(center.x, center.y + r * 0.10f), r * 0.14f, noseColor)
    } else {
        drawArc(
            color = OutlineWarm,
            startAngle = 20f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(center.x - r * 0.34f, center.y - r * 0.04f),
            size = Size(r * 0.68f, r * 0.42f),
            style = Stroke(width = (r * 0.13f).coerceIn(1f, 3f), cap = StrokeCap.Round)
        )
    }
    drawCircle(Color(0xFFFF8FAB).copy(alpha = 0.65f), radius = r * 0.18f, center = Offset(center.x - r * 0.56f, center.y + r * 0.14f))
    drawCircle(Color(0xFFFF8FAB).copy(alpha = 0.65f), radius = r * 0.18f, center = Offset(center.x + r * 0.56f, center.y + r * 0.14f))
}

@Composable
private fun CritterAvatarCanvas(critter: TreehouseCritter, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        drawMiniCritterInBox(critter, Offset(size.width * 0.5f, size.height * 0.58f), size.minDimension * 0.30f)
    }
}

@Composable
private fun ButterflySymmetryCanvas(
    wingBaseColor: Color,
    leftSpot: WingSpotPattern,
    rightSpot: WingSpotPattern?,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val minDim = size.minDimension
        val cx = w * 0.5f

        // 左翼：双叶立体蝴蝶翅（上大前翅 + 下圆后翅）+ 立体黏土内大斑/外小斑
        drawClayOval(Offset(w * 0.13f, h * 0.46f), Size(w * 0.33f, h * 0.42f), wingBaseColor, highlightAlpha = 0.25f)
        drawClayOval(Offset(w * 0.07f, h * 0.13f), Size(w * 0.39f, h * 0.46f), wingBaseColor, highlightAlpha = 0.38f)
        drawClaySphere(Offset(w * 0.34f, h * 0.40f), h * 0.135f, leftSpot.innerDotColor)
        drawClaySphere(Offset(w * 0.17f, h * 0.61f), h * 0.082f, leftSpot.outerDotColor)

        if (rightSpot != null) {
            drawClayOval(Offset(w * 0.54f, h * 0.46f), Size(w * 0.33f, h * 0.42f), wingBaseColor, highlightAlpha = 0.25f)
            drawClayOval(Offset(w * 0.54f, h * 0.13f), Size(w * 0.39f, h * 0.46f), wingBaseColor, highlightAlpha = 0.38f)
            val firstX = if (rightSpot.mirroredCorrectly) w * 0.66f else w * 0.83f
            val secondX = if (rightSpot.mirroredCorrectly) w * 0.83f else w * 0.66f
            drawClaySphere(Offset(firstX, h * 0.40f), h * 0.135f, rightSpot.innerDotColor)
            drawClaySphere(Offset(secondX, h * 0.61f), h * 0.082f, rightSpot.outerDotColor)
        } else {
            val dashW = (minDim * 0.032f).coerceIn(1.5f, 4.2f)
            val dashLen = (minDim * 0.065f).coerceIn(3f, 9f)
            drawOval(
                color = LogicPurple,
                topLeft = Offset(w * 0.54f, h * 0.14f),
                size = Size(w * 0.38f, h * 0.74f),
                style = Stroke(width = dashW, pathEffect = PathEffect.dashPathEffect(floatArrayOf(dashLen, dashLen * 0.7f), 0f))
            )
        }

        // 立体蝴蝶身体、小脑袋、卷曲触角与金色对称中轴虚线
        val antW = (minDim * 0.024f).coerceIn(1.2f, 3f)
        drawLine(Color(0xFF4A3B32), Offset(cx - w * 0.015f, h * 0.18f), Offset(cx - w * 0.08f, h * 0.07f), strokeWidth = antW, cap = StrokeCap.Round)
        drawLine(Color(0xFF4A3B32), Offset(cx + w * 0.015f, h * 0.18f), Offset(cx + w * 0.08f, h * 0.07f), strokeWidth = antW, cap = StrokeCap.Round)
        drawClaySphere(Offset(cx - w * 0.08f, h * 0.07f), minDim * 0.026f, StarGold)
        drawClaySphere(Offset(cx + w * 0.08f, h * 0.07f), minDim * 0.026f, StarGold)
        drawClayOval(Offset(cx - w * 0.038f, h * 0.22f), Size(w * 0.076f, h * 0.62f), Color(0xFF4A3B32), highlightAlpha = 0.24f)
        drawClaySphere(Offset(cx, h * 0.20f), minDim * 0.065f, Color(0xFF4A3B32))

        val axisW = (minDim * 0.022f).coerceIn(1.2f, 3.2f)
        val axisDash = (minDim * 0.048f).coerceIn(2.5f, 6.5f)
        drawLine(
            color = StarGold,
            start = Offset(cx, h * 0.03f),
            end = Offset(cx, h * 0.97f),
            strokeWidth = axisW,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(axisDash, axisDash * 0.8f), 0f)
        )
    }
}

@Composable
private fun RightWingCandidateCanvas(
    wingBaseColor: Color,
    spot: WingSpotPattern,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val minDim = size.minDimension
        val axisW = (minDim * 0.058f).coerceIn(2f, 6f)

        drawLine(
            color = Color(0xFF4A3B32),
            start = Offset(w * 0.12f, h * 0.12f),
            end = Offset(w * 0.12f, h * 0.88f),
            strokeWidth = axisW,
            cap = StrokeCap.Round
        )
        drawClayOval(Offset(w * 0.18f, h * 0.45f), Size(w * 0.64f, h * 0.43f), wingBaseColor, highlightAlpha = 0.25f)
        drawClayOval(Offset(w * 0.18f, h * 0.11f), Size(w * 0.73f, h * 0.48f), wingBaseColor, highlightAlpha = 0.38f)

        val innerX = if (spot.mirroredCorrectly) w * 0.38f else w * 0.70f
        val outerX = if (spot.mirroredCorrectly) w * 0.70f else w * 0.38f
        drawClaySphere(Offset(innerX, h * 0.40f), h * 0.145f, spot.innerDotColor)
        drawClaySphere(Offset(outerX, h * 0.62f), h * 0.090f, spot.outerDotColor)
    }
}

@Composable
private fun ShapePartsSplitCanvas(
    blueprint: ComposeBlueprint,
    fused: Boolean,
    modifier: Modifier = Modifier
) {
    if (fused) {
        ComposedShapeTargetCanvas(blueprint = blueprint, modifier = modifier)
        return
    }
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        when (blueprint) {
            ComposeBlueprint.TWO_SEMICIRCLES_TO_CIRCLE -> {
                val d = h * 0.64f
                val brushL = Brush.radialGradient(
                    colors = listOf(Color(0xFF8BE0FF), Color(0xFF3CAED8), Color(0xFF217CA3)),
                    center = Offset(w * 0.14f + d * 0.35f, h * 0.18f + d * 0.32f),
                    radius = d * 0.85f
                )
                val brushR = Brush.radialGradient(
                    colors = listOf(Color(0xFF8BE0FF), Color(0xFF3CAED8), Color(0xFF217CA3)),
                    center = Offset(w * 0.50f + d * 0.52f, h * 0.18f + d * 0.32f),
                    radius = d * 0.85f
                )
                drawPictureBookGroundShadow(w * 0.32f, h * 0.88f, d * 0.7f, h * 0.09f, alpha = 0.16f)
                drawPictureBookGroundShadow(w * 0.68f, h * 0.88f, d * 0.7f, h * 0.09f, alpha = 0.16f)
                drawArc(brush = brushL, startAngle = 90f, sweepAngle = 180f, useCenter = true, topLeft = Offset(w * 0.14f, h * 0.18f), size = Size(d, d))
                drawArc(brush = brushR, startAngle = -90f, sweepAngle = 180f, useCenter = true, topLeft = Offset(w * 0.50f, h * 0.18f), size = Size(d, d))
            }
            ComposeBlueprint.TWO_TRIANGLES_TO_SQUARE -> {
                val t1 = Path().apply {
                    moveTo(w * 0.16f, h * 0.20f)
                    lineTo(w * 0.16f, h * 0.80f)
                    lineTo(w * 0.44f, h * 0.80f)
                    close()
                }
                val t2 = Path().apply {
                    moveTo(w * 0.56f, h * 0.20f)
                    lineTo(w * 0.84f, h * 0.20f)
                    lineTo(w * 0.84f, h * 0.80f)
                    close()
                }
                val redGrad = Brush.linearGradient(
                    colors = listOf(Color(0xFFFF8A8A), Color(0xFFEF5B5B), Color(0xFFC23838)),
                    start = Offset(w * 0.16f, h * 0.20f),
                    end = Offset(w * 0.84f, h * 0.80f)
                )
                drawPictureBookGroundShadow(w * 0.30f, h * 0.87f, w * 0.28f, h * 0.08f, alpha = 0.16f)
                drawPictureBookGroundShadow(w * 0.70f, h * 0.87f, w * 0.28f, h * 0.08f, alpha = 0.16f)
                drawPath(t1, brush = redGrad)
                drawPath(t2, brush = redGrad)
            }
            ComposeBlueprint.SQUARE_TRIANGLE_TO_HOUSE -> {
                val roofShadow = Path().apply {
                    moveTo(w * 0.28f, h * 0.27f)
                    lineTo(w * 0.12f, h * 0.71f)
                    lineTo(w * 0.44f, h * 0.71f)
                    close()
                }
                val roof = Path().apply {
                    moveTo(w * 0.28f, h * 0.23f)
                    lineTo(w * 0.12f, h * 0.67f)
                    lineTo(w * 0.44f, h * 0.67f)
                    close()
                }
                drawPictureBookGroundShadow(w * 0.28f, h * 0.78f, w * 0.32f, h * 0.08f, alpha = 0.16f)
                drawPath(roofShadow, Color(0xFFB83232))
                drawPath(
                    roof,
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFFFF8585), Color(0xFFEF5B5B), Color(0xFFC83E3E)),
                        start = Offset(w * 0.16f, h * 0.24f),
                        end = Offset(w * 0.44f, h * 0.68f)
                    )
                )
                val sz = h * 0.48f
                drawPictureBookGroundShadow(w * 0.56f + sz * 0.5f, h * 0.81f, sz * 1.05f, h * 0.08f, alpha = 0.16f)
                drawClayRoundBlock(Offset(w * 0.56f, h * 0.26f), Size(sz, sz), Color(0xFFF6C65B), cornerRadius = sz * 0.16f)
            }
            ComposeBlueprint.TWO_SQUARES_TO_RECTANGLE -> {
                val sz = h * 0.48f
                drawPictureBookGroundShadow(w * 0.18f + sz * 0.5f, h * 0.81f, sz, h * 0.08f, alpha = 0.16f)
                drawPictureBookGroundShadow(w * 0.56f + sz * 0.5f, h * 0.81f, sz, h * 0.08f, alpha = 0.16f)
                drawClayRoundBlock(Offset(w * 0.18f, h * 0.26f), Size(sz, sz), Color(0xFF57B868), cornerRadius = sz * 0.16f)
                drawClayRoundBlock(Offset(w * 0.56f, h * 0.26f), Size(sz, sz), Color(0xFF57B868), cornerRadius = sz * 0.16f)
            }
        }
    }
}

@Composable
private fun ComposedShapeTargetCanvas(
    blueprint: ComposeBlueprint,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val minDim = size.minDimension
        val r = minDim * 0.36f
        drawPictureBookGroundShadow(w * 0.50f, h * 0.91f, w * 0.64f, h * 0.09f, alpha = 0.18f)

        when (blueprint) {
            ComposeBlueprint.TWO_SEMICIRCLES_TO_CIRCLE ->
                drawClaySphere(Offset(w * 0.5f, h * 0.5f), r, Color(0xFF3CAED8))

            ComposeBlueprint.TWO_TRIANGLES_TO_SQUARE -> {
                drawClayRoundBlock(
                    topLeft = Offset(w * 0.5f - r, h * 0.5f - r),
                    blockSize = Size(r * 2f, r * 2f),
                    baseColor = Color(0xFFEF5B5B),
                    cornerRadius = r * 0.26f
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.42f),
                    start = Offset(w * 0.5f - r * 0.78f, h * 0.5f - r * 0.78f),
                    end = Offset(w * 0.5f + r * 0.78f, h * 0.5f + r * 0.78f),
                    strokeWidth = (minDim * 0.025f).coerceIn(1.2f, 3f),
                    cap = StrokeCap.Round
                )
            }

            ComposeBlueprint.SQUARE_TRIANGLE_TO_HOUSE -> {
                drawClayRoundBlock(
                    topLeft = Offset(w * 0.25f, h * 0.47f),
                    blockSize = Size(w * 0.50f, h * 0.41f),
                    baseColor = Color(0xFFF6C65B),
                    cornerRadius = minDim * 0.09f
                )
                drawClayRoundBlock(
                    topLeft = Offset(w * 0.43f, h * 0.63f),
                    blockSize = Size(w * 0.14f, h * 0.24f),
                    baseColor = Color(0xFF9C663F),
                    cornerRadius = minDim * 0.05f
                )
                val roofShadow = Path().apply {
                    moveTo(w * 0.5f, h * 0.14f)
                    lineTo(w * 0.18f, h * 0.52f)
                    lineTo(w * 0.82f, h * 0.52f)
                    close()
                }
                drawPath(roofShadow, Color(0xFFB83232))
                val roof = Path().apply {
                    moveTo(w * 0.5f, h * 0.10f)
                    lineTo(w * 0.18f, h * 0.49f)
                    lineTo(w * 0.82f, h * 0.49f)
                    close()
                }
                drawPath(
                    roof,
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFFFF8585), Color(0xFFEF5B5B), Color(0xFFC83E3E)),
                        start = Offset(w * 0.24f, h * 0.12f),
                        end = Offset(w * 0.78f, h * 0.49f)
                    )
                )
            }

            ComposeBlueprint.TWO_SQUARES_TO_RECTANGLE -> {
                drawClayRoundBlock(
                    topLeft = Offset(w * 0.12f, h * 0.29f),
                    blockSize = Size(w * 0.76f, h * 0.42f),
                    baseColor = Color(0xFF57B868),
                    cornerRadius = minDim * 0.11f
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.55f),
                    start = Offset(w * 0.50f, h * 0.33f),
                    end = Offset(w * 0.50f, h * 0.66f),
                    strokeWidth = (minDim * 0.028f).coerceIn(1.2f, 3.5f),
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

private fun DrawScope.draw3DPartyHat(apex: Offset, baseHalfW: Float, baseY: Float, hatColor: Color) {
    val cone = Path().apply {
        moveTo(apex.x, apex.y)
        lineTo(apex.x - baseHalfW, baseY)
        lineTo(apex.x + baseHalfW, baseY)
        close()
    }
    drawPath(
        path = cone,
        brush = Brush.linearGradient(
            colors = listOf(Color.White.copy(alpha = 0.45f), hatColor, hatColor),
            start = Offset(apex.x - baseHalfW * 0.5f, apex.y),
            end = Offset(apex.x + baseHalfW * 0.6f, baseY)
        )
    )
    drawPath(cone, color = hatColor.copy(alpha = 0.85f))
    drawLine(
        color = Color.White.copy(alpha = 0.42f),
        start = Offset(apex.x - baseHalfW * 0.08f, apex.y + (baseY - apex.y) * 0.18f),
        end = Offset(apex.x - baseHalfW * 0.56f, baseY - (baseY - apex.y) * 0.12f),
        strokeWidth = (baseHalfW * 0.16f).coerceIn(1.2f, 3.5f),
        cap = StrokeCap.Round
    )
    val brimH = (baseHalfW * 0.26f).coerceAtLeast(2f)
    drawRoundRect(
        color = Color(0xFFFFF8E8),
        topLeft = Offset(apex.x - baseHalfW * 1.08f, baseY - brimH * 0.5f),
        size = Size(baseHalfW * 2.16f, brimH),
        cornerRadius = CornerRadius(brimH * 0.5f, brimH * 0.5f)
    )
    drawClaySphere(apex, baseHalfW * 0.24f, Color(0xFFFFFBF4))
}

@Composable
private fun EliminationCluesBoardCanvas(
    bannedCritter: TreehouseCritter,
    bannedHatColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        drawRoundRect(
            color = Color(0xFFFFF5E4),
            topLeft = Offset(w * 0.08f, h * 0.12f),
            size = Size(w * 0.38f, h * 0.78f),
            cornerRadius = CornerRadius(h * 0.16f, h * 0.16f)
        )
        drawRoundRect(
            color = Color(0xFFFFF5E4),
            topLeft = Offset(w * 0.54f, h * 0.12f),
            size = Size(w * 0.38f, h * 0.78f),
            cornerRadius = CornerRadius(h * 0.16f, h * 0.16f)
        )

        val c1 = Offset(w * 0.27f, h * 0.55f)
        drawMiniCritterInBox(bannedCritter, c1, h * 0.23f)
        drawRedCrossMark(Offset(w * 0.27f, h * 0.51f), h * 0.31f)

        val c2 = Offset(w * 0.73f, h * 0.52f)
        draw3DPartyHat(
            apex = Offset(c2.x, c2.y - h * 0.25f),
            baseHalfW = h * 0.26f,
            baseY = c2.y + h * 0.18f,
            hatColor = bannedHatColor
        )
        drawRedCrossMark(Offset(w * 0.73f, h * 0.51f), h * 0.31f)
    }
}

private fun DrawScope.drawRedCrossMark(center: Offset, r: Float) {
    val red = Color(0xFFE63946)
    val strokeW = (r * 0.16f).coerceIn(2f, 6f)
    drawCircle(Color.White.copy(alpha = 0.80f), radius = r, center = center, style = Stroke(width = strokeW * 1.45f))
    drawCircle(red, radius = r, center = center, style = Stroke(width = strokeW))
    drawLine(
        color = red,
        start = Offset(center.x - r * 0.68f, center.y - r * 0.68f),
        end = Offset(center.x + r * 0.68f, center.y + r * 0.68f),
        strokeWidth = strokeW * 1.08f,
        cap = StrokeCap.Round
    )
}

@Composable
private fun DressedSuspectCanvas(
    suspect: DressedSuspect,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val cx = size.width * 0.5f
        val cy = size.height * 0.65f
        val r = size.minDimension * 0.25f
        drawMiniCritterInBox(suspect.critter, Offset(cx, cy), r)
        suspect.hatColor?.let { hc ->
            draw3DPartyHat(
                apex = Offset(cx, cy - r * 1.98f),
                baseHalfW = r * 0.88f,
                baseY = cy - r * 0.78f,
                hatColor = hc
            )
        }
    }
}

internal fun buildGridLogicRounds(
    mode: Age56GridMode,
    seed: Int = 0,
    isQuickReview: Boolean = false
): List<GridLogicRound> {
    val rng = Random(seed xor mode.ordinal * 95713)
    val allCritters = listOf(TreehouseCritter.BUNNY, TreehouseCritter.BEAR, TreehouseCritter.FROG)
    val redHat = Color(0xFFEF5B5B)
    val blueHat = Color(0xFF3CAED8)
    val yellowHat = Color(0xFFFFCA3A)
    val dotYellow = Color(0xFFFFCA3A)
    val dotBlue = Color(0xFF3CAED8)
    val dotGreen = Color(0xFF57B868)
    val dotRed = Color(0xFFEF5B5B)

    fun makeMirrorRound(
        id: String,
        isGuided: Boolean,
        wingBase: Color,
        inner: Color,
        outer: Color,
        wrongInner: Color,
        wrongOuter: Color,
        title: LocalizedText,
        spoken: LocalizedText
    ): GridLogicRound.MirrorRound {
        val target = WingSpotPattern(inner, outer, mirroredCorrectly = true)
        val shiftTrap = WingSpotPattern(inner, outer, mirroredCorrectly = false)
        val colorTrap = WingSpotPattern(wrongInner, wrongOuter, mirroredCorrectly = true)
        val shuffled = if (isGuided) listOf(target, shiftTrap, colorTrap) else listOf(target, shiftTrap, colorTrap).shuffled(rng)
        return GridLogicRound.MirrorRound(
            id = id,
            isGuided = isGuided,
            wingBaseColor = wingBase,
            leftPattern = target,
            rightOptions = shuffled,
            correctIndex = shuffled.indexOf(target),
            promptTitle = title,
            spokenPrompt = spoken
        )
    }

    fun makeEliminationRound(
        id: String,
        isGuided: Boolean,
        bannedCritter: TreehouseCritter,
        bannedHatColor: Color,
        winner: DressedSuspect,
        trapCritter: DressedSuspect,
        trapHat: DressedSuspect,
        title: LocalizedText,
        spoken: LocalizedText
    ): GridLogicRound.EliminationRound {
        val list = if (isGuided) listOf(winner, trapCritter, trapHat) else listOf(winner, trapCritter, trapHat).shuffled(rng)
        return GridLogicRound.EliminationRound(
            id = id,
            isGuided = isGuided,
            bannedCritter = bannedCritter,
            bannedHatColor = bannedHatColor,
            suspects = list,
            correctIndex = list.indexOf(winner),
            promptTitle = title,
            spokenPrompt = spoken
        )
    }

    val (guided, quizPool) = when (mode) {
        Age56GridMode.SUDOKU_2X2 -> {
            val g = GridLogicRound.SudokuRound(
                id = "s2_g1", isGuided = true, gridSize = 2,
                cells = listOf(TreehouseCritter.BUNNY, TreehouseCritter.BEAR, TreehouseCritter.BEAR, null),
                answer = TreehouseCritter.BUNNY, options = allCritters.shuffled(rng),
                promptTitle = LocalizedText("2×2 树屋：每排每列不重复，右下角是谁？", "2×2 Sudoku: Who goes in the bottom-right?"),
                spokenPrompt = LocalizedText("看第 2 排已经有棕小熊了，不能重复，所以右下角是小白兔！", "Row 2 already has Bear, so Bunny goes in the corner!")
            )
            val qPool = listOf(
                GridLogicRound.SudokuRound(
                    id = "s2_q1", isGuided = false, gridSize = 2,
                    cells = listOf(TreehouseCritter.FROG, null, TreehouseCritter.BUNNY, TreehouseCritter.FROG),
                    answer = TreehouseCritter.BUNNY, options = allCritters.shuffled(rng),
                    promptTitle = LocalizedText("右上角窗户藏着哪只小动物？", "Who is hiding in the top-right window?"),
                    spokenPrompt = LocalizedText("第 1 排已经有绿青蛙、下面有小白兔，右上角该住谁呢？", "Top row has Frog already—who belongs top-right?")
                ),
                GridLogicRound.SudokuRound(
                    id = "s2_q2", isGuided = false, gridSize = 2,
                    cells = listOf(null, TreehouseCritter.FROG, TreehouseCritter.FROG, TreehouseCritter.BEAR),
                    answer = TreehouseCritter.BEAR, options = allCritters.shuffled(rng),
                    promptTitle = LocalizedText("左上角问号窗应该住谁？", "Who belongs in the top-left window?"),
                    spokenPrompt = LocalizedText("每排都有青蛙和小熊，左上角窗户缺了谁呢？", "Each row has Frog and Bear—who is missing top-left?")
                ),
                GridLogicRound.SudokuRound(
                    id = "s2_q3", isGuided = false, gridSize = 2,
                    cells = listOf(TreehouseCritter.BUNNY, TreehouseCritter.BEAR, null, TreehouseCritter.BUNNY),
                    answer = TreehouseCritter.BEAR, options = allCritters.shuffled(rng),
                    promptTitle = LocalizedText("左下角问号窗户该住谁呢？", "Who belongs in the bottom-left window?"),
                    spokenPrompt = LocalizedText("第一排有小白兔和棕小熊，左下角窗户该住谁呢？", "Top row has Bunny and Bear, who belongs in the bottom left window?")
                ),
                GridLogicRound.SudokuRound(
                    id = "s2_q4", isGuided = false, gridSize = 2,
                    cells = listOf(TreehouseCritter.FROG, TreehouseCritter.BEAR, TreehouseCritter.BEAR, null),
                    answer = TreehouseCritter.FROG, options = allCritters.shuffled(rng),
                    promptTitle = LocalizedText("每排每列不重复，右下角是谁？", "No repeats—who is in the bottom-right?"),
                    spokenPrompt = LocalizedText("看清楚每排每列都不重复，右下角问号窗藏着谁？", "No repeats in any row or column, who is in the bottom right window?")
                )
            )
            g to qPool
        }

        Age56GridMode.BUTTERFLY_MIRROR -> {
            val g = makeMirrorRound(
                id = "mir_g1", isGuided = true, wingBase = Color(0xFFFF8FAB),
                inner = dotYellow, outer = dotBlue, wrongInner = dotGreen, wrongOuter = dotRed,
                title = LocalizedText("选出左右完全镜像对称的右翅膀", "Pick the Mirror-Symmetric Right Wing"),
                spoken = LocalizedText("靠近身体的是黄大点，外边是蓝小点，选第 1 片镜像右翅！", "Big yellow dot near the body, small blue dot outside—pick wing 1!")
            )
            val qPool = listOf(
                makeMirrorRound(
                    id = "mir_q1", isGuided = false, wingBase = Color(0xFF9381FF),
                    inner = dotRed, outer = dotYellow, wrongInner = dotBlue, wrongOuter = dotYellow,
                    title = LocalizedText("别被平移骗到！哪片右翅真正对称？", "Watch the center axis—which wing mirrors it?"),
                    spoken = LocalizedText("注意看靠近身体中轴的大红点，哪一片右翅膀才是照镜子对称的？", "Red big dot stays closest to the body—which wing mirrors it?")
                ),
                makeMirrorRound(
                    id = "mir_q2", isGuided = false, wingBase = Color(0xFF4CC9F0),
                    inner = dotGreen, outer = dotRed, wrongInner = dotRed, wrongOuter = dotGreen,
                    title = LocalizedText("帮蓝蝴蝶配好对称的右边翅膀", "Complete the Blue Butterfly's Mirror Wing"),
                    spoken = LocalizedText("内侧绿大点、外侧红小点，找出对称的右翅膀吧！", "Green inside, red outside—pick the mirror wing!")
                ),
                makeMirrorRound(
                    id = "mir_q3", isGuided = false, wingBase = Color(0xFFFF9F68),
                    inner = dotBlue, outer = dotYellow, wrongInner = dotYellow, wrongOuter = dotBlue,
                    title = LocalizedText("内侧大蓝点、外侧小黄点，选对称右翅！", "Blue inside, yellow outside—pick the mirror wing!"),
                    spoken = LocalizedText("靠近身体是大蓝点，外缘是小黄点，选出镜像对称的右翅膀！", "Big blue dot near the body, small yellow dot outside, pick the mirror wing!")
                ),
                makeMirrorRound(
                    id = "mir_q4", isGuided = false, wingBase = Color(0xFFFFD166),
                    inner = dotGreen, outer = dotBlue, wrongInner = dotRed, wrongOuter = dotGreen,
                    title = LocalizedText("帮金黄蝴蝶配好对称的右边翅膀", "Complete the Golden Butterfly's Mirror Wing"),
                    spoken = LocalizedText("帮金黄蝴蝶找右翅：内侧大绿点、外侧小蓝点，选哪一片？", "Big green dot inside, small blue dot outside, which wing mirrors it?")
                )
            )
            g to qPool
        }

        Age56GridMode.SUDOKU_3X3 -> {
            val g = GridLogicRound.SudokuRound(
                id = "s3_g1", isGuided = true, gridSize = 3,
                cells = listOf(
                    TreehouseCritter.BUNNY, TreehouseCritter.BEAR, TreehouseCritter.FROG,
                    TreehouseCritter.BEAR, TreehouseCritter.FROG, TreehouseCritter.BUNNY,
                    TreehouseCritter.FROG, TreehouseCritter.BUNNY, null
                ),
                answer = TreehouseCritter.BEAR, options = allCritters.shuffled(rng),
                promptTitle = LocalizedText("3×3 九宫树屋：右下角缺了谁？", "3×3 Sudoku: Who is missing bottom-right?"),
                spokenPrompt = LocalizedText("最下面一排已经有绿青蛙和小白兔啦，还缺棕小熊！", "Bottom row has Frog and Bunny—so Bear completes it!")
            )
            val qPool = listOf(
                GridLogicRound.SudokuRound(
                    id = "s3_q1", isGuided = false, gridSize = 3,
                    cells = listOf(
                        TreehouseCritter.BUNNY, null, TreehouseCritter.BEAR,
                        TreehouseCritter.BEAR, TreehouseCritter.BUNNY, TreehouseCritter.FROG,
                        TreehouseCritter.FROG, TreehouseCritter.BEAR, TreehouseCritter.BUNNY
                    ),
                    answer = TreehouseCritter.FROG, options = allCritters.shuffled(rng),
                    promptTitle = LocalizedText("看第一横排：白兔、?、小熊，中间是谁？", "Row 1 has Bunny and Bear—who goes in the middle?"),
                    spokenPrompt = LocalizedText("第一横排已经有小白兔和棕小熊，中间问号格应该住谁呢？", "Top row has Bunny and Bear—who belongs in the middle?")
                ),
                GridLogicRound.SudokuRound(
                    id = "s3_q2", isGuided = false, gridSize = 3,
                    cells = listOf(
                        TreehouseCritter.FROG, TreehouseCritter.BUNNY, TreehouseCritter.BEAR,
                        TreehouseCritter.BUNNY, null, TreehouseCritter.FROG,
                        TreehouseCritter.BEAR, TreehouseCritter.FROG, TreehouseCritter.BUNNY
                    ),
                    answer = TreehouseCritter.BEAR, options = allCritters.shuffled(rng),
                    promptTitle = LocalizedText("正中心窗户藏着哪位好朋友？", "Who goes in the very center window?"),
                    spokenPrompt = LocalizedText("看正中间这一排和这一列，已经有白兔和青蛙，正中心是谁？", "Check the middle row and column—who is missing in the center?")
                ),
                GridLogicRound.SudokuRound(
                    id = "s3_q3", isGuided = false, gridSize = 3,
                    cells = listOf(
                        TreehouseCritter.BEAR, TreehouseCritter.FROG, TreehouseCritter.BUNNY,
                        TreehouseCritter.FROG, TreehouseCritter.BUNNY, TreehouseCritter.BEAR,
                        null, TreehouseCritter.BEAR, TreehouseCritter.FROG
                    ),
                    answer = TreehouseCritter.BUNNY, options = allCritters.shuffled(rng),
                    promptTitle = LocalizedText("看最下面一排：左下角缺了谁？", "Bottom row has Bear and Frog—who goes bottom-left?"),
                    spokenPrompt = LocalizedText("看最下面一排，已经有棕小熊和绿青蛙，左下角是谁？", "Bottom row has Bear and Frog already, who goes bottom left?")
                ),
                GridLogicRound.SudokuRound(
                    id = "s3_q4", isGuided = false, gridSize = 3,
                    cells = listOf(
                        TreehouseCritter.BUNNY, TreehouseCritter.FROG, null,
                        TreehouseCritter.FROG, TreehouseCritter.BEAR, TreehouseCritter.BUNNY,
                        TreehouseCritter.BEAR, TreehouseCritter.BUNNY, TreehouseCritter.FROG
                    ),
                    answer = TreehouseCritter.BEAR, options = allCritters.shuffled(rng),
                    promptTitle = LocalizedText("看最右一列：右上角窗户缺了谁？", "Right column has Bunny and Frog—who goes top-right?"),
                    spokenPrompt = LocalizedText("看最右边一列，已经有小白兔和绿青蛙，右上角缺了谁？", "Right column has Bunny and Frog, who is missing top right?")
                )
            )
            g to qPool
        }

        Age56GridMode.SHAPE_COMPOSE -> {
            val allBlueprints = ComposeBlueprint.entries
            fun bpOptions(target: ComposeBlueprint): List<ComposeBlueprint> =
                (listOf(target) + allBlueprints.filter { it != target }.shuffled(rng).take(2)).shuffled(rng)

            val g = GridLogicRound.ComposeRound(
                id = "cmp_g1", isGuided = true,
                blueprint = ComposeBlueprint.TWO_SEMICIRCLES_TO_CIRCLE,
                options = bpOptions(ComposeBlueprint.TWO_SEMICIRCLES_TO_CIRCLE),
                promptTitle = LocalizedText("两个半圆合起来，会拼成什么图形？", "2 Semicircles Combine Into...?"),
                spokenPrompt = LocalizedText("两块弯弯的蓝半圆面对面合起来，正好拼成大圆球！", "Two blue semicircles join into a full circle!")
            )
            val qPool = listOf(
                GridLogicRound.ComposeRound(
                    id = "cmp_q1", isGuided = false,
                    blueprint = ComposeBlueprint.TWO_TRIANGLES_TO_SQUARE,
                    options = bpOptions(ComposeBlueprint.TWO_TRIANGLES_TO_SQUARE),
                    promptTitle = LocalizedText("两块红直角三角形斜边贴一起，拼成谁？", "2 Right Triangles Combine Into...?"),
                    spokenPrompt = LocalizedText("两块红色直角三角形斜边贴在一起，会拼成什么图形呢？", "Put the two red right triangles together—what shape do they form?")
                ),
                GridLogicRound.ComposeRound(
                    id = "cmp_q2", isGuided = false,
                    blueprint = ComposeBlueprint.SQUARE_TRIANGLE_TO_HOUSE,
                    options = bpOptions(ComposeBlueprint.SQUARE_TRIANGLE_TO_HOUSE),
                    promptTitle = LocalizedText("红三角盖在黄方块上面，拼成了什么？", "Red Triangle + Yellow Square = ?"),
                    spokenPrompt = LocalizedText("把红三角屋顶盖在黄方块上面，会拼成什么呢？", "Put the red triangle on top of the yellow square!")
                ),
                GridLogicRound.ComposeRound(
                    id = "cmp_q3", isGuided = false,
                    blueprint = ComposeBlueprint.TWO_SQUARES_TO_RECTANGLE,
                    options = bpOptions(ComposeBlueprint.TWO_SQUARES_TO_RECTANGLE),
                    promptTitle = LocalizedText("两块绿正方形并排贴一起，拼成什么？", "2 Green Squares Side by Side = ?"),
                    spokenPrompt = LocalizedText("两块绿色小正方形并排贴在一起，会拼成什么图形呢？", "Slide two green squares side by side, what shape do they make?")
                )
            )
            g to qPool
        }

        Age56GridMode.CLUE_ELIMINATION -> {
            val g = makeEliminationRound(
                id = "el_g1", isGuided = true,
                bannedCritter = TreehouseCritter.BUNNY, bannedHatColor = blueHat,
                winner = DressedSuspect(TreehouseCritter.BEAR, redHat, LocalizedText("红帽", "Red Hat ")),
                trapCritter = DressedSuspect(TreehouseCritter.BUNNY, redHat, LocalizedText("红帽", "Red Hat ")),
                trapHat = DressedSuspect(TreehouseCritter.BEAR, blueHat, LocalizedText("蓝帽", "Blue Hat ")),
                title = LocalizedText("线索：不是小白兔，也没戴蓝帽子！", "Clues: NOT Bunny, and NOT Blue Hat!"),
                spoken = LocalizedText("排除小白兔，再排除蓝帽子，剩下的神秘朋友就是戴红帽的棕小熊！", "Not Bunny, not Blue Hat—it's Bear in the Red Hat!")
            )
            val qPool = listOf(
                makeEliminationRound(
                    id = "el_q1", isGuided = false,
                    bannedCritter = TreehouseCritter.BEAR, bannedHatColor = redHat,
                    winner = DressedSuspect(TreehouseCritter.FROG, yellowHat, LocalizedText("黄帽", "Yellow Hat ")),
                    trapCritter = DressedSuspect(TreehouseCritter.BEAR, yellowHat, LocalizedText("黄帽", "Yellow Hat ")),
                    trapHat = DressedSuspect(TreehouseCritter.FROG, redHat, LocalizedText("红帽", "Red Hat ")),
                    title = LocalizedText("线索：不是棕小熊，也没戴红帽子！", "Clues: NOT Bear, and NOT Red Hat!"),
                    spoken = LocalizedText("看上面的打叉线索：它不是棕小熊，也没戴红帽子，猜猜是谁？", "Not Bear, and not wearing a Red Hat—who is it?")
                ),
                makeEliminationRound(
                    id = "el_q2", isGuided = false,
                    bannedCritter = TreehouseCritter.FROG, bannedHatColor = yellowHat,
                    winner = DressedSuspect(TreehouseCritter.BUNNY, blueHat, LocalizedText("蓝帽", "Blue Hat ")),
                    trapCritter = DressedSuspect(TreehouseCritter.FROG, blueHat, LocalizedText("蓝帽", "Blue Hat ")),
                    trapHat = DressedSuspect(TreehouseCritter.BUNNY, yellowHat, LocalizedText("黄帽", "Yellow Hat ")),
                    title = LocalizedText("线索：不是绿青蛙，也没戴黄帽子！", "Clues: NOT Frog, and NOT Yellow Hat!"),
                    spoken = LocalizedText("排除绿青蛙，再排除黄帽子，找出真正的神秘朋友吧！", "Rule out Frog and Yellow Hat—who is left?")
                ),
                makeEliminationRound(
                    id = "el_q3", isGuided = false,
                    bannedCritter = TreehouseCritter.BUNNY, bannedHatColor = redHat,
                    winner = DressedSuspect(TreehouseCritter.FROG, blueHat, LocalizedText("蓝帽", "Blue Hat ")),
                    trapCritter = DressedSuspect(TreehouseCritter.BUNNY, blueHat, LocalizedText("蓝帽", "Blue Hat ")),
                    trapHat = DressedSuspect(TreehouseCritter.FROG, redHat, LocalizedText("红帽", "Red Hat ")),
                    title = LocalizedText("线索：不是小白兔，也没戴红帽子！", "Clues: NOT Bunny, and NOT Red Hat!"),
                    spoken = LocalizedText("看打叉线索：不是小白兔，也没戴红帽子，神秘朋友是谁？", "Check the clues: not Bunny, and not Red Hat, who is the mystery friend?")
                ),
                makeEliminationRound(
                    id = "el_q4", isGuided = false,
                    bannedCritter = TreehouseCritter.BEAR, bannedHatColor = yellowHat,
                    winner = DressedSuspect(TreehouseCritter.BUNNY, redHat, LocalizedText("红帽", "Red Hat ")),
                    trapCritter = DressedSuspect(TreehouseCritter.BEAR, redHat, LocalizedText("红帽", "Red Hat ")),
                    trapHat = DressedSuspect(TreehouseCritter.BUNNY, yellowHat, LocalizedText("黄帽", "Yellow Hat ")),
                    title = LocalizedText("线索：不是棕小熊，也没戴黄帽子！", "Clues: NOT Bear, and NOT Yellow Hat!"),
                    spoken = LocalizedText("排除棕小熊，再排除黄帽子，剩下的好朋友是谁呢？", "Rule out Bear and rule out Yellow Hat, who is left?")
                )
            )
            g to qPool
        }

        Age56GridMode.GRAND_LOGIC_MIX -> {
            val allBlueprints = ComposeBlueprint.entries
            fun bpOptions(target: ComposeBlueprint): List<ComposeBlueprint> =
                (listOf(target) + allBlueprints.filter { it != target }.shuffled(rng).take(2)).shuffled(rng)

            val g = GridLogicRound.SudokuRound(
                id = "s3_g1", isGuided = true, gridSize = 3,
                cells = listOf(
                    TreehouseCritter.BUNNY, TreehouseCritter.BEAR, TreehouseCritter.FROG,
                    TreehouseCritter.BEAR, TreehouseCritter.FROG, TreehouseCritter.BUNNY,
                    TreehouseCritter.FROG, TreehouseCritter.BUNNY, null
                ),
                answer = TreehouseCritter.BEAR, options = allCritters.shuffled(rng),
                promptTitle = LocalizedText("3×3 九宫树屋：右下角缺了谁？", "3×3 Sudoku: Who is missing bottom-right?"),
                spokenPrompt = LocalizedText("最下面一排已经有绿青蛙和小白兔啦，还缺棕小熊！", "Bottom row has Frog and Bunny—so Bear completes it!")
            )
            val qPool = listOf(
                GridLogicRound.SudokuRound(
                    id = "s3_q2", isGuided = false, gridSize = 3,
                    cells = listOf(
                        TreehouseCritter.FROG, TreehouseCritter.BUNNY, TreehouseCritter.BEAR,
                        TreehouseCritter.BUNNY, null, TreehouseCritter.FROG,
                        TreehouseCritter.BEAR, TreehouseCritter.FROG, TreehouseCritter.BUNNY
                    ),
                    answer = TreehouseCritter.BEAR, options = allCritters.shuffled(rng),
                    promptTitle = LocalizedText("正中心窗户藏着哪位好朋友？", "Who goes in the very center window?"),
                    spokenPrompt = LocalizedText("看正中间这一排和这一列，已经有白兔和青蛙，正中心是谁？", "Check the middle row and column—who is missing in the center?")
                ),
                makeMirrorRound(
                    id = "mir_q1", isGuided = false, wingBase = Color(0xFF9381FF),
                    inner = dotRed, outer = dotYellow, wrongInner = dotBlue, wrongOuter = dotYellow,
                    title = LocalizedText("别被平移骗到！哪片右翅真正对称？", "Watch the center axis—which wing mirrors it?"),
                    spoken = LocalizedText("注意看靠近身体中轴的大红点，哪一片右翅膀才是照镜子对称的？", "Red big dot stays closest to the body—which wing mirrors it?")
                ),
                GridLogicRound.ComposeRound(
                    id = "cmp_q2", isGuided = false,
                    blueprint = ComposeBlueprint.SQUARE_TRIANGLE_TO_HOUSE,
                    options = bpOptions(ComposeBlueprint.SQUARE_TRIANGLE_TO_HOUSE),
                    promptTitle = LocalizedText("红三角盖在黄方块上面，拼成了什么？", "Red Triangle + Yellow Square = ?"),
                    spokenPrompt = LocalizedText("把红三角屋顶盖在黄方块上面，会拼成什么呢？", "Put the red triangle on top of the yellow square!")
                ),
                GridLogicRound.ComposeRound(
                    id = "cmp_q3", isGuided = false,
                    blueprint = ComposeBlueprint.TWO_SQUARES_TO_RECTANGLE,
                    options = bpOptions(ComposeBlueprint.TWO_SQUARES_TO_RECTANGLE),
                    promptTitle = LocalizedText("两块绿正方形并排贴一起，拼成什么？", "2 Green Squares Side by Side = ?"),
                    spokenPrompt = LocalizedText("两块绿色小正方形并排贴在一起，会拼成什么图形呢？", "Slide two green squares side by side, what shape do they make?")
                ),
                makeEliminationRound(
                    id = "el_q2", isGuided = false,
                    bannedCritter = TreehouseCritter.FROG, bannedHatColor = yellowHat,
                    winner = DressedSuspect(TreehouseCritter.BUNNY, blueHat, LocalizedText("蓝帽", "Blue Hat ")),
                    trapCritter = DressedSuspect(TreehouseCritter.FROG, blueHat, LocalizedText("蓝帽", "Blue Hat ")),
                    trapHat = DressedSuspect(TreehouseCritter.BUNNY, yellowHat, LocalizedText("黄帽", "Yellow Hat ")),
                    title = LocalizedText("线索：不是绿青蛙，也没戴黄帽子！", "Clues: NOT Frog, and NOT Yellow Hat!"),
                    spoken = LocalizedText("排除绿青蛙，再排除黄帽子，找出真正的神秘朋友吧！", "Rule out Frog and Yellow Hat—who is left?")
                )
            )
            g to qPool
        }
    }

    val takeCount = if (mode == Age56GridMode.GRAND_LOGIC_MIX) 4 else 3
    val sampledQuizzes = quizPool.shuffled(rng).take(takeCount)
    return if (isQuickReview) sampledQuizzes else listOf(guided) + sampledQuizzes
}
