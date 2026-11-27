# Plan — Spec 037 (Temas MD3 y paletas)

## Archivos y responsabilidades

| Archivo | Responsabilidad | RF |
|---|---|---|
| `app/.../settings/ThemeCatalog.kt` (nuevo) | Catálogo puro: id, colores M3, paleta terminal de 16 colores, `paletteFor(themeId, customScheme)` y fallback. | RF-1, RF-4, RF-6, RF-8, RNF-1 |
| `app/src/test/.../ThemeCatalogTest.kt` (nuevo) | Tests del catálogo: 16 colores, ids únicos, AMOLED negro, prioridad de la paleta personalizada y fallback. | RNF-1 |
| `termux-shared/.../TermuxPreferenceConstants.java` | Nueva clave `app_theme_id` con default `md3_expressive`, sin tocar las existentes. | RF-7, RNF-4 |
| `termux-shared/.../TermuxAppSharedPreferences.java` | Accessor `getAppTheme()` / `setAppTheme(String)`. | RF-7 |
| `TermuxExpressiveTheme.kt` | Parámetro `themeId`; MD3 Expressive conserva la rama dinámica; los demás construyen un `ColorScheme` M3 con los tokens del catálogo. | RF-1 a RF-4 |
| `SettingsUiState.kt` / `SettingsViewModel.kt` | `themeId` en el estado, lectura de preferencias y setter. | RF-1, RF-7 |
| `AppearanceSettingsScreen.kt` | `SettingsChoiceRow` con los diez temas y, opcionalmente, puntos de paleta. | RF-1, RF-2 |
| `TermuxComposeActivity.kt` | Lee el tema, lo pasa al theme wrapper y calcula la paleta del terminal con prioridad de `colors.properties`. | RF-2, RF-5, RF-8 |
| `SettingsComposeActivity.kt` | El tema del `SettingsViewModel` gobierna el wrapper para ver el cambio al instante. | RF-2 |
| `res/values*/strings.xml` | Nombres de temas y etiqueta del selector en los tres idiomas. | RNF-3 |

## Algoritmo puro

```kotlin
fun paletteFor(themeId: String, customScheme: IntArray?): IntArray? =
    if (customScheme != null && customScheme.size > COLOR_INDEX_CURSOR) customScheme
    else catalog.firstOrNull { it.id == themeId }?.terminalScheme   // null para MD3/Light
```

`terminalScheme == null` significa «derivar del tema M3», que es el
comportamiento actual. Ninguna función pura toca `Context` ni escribe archivos.

## Decisiones justificadas

1. **Paletas como datos en código, no archivos generados.** Evita escribir
   `~/.termux/colors.properties` (regla 5) y permite tests sin Android.
   Alternativa descartada: plantillas de archivos por tema.
2. **`colors.properties` gana solo en el terminal.** El usuario quiere elegir
   tema para la UI sin perder su paleta personalizada. Alternativa descartada:
   que el tema sobrescriba el archivo.
3. **Un `ColorScheme` por tema con `MaterialExpressiveTheme`.** No se añade
   dependencia; se reutiliza el wrapper actual. Alternativa descartada: crear
   un theme Compose distinto por tema.
4. **Clave nueva `app_theme_id` en `TermuxPreferenceConstants.TERMUX_APP`.**
   El historial de este repo exige evitar reescrituras de serializadores con
   claves existentes.

## Estrategia de tests

- `ThemeCatalogTest` en rojo → verde.
- `./gradlew test`, `:filemanager:test`, `assembleDebug` y grep de literales.
- Verificación en dispositivo: los diez nombres en Apariencia, cambio instantáneo
  de UI/terminal, AMOLED, rotación/reinicio y paleta personalizada activa.

## Trazabilidad RF → tarea

| RF | Tarea |
|---|---|
| RF-1, RF-4, RF-6, RF-8, RNF-1 | T1 |
| RF-7, RNF-4 | T2 |
| RF-1 a RF-4 | T3 |
| RF-1, RF-2 | T4 |
| RF-2, RF-5, RF-8 | T5 |
| RNF-3, RNF-5 | T6 |
