package fr.babeuloula.tapshot.ui.home

import fr.babeuloula.tapshot.domain.usecase.SetEnabled
import fr.babeuloula.tapshot.domain.usecase.SetGateEnabled
import fr.babeuloula.tapshot.domain.usecase.SetHapticEnabled
import fr.babeuloula.tapshot.domain.usecase.SetSensitivity
import fr.babeuloula.tapshot.domain.usecase.SetTapCount
import javax.inject.Inject

/**
 * Les réglages modifiables depuis l'écran principal, regroupés pour que son ViewModel ne reçoive pas
 * un paramètre par réglage.
 *
 * @property setEnabled interrupteur général.
 * @property setTapCount nombre de taps.
 * @property setSensitivity cran de sensibilité.
 * @property setGateEnabled garde-fous.
 * @property setHapticEnabled vibration du geste reconnu.
 */
class SettingsUseCases
    @Inject
    constructor(
        val setEnabled: SetEnabled,
        val setTapCount: SetTapCount,
        val setSensitivity: SetSensitivity,
        val setGateEnabled: SetGateEnabled,
        val setHapticEnabled: SetHapticEnabled,
    )
