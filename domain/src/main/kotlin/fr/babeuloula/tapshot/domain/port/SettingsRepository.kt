package fr.babeuloula.tapshot.domain.port

import fr.babeuloula.tapshot.domain.model.Settings
import kotlinx.coroutines.flow.Flow

/** Réglages enregistrés de l'utilisateur (SPEC §6). */
interface SettingsRepository {
    /** Réglages actuels, puis chacun de leurs changements. */
    fun observeSettings(): Flow<Settings>
}
