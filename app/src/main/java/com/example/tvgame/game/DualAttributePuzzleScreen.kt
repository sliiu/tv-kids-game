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
import androidx.compose.ui.graphics.StrokeJoin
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
import com.example.tvgame.ui.components.drawClaySphere
import com.example.tvgame.ui.theme.CreamBorder
import com.example.tvgame.ui.theme.CreamCard
import com.example.tvgame.ui.theme.FocusRingGold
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
import com.example.tvgame.ui.components.drawPictureBookGroundShadow
import com.example.tvgame.ui.components.drawProportionalCuteFace

enum class Age4VisualPuzzleMode {
    /** D1：热气球双维补丁（颜色 × 形状） */
    BALLOON_DUAL_PATCH,
    /** D5：谁的影子藏树后（外轮廓剪影抽象） */
    SHADOW_DETECTIVE,
    /** D8：缺失一角的绘本画（2×2 局部与整体拼图延续性） */
    MISSING_CORNER_PUZZLE,
    /** D11：大小×颜色×形状 三合一多维筛选 */
    TRIPLE_ATTRIBUTE,
    /** D18 毕业秀：森林视觉大侦探（补丁 + 剪影 + 缺角拼图 + 三维属性 5 轮综合） */
    DETECTIVE_MASTER_MIX
}

data class PatchSpec(
    val color: Color,
    val colorName: LocalizedText,
    val shape: BasicShapeKind,
    val isLarge: Boolean = true
) {
    fun spokenDesc(lang: AppLanguage, includeSize: Boolean): String {
        val sz = if (!includeSize) {
            ""
        } else if (isLarge) {
            LocalizedText("大的", "Big ", "おおきい", "큰 ").get(lang)
        } else {
            LocalizedText("小的", "Small ", "ちいさい", "작은 ").get(lang)
        }
        return "$sz${colorName.get(lang)}${shape.spokenLabel.get(lang)}"
    }

    fun audioKey(includeSize: Boolean): String {
        val sizePrefix = if (!includeSize) "" else if (isLarge) "big_" else "small_"
        val cKey = when (color) {
            Color(0xFFEF5B5B) -> "red"
            Color(0xFF3CAED8) -> "blue"
            Color(0xFFF6C65B) -> "yellow"
            else -> "green"
        }
        val sKey = when (shape) {
            BasicShapeKind.CIRCLE -> "cir"
            BasicShapeKind.SQUARE -> "sq"
            BasicShapeKind.TRIANGLE -> "tri"
        }
        return "patch_opt_${sizePrefix}${cKey}_${sKey}"
    }
}

enum class SilhouetteCreature(val spokenName: LocalizedText) {
    BUNNY(LocalizedText("长耳朵小兔子", "Little Bunny", "うさぎ", "토끼")),
    SQUIRREL(LocalizedText("大尾巴小松鼠", "Fluffy Squirrel", "りす", "다람쥐")),
    HEDGEHOG(LocalizedText("尖刺小刺猬", "Spiky Hedgehog", "はりねずみ", "고슴도치")),
    SUNFLOWER(LocalizedText("大朵太阳花", "Sunflower", "ひまわり", "해바라기")),
    DUCK(LocalizedText("扁嘴巴小黄鸭", "Little Duckling", "あひる", "오리")),
    ELEPHANT(LocalizedText("长鼻子大象", "Big Elephant", "ぞうさん", "코끼리"));

    val audioKey: String
        get() = "shadow_opt_${name.lowercase()}"
}

enum class QuadrantArtTheme {
    RAINBOW_RING,
    FOUR_COLOR_PINWHEEL,
    SUNNY_HOUSE,
    WATERMELON_DISC;

    fun pieceSpoken(variant: Int, lang: AppLanguage): String = when (this) {
        RAINBOW_RING -> when (variant) {
            0 -> LocalizedText("红黄蓝彩虹拼块", "Red-yellow-blue ring piece").get(lang)
            1 -> LocalizedText("绿红蓝圆弧拼块", "Green-red-blue ring piece").get(lang)
            else -> LocalizedText("蓝红蓝圆弧拼块", "Blue-red-blue ring piece").get(lang)
        }
        FOUR_COLOR_PINWHEEL -> when (variant) {
            0 -> LocalizedText("绿底白圆心拼块", "Green piece with white arc").get(lang)
            1 -> LocalizedText("红底白圆心拼块", "Red piece with white arc").get(lang)
            else -> LocalizedText("紫色方块拼块", "Purple corner piece").get(lang)
        }
        SUNNY_HOUSE -> when (variant) {
            0 -> LocalizedText("黄色墙面拼块", "Yellow wall piece").get(lang)
            1 -> LocalizedText("蓝色墙面拼块", "Blue wall piece").get(lang)
            else -> LocalizedText("绿色墙面拼块", "Green wall piece").get(lang)
        }
        WATERMELON_DISC -> when (variant) {
            0 -> LocalizedText("红瓤绿边西瓜块", "Red flesh green rind piece").get(lang)
            1 -> LocalizedText("黄瓤蓝边错色块", "Yellow flesh blue rind piece").get(lang)
            else -> LocalizedText("纯绿无瓤草地块", "Plain green corner piece").get(lang)
        }
    }

    fun pieceAudioKey(variant: Int): String = when (this) {
        RAINBOW_RING -> "corner_opt_ring_$variant"
        FOUR_COLOR_PINWHEEL -> "corner_opt_pinwheel_$variant"
        SUNNY_HOUSE -> "corner_opt_house_$variant"
        WATERMELON_DISC -> "corner_opt_melon_$variant"
    }
}

internal sealed interface VisualPuzzleRound {
    val id: String
    val isGuided: Boolean
    val promptTitle: LocalizedText
    val spokenPrompt: LocalizedText

    val promptRawKey: String
        get() = "puzzle_${id}_prompt"

    data class PatchRound(
        override val id: String,
        override val isGuided: Boolean,
        val includeSize: Boolean,
        val balloonBodyColor: Color,
        val target: PatchSpec,
        val options: List<PatchSpec>,
        override val promptTitle: LocalizedText,
        override val spokenPrompt: LocalizedText
    ) : VisualPuzzleRound

    data class ShadowRound(
        override val id: String,
        override val isGuided: Boolean,
        val target: SilhouetteCreature,
        val options: List<SilhouetteCreature>,
        override val promptTitle: LocalizedText,
        override val spokenPrompt: LocalizedText
    ) : VisualPuzzleRound

    data class CornerPuzzleRound(
        override val id: String,
        override val isGuided: Boolean,
        val artTheme: QuadrantArtTheme,
        val optionVariants: List<Int>,
        override val promptTitle: LocalizedText,
        override val spokenPrompt: LocalizedText
    ) : VisualPuzzleRound
}

/**
 * 4 岁图形与空间观察引擎（支持双维/三维属性池、6 种动物剪影与 4 幅缺角绘本画按 `sessionSeed` 随机组合与选项重排）
 */
@Composable
fun DualAttributePuzzleScreen(
    language: AppLanguage,
    audioManager: KidsAudioManager,
    puzzleMode: Age4VisualPuzzleMode,
    levelTitle: LocalizedText,
    onLevelCompleted: (stars: Int) -> Unit,
    onBackToHome: () -> Unit
) {
    val dailyCtx = LocalDailySessionContext.current
    val isQuickReview = dailyCtx?.quickReview == true
    val strings = AppStringsProvider.get(language)
    var sessionSeed by remember(puzzleMode) { mutableIntStateOf(Random.nextInt()) }
    val rounds = remember(puzzleMode, isQuickReview, sessionSeed) {
        buildVisualPuzzleRounds(puzzleMode, seed = sessionSeed, isQuickReview = isQuickReview)
    }
    val totalStars = remember(rounds) { rounds.count { !it.isGuided }.coerceAtLeast(1) }
    val scope = rememberCoroutineScope()

    var inIntro by remember(isQuickReview, puzzleMode) {
        mutableStateOf(!isQuickReview)
    }
    var roundIdx by remember(puzzleMode, isQuickReview, sessionSeed) { mutableIntStateOf(0) }
    var earnedStars by remember(puzzleMode, sessionSeed) { mutableIntStateOf(0) }
    var isComplete by remember(puzzleMode, sessionSeed) { mutableStateOf(false) }
    var isTransitioning by remember { mutableStateOf(false) }
    var solvedCurrent by remember { mutableStateOf(false) }
    var wrongIdx by remember { mutableStateOf<Int?>(null) }
    var wrongAttempts by remember { mutableIntStateOf(0) }

    val currentRound = rounds[roundIdx.coerceIn(0, rounds.lastIndex)]
    val showRescue = !currentRound.isGuided && wrongAttempts >= 2
    val accent = Color(0xFF4CA8E0)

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
            accentColor = accent,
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
                sticker = when (puzzleMode) {
                    Age4VisualPuzzleMode.SHADOW_DETECTIVE,
                    Age4VisualPuzzleMode.TRIPLE_ATTRIBUTE,
                    Age4VisualPuzzleMode.DETECTIVE_MASTER_MIX -> StickerId.FOREST_DETECTIVE
                    Age4VisualPuzzleMode.BALLOON_DUAL_PATCH,
                    Age4VisualPuzzleMode.MISSING_CORNER_PUZZLE -> StickerId.SHAPE_CARPENTER
                },
                earnedStars = totalStars,
                accentColor = accent,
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
            VisualPuzzleIntroStage(
                language = language,
                audioManager = audioManager,
                puzzleMode = puzzleMode,
                topTitle = levelTitle.get(language),
                earnedStars = earnedStars,
                totalStars = totalStars,
                stageBadge = stageStrip,
                accent = accent,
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
                    accentColor = accent,
                    earnedStars = earnedStars,
                    totalStars = totalStars,
                    centerContent = stageStrip
                )

                MascotPromptBubble(
                    title = currentRound.promptTitle.get(language),
                    subtitle = null,
                    accentColor = accent
                )

                Box(
                    modifier = Modifier
                        .width(340.dp)
                        .height(142.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .background(CreamCard)
                        .border(3.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(28.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (solvedCurrent) {
                        RotatingSunburst(color = StarGold, modifier = Modifier.size(140.dp))
                    }
                    when (currentRound) {
                        is VisualPuzzleRound.PatchRound -> HotAirBalloonTargetCanvas(
                            balloonColor = currentRound.balloonBodyColor,
                            patch = currentRound.target,
                            patched = solvedCurrent,
                            modifier = Modifier.size(128.dp)
                        )
                        is VisualPuzzleRound.ShadowRound -> SilhouetteCreatureCanvas(
                            creature = currentRound.target,
                            asSilhouette = !solvedCurrent,
                            modifier = Modifier.size(122.dp)
                        )
                        is VisualPuzzleRound.CornerPuzzleRound -> MissingQuadrantBoardCanvas(
                            theme = currentRound.artTheme,
                            filledRightBottom = solvedCurrent,
                            modifier = Modifier.size(124.dp)
                        )
                    }
                }

                val optionCount = when (currentRound) {
                    is VisualPuzzleRound.PatchRound -> currentRound.options.size
                    is VisualPuzzleRound.ShadowRound -> currentRound.options.size
                    is VisualPuzzleRound.CornerPuzzleRound -> currentRound.optionVariants.size
                }

                key(sessionSeed, roundIdx, currentRound.id) {
                    VoiceChoiceGroup(enabled = !isTransitioning && !solvedCurrent) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (idx in 0 until optionCount) {
                            val isCorrect = when (currentRound) {
                                is VisualPuzzleRound.PatchRound -> currentRound.options[idx] == currentRound.target
                                is VisualPuzzleRound.ShadowRound -> currentRound.options[idx] == currentRound.target
                                is VisualPuzzleRound.CornerPuzzleRound -> currentRound.optionVariants[idx] == 0
                            }
                            val isCelebrating = solvedCurrent && isCorrect
                            val isShaking = wrongIdx == idx
                            var cardFocused by remember { mutableStateOf(false) }

                            val shakeX = remember { Animatable(0f) }
                            val dimmed = !isCorrect && (currentRound.isGuided || solvedCurrent)
                            val alphaAnim by animateFloatAsState(
                                targetValue = if (dimmed) 0.45f else 1f,
                                animationSpec = tween(220),
                                label = "vp_dim"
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
                                    accentColor = accent,
                                    isCardFocused = cardFocused
                                )

                                ToyFocusCard(
                                    modifier = (if (idx == 0) Modifier.focusRequester(firstFocus) else Modifier)
                                        .width(184.dp)
                                        .height(132.dp)
                                        .offset { IntOffset(shakeX.value.roundToInt(), 0) },
                                    baseColor = if (isCelebrating) Color(0xFFFFF8DC) else CreamCard,
                                    depthColor = if (isCelebrating) FocusRingGold else CreamBorder,
                                    cornerRadius = 28.dp,
                                    focusedScale = 1.10f,
                                    selectedRingColor = when {
                                        isCelebrating -> StarGold
                                        pointerMode == GuidedPointerMode.FULL_BOUNCE -> accent
                                        else -> null
                                    },
                                    onFocusStateChanged = { cardFocused = it },
                                    onFocused = {
                                        if (idx == 0 && suppressFirstVoice) {
                                            suppressFirstVoice = false
                                        } else if (!isTransitioning) {
                                            audioManager.playFocusTick()
                                            val (spoken, optKey) = when (currentRound) {
                                                is VisualPuzzleRound.PatchRound -> {
                                                    val p = currentRound.options[idx]
                                                    p.spokenDesc(language, currentRound.includeSize) to p.audioKey(currentRound.includeSize)
                                                }
                                                is VisualPuzzleRound.ShadowRound -> {
                                                    val s = currentRound.options[idx]
                                                    s.spokenName.get(language) to s.audioKey
                                                }
                                                is VisualPuzzleRound.CornerPuzzleRound -> {
                                                    val v = currentRound.optionVariants[idx]
                                                    currentRound.artTheme.pieceSpoken(v, language) to currentRound.artTheme.pieceAudioKey(v)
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
                                            val hint = LocalizedText(
                                                "要同时看准颜色和轮廓特征哦，再找一找！",
                                                "Check both the color and the shape carefully!"
                                            ).get(language)
                                            audioManager.speakWrongThenReplayQuestion(
                                                scope = scope,
                                                language = language,
                                                questionFallback = currentRound.spokenPrompt.get(language),
                                                questionRawKey = currentRound.promptRawKey,
                                                extraGentleHint = hint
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
                                            is VisualPuzzleRound.PatchRound -> PatchPieceCanvas(
                                                spec = currentRound.options[idx],
                                                modifier = Modifier.size(96.dp)
                                            )
                                            is VisualPuzzleRound.ShadowRound -> SilhouetteCreatureCanvas(
                                                creature = currentRound.options[idx],
                                                asSilhouette = false,
                                                modifier = Modifier.size(98.dp)
                                            )
                                            is VisualPuzzleRound.CornerPuzzleRound -> QuadrantPieceCanvas(
                                                theme = currentRound.artTheme,
                                                variant = currentRound.optionVariants[idx],
                                                modifier = Modifier.size(92.dp)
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
private fun VisualPuzzleIntroStage(
    language: AppLanguage,
    audioManager: KidsAudioManager,
    puzzleMode: Age4VisualPuzzleMode,
    topTitle: String,
    earnedStars: Int,
    totalStars: Int,
    stageBadge: @Composable () -> Unit,
    accent: Color,
    isInputLocked: Boolean,
    onFinishedIntro: () -> Unit
) {
    val focus = remember { FocusRequester() }
    val scope = rememberCoroutineScope()
    var step by remember { mutableIntStateOf(0) }
    var isAnimating by remember { mutableStateOf(false) }
    val revealT = remember { Animatable(0f) }

    val inviteVoice = remember(puzzleMode, language) {
        when (puzzleMode) {
            Age4VisualPuzzleMode.BALLOON_DUAL_PATCH -> LocalizedText(
                "热气球破了一个洞！既要看准蓝色，又要看准三角形！按一下确认键补好它吧！",
                "The hot air balloon needs a BLUE TRIANGLE patch! Press OK to patch it up!"
            )
            Age4VisualPuzzleMode.SHADOW_DETECTIVE -> LocalizedText(
                "树林后面藏着一个黑黑的影子，长着长长的耳朵！按确认键打亮手电筒看看是谁！",
                "Whose dark shadow has long ears? Press OK to shine the light!"
            )
            Age4VisualPuzzleMode.MISSING_CORNER_PUZZLE -> LocalizedText(
                "这幅彩虹圆环画少了一角！按确认键把颜色对得上的拼块装回去吧！",
                "This rainbow picture is missing a corner! Press OK to snap the piece in!"
            )
            Age4VisualPuzzleMode.TRIPLE_ATTRIBUTE,
            Age4VisualPuzzleMode.DETECTIVE_MASTER_MIX -> LocalizedText(
                "这次要同时看大小、颜色和形状三个线索哦！按确认键看示范吧！",
                "Match all three clues: size, color, and shape! Press OK!"
            )
        }.get(language)
    }

    val doneVoice = remember(puzzleMode, language) {
        LocalizedText(
            "太棒啦！所有线索都严丝合缝对上咯！再按一次确认键亲自挑战吧！",
            "Spot on! Every clue matched! Press OK again to play!"
        ).get(language)
    }

    val inviteRawKey = remember(puzzleMode) {
        when (puzzleMode) {
            Age4VisualPuzzleMode.BALLOON_DUAL_PATCH -> "puzzle_balloon_intro"
            Age4VisualPuzzleMode.SHADOW_DETECTIVE -> "puzzle_shadow_intro"
            Age4VisualPuzzleMode.MISSING_CORNER_PUZZLE -> "puzzle_corner_intro"
            Age4VisualPuzzleMode.TRIPLE_ATTRIBUTE,
            Age4VisualPuzzleMode.DETECTIVE_MASTER_MIX -> "puzzle_triple_intro"
        }
    }

    LaunchedEffect(Unit) {
        delay(80L)
        runCatching { focus.requestFocus() }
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
                        audioManager.speakByKey(doneVoice, "puzzle_intro_done")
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
            accentColor = accent,
            earnedStars = earnedStars,
            totalStars = totalStars,
            centerContent = stageBadge
        )

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            GuidedCardPointer(
                mode = if (step == 0) GuidedPointerMode.FULL_BOUNCE else GuidedPointerMode.CELEBRATE,
                accentColor = accent,
                isCardFocused = false
            )

            ToyFocusCard(
                modifier = Modifier
                    .focusRequester(focus)
                    .width(748.dp)
                    .height(308.dp),
                baseColor = CreamCard,
                depthColor = accent.copy(alpha = 0.55f),
                cornerRadius = 38.dp,
                focusedScale = 1.03f,
                selectedRingColor = accent,
                onSelected = {
                    if (isInputLocked || isAnimating) return@ToyFocusCard
                    if (step == 0) {
                        isAnimating = true
                        scope.launch {
                            audioManager.playSuccessChime()
                            revealT.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                            audioManager.speakByKey(doneVoice, "puzzle_intro_done")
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
                                colors = listOf(Color(0xFFE7F6FF), Color(0xFFFFFBF2))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (step >= 1) {
                        RotatingSunburst(color = StarGold, modifier = Modifier.size(230.dp))
                    }
                    when (puzzleMode) {
                        Age4VisualPuzzleMode.BALLOON_DUAL_PATCH,
                        Age4VisualPuzzleMode.TRIPLE_ATTRIBUTE,
                        Age4VisualPuzzleMode.DETECTIVE_MASTER_MIX -> {
                            HotAirBalloonTargetCanvas(
                                balloonColor = Color(0xFFFF9F68),
                                patch = PatchSpec(Color(0xFF3CAED8), LocalizedText("蓝色", "Blue"), BasicShapeKind.TRIANGLE, true),
                                patched = revealT.value > 0.5f,
                                modifier = Modifier.size(210.dp)
                            )
                        }
                        Age4VisualPuzzleMode.SHADOW_DETECTIVE -> {
                            SilhouetteCreatureCanvas(
                                creature = SilhouetteCreature.BUNNY,
                                asSilhouette = revealT.value < 0.5f,
                                modifier = Modifier.size(204.dp)
                            )
                        }
                        Age4VisualPuzzleMode.MISSING_CORNER_PUZZLE -> {
                            MissingQuadrantBoardCanvas(
                                theme = QuadrantArtTheme.RAINBOW_RING,
                                filledRightBottom = revealT.value > 0.5f,
                                modifier = Modifier.size(204.dp)
                            )
                        }
                    }
                }
            }
        }

        RemoteGuideBar(hints = listOf("● OK", "▲ 🔊", "↩"))
    }
}

@Composable
fun HotAirBalloonTargetCanvas(
    balloonColor: Color,
    patch: PatchSpec,
    patched: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawPictureBookGroundShadow(w * 0.50f, h * 0.95f, w * 0.42f, h * 0.07f, alpha = 0.16f)
        val ropeW = (w * 0.026f).coerceAtLeast(1.2f)
        drawLine(Color(0xFF8D5B38), Offset(w * 0.39f, h * 0.66f), Offset(w * 0.42f, h * 0.79f), strokeWidth = ropeW, cap = StrokeCap.Round)
        drawLine(Color(0xFF8D5B38), Offset(w * 0.61f, h * 0.66f), Offset(w * 0.58f, h * 0.79f), strokeWidth = ropeW, cap = StrokeCap.Round)
        drawClayRoundBlock(
            topLeft = Offset(w * 0.37f, h * 0.78f),
            blockSize = Size(w * 0.26f, h * 0.16f),
            baseColor = Color(0xFFD49658),
            cornerRadius = w * 0.06f
        )
        drawRoundRect(Color(0xFFE9BA82), Offset(w * 0.36f, h * 0.77f), Size(w * 0.28f, h * 0.045f), CornerRadius(w * 0.03f, w * 0.03f))
        val balloonCenter = Offset(w * 0.50f, h * 0.39f)
        val balloonR = w * 0.34f
        drawClaySphere(balloonCenter, balloonR, balloonColor)
        drawOval(
            color = Color.White.copy(alpha = 0.18f),
            topLeft = Offset(balloonCenter.x - balloonR * 0.52f, balloonCenter.y - balloonR * 0.96f),
            size = Size(balloonR * 1.04f, balloonR * 1.92f)
        )
        drawRoundRect(
            color = Color(0xFF8D5B38),
            topLeft = Offset(w * 0.41f, h * 0.69f),
            size = Size(w * 0.18f, h * 0.045f),
            cornerRadius = CornerRadius(w * 0.02f, w * 0.02f)
        )
        drawPatchShapeInRect(
            spec = patch,
            center = balloonCenter,
            maxRadius = w * (if (patch.isLarge) 0.185f else 0.11f),
            filled = patched
        )
    }
}

@Composable
fun PatchPieceCanvas(
    spec: PatchSpec,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val r = size.minDimension * (if (spec.isLarge) 0.41f else 0.24f)
        drawPictureBookGroundShadow(
            centerX = size.width * 0.5f,
            baseY = size.height * 0.5f + r * 1.05f,
            width = r * 1.8f,
            height = r * 0.28f,
            alpha = 0.15f
        )
        drawPatchShapeInRect(
            spec = spec,
            center = Offset(size.width * 0.5f, size.height * 0.5f),
            maxRadius = r,
            filled = true
        )
    }
}

private fun DrawScope.drawPatchShapeInRect(
    spec: PatchSpec,
    center: Offset,
    maxRadius: Float,
    filled: Boolean
) {
    val strokeW = (maxRadius * 0.16f).coerceIn(1.8f, 5f)
    val dash = Stroke(
        width = strokeW,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(strokeW * 2f, strokeW * 1.35f), 0f),
        join = StrokeJoin.Round
    )
    if (!filled) {
        drawCircle(Color.White.copy(alpha = 0.90f), radius = maxRadius * 1.14f, center = center)
    }
    when (spec.shape) {
        BasicShapeKind.CIRCLE -> {
            if (filled) {
                drawClaySphere(center, maxRadius, spec.color)
            } else {
                drawCircle(spec.color, radius = maxRadius, center = center, style = dash)
            }
        }
        BasicShapeKind.SQUARE -> {
            val topLeft = Offset(center.x - maxRadius, center.y - maxRadius)
            val sz = Size(maxRadius * 2f, maxRadius * 2f)
            val cr = maxRadius * 0.24f
            if (filled) {
                drawClayRoundBlock(topLeft, sz, spec.color, cr)
            } else {
                drawRoundRect(spec.color, topLeft, sz, CornerRadius(cr, cr), style = dash)
            }
        }
        BasicShapeKind.TRIANGLE -> {
            val tri = Path().apply {
                moveTo(center.x, center.y - maxRadius)
                lineTo(center.x - maxRadius, center.y + maxRadius * 0.88f)
                lineTo(center.x + maxRadius, center.y + maxRadius * 0.88f)
                close()
            }
            if (filled) {
                val lit = androidx.compose.ui.graphics.lerp(spec.color, Color.White, 0.30f)
                val shade = androidx.compose.ui.graphics.lerp(spec.color, Color(0xFF1E1410), 0.24f)
                drawPath(
                    tri,
                    brush = Brush.linearGradient(
                        colors = listOf(lit, spec.color, shade),
                        start = Offset(center.x - maxRadius * 0.6f, center.y - maxRadius),
                        end = Offset(center.x + maxRadius * 0.8f, center.y + maxRadius)
                    )
                )
            } else {
                drawPath(tri, spec.color, style = dash)
            }
        }
    }
}

@Composable
fun SilhouetteCreatureCanvas(
    creature: SilhouetteCreature,
    asSilhouette: Boolean,
    modifier: Modifier = Modifier
) {
    val shadowTone = Color(0xFF2B3445)
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (!asSilhouette) {
            drawPictureBookGroundShadow(w * 0.50f, h * 0.92f, w * 0.56f, h * 0.08f, alpha = 0.16f)
        }
        when (creature) {
            SilhouetteCreature.BUNNY -> {
                if (asSilhouette) {
                    drawOval(shadowTone, Offset(w * 0.30f, h * 0.06f), Size(w * 0.15f, h * 0.40f))
                    drawOval(shadowTone, Offset(w * 0.55f, h * 0.06f), Size(w * 0.15f, h * 0.40f))
                    drawCircle(shadowTone, radius = w * 0.29f, center = Offset(w * 0.50f, h * 0.62f))
                } else {
                    val fur = Color(0xFFFFFAF5)
                    val pink = Color(0xFFFF9EBB)
                    drawClayOval(Offset(w * 0.30f, h * 0.06f), Size(w * 0.15f, h * 0.40f), fur)
                    drawOval(pink, Offset(w * 0.335f, h * 0.12f), Size(w * 0.08f, h * 0.26f))
                    drawClayOval(Offset(w * 0.55f, h * 0.06f), Size(w * 0.15f, h * 0.40f), fur)
                    drawOval(pink, Offset(w * 0.585f, h * 0.12f), Size(w * 0.08f, h * 0.26f))
                    drawClaySphere(Offset(w * 0.50f, h * 0.62f), w * 0.29f, fur)
                    drawCircle(Color(0xFFE5D8CC), radius = w * 0.29f, center = Offset(w * 0.50f, h * 0.62f), style = Stroke((w * 0.016f).coerceAtLeast(1f)))
                    drawProportionalCuteFace(Offset(w * 0.50f, h * 0.62f), w * 0.14f)
                    drawCircle(pink, radius = w * 0.036f, center = Offset(w * 0.50f, h * 0.62f))
                }
            }
            SilhouetteCreature.SQUIRREL -> {
                if (asSilhouette) {
                    drawCircle(shadowTone, radius = w * 0.22f, center = Offset(w * 0.74f, h * 0.42f))
                    drawCircle(shadowTone, radius = w * 0.18f, center = Offset(w * 0.78f, h * 0.24f))
                    drawCircle(shadowTone, radius = w * 0.26f, center = Offset(w * 0.42f, h * 0.60f))
                    drawCircle(shadowTone, radius = w * 0.09f, center = Offset(w * 0.30f, h * 0.34f))
                    drawCircle(shadowTone, radius = w * 0.09f, center = Offset(w * 0.52f, h * 0.34f))
                } else {
                    val fur = Color(0xFFD97941)
                    drawClaySphere(Offset(w * 0.74f, h * 0.42f), w * 0.22f, fur)
                    drawClaySphere(Offset(w * 0.78f, h * 0.24f), w * 0.18f, Color(0xFFEB955E))
                    drawClaySphere(Offset(w * 0.30f, h * 0.34f), w * 0.09f, Color(0xFFB55D28))
                    drawClaySphere(Offset(w * 0.52f, h * 0.34f), w * 0.09f, Color(0xFFB55D28))
                    drawClaySphere(Offset(w * 0.42f, h * 0.60f), w * 0.26f, fur)
                    drawClayOval(Offset(w * 0.30f, h * 0.60f), Size(w * 0.24f, h * 0.18f), Color(0xFFFFF1E0), highlightAlpha = 0.28f)
                    drawProportionalCuteFace(Offset(w * 0.42f, h * 0.58f), w * 0.12f)
                    drawCircle(OutlineWarm, radius = w * 0.032f, center = Offset(w * 0.42f, h * 0.62f))
                }
            }
            SilhouetteCreature.HEDGEHOG -> {
                if (asSilhouette) {
                    for (i in 0..7) {
                        val a = (-160.0 + i * 20.0) * PI / 180.0
                        val cx = w * 0.45f + (w * 0.26f * cos(a)).toFloat()
                        val cy = h * 0.62f + (h * 0.28f * sin(a)).toFloat()
                        drawCircle(shadowTone, radius = w * 0.10f, center = Offset(cx, cy))
                    }
                    drawOval(shadowTone, Offset(w * 0.46f, h * 0.48f), Size(w * 0.40f, h * 0.32f))
                } else {
                    for (i in 0..7) {
                        val a = (-160.0 + i * 20.0) * PI / 180.0
                        val cx = w * 0.45f + (w * 0.26f * cos(a)).toFloat()
                        val cy = h * 0.62f + (h * 0.28f * sin(a)).toFloat()
                        drawClaySphere(Offset(cx, cy), w * 0.10f, if (i % 2 == 0) Color(0xFF7D5337) else Color(0xFFA06D4B))
                    }
                    drawClayOval(Offset(w * 0.22f, h * 0.42f), Size(w * 0.46f, h * 0.38f), Color(0xFFA06D4B), highlightAlpha = 0.2f)
                    drawClayOval(Offset(w * 0.46f, h * 0.48f), Size(w * 0.40f, h * 0.32f), Color(0xFFFFEBD2), highlightAlpha = 0.3f)
                    drawCircle(OutlineWarm, radius = w * 0.032f, center = Offset(w * 0.68f, h * 0.59f))
                    drawCircle(Color.White, radius = w * 0.012f, center = Offset(w * 0.67f, h * 0.58f))
                    drawClaySphere(Offset(w * 0.84f, h * 0.63f), w * 0.042f, OutlineWarm)
                    drawCircle(Color(0xFFFF9EBB).copy(alpha = 0.7f), radius = w * 0.036f, center = Offset(w * 0.64f, h * 0.68f))
                }
            }
            SilhouetteCreature.SUNFLOWER -> {
                if (asSilhouette) {
                    drawRoundRect(shadowTone, Offset(w * 0.46f, h * 0.48f), Size(w * 0.08f, h * 0.42f), CornerRadius(w * 0.04f, w * 0.04f))
                    for (i in 0 until 8) {
                        val a = (i * 45.0) * PI / 180.0
                        drawCircle(
                            shadowTone,
                            radius = w * 0.11f,
                            center = Offset(w * 0.50f + (w * 0.20f * cos(a)).toFloat(), h * 0.38f + (h * 0.20f * sin(a)).toFloat())
                        )
                    }
                    drawCircle(shadowTone, radius = w * 0.14f, center = Offset(w * 0.50f, h * 0.38f))
                } else {
                    drawRoundRect(Color(0xFF4CAF50), Offset(w * 0.46f, h * 0.48f), Size(w * 0.08f, h * 0.42f), CornerRadius(w * 0.04f, w * 0.04f))
                    for (i in 0 until 8) {
                        val a = (i * 45.0) * PI / 180.0
                        drawClaySphere(
                            center = Offset(w * 0.50f + (w * 0.20f * cos(a)).toFloat(), h * 0.38f + (h * 0.20f * sin(a)).toFloat()),
                            radius = w * 0.11f,
                            baseColor = Color(0xFFFFCA3A)
                        )
                    }
                    drawClaySphere(Offset(w * 0.50f, h * 0.38f), w * 0.145f, Color(0xFF8D5B38))
                    drawProportionalCuteFace(Offset(w * 0.50f, h * 0.39f), w * 0.075f, eyeColor = Color.White)
                }
            }
            SilhouetteCreature.DUCK -> {
                val tail = Path().apply {
                    moveTo(w * 0.22f, h * 0.56f)
                    lineTo(w * 0.08f, h * 0.40f)
                    lineTo(w * 0.30f, h * 0.52f)
                    close()
                }
                val beak = Path().apply {
                    moveTo(w * 0.74f, h * 0.30f)
                    lineTo(w * 0.94f, h * 0.36f)
                    lineTo(w * 0.74f, h * 0.44f)
                    close()
                }
                if (asSilhouette) {
                    drawOval(shadowTone, Offset(w * 0.16f, h * 0.48f), Size(w * 0.54f, h * 0.34f))
                    drawPath(tail, shadowTone)
                    drawCircle(shadowTone, radius = w * 0.19f, center = Offset(w * 0.60f, h * 0.36f))
                    drawPath(beak, shadowTone)
                } else {
                    val yellow = Color(0xFFFFD166)
                    drawPath(tail, Color(0xFFF4B942))
                    drawClayOval(Offset(w * 0.16f, h * 0.48f), Size(w * 0.54f, h * 0.34f), yellow)
                    drawClayOval(Offset(w * 0.28f, h * 0.56f), Size(w * 0.24f, h * 0.15f), Color(0xFFF4B942), highlightAlpha = 0.25f)
                    drawClaySphere(Offset(w * 0.60f, h * 0.36f), w * 0.19f, yellow)
                    drawPath(beak, Color(0xFFFF7A2F))
                    drawCircle(OutlineWarm, radius = w * 0.034f, center = Offset(w * 0.64f, h * 0.33f))
                    drawCircle(Color.White, radius = w * 0.013f, center = Offset(w * 0.63f, h * 0.32f))
                }
            }
            SilhouetteCreature.ELEPHANT -> {
                val trunk = Path().apply {
                    moveTo(w * 0.66f, h * 0.46f)
                    quadraticTo(w * 0.88f, h * 0.50f, w * 0.86f, h * 0.24f)
                }
                if (asSilhouette) {
                    drawOval(shadowTone, Offset(w * 0.08f, h * 0.24f), Size(w * 0.28f, h * 0.42f))
                    drawCircle(shadowTone, radius = w * 0.26f, center = Offset(w * 0.46f, h * 0.50f))
                    drawPath(trunk, shadowTone, style = Stroke(width = w * 0.12f, cap = StrokeCap.Round))
                } else {
                    val eleBlue = Color(0xFF7FA8C9)
                    drawClayOval(Offset(w * 0.08f, h * 0.24f), Size(w * 0.28f, h * 0.42f), Color(0xFF6B96BA))
                    drawOval(Color(0xFFFFB5C5).copy(alpha = 0.55f), Offset(w * 0.14f, h * 0.31f), Size(w * 0.16f, h * 0.28f))
                    drawClaySphere(Offset(w * 0.46f, h * 0.50f), w * 0.26f, eleBlue)
                    drawPath(trunk, eleBlue, style = Stroke(width = w * 0.12f, cap = StrokeCap.Round))
                    drawCircle(OutlineWarm, radius = w * 0.036f, center = Offset(w * 0.54f, h * 0.44f))
                    drawCircle(Color.White, radius = w * 0.014f, center = Offset(w * 0.53f, h * 0.43f))
                    drawCircle(Color(0xFFFF9EBB).copy(alpha = 0.65f), radius = w * 0.042f, center = Offset(w * 0.48f, h * 0.54f))
                }
            }
        }
    }
}

@Composable
fun Age4VisualPuzzleIcon(
    mode: Age4VisualPuzzleMode,
    modifier: Modifier = Modifier
) {
    when (mode) {
        Age4VisualPuzzleMode.BALLOON_DUAL_PATCH -> HotAirBalloonTargetCanvas(
            balloonColor = Color(0xFFFF9F68),
            patch = PatchSpec(Color(0xFF3CAED8), LocalizedText("蓝色", "Blue"), BasicShapeKind.TRIANGLE, isLarge = true),
            patched = true,
            modifier = modifier
        )
        Age4VisualPuzzleMode.SHADOW_DETECTIVE -> SilhouetteCreatureCanvas(
            creature = SilhouetteCreature.BUNNY,
            asSilhouette = true,
            modifier = modifier
        )
        Age4VisualPuzzleMode.MISSING_CORNER_PUZZLE -> MissingQuadrantBoardCanvas(
            theme = QuadrantArtTheme.RAINBOW_RING,
            filledRightBottom = false,
            modifier = modifier
        )
        Age4VisualPuzzleMode.TRIPLE_ATTRIBUTE,
        Age4VisualPuzzleMode.DETECTIVE_MASTER_MIX -> HotAirBalloonTargetCanvas(
            balloonColor = Color(0xFF9381FF),
            patch = PatchSpec(Color(0xFFEF5B5B), LocalizedText("红色", "Red"), BasicShapeKind.CIRCLE, isLarge = true),
            patched = true,
            modifier = modifier
        )
    }
}

@Composable
fun MissingQuadrantBoardCanvas(
    theme: QuadrantArtTheme,
    filledRightBottom: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val halfW = w * 0.5f
        val halfH = h * 0.5f

        drawRoundRect(
            color = Color(0xFFFFFCF5),
            topLeft = Offset.Zero,
            size = size,
            cornerRadius = CornerRadius(w * 0.10f, w * 0.10f)
        )

        when (theme) {
            QuadrantArtTheme.RAINBOW_RING -> {
                drawClaySphere(Offset(halfW, halfH), w * 0.42f, Color(0xFFEF5B5B))
                drawClaySphere(Offset(halfW, halfH), w * 0.28f, Color(0xFFFFCA3A))
                drawClaySphere(Offset(halfW, halfH), w * 0.14f, Color(0xFF3CAED8))
            }
            QuadrantArtTheme.FOUR_COLOR_PINWHEEL -> {
                drawRect(Color(0xFFEF5B5B), Offset(0f, 0f), Size(halfW, halfH))
                drawRect(Color(0xFFFFCA3A), Offset(halfW, 0f), Size(halfW, halfH))
                drawRect(Color(0xFF3CAED8), Offset(0f, halfH), Size(halfW, halfH))
                drawRect(Color(0xFF57B868), Offset(halfW, halfH), Size(halfW, halfH))
                drawCircle(Color.White, radius = w * 0.24f, center = Offset(halfW, halfH))
            }
            QuadrantArtTheme.SUNNY_HOUSE -> {
                val roof = Path().apply {
                    moveTo(halfW, h * 0.08f)
                    lineTo(w * 0.10f, halfH)
                    lineTo(w * 0.90f, halfH)
                    close()
                }
                drawPath(roof, Color(0xFFEF5B5B))
                drawRect(Color(0xFFF6C65B), Offset(w * 0.18f, halfH), Size(w * 0.64f, h * 0.42f))
                drawRoundRect(Color(0xFF8D5B38), Offset(w * 0.30f, h * 0.62f), Size(w * 0.14f, h * 0.30f), CornerRadius(w * 0.03f, w * 0.03f))
            }
            QuadrantArtTheme.WATERMELON_DISC -> {
                drawClaySphere(Offset(halfW, halfH), w * 0.42f, Color(0xFF4EA858))
                drawClaySphere(Offset(halfW, halfH), w * 0.33f, Color(0xFFF25C5C))
                val seedR = (w * 0.032f).coerceAtLeast(1.2f)
                drawCircle(Color(0xFF2B2118), radius = seedR, center = Offset(w * 0.36f, h * 0.38f))
                drawCircle(Color(0xFF2B2118), radius = seedR, center = Offset(w * 0.62f, h * 0.36f))
                drawCircle(Color(0xFF2B2118), radius = seedR, center = Offset(w * 0.38f, h * 0.62f))
            }
        }

        if (!filledRightBottom) {
            val pad = w * 0.02f
            val cr = CornerRadius(w * 0.07f, w * 0.07f)
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(halfW, halfH),
                size = Size(halfW, halfH),
                cornerRadius = cr
            )
            val strokeW = (w * 0.028f).coerceAtLeast(1.3f)
            drawRoundRect(
                color = Color(0xFF4CA8E0),
                topLeft = Offset(halfW + pad, halfH + pad),
                size = Size(halfW - pad * 2f, halfH - pad * 2f),
                cornerRadius = cr,
                style = Stroke(width = strokeW, pathEffect = PathEffect.dashPathEffect(floatArrayOf(strokeW * 2.2f, strokeW * 1.6f), 0f))
            )
        }
    }
}

@Composable
private fun QuadrantPieceCanvas(
    theme: QuadrantArtTheme,
    variant: Int,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cr = CornerRadius(w * 0.12f, w * 0.12f)
        when (theme) {
            QuadrantArtTheme.RAINBOW_RING -> {
                val outer = if (variant == 0) Color(0xFFEF5B5B) else if (variant == 1) Color(0xFF57B868) else Color(0xFF3CAED8)
                val mid = if (variant == 0) Color(0xFFFFCA3A) else Color(0xFFEF5B5B)
                drawArc(outer, startAngle = 0f, sweepAngle = 90f, useCenter = true, topLeft = Offset(-w * 0.8f, -h * 0.8f), size = Size(w * 1.6f, h * 1.6f))
                drawArc(mid, startAngle = 0f, sweepAngle = 90f, useCenter = true, topLeft = Offset(-w * 0.52f, -h * 0.52f), size = Size(w * 1.04f, h * 1.04f))
                drawArc(Color(0xFF3CAED8), startAngle = 0f, sweepAngle = 90f, useCenter = true, topLeft = Offset(-w * 0.26f, -h * 0.26f), size = Size(w * 0.52f, h * 0.52f))
            }
            QuadrantArtTheme.FOUR_COLOR_PINWHEEL -> {
                val bg = if (variant == 0) Color(0xFF57B868) else if (variant == 1) Color(0xFFEF5B5B) else Color(0xFF8C6FD1)
                drawClayRoundBlock(Offset.Zero, size, bg, w * 0.12f)
                if (variant != 2) {
                    drawArc(Color.White, startAngle = 0f, sweepAngle = 90f, useCenter = true, topLeft = Offset(-w * 0.48f, -h * 0.48f), size = Size(w * 0.96f, h * 0.96f))
                }
            }
            QuadrantArtTheme.SUNNY_HOUSE -> {
                val wall = if (variant == 0) Color(0xFFF6C65B) else if (variant == 1) Color(0xFF3CAED8) else Color(0xFF57B868)
                drawClayRoundBlock(Offset(0f, 0f), Size(w * 0.76f, h * 0.88f), wall, w * 0.09f)
            }
            QuadrantArtTheme.WATERMELON_DISC -> {
                when (variant) {
                    0 -> {
                        drawArc(Color(0xFF4EA858), startAngle = 0f, sweepAngle = 90f, useCenter = true, topLeft = Offset(-w * 0.8f, -h * 0.8f), size = Size(w * 1.6f, h * 1.6f))
                        drawArc(Color(0xFFF25C5C), startAngle = 0f, sweepAngle = 90f, useCenter = true, topLeft = Offset(-w * 0.62f, -h * 0.62f), size = Size(w * 1.24f, h * 1.24f))
                        drawCircle(Color(0xFF2B2118), radius = (w * 0.045f).coerceAtLeast(1.4f), center = Offset(w * 0.28f, h * 0.28f))
                    }
                    1 -> {
                        drawArc(Color(0xFF3CAED8), startAngle = 0f, sweepAngle = 90f, useCenter = true, topLeft = Offset(-w * 0.8f, -h * 0.8f), size = Size(w * 1.6f, h * 1.6f))
                        drawArc(Color(0xFFFFCA3A), startAngle = 0f, sweepAngle = 90f, useCenter = true, topLeft = Offset(-w * 0.62f, -h * 0.62f), size = Size(w * 1.24f, h * 1.24f))
                    }
                    else -> {
                        drawRoundRect(Color(0xFF57B868), Offset.Zero, size, cr)
                    }
                }
            }
        }
    }
}

internal fun buildVisualPuzzleRounds(
    mode: Age4VisualPuzzleMode,
    seed: Int = 0,
    isQuickReview: Boolean = false
): List<VisualPuzzleRound> {
    val rng = Random(seed xor mode.ordinal * 52993)

    val redColor = Color(0xFFEF5B5B) to LocalizedText("红色", "Red ")
    val blueColor = Color(0xFF3CAED8) to LocalizedText("蓝色", "Blue ")
    val yellowColor = Color(0xFFF6C65B) to LocalizedText("黄色", "Yellow ")
    val greenColor = Color(0xFF57B868) to LocalizedText("绿色", "Green ")
    val allColors = listOf(redColor, blueColor, yellowColor, greenColor)
    val allShapes = BasicShapeKind.entries

    fun make2DOptions(target: PatchSpec): List<PatchSpec> {
        val otherColor = allColors.filter { it.first != target.color }.random(rng)
        val otherShape = allShapes.filter { it != target.shape }.random(rng)
        val d1 = PatchSpec(otherColor.first, otherColor.second, target.shape)
        val d2 = PatchSpec(target.color, target.colorName, otherShape)
        return listOf(target, d1, d2).shuffled(rng)
    }

    fun make3DOptions(target: PatchSpec): List<PatchSpec> {
        val otherColor = allColors.filter { it.first != target.color }.random(rng)
        val otherShape = allShapes.filter { it != target.shape }.random(rng)
        val dSize = target.copy(isLarge = !target.isLarge)
        val dAttr = if (rng.nextBoolean()) {
            PatchSpec(otherColor.first, otherColor.second, target.shape, isLarge = target.isLarge)
        } else {
            PatchSpec(target.color, target.colorName, otherShape, isLarge = target.isLarge)
        }
        return listOf(target, dSize, dAttr).shuffled(rng)
    }

    val (guided, quizPool) = when (mode) {
        Age4VisualPuzzleMode.BALLOON_DUAL_PATCH -> {
            val tGuided = PatchSpec(blueColor.first, blueColor.second, BasicShapeKind.TRIANGLE)
            val tRedSq = PatchSpec(redColor.first, redColor.second, BasicShapeKind.SQUARE)
            val tGreenCir = PatchSpec(greenColor.first, greenColor.second, BasicShapeKind.CIRCLE)
            val tYellowCir = PatchSpec(yellowColor.first, yellowColor.second, BasicShapeKind.CIRCLE)
            val tBlueSq = PatchSpec(blueColor.first, blueColor.second, BasicShapeKind.SQUARE)
            val tRedTri = PatchSpec(redColor.first, redColor.second, BasicShapeKind.TRIANGLE)

            val g = VisualPuzzleRound.PatchRound(
                id = "bp_g1", isGuided = true, includeSize = false, balloonBodyColor = Color(0xFFFF9F68),
                target = tGuided, options = make2DOptions(tGuided),
                promptTitle = LocalizedText("找补丁：蓝色的三角形", "Find: Blue Triangle Patch"),
                spokenPrompt = LocalizedText("跟着小箭头，找出既是蓝色、又是三角形的补丁吧！", "Find the patch that is BOTH Blue AND a Triangle!")
            )
            val qPool = listOf(
                VisualPuzzleRound.PatchRound(
                    id = "bp_q1", isGuided = false, includeSize = false, balloonBodyColor = Color(0xFF7BD389),
                    target = tRedSq, options = make2DOptions(tRedSq),
                    promptTitle = LocalizedText("找补丁：红色的正方形", "Find: Red Square Patch"),
                    spokenPrompt = LocalizedText("仔细看，哪一块补丁既是红色、又是四四方方的正方形？", "Which patch is BOTH Red AND a Square?")
                ),
                VisualPuzzleRound.PatchRound(
                    id = "bp_q2", isGuided = false, includeSize = false, balloonBodyColor = Color(0xFFFFCA3A),
                    target = tGreenCir, options = make2DOptions(tGreenCir),
                    promptTitle = LocalizedText("找补丁：绿色的圆形", "Find: Green Circle Patch"),
                    spokenPrompt = LocalizedText("帮黄色热气球找出绿色的圆形补丁吧！", "Find the Green Circle patch!")
                ),
                VisualPuzzleRound.PatchRound(
                    id = "bp_q3", isGuided = false, includeSize = false, balloonBodyColor = Color(0xFF9381FF),
                    target = tYellowCir, options = make2DOptions(tYellowCir),
                    promptTitle = LocalizedText("找补丁：黄色的圆形", "Find: Yellow Circle Patch"),
                    spokenPrompt = LocalizedText("帮紫色热气球找出黄色的圆形补丁吧！", "Find the Yellow Circle patch for the balloon!")
                ),
                VisualPuzzleRound.PatchRound(
                    id = "bp_q4", isGuided = false, includeSize = false, balloonBodyColor = Color(0xFFFF8FAB),
                    target = tBlueSq, options = make2DOptions(tBlueSq),
                    promptTitle = LocalizedText("找补丁：蓝色的正方形", "Find: Blue Square Patch"),
                    spokenPrompt = LocalizedText("仔细看，哪一块补丁既是蓝色、又是正方形？", "Which patch is both Blue and a Square?")
                ),
                VisualPuzzleRound.PatchRound(
                    id = "bp_q5", isGuided = false, includeSize = false, balloonBodyColor = Color(0xFF4CC9F0),
                    target = tRedTri, options = make2DOptions(tRedTri),
                    promptTitle = LocalizedText("找补丁：红色的三角形", "Find: Red Triangle Patch"),
                    spokenPrompt = LocalizedText("找一找，哪一块补丁既是红色、又是尖尖角的三角形？", "Find the patch that is both Red and a Triangle!")
                )
            )
            g to qPool
        }

        Age4VisualPuzzleMode.SHADOW_DETECTIVE -> {
            val allSilhouettes = SilhouetteCreature.entries
            fun shadowOpts(target: SilhouetteCreature): List<SilhouetteCreature> =
                (listOf(target) + allSilhouettes.filter { it != target }.shuffled(rng).take(2)).shuffled(rng)

            val g = VisualPuzzleRound.ShadowRound(
                id = "sh_g1", isGuided = true,
                target = SilhouetteCreature.BUNNY,
                options = shadowOpts(SilhouetteCreature.BUNNY),
                promptTitle = LocalizedText("长耳朵影子是谁呀？", "Whose long-eared shadow is this?"),
                spokenPrompt = LocalizedText("看影子的轮廓，长长的两只耳朵是小兔子！", "Look at the outline—long ears belong to Bunny!")
            )
            val qPool = listOf(
                VisualPuzzleRound.ShadowRound(
                    id = "sh_q1", isGuided = false,
                    target = SilhouetteCreature.SQUIRREL,
                    options = shadowOpts(SilhouetteCreature.SQUIRREL),
                    promptTitle = LocalizedText("卷卷的大尾巴影子是谁？", "Whose big curled-tail shadow is this?"),
                    spokenPrompt = LocalizedText("只看黑黑的轮廓，卷着蓬松大尾巴的是哪只小动物？", "Whose shadow has a big fluffy tail?")
                ),
                VisualPuzzleRound.ShadowRound(
                    id = "sh_q2", isGuided = false,
                    target = SilhouetteCreature.HEDGEHOG,
                    options = shadowOpts(SilhouetteCreature.HEDGEHOG),
                    promptTitle = LocalizedText("背上满是尖刺的影子是谁？", "Whose spiky shadow is this?"),
                    spokenPrompt = LocalizedText("找一找，背上长着一圈小尖刺的影子是谁呢？", "Whose shadow has spikes all along its back?")
                ),
                VisualPuzzleRound.ShadowRound(
                    id = "sh_q3", isGuided = false,
                    target = SilhouetteCreature.ELEPHANT,
                    options = shadowOpts(SilhouetteCreature.ELEPHANT),
                    promptTitle = LocalizedText("长鼻子配蒲扇大耳朵是谁的影子？", "Whose long-trunk shadow is this?"),
                    spokenPrompt = LocalizedText("看黑黑的影子，长着弯弯长鼻子和蒲扇大耳朵的是谁？", "Whose shadow has a long curved trunk and big ears?")
                ),
                VisualPuzzleRound.ShadowRound(
                    id = "sh_q4", isGuided = false,
                    target = SilhouetteCreature.SUNFLOWER,
                    options = shadowOpts(SilhouetteCreature.SUNFLOWER),
                    promptTitle = LocalizedText("一圈圆花瓣加花茎，是谁的影子？", "Round petals on a stem—whose shadow?"),
                    spokenPrompt = LocalizedText("圆圆一圈花瓣加上长花茎，这是谁的影子呀？", "Round petals on a tall stem, whose shadow is this?")
                ),
                VisualPuzzleRound.ShadowRound(
                    id = "sh_q5", isGuided = false,
                    target = SilhouetteCreature.DUCK,
                    options = shadowOpts(SilhouetteCreature.DUCK),
                    promptTitle = LocalizedText("扁扁嘴巴翘尾巴，是谁的影子？", "Flat bill & perky tail—whose shadow?"),
                    spokenPrompt = LocalizedText("扁扁嘴巴翘尾巴，摇摇摆摆是谁的影子呢？", "Flat bill and perky tail, whose shadow is waddling by?")
                )
            )
            g to qPool
        }

        Age4VisualPuzzleMode.MISSING_CORNER_PUZZLE -> {
            val g = VisualPuzzleRound.CornerPuzzleRound(
                id = "cp_g1", isGuided = true,
                artTheme = QuadrantArtTheme.RAINBOW_RING,
                optionVariants = listOf(0, 1, 2),
                promptTitle = LocalizedText("补全右下角的彩虹圆环", "Complete the Rainbow Corner"),
                spokenPrompt = LocalizedText("看圆环颜色的衔接，外圈红、中圈黄、内圈蓝，选第 1 块补全吧！", "Match the red, yellow, and blue rings to complete the corner!")
            )
            val qPool = listOf(
                VisualPuzzleRound.CornerPuzzleRound(
                    id = "cp_q1", isGuided = false,
                    artTheme = QuadrantArtTheme.FOUR_COLOR_PINWHEEL,
                    optionVariants = listOf(0, 1, 2).shuffled(rng),
                    promptTitle = LocalizedText("补全四色风车的白色圆心角", "Complete the Pinwheel Corner"),
                    spokenPrompt = LocalizedText("中间有一圈白圆心，右下角是绿底配白弧线，选哪一块呢？", "Which green piece completes the white center circle?")
                ),
                VisualPuzzleRound.CornerPuzzleRound(
                    id = "cp_q2", isGuided = false,
                    artTheme = QuadrantArtTheme.SUNNY_HOUSE,
                    optionVariants = listOf(0, 1, 2).shuffled(rng),
                    promptTitle = LocalizedText("小黄屋的右下角墙面是哪块？", "Which piece finishes the yellow house?"),
                    spokenPrompt = LocalizedText("看看小房子下半部分墙面的颜色，选出能拼好的那一块吧！", "Match the yellow wall to finish the house!")
                ),
                VisualPuzzleRound.CornerPuzzleRound(
                    id = "cp_q3", isGuided = false,
                    artTheme = QuadrantArtTheme.WATERMELON_DISC,
                    optionVariants = listOf(0, 1, 2).shuffled(rng),
                    promptTitle = LocalizedText("大西瓜圆盘少了一角，选哪一块？", "Which piece finishes the watermelon disc?"),
                    spokenPrompt = LocalizedText("大西瓜圆盘少了一角，选哪一块能拼回红瓤配绿皮？", "Which piece matches the red watermelon center and green rind?")
                )
            )
            g to qPool
        }

        Age4VisualPuzzleMode.TRIPLE_ATTRIBUTE -> {
            val bigRedCircle = PatchSpec(redColor.first, redColor.second, BasicShapeKind.CIRCLE, isLarge = true)
            val smallBlueSquare = PatchSpec(blueColor.first, blueColor.second, BasicShapeKind.SQUARE, isLarge = false)
            val bigGreenTri = PatchSpec(greenColor.first, greenColor.second, BasicShapeKind.TRIANGLE, isLarge = true)
            val bigYellowSquare = PatchSpec(yellowColor.first, yellowColor.second, BasicShapeKind.SQUARE, isLarge = true)
            val smallRedTri = PatchSpec(redColor.first, redColor.second, BasicShapeKind.TRIANGLE, isLarge = false)
            val smallGreenCircle = PatchSpec(greenColor.first, greenColor.second, BasicShapeKind.CIRCLE, isLarge = false)

            val g = VisualPuzzleRound.PatchRound(
                id = "tr_g1", isGuided = true, includeSize = true, balloonBodyColor = Color(0xFF9381FF),
                target = bigRedCircle, options = make3DOptions(bigRedCircle),
                promptTitle = LocalizedText("找：大的 · 红色 · 圆形", "Find: BIG Red Circle"),
                spokenPrompt = LocalizedText("看清三个线索：要大的、红色的、圆形补丁！", "Find the BIG, RED, CIRCLE patch!")
            )
            val qPool = listOf(
                VisualPuzzleRound.PatchRound(
                    id = "tr_q1", isGuided = false, includeSize = true, balloonBodyColor = Color(0xFFFF9F68),
                    target = smallBlueSquare, options = make3DOptions(smallBlueSquare),
                    promptTitle = LocalizedText("找：小的 · 蓝色 · 正方形", "Find: SMALL Blue Square"),
                    spokenPrompt = LocalizedText("这次要找：小的、蓝色的、正方形补丁！", "Find the SMALL, BLUE, SQUARE patch!")
                ),
                VisualPuzzleRound.PatchRound(
                    id = "tr_q2", isGuided = false, includeSize = true, balloonBodyColor = Color(0xFFFFCA3A),
                    target = bigGreenTri, options = make3DOptions(bigGreenTri),
                    promptTitle = LocalizedText("找：大的 · 绿色 · 三角形", "Find: BIG Green Triangle"),
                    spokenPrompt = LocalizedText("最后一关：找出大的、绿色的、三角形补丁吧！", "Find the BIG, GREEN, TRIANGLE patch!")
                ),
                VisualPuzzleRound.PatchRound(
                    id = "tr_q3", isGuided = false, includeSize = true, balloonBodyColor = Color(0xFF4CC9F0),
                    target = bigYellowSquare, options = make3DOptions(bigYellowSquare),
                    promptTitle = LocalizedText("找：大的 · 黄色 · 正方形", "Find: BIG Yellow Square"),
                    spokenPrompt = LocalizedText("仔细听三个线索：找出大的、黄色的、正方形补丁！", "Find the big, yellow, square patch!")
                ),
                VisualPuzzleRound.PatchRound(
                    id = "tr_q4", isGuided = false, includeSize = true, balloonBodyColor = Color(0xFF7BD389),
                    target = smallRedTri, options = make3DOptions(smallRedTri),
                    promptTitle = LocalizedText("找：小的 · 红色 · 三角形", "Find: SMALL Red Triangle"),
                    spokenPrompt = LocalizedText("这次要找：小的、红色的、三角形补丁！", "Find the small, red, triangle patch!")
                ),
                VisualPuzzleRound.PatchRound(
                    id = "tr_q5", isGuided = false, includeSize = true, balloonBodyColor = Color(0xFFFF8FAB),
                    target = smallGreenCircle, options = make3DOptions(smallGreenCircle),
                    promptTitle = LocalizedText("找：小的 · 绿色 · 圆形", "Find: SMALL Green Circle"),
                    spokenPrompt = LocalizedText("看准大小和颜色：找出小的、绿色的、圆形补丁！", "Find the small, green, circle patch!")
                )
            )
            g to qPool
        }

        Age4VisualPuzzleMode.DETECTIVE_MASTER_MIX -> {
            val allSilhouettes = SilhouetteCreature.entries
            fun shadowOpts(target: SilhouetteCreature): List<SilhouetteCreature> =
                (listOf(target) + allSilhouettes.filter { it != target }.shuffled(rng).take(2)).shuffled(rng)

            val bigRedCircle = PatchSpec(redColor.first, redColor.second, BasicShapeKind.CIRCLE, isLarge = true)
            val smallBlueSquare = PatchSpec(blueColor.first, blueColor.second, BasicShapeKind.SQUARE, isLarge = false)
            val bigYellowSquare = PatchSpec(yellowColor.first, yellowColor.second, BasicShapeKind.SQUARE, isLarge = true)
            val tRedTri = PatchSpec(redColor.first, redColor.second, BasicShapeKind.TRIANGLE)

            val g = VisualPuzzleRound.PatchRound(
                id = "tr_g1", isGuided = true, includeSize = true, balloonBodyColor = Color(0xFF9381FF),
                target = bigRedCircle, options = make3DOptions(bigRedCircle),
                promptTitle = LocalizedText("找：大的 · 红色 · 圆形", "Find: BIG Red Circle"),
                spokenPrompt = LocalizedText("看清三个线索：要大的、红色的、圆形补丁！", "Find the BIG, RED, CIRCLE patch!")
            )
            val qPool = listOf(
                VisualPuzzleRound.PatchRound(
                    id = "bp_q5", isGuided = false, includeSize = false, balloonBodyColor = Color(0xFF4CC9F0),
                    target = tRedTri, options = make2DOptions(tRedTri),
                    promptTitle = LocalizedText("找补丁：红色的三角形", "Find: Red Triangle Patch"),
                    spokenPrompt = LocalizedText("找一找，哪一块补丁既是红色、又是尖尖角的三角形？", "Find the patch that is both Red and a Triangle!")
                ),
                VisualPuzzleRound.ShadowRound(
                    id = "sh_q3", isGuided = false,
                    target = SilhouetteCreature.ELEPHANT,
                    options = shadowOpts(SilhouetteCreature.ELEPHANT),
                    promptTitle = LocalizedText("长鼻子配蒲扇大耳朵是谁的影子？", "Whose long-trunk shadow is this?"),
                    spokenPrompt = LocalizedText("看黑黑的影子，长着弯弯长鼻子和蒲扇大耳朵的是谁？", "Whose shadow has a long curved trunk and big ears?")
                ),
                VisualPuzzleRound.CornerPuzzleRound(
                    id = "cp_q3", isGuided = false,
                    artTheme = QuadrantArtTheme.WATERMELON_DISC,
                    optionVariants = listOf(0, 1, 2).shuffled(rng),
                    promptTitle = LocalizedText("大西瓜圆盘少了一角，选哪一块？", "Which piece finishes the watermelon disc?"),
                    spokenPrompt = LocalizedText("大西瓜圆盘少了一角，选哪一块能拼回红瓤配绿皮？", "Which piece matches the red watermelon center and green rind?")
                ),
                VisualPuzzleRound.CornerPuzzleRound(
                    id = "cp_q1", isGuided = false,
                    artTheme = QuadrantArtTheme.FOUR_COLOR_PINWHEEL,
                    optionVariants = listOf(0, 1, 2).shuffled(rng),
                    promptTitle = LocalizedText("补全四色风车的白色圆心角", "Complete the Pinwheel Corner"),
                    spokenPrompt = LocalizedText("中间有一圈白圆心，右下角是绿底配白弧线，选哪一块呢？", "Which green piece completes the white center circle?")
                ),
                VisualPuzzleRound.PatchRound(
                    id = "tr_q1", isGuided = false, includeSize = true, balloonBodyColor = Color(0xFFFF9F68),
                    target = smallBlueSquare, options = make3DOptions(smallBlueSquare),
                    promptTitle = LocalizedText("找：小的 · 蓝色 · 正方形", "Find: SMALL Blue Square"),
                    spokenPrompt = LocalizedText("这次要找：小的、蓝色的、正方形补丁！", "Find the SMALL, BLUE, SQUARE patch!")
                ),
                VisualPuzzleRound.PatchRound(
                    id = "tr_q3", isGuided = false, includeSize = true, balloonBodyColor = Color(0xFF4CC9F0),
                    target = bigYellowSquare, options = make3DOptions(bigYellowSquare),
                    promptTitle = LocalizedText("找：大的 · 黄色 · 正方形", "Find: BIG Yellow Square"),
                    spokenPrompt = LocalizedText("仔细听三个线索：找出大的、黄色的、正方形补丁！", "Find the big, yellow, square patch!")
                )
            )
            g to qPool
        }
    }

    val takeCount = if (mode == Age4VisualPuzzleMode.DETECTIVE_MASTER_MIX) 4 else 3
    val sampledQuizzes = quizPool.shuffled(rng).take(takeCount)
    return if (isQuickReview) sampledQuizzes else listOf(guided) + sampledQuizzes
}
