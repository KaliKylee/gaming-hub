package io.github.kalikylee.gaminghub.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.kalikylee.gaminghub.domain.classify.CatalogKeyProvider
import io.github.kalikylee.gaminghub.domain.classify.CatalogRepository
import io.github.kalikylee.gaminghub.domain.classify.CatalogStatus
import io.github.kalikylee.gaminghub.domain.classify.UpdateCatalog
import io.github.kalikylee.gaminghub.domain.classify.UpdateResult
import io.github.kalikylee.gaminghub.domain.model.AppSettings
import io.github.kalikylee.gaminghub.domain.model.ThemeMode
import io.github.kalikylee.gaminghub.domain.repository.SettingsRepository
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** O que o card "Catálogo de ports" mostra. */
data class CatalogUi(
    val status: CatalogStatus,
    /** `false` se este app não tem a chave pública do catálogo (atualização pela internet desligada). */
    val keyConfigured: Boolean,
    val autoUpdate: Boolean,
    val lastCheckMillis: Long,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val catalogRepository: CatalogRepository,
    private val keys: CatalogKeyProvider,
    private val updateCatalog: UpdateCatalog,
) : ViewModel() {

    val settings: StateFlow<AppSettings?> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Catálogo em uso. Muda sozinho quando uma atualização é aceita. */
    val catalog: StateFlow<CatalogUi?> = combine(
        catalogRepository.revision,
        settingsRepository.settings,
    ) { _, current ->
        CatalogUi(
            status = catalogRepository.status(),
            keyConfigured = keys.publicKeyPem() != null,
            autoUpdate = current.autoUpdateCatalog,
            lastCheckMillis = current.lastCatalogCheckMillis,
        )
    }
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _updating = MutableStateFlow(false)
    val updating: StateFlow<Boolean> = _updating.asStateFlow()

    private val _lastResult = MutableStateFlow<UpdateResult?>(null)
    val lastResult: StateFlow<UpdateResult?> = _lastResult.asStateFlow()

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setDynamicColor(enabled) }
    }

    fun setAutoUpdateCatalog(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setAutoUpdateCatalog(enabled) }
    }

    /** Botão "Atualizar catálogo agora". */
    fun refreshCatalog() {
        if (_updating.value) return
        viewModelScope.launch {
            _updating.value = true
            _lastResult.value = null
            try {
                _lastResult.value = updateCatalog()
            } finally {
                _updating.value = false
            }
        }
    }
}
