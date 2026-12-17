package com.personal.finanzas.util

import com.personal.finanzas.data.entities.Categoria
import com.personal.finanzas.data.entities.MetodoPago
import com.personal.finanzas.data.entities.Movimiento
import com.personal.finanzas.data.entities.Presupuesto
import com.personal.finanzas.data.entities.TipoMovimiento
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.LocalDate

/*
 * Formato del archivo de copia de seguridad (JSON).
 * Se usan clases aparte de las de Room para que el archivo sea legible
 * y para que siga funcionando aunque algún día cambie la base de datos.
 */

@Serializable
data class MovimientoCopia(
    val id: Long,
    val tipo: String,          // "INGRESO" o "GASTO"
    val fecha: String,         // "2026-09-18"
    val valor: Long,
    val categoria: String,
    val descripcion: String,
    val metodoPago: String,
    val fechaCreacion: Long,
)

@Serializable
data class CategoriaCopia(val id: Long, val nombre: String, val tipo: String)

@Serializable
data class MetodoCopia(val id: Long, val nombre: String)

/**
 * Presupuesto dentro de la copia.
 *
 * Los campos tienen valores por defecto para poder leer copias antiguas:
 * - versión 1: presupuesto general, sin categoría -> se omite al restaurar.
 * - versión 2: traía "anio" y "mes" en vez de "desdeAnio" y "desdeMes";
 *   esos presupuestos pasan a regir desde ese mes en adelante.
 */
@Serializable
data class PresupuestoCopia(
    val id: Long,
    val categoriaId: Long = 0,
    val desdeAnio: Int = 0,
    val desdeMes: Int = 0,
    val valor: Long,
    // Nombres antiguos (copias de la versión 2)
    val anio: Int = 0,
    val mes: Int = 0,
) {
    val anioVigencia: Int get() = if (desdeAnio > 0) desdeAnio else anio
    val mesVigencia: Int get() = if (desdeMes > 0) desdeMes else mes
}

/** El contenido completo del archivo de copia. */
@Serializable
data class CopiaSeguridad(
    val version: Int = VERSION_ACTUAL,
    val creada: String,                    // Fecha en que se hizo la copia
    val movimientos: List<MovimientoCopia> = emptyList(),
    val categorias: List<CategoriaCopia> = emptyList(),
    val metodosPago: List<MetodoCopia> = emptyList(),
    val presupuestos: List<PresupuestoCopia> = emptyList(),
) {
    companion object {
        // 2: presupuestos por categoría · 3: el presupuesto rige desde un mes en adelante
        const val VERSION_ACTUAL = 3
    }
}

/** Todos los datos de la app, tal como están guardados. */
data class DatosCompletos(
    val movimientos: List<Movimiento>,
    val categorias: List<Categoria>,
    val metodosPago: List<MetodoPago>,
    val presupuestos: List<Presupuesto>,
)

/**
 * Convierte los datos de la app a texto JSON y al revés.
 * La copia incluye movimientos, categorías, métodos y presupuestos.
 */
object GestorCopias {

    private val json = Json {
        prettyPrint = true        // Archivo legible si lo abres con el bloc de notas
        ignoreUnknownKeys = true  // Tolera copias de versiones futuras
    }

    /** Crea el texto del archivo de copia. */
    fun crearTexto(datos: DatosCompletos, fecha: LocalDate = LocalDate.now()): String {
        val copia = CopiaSeguridad(
            creada = fecha.toString(),
            movimientos = datos.movimientos.map {
                MovimientoCopia(
                    id = it.id,
                    tipo = it.tipo.name,
                    fecha = it.fecha.toString(),
                    valor = it.valor,
                    categoria = it.categoria,
                    descripcion = it.descripcion,
                    metodoPago = it.metodoPago,
                    fechaCreacion = it.fechaCreacion,
                )
            },
            categorias = datos.categorias.map { CategoriaCopia(it.id, it.nombre, it.tipo.name) },
            metodosPago = datos.metodosPago.map { MetodoCopia(it.id, it.nombre) },
            presupuestos = datos.presupuestos.map {
                PresupuestoCopia(
                    id = it.id,
                    categoriaId = it.categoriaId,
                    desdeAnio = it.desdeAnio,
                    desdeMes = it.desdeMes,
                    valor = it.valor
                )
            },
        )
        return json.encodeToString(copia)
    }

    /** Lee el texto de un archivo de copia. Devuelve null si no es una copia válida. */
    fun leerTexto(texto: String): CopiaSeguridad? =
        try {
            json.decodeFromString<CopiaSeguridad>(texto)
        } catch (e: Exception) {
            null
        }

    /** Convierte la copia de vuelta a los datos que entiende la base de datos. */
    fun aDatos(copia: CopiaSeguridad): DatosCompletos = DatosCompletos(
        movimientos = copia.movimientos.mapNotNull { copiaMovimiento ->
            try {
                Movimiento(
                    id = copiaMovimiento.id,
                    tipo = TipoMovimiento.valueOf(copiaMovimiento.tipo),
                    fecha = LocalDate.parse(copiaMovimiento.fecha),
                    valor = copiaMovimiento.valor,
                    categoria = copiaMovimiento.categoria,
                    descripcion = copiaMovimiento.descripcion,
                    metodoPago = copiaMovimiento.metodoPago,
                    fechaCreacion = copiaMovimiento.fechaCreacion,
                )
            } catch (e: Exception) {
                null // Se salta cualquier línea dañada en lugar de fallar entera
            }
        },
        categorias = copia.categorias.mapNotNull {
            try {
                Categoria(it.id, it.nombre, TipoMovimiento.valueOf(it.tipo))
            } catch (e: Exception) {
                null
            }
        },
        metodosPago = copia.metodosPago.map { MetodoPago(it.id, it.nombre) },
        // Los presupuestos sin categoría vienen de copias antiguas (versión 1)
        // y ya no tienen sentido en la app: se omiten.
        presupuestos = copia.presupuestos
            .filter { it.categoriaId != 0L && it.anioVigencia > 0 && it.mesVigencia > 0 }
            .map {
                Presupuesto(
                    id = it.id,
                    categoriaId = it.categoriaId,
                    desdeAnio = it.anioVigencia,
                    desdeMes = it.mesVigencia,
                    valor = it.valor
                )
            },
    )
}
