package com.personal.finanzas.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.personal.finanzas.util.FiltroMovimientos
import com.personal.finanzas.util.FormatoFecha
import java.time.LocalDate

// Texto que se usa en las listas para decir "sin filtrar por este campo"
private const val TODAS = "Todas"
private const val TODOS = "Todos"

/**
 * Hoja que sube desde abajo con los filtros: fechas, categoría, método y valores.
 *
 * Los cambios se guardan en un "borrador" y solo se aplican al pulsar "Aplicar",
 * así puedes cambiar varios filtros sin que la lista salte en cada toque.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HojaFiltros(
    filtroActual: FiltroMovimientos,
    categorias: List<String>,
    metodos: List<String>,
    onAplicar: (FiltroMovimientos) -> Unit,
    onLimpiar: () -> Unit,
    onCerrar: () -> Unit
) {
    val estadoHoja = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // Copia editable de los filtros
    var borrador by remember { mutableStateOf(filtroActual) }

    // Cuál calendario está abierto: "desde", "hasta" o ninguno
    var calendarioAbierto by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onCerrar, sheetState = estadoHoja) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Filtros", style = MaterialTheme.typography.titleLarge)

            // ---------- Fechas ----------
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CampoFecha(
                    etiqueta = "Desde",
                    fecha = borrador.desde,
                    onAbrir = { calendarioAbierto = "desde" },
                    onLimpiar = { borrador = borrador.copy(desde = null) },
                    modifier = Modifier.weight(1f)
                )
                CampoFecha(
                    etiqueta = "Hasta",
                    fecha = borrador.hasta,
                    onAbrir = { calendarioAbierto = "hasta" },
                    onLimpiar = { borrador = borrador.copy(hasta = null) },
                    modifier = Modifier.weight(1f)
                )
            }

            // ---------- Categoría ----------
            SelectorLista(
                etiqueta = "Categoría",
                opciones = listOf(TODAS) + categorias,
                seleccionada = borrador.categoria ?: TODAS,
                onSeleccionar = { elegida ->
                    borrador = borrador.copy(categoria = if (elegida == TODAS) null else elegida)
                },
                modifier = Modifier.fillMaxWidth()
            )

            // ---------- Método ----------
            SelectorLista(
                etiqueta = "Método",
                opciones = listOf(TODOS) + metodos,
                seleccionada = borrador.metodoPago ?: TODOS,
                onSeleccionar = { elegido ->
                    borrador = borrador.copy(metodoPago = if (elegido == TODOS) null else elegido)
                },
                modifier = Modifier.fillMaxWidth()
            )

            // ---------- Valores ----------
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CampoValor(
                    etiqueta = "Valor mínimo",
                    valor = borrador.valorMinimo,
                    onCambiar = { borrador = borrador.copy(valorMinimo = it) },
                    modifier = Modifier.weight(1f)
                )
                CampoValor(
                    etiqueta = "Valor máximo",
                    valor = borrador.valorMaximo,
                    onCambiar = { borrador = borrador.copy(valorMaximo = it) },
                    modifier = Modifier.weight(1f)
                )
            }

            // ---------- Botones ----------
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        borrador = FiltroMovimientos()
                        onLimpiar()
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("Limpiar") }

                Button(
                    onClick = { onAplicar(borrador) },
                    modifier = Modifier.weight(1f)
                ) { Text("Aplicar") }
            }
        }
    }

    // ---------- Calendario ----------
    val cual = calendarioAbierto
    if (cual != null) {
        val fechaInicial = if (cual == "desde") borrador.desde else borrador.hasta
        val estadoCalendario = rememberDatePickerState(
            initialSelectedDateMillis = FormatoFecha.aMilisegundos(fechaInicial ?: LocalDate.now())
        )
        DatePickerDialog(
            onDismissRequest = { calendarioAbierto = null },
            confirmButton = {
                TextButton(onClick = {
                    estadoCalendario.selectedDateMillis?.let { milis ->
                        val fecha = FormatoFecha.desdeMilisegundos(milis)
                        borrador = if (cual == "desde") {
                            borrador.copy(desde = fecha)
                        } else {
                            borrador.copy(hasta = fecha)
                        }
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

/** Campo de valor: solo acepta dígitos. Vacío = sin límite. */
@Composable
private fun CampoValor(
    etiqueta: String,
    valor: Long?,
    onCambiar: (Long?) -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = valor?.toString() ?: "",
        onValueChange = { texto ->
            val digitos = texto.filter { it.isDigit() }.trimStart('0').take(12)
            onCambiar(digitos.toLongOrNull())
        },
        label = { Text(etiqueta) },
        prefix = { Text("$") },
        placeholder = { Text("Sin límite") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier
    )
}
