// Fixture jamais compilée : chaque import ci-dessous est interdit dans :domain, sauf TapCount.
package fr.babeuloula.tapshot.domain.fixture

import android.hardware.SensorManager
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.datastore.core.DataStore
import com.google.android.material.snackbar.Snackbar
import fr.babeuloula.tapshot.data.sensor.AndroidSensorStream
import fr.babeuloula.tapshot.domain.model.TapCount
import fr.babeuloula.tapshot.ui.theme.TapShotTheme

class ForbiddenDomainImports
