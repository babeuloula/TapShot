package fr.babeuloula.tapshot.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import fr.babeuloula.tapshot.R
import fr.babeuloula.tapshot.domain.model.GateId
import fr.babeuloula.tapshot.domain.model.Sensitivity
import fr.babeuloula.tapshot.domain.model.TapCount
import kotlin.math.roundToInt

// Réglages de l'écran principal (SPEC §4.2) : interrupteurs, nombre de taps, sensibilité, garde-fous.

/** Interrupteur général : le même état que la tuile des réglages rapides (SPEC §4.2). */
@Composable
internal fun EnabledSwitch(
    enabled: Boolean,
    onChange: (Boolean) -> Unit,
) {
    SettingSwitch(stringResource(R.string.home_enabled), enabled, onChange, MaterialTheme.typography.titleMedium)
}

/** Vibration quand le geste est reconnu, juste avant la capture (SPEC §3.6). */
@Composable
internal fun HapticSwitch(
    enabled: Boolean,
    onChange: (Boolean) -> Unit,
) {
    SettingSwitch(stringResource(R.string.home_haptic), enabled, onChange)
}

/**
 * Garde-fous (SPEC §3.5) : chaque situation où le geste est ignoré, activable ou non, appliquée
 * aussitôt par le service. Un garde-fou indisponible faute de capteur est grisé, éteint, et le dit.
 */
@Composable
internal fun GatesSection(
    enabledGates: Set<GateId>,
    unavailableGates: Set<GateId>,
    onChange: (GateId, Boolean) -> Unit,
) {
    Text(stringResource(R.string.home_gates), style = MaterialTheme.typography.titleMedium)
    SETTING_GATES.forEach { gate ->
        val available = gate !in unavailableGates
        SettingSwitch(
            label = stringResource(gate.settingLabel),
            checked = available && gate in enabledGates,
            onChange = { onChange(gate, it) },
            supporting = if (available) null else stringResource(R.string.setting_gate_unavailable),
            enabled = available,
        )
    }
}

/**
 * Garde-fous réglables depuis l'écran principal, dans l'ordre affiché : tous. L'écran verrouillé est
 * actif par défaut, le geste sur l'écran de verrouillage étant à autoriser (SPEC §16).
 */
private val SETTING_GATES = listOf(GateId.IN_CALL, GateId.POCKET, GateId.FLAT, GateId.LOCK_SCREEN)

/** Libellé de chaque garde-fou dans les réglages, sous « Ignorer le geste ». */
private val GateId.settingLabel: Int
    get() =
        when (this) {
            GateId.IN_CALL -> R.string.setting_gate_in_call
            GateId.POCKET -> R.string.setting_gate_pocket
            GateId.FLAT -> R.string.setting_gate_flat
            GateId.LOCK_SCREEN -> R.string.setting_gate_lock_screen
        }

/**
 * Ligne de réglage entière cliquable, avec son interrupteur (rôle `Switch` pour TalkBack) et, si
 * besoin, une ligne d'explication ; [enabled] faux la grise.
 */
@Composable
private fun SettingSwitch(
    label: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    style: TextStyle = MaterialTheme.typography.bodyLarge,
    supporting: String? = null,
    enabled: Boolean = true,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onChange),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = style)
            supporting?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Switch(checked = checked, onCheckedChange = null, enabled = enabled)
    }
}

/** Choix 2 taps / 3 taps, en boutons segmentés Material 3. */
@Composable
internal fun TapCountChoice(
    selected: TapCount,
    onSelect: (TapCount) -> Unit,
) {
    Text(stringResource(R.string.home_tap_count), style = MaterialTheme.typography.titleMedium)
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        TapCount.entries.forEachIndexed { index, tapCount ->
            SegmentedButton(
                selected = tapCount == selected,
                onClick = { onSelect(tapCount) },
                shape = SegmentedButtonDefaults.itemShape(index, TapCount.entries.size),
            ) {
                Text(pluralStringResource(R.plurals.tap_count, tapCount.taps, tapCount.taps))
            }
        }
    }
}

/**
 * Curseur de sensibilité à cinq crans (SPEC §3.4) : vers la droite, plus sensible (seuil plus bas,
 * ADR 0008). Seul un changement de cran est transmis, pas chaque position du doigt.
 */
@Composable
internal fun SensitivitySlider(
    sensitivity: Sensitivity,
    onSelect: (Sensitivity) -> Unit,
) {
    val description =
        stringResource(R.string.home_sensitivity_step, sensitivity.step + 1, Sensitivity.MAX_STEP + 1)
    Text(stringResource(R.string.home_sensitivity), style = MaterialTheme.typography.titleMedium)
    Slider(
        value = sensitivity.step.toFloat(),
        onValueChange = { value ->
            val step = value.roundToInt()
            if (step != sensitivity.step) onSelect(Sensitivity(step))
        },
        valueRange = Sensitivity.MIN_STEP.toFloat()..Sensitivity.MAX_STEP.toFloat(),
        steps = Sensitivity.MAX_STEP - Sensitivity.MIN_STEP - 1,
        modifier = Modifier.semantics { stateDescription = description },
    )
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(stringResource(R.string.home_sensitivity_low), style = MaterialTheme.typography.bodySmall)
        Text(stringResource(R.string.home_sensitivity_high), style = MaterialTheme.typography.bodySmall)
    }
}
