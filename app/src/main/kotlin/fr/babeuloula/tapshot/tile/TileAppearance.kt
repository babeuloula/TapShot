package fr.babeuloula.tapshot.tile

import android.service.quicksettings.Tile
import androidx.annotation.StringRes
import fr.babeuloula.tapshot.R
import fr.babeuloula.tapshot.domain.model.TileState

/**
 * Apparence de la tuile pour un [TileState] : l'état Android de la tuile et la ligne qui le dit.
 *
 * @property tileState `Tile.STATE_ACTIVE` ou `Tile.STATE_INACTIVE`.
 * @property subtitle texte sous le nom de la tuile.
 */
data class TileAppearance(
    val tileState: Int,
    @param:StringRes val subtitle: Int,
) {
    /** Apparence de chaque état. */
    companion object {
        /**
         * Le geste indisponible s'affiche en tuile **inactive** avec « Service désactivé » : Android
         * ignore l'appui sur une tuile `STATE_UNAVAILABLE`, et l'appui doit ouvrir l'application
         * (ADR 0025).
         */
        fun of(state: TileState): TileAppearance =
            when (state) {
                TileState.ACTIVE -> TileAppearance(Tile.STATE_ACTIVE, R.string.tile_active)
                TileState.PAUSED -> TileAppearance(Tile.STATE_INACTIVE, R.string.tile_paused)
                TileState.UNAVAILABLE -> TileAppearance(Tile.STATE_INACTIVE, R.string.tile_unavailable)
            }
    }
}
