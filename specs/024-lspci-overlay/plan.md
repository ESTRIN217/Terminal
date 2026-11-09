# Plan 024 — Overlay PCI vacío para `lspci`

Spec manda: `specs/024-lspci-overlay/spec.md` (aprobada).

## Archivos y responsabilidades

| Archivo | Cambio | RF |
|---|---|---|
| `termux-shared/.../termux/proot/PciOverlayLibrary.java` (NUEVO) | Funciones puras: decisión de overlays PCI y rutas guest | RF-2/3, NFR-3 |
| `termux-shared/.../termux/proot/ProcStatOverlaySampler.java` | `prepareSessionOverlayBinds` sondea PCI (fichero + directorio), materializa vacíos y añade binds; `isDirectoryReadable()` | RF-2/4/6 |
| `termux-shared/.../termux/TermuxConstants.java` | Constantes `DEBIAN_PROC_OVERLAY_PCI_DEVICES_FILE_PATH` y `DEBIAN_SYS_OVERLAY_PCI_DEVICES_DIR_PATH` | RF-2 |
| `termux-shared/.../environment/ProotShellEnvironment.java` | `buildProotCommand` particiona `overlayBinds`: `/proc/*` tras `-b /proc`, `/sys/*` tras `-b /sys` | RF-2, NFR-5 |
| `termux-shared/src/test/.../PciOverlayLibraryTest.java` (NUEVO) | Tests de la decisión pura | NFR-3 |
| `app/src/test/.../ProotShellEnvironmentTest.java` | Tests de orden `/proc` vs `/sys` y constantes | RF-2 |
| `docs/proot-debian-arm64-plan.md` §7 + `wiki/limitaciones.html` | Sync de la limitación resuelta | RF-7 |

`TermuxService` y el módulo proot C **no** cambian (reutilizan la lista existente de binds).

## Funciones puras

En `PciOverlayLibrary`:

- ` overlays(procReadable:boolean, sysReadable:boolean, procOverlayPath:String?, sysOverlayPath:String?) -> List<String[]> `
  Solo las fuentes bloqueadas con path no nulo producen bind. Valida rutas nulas.

- ` guestPaths consantes ` `/proc/bus/pci/devices` y `/sys/bus/pci/devices`.

En el sampler:

- ` isDirectoryReadable(String) -> boolean ` vía `list()` (un directorio denegado devuelve `null`). Separado de `isDirectlyReadable` (fichero) porque abrir un directorio como `FileInputStream` siempre falla.

Decisión de sesión: si `!procReadable || !sysReadable` hay overlay PCI estático aunque stat/mem/load/uptime/cpuinfo sean nativos (modifica la guarda `return null` y el early-return solo-cpuinfo para incluir PCI).

## Algoritmo (pseudocódigo de `prepareSessionOverlayBinds`)

```
procPciRead ← isDirectlyReadable("/proc/bus/pci/devices")
sysPciRead  ← isDirectoryReadable("/sys/bus/pci/devices")
pciBinds    ← []   // se calculan tras asegurar dir overlay, como cpuinfo

SI (statRead && memRead && loadRead && uptimeRead && cpuInfoBind==null && procPciRead && sysPciRead) → RETURN null

asegurar directorio overlay (como hoy)
SI (!procPciRead || !sysPciRead):
  asegurar fichero vacío pci-devices (atómico, solo si falta o vacío) y dir vacío sys-pci-devices
  SI host existe:
    pciBinds ← PciOverlayLibrary.overlays(procPciRead, sysPciRead, paths...)
  // si no existe → log + omitir (RF-4)

binds ← cpuInfoBind? + pciBinds
SI (statRead && memRead && loadRead && uptimeRead):
  RETURN binds  // solo estáticos (cpuinfo/PCI), sin sampler
... sampler vivo como hoy ... + pciBinds ya en binds
RETURN binds
```

Nota: en la rama con sampler, hay que insertar `pciBinds` además de `cpuInfoBind`. Sesión con solo-PCI (sin cpuinfo, sin live) retorna binds sin sampler ni contador interno, igual que solo-cpuinfo (no-op seguro en `onProotSessionRemoved`).

## Interfaz

- Binds como `String[]{host, guest}` en la lista única existente de `buildProotCommand`.
- `ProotShellEnvironment.buildProotCommand` particiona por prefijo guest:
  - guest empieza por `/proc/` → tras `-b /proc` (sombra al directorio, mecanismo spec 010)
  - guest empieza por `/sys/` → tras `-b /sys` (sombra al directorio)
  - cualquier otro → tras `/proc` (compatibilidad hacia atrás, hoy son todos `/proc/`)

## Decisiones con alternativa descartada

- **Overlay vacío vs wrapper `lspci` en rootfs:** se elige overlay (sirve a cualquier lector de esas rutas, coherente con 010/019; wrapper quedaría atado a `lspci` y no ayudaría a `pciutils -v` ni a otras herramientas). Alternativa descartada por alcance menor.
- **Bind `/sys` tras `-b /sys` vs todo tras `-b /proc`:** si el bind `/sys/bus/pci/devices` se emitiera antes de `-b /sys`, el directorio padre lo sombrearía y el overlay no surtiría efecto. Partición por prefijo es la vía correcta.
- **Crear fichero vacío con `writeSnapshotAtomic("", …)` vs `createNewFile`:** se reutiliza atómico para RF-6; si ya existe se deja intacto (idempotente, coste nulo).
- **Directorio vacío `sys-pci-devices/` vs fichero:** `lspci` hace `readdir` sobre `/sys/bus/pci/devices`, necesita que el host sea directorio, no fichero.

## Estrategia de tests (`./gradlew test`)

- `PciOverlayLibraryTest`: ambas bloqueadas → 2 binds en orden proc,sys; legibles → 0; parcial → 1; path nulo se omite.
- `ProotShellEnvironmentTest`: mixed `/proc`+`/sys` → orden correcto por índices; solo `/sys` → tras `/sys`; solo `/proc` → tras `/proc` (no rompe tests previos); constantes bajo `DEBIAN_PROC_OVERLAY_DIR_PATH`.
