package com.personal.finanzas.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personal.finanzas.data.entities.Movimiento
import com.personal.finanzas.data.entities.TipoMovimiento
import com.personal.finanzas.data.repository.FinanzasRepository
import com.personal.finanzas.util.FiltroMovimientos
import com.personal.finanzas.util.GeneradorCsv
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.YearMonth

/** Qué período se va a exportar. */
enum class PeriodoExportacion(val etiqueta: String) {
    TODO("Todo el historial"),
    MES("Un mes específico"),
    RANGO("Un rango de fechas"),
}

/** Opciones elegidas en la pantalla de exportación. */
data class OpcionesExportacion(
    val tipo: TipoMovimiento? = null,           // null = ingresos y gastos
    val periodo: PeriodoExportacion = PeriodoExportacion.TODO,
    val mes: YearMonth = YearMonth.now(),
    val desde: LocalDate? = null,
    val hasta: LocalDate? = null,
) {
    /** Convierte las opciones en el filtro que ya usa la pantalla de movimientos. */
    fun filtro(): FiltroMovimientos = when (periodo) {
        PeriodoExportacion.TODO -> FiltroMovimientos(tipo = tipo)
        PeriodoExportacion.MES -> FiltroMovimientos(
            tipo = tipo,
            desde = mes.atDay(1),
            hasta = mes.atEndOfMonth()
        )
        PeriodoExportacion.RANGO -> FiltroMovimientos(tipo = tipo, desde = desde, hasta = hasta)
    }
}

/**
 * ViewModel de la pantalla "Exportar".
 * Prepara la lista de movimientos según lo elegido y genera el texto CSV.
 * Quien guarda el archivo es la pantalla, usando el selector de archivos de Android.
 */
class ExportarViewModel(repository: FinanzasRepository) : ViewModel() {

    private val _opciones = MutableStateFlow(OpcionesExportacion())
    val opciones: StateFlow<OpcionesExportacion> = _opciones.asStateFlow()

    /** Los movimientos que se exportarán con las opciones actuales. */
    val movimientos: StateFlow<List<Movimiento>> =
        combine(repository.obtenerMovimientos(), _opciones) { lista, opciones ->
            opciones.filtro().aplicar(lista)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun cambiarTipo(tipo: TipoMovimiento?) {
        _opciones.value = _opciones.value.copy(tipo = tipo)
    }

    fun cambiarPeriodo(periodo: PeriodoExportacion) {
        _opciones.value = _opciones.value.copy(periodo = periodo)
    }

    fun mesAnterior() {
        _opciones.value = _opciones.value.copy(mes = _opciones.value.mes.minusMonths(1))
    }

    fun mesSiguiente() {
        _opciones.value = _opciones.value.copy(mes = _opciones.value.mes.plusMonths(1))
    }

    fun irAlMesActual() {
        _opciones.value = _opciones.value.copy(mes = YearMonth.now())
    }

    fun cambiarDesde(fecha: LocalDate?) {
        _opciones.value = _opciones.value.copy(desde = fecha)
    }

    fun cambiarHasta(fecha: LocalDate?) {
        _opciones.value = _opciones.value.copy(hasta = fecha)
    }

    /** El contenido completo del archivo CSV. */
    fun generarCsv(): String = GeneradorCsv.generar(movimientos.value)

    /** Nombre sugerido del archivo, por ejemplo "finanzas_gastos_2026-09.csv". */
    fun nombreArchivo(): String {
        val opciones = _opciones.value
        val queTipo = when (opciones.tipo) {
            TipoMovimiento.INGRESO -> "ingresos"
            TipoMovimiento.GASTO -> "gastos"
            null -> "movimientos"
        }
        val cuando = when (opciones.periodo) {
            PeriodoExportacion.TODO -> "historial"
            PeriodoExportacion.MES -> opciones.mes.toString()          // 2026-09
            PeriodoExportacion.RANGO -> "${opciones.desde ?: "inicio"}_a_${opciones.hasta ?: "hoy"}"
        }
        return "finanzas_${queTipo}_$cuando.csv"
    }
}
