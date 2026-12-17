package com.personal.finanzas.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier

/**
 * Campo desplegable para elegir UNA opción de una lista
 * (por ejemplo, la categoría o el método de pago).
 *
 * @param etiqueta texto del campo ("Categoría")
 * @param opciones lista de textos que se pueden elegir
 * @param seleccionada opción elegida actualmente ("" si ninguna)
 * @param onSeleccionar se llama cuando el usuario elige una opción
 * @param error mensaje de error (o null si no hay error)
 * @param textoSinOpciones se muestra debajo cuando la lista está vacía
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SelectorLista(
    etiqueta: String,
    opciones: List<String>,
    seleccionada: String,
    onSeleccionar: (String) -> Unit,
    error: String? = null,
    textoSinOpciones: String = "No hay opciones",
    modifier: Modifier = Modifier
) {
    // Guarda si la lista está desplegada
    var expandido by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expandido,
        onExpandedChange = { expandido = it },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = seleccionada,
            onValueChange = {},   // No se escribe: solo se elige de la lista
            readOnly = true,
            label = { Text(etiqueta) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandido) },
            isError = error != null,
            supportingText = {
                when {
                    error != null -> Text(error)
                    opciones.isEmpty() -> Text(textoSinOpciones)
                }
            },
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth()
        )

        ExposedDropdownMenu(
            expanded = expandido,
            onDismissRequest = { expandido = false }
        ) {
            opciones.forEach { opcion ->
                DropdownMenuItem(
                    text = { Text(opcion) },
                    onClick = {
                        onSeleccionar(opcion)
                        expandido = false
                    }
                )
            }
        }
    }
}
