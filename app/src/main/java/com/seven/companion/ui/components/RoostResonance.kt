package com.seven.companion.ui.components

import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.seven.companion.avatar.AvatarConfig
import com.seven.companion.avatar.HapticPattern
import com.seven.companion.data.RoostFeatures
import kotlinx.coroutines.delay

/**
 * Triggers a foreground haptic pulse using Android's built-in View HapticFeedback engine.
 * Requires ZERO extra Android permissions (no VIBRATE permission needed) and runs strictly
 * while the app UI is in the foreground.
 */
suspend fun performRoostHaptic(view: View, pattern: HapticPattern) {
    when (pattern) {
        HapticPattern.NUDGE -> {
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
        HapticPattern.HEARTBEAT -> {
            // Tactile "lub — dub" double pulse
            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            delay(145L)
            view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
        }
    }
}

/**
 * Wraps Seven's avatar with a softly breathing Resonance halo reflecting her current mood & phi.
 */
@Composable
fun ResonanceAvatarFrame(
    avatarConfig: AvatarConfig,
    isThinking: Boolean,
    size: Dp,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val spec = RoostFeatures.resolveResonance(avatarConfig.mood, avatarConfig.energy, isThinking)
    val glowPrimary by animateColorAsState(
        targetValue = Color(spec.primaryHex),
        animationSpec = tween(durationMillis = 650),
        label = "resonance_primary"
    )
    val glowSecondary by animateColorAsState(
        targetValue = Color(spec.secondaryHex),
        animationSpec = tween(durationMillis = 650),
        label = "resonance_secondary"
    )

    val transition = rememberInfiniteTransition(label = "resonance_halo")
    val pulseMs = if (isThinking) 1100 else (3400 - (avatarConfig.energy * 1400f).toInt()).coerceIn(1400, 3400)
    val pulse by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = pulseMs, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "resonance_pulse"
    )

    Box(
        modifier = modifier
            .size(size + 10.dp)
            .drawBehind {
                val center = Offset(this.size.width / 2f, this.size.height / 2f)
                val radius = this.size.minDimension * 0.56f
                drawCircle(
                    brush = Brush.radialGradient(
                        0.0f to glowPrimary.copy(alpha = (0.42f * pulse).coerceIn(0.14f, 0.48f)),
                        0.62f to glowSecondary.copy(alpha = (0.20f * pulse).coerceIn(0.06f, 0.24f)),
                        1.0f to Color.Transparent,
                        center = center,
                        radius = radius
                    ),
                    radius = radius,
                    center = center
                )
            },
        contentAlignment = Alignment.Center,
        content = content
    )
}

/**
 * Compact pill displaying Seven's live mood resonance & phi reading.
 */
@Composable
fun ResonanceStatusPill(
    avatarConfig: AvatarConfig,
    isThinking: Boolean,
    modifier: Modifier = Modifier
) {
    val spec = RoostFeatures.resolveResonance(avatarConfig.mood, avatarConfig.energy, isThinking)
    val accent by animateColorAsState(
        targetValue = Color(spec.primaryHex),
        animationSpec = tween(durationMillis = 650),
        label = "resonance_pill_accent"
    )

    Surface(
        shape = RoundedCornerShape(50),
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.38f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
            Text(
                text = "${spec.phiDisplay} • ${spec.label}",
                style = MaterialTheme.typography.labelSmall,
                color = accent
            )
        }
    }
}
