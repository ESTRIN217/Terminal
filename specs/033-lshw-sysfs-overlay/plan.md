# Plan — Spec 033: `lshw` con sysfs no listable

Spec: `specs/033-lshw-sysfs-overlay/spec.md`. Diagnosis T1 realizada en el Infinix X6525
(2026-11-25): ver `spec.md` § Contexto.

## Archivos y responsabilidades

| Archivo | Responsabilidad | RF |
|---|---|---|
| `termux-shared/.../termux/TermuxConstants.java` | Rutas host de los directorios sintéticos bajo `DEBIAN_PROC_OVERLAY_DIR_PATH` | RF-2, RF-4, RF-6 |
| `termux-shared/.../termux/proot/SysOverlayLibrary.java` (nueva) | Decisiones puras y construcción ordenada de pares `{host, guest}` | RF-2, RF-3, RF-4, RF-5, RF-6, RF-7, RF-9 |
| `termux-shared/src/test/.../proot/SysOverlayLibraryTest.java` (nueva) | Tests JUnit sin Android | RF-9 |
| `termux-shared/.../proot/ProcStatOverlaySampler.java` | Sondeo de listabilidad, materialización idempotente de directorios, inclusión de los binds en orden | RF-2, RF-4, RF-6, RF-7, RF-8 |
| `termux-shared/.../shell/command/environment/ProotShellEnvironment.java` | Incluir la raíz exacta `/sys` en el enrutado de binds sysfs (antes solo `/sys/*`) | RF-9 |
| `docs/proot-debian-arm64-plan.md`, `README.md`, `wiki/limitaciones.html`, `CHANGELOG.md`, `MEMORY.md` | Documentación de causa y fix | RF-10 |

## Funciones puras (sin Android, sin I/O)

`SysOverlayLibrary` (estática, estilo `PciOverlayLibrary`):

- `static boolean rootOverlayNeeded(boolean classListable, boolean busListable)`
  → `!classListable`.
- `static boolean busOverlayNeeded(boolean classListable, boolean busListable)`
  → `classListable && !busListable`.
- `static List<String[]> overlays(boolean classListable, boolean busListable,
  @Nullable String rootPath, @Nullable String busPath)` → pares `{host, guest}` en este orden:
  1. si `!classListable` y `rootPath != null`: `{rootPath, "/sys"}`;
  2. si `!classListable`: uno por cada subárbol de `RESTORED_SYS_PATHS` con host == guest;
  3. si `classListable && !busListable` y `busPath != null`: `{busPath, "/sys/bus"}`.
  Nada si todo es listable o si el path de la vista correspondiente es `null` (RF-7).

`RESTORED_SYS_PATHS` = `"/sys/devices"`, `"/sys/firmware"`, `"/sys/kernel"`, `"/sys/block"`,
`"/sys/fs"`, `"/sys/module"` (RF-4). `"/sys/bus"` NO está en la lista (RF-5).

## Algoritmo (en `ProcStatOverlaySampler.prepareSessionOverlayBinds`)

```
classListable = isDirectoryReadable("/sys/class")
busListable   = isDirectoryReadable("/sys/bus")

sysRootBinds = prepareSysRootOverlayBinds(classListable, busListable)
   # si !classListable:
   #   mkdir -p <overlay>/sys-root/class
   #   mkdir -p <overlay>/sys-root/bus/pci/devices
   #   devolver SysOverlayLibrary.overlays(..., sysRootPath, null)
   # si classListable && !busListable:
   #   mkdir -p <overlay>/sys-bus-empty
   #   devolver SysOverlayLibrary.overlays(..., null, sysBusEmptyPath)
   # si no: lista vacía (sin I/O)

pciBinds = preparePciOverlayBinds(procPciRead, sysPciRead)   # sin cambios (spec 024)

binds = [cpuinfo] + sysRootBinds + pciBinds + [stat/meminfo/loadavg/uptime]
```

El orden importa: `buildProotCommand` emite los binds `/sys/*` después de `-b /sys` en el orden
recibido, así que la raíz sintética se aplica primero, los subárboles restaurados después y el
overlay PCI al final. Los binds `/proc/*` se emiten antes de `-b /sys` y no se ven afectados.

## Decisiones justificadas

1. **Listabilidad, no existencia.** `access(F_OK)` y `stat` tienen éxito en `/sys/class` en este
   dispositivo, pero `opendir` da `Permission denied`. Sondear existencia no detectaría el fallo
   de `lshw`. Se reutiliza `isDirectoryReadable()` (spec 024), que ya usa `File.list()`.
2. **Raíz sintética + restauración, no `/sys` vacío.** Sustituir `/sys` por un directorio vacío
   arregla `lshw` pero rompe `lscpu` (exit 1, pasa de 49 líneas a 1). Restaurar `/sys/devices`
   recupera `lscpu` sin reintroducir el crash. Medido en dispositivo.
3. **No restaurar `/sys/bus`.** Al restaurarlo, `lshw` vuelve a abortar: `scandir` sobre el
   directorio real no listable reactiva el `free()` inválido. Se validó con matrix de binds.
4. **Sin wrapper de `lshw`.** Igual que en spec 024: la vista vacía sirve a cualquier lector y no
   depende de qué herramienta se ejecute.
5. **Sin parche del binario.** El rootfs se instala y actualiza con `apt`; sustituir el binario
   sería frágil y rompería el gestor de paquetes.

## Estrategia de tests

- Tests en rojo primero para `SysOverlayLibrary` (RF-9): todo legible → 0 binds; solo bus → 1
  bind de `/sys/bus`; class no legible → 8 binds (raíz + 6 restaurados + PCI se añade aparte);
  `null` en las rutas → se omiten; orden exacto de los pares.
- Test de ensamblado en `ProotShellEnvironmentTest`: los binds sys se emiten tras `-b /sys` y en
  el orden dado; sin overlay el comando queda idéntico (RF-7).
- Gate: `./gradlew test` y `./gradlew :filemanager:test`.
- Verificación en dispositivo (RF-10): `lshw -quiet` exit 0 con árbol, `lscpu` 49 líneas,
  `lsblk` con el mismo error que el baseline, `htop --version`/`btop --version` sin regresión.
