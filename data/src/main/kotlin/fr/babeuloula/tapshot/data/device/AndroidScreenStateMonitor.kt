package fr.babeuloula.tapshot.data.device

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.PowerManager
import dagger.hilt.android.qualifiers.ApplicationContext
import fr.babeuloula.tapshot.domain.port.ScreenStateMonitor
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.distinctUntilChanged
import javax.inject.Inject

/**
 * État de l'écran (SPEC §5.3) : l'état initial vient de `PowerManager.isInteractive`, les changements
 * des diffusions `SCREEN_ON` / `SCREEN_OFF`, écoutées par un récepteur dynamique le temps de la
 * collecte seulement (ces diffusions ne se déclarent pas dans le manifeste).
 */
class AndroidScreenStateMonitor
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
        private val powerManager: PowerManager,
    ) : ScreenStateMonitor {
        override fun isScreenOn(): Flow<Boolean> =
            callbackFlow {
                val receiver =
                    object : BroadcastReceiver() {
                        override fun onReceive(
                            context: Context,
                            intent: Intent,
                        ) {
                            when (intent.action) {
                                Intent.ACTION_SCREEN_ON -> trySend(true)
                                Intent.ACTION_SCREEN_OFF -> trySend(false)
                            }
                        }
                    }
                val filter =
                    IntentFilter().apply {
                        addAction(Intent.ACTION_SCREEN_ON)
                        addAction(Intent.ACTION_SCREEN_OFF)
                    }
                register(receiver, filter)
                trySend(powerManager.isInteractive)
                awaitClose { context.unregisterReceiver(receiver) }
            }.conflate().distinctUntilChanged()

        /**
         * Android 13+ exige de dire si le récepteur est exporté : il ne l'est pas, les diffusions de
         * l'écran viennent du système, qui les délivre quand même. Avant Android 13, sans ce choix,
         * un récepteur dynamique ne reçoit de toute façon que ce qu'on lui adresse ; on n'utilise pas
         * `ContextCompat.registerReceiver`, qui ajouterait une permission retirée du manifeste (ADR 0005).
         */
        private fun register(
            receiver: BroadcastReceiver,
            filter: IntentFilter,
        ) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                context.registerReceiver(receiver, filter)
            }
        }
    }
