package com.personal.finanzas.ui.screens

import android.widget.Toast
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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.personal.finanzas.data.entities.TipoMovimiento
import com.personal.finanzas.ui.components.CampoFecha
import com.personal.finanzas.ui.components.SelectorMes
import com.personal.finanzas.util.ArchivosUtil
import com.personal.finanzas.util.FormatoFecha
import com.personal.finanzas.viewmodel.AppViewModelProvider
import com.personal.finanzas.viewmodel.ExportarViewModel
import com.personal.finanzas.viewmodel.PeriodoExportacion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

/**
 * Pantalla "Exportar": guarda los movimientos en un archivo CSV
 * usando el selector de archivos de Android (tú eliges dónde guardarlo).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportarScreen(
    onVolver: () -> Unit,
    viewModel: ExportarViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val opciones by viewModel.opciones.collectAsStateWithLifecycle()
    val movimientos by viewModel.movimientos.collectAsStateWithLifecycle()

    val contexto = LocalContext.current
    val scope = rememberCoroutineScope()
    var calendarioAbierto by remember { mutableStateOf<String?>(null) }

    /*
     * CreateDocument abre el selector de archivos de Android para crear un archivo.
     * Cuando el usuario elige dónde guardarlo, aquí llega su "uri" y escribimos el texto.
     * Si el usuario cancela, uri es null.
     */
    val guardarArchivo = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val contenido = viewModel.generarCsv()
        scope.launch {
            // Escribir en disco se hace fuera del hilo principal
            val exito = withContext(Dispatchers.IO) {
                ArchivosUtil.escribirTexto(contexto, uri, contenido)
            }
            Toast.makeText(
                contexto,
                if (exito) "Archivo guardado" else "No se pudo guardar el archivo",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Exportar") },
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
            // ---------- Qué exportar ----------
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("¿Qué quieres exportar?", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = opciones.tipo == null,
                            onClick = { viewModel.cambiarTipo(null) },
                            label = { Text("Todos") }
                        )
                        FilterChip(
                            selected = opciones.tipo == TipoMovimiento.INGRESO,
                            onClick = { viewModel.cambiarTipo(TipoMovimiento.INGRESO) },
                            label = { Text("Ingresos") }
                        )
                        FilterChip(
                            selected = opciones.tipo == TipoMovimiento.GASTO,
                            onClick = { viewModel.cambiarTipo(TipoMovimiento.GASTO) },
                            label = { Text("Gastos") }
                        )
                    }
                }
            }

            // ---------- Período ----------
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("Período", style = MaterialTheme.typography.titleMedium)

                    PeriodoExportacion.entries.forEach { periodo ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .selectable(
                                    selected = opciones.periodo == periodo,
                                    onClick = { viewModel.cambiarPeriodo(periodo) }
                                ),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = opciones.periodo == periodo,
                                onClick = { viewModel.cambiarPeriodo(periodo) }
                            )
                            Text(periodo.etiqueta)
                        }
                    }

                    // Opciones extra según el período elegido
                    when (opciones.periodo) {
                        PeriodoExportacion.MES -> SelectorMes(
                            mes = opciones.mes,
                            titulo = "MES A EXPORTAR",
                            onAnterior = viewModel::mesAnterior,
                            onSiguiente = viewModel::mesSiguiente,
                            onMesActual = viewModel::irAlMesActual
                        )

                        PeriodoExportacion.RANGO -> Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(top = 8.dp)
                        ) {
                            CampoFecha(
                                etiqueta = "Desde",
                                fecha = opciones.desde,
                                onAbrir = { calendarioAbierto = "desde" },
                                onLimpiar = { viewModel.cambiarDesde(null) },
                                modifier = Modifier.weight(1f)
                            )
                            CampoFecha(
                                etiqueta = "Hasta",
                                fecha = opciones.hasta,
                                onAbrir = { calendarioAbierto = "hasta" },
                                onLimpiar = { viewModel.cambiarHasta(null) },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        PeriodoExportacion.TODO -> Unit
                    }
                }
            }

            // ---------- Resumen y botón ----------
            Text(
                if (movimientos.isEmpty()) {
                    "No hay movimientos que coincidan con estas opciones."
                } else {
                    "Se exportarán ${movimientos.size} movimientos."
                },
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold
            )

            Button(
                onClick = { guardarArchivo.launch(viewModel.nombreArchivo()) },
                enabled = movimientos.isNotEmpty(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) { Text("Exportar a CSV") }

            Text(
                "El archivo CSV se abre en Excel o en Google Sheets. " +
                    "Los valores se guardan como números simples (25000) para poder sumarlos.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    // ---------- Calendario del rango ----------
    val cual = calendarioAbierto
    if (cual != null) {
        val fechaInicial = if (cual == "desde") opciones.desde else opciones.hasta
        val estadoCalendario = rememberDatePickerState(
            initialSelectedDateMillis = FormatoFecha.aMilisegundos(fechaInicial ?: LocalDate.now())
        )
        DatePickerDialog(
            onDismissRequest = { calendarioAbierto = null },
            confirmButton = {
                TextButton(onClick = {
                    estadoCalendario.selectedDateMillis?.let { milis ->
                        val fecha = FormatoFecha.desdeMilisegundos(milis)
                        if (cual == "desde") viewModel.cambiarDesde(fecha)
                        else viewModel.cambiarHasta(fecha)
                    }
                    calendarioAbierto = null
                }) { Text("Aceptar") }
            },
            dismissButton = {
                TextButton(onClick = { calendarioAbierto = null }) { Text("Cancelar") }
            }
        ) {
            DatePicker(state = estadoCalendario)
        }
    }
}
