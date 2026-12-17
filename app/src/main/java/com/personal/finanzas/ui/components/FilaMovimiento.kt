package com.personal.finanzas.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.personal.finanzas.data.entities.Movimiento
import com.personal.finanzas.data.entities.TipoMovimiento
import com.personal.finanzas.ui.theme.ColorGasto
import com.personal.finanzas.ui.theme.ColorIngreso
import com.personal.finanzas.util.FormatoFecha
import com.personal.finanzas.util.FormatoMoneda

/**
 * Una fila de la lista de movimientos.
 *
 *  (↑)  SALARIO                        +$3.000.000
 *       Pago mensual
 *       18 Sep · Transferencia
 *
 * Ingresos: flecha hacia arriba y color verde, con "+".
 * Gastos: flecha hacia abajo y color rojo, con "-".
 */
@Composable
fun FilaMovimiento(
    movimiento: Movimiento,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val esIngreso = movimiento.tipo == TipoMovimiento.INGRESO
    val color = if (esIngreso) ColorIngreso else ColorGasto

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Círculo con flecha: indica el tipo de un vistazo
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(color.copy(alpha = 0.15f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (esIngreso) Icons.Filled.ArrowUpward else Icons.Filled.ArrowDownward,
                contentDescription = if (esIngreso) "Ingreso" else "Gasto",
                tint = color
            )
        }

        // Categoría, descripción, fecha y método
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = movimiento.categoria.uppercase(),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (movimiento.descripcion.isNotBlank()) {
                Text(
                    text = movimiento.descripcion,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = "${FormatoFecha.diaRelativo(movimiento.fecha)} · ${movimiento.metodoPago}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Valor con signo y color
        Text(
            text = FormatoMoneda.formatearConSigno(movimiento.valor, esIngreso),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}
