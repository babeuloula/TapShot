package fr.babeuloula.tapshot.tile

import fr.babeuloula.tapshot.domain.model.TileState
import fr.babeuloula.tapshot.domain.usecase.ObserveTileState
import fr.babeuloula.tapshot.domain.usecase.ToggleEnabled
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Ce que fait la tuile des réglages rapides (SPEC §4, point 5), sans Android : suivre l'état du geste
 * pendant qu'elle est visible, et répondre à un appui. [TapShotTileService] ne fait que relayer.
 */
class TileController
    @Inject
    constructor(
        private val observeTileState: ObserveTileState,
        private val toggleEnabled: ToggleEnabled,
    ) {
        /** Suit l'état de la tuile dans [scope] et le passe à [render] à chaque changement. */
        fun follow(
            scope: CoroutineScope,
            render: (TileState) -> Unit,
        ): Job = scope.launch { observeTileState().collect(render) }

        /**
         * Appui sur la tuile dans l'état [state] : met le geste en pause ou le réactive ; s'il ne peut
         * pas marcher (service désactivé ou arrêté), ouvre l'application par [openApp].
         */
        suspend fun onClick(
            state: TileState,
            openApp: () -> Unit,
        ) {
            if (state == TileState.UNAVAILABLE) openApp() else toggleEnabled()
        }
    }
