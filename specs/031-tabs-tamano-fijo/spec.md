# Spec 031 — Tamaño fijo de los tabs de sesión

Estado: cerrada (2026-11-25, verificada en dispositivo)

## Contexto y objetivo

`SessionTabs` usa `SecondaryScrollableTabRow` sin ancho fijo: Material 3 mide cada pestaña según
su contenido y reparte el espacio sobrante, así que una pestaña «Session 1» y otra «Gestor de
archivos» salen con anchos distintos. Esto deja la topbar irregular y hace que el indicador y el
botón de cierre se desplacen al cambiar de nombre.

Se busca dar a cada pestaña un ancho constante de 120 dp, manteniendo el scroll horizontal y el
comportamiento del indicador.

## Usuarios

- Usuario con varias sesiones (terminal, gestor de archivos, X11) que quiere una fila de pestañas
  uniforme y predecible.
- Usuario con nombres de sesión largos que quiere que no desplacen a los demás.

## Historias de usuario

- HU-1. Como usuario, quiero que todas las pestañas tengan el mismo tamaño para que la topbar sea
  estable al crear o cerrar sesiones.
- HU-2. Como usuario, quiero que un nombre largo no ensanche su pestaña ni empuje a las demás.
- HU-3. Como usuario con muchas pestañas, quiero seguir desplazándome por la fila.

## Definiciones

- **Ancho fijo**: 120 dp por pestaña, medidos en el eje horizontal; la altura la fija Material 3.
- **Nombre largo**: cualquier texto que no cabe en el área de texto de 120 dp tras el icono y el
  botón de cierre; se recorta con elipsis.

## Requisitos funcionales

- RF-1: CADA pestaña de sesión mide 120 dp de ancho, con independencia del nombre de la sesión o
  del número de pestañas abiertas.
- RF-2: SI el nombre de la sesión no cabe en 120 dp, ENTONCES EL SISTEMA lo recorta con elipsis
  sin dejar de mostrar el icono de tipo de sesión ni el botón de cierre.
- RF-3: CUANDO el número de pestañas supera el ancho disponible, EL SISTEMA permite desplazar la
  fila horizontalmente sin cambiar el ancho de cada pestaña.
- RF-4: EL SISTEMA mantiene el indicador de la pestaña activa y el divisor inferior alineados con
  la pestaña seleccionada.

## Requisitos no funcionales

- RNF-1: No se añaden dependencias; `SecondaryScrollableTabRow.minTabWidth` y `Modifier.width`
  ya están en Material 3 / Compose Foundation.
- RNF-2: No hay lógica de negocio nueva; el cambio es de composición y no requiere tests JUnit
  nuevos.
- RNF-3: No se añaden strings; se reutilizan los existentes.
- RNF-4: El único gate es `./gradlew test` (más `assembleDebug`).

## Casos límite

- Una sola pestaña: sigue midiendo 120 dp y no estira para ocupar toda la topbar.
- Nombre vacío: se muestra el nombre de la aplicación, recortado si hiciera falta.
- Varias pestañas en vista dividida: el ancho fijo se aplica por igual a cada pestaña de la fila.
- Rotación: el ancho es en dp, por lo que se mantiene al cambiar de densidad o orientación.

## Fuera de alcance

- Cambiar la altura de la fila de pestañas (ya es fija en Material 3).
- Sustituir `SecondaryScrollableTabRow` por un `TabRow` no desplazable.
- Tocar las pestañas del gestor de archivos (`PrimaryTabRow` en `FileManagerScreen`).
- Cambiar los iconos, el botón de cierre o los colores.

## Criterios de finalización

- `./gradlew test` y `./gradlew assembleDebug` en verde.
- Verificado en dispositivo: dos pestañas con nombres de distinta longitud miden lo mismo, los
  nombres largos se recortan con elipsis, la fila se desplaza con varias pestañas y el indicador
  sigue a la pestaña activa.
- `MEMORY.md` actualizado con el cierre de la spec.

## Dudas abiertas

Ninguna. El ancho de 120 dp y la conservación del scroll horizontal fueron confirmados por el
usuario el 2026-11-25.
