# Spec 026 — Rendimiento percibido: menos redraws y arranque más ligero

Estado: **cerrada (2026-11-24; implementada y verificada en dispositivo Infinix
X6525 / Unisoc T606, arm64-v8a / Android 13)**. Clarificación cerrada: latencia de salida de 1
frame, sampler de `/proc` a 2 s sin consumidor y buffer de pty de 16 KiB. RF-3
está diferido a la spec 027 (que a su vez fue revertida en dispositivo; ver su
spec). Plan, tareas y tabla de medición en `plan.md` y `tasks.md`.

## Contexto y objetivo

La fluidez de la terminal no está limitada por la emulación ni por PRoot, sino
por el camino de salida: cada bloque de bytes del guest provoca un aviso al hilo
principal y un repintado completo de la rejilla, y el parpadeo del cursor
provoca otro repintado completo. En salidas que "gotean" (logs, `ping`, `tail -f`)
esto puede superar la frecuencia de refresco y generar jank, aunque el trabajo
útil sea mínimo.

Además, cada pestaña nueva repite trabajo ya hecho: verificación byte-a-byte del
rootfs, sondeos de ficheros inmutables y construcción de binds. Un muestreador de
`/proc` a 1 Hz mantiene I/O de fondo mientras haya una pestaña proot abierta.

Objetivo: reducir el número de repintados completos y el trabajo repetido por
sesión, sin cambiar el comportamiento visible ni añadir dependencias, dejando
para specs futuras los cambios profundos en el código nativo de PRoot y en el
motor de renderizado.

## Usuarios

- Usuarios de la terminal (rootfs Debian) que ejecutan comandos con salida
  continua o abren varias pestañas en dispositivos modestos.
- El mantenedor, que valida en dispositivo (Infinix X6525 / Unisoc T606).
- Usuarios con accesibilidad activa (TalkBack), hoy penalizados por la
  construcción de la descripción completa de pantalla en cada chunk.

## Historias de usuario

- HU-1. Como usuario, quiero que una ráfaga de salida se pinte como máximo una
  vez por frame, para que la terminal no se atasque con logs.
- HU-2. Como usuario, quiero que el parpadeo del cursor no repinte toda la
  pantalla, para ahorrar batería y evitar tirones.
- HU-3. Como usuario, quiero que abrir pestañas no repita la verificación del
  rootfs, para que la apertura sea inmediata.
- HU-4. Como usuario, quiero que las funciones desactivadas (hipervínculos,
  imágenes) no consuman CPU por frame, para conservar batería.
- HU-5. Como mantenedor, quiero contadores de diagnóstico y mediciones antes/
  después, para verificar la mejora en lugar de suponerla.

## Definiciones

- **Redraw completo.** Operación que vuelve a pintar todas las filas y columnas
  de la rejilla visible.
- **Frame.** Intervalo de refresco del display (vsync), ~16 ms a 60 Hz.
- **Chunk.** Bloque de bytes leído del pty en una sola operación de lectura.
- **Trailing edge.** Garantía de que el último chunk recibido antes de estabilizar
  la salida queda reflejado en el frame final, aunque se descarten intermedios.
- **Consumidor del overlay.** Sesión que necesita los snapshots de `/proc`
  (p. ej. un monitor de CPU); no toda pestaña proot lo necesita.

## Requisitos funcionales

- **RF-1 (instrumentación):** EL SISTEMA expondrá, tras un flag de diagnóstico
  por logcat, contadores de redraws completos, tiempo de render por frame, chunks
  de salida recibidos, wakeups del pty y verificaciones de arranque. El flag no
  creará texto visible nuevo ni preferencias nuevas.
- **RF-2 (coalescing de salida):** CUANDO lleguen varios chunks del guest dentro
  del mismo frame, EL SISTEMA realizará como máximo un redraw completo por frame
  y garantizará el trailing edge. Verificable: con 1000 líneas emitidas en ráfaga,
  `redraws <= frames_transcurridos + 1` y el contenido final coincide con la
  salida producida.
- **RF-3 (parpadeo) — DIFERIDO A SPEC 027.** No entra en el alcance de esta spec:
  un repintado realmente aislado del cursor exige refactorizar los dos bucles de
  renderizado y tocar el estado de parpadeo de Compose, con riesgo de regresión
  visual. Se traslada, con su criterio original, a
  `specs/027-repintado-cursor/spec.md`:
  *MIENTRAS el cursor parpadee y no haya salida, EL SISTEMA no incrementará el
  contador de redraws completos. Verificable: 10 s de parpadeo con salida
  detenida → delta de redraws completos = 0.*
- **RF-4 (estado de UI no visual):** CUANDO cambie el título de sesión, el drawer
  o la visibilidad del teclado sin que cambien los colores efectivos, EL SISTEMA
  no reescribirá la paleta ni incrementará el contador de redraws. Verificable:
  20 alternancias de drawer → delta de redraws = 0.
- **RF-5 (funciones desactivadas):** SI el ajuste de hipervínculos está off, EL
  SISTEMA no calculará fingerprints de URL; SI el ajuste de imágenes está off, EL
  SISTEMA no escaneará placements de imagen. Verificable: ambos contadores a cero
  durante 5 s de salida con las dos preferencias desactivadas.
- **RF-6 (arranque por proceso):** CUANDO se abran varias pestañas en el mismo
  proceso, EL SISTEMA ejecutará la verificación byte-a-byte del rootfs como máximo
  una vez por proceso, y otra vez tras un upgrade de rootfs. Verificable: 5
  pestañas → contador de verificaciones = 1.
- **RF-7 (sondeos inmutables):** EL SISTEMA no repetirá, en cada sesión nueva del
  mismo proceso, los sondeos de existencia de ficheros inmutables (shim linkfix,
  zona horaria del guest). Verificable: 5 pestañas → contador de sondeos = 1.
- **RF-8 (muestreo de `/proc`):** MIENTRAS no haya consumidor visible del overlay,
  EL SISTEMA muestreará con periodo de 2 s; CUANDO aparezca un consumidor, EL
  SISTEMA reanudará el periodo de 1 s. Verificable: en 10 s sin consumidor,
  ticks <= 5, y los datos leídos al abrir un monitor siguen siendo correctos.
- **RF-9 (pty):** CUANDO el guest emita una ráfaga de salida, EL SISTEMA agrupará
  las notificaciones al hilo principal usando un buffer de 16 KiB sin perder
  bytes. Verificable: test JUnit del agrupador puro + reducción de wakeups >= 50%
  frente a la línea base.
- **RF-10 (tests):** Toda lógica extraíble de estos requisitos tendrá test JUnit
  que corre sin Android, y `./gradlew test` estará en verde antes de cerrar cada
  tarea.

## Requisitos no funcionales

- Sin dependencias nuevas (constitución §1).
- Ningún dato del usuario se borra ni se sobrescribe (constitución §5).
- Sin literales de UI nuevos: instrumentación solo por `Logger` (constitución §6).
- Latencia añadida máxima en la salida: un frame (~16 ms). La entrada de teclado
  no añadirá latencia perceptible.
- Incremento de memoria por sesión acotado a los buffers del pty (16 KiB).
- Las preferencias existentes conservan sus claves y significado.

## Casos límite

- El último chunk previo al cierre de la sesión debe quedar pintado antes del
  cleanup.
- Salida continua por encima de 60 fps: las notificaciones no pueden acumularse
  sin límite; debe existir backpressure.
- Cambio de tema con sesiones activas: la paleta solo se reaplica si los colores
  efectivos cambiaron.
- Upgrade del rootfs: invalida la caché de verificación de RF-6.
- Split de paneles: el agrupador es por panel, nunca global.
- Sin seccomp disponible (`PROOT_NO_SECCOMP`): esta spec no altera ese camino.

## Fuera de alcance

- Cambios en el código C de PRoot (sysnums traceados, `FILTER_SYSEXIT`, tabla de
  bindings, `-flto`/`-O3`, `--kill-on-exit`) → spec futura (Fase 3).
- Repintado aislado del cursor (RF-3) → spec 027.
- Dirty rects generales, caché de glyphs, fast path ASCII, batching de IME,
  rebuild de `TerminalRow` en resize → spec futura (Fase 2).
- Cambios de `targetSdk`, `minSdk`, rootfs, tema o textos visibles.
- Cambios en el módulo `filemanager`.

## Criterios de finalización

- Todos los RF verificados con los contadores de RF-1 y con tests JUnit.
- Mediciones antes/después en dispositivo documentadas en `plan.md`.
- `./gradlew test` y `./gradlew :filemanager:test` en verde.
- `MEMORY.md` actualizado al cerrar cada fase (skill SDD).

## Decisiones cerradas en clarificación (2026-11-23)

- RF-2: se acepta hasta un frame (~16 ms) de latencia añadida en la salida a
  cambio del coalescing; el trailing edge evita pérdida de contenido.
- RF-8: el muestreador se **espacia a 2 s** sin consumidor (no se suspende),
  para que un monitor recién abierto no muestre datos viejos.
- RF-9: buffer y cola del pty de **16 KiB**, como equilibrio entre wakeups y
  latencia interactiva.
