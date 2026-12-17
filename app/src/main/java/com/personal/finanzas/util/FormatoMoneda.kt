package com.personal.finanzas.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols

/**
 * Convierte valores en pesos colombianos (COP) a texto.
 *
 * Los valores se guardan como Long (números enteros), porque el peso
 * colombiano no usa centavos en el día a día.
 *
 * Ejemplos:
 *   25000     -> "$25.000"
 *   3000000   -> "$3.000.000"
 *   -350000   -> "-$350.000"
 */
object FormatoMoneda {

    // Punto como separador de miles y sin decimales
    private val formato = DecimalFormat(
        "#,##0",
        DecimalFormatSymbols().apply {
            groupingSeparator = '.'
            decimalSeparator = ','
        }
    )

    fun formatear(valor: Long): String {
        val texto = formato.format(kotlin.math.abs(valor))
        return if (valor < 0) "-$$texto" else "$$texto"
    }

    /** Igual que formatear, pero con signo + para ingresos: "+$3.000.000". */
    fun formatearConSigno(valor: Long, esIngreso: Boolean): String {
        val texto = formato.format(kotlin.math.abs(valor))
        return if (esIngreso) "+$$texto" else "-$$texto"
    }
}
