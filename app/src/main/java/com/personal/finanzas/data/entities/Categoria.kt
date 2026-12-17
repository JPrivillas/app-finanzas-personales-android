package com.personal.finanzas.data.entities

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Tabla "categorias".
 *
 * Cada categoría pertenece a INGRESO o a GASTO. Así, al registrar un gasto,
 * solo se muestran categorías de gasto, y al registrar un ingreso, solo las de ingreso.
 *
 * El índice único impide dos categorías con el mismo nombre y el mismo tipo.
 * Sí se permite, por ejemplo, "Otros" como ingreso y "Otros" como gasto.
 */
@Entity(
    tableName = "categorias",
    indices = [Index(value = ["nombre", "tipo"], unique = true)]
)
data class Categoria(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val nombre: String,
    val tipo: TipoMovimiento
)
