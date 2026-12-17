package com.personal.finanzas.data.dao

import java.time.YearMonth

/**
 * Resultado de la consulta que cruza el presupuesto vigente de una categoría
 * con los gastos reales de esa categoría en el mes que se está viendo.
 * No es una tabla: es el resultado de un SELECT.
 *
 * Ejemplo: Alimentación, $500.000 desde septiembre 2026, gastado $320.000.
 */
data class PresupuestoConGasto(
    val id: Long,
    val categoriaId: Long,
    val categoria: String,   // Nombre de la categoría, para mostrarlo en pantalla
    val desdeAnio: Int,      // Desde cuándo rige este presupuesto
    val desdeMes: Int,
    val valor: Long,         // Lo presupuestado
    val gastado: Long,       // Lo realmente gastado en esa categoría ese mes
) {
    /** Mes desde el cual rige este presupuesto. */
    val desde: YearMonth get() = YearMonth.of(desdeAnio, desdeMes)

    /** true si el presupuesto se definió en el mes que se está viendo. */
    fun definidoEn(mes: YearMonth): Boolean = desde == mes
}
