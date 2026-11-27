# Tareas — Spec 037 (Temas MD3 y paletas)

- [x] **T1. Catálogo puro de temas.** RF-1, RF-4, RF-6, RF-8, RNF-1
  - Hecho cuando: `ThemeCatalog` define los diez temas con colores M3 y paleta
    terminal (o `null` en MD3/Light), `paletteFor` respeta la prioridad del
    esquema personalizado, y `ThemeCatalogTest` pasa en rojo → verde.

- [x] **T2. Persistencia del tema.** RF-7, RNF-4
  - Hecho cuando: existe `app_theme_id` con default `md3_expressive` en
    `TermuxPreferenceConstants.TERMUX_APP`, con accessor en
    `TermuxAppSharedPreferences`, y ninguna clave antigua se perdió.

- [x] **T3. Theme wrapper con los diez esquemas.** RF-1 a RF-4
  - Hecho cuando: `TermuxExpressiveTheme(themeId=...)` mantiene MD3 Expressive
    y aplica los tokens M3 del tema elegido; Black (AMOLED) usa fondo negro
    puro.

- [x] **T4. Estado y selector en Apariencia.** RF-1, RF-2
  - Hecho cuando: `SettingsUiState`/`SettingsViewModel` leen y escriben el
    tema y `AppearanceSettingsScreen` ofrece los diez nombres desde recursos.

- [x] **T5. Aplicación en Activities y paleta del terminal.** RF-2, RF-5, RF-8
  - Hecho cuando: ambas Activities usan el tema seleccionado; el terminal toma
    la paleta del tema salvo que haya un `colors.properties` válido y activo;
    el cambio se ve sin recrear la actividad ni perder sesiones.

- [x] **T6. Textos y validación.** RNF-3, RNF-5
  - Hecho cuando: strings ×3 completos, grep de literales limpio,
    `./gradlew test`, `./gradlew :filemanager:test` y `assembleDebug` en verde;
    verificación en dispositivo de los diez temas, AMOLED y paleta
    personalizada; `MEMORY.md` actualizado.

- [x] **T7. Revisión de contraste (2026-11-27).** RF-2, RF-4
  - Hecho cuando: los temas oscuros derivan `surfaceContainer*` desde el fondo
    hacia el texto, con test de luminancia; verificado Tokyo Night en dispositivo
    (tarjetas oscuras y texto legible). Build y tests verdes.
