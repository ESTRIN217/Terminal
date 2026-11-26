# Tareas — Spec 033: `lshw` con sysfs no listable

Spec: `specs/033-lshw-sysfs-overlay/spec.md` · Plan: `plan.md`.

- [x] **T1. Reproducir y aislar el fallo en dispositivo.** RF-1
  - Hecho cuando (2026-11-25, Infinix X6525, `adb run-as` + comando proot de la app):
    `munmap_chunk(): invalid pointer`, exit 134 reproducido; backtrace en
    `lshw+0x772b8` (`free()` inválido en escaneo sysfs); descartados los overlays 010/019/024;
    validada la configuración correcta (`lshw` exit 0, `lscpu` sin cambios).

- [x] **T2. Test en rojo de las decisiones puras de `SysOverlayLibrary`.** RF-2, RF-3, RF-4,
  RF-5, RF-7, RF-9
  - Hecho cuando: `SysOverlayLibraryTest` falla por clase inexistente y cubre nativo, solo bus,
    raíz sintética, orden de binds y rutas `null`.

- [x] **T3. Implementar `SysOverlayLibrary` y las constantes en `TermuxConstants`.** RF-2, RF-3,
  RF-4, RF-6, RF-9
  - Hecho cuando: tests de T2 en verde; las rutas nuevas cuelgan de
    `DEBIAN_PROC_OVERLAY_DIR_PATH`; `./gradlew test` verde.

- [x] **T4. Materializar y cablear los binds en `ProcStatOverlaySampler`.** RF-2, RF-4, RF-6,
  RF-7, RF-8
  - Hecho cuando: sondeo con `isDirectoryReadable`, creación idempotente de `sys-root/class`,
    `sys-root/bus/pci/devices` y `sys-bus-empty`, binds en el orden del plan; sin cambios cuando
    todo es listable; `./gradlew test` verde.

- [x] **T5. Verificar el ensamblado del comando proot.** RF-7, RF-9
  - Hecho cuando: test de `ProotShellEnvironmentTest` confirma que los binds sys van tras
    `-b /sys` en orden y que sin overlay el comando es idéntico.

- [x] **T6. Validación en dispositivo.** RF-1, RF-10
  - Hecho cuando: `lshw -quiet` exit 0 con 59 líneas; `lscpu` exit 0 con 49 líneas; `lsblk`
    con el mismo error que el baseline; `htop`/`btop` sin regresión. Actualizar T1/spec a cerrada.

- [x] **T7. Documentación y cierre.** RF-10
  - Hecho cuando: `docs/proot-debian-arm64-plan.md` §7, `README.md`/`wiki/limitaciones.html`,
    `CHANGELOG.md` y `MEMORY.md` actualizados; `./gradlew test`, `./gradlew :filemanager:test` y
    `assembleDebug` verdes.
