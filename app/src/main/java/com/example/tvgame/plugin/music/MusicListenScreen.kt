package com.example.tvgame.plugin.music

import com.example.tvgame.ui.components.StorybookSymbolText
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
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
import com.example.tvgame.audio.LocalPromptReplayAction
import com.example.tvgame.data.StickerId
import com.example.tvgame.i18n.AppLanguage
import com.example.tvgame.i18n.AppStringsProvider
import com.example.tvgame.i18n.LocalizedText
import com.example.tvgame.ui.components.CelebrationConfettiOverlay
import com.example.tvgame.ui.components.FloatingJoyBox
import com.example.tvgame.ui.components.GuidedCardPointer
import com.example.tvgame.ui.components.GuidedPointerMode
import com.example.tvgame.ui.components.KidsLevelTopBar
import com.example.tvgame.ui.components.LittleBearAvatar
import com.example.tvgame.ui.components.MascotPromptBubble
import com.example.tvgame.ui.components.RemoteGuideBar
import com.example.tvgame.ui.components.RotatingSunburst
import com.example.tvgame.ui.components.StickerRewardStage
import com.example.tvgame.ui.components.StorybookSpeakerWaveIcon
import com.example.tvgame.ui.components.StorybookTvScaffold
import com.example.tvgame.ui.components.ToyFocusCard
import com.example.tvgame.voice.VoiceChoiceGroup
import com.example.tvgame.ui.theme.CreamBorder
import com.example.tvgame.ui.theme.CreamCard
import com.example.tvgame.ui.theme.FocusRingGold
import com.example.tvgame.ui.theme.LocalDeviceFormFactor
import com.example.tvgame.ui.theme.LocalTvPerformanceProfile
import com.example.tvgame.ui.theme.StarGold
import com.example.tvgame.ui.theme.TextWarmDark
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.random.Random

private val MusicAccent = Color(0xFFF08A5D)

/**
 * 音乐岛：听音辨乐器。
 * - 每轮先清晰播放高保真 ~1.3s 目标乐器采样（并伴随动态声波与跳动音符动效），播毕后再播报题干与遥控器操作指引；
 * - 屏蔽入场自动聚焦首张卡片时的选项播报，避免「小摇铃」抢话盖过乐器声与题干；
 * - 切卡或作答时即时调用 `instrumentPlayer.stop()` 切断尾音，杜绝叠音；
 * - 按遥控器 `▲` 键上移至绘本风「再听一遍」声波台或再次按 `▲` / `OK` 均可立即重听目标乐器与题目。
 */
@Composable
fun MusicListenScreen(
    language: AppLanguage,
    audioManager: KidsAudioManager,
    onLevelCompleted: (stars: Int) -> Unit,
    onBackToHome: () -> Unit,
    contentManifest: String = com.example.tvgame.game.GameContentIds.MUSIC_QUIZ,
    levelTitle: LocalizedText? = null
) {
    val perf = LocalTvPerformanceProfile.current
    val strings = AppStringsProvider.get(language)
    var sessionSeed by remember(contentManifest) { mutableIntStateOf(Random.nextInt()) }
    var roundIndex by remember { mutableIntStateOf(0) }
    var earnedStars by remember { mutableIntStateOf(0) }
    var isComplete by remember { mutableStateOf(false) }
    var isTransitioning by remember { mutableStateOf(false) }
    var isPlayingSample by remember { mutableStateOf(false) }
    var wrongShakeType by remember { mutableStateOf<InstrumentType?>(null) }
    var celebratingType by remember { mutableStateOf<InstrumentType?>(null) }
    var wrongAttempts by remember { mutableIntStateOf(0) }

    val context = LocalContext.current
    val rawCatalog = remember(contentManifest) {
        com.example.tvgame.game.GameContentJsonLoader.loadMusicRounds(context, contentManifest)
    }
    val instrumentCatalog = remember(rawCatalog, sessionSeed) {
        rawCatalog.shuffled(Random(sessionSeed))
    }
    val optionChoices = remember(rawCatalog, sessionSeed, roundIndex) {
        rawCatalog.distinctBy { it.type }.shuffled(Random(sessionSeed xor (roundIndex * 7919)))
    }
    val instrumentPlayer = remember { InstrumentSoundPlayer(context) }
    var activeCueJob by remember { mutableStateOf<Job?>(null) }
    DisposableEffect(Unit) {
        onDispose {
            activeCueJob?.cancel()
            instrumentPlayer.release()
        }
    }

    val scope = rememberCoroutineScope()
    val targetInstrument = instrumentCatalog[roundIndex.coerceIn(0, instrumentCatalog.lastIndex.coerceAtLeast(0))]
    val firstOptionFocus = remember(roundIndex, sessionSeed) { FocusRequester() }
    val replayBtnFocus = remember(roundIndex, sessionSeed) { FocusRequester() }
    var isReplayFocused by remember(roundIndex, sessionSeed) { mutableStateOf(false) }
    var suppressFirstVoice by remember(roundIndex, sessionSeed) { mutableStateOf(true) }
    val showRescue = wrongAttempts >= 2

    val introPromptVoice = remember(language) {
        LocalizedText(
            "仔细听，刚才唱歌的是哪种乐器呀？按左右键选出它，再按确认键吧！",
            "Listen closely! Which instrument just sang? Use Left and Right to pick it, then press OK!",
            "よくきいてね！どの楽器がうたったかな？左右でえらんでOKをおそう！",
            "잘 들어보세요! 방금 노래한 악기는 무엇일까요? 좌우로 골라 확인을 눌러요!",
            "¡Escucha bien! Usa izquierda y derecha para elegir el instrumento y pulsa OK.",
            "Écoute bien ! Choisis l'instrument avec gauche et droite puis appuie sur OK."
        ).get(language)
    }
    val roundPromptVoice = remember(language) {
        LocalizedText(
            "再听一听，这次是哪种乐器在唱歌呀？",
            "Listen again! Which instrument is singing now?",
            "もういちどきいてね！こんどはどの楽器かな？",
            "다시 들어보세요! 이번엔 어떤 악기가 노래할까요?",
            "¡Escucha otra vez! ¿Qué instrumento canta ahora?",
            "Écoute encore ! Quel instrument chante maintenant ?"
        ).get(language)
    }

    fun stopAllStageCue() {
        activeCueJob?.cancel()
        isPlayingSample = false
        instrumentPlayer.stop()
    }

    fun playInstrumentThenPrompt(useIntroGuidance: Boolean) {
        stopAllStageCue()
        audioManager.pauseAudio()
        activeCueJob = scope.launch {
            isPlayingSample = true
            try {
                instrumentPlayer.play(scope, targetInstrument.type)
                delay(instrumentPlayer.sampleDurationMs(targetInstrument.type))
            } finally {
                isPlayingSample = false
            }
            if (useIntroGuidance) {
                audioManager.speakByKey(introPromptVoice, "music_quiz_intro_prompt")
            } else {
                audioManager.speakByKey(roundPromptVoice, "music_quiz_round_prompt")
            }
        }
    }

    BackHandler {
        stopAllStageCue()
        audioManager.speakByKey(strings.backToHomeVoice, "back_to_home")
        onBackToHome()
    }

    LaunchedEffect(roundIndex, isComplete, language, sessionSeed) {
        if (!isComplete) {
            wrongShakeType = null
            celebratingType = null
            wrongAttempts = 0
            suppressFirstVoice = true
            delay(100L)
            runCatching { firstOptionFocus.requestFocus() }
            delay(80L)
            playInstrumentThenPrompt(useIntroGuidance = roundIndex == 0)
        }
    }

    val wavePulse = if ((isPlayingSample || isReplayFocused) && perf.enableAmbientAnimations) {
        val inf = rememberInfiniteTransition(label = "music_wave_pulse")
        val p by inf.animateFloat(
            initialValue = 0.55f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(tween(420, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "wave_alpha"
        )
        p
    } else {
        0.92f
    }

    StorybookTvScaffold {
        if (isComplete) {
            StickerRewardStage(
                language = language,
                audioManager = audioManager,
                sticker = StickerId.MUSIC_DRUM,
                earnedStars = instrumentCatalog.size,
                accentColor = MusicAccent,
                onGrantReward = { onLevelCompleted(instrumentCatalog.size) },
                onBackToHome = onBackToHome,
                onReplay = {
                    sessionSeed += 1
                    roundIndex = 0
                    earnedStars = 0
                    isComplete = false
                    isTransitioning = false
                }
            )
        } else {
            val formFactor = LocalDeviceFormFactor.current
            CompositionLocalProvider(
                LocalPromptReplayAction provides {
                    if (!isTransitioning) {
                        playInstrumentThenPrompt(useIntroGuidance = false)
                    }
                }
            ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .onPreviewKeyEvent { ev ->
                        if (isReplayFocused && ev.type == KeyEventType.KeyUp && ev.key == Key.DirectionUp && !isTransitioning) {
                            playInstrumentThenPrompt(useIntroGuidance = false)
                            true
                        } else {
                            false
                        }
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                KidsLevelTopBar(
                    islandTitle = (levelTitle ?: LocalizedText(
                        "音乐岛 · 听音辨乐器",
                        "Music Island · Guess the Sound",
                        "おんがくの島",
                        "음악 섬 · 악기 맞히기",
                        "Isla Música",
                        "Île Musique"
                    )).get(language),
                    accentColor = MusicAccent,
                    earnedStars = earnedStars,
                    totalStars = instrumentCatalog.size
                )

                MascotPromptBubble(
                    title = LocalizedText(
                        "听一听，是哪种乐器在唱歌？",
                        "Listen! Which instrument is singing?",
                        "きいてね！どの楽器の音かな？",
                        "들어보세요! 어떤 악기 소리일까요?",
                        "¡Escucha! ¿Qué instrumento suena?",
                        "Écoute ! Quel instrument chante ?"
                    ).get(language),
                    subtitle = if (formFactor.isTouchDevice) {
                        LocalizedText(
                            "点选乐器卡片  ·  点下方按钮再听一遍",
                            "Tap an Instrument  ·  Tap Below to Listen Again",
                            "楽器をタップ  ·  もういちどきく",
                            "악기를 터치  ·  다시 듣기"
                        ).get(language)
                    } else {
                        LocalizedText(
                            "◀ ▶ 选乐器  ·  ● OK 确认  ·  ▲ 再听一遍",
                            "◀ ▶ Pick Instrument  ·  ● OK Confirm  ·  ▲ Listen Again",
                            "◀ ▶ えらぶ  ·  ● OK けってい  ·  ▲ もういちどきく",
                            "◀ ▶ 악기 선택  ·  ● OK 확인  ·  ▲ 다시 듣기"
                        ).get(language)
                    },
                    accentColor = MusicAccent,
                    leadingContent = {
                        LittleBearAvatar(
                            cheer = celebratingType != null,
                            modifier = Modifier.size(56.dp)
                        )
                    }
                )

                // 中央绘本声波重听舞台胶囊（播放乐器时亮起跳动音符与声波光圈）
                Box(contentAlignment = Alignment.Center) {
                    if (isPlayingSample) {
                        Canvas(modifier = Modifier.size(width = 336.dp, height = 74.dp)) {
                            drawCircle(
                                color = MusicAccent.copy(alpha = 0.18f * wavePulse),
                                radius = size.minDimension * 0.62f * wavePulse,
                                center = Offset(size.width * 0.22f, size.height * 0.50f),
                                style = Stroke(width = 3.5f)
                            )
                        }
                    }

                    ToyFocusCard(
                        modifier = Modifier
                            .focusRequester(replayBtnFocus)
                            .focusProperties { down = firstOptionFocus }
                            .width(292.dp)
                            .height(64.dp),
                        baseColor = if (isPlayingSample) Color(0xFFFFECC7) else Color(0xFFFFF5E4),
                        depthColor = MusicAccent.copy(alpha = 0.62f),
                        cornerRadius = 30.dp,
                        focusedScale = 1.08f,
                        selectedRingColor = if (isPlayingSample) MusicAccent else null,
                        onFocusStateChanged = { isReplayFocused = it },
                        onFocused = {
                            if (!isTransitioning) {
                                playInstrumentThenPrompt(useIntroGuidance = false)
                            }
                        },
                        onSelected = {
                            if (!isTransitioning) {
                                playInstrumentThenPrompt(useIntroGuidance = false)
                            }
                        }
                    ) { focused ->
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            MusicAccent.copy(alpha = if (focused || isPlayingSample) 0.22f else 0.10f),
                                            Color.Transparent
                                        )
                                    )
                                )
                                .padding(horizontal = 20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(if (isPlayingSample || focused) MusicAccent else MusicAccent.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center
                            ) {
                                StorybookSpeakerWaveIcon(
                                    tint = if (isPlayingSample || focused) Color.White else MusicAccent,
                                    waveAlpha = wavePulse,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            StorybookSymbolText(
                                text = if (isPlayingSample) {
                                    "♪  " + LocalizedText(
                                        "正在演奏…",
                                        "Playing…",
                                        "えんそうちゅう…",
                                        "연주 중…",
                                        "Sonando…",
                                        "En cours…"
                                    ).get(language) + "  ♫"
                                } else {
                                    LocalizedText(
                                        "再听一遍",
                                        "Listen Again",
                                        "もういちどきく",
                                        "다시 듣기",
                                        "Escuchar otra vez",
                                        "Réécouter"
                                    ).get(language) + "  ♪"
                                },
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = TextWarmDark
                            )
                        }
                    }
                }

                // 下方 3 张立体乐器积木舞台卡
                key(sessionSeed, roundIndex) {
                    VoiceChoiceGroup(enabled = !isTransitioning && celebratingType == null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        optionChoices.forEachIndexed { idx, option ->
                            val isTarget = option.type == targetInstrument.type
                            val isCelebrating = celebratingType == option.type
                            var cardFocused by remember(roundIndex, option.type) { mutableStateOf(false) }
                            val shakeOffset = remember(roundIndex, option.type) { Animatable(0f) }
                            val isShaking = wrongShakeType == option.type
                            LaunchedEffect(isShaking) {
                                if (isShaking) {
                                    listOf(-16f, 16f, -10f, 10f, 0f).forEach { target ->
                                        shakeOffset.animateTo(target, animationSpec = tween(75))
                                    }
                                }
                            }

                            val cardTint = when (option.type) {
                                InstrumentType.BELL -> Color(0xFFF6C445)
                                InstrumentType.DRUM -> Color(0xFFE65353)
                                InstrumentType.PIANO -> Color(0xFF3CAED8)
                            }
                            val pointerMode = when {
                                isCelebrating -> GuidedPointerMode.CELEBRATE
                                isTarget && showRescue -> GuidedPointerMode.FULL_BOUNCE
                                else -> GuidedPointerMode.NONE
                            }

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                GuidedCardPointer(
                                    mode = pointerMode,
                                    accentColor = MusicAccent,
                                    isCardFocused = cardFocused
                                )

                                ToyFocusCard(
                                    modifier = (if (idx == 0) Modifier.focusRequester(firstOptionFocus) else Modifier)
                                        .focusProperties { up = replayBtnFocus }
                                        .width(210.dp)
                                        .height(192.dp)
                                        .offset { IntOffset(shakeOffset.value.roundToInt(), 0) },
                                    baseColor = if (isCelebrating) Color(0xFFFFF8DC) else CreamCard,
                                    depthColor = if (isCelebrating) FocusRingGold else cardTint.copy(alpha = 0.45f),
                                    cornerRadius = 32.dp,
                                    focusedScale = 1.10f,
                                    selectedRingColor = when {
                                        isCelebrating -> StarGold
                                        pointerMode == GuidedPointerMode.FULL_BOUNCE -> MusicAccent
                                        else -> null
                                    },
                                    voiceAliases = option.name.voiceAliases(language),
                                    onFocusStateChanged = { cardFocused = it },
                                    onFocused = {
                                        if (idx == 0 && suppressFirstVoice) {
                                            suppressFirstVoice = false
                                        } else if (!isTransitioning) {
                                            suppressFirstVoice = false
                                            stopAllStageCue()
                                            audioManager.playFocusTick()
                                            audioManager.speakByKey(option.name.get(language), option.audioKey)
                                        }
                                    },
                                    onSelected = {
                                        if (isTransitioning) return@ToyFocusCard
                                        stopAllStageCue()
                                        if (isTarget) {
                                            isTransitioning = true
                                            celebratingType = option.type
                                            earnedStars = (roundIndex + 1).coerceAtMost(instrumentCatalog.size)
                                            audioManager.playSuccessChime()
                                            audioManager.speakEncouragement(language)
                                            scope.launch {
                                                audioManager.awaitVoiceAndToddlerBuffer()
                                                if (roundIndex + 1 < instrumentCatalog.size) {
                                                    roundIndex += 1
                                                } else {
                                                    isComplete = true
                                                }
                                                celebratingType = null
                                                isTransitioning = false
                                            }
                                        } else {
                                            wrongShakeType = option.type
                                            wrongAttempts += 1
                                            audioManager.speakWrongThenReplayQuestion(
                                                scope = scope,
                                                language = language,
                                                questionFallback = roundPromptVoice,
                                                questionRawKey = "music_quiz_round_prompt",
                                                replayAction = {
                                                    playInstrumentThenPrompt(useIntroGuidance = false)
                                                }
                                            )
                                            scope.launch {
                                                delay(650L)
                                                wrongShakeType = null
                                            }
                                        }
                                    }
                                ) { focused ->
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.verticalGradient(
                                                    colors = listOf(
                                                        cardTint.copy(alpha = if (focused || isCelebrating) 0.20f else 0.09f),
                                                        CreamCard
                                                    )
                                                )
                                            )
                                            .padding(horizontal = 12.dp, vertical = 10.dp)
                                    ) {
                                        if (isCelebrating) {
                                            RotatingSunburst(
                                                color = StarGold,
                                                modifier = Modifier
                                                    .size(144.dp)
                                                    .align(Alignment.TopCenter)
                                            )
                                        }

                                        Column(
                                            modifier = Modifier.fillMaxSize(),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(116.dp)
                                                    .clip(CircleShape)
                                                    .background(Color.White.copy(alpha = 0.72f))
                                                    .border(2.dp, cardTint.copy(alpha = 0.28f), CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                FloatingJoyBox(active = focused || isCelebrating) {
                                                    when (option.type) {
                                                        InstrumentType.DRUM -> CuteDrumIllustration(modifier = Modifier.size(98.dp))
                                                        InstrumentType.PIANO -> CutePianoIllustration(modifier = Modifier.size(98.dp))
                                                        InstrumentType.BELL -> CuteBellIllustration(modifier = Modifier.size(98.dp))
                                                    }
                                                }
                                            }

                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(16.dp))
                                                    .background(if (focused) cardTint else cardTint.copy(alpha = 0.14f))
                                                    .padding(vertical = 5.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = option.name.get(language),
                                                    fontSize = 19.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = if (focused) Color.White else TextWarmDark
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    }
                }

                RemoteGuideBar(hints = listOf("▲ 🔊 重听", "◀ ▶", "● OK", "↩"))
            }
            }

            CelebrationConfettiOverlay(burstKey = earnedStars)
        }
    }
}
