package com.personal.finanzas.util

import com.personal.finanzas.data.dao.PresupuestoConGasto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.YearMonth

/**
 * Pruebas del presupuesto mensual (presupuesto contra GASTOS).
 * Cómo ejecutarlas: clic derecho sobre este archivo → Run 'PresupuestoTest'.
 */
class PresupuestoTest {

    @Test
    fun ejemploDelDocumento() {
        // Presupuesto 2.000.000, gastos 1.250.000 -> disponible 750.000, 62,5 %
        val r = ResumenPresupuesto(presupuesto = 2_000_000, gastos = 1_250_000)

        assertEquals(750_000L, r.disponible)
        assertEquals(62.5, r.porcentajeUsado!!, 0.001)
        assertEquals("62,5%", FormatoPorcentaje.formatear(r.porcentajeUsado!!))
        assertFalse(r.excedido)
    }

    @Test
    fun cuandoSeGastaDeMas() {
        val r = ResumenPresupuesto(presupuesto = 1_000_000, gastos = 1_300_000)

        assertTrue(r.excedido)
        assertEquals(-300_000L, r.disponible) // Negativo: te pasaste por 300.000
        assertEquals(130.0, r.porcentajeUsado!!, 0.001)
    }

    @Test
    fun presupuestoExacto_noSeConsideraExcedido() {
        val r = ResumenPresupuesto(presupuesto = 500_000, gastos = 500_000)

        assertFalse(r.excedido)
        assertEquals(0L, r.disponible)
        assertEquals(100.0, r.porcentajeUsado!!, 0.001)
    }

    @Test
    fun presupuestoEnCero_noSeCalculaPorcentaje() {
        val r = ResumenPresupuesto(presupuesto = 0, gastos = 100_000)
        assertNull(r.porcentajeUsado)
    }

    // ---------- Presupuestos por categoría ----------

    private fun presupuestoDe(categoria: String, valor: Long, gastado: Long) = PresupuestoConGasto(
        id = 0,
        categoriaId = 1,
        categoria = categoria,
        desdeAnio = 2026,
        desdeMes = 9,
        valor = valor,
        gastado = gastado,
    )

    @Test
    fun ejemploCompletoDelDocumento() {
        // Alimentación: presupuesto 500.000 / gastado 450.000 -> 90 %
        val alimentacion = presupuestoDe("Alimentación", 500_000, 450_000).resumen
        assertEquals(50_000L, alimentacion.disponible)
        assertEquals("90%", FormatoPorcentaje.formatear(alimentacion.porcentajeUsado!!))
        assertFalse(alimentacion.excedido)

        // Transporte: 300.000 / 280.000 -> 93,3 %
        val transporte = presupuestoDe("Transporte", 300_000, 280_000).resumen
        assertEquals(20_000L, transporte.disponible)
        assertEquals("93,3%", FormatoPorcentaje.formatear(transporte.porcentajeUsado!!))

        // Vivienda: justo en el límite -> 100 %, sin exceso
        val vivienda = presupuestoDe("Vivienda", 800_000, 800_000).resumen
        assertEquals(0L, vivienda.disponible)
        assertFalse(vivienda.excedido)

        // Vestido: 200.000 / 250.000 -> 125 % y exceso de 50.000
        val vestido = presupuestoDe("Vestido", 200_000, 250_000).resumen
        assertTrue(vestido.excedido)
        assertEquals(-50_000L, vestido.disponible)
        assertEquals("125%", FormatoPorcentaje.formatear(vestido.porcentajeUsado!!))
    }

    @Test
    fun totalDelMes_sumaSoloLasCategoriasPresupuestadas() {
        val total = resumenTotalPresupuestos(
            listOf(
                presupuestoDe("Alimentación", 500_000, 450_000),
                presupuestoDe("Transporte", 300_000, 280_000),
                presupuestoDe("Vivienda", 800_000, 800_000),
                presupuestoDe("Vestido", 200_000, 250_000),
            )
        )!!

        assertEquals(1_800_000L, total.presupuesto)
        assertEquals(1_780_000L, total.gastos)
        assertEquals(20_000L, total.disponible)
        assertFalse(total.excedido) // Aunque Vestido se pasó, el total todavía alcanza
    }

    @Test
    fun mesSinPresupuestos_noHayTotal() {
        assertNull(resumenTotalPresupuestos(emptyList()))
    }

    @Test
    fun seDistingueSiElPresupuestoSeDefinioEnEseMesOVieneDeAntes() {
        // Presupuesto creado en septiembre de 2026
        val presupuesto = presupuestoDe("Alimentación", 500_000, 100_000)

        assertTrue(presupuesto.definidoEn(YearMonth.of(2026, 9)))
        // En octubre y noviembre sigue rigiendo, pero heredado
        assertFalse(presupuesto.definidoEn(YearMonth.of(2026, 10)))
        assertEquals(YearMonth.of(2026, 9), presupuesto.desde)
    }
}
