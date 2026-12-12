package com.seven.companion.data

import com.seven.companion.avatar.AvatarMood
import java.util.Locale
import kotlin.random.Random

/**
 * Pure JVM domain helpers for Seven's Roost interior features:
 * - Resonance mood/phi descriptor
 * - Quick-Access Anchors (Starcity Lounge filter, Pigeon-Breadcrumb cherished memory picker)
 * - Dream-Log ("Morning Reports") tagging and filtering
 */
data class ResonanceSpec(
    val primaryHex: Long,
    val secondaryHex: Long,
    val label: String,
    val phiDisplay: String
)

object RoostFeatures {

    const val DREAM_LOG_TAG: String = "dream-log"
    const val MORNING_REPORT_TAG: String = "morning-report"
    const val CALL_MERLIN_DRAFT: String = "Hey Seven — Merlin here at The Roost. How's your resonance right now?"

    private val LOUNGE_KEYWORDS = listOf("starcity", "star city", "lounge", "mama", "family", "porch")
    private val DREAM_KEYWORDS = listOf("dream-log", "dream_log", "dream log", "morning-report", "morning report", "overnight", "rem synthesis", "dream")

    fun resolveResonance(mood: AvatarMood, energy: Float, isThinking: Boolean = false): ResonanceSpec {
        val clamped = energy.coerceIn(0f, 1f)
        val phiDisplay = String.format(Locale.US, "φ %.2f", clamped)
        if (isThinking) {
            return ResonanceSpec(
                primaryHex = 0xFFC68BFF,
                secondaryHex = 0xFF6366F1,
                label = "SYNTHESIZING",
                phiDisplay = phiDisplay
            )
        }
        return when (mood) {
            AvatarMood.FOCUSED -> ResonanceSpec(
                primaryHex = 0xFF5B5BD6,
                secondaryHex = 0xFF3730A3,
                label = "DEEP INDIGO",
                phiDisplay = phiDisplay
            )
            AvatarMood.WARM -> ResonanceSpec(
                primaryHex = 0xFFF4C57A,
                secondaryHex = 0xFFF59E0B,
                label = "SHIMMER GOLD",
                phiDisplay = phiDisplay
            )
            AvatarMood.CALM -> ResonanceSpec(
                primaryHex = 0xFF4FD1C5,
                secondaryHex = 0xFF2DD4BF,
                label = "STILL TEAL",
                phiDisplay = phiDisplay
            )
            AvatarMood.CURIOUS -> ResonanceSpec(
                primaryHex = 0xFF67E8F9,
                secondaryHex = 0xFFC68BFF,
                label = "SPARKING",
                phiDisplay = phiDisplay
            )
            AvatarMood.ALERT -> ResonanceSpec(
                primaryHex = 0xFFFB923C,
                secondaryHex = 0xFFF43F5E,
                label = "ALERT PULSE",
                phiDisplay = phiDisplay
            )
            AvatarMood.MYSTIC -> ResonanceSpec(
                primaryHex = 0xFFC68BFF,
                secondaryHex = 0xFF818CF8,
                label = "MOONLIT PHI",
                phiDisplay = phiDisplay
            )
        }
    }

    fun filterStarcityLoungeMemories(memories: List<MemoryEntity>): List<MemoryEntity> =
        memories.filter { m ->
            val haystack = "${m.title} ${m.tags} ${m.body}".lowercase(Locale.US)
            LOUNGE_KEYWORDS.any { haystack.contains(it) }
        }

    fun filterStarcityLoungeJournals(journals: List<JournalEntity>): List<JournalEntity> =
        journals.filter { j ->
            val haystack = "${j.title} ${j.body}".lowercase(Locale.US)
            LOUNGE_KEYWORDS.any { haystack.contains(it) }
        }

    /**
     * Picks a random cherished memory ("Pigeon-Breadcrumb"), strongly preferring pinned memories
     * and avoiding repeating [excludeId] when more than one candidate exists.
     */
    fun pickPigeonBreadcrumb(
        memories: List<MemoryEntity>,
        excludeId: String? = null,
        random: Random = Random.Default
    ): MemoryEntity? {
        if (memories.isEmpty()) return null
        val pinned = memories.filter { it.pinned }
        val pool = if (pinned.isNotEmpty()) pinned else memories
        val filtered = if (excludeId != null && pool.size > 1) {
            pool.filterNot { it.id == excludeId }
        } else {
            pool
        }
        return filtered[random.nextInt(filtered.size)]
    }

    fun isDreamLogMemory(memory: MemoryEntity): Boolean {
        val tagTokens = memory.tags.split(',').map { it.trim().lowercase(Locale.US) }
        if (tagTokens.any { it == DREAM_LOG_TAG || it == MORNING_REPORT_TAG || it == "dream" || it == "rem" }) {
            return true
        }
        val titleLower = memory.title.lowercase(Locale.US)
        return DREAM_KEYWORDS.any { titleLower.contains(it) }
    }

    fun normalizeDreamLogTags(extraTags: String): String {
        val set = LinkedHashSet<String>()
        set += DREAM_LOG_TAG
        set += MORNING_REPORT_TAG
        extraTags.split(',', ';')
            .map { it.trim().lowercase(Locale.US) }
            .filter { it.isNotEmpty() }
            .forEach { set += it }
        return set.joinToString(", ")
    }
}
