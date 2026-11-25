# Tareas — Spec 029

- [x] **T1. Redactar spec, plan y tareas.** RF-1..RF-8, RNF-1..RNF-4
  - Hecho cuando: existen `spec.md`, `plan.md` y `tasks.md` en `specs/029-reubicacion-controles/`
    con las decisiones confirmadas por el usuario.

- [x] **T2. Tests en rojo del mapa de teclas especiales y del config por defecto.** RF-6, RNF-2, RNF-4
  - Hecho cuando: `ExtraKeySpecialKeysTest.kt` prueba las 6 teclas y `NONE`, y
    `ExtraKeysConfigTest.kt` prueba que el default incluye `DRAWER`/`MORE`/`SPLIT` con glifos;
    ambos fallan antes de implementar y `./gradlew test` está en verde después.

- [x] **T3. Teclas configurables: default y glifos.** RF-6, RF-8
  - Hecho cuando: `DEFAULT_IVALUE_EXTRA_KEYS` incluye una fila con `DRAWER`, `MORE` y `SPLIT`,
    `WELL_KNOWN_CHARACTERS_DISPLAY` define `⋮` y `◫`, y el separador suelto se ha sustituido
    por `HorizontalDivider()` encima de `ExtraKeysBar`; `./gradlew test` en verde.

- [x] **T4. Despacho global de teclas especiales.** RF-2, RF-3, RF-4, RF-7
  - Hecho cuando: `ExtraKeySpecialKeys` existe y `TermuxMainScreen` intercepta `DRAWER`,
    `SPLIT`, `KEYBOARD`, `MORE`, `PASTE` y `SCROLL` antes del `when (activeModel)`; `MORE`,
    `PASTE` y `SCROLL` siguen limitados a Terminal; `./gradlew test` en verde.

- [x] **T5. Drawer con «New session» y topbar solo tabs.** RF-1, RF-5, RNF-3
  - Hecho cuando: `TermuxNavigationDrawer` tiene el nuevo parámetro y el ítem junto a
    «Toggle Keyboard» (cierra drawer + crea sesión), y la topbar solo contiene `SessionTabs`;
    sin literales nuevos en Compose; `./gradlew assembleDebug` en verde.

- [x] **T6. Ampliación: página propia, botones del drawer y divider de tabs.** RF-5, RF-6, RF-9, RNF-4
  - Hecho cuando: los tests del default con 3 páginas y las teclas en la página 2 fallan en rojo
    y pasan en verde; `DEFAULT_IVALUE_EXTRA_KEYS` tiene una tercera página con una fila
    `DRAWER`/`MORE`/`SPLIT`; «New session» y «Toggle Keyboard» son dos ítems apilados (el `Row`
    se probó y se revirtió el 2026-11-25); `SecondaryScrollableTabRow` usa
    `divider = { HorizontalDivider() }` sin tocar el indicador.

- [x] **T7. Gesto de apertura solo desde el borde izquierdo.** RF-10, RNF-5
  - Hecho cuando: `DrawerEdgeGestureTest` falla en rojo y pasa en verde; franja superpuesta de
    40 dp con `padding(start = 16.dp)` (los primeros 16 dp son del gesto «atrás» del sistema);
    umbral de 4 dp; `gesturesEnabled` sigue en `false`; verificado en dispositivo: swipe desde
    40 px abre el drawer y swipe desde 300 px no.

- [x] **T8. Validación final.** RNF-4
  - Hecho cuando: `./gradlew test`, `./gradlew :filemanager:test` y `./gradlew assembleDebug`
    en verde; verificado en dispositivo el 2026-11-25 (gesto desde el borde, teclas de la
    extrakey, drawer y separadores); `MEMORY.md` actualizado y spec cerrada.
