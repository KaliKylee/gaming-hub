package io.github.kalikylee.gaminghub.data.covers

import java.io.File

/** Regras de onde ficam as capas, usadas tanto pelo armazenamento quanto pelas telas. */
object CoverPaths {
    const val DIR = "covers"

    /** Arquivo de uma capa, ou `null` se o caminho não for de uma capa do app. */
    fun resolve(filesDir: File, relativePath: String): File? {
        if (!relativePath.startsWith("$DIR/") || relativePath.contains("..")) return null
        return File(filesDir, relativePath)
    }
}
