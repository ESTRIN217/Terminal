# Spec 032 — Marcador de papelera y scroll del drawer

Estado: cerrada (2026-11-25, verificada en dispositivo; corregido un crash por scroll anidado)

## Contexto y objetivo

Los marcadores fijos del gestor de archivos son Home, SDCard y Root
(`FileManagerViewModel.bookmarkDirs()`), pero la papelera del gestor
(`cacheDir/fm_trash`) no tiene acceso directo: hay que navegar hasta `cacheDir` a mano.
Además, el drawer global (spec 030) y el del `FileManagerComposeActivity` muestran la lista de
marcadores y favoritos sin scroll, por lo que con suficientes favoritos se corta el contenido.

Se busca añadir un marcador fijo a la papelera y hacer scrollable la zona de contenido de ambos
drawers, manteniendo las acciones inferiores del drawer global siempre visibles.

## Usuarios

- Usuario que borra archivos y quiere volver a la papelera para recuperarlos.
- Usuario con muchos favoritos que quiere poder desplazarse por el drawer.
- Usuario que usa los botones «Nueva sesión» y «Alternar teclado» del drawer global.

## Historias de usuario

- HU-1. Como usuario, quiero un marcador «Papelera» para abrir la papelera del gestor con un toque.
- HU-2. Como usuario con muchos favoritos, quiero desplazarme por el drawer para llegar a todos.
- HU-3. Como usuario del drawer global, quiero que las acciones de abajo sigan visibles al hacer scroll.

## Definiciones

- **Papelera**: directorio `cacheDir/fm_trash` de la app, destino de `moveToTrash` y de la
  acción «Deshacer».
- **Zona desplazable**: título, destinos globales y marcadores/favoritos; excluye las dos acciones
  inferiores del drawer global.

## Requisitos funcionales

- RF-1: EL SISTEMA incluye un marcador fijo «Papelera» que apunta a `cacheDir/fm_trash`, entre
  SDCard y Root.
- RF-2: CUANDO el directorio de la papelera no existe, EL SISTEMA lo crea antes de usarlo, tanto
  al mover un archivo como al abrir el marcador.
- RF-3: SI el usuario tiene más marcadores/favoritos de los que caben, ENTONCES EL SISTEMA permite
  desplazarse por la lista en el drawer global y en el del administrador de almacenamiento.
- RF-4: MIENTRAS se desplaza el drawer global, EL SISTEMA mantiene «Nueva sesión» y «Alternar
  teclado» fijas en la parte inferior.
- RF-5: EL SISTEMA obtiene la etiqueta «Papelera» de `strings.xml` en los tres locales, sin
  literales de texto en Compose.

## Requisitos no funcionales

- RNF-1: No se añaden dependencias; `verticalScroll`/`rememberScrollState` ya están en Compose.
- RNF-2: La construcción de la lista de marcadores fijos es una función pura con test JUnit que
  corre sin Android.
- RNF-3: El único gate es `./gradlew test` (más `:filemanager:test` y `assembleDebug`).

## Casos límite

- Sin rootfs Debian: el marcador Home sigue sin mostrarse, igual que hoy; Papelera se muestra igual.
- Papelera vacía: se crea el directorio y la lista aparece vacía, sin error.
- Pocos favoritos: el `Column` con scroll ocupa solo el espacio disponible; las acciones siguen abajo.
- Rotación: el estado del scroll se reinicia, como el resto del estado del drawer.

## Fuera de alcance

- Cambiar la lógica de borrado/deshacer de `FileManagerViewModel`.
- Cambiar el gesto del borde izquierdo (spec 029) ni el drawer unificado (spec 030).
- Añadir un marcador de papelera al drawer global cuando la pestaña activa no es FileManager.
- Tests instrumentados o de UI Compose.

## Criterios de finalización

- `./gradlew test`, `./gradlew :filemanager:test` y `./gradlew assembleDebug` en verde.
- Verificado en dispositivo: el marcador Papelera abre `fm_trash`; los favoritos se pueden
  recorrer con scroll en ambos drawers; las acciones del global permanecen abajo.
- `MEMORY.md` actualizado con el cierre de la spec.

## Dudas abiertas

Ninguna. Las decisiones (marcador fijo, scroll en ambos drawers, acciones fijas abajo) fueron
confirmadas por el usuario el 2026-11-25.
