# Tareas — Spec 036 (Ajustes X11 efectivos)

- [x] **T1. Política pura de efectos X11.** RF-1, RF-2, RF-3, RNF-1
  - Hecho cuando: `X11EmbeddedSettingsPolicy` mapea orientación, fullscreen y
    visibilidad de teclas; `X11EmbeddedSettingsPolicyTest` falla en rojo y pasa
    en verde con `./gradlew test`.

- [x] **T2. Observación de la sesión activa en la Activity.** RF-1, RF-2, RF-3, RF-7
  - Hecho cuando: `TermuxComposeActivity` reacciona al cambio de pestaña activa
    sin recrearse y aplica la política sin tocar las sesiones existentes.

- [x] **T3. Barras, orientación y teclas extra.** RF-1, RF-2, RF-3
  - Hecho cuando: con pestaña X11 activa se ocultan/muestran barras según
    `fullscreen`, se aplica la orientación elegida y la barra de teclas sigue
    `showAdditionalKbd`; al salir de X11 todo vuelve al estado normal.

- [x] **T4. Limitación honesta del modo táctil.** RF-4, RNF-3
  - Hecho cuando: el diálogo de `touchMode` desaparece de la pantalla X11 y se
    muestra el texto de limitación en los tres idiomas; el valor persistido no
    se toca.

- [x] **T5. Refresco de viewport en vivo.** RF-5
  - Hecho cuando: el listener de preferencias de `X11TabController` llama a
    `triggerCallback()` tras `reloadPreferences`, igual que el standalone.

- [x] **T6. Corrección de spec 017.** RF-6
  - Hecho cuando: spec 017 y sus tareas distinguen persistencia/UI de efecto
    real en la pestaña integrada.

- [x] **T7. Validación y cierre.** RNF-5
  - Hecho cuando: `./gradlew test`, `./gradlew :filemanager:test` y
    `./gradlew assembleDebug` en verde; verificación en dispositivo pendiente
    o realizada; `MEMORY.md` actualizado.
  - Progreso 2026-11-26: tests/build verdes, grep de literales limpio. Sin
    dispositivo (adb sin conexión); verificación visual pendiente.
