package com.seven.companion

import com.seven.companion.data.MemoryEntity
import com.seven.companion.ui.visualization.BrainRegion
import com.seven.companion.ui.visualization.BrainwaveBand
import com.seven.companion.ui.visualization.ConsolidationStage
import com.seven.companion.ui.visualization.NeuroMemoryModel
import com.seven.companion.ui.visualization.PathwayType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NeuroMemoryModelTest {

    private val nowMs = 1_765_500_000_000L
    private val oneHourMs = 3_600_000L
    private val oneDayMs = 86_400_000L

    private fun memory(
        id: String,
        title: String,
        body: String = "Notes for $title",
        tags: String = "",
        pinned: Boolean = false,
        updatedAt: Long = nowMs
    ) = MemoryEntity(
        id = id,
        title = title,
        body = body,
        tags = tags,
        pinned = pinned,
        createdAt = updatedAt,
        updatedAt = updatedAt
    )

    @Test
    fun classifiesMemoriesIntoDistinctCorticalRegions() {
        val dream = memory("m1", "Morning Report", "REM synthesis notes", tags = "dream-log, morning-report")
        val bond = memory("m2", "Starcity Porch", "Warm family gratitude with Merlin", tags = "family, starcity", pinned = true)
        val plan = memory("m3", "Compose Build Plan", "Sprint goal and Kotlin task focus", tags = "plan, kotlin, work")
        val fact = memory(
            "m4",
            "Synaptic Plasticity Reference",
            "Hebbian learning principle and long-term potentiation science guide",
            tags = "science, reference",
            updatedAt = nowMs - 20L * oneDayMs
        )

        assertEquals(BrainRegion.HIPPOCAMPUS, NeuroMemoryModel.classifyRegion(dream, listOf("dream-log", "morning-report"), nowMs))
        assertEquals(BrainRegion.AMYGDALA, NeuroMemoryModel.classifyRegion(bond, listOf("family", "starcity"), nowMs))
        assertEquals(BrainRegion.PREFRONTAL, NeuroMemoryModel.classifyRegion(plan, listOf("plan", "kotlin", "work"), nowMs))
        assertEquals(BrainRegion.NEOCORTEX, NeuroMemoryModel.classifyRegion(fact, listOf("science", "reference"), nowMs))
    }

    @Test
    fun modelsEbbinghausRetentionAndLtpConsolidation() {
        val recentUnpinned = memory("r1", "Fresh Note", updatedAt = nowMs - oneHourMs)
        val staleUnpinned = memory("s1", "Old Note", updatedAt = nowMs - 30L * oneDayMs)
        val stalePinned = memory("p1", "Pinned Engram", pinned = true, updatedAt = nowMs - 30L * oneDayMs)

        val recentRet = NeuroMemoryModel.computeRetention(recentUnpinned, degree = 0, nowMs = nowMs)
        val staleRet = NeuroMemoryModel.computeRetention(staleUnpinned, degree = 0, nowMs = nowMs)
        val pinnedRet = NeuroMemoryModel.computeRetention(stalePinned, degree = 0, nowMs = nowMs)

        assertTrue(recentRet > staleRet)
        assertTrue(pinnedRet > staleRet)
        assertTrue(recentRet in 0.15f..1.0f)
        assertTrue(staleRet in 0.15f..1.0f)
        assertTrue(pinnedRet in 0.15f..1.0f)

        val net = NeuroMemoryModel.buildNetwork(listOf(recentUnpinned, staleUnpinned, stalePinned), nowMs = nowMs)
        val pinnedNode = net.neurons.first { it.memory.id == "p1" }
        assertEquals(ConsolidationStage.CONSOLIDATED, pinnedNode.consolidationStage)
    }

    @Test
    fun wiresHebbianAxonsAcrossSharedTagsSemanticTermsAndTemporalBinding() {
        val a = memory("a", "Kotlin Architecture", "Modular Compose navigation design", tags = "android, compose", updatedAt = nowMs)
        val b = memory("b", "Compose Canvas", "Custom Compose graphics design", tags = "compose", updatedAt = nowMs - 10L * oneDayMs)
        val c = memory("c", "Navigation Architecture", "Modular Compose navigation patterns", tags = "", updatedAt = nowMs - 20L * oneDayMs)
        val d = memory("d", "Same Evening Work", "Project sprint milestone", tags = "work", updatedAt = nowMs - oneHourMs)
        val e = memory("e", "Same Evening Sprint", "Project sprint review", tags = "work", updatedAt = nowMs - 2L * oneHourMs)

        val net = NeuroMemoryModel.buildNetwork(listOf(a, b, c, d, e), nowMs = nowMs)

        val ab = net.axons.firstOrNull { setOf(it.fromId, it.toId) == setOf("a", "b") }
        assertNotNull(ab)
        assertTrue(ab!!.sharedTags.contains("compose"))
        assertTrue(ab.synapticWeight in 0.18f..1.0f)

        // Untaggged 'c' still wires to 'a' via associative lexical terms ("architecture", "modular", "compose", "navigation")
        val ac = net.axons.firstOrNull { setOf(it.fromId, it.toId) == setOf("a", "c") }
        assertNotNull(ac)
        assertEquals(PathwayType.ASSOCIATIVE, ac!!.pathwayType)
        assertTrue(ac.sharedTerms.size >= 2)

        // Temporally co-encoded + shared tag + shared terms -> HYBRID pathway
        val de = net.axons.firstOrNull { setOf(it.fromId, it.toId) == setOf("d", "e") }
        assertNotNull(de)
        assertEquals(PathwayType.HYBRID, de!!.pathwayType)
    }

    @Test
    fun computesTwoHopSpreadingActivationCascade() {
        val n1 = memory("n1", "Root", tags = "alpha", pinned = true, updatedAt = nowMs)
        val n2 = memory("n2", "Hop One", tags = "alpha, beta", updatedAt = nowMs - 5L * oneDayMs)
        val n3 = memory("n3", "Hop Two", tags = "beta", updatedAt = nowMs - 10L * oneDayMs)
        val n4 = memory("n4", "Isolated", tags = "omega", updatedAt = nowMs - 30L * oneDayMs)

        val net = NeuroMemoryModel.buildNetwork(listOf(n1, n2, n3, n4), nowMs = nowMs)
        val cascade = NeuroMemoryModel.computeSpreadingActivation(net, sourceId = "n1")

        assertEquals(1.0f, cascade.activationsById["n1"] ?: 0f, 0.001f)
        assertEquals(0, cascade.hopById["n1"])

        val act2 = cascade.activationsById["n2"] ?: 0f
        val act3 = cascade.activationsById["n3"] ?: 0f
        assertTrue("Hop 1 should fire strongly", act2 > 0.3f)
        assertEquals(1, cascade.hopById["n2"])
        assertTrue("Hop 2 should activate below hop 1", act3 > 0.14f && act3 < act2)
        assertEquals(2, cascade.hopById["n3"])
        assertFalse("Disconnected neuron must not activate", cascade.activationsById.containsKey("n4"))
    }

    @Test
    fun enforcesAnatomicalBoundsRegionFilteringAndRemThetaBand() {
        val items = listOf(
            memory("h1", "Dream Recall", "Overnight REM report", tags = "dream-log", updatedAt = nowMs),
            memory("p1", "Build Goal", "Kotlin architecture task", tags = "plan, kotlin", updatedAt = nowMs - oneDayMs),
            memory("a1", "Family Anchor", "Warm Starcity lounge memory", tags = "family", pinned = true, updatedAt = nowMs - 2L * oneDayMs),
            memory("n1", "Biology Notes", "Long-term science reference", tags = "science, reference", updatedAt = nowMs - 25L * oneDayMs)
        )

        val full = NeuroMemoryModel.buildNetwork(items, remReplayActive = true, nowMs = nowMs)
        assertEquals(4, full.neurons.size)
        assertEquals(BrainwaveBand.THETA, full.dominantBand)
        full.neurons.forEach { node ->
            assertTrue(node.anatomicalX in 0.10f..0.90f)
            assertTrue(node.anatomicalY in 0.13f..0.85f)
            assertTrue(node.anatomicalX.isFinite() && node.anatomicalY.isFinite())
            assertTrue(node.synapticStrength in 0.18f..1.0f)
        }

        val filtered = NeuroMemoryModel.buildNetwork(items, selectedRegion = BrainRegion.HIPPOCAMPUS, nowMs = nowMs)
        assertEquals(1, filtered.neurons.size)
        assertEquals("h1", filtered.neurons.first().memory.id)
        // Global region stats stay populated for all 4 regions
        assertEquals(4, filtered.regionStats.size)
        assertEquals(4, filtered.totalMemoryCount)

        val empty = NeuroMemoryModel.buildNetwork(emptyList(), nowMs = nowMs)
        assertTrue(empty.neurons.isEmpty())
        assertTrue(empty.axons.isEmpty())
        assertEquals(BrainwaveBand.DELTA, empty.dominantBand)
    }
}
