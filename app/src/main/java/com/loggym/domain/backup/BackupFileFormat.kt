package com.loggym.domain.backup

import kotlinx.serialization.Serializable

/** UX-FB-27: só a extensão e o tipo declarado mudam; o conteúdo é o mesmo nos dois. */
@Serializable
enum class BackupFileFormat(val extension: String, val mimeType: String) {
    LOGGYM(".loggym", "application/octet-stream"),
    /** Aberto por leitores de texto e por assistentes de IA. */
    TXT(".txt", "text/plain");

    fun matches(name: String) = name.endsWith(extension, ignoreCase = true)

    companion object {
        fun of(name: String): BackupFileFormat? = entries.firstOrNull { it.matches(name) }

        /** Nome sem as extensões conhecidas, mesmo repetidas: `Treinos.txt.txt` vira `Treinos`. */
        tailrec fun baseName(name: String): String {
            val trimmed = name.trim()
            val format = of(trimmed) ?: return trimmed
            return baseName(trimmed.dropLast(format.extension.length))
        }
    }
}
