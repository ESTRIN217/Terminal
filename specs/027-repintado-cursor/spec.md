# Spec 027 — Repintado aislado del cursor

Estado: **revertida en dispositivo (2026-11-24)**. RF-3 trasladado desde la spec
026. La verificación en hardware encontró una regresión visual y el cableado
fue revertido; las clases puras (`CursorCellBounds`, `CursorBlinkPolicy`) quedan
como base probada para un rediseño. Plan, tareas y evidencia en `plan.md` y
`tasks.md`.

## Contexto y objetivo

La spec 026 redujo el número de repintados completos a uno por frame para la salida
del guest. Queda un caso separado: el parpadeo del cursor sigue provocando un
repintado completo de la rejilla, aunque no haya salida nueva y solo cambie una
celda.

Un repintado completo implica recorrer todas las filas y columnas, medir y dibujar
cada run de texto, resolver estilos, hipervínculos, selección y colocaciones de
imagen. Hacer todo eso una vez por periodo de parpadeo es trabajo innecesario,
especialmente en dispositivos modestos.

El objetivo es que el parpadeo solo repinte la celda del cursor, en el
renderizador por defecto y en el renderizador Compose opcional, sin alterar lo que
se ve: el carácter bajo el cursor, su estilo, la selección, los hipervínculos y
las imágenes deben seguir siendo idénticos.

Esta spec se separó de la 026 porque el cambio no es un quick win: los dos bucles
de renderizado son monolíticos y empiezan pintando el fondo completo. Requiere un
diseño propio y una validación visual cuidadosa.

## Usuarios

- Usuarios de la terminal que dejan abierta una sesión inactiva con el cursor
  parpadeando.
- Usuarios con dispositivos modestos o sensibles al consumo de batería.
- El mantenedor, que valida en dispositivo (Infinix X6525 / Unisoc T606).

## Historias de usuario

- HU-1. Como usuario, quiero que el parpadeo del cursor no repinte toda la
  pantalla, para ahorrar CPU y batería cuando la terminal está inactiva.
- HU-2. Como usuario, quiero que el carácter bajo el cursor y su estilo se
  conserven en ambos estados del parpadeo, para no ver parpadeos extraños.
- HU-3. Como mantenedor, quiero poder medir cuántos repintados completos se
  producen durante el parpadeo, para verificar la mejora.

## Definiciones

- **Redraw completo.** Operación que recorre y pinta todas las filas y columnas
  de la rejilla visible.
- **Redraw de cursor.** Operación que únicamente restaura la celda del cursor y
  pinta el indicador del cursor en su estado actual.
- **Renderizador por defecto.** El que se usa salvo que el usuario active el
  renderizador Compose experimental.
- **Renderizador Compose.** La ruta opcional que pinta la terminal desde un
  lienzo de Compose.

## Requisitos funcionales

- **RF-1 (parpadeo sin redraw completo):** MIENTRAS el cursor parpadee y no haya
  salida, EL SISTEMA no incrementará el contador de redraws completos.
  Verificable: 10 s de parpadeo con salida detenida → delta de redraws completos
  = 0.
- **RF-2 (restauración de la celda):** CUANDO el cursor pase de visible a
  invisible, EL SISTEMA restaurará el carácter, el color y el estilo de la celda
  tal como eran antes de pintar el cursor. Verificable: comparación pixel a pixel
  del área de la celda entre el estado sin cursor y el estado restaurado.
- **RF-3 (ambas rutas):** EL SISTEMA cumplirá RF-1 y RF-2 tanto en el renderizador
  por defecto como en el renderizador Compose opcional.
- **RF-4 (salida y cursor):** CUANDO llegue salida nueva mientras el cursor
  parpadea, EL SISTEMA hará un redraw completo normal que incluirá el cursor en
  su estado actual, sin repintados duplicados.
- **RF-5 (instrumentación):** EL SISTEMA distinguirá en sus contadores entre
  redraws completos y redraws de cursor, para que RF-1 sea verificable.

## Requisitos no funcionales

- Sin dependencias nuevas (constitución §1).
- Sin cambios en el comportamiento visible del cursor: forma (bloque, barra,
  subrayado), color y ritmo de parpadeo se conservan.
- Sin cambios en `strings.xml` ni en preferencias existentes.
- Cobertura con tests JUnit para la lógica pura que se extraiga (constitución §4).

## Casos límite

- Cursor sobre un carácter ancho (dos celdas): se restauran ambas mitades.
- Cursor sobre una celda cubierta por una colocación de imagen: se conserva la
  imagen.
- Cursor dentro de una selección de texto o de un hipervínculo: se conservan el
  resaltado y el subrayado.
- Cursor en la última fila o columna visible, y en una vista dividida con el
  panel inactivo.
- Cursor desactivado (`?25l`) o parpadeo desactivado por preferencia: no se debe
  repintar nada por parpadeo.
- Cambio de tamaño de fuente o de rejilla mientras el cursor parpadea.

## Fuera de alcance

- Reducción de redraws por salida del guest (spec 026).
- Caché de glyphs, fast path ASCII y batching de IME (Fase 2).
- Cambios en el código nativo de PRoot.

## Criterios de finalización

- RF-1 a RF-5 verificados en ambos renderizadores y en dispositivo.
- Documentación visual antes/después de la celda del cursor en los casos límite.
- `./gradlew test` en verde y `MEMORY.md` actualizado.

## Revertido en dispositivo (2026-11-24)

Prueba en **Infinix X6525 / Unisoc T606** (arm64-v8a, Android 13) con
`seeded_terminal_cursor_blink_rate=800`:

1. Con la ruta de celda activa (`render(..., cursorOnly=true)` y
   `postInvalidateOnAnimation(Rect)`), la pantalla del terminal quedó
   **completamente en blanco** desde el arranque y tras ejecutar
   `seq 1 1000`, aunque los contadores confirmaban salida (`chunks=19`,
   `handled=14`).
2. Con el parpadeo desactivado (`rate=0`), el contenido se veía correcto.
3. Tras revertir el cableado a invalidación completa + render completo y
   reactivar `rate=800`, el contenido volvió a verse correcto.

Causa: en este hardware la invalidación parcial del rectángulo no conserva el
resto de la vista; el frame de celda borra la pantalla. El mismo riesgo aplica
al canvas Compose.

Consecuencia: **RF-1 no se cumple** y el código `cursorOnly` queda durmiente en
ambos renderers (nunca se llama con `true`). Hace falta otro diseño —p. ej. una
vista overlay para el cursor, o conservar un bitmap del último frame— en una
spec futura. `CursorCellBounds` y `CursorBlinkPolicy` se conservan con sus tests.

## Decisiones cerradas en clarificación (2026-11-23)

- RF-2: se admite **un único redraw completo** al detenerse el parpadeo para
  garantizar la restauración de la celda; no es un coste por tick.
- RF-3: ambos renderers **comparten el cálculo de la celda** del cursor, aunque
  cada uno conserve su motor de pintado de runs.
