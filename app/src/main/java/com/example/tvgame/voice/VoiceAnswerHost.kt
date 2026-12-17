package com.example.tvgame.voice

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.tvgame.audio.KidsAudioManager
import com.example.tvgame.i18n.AppLanguage
import com.example.tvgame.i18n.LocalizedText
import com.example.tvgame.ui.theme.CreamCard
import com.example.tvgame.ui.theme.TextWarmDark
import kotlinx.coroutines.delay

@Composable
fun VoiceAnswerSession(
    controller: VoiceAnswerController,
    language: AppLanguage,
    audioManager: KidsAudioManager,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val context = LocalContext.current
    var hasMicPermission by remember {
        mutableStateOf(hasRecordAudioPermission(context))
    }
    var askedPermission by remember { mutableStateOf(false) }
    var bound by remember { mutableStateOf(false) }
    var listening by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
        askedPermission = true
    }

    val recognizer = remember(controller) {
        VoiceAnswerRecognizer(
            context = context,
            onTranscripts = { texts, isFinal ->
                controller.submitTranscripts(texts, isFinal)
            },
            onListeningChanged = { listening = it }
        )
    }
    DisposableEffect(recognizer, language) {
        recognizer.setLanguage(language)
        controller.language = language
        onDispose { }
    }
    DisposableEffect(recognizer) {
        controller.onVoiceAssistRequested = { recognizer.bumpListen() }
        onDispose {
            controller.onVoiceAssistRequested = null
            recognizer.release()
        }
    }

    LaunchedEffect(controller, audioManager, hasMicPermission) {
        var quietForMs = 0L
        while (true) {
            bound = controller.hasBinding
            if (bound && !hasMicPermission && !askedPermission && Build.VERSION.SDK_INT >= 23) {
                askedPermission = true
                permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
            val speaking = audioManager.isVoiceCurrentlyActive()
            if (speaking) quietForMs = 0L else quietForMs += POLL_MS
            val shouldListen = bound &&
                hasMicPermission &&
                recognizer.isAvailable &&
                !speaking &&
                quietForMs >= POST_TTS_QUIET_MS
            recognizer.setListening(shouldListen)
            delay(POLL_MS)
        }
    }

    Box(modifier = modifier) {
        content()
        VoiceListenBadge(
            visible = bound && listening,
            language = language,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 18.dp, end = 22.dp)
        )
    }
}

@Composable
private fun VoiceListenBadge(
    visible: Boolean,
    language: AppLanguage,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn(tween(180)),
        exit = fadeOut(tween(160))
    ) {
        val pulse = rememberInfiniteTransition(label = "voice_mic_pulse")
        val pulseAlpha by pulse.animateFloat(
            initialValue = 0.55f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                tween(700, easing = FastOutSlowInEasing),
                RepeatMode.Reverse
            ),
            label = "mic_alpha"
        )
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(22.dp))
                .background(CreamCard.copy(alpha = 0.94f))
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFFFE8D2)),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(16.dp)) {
                    val w = size.width
                    val h = size.height
                    val micColor = Color(0xFFE25B2A).copy(alpha = pulseAlpha)
                    drawRoundRect(
                        color = micColor,
                        topLeft = Offset(w * 0.32f, h * 0.10f),
                        size = Size(w * 0.36f, h * 0.52f),
                        cornerRadius = CornerRadius(w * 0.18f, w * 0.18f)
                    )
                    drawArc(
                        color = micColor,
                        startAngle = 8f,
                        sweepAngle = 164f,
                        useCenter = false,
                        topLeft = Offset(w * 0.18f, h * 0.28f),
                        size = Size(w * 0.64f, h * 0.48f),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = w * 0.10f)
                    )
                    drawLine(
                        color = micColor,
                        start = Offset(w * 0.50f, h * 0.74f),
                        end = Offset(w * 0.50f, h * 0.90f),
                        strokeWidth = w * 0.10f
                    )
                }
            }
            Text(
                text = HINT.get(language),
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = TextWarmDark
            )
        }
    }
}

private fun hasRecordAudioPermission(context: android.content.Context): Boolean {
    if (Build.VERSION.SDK_INT < 23) return true
    return ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.RECORD_AUDIO
    ) == PackageManager.PERMISSION_GRANTED
}

private const val POLL_MS = 90L
private const val POST_TTS_QUIET_MS = 380L

private val HINT = LocalizedText(
    zh = "可以说：左边 / 第一个",
    en = "Say: left / first",
    ja = "ひだり / ひとつめ",
    ko = "왼쪽 / 첫번째",
    es = "Di: izquierda / primero",
    fr = "Dis : gauche / premier",
    zhTw = "可以說：左邊 / 第一個",
    vi = "Nói: trái / thứ nhất",
    pt = "Diga: esquerda / primeiro"
)
