package com.personal.finanzas.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pruebas del balance acumulado.
 * Usan el ejemplo de enero, febrero y marzo del documento.
 *
 * Cómo ejecutarlas: clic derecho sobre este archivo → Run 'BalanceAcumuladoTest'.
 */
class BalanceAcumuladoTest {

    @Test
    fun ejemploDeTresMeses() {
        // Enero:   ingresos 3.000.000 / gastos 2.500.000
        // Febrero: ingresos 3.000.000 / gastos 2.000.000
        // Marzo:   ingresos 3.000.000 / gastos 3.500.000
        val acumuladoEnMarzo = BalanceAcumulado(
            ingresos = 3_000_000 + 3_000_000 + 3_000_000,
            gastos = 2_500_000 + 2_000_000 + 3_500_000,
        )

        assertEquals(9_000_000L, acumuladoEnMarzo.ingresos)
        assertEquals(8_000_000L, acumuladoEnMarzo.gastos)
        assertEquals(1_000_000L, acumuladoEnMarzo.balance)
        assertEquals("$1.000.000", FormatoMoneda.formatear(acumuladoEnMarzo.balance))
    }

    @Test
    fun elAcumuladoNoEsElBalanceDelMes() {
        // En marzo el balance DEL MES es negativo (-500.000)...
        val balanceDeMarzo = 3_000_000L - 3_500_000L
        assertEquals(-500_000L, balanceDeMarzo)

        // ...pero el ACUMULADO sigue siendo positivo gracias a enero y febrero
        val acumulado = BalanceAcumulado(ingresos = 9_000_000, gastos = 8_000_000)
        assertTrue(acumulado.balance > 0)
    }

    @Test
    fun acumuladoNegativo() {
        val acumulado = BalanceAcumulado(ingresos = 1_000_000, gastos = 1_450_000)

        assertEquals(-450_000L, acumulado.balance)
        assertEquals("-$450.000", FormatoMoneda.formatear(acumulado.balance))
        assertTrue(acumulado.hayDatos)
    }

    @Test
    fun sinMovimientos() {
        val acumulado = BalanceAcumulado(ingresos = 0, gastos = 0)

        assertEquals(0L, acumulado.balance)
        assertFalse(acumulado.hayDatos)
    }
}
