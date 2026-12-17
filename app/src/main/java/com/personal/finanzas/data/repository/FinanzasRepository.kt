package com.personal.finanzas.data.repository

import androidx.room.withTransaction
import com.personal.finanzas.data.dao.PresupuestoConGasto
import com.personal.finanzas.data.database.FinanzasDatabase
import com.personal.finanzas.data.entities.Categoria
import com.personal.finanzas.data.entities.MetodoPago
import com.personal.finanzas.data.entities.Movimiento
import com.personal.finanzas.data.entities.Presupuesto
import com.personal.finanzas.data.entities.TipoMovimiento
import com.personal.finanzas.util.DatosCompletos
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.YearMonth

/**
 * Repositorio: el ÚNICO punto de acceso a los datos para los ViewModels.
 *
 * Los ViewModels no hablan directamente con Room, sino con esta clase.
 * Si algún día cambia la forma de guardar los datos, solo se modifica este archivo.
 */
class FinanzasRepository(private val db: FinanzasDatabase) {

    private val movimientoDao = db.movimientoDao()
    private val categoriaDao = db.categoriaDao()
    private val metodoPagoDao = db.metodoPagoDao()
    private val presupuestoDao = db.presupuestoDao()

    // ---------- Movimientos ----------
    fun obtenerMovimientos(): Flow<List<Movimiento>> = movimientoDao.obtenerTodos()
    fun obtenerMovimientosEntre(inicio: LocalDate, fin: LocalDate) =
        movimientoDao.obtenerEntreFechas(inicio, fin)
    fun totalPorTipo(tipo: TipoMovimiento, inicio: LocalDate, fin: LocalDate) =
        movimientoDao.totalPorTipo(tipo, inicio, fin)

    /** Total de un tipo desde el primer movimiento hasta [hasta] (balance acumulado). */
    fun totalAcumuladoPorTipo(tipo: TipoMovimiento, hasta: LocalDate) =
        movimientoDao.totalAcumuladoPorTipo(tipo, hasta)
    fun contarMovimientos(): Flow<Int> = movimientoDao.contar()
    suspend fun obtenerMovimiento(id: Long) = movimientoDao.obtenerPorId(id)
    suspend fun ultimoMovimiento(tipo: TipoMovimiento) = movimientoDao.ultimoDeTipo(tipo)
    suspend fun agregarMovimiento(movimiento: Movimiento) = movimientoDao.insertar(movimiento)
    suspend fun actualizarMovimiento(movimiento: Movimiento) = movimientoDao.actualizar(movimiento)
    suspend fun eliminarMovimiento(movimiento: Movimiento) = movimientoDao.eliminar(movimiento)

    /**
     * Importa una lista de movimientos de una sola vez (Fase 13).
     * Si [crearFaltantes] es true, también crea las categorías y los métodos
     * que aparecen en el archivo y todavía no existen en la app.
     *
     * withTransaction: o se guarda todo, o no se guarda nada.
     */
    suspend fun importarMovimientos(movimientos: List<Movimiento>, crearFaltantes: Boolean) {
        db.withTransaction {
            if (crearFaltantes) {
                val categorias = categoriaDao.listaActual()
                movimientos
                    .map { it.tipo to it.categoria }
                    .distinct()
                    .forEach { (tipo, nombre) ->
                        val existe = categorias.any {
                            it.tipo == tipo && it.nombre.equals(nombre, ignoreCase = true)
                        }
                        if (!existe) categoriaDao.insertar(Categoria(nombre = nombre, tipo = tipo))
                    }

                val metodos = metodoPagoDao.listaActual()
                movimientos.map { it.metodoPago }.distinct().forEach { nombre ->
                    val existe = metodos.any { it.nombre.equals(nombre, ignoreCase = true) }
                    if (!existe) metodoPagoDao.insertar(MetodoPago(nombre = nombre))
                }
            }
            movimientoDao.insertarVarios(movimientos)
        }
    }

    // ---------- Copias de seguridad (Fase 14) ----------

    /** Todo lo guardado en la app, para crear la copia. */
    suspend fun obtenerTodoParaCopia(): DatosCompletos = DatosCompletos(
        movimientos = movimientoDao.listaActual(),
        categorias = categoriaDao.listaActual(),
        metodosPago = metodoPagoDao.listaActual(),
        presupuestos = presupuestoDao.listaActual(),
    )

    /**
     * Restaura una copia: BORRA todo lo actual y guarda lo de la copia.
     * Todo ocurre dentro de una transacción, así que si algo falla,
     * la base de datos queda como estaba.
     */
    suspend fun restaurarCopia(datos: DatosCompletos) {
        db.withTransaction {
            movimientoDao.borrarTodos()
            presupuestoDao.borrarTodos()
            categoriaDao.borrarTodas()
            metodoPagoDao.borrarTodos()

            categoriaDao.insertarVarias(datos.categorias)
            metodoPagoDao.insertarVarios(datos.metodosPago)
            presupuestoDao.insertarVarios(datos.presupuestos)
            movimientoDao.insertarVarios(datos.movimientos)
        }
    }

    // ---------- Categorías ----------
    fun obtenerCategorias(): Flow<List<Categoria>> = categoriaDao.obtenerTodas()
    fun obtenerCategorias(tipo: TipoMovimiento) = categoriaDao.obtenerPorTipo(tipo)
    fun contarCategorias(tipo: TipoMovimiento) = categoriaDao.contarPorTipo(tipo)
    suspend fun agregarCategoria(categoria: Categoria) = categoriaDao.insertar(categoria)
    suspend fun eliminarCategoria(categoria: Categoria) = categoriaDao.eliminar(categoria)

    /** Cuántos movimientos usan esta categoría. */
    suspend fun contarMovimientosDeCategoria(categoria: Categoria) =
        movimientoDao.contarPorCategoria(categoria.tipo, categoria.nombre)

    /**
     * Renombra una categoría Y todos los movimientos que la usan.
     * withTransaction garantiza que se hagan los dos cambios o ninguno.
     */
    suspend fun renombrarCategoria(categoria: Categoria, nombreNuevo: String) {
        db.withTransaction {
            categoriaDao.actualizar(categoria.copy(nombre = nombreNuevo))
            movimientoDao.renombrarCategoria(categoria.tipo, categoria.nombre, nombreNuevo)
        }
    }

    // ---------- Métodos de pago ----------
    fun obtenerMetodosPago(): Flow<List<MetodoPago>> = metodoPagoDao.obtenerTodos()
    suspend fun agregarMetodoPago(metodo: MetodoPago) = metodoPagoDao.insertar(metodo)
    suspend fun actualizarMetodoPago(metodo: MetodoPago) = metodoPagoDao.actualizar(metodo)
    suspend fun eliminarMetodoPago(metodo: MetodoPago) = metodoPagoDao.eliminar(metodo)

    // ---------- Presupuestos (por categoría, vigentes desde un mes) ----------

    /** Convierte un mes en el número que usan las consultas: anio * 12 + mes. */
    private fun periodoDe(mes: YearMonth) = mes.year * 12 + mes.monthValue

    /**
     * Presupuestos que rigen en un mes, con el gasto real de cada categoría.
     * Aquí se calculan el periodo y los días del mes, para que
     * el ViewModel no tenga que preocuparse por esas cuentas.
     */
    fun obtenerPresupuestosConGasto(mes: YearMonth): Flow<List<PresupuestoConGasto>> =
        presupuestoDao.obtenerVigentesConGasto(
            periodo = periodoDe(mes),
            inicio = mes.atDay(1),
            fin = mes.atEndOfMonth()
        )

    /**
     * Fija el presupuesto de una categoría DESDE [desde] en adelante.
     *
     * - Si ya habías hecho un cambio en ese mismo mes, se actualiza.
     * - Si no, se crea un cambio nuevo: los meses anteriores conservan
     *   el presupuesto que tenían y los siguientes heredan este.
     */
    suspend fun establecerPresupuesto(categoriaId: Long, desde: YearMonth, valor: Long) {
        val cambioDelMes = presupuestoDao.buscarCambioDelMes(
            categoriaId, desde.year, desde.monthValue
        )
        if (cambioDelMes == null) {
            presupuestoDao.insertar(
                Presupuesto(
                    categoriaId = categoriaId,
                    desdeAnio = desde.year,
                    desdeMes = desde.monthValue,
                    valor = valor
                )
            )
        } else {
            presupuestoDao.actualizar(cambioDelMes.copy(valor = valor))
        }
    }

    /**
     * Quita el presupuesto de una categoría DESDE [desde] en adelante.
     * Los meses anteriores conservan el suyo.
     *
     * Si venía heredado de un mes anterior, se guarda una marca con valor 0
     * que significa "desde aquí, esta categoría ya no tiene presupuesto".
     */
    suspend fun quitarPresupuestoDesde(categoriaId: Long, desde: YearMonth) {
        db.withTransaction {
            // 1. Si el cambio se hizo justo en este mes, se borra
            presupuestoDao.buscarCambioDelMes(categoriaId, desde.year, desde.monthValue)
                ?.let { presupuestoDao.eliminar(it) }

            // 2. ¿Queda un presupuesto anterior que seguiría heredándose?
            val anterior = presupuestoDao.buscarVigente(categoriaId, periodoDe(desde))
            if (anterior != null && anterior.valor > 0) {
                // Se marca el fin con valor 0
                presupuestoDao.insertar(
                    Presupuesto(
                        categoriaId = categoriaId,
                        desdeAnio = desde.year,
                        desdeMes = desde.monthValue,
                        valor = 0
                    )
                )
            }
        }
    }
}
