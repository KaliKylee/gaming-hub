package io.github.kalikylee.gaminghub.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.kalikylee.gaminghub.domain.classify.CatalogRepository
import io.github.kalikylee.gaminghub.domain.classify.PortCatalog
import io.github.kalikylee.gaminghub.domain.model.AppSettings
import io.github.kalikylee.gaminghub.domain.model.ThemeMode
import io.github.kalikylee.gaminghub.domain.repository.SettingsRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    catalogRepository: CatalogRepository,
) : ViewModel() {

    /** Catálogo de ports já lido, com os avisos de qualquer entrada ignorada. */
    val catalog: StateFlow<PortCatalog?> = flow { emit(catalogRepository.load()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val settings: StateFlow<AppSettings?> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setDynamicColor(enabled) }
    }
}
