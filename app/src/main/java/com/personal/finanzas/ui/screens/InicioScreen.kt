package com.personal.finanzas.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.personal.finanzas.data.entities.Movimiento
import com.personal.finanzas.data.dao.PresupuestoConGasto
import com.personal.finanzas.ui.components.BarraHorizontal
import com.personal.finanzas.ui.components.BarraPresupuesto
import com.personal.finanzas.ui.components.FilaMovimiento
import com.personal.finanzas.ui.components.SelectorMes
import com.personal.finanzas.ui.components.colorPresupuesto
import com.personal.finanzas.ui.theme.ColorGasto
import com.personal.finanzas.ui.theme.ColorIngreso
import com.personal.finanzas.ui.theme.ColorNeutro
import com.personal.finanzas.util.BalanceAcumulado
import com.personal.finanzas.util.CategoriaTotal
import com.personal.finanzas.util.EstadoBalance
import com.personal.finanzas.util.FormatoFecha
import com.personal.finanzas.util.FormatoMoneda
import com.personal.finanzas.util.FormatoPorcentaje
import com.personal.finanzas.util.ResumenMes
import com.personal.finanzas.util.resumen
import com.personal.finanzas.viewmodel.AppViewModelProvider
import com.personal.finanzas.viewmodel.DashboardViewModel
import com.personal.finanzas.viewmodel.ResumenPresupuestoMes
import java.time.YearMonth

/**
 * Pantalla "Inicio" (Dashboard): resumen financiero del mes.
 * Lo más importante: INGRESOS − GASTOS = BALANCE.
 */
@Composable
fun InicioScreen(
    onEditar: (Movimiento) -> Unit,
    onAbrirPresupuesto: () -> Unit,
    viewModel: DashboardViewModel = viewModel(factory = AppViewModelProvider.Factory)
) {
    val mes by viewModel.mes.collectAsStateWithLifecycle()
    val resumen by viewModel.resumen.collectAsStateWithLifecycle()
    val presupuesto by viewModel.presupuesto.collectAsStateWithLifecycle()
    val acumulado by viewModel.acumulado.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SelectorMes(
            mes = mes,
            titulo = "FINANZAS",
            onAnterior = viewModel::mesAnterior,
            onSiguiente = viewModel::mesSiguiente,
            onMesActual = viewModel::irAlMesActual
        )

        // Mientras carga, resumen es null y no se muestra nada más
        resumen?.let {
            ContenidoDashboard(it, acumulado, mes, presupuesto, onEditar, onAbrirPresupuesto)
        }

        // Espacio final para que el botón + no tape el contenido
        Spacer(Modifier.height(88.dp))
    }
}

/** Todas las tarjetas del Dashboard, una debajo de otra. */
@Composable
private fun ColumnScope.ContenidoDashboard(
    r: ResumenMes,
    acumulado: BalanceAcumulado?,
    mes: YearMonth,
    presupuesto: ResumenPresupuestoMes?,
    onEditar: (Movimiento) -> Unit,
    onAbrirPresupuesto: () -> Unit
) {
    // 💰 Ingresos y 💸 Gastos, lado a lado
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        TarjetaTotal("💰 Ingresos", r.ingresos, ColorIngreso, Modifier.weight(1f))
        TarjetaTotal("💸 Gastos", r.gastos, ColorGasto, Modifier.weight(1f))
    }

    TarjetaBalance(r)
    // Balance acumulado: mientras carga es null y la tarjeta no aparece
    acumulado?.let { TarjetaBalanceAcumulado(it, mes) }
    TarjetaPorcentaje(r)
    // Solo aparece si definiste un presupuesto para este mes
    presupuesto?.let { TarjetaPresupuesto(it, onAbrirPresupuesto) }
    TarjetaCategorias(r.mayorGasto, r.mayorIngreso)
    TarjetaUltimos("Últimos ingresos", r.ultimosIngresos, "No hay ingresos este mes.", onEditar)
    TarjetaUltimos("Últimos gastos", r.ultimosGastos, "No hay gastos este mes.", onEditar)
}

// ---------------------------------------------------------------------------
// Tarjeta pequeña con un total (ingresos o gastos)
// ---------------------------------------------------------------------------
@Composable
private fun TarjetaTotal(titulo: String, valor: Long, color: Color, modifier: Modifier = Modifier) {
    Card(modifier = modifier) {
        Column(Modifier.padding(16.dp)) {
            Text(titulo, style = MaterialTheme.typography.labelLarge)
            Text(
                FormatoMoneda.formatear(valor),
                style = MaterialTheme.typography.titleMedium, // Tamaño que cabe aun con valores grandes
                fontWeight = FontWeight.Bold,
                color = color
            )
        }
    }
}

// ---------------------------------------------------------------------------
// 🧮 BALANCE: la tarjeta más importante
// ---------------------------------------------------------------------------
@Composable
private fun TarjetaBalance(r: ResumenMes) {
    // Color y semáforo según el resultado del mes
    val (color, semaforo) = when (r.estado) {
        EstadoBalance.POSITIVO -> ColorIngreso to "🟢"
        EstadoBalance.IGUAL -> ColorNeutro to "🟡"
        EstadoBalance.NEGATIVO -> ColorGasto to "🔴"
        EstadoBalance.SIN_DATOS -> MaterialTheme.colorScheme.onSurfaceVariant to "⚪"
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.12f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text("🧮 BALANCE DEL MES", style = MaterialTheme.typography.labelLarge)
            Text(
                FormatoMoneda.formatear(r.balance),
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                color = color
            )
            // La fórmula con los números reales del mes
            Text(
                "${FormatoMoneda.formatear(r.ingresos)} − ${FormatoMoneda.formatear(r.gastos)}" +
                    " = ${FormatoMoneda.formatear(r.balance)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(4.dp))
            Text("$semaforo ${r.estado.mensaje}", style = MaterialTheme.typography.bodyLarge)
            if (r.balance > 0) {
                Text(
                    "Tu balance disponible este mes es de ${FormatoMoneda.formatear(r.balance)}.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 📈 BALANCE ACUMULADO: todo lo registrado hasta el final del mes que se ve
// ---------------------------------------------------------------------------
@Composable
private fun TarjetaBalanceAcumulado(acumulado: BalanceAcumulado, mes: YearMonth) {
    val color = if (acumulado.balance >= 0) ColorIngreso else ColorGasto

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text("📈 BALANCE ACUMULADO", style = MaterialTheme.typography.labelLarge)

            if (!acumulado.hayDatos) {
                Text(
                    "Todavía no hay movimientos registrados hasta este mes.",
                    style = MaterialTheme.typography.bodyMedium
                )
                return@Column
            }

            Text(
                FormatoMoneda.formatear(acumulado.balance),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = color
            )
            Spacer(Modifier.height(4.dp))
            FilaAcumulada("Ingresos acumulados", acumulado.ingresos, ColorIngreso)
            FilaAcumulada("Gastos acumulados", acumulado.gastos, ColorGasto)
            Spacer(Modifier.height(4.dp))
            Text(
                "Desde el primer movimiento hasta ${FormatoFecha.mesAnio(mes).lowercase()}.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Una línea del balance acumulado: etiqueta a la izquierda y valor a la derecha. */
@Composable
private fun FilaAcumulada(etiqueta: String, valor: Long, color: Color) {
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
}

// ---------------------------------------------------------------------------
// 📊 Porcentaje gastado, con barra de progreso
// ---------------------------------------------------------------------------
@Composable
private fun TarjetaPorcentaje(r: ResumenMes) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("📊 Gastado", style = MaterialTheme.typography.titleMedium)

            val gastado = r.porcentajeGastado
            if (gastado == null) {
                // Sin ingresos no se puede calcular el porcentaje (no se divide entre cero)
                Text(
                    if (r.gastos > 0) "Registraste gastos, pero no ingresos este mes."
                    else "Registra ingresos para ver qué porcentaje gastaste.",
                    style = MaterialTheme.typography.bodyMedium
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "${FormatoPorcentaje.formatear(gastado)} gastado",
                        fontWeight = FontWeight.Bold
                    )
                    Text("${FormatoPorcentaje.formatear(r.porcentajeRestante ?: 0.0)} restante")
                }
                // Verde: menos del 80 %. Amarillo: entre 80 % y 100 %. Rojo: más del 100 %.
                val colorBarra = when {
                    gastado > 100 -> ColorGasto
                    gastado >= 80 -> ColorNeutro
                    else -> ColorIngreso
                }
                LinearProgressIndicator(
                    progress = { (gastado / 100).toFloat().coerceIn(0f, 1f) },
                    color = colorBarra,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Presupuesto del mes (solo si existe). Al tocarla se abre la pantalla completa.
// ---------------------------------------------------------------------------
@Composable
private fun TarjetaPresupuesto(resumen: ResumenPresupuestoMes, onAbrir: () -> Unit) {
    val total = resumen.total

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onAbrir)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("🎯 PRESUPUESTO DEL MES", style = MaterialTheme.typography.labelLarge)

            // ---- Total: disponible (o exceso) y barra ----
            Text(
                if (total.excedido) {
                    "Te pasaste por ${FormatoMoneda.formatear(-total.disponible)}"
                } else {
                    "Disponible ${FormatoMoneda.formatear(total.disponible)}"
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = colorPresupuesto(total)
            )
            BarraPresupuesto(total)

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

            // ---- Detalle: a qué categoría pertenece cada presupuesto ----
            resumen.categorias.forEach { categoria ->
                FilaPresupuestoCategoria(categoria)
            }

            Text(
                "Ver presupuestos",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

/**
 * Una categoría dentro del resumen del Dashboard:
 *
 *   Alimentación              $320.000 de $500.000   64%
 *   ████████████░░░░░░
 */
@Composable
private fun FilaPresupuestoCategoria(presupuesto: PresupuestoConGasto) {
    val resumen = presupuesto.resumen
    val porcentaje = resumen.porcentajeUsado ?: 0.0
    val color = colorPresupuesto(resumen)

    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                presupuesto.categoria,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                "${FormatoMoneda.formatear(resumen.gastos)} de " +
                    "${FormatoMoneda.formatear(resumen.presupuesto)}  ·  " +
                    FormatoPorcentaje.formatear(porcentaje),
                style = MaterialTheme.typography.bodySmall,
                color = color
            )
        }
        BarraHorizontal(
            fraccion = (porcentaje / 100).toFloat(),
            color = color,
            altura = 6.dp
        )
    }
}

// ---------------------------------------------------------------------------
// Categorías con mayor gasto y mayor ingreso
// ---------------------------------------------------------------------------
@Composable
private fun TarjetaCategorias(mayorGasto: CategoriaTotal?, mayorIngreso: CategoriaTotal?) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Categorías destacadas", style = MaterialTheme.typography.titleMedium)
            FilaCategoria("Mayor gasto", mayorGasto, ColorGasto)
            FilaCategoria("Mayor ingreso", mayorIngreso, ColorIngreso)
        }
    }
}

@Composable
private fun FilaCategoria(etiqueta: String, categoria: CategoriaTotal?, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(etiqueta, style = MaterialTheme.typography.bodySmall)
            Text(categoria?.nombre ?: "—", fontWeight = FontWeight.Bold)
        }
        if (categoria != null) {
            Text(
                FormatoMoneda.formatear(categoria.total),
                color = color,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.CenterVertically)
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Últimos ingresos / últimos gastos (máximo 3). Al tocarlos se pueden editar.
// ---------------------------------------------------------------------------
@Composable
private fun TarjetaUltimos(
    titulo: String,
    movimientos: List<Movimiento>,
    textoVacio: String,
    onEditar: (Movimiento) -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Text(
            titulo,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 4.dp)
        )
        if (movimientos.isEmpty()) {
            Text(
                textoVacio,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
            )
        } else {
            movimientos.forEachIndexed { indice, movimiento ->
                if (indice > 0) HorizontalDivider()
                FilaMovimiento(movimiento = movimiento, onClick = { onEditar(movimiento) })
            }
        }
    }
}
