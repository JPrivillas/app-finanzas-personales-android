package com.personal.finanzas.util

import com.personal.finanzas.data.entities.Movimiento

/**
 * Convierte una lista de movimientos en texto CSV, listo para abrir en Excel.
 *
 * Detalles importantes:
 * - Se usa punto y coma (;) como separador, que es lo que espera Excel en español.
 * - El valor va como número simple (25000), sin puntos ni símbolo $,
 *   para que Excel lo reconozca como número y puedas sumarlo.
 * - Si un texto contiene ; " o un salto de línea, se encierra entre comillas.
 *
 * Ejemplo del archivo generado:
 *   Tipo;Fecha;Valor;Categoria;Descripcion;Metodo
 *   INGRESO;18/09/2026;3000000;Salario;Pago mensual;Transferencia
 *   GASTO;18/09/2026;25000;Alimentación;Almuerzo;Tarjeta débito
 */
object GeneradorCsv {

    private const val SEPARADOR = ";"

    const val ENCABEZADO = "Tipo;Fecha;Valor;Categoria;Descripcion;Metodo"

    fun generar(movimientos: List<Movimiento>): String {
        val lineas = StringBuilder()
        lineas.append(ENCABEZADO).append("\r\n")

        movimientos.forEach { movimiento ->
            val campos = listOf(
                movimiento.tipo.name,
                FormatoFecha.formatear(movimiento.fecha),
                movimiento.valor.toString(),
                movimiento.categoria,
                movimiento.descripcion,
                movimiento.metodoPago,
            )
            lineas.append(campos.joinToString(SEPARADOR) { escapar(it) }).append("\r\n")
        }
        return lineas.toString()
    }

    /** Encierra el texto entre comillas si hace falta, y duplica las comillas internas. */
    private fun escapar(texto: String): String {
        val necesitaComillas = texto.contains(SEPARADOR) ||
            texto.contains("\"") ||
            texto.contains("\n") ||
            texto.contains("\r")
        return if (necesitaComillas) "\"${texto.replace("\"", "\"\"")}\"" else texto
    }
}
