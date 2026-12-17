package com.personal.finanzas.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personal.finanzas.data.dao.PresupuestoConGasto
import com.personal.finanzas.data.entities.TipoMovimiento
import com.personal.finanzas.data.repository.FinanzasRepository
import com.personal.finanzas.util.BalanceAcumulado
import com.personal.finanzas.util.CalculadoraFinanzas
import com.personal.finanzas.util.ResumenMes
import com.personal.finanzas.util.ResumenPresupuesto
import com.personal.finanzas.util.resumen
import com.personal.finanzas.util.resumenTotalPresupuestos
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.YearMonth

/**
 * El presupuesto del mes para el Dashboard: el total y el detalle por categoría.
 */
data class ResumenPresupuestoMes(
    val total: ResumenPresupuesto,
    val categorias: List<PresupuestoConGasto>,
)

/**
 * ViewModel del Dashboard (pantalla Inicio).
 * Guarda qué mes se está viendo y calcula su resumen.
 */
@OptIn(ExperimentalCoroutinesApi::class) // flatMapLatest aún se marca como "experimental"
class DashboardViewModel(private val repository: FinanzasRepository) : ViewModel() {

    /** Mes que se está mostrando. Empieza en el mes actual. */
    private val _mes = MutableStateFlow(YearMonth.now())
    val mes: StateFlow<YearMonth> = _mes.asStateFlow()

    /**
     * Resumen del mes seleccionado.
     * flatMapLatest: cada vez que cambia el mes, se consulta la base de datos
     * de ese mes (del día 1 al último día) y se calcula el resumen.
     * Además se actualiza solo cuando agregas, editas o borras un movimiento.
     */
    val resumen: StateFlow<ResumenMes?> = _mes
        .flatMapLatest { mes ->
            repository.obtenerMovimientosEntre(mes.atDay(1), mes.atEndOfMonth())
                .map { movimientos -> CalculadoraFinanzas.resumenDelMes(mes, movimientos) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /**
     * Balance acumulado: suma TODOS los movimientos desde el primero registrado
     * hasta el último día del mes que se está viendo.
     *
     * Las sumas las hace la base de datos (SQL), no la app, y se actualizan
     * solas cuando registras, editas o eliminas un movimiento.
     */
    val acumulado: StateFlow<BalanceAcumulado?> = _mes
        .flatMapLatest { mes ->
            val hasta = mes.atEndOfMonth()
            combine(
                repository.totalAcumuladoPorTipo(TipoMovimiento.INGRESO, hasta),
                repository.totalAcumuladoPorTipo(TipoMovimiento.GASTO, hasta)
            ) { ingresos, gastos -> BalanceAcumulado(ingresos, gastos) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /**
     * Resumen de los presupuestos del mes: suma de lo presupuestado por categoría
     * frente a lo gastado en esas mismas categorías.
     * null cuando ese mes no tiene ningún presupuesto: entonces
     * el Dashboard simplemente no muestra la tarjeta.
     */
    val presupuesto: StateFlow<ResumenPresupuestoMes?> = _mes
        .flatMapLatest { mes ->
            repository.obtenerPresupuestosConGasto(mes).map { presupuestos ->
                val total = resumenTotalPresupuestos(presupuestos)
                if (total == null) {
                    null
                } else {
                    ResumenPresupuestoMes(
                        total = total,
                        // Primero las categorías más usadas: así las que se
                        // están pasando quedan arriba
                        categorias = presupuestos.sortedByDescending {
                            it.resumen.porcentajeUsado ?: 0.0
                        }
                    )
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun mesAnterior() {
        _mes.value = _mes.value.minusMonths(1)
    }

    fun mesSiguiente() {
        _mes.value = _mes.value.plusMonths(1)
    }

    fun irAlMesActual() {
        _mes.value = YearMonth.now()
    }
}
