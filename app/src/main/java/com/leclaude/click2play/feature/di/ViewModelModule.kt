package com.leclaude.click2play.feature.di

import com.leclaude.click2play.core.di.ApplicationScope
import com.leclaude.click2play.feature.library.LibraryViewModel
import com.leclaude.click2play.feature.trim.TrimViewModel
import com.leclaude.click2play.feature.widgetconfig.WidgetConfigViewModel
import com.leclaude.click2play.feature.widgets.WidgetsViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.core.qualifier.named
import org.koin.dsl.module

/**
 * ViewModels des écrans. Le `SavedStateHandle` est fourni par Koin : arguments de navigation
 * pour [TrimViewModel], extras de l'activité pour [WidgetConfigViewModel].
 */
val viewModelModule =
    module {
        viewModelOf(::LibraryViewModel)
        viewModelOf(::TrimViewModel)
        viewModelOf(::WidgetsViewModel)
        viewModel {
            WidgetConfigViewModel(
                savedStateHandle = get(),
                widgetRepository = get(),
                libraryRepository = get(),
                refresher = get(),
                applicationScope = get(named<ApplicationScope>()),
            )
        }
    }
