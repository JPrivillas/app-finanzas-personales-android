package com.personal.finanzas.ui.screens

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
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.personal.finanzas.ui.components.BarraHorizontal
import com.personal.finanzas.ui.components.GraficoBalances
import com.personal.finanzas.ui.components.SelectorMes
import com.personal.finanzas.ui.theme.ColorGasto
import com.personal.finanzas.ui.theme.ColorIngreso
import com.personal.finanzas.ui.theme.PaletaCategorias
import com.personal.finanzas.util.BalanceMensual
import com.personal.finanzas.util.CategoriaTotal
import com.personal.finanzas.util.FormatoFecha
import com.personal.finanzas.util.FormatoMoneda
import com.personal.finanzas.util.FormatoPorcentaje
import com.personal.finanzas.util.ResumenMes
import com.personal.finanzas.viewmodel.AppViewModelProvider
import com.personal.finanzas.viewmodel.EstadisticasViewModel
import kotlin.math.max

/**
 * Pantalla "Estadísticas": comparación de ingresos contra gastos,
 * reparto por categorías y evolución del balance mes a mes.
 * Todos los gráficos están dibujados con Canvas, sin librerías externas.
 */
@Composable
fun EstadisticasScreen(
    viewModel: EstadisticasViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val mes by viewModel.mes.collectAsStateWithLifecycle()
    val estado by viewModel.estado.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SelectorMes(
            mes = mes,
            titulo = "ESTADÍSTICAS",
            onAnterior = viewModel::mesAnterior,
            onSiguiente = viewModel::mesSiguiente,
            onMesActual = viewModel::irAlMesActual
        )

        estado?.let { datos ->
            TarjetaComparacion(datos.resumen)
            TarjetaCategorias(
                titulo = "Gastos por categoría",
                totales = datos.gastosPorCategoria,
                textoVacio = "No hay gastos este mes."
            )
            TarjetaCategorias(
                titulo = "Ingresos por categoría",
                totales = datos.ingresosPorCategoria,
                textoVacio = "No hay ingresos este mes."
            )
            TarjetaEvolucion(datos.evolucion)
        }

        Spacer(Modifier.height(88.dp))
    }
}

// ---------------------------------------------------------------------------
// Ingresos VS gastos del mes
// ---------------------------------------------------------------------------
@Composable
private fun TarjetaComparacion(resumen: ResumenMes) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Ingresos vs gastos", style = MaterialTheme.typography.titleMedium)

            // Las dos barras se comparan contra el valor más grande de los dos
            val mayor = max(resumen.ingresos, resumen.gastos)
            BarraConEtiqueta("Ingresos", resumen.ingresos, mayor, ColorIngreso)
            BarraConEtiqueta("Gastos", resumen.gastos, mayor, ColorGasto)

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Balance", fontWeight = FontWeight.Bold)
                Text(
                    FormatoMoneda.formatear(resumen.balance),
                    fontWeight = FontWeight.Bold,
                    color = if (resumen.balance >= 0) ColorIngreso else ColorGasto
                )
            }
        }
    }
}

/** Una etiqueta con su valor y, debajo, la barra proporcional. */
@Composable
private fun BarraConEtiqueta(etiqueta: String, valor: Long, mayor: Long, color: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(etiqueta, style = MaterialTheme.typography.bodyMedium)
            Text(
                FormatoMoneda.formatear(valor),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = color
            )
        }
        // Si el mayor es 0 no hay nada que dibujar (fracción 0)
        val fraccion = if (mayor > 0) valor.toFloat() / mayor else 0f
        BarraHorizontal(fraccion = fraccion, color = color)
    }
}

// ---------------------------------------------------------------------------
// Reparto por categorías
// ---------------------------------------------------------------------------
@Composable
private fun TarjetaCategorias(
    titulo: String,
    totales: List<CategoriaTotal>,
    textoVacio: String
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(titulo, style = MaterialTheme.typography.titleMedium)

            if (totales.isEmpty()) {
                Text(textoVacio, style = MaterialTheme.typography.bodyMedium)
            } else {
                val suma = totales.sumOf { it.total }
                totales.forEachIndexed { indice, categoria ->
                    // El color se toma de la paleta; si hay muchas, se repiten
                    val color = PaletaCategorias[indice % PaletaCategorias.size]
                    val porcentaje = if (suma > 0) categoria.total * 100.0 / suma else 0.0

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(categoria.nombre, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "${FormatoMoneda.formatear(categoria.total)}" +
                                    "  ·  ${FormatoPorcentaje.formatear(porcentaje)}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        BarraHorizontal(
                            fraccion = (porcentaje / 100).toFloat(),
                            color = color
                        )
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Evolución del balance
// ---------------------------------------------------------------------------
@Composable
private fun TarjetaEvolucion(meses: List<BalanceMensual>) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Evolución del balance", style = MaterialTheme.typography.titleMedium)
            Text(
                "Barra hacia arriba: te sobró dinero. Hacia abajo: gastaste más de lo que entró.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            GraficoBalances(meses)

            HorizontalDivider()

            // El detalle en texto, por si el gráfico no se ve claro
            meses.forEach { mes ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        FormatoFecha.mesAnio(mes.mes),
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        FormatoMoneda.formatear(mes.balance),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = if (mes.balance >= 0) ColorIngreso else ColorGasto
                    )
                }
            }
        }
    }
}
