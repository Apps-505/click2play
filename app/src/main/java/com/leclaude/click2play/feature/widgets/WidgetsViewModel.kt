package com.leclaude.click2play.feature.widgets

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.leclaude.click2play.domain.model.WidgetIcon
import com.leclaude.click2play.domain.model.WidgetSummary
import com.leclaude.click2play.domain.repository.WidgetRefresher
import com.leclaude.click2play.domain.repository.WidgetRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject

/** État de l'écran Widgets. `null` pendant le chargement. */
data class WidgetsUiState(
    val widgets: List<WidgetSummary>? = null,
)

@HiltViewModel
class WidgetsViewModel
    @Inject
    constructor(
        private val repository: WidgetRepository,
        private val refresher: WidgetRefresher,
    ) : ViewModel() {
        val uiState: StateFlow<WidgetsUiState> =
            repository
                .observeSummaries()
                .map { list ->
                    // Ne montrer que les widgets réellement posés sur l'écran d'accueil.
                    val active = refresher.activeWidgetIds().toSet()
                    WidgetsUiState(list.filter { it.appWidgetId in active })
                }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WidgetsUiState())

        init {
            // Nettoie les configurations de widgets supprimés pendant que l'application était arrêtée.
            viewModelScope.launch { repository.deleteAllExcept(refresher.activeWidgetIds()) }
        }

        fun iconFile(icon: WidgetIcon): File? = (icon as? WidgetIcon.Custom)?.let(repository::fileOf)
    }
