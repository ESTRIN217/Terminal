# Spec 024 — lspci operativo en Android ocultando PCI a `untrusted_app`

Estado: **cerrada (2026-11-09; T1–T6 implementadas, `./gradlew test` verde y verificada en dispositivo por el mantenedor)**

## Contexto y objetivo

En el guest Debian `lspci` muere a su arranque en Android stock:

```
root@localhost:~# lspci
lspci: Cannot open /proc/bus/pci/devices
root@localhost:~# ls -la /proc/bus/pci/
ls: cannot access '/proc/bus/pci/devices': Permission denied
root@localhost:~# ls /sys/bus/pci/devices/
ls: cannot open directory '/sys/bus/pci/devices/': Permission denied
root@localhost:~# ls /sys/devices/pci*
ls: cannot access '/sys/devices/pci*': No such file or directory
```

Causas verificadas en dispositivo (kernel `6.6.89-android15-8`, `aarch64`):

- `/proc/bus/pci/` existe pero `devices` da `-??????????` (nombre visible, `stat`/`open` denegados): patrón `hidepid=invisible` + SELinux `untrusted_app` (`mount` muestra `proc on /proc type proc (gid=3009,hidepid=invisible)`).
- `/sys/bus/pci/devices/` deniega `readdir` con la misma política.
- El `root@localhost` de proot es *fake root*: el UID real es el de la app, no 0; no se puede leer PCI real sin root/Magisk.

En móviles ARM64 Android normalmente **no hay bus PCI real expuesto**, así que la salida correcta de `lspci` es vacía con exit 0, no `Permission denied`. La herramienta no debe ser fatal.

Objetivo: que `lspci` en el rootfs Debian arranque sin root, sin Magisk ni permisos extra, sirviendo vistas vacías legibles vía proot bind, con la misma técnica de overlay sintético de las specs 010/019. Si el host **sí** permite leer PCI real, se mantiene la vía nativa pura.

## Usuarios

- El usuario del terminal Debian que ejecuta `lspci` y espera no morir con `Cannot open /proc/bus/pci/devices` en un móvil ARM64 sin PCI.
- Validación en dispositivo: mantenedor, hardware stock SELinux `enforcing`, sin root.

## Historias de usuario

- HU-1. Como usuario, quiero que `lspci` arranque sin error fatal en mi móvil, para que los scripts que lo llaman no fallen.
- HU-2. Como usuario, quiero que en un dispositivo donde PCI sí sea legible, `lspci` siga mostrando los dispositivos reales.

## Definiciones

- **Overlay PCI vacío.** Snapshot estático bajo `files/proc-stat-overlay/`: `pci-devices` (fichero vacío, 0 bytes) servido como `/proc/bus/pci/devices`, y `sys-pci-devices/` (directorio vacío) servido como `/sys/bus/pci/devices`. Representa «lspci ve cero buses PCI» sin inventar datos.
- **Fuente directa PCI.** Situación en la que el proceso de la app puede abrir `/proc/bus/pci/devices` (fichero) y listar `/sys/bus/pci/devices` (directorio). Se sondea con apertura real al preparar cada sesión; nunca se asume.
- **Bind estático.** Snapshot de bajo coste, generado al arrancar la sesión y compartido entre sesiones; sin sampler vivo (PCI no cambia por tick).

## Requisitos funcionales

- RF-1: CUANDO el usuario lanza `lspci` en el rootfs Debian en un dispositivo donde `/proc/bus/pci/devices` y/o `/sys/bus/pci/devices` están denegados, EL SISTEMA arranca `lspci` sin el mensaje fatal `Cannot open /proc/bus/pci/devices` (salida vacía, exit 0).
- RF-2: MIENTRAS se arranca una sesión proot Debian y alguna fuente PCI está bloqueada, EL SISTEMA publica (regenerando idempotente en cada arranque) los overlays vacíos necesarios y los bindea **después** de su bind de directorio padre (`-b /proc` para `/proc/bus/pci/devices`, `-b /sys` para `/sys/bus/pci/devices`).
- RF-3: SI ambas fuentes PCI son directamente legibles, ENTONCES EL SISTEMA no publica overlay ni bind PCI: vía nativa pura, inventario real intacto.
- RF-4: SI la creación del fichero/directorio overlay falla, ENTONCES EL SISTEMA registra el motivo, omite ese bind y la sesión sigue funcionando (degradación a vía nativa; `lspci` fallará como hoy si sigue bloqueado, sin romper nada más).
- RF-5: EL MECANISMO es genérico a nivel «PCI vacío legible» y no conoce a `lspci`: otras herramientas que lean esas rutas se benefician sin criterios propios.
- RF-6: LA ESCRITURA del fichero vacío usa la misma disciplina atómica (temporal + `rename`) que specs 010/019 para nunca dejar contenido a medias.
- RF-7: EL SISTEMA documenta la limitación resuelta en `docs/proot-debian-arm64-plan.md` §7 y `wiki/limitaciones.html`/README en la release.

## Requisitos no funcionales

- NFR-1: Sin root, sin Magisk, sin permisos extra, sin dependencias nuevas (constitución §1).
- NFR-2: Coste acotado: crear un fichero vacío y un directorio por arranque de sesión; sin hilos ni muestreo.
- NFR-3: Lógica de decisión y orden de binds en funciones puras con tests JUnit sin Android (constitución #3).
- NFR-4: Compatible con failsafe/plugins: solo afecta a sesiones proot Debian; el resto intacto.
- NFR-5: `ProotShellEnvironment` sigue emitiendo el comando idéntico cuando no hay overlay.

## Casos límite

- **Overlay residual de sesiones anteriores:** se recrean/verifican en cada arranque; sin estado caduco.
- **Solo una fuente bloqueada:** se bindea solo esa (p. ej. `/proc` legible pero `/sys` no).
- **Varias sesiones a la vez:** comparten los mismos snapshots vacíos; no hay escrituras concurrentes contradictorias.
- **Dispositivo con PCI real legible (VM, root, permissive):** no hay bind, `lspci` enumera hardware real.

## Fuera de alcance

- Hacer legible PCI real sin root (Magisk, kernel custom, SELinux permissive).
- Sintetizar dispositivos PCI falsos (inventar vendor/device/class).
- Wrapper `lspci` en `usr/local/bin` (descartado: el overlay sirve para cualquier lector de esas rutas).
- Binds adicionales de `/sys/devices/pci*` o `/dev/bus/pci`.

## Criterios de finalización

- [x] `./gradlew test` verde con tests de la decisión pura (ambas bloqueadas → 2 binds, legibles → 0, parcial → 1) y del ensamblado proot (bind `/proc` tras `-b /proc`, bind `/sys` tras `-b /sys`).
- [x] En dispositivo stock `enforcing` sin root: `lspci` y `lspci -n` terminan con exit 0 y salida vacía, sin `Permission denied`; `htop`/`btop`/`lsblk` sin regresión.
- [x] Doc §7 actualizada.
