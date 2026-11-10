# Tasks 025 — Navegador vía Custom Tabs (spec aprobada 2026-11-09)

Previo: F0 — línea base verde `./gradlew test` en master; recordamos en la
spec que 022 queda como registro histórico.

- [x] **T1. F1: dependencia y catálogo.** RNF-5, RF-8
  - `libs.versions.toml`: borrar `geckoview`; añadir `[versions] browser = "1.10.0"` y `[libraries] browser = { group = "androidx.browser", name = "browser", version.ref = "browser" }`.
  - `settings.gradle.kts`: borrar `maven.mozilla.org`; `dependencyResolutionManagement` queda google/mavenCentral/jitpack.
  - `app/build.gradle.kts`: `implementation(libs.browser)`; `minSdk = … ?: 24`.
  - Hecho cuando: `./gradlew :app:dependencies --configuration releaseRuntimeClasspath` muestra `androidx.browser:browser:1.10.0` y NO `geckoview`; `./gradlew test` verde (AndroidX UI stubs OK).

- [x] **T2. Tests rojos de routing.** RNF-6
  - Reescribir `BrowserLogicTest.kt`: enum `CUSTOM_TAB`, casos http/s × intern, https mayúsculas, esquemas no web, vacío/sin scheme → EXTERNAL siempre.
  - Borrar `BrowserSessionsTest.kt`.
  - Hecho cuando: `./gradlew test` FALLA con error de enum inexistente (rojo), sin referencias GV.

- [x] **T3. Comprimir BrowserLogic puro.** RNF-6
  - `BrowserLogic.kt`: renombrar INTERNAL_TAB→CUSTOM_TAB; borrar `normalizeUrlInput`, `tabLabel`, `nextSessionName`, `KNOWN_SCHEMES` (si no se usa fuera), `shortHost`, `truncate`.
  - Hecho cuando: `./gradlew test` verde para `routeLink` solamente.

- [x] **T4. `CustomTabsOpener.kt`.** RF-1, RF-2, RF-5
  - Nuevo fichero `app/.../compose/CustomTabsOpener.kt`: `object CustomTabsOpener { const VAL DRAWER_URL = "https://www.google.com"; fun open(context: Activity, uri: String): Boolean }` (`CustomTabsIntent` + `catch` → Toast `R.string.links_open_no_browser` + log; devuelve true/false).
  - Hecho cuando: compila; sin dependencia de UI más allá de Activity.

- [x] **T5. Borrar motor y sesiones navegador.** RF-6, RF-8
  - Borrar `BrowserController.kt`, `BrowserSessionHost.kt`; borrar caso `Browser` sealed; borrar `createBrowserSession()` en VM; quitar `is Browser` en `TermuxMainScreen` (keys + dispatch), `SessionTabs`; importar `ActionOpenBrowser` sin tab.
  - Hecho cuando: `grep -rni "gecko\|BrowserTab\|BrowserSessionHost\|GeckoRuntime"` sin ocurrencias en src/; `./gradlew test` verde.

- [x] **T6. Activity: ruteo único.** RF-1..RF-4, RF-5
  - `TermuxComposeActivity`: borrar `addBrowserSession()`; `onOpenBrowserTab` → `CustomTabsOpener.open(this, DRAWER_URL)`; en `handleOpenLink()`: `CUSTOM_TAB → CustomTabsOpener.open(this, uri)`, `EXTERNAL → ShareUtils.openUrl(this, uri)`; `Browser` import cambio a `CUSTOM_TAB`.
  - Hecho cuando: compila; ningun sitio usa `openUrl` como path interno.

- [x] **T7. Drawer reconvertido.** RF-5
  - `TermuxMainScreen`/`NavigationDrawerContent`: parámetro `onOpenBrowserTab → onOpenBrowser` (semántica: lanza Custom Tab); la entrada sigue en el drawer (mantén `Public` icon + acción `action_open_browser`).
  - `TermuxComposeActivity`: pasar `onOpenBrowser`.
  - Hecho cuando: compila; el drawer ya no abre pestaña polymórfica (smoke manual en F2).

- [x] **T8. Strings ×3.** RNF-7, RF-5, RF-7
  - EN/es-rVE/pt-rBR: `action_open_browser` → "Open browser"/"Abrir en navegador"/"Abrir navegador"; `links_internal_browser*` → texto Custom Tab; añadir `links_open_no_browser`; borrar `browser_session_default_name`, `browser_urlbar_*`, `browser_nav_*`, `browser_error_*`, `license_geckoview*`.
  - Hecho cuando: `./gradlew :app:assembleDebug` sin `StringFormat`/ lint errors; sin literales visibles (confirmación grep §6 de AGENTS.md).

- [x] **T9. Settings + preferencias (comentarios) + licencias.** RF-3, RF-7, RNF-8
  - `TermuxPreferenceConstants.java` / `TermuxAppSharedPreferences.java`: actualizar comentarios/javadoc Gecko→Custom Tab; NO tocar clave ni default.
  - `SettingsScreen`/`SettingsUiState`/`SettingsViewModel`: sin cambio de "unchecked name", los subtítulos provienen de strings.
  - `LicensesScreen.kt`: borrar la entrada GeckoView/MPL-2.0.
  - Hecho cuando: compila; `grep -ri gecko` solo en CHANGELOG/MEMORY/specs (historial).

- [x] **T10. Wiki/README/public.** RF-8
  - `wiki/uso-terminal.html`: reemplazar sección GeckoView por "Abrir en pestaña personalizada"; cambiar descripción meta, mín. API 24; `hipervinculos.html` valor de ajuste actualizado; `instalacion.html` API 7.0/24 si procede; `README.md` (si cita 26/GV); `public/index.html` minSdk/JSON-LD a 24.
  - Hecho cuando: `grep -in "gecko\|GeckoView" wiki/ public/ README.md` sin ocurrencias funcionales.

- [x] **T11. CHANGELOG + MEMORY.** RF-8
  - `CHANGELOG.md`: entrada SPEC 025 "Removed — GeckoView…" / "Changed — enlace → Custom Tab"; `update-site.py` NO se ejecuta aquí (usuario lo hace en release).
  - `MEMORY.md`: estado actualizado (025 cerrada, APK medido, grks pin GV histórico).
  - Hecho cuando: `./gradlew test` verde y commits con convention (`Removed …`).

- [x] **T12. Verde final + APK.** RF-8, RNF-1, RNF-2
  - `./gradlew test` VERDE (2026-11-09); APK debug universal **42,5 MB**, sin `libxul.so` ni `libmozglue.so` (`unzip -l` OK, `unzip -t` OK); `output-metadata.json` con `minSdkVersionForDexing: 24`; universal y arm64-v8a idénticos en bytes (splits habilitados en debug, resultado esperado para universal en el fork arm64-only).
  - Pendiente en esta tarea: `assembleRelease` con R8 y tamaño release — corre en CI/release con `key.properties`. `ps -A` sin `:sandboxed_tab_*`/`:gpu`/`:media` se confirma en T13 en dispositivo.

- [x] **T13. Verificación en dispositivo (A12).** RF-1..RF-5, RNF-2
  - Verificado por el mantenedor el 2026-11-09 en dispositivo: drawer «Abrir en navegador» → Custom Tab a google.com y back a Terminal; enlace tapado con ajuste ON → Custom Tab, OFF → navegador externo; `mailto:`/`file://` → externo; fallback correcto sin crash.

## Orden de ejecución

F0 → T1 → T2 → T3 → T4 → T5 → T6 → T7 → T8 → T9 → T10 → T11 → T12 → T13.

Ramas independientes: T8/T9 pueden hacerse antes de T5 si compila, pero
"tests primero" obliga a T2 antes de T3 y a T1 antes de T2 (catálogo válido).
T10/T11 en commit aparte de código.
