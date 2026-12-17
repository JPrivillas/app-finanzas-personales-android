package com.personal.finanzas.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.personal.finanzas.ui.theme.ColorGasto
import com.personal.finanzas.ui.theme.ColorIngreso
import com.personal.finanzas.util.BalanceMensual
import com.personal.finanzas.util.FormatoFecha
import com.personal.finanzas.util.FormatoMoneda
import com.personal.finanzas.util.FormatoPorcentaje
import com.personal.finanzas.viewmodel.AppViewModelProvider
import com.personal.finanzas.viewmodel.HistorialEstado
import com.personal.finanzas.viewmodel.HistorialViewModel

/**
 * Pantalla "Historial mensual": todos los meses con movimientos,
 * con sus ingresos, gastos y balance. Del más reciente al más antiguo.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistorialScreen(
    onVolver: () -> Unit,
    viewModel: HistorialViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Historial mensual") },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                }
            )
        }
    ) { espacioInterno ->
        val datos = estado
        when {
            datos == null -> Unit // Cargando

            datos.meses.isEmpty() -> Box(
                modifier = Modifier
                    .padding(espacioInterno)
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "Aún no hay meses registrados.\nRegistra movimientos para ver tu historial.",
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center
                )
            }

            else -> LazyColumn(
                modifier = Modifier.padding(espacioInterno),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item { TarjetaResumenTotal(datos) }

                items(datos.meses, key = { it.mes.toString() }) { mes ->
                    FilaMes(mes)
                }
            }
        }
    }
}

/** Tarjeta con los totales de TODOS los meses juntos. */
@Composable
private fun TarjetaResumenTotal(datos: HistorialEstado) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Todos los meses", style = MaterialTheme.typography.titleMedium)
            FilaTotal("Meses registrados", "${datos.meses.size}")
            FilaTotal(
                "Total ingresos",
                FormatoMoneda.formatear(datos.totalIngresos),
                ColorIngreso
            )
            FilaTotal("Total gastos", FormatoMoneda.formatear(datos.totalGastos), ColorGasto)
            HorizontalDivider()
            FilaTotal(
                "Balance acumulado",
                FormatoMoneda.formatear(datos.balanceTotal),
                if (datos.balanceTotal >= 0) ColorIngreso else ColorGasto,
                destacado = true
            )
            FilaTotal(
                "Promedio por mes",
                FormatoMoneda.formatear(datos.promedioBalance),
                if (datos.promedioBalance >= 0) ColorIngreso else ColorGasto
            )
        }
    }
}

@Composable
private fun FilaTotal(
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
            style = if (destacado) MaterialTheme.typography.titleSmall
            else MaterialTheme.typography.bodyMedium
        )
        Text(
            valor,
            style = if (destacado) MaterialTheme.typography.titleSmall
            else MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = color ?: MaterialTheme.colorScheme.onSurface
        )
    }
}

/**
 * Un mes del historial:
 *
 *   SEPTIEMBRE 2026                       $850.000
 *   +$3.000.000   -$2.150.000   ·   71,7% gastado
 */
@Composable
private fun FilaMes(mes: BalanceMensual) {
    val colorBalance = if (mes.balance >= 0) ColorIngreso else ColorGasto

    // (gastos / ingresos) × 100. Sin ingresos no se puede calcular.
    val porcentajeGastado =
        if (mes.ingresos > 0) mes.gastos * 100.0 / mes.ingresos else null

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    FormatoFecha.mesAnio(mes.mes).uppercase(),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    FormatoMoneda.formatear(mes.balance),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = colorBalance
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "+${FormatoMoneda.formatear(mes.ingresos)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = ColorIngreso
                )
                Text(
                    "-${FormatoMoneda.formatear(mes.gastos)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = ColorGasto
                )
                if (porcentajeGastado != null) {
                    Text(
                        "· ${FormatoPorcentaje.formatear(porcentajeGastado)} gastado",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
