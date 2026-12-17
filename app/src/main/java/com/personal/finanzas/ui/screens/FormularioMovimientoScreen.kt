package com.personal.finanzas.ui.screens

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.personal.finanzas.data.entities.TipoMovimiento
import com.personal.finanzas.ui.components.SelectorLista
import com.personal.finanzas.ui.theme.ColorGasto
import com.personal.finanzas.ui.theme.ColorIngreso
import com.personal.finanzas.util.FormatoFecha
import com.personal.finanzas.util.FormatoMoneda
import com.personal.finanzas.viewmodel.AppViewModelProvider
import com.personal.finanzas.viewmodel.FormularioMovimientoViewModel

/**
 * Formulario de movimientos. Se usa para crear y para editar ingresos o gastos.
 * Los textos y colores cambian según el tipo. Al editar aparece la papelera para eliminar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormularioMovimientoScreen(
    onVolver: () -> Unit,
    viewModel: FormularioMovimientoViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val estado = viewModel.estado
    val categorias by viewModel.categorias.collectAsStateWithLifecycle()
    val metodos by viewModel.metodos.collectAsStateWithLifecycle()

    // Textos y color según el tipo y según si es nuevo o edición
    val esIngreso = viewModel.tipo == TipoMovimiento.INGRESO
    val esEdicion = viewModel.esEdicion
    val nombreTipo = if (esIngreso) "ingreso" else "gasto"
    val titulo = if (esEdicion) "Editar $nombreTipo" else "Nuevo $nombreTipo"
    val textoBoton = if (esEdicion) "Guardar cambios" else "Guardar $nombreTipo"
    val textoMetodo = if (esIngreso) "Método de recepción" else "Método de pago"
    val colorTipo = if (esIngreso) ColorIngreso else ColorGasto

    var mostrarCalendario by remember { mutableStateOf(false) }
    var confirmarEliminar by remember { mutableStateOf(false) }
    val contexto = LocalContext.current

    // Cuando el ViewModel termina (guardó o eliminó): mensaje corto y volver atrás
    LaunchedEffect(estado.mensajeFinal) {
        estado.mensajeFinal?.let { texto ->
            Toast.makeText(contexto, texto, Toast.LENGTH_SHORT).show()
            onVolver()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(titulo) },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                actions = {
                    // Duplicar y eliminar solo aparecen al editar
                    if (esEdicion) {
                        IconButton(onClick = viewModel::duplicar) {
                            Icon(
                                Icons.Filled.ContentCopy,
                                contentDescription = "Duplicar con la fecha de hoy"
                            )
                        }
                        IconButton(onClick = { confirmarEliminar = true }) {
                            Icon(
                                Icons.Filled.Delete,
                                contentDescription = "Eliminar",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            )
        }
    ) { espacioInterno ->
        Column(
            modifier = Modifier
                .padding(espacioInterno)
                .consumeWindowInsets(espacioInterno)
                .imePadding() // Deja espacio para el teclado
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // ---------- Valor ----------
            OutlinedTextField(
                value = estado.valorTexto,
                onValueChange = viewModel::cambiarValor,
                label = { Text("Valor") },
                prefix = { Text("$") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                isError = estado.errorValor != null,
                supportingText = {
                    // Muestra el error, o el valor ya formateado: "$3.000.000"
                    val error = estado.errorValor
                    if (error != null) {
                        Text(error)
                    } else if (estado.valorTexto.isNotEmpty()) {
                        Text(FormatoMoneda.formatear(estado.valorTexto.toLong()))
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )

            // ---------- Fecha ----------
            // El campo es de solo lectura; una "capa" transparente encima abre el calendario
            Box {
                OutlinedTextField(
                    value = FormatoFecha.formatear(estado.fecha),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Fecha") },
                    trailingIcon = { Icon(Icons.Filled.CalendarMonth, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth()
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clickable { mostrarCalendario = true }
                )
            }
            Spacer(Modifier.height(8.dp))

            // ---------- Categoría ----------
            SelectorLista(
                etiqueta = "Categoría",
                opciones = categorias.map { it.nombre },
                seleccionada = estado.categoria,
                onSeleccionar = viewModel::cambiarCategoria,
                error = estado.errorCategoria,
                textoSinOpciones = "No hay categorías. Créalas en Más → Categorías",
                modifier = Modifier.fillMaxWidth()
            )

            // ---------- Descripción ----------
            OutlinedTextField(
                value = estado.descripcion,
                onValueChange = viewModel::cambiarDescripcion,
                label = { Text("Descripción (opcional)") },
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))

            // ---------- Método ----------
            SelectorLista(
                etiqueta = textoMetodo,
                opciones = metodos.map { it.nombre },
                seleccionada = estado.metodoPago,
                onSeleccionar = viewModel::cambiarMetodo,
                error = estado.errorMetodo,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(8.dp))

            // ---------- Botón guardar ----------
            Button(
                onClick = viewModel::guardar,
                enabled = !estado.guardando,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colorTipo,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text(textoBoton)
            }
        }
    }

    // ---------- Confirmación antes de eliminar ----------
    if (confirmarEliminar) {
        AlertDialog(
            onDismissRequest = { confirmarEliminar = false },
            title = { Text("Eliminar $nombreTipo") },
            text = { Text("¿Seguro que quieres eliminar este $nombreTipo? No se puede deshacer.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmarEliminar = false
                    viewModel.eliminar()
                }) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(onClick = { confirmarEliminar = false }) { Text("Cancelar") }
            }
        )
    }

    // ---------- Calendario para elegir la fecha ----------
    if (mostrarCalendario) {
        val estadoCalendario = rememberDatePickerState(
            initialSelectedDateMillis = FormatoFecha.aMilisegundos(estado.fecha)
        )
        DatePickerDialog(
            onDismissRequest = { mostrarCalendario = false },
            confirmButton = {
                TextButton(onClick = {
                    estadoCalendario.selectedDateMillis?.let {
                        viewModel.cambiarFecha(FormatoFecha.desdeMilisegundos(it))
                    }
                    mostrarCalendario = false
                }) { Text("Aceptar") }
            },
            dismissButton = {
                TextButton(onClick = { mostrarCalendario = false }) { Text("Cancelar") }
            }
        ) {
            DatePicker(state = estadoCalendario)
        }
    }
}
