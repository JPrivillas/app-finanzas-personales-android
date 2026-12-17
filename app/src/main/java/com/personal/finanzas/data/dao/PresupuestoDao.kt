package com.personal.finanzas.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.personal.finanzas.data.entities.Presupuesto
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

/**
 * Operaciones sobre la tabla "presupuestos".
 *
 * Cada fila dice "desde este mes, esta categoría tiene este presupuesto".
 * Para saber el presupuesto de un mes cualquiera hay que buscar, por categoría,
 * el último cambio anterior o igual a ese mes.
 *
 * Para comparar meses se usa el número "periodo" = anio * 12 + mes.
 * Ejemplo: septiembre de 2026 -> 2026 * 12 + 9 = 24321.
 * Así, un mes posterior siempre es un número mayor.
 */
@Dao
interface PresupuestoDao {

    @Insert
    suspend fun insertar(presupuesto: Presupuesto)

    @Update
    suspend fun actualizar(presupuesto: Presupuesto)

    @Delete
    suspend fun eliminar(presupuesto: Presupuesto)

    /**
     * Presupuestos que rigen en un mes, con el GASTO REAL de cada categoría.
     *
     * - La subconsulta del WHERE elige, por categoría, el último cambio
     *   anterior o igual al mes consultado.
     * - `p.valor > 0` descarta las categorías marcadas como "sin presupuesto".
     * - La subconsulta del SELECT suma los gastos de esa categoría en el mes.
     */
    @Query(
        """
        SELECT p.id AS id,
               p.categoriaId AS categoriaId,
               c.nombre AS categoria,
               p.desdeAnio AS desdeAnio,
               p.desdeMes AS desdeMes,
               p.valor AS valor,
               COALESCE((
                   SELECT SUM(m.valor) FROM movimientos m
                   WHERE m.tipo = 'GASTO'
                     AND m.categoria = c.nombre
                     AND m.fecha BETWEEN :inicio AND :fin
               ), 0) AS gastado
        FROM presupuestos p
        INNER JOIN categorias c ON c.id = p.categoriaId
        WHERE p.valor > 0
          AND (p.desdeAnio * 12 + p.desdeMes) = (
              SELECT MAX(p2.desdeAnio * 12 + p2.desdeMes) FROM presupuestos p2
              WHERE p2.categoriaId = p.categoriaId
                AND (p2.desdeAnio * 12 + p2.desdeMes) <= :periodo
          )
        ORDER BY c.nombre
        """
    )
    fun obtenerVigentesConGasto(
        periodo: Int,
        inicio: LocalDate,
        fin: LocalDate
    ): Flow<List<PresupuestoConGasto>>

    /** El cambio de presupuesto hecho EXACTAMENTE en ese mes, o null si no hay. */
    @Query(
        """SELECT * FROM presupuestos
           WHERE categoriaId = :categoriaId AND desdeAnio = :anio AND desdeMes = :mes"""
    )
    suspend fun buscarCambioDelMes(categoriaId: Long, anio: Int, mes: Int): Presupuesto?

    /** El presupuesto que rige en ese periodo (el último cambio anterior o igual). */
    @Query(
        """SELECT * FROM presupuestos
           WHERE categoriaId = :categoriaId
             AND (desdeAnio * 12 + desdeMes) <= :periodo
           ORDER BY (desdeAnio * 12 + desdeMes) DESC
           LIMIT 1"""
    )
    suspend fun buscarVigente(categoriaId: Long, periodo: Int): Presupuesto?

    /** La lista en este momento (sin Flow). Se usa en las copias de seguridad. */
    @Query("SELECT * FROM presupuestos")
    suspend fun listaActual(): List<Presupuesto>

    @Insert
    suspend fun insertarVarios(presupuestos: List<Presupuesto>)

    /** Borra TODOS los presupuestos. Solo se usa al restaurar una copia. */
    @Query("DELETE FROM presupuestos")
    suspend fun borrarTodos()
}
