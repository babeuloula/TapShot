package fr.babeuloula.tapshot.tile

import android.service.quicksettings.Tile
import fr.babeuloula.tapshot.R
import fr.babeuloula.tapshot.domain.model.TileState
import org.junit.Assert.assertEquals
import org.junit.Test

class TileAppearanceTest {
    @Test
    fun `active or inactive, with a line that says why`() {
        assertEquals(TileAppearance(Tile.STATE_ACTIVE, R.string.tile_active), TileAppearance.of(TileState.ACTIVE))
        assertEquals(TileAppearance(Tile.STATE_INACTIVE, R.string.tile_paused), TileAppearance.of(TileState.PAUSED))
    }

    @Test
    fun `an unavailable gesture stays a clickable tile, since Android ignores a tap on an unavailable one`() {
        assertEquals(
            TileAppearance(Tile.STATE_INACTIVE, R.string.tile_unavailable),
            TileAppearance.of(TileState.UNAVAILABLE),
        )
    }
}
