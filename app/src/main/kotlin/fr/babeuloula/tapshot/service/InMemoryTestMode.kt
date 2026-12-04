package fr.babeuloula.tapshot.service

import fr.babeuloula.tapshot.domain.port.TestMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Mode test partagé entre les écrans et le service d'accessibilité, qui vivent dans le même
 * processus (ADR 0023). Gardé en mémoire seulement : si le processus meurt, le mode test meurt avec
 * lui, et le geste reprend sa réponse habituelle.
 */
@Singleton
class InMemoryTestMode
    @Inject
    constructor() : TestMode {
        private val holders = MutableStateFlow(0)

        override fun isActive(): Flow<Boolean> = holders.map { it > 0 }.distinctUntilChanged()

        override fun enter() {
            holders.update { it + 1 }
        }

        override fun leave() {
            holders.update { (it - 1).coerceAtLeast(0) }
        }
    }
