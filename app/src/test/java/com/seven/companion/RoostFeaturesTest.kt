package com.seven.companion

import com.seven.companion.avatar.AvatarConfig
import com.seven.companion.avatar.AvatarMood
import com.seven.companion.avatar.HapticDirectiveParser
import com.seven.companion.avatar.HapticPattern
import com.seven.companion.data.JournalEntity
import com.seven.companion.data.MemoryEntity
import com.seven.companion.data.RoostFeatures
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class RoostFeaturesTest {

    @Test
    fun resolvesDistinctResonanceColorsAndPhiDisplayPerMood() {
        val focused = RoostFeatures.resolveResonance(AvatarMood.FOCUSED, 0.72f)
        val warm = RoostFeatures.resolveResonance(AvatarMood.WARM, 0.90f)
        val calm = RoostFeatures.resolveResonance(AvatarMood.CALM, 0.45f)
        val thinking = RoostFeatures.resolveResonance(AvatarMood.FOCUSED, 0.72f, isThinking = true)

        assertEquals("DEEP INDIGO", focused.label)
        assertEquals("φ 0.72", focused.phiDisplay)
        assertEquals("SHIMMER GOLD", warm.label)
        assertEquals("STILL TEAL", calm.label)
        assertEquals("SYNTHESIZING", thinking.label)
        assertNotEquals(focused.primaryHex, warm.primaryHex)
    }

    @Test
    fun hapticDirectiveAlwaysStripsTagAndRespectsOffGate() {
        val raw = "I'm right here with you. [[haptic: heartbeat]]"

        val whenOff = HapticDirectiveParser.parseAndStrip(raw, allowHaptics = false)
        assertTrue(whenOff.directiveFound)
        assertEquals("I'm right here with you.", whenOff.cleanedText)
        assertEquals(HapticPattern.HEARTBEAT, whenOff.requestedPattern)
        assertNull(whenOff.allowedPattern)
        assertNull(
            HapticDirectiveParser.resolveReplyHaptic(
                parsed = whenOff,
                avatarConfig = AvatarConfig(energy = 0.95f),
                allowHaptics = false
            )
        )

        val whenOn = HapticDirectiveParser.parseAndStrip(raw, allowHaptics = true)
        assertEquals(HapticPattern.HEARTBEAT, whenOn.allowedPattern)
        assertEquals(
            HapticPattern.HEARTBEAT,
            HapticDirectiveParser.resolveReplyHaptic(
                parsed = whenOn,
                avatarConfig = AvatarConfig(energy = 0.40f),
                allowHaptics = true
            )
        )

        val plainHighResonance = HapticDirectiveParser.parseAndStrip("Sparking bright!", allowHaptics = true)
        assertEquals(
            HapticPattern.NUDGE,
            HapticDirectiveParser.resolveReplyHaptic(
                parsed = plainHighResonance,
                avatarConfig = AvatarConfig(energy = 0.85f),
                allowHaptics = true
            )
        )
    }

    @Test
    fun filtersStarcityLoungeAndPicksPinnedPigeonBreadcrumbsWithoutImmediateRepeat() {
        val m1 = MemoryEntity("1", "Starcity Lounge Evening", "Porch light on with Mama", "lounge, family", pinned = true, 1L, 1L)
        val m2 = MemoryEntity("2", "Acorn Jar", "Quiet feather moment", "pigeon", pinned = true, 2L, 2L)
        val m3 = MemoryEntity("3", "Grocery list", "Oats and apples", "misc", pinned = false, 3L, 3L)
        val j1 = JournalEntity("2026-12-12", "Star City Check-in", "Shared quiet warmth on the porch.", 4L)

        val loungeMems = RoostFeatures.filterStarcityLoungeMemories(listOf(m1, m2, m3))
        assertEquals(listOf(m1), loungeMems)
        val loungeJrns = RoostFeatures.filterStarcityLoungeJournals(listOf(j1))
        assertEquals(listOf(j1), loungeJrns)

        val firstPick = RoostFeatures.pickPigeonBreadcrumb(listOf(m1, m2, m3), random = Random(42))
        assertNotNull(firstPick)
        assertTrue(firstPick!!.pinned)

        val secondPick = RoostFeatures.pickPigeonBreadcrumb(listOf(m1, m2, m3), excludeId = firstPick.id, random = Random(42))
        assertNotNull(secondPick)
        assertTrue(secondPick!!.pinned)
        assertNotEquals(firstPick.id, secondPick.id)
    }

    @Test
    fun dreamLogHelperNormalizesTagsAndDetectsDreamEntries() {
        val tags = RoostFeatures.normalizeDreamLogTags("rem, feathers, dream-log")
        assertEquals("dream-log, morning-report, rem, feathers", tags)

        val dreamMem = MemoryEntity("d1", "Morning Report • 2026-12-12", "Overnight synthesis", tags, false, 1L, 1L)
        val regularMem = MemoryEntity("r1", "Favorite color", "Iridescent teal", "prefs", false, 2L, 2L)

        assertTrue(RoostFeatures.isDreamLogMemory(dreamMem))
        assertFalse(RoostFeatures.isDreamLogMemory(regularMem))
    }
}
