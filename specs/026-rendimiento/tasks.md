# Tareas — Spec 026 (Fase 0+1)

Orden de dependencia. Una tarea a la vez: test en rojo → código → `./gradlew test`
en verde → marcar y parar.

- [x] **T1. `RenderMetrics` puro y su test.** RF-1, RF-5
  - Hecho cuando: `RenderMetricsTest` verifica todos los contadores y el formato
    estable de `dumpAndReset()`, y que con `enabled=false` no hay coste;
    `./gradlew test` en verde.

- [x] **T2. `ScreenUpdateCoalescer` puro y su test.** RF-2, RF-3, RF-9
  - Hecho cuando: `ScreenUpdateCoalescerTest` cubre ráfaga (una sola concesión
    por frame), trailing edge (el último chunk se pinta), `reset()` al cerrar y
    panels independientes; `./gradlew test` en verde.

- [x] **T3. `StartupGuard` puro y su test.** RF-6, RF-7, RF-8
  - Hecho cuando: `StartupGuardTest` verifica `shouldVerify` con cambio de
    versión de rootfs, `shouldProbe` y `nextSampleAtMs(hasConsumer, nowMs)`
    devolviendo 1000/2000 ms; `./gradlew test` en verde.

- [x] **T4. Coalescing de mensajes y buffer de 16 KiB en `TerminalSession`.** RF-2, RF-9
  - Hecho cuando: el lector usa buffer de 16 KiB, la cola de entrada es de 16 KiB
    (la de salida ya era 64 KiB) y `removeMessages`+`sendEmptyMessage` deja a lo
    sumo un `MSG_NEW_INPUT`; `handleMessage` llama a `notifyScreenUpdate()` una
    sola vez; los tests de regresión `TerminalTest` siguen verdes y no se pierde
    ningún byte.

- [x] **T5. Ruta de frame en `TerminalView` y en el client Compose.** RF-2
  - Hecho cuando: `onScreenUpdated()` usa `postInvalidateOnAnimation()`;
    `ComposeTerminalSessionClient` acumula el `scrollCount` de los chunks
    agrupados con `FrameUpdateAggregator` y solo publica un
    `notifyFrameChanged()` por ciclo de animación (vía `postOnAnimation`), sin
    perder scroll. `FrameUpdateAggregatorTest` en verde. Medición: con 1000
    líneas en ráfaga, `redraws <= frames + 1` y contenido final correcto.

- [➡️] **T6. Repintado aislado del cursor.** RF-3 — **movida a la spec 027**
  (`specs/027-repintado-cursor/spec.md`) por su alcance y riesgo; no se implementa
  aquí. Las tareas T7..T10 conservan su numeración.

- [x] **T7. Paleta por contenido.** RF-4
  - Hecho cuando: `TerminalPaletteTest.kt` demuestra que dos paletas con
    `scheme` distinto por identidad pero igual por contenido son `equals`;
    20 alternancias de drawer no incrementan el contador de redraws ni
    reescriben la paleta.

- [x] **T8. Gating de URL e imágenes por preferencia.** RF-5, RF-1
  - Hecho cuando: los dos renderers usan `FeatureScanGate` para las ramas ya
    gated por preferencia (corrección: el gating existía, faltaba medirlo), de
    modo que con `hyperlinksEnabled=false` e `imagesEnabled=false` los
    contadores `onUrlScan`/`onPlacementScan` quedan a 0; `FeatureScanGateTest`
    en verde y, con las preferencias activas, `TerminalUrlScannerTest`,
    `HyperlinkTest` y `Kitty*` siguen verdes.

- [x] **T9. Arranque cacheado y sampler adaptativo.** RF-6, RF-7, RF-8
  - Hecho cuando: 5 pestañas nuevas producen 1 verificación del rootfs y 1 sondeo
    de linkfix/timezone; el sampler tickea 2 s sin consumidor y 1 s con él
    (ticks <= 5 en 10 s sin consumidor) y un monitor recién abierto lee datos
    correctos.

- [ ] **T10. Medición en dispositivo y cierre.** RF-1, RF-10, criterios
  - Hecho cuando: tabla antes/después documentada con el mismo escenario en
    Infinix X6525 / Unisoc T606; `./gradlew test` y `./gradlew :filemanager:test` en verde;
    `MEMORY.md` actualizado con el estado de la spec.
  - **Completada (2026-11-24):** instrumentación por `Logger` en debug,
    `DiagnosticsDumperTest`, `./gradlew test` y `./gradlew :filemanager:test` en
    verde, `MEMORY.md` actualizado y tabla rellenada con mediciones reales en
    Infinix X6525 / Unisoc T606 (arm64-v8a / Android 13), el equipo de referencia
    del mantenedor. La columna «Antes» queda como n/d porque la build anterior
    no tenía contadores. Durante la medición se detectó y corrigió que `chunks`/`handled`
    no estaban cableados en `TerminalSession`.

**Nota:** la instrumentación no añade textos visibles, por lo que no hay cambio
en `strings.xml`.
