# MEMORY.md — Terminal
## Estado actual
- **v3.1.0 PUBLICADA (2026-10-30/31)**: tag `v3.1.0` (`a8932425`), release en GitHub
  con APK firmado (`terminal_3.1.0_universal.apk`) + `sha256sums` renombrados al
  patrón correcto + los `+github-debug` de CI. En master (`aeacac26`).
  **Pendiente:** commit de reajustes del sitio (`public/`, usuario) +
  `update-site.py` + `firebase deploy --only hosting` (sitio y wiki, dos targets).
- **Sitio (`public/`) reajustado (2026-10-31 → 2026-11-09)**: footer de 4 columnas, cards
  podadas a 4, FAQ ampliada; el 2026-11-09 API 8.0/26 pasó a **7.0/24** en el texto de
  requisitos, en el JSON-LD y en `wiki/`. El `404.html` del sitio se dejó SIN datos
  que caducan
  (enlaces a `/releases/latest`, sin versión/fecha horneada).
- **Spec 025 CERRADA (2026-11-09; verificada en dispositivo por el mantenedor)**: `specs/025-navegador-custom-tabs/` — spec 022 REVERTIDA: GeckoView fuera (catálogo, repo Mozilla, AAR, código, strings, licencias); APK debug universal ~42.5 MB (era ~140 MB), sin `libxul.so`/`:sandboxed_tab_*`; `minSdk` restituido a **24**; `compileSdk` 37.2 y `targetSdk` 28 intactos; `androidx.browser` 1.10.0; clave `KEY_LINKS_OPEN_INTERNAL` intacta. Tests verdes; drawer → «Abrir en navegador» (Custom Tab a google.com). Pendiente de release/tag con `update-site.py` (APK release cifra R8 vía CI) y firebase deploy hosting (sitio y wiki).
- **Wiki revisada (2026-10-31, `aeacac26`)**: API 26/APK ~104 MB, navegador interno,
  ejecutar/descomprimir, abrir enlaces; nueva página `tecnicos.html` (internals proot+rootfs, CI, SDD).
  Versionless, sin JS. Sin desplegar.

## Decisiones permanentes
- **Imágenes del sitio → JPEG**: PNG con degradado → `ffmpeg -vf format=yuvj420p
  -q:v 3`. Sin canal alpha real en las capturas; ~7× menos peso. Las imágenes
  viven en `public/img/*.jpg`; `icon-192.png` queda como PNG (transparencia real).
- **Wiki y 404 versionless**: la wiki y los 404 no llevan número de
  versión horneado; los datos que caducan del sitio principal van solo en
  `public/index.html` bajo `data-site=` (los actualiza `update-site.py`, que
  hoy SOLO procesa ese fichero).
- **`nvim` en DEBIAN_EDITOR_CANDIDATES** (enmienda spec 009 RF-2, 2026-10-29):
  `apt install neovim` da `usr/bin/nvim`. Test de regreso:
  `EditorPolicyTest.debianCandidatesIncludeNvim`.
- **Spec 022 R8 verificado** (2026-10-30, release 3.1.0). Header → «cerrada».
- **Spec 020** header → «cerrada» (verificada en dispositivo 2026-10-26).

## Residuales y limitaciones conocidas
- btop ≥80×24, Adreno sin validar en hardware, glxinfo BadMatch rootless,
  Zink/OpenCL sin vía, Sixel/animaciones no soportadas. Zutty congelado bajo VirGL
  (documentado en `limitaciones.html #virgl-zutty`); inofensivo.
- 017 fuera de alcance: ekbar completo, `extra_keys_config`, `userActions`.
- Android Studio ARM64: guía en `wiki/android-studio.html`. Parche skiko
  (`libskiko-linux-arm64.so` → Maven `skiko-awt-runtime-linux-arm64`).

## Spec 021 — Almacenamiento USB (CERRADA 2026-10-28)
- **Reglas permanentes:** vía bind `-b /storage:$HOME/storage` (SELinux deniega
  readdir de `/storage`, no el hijo); puente de ficheros descartado;
  `lsblk` NO leerá sysfs real (SELinux untrusted_app); no usar
  `ACTION_MEDIA_MOUNTED` (restringido).

## Spec 024 — `lspci` overlay PCI vacío (CERRADA 2026-11-09, verificada en dispositivo)
- Android oculta `/proc/bus/pci/devices` y `/sys/bus/pci/devices` a `untrusted_app`;
  en ARM64 no hay PCI real, así que se bindean fichero/dir vacíos tras su padre
  (`-b /proc`/`-b /sys`); si PCI es legible, vía nativa. `lspci` exit 0 vacío.
