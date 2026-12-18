package io.github.kalikylee.gaminghub.domain.classify

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull

/**
 * Lê o arquivo `catalog.json`.
 *
 * Formato:
 * ```
 * { "schemaVersion": 1, "catalogVersion": 7, "entries": [ { "id": "...", "gameName": "...", ... } ] }
 * ```
 * `catalogVersion` (opcional, padrão 0) é aumentado a cada publicação assinada.
 * Uma entrada com erro é ignorada (e avisada em Ajustes) sem derrubar as demais.
 * Arquivo ilegível ou de versão desconhecida resulta em catálogo vazio: na dúvida,
 * nenhum jogo é marcado como verificado.
 */
object CatalogJson : CatalogParser {
    const val SUPPORTED_SCHEMA = 1

    private val json = Json { ignoreUnknownKeys = true }

    @Serializable
    private class EntryDto(
        val id: String? = null,
        val gameName: String? = null,
        val packageName: String? = null,
        val certificateSha256: List<String>? = null,
        val classification: String? = null,
        val developer: String? = null,
        val sourceUrl: String? = null,
        val notes: String? = null,
    )

    override fun parse(text: String): PortCatalog {
        val root = try {
            json.parseToJsonElement(text)
        } catch (e: Exception) {
            return PortCatalog.unreadable(listOf("O catálogo não é um JSON válido."))
        }
        if (root !is JsonObject) return PortCatalog.unreadable(listOf("O catálogo precisa ser um objeto JSON."))

        val version = (root["schemaVersion"] as? JsonPrimitive)?.intOrNull
        if (version != SUPPORTED_SCHEMA) {
            return PortCatalog.unreadable(
                listOf("Versão do catálogo não suportada (esperado $SUPPORTED_SCHEMA, veio ${version ?: "nenhuma"})."),
            )
        }
        val catalogVersion = (root["catalogVersion"] as? JsonPrimitive)?.intOrNull ?: 0
        if (catalogVersion < 0) return PortCatalog.unreadable(listOf("catalogVersion não pode ser negativo."))
        val list = root["entries"] as? JsonArray
            ?: return PortCatalog.unreadable(listOf("O catálogo não tem a lista \"entries\"."))

        val valid = mutableListOf<CatalogEntry>()
        val problems = mutableListOf<String>()
        list.forEachIndexed { index, element ->
            val number = index + 1
            val raw = try {
                val dto = json.decodeFromJsonElement(EntryDto.serializer(), element)
                RawCatalogEntry(
                    id = dto.id,
                    gameName = dto.gameName,
                    packageName = dto.packageName,
                    certificateSha256 = dto.certificateSha256,
                    classification = dto.classification,
                    developer = dto.developer,
                    sourceUrl = dto.sourceUrl,
                    notes = dto.notes,
                )
            } catch (e: Exception) {
                problems += "Entrada $number ignorada: formato inválido."
                return@forEachIndexed
            }
            when (val check = raw.validate()) {
                is EntryCheck.Valid -> valid += check.entry
                is EntryCheck.Invalid -> problems += "Entrada $number ignorada: ${check.reason}."
            }
        }
        return PortCatalog.of(valid, problems, catalogVersion)
    }
}
