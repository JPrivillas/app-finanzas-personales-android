package com.personal.finanzas.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.personal.finanzas.ui.theme.ColorGasto
import com.personal.finanzas.ui.theme.ColorIngreso
import com.personal.finanzas.ui.theme.ColorNeutro
import com.personal.finanzas.util.FormatoMoneda
import com.personal.finanzas.util.FormatoPorcentaje
import com.personal.finanzas.util.ResumenPresupuesto

/**
 * Color del presupuesto según cuánto se ha usado:
 * verde por debajo del 80 %, amarillo entre 80 % y 100 %, rojo si se superó.
 *
 * Es el mismo criterio que usa el Dashboard, para que todo se vea igual.
 */
fun colorPresupuesto(resumen: ResumenPresupuesto): Color = when {
    resumen.excedido -> ColorGasto
    (resumen.porcentajeUsado ?: 0.0) >= 80 -> ColorNeutro
    else -> ColorIngreso
}

/**
 * Comparación visual de un presupuesto con lo gastado:
 *
 *     $320.000 de $500.000              64% utilizado
 *     ████████████░░░░░░
 *
 * Se usa en cada categoría de la pantalla de presupuesto y, más adelante,
 * en el resumen del Dashboard.
 */
@Composable
fun BarraPresupuesto(resumen: ResumenPresupuesto, modifier: Modifier = Modifier) {
    val porcentaje = resumen.porcentajeUsado ?: 0.0
    val color = colorPresupuesto(resumen)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                "${FormatoMoneda.formatear(resumen.gastos)} de " +
                    FormatoMoneda.formatear(resumen.presupuesto),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                "${FormatoPorcentaje.formatear(porcentaje)} utilizado",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
                color = color
            )
        }
        // La barra se llena como máximo al 100 %, aunque el gasto lo supere;
        // que esté llena y en rojo es justamente la señal de que se excedió.
        BarraHorizontal(
            fraccion = (porcentaje / 100).toFloat(),
            color = color
        )
    }
}
