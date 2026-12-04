package fr.babeuloula.tapshot.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.babeuloula.tapshot.ui.navigation.TapShotNavHost

/**
 * Racine de l'interface : attend de savoir par quel écran commencer (quelques millisecondes, le temps
 * de lire les réglages), puis affiche la navigation.
 */
@Composable
fun TapShotApp(viewModel: AppViewModel = hiltViewModel()) {
    val start by viewModel.startDestination.collectAsStateWithLifecycle()
    val destination = start
    if (destination == null) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
    } else {
        TapShotNavHost(startDestination = destination)
    }
}
