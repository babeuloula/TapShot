package fr.babeuloula.tapshot.data.device

import android.annotation.SuppressLint
import android.app.KeyguardManager
import android.media.AudioManager
import fr.babeuloula.tapshot.domain.model.DeviceState
import fr.babeuloula.tapshot.domain.port.DeviceStateProvider
import javax.inject.Inject

/**
 * État du téléphone lu **sans permission** (SPEC §3.5) : le mode audio dit s'il y a un appel ou une
 * sonnerie (pas besoin de `READ_PHONE_STATE`), `KeyguardManager` si l'écran de verrouillage est
 * affiché. La proximité et la position à plat se lisent dans le flux des capteurs (ADR 0007).
 */
class AndroidDeviceStateProvider
    @Inject
    constructor(
        private val audioManager: AudioManager,
        private val keyguardManager: KeyguardManager,
    ) : DeviceStateProvider {
        override fun current(): DeviceState =
            DeviceState(
                isInCall = isCallMode(audioManager.mode),
                isLocked = keyguardManager.isKeyguardLocked,
            )
    }

/**
 * Vrai pour les modes audio d'un appel ou d'une sonnerie : appel téléphonique, VoIP, sonnerie
 * (SPEC §3.5), et, sur les versions qui les ont, filtrage d'appel (Android 11) et appel redirigé
 * (Android 13). Ces constantes sont de simples entiers : les lire sur une version plus ancienne,
 * qui ne les renvoie jamais, est sans risque.
 */
@SuppressLint("InlinedApi")
internal fun isCallMode(mode: Int): Boolean = mode in CALL_MODES

@SuppressLint("InlinedApi")
private val CALL_MODES =
    setOf(
        AudioManager.MODE_RINGTONE,
        AudioManager.MODE_IN_CALL,
        AudioManager.MODE_IN_COMMUNICATION,
        AudioManager.MODE_CALL_SCREENING,
        AudioManager.MODE_CALL_REDIRECT,
        AudioManager.MODE_COMMUNICATION_REDIRECT,
    )
