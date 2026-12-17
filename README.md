# 💰 Finanzas Personales: App Android

Aplicación Android nativa para llevar el control de ingresos, gastos y presupuestos personales. Funciona **100 % sin conexión**: no pide el permiso de Internet, así que los datos nunca salen del teléfono.

<table>
  <tr>
    <td align="center"><img src="docs/capturas/inicio.jpg" width="200"><br><b>Inicio</b></td>
    <td align="center"><img src="docs/capturas/movimientos.jpg" width="200"><br><b>Movimientos</b></td>
    <td align="center"><img src="docs/capturas/formulario.jpg" width="200"><br><b>Nuevo gasto</b></td>
    <td align="center"><img src="docs/capturas/estadisticas.jpg" width="200"><br><b>Estadísticas</b></td>
  </tr>
</table>

## Funcionalidades

- **Panel de inicio** con el balance del mes, ingresos y gastos.
- **Registro de movimientos** (ingresos y gastos) con categoría, método de pago, fecha y descripción. Se pueden crear, editar y eliminar.
- **Filtros** por tipo, categoría, método de pago, rango de fechas y rango de valores.
- **Estadísticas** con gráficos de barras por categoría y balance mensual.
- **Presupuestos por categoría**, con una barra de progreso que cambia de color: verde por debajo del 80 %, amarillo entre 80 % y 100 %, y rojo si se supera.
- **Categorías personalizables** para ingresos y gastos.
- **Importación y exportación en CSV**, compatible con Excel (incluye `plantilla_importacion.csv` de ejemplo).
- **Copias de seguridad** manuales en formato JSON, con restauración.

## Tecnologías

| Área | Tecnología |
|---|---|
| Lenguaje | Kotlin |
| Interfaz | Jetpack Compose + Material 3 |
| Arquitectura | MVVM (ViewModel + Repository + StateFlow) |
| Base de datos | Room (SQLite), con migraciones versionadas (v1 → v3) |
| Navegación | Navigation Compose |
| Serialización | kotlinx.serialization (JSON) |
| Pruebas | JUnit 4 (unitarias) y pruebas instrumentadas de migraciones con Room Testing |
| Build | Gradle (Kotlin DSL) con catálogo de versiones |

## Arquitectura

```
app/src/main/java/com/personal/finanzas/
├── data/
│   ├── entities/      # Tablas de Room: Movimiento, Categoria, MetodoPago, Presupuesto
│   ├── dao/           # Consultas SQL (DAO)
│   ├── database/      # Base de datos, convertidores y migraciones
│   └── repository/    # Única fuente de datos para los ViewModels
├── viewmodel/         # Estado y lógica de cada pantalla
├── ui/
│   ├── screens/       # Pantallas en Compose
│   ├── components/    # Componentes reutilizables (gráficos, filtros, selectores…)
│   ├── navigation/    # Rutas y grafo de navegación
│   └── theme/         # Colores, tipografía y tema
└── util/              # Cálculos financieros, formato de moneda y fechas, CSV, copias
```

La interfaz solo habla con los **ViewModels**. Estos piden los datos al **Repository**, que usa los **DAO** de Room. Así cada capa tiene una sola responsabilidad y la lógica de negocio queda separada de la interfaz, lo que permite probarla aparte.

## Pruebas

- **Unitarias** (`app/src/test`): cálculos financieros, balance acumulado, presupuestos, filtros, formato de fechas, lectura y generación de CSV, y copias de seguridad.
- **Instrumentadas** (`app/src/androidTest`): verifican que las migraciones de la base de datos conservan los datos del usuario.

```bash
./gradlew test                  # pruebas unitarias
./gradlew connectedAndroidTest  # pruebas en emulador o dispositivo
```

## Cómo ejecutarlo

1. Clona el repositorio:
   ```bash
   git clone https://github.com/JPrivillas/app-finanzas-personales-android.git
   ```
2. Ábrelo con **Android Studio** (*File → Open*) y espera a que Gradle sincronice.
3. Ejecuta la app en un emulador o en un teléfono con **Android 8.0 (API 26)** o superior.

## Lo que aprendí

- Diseñar una app con arquitectura MVVM y flujo de datos reactivo con `Flow` / `StateFlow`.
- Modelar una base de datos relacional con Room y escribir **migraciones** que no pierdan datos.
- Construir interfaces declarativas con Jetpack Compose.
- Escribir pruebas unitarias para la lógica de negocio.
- Pensar en la privacidad desde el diseño (sin Internet, sin respaldo automático en la nube).

## Autor

**Juan Pablo Rivillas Londoño**, estudiante de Ingeniería de Sistemas.
