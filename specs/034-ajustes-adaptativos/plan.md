# Plan — Spec 034 (Estructura adaptativa de Ajustes)

## Archivos y responsabilidades

| Archivo | Responsabilidad | RF |
|---|---|---|
| `app/src/main/java/com/termux/terminal/compose/settings/SettingsCatalog.kt` (nuevo) | Definiciones puras de secciones, categorías y entradas buscables; normalización y filtrado. Sin Compose ni Android. | RF-5, RNF-1 |
| `app/src/main/java/com/termux/terminal/compose/settings/SettingsComponents.kt` (nuevo) | Componentes visuales reutilizables del patrón: `groupedCardShape`, cabecera de sección, buscador, tarjeta de categoría y fila de resultado. Espejo adaptado de `~/ui-polish-md3`; nombres y estilos propios. | RF-1, RF-3, RF-4, RF-5 |
| `app/src/main/java/com/termux/terminal/compose/settings/SettingsScreen.kt` | Deja de ser la lista larga: pasa a ser el esqueleto (root responsive, overview, detalle móvil, dos paneles, dispatcher de contenido). El contenido actual se conserva en `GeneralSettingsContent` hasta la spec 035. | RF-1 a RF-9 |
| `app/src/main/java/com/termux/terminal/compose/settings/{AboutScreen,LicensesScreen,X11SettingsScreen}.kt` | Parámetro `embedded` para reutilizar su contenido dentro del esqueleto sin `Scaffold`/`TopAppBar` ni `BackHandler` propios. Por defecto `false`: su comportamiento actual no cambia. | RF-8 |
| `app/src/main/java/com/termux/app/activities/SettingsComposeActivity.kt` | Elimina el enum de destinos: la Activity solo aporta `onNavigateUp` y el lance del picker de fuentes. | RF-8 |
| `app/src/main/res/values{,es-rVE,pt-rBR}/strings.xml` | Títulos, subtítulos, buscador, mensaje vacío y etiqueta transitoria «Ajustes generales». | RNF-3 |
| `app/src/test/java/com/termux/terminal/compose/settings/SettingsCatalogTest.kt` (nuevo) | Tests JUnit del filtrado puro. | RNF-1 |

## Funciones puras y algoritmo

```kotlin
// SettingsCatalog.kt
fun normalize(query: String): String = query.trim().lowercase()

fun <T> filterByText(
    items: List<T>,
    query: String,
    text: (T) -> String
): List<T> {
    val q = normalize(query)
    if (q.isEmpty()) return emptyList()
    return items.filter { text(it).contains(q) }
}
```

Los textos de búsqueda se construyen en la UI concatenando los valores ya
resueltos desde `strings.xml` (título, subtítulo y palabras clave). Así la
función pura no conoce Android y el test usa cadenas normales.

```
// selección del modo (en la composición, no en la capa pura)
ancho = BoxWithConstraints.maxWidth
modo = si ancho < 600.dp -> MOVIL
       si ancho < 840.dp -> TABLET
       si no            -> PC

// navegación móvil
destino = si licenciasVisibles -> LICENCIAS
          si seleccionada != null -> DETALLE
          si no -> OVERVIEW

atrás: si licenciasVisibles -> volver a ACERCA_DE
       si no si seleccionada != null -> seleccionada = null
       si no -> onNavigateUp()
```

## Interfaz (forma de uso)

```kotlin
SettingsScreen(
    viewModel = mViewModel,
    x11ViewModel = mX11ViewModel,
    onNavigateUp = { finish() },
    onImportFont = { mFontPickerLauncher.launch(TerminalFontImporter.PICKER_MIME_TYPES) }
)
```

```kotlin
AboutScreen(onBack = onBack, onNavigateToLicenses = ..., embedded = true)
X11SettingsScreen(viewModel = mX11ViewModel, onNavigateUp = onBack, embedded = true)
```

## Enmienda 2026-11-27 (detalles con LazyColumn)

El detalle móvil, el panel de detalle tablet/PC y la pantalla X11 usan
`LazyColumn(contentPadding = ...)` con un único `item { contenido }`, como
`~/ui-polish-md3`; ya no usan `Column(verticalScroll)`. Acerca de y Licencias
ya eran `LazyColumn`. Las pantallas embebidas siguen fuera del scroll del shell.

## Decisiones justificadas

1. **`BoxWithConstraints` en vez de `WindowSizeClass`/`NavigationSuiteScaffold`.**
   El catálogo no tiene `material3-adaptive` y la constitución (regla 1) exige
   justificar cada dependencia nueva. El patrón de referencia usa exactamente
   este mecanismo y cubre los tres anchos pedidos.
2. **`SettingsComponents.kt` separado de `SettingsWidgets.kt`.** El usuario lo
   pidió expresamente: los componentes del nuevo patrón (tarjetas agrupadas,
   buscador, cabecera, filas de categoría/resultado) viven en su propio archivo;
   `SettingsWidgets.kt` sigue sirviendo a los tiles de contenido que hereda la
   spec 035.
3. **Categoría transitoria «Ajustes generales».** Permite que la spec 034 sea
   navegable y verificable por sí sola; la 035 la sustituye por las seis
   pantallas dedicadas. Alternativa descartada: mostrar la misma lista larga en
   las seis categorías (confunde la verificación y duplica contenido).
4. **`rememberSaveable` para selección, búsqueda y Licencias.** Sobrevive a la
   rotación sin ampliar el `SettingsViewModel` (RNF-4). Alternativa
   descartada: estado en la Activity, que acoplaría la navegación al host.
5. **Parámetro `embedded` en lugar de extraer todo el contenido.** Es el cambio
   mínimo en tres pantallas ya existentes; mantiene su API pública por defecto
   y evita mover cientos de líneas en esta spec.

## Estrategia de tests

- `SettingsCatalogTest`: búsqueda vacía devuelve nada; coincidencia por título,
  por subtítulo y por palabra clave; insensibilidad a mayúsculas y espacios;
  combinación de varias entradas; sin coincidencias. Rojo antes del código.
- `./gradlew test` y `./gradlew :filemanager:test` en verde al cerrar cada
  tarea; `./gradlew assembleDebug` al final.
- Verificación en dispositivo: tres anchos (móvil real, tablet/emulador y
  ventana ancha), búsqueda, rotación, X11, Acerca de y Licencias.

## Trazabilidad RF → tarea

| RF | Tareas |
|---|---|
| RF-1, RF-3, RF-4 | T3, T4 |
| RF-2, RF-9 | T4 |
| RF-5 | T1, T2, T3 |
| RF-6 | T4 |
| RF-7 | T4, T7 |
| RF-8 | T5, T6 |
| RNF-1 | T1 |
| RNF-3 | T2, T7 |
| RNF-5 | T8 |
