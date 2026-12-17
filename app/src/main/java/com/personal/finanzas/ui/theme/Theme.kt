package com.personal.finanzas.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

// Esquema de colores para modo claro
private val EsquemaClaro = lightColorScheme(
    primary = VerdePrincipal,
    primaryContainer = VerdeContenedor,
    onPrimaryContainer = VerdeOscuroContenedor,
)

// Esquema de colores para modo oscuro
private val EsquemaOscuro = darkColorScheme(
    primary = VerdeClaro,
    primaryContainer = VerdeOscuroContenedor,
    onPrimaryContainer = VerdeContenedor,
)

/**
 * Tema de la app. Todo lo que esté dentro de FinanzasTheme { ... }
 * usa estos colores y esta tipografía. Sigue el modo claro/oscuro del teléfono.
 */
@Composable
fun FinanzasTheme(
    modoOscuro: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (modoOscuro) EsquemaOscuro else EsquemaClaro,
        typography = Typography,
        content = content
    )
}
