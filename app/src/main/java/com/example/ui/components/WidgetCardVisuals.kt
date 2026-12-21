package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.PresetPhoto
import com.example.data.WidgetThemeStyle
import com.example.ui.theme.DotMatrixBgBottom
import com.example.ui.theme.DotMatrixBgTop
import com.example.ui.theme.DotMatrixBorder
import com.example.ui.theme.DotMatrixEmpty
import com.example.ui.theme.DotMatrixFilled
import com.example.ui.theme.DotMatrixInk
import com.example.ui.theme.DotMatrixMuted
import com.example.ui.theme.DotMatrixTrack
import com.example.ui.theme.FlipAccent
import com.example.ui.theme.FlipBgBottom
import com.example.ui.theme.FlipBgTop
import com.example.ui.theme.FlipHinge
import com.example.ui.theme.FlipInk
import com.example.ui.theme.FlipMuted
import com.example.ui.theme.FlipTileBottom
import com.example.ui.theme.FlipTileTop
import com.example.ui.theme.FlipTrack
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassBottom
import com.example.ui.theme.GlassFill
import com.example.ui.theme.GlassInk
import com.example.ui.theme.GlassMuted
import com.example.ui.theme.GlassTop
import com.example.ui.theme.GlassTrack
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MidnightBorder
import com.example.ui.theme.MidnightBottom
import com.example.ui.theme.MidnightFill
import com.example.ui.theme.MidnightInk
import com.example.ui.theme.MidnightMuted
import com.example.ui.theme.MidnightTop
import com.example.ui.theme.MidnightTrack
import com.example.ui.theme.PastelBorder
import com.example.ui.theme.PastelBottom
import com.example.ui.theme.PastelFill
import com.example.ui.theme.PastelInk
import com.example.ui.theme.PastelMid
import com.example.ui.theme.PastelMuted
import com.example.ui.theme.PastelTop
import com.example.ui.theme.PastelTrack
import com.example.ui.theme.SunsetBottom
import com.example.ui.theme.SunsetFill
import com.example.ui.theme.SunsetInk
import com.example.ui.theme.SunsetMid
import com.example.ui.theme.SunsetMuted
import com.example.ui.theme.SunsetTop
import com.example.ui.theme.SunsetTrack
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

data class WidgetPalette(
    val gradientColors: List<Color>,
    val borderColor: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val badgeBg: Color,
    val progressTrack: Color,
    val progressFill: Color,
    val isDark: Boolean
)

fun WidgetThemeStyle.palette(hasPhoto: Boolean = false): WidgetPalette {
    val base = when (this) {
        WidgetThemeStyle.MINIMAL_WHITE_GLASS -> WidgetPalette(
            gradientColors = listOf(GlassTop, GlassBottom),
            borderColor = GlassBorder,
            primaryText = GlassInk,
            secondaryText = GlassMuted,
            badgeBg = Color(0x0D18191D),
            progressTrack = GlassTrack,
            progressFill = GlassFill,
            isDark = false
        )
        WidgetThemeStyle.MIDNIGHT_DARK -> WidgetPalette(
            gradientColors = listOf(MidnightTop, MidnightBottom),
            borderColor = MidnightBorder,
            primaryText = MidnightInk,
            secondaryText = MidnightMuted,
            badgeBg = Color(0x1FFFFFFF),
            progressTrack = MidnightTrack,
            progressFill = MidnightFill,
            isDark = true
        )
        WidgetThemeStyle.WARM_SUNSET -> WidgetPalette(
            gradientColors = listOf(SunsetTop, SunsetMid, SunsetBottom),
            borderColor = Color(0x38FFFFFF),
            primaryText = SunsetInk,
            secondaryText = SunsetMuted,
            badgeBg = Color(0x2EFFFFFF),
            progressTrack = SunsetTrack,
            progressFill = SunsetFill,
            isDark = true
        )
        WidgetThemeStyle.RETRO_FLIP_CLOCK -> WidgetPalette(
            gradientColors = listOf(FlipBgTop, FlipBgBottom),
            borderColor = Color(0xFF38383C),
            primaryText = FlipInk,
            secondaryText = FlipMuted,
            badgeBg = Color(0x24FFFFFF),
            progressTrack = FlipTrack,
            progressFill = FlipAccent,
            isDark = true
        )
        WidgetThemeStyle.SOFT_PASTEL -> WidgetPalette(
            gradientColors = listOf(PastelTop, PastelMid, PastelBottom),
            borderColor = PastelBorder,
            primaryText = PastelInk,
            secondaryText = PastelMuted,
            badgeBg = Color(0x14212A27),
            progressTrack = PastelTrack,
            progressFill = PastelFill,
            isDark = false
        )
        WidgetThemeStyle.DOT_MATRIX -> WidgetPalette(
            gradientColors = listOf(DotMatrixBgTop, DotMatrixBgBottom),
            borderColor = DotMatrixBorder,
            primaryText = DotMatrixInk,
            secondaryText = DotMatrixMuted,
            badgeBg = Color(0x1EFFFFFF),
            progressTrack = DotMatrixTrack,
            progressFill = DotMatrixFilled,
            isDark = true
        )
    }

    return if (hasPhoto) {
        base.copy(
            borderColor = Color(0x33FFFFFF),
            primaryText = Color.White,
            secondaryText = Color(0xE8FFFFFF),
            badgeBg = Color(0x33FFFFFF),
            progressTrack = Color(0x47FFFFFF),
            progressFill = Color.White,
            isDark = true
        )
    } else {
        base
    }
}

@Composable
fun CountdownBackgroundLayer(
    theme: WidgetThemeStyle,
    photoPath: String?,
    overlayAlpha: Float,
    modifier: Modifier = Modifier
) {
    val palette = remember(theme, photoPath) { theme.palette(hasPhoto = !photoPath.isNullOrBlank()) }
    val preset = remember(photoPath) { PresetPhoto.fromPath(photoPath) }

    Box(modifier = modifier) {
        if (!photoPath.isNullOrBlank()) {
            if (preset != null) {
                Image(
                    painter = painterResource(id = preset.drawableRes),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(File(photoPath))
                        .crossfade(true)
                        .build(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = overlayAlpha.coerceIn(0f, 0.85f)))
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.linearGradient(colors = palette.gradientColors))
            )
            if (theme == WidgetThemeStyle.SOFT_PASTEL) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        color = Color(0x40FFFFFF),
                        radius = size.minDimension * 0.6f,
                        center = Offset(size.width * 0.85f, size.height * 0.15f)
                    )
                }
            }
        }
    }
}

@Composable
fun DotMatrixGrid(
    progress: Float,
    columns: Int,
    rows: Int,
    filledColor: Color = DotMatrixFilled,
    emptyColor: Color = DotMatrixEmpty,
    modifier: Modifier = Modifier
) {
    val total = columns * rows
    val filledCount = (progress.coerceIn(0f, 1f) * total).roundToInt()

    Canvas(modifier = modifier) {
        val gapX = if (columns > 1) size.width / (columns * 1.48f) else 0f
        val gapY = if (rows > 1) size.height / (rows * 1.48f) else 0f
        val cellW = (size.width - gapX * (columns - 1)) / columns
        val cellH = (size.height - gapY * (rows - 1)) / rows
        val radius = (minOf(cellW, cellH) / 2f).coerceAtLeast(1.5f)
        val stepX = cellW + gapX
        val stepY = cellH + gapY
        val startX = (size.width - (columns * cellW + (columns - 1) * gapX)) / 2f + cellW / 2f
        val startY = (size.height - (rows * cellH + (rows - 1) * gapY)) / 2f + cellH / 2f

        for (r in 0 until rows) {
            for (c in 0 until columns) {
                val index = r * columns + c
                val isFilled = index < filledCount
                drawCircle(
                    color = if (isFilled) filledColor else emptyColor,
                    radius = if (isFilled) radius else radius * 0.88f,
                    center = Offset(startX + c * stepX, startY + r * stepY)
                )
            }
        }
    }
}

@Composable
fun ProgressRing(
    progress: Float,
    trackColor: Color,
    fillColor: Color,
    strokeWidth: Dp = 4.dp,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit = {}
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "ring_progress"
    )
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = strokeWidth.toPx()
            val inset = stroke / 2f
            val arcSize = Size(size.width - stroke, size.height - stroke)
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
            drawArc(
                color = fillColor,
                startAngle = -90f,
                sweepAngle = 360f * animatedProgress,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
        content()
    }
}

@Composable
fun FlipDigitDisplay(
    valueText: String,
    tileWidth: Dp = 36.dp,
    tileHeight: Dp = 48.dp,
    fontSizeSp: Float = 26f,
    modifier: Modifier = Modifier
) {
    val chars = remember(valueText) {
        val cleaned = valueText.take(6)
        if (cleaned.length == 1) "0$cleaned" else cleaned
    }
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        chars.forEach { ch ->
            if (ch == ' ' || ch == ',') {
                Box(
                    modifier = Modifier.padding(horizontal = 1.dp),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Text(
                        text = ch.toString(),
                        color = FlipMuted,
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Bold,
                        fontSize = (fontSizeSp * 0.72f).sp
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(width = if (ch.isLetter()) tileWidth * 0.78f else tileWidth, height = tileHeight)
                        .clip(MaterialTheme.shapes.extraSmall)
                        .background(Brush.verticalGradient(listOf(FlipTileTop, FlipTileBottom)))
                        .border(0.8.dp, Color(0xFF47474C), MaterialTheme.shapes.extraSmall),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = ch.toString(),
                        color = FlipInk,
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Bold,
                        fontSize = fontSizeSp.sp,
                        letterSpacing = (-0.5).sp
                    )
                    // Center flip hinge line
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(width = tileWidth, height = 1.6.dp)
                            .background(FlipHinge)
                    )
                }
            }
        }
    }
}

@Composable
fun SharedAvatarCluster(
    friendNames: List<String>,
    avatarSize: Dp = 24.dp,
    textColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    borderColor: Color = MaterialTheme.colorScheme.surface,
    modifier: Modifier = Modifier
) {
    if (friendNames.isEmpty()) return
    val shown = friendNames.take(3)
    val paletteColors = listOf(
        Color(0xFFD96945),
        Color(0xFF3E665D),
        Color(0xFF566B8A),
        Color(0xFFB5823B)
    )
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(modifier = Modifier.padding(end = ((shown.size - 1) * 8).dp)) {
            shown.forEachIndexed { index, name ->
                val initial = name.firstOrNull()?.uppercaseChar()?.toString() ?: "F"
                Box(
                    modifier = Modifier
                        .offset(x = (index * 15).dp)
                        .size(avatarSize)
                        .clip(CircleShape)
                        .background(paletteColors[index % paletteColors.size])
                        .border(1.5.dp, borderColor, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = initial,
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        val label = if (friendNames.size == 1) {
            "Shared with 1 friend"
        } else {
            "Shared with ${friendNames.size} friends"
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = textColor,
            maxLines = 1
        )
    }
}

private data class ConfettiParticle(
    val xFraction: Float,
    val speed: Float,
    val size: Float,
    val color: Color,
    val angleOffset: Float,
    val drift: Float,
    val isCircle: Boolean
)

@Composable
fun ConfettiOverlay(
    triggerCount: Int,
    modifier: Modifier = Modifier
) {
    if (triggerCount <= 0) return
    val progress = remember(triggerCount) { Animatable(0f) }
    val particles = remember(triggerCount) {
        val rng = Random(triggerCount * 31 + 7)
        val colors = listOf(
            Color(0xFFE86A4A),
            Color(0xFFF3B562),
            Color(0xFF4F9D8B),
            Color(0xFF6B8DD6),
            Color(0xFFF2789F),
            Color(0xFFF7F5EF)
        )
        List(72) {
            ConfettiParticle(
                xFraction = rng.nextFloat(),
                speed = 0.65f + rng.nextFloat() * 0.85f,
                size = 7f + rng.nextFloat() * 10f,
                color = colors[rng.nextInt(colors.size)],
                angleOffset = rng.nextFloat() * 360f,
                drift = (rng.nextFloat() - 0.5f) * 140f,
                isCircle = rng.nextBoolean()
            )
        }
    }

    LaunchedEffect(triggerCount) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 2200, easing = LinearEasing)
        )
    }

    val p = progress.value
    if (p < 0.99f) {
        Canvas(modifier = modifier.fillMaxSize()) {
            particles.forEach { pt ->
                val y = (-40f) + (size.height + 120f) * p * pt.speed
                val x = pt.xFraction * size.width + sin(p * PI.toFloat() * 4f + pt.angleOffset) * 28f + pt.drift * p
                val alpha = ((1f - p) * 1.4f).coerceIn(0f, 1f)
                val rotation = pt.angleOffset + p * 540f
                rotate(degrees = rotation, pivot = Offset(x, y)) {
                    if (pt.isCircle) {
                        drawCircle(
                            color = pt.color.copy(alpha = alpha),
                            radius = pt.size / 2f,
                            center = Offset(x, y)
                        )
                    } else {
                        drawRoundRect(
                            color = pt.color.copy(alpha = alpha),
                            topLeft = Offset(x - pt.size / 2f, y - pt.size * 0.3f),
                            size = Size(pt.size, pt.size * 0.58f),
                            cornerRadius = CornerRadius(2f, 2f)
                        )
                    }
                }
            }
        }
    }
}
