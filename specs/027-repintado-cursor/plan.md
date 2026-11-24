# Plan — Spec 027 (repintado aislado del cursor)

Decisiones de clarificación (2026-11-23): se admite **un único redraw completo** al
detenerse el parpadeo para garantizar la restauración (RF-2), y ambos renderers
**comparten** el cálculo de la celda del cursor.

## Archivos y responsabilidades

| Archivo | Responsabilidad | RF |
|---|---|---|
| `terminal-emulator/.../CursorCellBounds.java` **(nuevo, Java puro)** | Cálculo compartido de la celda: rect en píxeles, fila a pintar y validez (fuera de pantalla, carácter ancho). Sin Android. | RF-1…RF-3 |
| `terminal-emulator/.../CursorBlinkPolicy.java` **(nuevo, Java puro)** | Decide por tick si el repaint es de celda o completo, y emite **uno** completo al detenerse. | RF-1, RF-2, RF-5 |
| `terminal-view/.../TerminalRenderer.java` | `render(..., boolean cursorOnly)`: salta el fondo completo, recorta al rect y solo procesa la fila del cursor. | RF-1, RF-2 |
| `terminal-view/.../TerminalView.java` | El blinker pide repaint de celda; `onDraw()` elige ruta y cuenta `onCursorRedraw`/`onFullRedraw`. | RF-1, RF-5 |
| `app/.../compose/ComposeTerminalCanvas.kt` | `renderComposeFrame(..., cursorOnly)` con el mismo `CursorCellBounds`; `blinkTick` separado de `frameTick`. | RF-1, RF-3 |
| Tests JUnit puros | `CursorCellBoundsTest`, `CursorBlinkPolicyTest` en `terminal-emulator/src/test/...`. | RF-5 |

## Funciones puras (con "hoy" como parámetro)

```java
// CursorCellBounds
static CursorCellBounds forCursor(int col, int row, int topRow, int rows,
        int columns, int cellWidth, float lineSpacing, float ascent, int wcWidth);
boolean isOnScreen();
int     rowToRender();          // fila externa, o -1 si no aplica
float   left(), top(), right(), bottom();

// CursorBlinkPolicy
boolean onBlink();              // true => repaint de celda
boolean onStop();               // true una sola vez => repaint completo final
boolean onOutput();             // true => repaint completo, consume el pendiente de stop
void    reset();
```

## Algoritmo en pseudocódigo

```
blink tick:
    policy.onBlink()
    flags = CursorCellBounds.forCursor(...)
    if flags.isOnScreen(): canvas.clipRect(flags.rect); render(onlyRow = flags.rowToRender())

blink stop:
    if policy.onStop(): postInvalidateOnAnimation()  // repaint completo único

salida nueva:
    policy.onOutput()  // repaint completo; cancela el stop pendiente
    render normal
```

## Decisiones justificadas (alternativa descartada)

1. **Recortar al rect y saltar filas** en vez de extraer todo el pintado de run a
   una clase común: los dos renderers tienen motores de run distintos (ligatures,
   sel, URLs); compartir el cálculo de celda basta para evitar divergencia.
   Descartado: reescribir ambos motores (riesgo visual alto).
2. **Un redraw final al parar** (decisión de clarificación): evita dejar el cursor
   pintado. Descartado: restaurar por bitmap, que se desincroniza con la salida.
3. **`blinkTick` separado de `frameTick`** en Compose: un tick de salida sigue
   siendo completo; el de parpadeo pinta solo la celda. Descartado: un único tick
   (no se puede distinguir la causa del repaint).

## Estrategia de tests

- Tests puros en `terminal-emulator` con JUnit: rect y fila para cursor normal,
  ancho (2 celdas) y fuera de pantalla; política de parpadeo (tick → celda, stop
  → un solo completo, salida → completo y consume stop).
- Regresión visual en dispositivo: `TerminalUrlScannerTest`, `HyperlinkTest`,
  `Kitty*`, `TerminalTest` y captura antes/después de la celda en casos límite.
- Gate: `./gradlew test` y `./gradlew :filemanager:test` en verde.

## Verificación visual en dispositivo (T7 — realizada 2026-11-24)

Dispositivo: **Infinix X6525 / Unisoc T606** (arm64-v8a, Android 13), el equipo
de referencia del mantenedor. Parpadeo temporalmente a 800 ms y luego restaurado
a 0. El protocolo previsto (alternar el cursor 10 veces en cada caso límite) se
detuvo en el primer caso: **la ruta de celda dejó la pantalla en blanco**.

| Caso límite | Resultado |
|---|---|
| Carácter normal | ❌ pantalla en blanco con `cursorOnly` |
| Carácter ancho (2 celdas) | no evaluado (regresión anterior) |
| Celda con imagen (z>=0) | no evaluado (regresión anterior) |
| Selección de texto activa | no evaluado (regresión anterior) |
| Hipervínculo subrayado | no evaluado (regresión anterior) |
| Cursor desactivado (`?25l`) | ✅ texto correcto (blink apagado) |
| Tras revertir a render completo con blink=800 | ✅ texto correcto |

Conclusión: no se alcanzó el objetivo `cursorRedraws > 0` / `redraws = 0`; la
spec se cerró como **revertida en dispositivo**. Ver evidencia en `spec.md`.
