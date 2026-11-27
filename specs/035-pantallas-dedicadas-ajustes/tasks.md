# Tareas — Spec 035 (Pantallas dedicadas de Ajustes)

- [x] **T1. Pantalla de Apariencia.** RF-1
  - Hecho cuando: `AppearanceSettingsScreen` contiene tamaño de fuente,
    selector e importación de fuente, ligaduras y esquema de color; el picker
    sigue llegando desde la Activity.

- [x] **T2. Pantalla de Terminal.** RF-2
  - Hecho cuando: `TerminalSettingsScreen` contiene teclas extra, margen y
    mantener pantalla encendida, con los mismos setters.

- [x] **T3. Pantalla de Teclado.** RF-3
  - Hecho cuando: `KeyboardSettingsScreen` contiene las dos preferencias del
    teclado virtual y una fila que abre la categoría X11 en móvil y en dos
    paneles.

- [x] **T4. Pantalla de Depuración.** RF-4
  - Hecho cuando: `DebuggingSettingsScreen` contiene nivel de log, registro de
    teclas, notificaciones y los niveles de los plugins instalados.

- [x] **T5. Pantalla de Experimental.** RF-5
  - Hecho cuando: `ExperimentalSettingsScreen` contiene renderer nativo y
    fuerza de 60 Hz.

- [x] **T6. Pantalla de GPU.** RF-6
  - Hecho cuando: `GpuSettingsScreen` contiene el panel de estado, botones,
    VirGL y llvmpipe con el mismo comportamiento que en la spec 034.

- [x] **T7. Despacho y retirada de «Ajustes generales».** RF-7, RF-8, RF-9
  - Hecho cuando: el esqueleto abre la pantalla correcta desde la tarjeta y
    desde la búsqueda; la categoría GENERAL ya no existe; ninguna clave ni
    setter cambió.

- [x] **T8. Validación y cierre.** RNF-3, RNF-5
  - Hecho cuando: `./gradlew test`, `./gradlew :filemanager:test` y
    `./gradlew assembleDebug` en verde, grep de literales limpio, verificación
    en dispositivo pendiente o realizada, `MEMORY.md` y spec actualizados.
  - Progreso 2026-11-26: build/tests verdes, grep limpio. Sin dispositivo (adb
    sin conexión); verificación visual pendiente.

- [x] **T9. Alineación con `~/ui-polish-md3` (enmienda 2026-11-27).** RF-1 a RF-6
  - Hecho cuando: no queda `SettingsCardGroup`; las listas usan una Surface
    por fila con `groupedCardShape`, iconos planos de 22 dp y claves estables;
    búsqueda sin resultados muestra icono `SearchOff`. Tests y build verdes.
