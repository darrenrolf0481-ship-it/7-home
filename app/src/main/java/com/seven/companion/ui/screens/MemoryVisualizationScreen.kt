package com.seven.companion.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.seven.companion.R
import com.seven.companion.ui.SevenViewModel
import com.seven.companion.ui.theme.LocalSevenColors
import com.seven.companion.ui.visualization.BrainRegion
import com.seven.companion.ui.visualization.MemoryGraphData
import com.seven.companion.ui.visualization.MemoryGraphEngine
import com.seven.companion.ui.visualization.MemoryMeshCanvas
import com.seven.companion.ui.visualization.NeuralMemoryNode
import com.seven.companion.ui.visualization.NeuroCortexCanvas
import com.seven.companion.ui.visualization.NeuroMemoryModel
import com.seven.companion.ui.visualization.NeuroMemoryNetwork
import com.seven.companion.ui.visualization.RegionActivityStat
import com.seven.companion.ui.visualization.SpreadingActivationResult
import com.seven.companion.ui.visualization.TagClusterStat
import com.seven.companion.ui.visualization.accentColor
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class VizMode { NEURAL, MESH }
private enum class BottomPanelTab { REGIONS, TAGS }

/**
 * Neurologically modeled Memory Visualization screen rendering Seven's local Room Memory Vault as:
 * 1. Neural Cortex Mode (default): stylized lateral cortex regions (Prefrontal, Hippocampus,
 *    Amygdala, Neocortex), Ebbinghaus retention & LTP consolidation, Hebbian Bézier axons,
 *    traveling action potentials, Collins-Loftus spreading activation, and REM replay.
 * 2. Classic Mesh Mode: shared-tag constellation radar graph.
 *
 * Zero network calls, zero extra dependencies, zero logging of memory contents.
 */
@Composable
fun MemoryVisualizationScreen(
    viewModel: SevenViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val memories by viewModel.memories.collectAsStateWithLifecycle()
    val colors = MaterialTheme.colorScheme
    val sevenColors = LocalSevenColors.current

    var vizMode by rememberSaveable { mutableStateOf(VizMode.NEURAL) }
    var selectedRegionName by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedTag by rememberSaveable { mutableStateOf<String?>(null) }
    var pinnedOnly by rememberSaveable { mutableStateOf(false) }
    var remReplayActive by rememberSaveable { mutableStateOf(false) }
    var selectedNodeId by rememberSaveable { mutableStateOf<String?>(null) }
    var impulseCounter by rememberSaveable { mutableIntStateOf(0) }
    var showBottomPanel by rememberSaveable { mutableStateOf(true) }
    var bottomPanelTab by rememberSaveable { mutableStateOf(BottomPanelTab.REGIONS) }

    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }

    val selectedRegion = remember(selectedRegionName) {
        selectedRegionName?.let { name -> BrainRegion.entries.firstOrNull { it.name == name } }
    }

    val neuroNetwork: NeuroMemoryNetwork = remember(
        memories, selectedRegion, selectedTag, pinnedOnly, remReplayActive
    ) {
        NeuroMemoryModel.buildNetwork(
            memories = memories,
            selectedRegion = selectedRegion,
            selectedTag = selectedTag,
            pinnedOnly = pinnedOnly,
            remReplayActive = remReplayActive
        )
    }

    val meshGraph: MemoryGraphData = remember(memories, selectedTag, pinnedOnly) {
        MemoryGraphEngine.buildGraph(
            memories = memories,
            selectedTag = selectedTag,
            pinnedOnly = pinnedOnly
        )
    }

    val spreadingActivation: SpreadingActivationResult? = remember(neuroNetwork, selectedNodeId) {
        val id = selectedNodeId ?: return@remember null
        NeuroMemoryModel.computeSpreadingActivation(neuroNetwork, id)
    }

    val selectedNeuron: NeuralMemoryNode? = remember(neuroNetwork.neurons, selectedNodeId) {
        neuroNetwork.neurons.firstOrNull { it.memory.id == selectedNodeId }
    }

    val resetViewport = {
        zoomScale = 1f
        panOffset = Offset.Zero
        selectedNodeId = null
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .testTag("memory_visualization_screen")
    ) {
        // Top Neurological HUD Header
        Surface(
            color = colors.surface,
            tonalElevation = 2.dp,
            modifier = Modifier
                .fillMaxWidth()
                .border(0.5.dp, colors.outline)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("memory_viz_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.memory_viz_back_desc),
                            tint = colors.primary
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.memory_viz_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = sevenColors.iridescentTeal
                        )
                        Text(
                            text = stringResource(R.string.memory_viz_subtitle),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Compact Neural / Mesh mode switcher
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(colors.background)
                            .border(0.6.dp, colors.outline, RoundedCornerShape(999.dp))
                            .padding(2.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        ModeTogglePill(
                            label = stringResource(R.string.memory_viz_mode_neural),
                            selected = vizMode == VizMode.NEURAL,
                            accent = sevenColors.iridescentTeal,
                            onClick = { vizMode = VizMode.NEURAL },
                            modifier = Modifier.testTag("memory_viz_mode_neural")
                        )
                        ModeTogglePill(
                            label = stringResource(R.string.memory_viz_mode_mesh),
                            selected = vizMode == VizMode.MESH,
                            accent = sevenColors.iridescentPlum,
                            onClick = { vizMode = VizMode.MESH },
                            modifier = Modifier.testTag("memory_viz_mode_mesh")
                        )
                    }

                    IconButton(
                        onClick = resetViewport,
                        modifier = Modifier.testTag("memory_viz_reset_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CenterFocusStrong,
                            contentDescription = stringResource(R.string.memory_viz_reset_desc),
                            tint = colors.primary
                        )
                    }
                }

                // Neurological Telemetry Summary Tiles
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (vizMode == VizMode.NEURAL) {
                        VizStatTile("ENGRAMS", "${neuroNetwork.neurons.size}", sevenColors.iridescentTeal, Modifier.weight(1f))
                        VizStatTile("SYNAPSES", "${neuroNetwork.axons.size}", sevenColors.iridescentPlum, Modifier.weight(1f))
                        VizStatTile("PLASTICITY", "${(neuroNetwork.meanPlasticity * 100).toInt()}%", sevenColors.roostGold, Modifier.weight(1f))
                        VizStatTile(
                            label = neuroNetwork.dominantBand.hzRange,
                            value = neuroNetwork.dominantBand.label,
                            accent = sevenColors.success,
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        VizStatTile("NODES", "${meshGraph.nodes.size}", colors.primary, Modifier.weight(1f))
                        VizStatTile("LINKS", "${meshGraph.edges.size}", colors.secondary, Modifier.weight(1f))
                        VizStatTile("PINNED", "${meshGraph.pinnedCount}", colors.tertiary, Modifier.weight(1f))
                        VizStatTile("TAGS", "${meshGraph.tagStats.size}", sevenColors.success, Modifier.weight(1f))
                    }
                }

                // Interactive Filter & Neuromodulation Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (vizMode == VizMode.NEURAL) {
                        FilterChip(
                            selected = remReplayActive,
                            onClick = { remReplayActive = !remReplayActive },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = stringResource(R.string.memory_viz_rem_replay),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            modifier = Modifier.testTag("memory_viz_rem_replay_chip")
                        )
                    }

                    FilterChip(
                        selected = pinnedOnly,
                        onClick = {
                            pinnedOnly = !pinnedOnly
                            selectedNodeId = null
                        },
                        label = { Text("LTP Pinned", style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.testTag("memory_viz_pinned_filter")
                    )

                    if (vizMode == VizMode.NEURAL) {
                        BrainRegion.entries.forEach { region ->
                            val isSelected = selectedRegion == region
                            val count = neuroNetwork.regionStats.firstOrNull { it.region == region }?.neuronCount ?: 0
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    selectedRegionName = if (isSelected) null else region.name
                                    selectedNodeId = null
                                },
                                leadingIcon = {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .background(region.accentColor(sevenColors), CircleShape)
                                    )
                                },
                                label = {
                                    Text(
                                        text = "${region.shortLabel.take(5)} ($count)",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                modifier = Modifier.testTag("memory_viz_region_${region.name.lowercase()}")
                            )
                        }
                    }

                    if (selectedTag != null) {
                        FilterChip(
                            selected = true,
                            onClick = {
                                selectedTag = null
                                selectedNodeId = null
                            },
                            label = { Text("#$selectedTag ×", style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("memory_viz_clear_tag_chip")
                        )
                    }

                    neuroNetwork.tagStats.take(10).forEach { stat ->
                        if (stat.tag != selectedTag) {
                            FilterChip(
                                selected = false,
                                onClick = {
                                    selectedTag = stat.tag
                                    selectedNodeId = null
                                },
                                label = {
                                    Text(
                                        text = "#${stat.tag} (${stat.count})",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                modifier = Modifier.testTag("memory_viz_tag_${stat.tag}")
                            )
                        }
                    }
                }
            }
        }

        // Main Interactive Canvas Stage
        val isEmpty = if (vizMode == VizMode.NEURAL) neuroNetwork.neurons.isEmpty() else meshGraph.nodes.isEmpty()
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .clip(RoundedCornerShape(16.dp))
                .border(
                    width = 1.dp,
                    brush = Brush.horizontalGradient(
                        listOf(
                            sevenColors.iridescentTeal.copy(alpha = 0.40f),
                            sevenColors.iridescentPlum.copy(alpha = 0.45f),
                            sevenColors.roostGold.copy(alpha = 0.30f)
                        )
                    ),
                    shape = RoundedCornerShape(16.dp)
                )
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            colors.surfaceVariant.copy(alpha = 0.45f),
                            colors.background
                        )
                    )
                )
        ) {
            if (isEmpty) {
                EmptyVisualizationState(
                    hasActiveFilter = pinnedOnly || selectedTag != null || selectedRegion != null,
                    onClearFilters = {
                        pinnedOnly = false
                        selectedTag = null
                        selectedRegionName = null
                        selectedNodeId = null
                    },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                val transformHandler: (Float, Offset) -> Unit = { zoomDelta, panDelta ->
                    zoomScale = (zoomScale * zoomDelta).coerceIn(0.65f, 2.6f)
                    panOffset = Offset(
                        x = (panOffset.x + panDelta.x).coerceIn(-600f, 600f),
                        y = (panOffset.y + panDelta.y).coerceIn(-600f, 600f)
                    )
                }
                val selectHandler: (String?) -> Unit = { nodeId ->
                    selectedNodeId = if (selectedNodeId == nodeId) null else nodeId
                    if (nodeId != null) impulseCounter++
                }

                if (vizMode == VizMode.NEURAL) {
                    NeuroCortexCanvas(
                        network = neuroNetwork,
                        selectedNodeId = selectedNodeId,
                        spreadingActivation = spreadingActivation,
                        remReplayActive = remReplayActive,
                        impulseCounter = impulseCounter,
                        zoomScale = zoomScale,
                        panOffset = panOffset,
                        onTransform = transformHandler,
                        onSelectNode = selectHandler,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("neuro_cortex_canvas")
                    )
                } else {
                    MemoryMeshCanvas(
                        graphData = meshGraph,
                        selectedNodeId = selectedNodeId,
                        zoomScale = zoomScale,
                        panOffset = panOffset,
                        onTransform = transformHandler,
                        onSelectNode = selectHandler,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("memory_mesh_canvas")
                    )
                }

                // Gesture & activation hint pill
                Surface(
                    color = colors.surface.copy(alpha = 0.84f),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                        .border(0.5.dp, colors.outline, RoundedCornerShape(999.dp))
                ) {
                    val hint = if (vizMode == VizMode.NEURAL) {
                        if (remReplayActive) "REM THETA REPLAY • ${(zoomScale * 100).toInt()}%"
                        else "${(zoomScale * 100).toInt()}% • Tap neuron to fire"
                    } else {
                        "${(zoomScale * 100).toInt()}% • Drag / Pinch / Tap"
                    }
                    Text(
                        text = hint,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (remReplayActive && vizMode == VizMode.NEURAL) sevenColors.iridescentPlum else colors.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                // Compact Region / Node Legend Pill
                Surface(
                    color = colors.surface.copy(alpha = 0.84f),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .border(0.5.dp, colors.outline, RoundedCornerShape(999.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        if (vizMode == VizMode.NEURAL) {
                            LegendDot(color = sevenColors.iridescentTeal, label = "PF")
                            LegendDot(color = sevenColors.iridescentPlum, label = "HC")
                            LegendDot(color = sevenColors.roostGold, label = "AM")
                            LegendDot(color = sevenColors.success, label = "NC")
                        } else {
                            LegendDot(color = colors.tertiary, label = "Pin")
                            LegendDot(color = colors.primary, label = "Node")
                        }
                    }
                }
            }
        }

        // Selected Neural Engram Inspector Card
        AnimatedVisibility(
            visible = selectedNeuron != null,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            selectedNeuron?.let { node ->
                NeuralEngramInspector(
                    node = node,
                    spreadingActivation = spreadingActivation,
                    onFireImpulse = { impulseCounter++ },
                    onTogglePin = { viewModel.toggleMemoryPin(node.memory) },
                    onSelectTag = { tag ->
                        selectedTag = if (selectedTag == tag) null else tag
                    },
                    onDismiss = { selectedNodeId = null },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }
        }

        // Collapsible Cortical Regions & Tag Clusters Panel
        if (neuroNetwork.totalMemoryCount > 0) {
            CorticalInsightsPanel(
                regionStats = neuroNetwork.regionStats,
                tagStats = neuroNetwork.tagStats.take(5),
                selectedRegion = selectedRegion,
                selectedTag = selectedTag,
                activeTab = bottomPanelTab,
                expanded = showBottomPanel,
                onSelectTab = { bottomPanelTab = it },
                onToggleExpanded = { showBottomPanel = !showBottomPanel },
                onToggleRegion = { region ->
                    selectedRegionName = if (selectedRegion == region) null else region.name
                    selectedNodeId = null
                },
                onToggleTag = { tag ->
                    selectedTag = if (selectedTag == tag) null else tag
                    selectedNodeId = null
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, bottom = 10.dp, top = 4.dp)
            )
        }
    }
}

@Composable
private fun ModeTogglePill(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (selected) accent.copy(alpha = 0.22f) else Color.Transparent,
        shape = RoundedCornerShape(999.dp),
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun NeuralEngramInspector(
    node: NeuralMemoryNode,
    spreadingActivation: SpreadingActivationResult?,
    onFireImpulse: () -> Unit,
    onTogglePin: () -> Unit,
    onSelectTag: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val sevenColors = LocalSevenColors.current
    val regionAccent = node.region.accentColor(sevenColors)
    val dateFormatter = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US) }
    val updatedText = remember(node.memory.updatedAt) {
        dateFormatter.format(Date(node.memory.updatedAt))
    }
    val coActivatedCount = remember(spreadingActivation) {
        ((spreadingActivation?.activationsById?.size ?: 1) - 1).coerceAtLeast(0)
    }

    Surface(
        color = colors.surface,
        tonalElevation = 3.dp,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .border(1.dp, regionAccent.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
            .testTag("memory_viz_inspector_card")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = node.memory.title.ifBlank { "Untitled" },
                        style = MaterialTheme.typography.titleSmall,
                        color = regionAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        InspectorBadge(text = node.region.shortLabel, accent = regionAccent)
                        InspectorBadge(text = node.consolidationStage.label, accent = sevenColors.roostGold)
                    }
                }

                IconButton(
                    onClick = onFireImpulse,
                    modifier = Modifier.testTag("memory_viz_fire_impulse_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Bolt,
                        contentDescription = stringResource(R.string.memory_viz_fire_impulse_desc),
                        tint = sevenColors.iridescentTeal
                    )
                }

                IconButton(
                    onClick = onTogglePin,
                    modifier = Modifier.testTag("memory_viz_inspector_pin_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.PushPin,
                        contentDescription = if (node.memory.pinned) "Unpin memory" else "Pin memory (LTP)",
                        tint = if (node.memory.pinned) sevenColors.roostGold else colors.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("memory_viz_inspector_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close memory details",
                        tint = colors.onSurfaceVariant
                    )
                }
            }

            // Synaptic Strength + Retention + Recall Cascade telemetry bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "SYNAPSE ${(node.synapticStrength * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = regionAccent
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(colors.surfaceVariant)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(node.synapticStrength.coerceIn(0.08f, 1f))
                            .clip(RoundedCornerShape(999.dp))
                            .background(regionAccent)
                    )
                }
                Text(
                    text = "RET ${(node.retentionScore * 100).toInt()}% • +$coActivatedCount FIRED",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant
                )
            }

            Text(
                text = "${node.degree} axons • ${String.format(Locale.US, "%.1f", node.firingRateHz)} Hz • $updatedText",
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurfaceVariant
            )

            if (node.memory.body.isNotBlank()) {
                Text(
                    text = node.memory.body,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurface,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (node.tags.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    node.tags.forEach { tag ->
                        Surface(
                            color = colors.secondary.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier
                                .border(0.5.dp, colors.secondary.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
                                .clickable { onSelectTag(tag) }
                        ) {
                            Text(
                                text = "#$tag",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.secondary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InspectorBadge(text: String, accent: Color) {
    Surface(
        color = accent.copy(alpha = 0.14f),
        shape = RoundedCornerShape(999.dp),
        modifier = Modifier.border(0.5.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(999.dp))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = accent,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun CorticalInsightsPanel(
    regionStats: List<RegionActivityStat>,
    tagStats: List<TagClusterStat>,
    selectedRegion: BrainRegion?,
    selectedTag: String?,
    activeTab: BottomPanelTab,
    expanded: Boolean,
    onSelectTab: (BottomPanelTab) -> Unit,
    onToggleExpanded: () -> Unit,
    onToggleRegion: (BrainRegion) -> Unit,
    onToggleTag: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val sevenColors = LocalSevenColors.current

    Surface(
        color = colors.surface,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .border(0.5.dp, colors.outline, RoundedCornerShape(14.dp))
            .testTag("memory_viz_insights_panel")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "CORTICAL REGIONS",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (activeTab == BottomPanelTab.REGIONS) sevenColors.iridescentTeal else colors.onSurfaceVariant,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable {
                                onSelectTab(BottomPanelTab.REGIONS)
                                if (!expanded) onToggleExpanded()
                            }
                            .padding(vertical = 4.dp, horizontal = 4.dp)
                            .testTag("memory_viz_tab_regions")
                    )
                    if (tagStats.isNotEmpty()) {
                        Text(
                            text = "TAG CLUSTERS",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (activeTab == BottomPanelTab.TAGS) sevenColors.iridescentPlum else colors.onSurfaceVariant,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable {
                                    onSelectTab(BottomPanelTab.TAGS)
                                    if (!expanded) onToggleExpanded()
                                }
                                .padding(vertical = 4.dp, horizontal = 4.dp)
                                .testTag("memory_viz_tab_tags")
                        )
                    }
                }
                IconButton(
                    onClick = onToggleExpanded
                ) {
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandMore else Icons.Default.ExpandLess,
                        contentDescription = if (expanded) "Collapse panel" else "Expand panel",
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                if (activeTab == BottomPanelTab.REGIONS || tagStats.isEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        regionStats.forEach { stat ->
                            val isSelected = stat.region == selectedRegion
                            val accent = stat.region.accentColor(sevenColors)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (isSelected) accent.copy(alpha = 0.12f) else Color.Transparent)
                                    .clickable { onToggleRegion(stat.region) }
                                    .padding(vertical = 4.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .background(accent, CircleShape)
                                )
                                Text(
                                    text = stat.region.shortLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) accent else colors.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.width(88.dp)
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(colors.surfaceVariant)
                                ) {
                                    if (stat.neuronCount > 0) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxHeight()
                                                .fillMaxWidth(stat.ratio.coerceIn(0.08f, 1f))
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(accent)
                                        )
                                    }
                                }
                                Text(
                                    text = "${stat.neuronCount}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent
                                )
                            }
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        tagStats.forEach { stat ->
                            val isSelected = stat.tag == selectedTag
                            val barColor = if (isSelected) sevenColors.iridescentTeal else sevenColors.iridescentPlum
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { onToggleTag(stat.tag) }
                                    .padding(vertical = 4.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "#${stat.tag}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) sevenColors.iridescentTeal else colors.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.width(88.dp)
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(colors.surfaceVariant)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .fillMaxWidth(stat.ratio.coerceIn(0.08f, 1f))
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(barColor)
                                    )
                                }
                                Text(
                                    text = "${stat.count}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = barColor
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyVisualizationState(
    hasActiveFilter: Boolean,
    onClearFilters: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = modifier.padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.widthIn(max = 360.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Psychology,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(46.dp)
            )
            Text(
                text = stringResource(R.string.memory_viz_empty_title),
                style = MaterialTheme.typography.titleMedium,
                color = colors.onSurface,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(R.string.memory_viz_empty_body),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (hasActiveFilter) {
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = onClearFilters,
                    modifier = Modifier.testTag("memory_viz_clear_filters_button")
                ) {
                    Text(stringResource(R.string.memory_viz_clear_filters))
                }
            }
        }
    }
}

@Composable
private fun VizStatTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .background(colors.background, RoundedCornerShape(8.dp))
            .border(0.5.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
            .padding(vertical = 6.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, style = MaterialTheme.typography.titleSmall, color = accent, maxLines = 1)
        Text(label, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant, maxLines = 1)
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .background(color, CircleShape)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
