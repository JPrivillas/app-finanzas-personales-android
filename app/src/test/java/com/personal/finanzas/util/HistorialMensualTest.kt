package com.personal.finanzas.util

import com.personal.finanzas.data.entities.Movimiento
import com.personal.finanzas.data.entities.TipoMovimiento
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

/**
 * Pruebas de los totales mes a mes (estadísticas y, más adelante, historial mensual).
 * Cómo ejecutarlas: clic derecho sobre este archivo → Run 'HistorialMensualTest'.
 */
class HistorialMensualTest {

    private fun mov(tipo: TipoMovimiento, valor: Long, anio: Int, mes: Int, dia: Int = 10) =
        Movimiento(
            tipo = tipo,
            fecha = LocalDate.of(anio, mes, dia),
            valor = valor,
            categoria = "Otros",
            metodoPago = "Efectivo"
        )

    private val datos = listOf(
        // Julio: +3.000.000 / -2.400.000 -> balance 600.000
        mov(TipoMovimiento.INGRESO, 3_000_000, 2026, 7),
        mov(TipoMovimiento.GASTO, 2_400_000, 2026, 7),
        // Agosto: solo gastos -> balance negativo
        mov(TipoMovimiento.GASTO, 500_000, 2026, 8),
        // Septiembre: +3.200.000 / -2.800.000 -> balance 400.000
        mov(TipoMovimiento.INGRESO, 3_200_000, 2026, 9),
        mov(TipoMovimiento.GASTO, 2_800_000, 2026, 9, dia = 20),
    )

    @Test
    fun historial_ordenadoDelMasRecienteAlMasAntiguo() {
        val historial = CalculadoraFinanzas.historialMensual(datos)

        assertEquals(3, historial.size)
        assertEquals(YearMonth.of(2026, 9), historial[0].mes)
        assertEquals(YearMonth.of(2026, 7), historial[2].mes)
        assertEquals(400_000L, historial[0].balance)
        assertEquals(600_000L, historial[2].balance)
    }

    @Test
    fun historial_mesSoloConGastos_balanceNegativo() {
        val agosto = CalculadoraFinanzas.historialMensual(datos).first {
            it.mes == YearMonth.of(2026, 8)
        }
        assertEquals(0L, agosto.ingresos)
        assertEquals(500_000L, agosto.gastos)
        assertEquals(-500_000L, agosto.balance)
    }

    @Test
    fun ultimosMeses_incluyeMesesVaciosYVaDelMasAntiguoAlMasReciente() {
        val meses = CalculadoraFinanzas.ultimosMeses(datos, YearMonth.of(2026, 9), 6)

        assertEquals(6, meses.size)
        assertEquals(YearMonth.of(2026, 4), meses.first().mes) // 6 meses atrás
        assertEquals(YearMonth.of(2026, 9), meses.last().mes)
        assertEquals(0L, meses.first().balance)                // Abril no tiene movimientos
        assertEquals(400_000L, meses.last().balance)
    }
}
