# AGENTS.md — Terminal (ESTRIN217 fork)

## Build & Test

- **Java 17 required.** Build fails with older versions.
- **NDK `30.0.14904198`** — native C code in `terminal-emulator`, `termux-shared`, and `app` modules. CMake `3.31.6`.
- Build: `./gradlew assembleDebug`
- Tests: `./gradlew test` (unit tests only; no instrumented tests in CI)
- **No lint, detekt, ktlint, or formatter is configured.** The only CI quality gate is `./gradlew test`.
- Gradle 9.7.1, AGP 9.4.1, Kotlin 2.4.20. Daemon enabled, parallel builds capped at 2 workers.
- The file manager is its own module; its unit tests run via `./gradlew :filemanager:test`.

## Module Architecture

```
app  →  termux-shared  →  terminal-view  →  terminal-emulator
  └─→  filemanager  →  termux-shared
```

| Module | Package | Purpose |
|---|---|---|
| `terminal-emulator` | `com.termux.terminal` | VT100/xterm emulation engine, JNI pty, zero internal deps |
| `terminal-view` | `com.termux.view` | Android `View` rendering for the terminal |
| `termux-shared` | `com.termux.shared` | Shared logic: settings, file utils, error system, crash handling, constants |
| `filemanager` | `com.estrin217.filemanager` | Reusable file manager library: `FileOperationsHelper`, `FileSortOption`, Compose `FileManagerScreen`/`FileManagerViewModel` — **Java + Kotlin (Compose)**, self-contained string resources |
| `app` | `com.termux` | UI activities, services, app entry point — **Java + Kotlin (Compose)** |

- `terminal-view` exposes `terminal-emulator` via `api()` (transitive). Don't change this to `implementation()` without understanding the impact on consumers.
- `filemanager` depends on `termux-shared` (for `TermuxConstants`). The host wiring stays in `app`: `FileManagerSessionHost` hosts `FileManagerScreen` as a session tab, and the legacy `FileManagerComposeActivity` (opened from the Compose session tab) wires storage permissions, `FileProvider`, and the Compose theme.
- Modify `terminal-emulator` for emulation bugs. Modify `app` for UI/Activity bugs. Modify `termux-shared` for cross-cutting concerns.

## Language: Java + Kotlin

- **Library modules (`terminal-emulator`, `terminal-view`, `termux-shared`) are pure Java.** Do not add Kotlin files there. The only Kotlin library is `filemanager` (Java helpers + Kotlin Compose UI).
- **`app` module uses Kotlin** for the Jetpack Compose UI layer (`com.termux.terminal.compose` package). Existing activities/services remain Java.
- **Hungarian notation** (`m` prefix: `mTermuxService`, `mIsVisible`) is used in **both Java and Kotlin** — keep this when adding new code.
- **`LOG_TAG`:** every class defines `private static final String LOG_TAG = "ClassName";` at the top (Java) or `companion object` (Kotlin).
- **`final` classes** for concrete implementations (e.g., `TerminalView`, `TerminalSession`).
- **Javadoc/KDoc** on all public methods with `@param`/`@return`. Use `{@link ClassName}` for cross-references.
- **Constants in `TermuxConstants.java`** (~1357 lines) — all string constants, paths, intent actions, and extras live here. Add new constants here, not scattered across classes.
- Indent: 4 spaces (2 for YAML). LF line endings. UTF-8. See `.editorconfig`.

## Compose UI (app module only)

- Compose stack: BOM (`2026.09.00`), Material3, ViewModel, coroutines, Coil (imágenes remotas),
  commons-compress (rootfs extraction). **No hay Ktor**: el HTTP del instalador es
  `HttpURLConnection` a pelo.
- Entry point: `TermuxComposeActivity.kt` — the main Compose activity.
- `TerminalViewRegistry` holds the active `TerminalView` reference for Compose callbacks.
- New Compose UI goes in `com.termux.terminal.compose`. New settings screens go in `com.termux.terminal.compose.settings`.
- The `filemanager` module also uses Compose (Material3) for its `FileManagerScreen`; it does not host activities — the app wires the theme, permissions, and `FileProvider`.
- **Session tabs are polymorphic:** `TermuxSessionUiModel` is a sealed type (`Terminal` = pty session, `FileManager` = UI-only session). The `FileManagerSessionHost` composable hosts `FileManagerScreen` as a tab with a per-session `FileManagerViewModel` keyed by session id. Closing a file-manager tab never touches `TermuxService`. The file manager can open a terminal in the current directory via `onOpenInTerminal` (nav-row icon + More-menu item), wired in the app to `TermuxComposeActivity.openTerminalIn()`.

## Sitio web (`public/`)

- Página estática de una sola página: `index.html` + `styles.css` + `main.js` + `img/`, servida por
  `firebase.json` (rewrite `**` → `/index.html`). **Sin build, sin `node_modules` ni framework.**
  El JS solo mejora (menú móvil, cabecera sticky, copiar hash): con JS apagado la página funciona.
- **Lo que caduca (versión, enlaces de descarga, nombre del APK, tamaño, fecha y SHA-256) no se
  escribe a mano: lo pone `scripts/update-site.py`.** Tras publicar una release:
  ```sh
  python3 scripts/update-site.py            # escribe
  python3 scripts/update-site.py --dry-run  # solo diff
  ```
  Lee la última release de la API de GitHub y es idempotente. El hash sale del asset
  `<versión>_sha256sums` de esa misma release, no de una copia.
- **Si añades un dato que caduca, márcalo con `data-site="<clave>"` y añádelo a `update-site.py`.**
  Sin marcador se queda viejo en silencio. La versión es el caso especial: se propaga sola con
  reemplazo global del texto de `data-site="version"`.
- Texto visible en español (el idioma del repo); identificadores y comentarios técnicos en inglés.

## Error Handling

- **Return `Error` objects, don't throw.** `null` means success:
  ```java
  Error error = TermuxFileUtils.isTermuxFilesDirectoryAccessible(ctx, true, true);
  if (error != null) {
      Logger.logErrorExtended(LOG_TAG, "Failed\n" + error);
      return;
  }
  ```
- **`Errno` class** defines error codes (`ERRNO_SUCCESS`, `ERRNO_CANCELLED`, `ERRNO_FAILED`). Use `Errno.getError()` factory methods.
- **Try/catch is targeted,** not blanket. Catch specific exceptions (`IOException`, `BadTokenException`). Log via `Logger`, show Toast to user, set state flag (e.g., `mIsInvalidState = true`).
- **Crash handling:** `CrashHandler` (uncaught exceptions) → writes to crash log file → notifies app via broadcast. Set in `TermuxApplication.onCreate()`.
- **Logging:** Use `com.termux.shared.logger.Logger`, not `android.util.Log` directly. Logger handles Android's 4068-byte logcat limit by splitting long messages.

## Architecture Patterns

- **Client Interface Pattern:** Interfaces define contracts (`TerminalSessionClient`, `TerminalViewClient`). Base classes provide no-op defaults (`TermuxTerminalSessionClientBase`). Concrete implementations in `app` extend bases. Follow this pattern for new callbacks.
- **Service lifecycle:** `TermuxService` outlives `TermuxComposeActivity`. Activity re-binds on rotation/restart. Don't store activity references in the service — use the client interface.
- **Static utility classes** for stateless helpers (`TermuxUtils`, `TermuxThemeUtils`, `DataUtils`).
- **Shared logic lives at the bottom of the module graph (`terminal-emulator`) and uppers delegate.** When a utility consumed by `termux-shared` is also needed by `terminal-view` or `terminal-emulator`, move the implementation to `terminal-emulator` and delegate from the original class instead of duplicating the logic or injecting it through client plumbing: `termux-shared` cannot be seen from `terminal-view` (and a dependency that way would be a cycle). Example: the URL recognizer moved there as `TerminalUrlScanner` (`TermuxUrlUtils.getUrlMatchRegex()` delegates, spec 003), shared by the More-menu dialog, both renderers and both tap paths. Keep the delegating class's public API so callers don't change.

## Gotchas

- **When touching a persisted-prefs block, keep EVERY existing key** — rewriting the serializer and dropping one key silently loses the setting. Seen in spec 008: `show_hidden` was lost when `persistPrefs()` was refactored. Current file-manager keys: `sort_option`, `sort_ascending`, `show_hidden`, `folders_first`, `view_mode`, `favorites`, `folder:<path>:*`.
- **targetSdk 28 is intentional** — raising it triggers scoped storage and other restrictions that break file access model.
- **minSdk 24** (spec 025, 2026-11-09: GV era el único motivo del aumento a 26, añadido en spec 022 y revertido con ella; antes 24 por proot `getifaddrs` Bionic). Native code is compiled against android-28.
- **ABI splits** are enabled by default for debug builds (`arm64-v8a` + universal). Controlled by `TERMUX_SPLIT_APKS_FOR_DEBUG_BUILDS` env var.
- **arm64-v8a only** — proot binary (loader + AArch64 assembly) is hardcoded for arm64. No other ABIs are supported at runtime.
- **proot build pipeline** — CMake builds a multi-stage proot binary (loader → strip → objcopy → loader-info → final proot), staged to `app/src/main/assets/arm64-v8a/proot`. `merge.*Assets` tasks depend on `buildCMake` to ensure the binary is in the APK on first build.
- **Debian rootfs** downloads at **first launch** (not build time) via `DebianInstaller.java` with streaming SHA-256 verification. The old `downloadBootstraps` Gradle task was removed.
- **Shared UID** (`com.termux`) — all Termux apps share a Linux UID. APKs must be signed with the same key.
- **JitPack NDK** (`29.0.14206865` via `JITPACK_NDK_VERSION` env) differs from local/CI NDK (`30.0.14904198`). This is expected — JitPack uses an older NDK.
- **Commit convention:** Conventional Commits with capitalized leading types: `Added`, `Changed`, `Deprecated`, `Removed`, `Fixed`, `Security`.
- **Version name** must follow semver (`major.minor.patch`). Validated in `app/build.gradle.kts`. Use `./gradlew :app:versionName` to print the current version.

## Fork-specific context

- Package: `com.estrin217.terminal`. App name: "Terminal". Not affiliated with the Termux team.
- README and docs are in Spanish (repository language). Code comments are in Spanish or English.
- This fork bundles proot + Debian rootfs instead of the upstream Termux bootstrap packages.

## Memoria 
- Al empezar, lee `MEMORY.md` para conocer el estado del proyecto y las decisiones 
tomadas. 
- Al terminar una tarea, actualízalo: estado actual, decisiones importantes (con su 
porqué) y errores a evitar. 
- Mantenlo breve (máximo ~50 líneas): resume o elimina lo que ya no aporte. 
- Si algo se convierte en una regla permanente, propón moverlo a `AGENTS.md` en lugar de 
dejarlo en la memoria. 
- No guardes nunca datos sensibles (claves, tokens, datos personales).

## Limites
- ✅ Siempre: actualizar `MEMORY.md` al terminar cada tarea.

## Reglas 
- Lee `docs/constitution.md` y la spec activa (`specs/NNN-*/`) antes de tocar código.

