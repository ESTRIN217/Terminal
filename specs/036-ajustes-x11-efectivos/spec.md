# Spec 036 — Ajustes X11 efectivos en la pestaña integrada

Estado: **cerrada (2026-11-27; implementada y verificada en dispositivo)**

## Contexto y objetivo

La spec 017 añadió una pantalla Compose que lee y escribe las preferencias del
servidor X11 (lorie) y verificó que persisten. Una revisión posterior del código
(2026-11-26) mostró que cuatro de esos ajustes solo los consume
`MainActivity`, la actividad del servidor independiente, que la app no abre:

- `fullscreen` y `forceOrientation` no se aplican en la pestaña X11 integrada.
- `showAdditionalKbd` no gobierna la barra de teclas de Compose, que depende de
  otra preferencia de la app.
- `touchMode` solo lo usa `TouchInputHandler`, que pertenece al flujo
  independiente; la pestaña integrada envía eventos táctiles crudos a XInput2.

Además, la resolución y la escala se aplican al crear la vista, pero el listener
de preferencias no recalcula el viewport como sí hace el standalone.

Objetivo: que los ajustes que se pueden aplicar en la pestaña integrada surtan
efecto real, retirar de la UI el que no se puede aplicar sin rehacer la entrada
táctil nativa, y corregir la afirmación de verificación de la spec 017.

## Usuarios

- Usuario de la pestaña X11: quiere que pantalla completa, orientación y teclas
  adicionales hagan lo que dice la pantalla de ajustes.
- Usuario de terminal: quiere que sus ajustes de teclas no cambien por tener
  una pestaña X11 abierta.
- Mantenedor: quiere que la documentación no afirme efectos que el código no
  produce.

## Historias de usuario

- HU-1. Como usuario de X11, quiero que «Pantalla completa» oculte las barras
  del sistema mientras la pestaña X11 esté activa y que vuelvan al salir.
- HU-2. Como usuario de X11, quiero que la orientación forzada gire la pantalla
  y que al volver a una pestaña normal se restaure la orientación automática.
- HU-3. Como usuario de X11, quiero que «Teclado adicional» muestre u oculte la
  barra de teclas de la pestaña X11 sin afectar a las pestañas de terminal.
- HU-4. Como usuario, quiero que cambiar resolución o escala se vea en la
  pestaña X11 abierta sin reiniciarla.
- HU-5. Como usuario, quiero que un ajuste que no funciona en la pestaña
  integrada no se ofrezca como si funcionara.
- HU-6. Como mantenedor, quiero que la spec 017 diga claramente qué se verificó.

## Definiciones

- **Pestaña integrada**: sesión X11 dentro de `TermuxComposeActivity` (spec 014).
- **Servidor independiente**: actividad `MainActivity` de lorie, no lanzada desde
  la UI de esta app.
- **Efecto real**: el valor persistido cambia el comportamiento de la pestaña
  integrada, no solo el estado de la pantalla de ajustes.

## Requisitos funcionales (EARS)

- RF-1: MIENTRAS la pestaña activa es X11 y `fullscreen` está activo, EL SISTEMA
  oculta las barras del sistema de la ventana; CUANDO se activa otra pestaña o
  se desactiva el ajuste, EL SISTEMA vuelve a mostrarlas.
- RF-2: MIENTRAS la pestaña activa es X11, EL SISTEMA aplica la orientación
  elegida (auto, portrait, landscape, reverse portrait, reverse landscape);
  CUANDO se activa otra pestaña, EL SISTEMA restaura la orientación
  automática.
- RF-3: CUANDO la pestaña activa es X11, EL SISTEMA muestra la barra de teclas
  según `showAdditionalKbd` en lugar de según la preferencia global de la app;
  CUANDO la pestaña activa no es X11, EL SISTEMA usa la preferencia global como
  hasta ahora.
- RF-4: EL SISTEMA retira de la pantalla de ajustes X11 el control de «Modo de
  entrada táctil» y muestra en su lugar un texto que explica que la pestaña
  integrada usa toque directo; EL SISTEMA no modifica el valor persistido de
  `touchMode`. **Enmienda 2026-11-27 (spec 038):** el control se restaura y los
  tres modos pasan a estar soportados con gestos básicos; esta RF queda
  superada por la spec 038.
- RF-5: CUANDO cambia cualquier preferencia X11 mientras hay una pestaña
  conectada, EL SISTEMA recalcula el viewport de la vista para que resolución y
  escala se apliquen sin reiniciar la pestaña.
- RF-6: EL SISTEMA corrige la spec 017 para indicar que la verificación en
  dispositivo cubrió persistencia y estado de la UI, no el efecto en la pestaña
  integrada de los cuatro ajustes citados.
- RF-7: CUANDO se cambia un ajuste X11 desde la pantalla de ajustes y se vuelve
  a la app, EL SISTEMA refleja el nuevo estado sin recrear la actividad ni
  perder las sesiones abiertas.

## Requisitos no funcionales

- RNF-1 (regla 3): el mapeo de orientación y las reglas de visibilidad van en
  una función pura con tests JUnit sin Android; la UI solo aplica el resultado.
- RNF-2 (regla 1): cero dependencias nuevas.
- RNF-3 (regla 6): el texto de limitación y cualquier etiqueta nueva salen de
  `strings.xml` en EN, `values-es-rVE` y `values-pt-rBR`.
- RNF-4 (regla 5): no se cambia ninguna clave de preferencias ni se reescribe
  el valor de `touchMode`; `Prefs` sigue siendo la única vía de lectura/escritura.
- RNF-5: `./gradlew test`, `./gradlew :filemanager:test` y
  `./gradlew assembleDebug` en verde.

## Casos límite

- Sin pestaña X11 o pestaña X11 desconectada: las barras y la orientación siguen
  las reglas normales de la app.
- Rotación del dispositivo mientras la orientación está forzada: la actividad
  no se recrea por el cambio de preferencia, solo por el cambio real de
  configuración.
- Cambiar `showAdditionalKbd` con una pestaña de terminal activa: la barra de
  teclas de terminal no se ve afectada.
- Preferencia X11 con valor desconocido: se usa la orientación automática y el
  estado de la barra de la preferencia global.
- Múltiples pestañas X11: el efecto sigue a la pestaña activa, no al número de
  pestañas abiertas.

## Fuera de alcance (explícito)

- Rehacer el reenvío táctil para los tres modos (`touchMode`) en la vía
  integrada; quedan para una spec futura con trabajo nativo.
- Lanzar o modificar el `MainActivity`/`LoriePreferences` independiente.
- Cambiar los otros ajustes X11 que ya funcionan en vivo.
- Añadir ajustes nuevos.

## Criterios de finalización

- Spec, plan y tareas aprobados y ejecutados en orden; spec 017 corregida.
- Tests rojos → verdes de la lógica pura; build y tests en verde.
- Verificación en dispositivo: fullscreen oculta barras y las restaura,
  orientación gira y se restaura, teclas extra siguen `showAdditionalKbd` solo
  en X11, resolución/escala cambian en vivo y el texto de limitación táctil se
  muestra.
- `MEMORY.md` actualizado.
