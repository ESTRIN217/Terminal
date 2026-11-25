# Spec 030 — Unificar el drawer del gestor de archivos con el global

Estado: cerrada (2026-11-25, verificada en dispositivo)

## Contexto y objetivo

`TermuxNavigationDrawer` (módulo `app`) es el drawer global de la app: gestor de archivos, X11,
navegador, ajustes, nueva sesión y teclado. `FileManagerScreen` (módulo `filemanager`) monta su
propio `ModalNavigationDrawer` con marcadores y favoritos, con un hamburguesa en la topbar que
sustituyó al botón de atrás (spec 008, RF-4). Hay, por tanto, dos drawers distintos con dos
hamburguesas.

Se busca unificarlos: con una pestaña FileManager activa, el drawer global incluye los
marcadores/favoritos de esa pestaña, y el hamburguesa del gestor abre el drawer global. La activity
standalone `FileManagerComposeActivity` conserva su drawer porque no tiene acceso al global.

## Usuarios

- Usuario con varias pestañas (terminal y gestor de archivos) que quiere un único menú lateral.
- Usuario que navega a marcadores/favoritos desde el gestor de archivos.
- Usuario de la activity standalone del gestor de archivos.

## Historias de usuario

- HU-1. Como usuario, quiero un solo drawer con todos los destinos para no tener dos menús distintos.
- HU-2. Como usuario con una pestaña FileManager activa, quiero ver sus marcadores en el drawer global.
- HU-3. Como usuario, quiero que el hamburguesa del gestor abra ese drawer global.
- HU-4. Como usuario de la activity standalone, quiero seguir teniendo mis marcadores.

## Definiciones

- **Drawer global**: `TermuxNavigationDrawer`, controlado por `uiState.isDrawerOpen` del
  `TermuxViewModel`; se abre con la tecla `DRAWER` de la extrakey o el gesto del borde izquierdo
  (spec 029).
- **Marcadores**: entradas fijas de `FileManagerViewModel.bookmarkDirs()` más los favoritos
  persistidos en `FileManagerUiState.favorites`.

## Requisitos funcionales

- RF-1: CUANDO la pestaña activa es FileManager, EL SISTEMA muestra en el drawer global una sección
  con los marcadores y favoritos del `FileManagerViewModel` de esa pestaña.
- RF-2: MIENTRAS la pestaña activa no es FileManager, EL SISTEMA no muestra la sección de
  marcadores en el drawer global.
- RF-3: CUANDO hay varias pestañas FileManager, EL SISTEMA muestra solo los marcadores de la
  pestaña enfocada; al cambiar de foco, ENTONCES EL SISTEMA sustituye esa sección por la de la
  pestaña ahora enfocada.
- RF-4: CUANDO el usuario pulsa el hamburguesa de la topbar del gestor de archivos, EL SISTEMA abre
  el drawer global en lugar de un drawer propio.
- RF-5: CUANDO el usuario pulsa un marcador en el drawer global, EL SISTEMA cierra el drawer,
  comprueba el permiso de almacenamiento del host y navega a esa carpeta en la pestaña FileManager
  activa; los favoritos pueden eliminarse desde la misma lista.
- RF-6: EL SISTEMA conserva el drawer de marcadores propio en `FileManagerComposeActivity`.
- RF-7: EL SISTEMA no añade textos nuevos: reutiliza `action_bookmarks` y `filemanager_favorites`
  del módulo `filemanager`.

## Requisitos no funcionales

- RNF-1: No se añaden dependencias; el módulo `filemanager` expone el contenido del drawer como
  composable público y `app` lo consume sin invertir la dependencia.
- RNF-2: La lógica de marcadores/favoritos sigue en `FileManagerViewModel` (`bookmarkDirs`,
  `removeFavorite`, `navigateTo`); el cambio es de composición y no añade lógica de negocio.
- RNF-3: El registro del contenido del drawer por pestaña activa sigue el patrón existente
  `FileManagerKeyHandlerHolder` (alta en `DisposableEffect`, baja en `onDispose`).
- RNF-4: El único gate es `./gradlew test` (más `:filemanager:test` y `assembleDebug`).

## Casos límite

- Una pestaña FileManager secundaria en split vista no registra su contenido: solo la enfocada.
- Cerrar una pestaña FileManager mientras su drawer está abierto deja el drawer sin sección de
  marcadores, pero el resto de destinos globales siguen disponibles.
- La activity standalone usa el modo con drawer propio; el hamburguesa de su topbar sigue abriéndolo.
- Permiso de almacenamiento denegado al pulsar un marcador: el host mantiene su comportamiento
  actual (no navega y muestra el aviso).

## Fuera de alcance

- Cambiar el diseño visual del drawer global ni de las filas de marcadores.
- Mover los destinos globales al módulo `filemanager` ni viceversa.
- Cambiar el gesto del borde izquierdo ni la tecla `DRAWER` (spec 029).
- Tests instrumentados o de UI Compose (no hay infraestructura en CI).

## Criterios de finalización

- `./gradlew test`, `./gradlew :filemanager:test` y `./gradlew assembleDebug` en verde.
- Verificado en dispositivo: con pestaña FileManager activa el drawer global muestra marcadores;
  con pestaña Terminal activa no; el hamburguesa del gestor abre el global; al pulsar un marcador
  se cierra el drawer y se navega; la activity standalone conserva su drawer.
- `MEMORY.md` actualizado con el cierre de la spec.

## Dudas abiertas

Ninguna. Las decisiones (solo con pestaña activa, hamburguesa → global, standalone intacta)
fueron confirmadas por el usuario el 2026-11-25.
