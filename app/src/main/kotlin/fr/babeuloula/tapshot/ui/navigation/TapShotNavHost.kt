package fr.babeuloula.tapshot.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import fr.babeuloula.tapshot.ui.about.AboutRoute
import fr.babeuloula.tapshot.ui.activation.ActivationRoute
import fr.babeuloula.tapshot.ui.calibration.CalibrationRoute
import fr.babeuloula.tapshot.ui.home.HomeNavigation
import fr.babeuloula.tapshot.ui.home.HomeRoute
import fr.babeuloula.tapshot.ui.testzone.TestZoneRoute

/**
 * Graphe de navigation (SPEC §5.4), routes typées. Le retour système, prédictif, remonte la pile.
 *
 * @param startDestination premier écran : l'activation tant qu'elle n'a jamais abouti, sinon l'accueil.
 */
@Composable
fun TapShotNavHost(
    startDestination: Any,
    modifier: Modifier = Modifier,
) {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = startDestination, modifier = modifier) {
        composable<HomeDestination> {
            HomeRoute(
                HomeNavigation(
                    onOpenActivation = { navController.navigate(ActivationDestination) },
                    onOpenCalibration = { navController.navigate(CalibrationDestination) },
                    onOpenTestZone = { navController.navigate(TestZoneDestination) },
                    onOpenAbout = { navController.navigate(AboutDestination) },
                ),
            )
        }
        composable<CalibrationDestination> {
            CalibrationRoute(onDone = { navController.popBackStack() })
        }
        composable<AboutDestination> {
            AboutRoute()
        }
        composable<TestZoneDestination> {
            TestZoneRoute()
        }
        composable<ActivationDestination> {
            ActivationRoute(
                onActivated = {
                    // L'accueil remplace l'activation : le retour ne doit pas y ramener.
                    navController.navigate(HomeDestination) {
                        popUpTo(ActivationDestination) { inclusive = true }
                        launchSingleTop = true
                    }
                },
            )
        }
    }
}
