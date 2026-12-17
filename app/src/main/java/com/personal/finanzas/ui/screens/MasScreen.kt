package com.personal.finanzas.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material3.Card
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.personal.finanzas.viewmodel.AppViewModelProvider
import com.personal.finanzas.viewmodel.MasViewModel

/**
 * Pantalla "Más": menú de opciones, resumen de la base de datos e información de la app.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MasScreen(
    onAbrirCategorias: () -> Unit,
    onAbrirHistorial: () -> Unit,
    onAbrirPresupuesto: () -> Unit,
    onAbrirExportar: () -> Unit,
    onAbrirImportar: () -> Unit,
    onAbrirCopias: () -> Unit,
    viewModel: MasViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    // Se vuelve a dibujar sola cada vez que cambian los datos
    val estado by viewModel.estado.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize()) {

        CenterAlignedTopAppBar(title = { Text("Más") })

        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // ---------- Menú de opciones ----------
            Card(modifier = Modifier.fillMaxWidth()) {
                OpcionMenu(
                    icono = Icons.Filled.Category,
                    titulo = "Categorías",
                    subtitulo = "Crear, editar y eliminar categorías",
                    onClick = onAbrirCategorias
                )
                HorizontalDivider()
                OpcionMenu(
                    icono = Icons.Filled.CalendarMonth,
                    titulo = "Historial mensual",
                    subtitulo = "Ingresos, gastos y balance de cada mes",
                    onClick = onAbrirHistorial
                )
                HorizontalDivider()
                OpcionMenu(
                    icono = Icons.Filled.Savings,
                    titulo = "Presupuesto",
                    subtitulo = "Cuánto planeas gastar cada mes",
                    onClick = onAbrirPresupuesto
                )
                HorizontalDivider()
                OpcionMenu(
                    icono = Icons.Filled.FileUpload,
                    titulo = "Exportar",
                    subtitulo = "Guardar tus movimientos en un archivo CSV",
                    onClick = onAbrirExportar
                )
                HorizontalDivider()
                OpcionMenu(
                    icono = Icons.Filled.FileDownload,
                    titulo = "Importar desde Excel/CSV",
                    subtitulo = "Traer los movimientos de tu archivo",
                    onClick = onAbrirImportar
                )
                HorizontalDivider()
                OpcionMenu(
                    icono = Icons.Filled.Backup,
                    titulo = "Copias de seguridad",
                    subtitulo = "Guardar y restaurar todos tus datos",
                    onClick = onAbrirCopias
                )
            }

            // ---------- Resumen de la base de datos ----------
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Base de datos",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    FilaDato("Categorías de ingreso", estado.categoriasIngreso)
                    FilaDato("Categorías de gasto", estado.categoriasGasto)
                    FilaDato("Métodos de pago", estado.metodosPago)
                    FilaDato("Movimientos", estado.movimientos)
                }
            }

            // ---------- Acerca de ----------
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Acerca de",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text("Finanzas · versión 1.0", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        "Toda tu información se guarda únicamente en este teléfono. " +
                            "La app no tiene permiso de Internet, no usa cuentas ni publicidad, " +
                            "y no envía datos a ningún servidor.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "Por eso conviene crear una copia de seguridad de vez en cuando.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Espacio final para que el botón + no tape la última tarjeta
            Spacer(Modifier.height(88.dp))
        }
    }
}

/** Una opción del menú, con su icono, su texto y la flecha de la derecha. */
@Composable
private fun OpcionMenu(
    icono: ImageVector,
    titulo: String,
    subtitulo: String,
    onClick: () -> Unit
) {
    ListItem(
        modifier = Modifier.clickable(onClick = onClick),
        leadingContent = { Icon(icono, contentDescription = null) },
        headlineContent = { Text(titulo) },
        supportingContent = { Text(subtitulo) },
        trailingContent = {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
        }
    )
}

/** Una fila con un texto a la izquierda y un número a la derecha. */
@Composable
private fun FilaDato(etiqueta: String, valor: Int) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(etiqueta)
        Text(valor.toString(), fontWeight = FontWeight.Bold)
    }
}
