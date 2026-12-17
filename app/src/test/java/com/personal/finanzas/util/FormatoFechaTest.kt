package com.personal.finanzas.util

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

/**
 * Pruebas de los formatos de fecha que se ven en la app.
 * Cómo ejecutarlas: clic derecho sobre este archivo → Run 'FormatoFechaTest'.
 */
class FormatoFechaTest {

    private val hoy = LocalDate.of(2026, 9, 19)

    @Test
    fun fechasCercanas_seMuestranEnPalabras() {
        assertEquals("Hoy", FormatoFecha.diaRelativo(hoy, hoy))
        assertEquals("Ayer", FormatoFecha.diaRelativo(hoy.minusDays(1), hoy))
        assertEquals("Mañana", FormatoFecha.diaRelativo(hoy.plusDays(1), hoy))
    }

    @Test
    fun otrasFechas_seMuestranConDiaYMes() {
        assertEquals("15 Sep", FormatoFecha.diaRelativo(LocalDate.of(2026, 9, 15), hoy))
        assertEquals("3 Ene", FormatoFecha.diaRelativo(LocalDate.of(2026, 1, 3), hoy))
    }

    @Test
    fun formatosLargos() {
        assertEquals("19/09/2026", FormatoFecha.formatear(hoy))
        assertEquals("Septiembre 2026", FormatoFecha.mesAnio(hoy))
        assertEquals("Diciembre 2025", FormatoFecha.mesAnio(YearMonth.of(2025, 12)))
    }
}
