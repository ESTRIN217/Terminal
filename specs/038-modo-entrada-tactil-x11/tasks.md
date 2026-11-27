# Tareas — Spec 038 (Modo de entrada táctil X11)

- [x] **T1. Política pura de modos y gestos.** RF-2 a RF-6, RNF-1
  - Hecho cuando: `X11TouchModePolicy` mapea el pref, clasifica tap/drag y
    escala deltas; `X11TouchModePolicyTest` pasa en rojo → verde.

- [x] **T2. Manejo táctil en X11TabController.** RF-2 a RF-6
  - Hecho cuando: `handleTouch` implementa directo, simulado y trackpad con el
    sender existente; el estado se reinicia al cambiar de modo o de vista y el
    listener de preferencias vuelve a leer el modo.

- [x] **T3. Delegación desde X11SessionHost.** RF-2
  - Hecho cuando: el listener de la vista llama al controlador; el modo directo
    conserva el comportamiento multidedo anterior.

- [x] **T4. Selector y nota honesta.** RF-1, RF-8
  - Hecho cuando: el selector de modo vuelve a la pantalla X11 con tres opciones
    y la nota habla solo de gestos avanzados, en los tres idiomas.

- [x] **T5. Validación y cierre.** RF-7, RNF-3, RNF-5
  - Hecho cuando: spec 036 corregida, grep de literales limpio, tests y build
    en verde, verificación en dispositivo y `MEMORY.md` actualizado.
