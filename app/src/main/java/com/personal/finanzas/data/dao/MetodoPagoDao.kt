package com.personal.finanzas.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.personal.finanzas.data.entities.MetodoPago
import kotlinx.coroutines.flow.Flow

/** Operaciones sobre la tabla "metodos_pago". */
@Dao
interface MetodoPagoDao {

    @Insert
    suspend fun insertar(metodo: MetodoPago): Long

    @Update
    suspend fun actualizar(metodo: MetodoPago)

    @Delete
    suspend fun eliminar(metodo: MetodoPago)

    @Query("SELECT * FROM metodos_pago ORDER BY id")
    fun obtenerTodos(): Flow<List<MetodoPago>>

    /** La lista de métodos en este momento (sin Flow). Se usa al importar. */
    @Query("SELECT * FROM metodos_pago")
    suspend fun listaActual(): List<MetodoPago>

    @Insert
    suspend fun insertarVarios(metodos: List<MetodoPago>)

    /** Borra TODOS los métodos. Solo se usa al restaurar una copia. */
    @Query("DELETE FROM metodos_pago")
    suspend fun borrarTodos()
}
