package com.personal.finanzas.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personal.finanzas.data.repository.FinanzasRepository
import com.personal.finanzas.util.CopiaSeguridad
import com.personal.finanzas.util.GestorCopias
import kotlinx.coroutines.launch

/** Mensaje que se muestra abajo en la pantalla de copias. */
data class MensajeCopia(val texto: String, val esError: Boolean = false)

/**
 * ViewModel de la pantalla "Copias de seguridad".
 *
 * Crear copia: junta todos los datos y los convierte en texto JSON.
 * Restaurar: primero se lee el archivo y se muestra qué contiene;
 * solo al confirmar se reemplazan los datos actuales.
 */
class CopiasViewModel(private val repository: FinanzasRepository) : ViewModel() {

    /** Copia leída de un archivo, a la espera de que confirmes la restauración. */
    var copiaLeida by mutableStateOf<CopiaSeguridad?>(null)
        private set

    var mensaje by mutableStateOf<MensajeCopia?>(null)
        private set

    var trabajando by mutableStateOf(false)
        private set

    /** Genera el texto del archivo de copia con todos los datos actuales. */
    suspend fun generarTextoCopia(): String =
        GestorCopias.crearTexto(repository.obtenerTodoParaCopia())

    fun copiaGuardada(exito: Boolean) {
        mensaje = if (exito) {
            MensajeCopia("Copia de seguridad guardada.")
        } else {
            MensajeCopia("No se pudo guardar la copia.", esError = true)
        }
    }

    /** Lee el archivo elegido. Todavía NO cambia nada en la app. */
    fun analizarCopia(texto: String) {
        val copia = GestorCopias.leerTexto(texto)
        if (copia == null) {
            copiaLeida = null
            mensaje = MensajeCopia(
                "El archivo no es una copia de seguridad válida.",
                esError = true
            )
        } else {
            copiaLeida = copia
            mensaje = null
        }
    }

    fun errorLectura() {
        mensaje = MensajeCopia("No se pudo leer el archivo.", esError = true)
    }

    fun cancelarRestauracion() {
        copiaLeida = null
    }

    /** Reemplaza TODOS los datos actuales por los de la copia. */
    fun restaurar() {
        val copia = copiaLeida ?: return
        if (trabajando) return

        trabajando = true
        viewModelScope.launch {
            repository.restaurarCopia(GestorCopias.aDatos(copia))
            trabajando = false
            copiaLeida = null
            mensaje = MensajeCopia(
                "Copia restaurada: ${copia.movimientos.size} movimientos."
            )
        }
    }

    fun limpiarMensaje() {
        mensaje = null
    }
}
