package fr.babeuloula.tapshot.service

import android.content.ComponentName
import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import dagger.hilt.android.qualifiers.ApplicationContext
import fr.babeuloula.tapshot.domain.model.ServiceState
import fr.babeuloula.tapshot.domain.port.ServiceStatusRepository
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * État du service d'accessibilité (SPEC §5.5) : ce que publie le service lui-même, dans le même
 * processus ([AccessibilityConnection]), et, en repli, la liste des services activés de
 * `Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES` (lisible sans permission).
 *
 * Activé mais non attaché = arrêté (par le système, une optimisation de batterie, un arrêt forcé,
 * SPEC §14). La liste est relue à chaque changement du réglage et à chaque [refresh].
 */
@Singleton
class AndroidServiceStatusRepository
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
        private val connection: AccessibilityConnection,
    ) : ServiceStatusRepository {
        private val refreshes = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

        override fun observeState(): Flow<ServiceState> =
            combine(connection.attached, enabledInSettings()) { attached, enabled ->
                when {
                    attached -> ServiceState.RUNNING
                    enabled -> ServiceState.STOPPED
                    else -> ServiceState.DISABLED
                }
            }.distinctUntilChanged()

        override fun refresh() {
            refreshes.tryEmit(Unit)
        }

        private fun enabledInSettings(): Flow<Boolean> =
            callbackFlow {
                val observer =
                    object : ContentObserver(Handler(Looper.getMainLooper())) {
                        override fun onChange(selfChange: Boolean) {
                            trySend(isEnabledInSettings())
                        }
                    }
                val uri = Settings.Secure.getUriFor(Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
                context.contentResolver.registerContentObserver(uri, false, observer)
                launch { refreshes.collect { trySend(isEnabledInSettings()) } }
                trySend(isEnabledInSettings())
                awaitClose { context.contentResolver.unregisterContentObserver(observer) }
            }.distinctUntilChanged()

        private fun isEnabledInSettings(): Boolean =
            isServiceEnabled(
                enabledServices =
                    Settings.Secure.getString(
                        context.contentResolver,
                        Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
                    ),
                service = ComponentName(context, TapShotAccessibilityService::class.java),
            )
    }

/**
 * Vrai si [service] figure dans [enabledServices], la liste de composants séparés par « : » du
 * réglage `ENABLED_ACCESSIBILITY_SERVICES`, écrits en forme longue ou courte (`paquet/.Classe`).
 */
internal fun isServiceEnabled(
    enabledServices: String?,
    service: ComponentName,
): Boolean =
    enabledServices
        .orEmpty()
        .split(':')
        .mapNotNull { ComponentName.unflattenFromString(it.trim()) }
        .any { it == service }
