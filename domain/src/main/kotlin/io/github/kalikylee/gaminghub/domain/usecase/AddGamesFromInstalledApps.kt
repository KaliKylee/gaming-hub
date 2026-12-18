package io.github.kalikylee.gaminghub.domain.usecase

import io.github.kalikylee.gaminghub.domain.model.GameDraft
import io.github.kalikylee.gaminghub.domain.model.InstalledApp
import io.github.kalikylee.gaminghub.domain.model.Registration
import io.github.kalikylee.gaminghub.domain.repository.GameRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.first

/**
 * Cadastra apps instalados que o usuário marcou como jogos.
 *
 * Só nome e pacote são preenchidos: desenvolvedora, plataforma de origem e o resto
 * não são conhecidos e não são inventados.
 */
class AddGamesFromInstalledApps @Inject constructor(
    private val games: GameRepository,
) {
    /** Devolve quantos jogos foram adicionados (apps já na biblioteca são ignorados). */
    suspend operator fun invoke(apps: List<InstalledApp>): Int {
        val existing = games.observeGames().first().mapNotNull { it.packageName }.toSet()
        var added = 0
        apps.distinctBy { it.packageName }
            .filter { it.packageName !in existing }
            .forEach { app ->
                val draft = GameDraft(name = app.label, packageName = app.packageName).normalized()
                if (draft.validate() == null) {
                    games.add(draft, Registration.AUTOMATIC)
                    added++
                }
            }
        return added
    }
}
