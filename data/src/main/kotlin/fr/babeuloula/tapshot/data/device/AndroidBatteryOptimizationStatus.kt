package fr.babeuloula.tapshot.data.device

import android.content.Context
import android.os.PowerManager
import dagger.hilt.android.qualifiers.ApplicationContext
import fr.babeuloula.tapshot.domain.port.BatteryOptimizationStatus
import javax.inject.Inject

/**
 * Optimisation de la batterie lue par `PowerManager.isIgnoringBatteryOptimizations`, qui ne demande
 * aucune permission (SPEC §4.1).
 */
class AndroidBatteryOptimizationStatus
    @Inject
    constructor(
        private val powerManager: PowerManager,
        @param:ApplicationContext private val context: Context,
    ) : BatteryOptimizationStatus {
        override fun isExempt(): Boolean = powerManager.isIgnoringBatteryOptimizations(context.packageName)
    }
