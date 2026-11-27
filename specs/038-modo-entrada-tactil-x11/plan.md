# Plan — Spec 038 (Modo de entrada táctil X11)

## Archivos y responsabilidades

| Archivo | Responsabilidad | RF |
|---|---|---|
| `app/.../x11/X11TouchModePolicy.kt` (nuevo) | Modo numérico, `GestureKind` (tap/drag/scroll), detección de tap y escalado de deltas. Puro. | RF-2 a RF-6, RNF-1 |
| `app/src/test/.../X11TouchModePolicyTest.kt` (nuevo) | Tests rojos → verdes de la política. | RNF-1 |
| `app/.../x11/X11TabController.kt` | `handleTouch(view, event)` con el `InputEventSender` existente; estado por pestaña; reacciona al cambio de `touchMode`. | RF-2 a RF-6 |
| `app/.../compose/X11SessionHost.kt` | Delega el touch listener al controlador en vez de enviar XInput2 crudo directamente. | RF-2 |
| `app/.../settings/X11SettingsScreen.kt` | Restaura el selector de modo y reformula la nota de limitación. | RF-1, RF-8 |
| `app/src/main/res/values*/strings.xml` | Texto de limitación reformulado. | RNF-3 |
| `specs/036-ajustes-x11-efectivos/spec.md` | RF-4 pasa a decir que `touchMode` se implementa en la 038. | RF-1 |

## Algoritmo puro

```kotlin
fun modeFor(pref: String): Int = pref.toIntOrNull()?.coerceIn(1, 3) ?: 3
fun isTap(dxTotal: Int, dyTotal: Int, downMs: Long): Boolean
fun scaleDelta(delta: Float, displayScale: Int, nativeResolution: Boolean): Float
```

`isTap` usa umbrales fijos (≤ 8 dp de desplazamiento acumulado y ≤ 300 ms).
El controlador mantiene `lastX/lastY`, `startX/startY`, `downTime`, `pointerCount`
y los reinicia al cambiar de modo o de vista.

## Decisiones justificadas

1. **`InputEventSender` en vez de `TouchInputHandler`.** El sender ya existe en
   cada pestaña y no depende de `MainActivity`; `TouchInputHandler` exige una
   actividad con `getRealMetrics()` y `getLorieView()`. Alternativa descartada:
   refactorizar lorie completo.
2. **Gestos básicos, no paridad total.** Cubre los tres modos y las acciones
   que el usuario necesita en la pestaña; stylus/gamepad/Dex quedan documentados
   como standalone-only.
3. **Modo directo intacto.** No se toca el código XInput2 existente, minimizando
   el riesgo de regresión en el modo por defecto.
4. **Sin preferencias nuevas.** Se reutilizan `touchMode`, `scaleTouchpad` y
   `displayScale`, por lo que no hay migración de claves.

## Estrategia de tests

- `X11TouchModePolicyTest`: pref inválido → directo; tap vs drag; escalado
  (nativo = 1x, escalado = scale/100). Rojo antes del código.
- `./gradlew test`, `:filemanager:test`, `assembleDebug`, grep de literales.
- Verificación en dispositivo con pestaña X11 conectada y cambio de modo en vivo.

## Trazabilidad RF → tarea

| RF | Tarea |
|---|---|
| RF-2 a RF-6 | T1, T2 |
| RF-2 | T3 |
| RF-1, RF-8 | T4 |
| RF-7, RNF-5 | T5 |
