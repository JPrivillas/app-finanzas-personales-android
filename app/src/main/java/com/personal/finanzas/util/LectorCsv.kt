package com.personal.finanzas.util

import com.personal.finanzas.data.entities.Movimiento
import com.personal.finanzas.data.entities.TipoMovimiento
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** Una línea que no se pudo leer, con el motivo. */
data class ErrorLinea(val numero: Int, val motivo: String, val contenido: String)

/** Lo que se encontró en el archivo: lo que sirve y lo que no. */
data class ResultadoImportacion(
    val movimientos: List<Movimiento>,
    val errores: List<ErrorLinea>,
)

/**
 * Lee un archivo CSV y lo convierte en movimientos.
 *
 * Columnas esperadas (el mismo formato que genera "Exportar"):
 *   Tipo;Fecha;Valor;Categoria;Descripcion;Metodo
 *
 * Es tolerante a propósito, porque tu Excel puede venir con pequeñas diferencias:
 * - Separador ; o ,
 * - Fechas 18/09/2026, 18-09-2026 o 2026-09-18
 * - Valores 3000000, 3.000.000 o $3.000.000
 * - Tipo INGRESO/GASTO en mayúsculas o minúsculas, con o sin tilde
 * - La fila de encabezado se detecta y se salta sola
 * - Descripción y método pueden faltar
 */
object LectorCsv {

    private val FORMATOS_FECHA = listOf(
        DateTimeFormatter.ofPattern("d/M/yyyy"),
        DateTimeFormatter.ofPattern("d-M-yyyy"),
        DateTimeFormatter.ofPattern("yyyy-M-d"),
        DateTimeFormatter.ofPattern("yyyy/M/d"),
    )

    fun analizar(texto: String): ResultadoImportacion {
        val movimientos = mutableListOf<Movimiento>()
        val errores = mutableListOf<ErrorLinea>()

        val lineas = texto.lines().filter { it.isNotBlank() }
        if (lineas.isEmpty()) return ResultadoImportacion(emptyList(), emptyList())

        val separador = detectarSeparador(lineas.first())

        lineas.forEachIndexed { indice, linea ->
            val numero = indice + 1
            val campos = separarCampos(linea, separador)

            // La primera línea suele ser el encabezado: se salta
            if (indice == 0 && esEncabezado(campos)) return@forEachIndexed

            if (campos.size < 4) {
                errores.add(ErrorLinea(numero, "Faltan columnas (se esperan al menos 4)", linea))
                return@forEachIndexed
            }

            val tipo = leerTipo(campos[0])
            if (tipo == null) {
                errores.add(ErrorLinea(numero, "Tipo no reconocido: \"${campos[0]}\"", linea))
                return@forEachIndexed
            }

            val fecha = leerFecha(campos[1])
            if (fecha == null) {
                errores.add(ErrorLinea(numero, "Fecha no reconocida: \"${campos[1]}\"", linea))
                return@forEachIndexed
            }

            val valor = leerValor(campos[2])
            if (valor == null) {
                errores.add(ErrorLinea(numero, "Valor no válido: \"${campos[2]}\"", linea))
                return@forEachIndexed
            }

            movimientos.add(
                Movimiento(
                    tipo = tipo,
                    fecha = fecha,
                    valor = valor,
                    categoria = campos[3].trim().ifBlank { "Otros" },
                    descripcion = campos.getOrNull(4)?.trim().orEmpty(),
                    metodoPago = campos.getOrNull(5)?.trim()?.ifBlank { "Otro" } ?: "Otro",
                )
            )
        }

        return ResultadoImportacion(movimientos, errores)
    }

    /** Si hay más ; que , en la primera línea, el separador es ; */
    private fun detectarSeparador(primeraLinea: String): Char =
        if (primeraLinea.count { it == ';' } >= primeraLinea.count { it == ',' }) ';' else ','

    /** ¿La primera columna dice "tipo"? Entonces es la fila de títulos. */
    private fun esEncabezado(campos: List<String>): Boolean =
        campos.firstOrNull()?.trim()?.lowercase() == "tipo"

    /**
     * Separa una línea en columnas respetando las comillas.
     * Ejemplo: GASTO;50000;Otros;"Pan; leche"  ->  4 columnas, la última con el ;
     */
    private fun separarCampos(linea: String, separador: Char): List<String> {
        val campos = mutableListOf<String>()
        val actual = StringBuilder()
        var dentroDeComillas = false
        var i = 0

        while (i < linea.length) {
            val caracter = linea[i]
            when {
                caracter == '"' && dentroDeComillas && linea.getOrNull(i + 1) == '"' -> {
                    actual.append('"')  // Comilla escrita dos veces = una comilla real
                    i++
                }
                caracter == '"' -> dentroDeComillas = !dentroDeComillas
                caracter == separador && !dentroDeComillas -> {
                    campos.add(actual.toString())
                    actual.clear()
                }
                else -> actual.append(caracter)
            }
            i++
        }
        campos.add(actual.toString())
        return campos.map { it.trim() }
    }

    /** INGRESO / Ingreso / ingresos / GASTO / Gasto / egreso ... */
    private fun leerTipo(texto: String): TipoMovimiento? {
        val limpio = sinTildes(texto.trim().uppercase())
        return when {
            limpio.startsWith("ING") -> TipoMovimiento.INGRESO
            limpio.startsWith("GAS") || limpio.startsWith("EGR") -> TipoMovimiento.GASTO
            else -> null
        }
    }

    private fun leerFecha(texto: String): LocalDate? {
        val limpio = texto.trim()
        FORMATOS_FECHA.forEach { formato ->
            try {
                return LocalDate.parse(limpio, formato)
            } catch (e: Exception) {
                // Probamos con el siguiente formato
            }
        }
        return null
    }

    /**
     * "3.000.000" -> 3000000 ; "$25.000" -> 25000 ; "25000,50" -> 25000
     * Si el valor viene negativo, se toma su valor absoluto:
     * si suma o resta ya lo decide la columna "Tipo".
     */
    private fun leerValor(texto: String): Long? {
        val sinDecimales = texto.trim()
            .replace("$", "")
            .replace(" ", "")
            .replace(Regex("[.,]\\d{1,2}$"), "") // Quita centavos: ",50" o ".50"
        val digitos = sinDecimales.filter { it.isDigit() }
        val valor = digitos.toLongOrNull() ?: return null
        return if (valor > 0) valor else null
    }

    /** Quita las tildes para poder comparar textos sin preocuparse por ellas. */
    private fun sinTildes(texto: String): String = texto
        .replace('Á', 'A').replace('É', 'E').replace('Í', 'I')
        .replace('Ó', 'O').replace('Ú', 'U')
}
