package fr.babeuloula.tapshot.di

import javax.inject.Qualifier

/** Dispatcher des entrées / sorties (fichiers), `Dispatchers.IO` en production. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class IoDispatcher

/** Dispatcher des calculs (détection du geste), `Dispatchers.Default` en production. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class DefaultDispatcher
