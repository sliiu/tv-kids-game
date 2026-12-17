package com.example.tvgame.game

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.tvgame.audio.KidsAudioManager
import com.example.tvgame.audio.VoiceCue
import com.example.tvgame.i18n.AppLanguage
import com.example.tvgame.i18n.AppStringsProvider
import com.example.tvgame.ui.components.RemoteGuideBar
import com.example.tvgame.ui.components.ToyFocusCard
import com.example.tvgame.voice.VoiceAnswerMatcher
import com.example.tvgame.voice.VoiceChoiceGroup
import com.example.tvgame.ui.theme.AdaptiveStorybookViewport
import com.example.tvgame.ui.theme.CreamCard
import com.example.tvgame.ui.theme.FocusRingGold
import com.example.tvgame.ui.theme.TextWarmDark
import kotlinx.coroutines.delay
import com.example.tvgame.ui.components.drawClayOval
import com.example.tvgame.ui.components.drawClayRoundBlock
import com.example.tvgame.ui.components.drawClaySphere
import com.example.tvgame.ui.components.drawPictureBookGroundShadow

/**
 * 家长护眼休息模式：
 * 累计完成 3 个关卡后自动进入温和的“星空晚安”界面，
 * 需要家长通过遥控器解答一道简单的两位加法题才能继续游玩。
 */
@Composable
fun EyeCareRestScreen(
    language: AppLanguage,
    audioManager: KidsAudioManager,
    onUnlocked: () -> Unit
) {
    val strings = AppStringsProvider.get(language)
    val a = remember { (6..9).random() }
    val b = remember { (4..8).random() }
    val answer = a + b
    val options = remember(a, b) {
        listOf(answer - 2, answer, answer + 3).shuffled()
    }

    var hintMessage by remember { mutableStateOf<String?>(null) }
    val firstFocus = remember { FocusRequester() }

    val enableAmbient = com.example.tvgame.ui.theme.LocalTvPerformanceProfile.current.enableAmbientAnimations
    val zzzFloat = if (enableAmbient) {
        val infiniteTransition = rememberInfiniteTransition(label = "sleep_anim")
        val anim by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = -16f,
            animationSpec = infiniteRepeatable(
                animation = tween(1600, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "zzz_float"
        )
        anim
    } else {
        -6f
    }

    // 拦截返回键，防止孩子直接按返回跳过护眼提醒
    BackHandler {
        audioManager.playGentleRetry()
    }

    LaunchedEffect(Unit) {
        audioManager.speak(strings.eyeCareVoice, VoiceCue.EYE_CARE_SLEEP)
        delay(150L)
        runCatching { firstFocus.requestFocus() }
    }

    AdaptiveStorybookViewport(
        backdrop = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFF1F2B4D), Color(0xFF2D3E68), Color(0xFF3E517A))
                        )
                    )
            )
            // 温柔星空与弯月装饰
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                // 弯月
                drawCircle(Color(0xFFFBE79A), radius = 44f, center = Offset(w * 0.88f, h * 0.14f))
                drawCircle(Color(0xFF1F2B4D), radius = 38f, center = Offset(w * 0.895f, h * 0.125f))
                // 柔和星星
                listOf(
                    Offset(w * 0.10f, h * 0.12f),
                    Offset(w * 0.22f, h * 0.24f),
                    Offset(w * 0.72f, h * 0.18f),
                    Offset(w * 0.80f, h * 0.30f),
                    Offset(w * 0.15f, h * 0.44f)
                ).forEach { pos ->
                    drawCircle(Color(0xFFFFF3B0).copy(alpha = 0.8f), radius = 5f, center = pos)
                }
            }
        }
    ) {

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(modifier = Modifier.height(6.dp))

            // 盖被子打瞌睡的小熊插画 + 漂浮 Zzz
            Box(contentAlignment = Alignment.TopEnd) {
                SleepingBearIllustration(modifier = Modifier.size(154.dp))
                Text(
                    text = "Zzz...",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFFFBE79A),
                    modifier = Modifier.offset(x = 24.dp, y = zzzFloat.dp)
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = strings.eyeCareTitle,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFFFFF8E8)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = strings.eyeCareSub,
                    fontSize = 19.sp,
                    color = Color(0xFFD5E1F8)
                )
            }

            // 家长简单算式解锁区
            Surface(
                color = CreamCard.copy(alpha = 0.96f),
                shape = RoundedCornerShape(32.dp),
                modifier = Modifier
                    .fillMaxWidth(0.76f)
                    .border(4.dp, FocusRingGold.copy(alpha = 0.7f), RoundedCornerShape(32.dp))
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 28.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = strings.eyeCareGatePrompt(a, b),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = TextWarmDark
                    )
                    if (hintMessage != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = hintMessage.orEmpty(),
                            fontSize = 16.sp,
                            color = Color(0xFFD95353),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    VoiceChoiceGroup(enabled = true) {
                    Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                        options.forEachIndexed { idx, value ->
                            ToyFocusCard(
                                modifier = (if (idx == 0) Modifier.focusRequester(firstFocus) else Modifier)
                                    .width(132.dp)
                                    .height(74.dp),
                                baseColor = Color(0xFFF3EFE3),
                                depthColor = Color(0xFFD7CEB8),
                                cornerRadius = 22.dp,
                                focusedScale = 1.12f,
                                voiceAliases = VoiceAnswerMatcher.numericAliases(value, language),
                                onFocused = { audioManager.playFocusTick() },
                                onSelected = {
                                    if (value == answer) {
                                        audioManager.playSuccessChime()
                                        audioManager.speakByKey(strings.eyeCareUnlockedVoice, "eye_care_unlocked")
                                        onUnlocked()
                                    } else {
                                        hintMessage = strings.eyeCareWrongHint
                                        audioManager.playGentleRetry()
                                    }
                                }
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "$value",
                                        fontSize = 30.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = TextWarmDark
                                    )
                                }
                            }
                        }
                    }
                    }
                }
            }

            RemoteGuideBar(hints = strings.eyeCareGuide)
        }
    }
}

@Composable
private fun SleepingBearIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val fur = Color(0xFFC68B59)
        val furDark = Color(0xFF9C663B)
        val earInner = Color(0xFFFFD6BA)
        val muzzle = Color(0xFFFFF1E0)
        val blanket = Color(0xFF6DAFE6)
        val blanketCuff = Color(0xFFB5DCF9)
        val pillow = Color(0xFFFFF8E8)
        val nightcapBlue = Color(0xFF5C7AEA)
        val starYellow = Color(0xFFFBE79A)

        drawPictureBookGroundShadow(
            centerX = w * 0.50f,
            baseY = h * 0.93f,
            width = w * 0.80f,
            height = h * 0.10f,
            alpha = 0.25f
        )

        // 蓬松 3D 奶油云朵大枕头
        drawClayRoundBlock(
            topLeft = Offset(w * 0.08f, h * 0.22f),
            blockSize = Size(w * 0.84f, h * 0.44f),
            baseColor = pillow,
            cornerRadius = w * 0.16f,
            depthRatio = 0.09f
        )

        // 小熊立体双耳 + 酣睡圆脑袋
        drawClaySphere(Offset(w * 0.29f, h * 0.27f), w * 0.125f, furDark)
        drawCircle(earInner, radius = w * 0.064f, center = Offset(w * 0.29f, h * 0.27f))
        drawClaySphere(Offset(w * 0.71f, h * 0.27f), w * 0.125f, furDark)
        drawCircle(earInner, radius = w * 0.064f, center = Offset(w * 0.71f, h * 0.27f))
        drawClaySphere(Offset(w * 0.50f, h * 0.45f), w * 0.25f, fur)

        // 歪戴的可爱蓝色睡帽 + 毛绒小白球
        val capPath = androidx.compose.ui.graphics.Path().apply {
            moveTo(w * 0.34f, h * 0.25f)
            quadraticTo(w * 0.52f, h * 0.05f, w * 0.74f, h * 0.14f)
            quadraticTo(w * 0.64f, h * 0.22f, w * 0.65f, h * 0.27f)
            close()
        }
        drawPath(
            path = capPath,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF8CA6FF), nightcapBlue),
                start = Offset(w * 0.34f, h * 0.10f),
                end = Offset(w * 0.74f, h * 0.26f)
            )
        )
        drawClaySphere(Offset(w * 0.75f, h * 0.15f), w * 0.052f, Color.White)

        // 奶油嘴鼻区 + 红润睡颜腮红 + 弯弯闭眼笑弧
        drawClayOval(
            topLeft = Offset(w * 0.39f, h * 0.46f),
            ovalSize = Size(w * 0.22f, h * 0.13f),
            baseColor = muzzle,
            highlightAlpha = 0.30f
        )
        drawOval(TextWarmDark, Offset(w * 0.468f, h * 0.472f), Size(w * 0.064f, h * 0.042f))
        drawCircle(Color(0xFFFF9EBB).copy(alpha = 0.65f), radius = w * 0.048f, center = Offset(w * 0.32f, h * 0.49f))
        drawCircle(Color(0xFFFF9EBB).copy(alpha = 0.65f), radius = w * 0.048f, center = Offset(w * 0.68f, h * 0.49f))

        val eyeStroke = (w * 0.024f).coerceAtLeast(2f)
        drawArc(
            color = TextWarmDark,
            startAngle = 20f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(w * 0.34f, h * 0.39f),
            size = Size(w * 0.11f, h * 0.07f),
            style = Stroke(width = eyeStroke, cap = androidx.compose.ui.graphics.StrokeCap.Round)
        )
        drawArc(
            color = TextWarmDark,
            startAngle = 20f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(w * 0.55f, h * 0.39f),
            size = Size(w * 0.11f, h * 0.07f),
            style = Stroke(width = eyeStroke, cap = androidx.compose.ui.graphics.StrokeCap.Round)
        )

        // 3D 星空棉被 + 翻折浅蓝被沿 + 搭在被沿上的两只小熊爪
        drawClayRoundBlock(
            topLeft = Offset(w * 0.13f, h * 0.58f),
            blockSize = Size(w * 0.74f, h * 0.33f),
            baseColor = blanket,
            cornerRadius = w * 0.15f,
            depthRatio = 0.10f
        )
        drawRoundRect(
            color = blanketCuff,
            topLeft = Offset(w * 0.15f, h * 0.57f),
            size = Size(w * 0.70f, h * 0.085f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.06f, w * 0.06f)
        )
        drawCircle(starYellow.copy(alpha = 0.85f), radius = w * 0.028f, center = Offset(w * 0.33f, h * 0.74f))
        drawCircle(starYellow.copy(alpha = 0.85f), radius = w * 0.022f, center = Offset(w * 0.52f, h * 0.78f))
        drawCircle(starYellow.copy(alpha = 0.85f), radius = w * 0.026f, center = Offset(w * 0.68f, h * 0.73f))

        drawClaySphere(Offset(w * 0.32f, h * 0.59f), w * 0.065f, fur)
        drawClaySphere(Offset(w * 0.68f, h * 0.59f), w * 0.065f, fur)
    }
}
