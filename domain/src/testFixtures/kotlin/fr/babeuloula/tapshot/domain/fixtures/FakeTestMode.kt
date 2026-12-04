package fr.babeuloula.tapshot.domain.fixtures

import fr.babeuloula.tapshot.domain.port.TestMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** Mode test simulé : compte les écrans qui l'occupent, comme l'implémentation de `:app`. */
class FakeTestMode : TestMode {
    /** Écrans qui occupent le mode test. */
    val holders: MutableStateFlow<Int> = MutableStateFlow(0)

    override fun isActive(): Flow<Boolean> = holders.map { it > 0 }.distinctUntilChanged()

    override fun enter() {
        holders.value++
    }

    override fun leave() {
        holders.value--
    }
}
