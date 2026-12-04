package fr.babeuloula.tapshot.ui.calibration

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import fr.babeuloula.tapshot.R
import fr.babeuloula.tapshot.domain.model.TapCount

/**
 * Animation simple du geste (SPEC §4.3) : un point par tap, allumé tour à tour au rythme d'un geste,
 * puis une pause. Une illustration viendra avec le design.
 */
@Composable
internal fun GestureAnimation(tapCount: TapCount) {
    val description = stringResource(R.string.calibration_animation_description, taps(tapCount))
    val cycle = tapCount.taps + PAUSE_BEATS
    val beat by rememberInfiniteTransition(label = "gesture").animateFloat(
        initialValue = 0f,
        targetValue = cycle.toFloat(),
        animationSpec = infiniteRepeatable(tween(cycle * BEAT_MS, easing = LinearEasing), RepeatMode.Restart),
        label = "beat",
    )
    Row(
        modifier = Modifier.fillMaxWidth().semantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
    ) {
        repeat(tapCount.taps) { index ->
            val lit = beat.toInt() == index
            Box(
                Modifier
                    .size(if (lit) DOT_LIT else DOT)
                    .background(
                        if (lit) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        CircleShape,
                    ),
            )
        }
    }
}

/** « N taps », accordé au nombre. */
@Composable
internal fun taps(tapCount: TapCount): String = pluralStringResource(R.plurals.tap_count, tapCount.taps, tapCount.taps)

/** Un battement par tap, à peu près au rythme d'un geste. */
private const val BEAT_MS = 300

/** Battements de pause après le geste. */
private const val PAUSE_BEATS = 2

private val DOT = 20.dp
private val DOT_LIT = 28.dp
