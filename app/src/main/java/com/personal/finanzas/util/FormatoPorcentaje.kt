package com.personal.finanzas.util

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols

/**
 * Muestra porcentajes al estilo colombiano: coma decimal y como máximo 1 decimal.
 * Ejemplos: 71.666 -> "71,7%"   70.0 -> "70%"   62.5 -> "62,5%"
 */
object FormatoPorcentaje {

    private val formato = DecimalFormat(
        "#,##0.#",
        DecimalFormatSymbols().apply {
            groupingSeparator = '.'
            decimalSeparator = ','
        }
    )

    fun formatear(valor: Double): String = "${formato.format(valor)}%"
}
