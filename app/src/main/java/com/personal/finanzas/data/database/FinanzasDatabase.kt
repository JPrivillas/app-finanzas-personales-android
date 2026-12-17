package com.personal.finanzas.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import com.personal.finanzas.data.dao.CategoriaDao
import com.personal.finanzas.data.dao.MetodoPagoDao
import com.personal.finanzas.data.dao.MovimientoDao
import com.personal.finanzas.data.dao.PresupuestoDao
import com.personal.finanzas.data.entities.Categoria
import com.personal.finanzas.data.entities.MetodoPago
import com.personal.finanzas.data.entities.Movimiento
import com.personal.finanzas.data.entities.Presupuesto

/**
 * La base de datos de la app. Es un archivo "finanzas.db" guardado DENTRO del teléfono.
 *
 * - entities: las tablas que contiene.
 * - version: se sube cada vez que cambie la estructura de las tablas.
 * - exportSchema: guarda la estructura en la carpeta app/schemas (sirve de referencia).
 */
@Database(
    entities = [Movimiento::class, Categoria::class, MetodoPago::class, Presupuesto::class],
    // 2: presupuestos por categoría · 3: el presupuesto rige desde un mes en adelante
    version = 3,
    exportSchema = true
)
@TypeConverters(Convertidores::class)
abstract class FinanzasDatabase : RoomDatabase() {

    // Room crea automáticamente el código de cada DAO
    abstract fun movimientoDao(): MovimientoDao
    abstract fun categoriaDao(): CategoriaDao
    abstract fun metodoPagoDao(): MetodoPagoDao
    abstract fun presupuestoDao(): PresupuestoDao

    companion object {
        // Categorías y métodos que se crean la PRIMERA vez que se abre la app
        private val CATEGORIAS_INGRESO = listOf(
            "Salario", "Trabajo independiente", "Bonificación",
            "Venta", "Intereses", "Regalo", "Otros"
        )
        private val CATEGORIAS_GASTO = listOf(
            "Alimentación", "Transporte", "Vivienda", "Servicios", "Mercado",
            "Entretenimiento", "Salud", "Educación", "Ropa", "Tecnología", "Otros"
        )
        private val METODOS_PAGO = listOf(
            "Efectivo", "Tarjeta débito", "Tarjeta crédito", "Transferencia", "Otro"
        )

        /** Crea (o abre) la base de datos. Se llama una sola vez desde FinanzasApp. */
        fun crear(context: Context): FinanzasDatabase {
            return Room.databaseBuilder(context, FinanzasDatabase::class.java, "finanzas.db")
                .addCallback(DatosIniciales)
                // Las migraciones actualizan la estructura SIN borrar los datos.
                // Nunca usar fallbackToDestructiveMigration: eso sí los borraría.
                .addMigrations(MIGRACION_1_2, MIGRACION_2_3)
                .build()
        }

        /**
         * onCreate se ejecuta SOLO cuando el archivo de la base de datos se crea
         * por primera vez. Aquí se insertan las categorías y los métodos iniciales.
         * Si luego los editas o borras, no vuelven a aparecer.
         */
        private object DatosIniciales : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                CATEGORIAS_INGRESO.forEach { nombre ->
                    db.execSQL(
                        "INSERT INTO categorias (nombre, tipo) VALUES (?, 'INGRESO')",
                        arrayOf(nombre)
                    )
                }
                CATEGORIAS_GASTO.forEach { nombre ->
                    db.execSQL(
                        "INSERT INTO categorias (nombre, tipo) VALUES (?, 'GASTO')",
                        arrayOf(nombre)
                    )
                }
                METODOS_PAGO.forEach { nombre ->
                    db.execSQL("INSERT INTO metodos_pago (nombre) VALUES (?)", arrayOf(nombre))
                }
            }
        }
    }
}
