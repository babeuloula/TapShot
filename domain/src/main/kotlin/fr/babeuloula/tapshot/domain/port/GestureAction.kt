package fr.babeuloula.tapshot.domain.port

/**
 * Ce que fait le geste reconnu (SPEC §3.6). Une seule action en v1, la capture d'écran ; d'autres
 * pourront s'ajouter derrière ce port.
 */
fun interface GestureAction {
    /** Exécute l'action ; faux si le système l'a refusée (service déconnecté, écran protégé…). */
    suspend fun perform(): Boolean
}
