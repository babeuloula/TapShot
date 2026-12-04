package fr.babeuloula.tapshot

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dagger.hilt.android.AndroidEntryPoint
import fr.babeuloula.tapshot.ui.home.HomeRoute
import fr.babeuloula.tapshot.ui.theme.TapShotTheme

/**
 * Point d'entrée de l'interface : l'application n'a qu'une seule activité (SPEC §8), qui affiche
 * l'interface Compose.
 *
 * `enableEdgeToEdge()` dessine l'application sous les barres système (transparentes) et adapte la
 * couleur de leurs icônes au thème clair ou sombre ; les insets sont gérés côté Compose.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            TapShotTheme {
                HomeRoute()
            }
        }
    }
}
