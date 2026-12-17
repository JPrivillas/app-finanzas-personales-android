package com.personal.finanzas.util

import com.personal.finanzas.data.entities.Categoria
import com.personal.finanzas.data.entities.MetodoPago
import com.personal.finanzas.data.entities.Movimiento
import com.personal.finanzas.data.entities.Presupuesto
import com.personal.finanzas.data.entities.TipoMovimiento
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * Pruebas de las copias de seguridad.
 * Cómo ejecutarlas: clic derecho sobre este archivo → Run 'GestorCopiasTest'.
 */
class GestorCopiasTest {

    private val datos = DatosCompletos(
        movimientos = listOf(
            Movimiento(
                id = 1,
                tipo = TipoMovimiento.INGRESO,
                fecha = LocalDate.of(2026, 9, 18),
                valor = 3_000_000,
                categoria = "Salario",
                descripcion = "Pago mensual",
                metodoPago = "Transferencia",
                fechaCreacion = 1_700_000_000_000
            ),
            Movimiento(
                id = 2,
                tipo = TipoMovimiento.GASTO,
                fecha = LocalDate.of(2026, 9, 18),
                valor = 25_000,
                categoria = "Alimentación",
                descripcion = "Almuerzo",
                metodoPago = "Tarjeta débito",
                fechaCreacion = 1_700_000_100_000
            ),
        ),
        categorias = listOf(
            Categoria(1, "Salario", TipoMovimiento.INGRESO),
            Categoria(2, "Alimentación", TipoMovimiento.GASTO),
        ),
        metodosPago = listOf(MetodoPago(1, "Efectivo"), MetodoPago(2, "Transferencia")),
        // Presupuesto de "Alimentación" (id 2) desde septiembre de 2026 en adelante
        presupuestos = listOf(
            Presupuesto(id = 1, categoriaId = 2, desdeAnio = 2026, desdeMes = 9, valor = 500_000)
        ),
    )

    @Test
    fun laCopiaConservaTodoAlGuardarYVolverALeer() {
        val texto = GestorCopias.crearTexto(datos, LocalDate.of(2026, 9, 19))
        val copia = GestorCopias.leerTexto(texto)!!
        val recuperados = GestorCopias.aDatos(copia)

        assertEquals("2026-09-19", copia.creada)
        assertEquals(CopiaSeguridad.VERSION_ACTUAL, copia.version)
        assertEquals(datos.movimientos, recuperados.movimientos)
        assertEquals(datos.categorias, recuperados.categorias)
        assertEquals(datos.metodosPago, recuperados.metodosPago)
        assertEquals(datos.presupuestos, recuperados.presupuestos)
    }

    @Test
    fun laCopiaIncluyeLasCuatroTablas() {
        val texto = GestorCopias.crearTexto(datos)

        assertTrue(texto.contains("\"movimientos\""))
        assertTrue(texto.contains("\"categorias\""))
        assertTrue(texto.contains("\"metodosPago\""))
        assertTrue(texto.contains("\"presupuestos\""))
    }

    @Test
    fun copiaAntigua_sinCategoriaEnLosPresupuestos_seLeeSinFallar() {
        // Así se veía una copia de la versión 1: presupuesto general, sin categoría
        val copiaVieja = """
            {
              "version": 1,
              "creada": "2026-09-19",
              "movimientos": [],
              "categorias": [],
              "metodosPago": [],
              "presupuestos": [ { "id": 1, "anio": 2026, "mes": 9, "valor": 2000000 } ]
            }
        """.trimIndent()

        val copia = GestorCopias.leerTexto(copiaVieja)!!
        val recuperados = GestorCopias.aDatos(copia)

        // La copia se lee, pero el presupuesto general se omite: ya no aplica
        assertEquals(1, copia.presupuestos.size)
        assertEquals(0, recuperados.presupuestos.size)
    }

    @Test
    fun copiaVersion2_losPresupuestosPasanARegirDesdeSuMes() {
        // Así se veía una copia de la versión 2: presupuesto por categoría, de un mes suelto
        val copiaV2 = """
            {
              "version": 2,
              "creada": "2026-09-19",
              "movimientos": [],
              "categorias": [],
              "metodosPago": [],
              "presupuestos": [
                { "id": 1, "categoriaId": 2, "anio": 2026, "mes": 9, "valor": 500000 }
              ]
            }
        """.trimIndent()

        val recuperados = GestorCopias.aDatos(GestorCopias.leerTexto(copiaV2)!!)

        assertEquals(1, recuperados.presupuestos.size)
        val presupuesto = recuperados.presupuestos.first()
        assertEquals(2026, presupuesto.desdeAnio)
        assertEquals(9, presupuesto.desdeMes)
        assertEquals(500_000L, presupuesto.valor)
    }

    @Test
    fun unArchivoQueNoEsCopia_devuelveNull() {
        assertNull(GestorCopias.leerTexto("Tipo;Fecha;Valor"))
        assertNull(GestorCopias.leerTexto("{ esto no es json"))
    }

    @Test
    fun copiaVacia_seLeeSinProblemas() {
        val texto = GestorCopias.crearTexto(
            DatosCompletos(emptyList(), emptyList(), emptyList(), emptyList())
        )
        val copia = GestorCopias.leerTexto(texto)!!

        assertEquals(0, copia.movimientos.size)
        assertEquals(0, GestorCopias.aDatos(copia).categorias.size)
    }
}
