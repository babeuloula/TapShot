package fr.babeuloula.tapshot.domain.port

import fr.babeuloula.tapshot.domain.model.SensorSample
import fr.babeuloula.tapshot.domain.model.SensorType
import kotlinx.coroutines.flow.Flow

/** Source des échantillons de capteurs (SPEC §5.3) : accéléromètre, gyroscope et proximité. */
interface SensorStream {
    /**
     * Échantillons dans l'ordre de leur arrivée. Les capteurs ne sont écoutés que pendant la
     * collecte : l'annuler les libère aussitôt (écran éteint = zéro consommation, SPEC §3.5).
     */
    fun samples(): Flow<SensorSample>

    /**
     * Capteurs présents sur l'appareil. Sans accéléromètre, l'application est inutilisable ; sans
     * gyroscope, la détection est dégradée ; sans proximité, le garde-fou de la poche est
     * indisponible (SPEC §4.5, §3.5).
     */
    fun availableSensors(): Set<SensorType>
}
