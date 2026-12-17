package com.personal.finanzas.viewmodel

import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.personal.finanzas.FinanzasApp

/**
 * "Fábrica" de ViewModels: explica cómo crear cada ViewModel
 * entregándole el repositorio que vive en FinanzasApp.
 *
 * Uso en una pantalla:
 *     val vm: MasViewModel = viewModel(factory = AppViewModelProvider.Factory)
 *
 * Cada vez que creemos un ViewModel nuevo, se agrega aquí un "initializer".
 */
object AppViewModelProvider {
    val Factory = viewModelFactory {
        initializer {
            val app = this[APPLICATION_KEY] as FinanzasApp
            MasViewModel(app.repository)
        }
        initializer {
            val app = this[APPLICATION_KEY] as FinanzasApp
            CategoriasViewModel(app.repository)
        }
        initializer {
            val app = this[APPLICATION_KEY] as FinanzasApp
            MovimientosViewModel(app.repository)
        }
        initializer {
            val app = this[APPLICATION_KEY] as FinanzasApp
            DashboardViewModel(app.repository)
        }
        initializer {
            val app = this[APPLICATION_KEY] as FinanzasApp
            EstadisticasViewModel(app.repository)
        }
        initializer {
            val app = this[APPLICATION_KEY] as FinanzasApp
            HistorialViewModel(app.repository)
        }
        initializer {
            val app = this[APPLICATION_KEY] as FinanzasApp
            PresupuestoViewModel(app.repository)
        }
        initializer {
            val app = this[APPLICATION_KEY] as FinanzasApp
            ExportarViewModel(app.repository)
        }
        initializer {
            val app = this[APPLICATION_KEY] as FinanzasApp
            ImportarViewModel(app.repository)
        }
        initializer {
            val app = this[APPLICATION_KEY] as FinanzasApp
            CopiasViewModel(app.repository)
        }
        initializer {
            val app = this[APPLICATION_KEY] as FinanzasApp
            // createSavedStateHandle() entrega los argumentos de la ruta (ej. "tipo")
            FormularioMovimientoViewModel(app.repository, createSavedStateHandle())
        }
    }
}
