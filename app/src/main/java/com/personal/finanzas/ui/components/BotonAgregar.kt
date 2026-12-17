package com.personal.finanzas.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.personal.finanzas.ui.theme.ColorGasto
import com.personal.finanzas.ui.theme.ColorIngreso

/**
 * Botón flotante (+).
 * Al tocarlo se despliegan dos opciones: "+ Ingreso" (verde) y "− Gasto" (rojo).
 * Al tocarlo otra vez (ahora es una X) se cierran.
 */
@Composable
fun BotonAgregar(
    onNuevoIngreso: () -> Unit,
    onNuevoGasto: () -> Unit,
) {
    // Guarda si el menú está abierto o cerrado
    var abierto by remember { mutableStateOf(false) }

    Column(
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Las opciones solo se ven cuando el menú está abierto
        AnimatedVisibility(visible = abierto) {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ExtendedFloatingActionButton(
                    onClick = { abierto = false; onNuevoIngreso() },
                    containerColor = ColorIngreso,
                    contentColor = Color.White,
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text("Ingreso") }
                )
                ExtendedFloatingActionButton(
                    onClick = { abierto = false; onNuevoGasto() },
                    containerColor = ColorGasto,
                    contentColor = Color.White,
                    icon = { Icon(Icons.Filled.Remove, contentDescription = null) },
                    text = { Text("Gasto") }
                )
            }
        }

        // Botón principal (+) / (X)
        FloatingActionButton(onClick = { abierto = !abierto }) {
            Icon(
                imageVector = if (abierto) Icons.Filled.Close else Icons.Filled.Add,
                contentDescription = if (abierto) "Cerrar" else "Agregar movimiento"
            )
        }
    }
}
