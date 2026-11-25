# Spec 029 — Reubicación de controles: topbar, drawer y extrakeys

Estado: cerrada (2026-11-25, verificada en dispositivo)

## Contexto y objetivo

La barra superior de `TermuxMainScreen` concentra cinco acciones: hamburguesa (abrir drawer),
pestañas de sesión, dividir pantalla, nueva sesión (`+`) y «More». El resultado es una fila
cargada en pantallas estrechas y con acciones que compiten con las pestañas.

Se busca dejar en la topbar únicamente las pestañas, mover la hamburguesa, «More» y «dividir
pantalla» a la barra de extrakeys como teclas configurables, y mover `+` al cajón lateral junto
al botón de teclado. Además, el separador horizontal que había quedado como llamada suelta debe
ser un separador real justo encima de la barra de extrakeys, y la fila de pestañas debe llevar su
propio separador inferior (ampliación pedida el 2026-11-25).

## Usuarios

- Usuario en móvil estrecho que quiere ver las pestañas sin iconos que estorben.
- Usuario que personaliza `extra-keys` en `termux.properties` y quiere decidir dónde están esas
  acciones.
- Usuario que abre/cierra sesiones desde el cajón lateral.

## Historias de usuario

- HU-1. Como usuario, quiero que la topbar solo muestre pestañas para tener más espacio y menos
  ruido visual.
- HU-2. Como usuario, quiero abrir el drawer, «More» y el dividir pantalla desde la barra de
  teclas para tener todas las acciones de sesión juntas.
- HU-3. Como usuario que personaliza teclas, quiero poder reordenar o quitar esas acciones para
  que mi configuración siga siendo la autoridad.
- HU-4. Como usuario, quiero crear una sesión nueva desde el cajón lateral junto al botón de
  teclado para no depender de la topbar.

## Definiciones

- **Tecla configurable**: entrada del JSON `extra-keys` que el parser de `ExtraKeysConfig`
  convierte en un botón; el usuario puede reordenarla, cambiar su `display`/`popup` o quitarla.
- **Tecla especial**: tecla configurable que no envía texto a la sesión sino que dispara una
  acción de la app (`KEYBOARD`, `DRAWER`, `PASTE`, `SCROLL` y, a partir de esta spec, `MORE` y
  `SPLIT`).
- **Separador**: `HorizontalDivider` de Material 3 colocado entre el contenido y la barra de
  extrakeys; aparece solo cuando la barra está visible.

## Requisitos funcionales

- RF-1: CUANDO hay sesiones abiertas, EL SISTEMA muestra en la topbar únicamente las pestañas,
  sin los botones de hamburguesa, dividir pantalla, nueva sesión ni «More».
- RF-2: CUANDO el usuario pulsa la tecla especial `DRAWER` de la extrakey, EL SISTEMA abre o
  cierra el cajón lateral, con cualquier tipo de pestaña activa (Terminal, FileManager o X11).
- RF-3: CUANDO el usuario pulsa la tecla especial `MORE` de la extrakey con una pestaña Terminal
  activa, EL SISTEMA abre la hoja «More»; SI la pestaña activa no es Terminal, ENTONCES EL
  SISTEMA no abre ninguna hoja.
- RF-4: CUANDO el usuario pulsa la tecla especial `SPLIT` de la extrakey, EL SISTEMA abre el
  selector de la segunda pestaña si hay más de una sesión y hay ancho para dos paneles, cierra
  la división si ya estaba activa, y no hace nada en los demás casos.
- RF-5: CUANDO el usuario pulsa «New session» en el cajón lateral, EL SISTEMA cierra el cajón y
  crea una sesión de terminal; EL SISTEMA muestra este ítem y el existente «Toggle Keyboard»
  como dos `NavigationDrawerItem` apilados en la parte inferior del cajón (decisión revertida
  el 2026-11-25: se descarta el `Row`).
- RF-6: EL SISTEMA incluye `DRAWER`, `MORE` y `SPLIT` en una página propia de la configuración
  por defecto de `extra-keys` —una sola fila de tres teclas— y les asigna un glifo, de modo que
  el usuario pueda reordenarlos o quitarlos editando `termux.properties`.
- RF-7: CUANDO el usuario pulsa una tecla especial `KEYBOARD`, EL SISTEMA alterna el teclado
  con cualquier tipo de pestaña activa; `PASTE` y `SCROLL` siguen actuando solo sobre una
  pestaña Terminal.
- RF-8: MIENTRAS la barra de extrakeys es visible, EL SISTEMA muestra un `HorizontalDivider`
  entre el contenido y la barra; CUANDO la barra está oculta, EL SISTEMA no muestra el separador.
- RF-9: EL SISTEMA muestra un separador horizontal bajo la fila de pestañas, con el color de
  contorno del tema, sin sustituir el indicador de pestaña activa.
- RF-10: CUANDO un arrastre horizontal hacia la derecha empieza dentro de una franja de 40 dp
  situada entre 16 dp y 56 dp del borde izquierdo de la pantalla y supera un umbral de 4 dp, EL
  SISTEMA abre el drawer; SI el arrastre empieza fuera de esa franja, va hacia la izquierda o el
  drawer ya está abierto, ENTONCES EL SISTEMA no abre el drawer. EL SISTEMA no ofrece gesto de
  cierre. La franja empieza a 16 dp porque los primeros píxeles del borde pertenecen al gesto
  «atrás» del sistema cuando la navegación por gestos está activa (verificado en dispositivo), y
  excluye los primeros 120 dp de altura para no cubrir las pestañas ni el hamburguesa del gestor
  de archivos (ampliación de la spec 030).

## Requisitos no funcionales

- RNF-1: No se añaden dependencias. `HorizontalDivider` ya existe en Material 3.
- RNF-2: La resolución de teclas especiales es una función pura con test JUnit que corre sin
  Android (constitución, principio 3).
- RNF-3: Todo texto visible sale de `strings.xml` en los tres locales; los glifos no son texto
  traducible y se definen en el mapa de display compartido.
- RNF-4: El único gate es `./gradlew test` (más `:filemanager:test`); no hay lint ni formatter.
- RNF-5: La decisión de abrir por gesto es una función pura (inicio, desplazamiento, ancho y
  umbral en px), testeable sin Android; el detector Compose solo traduce eventos a esa decisión.

## Casos límite

- Un `extra-keys` personalizado sin `DRAWER`/`MORE`/`SPLIT` no muestra esas acciones; el drawer
  sigue accesible por atajos de teclado (los gestos de borde del drawer están desactivados).
- Con modificado pegajoso activo, la tecla se expande como macro (`CTRL MORE`) y no se trata
  como tecla especial, igual que ocurre hoy con `CTRL DRAWER`.
- Sin suficiente ancho para dos paneles, `SPLIT` no abre el selector salvo que ya haya una
  división activa (que siempre se puede cerrar).
- Estilo `arrows-only`: `DRAWER`/`MORE`/`SPLIT` muestran su nombre en mayúsculas porque ese
  estilo no incluye el mapa de caracteres conocidos.
- Un arrastre vertical que empiece en la franja izquierda no abre el drawer: solo se acumula el
  componente horizontal hacia la derecha.
- Un toque simple dentro de la franja no consume el evento: la apertura exige superar el umbral
  de desplazamiento.
- Con el drawer abierto, el detector no actúa; el cierre sigue siendo por tecla `DRAWER`, Atrás o
  tocando el scrim.

## Fuera de alcance

- Añadir o quitar preferencias nuevas; los estilos y el parser de `extra-keys` no cambian.
- Hacer que el separador aparezca cuando la barra de extrakeys está oculta.
- Modificar `SessionTabs.kt` ni el indicador de pestañas (cambio local del usuario).
- Tests instrumentados o de UI Compose (no hay infraestructura en CI).
- Cambiar el comportamiento del `ExtraKeysView` clásico de `termux-shared` más allá del display.

## Criterios de finalización

- `./gradlew test` y `./gradlew :filemanager:test` en verde.
- `./gradlew assembleDebug` compila sin la llamada suelta `horizontalDivider()`.
- La topbar solo contiene `SessionTabs`; el drawer tiene «New session» junto a «Toggle Keyboard».
- Verificado en dispositivo de referencia: hamburguesa, «More» y dividir funcionan desde la
  extrakey; «More» no se abre en pestaña FileManager; `+` crea sesión desde el drawer; el
  separador aparece solo con la barra visible; el arrastre desde el borde izquierdo abre el
  drawer y desde cualquier otro punto no.
- `MEMORY.md` actualizado con el cierre de la spec.

## Dudas abiertas

Ninguna. Las decisiones (split y separador en la extrakey, teclas configurables, spec previa,
franja de 16 dp y solo apertura) fueron confirmadas por el usuario el 2026-11-25.
