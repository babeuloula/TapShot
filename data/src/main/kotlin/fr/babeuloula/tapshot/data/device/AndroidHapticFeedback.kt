package fr.babeuloula.tapshot.data.device

import android.os.VibrationEffect
import android.os.Vibrator
import fr.babeuloula.tapshot.domain.port.HapticFeedback
import javax.inject.Inject

/**
 * Vibration du geste reconnu (SPEC §3.6) : l'effet prédéfini « clic », court et net, réglé par le
 * fabricant pour son moteur de vibration. Permission `VIBRATE`, normale, accordée d'office.
 */
class AndroidHapticFeedback
    @Inject
    constructor(
        private val vibrator: Vibrator,
    ) : HapticFeedback {
        override fun gestureRecognized() {
            if (vibrator.hasVibrator()) vibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK))
        }
    }
