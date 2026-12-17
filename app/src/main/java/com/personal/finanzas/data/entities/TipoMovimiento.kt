package com.personal.finanzas.data.entities

/**
 * Los dos tipos de movimiento que maneja la app.
 * Room guarda el nombre ("INGRESO" o "GASTO") como texto en la base de datos.
 */
enum class TipoMovimiento {
    INGRESO, // Dinero que recibo
    GASTO    // Dinero que gasto
}
