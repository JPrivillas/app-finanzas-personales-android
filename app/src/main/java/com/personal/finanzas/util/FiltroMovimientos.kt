package com.personal.finanzas.util

import com.personal.finanzas.data.entities.Movimiento
import com.personal.finanzas.data.entities.TipoMovimiento
import java.time.LocalDate

/**
 * Los filtros de la pantalla "Movimientos".
 * Un campo en null (o texto vacío) significa "no filtrar por eso".
 *
 * Ejemplo: tipo = GASTO, desde = 01/09/2026, valorMinimo = 50000
 * -> solo gastos de septiembre en adelante de $50.000 o más.
 */
data class FiltroMovimientos(
    val tipo: TipoMovimiento? = null,   // null = Todos
    val texto: String = "",             // Búsqueda dentro de la descripción
    val desde: LocalDate? = null,       // Fecha inicial
    val hasta: LocalDate? = null,       // Fecha final
    val categoria: String? = null,
    val metodoPago: String? = null,
    val valorMinimo: Long? = null,
    val valorMaximo: Long? = null,
) {

    /** Cuántos filtros están activos. Se muestra como un número junto al embudo. */
    val cantidadActivos: Int
        get() = listOfNotNull(
            tipo, desde, hasta, categoria, metodoPago, valorMinimo, valorMaximo
        ).size + if (texto.isBlank()) 0 else 1

    val hayFiltros: Boolean get() = cantidadActivos > 0

    /** ¿Este movimiento cumple TODAS las condiciones? */
    fun coincide(movimiento: Movimiento): Boolean {
        if (tipo != null && movimiento.tipo != tipo) return false
        if (desde != null && movimiento.fecha < desde) return false
        if (hasta != null && movimiento.fecha > hasta) return false
        if (categoria != null && movimiento.categoria != categoria) return false
        if (metodoPago != null && movimiento.metodoPago != metodoPago) return false
        if (valorMinimo != null && movimiento.valor < valorMinimo) return false
        if (valorMaximo != null && movimiento.valor > valorMaximo) return false
        if (texto.isNotBlank() &&
            !movimiento.descripcion.contains(texto.trim(), ignoreCase = true)
        ) return false
        return true
    }

    /** Deja solo los movimientos que cumplen los filtros, en el mismo orden. */
    fun aplicar(movimientos: List<Movimiento>): List<Movimiento> =
        if (!hayFiltros) movimientos else movimientos.filter { coincide(it) }
}
