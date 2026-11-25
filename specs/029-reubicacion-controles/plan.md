# Plan — Spec 029

## Archivos y responsabilidades

| Archivo | Responsabilidad | RF |
|---|---|---|
| `app/.../compose/TermuxMainScreen.kt` | Topbar solo tabs; quitar 4 `IconButton`; separador real; callback de extrakeys con despacho global; lambda de split | RF-1, RF-4, RF-7, RF-8 |
| `app/.../compose/NavigationDrawerContent.kt` | «New session» y «Toggle Keyboard» apilados; detector de arrastre en el borde izquierdo | RF-5, RF-10 |
| `app/.../compose/ExtraKeySpecialKeys.kt` (nuevo) | Función pura que mapea nombre de tecla → acción de app | RF-2, RF-3, RF-4, RF-7, RNF-2 |
| `app/src/test/.../ExtraKeySpecialKeysTest.kt` (nuevo) | Tests del mapa puro | RNF-2 |
| `app/.../compose/DrawerEdgeGesture.kt` (nuevo) | Decisión pura de apertura por gesto | RF-10, RNF-5 |
| `app/src/test/.../DrawerEdgeGestureTest.kt` (nuevo) | Tests de la franja, dirección y umbral | RF-10, RNF-5 |
| `app/src/test/.../ExtraKeysConfigTest.kt` | Tests del default y glifos nuevos | RF-6 |
| `termux-shared/.../TermuxPropertyConstants.java` | Añadir una página propia con `DRAWER`/`MORE`/`SPLIT` al default JSON | RF-6 |
| `termux-shared/.../ExtraKeysConstants.java` | Glifos de `MORE` y `SPLIT` en `WELL_KNOWN_CHARACTERS_DISPLAY` | RF-6 |
| `MEMORY.md` | Cierre de spec y decisiones | — |

`ExtraKeysComposable.kt` no se modifica: ya renderiza cualquier tecla y página del config.
En `SessionTabs.kt` solo se cambia el slot `divider` (RF-9); se conserva el ajuste local del
usuario en el indicador de pestaña activa.

## Función pura (decisión clave, RNF-2)

Hoy `handleExtraKeysSpecialKey` es una función privada con callbacks y una sesión: imposible de
testear sin Android. Se extrae solo la decisión:

```kotlin
enum class ExtraKeySpecialAction { KEYBOARD, DRAWER, PASTE, SCROLL, MORE, SPLIT, NONE }

object ExtraKeySpecialKeys {
    fun actionFor(key: String): ExtraKeySpecialAction = when (key) {
        "KEYBOARD" -> ExtraKeySpecialAction.KEYBOARD
        "DRAWER"   -> ExtraKeySpecialAction.DRAWER
        "PASTE"    -> ExtraKeySpecialAction.PASTE
        "SCROLL"   -> ExtraKeySpecialAction.SCROLL
        "MORE"     -> ExtraKeySpecialAction.MORE
        "SPLIT"    -> ExtraKeySpecialAction.SPLIT
        else       -> ExtraKeySpecialAction.NONE
    }
}
```

La función no toma `hoy` porque no depende del tiempo; es determinista por entrada.

## Algoritmo del despacho (RF-2, RF-3, RF-4, RF-7)

```
al pulsar tecla (key, isMacro):
    accion = ExtraKeySpecialKeys.actionFor(key)
    segun accion:
        DRAWER  -> viewModel.toggleDrawer(); terminar
        SPLIT   -> onToggleSplit(); terminar
        KEYBOARD-> onToggleKeyboard(); terminar
        MORE    -> si pestaña activa es Terminal: onShowMoreMenu(); terminar
        PASTE   -> si pestaña activa es Terminal: onPasteFromClipboard(); terminar
        SCROLL  -> si pestaña activa es Terminal: emulator.toggleAutoScrollDisabled(); terminar
        NONE    -> continuar
    segun tipo de pestaña activa:
        Terminal   -> expandir macro y enviar Tecla(s) al session
        FileManager-> FileManagerKeyHandlerHolder.active
        X11        -> controller.sendExtraKey con modificadores pegajosos
```

`onToggleSplit` conserva la lógica actual: cerrar si `isSplitActive`; si no, abrir el picker
solo con `sessions.size > 1 && contentWidthPx >= 600dp`.

## Interfaz

- `TermuxNavigationDrawer(..., onCreateSession: () -> Unit, ...)` — nuevo parámetro.
- `ExtraKeysCallback` no cambia; la lógica especial se resuelve antes del `when(activeModel)`.
- El callback de extrakeys se crea por recomposición (sin `remember`) para no capturar estados
  obsoletos de `isSplitActive`/`contentWidthPx`.

## Decisiones justificadas

- **Teclas configurables antes que fila fija**: el usuario eligió que `DRAWER`/`MORE`/`SPLIT`
  sean entradas normales de `extra-keys`. Alternativa descartada: una fila de iconos fija en
  `ExtraKeysBar`, que ignoraría `termux.properties` y no dejaría quitarlas.
- **Mapa puro antes que `when` inline en la UI**: permite tests JUnit sin Android; alternativa
  descartada: ampliar `handleExtraKeysSpecialKey` con más parámetros y probarlo vía Compose.
- **Glifos en el mapa compartido**: `DRAWER` ya tiene `☰`; `MORE` usa `⋮` (U+22EE) y `SPLIT`
  `◫` (U+25EB). Alternativa descartada: `display` literals en el JSON (no traducible y feo en
  estilos que ya tienen mapa).
- **Página propia para las tres teclas de UI** (ampliación del 2026-11-25): el usuario las
  quiere en su propia página del pager, no como tercera fila de la página principal; el
  indicador de puntos pasa a marcar tres páginas. Alternativa descartada: dejarlas en la fila
  extra de la primera página.
- **Botones del drawer apilados**: «New session» y «Toggle Keyboard» son dos
  `NavigationDrawerItem` apilados al final del cajón; el `Row` con peso 1 se probó el
  2026-11-25 y se descartó por petición del usuario (las etiquetas quedaban estrechas).
- **Separador dentro del bloque de extrakeys**: el `horizontalDivider()` suelto no compilaba;
  alternativa descartada: borrarlo (el usuario quiere el separador). El separador de los tabs
  (RF-9) es distinto: va en el slot `divider` de `SecondaryScrollableTabRow`.

## Gesto de apertura desde el borde (RF-10, RNF-5)

`ModalNavigationDrawer` no expone la zona de inicio del gesto, así que se mantiene
`gesturesEnabled = false` y se añade una franja invisible superpuesta sobre el contenido:

```
al gesto táctil:
    down = awaitFirstDown(requireUnconsumed = false)
    SI drawer ya abierto O down.x > 16dp_en_px -> terminar (sin consumir)
    dragPx = 0
    MIENTRAS el dedo siga pulsado:
        dragPx += positionChange().x
        SI DrawerEdgeGesture.shouldOpen(down.x, dragPx, edgeWidthPx, minDragPx):
            drawerState.open() (una sola vez) y consumir el evento
    FIN
```

`DrawerEdgeGesture.shouldOpen` es pura: `startXPx` dentro de `[0, stripWidthPx]` (coordenada
relativa a la franja), `dragPx >= minDragPx` (4 dp). La franja es un `Box` superpuesto de 40 dp
de ancho con `padding(start = 16.dp)`: el borde real queda para el gesto «atrás» del sistema
(comprobado en el dispositivo de referencia con `navigation_mode=2`; un swipe desde x=5 px era
capturado por Android y nunca llegaba al drawer). Un `pointerInput` en un modifier ancestorsino
superpuesto tampoco funcionaba: el terminal consumía los movimientos en la pasada Main.

Alternativa descartada: activar `gesturesEnabled = true` de Material 3 (no permite limitar el
ancho de la franja) y `View.setSystemGestureExclusionRects` (el sistema puede ignorarlo y
desactivaría el «atrás» global). Tampoco se implementa cierre por gesto: petición del usuario.

## Estrategia de tests

1. Test en rojo: `ExtraKeySpecialKeysTest` (6 Teclas + `NONE`) y casos nuevos en
   `ExtraKeysConfigTest` (default con 3 páginas; `DRAWER`/`MORE`/`SPLIT` en la página 2,
   una sola fila, con sus glifos).
2. Implementar la función pura y el default/glifos; `./gradlew test` en verde.
3. Cablear UI; `./gradlew assembleDebug` y `./gradlew :filemanager:test`.
4. Gesto del drawer: test en rojo de `DrawerEdgeGestureTest`, implementación pura, detector en
   `NavigationDrawerContent`, verde.
5. Verificación en dispositivo de referencia (Infinix X6525 / Unisoc T606).
