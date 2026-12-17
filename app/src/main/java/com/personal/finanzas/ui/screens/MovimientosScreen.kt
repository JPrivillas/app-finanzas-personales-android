package com.personal.finanzas.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.personal.finanzas.data.entities.Movimiento
import com.personal.finanzas.data.entities.TipoMovimiento
import com.personal.finanzas.ui.components.FilaMovimiento
import com.personal.finanzas.ui.components.HojaFiltros
import com.personal.finanzas.ui.theme.ColorGasto
import com.personal.finanzas.ui.theme.ColorIngreso
import com.personal.finanzas.util.FormatoMoneda
import com.personal.finanzas.viewmodel.AppViewModelProvider
import com.personal.finanzas.viewmodel.MovimientosViewModel

/**
 * Pantalla "Movimientos": todos los ingresos y gastos agrupados por mes,
 * con búsqueda por descripción y filtros.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MovimientosScreen(
    onEditar: (Movimiento) -> Unit,
    viewModel: MovimientosViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val resultado by viewModel.resultado.collectAsStateWithLifecycle()
    val filtro by viewModel.filtro.collectAsStateWithLifecycle()
    val categorias by viewModel.nombresCategorias.collectAsStateWithLifecycle()
    val metodos by viewModel.nombresMetodos.collectAsStateWithLifecycle()

    var mostrarFiltros by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {

        CenterAlignedTopAppBar(title = { Text("Movimientos") })

        // ---------- Buscador + botón de filtros ----------
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = filtro.texto,
                onValueChange = viewModel::cambiarTexto,
                label = { Text("Buscar en la descripción") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon = {
                    if (filtro.texto.isNotEmpty()) {
                        IconButton(onClick = { viewModel.cambiarTexto("") }) {
                            Icon(Icons.Filled.Close, contentDescription = "Borrar búsqueda")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )

            // El embudo muestra un globito con la cantidad de filtros activos
            BadgedBox(
                badge = {
                    if (filtro.cantidadActivos > 0) Badge { Text("${filtro.cantidadActivos}") }
                }
            ) {
                IconButton(onClick = { mostrarFiltros = true }) {
                    Icon(Icons.Filled.FilterList, contentDescription = "Filtros")
                }
            }
        }

        // ---------- Chips: Todos / Ingresos / Gastos ----------
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ChipTipo("Todos", filtro.tipo == null) { viewModel.cambiarTipo(null) }
            ChipTipo("Ingresos", filtro.tipo == TipoMovimiento.INGRESO) {
                viewModel.cambiarTipo(TipoMovimiento.INGRESO)
            }
            ChipTipo("Gastos", filtro.tipo == TipoMovimiento.GASTO) {
                viewModel.cambiarTipo(TipoMovimiento.GASTO)
            }
            if (filtro.hayFiltros) {
                TextButton(onClick = viewModel::limpiarFiltros) { Text("Limpiar filtros") }
            }
        }

        val datos = resultado
        when {
            datos == null -> Unit // Cargando

            datos.cantidad == 0 -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    if (filtro.hayFiltros) {
                        "Ningún movimiento coincide con la búsqueda o los filtros."
                    } else {
                        "Aún no hay movimientos.\nToca + para registrar el primero."
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center
                )
            }

            else -> {
                // Resumen de lo que se está viendo
                ResumenResultado(
                    cantidad = datos.cantidad,
                    ingresos = datos.totalIngresos,
                    gastos = datos.totalGastos
                )
                LazyColumn(
                    // Espacio al final para que el botón + no tape el último movimiento
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) {
                    datos.grupos.forEach { grupo ->
                        item(key = "mes_${grupo.titulo}") {
                            Text(
                                text = grupo.titulo.uppercase(),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, top = 16.dp, bottom = 4.dp)
                            )
                        }
                        items(grupo.movimientos, key = { it.id }) { movimiento ->
                            FilaMovimiento(
                                movimiento = movimiento,
                                onClick = { onEditar(movimiento) }
                            )
                            HorizontalDivider()
                        }
                    }
                }
            }
        }
    }

    // ---------- Hoja de filtros ----------
    if (mostrarFiltros) {
        HojaFiltros(
            filtroActual = filtro,
            categorias = categorias,
            metodos = metodos,
            onAplicar = { nuevo ->
                viewModel.aplicarFiltro(nuevo)
                mostrarFiltros = false
            },
            onLimpiar = {
                viewModel.limpiarFiltros()
                mostrarFiltros = false
            },
            onCerrar = { mostrarFiltros = false }
        )
    }
}

/** Chip de tipo: Todos / Ingresos / Gastos. */
@Composable
private fun ChipTipo(texto: String, seleccionado: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = seleccionado,
        onClick = onClick,
        label = { Text(texto) }
    )
}

/** Línea con el total de lo que se está viendo: "5 movimientos · +$X · -$Y". */
@Composable
private fun ResumenResultado(cantidad: Int, ingresos: Long, gastos: Long) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            "$cantidad ${if (cantidad == 1) "movimiento" else "movimientos"}",
            style = MaterialTheme.typography.bodySmall
        )
        if (ingresos > 0) {
            Text(
                "+${FormatoMoneda.formatear(ingresos)}",
                style = MaterialTheme.typography.bodySmall,
                color = ColorIngreso,
                fontWeight = FontWeight.Bold
            )
        }
        if (gastos > 0) {
            Text(
                "-${FormatoMoneda.formatear(gastos)}",
                style = MaterialTheme.typography.bodySmall,
                color = ColorGasto,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
