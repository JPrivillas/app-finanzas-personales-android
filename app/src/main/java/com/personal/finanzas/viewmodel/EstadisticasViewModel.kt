package com.personal.finanzas.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personal.finanzas.data.entities.TipoMovimiento
import com.personal.finanzas.data.repository.FinanzasRepository
import com.personal.finanzas.util.BalanceMensual
import com.personal.finanzas.util.CalculadoraFinanzas
import com.personal.finanzas.util.CategoriaTotal
import com.personal.finanzas.util.ResumenMes
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.YearMonth

/** Todo lo que muestra la pantalla de estadísticas. */
data class EstadisticasEstado(
    val resumen: ResumenMes,
    val ingresosPorCategoria: List<CategoriaTotal>,
    val gastosPorCategoria: List<CategoriaTotal>,
    val evolucion: List<BalanceMensual>,   // Últimos 6 meses
)

/** Cuántos meses muestra el gráfico de evolución. */
private const val MESES_EVOLUCION = 6

/**
 * ViewModel de la pantalla "Estadísticas".
 * Trabaja con TODOS los movimientos: del mes elegido saca las categorías
 * y de los últimos meses saca la evolución del balance.
 */
class EstadisticasViewModel(repository: FinanzasRepository) : ViewModel() {

    private val _mes = MutableStateFlow(YearMonth.now())
    val mes: StateFlow<YearMonth> = _mes.asStateFlow()

    val estado: StateFlow<EstadisticasEstado?> =
        combine(repository.obtenerMovimientos(), _mes) { todos, mes ->
            val delMes = todos.filter { YearMonth.from(it.fecha) == mes }
            EstadisticasEstado(
                resumen = CalculadoraFinanzas.resumenDelMes(mes, delMes),
                ingresosPorCategoria = CalculadoraFinanzas.totalesPorCategoria(
                    delMes.filter { it.tipo == TipoMovimiento.INGRESO }
                ),
                gastosPorCategoria = CalculadoraFinanzas.totalesPorCategoria(
                    delMes.filter { it.tipo == TipoMovimiento.GASTO }
                ),
                evolucion = CalculadoraFinanzas.ultimosMeses(todos, mes, MESES_EVOLUCION),
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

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
