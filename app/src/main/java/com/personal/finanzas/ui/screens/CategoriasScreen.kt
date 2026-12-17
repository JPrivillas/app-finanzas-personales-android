package com.personal.finanzas.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.personal.finanzas.data.entities.Categoria
import com.personal.finanzas.data.entities.TipoMovimiento
import com.personal.finanzas.viewmodel.AppViewModelProvider
import com.personal.finanzas.viewmodel.CategoriasViewModel

/**
 * Pantalla "Categorías": dos pestañas (Gastos / Ingresos).
 * Permite crear (+), renombrar (lápiz) y eliminar (papelera) categorías.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoriasScreen(
    onVolver: () -> Unit,
    viewModel: CategoriasViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val categorias by viewModel.categorias.collectAsStateWithLifecycle()
    val mensaje by viewModel.mensaje.collectAsStateWithLifecycle()

    // Pestaña seleccionada (rememberSaveable la recuerda aunque gires el teléfono)
    var tipo by rememberSaveable { mutableStateOf(TipoMovimiento.GASTO) }

    // Estado de los diálogos
    var mostrarFormulario by remember { mutableStateOf(false) }
    var categoriaEditando by remember { mutableStateOf<Categoria?>(null) }  // null = nueva
    var categoriaAEliminar by remember { mutableStateOf<Categoria?>(null) }

    // Muestra los mensajes del ViewModel en la parte de abajo
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(mensaje) {
        mensaje?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.mensajeMostrado()
        }
    }

    // Solo las categorías de la pestaña actual
    val visibles = categorias.filter { it.tipo == tipo }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Categorías") },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = {
                categoriaEditando = null
                mostrarFormulario = true
            }) {
                Icon(Icons.Filled.Add, contentDescription = "Nueva categoría")
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { espacioInterno ->
        Column(
            modifier = Modifier
                .padding(espacioInterno)
                .fillMaxSize()
        ) {
            // Pestañas Gastos / Ingresos
            PrimaryTabRow(selectedTabIndex = if (tipo == TipoMovimiento.GASTO) 0 else 1) {
                Tab(
                    selected = tipo == TipoMovimiento.GASTO,
                    onClick = { tipo = TipoMovimiento.GASTO },
                    text = { Text("Gastos") }
                )
                Tab(
                    selected = tipo == TipoMovimiento.INGRESO,
                    onClick = { tipo = TipoMovimiento.INGRESO },
                    text = { Text("Ingresos") }
                )
            }

            if (visibles.isEmpty()) {
                Text(
                    "No hay categorías. Toca + para crear una.",
                    modifier = Modifier.padding(24.dp),
                    style = MaterialTheme.typography.bodyLarge
                )
            }

            // Lista de categorías. El espacio inferior evita que el botón + tape la última.
            LazyColumn(contentPadding = PaddingValues(bottom = 88.dp)) {
                items(visibles, key = { it.id }) { categoria ->
                    ListItem(
                        headlineContent = { Text(categoria.nombre) },
                        trailingContent = {
                            Row {
                                IconButton(onClick = {
                                    categoriaEditando = categoria
                                    mostrarFormulario = true
                                }) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Editar")
                                }
                                IconButton(onClick = { categoriaAEliminar = categoria }) {
                                    Icon(
                                        Icons.Filled.Delete,
                                        contentDescription = "Eliminar",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    )
                    HorizontalDivider()
                }
            }
        }
    }

    // ---------- Diálogo para crear o renombrar ----------
    if (mostrarFormulario) {
        val editando = categoriaEditando
        val textoTipo = if (tipo == TipoMovimiento.GASTO) "gasto" else "ingreso"
        DialogoCategoria(
            titulo = if (editando == null) "Nueva categoría de $textoTipo" else "Editar categoría",
            nombreInicial = editando?.nombre ?: "",
            onGuardar = { nombre ->
                val error = viewModel.guardar(nombre, tipo, editando)
                if (error == null) mostrarFormulario = false  // se cierra solo si es válido
                error
            },
            onCancelar = { mostrarFormulario = false }
        )
    }

    // ---------- Confirmación antes de eliminar ----------
    categoriaAEliminar?.let { categoria ->
        AlertDialog(
            onDismissRequest = { categoriaAEliminar = null },
            title = { Text("Eliminar categoría") },
            text = { Text("¿Seguro que quieres eliminar \"${categoria.nombre}\"?") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.eliminar(categoria)
                    categoriaAEliminar = null
                }) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(onClick = { categoriaAEliminar = null }) { Text("Cancelar") }
            }
        )
    }
}

/**
 * Diálogo con un campo de texto para el nombre.
 * onGuardar devuelve un mensaje de error (o null si se guardó bien).
 */
@Composable
private fun DialogoCategoria(
    titulo: String,
    nombreInicial: String,
    onGuardar: (String) -> String?,
    onCancelar: () -> Unit
) {
    var nombre by remember { mutableStateOf(nombreInicial) }
    var error by remember { mutableStateOf<String?>(null) }
    val errorActual = error

    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text(titulo) },
        text = {
            OutlinedTextField(
                value = nombre,
                onValueChange = {
                    nombre = it
                    error = null // al escribir se borra el error
                },
                label = { Text("Nombre") },
                singleLine = true,
                isError = errorActual != null,
                supportingText = { if (errorActual != null) Text(errorActual) }
            )
        },
        confirmButton = {
            TextButton(onClick = { error = onGuardar(nombre) }) { Text("Guardar") }
        },
        dismissButton = {
            TextButton(onClick = onCancelar) { Text("Cancelar") }
        }
    )
}
