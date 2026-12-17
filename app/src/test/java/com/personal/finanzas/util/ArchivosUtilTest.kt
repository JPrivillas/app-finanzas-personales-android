package com.personal.finanzas.util

import org.junit.Assert.assertEquals
import org.junit.Test
import java.nio.charset.Charset

/**
 * Pruebas de la lectura de archivos con tildes.
 * Cómo ejecutarlas: clic derecho sobre este archivo → Run 'ArchivosUtilTest'.
 */
class ArchivosUtilTest {

    private val linea = "GASTO;18/09/2026;25000;Alimentación;Almuerzo;Tarjeta débito"

    @Test
    fun archivoEnUtf8_seLeeBien() {
        val bytes = linea.toByteArray(Charsets.UTF_8)
        assertEquals(linea, ArchivosUtil.decodificar(bytes))
    }

    @Test
    fun archivoDeExcelEnWindows1252_seLeeBien() {
        // Así guarda Excel en Windows cuando eliges "CSV (delimitado por comas)"
        val bytes = linea.toByteArray(Charset.forName("windows-1252"))
        assertEquals(linea, ArchivosUtil.decodificar(bytes))
    }

    @Test
    fun archivoUtf8ConMarcaInicial_seQuitaLaMarca() {
        // La marca invisible (BOM) que escribe la app al exportar
        val bytes = ("﻿" + linea).toByteArray(Charsets.UTF_8)
        assertEquals(linea, ArchivosUtil.decodificar(bytes))
    }

    @Test
    fun loQueExportaLaAppSeVuelveALeerIgual() {
        val exportado = "﻿" + GeneradorCsv.ENCABEZADO + "\r\n" + linea + "\r\n"
        val leido = ArchivosUtil.decodificar(exportado.toByteArray(Charsets.UTF_8))

        val resultado = LectorCsv.analizar(leido)
        assertEquals(1, resultado.movimientos.size)
        assertEquals("Alimentación", resultado.movimientos.first().categoria)
        assertEquals("Tarjeta débito", resultado.movimientos.first().metodoPago)
    }
}
