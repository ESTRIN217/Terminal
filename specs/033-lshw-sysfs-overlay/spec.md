# Spec 033 — `lshw` operativo con sysfs no listable en Android

Estado: **cerrada (2026-11-25; T1–T7 implementadas, verificada en dispositivo por el mantenedor)**

## Contexto y objetivo

En el guest Debian `lshw` aborta en el Infinix X6525 (Android 13, kernel 5.4.210, SELinux
`enforcing`, sin root) sin llegar a imprimir el árbol:

```
root@localhost:~# lshw
munmap_chunk(): invalid pointer
Aborted
```

Reproducido el 2026-11-25 desde `adb` con el mismo comando proot de la app (binds, `-0` y
`LD_PRELOAD=/usr/libexec/termux-linkfix.so`): `munmap_chunk(): invalid pointer`, exit 134.
Sin linkfix el mismo fallo se manifiesta como SIGSEGV. El backtrace sitúa el `free()` inválido
en el escaneo sysfs de `lshw` (`/usr/bin/lshw+0x772b8`).

Causa verificada: el UID de la app puede `access()`/`stat()` las rutas de `/sys`, pero `opendir()`
da `Permission denied`. `lshw` 02.19 (`02.19.git.2021.06.19.996aaad9c7-2.1`) recorre `/sys/bus`
y `/sys/class` con `scandir()`; cuando `readdir` está denegado, `scandir` devuelve `-1` y deja
`namelist` sin inicializar, que luego se libera → corrupción del heap y abort. No es una
restricción de permisos de lectura de ficheros concretos ni una interacción con los overlays de
las specs 010/019/024: al quitar todos esos binds el crash persiste.

Objetivo: que `lshw` termine con exit 0 y emita el inventario en stock `enforcing`, sirviendo
vistas vacías legibles de los directorios sysfs no listables mediante la misma técnica de
overlay de las specs 010/019/024, sin root ni permisos extra, conservando la vía nativa cuando
el dispositivo sí permite listar sysfs.

## Usuarios

- El usuario del terminal Debian que ejecuta `lshw` y espera un inventario en vez de un abort.
- El mantenedor, que valida en el Infinix X6525 con `adb`, stock `enforcing`, sin root.

## Historias de usuario

- HU-1. Como usuario, quiero que `lshw` termine sin abortar en mi móvil, para poder usarlo en scripts.
- HU-2. Como usuario, quiero conservar los datos sysfs que sí son legibles (por ejemplo la
  topología CPU que usa `lscpu`), para no perder información por arreglar `lshw`.
- HU-3. Como usuario de un dispositivo con sysfs listable, quiero que no se añada ningún bind,
  para seguir viendo el hardware real.

## Definiciones

- **Directorio no listable.** Directorio cuyo `opendir`/`readdir` falla para el UID de la app aun
  cuando `access(F_OK)` y `stat` tienen éxito. Se sondea con apertura real, no con existencia.
- **Raíz sysfs sintética.** Directorio vacío bajo `files/proc-stat-overlay/` que contiene `class/`
  y `bus/` (y `bus/pci/devices/`), servido como `/sys` mediante bind.
- **Subárbol restaurado.** Bind específico de un subárbol real (`/sys/devices`, etc.) colocado
  después del bind de la raíz sintética para conservar los ficheros legibles individualmente.
- **Overlay PCI vacío.** El directorio vacío de la spec 024 servido como
  `/sys/bus/pci/devices`.

## Requisitos funcionales

- RF-1: CUANDO el usuario ejecuta `lshw` en el guest Debian en un dispositivo donde `/sys/class`
  o `/sys/bus` no son listables, EL SISTEMA termina con exit 0 y emite el árbol de hardware, sin
  `munmap_chunk(): invalid pointer` ni `Aborted`.
- RF-2: MIENTRAS se prepara cada sesión proot Debian, EL SISTEMA sondea con una apertura real la
  listabilidad de `/sys/class` y `/sys/bus`; solo publica overlay para los directorios no
  listables.
- RF-3: SI `/sys/class` es listable y `/sys/bus` no, ENTONCES EL SISTEMA publica únicamente una
  vista vacía legible de `/sys/bus`, sin reemplazar la raíz `/sys`.
- RF-4: SI `/sys/class` no es listable, ENTONCES EL SISTEMA publica una raíz sysfs sintética con
  `class/` y `bus/` vacíos y restaura, mediante binds específicos posteriores, los subárboles
  reales `/sys/devices`, `/sys/firmware`, `/sys/kernel`, `/sys/block`, `/sys/fs` y `/sys/module`.
- RF-5: EL SISTEMA NO restaura `/sys/bus` real: se comprobó en dispositivo que reintroduce el
  abort de `lshw`; la vista vacía es la respuesta correcta porque el directorio no es listable.
- RF-6: EL SISTEMA mantiene el overlay PCI vacío de la spec 024: `/sys/bus/pci/devices` se sirve
  como directorio vacío legible, dentro de la raíz sintética cuando esta se usa.
- RF-7: SI ambos directorios son listables y PCI es legible, ENTONCES EL SISTEMA no emite binds
  nuevos: vía nativa pura y comando proot idéntico al actual.
- RF-8: SI falla la creación de los directorios sintéticos, ENTONCES EL SISTEMA registra el
  motivo, omite los binds afectados y la sesión sigue funcionando.
- RF-9: LA LÓGICA de decisión y el orden de binds residen en funciones puras con tests JUnit que
  corren sin Android (constitución §3 y §4).
- RF-10: EL SISTEMA verifica en dispositivo que `lshw` sale 0 y que `lscpu`, `htop`, `btop` y
  `lspci` no tienen regresión, y documenta la limitación resuelta en
  `docs/proot-debian-arm64-plan.md` §7 y `MEMORY.md`.

## Requisitos no funcionales

- NFR-1: Sin root, sin Magisk, sin permisos extra y sin dependencias nuevas (constitución §1).
- NFR-2: Sin hilos ni muestreo: los directorios son estáticos por arranque de sesión.
- NFR-3: Compatible con las specs 010/019/024; sus binds siguen emitiéndose igual.
- NFR-4: Solo afecta a sesiones proot Debian; el resto de la app queda intacto.

## Casos límite

- **Dispositivo con sysfs listable (root/permissive):** sin binds nuevos, `lshw` enumera el
  hardware real.
- **Solo `/sys/bus` bloqueado:** se bindea solo el directorio vacío de `/sys/bus`.
- **Solo `/sys/class` bloqueado:** se usa la raíz sintética completa.
- **Creación parcial de directorios:** se omite solo el bind cuyo directorio no se pudo crear;
  los demás se mantienen.
- **Varias sesiones:** comparten los mismos directorios vacíos; la creación es idempotente.
- **PCI legible pero `class` no:** se mantiene la vía nativa para `/sys/bus/pci/devices` dentro de
  la raíz sintética solo si el dispositivo lo permite.

## Fuera de alcance

- Parchear o recompilar el binario de `lshw` ni distribuir una versión propia.
- Wrapper de `lshw` en `usr/local/bin` (descartado: el overlay sirve a cualquier lector).
- Hacer legible sysfs real sin root, inventar dispositivos o sintetizar atributos de hardware.
- Restaurar `/sys/bus` real (RF-5).
- Tocar el comando proot base ni los overlays de procfs existentes.

## Criterios de finalización

- [x] `./gradlew test` y `./gradlew :filemanager:test` verdes con tests de decisión pura (raíz
      sintética, solo bus, nativo, creación fallida) y de orden de binds.
- [x] En dispositivo stock `enforcing` sin root: `lshw` exit 0 con árbol, `lscpu` sin cambios
      frente al baseline, `htop`/`btop`/`lspci` sin regresión.
- [x] `docs/proot-debian-arm64-plan.md` §7 y `MEMORY.md` actualizados.

## Dudas abiertas

Ninguna: la decisiones de diseño quedaron resueltas con las mediciones de T1.
