package io.github.kalikylee.gaminghub.ui.edit

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.kalikylee.gaminghub.data.covers.CoverStore
import io.github.kalikylee.gaminghub.domain.model.Category
import io.github.kalikylee.gaminghub.domain.model.DraftError
import io.github.kalikylee.gaminghub.domain.model.GameDraft
import io.github.kalikylee.gaminghub.domain.model.InstalledApp
import io.github.kalikylee.gaminghub.domain.model.PortClassification
import io.github.kalikylee.gaminghub.domain.model.Registration
import io.github.kalikylee.gaminghub.domain.repository.CategoryRepository
import io.github.kalikylee.gaminghub.domain.repository.GameRepository
import io.github.kalikylee.gaminghub.domain.repository.InstalledAppsRepository
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class EditMessage { COVER_FAILED, SAVE_FAILED, TEXT_TOO_LONG }

data class EditUiState(
    val loading: Boolean = true,
    val notFound: Boolean = false,
    val isNew: Boolean = true,
    val name: String = "",
    val developer: String = "",
    val publisher: String = "",
    val description: String = "",
    val sourcePlatform: String = "",
    /** Caminho relativo da capa no armazenamento do app. */
    val coverPath: String? = null,
    val packageName: String? = null,
    val userClassification: PortClassification? = null,
    val categoryIds: Set<Long> = emptySet(),
    val importingCover: Boolean = false,
    val saving: Boolean = false,
    val showNameError: Boolean = false,
    val message: EditMessage? = null,
)

@HiltViewModel
class GameEditViewModel @Inject constructor(
    private val games: GameRepository,
    private val categoryRepository: CategoryRepository,
    private val installedApps: InstalledAppsRepository,
    private val covers: CoverStore,
) : ViewModel() {

    private val _state = MutableStateFlow(EditUiState())
    val state: StateFlow<EditUiState> = _state.asStateFlow()

    val categories: StateFlow<List<Category>> = categoryRepository.observeCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _installed = MutableStateFlow<List<InstalledApp>?>(null)

    /** Apps instalados, lidos só quando o usuário abre o seletor. `null` enquanto carrega. */
    val installed: StateFlow<List<InstalledApp>?> = _installed.asStateFlow()

    private val _saved = Channel<Unit>(Channel.BUFFERED)

    /** Emite depois de salvar, para a tela fechar. */
    val saved: Flow<Unit> = _saved.receiveAsFlow()

    private var started = false
    private var editingId: Long? = null
    private var didSave = false

    /** Capas importadas nesta sessão de edição; as não usadas são apagadas ao sair. */
    private val importedCovers = mutableSetOf<String>()

    /** `gameId == null` abre um cadastro novo. Só tem efeito na primeira chamada. */
    fun start(gameId: Long?) {
        if (started) return
        started = true
        editingId = gameId
        if (gameId == null) {
            _state.update { it.copy(loading = false) }
            return
        }
        viewModelScope.launch {
            val game = games.observeGame(gameId).first()
            if (game == null) {
                _state.update { it.copy(loading = false, notFound = true) }
            } else {
                _state.update {
                    it.copy(
                        loading = false,
                        isNew = false,
                        name = game.name,
                        developer = game.developer.orEmpty(),
                        publisher = game.publisher.orEmpty(),
                        description = game.description.orEmpty(),
                        sourcePlatform = game.sourcePlatform.orEmpty(),
                        coverPath = game.coverPath,
                        packageName = game.packageName,
                        userClassification = game.userClassification,
                        categoryIds = game.categoryIds,
                    )
                }
            }
        }
    }

    fun update(change: EditUiState.() -> EditUiState) = _state.update { it.change() }

    fun clearMessage() = _state.update { it.copy(message = null) }

    fun toggleCategory(id: Long) = _state.update {
        it.copy(categoryIds = if (id in it.categoryIds) it.categoryIds - id else it.categoryIds + id)
    }

    /** Cria a categoria e já marca no jogo. */
    fun createCategory(name: String) {
        if (Category.cleanName(name) == null) return
        viewModelScope.launch {
            val id = categoryRepository.create(name)
            _state.update { it.copy(categoryIds = it.categoryIds + id) }
        }
    }

    fun loadInstalledApps() {
        if (_installed.value != null) return
        viewModelScope.launch { _installed.value = installedApps.launchableApps() }
    }

    fun onCoverPicked(uri: Uri) {
        _state.update { it.copy(importingCover = true) }
        viewModelScope.launch {
            try {
                val path = covers.import(uri)
                discardImported(_state.value.coverPath)
                importedCovers += path
                _state.update { it.copy(coverPath = path, importingCover = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _state.update { it.copy(importingCover = false, message = EditMessage.COVER_FAILED) }
            }
        }
    }

    fun removeCover() {
        discardImported(_state.value.coverPath)
        _state.update { it.copy(coverPath = null) }
    }

    fun save() {
        val current = _state.value
        if (current.saving || current.importingCover) return
        val draft = GameDraft(
            name = current.name,
            coverPath = current.coverPath,
            developer = current.developer,
            publisher = current.publisher,
            description = current.description,
            sourcePlatform = current.sourcePlatform,
            packageName = current.packageName,
            userClassification = current.userClassification,
            categoryIds = current.categoryIds,
        )
        when (draft.validate()) {
            DraftError.NAME_BLANK, DraftError.NAME_TOO_LONG -> {
                _state.update { it.copy(showNameError = true) }
                return
            }
            DraftError.TEXT_TOO_LONG -> {
                _state.update { it.copy(message = EditMessage.TEXT_TOO_LONG) }
                return
            }
            null -> Unit
        }
        _state.update { it.copy(saving = true) }
        viewModelScope.launch {
            try {
                val id = editingId
                if (id == null) games.add(draft, Registration.MANUAL) else games.update(id, draft)
                didSave = true
                // Capas importadas que acabaram não sendo usadas.
                (importedCovers - draft.coverPath).forEach(covers::delete)
                importedCovers.clear()
                _saved.send(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _state.update { it.copy(saving = false, message = EditMessage.SAVE_FAILED) }
            }
        }
    }

    override fun onCleared() {
        // Saiu sem salvar: as capas copiadas nesta edição não servem para nada.
        if (!didSave) importedCovers.forEach(covers::delete)
    }

    private fun discardImported(path: String?) {
        if (path != null && importedCovers.remove(path)) covers.delete(path)
    }
}
