package com.example.game.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.engine.CityWorld
import com.example.game.model.GameHudState
import com.example.game.model.MinimapEntityType
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.ViceCrimson
import com.example.ui.theme.ViceCyan
import com.example.ui.theme.ViceEmerald
import com.example.ui.theme.ViceGold
import com.example.ui.theme.ViceMagenta
import com.example.ui.theme.ViceObsidian
import com.example.ui.theme.ViceSurface
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

@Composable
fun ViceRadarMinimap(
    hud: GameHudState,
    contentDesc: String,
    modifier: Modifier = Modifier,
    sizeDp: Dp = 118.dp
) {
    val radarRange = 135f
    Box(
        modifier = modifier
            .size(sizeDp)
            .clip(CircleShape)
            .background(ViceObsidian.copy(alpha = 0.84f))
            .border(
                width = 2.dp,
                brush = Brush.linearGradient(listOf(ViceCyan, ViceMagenta)),
                shape = CircleShape
            )
            .semantics { contentDescription = contentDesc }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = size.minDimension / 2f
            val center = Offset(radius, radius)
            val scale = radius / radarRange

            fun toRadar(wx: Float, wz: Float): Offset {
                val dx = wx - hud.playerX
                val dz = wz - hud.playerZ
                // Rotate map around player heading so player always points UP on radar
                val cosH = cos(-hud.playerHeadingRad)
                val sinH = sin(-hud.playerHeadingRad)
                val rx = dx * cosH - dz * sinH
                val rz = dx * sinH + dz * cosH
                return Offset(center.x - rx * scale, center.y - rz * scale)
            }

            // Draw ocean water on radar
            val oceanCornerA = toRadar(CityWorld.OCEAN_START_X, -260f)
            val oceanCornerB = toRadar(CityWorld.OCEAN_START_X, 260f)
            val oceanNormal = Offset(oceanCornerB.y - oceanCornerA.y, -(oceanCornerB.x - oceanCornerA.x))
            val len = hypot(oceanNormal.x, oceanNormal.y).coerceAtLeast(1f)
            val nx = oceanNormal.x / len
            val ny = oceanNormal.y / len
            val waterPoly = Path().apply {
                moveTo(oceanCornerA.x, oceanCornerA.y)
                lineTo(oceanCornerB.x, oceanCornerB.y)
                lineTo(oceanCornerB.x + nx * radius * 3f, oceanCornerB.y + ny * radius * 3f)
                lineTo(oceanCornerA.x + nx * radius * 3f, oceanCornerA.y + ny * radius * 3f)
                close()
            }
            drawPath(waterPoly, color = Color(0xFF0A4A6E).copy(alpha = 0.6f))

            // Draw N-S and E-W avenue lines
            for (rx in CityWorld.xRoads) {
                val p0 = toRadar(rx, -260f)
                val p1 = toRadar(rx, 260f)
                drawLine(Color.White.copy(alpha = 0.22f), p0, p1, strokeWidth = 4f)
            }
            for (rz in CityWorld.zRoads) {
                val p0 = toRadar(-260f, rz)
                val p1 = toRadar(120f, rz)
                drawLine(Color.White.copy(alpha = 0.22f), p0, p1, strokeWidth = 4f)
            }

            // Radar rings
            drawCircle(ViceCyan.copy(alpha = 0.16f), radius * 0.5f, center, style = Stroke(1.5f))
            drawCircle(ViceCyan.copy(alpha = 0.12f), radius * 0.85f, center, style = Stroke(1.2f))

            // Draw entity blips
            for (blip in hud.minimapBlips) {
                val pos = toRadar(blip.x, blip.z)
                val d = hypot(pos.x - center.x, pos.y - center.y)
                if (blip.type == MinimapEntityType.MISSION_BEACON) {
                    val clamped = if (d > radius - 10f) {
                        Offset(
                            center.x + (pos.x - center.x) / d * (radius - 10f),
                            center.y + (pos.y - center.y) / d * (radius - 10f)
                        )
                    } else pos
                    drawCircle(ViceCyan.copy(alpha = 0.35f), 13f, clamped)
                    drawCircle(ViceGold, 6.5f, clamped)
                } else if (d < radius - 5f) {
                    when (blip.type) {
                        MinimapEntityType.TRAFFIC -> drawCircle(Color.White.copy(alpha = 0.55f), 3.2f, pos)
                        MinimapEntityType.PARKED_CAR -> drawCircle(ViceEmerald, 4.5f, pos)
                        MinimapEntityType.POLICE -> {
                            drawCircle(ViceCrimson, 5.5f, pos)
                            drawCircle(ViceCyan, 2.5f, pos)
                        }
                        else -> Unit
                    }
                }
            }

            // Player directional chevron at center
            val arrow = Path().apply {
                moveTo(center.x, center.y - 10f)
                lineTo(center.x + 7f, center.y + 8f)
                lineTo(center.x, center.y + 4f)
                lineTo(center.x - 7f, center.y + 8f)
                close()
            }
            drawPath(arrow, color = ViceMagenta)
        }
    }
}

@Composable
fun AnalogJoystick(
    contentDesc: String,
    onMove: (x: Float, y: Float) -> Unit,
    modifier: Modifier = Modifier,
    sizeDp: Dp = 132.dp
) {
    var knobOffset by remember { mutableStateOf(Offset.Zero) }
    var isActive by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .size(sizeDp)
            .clip(CircleShape)
            .background(ViceSurface.copy(alpha = 0.58f))
            .border(
                width = 2.dp,
                color = if (isActive) ViceCyan else ViceCyan.copy(alpha = 0.45f),
                shape = CircleShape
            )
            .testTag("analog_joystick")
            .semantics { contentDescription = contentDesc }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    isActive = true
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val maxRadius = (size.width / 2f) * 0.72f

                    fun updateFrom(pos: Offset) {
                        val dx = pos.x - center.x
                        val dy = pos.y - center.y
                        val dist = hypot(dx, dy)
                        val clamped = min(dist, maxRadius)
                        val nx = if (dist > 1f) (dx / dist) * (clamped / maxRadius) else 0f
                        val ny = if (dist > 1f) (dy / dist) * (clamped / maxRadius) else 0f
                        knobOffset = Offset(nx * maxRadius, ny * maxRadius)
                        onMove(nx.coerceIn(-1f, 1f), (-ny).coerceIn(-1f, 1f))
                    }

                    updateFrom(down.position)
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change == null || !change.pressed) {
                            break
                        }
                        change.consume()
                        updateFrom(change.position)
                    }
                    isActive = false
                    knobOffset = Offset.Zero
                    onMove(0f, 0f)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            drawCircle(
                color = ViceCyan.copy(alpha = 0.16f),
                radius = size.minDimension * 0.34f,
                center = c,
                style = Stroke(width = 2f)
            )
            val knobCenter = Offset(c.x + knobOffset.x, c.y + knobOffset.y)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(ViceMagenta, ViceSurface),
                    center = knobCenter,
                    radius = size.minDimension * 0.22f
                ),
                radius = size.minDimension * 0.21f,
                center = knobCenter
            )
            drawCircle(
                color = ViceCyan,
                radius = size.minDimension * 0.21f,
                center = knobCenter,
                style = Stroke(width = 3f)
            )
        }
    }
}

@Composable
fun TouchPedalButton(
    label: String,
    icon: ImageVector,
    accentColor: Color,
    contentDesc: String,
    testTagName: String,
    onPressedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    sizeDp: Dp = 68.dp
) {
    var pressed by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .size(sizeDp)
            .clip(RoundedCornerShape(20.dp))
            .background(
                if (pressed) accentColor.copy(alpha = 0.42f) else ViceSurface.copy(alpha = 0.72f)
            )
            .border(
                width = if (pressed) 2.5.dp else 1.5.dp,
                color = if (pressed) accentColor else accentColor.copy(alpha = 0.65f),
                shape = RoundedCornerShape(20.dp)
            )
            .testTag(testTagName)
            .semantics { contentDescription = contentDesc }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    onPressedChange(true)
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change == null || !change.pressed) break
                        change.consume()
                    }
                    pressed = false
                    onPressedChange(false)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (pressed) Color.White else accentColor,
                modifier = Modifier.size(24.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                color = Color.White
            )
        }
    }
}

@Composable
fun WantedStarsRow(
    stars: Int,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(ViceObsidian.copy(alpha = 0.72f))
            .border(
                1.dp,
                if (stars > 0) ViceCrimson else Color.White.copy(alpha = 0.16f),
                RoundedCornerShape(14.dp)
            )
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 1..5) {
            val active = i <= stars
            Icon(
                imageVector = if (active) Icons.Filled.Star else Icons.Outlined.StarOutline,
                contentDescription = null,
                tint = if (active) ViceGold else Color.White.copy(alpha = 0.28f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
fun SpeedometerCluster(
    speedKmh: Int,
    nitroLevel: Float,
    healthPercent: Float,
    isNitroActive: Boolean,
    speedUnit: String,
    nitroLabel: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(ViceObsidian.copy(alpha = 0.78f))
            .border(
                1.5.dp,
                if (isNitroActive) ViceCyan else ViceMagenta.copy(alpha = 0.55f),
                RoundedCornerShape(18.dp)
            )
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(modifier = Modifier.size(54.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = 6f
                    val arcSize = Size(size.width - stroke, size.height - stroke)
                    val tl = Offset(stroke / 2f, stroke / 2f)
                    drawArc(
                        color = Color.White.copy(alpha = 0.14f),
                        startAngle = 135f,
                        sweepAngle = 270f,
                        useCenter = false,
                        topLeft = tl,
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                    val speedSweep = (speedKmh / 280f).coerceIn(0f, 1f) * 270f
                    drawArc(
                        brush = Brush.sweepGradient(listOf(ViceCyan, ViceMagenta, ViceGold)),
                        startAngle = 135f,
                        sweepAngle = speedSweep,
                        useCenter = false,
                        topLeft = tl,
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = speedKmh.toString(),
                        fontFamily = OrbitronFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = Color.White
                    )
                    Text(
                        text = speedUnit,
                        fontFamily = OrbitronFontFamily,
                        fontSize = 7.sp,
                        color = ViceCyan
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "$nitroLabel ${(nitroLevel * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isNitroActive) ViceCyan else Color.White.copy(alpha = 0.85f)
                )
                Box(
                    modifier = Modifier
                        .size(width = 68.dp, height = 6.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.White.copy(alpha = 0.15f))
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = (68.dp * nitroLevel.coerceIn(0f, 1f)), height = 6.dp)
                            .background(Brush.horizontalGradient(listOf(ViceCyan, ViceMagenta)))
                    )
                }
                Box(
                    modifier = Modifier
                        .size(width = 68.dp, height = 5.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.White.copy(alpha = 0.15f))
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = (68.dp * healthPercent.coerceIn(0f, 1f)), height = 5.dp)
                            .background(if (healthPercent > 0.4f) ViceEmerald else ViceCrimson)
                    )
                }
            }
        }
    }
}
