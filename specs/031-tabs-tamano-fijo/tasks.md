# Tareas — Spec 031

- [x] **T1. Redactar spec, plan y tareas.** RF-1..RF-4, RNF-1..RNF-4
  - Hecho cuando: existen `spec.md`, `plan.md` y `tasks.md` en `specs/031-tabs-tamano-fijo/`
    con el ancho de 120 dp y el scroll horizontal confirmados.

- [ ] **T2. Ancho fijo en `SessionTabs`.** RF-1, RF-2, RF-3, RF-4, RNF-3
  - Hecho cuando: `SecondaryScrollableTabRow` usa `minTabWidth = 120.dp` y cada `SessionTab`
    lleva `Modifier.width(120.dp)`; elipsis, icono, cierre, indicador y divisor siguen intactos;
    `./gradlew test` y `./gradlew assembleDebug` en verde.

- [x] **T3. Validación final.** RNF-4
  - Hecho cuando: verificado en dispositivo el ancho igual de dos pestañas con nombres distintos,
    el recorte con elipsis, **el botón de cierre visible (RF-2)**, el scroll con varias pestañas y
    el indicador; `MEMORY.md` actualizado y spec cerrada.
