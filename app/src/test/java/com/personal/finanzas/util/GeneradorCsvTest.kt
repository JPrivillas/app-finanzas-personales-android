package com.personal.finanzas.util

import com.personal.finanzas.data.entities.Movimiento
import com.personal.finanzas.data.entities.TipoMovimiento
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * Pruebas del archivo CSV que se exporta.
 * Cómo ejecutarlas: clic derecho sobre este archivo → Run 'GeneradorCsvTest'.
 */
class GeneradorCsvTest {

    private fun mov(
        tipo: TipoMovimiento,
        valor: Long,
        categoria: String,
        descripcion: String,
        metodo: String = "Efectivo",
    ) = Movimiento(
        tipo = tipo,
        fecha = LocalDate.of(2026, 9, 18),
        valor = valor,
        categoria = categoria,
        descripcion = descripcion,
        metodoPago = metodo
    )

    @Test
    fun listaVacia_soloEncabezado() {
        val csv = GeneradorCsv.generar(emptyList())
        assertEquals("${GeneradorCsv.ENCABEZADO}\r\n", csv)
    }

    @Test
    fun unaLineaPorMovimiento() {
        val csv = GeneradorCsv.generar(
            listOf(
                mov(TipoMovimiento.INGRESO, 3_000_000, "Salario", "Pago mensual", "Transferencia"),
                mov(TipoMovimiento.GASTO, 25_000, "Alimentación", "Almuerzo", "Tarjeta débito"),
            )
        )
        val lineas = csv.trim().split("\r\n")

        assertEquals(3, lineas.size) // Encabezado + 2 movimientos
        assertEquals(
            "INGRESO;18/09/2026;3000000;Salario;Pago mensual;Transferencia",
            lineas[1]
        )
        assertEquals(
            "GASTO;18/09/2026;25000;Alimentación;Almuerzo;Tarjeta débito",
            lineas[2]
        )
    }

    @Test
    fun valorSinPuntosNiSimbolo_paraQueExcelLoSume() {
        val csv = GeneradorCsv.generar(listOf(mov(TipoMovimiento.GASTO, 1_250_000, "Otros", "")))
        assertTrue(csv.contains(";1250000;"))
    }

    @Test
    fun textoConPuntoYComa_seEncierraEntreComillas() {
        val csv = GeneradorCsv.generar(
            listOf(mov(TipoMovimiento.GASTO, 50_000, "Otros", "Pan; leche y café"))
        )
        assertTrue(csv.contains("\"Pan; leche y café\""))
    }

    @Test
    fun textoConComillas_lasDuplica() {
        val csv = GeneradorCsv.generar(
            listOf(mov(TipoMovimiento.GASTO, 50_000, "Otros", "Compra \"urgente\""))
        )
        assertTrue(csv.contains("\"Compra \"\"urgente\"\"\""))
    }
}
