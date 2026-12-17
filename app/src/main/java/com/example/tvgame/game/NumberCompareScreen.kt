package com.example.tvgame.game

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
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
import com.example.tvgame.ui.components.CuteSheepIllustration
import com.example.tvgame.ui.components.GuidedCardPointer
import com.example.tvgame.ui.components.GuidedPointerMode
import com.example.tvgame.ui.components.KidsLevelTopBar
import com.example.tvgame.ui.components.MascotPromptBubble
import com.example.tvgame.ui.components.RemoteGuideBar
import com.example.tvgame.ui.components.StickerRewardStage
import com.example.tvgame.ui.components.StorybookTvScaffold
import com.example.tvgame.ui.components.ToyFocusCard
import com.example.tvgame.voice.VoiceChoiceGroup
import com.example.tvgame.ui.theme.CreamBorder
import com.example.tvgame.ui.theme.CreamCard
import com.example.tvgame.ui.theme.FocusRingGold
import com.example.tvgame.ui.theme.IslandNumberMain
import com.example.tvgame.ui.theme.StarGold
import com.example.tvgame.ui.theme.TextWarmDark
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * 数字岛 · 哪边更多：左右两群小羊比较数量（平局有专属语音提示，选任意一边即可），
 * 首轮自动播报左右键选边与确认键操作引导，按 `▲` 键随时重听题目，连错 2 次亮起防卡关箭头。
 */
@Composable
fun NumberCompareScreen(
    language: AppLanguage,
    audioManager: KidsAudioManager,
    onStageCompleted: () -> Unit,
    onBackToHub: () -> Unit,
    contentManifest: String = GameContentIds.NUMBER_COMPARE,
    levelTitle: LocalizedText = LocalizedText(
        "数字岛 · 比多少",
        "Number Island · More or Less",
        "かずの島 · どちらがおおい",
        "숫자 섬 · 많고 적음",
        "Isla Números · Más o menos",
        "Île Nombres · Plus ou moins"
    )
) {
    val context = LocalContext.current
    var sessionSeed by remember(contentManifest) { mutableIntStateOf(Random.nextInt()) }
    val rawCompareRounds = remember(contentManifest) {
        GameContentJsonLoader.loadNumberCompare(context, contentManifest)
    }
    val compareRounds = remember(rawCompareRounds, sessionSeed) {
        val rng = Random(sessionSeed)
        rawCompareRounds.shuffled(rng).map { r ->
            if (rng.nextBoolean()) {
                NumberCompareRound(id = r.id, leftCount = r.rightCount, rightCount = r.leftCount)
            } else {
                r
            }
        }
    }
    val strings = AppStringsProvider.get(language)
    var roundIndex by remember { mutableIntStateOf(0) }
    var earnedStars by remember { mutableIntStateOf(0) }
    var isComplete by remember { mutableStateOf(false) }
    var isTransitioning by remember { mutableStateOf(false) }
    var wrongShakeSide by remember { mutableStateOf<MoreSide?>(null) }
    var celebratingSide by remember { mutableStateOf<MoreSide?>(null) }
    var wrongAttempts by remember { mutableIntStateOf(0) }

    val scope = rememberCoroutineScope()
    val currentRound = compareRounds[roundIndex.coerceIn(0, compareRounds.lastIndex.coerceAtLeast(0))]
    val isTieRound = currentRound.leftCount == currentRound.rightCount
    val showRescue = wrongAttempts >= 2

    val promptTitle = LocalizedText(
        "哪一边的小羊更多呀？",
        "Which side has MORE sheep?",
        "どちらにひつじがおおい？",
        "어느 쪽에 양이 더 많을까요?",
        "¿Qué lado tiene MÁS ovejas?",
        "Quel côté a le PLUS de moutons ?"
    ).get(language)

    val (activeSpokenPrompt, activePromptRawKey) = remember(roundIndex, isTieRound, language) {
        when {
            isTieRound -> LocalizedText(
                "看一看左右两边的小羊，两边一样多，选哪边都对哦！",
                "Look at both sides! They have the same number of sheep, so either side is right!",
                "おなじ数だよ！どちらをえらんでもせいかい！",
                "양쪽 양의 수가 똑같아요! 어느 쪽을 골라도 정답이에요!"
            ).get(language) to "number_compare_tie_prompt"
            roundIndex == 0 -> LocalizedText(
                "比一比左右两边，哪一边的小羊更多呀？按左右键选更多的一边，再按确认键吧！",
                "Compare both sides! Which side has more sheep? Use Left and Right to pick it, then press OK!",
                "左右をくらべて、ひつじがおおいほうをえらんでOKをおそう！",
                "양쪽을 비교해서 양이 더 많은 쪽을 좌우로 골라 확인을 눌러요!"
            ).get(language) to "number_compare_intro_prompt"
            else -> promptTitle to "number_compare_round_prompt"
        }
    }

    BackHandler {
        audioManager.speakByKey(strings.backToHomeVoice, "back_to_home")
        onBackToHub()
    }

    LaunchedEffect(roundIndex, isComplete, language, sessionSeed) {
        if (!isComplete) {
            wrongShakeSide = null
            celebratingSide = null
            wrongAttempts = 0
            audioManager.speakByKey(activeSpokenPrompt, activePromptRawKey)
        }
    }

    StorybookTvScaffold {
        if (isComplete) {
            StickerRewardStage(
                language = language,
                audioManager = audioManager,
                sticker = StickerId.FLUFFY_SHEEP,
                earnedStars = compareRounds.size,
                accentColor = IslandNumberMain,
                onGrantReward = onStageCompleted,
                onBackToHome = onBackToHub,
                onReplay = {
                    sessionSeed += 1
                    roundIndex = 0
                    earnedStars = 0
                    isComplete = false
                    isTransitioning = false
                    wrongShakeSide = null
                    celebratingSide = null
                    wrongAttempts = 0
                }
            )
        } else {
            var suppressFirstTick by remember(roundIndex, sessionSeed) { mutableStateOf(true) }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .onPreviewKeyEvent { ev ->
                        if (ev.type == KeyEventType.KeyUp && ev.key == Key.DirectionUp && !isTransitioning) {
                            audioManager.playFocusTick()
                            audioManager.speakByKey(activeSpokenPrompt, activePromptRawKey)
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
                    accentColor = IslandNumberMain,
                    earnedStars = earnedStars,
                    totalStars = compareRounds.size
                )

                MascotPromptBubble(
                    title = if (isTieRound) {
                        LocalizedText(
                            "两边一样多，选哪边都对！",
                            "Both sides match—either choice is OK!",
                            "おなじ数だよ！",
                            "양쪽이 같아요! 아무 쪽이나 골라요!",
                            "¡Iguales! Cualquier lado vale.",
                            "Même nombre des deux côtés !"
                        ).get(language)
                    } else {
                        promptTitle
                    },
                    subtitle = if (roundIndex == 0) {
                        LocalizedText(
                            "◀ ▶ 选更多的一边  ·  ● OK 确认  ·  ▲ 重听",
                            "◀ ▶ Pick Side  ·  ● OK Confirm  ·  ▲ Replay"
                        ).get(language)
                    } else {
                        null
                    },
                    accentColor = IslandNumberMain
                )

                key(sessionSeed, roundIndex) {
                    VoiceChoiceGroup(enabled = !isTransitioning && celebratingSide == null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth(0.92f),
                        horizontalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        CompareSidePanel(
                            modifier = Modifier.weight(1f),
                            language = language,
                            label = LocalizedText("左边", "Left", "ひだり", "왼쪽", "Izquierda", "Gauche").get(language),
                            count = currentRound.leftCount,
                            side = MoreSide.LEFT,
                            pointerMode = when {
                                celebratingSide == MoreSide.LEFT -> GuidedPointerMode.CELEBRATE
                                showRescue && (isTieRound || currentRound.correctSide == MoreSide.LEFT) -> GuidedPointerMode.FULL_BOUNCE
                                else -> GuidedPointerMode.NONE
                            },
                            isCelebrating = celebratingSide == MoreSide.LEFT,
                            wrongShakeSide = wrongShakeSide,
                            isInputLocked = isTransitioning,
                            isFirstFocus = true,
                            onFocused = {
                                if (suppressFirstTick) {
                                    suppressFirstTick = false
                                } else {
                                    audioManager.playFocusTick()
                                }
                            },
                            onSelected = { chosen ->
                                handleCompareAnswer(
                                    chosen = chosen,
                                    round = currentRound,
                                    language = language,
                                    audioManager = audioManager,
                                    scope = scope,
                                    promptTitle = activeSpokenPrompt,
                                    promptRawKey = activePromptRawKey,
                                    isTransitioning = { isTransitioning },
                                    setTransitioning = { isTransitioning = it },
                                    setCelebrating = { celebratingSide = it },
                                    setWrongShake = { wrongShakeSide = it },
                                    onWrongAttempt = { wrongAttempts += 1 },
                                    setEarned = { earnedStars = it },
                                    roundIndex = roundIndex,
                                    roundCount = compareRounds.size,
                                    onAdvanceRound = { roundIndex += 1 },
                                    onAllDone = { isComplete = true }
                                )
                            }
                        )
                        CompareSidePanel(
                            modifier = Modifier.weight(1f),
                            language = language,
                            label = LocalizedText("右边", "Right", "みぎ", "오른쪽", "Derecha", "Droite").get(language),
                            count = currentRound.rightCount,
                            side = MoreSide.RIGHT,
                            pointerMode = when {
                                celebratingSide == MoreSide.RIGHT -> GuidedPointerMode.CELEBRATE
                                showRescue && !isTieRound && currentRound.correctSide == MoreSide.RIGHT -> GuidedPointerMode.FULL_BOUNCE
                                else -> GuidedPointerMode.NONE
                            },
                            isCelebrating = celebratingSide == MoreSide.RIGHT,
                            wrongShakeSide = wrongShakeSide,
                            isInputLocked = isTransitioning,
                            isFirstFocus = false,
                            onFocused = {
                                suppressFirstTick = false
                                audioManager.playFocusTick()
                            },
                            onSelected = { chosen ->
                                handleCompareAnswer(
                                    chosen = chosen,
                                    round = currentRound,
                                    language = language,
                                    audioManager = audioManager,
                                    scope = scope,
                                    promptTitle = activeSpokenPrompt,
                                    promptRawKey = activePromptRawKey,
                                    isTransitioning = { isTransitioning },
                                    setTransitioning = { isTransitioning = it },
                                    setCelebrating = { celebratingSide = it },
                                    setWrongShake = { wrongShakeSide = it },
                                    onWrongAttempt = { wrongAttempts += 1 },
                                    setEarned = { earnedStars = it },
                                    roundIndex = roundIndex,
                                    roundCount = compareRounds.size,
                                    onAdvanceRound = { roundIndex += 1 },
                                    onAllDone = { isComplete = true }
                                )
                            }
                        )
                    }
                    }
                }

                RemoteGuideBar(hints = listOf("▲ 🔊 重听", "◀ ▶", "● OK", "↩"))
            }

            CelebrationConfettiOverlay(burstKey = earnedStars)
        }
    }
}

private fun handleCompareAnswer(
    chosen: MoreSide,
    round: NumberCompareRound,
    language: AppLanguage,
    audioManager: KidsAudioManager,
    scope: kotlinx.coroutines.CoroutineScope,
    promptTitle: String,
    promptRawKey: String,
    isTransitioning: () -> Boolean,
    setTransitioning: (Boolean) -> Unit,
    setCelebrating: (MoreSide?) -> Unit,
    setWrongShake: (MoreSide?) -> Unit,
    onWrongAttempt: () -> Unit,
    setEarned: (Int) -> Unit,
    roundIndex: Int,
    roundCount: Int,
    onAdvanceRound: () -> Unit,
    onAllDone: () -> Unit
) {
    if (isTransitioning()) return
    val tie = round.leftCount == round.rightCount
    val correct = tie || chosen == round.correctSide
    if (correct) {
        setTransitioning(true)
        setCelebrating(chosen)
        setEarned((roundIndex + 1).coerceAtMost(roundCount))
        audioManager.playSuccessChime()
        audioManager.speakEncouragement(language)
        scope.launch {
            audioManager.awaitVoiceAndToddlerBuffer()
            if (roundIndex + 1 < roundCount) {
                onAdvanceRound()
            } else {
                onAllDone()
            }
            setCelebrating(null)
            setTransitioning(false)
        }
    } else {
        setWrongShake(chosen)
        onWrongAttempt()
        audioManager.speakWrongThenReplayQuestion(
            scope = scope,
            language = language,
            questionFallback = promptTitle,
            questionRawKey = promptRawKey
        )
        scope.launch {
            delay(650L)
            setWrongShake(null)
        }
    }
}

@Composable
private fun CompareSidePanel(
    modifier: Modifier = Modifier,
    language: AppLanguage,
    label: String,
    count: Int,
    side: MoreSide,
    pointerMode: GuidedPointerMode,
    isCelebrating: Boolean,
    wrongShakeSide: MoreSide?,
    isInputLocked: Boolean,
    isFirstFocus: Boolean,
    onFocused: () -> Unit,
    onSelected: (MoreSide) -> Unit
) {
    val focus = remember(side) { FocusRequester() }
    var isFocused by remember(side) { mutableStateOf(false) }
    LaunchedEffect(side) {
        if (isFirstFocus) {
            delay(120L)
            runCatching { focus.requestFocus() }
        }
    }
    val shakeOffset = remember(side) { Animatable(0f) }
    LaunchedEffect(wrongShakeSide == side) {
        if (wrongShakeSide == side) {
            listOf(-14f, 14f, -8f, 8f, 0f).forEach { target ->
                shakeOffset.animateTo(target, animationSpec = tween(75))
            }
        }
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        GuidedCardPointer(
            mode = pointerMode,
            accentColor = IslandNumberMain,
            isCardFocused = isFocused
        )

        ToyFocusCard(
            modifier = (if (isFirstFocus) Modifier.focusRequester(focus) else Modifier)
                .fillMaxWidth()
                .height(156.dp)
                .offset { IntOffset(shakeOffset.value.roundToInt(), 0) },
            baseColor = if (isCelebrating) Color(0xFFFFF8DC) else CreamCard,
            depthColor = if (isCelebrating) FocusRingGold else CreamBorder,
            cornerRadius = 28.dp,
            focusedScale = 1.06f,
            selectedRingColor = when {
                isCelebrating -> StarGold
                pointerMode == GuidedPointerMode.FULL_BOUNCE -> IslandNumberMain
                else -> null
            },
            voiceAliases = listOf(label),
            onFocusStateChanged = { isFocused = it },
            onFocused = { if (!isInputLocked) onFocused() },
            onSelected = { if (!isInputLocked) onSelected(side) }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(text = label, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextWarmDark)
                if (count <= 5) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val iconSize = when {
                            count >= 5 -> 52.dp
                            count >= 3 -> 64.dp
                            else -> 76.dp
                        }
                        repeat(count) {
                            CuteSheepIllustration(modifier = Modifier.size(iconSize))
                        }
                    }
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            repeat(5) {
                                CuteSheepIllustration(modifier = Modifier.size(44.dp))
                            }
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            repeat((count - 5).coerceAtMost(5)) {
                                CuteSheepIllustration(modifier = Modifier.size(44.dp))
                            }
                        }
                    }
                }
                Text(
                    text = when (language) {
                        AppLanguage.ZH, AppLanguage.ZH_TW -> "${count} 只"
                        AppLanguage.JA -> "${count}ひき"
                        AppLanguage.KO -> "${count}마리"
                        else -> "$count"
                    },
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = IslandNumberMain
                )
            }
        }
    }
}
