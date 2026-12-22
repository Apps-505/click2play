package com.leclaude.click2play.core.di

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.core.qualifier.named
import org.koin.dsl.module

/** Dispatcher pour les entrées/sorties (disque, base de données). Qualificateur Koin : `named<IoDispatcher>()`. */
@Retention(AnnotationRetention.BINARY)
annotation class IoDispatcher

/** Dispatcher pour les calculs lourds (décodage, encodage audio). Qualificateur Koin : `named<DefaultDispatcher>()`. */
@Retention(AnnotationRetention.BINARY)
annotation class DefaultDispatcher

/**
 * Portée liée à la vie du processus, pour le travail qui ne dépend d'aucun écran.
 * Qualificateur Koin : `named<ApplicationScope>()`.
 */
@Retention(AnnotationRetention.BINARY)
annotation class ApplicationScope

/**
 * Fournit les dispatchers par injection pour pouvoir les remplacer dans les tests.
 */
val coroutinesModule =
    module {
        factory<CoroutineDispatcher>(named<IoDispatcher>()) { Dispatchers.IO }
        factory<CoroutineDispatcher>(named<DefaultDispatcher>()) { Dispatchers.Default }
        single(named<ApplicationScope>()) { CoroutineScope(SupervisorJob() + Dispatchers.Default) }
    }
