package com.personal.finanzas.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.personal.finanzas.data.repository.FinanzasRepository
import com.personal.finanzas.util.LectorCsv
import com.personal.finanzas.util.ResultadoImportacion
import kotlinx.coroutines.launch

/** Los pasos de la importación. */
sealed interface EstadoImportacion {
    /** Todavía no se ha elegido archivo. */
    data object Inicial : EstadoImportacion

    /** Ya se leyó el archivo: se muestra la vista previa antes de guardar. */
    data class Analizado(val resultado: ResultadoImportacion) : EstadoImportacion

    /** Los movimientos ya se guardaron. */
    data class Terminado(val cantidad: Int) : EstadoImportacion

    /** No se pudo leer el archivo. */
    data class Error(val mensaje: String) : EstadoImportacion
}

/**
 * ViewModel de la pantalla "Importar".
 * Primero se analiza el archivo y se muestra qué se encontró;
 * los datos solo se guardan cuando el usuario confirma.
 */
class ImportarViewModel(private val repository: FinanzasRepository) : ViewModel() {

    var estado by mutableStateOf<EstadoImportacion>(EstadoImportacion.Inicial)
        private set

    /** Crear las categorías y métodos del archivo que aún no existan. */
    var crearFaltantes by mutableStateOf(true)
        private set

    var importando by mutableStateOf(false)
        private set

    fun cambiarCrearFaltantes(valor: Boolean) {
        crearFaltantes = valor
    }

    /** Analiza el texto del archivo. No guarda nada todavía. */
    fun analizarTexto(texto: String) {
        val resultado = LectorCsv.analizar(texto)
        estado = if (resultado.movimientos.isEmpty() && resultado.errores.isEmpty()) {
            EstadoImportacion.Error("El archivo está vacío.")
        } else {
            EstadoImportacion.Analizado(resultado)
        }
    }

    fun mostrarError(mensaje: String) {
        estado = EstadoImportacion.Error(mensaje)
    }

    /** Guarda en la base de datos los movimientos válidos. */
    fun importar() {
        val analizado = estado as? EstadoImportacion.Analizado ?: return
        if (importando) return

        importando = true
        viewModelScope.launch {
            val movimientos = analizado.resultado.movimientos
            repository.importarMovimientos(movimientos, crearFaltantes)
            importando = false
            estado = EstadoImportacion.Terminado(movimientos.size)
        }
    }

    fun reiniciar() {
        estado = EstadoImportacion.Inicial
    }
}
