package io.github.kalikylee.gaminghub.domain.model

enum class DraftError { NAME_BLANK, NAME_TOO_LONG, TEXT_TOO_LONG }

/** Dados que o usuário preenche ao cadastrar ou editar um jogo. */
data class GameDraft(
    val name: String,
    val coverPath: String? = null,
    val developer: String? = null,
    val publisher: String? = null,
    val description: String? = null,
    val sourcePlatform: String? = null,
    val packageName: String? = null,
    val userClassification: PortClassification? = null,
    val categoryIds: Set<Long> = emptySet(),
) {
    /** Remove espaços das pontas e troca textos vazios por `null`. */
    fun normalized(): GameDraft = copy(
        name = name.trim(),
        developer = developer.cleaned(),
        publisher = publisher.cleaned(),
        description = description.cleaned(),
        sourcePlatform = sourcePlatform.cleaned(),
        packageName = packageName.cleaned(),
    )

    /** `null` quando o rascunho (já normalizado) pode ser salvo. */
    fun validate(): DraftError? {
        val draft = normalized()
        return when {
            draft.name.isEmpty() -> DraftError.NAME_BLANK
            draft.name.length > MAX_NAME -> DraftError.NAME_TOO_LONG
            listOf(draft.developer, draft.publisher, draft.sourcePlatform, draft.packageName)
                .any { (it?.length ?: 0) > MAX_SHORT_TEXT } -> DraftError.TEXT_TOO_LONG
            (draft.description?.length ?: 0) > MAX_DESCRIPTION -> DraftError.TEXT_TOO_LONG
            else -> null
        }
    }

    companion object {
        const val MAX_NAME = 80
        const val MAX_SHORT_TEXT = 120
        const val MAX_DESCRIPTION = 2_000
    }
}

private fun String?.cleaned(): String? = this?.trim()?.takeIf { it.isNotEmpty() }
