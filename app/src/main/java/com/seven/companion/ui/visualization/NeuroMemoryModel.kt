package com.seven.companion.ui.visualization

import com.seven.companion.data.MemoryEntity
import com.seven.companion.data.RoostFeatures
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Biologically inspired functional memory regions mapped onto a stylized lateral cortex silhouette.
 */
enum class BrainRegion(
    val displayName: String,
    val shortLabel: String,
    val roleSummary: String,
    val anchorX: Float,
    val anchorY: Float,
    val spreadX: Float,
    val spreadY: Float
) {
    PREFRONTAL(
        displayName = "Prefrontal Cortex",
        shortLabel = "PREFRONTAL",
        roleSummary = "Working memory, plans & active focus",
        anchorX = 0.27f,
        anchorY = 0.42f,
        spreadX = 0.12f,
        spreadY = 0.14f
    ),
    HIPPOCAMPUS(
        displayName = "Hippocampus",
        shortLabel = "HIPPOCAMPUS",
        roleSummary = "Episodic traces, dream-logs & consolidation",
        anchorX = 0.51f,
        anchorY = 0.59f,
        spreadX = 0.10f,
        spreadY = 0.09f
    ),
    AMYGDALA(
        displayName = "Amygdala",
        shortLabel = "AMYGDALA",
        roleSummary = "Emotional salience, bonds & cherished anchors",
        anchorX = 0.39f,
        anchorY = 0.66f,
        spreadX = 0.09f,
        spreadY = 0.08f
    ),
    NEOCORTEX(
        displayName = "Neocortex",
        shortLabel = "NEOCORTEX",
        roleSummary = "Long-term semantic & consolidated engrams",
        anchorX = 0.68f,
        anchorY = 0.39f,
        spreadX = 0.15f,
        spreadY = 0.15f
    )
}

/**
 * Memory consolidation phase inspired by Systems Consolidation & Long-Term Potentiation (LTP).
 */
enum class ConsolidationStage(val label: String) {
    LABILE("LABILE TRACE"),
    CONSOLIDATING("CONSOLIDATING"),
    CONSOLIDATED("LTP CONSOLIDATED")
}

/**
 * Mechanism by which two memory neurons wired together (Hebbian plasticity).
 */
enum class PathwayType(val label: String) {
    SHARED_TAG("Shared Tag"),
    ASSOCIATIVE("Semantic"),
    TEMPORAL("Co-Encoded"),
    HYBRID("Multi-Modal")
}

/**
 * Dominant simulated oscillation band reflecting overall network state.
 */
enum class BrainwaveBand(val label: String, val hzRange: String) {
    DELTA("DELTA", "1-4 Hz"),
    THETA("THETA", "4-8 Hz"),
    ALPHA("ALPHA", "8-12 Hz"),
    GAMMA("GAMMA", "30-45 Hz")
}

data class NeuralMemoryNode(
    val memory: MemoryEntity,
    val tags: List<String>,
    val region: BrainRegion,
    val consolidationStage: ConsolidationStage,
    val synapticStrength: Float, // [0.15f..1.0f]
    val retentionScore: Float,   // [0.10f..1.0f] Ebbinghaus retention trace
    val salienceScore: Float,    // [0.10f..1.0f] emotional/pinned salience
    val firingRateHz: Float,     // [0.6f..6.5f] intrinsic pulse speed
    val degree: Int,
    val anatomicalX: Float,      // [0.10f..0.90f] mapped to brain region silhouette
    val anatomicalY: Float,      // [0.12f..0.86f] mapped to brain region silhouette
    val dendriteSeed: Int
)

data class SynapticAxon(
    val fromId: String,
    val toId: String,
    val synapticWeight: Float, // [0.18f..1.0f]
    val pathwayType: PathwayType,
    val sharedTags: List<String>,
    val sharedTerms: List<String>
)

data class RegionActivityStat(
    val region: BrainRegion,
    val neuronCount: Int,
    val meanStrength: Float,
    val ratio: Float
)

data class SpreadingActivationResult(
    val sourceId: String,
    val activationsById: Map<String, Float>, // nodeId -> [0f..1f]
    val hopById: Map<String, Int>            // nodeId -> 0 (source), 1, 2
)

data class NeuroMemoryNetwork(
    val neurons: List<NeuralMemoryNode>,
    val axons: List<SynapticAxon>,
    val regionStats: List<RegionActivityStat>,
    val tagStats: List<TagClusterStat>,
    val totalMemoryCount: Int,
    val pinnedCount: Int,
    val consolidatedCount: Int,
    val meanPlasticity: Float,
    val dominantBand: BrainwaveBand
)

/**
 * Pure, deterministic, in-memory neurological memory model.
 * Computes cortical region assignment, Ebbinghaus retention & LTP consolidation,
 * Hebbian synaptic pathways (shared tags, associative keywords, temporal co-encoding),
 * anatomical cortex layout, and Collins-Loftus spreading activation cascades.
 *
 * Zero Android dependencies, zero disk/network I/O, zero logging of memory contents.
 */
object NeuroMemoryModel {

    private const val GOLDEN_ANGLE = 2.399963229728653
    private const val ONE_DAY_MS = 86_400_000.0
    private const val TEMPORAL_WINDOW_MS = 6L * 3_600_000L // 6-hour episodic binding window

    private val PREFRONTAL_KEYWORDS = setOf(
        "plan", "plans", "goal", "goals", "task", "tasks", "todo", "work", "project",
        "code", "coding", "design", "build", "decision", "focus", "schedule", "strategy",
        "debug", "architecture", "feature", "android", "kotlin", "ui", "ux", "action"
    )

    private val AMYGDALA_KEYWORDS = setOf(
        "family", "love", "starcity", "lounge", "mama", "merlin", "friend", "friends",
        "heart", "feeling", "feelings", "gratitude", "thankful", "joy", "hope", "trust",
        "cherished", "home", "roost", "porch", "pigeon", "bond", "care", "warm", "promise"
    )

    private val HIPPOCAMPUS_KEYWORDS = setOf(
        "dream", "dream-log", "morning-report", "rem", "overnight", "journal", "diary",
        "event", "today", "yesterday", "trip", "visit", "conversation", "moment", "story",
        "episode", "encounter", "experience", "memory", "timeline"
    )

    private val NEOCORTEX_KEYWORDS = setOf(
        "fact", "facts", "knowledge", "reference", "concept", "science", "history", "book",
        "music", "art", "language", "definition", "guide", "research", "theory", "math",
        "neuro", "biology", "physics", "system", "wiki", "summary", "principle", "model"
    )

    private val STOP_WORDS = setOf(
        "this", "that", "with", "from", "have", "were", "been", "they", "them", "their",
        "about", "into", "over", "after", "before", "where", "when", "what", "which",
        "while", "there", "here", "just", "very", "more", "some", "also", "only", "your",
        "mine", "ours", "will", "would", "could", "should", "than", "then", "does", "done",
        "made", "make", "like", "know", "really", "still", "because", "through", "between"
    )

    fun extractLexicalTerms(title: String, body: String): Set<String> {
        val raw = "$title $body".lowercase(Locale.US)
        val result = LinkedHashSet<String>()
        val token = StringBuilder()
        for (ch in raw) {
            if (ch.isLetterOrDigit() || ch == '-') {
                token.append(ch)
            } else if (token.isNotEmpty()) {
                val word = token.toString().trim('-')
                if (word.length >= 4 && word !in STOP_WORDS && !word.all { it.isDigit() }) {
                    result.add(word)
                }
                token.setLength(0)
            }
        }
        if (token.isNotEmpty()) {
            val word = token.toString().trim('-')
            if (word.length >= 4 && word !in STOP_WORDS && !word.all { it.isDigit() }) {
                result.add(word)
            }
        }
        return result
    }

    fun classifyRegion(
        memory: MemoryEntity,
        tags: List<String>,
        nowMs: Long
    ): BrainRegion {
        if (RoostFeatures.isDreamLogMemory(memory)) {
            return BrainRegion.HIPPOCAMPUS
        }

        val tagSet = tags.toSet()
        val terms = extractLexicalTerms(memory.title, memory.body)
        val combined = tagSet + terms

        var prefrontalScore = combined.count { it in PREFRONTAL_KEYWORDS } * 2.0
        var amygdalaScore = combined.count { it in AMYGDALA_KEYWORDS } * 2.1
        var hippocampusScore = combined.count { it in HIPPOCAMPUS_KEYWORDS } * 2.0
        var neocortexScore = combined.count { it in NEOCORTEX_KEYWORDS } * 2.0

        // Tag hits carry stronger semantic weight than body mentions
        prefrontalScore += tagSet.count { it in PREFRONTAL_KEYWORDS } * 1.5
        amygdalaScore += tagSet.count { it in AMYGDALA_KEYWORDS } * 1.6
        hippocampusScore += tagSet.count { it in HIPPOCAMPUS_KEYWORDS } * 1.5
        neocortexScore += tagSet.count { it in NEOCORTEX_KEYWORDS } * 1.5

        val ageDays = max(0.0, (nowMs - memory.updatedAt).toDouble() / ONE_DAY_MS)

        if (memory.pinned) {
            amygdalaScore += 1.4
            neocortexScore += 0.9
        }
        when {
            ageDays <= 1.5 -> {
                hippocampusScore += 0.9
                prefrontalScore += 0.6
            }
            ageDays <= 7.0 -> {
                prefrontalScore += 0.7
            }
            else -> {
                neocortexScore += 1.3
            }
        }

        val best = maxOf(prefrontalScore, amygdalaScore, hippocampusScore, neocortexScore)
        if (best <= 0.0) {
            return if (memory.pinned) BrainRegion.AMYGDALA else BrainRegion.NEOCORTEX
        }
        return when (best) {
            amygdalaScore -> BrainRegion.AMYGDALA
            hippocampusScore -> BrainRegion.HIPPOCAMPUS
            prefrontalScore -> BrainRegion.PREFRONTAL
            else -> BrainRegion.NEOCORTEX
        }
    }

    /**
     * Ebbinghaus memory trace retention R(t) = exp(-ageDays / stabilityDays),
     * modulated by Long-Term Potentiation (pinning) and synaptic connectivity (degree).
     */
    fun computeRetention(
        memory: MemoryEntity,
        degree: Int,
        nowMs: Long
    ): Float {
        val ageDays = max(0.0, (nowMs - memory.updatedAt).toDouble() / ONE_DAY_MS)
        val baseStabilityDays = if (memory.pinned) 90.0 else 14.0
        val connectivityBonusDays = degree.coerceAtMost(8) * 6.5
        val richnessBonusDays = (memory.body.length.coerceAtMost(600) / 150.0) * 3.0
        val stability = baseStabilityDays + connectivityBonusDays + richnessBonusDays
        val raw = exp(-ageDays / stability)
        return raw.toFloat().coerceIn(0.15f, 1.0f)
    }

    fun buildNetwork(
        memories: List<MemoryEntity>,
        selectedRegion: BrainRegion? = null,
        selectedTag: String? = null,
        pinnedOnly: Boolean = false,
        remReplayActive: Boolean = false,
        nowMs: Long = System.currentTimeMillis()
    ): NeuroMemoryNetwork {
        // Global tag stats & region classification across all memories
        val tagCounts = HashMap<String, Int>()
        val parsedTagsById = HashMap<String, List<String>>(memories.size)
        val regionById = HashMap<String, BrainRegion>(memories.size)
        var totalPinned = 0

        memories.forEach { mem ->
            if (mem.pinned) totalPinned++
            val tags = MemoryGraphEngine.parseTags(mem.tags)
            parsedTagsById[mem.id] = tags
            tags.forEach { tag -> tagCounts[tag] = (tagCounts[tag] ?: 0) + 1 }
            regionById[mem.id] = classifyRegion(mem, tags, nowMs)
        }

        val maxTagCount = tagCounts.values.maxOrNull()?.coerceAtLeast(1) ?: 1
        val tagStats = tagCounts.entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
            .map { (tag, count) ->
                TagClusterStat(
                    tag = tag,
                    count = count,
                    ratio = count.toFloat() / maxTagCount.toFloat()
                )
            }

        // Compute global region counts before filtering so region bars stay informative
        val globalRegionBuckets = BrainRegion.entries.associateWith { ArrayList<MemoryEntity>() }
        memories.forEach { mem ->
            val r = regionById[mem.id] ?: BrainRegion.NEOCORTEX
            globalRegionBuckets[r]?.add(mem)
        }
        val maxRegionCount = globalRegionBuckets.values.maxOfOrNull { it.size }?.coerceAtLeast(1) ?: 1

        val normalizedSelectedTag = selectedTag?.trim()?.lowercase(Locale.US)?.takeIf { it.isNotEmpty() }

        val visibleMemories = memories
            .filter { mem ->
                val pinOk = !pinnedOnly || mem.pinned
                val regionOk = selectedRegion == null || regionById[mem.id] == selectedRegion
                val tagOk = normalizedSelectedTag == null ||
                    (parsedTagsById[mem.id]?.contains(normalizedSelectedTag) == true)
                pinOk && regionOk && tagOk
            }
            .sortedWith(
                compareByDescending<MemoryEntity> { it.pinned }
                    .thenByDescending { it.updatedAt }
                    .thenBy { it.id }
            )

        if (visibleMemories.isEmpty()) {
            val emptyRegionStats = BrainRegion.entries.map { region ->
                val count = globalRegionBuckets[region]?.size ?: 0
                RegionActivityStat(
                    region = region,
                    neuronCount = count,
                    meanStrength = if (count > 0) 0.5f else 0f,
                    ratio = count.toFloat() / maxRegionCount.toFloat()
                )
            }
            return NeuroMemoryNetwork(
                neurons = emptyList(),
                axons = emptyList(),
                regionStats = emptyRegionStats,
                tagStats = tagStats,
                totalMemoryCount = memories.size,
                pinnedCount = totalPinned,
                consolidatedCount = 0,
                meanPlasticity = 0f,
                dominantBand = if (remReplayActive) BrainwaveBand.THETA else BrainwaveBand.DELTA
            )
        }

        // Build Hebbian synaptic pathways: shared tags + associative terms + temporal co-encoding
        val tagSets = visibleMemories.associate { it.id to (parsedTagsById[it.id]?.toSet() ?: emptySet()) }
        val termSets = visibleMemories.associate { it.id to extractLexicalTerms(it.title, it.body) }
        val axons = ArrayList<SynapticAxon>()
        val degreeMap = HashMap<String, Int>(visibleMemories.size)
        val weightSumMap = HashMap<String, Float>(visibleMemories.size)

        for (i in visibleMemories.indices) {
            val a = visibleMemories[i]
            val tagsA = tagSets[a.id].orEmpty()
            val termsA = termSets[a.id].orEmpty()

            for (j in (i + 1) until visibleMemories.size) {
                val b = visibleMemories[j]
                val tagsB = tagSets[b.id].orEmpty()
                val termsB = termSets[b.id].orEmpty()

                val sharedTags = if (tagsA.isNotEmpty() && tagsB.isNotEmpty()) {
                    tagsA.intersect(tagsB).sorted()
                } else {
                    emptyList()
                }

                val sharedTerms = if (termsA.isNotEmpty() && termsB.isNotEmpty()) {
                    termsA.intersect(termsB).filterNot { it in sharedTags }.sorted().take(4)
                } else {
                    emptyList()
                }

                val timeDeltaMs = abs(a.updatedAt - b.updatedAt)
                val temporalLink = timeDeltaMs <= TEMPORAL_WINDOW_MS

                // Require at least 1 shared tag, OR >=2 shared meaningful terms, OR temporal co-encoding with >=1 shared term/same region
                val sameRegion = regionById[a.id] == regionById[b.id]
                val hasAssociative = sharedTerms.size >= 2
                val hasTemporalBinding = temporalLink && (sharedTerms.isNotEmpty() || sameRegion)

                if (sharedTags.isEmpty() && !hasAssociative && !hasTemporalBinding) continue

                val tagContribution = min(0.70f, sharedTags.size * 0.34f)
                val termContribution = min(0.42f, sharedTerms.size * 0.14f)
                val temporalContribution = if (hasTemporalBinding) 0.22f else 0f
                val ltpContribution = if (a.pinned && b.pinned) 0.14f else if (a.pinned || b.pinned) 0.06f else 0f

                val synapticWeight = (0.14f + tagContribution + termContribution + temporalContribution + ltpContribution)
                    .coerceIn(0.18f, 1.0f)

                val activeMechanisms = listOf(
                    sharedTags.isNotEmpty(),
                    hasAssociative,
                    hasTemporalBinding
                ).count { it }

                val pathwayType = when {
                    activeMechanisms >= 2 -> PathwayType.HYBRID
                    sharedTags.isNotEmpty() -> PathwayType.SHARED_TAG
                    hasAssociative -> PathwayType.ASSOCIATIVE
                    else -> PathwayType.TEMPORAL
                }

                axons.add(
                    SynapticAxon(
                        fromId = a.id,
                        toId = b.id,
                        synapticWeight = synapticWeight,
                        pathwayType = pathwayType,
                        sharedTags = sharedTags,
                        sharedTerms = sharedTerms
                    )
                )
                degreeMap[a.id] = (degreeMap[a.id] ?: 0) + 1
                degreeMap[b.id] = (degreeMap[b.id] ?: 0) + 1
                weightSumMap[a.id] = (weightSumMap[a.id] ?: 0f) + synapticWeight
                weightSumMap[b.id] = (weightSumMap[b.id] ?: 0f) + synapticWeight
            }
        }

        // Compute anatomical cortex coordinates anchored inside each neuron's brain region
        val n = visibleMemories.size
        val xs = DoubleArray(n)
        val ys = DoubleArray(n)
        val regionOffsets = HashMap<BrainRegion, Int>()

        visibleMemories.forEachIndexed { idx, mem ->
            val region = regionById[mem.id] ?: BrainRegion.NEOCORTEX
            val localIndex = regionOffsets[region] ?: 0
            regionOffsets[region] = localIndex + 1

            if (n == 1) {
                xs[idx] = region.anchorX.toDouble()
                ys[idx] = region.anchorY.toDouble()
            } else {
                val angle = localIndex * GOLDEN_ANGLE - PI / 2.0
                val ringFactor = if (localIndex == 0) 0.12 else min(1.0, 0.34 + (localIndex * 0.15))
                xs[idx] = (region.anchorX + cos(angle) * region.spreadX * ringFactor).coerceIn(0.11, 0.89)
                ys[idx] = (region.anchorY + sin(angle) * region.spreadY * ringFactor).coerceIn(0.14, 0.84)
            }
        }

        // Gentle deterministic relaxation preserving anatomical lobe anchors while avoiding soma overlap
        if (n > 1) {
            val indexById = visibleMemories.withIndex().associate { it.value.id to it.index }
            val iterations = 28
            val repulsion = 0.0028
            val axonAttraction = 0.028
            val lobeAnchorGravity = 0.095

            repeat(iterations) {
                val dx = DoubleArray(n)
                val dy = DoubleArray(n)

                for (i in 0 until n) {
                    for (j in (i + 1) until n) {
                        var vx = xs[i] - xs[j]
                        var vy = ys[i] - ys[j]
                        var dist = hypot(vx, vy)
                        if (dist < 0.001) {
                            vx = 0.001 * (i + 1)
                            vy = -0.001 * (j + 1)
                            dist = hypot(vx, vy)
                        }
                        val force = repulsion / (dist * dist)
                        val fx = (vx / dist) * force
                        val fy = (vy / dist) * force
                        dx[i] += fx
                        dy[i] += fy
                        dx[j] -= fx
                        dy[j] -= fy
                    }
                }

                axons.forEach { axon ->
                    val i = indexById[axon.fromId] ?: return@forEach
                    val j = indexById[axon.toId] ?: return@forEach
                    val vx = xs[j] - xs[i]
                    val vy = ys[j] - ys[i]
                    val dist = hypot(vx, vy)
                    val sameLobe = regionById[axon.fromId] == regionById[axon.toId]
                    val idealDist = if (sameLobe) 0.11 else 0.28
                    if (dist > 0.001) {
                        val pull = (dist - idealDist) * axonAttraction * axon.synapticWeight
                        val fx = (vx / dist) * pull
                        val fy = (vy / dist) * pull
                        dx[i] += fx
                        dy[i] += fy
                        dx[j] -= fx
                        dy[j] -= fy
                    }
                }

                for (i in 0 until n) {
                    val region = regionById[visibleMemories[i].id] ?: BrainRegion.NEOCORTEX
                    dx[i] += (region.anchorX - xs[i]) * lobeAnchorGravity
                    dy[i] += (region.anchorY - ys[i]) * lobeAnchorGravity
                }

                for (i in 0 until n) {
                    xs[i] = (xs[i] + dx[i].coerceIn(-0.032, 0.032)).coerceIn(0.10, 0.90)
                    ys[i] = (ys[i] + dy[i].coerceIn(-0.032, 0.032)).coerceIn(0.13, 0.85)
                }
            }
        }

        // Build final NeuralMemoryNode objects
        var consolidatedCount = 0
        var plasticityTotal = 0f
        val neurons = visibleMemories.mapIndexed { idx, mem ->
            val tags = parsedTagsById[mem.id].orEmpty()
            val region = regionById[mem.id] ?: BrainRegion.NEOCORTEX
            val degree = degreeMap[mem.id] ?: 0
            val retention = computeRetention(mem, degree, nowMs)
            val salience = (
                (if (mem.pinned) 0.45f else 0.14f) +
                    (if (region == BrainRegion.AMYGDALA) 0.25f else 0.08f) +
                    min(0.28f, (weightSumMap[mem.id] ?: 0f) * 0.12f)
                ).coerceIn(0.15f, 1.0f)

            val connectivityFactor = min(1f, degree / 4f)
            val synapticStrength = (
                retention * 0.42f +
                    salience * 0.34f +
                    connectivityFactor * 0.24f
                ).coerceIn(0.18f, 1.0f)

            val stage = when {
                mem.pinned || synapticStrength >= 0.72f -> ConsolidationStage.CONSOLIDATED
                degree >= 1 || synapticStrength >= 0.48f -> ConsolidationStage.CONSOLIDATING
                else -> ConsolidationStage.LABILE
            }
            if (stage == ConsolidationStage.CONSOLIDATED) consolidatedCount++
            plasticityTotal += synapticStrength

            val firingRateHz = (0.8f + synapticStrength * 3.4f + (if (region == BrainRegion.PREFRONTAL) 0.8f else 0f))
                .coerceIn(0.6f, 6.5f)

            NeuralMemoryNode(
                memory = mem,
                tags = tags,
                region = region,
                consolidationStage = stage,
                synapticStrength = synapticStrength,
                retentionScore = retention,
                salienceScore = salience,
                firingRateHz = firingRateHz,
                degree = degree,
                anatomicalX = xs[idx].toFloat().coerceIn(0.10f, 0.90f),
                anatomicalY = ys[idx].toFloat().coerceIn(0.13f, 0.85f),
                dendriteSeed = mem.id.hashCode()
            )
        }

        val visibleByRegion = neurons.groupBy { it.region }
        val regionStats = BrainRegion.entries.map { region ->
            val globalCount = globalRegionBuckets[region]?.size ?: 0
            val localNodes = visibleByRegion[region].orEmpty()
            val meanStr = if (localNodes.isNotEmpty()) {
                localNodes.map { it.synapticStrength }.average().toFloat()
            } else {
                0f
            }
            RegionActivityStat(
                region = region,
                neuronCount = globalCount,
                meanStrength = meanStr,
                ratio = globalCount.toFloat() / maxRegionCount.toFloat()
            )
        }

        val meanPlasticity = if (neurons.isNotEmpty()) plasticityTotal / neurons.size else 0f
        val dominantBand = when {
            remReplayActive -> BrainwaveBand.THETA
            meanPlasticity >= 0.72f && axons.size >= neurons.size -> BrainwaveBand.GAMMA
            meanPlasticity >= 0.50f -> BrainwaveBand.ALPHA
            neurons.isNotEmpty() -> BrainwaveBand.THETA
            else -> BrainwaveBand.DELTA
        }

        return NeuroMemoryNetwork(
            neurons = neurons,
            axons = axons,
            regionStats = regionStats,
            tagStats = tagStats,
            totalMemoryCount = memories.size,
            pinnedCount = totalPinned,
            consolidatedCount = consolidatedCount,
            meanPlasticity = meanPlasticity,
            dominantBand = dominantBand
        )
    }

    /**
     * Simulates Collins & Loftus spreading activation from [sourceId] across weighted synaptic axons
     * up to 2 synaptic hops, attenuating energy by [hopDecay] and pathway synaptic weight.
     */
    fun computeSpreadingActivation(
        network: NeuroMemoryNetwork,
        sourceId: String,
        hopDecay: Float = 0.76f,
        activationThreshold: Float = 0.14f
    ): SpreadingActivationResult {
        if (network.neurons.none { it.memory.id == sourceId }) {
            return SpreadingActivationResult(sourceId, emptyMap(), emptyMap())
        }

        val adjacency = HashMap<String, MutableList<Pair<String, Float>>>()
        network.axons.forEach { axon ->
            adjacency.getOrPut(axon.fromId) { ArrayList() }.add(axon.toId to axon.synapticWeight)
            adjacency.getOrPut(axon.toId) { ArrayList() }.add(axon.fromId to axon.synapticWeight)
        }

        val activations = HashMap<String, Float>()
        val hops = HashMap<String, Int>()
        activations[sourceId] = 1.0f
        hops[sourceId] = 0

        // Hop 1: direct post-synaptic partners
        val hop1Candidates = adjacency[sourceId].orEmpty()
        val hop1Fired = ArrayList<Pair<String, Float>>()
        hop1Candidates.forEach { (neighborId, weight) ->
            val signal = (1.0f * hopDecay * (0.45f + 0.55f * weight)).coerceIn(0f, 0.95f)
            if (signal >= activationThreshold) {
                val prev = activations[neighborId] ?: 0f
                if (signal > prev) {
                    activations[neighborId] = signal
                    hops[neighborId] = 1
                }
                hop1Fired.add(neighborId to signal)
            }
        }

        // Hop 2: associative cascade
        hop1Fired.forEach { (midId, midSignal) ->
            adjacency[midId].orEmpty().forEach { (secondId, weight) ->
                if (secondId == sourceId) return@forEach
                val signal = (midSignal * hopDecay * (0.40f + 0.60f * weight)).coerceIn(0f, 0.75f)
                if (signal >= activationThreshold) {
                    val prev = activations[secondId] ?: 0f
                    if (signal > prev) {
                        activations[secondId] = signal
                        if (hops[secondId] == null) {
                            hops[secondId] = 2
                        }
                    }
                }
            }
        }

        return SpreadingActivationResult(
            sourceId = sourceId,
            activationsById = activations,
            hopById = hops
        )
    }
}
