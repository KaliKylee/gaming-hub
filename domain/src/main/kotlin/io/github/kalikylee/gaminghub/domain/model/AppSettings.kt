package io.github.kalikylee.gaminghub.domain.model

enum class ThemeMode { DARK, LIGHT, SYSTEM }

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val useDynamicColor: Boolean = false,
    /** Atualizar o catálogo de ports sozinho, no máximo uma vez por dia. Desligado por padrão. */
    val autoUpdateCatalog: Boolean = false,
    /** Última vez que o catálogo foi verificado (0 = nunca). */
    val lastCatalogCheckMillis: Long = 0L,
)
