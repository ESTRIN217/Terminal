# Tareas 024 — Overlay PCI vacío para `lspci`

Spec: `specs/024-lspci-overlay/spec.md` · Plan: `plan.md`.
Cada tarea que añade tests es test-primero (rojo), luego código, `./gradlew test` verde.

- [x] **T1. Librería pura `PciOverlayLibrary` con tests.** RF-2/RF-3/NFR-3
  - `overlays(procReadable, sysReadable, procPath, sysPath)` con rutas guest `/proc/bus/pci/devices` y `/sys/bus/pci/devices`.
  - Hecho cuando: `PciOverlayLibraryTest` en rojo → código → verde (ambas, ninguna, parcial, path nulo).

- [x] **T2. Constantes + glue PCI en `ProcStatOverlaySampler`.** RF-2/RF-4/RF-6
  - `DEBIAN_PROC_OVERLAY_PCI_DEVICES_FILE_PATH` y `DEBIAN_SYS_OVERLAY_PCI_DEVICES_DIR_PATH` en `TermuxConstants`.
  - `prepareSessionOverlayBinds`: probes (`isDirectlyReadable` fichero, `isDirectoryReadable` directorio), materialización de vacíos (fichero atómico + dir), binds PCI incluidos en la guarda `return null` y en el early-return estático y en la rama sampler.
  - Hecho cuando: `./gradlew test` verde; sesión solo-PCI no arranca sampler.

- [x] **T3. Partición de binds en `ProotShellEnvironment`.** RF-2/NFR-5
  - Binds `/proc/*` tras `-b /proc`, `/sys/*` tras `-b /sys`; `null`/vacío idéntico al layout vigente.
  - Hecho cuando: `ProotShellEnvironmentTest` (mixed, solo-sys, solo-proc) verde y tests previos sin cambio.

- [x] **T4. Build completo.** `./gradlew test` (o `:termux-shared:test` + `:app:test`) y `./gradlew assembleDebug` si toolchain lo permite.
  - Hecho cuando: verde completo sin regresión.

- [x] **T5. Sync de docs + MEMORY.** RF-7
  - `docs/proot-debian-arm64-plan.md` §7: registrar overlay PCI vacío (spec 024) junto a 010/019; `wiki/limitaciones.html` si menciona `lspci`.
  - `MEMORY.md`: estado y decisión (máx ~50 líneas, sin datos sensibles).
  - Hecho cuando: docs sin contradicciones.

- [x] **T6. Validación en dispositivo + cierre.**
  - En stock `enforcing` sin root: `lspci` / `lspci -n` exit 0 vacío, sin `Permission denied`; `htop`/`btop`/`lsblk` sin regresión. Actualizar esta spec a cerrada.
  - Hecho cuando: criterios de finalización verificados.
  - **Cerrada (2026-11-09):** verificada en dispositivo por el mantenedor; spec en `cerrada`.
