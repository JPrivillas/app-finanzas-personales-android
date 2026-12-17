package com.personal.finanzas.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.personal.finanzas.ui.theme.ColorGasto
import com.personal.finanzas.ui.theme.ColorIngreso
import com.personal.finanzas.util.BalanceMensual
import com.personal.finanzas.util.FormatoFecha
import kotlin.math.abs
import kotlin.math.max

/**
 * Barra horizontal simple, dibujada con Canvas (sin librerías externas).
 *
 * @param fraccion qué parte de la barra se pinta, de 0 a 1.
 */
@Composable
fun BarraHorizontal(
    fraccion: Float,
    color: Color,
    modifier: Modifier = Modifier,
    altura: Dp = 12.dp
) {
    val colorFondo = MaterialTheme.colorScheme.surfaceVariant
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(altura)
    ) {
        val radio = CornerRadius(size.height / 2, size.height / 2)
        // Fondo de la barra (lo que falta)
        drawRoundRect(color = colorFondo, size = size, cornerRadius = radio)
        // Parte pintada
        val ancho = size.width * fraccion.coerceIn(0f, 1f)
        if (ancho > 0f) {
            drawRoundRect(
                color = color,
                size = Size(ancho, size.height),
                cornerRadius = radio
            )
        }
    }
}

/**
 * Gráfico de la evolución del balance mes a mes.
 * Las barras hacia arriba (verdes) son meses con balance positivo;
 * las de abajo (rojas), meses en los que se gastó más de lo que entró.
 */
@Composable
fun GraficoBalances(meses: List<BalanceMensual>, modifier: Modifier = Modifier) {
    if (meses.isEmpty()) return

    val colorLinea = MaterialTheme.colorScheme.outline

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
        ) {
            // El valor más alto hacia arriba y el más bajo hacia abajo
            val maxPositivo = max(0L, meses.maxOf { it.balance }).toFloat()
            val maxNegativo = max(0L, -meses.minOf { it.balance }).toFloat()
            val total = max(maxPositivo + maxNegativo, 1f) // Nunca dividir entre cero

            // Altura donde va la línea del cero
            val yCero = size.height * (maxPositivo / total)

            // Línea del cero
            drawLine(
                color = colorLinea,
                start = Offset(0f, yCero),
                end = Offset(size.width, yCero),
                strokeWidth = 2f
            )

            // Una barra por mes, con un pequeño espacio entre ellas
            val anchoColumna = size.width / meses.size
            val anchoBarra = anchoColumna * 0.5f
            meses.forEachIndexed { indice, mes ->
                val alto = size.height * (abs(mes.balance).toFloat() / total)
                if (alto > 0f) {
                    val x = anchoColumna * indice + (anchoColumna - anchoBarra) / 2
                    val y = if (mes.balance >= 0) yCero - alto else yCero
                    drawRoundRect(
                        color = if (mes.balance >= 0) ColorIngreso else ColorGasto,
                        topLeft = Offset(x, y),
                        size = Size(anchoBarra, alto),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                }
            }
        }

        // Nombres de los meses, uno debajo de cada barra
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            meses.forEach { mes ->
                Text(
                    text = FormatoFecha.nombreMes(mes.mes.monthValue).take(3),
                    style = MaterialTheme.typography.labelSmall,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
