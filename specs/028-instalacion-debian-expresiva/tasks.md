# Tareas — Spec 028

- [x] **T1. `DebianInstallerFlowPolicy` + tests en rojo.** RF-2, RF-3, RF-4, RNF-2
  - Hecho cuando: existen `DebianInstallerFlowPolicy.kt` con `shouldShowConsent` y
    `shouldBlockForWifi`, y `DebianInstallerFlowPolicyTest.kt` con 4 tests que fallan antes de
    crear la implementación y pasan después; `./gradlew test` en verde.

- [x] **T2. Preferencias y constantes.** RF-2, RF-4
  - Hecho cuando: `TermuxPreferenceConstants.java` (`TERMUX_APP`) define las 4 constantes nuevas (2 claves + 2 defaults)
    y `TermuxAppSharedPreferences.java` expone los 4 métodos con el patrón existente;
    `./gradlew test` en verde.

- [x] **T3. Estado y ViewModel.** RF-1, RF-5, RF-6, RF-7
  - Hecho cuando: `DebianInstallerStep` y los campos `step`/`wifiOnly` existen; el ViewModel
    tiene `showDebianInstaller(showIntro, wifiOnly)`, `setDebianInstallerWifiOnly` y
    `updateDebianInstallerProgress` fija `step = PROGRESO` y limpia `error`;
    `./gradlew test` en verde.

- [x] **T4. Textos en los tres locales.** RF-8
  - Hecho cuando: los 6 strings nuevos están en `values`, `values-es-rVE` y `values-pt-rBR`
    y no hay texto literal en la screen.

- [x] **T5. `DebianInstallerScreen` Expressive.** RF-1, RF-5, RF-6, RF-7, RF-8, RF-9
  - Hecho cuando: la screen compila con `@OptIn(ExperimentalMaterial3ExpressiveApi::class)`,
    usa `Scaffold(containerColor = surfaceContainerLowest)`,
    `LinearWavyProgressIndicator`, hero `>_`, checkbox cableado, botones píldora y preview
    con `DebianInstallerContent`; `./gradlew assembleDebug` en verde.

- [x] **T6. Cableado en `TermuxComposeActivity`.** RF-1..RF-4, RF-6
  - Hecho cuando: `ensureProotAndDebian` decide intro vs. arranque directo con la política,
    `confirmDebianInstall` valida red y persiste, `startDebianInstall` acepta `wifiOnly`, el
    retry reutiliza `mPendingWifiOnly` y el call site pasa los callbacks; `./gradlew test` en
    verde.

- [x] **T7. Validación final.** RNF-3
  - Hecho cuando: `./gradlew test`, `./gradlew :filemanager:test` y `./gradlew assembleDebug`
    en verde; verificado en dispositivo por el usuario el 2026-11-24 (primer arranque, error
    Wi-Fi inline, rotación, reintento y segundo arranque sin intro); `MEMORY.md` actualizado.
