package com.personal.finanzas.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.personal.finanzas.data.entities.Categoria
import com.personal.finanzas.data.entities.TipoMovimiento
import kotlinx.coroutines.flow.Flow

/** Operaciones sobre la tabla "categorias". */
@Dao
interface CategoriaDao {

    @Insert
    suspend fun insertar(categoria: Categoria): Long

    @Update
    suspend fun actualizar(categoria: Categoria)

    @Delete
    suspend fun eliminar(categoria: Categoria)

    /** Todas las categorías, ordenadas por tipo y luego alfabéticamente. */
    @Query("SELECT * FROM categorias ORDER BY tipo, nombre")
    fun obtenerTodas(): Flow<List<Categoria>>

    /** Solo las categorías de un tipo (para los formularios de ingreso o gasto). */
    @Query("SELECT * FROM categorias WHERE tipo = :tipo ORDER BY nombre")
    fun obtenerPorTipo(tipo: TipoMovimiento): Flow<List<Categoria>>

    /** La lista de categorías en este momento (sin Flow). Se usa al importar. */
    @Query("SELECT * FROM categorias")
    suspend fun listaActual(): List<Categoria>

    @Insert
    suspend fun insertarVarias(categorias: List<Categoria>)

    /** Borra TODAS las categorías. Solo se usa al restaurar una copia. */
    @Query("DELETE FROM categorias")
    suspend fun borrarTodas()

    /** Cuántas categorías hay de un tipo. */
    @Query("SELECT COUNT(*) FROM categorias WHERE tipo = :tipo")
    fun contarPorTipo(tipo: TipoMovimiento): Flow<Int>
}
