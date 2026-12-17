package com.personal.finanzas.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personal.finanzas.data.entities.TipoMovimiento
import com.personal.finanzas.data.repository.FinanzasRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/** Datos que muestra la pantalla "Más" sobre el contenido de la base de datos. */
data class EstadoBaseDatos(
    val categoriasIngreso: Int = 0,
    val categoriasGasto: Int = 0,
    val metodosPago: Int = 0,
    val movimientos: Int = 0,
)

/**
 * ViewModel de la pantalla "Más".
 *
 * MVVM en pocas palabras:
 *   Pantalla (View)  --pide datos-->  ViewModel  --pide datos-->  Repositorio  -->  Room
 * El ViewModel prepara los datos listos para mostrar y sobrevive a giros de pantalla.
 */
class MasViewModel(repository: FinanzasRepository) : ViewModel() {

    /**
     * combine junta varios Flows en uno solo: cada vez que cambia
     * cualquiera de los conteos, se genera un EstadoBaseDatos nuevo.
     * stateIn lo convierte en un StateFlow que la pantalla puede observar.
     */
    val estado: StateFlow<EstadoBaseDatos> = combine(
        repository.contarCategorias(TipoMovimiento.INGRESO),
        repository.contarCategorias(TipoMovimiento.GASTO),
        repository.obtenerMetodosPago(),
        repository.contarMovimientos()
    ) { ingresos, gastos, metodos, movimientos ->
        EstadoBaseDatos(
            categoriasIngreso = ingresos,
            categoriasGasto = gastos,
            metodosPago = metodos.size,
            movimientos = movimientos
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = EstadoBaseDatos()
    )
}
