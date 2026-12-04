package fr.babeuloula.tapshot.domain.fixtures

import fr.babeuloula.tapshot.domain.model.Settings
import fr.babeuloula.tapshot.domain.port.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Réglages en mémoire.
 *
 * @param settings réglages initiaux, ceux par défaut sinon.
 */
class FakeSettingsRepository(
    settings: Settings = Settings(),
) : SettingsRepository {
    /** Réglages courants, que le test peut lire ou changer. */
    val settings: MutableStateFlow<Settings> = MutableStateFlow(settings)

    override fun observeSettings(): Flow<Settings> = settings

    /** Change les réglages comme le ferait l'utilisateur. */
    fun update(transform: (Settings) -> Settings) {
        settings.value = transform(settings.value)
    }
}
