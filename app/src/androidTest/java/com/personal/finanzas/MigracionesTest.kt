package com.personal.finanzas

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.personal.finanzas.data.database.FinanzasDatabase
import com.personal.finanzas.data.database.MIGRACION_1_2
import com.personal.finanzas.data.database.MIGRACION_2_3
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Pruebas de las migraciones de la base de datos.
 *
 * Crean una base de datos de una versión antigua CON DATOS, ejecutan las migraciones
 * y comprueban que los datos siguen ahí. Es la garantía de que actualizar la app
 * no borra movimientos, categorías ni métodos de pago.
 *
 * ESTAS PRUEBAS CORREN EN EL TELÉFONO O EN EL EMULADOR (no en el PC):
 * clic derecho sobre este archivo → Run 'MigracionesTest'.
 * Usan una base de datos de prueba aparte; tus datos reales no se tocan.
 */
@RunWith(AndroidJUnit4::class)
class MigracionesTest {

    private val nombreBd = "prueba-migracion.db"

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        FinanzasDatabase::class.java,
        emptyList(),
        FrameworkSQLiteOpenHelperFactory()
    )

    @Test
    fun migracion1a3_conservaMovimientosCategoriasYMetodos() {
        // ---- Base de datos como era en la versión 1, con datos dentro ----
        helper.createDatabase(nombreBd, 1).apply {
            execSQL(
                "INSERT INTO categorias (id, nombre, tipo) VALUES (1, 'Alimentación', 'GASTO')"
            )
            execSQL("INSERT INTO metodos_pago (id, nombre) VALUES (1, 'Efectivo')")
            execSQL(
                """INSERT INTO movimientos
                   (id, tipo, fecha, valor, categoria, descripcion, metodoPago, fechaCreacion)
                   VALUES (1, 'GASTO', 20714, 25000, 'Alimentación', 'Almuerzo', 'Efectivo', 123)"""
            )
            // Presupuesto general antiguo (sin categoría)
            execSQL("INSERT INTO presupuestos (id, anio, mes, valor) VALUES (1, 2026, 9, 2000000)")
            close()
        }

        // ---- Se ejecutan las dos migraciones ----
        val bd = helper.runMigrationsAndValidate(nombreBd, 3, true, MIGRACION_1_2, MIGRACION_2_3)

        // El movimiento sigue intacto
        bd.query("SELECT valor, categoria, metodoPago FROM movimientos").use { fila ->
            assertTrue(fila.moveToFirst())
            assertEquals(25_000L, fila.getLong(0))
            assertEquals("Alimentación", fila.getString(1))
            assertEquals("Efectivo", fila.getString(2))
        }

        // La categoría y el método también
        bd.query("SELECT COUNT(*) FROM categorias").use { fila ->
            fila.moveToFirst()
            assertEquals(1, fila.getInt(0))
        }
        bd.query("SELECT COUNT(*) FROM metodos_pago").use { fila ->
            fila.moveToFirst()
            assertEquals(1, fila.getInt(0))
        }

        // El presupuesto general antiguo se descarta a propósito: no tiene categoría
        bd.query("SELECT COUNT(*) FROM presupuestos").use { fila ->
            fila.moveToFirst()
            assertEquals(0, fila.getInt(0))
        }
    }

    @Test
    fun migracion2a3_losPresupuestosPasanARegirDesdeSuMes() {
        // ---- Versión 2: presupuesto por categoría, de un mes suelto ----
        helper.createDatabase(nombreBd, 2).apply {
            execSQL("INSERT INTO categorias (id, nombre, tipo) VALUES (5, 'Transporte', 'GASTO')")
            execSQL(
                """INSERT INTO presupuestos (id, categoriaId, anio, mes, valor)
                   VALUES (1, 5, 2026, 9, 300000)"""
            )
            close()
        }

        val bd = helper.runMigrationsAndValidate(nombreBd, 3, true, MIGRACION_2_3)

        // El presupuesto se conserva y ahora rige DESDE septiembre de 2026
        bd.query(
            "SELECT categoriaId, desdeAnio, desdeMes, valor FROM presupuestos"
        ).use { fila ->
            assertTrue(fila.moveToFirst())
            assertEquals(5L, fila.getLong(0))
            assertEquals(2026, fila.getInt(1))
            assertEquals(9, fila.getInt(2))
            assertEquals(300_000L, fila.getLong(3))
        }
    }
}
