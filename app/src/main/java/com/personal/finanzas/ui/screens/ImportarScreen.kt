package com.personal.finanzas.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.personal.finanzas.ui.components.FilaMovimiento
import com.personal.finanzas.ui.theme.ColorGasto
import com.personal.finanzas.ui.theme.ColorIngreso
import com.personal.finanzas.util.ArchivosUtil
import com.personal.finanzas.util.ResultadoImportacion
import com.personal.finanzas.viewmodel.AppViewModelProvider
import com.personal.finanzas.viewmodel.EstadoImportacion
import com.personal.finanzas.viewmodel.ImportarViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Pantalla "Importar": lee un archivo CSV (por ejemplo, tu Excel exportado como CSV)
 * y agrega esos movimientos a la app.
 *
 * Primero muestra una vista previa con lo que encontró; nada se guarda
 * hasta que tú confirmes.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImportarScreen(
    onVolver: () -> Unit,
    viewModel: ImportarViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val contexto = LocalContext.current
    val scope = rememberCoroutineScope()

    // Abre el selector de archivos de Android para ELEGIR un archivo existente
    val elegirArchivo = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val texto = withContext(Dispatchers.IO) { ArchivosUtil.leerTexto(contexto, uri) }
            if (texto == null) {
                viewModel.mostrarError("No se pudo leer el archivo.")
            } else {
                viewModel.analizarTexto(texto)
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Importar desde CSV") },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                }
            )
        }
    ) { espacioInterno ->
        Column(
            modifier = Modifier
                .padding(espacioInterno)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (val estado = viewModel.estado) {

                // ---------- Paso 1: elegir archivo ----------
                is EstadoImportacion.Inicial -> {
                    TarjetaInstrucciones()
                    Button(
                        // "*/*" porque algunos teléfonos no reconocen el tipo de los CSV
                        onClick = { elegirArchivo.launch(arrayOf("*/*")) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) { Text("Elegir archivo CSV") }
                }

                // ---------- Paso 2: vista previa ----------
                is EstadoImportacion.Analizado -> {
                    VistaPrevia(estado.resultado)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = viewModel.crearFaltantes,
                            onCheckedChange = viewModel::cambiarCrearFaltantes
                        )
                        Text("Crear las categorías y métodos que no existan")
                    }

                    Button(
                        onClick = viewModel::importar,
                        enabled = estado.resultado.movimientos.isNotEmpty() && !viewModel.importando,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Text("Importar ${estado.resultado.movimientos.size} movimientos")
                    }
                    OutlinedButton(
                        onClick = viewModel::reiniciar,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Elegir otro archivo") }
                }

                // ---------- Paso 3: listo ----------
                is EstadoImportacion.Terminado -> {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                "✅ Importación terminada",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text("Se agregaron ${estado.cantidad} movimientos.")
                            Text(
                                "Revísalos en la pestaña Movimientos.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                    Button(
                        onClick = viewModel::reiniciar,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Importar otro archivo") }
                }

                // ---------- Error ----------
                is EstadoImportacion.Error -> {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = ColorGasto.copy(alpha = 0.12f)
                        )
                    ) {
                        Text(estado.mensaje, modifier = Modifier.padding(16.dp))
                    }
                    Button(
                        onClick = viewModel::reiniciar,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Intentar de nuevo") }
                }
            }
        }
    }
}

/** Explica qué formato debe tener el archivo. */
@Composable
private fun TarjetaInstrucciones() {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Formato del archivo", style = MaterialTheme.typography.titleMedium)
            Text(
                "En Excel usa Archivo → Guardar como → CSV, con estas columnas:",
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                "Tipo;Fecha;Valor;Categoria;Descripcion;Metodo\n" +
                    "INGRESO;18/09/2026;3000000;Salario;Pago mensual;Transferencia\n" +
                    "GASTO;18/09/2026;25000;Alimentación;Almuerzo;Tarjeta débito",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                "Acepta separador ; o , ; fechas 18/09/2026 o 2026-09-18; " +
                    "valores 3.000.000 o \$3.000.000. La fila de títulos se salta sola.\n\n" +
                    "Truco: exporta primero desde esta app para ver el formato exacto.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Muestra cuántos movimientos se encontraron, los primeros y los errores. */
@Composable
private fun VistaPrevia(resultado: ResultadoImportacion) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text("Vista previa", style = MaterialTheme.typography.titleMedium)
            Text(
                "${resultado.movimientos.size} movimientos listos para importar",
                color = ColorIngreso,
                fontWeight = FontWeight.Bold
            )
            if (resultado.errores.isNotEmpty()) {
                Text(
                    "${resultado.errores.size} líneas con problemas (se omitirán)",
                    color = ColorGasto,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    // Los primeros movimientos, para comprobar que se leyeron bien
    if (resultado.movimientos.isNotEmpty()) {
        Card(modifier = Modifier.fillMaxWidth()) {
            Text(
                "Primeros movimientos del archivo",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 4.dp)
            )
            resultado.movimientos.take(5).forEachIndexed { indice, movimiento ->
                if (indice > 0) HorizontalDivider()
                FilaMovimiento(movimiento = movimiento, onClick = {})
            }
        }
    }

    // El detalle de lo que no se pudo leer
    if (resultado.errores.isNotEmpty()) {
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Líneas con problemas", style = MaterialTheme.typography.titleMedium)
                resultado.errores.take(10).forEach { error ->
                    Column {
                        Text(
                            "Línea ${error.numero}: ${error.motivo}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ColorGasto
                        )
                        Text(
                            error.contenido,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (resultado.errores.size > 10) {
                    Text(
                        "y ${resultado.errores.size - 10} más…",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}
