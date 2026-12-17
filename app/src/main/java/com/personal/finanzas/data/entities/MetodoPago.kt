package com.personal.finanzas.data.entities

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Tabla "metodos_pago": Efectivo, Tarjeta débito, Transferencia, etc.
 * Sirve tanto para gastos (cómo pagué) como para ingresos (cómo recibí el dinero).
 */
@Entity(
    tableName = "metodos_pago",
    indices = [Index(value = ["nombre"], unique = true)]
)
data class MetodoPago(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val nombre: String
)
