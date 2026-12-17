package com.personal.finanzas.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personal.finanzas.data.entities.Movimiento
import com.personal.finanzas.data.entities.TipoMovimiento
import com.personal.finanzas.data.repository.FinanzasRepository
import com.personal.finanzas.util.FiltroMovimientos
import com.personal.finanzas.util.FormatoFecha
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** Un grupo de la lista: el título del mes y sus movimientos. */
data class GrupoMes(
    val titulo: String,               // "Septiembre 2026"
    val movimientos: List<Movimiento>
)

/** Lo que se muestra en la pantalla después de aplicar los filtros. */
data class ResultadoMovimientos(
    val grupos: List<GrupoMes>,
    val cantidad: Int,
    val totalIngresos: Long,
    val totalGastos: Long,
)

/**
 * ViewModel de la pantalla "Movimientos".
 * Toma todos los movimientos, les aplica los filtros y los agrupa por mes.
 */
class MovimientosViewModel(repository: FinanzasRepository) : ViewModel() {

    /** Filtros activos. Al cambiarlos, la lista se recalcula sola. */
    private val _filtro = MutableStateFlow(FiltroMovimientos())
    val filtro: StateFlow<FiltroMovimientos> = _filtro.asStateFlow()

    /** Nombres de categorías y métodos, para las listas desplegables de los filtros. */
    val nombresCategorias: StateFlow<List<String>> = repository.obtenerCategorias()
        .map { lista -> lista.map { it.nombre }.distinct().sorted() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val nombresMetodos: StateFlow<List<String>> = repository.obtenerMetodosPago()
        .map { lista -> lista.map { it.nombre } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /**
     * combine: une la lista de la base de datos con los filtros.
     * Cada vez que cambia cualquiera de los dos, se vuelve a calcular.
     * null = todavía cargando.
     */
    val resultado: StateFlow<ResultadoMovimientos?> =
        combine(repository.obtenerMovimientos(), _filtro) { lista, filtro ->
            val filtrados = filtro.aplicar(lista)
            ResultadoMovimientos(
                // groupBy mantiene el orden: el mes más reciente queda primero
                grupos = filtrados.groupBy { FormatoFecha.mesAnio(it.fecha) }
                    .map { (titulo, movimientos) -> GrupoMes(titulo, movimientos) },
                cantidad = filtrados.size,
                totalIngresos = filtrados.filter { it.tipo == TipoMovimiento.INGRESO }
                    .sumOf { it.valor },
                totalGastos = filtrados.filter { it.tipo == TipoMovimiento.GASTO }
                    .sumOf { it.valor },
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    // ---------- Cambios de filtros ----------

    /** Chips de arriba: Todos / Ingresos / Gastos. */
    fun cambiarTipo(tipo: TipoMovimiento?) {
        _filtro.value = _filtro.value.copy(tipo = tipo)
    }

    /** Búsqueda por descripción. */
    fun cambiarTexto(texto: String) {
        _filtro.value = _filtro.value.copy(texto = texto)
    }

    /** Se llama al pulsar "Aplicar" en la hoja de filtros. */
    fun aplicarFiltro(nuevo: FiltroMovimientos) {
        _filtro.value = nuevo
    }

    fun limpiarFiltros() {
        _filtro.value = FiltroMovimientos()
    }
}
