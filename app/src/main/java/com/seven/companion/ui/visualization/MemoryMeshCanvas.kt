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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.hypot
import kotlin.math.min

/**
 * Classic shared-tag constellation mesh radar canvas (available alongside NeuroCortexCanvas).
 */
@Composable
fun MemoryMeshCanvas(
    graphData: MemoryGraphData,
    selectedNodeId: String?,
    zoomScale: Float,
    panOffset: Offset,
    onTransform: (zoomDelta: Float, panDelta: Offset) -> Unit,
    onSelectNode: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()

    val infiniteTransition = rememberInfiniteTransition(label = "mesh_pulse")
    val pulseProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "selected_node_pulse"
    )

    val labelStyle = remember(colors.onSurface) {
        TextStyle(color = colors.onSurface, fontSize = 11.sp)
    }
    val selectedLabelStyle = remember(colors.primary) {
        TextStyle(color = colors.primary, fontSize = 12.sp)
    }
    val hitRadiusPx = with(density) { 30.dp.toPx() }

    Canvas(
        modifier = modifier
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    onTransform(zoom, pan)
                }
            }
            .pointerInput(graphData.nodes, zoomScale, panOffset) {
                detectTapGestures { tapOffset ->
                    val centerX = size.width / 2f
                    val centerY = size.height / 2f

                    var bestId: String? = null
                    var bestDist = hitRadiusPx
                    graphData.nodes.forEach { node ->
                        val baseX = node.normalizedX * size.width
                        val baseY = node.normalizedY * size.height
                        val screenX = centerX + (baseX - centerX) * zoomScale + panOffset.x
                        val screenY = centerY + (baseY - centerY) * zoomScale + panOffset.y
                        val dist = hypot(tapOffset.x - screenX, tapOffset.y - screenY)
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
        val minDim = min(w, h)

        val radarColor = colors.primary.copy(alpha = 0.08f)
        val dashEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f))
        listOf(0.18f, 0.34f, 0.48f).forEach { factor ->
            drawCircle(
                color = radarColor,
                radius = minDim * factor * zoomScale.coerceIn(0.8f, 1.4f),
                center = center + panOffset * 0.25f,
                style = Stroke(width = 1.dp.toPx(), pathEffect = dashEffect)
            )
        }
        drawLine(
            color = radarColor,
            start = Offset(0f, center.y + panOffset.y * 0.25f),
            end = Offset(w, center.y + panOffset.y * 0.25f),
            strokeWidth = 1f
        )
        drawLine(
            color = radarColor,
            start = Offset(center.x + panOffset.x * 0.25f, 0f),
            end = Offset(center.x + panOffset.x * 0.25f, h),
            strokeWidth = 1f
        )

        fun project(node: MemoryGraphNode): Offset {
            val bx = node.normalizedX * w
            val by = node.normalizedY * h
            return Offset(
                x = center.x + (bx - center.x) * zoomScale + panOffset.x,
                y = center.y + (by - center.y) * zoomScale + panOffset.y
            )
        }

        val projected = graphData.nodes.associate { it.memory.id to project(it) }

        graphData.edges.forEach { edge ->
            val p1 = projected[edge.fromId] ?: return@forEach
            val p2 = projected[edge.toId] ?: return@forEach
            val isHighlighted = selectedNodeId != null &&
                (edge.fromId == selectedNodeId || edge.toId == selectedNodeId)
            val edgeAlpha = when {
                isHighlighted -> 0.85f
                selectedNodeId != null -> 0.14f
                else -> 0.38f
            }
            val edgeColor = if (isHighlighted) colors.primary else colors.secondary
            val strokePx = ((1.2f + edge.weight.coerceAtMost(3) * 0.7f) * (if (isHighlighted) 1.5f else 1f)).dp.toPx()

            drawLine(
                color = edgeColor.copy(alpha = edgeAlpha),
                start = p1,
                end = p2,
                strokeWidth = strokePx,
                cap = StrokeCap.Round
            )
        }

        val selectedNeighbors = if (selectedNodeId != null) {
            buildSet {
                add(selectedNodeId)
                graphData.edges.forEach { edge ->
                    if (edge.fromId == selectedNodeId) add(edge.toId)
                    if (edge.toId == selectedNodeId) add(edge.fromId)
                }
            }
        } else {
            emptySet()
        }

        graphData.nodes.forEach { node ->
            val pos = projected[node.memory.id] ?: return@forEach
            val isSelected = node.memory.id == selectedNodeId
            val isDimmed = selectedNodeId != null && node.memory.id !in selectedNeighbors
            val nodeAccent = if (node.memory.pinned) colors.tertiary else colors.primary
            val baseRadius = (10f + (node.degree.coerceAtMost(5) * 1.8f)).dp.toPx()
            val radius = baseRadius * zoomScale.coerceIn(0.85f, 1.35f)
            val alpha = if (isDimmed) 0.30f else 1f

            if (isSelected) {
                val pulseRadius = radius + (18.dp.toPx() * pulseProgress)
                drawCircle(
                    color = nodeAccent.copy(alpha = (1f - pulseProgress) * 0.55f),
                    radius = pulseRadius,
                    center = pos,
                    style = Stroke(width = 2.dp.toPx())
                )
            }

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(nodeAccent.copy(alpha = 0.32f * alpha), Color.Transparent),
                    center = pos,
                    radius = radius * 2.2f
                ),
                radius = radius * 2.2f,
                center = pos
            )

            if (node.memory.pinned) {
                drawCircle(
                    color = nodeAccent.copy(alpha = 0.7f * alpha),
                    radius = radius + 4.dp.toPx(),
                    center = pos,
                    style = Stroke(width = 1.2.dp.toPx())
                )
            }

            drawCircle(color = colors.surface.copy(alpha = 0.92f * alpha), radius = radius, center = pos)
            drawCircle(
                color = nodeAccent.copy(alpha = alpha),
                radius = radius,
                center = pos,
                style = Stroke(width = (if (isSelected) 2.5f else 1.8f).dp.toPx())
            )
            drawCircle(color = nodeAccent.copy(alpha = 0.85f * alpha), radius = radius * 0.42f, center = pos)

            val rawTitle = node.memory.title.ifBlank { "Untitled" }
            val truncated = if (rawTitle.length > 16) rawTitle.take(15) + "…" else rawTitle
            val layoutResult = textMeasurer.measure(
                text = truncated,
                style = (if (isSelected) selectedLabelStyle else labelStyle).copy(
                    color = (if (isSelected) nodeAccent else colors.onSurface).copy(alpha = alpha)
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
