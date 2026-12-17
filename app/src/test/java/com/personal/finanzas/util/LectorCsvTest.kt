package com.personal.finanzas.util

import com.personal.finanzas.data.entities.Movimiento
import com.personal.finanzas.data.entities.TipoMovimiento
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * Pruebas de la lectura de archivos CSV.
 * Cómo ejecutarlas: clic derecho sobre este archivo → Run 'LectorCsvTest'.
 */
class LectorCsvTest {

    @Test
    fun leeElFormatoDeLaApp_ySaltaElEncabezado() {
        val csv = """
            Tipo;Fecha;Valor;Categoria;Descripcion;Metodo
            INGRESO;18/09/2026;3000000;Salario;Pago mensual;Transferencia
            GASTO;18/09/2026;25000;Alimentación;Almuerzo;Tarjeta débito
        """.trimIndent()

        val resultado = LectorCsv.analizar(csv)

        assertEquals(2, resultado.movimientos.size)
        assertTrue(resultado.errores.isEmpty())

        val ingreso = resultado.movimientos[0]
        assertEquals(TipoMovimiento.INGRESO, ingreso.tipo)
        assertEquals(LocalDate.of(2026, 9, 18), ingreso.fecha)
        assertEquals(3_000_000L, ingreso.valor)
        assertEquals("Salario", ingreso.categoria)
        assertEquals("Pago mensual", ingreso.descripcion)
        assertEquals("Transferencia", ingreso.metodoPago)
    }

    @Test
    fun aceptaComaComoSeparadorYOtrosFormatosDeFecha() {
        val csv = """
            Tipo,Fecha,Valor,Categoria,Descripcion,Metodo
            Gasto,2026-09-05,50000,Transporte,Taxi,Efectivo
            ingreso,5-9-2026,120000,Venta,,Efectivo
        """.trimIndent()

        val resultado = LectorCsv.analizar(csv)

        assertEquals(2, resultado.movimientos.size)
        assertEquals(TipoMovimiento.GASTO, resultado.movimientos[0].tipo)
        assertEquals(LocalDate.of(2026, 9, 5), resultado.movimientos[1].fecha)
        assertEquals("", resultado.movimientos[1].descripcion)
    }

    @Test
    fun aceptaValoresConPuntosYSimboloDePesos() {
        val csv = """
            GASTO;18/09/2026;${'$'}3.000.000;Vivienda;Arriendo;Transferencia
            GASTO;18/09/2026;25.000,50;Otros;Con centavos;Efectivo
        """.trimIndent()

        val resultado = LectorCsv.analizar(csv)

        assertEquals(3_000_000L, resultado.movimientos[0].valor)
        assertEquals(25_000L, resultado.movimientos[1].valor) // Los centavos se descartan
    }

    @Test
    fun respetaLasComillasCuandoLaDescripcionTienePuntoYComa() {
        val csv = "GASTO;18/09/2026;50000;Mercado;\"Pan; leche y café\";Efectivo"

        val resultado = LectorCsv.analizar(csv)

        assertEquals(1, resultado.movimientos.size)
        assertEquals("Pan; leche y café", resultado.movimientos[0].descripcion)
    }

    @Test
    fun reportaLasLineasConProblemas() {
        val csv = """
            Tipo;Fecha;Valor;Categoria;Descripcion;Metodo
            INGRESO;18/09/2026;3000000;Salario;Pago;Transferencia
            OTRA COSA;18/09/2026;1000;Otros;;Efectivo
            GASTO;fecha mala;1000;Otros;;Efectivo
            GASTO;18/09/2026;abc;Otros;;Efectivo
            GASTO;18/09/2026
        """.trimIndent()

        val resultado = LectorCsv.analizar(csv)

        assertEquals(1, resultado.movimientos.size)
        assertEquals(4, resultado.errores.size)
        assertEquals(3, resultado.errores[0].numero) // La línea 3 del archivo
    }

    @Test
    fun camposQueFaltan_tomanValoresPorDefecto() {
        val csv = "GASTO;18/09/2026;15000;"

        val resultado = LectorCsv.analizar(csv)

        assertEquals(1, resultado.movimientos.size)
        assertEquals("Otros", resultado.movimientos[0].categoria)
        assertEquals("Otro", resultado.movimientos[0].metodoPago)
    }

    @Test
    fun loQueSeExportaSePuedeVolverAImportar() {
        val originales = listOf(
            Movimiento(
                tipo = TipoMovimiento.INGRESO,
                fecha = LocalDate.of(2026, 9, 18),
                valor = 3_000_000,
                categoria = "Salario",
                descripcion = "Pago; mensual",   // Con punto y coma a propósito
                metodoPago = "Transferencia"
            ),
            Movimiento(
                tipo = TipoMovimiento.GASTO,
                fecha = LocalDate.of(2026, 8, 3),
                valor = 25_000,
                categoria = "Alimentación",
                descripcion = "Almuerzo",
                metodoPago = "Tarjeta débito"
            ),
        )

        val csv = GeneradorCsv.generar(originales)
        val leidos = LectorCsv.analizar(csv).movimientos

        assertEquals(2, leidos.size)
        originales.forEachIndexed { indice, original ->
            val leido = leidos[indice]
            assertEquals(original.tipo, leido.tipo)
            assertEquals(original.fecha, leido.fecha)
            assertEquals(original.valor, leido.valor)
            assertEquals(original.categoria, leido.categoria)
            assertEquals(original.descripcion, leido.descripcion)
            assertEquals(original.metodoPago, leido.metodoPago)
        }
    }
}
