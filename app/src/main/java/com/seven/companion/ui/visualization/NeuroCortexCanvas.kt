package com.seven.companion.ui.visualization

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.seven.companion.ui.theme.JetBrainsMonoFont
import com.seven.companion.ui.theme.LocalSevenColors
import com.seven.companion.ui.theme.SevenExtendedColors
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

fun BrainRegion.accentColor(extended: SevenExtendedColors): Color = when (this) {
    BrainRegion.PREFRONTAL -> extended.iridescentTeal
    BrainRegion.HIPPOCAMPUS -> extended.iridescentPlum
    BrainRegion.AMYGDALA -> extended.roostGold
    BrainRegion.NEOCORTEX -> extended.success
}

/**
 * Pure Compose Canvas renderer for Seven's neurologically modeled memory network:
 * - Stylized translucent lateral cortex silhouette with regional fields (Prefrontal, Neocortex, Hippocampus, Amygdala)
 * - Curved Bézier white-matter axons weighted by Hebbian synaptic plasticity
 * - Live traveling action-potential spikes (accelerated on Spreading Activation or REM Consolidation Replay)
 * - Organic dendritic somas with LTP consolidation rings and intrinsic firing oscillations
 */
@Composable
fun NeuroCortexCanvas(
    network: NeuroMemoryNetwork,
    selectedNodeId: String?,
    spreadingActivation: SpreadingActivationResult?,
    remReplayActive: Boolean,
    impulseCounter: Int,
    zoomScale: Float,
    panOffset: Offset,
    onTransform: (zoomDelta: Float, panDelta: Offset) -> Unit,
    onSelectNode: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val sevenColors = LocalSevenColors.current
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()

    val infiniteTransition = rememberInfiniteTransition(label = "neuro_cortex_oscillations")
    val spikePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (remReplayActive) 3400 else 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "action_potential_phase"
    )
    val breathPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI.toFloat()),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "cortical_breath"
    )

    val labelStyle = remember(colors.onSurface) {
        TextStyle(
            color = colors.onSurface,
            fontFamily = JetBrainsMonoFont,
            fontSize = 10.sp
        )
    }
    val selectedLabelStyle = remember(colors.primary) {
        TextStyle(
            color = colors.primary,
            fontFamily = JetBrainsMonoFont,
            fontSize = 11.sp
        )
    }
    val regionWatermarkStyle = remember(colors.onSurfaceVariant) {
        TextStyle(
            color = colors.onSurfaceVariant.copy(alpha = 0.58f),
            fontFamily = JetBrainsMonoFont,
            fontSize = 9.sp,
            letterSpacing = 1.2.sp
        )
    }

    val hitRadiusPx = with(density) { 30.dp.toPx() }
    val neuronById = remember(network.neurons) {
        network.neurons.associateBy { it.memory.id }
    }

    Canvas(
        modifier = modifier
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    onTransform(zoom, pan)
                }
            }
            .pointerInput(network.neurons, zoomScale, panOffset) {
                detectTapGestures { tapOffset ->
                    val centerX = size.width / 2f
                    val centerY = size.height / 2f
                    var bestId: String? = null
                    var bestDist = hitRadiusPx

                    network.neurons.forEach { node ->
                        val bx = node.anatomicalX * size.width
                        val by = node.anatomicalY * size.height
                        val sx = centerX + (bx - centerX) * zoomScale + panOffset.x
                        val sy = centerY + (by - centerY) * zoomScale + panOffset.y
                        val dist = hypot(tapOffset.x - sx, tapOffset.y - sy)
                        if (dist <= bestDist) {
                            bestDist = dist
                            bestId = node.memory.id
                        }
                    }
                    onSelectNode(bestId)
                }
            }
    ) {
        val w = size.width
        val h = size.height
        val center = Offset(w / 2f, h / 2f)

        fun projectNorm(nx: Float, ny: Float): Offset {
            val bx = nx * w
            val by = ny * h
            return Offset(
                x = center.x + (bx - center.x) * zoomScale + panOffset.x,
                y = center.y + (by - center.y) * zoomScale + panOffset.y
            )
        }

        // 1. Stylized lateral brain silhouette, sulci lines, and soft regional neural fields
        drawCortexBackdrop(
            projectNorm = ::projectNorm,
            sevenColors = sevenColors,
            outlineColor = colors.outline,
            remReplayActive = remReplayActive,
            breathPhase = breathPhase,
            spikePhase = spikePhase
        )

        // Subtle regional watermark headers
        BrainRegion.entries.forEach { region ->
            val regionAccent = region.accentColor(sevenColors)
            val labelPos = when (region) {
                BrainRegion.PREFRONTAL -> projectNorm(0.24f, 0.21f)
                BrainRegion.NEOCORTEX -> projectNorm(0.68f, 0.17f)
                BrainRegion.HIPPOCAMPUS -> projectNorm(0.54f, 0.72f)
                BrainRegion.AMYGDALA -> projectNorm(0.32f, 0.78f)
            }
            val layout = textMeasurer.measure(
                text = region.shortLabel,
                style = regionWatermarkStyle.copy(color = regionAccent.copy(alpha = 0.55f))
            )
            val lx = labelPos.x - layout.size.width / 2f
            val ly = labelPos.y - layout.size.height / 2f
            if (lx + layout.size.width > 0f && lx < w && ly + layout.size.height > 0f && ly < h) {
                drawText(textLayoutResult = layout, topLeft = Offset(lx, ly))
            }
        }

        val projected = network.neurons.associate {
            it.memory.id to projectNorm(it.anatomicalX, it.anatomicalY)
        }

        val activeMap = spreadingActivation?.activationsById.orEmpty()
        val hopMap = spreadingActivation?.hopById.orEmpty()
        val hasSelection = selectedNodeId != null && activeMap.isNotEmpty()

        // 2. Curved Bézier white-matter axons + live traveling action-potential spikes
        network.axons.forEachIndexed { idx, axon ->
            val p1 = projected[axon.fromId] ?: return@forEachIndexed
            val p2 = projected[axon.toId] ?: return@forEachIndexed
            val fromNeuron = neuronById[axon.fromId] ?: return@forEachIndexed
            val toNeuron = neuronById[axon.toId] ?: return@forEachIndexed

            val actFrom = activeMap[axon.fromId] ?: 0f
            val actTo = activeMap[axon.toId] ?: 0f
            val isCascadeEdge = hasSelection && actFrom > 0f && actTo > 0f
            val isDirectSelected = selectedNodeId != null &&
                (axon.fromId == selectedNodeId || axon.toId == selectedNodeId)
            val isRemReplayPath = remReplayActive &&
                (fromNeuron.region == BrainRegion.HIPPOCAMPUS || toNeuron.region == BrainRegion.HIPPOCAMPUS)

            val control = computeAxonControlPoint(p1, p2, center, idx)
            val path = Path().apply {
                moveTo(p1.x, p1.y)
                quadraticTo(control.x, control.y, p2.x, p2.y)
            }

            val fromColor = fromNeuron.region.accentColor(sevenColors)
            val toColor = toNeuron.region.accentColor(sevenColors)
            val baseAlpha = when {
                isDirectSelected -> 0.88f
                isCascadeEdge -> 0.62f
                hasSelection -> 0.10f
                isRemReplayPath -> 0.66f
                else -> (0.20f + axon.synapticWeight * 0.34f).coerceIn(0.20f, 0.56f)
            }

            val strokePx = ((1.0f + axon.synapticWeight * 2.0f) *
                (if (isDirectSelected) 1.35f else if (isCascadeEdge || isRemReplayPath) 1.15f else 1f)).dp.toPx()

            // Myelinated sheath glow for strong pathways or active recall cascades
            if (axon.synapticWeight >= 0.62f || isDirectSelected || isRemReplayPath) {
                drawPath(
                    path = path,
                    brush = Brush.linearGradient(
                        colors = listOf(fromColor.copy(alpha = baseAlpha * 0.28f), toColor.copy(alpha = baseAlpha * 0.28f)),
                        start = p1,
                        end = p2
                    ),
                    style = Stroke(width = strokePx * 2.6f, cap = StrokeCap.Round)
                )
            }

            val dash = when (axon.pathwayType) {
                PathwayType.TEMPORAL -> PathEffect.dashPathEffect(floatArrayOf(8f, 7f))
                PathwayType.ASSOCIATIVE -> PathEffect.dashPathEffect(floatArrayOf(14f, 5f))
                else -> null
            }

            drawPath(
                path = path,
                brush = Brush.linearGradient(
                    colors = listOf(fromColor.copy(alpha = baseAlpha), toColor.copy(alpha = baseAlpha)),
                    start = p1,
                    end = p2
                ),
                style = Stroke(width = strokePx, cap = StrokeCap.Round, pathEffect = dash)
            )

            // Action-potential spike traveling along axon
            val shouldFireSpike = isCascadeEdge || isRemReplayPath || (!hasSelection && axon.synapticWeight >= 0.42f)
            if (shouldFireSpike) {
                val forward = when {
                    isCascadeEdge -> (hopMap[axon.fromId] ?: 9) <= (hopMap[axon.toId] ?: 9)
                    isRemReplayPath -> fromNeuron.region == BrainRegion.HIPPOCAMPUS
                    else -> idx % 2 == 0
                }
                val stagger = ((idx * 0.19f + impulseCounter * 0.13f) % 1f)
                val rawT = (spikePhase + stagger) % 1f
                val t = if (forward) rawT else (1f - rawT)
                val sparkPos = evalQuadraticBezier(p1, control, p2, t)
                val sparkColor = if (isRemReplayPath) sevenColors.iridescentPlum else if (forward) fromColor else toColor
                val sparkRadius = (if (isDirectSelected || isRemReplayPath) 4.0f else 2.8f).dp.toPx()

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.92f),
                            sparkColor.copy(alpha = 0.70f),
                            Color.Transparent
                        ),
                        center = sparkPos,
                        radius = sparkRadius * 2.5f
                    ),
                    radius = sparkRadius * 2.5f,
                    center = sparkPos
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.95f),
                    radius = sparkRadius * 0.55f,
                    center = sparkPos
                )
            }
        }

        // 3. Draw organic dendritic somas + labels
        network.neurons.forEach { node ->
            val pos = projected[node.memory.id] ?: return@forEach
            val isSelected = node.memory.id == selectedNodeId
            val activation = activeMap[node.memory.id] ?: 0f
            val isDimmed = hasSelection && activation <= 0f
            val alpha = when {
                isSelected -> 1f
                activation > 0f -> (0.55f + activation * 0.45f).coerceIn(0.55f, 1f)
                isDimmed -> 0.24f
                else -> 1f
            }

            val regionAccent = node.region.accentColor(sevenColors)
            val baseRadius = (8.5f + node.synapticStrength * 6.5f + node.degree.coerceAtMost(4) * 0.9f).dp.toPx()
            val radius = baseRadius * zoomScale.coerceIn(0.85f, 1.35f)
            val phaseOffset = (abs(node.dendriteSeed) % 360) * (PI.toFloat() / 180f)
            val intrinsicPulse = 0.5f + 0.5f * sin(breathPhase * (node.firingRateHz / 2.2f) + phaseOffset)

            // Spreading activation or REM replay depolarization wave ring
            if (isSelected || activation >= 0.45f || (remReplayActive && node.region == BrainRegion.HIPPOCAMPUS)) {
                val waveT = (spikePhase + if (isSelected) 0f else 0.35f) % 1f
                val waveRadius = radius + (22.dp.toPx() * waveT)
                drawCircle(
                    color = regionAccent.copy(alpha = (1f - waveT) * (if (isSelected) 0.65f else 0.42f)),
                    radius = waveRadius,
                    center = pos,
                    style = Stroke(width = (if (isSelected) 2.2f else 1.4f).dp.toPx())
                )
            }

            // Organic branching dendrites radiating from the soma
            drawDendrites(
                center = pos,
                somaRadius = radius,
                branchCount = (3 + node.degree.coerceAtMost(4)),
                seed = node.dendriteSeed,
                color = regionAccent.copy(alpha = 0.52f * alpha),
                lengthScale = 0.65f + node.synapticStrength * 0.55f
            )

            // Luminous synaptic field glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        regionAccent.copy(alpha = (0.28f + 0.16f * intrinsicPulse + activation * 0.24f) * alpha),
                        Color.Transparent
                    ),
                    center = pos,
                    radius = radius * 2.4f
                ),
                radius = radius * 2.4f,
                center = pos
            )

            // LTP Consolidated / Pinned double myelin halo
            if (node.consolidationStage == ConsolidationStage.CONSOLIDATED || node.memory.pinned) {
                val haloColor = if (node.memory.pinned) sevenColors.roostGold else regionAccent
                drawCircle(
                    color = haloColor.copy(alpha = 0.72f * alpha),
                    radius = radius + 4.dp.toPx(),
                    center = pos,
                    style = Stroke(
                        width = 1.3.dp.toPx(),
                        pathEffect = if (node.memory.pinned) null else PathEffect.dashPathEffect(floatArrayOf(5f, 4f))
                    )
                )
            }

            // Soma membrane + pulsing nucleus
            drawCircle(
                color = colors.surface.copy(alpha = 0.94f * alpha),
                radius = radius,
                center = pos
            )
            drawCircle(
                color = regionAccent.copy(alpha = alpha),
                radius = radius,
                center = pos,
                style = Stroke(width = (if (isSelected) 2.6f else 1.7f).dp.toPx())
            )

            val nucleusRadius = radius * (0.36f + 0.14f * intrinsicPulse + activation * 0.12f)
            drawCircle(
                color = regionAccent.copy(alpha = 0.90f * alpha),
                radius = nucleusRadius,
                center = pos
            )
            drawCircle(
                color = Color.White.copy(alpha = (0.45f + 0.35f * intrinsicPulse) * alpha),
                radius = nucleusRadius * 0.42f,
                center = pos - Offset(nucleusRadius * 0.22f, nucleusRadius * 0.22f)
            )

            // Concise engram label below soma
            val rawTitle = node.memory.title.ifBlank { "Untitled" }
            val truncated = if (rawTitle.length > 15) rawTitle.take(14) + "…" else rawTitle
            val layoutResult = textMeasurer.measure(
                text = truncated,
                style = (if (isSelected) selectedLabelStyle else labelStyle).copy(
                    color = (if (isSelected) regionAccent else colors.onSurface).copy(alpha = alpha)
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val labelX = pos.x - layoutResult.size.width / 2f
            val labelY = pos.y + radius + 5.dp.toPx()
            if (labelX + layoutResult.size.width > 0f && labelX < w && labelY > 0f && labelY + layoutResult.size.height < h) {
                drawText(textLayoutResult = layoutResult, topLeft = Offset(labelX, labelY))
            }
        }
    }
}

private fun DrawScope.drawCortexBackdrop(
    projectNorm: (Float, Float) -> Offset,
    sevenColors: SevenExtendedColors,
    outlineColor: Color,
    remReplayActive: Boolean,
    breathPhase: Float,
    spikePhase: Float
) {
    val breath = 0.5f + 0.5f * sin(breathPhase)
    val minDim = min(size.width, size.height)

    // Soft regional functional aura clouds
    BrainRegion.entries.forEach { region ->
        val center = projectNorm(region.anchorX, region.anchorY)
        val regionColor = region.accentColor(sevenColors)
        val radius = minDim * (when (region) {
            BrainRegion.NEOCORTEX -> 0.30f
            BrainRegion.PREFRONTAL -> 0.24f
            BrainRegion.HIPPOCAMPUS -> 0.20f
            BrainRegion.AMYGDALA -> 0.16f
        })
        val boost = if (remReplayActive && region == BrainRegion.HIPPOCAMPUS) 0.12f else 0f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    regionColor.copy(alpha = 0.13f + 0.04f * breath + boost),
                    Color.Transparent
                ),
                center = center,
                radius = radius
            ),
            radius = radius,
            center = center
        )
    }

    // Stylized lateral cerebral cortex contour (frontal left -> parietal crown -> occipital right -> temporal base)
    val pFrontLower = projectNorm(0.14f, 0.57f)
    val pFrontTop = projectNorm(0.16f, 0.25f)
    val pCrown = projectNorm(0.50f, 0.12f)
    val pOccipitalTop = projectNorm(0.86f, 0.24f)
    val pOccipitalPole = projectNorm(0.89f, 0.53f)
    val pTemporalBack = projectNorm(0.74f, 0.72f)
    val pTemporalMid = projectNorm(0.49f, 0.74f)
    val pTemporalFront = projectNorm(0.28f, 0.72f)

    val cortexPath = Path().apply {
        moveTo(pFrontLower.x, pFrontLower.y)
        cubicTo(
            projectNorm(0.08f, 0.44f).x, projectNorm(0.08f, 0.44f).y,
            projectNorm(0.10f, 0.31f).x, projectNorm(0.10f, 0.31f).y,
            pFrontTop.x, pFrontTop.y
        )
        cubicTo(
            projectNorm(0.24f, 0.14f).x, projectNorm(0.24f, 0.14f).y,
            projectNorm(0.37f, 0.11f).x, projectNorm(0.37f, 0.11f).y,
            pCrown.x, pCrown.y
        )
        cubicTo(
            projectNorm(0.65f, 0.11f).x, projectNorm(0.65f, 0.11f).y,
            projectNorm(0.79f, 0.15f).x, projectNorm(0.79f, 0.15f).y,
            pOccipitalTop.x, pOccipitalTop.y
        )
        cubicTo(
            projectNorm(0.93f, 0.34f).x, projectNorm(0.93f, 0.34f).y,
            projectNorm(0.94f, 0.45f).x, projectNorm(0.94f, 0.45f).y,
            pOccipitalPole.x, pOccipitalPole.y
        )
        cubicTo(
            projectNorm(0.87f, 0.64f).x, projectNorm(0.87f, 0.64f).y,
            projectNorm(0.81f, 0.70f).x, projectNorm(0.81f, 0.70f).y,
            pTemporalBack.x, pTemporalBack.y
        )
        cubicTo(
            projectNorm(0.64f, 0.76f).x, projectNorm(0.64f, 0.76f).y,
            projectNorm(0.56f, 0.77f).x, projectNorm(0.56f, 0.77f).y,
            pTemporalMid.x, pTemporalMid.y
        )
        cubicTo(
            projectNorm(0.39f, 0.79f).x, projectNorm(0.39f, 0.79f).y,
            projectNorm(0.33f, 0.77f).x, projectNorm(0.33f, 0.77f).y,
            pTemporalFront.x, pTemporalFront.y
        )
        cubicTo(
            projectNorm(0.19f, 0.69f).x, projectNorm(0.19f, 0.69f).y,
            projectNorm(0.16f, 0.64f).x, projectNorm(0.16f, 0.64f).y,
            pFrontLower.x, pFrontLower.y
        )
        close()
    }

    drawPath(
        path = cortexPath,
        brush = Brush.linearGradient(
            colors = listOf(
                sevenColors.iridescentTeal.copy(alpha = 0.05f),
                sevenColors.iridescentPlum.copy(alpha = 0.04f),
                sevenColors.success.copy(alpha = 0.05f)
            ),
            start = pFrontLower,
            end = pOccipitalPole
        )
    )
    drawPath(
        path = cortexPath,
        brush = Brush.linearGradient(
            colors = listOf(
                sevenColors.iridescentTeal.copy(alpha = 0.34f),
                outlineColor.copy(alpha = 0.36f),
                sevenColors.success.copy(alpha = 0.32f)
            ),
            start = pFrontLower,
            end = pOccipitalPole
        ),
        style = Stroke(width = 1.4.dp.toPx())
    )

    // Subtle internal sulci & cerebellum fold curves
    val sylvianPath = Path().apply {
        val s1 = projectNorm(0.28f, 0.56f)
        val s2 = projectNorm(0.58f, 0.43f)
        val c = projectNorm(0.42f, 0.53f)
        moveTo(s1.x, s1.y)
        quadraticTo(c.x, c.y, s2.x, s2.y)
    }
    drawPath(
        path = sylvianPath,
        color = outlineColor.copy(alpha = 0.26f),
        style = Stroke(width = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)))
    )

    // Subtle cerebellum lobe curve tucked under posterior occipital cortex
    val cerebellumPath = Path().apply {
        val cStart = projectNorm(0.66f, 0.72f)
        val cEnd = projectNorm(0.85f, 0.64f)
        val cCtrl = projectNorm(0.79f, 0.85f)
        moveTo(cStart.x, cStart.y)
        quadraticTo(cCtrl.x, cCtrl.y, cEnd.x, cEnd.y)
    }
    drawPath(
        path = cerebellumPath,
        color = outlineColor.copy(alpha = 0.24f),
        style = Stroke(width = 1.1.dp.toPx())
    )

    // Hippocampal seahorse-arch contour in the limbic core
    val hippoArch = Path().apply {
        val h1 = projectNorm(0.41f, 0.64f)
        val h2 = projectNorm(0.61f, 0.56f)
        val hc = projectNorm(0.51f, 0.45f)
        moveTo(h1.x, h1.y)
        quadraticTo(hc.x, hc.y, h2.x, h2.y)
    }
    drawPath(
        path = hippoArch,
        color = sevenColors.iridescentPlum.copy(alpha = if (remReplayActive) 0.55f else 0.28f),
        style = Stroke(width = (if (remReplayActive) 2.2f else 1.4f).dp.toPx(), cap = StrokeCap.Round)
    )

    // REM Consolidation theta-wave ripple radiating from the Hippocampus when enabled
    if (remReplayActive) {
        val hippoCenter = projectNorm(BrainRegion.HIPPOCAMPUS.anchorX, BrainRegion.HIPPOCAMPUS.anchorY)
        listOf(0f, 0.5f).forEach { offset ->
            val t = (spikePhase + offset) % 1f
            drawCircle(
                color = sevenColors.iridescentPlum.copy(alpha = (1f - t) * 0.34f),
                radius = minDim * (0.06f + 0.36f * t),
                center = hippoCenter,
                style = Stroke(width = 1.6.dp.toPx())
            )
        }
    }
}

private fun DrawScope.drawDendrites(
    center: Offset,
    somaRadius: Float,
    branchCount: Int,
    seed: Int,
    color: Color,
    lengthScale: Float
) {
    val strokeW = 1.1.dp.toPx()
    val forkW = 0.75.dp.toPx()
    val baseAngle = (abs(seed) % 360) * (PI / 180.0)
    val step = (2.0 * PI) / branchCount.coerceAtLeast(3)

    for (i in 0 until branchCount) {
        val jitter = (((seed ushr (i * 3)) and 0x7) - 3.5) * 0.08
        val angle = baseAngle + i * step + jitter
        val start = Offset(
            x = center.x + (cos(angle) * somaRadius * 0.95).toFloat(),
            y = center.y + (sin(angle) * somaRadius * 0.95).toFloat()
        )
        val branchLen = somaRadius * (0.85f + ((i % 3) * 0.22f)) * lengthScale
        val mid = Offset(
            x = center.x + (cos(angle) * (somaRadius + branchLen)).toFloat(),
            y = center.y + (sin(angle) * (somaRadius + branchLen)).toFloat()
        )
        drawLine(
            color = color,
            start = start,
            end = mid,
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )

        // Two subtle dendritic terminal spines
        val forkLen = branchLen * 0.45f
        val leftAngle = angle - 0.45
        val rightAngle = angle + 0.45
        drawLine(
            color = color.copy(alpha = color.alpha * 0.75f),
            start = mid,
            end = Offset(
                x = mid.x + (cos(leftAngle) * forkLen).toFloat(),
                y = mid.y + (sin(leftAngle) * forkLen).toFloat()
            ),
            strokeWidth = forkW,
            cap = StrokeCap.Round
        )
        drawLine(
            color = color.copy(alpha = color.alpha * 0.75f),
            start = mid,
            end = Offset(
                x = mid.x + (cos(rightAngle) * forkLen).toFloat(),
                y = mid.y + (sin(rightAngle) * forkLen).toFloat()
            ),
            strokeWidth = forkW,
            cap = StrokeCap.Round
        )
    }
}

private fun computeAxonControlPoint(
    p1: Offset,
    p2: Offset,
    canvasCenter: Offset,
    index: Int
): Offset {
    val mid = Offset((p1.x + p2.x) / 2f, (p1.y + p2.y) / 2f)
    val dx = p2.x - p1.x
    val dy = p2.y - p1.y
    val dist = hypot(dx, dy).coerceAtLeast(1f)
    val nx = -dy / dist
    val ny = dx / dist
    val sign = if (index % 2 == 0) 1f else -1f
    val curveAmp = (dist * 0.16f).coerceIn(12f, 54f)
    // Gently pull long white-matter tracts slightly toward the cortical center
    val pullToCenterX = (canvasCenter.x - mid.x) * 0.08f
    val pullToCenterY = (canvasCenter.y - mid.y) * 0.08f
    return Offset(
        x = mid.x + nx * curveAmp * sign + pullToCenterX,
        y = mid.y + ny * curveAmp * sign + pullToCenterY
    )
}

private fun evalQuadraticBezier(p0: Offset, c: Offset, p1: Offset, t: Float): Offset {
    val inv = 1f - t
    val x = inv * inv * p0.x + 2f * inv * t * c.x + t * t * p1.x
    val y = inv * inv * p0.y + 2f * inv * t * c.y + t * t * p1.y
    return Offset(x, y)
}
