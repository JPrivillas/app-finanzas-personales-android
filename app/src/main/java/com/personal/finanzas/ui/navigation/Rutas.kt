package com.personal.finanzas.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.ui.graphics.vector.ImageVector
import com.personal.finanzas.data.entities.TipoMovimiento

/**
 * Lista de las pantallas principales (las pestañas de la barra inferior).
 * - ruta: identificador interno que usa la navegación.
 * - titulo: texto que ve el usuario.
 * - icono: dibujo de la pestaña.
 */
enum class Rutas(val ruta: String, val titulo: String, val icono: ImageVector) {
    INICIO("inicio", "Inicio", Icons.Filled.Home),
    MOVIMIENTOS("movimientos", "Movimientos", Icons.AutoMirrored.Filled.ReceiptLong),
    ESTADISTICAS("estadisticas", "Estadísticas", Icons.Filled.BarChart),
    MAS("mas", "Más", Icons.Filled.MoreHoriz),
}

/**
 * Pantallas secundarias: se abren desde otra pantalla y tienen botón "Volver".
 * En ellas no se muestran la barra inferior ni el botón (+).
 */
object RutasSecundarias {
    const val CATEGORIAS = "categorias"
    const val HISTORIAL = "historial"
    const val PRESUPUESTO = "presupuesto"
    const val EXPORTAR = "exportar"
    const val IMPORTAR = "importar"
    const val COPIAS = "copias"

    // Formulario de movimiento (nuevo o edición).
    // {tipo} = INGRESO o GASTO. {id} es opcional: si no se envía vale -1 (movimiento nuevo).
    const val FORMULARIO_MOVIMIENTO = "movimiento/{tipo}?id={id}"
    fun nuevoMovimiento(tipo: TipoMovimiento) = "movimiento/${tipo.name}"
    fun editarMovimiento(tipo: TipoMovimiento, id: Long) = "movimiento/${tipo.name}?id=$id"
}
