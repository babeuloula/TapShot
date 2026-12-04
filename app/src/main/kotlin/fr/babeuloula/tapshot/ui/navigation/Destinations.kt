package fr.babeuloula.tapshot.ui.navigation

import kotlinx.serialization.Serializable

/** Accueil : état du geste et réglages (SPEC §4.2). */
@Serializable
data object HomeDestination

/** Parcours d'activation du service d'accessibilité (SPEC §4.1). */
@Serializable
data object ActivationDestination

/** Calibration du geste (SPEC §3.4, §4.3). */
@Serializable
data object CalibrationDestination

/** Zone de test du geste (SPEC §4.5). */
@Serializable
data object TestZoneDestination

/** « À propos et confidentialité » (SPEC §4.2, §13). */
@Serializable
data object AboutDestination
