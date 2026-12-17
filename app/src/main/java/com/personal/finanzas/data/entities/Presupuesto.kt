package com.personal.finanzas.data.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Tabla "presupuestos": cuánto planeo GASTAR como máximo en UNA categoría,
 * DESDE un mes en adelante. Se compara contra los gastos, nunca contra los ingresos.
 *
 * Cada fila es un "cambio de presupuesto" con la fecha en que empieza a regir:
 *
 *   Alimentación · desde septiembre 2026 · $500.000
 *   Alimentación · desde diciembre 2026  · $600.000
 *
 * Con esas dos filas: septiembre, octubre y noviembre valen $500.000,
 * y de diciembre en adelante, $600.000. Así el presupuesto se arrastra solo
 * a los meses siguientes y solo cambia cuando tú lo editas.
 *
 * - valor mayor que cero: ese es el presupuesto desde ese mes.
 * - valor igual a cero: marca que la categoría DEJA de tener presupuesto
 *   desde ese mes (los meses anteriores conservan el suyo).
 *
 * El índice único (categoriaId, desdeAnio, desdeMes) evita dos cambios
 * de la misma categoría en el mismo mes.
 *
 * ON DELETE CASCADE: si se borra una categoría, se borran sus presupuestos.
 * Los GASTOS de esa categoría NO se tocan nunca.
 */
@Entity(
    tableName = "presupuestos",
    foreignKeys = [
        ForeignKey(
            entity = Categoria::class,
            parentColumns = ["id"],
            childColumns = ["categoriaId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["categoriaId", "desdeAnio", "desdeMes"], unique = true)]
)
data class Presupuesto(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val categoriaId: Long,
    val desdeAnio: Int,
    val desdeMes: Int,
    val valor: Long
)
