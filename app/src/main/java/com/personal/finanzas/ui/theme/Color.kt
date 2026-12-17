package com.personal.finanzas.ui.theme

import androidx.compose.ui.graphics.Color

// Colores de la marca (verde financiero)
val VerdePrincipal = Color(0xFF1B6E4F)
val VerdeClaro = Color(0xFF8BD6B4)
val VerdeContenedor = Color(0xFFA6F2CF)
val VerdeOscuroContenedor = Color(0xFF005138)

// Colores con significado: se usan en toda la app para diferenciar movimientos
val ColorIngreso = Color(0xFF2E7D32)   // Verde: dinero que entra
val ColorGasto = Color(0xFFC62828)     // Rojo: dinero que sale
val ColorNeutro = Color(0xFFF9A825)    // Amarillo: ingresos ≈ gastos

/**
 * Colores para los gráficos por categoría.
 * Se usan en orden: la primera categoría toma el primero, y así sucesivamente.
 * Si hay más categorías que colores, se vuelve a empezar desde el principio.
 */
val PaletaCategorias = listOf(
    Color(0xFF1B6E4F), // Verde oscuro
    Color(0xFF2E86AB), // Azul
    Color(0xFFE07A5F), // Naranja
    Color(0xFF8E7DBE), // Morado
    Color(0xFF3FA796), // Turquesa
    Color(0xFFD4A017), // Dorado
    Color(0xFFB5485D), // Vino
    Color(0xFF6B8E23), // Verde oliva
)
