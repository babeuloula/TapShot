package fr.babeuloula.tapshot

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/** Application TapShot : racine du graphe d'injection Hilt (SPEC §5.6). */
@HiltAndroidApp
class TapShotApplication :   Application()
