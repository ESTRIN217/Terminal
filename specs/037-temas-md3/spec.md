# Spec 037 — Temas de la aplicación y del terminal

Estado: **cerrada (2026-11-27; implementada y verificada en dispositivo con los diez temas)**

## Contexto y objetivo

Hoy la app usa un único tema Material 3 Expressive con color dinámico en API
31+, y el terminal usa una paleta derivada de los tokens del tema o, si el
usuario lo activa, la paleta de `~/.termux/colors.properties`. El usuario pidió
una lista concreta de temas que debe poder elegir desde Apariencia.

Objetivo: ofrecer diez temas que cambien a la vez los colores de la interfaz y
la paleta del terminal, conservando la opción personalizada existente y sin
escribir archivos del usuario.

## Usuarios

- Usuario que quiere que la app y el terminal usen la misma estética.
- Usuario de AMOLED que quiere fondo negro puro para ahorrar batería.
- Usuario que ya tiene `~/.termux/colors.properties` y quiere conservarlo.
- Mantenedor que quiere temas verificables sin depender de archivos ni de la
  paleta del sistema.

## Historias de usuario

- HU-1. Como usuario, quiero elegir un tema desde Apariencia y verlo aplicado
  al instante en la interfaz y en el terminal.
- HU-2. Como usuario, quiero que mi elección sobreviva a una rotación y a un
  reinicio de la app.
- HU-3. Como usuario de AMOLED, quiero un tema con fondo negro puro.
- HU-4. Como usuario con palette personalizada, quiero que esa paleta siga
  mandando en el terminal aunque elija otro tema para la interfaz.
- HU-5. Como mantenedor, quiero que los colores de cada tema sean datos puros
  con tests, no literales repartidos por la UI.

## Definiciones

- **Tema**: par formado por una paleta Material 3 (colores de la app) y,
  opcionalmente, una paleta terminal de 16 colores indexed.
- **Tema dinámico**: «MD3 Expressive», que conserva el color de fondo de
  pantalla en API 31+ y la paleta derivada del tema en el terminal.
- **Esquema personalizado**: el contenido válido de `~/.termux/colors.properties`,
  activado por el ajuste existente «Esquema de color personalizado».

## Requisitos funcionales (EARS)

- RF-1: EL SISTEMA ofrece en Apariencia los temas MD3 Expressive, Light, Tokyo
  Night, Dracula, One Dark, Nord, Solarized Dark, Monokai, GitHub Dark y Black
  (AMOLED), con sus nombres tomados de los recursos de idioma.
- RF-2: CUANDO el usuario elige un tema, EL SISTEMA aplica sus colores a la
  interfaz Material 3 y su paleta al terminal sin recargar la actividad ni
  perder sesiones.
- RF-3: CUANDO el tema elegido es MD3 Expressive, EL SISTEMA mantiene el color
  dinámico en API 31+ y la paleta del terminal derivada de los tokens del tema.
- RF-4: CUANDO el tema elegido es Black (AMOLED), EL SISTEMA usa `#000000`
  como fondo de la interfaz y del terminal.
- RF-5: MIENTRAS el ajuste «Esquema de color personalizado» esté activo y el
  archivo sea válido, EL SISTEMA usa esa paleta en el terminal; el tema elegido
  sigue gobernando los colores de la interfaz.
- RF-6: CUANDO el valor persistido del tema es desconocido o está vacío, EL
  SISTEMA usa MD3 Expressive sin fallar.
- RF-7: CUANDO se rota la pantalla o se reinicia la app, EL SISTEMA conserva el
  tema elegido.
- RF-8: SI el archivo de colores personalizado desaparece o es inválido, EL
  SISTEMA usa la paleta del tema elegido sin borrar ni reescribir el archivo.

## Requisitos no funcionales

- RNF-1 (regla 3): los datos de los temas, la selección de paleta y el fallback
  viven en una capa pura con tests JUnit sin Android.
- RNF-2 (regla 1): cero dependencias nuevas; se usan los tokens M3 ya presentes.
- RNF-3 (regla 6): los diez nombres y cualquier texto visible salen de
  `strings.xml` en EN, `values-es-rVE` y `values-pt-rBR`.
- RNF-4 (regla 5): no se crea, borra ni sobrescribe `colors.properties`; se
  añade una clave nueva sin tocar las existentes.
- RNF-5: `./gradlew test`, `./gradlew :filemanager:test` y
  `./gradlew assembleDebug` en verde.

## Casos límite

- API < 31: MD3 Expressive usa el esquema expressive claro / oscuro actual, sin
  color dinámico.
- Paleta personalizada con menos de 16 colores o formato inválido: se ignora y
  se usa la del tema, con log through `Logger`.
- Tema claro con terminal: la paleta derivada del tema usa primer plano oscuro.
- Cambio de tema con una pestaña X11 abierta: la interfaz cambia; el display X
  no se reinicia.

## Fuera de alcance (explícito)

- Editor de paletas ni escritura de `colors.properties`.
- Temas nuevos distintos de los diez listados.
- Cambiar la fuente, el tamaño o el renderer.

## Criterios de finalización

- Spec, plan y tareas aprobados y ejecutados en orden.
- Tests rojos → verdes de la capa pura; build y tests en verde; grep de
  literales limpio.
- Verificación en dispositivo de los diez temas en ajustes y terminal, con
  AMOLED y con palette personalizada activa.
- `MEMORY.md` actualizado.
