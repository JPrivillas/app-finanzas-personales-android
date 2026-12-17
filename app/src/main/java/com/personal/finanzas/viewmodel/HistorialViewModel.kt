package com.personal.finanzas.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personal.finanzas.data.repository.FinanzasRepository
import com.personal.finanzas.util.BalanceMensual
import com.personal.finanzas.util.CalculadoraFinanzas
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** Lo que muestra la pantalla "Historial mensual". */
data class HistorialEstado(
    val meses: List<BalanceMensual>,   // Del mes más reciente al más antiguo
    val totalIngresos: Long,
    val totalGastos: Long,
) {
    /** Balance acumulado de todos los meses juntos. */
    val balanceTotal: Long get() = totalIngresos - totalGastos

    /** Promedio de balance por mes. Sirve para saber cómo te ha ido en general. */
    val promedioBalance: Long
        get() = if (meses.isEmpty()) 0L else balanceTotal / meses.size
}

/**
 * ViewModel de la pantalla "Historial mensual".
 * Reutiliza CalculadoraFinanzas.historialMensual, la misma función
 * que ya usan las estadísticas.
 */
class HistorialViewModel(repository: FinanzasRepository) : ViewModel() {

    /** null = todavía cargando. */
    val estado: StateFlow<HistorialEstado?> = repository.obtenerMovimientos()
        .map { movimientos ->
            val meses = CalculadoraFinanzas.historialMensual(movimientos)
            HistorialEstado(
                meses = meses,
                totalIngresos = meses.sumOf { it.ingresos },
                totalGastos = meses.sumOf { it.gastos },
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}
