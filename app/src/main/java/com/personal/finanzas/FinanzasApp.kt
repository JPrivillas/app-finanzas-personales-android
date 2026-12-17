package com.personal.finanzas

import android.app.Application
import com.personal.finanzas.data.database.FinanzasDatabase
import com.personal.finanzas.data.repository.FinanzasRepository

/**
 * Clase Application: se crea UNA sola vez cuando se abre la app,
 * antes que cualquier pantalla.
 *
 * Aquí vive la única instancia de la base de datos y del repositorio,
 * para que todas las pantallas compartan los mismos datos.
 * "by lazy" significa que se crean la primera vez que alguien los usa.
 */
class FinanzasApp : Application() {

    val database: FinanzasDatabase by lazy { FinanzasDatabase.crear(this) }

    val repository: FinanzasRepository by lazy { FinanzasRepository(database) }
}
