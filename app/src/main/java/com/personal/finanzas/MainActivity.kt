package com.personal.finanzas

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.personal.finanzas.ui.navigation.AppNavigation
import com.personal.finanzas.ui.theme.FinanzasTheme

/**
 * Única Activity de la app. Todo lo que se ve en pantalla lo dibuja Compose:
 * aquí solo se aplica el tema y se carga la navegación principal.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge() // La app ocupa toda la pantalla (bajo la barra de estado)
        setContent {
            FinanzasTheme {
                AppNavigation()
            }
        }
    }
}
