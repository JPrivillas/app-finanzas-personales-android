package com.personal.finanzas.data.entities

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate

/**
 * Tabla "movimientos": cada fila es un ingreso o un gasto.
 *
 * - tipo: INGRESO o GASTO.
 * - fecha: día del movimiento (se guarda como número gracias a Convertidores.kt).
 * - valor: pesos colombianos, siempre POSITIVO. Si suma o resta lo decide "tipo".
 * - categoria / metodoPago: se guarda el NOMBRE (ej. "Alimentación", "Efectivo"),
 *   igual que en una hoja de Excel. Así importar y exportar es más sencillo.
 * - fechaCreacion: momento exacto en que se registró (milisegundos).
 *
 * Los índices hacen más rápidas las búsquedas por fecha y por tipo.
 */
@Entity(
    tableName = "movimientos",
    indices = [Index("fecha"), Index("tipo")]
)
data class Movimiento(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val tipo: TipoMovimiento,
    val fecha: LocalDate,
    val valor: Long,
    val categoria: String,
    val descripcion: String = "",
    val metodoPago: String,
    val fechaCreacion: Long = System.currentTimeMillis()
)
