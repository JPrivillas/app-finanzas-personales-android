package com.personal.finanzas.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personal.finanzas.data.entities.Categoria
import com.personal.finanzas.data.entities.MetodoPago
import com.personal.finanzas.data.entities.Movimiento
import com.personal.finanzas.data.entities.TipoMovimiento
import com.personal.finanzas.data.repository.FinanzasRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Todo lo que el usuario ha escrito o elegido en el formulario, más los errores. */
data class FormularioEstado(
    val valorTexto: String = "",            // Solo dígitos, ej. "3000000"
    val fecha: LocalDate = LocalDate.now(), // Por defecto: hoy
    val categoria: String = "",
    val descripcion: String = "",
    val metodoPago: String = "",
    val errorValor: String? = null,
    val errorCategoria: String? = null,
    val errorMetodo: String? = null,
    val guardando: Boolean = false,         // Evita guardar dos veces con doble toque
    val mensajeFinal: String? = null,       // Cuando tiene texto: se muestra y la pantalla se cierra
)

/**
 * ViewModel del formulario de movimientos. Sirve para 4 casos:
 * nuevo ingreso, nuevo gasto, editar ingreso y editar gasto.
 *
 * Recibe de la navegación (ruta "movimiento/{tipo}?id={id}"):
 * - tipo: INGRESO o GASTO.
 * - id: el movimiento a editar, o -1 si es uno nuevo.
 */
class FormularioMovimientoViewModel(
    private val repository: FinanzasRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    val tipo: TipoMovimiento = TipoMovimiento.valueOf(checkNotNull(savedStateHandle["tipo"]))

    private val idMovimiento: Long = savedStateHandle["id"] ?: -1L

    /** true si estamos editando un movimiento que ya existe. */
    val esEdicion: Boolean = idMovimiento != -1L

    /** El movimiento tal como estaba antes de editarlo. */
    private var original: Movimiento? = null

    /** Solo las categorías del tipo correspondiente. */
    val categorias: StateFlow<List<Categoria>> = repository.obtenerCategorias(tipo)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val metodos: StateFlow<List<MetodoPago>> = repository.obtenerMetodosPago()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Estado actual del formulario. La pantalla se redibuja cuando cambia. */
    var estado by mutableStateOf(FormularioEstado())
        private set

    init {
        if (!esEdicion) {
            // Movimiento nuevo: proponemos el método que usaste la última vez.
            // Así registrar el gasto del día es más rápido.
            viewModelScope.launch {
                val ultimo = repository.ultimoMovimiento(tipo)
                if (ultimo != null && estado.metodoPago.isBlank()) {
                    estado = estado.copy(metodoPago = ultimo.metodoPago)
                }
            }
        }

        // Si estamos editando, cargamos el movimiento y llenamos el formulario
        if (esEdicion) {
            viewModelScope.launch {
                val movimiento = repository.obtenerMovimiento(idMovimiento)
                if (movimiento != null) {
                    original = movimiento
                    estado = estado.copy(
                        valorTexto = movimiento.valor.toString(),
                        fecha = movimiento.fecha,
                        categoria = movimiento.categoria,
                        descripcion = movimiento.descripcion,
                        metodoPago = movimiento.metodoPago
                    )
                } else {
                    // Por si el movimiento ya no existe
                    estado = estado.copy(mensajeFinal = "El movimiento ya no existe")
                }
            }
        }
    }

    // ---------- Cambios que hace el usuario ----------

    fun cambiarValor(texto: String) {
        // Solo dígitos, sin ceros a la izquierda y máximo 12 cifras
        val digitos = texto.filter { it.isDigit() }.trimStart('0').take(12)
        estado = estado.copy(valorTexto = digitos, errorValor = null)
    }

    fun cambiarFecha(fecha: LocalDate) {
        estado = estado.copy(fecha = fecha)
    }

    fun cambiarCategoria(categoria: String) {
        estado = estado.copy(categoria = categoria, errorCategoria = null)
    }

    fun cambiarDescripcion(texto: String) {
        estado = estado.copy(descripcion = texto.take(100))
    }

    fun cambiarMetodo(metodo: String) {
        estado = estado.copy(metodoPago = metodo, errorMetodo = null)
    }

    // ---------- Guardar (nuevo o editado) ----------

    fun guardar() {
        if (estado.guardando) return
        // Si es edición pero el movimiento aún no ha cargado, no hacemos nada
        if (esEdicion && original == null) return

        val valor = estado.valorTexto.toLongOrNull() ?: 0L

        // Revisamos todos los campos obligatorios y marcamos los que faltan
        val errorValor = if (valor <= 0) "Escribe un valor mayor que cero" else null
        val errorCategoria = if (estado.categoria.isBlank()) "Elige una categoría" else null
        val errorMetodo = if (estado.metodoPago.isBlank()) "Elige un método" else null

        if (errorValor != null || errorCategoria != null || errorMetodo != null) {
            estado = estado.copy(
                errorValor = errorValor,
                errorCategoria = errorCategoria,
                errorMetodo = errorMetodo
            )
            return
        }

        estado = estado.copy(guardando = true)
        viewModelScope.launch {
            val anterior = original
            if (anterior != null) {
                // EDITAR: copy conserva el id y la fechaCreacion originales
                repository.actualizarMovimiento(
                    anterior.copy(
                        fecha = estado.fecha,
                        valor = valor,
                        categoria = estado.categoria,
                        descripcion = estado.descripcion.trim(),
                        metodoPago = estado.metodoPago
                    )
                )
                estado = estado.copy(guardando = false, mensajeFinal = "Cambios guardados")
            } else {
                // NUEVO
                repository.agregarMovimiento(
                    Movimiento(
                        tipo = tipo,
                        fecha = estado.fecha,
                        valor = valor,
                        categoria = estado.categoria,
                        descripcion = estado.descripcion.trim(),
                        metodoPago = estado.metodoPago
                    )
                )
                val texto = if (tipo == TipoMovimiento.INGRESO) "Ingreso guardado" else "Gasto guardado"
                estado = estado.copy(guardando = false, mensajeFinal = texto)
            }
        }
    }

    // ---------- Duplicar ----------

    /**
     * Crea un movimiento nuevo con los mismos datos, pero con la fecha de HOY.
     * Sirve para gastos que se repiten (arriendo, mercado, transporte...).
     */
    fun duplicar() {
        val original = original ?: return
        if (estado.guardando) return

        estado = estado.copy(guardando = true)
        viewModelScope.launch {
            repository.agregarMovimiento(
                original.copy(
                    id = 0,                              // id 0 = movimiento nuevo
                    fecha = LocalDate.now(),
                    fechaCreacion = System.currentTimeMillis()
                )
            )
            estado = estado.copy(guardando = false, mensajeFinal = "Movimiento duplicado con la fecha de hoy")
        }
    }

    // ---------- Eliminar ----------

    fun eliminar() {
        val movimiento = original ?: return
        viewModelScope.launch {
            repository.eliminarMovimiento(movimiento)
            estado = estado.copy(mensajeFinal = "Movimiento eliminado")
        }
    }
}
