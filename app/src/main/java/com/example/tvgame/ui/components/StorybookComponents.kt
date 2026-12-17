package com.example.tvgame.ui.components

import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.tvgame.audio.LocalKidsAudioManager
import com.example.tvgame.audio.LocalPromptReplayAction
import com.example.tvgame.voice.LocalVoiceChoiceRegistrar
import com.example.tvgame.voice.VoiceChoiceSlot
import com.example.tvgame.ui.theme.AdaptiveStorybookViewport
import com.example.tvgame.ui.theme.CreamBorder
import com.example.tvgame.ui.theme.CreamCard
import com.example.tvgame.ui.theme.FocusRingBright
import com.example.tvgame.ui.theme.FocusRingGold
import com.example.tvgame.ui.theme.HillBack
import com.example.tvgame.ui.theme.HillFar
import com.example.tvgame.ui.theme.HillFront
import com.example.tvgame.ui.theme.LocalDeviceFormFactor
import com.example.tvgame.ui.theme.LocalTvPerformanceProfile
import com.example.tvgame.ui.theme.rememberIsDpadNavigationActive
import com.example.tvgame.ui.theme.OutlineWarm
import com.example.tvgame.ui.theme.SkyBottom
import com.example.tvgame.ui.theme.SkyMid
import com.example.tvgame.ui.theme.SkyTop
import com.example.tvgame.ui.theme.StarEmpty
import com.example.tvgame.ui.theme.StarGold
import com.example.tvgame.ui.theme.SunGlow
import com.example.tvgame.ui.theme.SunYellow
import com.example.tvgame.ui.theme.TextWarmDark
import com.example.tvgame.ui.theme.TextWarmMuted
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// 130ms 既能防止低龄儿童连按/长按方向键失控，又保证老旧电视盒子切焦点跟手流畅
private const val DPAD_THROTTLE_MS = 130L
// 防止部分 Android TV 固件同时触发 KeyUp 与 clickable 导致连击
private const val SELECT_DEBOUNCE_MS = 260L

@Composable
fun StorybookTvScaffold(
    skyTopColor: Color = SkyTop,
    skyBottomColor: Color = SkyBottom,
    content: @Composable BoxScope.() -> Unit
) {
    var lastDpadTime by remember { mutableLongStateOf(0L) }

    AdaptiveStorybookViewport(
        modifier = Modifier
            .fillMaxSize()
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.type == KeyEventType.KeyDown &&
                    (keyEvent.key == Key.DirectionLeft ||
                        keyEvent.key == Key.DirectionRight ||
                        keyEvent.key == Key.DirectionUp ||
                        keyEvent.key == Key.DirectionDown)
                ) {
                    val now = System.currentTimeMillis()
                    if (now - lastDpadTime < DPAD_THROTTLE_MS) return@onPreviewKeyEvent true
                    lastDpadTime = now
                }
                false
            },
        backdrop = {
            // 独立绘本背景层：原生全屏铺满（含超宽手机两侧与挖孔边缘），路径与渐变缓存到 drawWithCache，零额外重组
            StorybookLivingBackground(
                skyTopColor = skyTopColor,
                skyBottomColor = skyBottomColor,
                modifier = Modifier.fillMaxSize()
            )
        },
        content = content
    )
}

@Composable
private fun StorybookLivingBackground(
    skyTopColor: Color,
    skyBottomColor: Color,
    modifier: Modifier = Modifier
) {
    val enableAmbient = LocalTvPerformanceProfile.current.enableAmbientAnimations

    val cloudDriftSlowState: State<Float>
    val cloudDriftFastState: State<Float>
    val sunSpinState: State<Float>
    val sparklePulseState: State<Float>
    val treeSwayState: State<Float>

    if (enableAmbient) {
        val infinite = rememberInfiniteTransition(label = "living_storybook")
        cloudDriftSlowState = infinite.animateFloat(
            initialValue = -26f,
            targetValue = 26f,
            animationSpec = infiniteRepeatable(tween(7200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "cloud_slow"
        )
        cloudDriftFastState = infinite.animateFloat(
            initialValue = 20f,
            targetValue = -20f,
            animationSpec = infiniteRepeatable(tween(5400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "cloud_fast"
        )
        sunSpinState = infinite.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(26000, easing = LinearEasing), RepeatMode.Restart),
            label = "sun_spin"
        )
        sparklePulseState = infinite.animateFloat(
            initialValue = 0.45f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(tween(2400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "sparkle_pulse"
        )
        treeSwayState = infinite.animateFloat(
            initialValue = -4f,
            targetValue = 4f,
            animationSpec = infiniteRepeatable(tween(3400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "tree_sway"
        )
    } else {
        cloudDriftSlowState = remember { mutableStateOf(0f) }
        cloudDriftFastState = remember { mutableStateOf(0f) }
        sunSpinState = remember { mutableStateOf(0f) }
        sparklePulseState = remember { mutableStateOf(0.75f) }
        treeSwayState = remember { mutableStateOf(0f) }
    }

    Box(
        modifier = modifier.drawWithCache {
            val w = size.width
            val h = size.height

            val skyBrush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to skyTopColor,
                    0.45f to SkyMid,
                    1.0f to skyBottomColor
                )
            )
            val sunCenter = Offset(w * 0.90f, h * 0.14f)
            val sunGlowBrush = Brush.radialGradient(
                colors = listOf(SunGlow, Color.Transparent),
                center = sunCenter,
                radius = 136f
            )
            val groundVignette = Brush.verticalGradient(
                colors = listOf(Color.Transparent, Color(0xFF4A6B55).copy(alpha = 0.06f)),
                startY = h * 0.55f,
                endY = h
            )

            val mistyRidge = Path().apply {
                moveTo(0f, h * 0.74f)
                quadraticTo(w * 0.18f, h * 0.62f, w * 0.38f, h * 0.71f)
                quadraticTo(w * 0.62f, h * 0.59f, w * 0.84f, h * 0.69f)
                quadraticTo(w * 0.94f, h * 0.65f, w, h * 0.68f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            val farHill = Path().apply {
                moveTo(0f, h * 0.78f)
                quadraticTo(w * 0.22f, h * 0.66f, w * 0.48f, h * 0.76f)
                quadraticTo(w * 0.76f, h * 0.86f, w, h * 0.70f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            val midHill = Path().apply {
                moveTo(0f, h * 0.84f)
                quadraticTo(w * 0.30f, h * 0.73f, w * 0.60f, h * 0.83f)
                quadraticTo(w * 0.84f, h * 0.90f, w, h * 0.79f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            val frontHill = Path().apply {
                moveTo(0f, h * 0.90f)
                quadraticTo(w * 0.34f, h * 0.81f, w * 0.68f, h * 0.90f)
                quadraticTo(w * 0.88f, h * 0.95f, w, h * 0.87f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }

            val sunRayOffsets = List(12) { i ->
                val angle = (i * 30.0) * PI / 180.0
                val c = cos(angle).toFloat()
                val s = sin(angle).toFloat()
                Offset(sunCenter.x + 54f * c, sunCenter.y + 54f * s) to
                    Offset(sunCenter.x + 74f * c, sunCenter.y + 74f * s)
            }

            val flowers = listOf(
                Triple(w * 0.09f, h * 0.93f, Color(0xFFFFB3C6)),
                Triple(w * 0.22f, h * 0.90f, Color(0xFFFFE066)),
                Triple(w * 0.36f, h * 0.94f, Color(0xFFFFFDF8)),
                Triple(w * 0.64f, h * 0.94f, Color(0xFFFFD6A5)),
                Triple(w * 0.78f, h * 0.92f, Color(0xFFFFB3C6)),
                Triple(w * 0.91f, h * 0.90f, Color(0xFFFFE066))
            )

            onDrawBehind {
                val cloudDriftSlow = cloudDriftSlowState.value
                val cloudDriftFast = cloudDriftFastState.value
                val sunSpin = sunSpinState.value
                val sparklePulse = sparklePulseState.value
                val treeSway = treeSwayState.value

                drawRect(brush = skyBrush)

                drawCircle(brush = sunGlowBrush, radius = 136f, center = sunCenter)
                rotate(degrees = sunSpin, pivot = sunCenter) {
                    sunRayOffsets.forEach { (start, end) ->
                        drawLine(
                            color = SunYellow.copy(alpha = 0.78f),
                            start = start,
                            end = end,
                            strokeWidth = 7f,
                            cap = StrokeCap.Round
                        )
                    }
                }
                drawClaySphere(sunCenter, 44f, SunYellow, lightOffset = Offset(-14f, -16f))

                drawStoryCloud(Offset(w * 0.15f + cloudDriftSlow, h * 0.14f), 1.15f)
                drawStoryCloud(Offset(w * 0.56f + cloudDriftFast, h * 0.10f), 0.85f)
                drawStoryCloud(Offset(w * 0.76f + cloudDriftSlow * 0.6f, h * 0.22f), 0.65f)

                drawPath(
                    path = mistyRidge,
                    color = Color(0xFFB7DEC6).copy(alpha = 0.46f)
                )
                drawRect(brush = groundVignette)

                val sparkleColor = Color(0xFFFFF8D6).copy(alpha = 0.72f * sparklePulse)
                val sparkleRadius = 5.2f * sparklePulse
                drawCircle(sparkleColor, sparkleRadius, Offset(w * 0.28f, h * 0.25f + cloudDriftFast * 0.3f))
                drawCircle(sparkleColor, sparkleRadius, Offset(w * 0.44f, h * 0.19f - cloudDriftSlow * 0.2f))
                drawCircle(sparkleColor, sparkleRadius, Offset(w * 0.68f, h * 0.30f + cloudDriftSlow * 0.25f))
                drawCircle(sparkleColor, sparkleRadius, Offset(w * 0.12f, h * 0.36f - cloudDriftFast * 0.2f))

                drawHillWithPaperDepth(farHill, HillFar, Color(0xFF9EC9A8))
                drawHillWithPaperDepth(midHill, HillBack, Color(0xFF7FB893))

                drawLollipopTree(Offset(w * 0.055f, h * 0.80f), 1.0f, treeSway, Color(0xFF76C296))
                drawLollipopTree(Offset(w * 0.945f, h * 0.78f), 1.08f, -treeSway, Color(0xFF6BB78C))

                drawHillWithPaperDepth(frontHill, HillFront, Color(0xFF5FA878))

                flowers.forEachIndexed { idx, (fx, fy, petal) ->
                    drawStorybookWildflower(
                        center = Offset(fx, fy),
                        petalColor = petal,
                        scale = if (idx % 2 == 0) 1.0f else 0.86f
                    )
                }
            }
        }
    )
}

private fun DrawScope.drawStorybookWildflower(
    center: Offset,
    petalColor: Color,
    scale: Float
) {
    // 两侧嫩绿小草叶
    drawOval(
        color = Color(0xFF4C9A67),
        topLeft = Offset(center.x - 11f * scale, center.y + 1f * scale),
        size = Size(9f * scale, 5f * scale)
    )
    drawOval(
        color = Color(0xFF4C9A67),
        topLeft = Offset(center.x + 2f * scale, center.y + 1f * scale),
        size = Size(9f * scale, 5f * scale)
    )
    // 五瓣立体花朵 + 暖金花蕊
    val ringR = 5.4f * scale
    val petalR = 4.6f * scale
    for (i in 0 until 5) {
        val a = (i * 72.0 - 18.0) * PI / 180.0
        val px = center.x + (ringR * cos(a)).toFloat()
        val py = center.y + (ringR * sin(a)).toFloat()
        drawCircle(color = petalColor, radius = petalR, center = Offset(px, py))
    }
    drawCircle(color = SunYellow, radius = 4.2f * scale, center = center)
    drawCircle(
        color = Color.White.copy(alpha = 0.55f),
        radius = 1.5f * scale,
        center = center + Offset(-1.2f * scale, -1.2f * scale)
    )
}

private fun DrawScope.drawStoryCloud(center: Offset, scale: Float) {
    drawPictureBookGroundShadow(center.x, center.y + 28f * scale, 72f * scale, 16f * scale, alpha = 0.1f)
    drawPictureBookCloudPuff(center, scale)
}

private fun DrawScope.drawLollipopTree(base: Offset, scale: Float, sway: Float, foliage: Color) {
    val trunkDark = Color(0xFF8B6342)
    val trunkLight = Color(0xFFC89A6A)
    drawRoundRect(
        brush = Brush.linearGradient(
            listOf(trunkLight, trunkDark),
            start = Offset(base.x - 4f, base.y),
            end = Offset(base.x + 4f, base.y)
        ),
        topLeft = Offset(base.x - 5f * scale, base.y - 48f * scale),
        size = Size(10f * scale, 50f * scale),
        cornerRadius = CornerRadius(5f * scale, 5f * scale)
    )
    val crownCenter = Offset(base.x + sway, base.y - 58f * scale)
    drawClaySphere(crownCenter + Offset(-10f * scale, 4f), 22f * scale, foliage)
    drawClaySphere(crownCenter + Offset(12f * scale, 6f), 20f * scale, lerp(foliage, Color(0xFF4A9A72), 0.15f))
    drawClaySphere(crownCenter + Offset(0f, -10f * scale), 24f * scale, lerp(foliage, Color.White, 0.12f))
}

private val FocusRingWarmWhite = Color(0xFFFFFDF8)
private val FocusShadowWarm = Color(0xFF2B2118)

/**
 * 立体绘本积木质感卡片：
 * - 聚焦时采用高辨识度「暖琥珀金外环 + 内嵌暖白纸感高光边」双层光晕，在 3 米外客厅电视浅色背景下一眼可辨；
 * - 使用 graphicsLayer 硬件加速缩放与上浮，避免焦点切换触发布局重排；
 * - 仅在真正聚焦且设备支持时开启细腻呼吸高光，未聚焦卡片零持续动画开销；
 * - 内置遥控器 OK/Enter/Space 确认防抖，兼容 Android TV 5.0–15 各类固件；
 * - 位于 [com.example.tvgame.voice.VoiceChoiceGroup] 内时自动按从左到右登记为语音选项。
 */
@Composable
fun ToyFocusCard(
    modifier: Modifier = Modifier,
    baseColor: Color = CreamCard,
    depthColor: Color = CreamBorder,
    cornerRadius: Dp = 32.dp,
    focusedScale: Float = 1.09f,
    selectedRingColor: Color? = null,
    focusBorderColor: Color = FocusRingGold,
    focusShadowColor: Color = FocusShadowWarm,
    voiceAliases: List<String> = emptyList(),
    onFocusStateChanged: (Boolean) -> Unit = {},
    onFocused: () -> Unit = {},
    onSelected: () -> Unit,
    content: @Composable BoxScope.(isFocused: Boolean) -> Unit
) {
    val perf = LocalTvPerformanceProfile.current
    val isDpadActive = rememberIsDpadNavigationActive()
    val density = LocalDensity.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    var rawFocused by remember { mutableStateOf(false) }
    val isFocused = rawFocused && isDpadActive
    val isHighlighted = isFocused || isPressed
    var lastSelectMs by remember { mutableLongStateOf(0L) }

    val triggerSelect: () -> Unit = {
        val now = System.currentTimeMillis()
        if (now - lastSelectMs >= SELECT_DEBOUNCE_MS) {
            lastSelectMs = now
            onSelected()
        }
    }
    val selectRef = rememberUpdatedState(triggerSelect)
    val voiceRegistrar = LocalVoiceChoiceRegistrar.current
    val voiceSlot = remember(voiceRegistrar) {
        VoiceChoiceSlot(aliases = voiceAliases, select = { selectRef.value.invoke() })
    }
    voiceSlot.aliases = voiceAliases
    voiceSlot.select = { selectRef.value.invoke() }
    DisposableEffect(voiceRegistrar, voiceSlot) {
        if (voiceRegistrar == null) {
            return@DisposableEffect onDispose { }
        }
        voiceRegistrar.register(voiceSlot)
        onDispose { voiceRegistrar.unregister(voiceSlot) }
    }

    val targetScale = when {
        isPressed -> 0.96f
        isFocused -> focusedScale
        else -> 1.0f
    }
    val scaleState = animateFloatAsState(
        targetValue = targetScale,
        animationSpec = if (perf.isLowPowerDevice || isPressed) {
            tween(durationMillis = if (isPressed) 75 else 120, easing = FastOutSlowInEasing)
        } else {
            spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        },
        label = "toy_card_scale"
    )
    val targetLiftPx = when {
        isPressed -> with(density) { 2.dp.toPx() }
        isFocused -> with(density) { (-6).dp.toPx() }
        else -> 0f
    }
    val liftPxState = animateFloatAsState(
        targetValue = targetLiftPx,
        animationSpec = if (perf.isLowPowerDevice || isPressed) {
            tween(durationMillis = if (isPressed) 75 else 120, easing = FastOutSlowInEasing)
        } else {
            spring(dampingRatio = Spring.DampingRatioMediumBouncy)
        },
        label = "toy_card_lift"
    )

    // 仅在卡片处于聚焦态且高配模式时运行细腻呼吸高光，且将状态读取下沉到绘制阶段，零 60fps 重组
    val haloAlphaState: State<Float>? = if (isFocused && perf.enableFocusPulse) {
        val pulseTransition = rememberInfiniteTransition(label = "focus_halo_pulse")
        pulseTransition.animateFloat(
            initialValue = 0.80f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(tween(920, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "halo_alpha"
        )
    } else {
        null
    }

    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val innerRimRadius = remember(cornerRadius) { (cornerRadius - 4.dp).coerceAtLeast(8.dp) }
    val innerRimShape = remember(innerRimRadius) { RoundedCornerShape(innerRimRadius) }

    Box(
        modifier = modifier
            .zIndex(if (isHighlighted) 1f else 0f)
            .graphicsLayer {
                val s = scaleState.value
                scaleX = s
                scaleY = s
                translationY = liftPxState.value
                this.shape = shape
                clip = true
            }
            .onFocusChanged { state ->
                val newlyFocused = state.isFocused && !rawFocused
                if (rawFocused != state.isFocused) {
                    rawFocused = state.isFocused
                    onFocusStateChanged(state.isFocused && isDpadActive)
                }
                if (newlyFocused && isDpadActive) onFocused()
            }
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.type == KeyEventType.KeyUp &&
                    (keyEvent.key == Key.DirectionCenter ||
                        keyEvent.key == Key.Enter ||
                        keyEvent.key == Key.NumPadEnter ||
                        keyEvent.key == Key.Spacebar)
                ) {
                    triggerSelect()
                    true
                } else {
                    false
                }
            }
            .focusable()
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) { triggerSelect() }
    ) {
        // 积木 3D 底部厚度（小高度胶囊自动收窄底座厚度，防止挤压文字垂直居中空间）
        val depthOffset = if (cornerRadius <= 18.dp) 4.dp else 7.dp
        val activeBaseDepth = if (isHighlighted) {
            lerp(depthColor, FocusRingGold, 0.55f)
        } else {
            depthColor
        }
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(top = depthOffset)
                .clip(shape)
                .background(activeBaseDepth)
        )

        val faceShadowElevation = when {
            isPressed -> 2.dp
            !perf.enableRichShadows -> if (isFocused) 6.dp else 2.dp
            isFocused -> 13.dp
            else -> 4.dp
        }

        // 卡片本体与双层绘本高光焦点框
        val resolvedBorderColor = when {
            isHighlighted -> (selectedRingColor ?: focusBorderColor)
            selectedRingColor != null -> selectedRingColor
            else -> depthColor.copy(alpha = 0.50f)
        }
        val borderWidthDp = if (isHighlighted) 4.5.dp else if (selectedRingColor != null) 4.dp else 1.5.dp
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(bottom = depthOffset)
                .shadow(
                    elevation = faceShadowElevation,
                    shape = shape,
                    clip = true,
                    ambientColor = if (isHighlighted) focusShadowColor.copy(alpha = 0.55f) else Color.Black.copy(alpha = 0.35f),
                    spotColor = if (isHighlighted) focusShadowColor.copy(alpha = 0.45f) else Color.Black.copy(alpha = 0.28f)
                )
                .clip(shape)
                .background(baseColor)
                .drawWithContent {
                    drawContent()
                    val strokePx = borderWidthDp.toPx()
                    val halfStroke = strokePx / 2f
                    val radiusPx = (cornerRadius.toPx() - halfStroke).coerceAtLeast(0f)
                    val borderAlpha = if (isFocused) (haloAlphaState?.value ?: 0.96f) else 1f
                    drawRoundRect(
                        color = resolvedBorderColor.copy(alpha = resolvedBorderColor.alpha * borderAlpha),
                        topLeft = Offset(halfStroke, halfStroke),
                        size = Size(size.width - strokePx, size.height - strokePx),
                        cornerRadius = CornerRadius(radiusPx, radiusPx),
                        style = Stroke(width = strokePx)
                    )
                }
        ) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .let { mod ->
                        if (isHighlighted) {
                            mod
                                .padding(3.5.dp)
                                .border(1.8.dp, FocusRingWarmWhite.copy(alpha = 0.90f), innerRimShape)
                        } else {
                            mod
                        }
                    }
                    .clip(shape)
                    .drawWithCache {
                        val radiusPx = cornerRadius.toPx()
                        onDrawBehind {
                            drawPaperSheenStrip(
                                cornerRadius = radiusPx,
                                alpha = if (isHighlighted) 0.38f else 0.24f
                            )
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                content(isHighlighted)
            }
        }
    }
}

/**
 * TV 遥控器专用立体绘本操作按钮：
 * 聚焦时采用暖金+柔白双层高光框与轻盈弹性上浮。
 */
@Composable
fun ToyActionButton(
    text: String,
    containerColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onFocused: () -> Unit = {},
    contentColor: Color = Color.White,
    fontSize: TextUnit = 20.sp,
    cornerRadius: Dp = 26.dp
) {
    val depthColor = remember(containerColor) {
        lerp(containerColor, Color(0xFF1A120E), 0.30f)
    }
    ToyFocusCard(
        modifier = modifier,
        baseColor = containerColor,
        depthColor = depthColor,
        cornerRadius = cornerRadius,
        focusedScale = 1.08f,
        focusBorderColor = FocusRingGold,
        focusShadowColor = FocusShadowWarm,
        onFocused = onFocused,
        onSelected = onClick
    ) { isFocused ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(if (isFocused) Color.White.copy(alpha = 0.14f) else Color.Transparent)
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            StorybookSymbolText(
                text = text,
                fontSize = fontSize,
                fontWeight = FontWeight.ExtraBold,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun FloatingJoyBox(
    active: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val enableAmbient = LocalTvPerformanceProfile.current.enableAmbientAnimations
    val bobDpState: State<Float>? = if (active && enableAmbient) {
        val infinite = rememberInfiniteTransition(label = "joy_bob")
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = -6f,
            animationSpec = infiniteRepeatable(tween(700, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "bob_y"
        )
    } else {
        null
    }

    Box(
        modifier = modifier.graphicsLayer {
            translationY = if (bobDpState != null) bobDpState.value.dp.toPx() else 0f
        },
        contentAlignment = Alignment.Center,
        content = content
    )
}

@Composable
fun RotatingSunburst(
    color: Color = FocusRingBright,
    modifier: Modifier = Modifier
) {
    val enableAmbient = LocalTvPerformanceProfile.current.enableAmbientAnimations
    val angleState: State<Float> = if (enableAmbient) {
        val infinite = rememberInfiniteTransition(label = "sunburst")
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(14000, easing = LinearEasing), RepeatMode.Restart),
            label = "burst_angle"
        )
    } else {
        remember { mutableStateOf(0f) }
    }

    Box(
        modifier = modifier.drawWithCache {
            val c = Offset(size.width / 2f, size.height / 2f)
            val r = size.minDimension / 2f
            val raysPath = Path().apply {
                for (i in 0 until 10) {
                    val a1 = (i * 36.0) * PI / 180.0
                    val a2 = (i * 36.0 + 16.0) * PI / 180.0
                    moveTo(c.x, c.y)
                    lineTo(c.x + (r * cos(a1)).toFloat(), c.y + (r * sin(a1)).toFloat())
                    lineTo(c.x + (r * cos(a2)).toFloat(), c.y + (r * sin(a2)).toFloat())
                    close()
                }
            }
            val rayColor = color.copy(alpha = 0.38f)
            onDrawBehind {
                rotate(angleState.value, pivot = c) {
                    drawPath(raysPath, color = rayColor)
                }
            }
        }
    )
}

@Composable
fun TouchBackPillButton(
    accentColor: Color = FocusRingGold,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val perf = LocalTvPerformanceProfile.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    var lastTapMs by remember { mutableLongStateOf(0L) }
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.93f else 1f,
        animationSpec = tween(80),
        label = "touch_back_scale"
    )

    Surface(
        color = if (isPressed) Color(0xFFFFF2D6) else CreamCard,
        shape = CircleShape,
        shadowElevation = if (isPressed || !perf.enableRichShadows) 1.dp else 4.dp,
        modifier = modifier
            .size(46.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) {
                val now = System.currentTimeMillis()
                if (now - lastTapMs >= SELECT_DEBOUNCE_MS) {
                    lastTapMs = now
                    onBack()
                }
            }
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .border(2.8.dp, accentColor.copy(alpha = 0.78f), CircleShape)
        ) {
            RemoteKeyGlyphIcon(
                glyph = RemoteKeyGlyph.RETURN,
                tint = TextWarmDark,
                modifier = Modifier.size(21.dp)
            )
        }
    }
}

@Composable
fun KidsLevelTopBar(
    islandTitle: String,
    accentColor: Color,
    earnedStars: Int,
    totalStars: Int,
    centerContent: (@Composable () -> Unit)? = null
) {
    val perf = LocalTvPerformanceProfile.current
    val formFactor = LocalDeviceFormFactor.current
    val backDispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f, fill = false)
        ) {
            if (formFactor.isTouchDevice && backDispatcher != null) {
                TouchBackPillButton(
                    accentColor = accentColor,
                    onBack = { backDispatcher.onBackPressed() }
                )
            }
            Surface(
                color = CreamCard,
                shape = RoundedCornerShape(28.dp),
                shadowElevation = if (perf.enableRichShadows) 5.dp else 1.dp
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .border(3.dp, accentColor.copy(alpha = 0.65f), RoundedCornerShape(28.dp))
                        .padding(horizontal = 20.dp, vertical = 9.dp)
                ) {
                    Canvas(modifier = Modifier.size(16.dp)) {
                        drawClaySphere(
                            center = Offset(size.width * 0.5f, size.height * 0.5f),
                            radius = size.minDimension * 0.48f,
                            baseColor = accentColor
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = islandTitle,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = TextWarmDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (centerContent != null) {
            Spacer(modifier = Modifier.width(12.dp))
            centerContent()
        }

        Spacer(modifier = Modifier.width(12.dp))
        LevelStarBadge(
            earnedStars = earnedStars,
            totalStars = totalStars,
            lowPower = perf.isLowPowerDevice
        )
    }
}

/**
 * Star counter that stays inside the top bar.
 * 1–6 gold dots sit cleanly on a single row; 7–10 split into 2 balanced centered rows; >10 collapse to ★ n.
 */
@Composable
fun LevelStarBadge(
    earnedStars: Int,
    totalStars: Int,
    lowPower: Boolean,
    modifier: Modifier = Modifier
) {
    val total = totalStars.coerceAtLeast(0)
    val earned = earnedStars.coerceIn(0, total)
    Surface(
        color = CreamCard.copy(alpha = 0.94f),
        shape = RoundedCornerShape(28.dp),
        shadowElevation = if (lowPower) 1.dp else 4.dp,
        modifier = modifier
    ) {
        if (total == 0 || total > 10) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .border(2.dp, CreamBorder, RoundedCornerShape(28.dp))
                    .padding(horizontal = 18.dp, vertical = 10.dp)
            ) {
                StorybookStarGlyph(
                    tint = StarGold,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "$earned",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = StarGold
                )
            }
        } else {
            val dot = if (total <= 5) 32.dp else 28.dp
            val gap = if (total <= 5) 7.dp else 6.dp
            val perRow = if (total <= 6) total else (total + 1) / 2
            Column(
                verticalArrangement = Arrangement.spacedBy(gap),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .border(2.dp, CreamBorder, RoundedCornerShape(28.dp))
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                for (rowStart in 0 until total step perRow) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(gap),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (idx in rowStart until minOf(rowStart + perRow, total)) {
                            StarDot(filled = idx < earned, size = dot, lowPower = lowPower)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StarDot(filled: Boolean, size: Dp, lowPower: Boolean) {
    val scale by animateFloatAsState(
        targetValue = if (filled) 1.12f else 1f,
        animationSpec = if (lowPower) tween(150) else spring(dampingRatio = Spring.DampingRatioLowBouncy),
        label = "star_pop"
    )
    Box(
        modifier = Modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(if (filled) StarGold else StarEmpty)
            .let { mod ->
                if (filled) mod.border(1.5.dp, Color.White.copy(alpha = 0.85f), CircleShape) else mod
            },
        contentAlignment = Alignment.Center
    ) {
        StorybookStarGlyph(
            tint = if (filled) Color.White else Color(0xFFB5AA98),
            modifier = Modifier.size(size * 0.56f)
        )
    }
}

@Composable
fun MascotPromptBubble(
    title: String,
    subtitle: String? = null,
    accentColor: Color,
    leadingContent: (@Composable () -> Unit)? = null
) {
    val perf = LocalTvPerformanceProfile.current
    val formFactor = LocalDeviceFormFactor.current
    val customReplay = LocalPromptReplayAction.current
    val audioManager = LocalKidsAudioManager.current
    val canReplayOnTap = customReplay != null || audioManager != null
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && formFactor.isTouchDevice) 0.97f else 1f,
        animationSpec = tween(75),
        label = "bubble_press"
    )
    val hasSubtitle = !subtitle.isNullOrBlank()
    Surface(
        shape = RoundedCornerShape(36.dp),
        color = CreamCard,
        shadowElevation = if (perf.enableRichShadows) 8.dp else 2.dp,
        modifier = Modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .let { mod ->
                if (canReplayOnTap) {
                    mod.clickable(
                        interactionSource = interactionSource,
                        indication = null
                    ) {
                        if (customReplay != null) {
                            customReplay()
                        } else {
                            audioManager?.replayLastSpoken()
                        }
                    }
                } else {
                    mod
                }
            }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .border(4.dp, accentColor.copy(alpha = 0.85f), RoundedCornerShape(36.dp))
                .padding(horizontal = 24.dp, vertical = if (hasSubtitle) 12.dp else 10.dp)
        ) {
            if (leadingContent != null) {
                leadingContent()
            } else {
                LittleBearAvatar(modifier = Modifier.size(56.dp))
            }

            Column(
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.weight(1f, fill = false)
            ) {
                StorybookSymbolText(
                    text = title,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = TextWarmDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(3.dp))
                    StorybookSymbolText(
                        text = subtitle,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextWarmMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (formFactor.isTouchDevice && canReplayOnTap) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.14f))
                        .border(1.5.dp, accentColor.copy(alpha = 0.42f), CircleShape)
                ) {
                    StorybookSpeakerWaveIcon(
                        tint = Color(0xFFE07A3C),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

/**
 * 3D 黏土绘本向导小熊头像（立体圆耳 + 奶油吻部 + 立体光泽鼻头 + 森林绿针织围巾）
 */
@Composable
fun LittleBearAvatar(modifier: Modifier = Modifier, cheer: Boolean = false) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val furLight = Color(0xFFE5AE75)
        val furDark = Color(0xFFB87642)
        val earInner = Color(0xFFFFD8BE)
        val muzzle = Color(0xFFFFF3E4)
        val cheek = Color(0xFFFF9EBB)
        val scarf = Color(0xFF5FB356)
        val scarfDeep = Color(0xFF3F8738)

        drawPictureBookGroundShadow(w * 0.50f, h * 0.92f, w * 0.58f, h * 0.09f, alpha = 0.16f)

        // 3D 立体双耳与暖粉内耳窝
        val leftEar = Offset(w * 0.23f, h * 0.24f)
        val rightEar = Offset(w * 0.77f, h * 0.24f)
        drawClaySphere(leftEar, w * 0.17f, furDark)
        drawClaySphere(leftEar + Offset(w * 0.01f, h * 0.01f), w * 0.092f, earInner)
        drawClaySphere(rightEar, w * 0.17f, furDark)
        drawClaySphere(rightEar + Offset(-w * 0.01f, h * 0.01f), w * 0.092f, earInner)

        // 下方立体森林绿小围巾
        drawClayOval(
            topLeft = Offset(w * 0.23f, h * 0.74f),
            ovalSize = Size(w * 0.54f, h * 0.17f),
            baseColor = scarf,
            highlightAlpha = 0.28f
        )
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(scarf, scarfDeep)),
            topLeft = Offset(w * 0.57f, h * 0.77f),
            size = Size(w * 0.12f, h * 0.16f),
            cornerRadius = CornerRadius(w * 0.05f, w * 0.05f)
        )

        // 3D 黏土圆脑袋
        drawClaySphere(Offset(w * 0.50f, h * 0.54f), w * 0.37f, furLight)

        // 立体奶油吻部
        drawClayOval(
            topLeft = Offset(w * 0.33f, h * 0.54f),
            ovalSize = Size(w * 0.34f, h * 0.23f),
            baseColor = muzzle,
            highlightAlpha = 0.35f
        )

        // 灵动双眼与左上高光点
        val eyeY = if (cheer) h * 0.46f else h * 0.48f
        if (cheer) {
            val smileEyeStroke = (w * 0.042f).coerceAtLeast(1.6f)
            drawArc(
                color = OutlineWarm,
                startAngle = 195f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(w * 0.30f, eyeY - h * 0.04f),
                size = Size(w * 0.14f, h * 0.10f),
                style = Stroke(width = smileEyeStroke, cap = StrokeCap.Round)
            )
            drawArc(
                color = OutlineWarm,
                startAngle = 195f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(w * 0.56f, eyeY - h * 0.04f),
                size = Size(w * 0.14f, h * 0.10f),
                style = Stroke(width = smileEyeStroke, cap = StrokeCap.Round)
            )
        } else {
            val eyeR = w * 0.048f
            drawCircle(OutlineWarm, radius = eyeR, center = Offset(w * 0.37f, eyeY))
            drawCircle(OutlineWarm, radius = eyeR, center = Offset(w * 0.63f, eyeY))
            drawCircle(Color.White, radius = w * 0.019f, center = Offset(w * 0.354f, eyeY - h * 0.015f))
            drawCircle(Color.White, radius = w * 0.019f, center = Offset(w * 0.614f, eyeY - h * 0.015f))
        }

        // 粉嫩腮红
        drawCircle(cheek.copy(alpha = 0.74f), radius = w * 0.068f, center = Offset(w * 0.26f, h * 0.58f))
        drawCircle(cheek.copy(alpha = 0.74f), radius = w * 0.068f, center = Offset(w * 0.74f, h * 0.58f))

        // 3D 光泽小鼻头 + 甜美微笑
        drawClayOval(
            topLeft = Offset(w * 0.44f, h * 0.55f),
            ovalSize = Size(w * 0.12f, h * 0.08f),
            baseColor = OutlineWarm,
            highlightAlpha = 0.45f
        )
        if (cheer) {
            drawArc(
                color = Color(0xFFD96B52),
                startAngle = 0f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(w * 0.42f, h * 0.61f),
                size = Size(w * 0.16f, h * 0.11f)
            )
        } else {
            drawArc(
                color = OutlineWarm,
                startAngle = 16f,
                sweepAngle = 148f,
                useCenter = false,
                topLeft = Offset(w * 0.41f, h * 0.62f),
                size = Size(w * 0.18f, h * 0.10f),
                style = Stroke(width = (w * 0.036f).coerceAtLeast(1.8f), cap = StrokeCap.Round)
            )
        }
    }
}

/**
 * 绘本风暖色立体小喇叭声波矢量图标（彻底替代生硬冰冷的系统蓝色 🔊 Emoji）
 */
@Composable
fun StorybookSpeakerWaveIcon(
    tint: Color = Color(0xFFE07A3C),
    waveAlpha: Float = 1f,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val coneLit = lerp(tint, Color.White, 0.28f)
        val coneDark = lerp(tint, Color(0xFF3E2212), 0.24f)

        // 喇叭底座与扩音锥
        val speakerPath = Path().apply {
            moveTo(w * 0.10f, h * 0.37f)
            lineTo(w * 0.28f, h * 0.37f)
            lineTo(w * 0.52f, h * 0.17f)
            lineTo(w * 0.52f, h * 0.83f)
            lineTo(w * 0.28f, h * 0.63f)
            lineTo(w * 0.10f, h * 0.63f)
            close()
        }
        drawPath(
            path = speakerPath,
            brush = Brush.verticalGradient(listOf(coneLit, tint, coneDark))
        )

        // 两道圆润声波弧线
        val stroke1 = (w * 0.088f).coerceAtLeast(1.4f)
        drawArc(
            color = tint.copy(alpha = (0.95f * waveAlpha).coerceIn(0.25f, 1f)),
            startAngle = -42f,
            sweepAngle = 84f,
            useCenter = false,
            topLeft = Offset(w * 0.38f, h * 0.26f),
            size = Size(w * 0.34f, h * 0.48f),
            style = Stroke(width = stroke1, cap = StrokeCap.Round)
        )
        drawArc(
            color = tint.copy(alpha = (0.72f * waveAlpha).coerceIn(0.15f, 1f)),
            startAngle = -46f,
            sweepAngle = 92f,
            useCenter = false,
            topLeft = Offset(w * 0.46f, h * 0.14f),
            size = Size(w * 0.46f, h * 0.72f),
            style = Stroke(width = stroke1 * 0.92f, cap = StrokeCap.Round)
        )
    }
}

enum class TeachStageStep {
    WATCH,
    FOLLOW,
    QUIZ
}

/**
 * 适合不识字低龄幼儿的「看 → 跟 → 测」三阶纯图标绘本进度条：
 * 去除幼儿看不懂的文字标签，直接用放大版矢量眼睛 / 引导箭头 / 星星图标传递阶段。
 */
@Composable
fun TeachStageStrip(
    current: TeachStageStep,
    watchLabel: String = "",
    followLabel: String = "",
    quizLabel: String = "",
    accentColor: Color,
    showWatchStep: Boolean = true
) {
    val steps = buildList {
        if (showWatchStep) add(TeachStageStep.WATCH to watchLabel)
        add(TeachStageStep.FOLLOW to followLabel)
        add(TeachStageStep.QUIZ to quizLabel)
    }
    Surface(
        color = CreamCard.copy(alpha = 0.95f),
        shape = RoundedCornerShape(24.dp),
        shadowElevation = 2.dp
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .border(2.dp, CreamBorder, RoundedCornerShape(24.dp))
                .padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            steps.forEachIndexed { idx, (step, label) ->
                val isActive = step == current
                val isDone = step.ordinal < current.ordinal
                val pillBg = when {
                    isActive -> accentColor
                    isDone -> accentColor.copy(alpha = 0.20f)
                    else -> Color.Transparent
                }
                val fgColor = when {
                    isActive -> Color.White
                    isDone -> accentColor
                    else -> TextWarmMuted.copy(alpha = 0.52f)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(pillBg)
                        .padding(horizontal = 11.dp, vertical = 5.dp)
                ) {
                    TeachStageVectorIcon(
                        step = step,
                        tint = fgColor,
                        modifier = Modifier.size(19.dp)
                    )
                    if (label.isNotBlank()) {
                        Text(
                            text = label,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = fgColor,
                            maxLines = 1
                        )
                    }
                }
                if (idx < steps.lastIndex) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(TextWarmMuted.copy(alpha = 0.35f))
                    )
                }
            }
        }
    }
}

@Composable
private fun TeachStageVectorIcon(
    step: TeachStageStep,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        when (step) {
            TeachStageStep.WATCH -> {
                drawOval(
                    color = tint,
                    topLeft = Offset(w * 0.08f, h * 0.22f),
                    size = Size(w * 0.84f, h * 0.56f),
                    style = Stroke(width = 2.6f)
                )
                drawCircle(
                    color = tint,
                    radius = w * 0.18f,
                    center = Offset(w * 0.5f, h * 0.5f)
                )
            }
            TeachStageStep.FOLLOW -> {
                val arrow = Path().apply {
                    moveTo(w * 0.5f, h * 0.86f)
                    lineTo(w * 0.16f, h * 0.36f)
                    lineTo(w * 0.84f, h * 0.36f)
                    close()
                }
                drawPath(arrow, color = tint)
                drawCircle(color = tint, radius = w * 0.13f, center = Offset(w * 0.5f, h * 0.17f))
            }
            TeachStageStep.QUIZ -> {
                val star = Path().apply {
                    val cx = w * 0.5f
                    val cy = h * 0.5f
                    val outer = w * 0.46f
                    val inner = w * 0.20f
                    for (i in 0 until 10) {
                        val r = if (i % 2 == 0) outer else inner
                        val a = (-90.0 + i * 36.0) * PI / 180.0
                        val x = cx + (r * cos(a)).toFloat()
                        val y = cy + (r * sin(a)).toFloat()
                        if (i == 0) moveTo(x, y) else lineTo(x, y)
                    }
                    close()
                }
                drawPath(star, color = tint)
            }
        }
    }
}

enum class GuidedPointerMode {
    NONE,
    SOFT_DOT,
    FULL_BOUNCE,
    CELEBRATE
}

/**
 * 纯图形防遮挡卡片顶部指引（零文字）：
 * - 拥有独立 zIndex(3f) 高于聚焦放大的 ToyFocusCard (zIndex=1f)，彻底杜绝被放大卡片遮挡
 * - 当下方卡片聚焦放大时自动同步向上抬升 -15dp，始终清爽悬浮在卡片上沿之外
 */
@Composable
fun GuidedCardPointer(
    mode: GuidedPointerMode,
    accentColor: Color,
    isCardFocused: Boolean,
    modifier: Modifier = Modifier
) {
    val perf = LocalTvPerformanceProfile.current
    val density = LocalDensity.current

    val focusLiftPx by animateFloatAsState(
        targetValue = with(density) { (if (isCardFocused) (-15).dp else (-3).dp).toPx() },
        animationSpec = if (perf.isLowPowerDevice) {
            tween(120, easing = FastOutSlowInEasing)
        } else {
            spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)
        },
        label = "pointer_focus_lift"
    )

    val bouncePx = if (mode == GuidedPointerMode.FULL_BOUNCE && perf.enableAmbientAnimations) {
        val infinite = rememberInfiniteTransition(label = "pointer_bounce")
        val yDp by infinite.animateFloat(
            initialValue = 0f,
            targetValue = -7f,
            animationSpec = infiniteRepeatable(tween(480, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "pointer_y"
        )
        with(density) { yDp.dp.toPx() }
    } else {
        0f
    }

    Box(
        modifier = modifier
            .height(36.dp)
            .zIndex(3f),
        contentAlignment = Alignment.BottomCenter
    ) {
        when (mode) {
            GuidedPointerMode.NONE -> Unit
            GuidedPointerMode.FULL_BOUNCE -> {
                Canvas(
                    modifier = Modifier
                        .size(width = 36.dp, height = 30.dp)
                        .graphicsLayer { translationY = focusLiftPx + bouncePx }
                ) {
                    val w = size.width
                    val h = size.height
                    val tri = Path().apply {
                        moveTo(w * 0.50f, h * 0.88f)
                        lineTo(w * 0.14f, h * 0.20f)
                        lineTo(w * 0.86f, h * 0.20f)
                        close()
                    }
                    drawPath(
                        path = tri,
                        color = Color(0xFFFFFDF8),
                        style = Stroke(width = 9f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    drawPath(path = tri, color = accentColor)
                    drawPath(
                        path = tri,
                        color = accentColor,
                        style = Stroke(width = 3.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.65f),
                        radius = w * 0.08f,
                        center = Offset(w * 0.40f, h * 0.34f)
                    )
                }
            }
            GuidedPointerMode.SOFT_DOT -> {
                Canvas(
                    modifier = Modifier
                        .size(22.dp)
                        .graphicsLayer { translationY = focusLiftPx }
                ) {
                    val c = Offset(size.width / 2f, size.height / 2f)
                    val r = size.minDimension * 0.36f
                    drawCircle(color = Color(0xFFFFFDF8), radius = r + 3.5f, center = c)
                    drawCircle(color = accentColor, radius = r, center = c)
                }
            }
            GuidedPointerMode.CELEBRATE -> {
                Canvas(
                    modifier = Modifier
                        .size(32.dp)
                        .graphicsLayer { translationY = focusLiftPx }
                ) {
                    val cx = size.width * 0.5f
                    val cy = size.height * 0.5f
                    val outer = size.minDimension * 0.44f
                    val inner = size.minDimension * 0.20f
                    val star = Path().apply {
                        for (i in 0 until 10) {
                            val r = if (i % 2 == 0) outer else inner
                            val a = (-90.0 + i * 36.0) * PI / 180.0
                            val x = cx + (r * cos(a)).toFloat()
                            val y = cy + (r * sin(a)).toFloat()
                            if (i == 0) moveTo(x, y) else lineTo(x, y)
                        }
                        close()
                    }
                    drawPath(
                        path = star,
                        color = Color(0xFFFFFDF8),
                        style = Stroke(width = 7f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    drawPath(path = star, color = StarGold)
                }
            }
        }
    }
}

private val KeycapPrefixes = listOf(
    "◀ ▶ ▲ ▼",
    "▲ ▼ ◀ ▶",
    "● OK ▶",
    "◀ ▶",
    "▲ ▼",
    "▲▼",
    "● OK",
    "OK",
    "●",
    "▲",
    "▼",
    "◀",
    "▶",
    "↩"
)

/**
 * 绘本键帽式底部遥控器操作提示栏：
 * - 全部按键符号（`▲`、`▼`、`◀`、`▶`、`● OK`、`↩`、`↻`）统一使用自绘几何居中 Canvas 矢量图标渲染在等高键帽胶囊内，
 *   彻底杜绝不同 Android TV 固件符号字体基线下沉、`↩` 底部被裁断或图标与文字不在同一水平中线的问题；
 * - 自动将系统蓝色 `🔊` Emoji 替换为绘本暖色矢量小喇叭 [StorybookSpeakerWaveIcon]，整体色调温暖统一。
 */
@Composable
fun RemoteGuideBar(hints: List<String>) {
    val isDpadActive = rememberIsDpadNavigationActive()
    val normalizedHints = remember(hints) {
        hints
            .flatMap { raw -> raw.split("·") }
            .map { it.trim() }
            .filter { it.isNotEmpty() }
    }
    if (normalizedHints.isEmpty()) return

    if (!isDpadActive) {
        TouchActionGuideBar(normalizedHints = normalizedHints)
        return
    }

    Surface(
        color = CreamCard.copy(alpha = 0.94f),
        shape = RoundedCornerShape(24.dp),
        shadowElevation = 2.dp
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .border(1.8.dp, CreamBorder, RoundedCornerShape(24.dp))
                .padding(horizontal = 16.dp, vertical = 5.dp)
        ) {
            normalizedHints.forEachIndexed { idx, hint ->
                RemoteKeycapHintItem(rawHint = hint)
                if (idx < normalizedHints.lastIndex) {
                    Box(
                        modifier = Modifier
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(CreamBorder)
                    )
                }
            }
        }
    }
}

/**
 * 手机与平板触屏模式下的底部轻量可点击操作胶囊（自动隐藏电视遥控器方向键提示，提供一键「重听语音」与「返回」触控热区）。
 */
@Composable
private fun TouchActionGuideBar(normalizedHints: List<String>) {
    val customReplay = LocalPromptReplayAction.current
    val audioManager = LocalKidsAudioManager.current
    val backDispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher

    val hasBackHint = remember(normalizedHints) {
        normalizedHints.any { it.contains("↩") }
    }
    val canReplay = customReplay != null || audioManager != null
    val canGoBack = hasBackHint && backDispatcher != null

    if (!canReplay && !canGoBack) {
        Spacer(modifier = Modifier.height(8.dp))
        return
    }

    Surface(
        color = CreamCard.copy(alpha = 0.94f),
        shape = RoundedCornerShape(24.dp),
        shadowElevation = 2.dp
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .border(1.8.dp, CreamBorder, RoundedCornerShape(24.dp))
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            if (canReplay) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .height(28.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFFF6EFE2))
                        .border(1.2.dp, Color(0xFFE0D1B8), RoundedCornerShape(14.dp))
                        .clickable {
                            if (customReplay != null) {
                                customReplay()
                            } else {
                                audioManager?.replayLastSpoken()
                            }
                        }
                        .padding(horizontal = 12.dp)
                ) {
                    StorybookSpeakerWaveIcon(
                        tint = Color(0xFFE07A3C),
                        modifier = Modifier.size(16.dp)
                    )
                    RemoteKeyGlyphIcon(
                        glyph = RemoteKeyGlyph.REPLAY,
                        tint = TextWarmDark,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }

            if (canReplay && canGoBack) {
                Box(
                    modifier = Modifier
                        .size(4.dp)
                        .clip(CircleShape)
                        .background(CreamBorder)
                )
            }

            if (canGoBack) {
                var lastTapMs by remember { mutableLongStateOf(0L) }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .height(28.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFFF6EFE2))
                        .border(1.2.dp, Color(0xFFE0D1B8), RoundedCornerShape(14.dp))
                        .clickable {
                            val now = System.currentTimeMillis()
                            if (now - lastTapMs >= SELECT_DEBOUNCE_MS) {
                                lastTapMs = now
                                backDispatcher?.onBackPressed()
                            }
                        }
                        .padding(horizontal = 12.dp)
                ) {
                    RemoteKeyGlyphIcon(
                        glyph = RemoteKeyGlyph.RETURN,
                        tint = TextWarmDark,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun RemoteKeycapHintItem(rawHint: String) {
    val hasSpeaker = rawHint.contains("🔊")
    val hasReplay = rawHint.contains("↻")
    val cleaned = rawHint
        .replace("\uFE0F", "")
        .replace("\uFE0E", "")
        .replace("🔊", "")
        .replace("↻", "")
        .replace(Regex("\\s+"), " ")
        .trim()
    val matchedKey = KeycapPrefixes.firstOrNull { prefix ->
        cleaned == prefix || cleaned.startsWith("$prefix ")
    }
    val keyLabel = matchedKey.orEmpty()
    val descLabel = if (matchedKey != null) {
        cleaned.removePrefix(matchedKey).trim()
    } else {
        cleaned
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (keyLabel.isNotEmpty()) {
            RemoteKeycapPill(keyLabel = keyLabel)
        }
        if (hasSpeaker) {
            StorybookSpeakerWaveIcon(
                tint = Color(0xFFE07A3C),
                modifier = Modifier.size(16.dp)
            )
        }
        if (hasReplay) {
            RemoteKeyGlyphIcon(
                glyph = RemoteKeyGlyph.REPLAY,
                tint = TextWarmDark,
                modifier = Modifier.size(14.dp)
            )
        }
        if (descLabel.isNotEmpty()) {
            StorybookSymbolText(
                text = descLabel,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                color = TextWarmMuted,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun RemoteKeycapPill(keyLabel: String) {
    val tokens = remember(keyLabel) {
        if (keyLabel == "▲▼") listOf("▲", "▼") else keyLabel.split(" ").filter { it.isNotEmpty() }
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
        modifier = Modifier
            .height(24.dp)
            .defaultMinSize(minWidth = 28.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFFF3E9D7))
            .border(1.2.dp, Color(0xFFD8C8AF), RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp)
    ) {
        tokens.forEach { token ->
            when (token) {
                "▲" -> RemoteKeyGlyphIcon(RemoteKeyGlyph.UP, TextWarmDark, Modifier.size(10.5.dp))
                "▼" -> RemoteKeyGlyphIcon(RemoteKeyGlyph.DOWN, TextWarmDark, Modifier.size(10.5.dp))
                "◀" -> RemoteKeyGlyphIcon(RemoteKeyGlyph.LEFT, TextWarmDark, Modifier.size(10.5.dp))
                "▶" -> RemoteKeyGlyphIcon(RemoteKeyGlyph.RIGHT, TextWarmDark, Modifier.size(10.5.dp))
                "●" -> RemoteKeyGlyphIcon(RemoteKeyGlyph.DOT, TextWarmDark, Modifier.size(7.dp))
                "↩" -> RemoteKeyGlyphIcon(RemoteKeyGlyph.RETURN, TextWarmDark, Modifier.size(13.5.dp))
                else -> Text(
                    text = token,
                    style = TvCenteredSingleLineStyle.copy(
                        fontSize = 12.5.sp,
                        lineHeight = 13.sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = TextWarmDark,
                    maxLines = 1
                )
            }
        }
    }
}
