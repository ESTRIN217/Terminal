# Plan — Spec 036 (Ajustes X11 efectivos)

## Archivos y responsabilidades

| Archivo | Responsabilidad | RF |
|---|---|---|
| `app/src/main/java/com/termux/terminal/x11/X11EmbeddedSettingsPolicy.kt` (nuevo) | Constantes de orientación, mapeo de valor→constante y reglas `fullscreen`/`extraKeys`. Puro, sin Android. | RF-1 a RF-3, RNF-1 |
| `app/src/test/java/com/termux/terminal/x11/X11EmbeddedSettingsPolicyTest.kt` (nuevo) | Tests en rojo → verde del mapeo y las reglas. | RNF-1 |
| `app/src/main/java/com/termux/app/TermuxComposeActivity.kt` | Observa la sesión activa y las preferencias lorie; aplica barras, orientación y visibilidad de teclas; reacciona a cambios sin recrear la actividad. | RF-1, RF-2, RF-3, RF-7 |
| `app/src/main/java/com/termux/terminal/x11/X11TabController.kt` | Tras `reloadPreferences`, recalcula el viewport (`triggerCallback`) como el standalone. | RF-5 |
| `app/src/main/java/com/termux/terminal/compose/settings/X11SettingsScreen.kt` | Sustituye el diálogo de `touchMode` por el texto de limitación. | RF-4 |
| `app/src/main/res/values{,es-rVE,pt-rBR}/strings.xml` | Texto de limitación táctil. | RNF-3 |
| `specs/017-ajustes-x11/spec.md` y `tasks.md` | Corrección de la afirmación de verificación. | RF-6 |

## Funciones puras

```kotlin
object X11EmbeddedSettingsPolicy {
    const val ORIENTATION_AUTO = -1
    const val ORIENTATION_PORTRAIT = 1
    const val ORIENTATION_LANDSCAPE = 0
    const val ORIENTATION_REVERSE_PORTRAIT = 9
    const val ORIENTATION_REVERSE_LANDSCAPE = 8

    fun orientationFor(value: String): Int
    fun fullscreenFor(activeIsX11: Boolean, pref: Boolean): Boolean
    fun extraKeysFor(activeIsX11: Boolean, x11Pref: Boolean, globalPref: Boolean): Boolean
}
```

Los valores devueltos son los enteros que `Activity.setRequestedOrientation`
espera; al ser constantes propias, el test no depende de `android.jar`.

```
// en la Activity, al cambiar la sesión activa o una preferencia lorie:
esX11 = activeSessionModel is TermuxSessionUiModel.X11
fullscreen = policy.fullscreenFor(esX11, prefs.fullscreen.get())
 -> hide/show barras del sistema
orientation = policy.orientationFor(if (esX11) prefs.forceOrientation.get() else "auto")
 -> setRequestedOrientation si difiere
extraKeys = policy.extraKeysFor(esX11, prefs.showAdditionalKbd.get(), globalPref)
 -> viewModel.setExtraKeysVisible(extraKeys)
```

## Decisiones justificadas

1. **Aplicar fullscreen/orientación en la Activity anfitriona, no en lorie.**
   `MainActivity` no se usa en la app y su `recreate()` destruiría las
   sesiones. Alternativa descartada: modificar el standalone.
2. **La preferencia global de teclas sigue rigiendo terminal/filemanager.** El
   usuario pidió que X11 tenga su propia opción sin afectar al resto.
   Alternativa descartada: escribir también la preferencia global al cambiar
   `showAdditionalKbd`.
3. **`touchMode` se oculta, no se simula.** La vía integrada envía XInput2
  directo y `TouchInputHandler` pertenece al standalone; emular los tres modos
   exigiría cambios nativos y aún no hay verificación. Alternativa descartada: dejar
   el control activo aunque no hiciera nada.
4. **`triggerCallback()` en el listener de preferencias.** Es exactamente lo
   que hace `MainActivity` y no añade wiring nuevo; `runWithView` ya lo ejecuta
   en el hilo principal.
5. **Corregir spec 017 en vez de borrarla.** La persistencia y la UI sí están
   verificadas; solo se acota el alcance de la verificación.

## Estrategia de tests

- `X11EmbeddedSettingsPolicyTest`: orientación conocida y desconocida,
  fullscreen solo con pestaña X11, teclas extra con/sin X11 y precedencia de
  la preferencia global. Rojo antes del código.
- `./gradlew test`, `./gradlew :filemanager:test`, `./gradlew assembleDebug`.
- Verificación en dispositivo con la pestaña X11 conectada.

## Trazabilidad RF → tarea

| RF | Tarea |
|---|---|
| RF-1, RF-2, RF-3, RF-7 | T2, T3 |
| RF-4 | T4 |
| RF-5 | T5 |
| RF-6 | T6 |
| RNF-1 | T1 |
| RNF-3, RNF-5 | T7 |
