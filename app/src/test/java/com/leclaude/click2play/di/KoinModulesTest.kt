package com.leclaude.click2play.di

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import org.junit.Test
import org.koin.core.annotation.KoinExperimentalAPI
import org.koin.dsl.module
import org.koin.test.verify.verify

/**
 * Vérifie le câblage de l'injection de dépendances sans lancer l'application : chaque paramètre de constructeur
 * a une définition. Context (fourni par Android) et SavedStateHandle (fourni par la navigation ou l'activité)
 * sont exclus.
 */
@OptIn(KoinExperimentalAPI::class)
class KoinModulesTest {
    @Test
    fun appModulesAreComplete() {
        module { includes(appModules) }
            .verify(extraTypes = listOf(Context::class, SavedStateHandle::class))
    }
}
