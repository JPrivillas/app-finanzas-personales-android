package com.personal.finanzas.ui.navigation

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.personal.finanzas.data.entities.Movimiento
import com.personal.finanzas.data.entities.TipoMovimiento
import com.personal.finanzas.ui.components.BotonAgregar
import com.personal.finanzas.ui.screens.CategoriasScreen
import com.personal.finanzas.ui.screens.CopiasScreen
import com.personal.finanzas.ui.screens.ExportarScreen
import com.personal.finanzas.ui.screens.FormularioMovimientoScreen
import com.personal.finanzas.ui.screens.HistorialScreen
import com.personal.finanzas.ui.screens.ImportarScreen
import com.personal.finanzas.ui.screens.PresupuestoScreen
import com.personal.finanzas.ui.screens.EstadisticasScreen
import com.personal.finanzas.ui.screens.InicioScreen
import com.personal.finanzas.ui.screens.MasScreen
import com.personal.finanzas.ui.screens.MovimientosScreen

/**
 * Estructura principal de la app:
 * - Scaffold: el "esqueleto" con barra inferior, botón flotante y contenido.
 * - NavHost: decide qué pantalla mostrar según la ruta actual.
 */
@Composable
fun AppNavigation() {
    val navController = rememberNavController()

    // Ruta que se está mostrando ahora (para resaltar la pestaña correcta)
    val entradaActual by navController.currentBackStackEntryAsState()
    val rutaActual = entradaActual?.destination?.route

    // La barra inferior y el (+) solo se muestran en las 4 pantallas principales
    val esPantallaPrincipal = Rutas.entries.any { it.ruta == rutaActual }

    Scaffold(
        floatingActionButton = {
            if (esPantallaPrincipal) BotonAgregar(
                onNuevoIngreso = {
                    navController.navigate(RutasSecundarias.nuevoMovimiento(TipoMovimiento.INGRESO))
                },
                onNuevoGasto = {
                    navController.navigate(RutasSecundarias.nuevoMovimiento(TipoMovimiento.GASTO))
                }
            )
        },
        bottomBar = {
            if (esPantallaPrincipal) NavigationBar {
                Rutas.entries.forEach { pestaña ->
                    NavigationBarItem(
                        selected = rutaActual == pestaña.ruta,
                        onClick = {
                            navController.navigate(pestaña.ruta) {
                                // Evita acumular pantallas repetidas al cambiar de pestaña
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(pestaña.icono, contentDescription = pestaña.titulo) },
                        label = { Text(pestaña.titulo) }
                    )
                }
            }
        }
    ) { espacioInterno ->
        NavHost(
            navController = navController,
            startDestination = Rutas.INICIO.ruta,
            // consumeWindowInsets evita que las pantallas con su propia barra superior
            // dejen un espacio doble arriba
            modifier = Modifier
                .padding(espacioInterno)
                .consumeWindowInsets(espacioInterno)
        ) {
            // Pantallas principales (pestañas)
            // Abre un movimiento para editarlo (se usa desde Inicio y desde Movimientos)
            val abrirEdicion: (Movimiento) -> Unit = { movimiento ->
                navController.navigate(
                    RutasSecundarias.editarMovimiento(movimiento.tipo, movimiento.id)
                )
            }

            composable(Rutas.INICIO.ruta) {
                InicioScreen(
                    onEditar = abrirEdicion,
                    onAbrirPresupuesto = { navController.navigate(RutasSecundarias.PRESUPUESTO) }
                )
            }
            composable(Rutas.MOVIMIENTOS.ruta) { MovimientosScreen(onEditar = abrirEdicion) }
            composable(Rutas.ESTADISTICAS.ruta) { EstadisticasScreen() }
            composable(Rutas.MAS.ruta) {
                MasScreen(
                    onAbrirCategorias = { navController.navigate(RutasSecundarias.CATEGORIAS) },
                    onAbrirHistorial = { navController.navigate(RutasSecundarias.HISTORIAL) },
                    onAbrirPresupuesto = { navController.navigate(RutasSecundarias.PRESUPUESTO) },
                    onAbrirExportar = { navController.navigate(RutasSecundarias.EXPORTAR) },
                    onAbrirImportar = { navController.navigate(RutasSecundarias.IMPORTAR) },
                    onAbrirCopias = { navController.navigate(RutasSecundarias.COPIAS) }
                )
            }

            // Pantallas secundarias
            composable(RutasSecundarias.CATEGORIAS) {
                CategoriasScreen(onVolver = { navController.popBackStack() })
            }
            composable(RutasSecundarias.HISTORIAL) {
                HistorialScreen(onVolver = { navController.popBackStack() })
            }
            composable(RutasSecundarias.PRESUPUESTO) {
                PresupuestoScreen(onVolver = { navController.popBackStack() })
            }
            composable(RutasSecundarias.EXPORTAR) {
                ExportarScreen(onVolver = { navController.popBackStack() })
            }
            composable(RutasSecundarias.IMPORTAR) {
                ImportarScreen(onVolver = { navController.popBackStack() })
            }
            composable(RutasSecundarias.COPIAS) {
                CopiasScreen(onVolver = { navController.popBackStack() })
            }
            composable(
                route = RutasSecundarias.FORMULARIO_MOVIMIENTO,
                arguments = listOf(
                    navArgument("tipo") { type = NavType.StringType },
                    navArgument("id") {
                        type = NavType.LongType
                        defaultValue = -1L
                    }
                )
            ) {
                FormularioMovimientoScreen(onVolver = { navController.popBackStack() })
            }
        }
    }
}
