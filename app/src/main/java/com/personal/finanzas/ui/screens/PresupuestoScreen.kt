package com.personal.finanzas.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.personal.finanzas.data.dao.PresupuestoConGasto
import com.personal.finanzas.data.entities.Categoria
import com.personal.finanzas.ui.components.BarraPresupuesto
import com.personal.finanzas.ui.components.SelectorLista
import com.personal.finanzas.ui.components.SelectorMes
import com.personal.finanzas.ui.components.colorPresupuesto
import com.personal.finanzas.ui.theme.ColorGasto
import com.personal.finanzas.util.FormatoFecha
import com.personal.finanzas.util.FormatoMoneda
import com.personal.finanzas.util.ResumenPresupuesto
import com.personal.finanzas.util.resumen
import com.personal.finanzas.viewmodel.AppViewModelProvider
import com.personal.finanzas.viewmodel.PresupuestoViewModel
import java.time.YearMonth

/**
 * Pantalla "Presupuesto": un presupuesto por CATEGORÍA y por mes.
 * Se compara contra los gastos de esa categoría, nunca contra los ingresos.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PresupuestoScreen(
    onVolver: () -> Unit,
    viewModel: PresupuestoViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val mes by viewModel.mes.collectAsStateWithLifecycle()
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val mensaje by viewModel.mensaje.collectAsStateWithLifecycle()

    // Diálogos: null = cerrado
    var mostrarFormulario by remember { mutableStateOf(false) }
    var presupuestoEditando by remember { mutableStateOf<PresupuestoConGasto?>(null) }
    var presupuestoAEliminar by remember { mutableStateOf<PresupuestoConGasto?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(mensaje) {
        mensaje?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.mensajeMostrado()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Presupuesto") },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { espacioInterno ->
        Column(
            modifier = Modifier
                .padding(espacioInterno)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SelectorMes(
                mes = mes,
                titulo = "PRESUPUESTO",
                onAnterior = viewModel::mesAnterior,
                onSiguiente = viewModel::mesSiguiente,
                onMesActual = viewModel::irAlMesActual
            )

            estado?.let { datos ->
                if (!datos.hayPresupuestos) {
                    // ---------- Mes sin presupuestos ----------
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                "No hay presupuestos definidos para este mes.",
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Text(
                                "Presupuesta solo las categorías que quieras. " +
                                    "Lo que definas aquí se mantiene en los meses " +
                                    "siguientes hasta que tú lo cambies.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    // ---------- Total del mes ----------
                    datos.total?.let { total ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    "Presupuesto del mes",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Fila(
                                    "Presupuesto total",
                                    FormatoMoneda.formatear(total.presupuesto)
                                )
                                Fila(
                                    "Gastado",
                                    FormatoMoneda.formatear(total.gastos),
                                    color = ColorGasto
                                )
                                HorizontalDivider()
                                FilaDisponible(total)
                                BarraPresupuesto(total)

                                val excedidas = datos.presupuestos.count { it.resumen.excedido }
                                Text(
                                    if (excedidas == 0) {
                                        "${datos.presupuestos.size} categorías con presupuesto"
                                    } else {
                                        "${datos.presupuestos.size} categorías con presupuesto · " +
                                            "$excedidas superó su límite"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // ---------- Una tarjeta por categoría ----------
                    datos.presupuestos.forEach { presupuesto ->
                        TarjetaCategoriaPresupuesto(
                            presupuesto = presupuesto,
                            mes = datos.mes,
                            onEditar = {
                                presupuestoEditando = presupuesto
                                mostrarFormulario = true
                            },
                            onEliminar = { presupuestoAEliminar = presupuesto }
                        )
                    }
                }

                // ---------- Agregar ----------
                Button(
                    onClick = {
                        presupuestoEditando = null
                        mostrarFormulario = true
                    },
                    enabled = datos.categoriasDisponibles.isNotEmpty(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Text("  Agregar presupuesto")
                }

                if (datos.categoriasDisponibles.isEmpty() && datos.hayPresupuestos) {
                    Text(
                        "Todas las categorías de gasto ya tienen presupuesto este mes.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text(
                    "El presupuesto se compara con tus gastos del mes, no con tus ingresos. " +
                        "Cada presupuesto se mantiene en los meses siguientes hasta que " +
                        "lo edites; el cambio aplica desde el mes que estés viendo en adelante.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 24.dp)
                )
            }
        }
    }

    // ---------- Diálogo de crear o editar ----------
    if (mostrarFormulario) {
        val datos = estado
        DialogoPresupuesto(
            editando = presupuestoEditando,
            mes = mes,
            categorias = datos?.categoriasDisponibles ?: emptyList(),
            onGuardar = { categoria, valor ->
                val error = viewModel.guardar(categoria, valor, presupuestoEditando)
                if (error == null) mostrarFormulario = false
                error
            },
            onCancelar = { mostrarFormulario = false }
        )
    }

    // ---------- Confirmación antes de eliminar ----------
    presupuestoAEliminar?.let { presupuesto ->
        AlertDialog(
            onDismissRequest = { presupuestoAEliminar = null },
            title = { Text("Eliminar presupuesto") },
            text = {
                Text(
                    "${presupuesto.categoria} dejará de tener presupuesto desde " +
                        "${FormatoFecha.mesAnio(mes)} en adelante.\n\n" +
                        "Los meses anteriores conservan el suyo y tus gastos " +
                        "NO se borran: solo se elimina la planificación."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.eliminar(presupuesto)
                    presupuestoAEliminar = null
                }) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(onClick = { presupuestoAEliminar = null }) { Text("Cancelar") }
            }
        )
    }
}

/**
 * Una categoría con su presupuesto, su gasto real, el disponible,
 * el porcentaje utilizado y la barra de progreso.
 */
@Composable
private fun TarjetaCategoriaPresupuesto(
    presupuesto: PresupuestoConGasto,
    mes: YearMonth,
    onEditar: () -> Unit,
    onEliminar: () -> Unit
) {
    // Reutiliza las mismas fórmulas del resto de la app
    val resumen = presupuesto.resumen

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                presupuesto.categoria.uppercase(),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            // De dónde viene el valor: definido aquí o heredado de un mes anterior
            Text(
                if (presupuesto.definidoEn(mes)) {
                    "Definido en este mes"
                } else {
                    "Viene de ${FormatoFecha.mesAnio(presupuesto.desde)}"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Fila("Presupuesto", FormatoMoneda.formatear(resumen.presupuesto))
            Fila("Gastado", FormatoMoneda.formatear(resumen.gastos), color = ColorGasto)
            FilaDisponible(resumen)

            BarraPresupuesto(resumen)

            // Aviso claro cuando el gasto superó lo presupuestado
            if (resumen.excedido) {
                Text(
                    "⚠ Superaste el presupuesto de esta categoría por " +
                        "${FormatoMoneda.formatear(-resumen.disponible)}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = ColorGasto
                )
            }

            HorizontalDivider()

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onEditar) { Text("Editar") }
                TextButton(onClick = onEliminar) {
                    Text("Eliminar", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

/**
 * La línea más importante de la comparación:
 * "Disponible $180.000" en verde, o "Exceso $50.000" en rojo si se pasó.
 */
@Composable
private fun FilaDisponible(resumen: ResumenPresupuesto) {
    Fila(
        etiqueta = if (resumen.excedido) "Exceso" else "Disponible",
        valor = FormatoMoneda.formatear(
            if (resumen.excedido) -resumen.disponible else resumen.disponible
        ),
        color = colorPresupuesto(resumen),
        destacado = true
    )
}

/** Fila con etiqueta a la izquierda y valor a la derecha. */
@Composable
private fun Fila(
    etiqueta: String,
    valor: String,
    color: Color? = null,
    destacado: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            etiqueta,
            style = if (destacado) MaterialTheme.typography.titleMedium
            else MaterialTheme.typography.bodyMedium
        )
        Text(
            valor,
            style = if (destacado) MaterialTheme.typography.titleMedium
            else MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = color ?: MaterialTheme.colorScheme.onSurface
        )
    }
}

/**
 * Diálogo para crear un presupuesto (categoría + valor)
 * o para cambiar el valor de uno existente.
 */
@Composable
private fun DialogoPresupuesto(
    editando: PresupuestoConGasto?,
    mes: YearMonth,
    categorias: List<Categoria>,
    onGuardar: (Categoria?, Long?) -> String?,
    onCancelar: () -> Unit
) {
    var nombreCategoria by remember { mutableStateOf("") }
    var texto by remember { mutableStateOf(editando?.valor?.toString() ?: "") }
    var error by remember { mutableStateOf<String?>(null) }
    val errorActual = error

    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text(if (editando == null) "Nuevo presupuesto" else "Editar presupuesto") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (editando == null) {
                    // Solo se ofrecen las categorías que aún no tienen presupuesto
                    SelectorLista(
                        etiqueta = "Categoría",
                        opciones = categorias.map { it.nombre },
                        seleccionada = nombreCategoria,
                        onSeleccionar = {
                            nombreCategoria = it
                            error = null
                        },
                        textoSinOpciones = "Todas las categorías ya tienen presupuesto",
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Text(
                        editando.categoria,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedTextField(
                    value = texto,
                    onValueChange = {
                        texto = it.filter { caracter -> caracter.isDigit() }.trimStart('0').take(12)
                        error = null
                    },
                    label = { Text("Presupuesto mensual") },
                    prefix = { Text("$") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = errorActual != null,
                    supportingText = {
                        if (errorActual != null) {
                            Text(errorActual)
                        } else if (texto.isNotEmpty()) {
                            Text(FormatoMoneda.formatear(texto.toLong()))
                        }
                    }
                )

                // Deja claro desde cuándo aplica el cambio
                Text(
                    "Se aplicará desde ${FormatoFecha.mesAnio(mes)} en adelante. " +
                        "Los meses anteriores no cambian.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val categoria = categorias.firstOrNull { it.nombre == nombreCategoria }
                error = onGuardar(categoria, texto.toLongOrNull())
            }) { Text("Guardar") }
        },
        dismissButton = {
            TextButton(onClick = onCancelar) { Text("Cancelar") }
        }
    )
}
