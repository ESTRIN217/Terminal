# Tareas — Spec 030

- [x] **T1. Redactar spec, plan y tareas.** RF-1..RF-7, RNF-1..RNF-4
  - Hecho cuando: existen `spec.md`, `plan.md` y `tasks.md` en `specs/030-drawer-gestor-unificado/`
    con las decisiones confirmadas por el usuario.

- [x] **T2. Extraer `FileManagerDrawerContent` al módulo `filemanager`.** RF-1, RF-5, RF-7, RNF-2
  - Hecho cuando: el composable público existe con marcadores, favoritos, borrado de favorito,
    navegación con `onEnsureStorageAccess` y cierre de drawer; sin strings nuevos; el módulo
    compila y `./gradlew :filemanager:test` está en verde.

- [x] **T3. Modo "drawer externo" en `FileManagerScreen`.** RF-4, RF-6
  - Hecho cuando: `onOpenExternalDrawer` no nulo impide montar el `ModalNavigationDrawer` propio y
    hace que el hamburguesa llame al callback; sin el parámetro (activity standalone) el drawer
    propio sigue funcionando; `./gradlew assembleDebug` en verde.

- [x] **T4. Holder y cableado en `app`.** RF-1, RF-2, RF-3, RF-5, RNF-3
  - Hecho cuando: `FileManagerDrawerContentHolder` registra el contenido solo para la pestaña
    FileManager enfocada y lo limpia al desmontarse; `TermuxNavigationDrawer` tiene el slot
    `bookmarks`; `TermuxMainScreen` lo pasa según la pestaña activa y conecta apertura/cierre;
    `./gradlew test` en verde.

- [x] **T5. Validación final.** RNF-4
  - Hecho cuando: `./gradlew test`, `./gradlew :filemanager:test` y `./gradlew assembleDebug` en
    verde; verificado en dispositivo el 2026-11-25: sin marcadores con pestaña Terminal,
    hamburguesa del gestor abre el drawer global con marcadores, pulsar SDCard cierra el drawer y
    navega a `/storage/emulated/0`; `MEMORY.md` actualizado y spec cerrada.
