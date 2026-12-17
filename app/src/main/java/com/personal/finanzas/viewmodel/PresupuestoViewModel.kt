package com.personal.finanzas.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personal.finanzas.data.dao.PresupuestoConGasto
import com.personal.finanzas.data.entities.Categoria
import com.personal.finanzas.data.entities.TipoMovimiento
import com.personal.finanzas.data.repository.FinanzasRepository
import com.personal.finanzas.util.FormatoFecha
import com.personal.finanzas.util.ResumenPresupuesto
import com.personal.finanzas.util.resumenTotalPresupuestos
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.YearMonth

/** Lo que muestra la pantalla de presupuestos para el mes elegido. */
data class PresupuestoEstado(
    val mes: YearMonth,
    /** Presupuestos que rigen este mes, cada uno con su gasto real. */
    val presupuestos: List<PresupuestoConGasto>,
    /** Categorías de gasto que no tienen presupuesto vigente este mes. */
    val categoriasDisponibles: List<Categoria>,
) {
    /** Suma de todos los presupuestos del mes. null si no hay ninguno. */
    val total: ResumenPresupuesto? get() = resumenTotalPresupuestos(presupuestos)

    val hayPresupuestos: Boolean get() = presupuestos.isNotEmpty()
}

/**
 * ViewModel de la pantalla "Presupuesto".
 *
 * Un presupuesto rige DESDE el mes en que se crea en adelante: los meses
 * siguientes lo heredan solos. Si lo editas estando en otro mes, el cambio
 * aplica de ese mes en adelante y los anteriores conservan lo que tenían.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class PresupuestoViewModel(private val repository: FinanzasRepository) : ViewModel() {

    private val _mes = MutableStateFlow(YearMonth.now())
    val mes: StateFlow<YearMonth> = _mes.asStateFlow()

    /** Mensajes cortos para el usuario (confirmaciones y errores). */
    private val _mensaje = MutableStateFlow<String?>(null)
    val mensaje: StateFlow<String?> = _mensaje.asStateFlow()

    /**
     * Une dos fuentes: los presupuestos vigentes del mes (con su gasto real)
     * y las categorías de gasto, para saber cuáles quedan libres.
     */
    val estado: StateFlow<PresupuestoEstado?> = _mes
        .flatMapLatest { mes ->
            combine(
                repository.obtenerPresupuestosConGasto(mes),
                repository.obtenerCategorias(TipoMovimiento.GASTO)
            ) { presupuestos, categorias ->
                val yaPresupuestadas = presupuestos.map { it.categoriaId }.toSet()
                PresupuestoEstado(
                    mes = mes,
                    presupuestos = presupuestos,
                    categoriasDisponibles = categorias.filterNot { it.id in yaPresupuestadas },
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    // ---------- Crear y editar ----------

    /**
     * Crea un presupuesto o cambia su valor, SIEMPRE desde el mes que se está viendo
     * en adelante. Devuelve un texto de error si algo no es válido, o null si todo está bien.
     *
     * @param existente el presupuesto que se está editando, o null si es nuevo.
     */
    fun guardar(
        categoria: Categoria?,
        valor: Long?,
        existente: PresupuestoConGasto?
    ): String? {
        // ---- Validaciones ----
        if (existente == null && categoria == null) return "Elige una categoría"
        if (valor == null || valor <= 0) return "Escribe un valor mayor que cero"

        val mes = _mes.value
        val categoriaId = existente?.categoriaId ?: categoria!!.id
        val nombre = existente?.categoria ?: categoria!!.nombre

        viewModelScope.launch {
            repository.establecerPresupuesto(categoriaId, mes, valor)
            _mensaje.value = "$nombre: presupuesto desde ${FormatoFecha.mesAnio(mes)} en adelante"
        }
        return null
    }

    // ---------- Eliminar ----------

    /**
     * Quita el presupuesto de esa categoría desde el mes que se está viendo en adelante.
     * Los meses anteriores conservan el suyo y los GASTOS no se tocan nunca.
     */
    fun eliminar(presupuesto: PresupuestoConGasto) {
        val mes = _mes.value
        viewModelScope.launch {
            repository.quitarPresupuestoDesde(presupuesto.categoriaId, mes)
            _mensaje.value =
                "${presupuesto.categoria} sin presupuesto desde ${FormatoFecha.mesAnio(mes)}"
        }
    }

    fun mensajeMostrado() {
        _mensaje.value = null
    }

    // ---------- Mes ----------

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
