package fr.babeuloula.tapshot.tile

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.TileService
import dagger.hilt.android.AndroidEntryPoint
import fr.babeuloula.tapshot.MainActivity
import fr.babeuloula.tapshot.R
import fr.babeuloula.tapshot.domain.model.TileState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Tuile « TapShot » des réglages rapides (SPEC §4, point 5) : active quand le geste est activé, inactive
 * en pause, indisponible quand le service ne tourne pas (un appui ouvre alors l'application). Seul le
 * système peut s'y lier (`BIND_QUICK_SETTINGS_TILE`, une protection et non une permission demandée).
 * Elle suit l'état du geste seulement pendant qu'elle est visible.
 */
@AndroidEntryPoint
class TapShotTileService : TileService() {
    /** Logique de la tuile, testée sans Android. */
    @Inject
    lateinit var controller: TileController

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var following: Job? = null
    private var current = TileState.UNAVAILABLE

    override fun onStartListening() {
        super.onStartListening()
        following?.cancel()
        following =
            controller.follow(scope) { state ->
                current = state
                render(state)
            }
    }

    override fun onStopListening() {
        following?.cancel()
        following = null
        super.onStopListening()
    }

    override fun onClick() {
        super.onClick()
        scope.launch { controller.onClick(current, ::openApp) }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun render(state: TileState) {
        val tile = qsTile ?: return
        val appearance = TileAppearance.of(state)
        tile.state = appearance.tileState
        tile.label = getString(R.string.app_name)
        tile.subtitle = getString(appearance.subtitle)
        tile.updateTile()
    }

    /** Ouvre l'application, après le déverrouillage si besoin, et replie les réglages rapides. */
    private fun openApp() {
        if (isLocked) unlockAndRun(::startApp) else startApp()
    }

    @SuppressLint("StartActivityAndCollapseDeprecated")
    private fun startApp() {
        val intent = Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startActivityAndCollapse(PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE))
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }
}
