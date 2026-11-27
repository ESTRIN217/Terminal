# Plan — Spec 035 (Pantallas dedicadas de Ajustes)

## Archivos y responsabilidades

Todos los archivos viven en
`app/src/main/java/com/termux/terminal/compose/settings/`.

| Archivo | Responsabilidad | RF |
|---|---|---|
| `AppearanceSettingsScreen.kt` (nuevo) | Fuente, tamaño, importación, ligaduras y esquema de color. | RF-1 |
| `TerminalSettingsScreen.kt` (nuevo) | Teclas extra, margen y pantalla encendida. | RF-2 |
| `KeyboardSettingsScreen.kt` (nuevo) | Teclado virtual y acción a X11. | RF-3 |
| `DebuggingSettingsScreen.kt` (nuevo) | Logs, notificaciones y plugins. | RF-4 |
| `ExperimentalSettingsScreen.kt` (nuevo) | Renderer nativo, 60 Hz, enlaces, imágenes y apertura interna de enlaces. | RF-5 |
| `GpuSettingsScreen.kt` (nuevo) | Panel de estado, botones, VirGL y llvmpipe; incluye los helpers antes privados de `SettingsScreen.kt`. | RF-6 |
| `SettingsScreen.kt` | Sustituye `GeneralSettingsContent` por el despacho a las seis pantallas; retira la categoría GENERAL. | RF-7, RF-9 |

**Enmienda 2026-11-27 (patrón exacto):** eliminado `SettingsCardGroup`; cada
sección es `Column(spacedBy(2.dp))` y cada fila un `Surface` con
`groupedCardShape(index, count)` y color `surfaceContainer`. Iconos planos de
22 dp en todas las filas. `SettingsSliderRow` también lleva `Surface` y `shape`.

Los seis composables son **contenido**, no `Scaffold`: el esqueleto de la spec
034 aporta la barra superior, el back y los dos paneles.

## Algoritmo del despacho

```
al mostrar el detalle de una categoría:
  APPEARANCE   -> AppearanceSettingsScreen(state, onImportFont)
  TERMINAL     -> TerminalSettingsScreen(state, viewModel)
  KEYBOARD     -> KeyboardSettingsScreen(state, viewModel, onOpenX11)
  DEBUGGING    -> DebuggingSettingsScreen(state, viewModel)
  EXPERIMENTAL -> ExperimentalSettingsScreen(state, viewModel)
  GPU          -> GpuSettingsScreen(state, viewModel)
  ABOUT        -> AboutScreen(embedded)
  X11          -> X11SettingsScreen(embedded)
```

`onOpenX11` cambia la categoría seleccionada a X11; funciona igual en móvil y
en panel de detalle.

## Decisiones justificadas

1. **Un archivo por categoría en vez de un archivo grande con `when`.** Cada
   pantalla tiene un propietario único; facilita la spec 036 (que tocará solo
   X11) y evita volver a una lista de 500 líneas. Alternativa descartada: dejar
   todo en `SettingsScreen.kt` con funciones privadas.
2. **Contenido sin `Scaffold`.** El esqueleto adaptativo ya aporta navegación;
   repetir `Scaffold` duplicaría barras y fondos (solucionado en la 034 con
   `embedded`). Alternativa descartada: seis Activities nuevas.
3. **Trasladar el panel GPU completo, sin reescribirlo.** Sus textos y su
   lógica de puerta están verificados en specs 011/012/013; cualquier reescritura
   sería una regresión. Solo cambia de archivo y de visibilidad.
4. **Sin lógica nueva.** El reparto es movimiento de composables; por eso no
   hay tests nuevos, pero los tests del catálogo y de GPU siguen siendo el gate
   (RNF-1).

## Estrategia de tests

- `./gradlew test`: incluye `SettingsCatalogTest` (búsqueda → categoría) y los
  tests de `X11SettingsPolicy`/`LlvmpipeSettingsPolicy`.
- `./gradlew :filemanager:test` y `./gradlew assembleDebug`.
- Verificación manual: una preferencia por pantalla, cerrar y reabrir Ajustes,
  comprobar que el valor persiste y que no aparece duplicada.

## Trazabilidad RF → tarea

| RF | Tarea |
|---|---|
| RF-1 | T1 |
| RF-2 | T2 |
| RF-3 | T3 |
| RF-4 | T4 |
| RF-5 | T5 |
| RF-6 | T6 |
| RF-7, RF-8, RF-9 | T7 |
| RNF-3, RNF-5 | T8 |
