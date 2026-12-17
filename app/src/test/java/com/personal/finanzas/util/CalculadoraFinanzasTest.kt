package com.personal.finanzas.util

import com.personal.finanzas.data.entities.Movimiento
import com.personal.finanzas.data.entities.TipoMovimiento
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

/**
 * Pruebas automáticas de las fórmulas financieras.
 * Usan los mismos ejemplos del documento de requisitos.
 *
 * Cómo ejecutarlas: clic derecho sobre este archivo → Run 'CalculadoraFinanzasTest'.
 */
class CalculadoraFinanzasTest {

    private val septiembre = YearMonth.of(2026, 9)

    // Función de ayuda para crear movimientos de prueba rápidamente
    private fun mov(tipo: TipoMovimiento, valor: Long, categoria: String) = Movimiento(
        tipo = tipo,
        fecha = LocalDate.of(2026, 9, 18),
        valor = valor,
        categoria = categoria,
        metodoPago = "Efectivo"
    )

    @Test
    fun ingresosMayoresQueGastos_balancePositivo() {
        val movimientos = listOf(
            mov(TipoMovimiento.INGRESO, 3_000_000, "Salario"),
            mov(TipoMovimiento.GASTO, 2_150_000, "Vivienda"),
        )
        val r = CalculadoraFinanzas.resumenDelMes(septiembre, movimientos)

        assertEquals(3_000_000L, r.ingresos)
        assertEquals(2_150_000L, r.gastos)
        assertEquals(850_000L, r.balance)
        assertEquals(EstadoBalance.POSITIVO, r.estado)
        assertEquals("71,7%", FormatoPorcentaje.formatear(r.porcentajeGastado!!))
    }

    @Test
    fun gastosMayoresQueIngresos_balanceNegativo() {
        val movimientos = listOf(
            mov(TipoMovimiento.INGRESO, 2_000_000, "Salario"),
            mov(TipoMovimiento.GASTO, 2_350_000, "Vivienda"),
        )
        val r = CalculadoraFinanzas.resumenDelMes(septiembre, movimientos)

        assertEquals(-350_000L, r.balance)
        assertEquals("-$350.000", FormatoMoneda.formatear(r.balance))
        assertEquals(EstadoBalance.NEGATIVO, r.estado)
        assertEquals(0.0, r.porcentajeRestante!!, 0.001) // El restante nunca es negativo
    }

    @Test
    fun ingresosIgualesAGastos() {
        val movimientos = listOf(
            mov(TipoMovimiento.INGRESO, 1_000_000, "Salario"),
            mov(TipoMovimiento.GASTO, 1_000_000, "Vivienda"),
        )
        val r = CalculadoraFinanzas.resumenDelMes(septiembre, movimientos)

        assertEquals(0L, r.balance)
        assertEquals(EstadoBalance.IGUAL, r.estado)
    }

    @Test
    fun porcentajeGastadoYRestante() {
        val movimientos = listOf(
            mov(TipoMovimiento.INGRESO, 3_000_000, "Salario"),
            mov(TipoMovimiento.GASTO, 2_100_000, "Mercado"),
        )
        val r = CalculadoraFinanzas.resumenDelMes(septiembre, movimientos)

        assertEquals(70.0, r.porcentajeGastado!!, 0.001)
        assertEquals(30.0, r.porcentajeRestante!!, 0.001)
        assertEquals("70%", FormatoPorcentaje.formatear(r.porcentajeGastado!!))
    }

    @Test
    fun sinIngresos_noSeCalculaPorcentaje() {
        val r = CalculadoraFinanzas.resumenDelMes(
            septiembre, listOf(mov(TipoMovimiento.GASTO, 50_000, "Transporte"))
        )
        assertNull(r.porcentajeGastado)
        assertEquals(EstadoBalance.NEGATIVO, r.estado)
    }

    @Test
    fun mesVacio() {
        val r = CalculadoraFinanzas.resumenDelMes(septiembre, emptyList())
        assertEquals(0L, r.balance)
        assertEquals(EstadoBalance.SIN_DATOS, r.estado)
        assertNull(r.mayorGasto)
    }

    @Test
    fun categoriaConMayorGastoEIngreso() {
        val movimientos = listOf(
            mov(TipoMovimiento.INGRESO, 3_000_000, "Salario"),
            mov(TipoMovimiento.INGRESO, 500_000, "Venta"),
            mov(TipoMovimiento.GASTO, 200_000, "Alimentación"),
            mov(TipoMovimiento.GASTO, 250_000, "Alimentación"), // Alimentación suma 450.000
            mov(TipoMovimiento.GASTO, 400_000, "Transporte"),
        )
        val r = CalculadoraFinanzas.resumenDelMes(septiembre, movimientos)

        assertEquals(CategoriaTotal("Alimentación", 450_000), r.mayorGasto)
        assertEquals(CategoriaTotal("Salario", 3_000_000), r.mayorIngreso)
    }
}
