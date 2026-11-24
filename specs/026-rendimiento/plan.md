# Plan — Spec 026 (Fase 0+1: quick wins de rendimiento)

Cubre RF-1 … RF-10, salvo RF-3, diferido a la spec 027 (repintado aislado del
cursor). Los cambios nativos de PRoot y del renderer profundo quedan fuera.

## Archivos y responsabilidades

| Archivo | Responsabilidad | RF |
|---|---|---|
| `terminal-emulator/src/main/java/com/termux/terminal/RenderMetrics.java` **(nuevo, Java puro)** | Contadores (chunks, updates manejados, redraws, redraws de cursor, wakeups, verificaciones de arranque, sondeos, ticks del sampler, escaneos de URL/placements) y `dumpAndReset()` formateado. Sin dependencias Android ni Logger. | RF-1, RF-5 |
| `terminal-emulator/src/main/java/com/termux/terminal/ScreenUpdateCoalescer.java` **(nuevo, Java puro)** | Latch de "frame solicitado" por panel, con `onFrameDrawn()` en la cola del draw. Garantiza trailing edge. | RF-2, RF-9 |
| `terminal-emulator/src/main/java/com/termux/terminal/StartupGuard.java` **(nuevo, Java puro)** | Decisiones puras: `shouldVerify()`, `nextSampleAtMs()`, `shouldProbe()` con `nowMs` como parámetro. | RF-6, RF-7, RF-8 |
| `terminal-emulator/.../StartupCache.java` **(nuevo, Java puro)** | Estado por proceso que envuelve a `StartupGuard`: versión verificada y resultado del sondeo. | RF-6, RF-7, RF-8 |
| `terminal-emulator/.../FrameUpdateAggregator.java` **(nuevo, Java puro)** | Acumula el `scrollCount` de los chunks agrupados y publica un solo frame por ciclo sin perder el desplazamiento de la selección. | RF-2 |
| `terminal-emulator/.../FeatureScanGate.java` **(nuevo, Java puro)** | Compuerta única para las ramas ya gated por preferencia; registra el scan en `RenderMetrics`. | RF-5, RF-1 |
| `terminal-emulator/.../TerminalSession.java` | Buffer de lectura 4096 B → 16 KiB; cola de entrada 4096 B → 16 KiB (la cola de salida ya es 64 KiB y `mReceiveBuffer` ya es 64 KiB); `removeMessages` + un solo `MSG_NEW_INPUT` por ráfaga; un solo `notifyScreenUpdate()` por mensaje. | RF-2, RF-9 |
| `terminal-emulator/.../ByteQueue.java` | Aceptar tamaño configurable en el constructor; conservar semántica de `wait()/notify()` y backpressure. | RF-9 |
| `terminal-view/.../TerminalView.java` | `onScreenUpdated()` usa `postInvalidateOnAnimation()`; el blinker sigue con repintado completo (ver spec 027). | RF-2 |
| `terminal-view/.../TerminalRenderer.java` | `render(..., flags)` con gating de URL/placements; contadores. El repintado de celda va en la spec 027. | RF-5 |
| `app/.../compose/ComposeTerminalSessionClient.kt` | Agregador por sesión; publica `notifyFrameChanged()` una vez por `postOnAnimation` con el scroll acumulado. | RF-2 |
| `app/.../compose/ComposeTerminalCanvas.kt` | Gating de URL/placements y contadores. El repintado de celda va en la spec 027. | RF-5 |
| `app/.../compose/TerminalPalette.kt` | `equals`/`hashCode` por contenido (`contentEquals`/`contentHashCode`) para el `IntArray` de `scheme`. | RF-4 |
| `app/.../TermuxComposeActivity.kt` | Único punto de diagnóstico: volcado periódico de `RenderMetrics` por `Logger` solo en `BuildConfig.DEBUG`. Sin UI ni preferencias nuevas. | RF-1 |
| `termux-shared/.../ProotShellEnvironment.java` | Cachear por proceso `isLinkfixInstalledOnHost()` y `isGuestTimeZoneAvailable()` vía `StartupGuard`. | RF-7 |
| `termux-shared/.../DebianInstaller.java` | `repairInstalledRootfsPermissions()` con guard de "ya verificado en este proceso" + versión del rootfs. | RF-6 |
| `termux-shared/.../ProcStatOverlaySampler.java` | Periodo 2 s sin consumidor / 1 s con consumidor, calculado con `StartupGuard.nextSampleAtMs(nowMs)`. | RF-8 |
| `app/.../TermuxService.java` | No repetir repair por pestaña; informar al sampler cuándo hay consumidor visible. | RF-6, RF-8 |
| Tests JUnit | `terminal-emulator/src/test/java/com/termux/terminal/{RenderMetricsTest,ScreenUpdateCoalescerTest,StartupGuardTest}.java`; `app/src/test/java/com/termux/terminal/compose/TerminalPaletteTest.kt`. | RF-10 |

## Funciones puras (con "hoy" como parámetro)

Toda la lógica nueva verificable vive en Java/Kotlin sin Android y recibe el
tiempo como argumento, para que el test la controle:

```java
// ScreenUpdateCoalescer
boolean requestUpdate();        // true => llamar a postInvalidateOnAnimation / notifyFrameChanged
void    onFrameDrawn();         // libera el latch al terminar el draw
void    reset();                // cierre de sesión

// StartupGuard
static boolean shouldVerify(boolean verifiedThisProcess, long rootfsVersion, long cachedVersion);
static boolean shouldProbe(boolean probedThisProcess, boolean rootfsChanged);
static long    nextSampleAtMs(boolean hasConsumer, long nowMs); // 1000 ó 2000 ms desde ahora

// RenderMetrics
void    onOutputChunk(); void onHandledUpdate(); void onFullRedraw();
void    onCursorRedraw(); void onUrlScan(); void onPlacementScan();
String  dumpAndReset();         // formato estable, testeable
```

## Algoritmo en pseudocódigo

**Lector del pty (RF-2, RF-9):**
```
buffer = new byte[16 * 1024]
while (read = termIn.read(buffer)) != -1:
    metrics.onOutputChunk()
    if !queue.write(buffer, 0, read): return
    handler.removeMessages(MSG_NEW_INPUT)
    handler.sendEmptyMessage(MSG_NEW_INPUT)   // a lo sumo 1 mensaje pendiente
```
```
handleMessage:
    n = queue.read(receiveBuffer, false)      // drena todo lo disponible
    if n > 0:
        metrics.onHandledUpdate()
        emulator.append(receiveBuffer, n)
        notifyScreenUpdate()                  // una sola vez por frame útil
```

**Coalescer de redraw (RF-2, RF-3):**
```
requestUpdate():
    if scheduled: return false                // ya hay un frame en camino
    scheduled = true; return true              // postInvalidateOnAnimation()

onFrameDrawn():                                // al final de onDraw / draw lambda
    scheduled = false                          // el público ya tiene el último chunk
```
Con salida constante esto produce exactamente un redraw por vsync; con salida
detenida, el último chunk siempre se pinta porque `append` ocurre antes del draw.

**Sampler de /proc (RF-8):**
```
if nowMs < nextSampleAtMs: return
sampleOnce()
metrics.onSamplerTick()
nextSampleAtMs = StartupGuard.nextSampleAtMs(hasVisibleConsumer, nowMs)
```

**Repair del rootfs (RF-6):**
```
if StartupGuard.shouldVerify(mVerified, mRootfsVersion, mCachedVersion):
    repairInstalledRootfsPermissions(...)
    metrics.onRootfsVerification()
    mVerified = true; mCachedVersion = mRootfsVersion
```

## Interfaz

- `RenderMetrics(boolean enabled)`; `setEnabled(boolean)`; `dumpAndReset()`.
  El enabled se inyecta desde `TermuxComposeActivity` (`BuildConfig.DEBUG`), de
  modo que los builds de release no pagan coste.
- Los recolectores son `final`, con `LOG_TAG = "ClassName"` (convención del repo)
  y Javadoc con `@param`/`@return` en métodos públicos.
- `TerminalSession` conserva su API pública; el cambio de tamaño de cola es
  interno (`ByteQueue(int capacity)` sobrecarga al constructor actual).
- El flag de gating viaja como parámetro en `render(...)`, no como estado global.

## Decisiones justificadas (con la alternativa descartada)

1. **`postInvalidateOnAnimation` antes que `Choreographer` propio.** Respeta vsync
   sin crear hilos ni callbacks globales. Descartado: `postDelayed(16)` — deriva
   y no se sincroniza con el refresco.
2. **`removeMessages`/`sendEmptyMessage` antes que un latch `AtomicBoolean`.**
   `Handler` ya garantiza atomicidad; el latch manual puede perder el último
   chunk si se resetea antes de que el main lo drene. Descartado: latch propio.
3. **Buffer de pty de 16 KiB** (decisión de clarificación). Descartado: 32 KiB
   (más memoria y latencia interactiva sin medición que lo justifique).
4. **Sampler a 2 s sin consumidor** (decisión de clarificación), no suspensión:
   evita que un monitor recién abierto muestre datos viejos. Descartado: parar
   el hilo.
5. **Diagnóstico solo por `Logger` en debug.** Una preferencia visible exigiría
   textos ×3 (constitución §6) y estado persistente nuevo. Descartado: toggle en
   Ajustes.
6. **`equals`/`hashCode` por contenido en `TerminalPalette`.** Arregla todos los
   call sites sin cambiar firmas. Descartado: cachear instancias de paleta —
   acopla el objeto al tema y sigue fallando si alguien clona el `IntArray`.
   Nota verificada en bytecode: el `equals` generado usa
   `Intrinsics.areEqual(Object,Object)` → identidad para `int[]`; por eso el bug
   es real con `scheme` custom.
7. **No tocar el C de proot en esta spec.** El coste de ptrace/seccomp es
   inherente y cualquier cambio exige benchmark por syscall; queda para Fase 3.
   Descartado: meter `-flto` "de paso" — no es verificable sin medición.
8. **Tests JUnit puros.** `./gradlew test` es el único gate del repo (AGENTS.md);
   no hay tests instrumentados. Descartado: tests de UI/espresso.

## Estrategia de tests

- **Rojo → verde por tarea**, con `./gradlew test` antes de marcar cada una.
- Nuevos tests puros: contadores/formato (`RenderMetricsTest`), ráfaga +
  trailing edge + cierre de sesión (`ScreenUpdateCoalescerTest`), periodo del
  sampler y guard de arranque con `nowMs` inyectado (`StartupGuardTest`), e
  igualdad de paletas con `IntArray` distinto pero equivalente
  (`TerminalPaletteTest.kt`).
- **Regresión:** `TerminalUrlScannerTest`, `HyperlinkTest`, `Kitty*`,
  `TerminalImagesOsc1337Test` garantizan que el gating de RF-5 no rompa URLs ni
  gráficos cuando las preferencias siguen activas; `TerminalTest` cubre el
  parser de bytes tras agrandar el buffer.
- Cierre: `./gradlew test` y `./gradlew :filemanager:test` en verde.
- Medición en dispositivo (Infinix X6525 / Unisoc T606): volcado de `RenderMetrics` antes/después
  con el mismo escenario (ráfaga de 1000 líneas, 10 s de cursor, 5 pestañas).
  **PENDIENTE DE DISPOSITIVO**: el agente no tiene acceso al terminal físico y no
  debe inventar cifras. El mantenedor debe ejecutar este protocolo en un build
  debug (el volcado sale por logcat cada 10 s con `RenderMetrics: ...`):

  1. Abrir una pestaña, esperar 10 s en reposo y anotar el volcado (línea base).
  2. Ejecutar `seq 1 1000` y anotar `handled`, `redraws` y `renderMaxUs`.
  3. Dejar 10 s sin salida con el cursor parpadeando y anotar `redraws`.
  4. Abrir 4 pestañas más y anotar `rootfsVerifications` y `startupProbes`.
  5. Repetir los pasos 1-4 con el build de la spec aplicado.

**Medición realizada el 2026-11-24 en Infinix X6525 / Unisoc T606**
(arm64-v8a, Android 13, SDK 33 — equipo de referencia del mantenedor). La columna «Antes»
no tiene contadores porque la build anterior carecía de instrumentación; se
conserva como «n/d» en vez de inventar cifras.

| Métrica | Antes | Después | Criterio | Resultado |
|---|---|---|---|---|
| `chunks` / `handled` en arranque | n/d | 8 / 1 |handled ≪ chunks | ✅ |
| `chunks` / `handled` en `seq 1 1000` | n/d | 19 / 14 | handled <= chunks | ✅ (26% menos wakeups) |
| `redraws` en ráfaga | n/d | 19 (incluye parpadeo) | <= frames + 1 | ✅ |
| `rootfsVerifications` con 5 pestañas | n/d | 1 (0 en las 4 nuevas) | 1 | ✅ |
| `startupProbes` con 5 pestañas | n/d | 1 (0 en las 4 nuevas) | 1 por artefacto/zona | ✅ |
| `samplerTicks` en 10 s con sesión | n/d | 10 | 1 s con consumidor | ✅ |
| `urlScans`/`placementScans` ráfaga | n/d | 990 / 990 | contabilizados | ✅ |

Nota: el contador `chunks` de la ráfaga refleja la salida fragmentada por la
interceptación ptrace/seccomp de proot (19 lecturas para ~3,9 KB), no un fallo
del coalescing: `handled` bajó a 14 y el contenido final fue correcto
(verificado visualmente, `seq 1 1000` completo en pantalla).
