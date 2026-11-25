# MEMORY.md — Terminal
## Estado actual
- **v3.1.0 PUBLICADA** (tag `v3.1.0`, `a8932425`; master `aeacac26`): release con APK firmado + `sha256sums` renombrados. Pendiente: commit de reajustes del sitio + `update-site.py` + `firebase deploy --only hosting` (sitio y wiki, dos targets).
- **Spec 025 CERRADA** (2026-11-09, verificada en dispositivo): GeckoView revertido → Custom Tabs; APK debug universal ~42.5 MB (era ~140 MB), sin `libxul.so`/`:sandboxed_tab_*`; `minSdk` 24, `compileSdk` 37.2, `targetSdk` 28; `androidx.browser` 1.10.0; clave `KEY_LINKS_OPEN_INTERNAL` intacta. Pendiente release/tag y deploy.
- Sitio `public/` y wiki reajustados (→ 2026-11-09): API 7.0/24 en requisitos, JSON-LD y `wiki/`; `404.html` versionless. Wiki con `tecnicos.html`, sin JS. Sin desplegar.

## Decisiones permanentes
- **Imágenes del sitio → JPEG**: PNG con degradado → `ffmpeg -vf format=yuvj420p -q:v 3`; ~7× menos peso. `public/img/*.jpg`; `icon-192.png` queda PNG (transparencia real).
- **Wiki y 404 versionless**: datos que caducan solo en `public/index.html` bajo `data-site=` (`update-site.py` SOLO procesa ese fichero).
- **`nvim` en DEBIAN_EDITOR_CANDIDATES** (enmienda spec 009 RF-2): `apt install neovim` da `usr/bin/nvim`. Test: `EditorPolicyTest.debianCandidatesIncludeNvim`.
- **Specs 022 y 020** headers → «cerrada» (022 R8 verificado en release 3.1.0; 020 verificada en dispositivo 2026-10-26).

## Residuales y limitaciones conocidas
- btop ≥80×24, Adreno sin validar, glxinfo BadMatch rootless, Zink/OpenCL sin vía, Sixel/animaciones no soportadas. Zutty congelado bajo VirGL (documentado en `limitaciones.html #virgl-zutty`); inofensivo.
- 017 fuera de alcance: ekbar completo, `extra_keys_config`, `userActions`.
- Android Studio ARM64: guía en `wiki/android-studio.html`. Parche skiko (`libskiko-linux-arm64.so` → Maven `skiko-awt-runtime-linux-arm64`).

## Spec 026 — Rendimiento (CERRADA 2026-11-24, VERIFICADA EN DISPOSITIVO)
- `specs/026-rendimiento/{spec,plan,tasks}.md`. Alcance Fase 0+1 (quick wins), 10 RF. Decisiones de clarificación: salida con latencia de 1 frame, sampler `/proc` a 2 s sin consumidor, buffer pty de 16 KiB. Fuera de alcance: C de proot y renderer profundo (Fase 2/3).
- **Bug verificado**: `TerminalPalette.equals` compara el `IntArray` de `scheme` por **identidad** (`Intrinsics.areEqual(Object,Object)` en bytecode) → paleta reaplicada en cada recomposición. Arreglo en T7.
- Progreso: **T1 ✅** (`RenderMetrics`), **T2 ✅** (`ScreenUpdateCoalescer`), **T3 ✅** (`StartupGuard`), **T4 ✅** (`TerminalSession` 16 KiB + `removeMessages`) y **T5 ✅** (`postInvalidateOnAnimation` + `FrameUpdateAggregator`: un frame por `postOnAnimation` con scroll acumulado); `./gradlew test` verde. **T6 movida a spec 027** (RF-3 fuera de alcance de 026), **T7 ✅** (`TerminalPalette` equals/hashCode por contenido), **T8 ✅** (`FeatureScanGate`: gating ya existente, ahora instrumentado) y **T9 ✅** (`StartupCache` en `DebianInstaller`/`ProotShellEnvironment`; sampler con `scheduleNextTick` y `setConsumerVisible` desde `TermuxService`). **T10 ✅**: `DiagnosticsDumper` + volcado por `Logger` cada 10 s en debug; tabla de medición rellenada en `plan.md` con datos reales del 2026-11-24 (Infinix X6525 / Unisoc T606, arm64-v8a / Android 13, equipo de referencia; «Antes» queda n/d por falta de instrumentación en la build antigua). Arranque 8 chunks → 1 handled; ráfaga `seq 1 1000` 19 chunks → 14 handled; 5 pestañas → 1 verificación y 1 sondeo. Durante la medición se corrigió que `chunks`/`handled` no estaban cableados en `TerminalSession`.
- Dato corregido: la cola **de salida** ya era 64 KiB (y `mReceiveBuffer` 64 KiB); el informe inicial decía 4096 B. Solo se ampliaron el lector y la cola de entrada.
- Dato corregido 2: el gating de URL/imágenes ya existía y estaba cableado desde preferencias en ambos renderers; faltaba solo la instrumentación. Igual que pasó con los buffers de 4096 B, el informe inicial estaba desactualizado.
- Limitación RF-8: el sampler se detiene al cerrar la última sesión overlay (spec 010 RF-6), así que el periodo de 2 s sin consumidor apenas se observa en la práctica; el ahorro real ya venía de ese stop. No cambiar sin revisar spec 010.
- Dispositivo de prueba y referencia del mantenedor: **Infinix X6525 / Unisoc T606**, arm64-v8a, Android 13 (SDK 33), conectado por `adb` a 192.168.100.43:40033. (En specs antiguas se le llama «Unisoc/A12».) Preferencia de parpadeo restaurada a 0 al terminar.

## Spec 027 — Repintado aislado del cursor (REVERTIDA EN DISPOSITIVO 2026-11-24)
- `specs/027-repintado-cursor/{spec,plan,tasks}.md`. RF-3 trasladado desde la 026. **Regla permanente:** NO reactivar la ruta `cursorOnly` sin otro diseño. En Infinix X6525 / Unisoc T606 con blink=800 ms, invalidar solo el rect de la celda dejó la pantalla en blanco; con blink=0 el texto estaba bien y al revertir a invalidación completa + render completo volvió a verse bien. Causa: la invalidación parcial no conserva el resto de la vista (ni del canvas Compose).
- Se conservan **T1-T2 ✅** (`CursorCellBounds`, `CursorBlinkPolicy` con tests). T3-T6 **revertidos**: los métodos con `cursorOnly` quedan durmientes y nunca se llaman con `true`. T7-T8 ✅: verificación en dispositivo + cierre como revertida.
- Rediseño futuro: vista overlay del cursor o conservar bitmap del último frame. `./gradlew test` y `./gradlew :filemanager:test` verdes.

## Spec 028 — Instalación Debian Expressive + consentimiento (CERRADA 2026-11-24, verificada en dispositivo)
- `specs/028-instalacion-debian-expresiva/{spec,plan,tasks}.md`. A+B: pantalla M3 Expressive (`LinearWavyProgressIndicator`, hero `>_`, botones píldora, `Scaffold(surfaceContainerLowest)`) + intro de consentimiento solo la primera vez con checkbox «solo Wi-Fi».
- Claves en `TermuxPreferenceConstants.TERMUX_APP` (NO en `TermuxConstants.java`): `debian_install_consent_accepted`, `debian_install_wifi_only`; accessors en `TermuxAppSharedPreferences`.
- Decisión: `error` es transversal (inline en intro / superficie `errorContainer` en progreso), sin tercer `step`; así un fallo Wi-Fi no expulsa del formulario. Chequeo de red en la Activity (`ConnectivityManager.hasTransport(TRANSPORT_WIFI)`), `DebianInstaller.java` intacto.
- Política pura `DebianInstallerFlowPolicy` + 4 tests JUnit (T1 en rojo → verde). `./gradlew test`, `:filemanager:test`, `assembleDebug` verdes. Sin literales nuevos en Compose; 6 strings en los 3 locales.
- Verificada en dispositivo por el usuario (2026-11-24): primer arranque con intro, error Wi-Fi inline, rotación, reintento y segundo arranque sin intro. T7 cerrada.

## Spec 021 — Almacenamiento USB (CERRADA 2026-10-28)
- Reglas permanentes: vía bind `-b /storage:$HOME/storage` (SELinux deniega readdir de `/storage`, no el hijo); puente de ficheros descartado; `lsblk` NO leerá sysfs real (`untrusted_app`); no usar `ACTION_MEDIA_MOUNTED` (restringido).

## Spec 024 — `lspci` overlay PCI vacío (CERRADA 2026-11-09, verificada en dispositivo)
- Android oculta `/proc/bus/pci/devices` y `/sys/bus/pci/devices` a `untrusted_app`; en ARM64 no hay PCI real: se bindean fichero/dir vacíos tras su padre (`-b /proc`/`-b /sys`); si PCI es legible, vía nativa. `lspci` exit 0 vacío.
