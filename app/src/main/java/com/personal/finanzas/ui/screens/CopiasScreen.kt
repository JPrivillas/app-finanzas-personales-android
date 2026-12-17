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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.personal.finanzas.ui.theme.ColorGasto
import com.personal.finanzas.ui.theme.ColorIngreso
import com.personal.finanzas.util.ArchivosUtil
import com.personal.finanzas.util.CopiaSeguridad
import com.personal.finanzas.viewmodel.AppViewModelProvider
import com.personal.finanzas.viewmodel.CopiasViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

/**
 * Pantalla "Copias de seguridad".
 * Crear copia: guarda TODO (movimientos, categorías, métodos y presupuestos)
 * en un archivo .json donde tú elijas.
 * Restaurar: reemplaza los datos actuales por los del archivo.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CopiasScreen(
    onVolver: () -> Unit,
    viewModel: CopiasViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val contexto = LocalContext.current
    val scope = rememberCoroutineScope()

    // Crear archivo nuevo para guardar la copia
    val guardarCopia = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val texto = viewModel.generarTextoCopia()
            val exito = withContext(Dispatchers.IO) {
                // Sin marca UTF-8: es un JSON, no se abre en Excel
                ArchivosUtil.escribirTexto(contexto, uri, texto, conMarcaUtf8 = false)
            }
            viewModel.copiaGuardada(exito)
        }
    }

    // Elegir un archivo de copia existente
    val abrirCopia = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val texto = withContext(Dispatchers.IO) { ArchivosUtil.leerTexto(contexto, uri) }
            if (texto == null) viewModel.errorLectura() else viewModel.analizarCopia(texto)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Copias de seguridad") },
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
            // ---------- Crear copia ----------
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Crear copia de seguridad", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Guarda en un archivo .json tus movimientos, categorías, " +
                            "métodos de pago y presupuestos. Puedes guardarlo en el teléfono " +
                            "o en la nube (Drive, OneDrive…).",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Button(
                        onClick = {
                            guardarCopia.launch("copia_finanzas_${LocalDate.now()}.json")
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) { Text("Crear copia") }
                }
            }

            // ---------- Restaurar ----------
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Restaurar copia", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Reemplaza TODOS los datos actuales por los del archivo. " +
                            "Útil si cambias de teléfono o reinstalas la app.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedButton(
                        onClick = { abrirCopia.launch(arrayOf("*/*")) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) { Text("Elegir archivo de copia") }
                }
            }

            // ---------- Mensaje ----------
            viewModel.mensaje?.let { mensaje ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = if (mensaje.esError) {
                            ColorGasto.copy(alpha = 0.12f)
                        } else {
                            ColorIngreso.copy(alpha = 0.12f)
                        }
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(mensaje.texto)
                        TextButton(onClick = viewModel::limpiarMensaje) { Text("OK") }
                    }
                }
            }

            Text(
                "Consejo: crea una copia cada mes y guárdala en la nube. " +
                    "Los datos solo viven en este teléfono.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    // ---------- Confirmación antes de restaurar ----------
    viewModel.copiaLeida?.let { copia ->
        DialogoConfirmarRestauracion(
            copia = copia,
            trabajando = viewModel.trabajando,
            onConfirmar = viewModel::restaurar,
            onCancelar = viewModel::cancelarRestauracion
        )
    }
}

/** Muestra qué trae la copia y advierte que se reemplazará todo. */
@Composable
private fun DialogoConfirmarRestauracion(
    copia: CopiaSeguridad,
    trabajando: Boolean,
    onConfirmar: () -> Unit,
    onCancelar: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text("Restaurar copia") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("La copia fue creada el ${copia.creada} y contiene:")
                Text(
                    "• ${copia.movimientos.size} movimientos\n" +
                        "• ${copia.categorias.size} categorías\n" +
                        "• ${copia.metodosPago.size} métodos de pago\n" +
                        "• ${copia.presupuestos.size} presupuestos",
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Se borrarán todos los datos actuales de la app y se " +
                        "reemplazarán por los de esta copia. Esta acción no se puede deshacer.",
                    color = ColorGasto
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirmar, enabled = !trabajando) {
                Text("Restaurar")
            }
        },
        dismissButton = {
            TextButton(onClick = onCancelar) { Text("Cancelar") }
        }
    )
}
