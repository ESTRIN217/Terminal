# Spec 038 — Modo de entrada táctil en la pestaña X11

Estado: **cerrada (2026-11-27; implementada y verificada en dispositivo en los tres modos)**

## Contexto y objetivo

La spec 036 retiró el control de «Modo de entrada táctil» porque en la pestaña
X11 integrada solo se reenviaban eventos táctiles crudos a XInput2 y el
`TouchInputHandler` de lorie pertenece al servidor independiente. La pestaña ya
crea un `InputEventSender` contra `LorieView`, capaz de inyectar eventos de
ratón absolutos y relativos, así que los tres modos se pueden ofrecer con
gestos básicos sin refactorizar el standalone.

Objetivo: que `touchMode` vuelva a ser configurable y surta efecto en la pestaña
integrada, manteniendo el modo directo actual y añadiendo simulado y trackpad.

## Usuarios

- Usuario que prefiere tocar para hacer clic (simulado).
- Usuario que prefiere arrastrar relativamente como en un touchpad (trackpad).
- Usuario que quiere toque directo multidedo (directo, comportamiento actual).
- Mantenedor que quiere que los modos sean lógica pura y verificable.

## Historias de usuario

- HU-1. Como usuario, quiero volver a ver el selector de modo táctil en Ajustes
  X11.
- HU-2. Como usuario de trackpad, quiero mover el puntero con el dedo y que un
  toque haga clic.
- HU-3. Como usuario, quiero que cambiar de modo se aplique en la pestaña ya
  conectada, sin reiniciarla.
- HU-4. Como mantenedor, quiero que la clasificación de gestos tenga tests sin
  Android.

## Definiciones

- **Directo**: eventos XInput2 touch begin/update/end tal como hoy.
- **Simulado**: un dedo se traduce a puntero absoluto con botón izquierdo.
- **Trackpad**: el desplazamiento del dedo se traduce a movimiento relativo;
  un toque es clic izquierdo y un gesto de dos dedos es rueda.

## Requisitos funcionales (EARS)

- RF-1: EL SISTEMA muestra en Ajustes X11 el selector de modo con las tres
  opciones existentes (Trackpad, Toca para mover, Directo), con textos de
  recursos.
- RF-2: CUANDO el modo es Directo, EL SISTEMA reenvía los eventos táctiles
  crudos a XInput2 como hasta ahora.
- RF-3: CUANDO el modo es Simulado, EL SISTEMA envía al servidor un evento de
  botón izquierdo al bajar el dedo, movimientos absolutos al arrastrar y la
  suelta del botón al levantar.
- RF-4: CUANDO el modo es Trackpad, EL SISTEMA envía movimientos relativos al
  arrastrar, un clic izquierdo en un toque corto sin desplazamiento y rueda en
  un gesto vertical de dos dedos.
- RF-5: CUANDO cambia `touchMode` con una pestaña conectada, EL SISTEMA aplica
  el nuevo modo sin reiniciar la pestaña y reinicia el estado del gesto.
- RF-6: CUANDO `scaleTouchpad` está activo en modo trackpad y la resolución no
  es nativa, EL SISTEMA escala los deltas con el factor de escala de pantalla.
- RF-7: EL SISTEMA no modifica ninguna preferencia nueva ni escribe archivos;
  reutiliza `touchMode`, `scaleTouchpad` y `displayScale`.
- RF-8: EL SISTEMA mantiene fuera de alcance stylus, gamepad, Dex y captura de
  puntero, y lo indica con texto honesto en la pantalla X11.

## Requisitos no funcionales

- RNF-1 (regla 3): mapeo de modo, clasificación de gestos y escalado van en
  funciones puras con tests JUnit sin Android.
- RNF-2 (regla 1): cero dependencias nuevas.
- RNF-3 (regla 6): la etiqueta reformulada de limitación y cualquier texto
  nuevo salen de `strings.xml` en los tres idiomas.
- RNF-4 (regla 5): no se reescriben claves existentes ni archivos del usuario.
- RNF-5: `./gradlew test`, `./gradlew :filemanager:test` y
  `./gradlew assembleDebug` en verde.

## Casos límite

- Cambio de modo con el dedo apuntando: se descarta el gesto en curso y no se
  envía una suelta huérfana.
- Multi-touch en modo simulado: se ignora el segundo dedo.
- Toque muy corto con jitter mínimo: se considera tap, no arrastre.
- Pestaña desconectada: no se envía nada al servidor.

## Fuera de alcance (explícito)

- Stylus, gamepad, Samsung DeX y pointer capture.
- Refactorizar `TouchInputHandler` ni lanzar `MainActivity`.
- Cambiar el comportamiento de las teclas extra o del teclado X11.

## Criterios de finalización

- Spec, plan y tareas aprobados y ejecutados; spec 036 corregida.
- Tests puros en rojo → verde; build y tests en verde; grep de literales limpio.
- Verificación en dispositivo: los tres modos cambian en vivo, directo sigue
  multidedo, simulado hace clic y trackpad mueve/hace clic sin crash.
- `MEMORY.md` actualizado.
