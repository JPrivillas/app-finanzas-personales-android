package com.personal.finanzas.util

import com.personal.finanzas.data.dao.PresupuestoConGasto
import com.personal.finanzas.data.entities.Movimiento
import com.personal.finanzas.data.entities.TipoMovimiento
import java.time.YearMonth

/** Resultado del mes comparando ingresos y gastos. Cada uno tiene su mensaje sencillo. */
enum class EstadoBalance(val mensaje: String) {
    POSITIVO("Este mes tus ingresos fueron superiores a tus gastos."),
    IGUAL("Este mes tus ingresos fueron iguales a tus gastos."),
    NEGATIVO("Este mes tus gastos superaron tus ingresos."),
    SIN_DATOS("Aún no hay movimientos registrados en este mes.")
}

/** Total de dinero de una categoría. */
data class CategoriaTotal(val nombre: String, val total: Long)

/**
 * Comparación entre el presupuesto de un mes y lo que se gastó.
 * OJO: el presupuesto se compara contra los GASTOS, no contra los ingresos.
 */
data class ResumenPresupuesto(
    val presupuesto: Long,
    val gastos: Long,
) {
    /** Lo que queda por gastar. Si es negativo, te pasaste del presupuesto. */
    val disponible: Long get() = presupuesto - gastos

    /** (gastos / presupuesto) × 100. null si el presupuesto es cero. */
    val porcentajeUsado: Double?
        get() = if (presupuesto > 0) gastos * 100.0 / presupuesto else null

    val excedido: Boolean get() = gastos > presupuesto
}

/**
 * Convierte una fila de la consulta (categoría + presupuesto + gastado)
 * en la comparación con disponible, porcentaje y excedido.
 */
val PresupuestoConGasto.resumen: ResumenPresupuesto
    get() = ResumenPresupuesto(presupuesto = valor, gastos = gastado)

/**
 * Resumen de TODOS los presupuestos de un mes juntos.
 * Solo cuenta las categorías que tienen presupuesto definido:
 * lo presupuestado es la suma de sus montos y lo gastado, la suma de sus gastos.
 * Devuelve null si ese mes no tiene ningún presupuesto.
 */
fun resumenTotalPresupuestos(presupuestos: List<PresupuestoConGasto>): ResumenPresupuesto? =
    if (presupuestos.isEmpty()) {
        null
    } else {
        ResumenPresupuesto(
            presupuesto = presupuestos.sumOf { it.valor },
            gastos = presupuestos.sumOf { it.gastado }
        )
    }

/**
 * Balance acumulado: todo lo registrado desde el primer movimiento
 * hasta el final del mes que se está viendo.
 *
 * Balance acumulado = ingresos acumulados - gastos acumulados
 */
data class BalanceAcumulado(
    val ingresos: Long,
    val gastos: Long,
) {
    val balance: Long get() = ingresos - gastos

    /** false cuando todavía no hay ningún movimiento registrado. */
    val hayDatos: Boolean get() = ingresos > 0 || gastos > 0
}

/** Totales de un mes. Se usa en las estadísticas y en el historial mensual. */
data class BalanceMensual(
    val mes: YearMonth,
    val ingresos: Long,
    val gastos: Long,
) {
    val balance: Long get() = ingresos - gastos
}

/** Todo lo que el Dashboard necesita saber de un mes. */
data class ResumenMes(
    val mes: YearMonth,
    val ingresos: Long,                  // Suma de ingresos
    val gastos: Long,                    // Suma de gastos
    val balance: Long,                   // ingresos - gastos
    val porcentajeGastado: Double?,      // (gastos / ingresos) × 100. null si no hubo ingresos
    val porcentajeRestante: Double?,     // 100 - gastado (mínimo 0). null si no hubo ingresos
    val estado: EstadoBalance,
    val mayorGasto: CategoriaTotal?,     // Categoría donde más se gastó
    val mayorIngreso: CategoriaTotal?,   // Categoría que más dinero aportó
    val ultimosIngresos: List<Movimiento>,
    val ultimosGastos: List<Movimiento>,
)

/**
 * Aquí están TODAS las fórmulas financieras de la app, en un solo lugar.
 * No depende de pantallas ni de la base de datos: recibe una lista y calcula.
 */
object CalculadoraFinanzas {

    /**
     * Calcula el resumen de un mes.
     * @param movimientos los movimientos de ESE mes, del más reciente al más antiguo.
     */
    fun resumenDelMes(mes: YearMonth, movimientos: List<Movimiento>): ResumenMes {
        val ingresos = movimientos.filter { it.tipo == TipoMovimiento.INGRESO }
        val gastos = movimientos.filter { it.tipo == TipoMovimiento.GASTO }

        val totalIngresos = ingresos.sumOf { it.valor }
        val totalGastos = gastos.sumOf { it.valor }

        // BALANCE = INGRESOS - GASTOS
        val balance = totalIngresos - totalGastos

        // PORCENTAJE GASTADO = (GASTOS / INGRESOS) × 100
        // Si no hubo ingresos no se puede dividir entre cero: queda en null
        val porcentajeGastado =
            if (totalIngresos > 0) totalGastos * 100.0 / totalIngresos else null
        val porcentajeRestante = porcentajeGastado?.let { (100.0 - it).coerceAtLeast(0.0) }

        val estado = when {
            movimientos.isEmpty() -> EstadoBalance.SIN_DATOS
            totalIngresos > totalGastos -> EstadoBalance.POSITIVO
            totalIngresos == totalGastos -> EstadoBalance.IGUAL
            else -> EstadoBalance.NEGATIVO
        }

        return ResumenMes(
            mes = mes,
            ingresos = totalIngresos,
            gastos = totalGastos,
            balance = balance,
            porcentajeGastado = porcentajeGastado,
            porcentajeRestante = porcentajeRestante,
            estado = estado,
            mayorGasto = totalesPorCategoria(gastos).firstOrNull(),
            mayorIngreso = totalesPorCategoria(ingresos).firstOrNull(),
            ultimosIngresos = ingresos.take(3),
            ultimosGastos = gastos.take(3),
        )
    }

    /**
     * Totales de cada mes que tenga movimientos, del más reciente al más antiguo.
     * Sirve para el historial mensual (Fase 10).
     */
    fun historialMensual(movimientos: List<Movimiento>): List<BalanceMensual> =
        movimientos
            .groupBy { YearMonth.from(it.fecha) }
            .map { (mes, lista) -> totalesDe(mes, lista) }
            .sortedByDescending { it.mes }

    /**
     * Totales de los últimos [cantidad] meses terminando en [hasta], del más antiguo
     * al más reciente. Los meses sin movimientos aparecen en cero, para que el
     * gráfico de evolución no tenga huecos.
     */
    fun ultimosMeses(
        movimientos: List<Movimiento>,
        hasta: YearMonth,
        cantidad: Int
    ): List<BalanceMensual> {
        val porMes = movimientos.groupBy { YearMonth.from(it.fecha) }
        // Ej. con cantidad = 6 y hasta = septiembre: abril, mayo, ..., septiembre
        return (cantidad - 1 downTo 0).map { atras ->
            val mes = hasta.minusMonths(atras.toLong())
            totalesDe(mes, porMes[mes] ?: emptyList())
        }
    }

    /** Suma los ingresos y los gastos de una lista que ya pertenece a un mes. */
    private fun totalesDe(mes: YearMonth, movimientos: List<Movimiento>) = BalanceMensual(
        mes = mes,
        ingresos = movimientos.filter { it.tipo == TipoMovimiento.INGRESO }.sumOf { it.valor },
        gastos = movimientos.filter { it.tipo == TipoMovimiento.GASTO }.sumOf { it.valor },
    )

    /** Suma por categoría, de la mayor a la menor. Ej: [Vivienda $600.000, Alimentación $400.000] */
    fun totalesPorCategoria(movimientos: List<Movimiento>): List<CategoriaTotal> =
        movimientos
            .groupBy { it.categoria }
            .map { (nombre, lista) -> CategoriaTotal(nombre, lista.sumOf { it.valor }) }
            .sortedByDescending { it.total }
}
