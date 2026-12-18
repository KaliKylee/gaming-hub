package io.github.kalikylee.gaminghub.domain.classify

/** O que o Android permite ler sobre um app instalado. */
data class AppIdentity(
    val packageName: String,
    /** SHA-256 normalizado dos certificados atuais do app. Vazio se não deu para ler. */
    val certificates: Set<String>,
    /** Pacote que instalou o app (ex.: a loja). É só informativo e não classifica nada. */
    val installerPackage: String?,
)

/** Resultado de conferir um jogo com o catálogo. */
sealed interface Verification {
    /** Ainda não conferido (usado só enquanto a conferência roda). */
    data object NotChecked : Verification

    /** O jogo não tem app associado, então não há o que conferir. */
    data object NoApp : Verification

    data class NotInstalled(val packageName: String) : Verification

    data class NotInCatalog(val identity: AppIdentity, val catalogIsEmpty: Boolean) : Verification

    /** O pacote está no catálogo, mas o certificado do app não pôde ser lido. */
    data class CertificateUnreadable(val identity: AppIdentity, val entry: CatalogEntry) : Verification

    /** Mesmo nome de pacote de uma entrada do catálogo, mas outro certificado. */
    data class CertificateMismatch(val identity: AppIdentity, val entry: CatalogEntry) : Verification

    /** Pacote e certificado batem com a entrada. */
    data class Matched(val identity: AppIdentity, val entry: CatalogEntry) : Verification
}

val Verification.identity: AppIdentity?
    get() = when (this) {
        is Verification.NotInCatalog -> identity
        is Verification.CertificateUnreadable -> identity
        is Verification.CertificateMismatch -> identity
        is Verification.Matched -> identity
        Verification.NotChecked, Verification.NoApp, is Verification.NotInstalled -> null
    }

/** A entrada do catálogo que tem o mesmo pacote do app, se houver. */
val Verification.catalogEntry: CatalogEntry?
    get() = when (this) {
        is Verification.CertificateUnreadable -> entry
        is Verification.CertificateMismatch -> entry
        is Verification.Matched -> entry
        Verification.NotChecked, Verification.NoApp, is Verification.NotInstalled, is Verification.NotInCatalog -> null
    }

/**
 * Confere um app com o catálogo.
 *
 * Regra central do projeto: **o nome do pacote sozinho nunca classifica um jogo**.
 * Só há [Verification.Matched] quando todos os certificados que assinam o app
 * instalado constam da mesma entrada que tem o mesmo nome de pacote.
 */
fun verify(packageName: String?, identity: AppIdentity?, catalog: PortCatalog): Verification {
    if (packageName == null) return Verification.NoApp
    if (identity == null) return Verification.NotInstalled(packageName)

    val candidates = catalog.entriesFor(packageName)
    if (candidates.isEmpty()) return Verification.NotInCatalog(identity, catalogIsEmpty = catalog.isEmpty)
    if (identity.certificates.isEmpty()) return Verification.CertificateUnreadable(identity, candidates.first())

    val matching = candidates.firstOrNull { entry -> identity.certificates.all { it in entry.certificates } }
    return if (matching != null) {
        Verification.Matched(identity, matching)
    } else {
        Verification.CertificateMismatch(identity, candidates.first())
    }
}
