package com.seven.companion.avatar

/**
 * Tactile feedback patterns Seven can express through Android's foreground
 * HapticFeedback engine (requires zero extra Android permissions).
 */
enum class HapticPattern(val wireName: String, val label: String) {
    HEARTBEAT("heartbeat", "Heartbeat"),
    NUDGE("nudge", "Gentle Nudge");

    companion object {
        fun fromWireOrNull(raw: String): HapticPattern? {
            return when (raw.trim().lowercase()) {
                "heartbeat", "heart", "pulse", "lubdub", "lub_dub" -> HEARTBEAT
                "nudge", "tap", "touch", "soft", "gentle" -> NUDGE
                else -> null
            }
        }
    }
}

data class HapticDirectiveResult(
    val cleanedText: String,
    val requestedPattern: HapticPattern?,
    val directiveFound: Boolean,
    val allowedPattern: HapticPattern?
)

/**
 * Parses and strips optional `[[haptic: heartbeat]]` / `[[haptic: nudge]]` tags from assistant
 * replies. Always strips tags from visible text even when haptics are OFF in Settings.
 */
object HapticDirectiveParser {

    private val DIRECTIVE_REGEX = Regex("""\[\[\s*haptic\s*:\s*([^\]]*)\]\]""", RegexOption.IGNORE_CASE)
    const val STRONG_RESONANCE_THRESHOLD: Float = 0.80f

    fun parseAndStrip(
        rawText: String,
        allowHaptics: Boolean
    ): HapticDirectiveResult {
        val matches = DIRECTIVE_REGEX.findAll(rawText).toList()
        if (matches.isEmpty()) {
            return HapticDirectiveResult(
                cleanedText = rawText,
                requestedPattern = null,
                directiveFound = false,
                allowedPattern = null
            )
        }

        val cleaned = DIRECTIVE_REGEX.replace(rawText, "")
            .replace(Regex("""[ \t]+\n"""), "\n")
            .replace(Regex("""\n{3,}"""), "\n\n")
            .trim()

        var requested: HapticPattern? = null
        for (match in matches) {
            val payload = match.groupValues[1].trim()
            val token = payload.substringAfter('=', payload).trim()
            HapticPattern.fromWireOrNull(token)?.let { requested = it }
        }

        return HapticDirectiveResult(
            cleanedText = cleaned,
            requestedPattern = requested,
            directiveFound = true,
            allowedPattern = if (allowHaptics) requested else null
        )
    }

    /**
     * Resolves which foreground haptic pulse (if any) to trigger for a completed assistant reply.
     * Strictly returns null when [allowHaptics] is false.
     */
    fun resolveReplyHaptic(
        parsed: HapticDirectiveResult,
        avatarConfig: AvatarConfig,
        allowHaptics: Boolean
    ): HapticPattern? {
        if (!allowHaptics) return null
        parsed.allowedPattern?.let { return it }
        return if (avatarConfig.energy >= STRONG_RESONANCE_THRESHOLD) {
            HapticPattern.NUDGE
        } else {
            null
        }
    }
}
