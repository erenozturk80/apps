package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.SkyMood
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class RainDrop(
    val xSeed: Float,
    val yOffset: Float,
    val speed: Float,
    val length: Float,
    val strokeWidth: Float,
    val alpha: Float
)

private data class SnowFlake(
    val xSeed: Float,
    val yOffset: Float,
    val speed: Float,
    val radius: Float,
    val swayAmp: Float,
    val swayFreq: Float,
    val phase: Float,
    val alpha: Float
)

private data class CloudPuff(
    val yFraction: Float,
    val xOffset: Float,
    val widthFraction: Float,
    val heightFraction: Float,
    val speed: Float,
    val alpha: Float
)

private data class StarSpec(
    val xFraction: Float,
    val yFraction: Float,
    val radius: Float,
    val twinkleFreq: Float,
    val phase: Float,
    val baseAlpha: Float
)

private data class LightMote(
    val xSeed: Float,
    val yOffset: Float,
    val speed: Float,
    val radius: Float,
    val swayAmp: Float,
    val phase: Float,
    val alpha: Float
)

private data class MistBand(
    val yFraction: Float,
    val heightFraction: Float,
    val speed: Float,
    val phase: Float,
    val alpha: Float
)

/**
 * Pure draw-phase animated sky overlay driven by display vsync (60Hz).
 * Never triggers Compose recomposition per frame.
 */
@Composable
fun LiveWeatherBackdropEffect(
    mood: SkyMood,
    modifier: Modifier = Modifier
) {
    val timeSec = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        val startNanos = withFrameNanos { it }
        while (true) {
            withFrameNanos { frameNanos ->
                timeSec.floatValue = (frameNanos - startNanos) / 1_000_000_000f
            }
        }
    }

    val rainDrops = remember {
        val rng = Random(42)
        List(58) { idx ->
            val depth = rng.nextFloat() // 0 = far, 1 = near
            RainDrop(
                xSeed = rng.nextFloat(),
                yOffset = rng.nextFloat(),
                speed = 0.55f + depth * 0.72f + (idx % 3) * 0.04f,
                length = 18f + depth * 30f,
                strokeWidth = 1.4f + depth * 1.9f,
                alpha = 0.18f + depth * 0.34f
            )
        }
    }

    val snowFlakes = remember {
        val rng = Random(88)
        List(44) {
            val depth = rng.nextFloat()
            SnowFlake(
                xSeed = rng.nextFloat(),
                yOffset = rng.nextFloat(),
                speed = 0.06f + depth * 0.11f,
                radius = 2.4f + depth * 4.4f,
                swayAmp = 14f + depth * 26f,
                swayFreq = 0.7f + rng.nextFloat() * 0.9f,
                phase = rng.nextFloat() * (2f * PI.toFloat()),
                alpha = 0.32f + depth * 0.50f
            )
        }
    }

    val clouds = remember {
        listOf(
            CloudPuff(yFraction = 0.05f, xOffset = 0.04f, widthFraction = 0.56f, heightFraction = 0.13f, speed = 0.014f, alpha = 0.62f),
            CloudPuff(yFraction = 0.15f, xOffset = 0.56f, widthFraction = 0.50f, heightFraction = 0.11f, speed = 0.019f, alpha = 0.54f),
            CloudPuff(yFraction = 0.24f, xOffset = 0.24f, widthFraction = 0.64f, heightFraction = 0.14f, speed = 0.011f, alpha = 0.44f),
            CloudPuff(yFraction = 0.33f, xOffset = 0.78f, widthFraction = 0.46f, heightFraction = 0.10f, speed = 0.023f, alpha = 0.38f),
            CloudPuff(yFraction = 0.09f, xOffset = 0.40f, widthFraction = 0.44f, heightFraction = 0.09f, speed = 0.026f, alpha = 0.50f)
        )
    }

    val stars = remember {
        val rng = Random(7)
        List(28) {
            StarSpec(
                xFraction = rng.nextFloat(),
                yFraction = 0.02f + rng.nextFloat() * 0.42f,
                radius = 1.4f + rng.nextFloat() * 2.3f,
                twinkleFreq = 0.9f + rng.nextFloat() * 1.8f,
                phase = rng.nextFloat() * (2f * PI.toFloat()),
                baseAlpha = 0.35f + rng.nextFloat() * 0.50f
            )
        }
    }

    val motes = remember {
        val rng = Random(19)
        List(18) {
            LightMote(
                xSeed = rng.nextFloat(),
                yOffset = rng.nextFloat(),
                speed = 0.025f + rng.nextFloat() * 0.04f,
                radius = 2f + rng.nextFloat() * 4.5f,
                swayAmp = 12f + rng.nextFloat() * 18f,
                phase = rng.nextFloat() * (2f * PI.toFloat()),
                alpha = 0.12f + rng.nextFloat() * 0.20f
            )
        }
    }

    val mistBands = remember {
        listOf(
            MistBand(yFraction = 0.08f, heightFraction = 0.18f, speed = 0.22f, phase = 0f, alpha = 0.22f),
            MistBand(yFraction = 0.20f, heightFraction = 0.22f, speed = 0.16f, phase = 1.9f, alpha = 0.18f),
            MistBand(yFraction = 0.34f, heightFraction = 0.20f, speed = 0.26f, phase = 3.5f, alpha = 0.14f),
            MistBand(yFraction = 0.46f, heightFraction = 0.18f, speed = 0.19f, phase = 5.0f, alpha = 0.10f)
        )
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val t = timeSec.floatValue
        when (mood) {
            SkyMood.RAIN -> {
                drawDriftingClouds(clouds, t, Color(0xFF94A3B8), alphaScale = 0.92f)
                drawRain(rainDrops, count = 42, t = t, tint = Color(0xFFD6EEFF), slant = 0.22f)
            }
            SkyMood.STORM -> {
                drawDriftingClouds(clouds, t * 1.45f, Color(0xFF475569), alphaScale = 1.05f)
                drawRain(rainDrops, count = 58, t = t * 1.25f, tint = Color(0xFFE0F2FE), slant = 0.30f)
                drawLightningFlash(t)
            }
            SkyMood.CLOUDY -> {
                drawDriftingClouds(clouds, t * 1.15f, Color(0xFFCBD5E1), alphaScale = 1.0f)
            }
            SkyMood.PARTLY_CLOUDY -> {
                drawSunGlow(t, center = Offset(size.width * 0.80f, size.height * 0.12f), scale = 0.88f)
                drawDriftingClouds(clouds.take(3), t * 0.95f, Color(0xFFE2E8F0), alphaScale = 0.92f)
            }
            SkyMood.CLEAR_DAY -> {
                drawSunGlow(t, center = Offset(size.width * 0.78f, size.height * 0.12f), scale = 1.08f)
                drawLightMotes(motes, t)
            }
            SkyMood.CLEAR_NIGHT -> {
                drawMoonAura(t, center = Offset(size.width * 0.80f, size.height * 0.13f))
                drawStars(stars, t)
            }
            SkyMood.SNOW -> {
                drawDriftingClouds(clouds.take(3), t * 0.7f, Color(0xFFE2E8F0), alphaScale = 0.7f)
                drawSnow(snowFlakes, t)
            }
            SkyMood.FOG -> {
                drawMistBands(mistBands, t)
            }
        }
    }
}

/**
 * Animated hero weather icon right above the large degree readout with condition-matched motion.
 */
@Composable
fun LiveHeroWeatherBadge(
    mood: SkyMood,
    @DrawableRes iconRes: Int,
    contentDescription: String,
    iconSize: Dp = 76.dp,
    modifier: Modifier = Modifier
) {
    val timeSec = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        val startNanos = withFrameNanos { it }
        while (true) {
            withFrameNanos { frameNanos ->
                timeSec.floatValue = (frameNanos - startNanos) / 1_000_000_000f
            }
        }
    }

    val badgeSize = iconSize + 36.dp
    Box(
        modifier = modifier.size(badgeSize),
        contentAlignment = Alignment.Center
    ) {
        // Animated atmospheric halo / micro-precipitation behind & below the icon
        Canvas(modifier = Modifier.fillMaxSize()) {
            val t = timeSec.floatValue
            val center = Offset(size.width / 2f, size.height / 2f)
            val baseRadius = size.minDimension * 0.46f

            when (mood) {
                SkyMood.CLEAR_DAY -> {
                    val pulse = 1f + sin(t * 1.4f) * 0.06f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0x99FFD54F), Color(0x55FFB300), Color.Transparent),
                            center = center,
                            radius = baseRadius * 1.14f * pulse
                        ),
                        center = center,
                        radius = baseRadius * 1.14f * pulse
                    )
                    // Distinct matte rotating sunbeams
                    rotate(degrees = (t * 10f) % 360f, pivot = center) {
                        val rayCount = 10
                        for (i in 0 until rayCount) {
                            val angle = i * (360f / rayCount) * (PI / 180f)
                            val start = Offset(
                                center.x + (cos(angle) * baseRadius * 0.54f).toFloat(),
                                center.y + (sin(angle) * baseRadius * 0.54f).toFloat()
                            )
                            val end = Offset(
                                center.x + (cos(angle) * baseRadius * 0.94f).toFloat(),
                                center.y + (sin(angle) * baseRadius * 0.94f).toFloat()
                            )
                            drawLine(
                                color = Color(0xAAFFE082),
                                start = start,
                                end = end,
                                strokeWidth = 4.2f,
                                cap = StrokeCap.Round
                            )
                        }
                    }
                }
                SkyMood.PARTLY_CLOUDY -> {
                    val pulse = 1f + sin(t * 1.1f) * 0.06f
                    val sunCenter = Offset(center.x + size.width * 0.12f, center.y - size.height * 0.09f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0x4DFFE082), Color.Transparent),
                            center = sunCenter,
                            radius = baseRadius * 0.95f * pulse
                        ),
                        center = sunCenter,
                        radius = baseRadius * 0.95f * pulse
                    )
                }
                SkyMood.CLEAR_NIGHT -> {
                    val pulse = 1f + sin(t * 0.9f) * 0.07f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0x44BFDBFE), Color(0x1893C5FD), Color.Transparent),
                            center = center,
                            radius = baseRadius * 1.08f * pulse
                        ),
                        center = center,
                        radius = baseRadius * 1.08f * pulse
                    )
                }
                SkyMood.RAIN, SkyMood.STORM -> {
                    val dropCount = if (mood == SkyMood.STORM) 6 else 4
                    val speed = if (mood == SkyMood.STORM) 2.0f else 1.45f
                    val tint = if (mood == SkyMood.STORM) Color(0xCCBAE6FD) else Color(0xAA93C5FD)
                    for (i in 0 until dropCount) {
                        val phase = (t * speed + i * (1f / dropCount)) % 1f
                        val xFrac = 0.28f + (i.toFloat() / (dropCount - 1).coerceAtLeast(1)) * 0.44f
                        val startX = size.width * xFrac - phase * 6f
                        val startY = size.height * (0.58f + phase * 0.34f)
                        val alpha = (1f - phase).coerceIn(0f, 1f) * 0.85f
                        drawLine(
                            color = tint.copy(alpha = alpha),
                            start = Offset(startX, startY),
                            end = Offset(startX - 4f, startY + 12f),
                            strokeWidth = 3f,
                            cap = StrokeCap.Round
                        )
                    }
                    if (mood == SkyMood.STORM) {
                        val cycle = t % 6.5f
                        if (cycle in 0.0f..0.14f || cycle in 0.22f..0.30f) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(Color(0x66FEF08A), Color.Transparent),
                                    center = center,
                                    radius = baseRadius * 1.1f
                                ),
                                center = center,
                                radius = baseRadius * 1.1f
                            )
                        }
                    }
                }
                SkyMood.SNOW -> {
                    for (i in 0 until 5) {
                        val phase = (t * 0.55f + i * 0.2f) % 1f
                        val baseX = size.width * (0.24f + i * 0.13f)
                        val sway = sin(t * 2.2f + i * 1.4f) * 6f
                        val y = size.height * (0.58f + phase * 0.36f)
                        val alpha = (1f - phase).coerceIn(0f, 1f) * 0.9f
                        drawCircle(
                            color = Color.White.copy(alpha = alpha),
                            radius = if (i % 2 == 0) 3.4f else 2.5f,
                            center = Offset(baseX + sway, y)
                        )
                    }
                }
                SkyMood.CLOUDY, SkyMood.FOG -> {
                    val shift = sin(t * 0.7f) * 8f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0x28FFFFFF), Color.Transparent),
                            center = Offset(center.x + shift, center.y),
                            radius = baseRadius * 0.95f
                        ),
                        center = Offset(center.x + shift, center.y),
                        radius = baseRadius * 0.95f
                    )
                }
            }
        }

        // Main weather icon with smooth lifelike transform in draw/graphicsLayer phase
        Image(
            painter = painterResource(id = iconRes),
            contentDescription = contentDescription,
            modifier = Modifier
                .size(iconSize)
                .graphicsLayer {
                    val t = timeSec.floatValue
                    when (mood) {
                        SkyMood.CLEAR_DAY -> {
                            translationY = sin(t * 1.3f) * 5f
                            rotationZ = sin(t * 0.6f) * 5f
                            val s = 1f + sin(t * 1.4f) * 0.035f
                            scaleX = s
                            scaleY = s
                        }
                        SkyMood.PARTLY_CLOUDY -> {
                            translationX = sin(t * 0.75f) * 7f
                            translationY = sin(t * 1.15f) * 4f
                        }
                        SkyMood.CLOUDY -> {
                            translationX = sin(t * 0.65f) * 10f
                            translationY = cos(t * 0.9f) * 3f
                        }
                        SkyMood.RAIN, SkyMood.STORM -> {
                            translationY = sin(t * 2.0f) * 3.5f - 6f
                            translationX = sin(t * 0.9f) * 4f
                        }
                        SkyMood.SNOW -> {
                            translationY = sin(t * 1.1f) * 4f - 5f
                            translationX = sin(t * 0.7f) * 6f
                        }
                        SkyMood.FOG -> {
                            translationX = sin(t * 0.55f) * 9f
                            alpha = 0.88f + sin(t * 0.8f) * 0.12f
                        }
                        SkyMood.CLEAR_NIGHT -> {
                            translationY = sin(t * 0.9f) * 5f
                            rotationZ = sin(t * 0.45f) * 3.5f
                        }
                    }
                }
        )
    }
}

private fun DrawScope.drawSunGlow(t: Float, center: Offset, scale: Float) {
    val maxR = size.width * 0.58f * scale
    val pulse = 1f + sin(t * 0.9f) * 0.045f

    // Distinct matte rotating sunbeams behind the solar disc
    rotate(degrees = (t * 4.5f) % 360f, pivot = center) {
        val beamCount = 8
        for (i in 0 until beamCount) {
            val angleDeg = i * (360f / beamCount)
            rotate(degrees = angleDeg, pivot = center) {
                val path = Path().apply {
                    moveTo(center.x, center.y)
                    lineTo(center.x - size.width * 0.040f * scale, center.y - maxR * 0.86f)
                    lineTo(center.x + size.width * 0.040f * scale, center.y - maxR * 0.86f)
                    close()
                }
                drawPath(
                    path = path,
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0x00FFE082), Color(0x36FFD54F)),
                        startY = center.y - maxR * 0.86f,
                        endY = center.y
                    )
                )
            }
        }
    }

    // Soft matte outer aura
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0x70FFE082),
                Color(0x42FFB74D),
                Color(0x18FFA726),
                Color.Transparent
            ),
            center = center,
            radius = maxR * 0.72f * pulse
        ),
        center = center,
        radius = maxR * 0.72f * pulse
    )

    // Defined matte outer halo ring
    val coreR = size.width * 0.115f * scale
    drawCircle(
        color = Color(0x55FFD54F),
        center = center,
        radius = coreR * 1.42f * pulse
    )

    // Solid matte warm golden sun disc (clearly visible, non-glossy)
    drawCircle(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color(0xEBFFE082),
                Color(0xE0FFCA28),
                Color(0xD6FFB300)
            ),
            startY = center.y - coreR,
            endY = center.y + coreR
        ),
        center = center,
        radius = coreR
    )
}

private fun DrawScope.drawLightMotes(motes: List<LightMote>, t: Float) {
    val activeHeight = size.height * 0.56f
    motes.forEach { mote ->
        val progress = (mote.yOffset + t * mote.speed) % 1f
        val y = activeHeight * (1f - progress)
        val x = size.width * mote.xSeed + sin(t * 0.8f + mote.phase) * mote.swayAmp
        val edgeFade = sin(progress * PI.toFloat()).coerceIn(0f, 1f)
        drawCircle(
            color = Color(0xFFFFF8DC).copy(alpha = mote.alpha * edgeFade),
            radius = mote.radius,
            center = Offset(x, y)
        )
    }
}

private fun DrawScope.drawDriftingClouds(
    clouds: List<CloudPuff>,
    t: Float,
    tint: Color,
    alphaScale: Float
) {
    val span = size.width * 1.9f
    val shadeTint = Color(
        red = (tint.red * 0.80f).coerceIn(0f, 1f),
        green = (tint.green * 0.82f).coerceIn(0f, 1f),
        blue = (tint.blue * 0.86f).coerceIn(0f, 1f),
        alpha = 1f
    )
    clouds.forEach { puff ->
        val w = size.width * puff.widthFraction
        val h = size.height * puff.heightFraction
        val rawX = ((puff.xOffset + t * puff.speed) % 1f) * span - w * 0.9f
        val y = size.height * puff.yFraction
        val effAlpha = (puff.alpha * alphaScale).coerceIn(0f, 0.72f)
        val matteBrush = Brush.verticalGradient(
            colors = listOf(
                tint.copy(alpha = effAlpha),
                shadeTint.copy(alpha = (effAlpha * 0.92f).coerceIn(0f, 0.68f))
            ),
            startY = y - h * 0.28f,
            endY = y + h
        )

        // Unified single-path matte cloud silhouette (no overlapping seam darkening)
        val cloudPath = Path().apply {
            addOval(androidx.compose.ui.geometry.Rect(Offset(rawX, y + h * 0.08f), Size(w, h * 0.82f)))
            addOval(androidx.compose.ui.geometry.Rect(Offset(rawX + w * 0.12f, y - h * 0.22f), Size(w * 0.44f, h * 0.90f)))
            addOval(androidx.compose.ui.geometry.Rect(Offset(rawX + w * 0.44f, y - h * 0.14f), Size(w * 0.42f, h * 0.84f)))
        }
        drawPath(path = cloudPath, brush = matteBrush)
    }
}

private fun DrawScope.drawRain(
    drops: List<RainDrop>,
    count: Int,
    t: Float,
    tint: Color,
    slant: Float
) {
    val activeHeight = size.height * 0.68f
    val limit = count.coerceAtMost(drops.size)
    for (i in 0 until limit) {
        val drop = drops[i]
        val progress = (drop.yOffset + t * drop.speed) % 1f
        val y = -drop.length + progress * (activeHeight + drop.length)
        val x = ((drop.xSeed + (1f - progress) * slant) % 1.15f) * size.width - size.width * 0.06f

        // Smooth fade out toward lower cards so text stays crisp
        val verticalFade = when {
            progress < 0.08f -> progress / 0.08f
            progress > 0.72f -> (1f - progress) / 0.28f
            else -> 1f
        }.coerceIn(0f, 1f)

        val dx = -drop.length * slant
        drawLine(
            color = tint.copy(alpha = drop.alpha * verticalFade),
            start = Offset(x, y),
            end = Offset(x + dx, y + drop.length),
            strokeWidth = drop.strokeWidth,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawLightningFlash(t: Float) {
    val cycle = t % 7.5f
    val intensity = when {
        cycle in 0.0f..0.10f -> 1f - (cycle / 0.10f)
        cycle in 0.18f..0.30f -> (1f - (cycle - 0.18f) / 0.12f) * 0.75f
        else -> 0f
    }
    if (intensity <= 0.01f) return

    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                Color(0xFFE0F2FE).copy(alpha = 0.22f * intensity),
                Color(0xFFBAE6FD).copy(alpha = 0.08f * intensity),
                Color.Transparent
            ),
            startY = 0f,
            endY = size.height * 0.55f
        )
    )

    // Subtle distant lightning bolt silhouette on the upper left
    val bx = size.width * 0.22f
    val bolt = Path().apply {
        moveTo(bx, size.height * 0.02f)
        lineTo(bx - 16f, size.height * 0.14f)
        lineTo(bx + 10f, size.height * 0.16f)
        lineTo(bx - 22f, size.height * 0.30f)
    }
    drawPath(
        path = bolt,
        color = Color(0xFFFEF9C3).copy(alpha = 0.65f * intensity),
        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3.5f, cap = StrokeCap.Round)
    )
}

private fun DrawScope.drawSnow(flakes: List<SnowFlake>, t: Float) {
    val activeHeight = size.height * 0.66f
    flakes.forEach { flake ->
        val progress = (flake.yOffset + t * flake.speed) % 1f
        val y = -flake.radius * 2f + progress * (activeHeight + flake.radius * 4f)
        val x = size.width * flake.xSeed + sin(t * flake.swayFreq + flake.phase) * flake.swayAmp
        val verticalFade = when {
            progress < 0.08f -> progress / 0.08f
            progress > 0.74f -> (1f - progress) / 0.26f
            else -> 1f
        }.coerceIn(0f, 1f)
        drawCircle(
            color = Color.White.copy(alpha = flake.alpha * verticalFade),
            radius = flake.radius,
            center = Offset(x, y)
        )
    }
}

private fun DrawScope.drawMoonAura(t: Float, center: Offset) {
    val pulse = 1f + sin(t * 0.75f) * 0.06f
    val glowR = size.width * 0.36f * pulse
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0x38DBEAFE), Color(0x1860A5FA), Color.Transparent),
            center = center,
            radius = glowR
        ),
        center = center,
        radius = glowR
    )
}

private fun DrawScope.drawStars(stars: List<StarSpec>, t: Float) {
    stars.forEach { star ->
        val twinkle = 0.45f + 0.55f * ((sin(t * star.twinkleFreq + star.phase) + 1f) / 2f)
        drawCircle(
            color = Color(0xFFF8FAFC).copy(alpha = star.baseAlpha * twinkle),
            radius = star.radius,
            center = Offset(size.width * star.xFraction, size.height * star.yFraction)
        )
    }
}

private fun DrawScope.drawMistBands(bands: List<MistBand>, t: Float) {
    bands.forEach { band ->
        val shift = sin(t * band.speed + band.phase) * size.width * 0.18f
        val top = size.height * band.yFraction
        val h = size.height * band.heightFraction
        drawOval(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    Color(0xFFE2E8F0).copy(alpha = band.alpha),
                    Color(0xFFCBD5E1).copy(alpha = band.alpha * 0.85f),
                    Color.Transparent
                ),
                startX = -size.width * 0.25f + shift,
                endX = size.width * 1.25f + shift
            ),
            topLeft = Offset(-size.width * 0.25f + shift, top),
            size = Size(size.width * 1.5f, h)
        )
    }
}
