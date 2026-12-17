package com.personal.finanzas.data.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Migraciones de la base de datos.
 *
 * Una migración explica cómo pasar de una versión a la siguiente SIN borrar datos.
 * Room la ejecuta automáticamente la primera vez que se abre la app actualizada.
 */

/**
 * Versión 1 → 2: los presupuestos pasan de ser uno general por mes
 * a ser uno por categoría y mes.
 *
 * IMPORTANTE: solo se toca la tabla "presupuestos".
 * Los movimientos, las categorías y los métodos de pago no se modifican.
 *
 * Los presupuestos generales antiguos no se pueden asociar a ninguna categoría,
 * así que no se copian: hay que volver a definirlos por categoría.
 */
val MIGRACION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // 1. Tabla nueva, con la categoría y su clave foránea
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `presupuestos_nuevo` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `categoriaId` INTEGER NOT NULL,
                `anio` INTEGER NOT NULL,
                `mes` INTEGER NOT NULL,
                `valor` INTEGER NOT NULL,
                FOREIGN KEY(`categoriaId`) REFERENCES `categorias`(`id`)
                    ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent()
        )

        // 2. Fuera la tabla vieja y su índice (anio, mes)
        db.execSQL("DROP TABLE `presupuestos`")

        // 3. La nueva toma su nombre
        db.execSQL("ALTER TABLE `presupuestos_nuevo` RENAME TO `presupuestos`")

        // 4. Índice único: una categoría no puede tener dos presupuestos el mismo mes
        db.execSQL(
            """CREATE UNIQUE INDEX IF NOT EXISTS
               `index_presupuestos_categoriaId_anio_mes`
               ON `presupuestos` (`categoriaId`, `anio`, `mes`)"""
        )
    }
}

/**
 * Versión 2 → 3: el presupuesto deja de ser "de un mes suelto" y pasa a regir
 * DESDE un mes en adelante, para que se arrastre solo a los meses siguientes.
 *
 * Las columnas anio y mes pasan a llamarse desdeAnio y desdeMes.
 * Los presupuestos que ya existían se conservan: el que estaba puesto en
 * septiembre ahora rige desde septiembre en adelante.
 *
 * Otra vez: solo se toca la tabla "presupuestos".
 */
val MIGRACION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `presupuestos_nuevo` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `categoriaId` INTEGER NOT NULL,
                `desdeAnio` INTEGER NOT NULL,
                `desdeMes` INTEGER NOT NULL,
                `valor` INTEGER NOT NULL,
                FOREIGN KEY(`categoriaId`) REFERENCES `categorias`(`id`)
                    ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent()
        )

        // Se copian los presupuestos existentes: anio/mes pasan a ser desde cuándo rigen
        db.execSQL(
            """INSERT INTO `presupuestos_nuevo` (`id`, `categoriaId`, `desdeAnio`, `desdeMes`, `valor`)
               SELECT `id`, `categoriaId`, `anio`, `mes`, `valor` FROM `presupuestos`"""
        )

        db.execSQL("DROP TABLE `presupuestos`")
        db.execSQL("ALTER TABLE `presupuestos_nuevo` RENAME TO `presupuestos`")
        db.execSQL(
            """CREATE UNIQUE INDEX IF NOT EXISTS
               `index_presupuestos_categoriaId_desdeAnio_desdeMes`
               ON `presupuestos` (`categoriaId`, `desdeAnio`, `desdeMes`)"""
        )
    }
}
