# Tareas — Spec 032

- [x] **T1. Redactar spec, plan y tareas.** RF-1..RF-5, RNF-1..RNF-3
  - Hecho cuando: existen `spec.md`, `plan.md` y `tasks.md` en `specs/032-papelera-scroll-drawer/`
    con las decisiones confirmadas.

- [ ] **T2. Tests en rojo del marcador fijo.** RF-1, RNF-2, RNF-3
  - Hecho cuando: `FileManagerBookmarksTest` falla antes de crear `FileManagerBookmarks` y pasa
    después; `./gradlew :filemanager:test` en verde.

- [ ] **T3. Marcador de papelera en el ViewModel.** RF-1, RF-2, RF-5
  - Hecho cuando: `bookmarkDirs()` usa la función pura e incluye Papelera entre SDCard y Root;
    el directorio `fm_trash` se crea al abrir el marcador y al mover archivos; el string
    `filemanager_trash` está en los tres locales.

- [x] **T4. Scroll en ambos drawers.** RF-3, RF-4
  - Hecho cuando: el drawer global tiene la zona superior desplazable con las acciones fijas
    abajo; el drawer standalone envuelve `FileManagerDrawerContent` en un `Column(fillMaxHeight)`
    desplazable; `FileManagerDrawerContent` NO añade scroll propio (corrección del crash);
    `./gradlew assembleDebug` en verde.

- [x] **T5. Validación final.** RNF-3
  - Hecho cuando: `./gradlew test`, `./gradlew :filemanager:test` y `assembleDebug` en verde;
    verificado en dispositivo: marcador Papelera abre `fm_trash`, sin crashes, scroll del drawer
    con pantalla reducida (marcadores se desplazan y «Nueva sesión» queda fija); `MEMORY.md`
    actualizado y spec cerrada.
