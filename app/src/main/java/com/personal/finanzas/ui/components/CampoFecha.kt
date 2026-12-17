package com.personal.finanzas.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.personal.finanzas.util.FormatoFecha
import java.time.LocalDate

/**
 * Campo de fecha opcional, de solo lectura.
 * Al tocarlo abre el calendario; si ya tiene fecha, la X la borra.
 * Lo usan los filtros y la exportación.
 */
@Composable
fun CampoFecha(
    etiqueta: String,
    fecha: LocalDate?,
    onAbrir: () -> Unit,
    onLimpiar: () -> Unit,
    modifier: Modifier = Modifier,
    textoVacio: String = "Cualquiera"
) {
    Box(modifier = modifier) {
        OutlinedTextField(
            value = fecha?.let { FormatoFecha.formatear(it) } ?: "",
            onValueChange = {},
            readOnly = true,
            label = { Text(etiqueta) },
            placeholder = { Text(textoVacio) },
            trailingIcon = { Icon(Icons.Filled.CalendarMonth, contentDescription = null) },
            modifier = Modifier.fillMaxWidth()
        )
        // Capa transparente encima del campo: al tocarla se abre el calendario
        Box(
            modifier = Modifier
                .matchParentSize()
                .clickable(onClick = onAbrir)
        )
        // La X se dibuja al final, así queda por encima de la capa anterior
        if (fecha != null) {
            IconButton(
                onClick = onLimpiar,
                modifier = Modifier.align(Alignment.CenterEnd)
            ) {
                Icon(Icons.Filled.Close, contentDescription = "Quitar fecha")
            }
        }
    }
}
