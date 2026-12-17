package com.personal.finanzas.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personal.finanzas.data.entities.Categoria
import com.personal.finanzas.data.entities.TipoMovimiento
import com.personal.finanzas.data.repository.FinanzasRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * ViewModel de la pantalla "Categorías".
 * Contiene las reglas: nombre obligatorio, sin repetidos y no borrar categorías en uso.
 */
class CategoriasViewModel(private val repository: FinanzasRepository) : ViewModel() {

    /** Todas las categorías (ingresos y gastos). La pantalla las filtra por pestaña. */
    val categorias: StateFlow<List<Categoria>> = repository.obtenerCategorias()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Mensaje corto para mostrar abajo en la pantalla (o null si no hay ninguno). */
    private val _mensaje = MutableStateFlow<String?>(null)
    val mensaje: StateFlow<String?> = _mensaje.asStateFlow()

    /**
     * Crea una categoría nueva (si existente == null) o renombra una existente.
     * Devuelve un texto de error si el nombre no es válido, o null si todo está bien.
     */
    fun guardar(nombreEscrito: String, tipo: TipoMovimiento, existente: Categoria?): String? {
        val nombre = nombreEscrito.trim()

        // ---- Validaciones ----
        if (nombre.isEmpty()) return "Escribe un nombre"
        if (nombre.length > 40) return "Máximo 40 caracteres"
        val repetida = categorias.value.any {
            it.tipo == tipo &&
                it.id != existente?.id &&          // no compararse consigo misma
                it.nombre.equals(nombre, ignoreCase = true)
        }
        if (repetida) return "Ya existe una categoría con ese nombre"

        // ---- Guardar en segundo plano ----
        viewModelScope.launch {
            if (existente == null) {
                repository.agregarCategoria(Categoria(nombre = nombre, tipo = tipo))
                _mensaje.value = "Categoría \"$nombre\" creada"
            } else if (existente.nombre != nombre) {
                repository.renombrarCategoria(existente, nombre)
                _mensaje.value = "Categoría renombrada a \"$nombre\""
            }
        }
        return null
    }

    /**
     * Elimina una categoría SOLO si ningún movimiento la usa.
     * Así nunca quedan movimientos con una categoría que ya no existe.
     */
    fun eliminar(categoria: Categoria) {
        viewModelScope.launch {
            val usos = repository.contarMovimientosDeCategoria(categoria)
            if (usos > 0) {
                _mensaje.value = "No se puede eliminar \"${categoria.nombre}\": " +
                    "la usan $usos movimiento(s)."
            } else {
                repository.eliminarCategoria(categoria)
                _mensaje.value = "Categoría \"${categoria.nombre}\" eliminada"
            }
        }
    }

    /** La pantalla avisa que ya mostró el mensaje. */
    fun mensajeMostrado() {
        _mensaje.value = null
    }
}
