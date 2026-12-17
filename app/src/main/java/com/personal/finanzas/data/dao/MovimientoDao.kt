package com.personal.finanzas.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.personal.finanzas.data.entities.Movimiento
import com.personal.finanzas.data.entities.TipoMovimiento
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

/**
 * DAO (Data Access Object): aquí están las operaciones sobre la tabla "movimientos".
 * Room escribe el código real a partir de estas declaraciones.
 *
 * - Las funciones "suspend" se ejecutan en segundo plano (insertar, editar, borrar).
 * - Las que devuelven Flow se actualizan SOLAS cada vez que cambian los datos,
 *   así las pantallas siempre muestran información al día.
 */
@Dao
interface MovimientoDao {

    @Insert
    suspend fun insertar(movimiento: Movimiento): Long

    /** Inserta muchos de una sola vez. Se usa al importar desde CSV. */
    @Insert
    suspend fun insertarVarios(movimientos: List<Movimiento>)

    @Update
    suspend fun actualizar(movimiento: Movimiento)

    @Delete
    suspend fun eliminar(movimiento: Movimiento)

    /** Todos los movimientos, del más reciente al más antiguo. */
    @Query("SELECT * FROM movimientos ORDER BY fecha DESC, fechaCreacion DESC")
    fun obtenerTodos(): Flow<List<Movimiento>>

    /** La lista completa en este momento (sin Flow). Se usa en las copias de seguridad. */
    @Query("SELECT * FROM movimientos ORDER BY fecha DESC, fechaCreacion DESC")
    suspend fun listaActual(): List<Movimiento>

    /** Borra TODOS los movimientos. Solo se usa al restaurar una copia. */
    @Query("DELETE FROM movimientos")
    suspend fun borrarTodos()

    /** Un movimiento por su id (se usará para editarlo). */
    @Query("SELECT * FROM movimientos WHERE id = :id")
    suspend fun obtenerPorId(id: Long): Movimiento?

    /**
     * El último movimiento registrado de un tipo.
     * Se usa para proponer el mismo método de pago la próxima vez.
     */
    @Query("SELECT * FROM movimientos WHERE tipo = :tipo ORDER BY fechaCreacion DESC LIMIT 1")
    suspend fun ultimoDeTipo(tipo: TipoMovimiento): Movimiento?

    /** Movimientos entre dos fechas (ambas incluidas). Sirve para ver un mes. */
    @Query(
        """SELECT * FROM movimientos
           WHERE fecha BETWEEN :inicio AND :fin
           ORDER BY fecha DESC, fechaCreacion DESC"""
    )
    fun obtenerEntreFechas(inicio: LocalDate, fin: LocalDate): Flow<List<Movimiento>>

    /**
     * Suma de los valores de un tipo (INGRESO o GASTO) entre dos fechas.
     * COALESCE devuelve 0 cuando no hay movimientos, en lugar de "nulo".
     */
    @Query(
        """SELECT COALESCE(SUM(valor), 0) FROM movimientos
           WHERE tipo = :tipo AND fecha BETWEEN :inicio AND :fin"""
    )
    fun totalPorTipo(tipo: TipoMovimiento, inicio: LocalDate, fin: LocalDate): Flow<Long>

    /**
     * Suma de TODOS los movimientos de un tipo hasta una fecha (incluida),
     * sin importar cuándo empezaron los registros.
     * Es la base del balance acumulado del Dashboard.
     */
    @Query(
        """SELECT COALESCE(SUM(valor), 0) FROM movimientos
           WHERE tipo = :tipo AND fecha <= :hasta"""
    )
    fun totalAcumuladoPorTipo(tipo: TipoMovimiento, hasta: LocalDate): Flow<Long>

    /** Cantidad total de movimientos registrados. */
    @Query("SELECT COUNT(*) FROM movimientos")
    fun contar(): Flow<Int>

    /** Cuántos movimientos usan una categoría (para no borrar una categoría en uso). */
    @Query("SELECT COUNT(*) FROM movimientos WHERE tipo = :tipo AND categoria = :nombre")
    suspend fun contarPorCategoria(tipo: TipoMovimiento, nombre: String): Int

    /** Cambia el nombre de la categoría en todos los movimientos que la usan. */
    @Query(
        """UPDATE movimientos SET categoria = :nuevo
           WHERE tipo = :tipo AND categoria = :anterior"""
    )
    suspend fun renombrarCategoria(tipo: TipoMovimiento, anterior: String, nuevo: String)
}
