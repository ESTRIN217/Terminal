# Plan 025 — Navegador web vía pestaña personalizada (revierte la entrega de spec 022)

Spec de referencia: `specs/025-navegador-custom-tabs/spec.md` (Estado: **aprobada
2026-11-09**). Sustituir el motor GeckoView self-contained por **Custom Tabs**
(`androidx.browser`), sin ninguna pestaña polimórfica de navegador.

## Delta del catálogo de dependencias (Constitución §1)

| Delta | Valor | Porqué |
|---|---|---|
| **BORRAR** `geckoview` en `gradle/libs.versions.toml` + repo `https://maven.mozilla.org/maven2/` en `settings.gradle.kts` | — | Motor 87 MiB de APK, ~230 MB PSS propio, 6 procesos sandboxed, pin manual mensual y exigencia de `minSdk` 26. Los dos artefactos vienen por GV únicamente; la constitución §1 lo permitía con el coste pagado, y GV desaparece con 025. |
| **BORRAR** `implementation(libs.geckoview)` en `app/build.gradle.kts` | — | Único consumidor: la UI Compose de 022. |
| **AÑADIR** `androidx.browser:browser:1.10.0` (alias `browser` en el catálogo) | ~150 KB | Cliente oficial de Custom Tabs con fallback propio (`launchUrl` cae a ACTION_VIEW cuando el navegador no soporta tabs). Es lo mínimo viable para lanzar una actividad in-app sin gestionar `CustomTabsService` a mano. Versión 1.10.0 (estable más reciente según release notes de AndroidX; **verificar que resuelve en el build, si no, bajar a la última que el CI/Google Maven publique estable y citar**). Sin 1.10 en Google Maven → 1.9.0/1.8.0 con porqué en el registro de la release. |
| **Mantener** `compileSdk 37.2`; **restituir** `minSdk = 24` en `app/build.gradle.kts` y en `gradle.properties`/CMake si aparecen | RNF-3 | Decisión del mantenedor 2026-11-09: 24 (GV era el único motivo de 26); 37.2 intacto por decisión del mantenedor. |

## Archivos y responsabilidades

| Archivo | Cambio | RF |
|---|---|---|
| `gradle/libs.versions.toml` | Borrar pin GV + artefacto; añadir `androidx.browser` | RNF-5, RF-8 |
| `settings.gradle.kts` | No más `maven.mozilla.org` | RF-8 |
| `app/build.gradle.kts` | `implementation(libs.browser)`; `minSdk 24`; **sin tocar** `compileSdk` ni `targetSdk` | RF-8, RNF-3, Réf. RNF-5 |
| `app/.../compose/BrowserLogic.kt` | Renombrar `LinkRoute.INTERNAL_TAB → CUSTOM_TAB`; borrar `normalizeUrlInput`, `tabLabel`, `nextSessionName` y helpers; dejar `routeLink(uri, internalEnabled)` | RNF-6 |
| `app/src/test/.../compose/BrowserLogicTest.kt` | Tests sólo de `routeLink` (esquemas × ajuste; http/s × intern ON/OFF; no-web siempre externo; vacío reconocido como esquema "" externo) | RNF-6, Constitución §4 |
| `app/src/test/.../compose/BrowserSessionsTest.kt` | Borrar | RF-8 |
| `app/.../compose/BrowserController.kt` | **Borrar** (`GeckoRuntimeHolder`, `BrowserTabController`, `BrowserTabRegistry`, `BrowserTabState`) | RF-6, RF-8, RF-1 |
| `app/.../compose/BrowserSessionHost.kt` | **Borrar** (barra URL, GeckoView, overlay) | RF-6 |
| `app/.../compose/CustomTabsOpener.kt` (NUEVO) | `object CustomTabsOpener`: `const VAL DRAWER_URL = "https://www.google.com"`; `[[open(context: Context, uri: String): Boolean]]`: `CustomTabsIntent.Builder().build().launchUrl(...)`; `catch (ActivityNotFoundException)` → log + `Toast` con `R.string.links_open_no_browser` | RF-1, RF-2, RF-5 |
| `app/.../compose/TermuxUiState.kt` | Borrar caso `Browser` | RF-8 |
| `app/.../compose/TermuxViewModel.kt` | Borrar `createBrowserSession()` y `Browser` import | RF-8 |
| `app/.../compose/TermuxMainScreen.kt` | Borrar dispatch `Browser`; renombrar parámetro `onOpenBrowserTab → onOpenBrowser`; quitar ramas `is Browser` de las teclas y `when` | RF-8, RF-5 |
| `app/.../compose/SessionTabs.kt` | Borrar rama `is Browser` (icono Public) | RF-8 |
| `app/.../compose/NavigationDrawerContent.kt` | Entrada "Navegador" → "Abrir en navegador" (`R.string.action_open_browser`, valor cambiado); callback genérico `onOpenBrowserClick` (no más tabs) | RF-5 |
| `app/.../SessionTabs.kt`, `TermuxMainScreen.kt`, `NavigationDrawerContent.kt` | Renombrar parámetros hacia `onOpenBrowser`/`onOpenBrowserClick` | RF-5 |
| `app/src/main/java/com/termux/app/TermuxComposeActivity.kt` | `addBrowserSession()` → borrar; `onOpenBrowserTab` → `CustomTabsOpener.open(this, DRAWER_URL)`; `handleOpenLink()` → `CUSTOM_TAB` ruta | RF-1, RF-2, RF-4, RF-5 |
| `termux-shared/TermuxPreferenceConstants.java` | Actualizar comentario Gecko→"custom tab (spec 025)"; **sin tocar la clave** `KEY_LINKS_OPEN_INTERNAL` ni su `default true` | RNF-8 |
| `termux-shared/TermuxAppSharedPreferences.java` | Actualizar javadoc de `isLinksInternalBrowserEnabled()` a "custom tab"; `set` intacto | RNF-8 |
| `.../settings/SettingsViewModel.kt`, `SettingsUiState.kt`, `SettingsScreen.kt` | Sin cambiar API; subtitulo/descripción de la fila pasan a texto ×3 "pestaña personalizada del navegador del sistema" | RF-3, RNF-7 |
| `.../settings/LicensesScreen.kt` | Borrar entrada GeckoView | RF-7 |
| `.../res/values*/strings.xml` (×3) | Añadir `links_open_no_browser`; cambiar `action_open_browser` a "Abrir en navegador"/"Open browser"/"Abrir navegador"; cambiar `links_internal_browser*` descripciones; **borrar** `browser_session_default_name`, `browser_urlbar_*`, `browser_nav_*`, `browser_error_*`, `license_geckoview*`; añadir toast | RF-5, RF-7, RNF-7 |
| `wiki/uso-terminal.html`, `wiki/hipervinculos.html` | "Navegador GeckoView" → "pestaña personalizada"; quitar API 26/MPL; minSdk 24 | RF-8 |
| `wiki/instalacion.html`, `README.md`, `public/index.html` (y `404.html`) | Restablecer Android 7.0/API 24 donde cite 26/U-navegador; sin tocar `data-site=` | RF-8 |
| `CHANGELOG.md` | Entrada "Removed" + "Changed" | RF-8 |
| `MEMORY.md` | Al terminar: adecuar (estado, minSdk, APK medido) | cierre |

## Funciones puras

```kotlin
// BrowserLogic.kt — único comportamiento puro restante
fun routeLink(uri: String, internalEnabled: Boolean): LinkRoute
// CUSTOM_TAB si (scheme http|https) && internalEnabled ; si no, EXTERNAL (mailto:/file:/…)
```

`schemeOf()` sigue privado, case-insensitive, RFC 3986. Nada de motor en otro
símbolo: el Custom Tab es sólo `CustomTabsIntent` + fallback Toast.

## Interfaz nueva y ruteo en el activity

```kotlin
// TermuxComposeActivity
private fun handleOpenLink(uri: String) {
    val internal = mPreferences.isLinksInternalBrowserEnabled()
    when (BrowserLogic.routeLink(uri, internal)) {
        CUSTOM_TAB -> CustomTabsOpener.open(this, uri)      // androidx.browser + fallback
        EXTERNAL   -> ShareUtils.openUrl(this, uri)
    }
}
```

Drawer: `onOpenBrowser` → `CustomTabsOpener.open(this, CustomTabsOpener.DRAWER_URL)` (`https://www.google.com`).

`CustomTabsOpener.open(...) : Boolean`:

1. Si `!internalEnabled` no se llama (el activity ya rutea).
2. `CustomTabsIntent.Builder().build().launchUrl(context, Uri.parse(uri))`.
3. `catch (ActivityNotFoundException)`: hace log + `Toast(R.string.links_open_no_browser)`, devuelve `false` (RF-2). No crea tabs ni overlay.

## Verificación esperada (encadenada con tareas)

- `./gradlew test` verde sin `Browser*`/Gecko residual (`grep -rni "gecko"`).
- `unzip -l` del APK universal release sin `libxul.so` ni `libmozglue.so`; tamaño ~30–60 MB.
- Prueba en A12: ajuste interno ON → tap a enlace de docs instala Custom Tab y zurück no deja pestaña polymórfica; ajuste OFF → navegador normal; sin navegador con Custom Tabs → Toast `links_open_no_browser` (o navegador fallback vía androidx), sin crash. `ps -A` sin procesos `:sandboxed_tab_*` / `:gpu` / `:media` GV.

## Decisiones justificadas (con alternativa descartada)

1. **`androidx.browser` frente a Intent crudo:** lo mínimo viable con fallback; alternativa descartada en 025-spec (gestión manual de `CustomTabsService` que no aporta nada).
2. **`CustomTabsIntent` frente a Uri + category:** el `ACTION_VIEW` + extra `CUSTOM_TABS_SESSION` lo pinta Chrome/Firefox nativo; alternativa asumida desde la spec: si el sistema no tiene proveedor, cauce externo idéntico al actual (RF-2).
3. **Renombrar `INTERNAL_TAB → CUSTOM_TAB`:** el enum refleja la ruta real; alternativa descartada mantener el nombre (mentira histórica, dificulta leer logs/tests).
4. **Borrar `normalizeUrlInput`/`tabLabel`/`nextSessionName`:** sin barra de direcciones y sin pestañas numeradas son código muerto (RNF-6); alternativa mantenida datos inútiles origen de fugas de diseño.
5. **Clave de prefs intacta:** `KEY_LINKS_OPEN_INTERNAL` default `true`; herederos en 022 no la "usan multiplexue"; cambiar su significado a "Custom Tab" vía strings dem trasRF-3 sin tocar datos persistidos (AGENTS.md gotcha `sort_option`).
6. **`compileSdk` 37.2 mantenido:** decisión del mantenedor, por si trabajo futuro exige 37.2 y para no regresar algo ya validado en CI/R8; GV no lo justifica ya pero no se toca más que lo pedido (Constitución §2).

## Estrategia de tests (`./gradlew test` única puerta)

- `BrowserLogicTest` (reescrito): http ON→CUSTOM_TAB, http OFF→EXTERNAL, https ON/OFF, HTTPS mayúsculas → CUSTOM_TAB, MAILTO/file/about/vacíos/sin scheme → EXTERNAL, precedencia internalEnabled solo http(s).
- `CustomTabsOpenerTest`: sólo si la parte de decisión pura se expone (se evita; el funcionamiento de Android no se poolea en JUnit, Constitución §4 intacto: la parte puras puramente en `routeLink`).
- Borrar `BrowserSessionsTest`; mantener el resto de `X11`/`FileManager` intactos.

## Riesgos

- Dispositivo sin navegador que soporte Custom Tabs: vía androidx el `launchUrl` cae al navegador del sistema; si ni eso → Toast (RF-2); no fuga estados.
- `minSdk 24`: si algún artefacto de test del UI usa APIs 26+ con `isReturnDefaultValues=true` no cambia; la base 024 no elevó API internamente. Si el build reventara por minSdk, se firma: se mantiene 26 y se cita (decisión mantenedor).
- CI: `ANDROID_API=26`/`minSdk 24` no requiere matriz nueva; el AAR GV deja de descargarse.
- Wiki R10: la página de uso-terminal cita tamaño APK/API 26; ambos se reajustan en el mismo commit.

## Experimentos previos

- **F0 — Estado verde hoy:** `./gradlew test` en master (spec 022 cerrada) antes de tocar nada; comparar.
- **F1 — `androidx.browser` resuelve y corre:** con el catálogo actualizado antes que otra cosa, `./gradlew :app:dependencies --configuration releaseRuntimeClasspath | grep browser` y `./gradlew test`.
- **F2 — APK residual:** quitar App GV → `unzip -l` + tamaño; registrar en spec 025/MEMORY.
