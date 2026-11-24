# Tareas — Spec 027 (repintado aislado del cursor)

Orden de dependencia. Una tarea a la vez: test en rojo → código → `./gradlew test`
en verde → marcar y parar.

- [x] **T1. `CursorCellBounds` puro y su test.** RF-1, RF-2, RF-3
  - Hecho cuando: `CursorCellBoundsTest` cubre cursor normal, carácter ancho (2
    celdas), cursor fuera de pantalla y desplazamiento por `topRow`;
    `./gradlew test` en verde.

- [x] **T2. `CursorBlinkPolicy` puro y su test.** RF-1, RF-2, RF-5
  - Hecho cuando: `CursorBlinkPolicyTest` verifica tick → celda, stop → un solo
    completo, salida → completo que consume el stop pendiente y `reset()`;
    `./gradlew test` en verde.

- [↩] **T3. Ruta de celda en `TerminalRenderer`.** RF-1, RF-2 — **revertida en
  dispositivo**: el método con `cursorOnly` queda durmiente, nunca se llama con
  `true`.
  - Hecho cuando: `render(..., cursorOnly)` salta el fondo completo, recorta al
    rect de `CursorCellBounds` y solo procesa la fila del cursor; el cursor
    visible/invisible se pinta/restaura desde el buffer; tests de regresión en
    verde.

- [↩] **T4. Blinker del renderizador por defecto.** RF-1, RF-5 — **revertido**:
  vuelve a invalidación completa; se conserva `onFullRedraw()`.
  - Hecho cuando: el blinker pide repaint de celda, `onDraw()` elige ruta según
    la política y los contadores distinguen `cursorRedraws` de `redraws`; 10 s de
    parpadeo sin salida no incrementan `redraws`.

- [↩] **T5. Ruta de celda en `renderComposeFrame`.** RF-1, RF-3 — **revertida**:
  el parámetro `cursorOnly` queda con valor por defecto `false`.
  - Hecho cuando: acepta `cursorOnly`, salta el `drawColor` completo, recorta con
    el mismo `CursorCellBounds` y procesa solo la fila del cursor.

- [↩] **T6. `blinkTick` separado en `ComposeTerminalCanvas`.** RF-1, RF-3 —
  **revertido**: el tick sigue activo pero no selecciona ruta de celda.
  - Hecho cuando: un tick de salida sigue haciendo frame completo y el de
    parpadeo usa la ruta de celda; el redraw final al detenerse es completo y
    único.

- [ ] **T7. Verificación visual en casos límite.** RF-2, criterios
  - Hecho cuando: se documentan capturas antes/después de la celda con carácter
    ancho, imagen, selección, hipervínculo y cursor desactivado.
  - **Completada (2026-11-24):** verificación en Infinix X6525 / Unisoc T606 con parpadeo a
    800 ms. Resultado: regresión visual (pantalla en blanco) con la ruta de
    celda; contenido correcto al revertir. Evidencia en `spec.md`.

- [ ] **T8. Cierre.** RF-5, criterios
  - Hecho cuando: `./gradlew test` y `./gradlew :filemanager:test` en verde,
    `MEMORY.md` actualizado y spec marcada como implementada/verificada.
  - **Completada (2026-11-24):** ambos comandos en verde, `MEMORY.md` actualizado
    y spec cerrada como **revertida en dispositivo**; T7 demostró la regresión.
