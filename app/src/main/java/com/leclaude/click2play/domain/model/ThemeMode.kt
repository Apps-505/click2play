package com.leclaude.click2play.domain.model

/** Affichage clair ou sombre de l'application. */
enum class ThemeMode {
    /** Suit le réglage du téléphone. */
    SYSTEM,
    LIGHT,
    DARK,
    ;

    fun isDark(systemInDark: Boolean): Boolean = when (this) {
        SYSTEM -> systemInDark
        LIGHT -> false
        DARK -> true
    }
}
