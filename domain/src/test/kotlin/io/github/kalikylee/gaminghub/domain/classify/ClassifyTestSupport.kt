package io.github.kalikylee.gaminghub.domain.classify

import io.github.kalikylee.gaminghub.domain.model.PortClassification

const val CERT_A = "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"
const val CERT_B = "BBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBBB"
const val CERT_C = "CCCCCCCCCCCCCCCCCCCCCCCCCCCCCCCCCCCCCCCCCCCCCCCCCCCCCCCCCCCCCCCC"

fun entry(
    id: String = "e1",
    packageName: String = "com.exemplo.jogo",
    certificates: Set<String> = setOf(CERT_A),
    classification: PortClassification = PortClassification.OFFICIAL_PORT,
    sourceUrl: String? = "https://exemplo.com/fonte",
) = CatalogEntry(
    id = id,
    gameName = "Jogo $id",
    packageName = packageName,
    certificates = certificates,
    classification = classification,
    developer = null,
    sourceUrl = sourceUrl,
    notes = null,
)

fun identity(
    packageName: String = "com.exemplo.jogo",
    certificates: Set<String> = setOf(CERT_A),
    installer: String? = null,
) = AppIdentity(packageName, certificates, installer)

fun catalogOf(vararg entries: CatalogEntry) = PortCatalog.of(entries.toList())

class FakeCatalogRepository(var catalog: PortCatalog = PortCatalog.EMPTY) : CatalogRepository {
    override suspend fun load(): PortCatalog = catalog
}

class FakeAppIdentityReader(private val apps: Map<String, AppIdentity> = emptyMap()) : AppIdentityReader {
    val reads = mutableListOf<String>()

    override suspend fun read(packageName: String): AppIdentity? {
        reads += packageName
        return apps[packageName]
    }
}
