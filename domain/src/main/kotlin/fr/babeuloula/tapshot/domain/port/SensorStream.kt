package fr.babeuloula.tapshot.domain.port

import fr.babeuloula.tapshot.domain.model.SensorSample
import kotlinx.coroutines.flow.Flow

/** Source des échantillons de capteurs (SPEC §5.3) : accéléromètre, gyroscope et proximité. */
interface SensorStream {
    /**
     * Échantillons dans l'ordre de leur arrivée. Les capteurs ne sont écoutés que pendant la
     * collecte : l'annuler les libère aussitôt (écran éteint = zéro consommation, SPEC §3.5).
     */
    fun samples(): Flow<SensorSample>
}
