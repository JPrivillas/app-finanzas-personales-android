package com.personal.finanzas.util

import com.personal.finanzas.data.entities.Movimiento
import com.personal.finanzas.data.entities.TipoMovimiento
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * Pruebas de los filtros de la pantalla "Movimientos".
 * Cómo ejecutarlas: clic derecho sobre este archivo → Run 'FiltroMovimientosTest'.
 */
class FiltroMovimientosTest {

    private fun mov(
        tipo: TipoMovimiento,
        valor: Long,
        categoria: String,
        dia: Int,
        descripcion: String = "",
        metodo: String = "Efectivo",
    ) = Movimiento(
        tipo = tipo,
        fecha = LocalDate.of(2026, 9, dia),
        valor = valor,
        categoria = categoria,
        descripcion = descripcion,
        metodoPago = metodo
    )

    private val datos = listOf(
        mov(TipoMovimiento.INGRESO, 3_000_000, "Salario", 1, "Pago mensual", "Transferencia"),
        mov(TipoMovimiento.GASTO, 25_000, "Alimentación", 5, "Almuerzo", "Tarjeta débito"),
        mov(TipoMovimiento.GASTO, 600_000, "Vivienda", 10, "Arriendo", "Transferencia"),
        mov(TipoMovimiento.GASTO, 80_000, "Transporte", 20, "Gasolina del carro"),
    )

    @Test
    fun sinFiltros_devuelveTodo() {
        assertEquals(4, FiltroMovimientos().aplicar(datos).size)
    }

    @Test
    fun filtrarPorTipo() {
        val gastos = FiltroMovimientos(tipo = TipoMovimiento.GASTO).aplicar(datos)
        assertEquals(3, gastos.size)
        assertTrue(gastos.all { it.tipo == TipoMovimiento.GASTO })
    }

    @Test
    fun filtrarPorRangoDeFechas() {
        val filtro = FiltroMovimientos(
            desde = LocalDate.of(2026, 9, 5),
            hasta = LocalDate.of(2026, 9, 10)
        )
        val resultado = filtro.aplicar(datos)
        assertEquals(2, resultado.size) // Los días 5 y 10 están incluidos
    }

    @Test
    fun filtrarPorCategoriaYMetodo() {
        assertEquals(1, FiltroMovimientos(categoria = "Vivienda").aplicar(datos).size)
        assertEquals(2, FiltroMovimientos(metodoPago = "Transferencia").aplicar(datos).size)
    }

    @Test
    fun filtrarPorRangoDeValores() {
        val filtro = FiltroMovimientos(valorMinimo = 50_000, valorMaximo = 700_000)
        val resultado = filtro.aplicar(datos)
        assertEquals(2, resultado.size) // 80.000 y 600.000
    }

    @Test
    fun buscarTextoEnDescripcion_ignoraMayusculas() {
        val resultado = FiltroMovimientos(texto = "almuerzo").aplicar(datos)
        assertEquals(1, resultado.size)
        assertEquals("Almuerzo", resultado.first().descripcion)
    }

    @Test
    fun variosFiltrosALaVez() {
        val filtro = FiltroMovimientos(
            tipo = TipoMovimiento.GASTO,
            desde = LocalDate.of(2026, 9, 1),
            valorMinimo = 100_000,
            metodoPago = "Transferencia"
        )
        val resultado = filtro.aplicar(datos)
        assertEquals(1, resultado.size)
        assertEquals("Vivienda", resultado.first().categoria)
        assertEquals(4, filtro.cantidadActivos)
    }

    @Test
    fun contarFiltrosActivos() {
        assertEquals(0, FiltroMovimientos().cantidadActivos)
        assertEquals(2, FiltroMovimientos(tipo = TipoMovimiento.GASTO, texto = "taxi").cantidadActivos)
    }
}
