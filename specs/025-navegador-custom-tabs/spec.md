# Spec 025 — El navegador web abre en pestaña personalizada (Custom Tab), no en motor propio

Estado: **cerrada (2026-11-09; implementada y verificada en dispositivo por el mantenedor).** Revierte la condición de entrega de la spec 022 (cerrada); 022 queda como registro histórico. Decisiones cerradas: URL del drawer = `https://www.google.com`; `minSdk` restituido a 24; `compileSdk` se mantiene en 37.2 (p. ej. por trabajo futuro o por no regresarlo) aunque GV desaparezca.

## Contexto y objetivo

Hoy la app abre webs dentro de su propia sesión: la spec 022 embebió un motor
GeckoView self-contained (artefacto arm64-v8a, pin `159.0.20261022150525`) como
pestaña del sistema polimórfico de sesiones, medida en ~140 MB de APK debug,
~230 MB PSS en el proceso principal y ~50–240 MB RSS por pestaña activa.

"Cualquier usuario puede instalar Firefox o Chrome": el único nicho que ese
motor cubría era "consultar la web sin saltar de app". Android ofrece ese salto
sin motor propio: una **pestaña personalizada (Custom Tab)** lanza el navegador
del sistema como una actividad esperanzadamente contenida (barra mínima, vuelve
con back a la app), sin pesar 87 MiB ni arrastrar procesos sandboxed.

Objetivo: que la web siga abriéndose "casi dentro" de la app vía Custom Tabs,
delegando motor, seguridad y actualizaciones al navegador que el usuario ya
rene y confía, sin coste de tamaño, RAM ni pin manual de motor.

## Usuarios

- Usuarios de la terminal (rootfs Debian) que pulsan enlaces del terminal / del
  More-menu y quieren no perder la sesión.
- El mantenedor, que valida en dispositivo (Unisoc/A12).
- Usuarios con dispositivos modestos (gama baja) o sin navegador con Custom
  Tabs (foso: cae al navegador externo actual).

## Historias de usuario

- HU-1. Como usuario, quiero que un enlace del terminal http/https se abra en
  una pestaña personalizada del navegador del sistema, para ver la web sin
  salir de la terminal y volver con back.
- HU-2. Como usuario, quiero que el ajuste de Ajustes decida entre "abrir en
  pestaña personalizada" y "abrir en navegador externo" como hoy, para elegir
  cómo confiar el login a mi navegador habitual.
- HU-3. Como usuario, quiero una entrada fija en el drawer "Abrir en navegador"
  que lance una pestaña personalizada, para consultar webs aunque no haya
  enlace tapado.
- HU-4. Como usuario, quiero que la app vuelva a ser ligera (sin un motor web
  pesado) y segura (motor actualizado por su dueño), sin pin manual.

## Definiciones

- **Pestaña personalizada (Custom Tab).** Actividad del navegador del sistema
  lanzada como intento de sistema con extras de "custom tab" (`androidx.browser`):
  muestra al usuario una superficie in-app con la web y devuelve a Terminal con
  el botón atrás. No es una pestaña de la app; no entra en el sistema de
  sesiones polimórfico (Terminal / FileManager / X11).
- **Navegador externo.** El cauce actual previo a spec 022: `ACTION_VIEW` al
  navegador del sistema (o al manejador por defecto para ese URI).
- **Ajuste intern/extern.** Preferencia existente (`KEY_LINKS_OPEN_INTERNAL`
  en `TermuxAppSharedPreferences.java`, default `true`) — se conserva con la
  clave intacta; cambia solo el significado UI del "encendido": Custom Tab en
  vez de pestaña Gecko.

## Requisitos funcionales

- **RF-1 (enlace → pestaña personalizada):** CUANDO el usuario abra un enlace
  http/https del terminal (hipervínculo OSC 8, URL tapada, More-menu) y el
  ajuste intern/extern esté en "dentro de la app", EL SISTEMA abrirá la web en
  una pestaña personalizada del navegador del sistema; NO creará ninguna
  sesión polimórfica.
- **RF-2 (fallback sin motor personalizado):** SI no hay ningún navegador
  instalado que soporte pestañas personalizadas, ENTONCES EL SISTEMA abrirá el
  URI como navegador externo (`ACTION_VIEW`), sin crash ni pantalla de error.
- **RF-3 (ajuste en fresco):** CUANDO el ajuste esté en "navegador externo",
  EL SISTEMA abrirá cualquier URI como navegador externo, igual que antes.
- **RF-4 (esquemas no web):** SI el URI a abrir no es http/https (p. ej.
  `mailto:`, `content://`, `file://`), ENTONCES EL SISTEMA lo abrirá SIEMPRE
  por cauce externo, indistinto del ajuste (spec 022 RF-7 intacto).
- **RF-5 (drawer: "Abrir en navegador"):** CUANDO el usuario toque la acción
  "Abrir en navegador" en el drawer (que hoy dice "Navegador" y crea una
  pestaña Gecko), EL SISTEMA lanzará una pestaña personalizada con URL inicial
  **`https://www.google.com`**; el texto visible se traduce ×3 (en/es-VE/pt-rBR)
  sin literales (constitución §6).
- **RF-6 (sin motor propio):** EL SISTEMA NO embarcará ningún motor web propio
  (ni GeckoView ni equivalente): la web la pinta siempre un navegador externo.
- **RF-7 (licencias):** EL SISTEMA eliminará la entrada de licencias del motor
  GeckoView (MPL-2.0) de la pantalla de licencias, acorde con RF-6.
- **RF-8 (sin peso muerto):** EL SISTEMA eliminará el código, las claves de
  pestaña, el registro, el host, la dependencia del motor, el repositorio de
  Mozilla del catálogo de dependencias y el remate de `minSdk`/`compileSdk`
  que spec 022 exigió, dejando el build en el estado de antes de spec 022 en
  todo aquello que no sea el comportamiento pretendido (Constitución §5 — datos
  del usuario sagrados: la clave `KEY_LINKS_OPEN_INTERNAL` no se borra ni se
  renombra).

## Requisitos no funcionales

- **RNF-1 (peso):** EL SISTEMA volverá el APK al rango previo a spec 022
  (~30–60 MB universal); se reportará el tamaño final del APK release en la
  release que lo incluya (la web pública la reescribe `update-site.py`).
- **RNF-2 (memoria):** EL SISTEMA no añadirá procesos de contenido propios
  (el Custom Tab es del navegador, con su UID propio; vale la pena medirlo en
  dispositivo para constatarlo).
- **RNF-3 (minSdk/compileSdk):** EL SISTEMA restituirá `minSdk` a **24** (valor
  previo a spec 022; GV fue el único motivo del aumento a 26). El `targetSdk`
  sigue intacto (28) y el `compileSdk` se mantiene en **37.2** por decisión del
  mantenedor (2026-11-09), con independencia de GV.
- **RNF-4 (seguridad/privacidad):** EL SISTEMA no fijará pin manual de motor ni
  tendrá CVEs heredados del fork; la seguridad del motor queda en manos del
  navegador instalado por el usuario (p. ej. Chrome, Firefox ≥114).
- **RNF-5 (stack mínimo, constitución §1):** la única dependencia nueva
  justificada es `androidx.browser` (~150 KB) para lanzar Custom Tabs y su
  fallback; el porqué se cita en el `plan.md`.
- **RNF-6 (lógica pura, constitución §3–4):** la decisión intern/extern/fallback
  por esquema es una función pura con tests JUnit; sin motor bajo Robolectric.
- **RNF-7 (textos visibles ×3, constitución §6):** todos los strings nuevos o
  cambiados (drawer, Ajuste, ayuda) son literales en `strings.xml` EN / es-rVE
  / pt-rBR; nada en Compose.
- **RNF-8 (conservación de prefs, AGENTS.md):** el bloque de prefs persistidas
  (`sort_option`, `sort_ascending`, `show_hidden`, …) no se toca; la única
  clave relevante sigue siendo `KEY_LINKS_OPEN_INTERNAL` y su default `true`.

## Casos límite

- **Ningún navegador instalado / ninguno soporta Custom Tabs:** cauce externo
  normal (`ACTION_VIEW`); si el sistema no tiene manejador para http, el botón
  "Abrir en navegador" del drawer muestra un Toast de aviso, nunca crash.
- **`file://` o `mailto:` tapado en el terminal:** cauce externo, como RF-4;
  el ajuste intern/extern no los intercepta.
- **Custom Tab sale y el back no vuelve a Terminal:** el repositorio del
  Custom Tab es responsabilidad del navegador; la app no mantiene recursos
  asociados; no hay zombie ni estado "cargar" colgado (las pestañas Gecko
  eran volátiles, no persistidas; no hay migración de datos).
- **Ajuste off + Custom Tab no disponible:** comportamiento idéntico al de hoy
  con el ajuste off; sin cambios.
- **Apariencia del Custom Tab:** sin configuración rica de color/ barra; se
  usa el por defecto del navegador (fuera de alcance afinar el cromo).

## Fuera de alcance

- Personalizar el cromo (color, barra, esquinas) del Custom Tab.
- Historial, marcadores o sesión persistente de navegación interna (no es una
  pestaña in-app; es el navegador del sistema).
- Integración con SSO/auth del Custom Tab más allá de la que el navegador
  instalado provea por sí mismo.
- Cambiar el ajuste intern/extern default (`true`) ni borrar su clave.
- Afinar `compileSdk` por debajo de lo que las dependencias exijan; solo se
  restituye lo que spec 022 exigió innecesario tras RF-8.
- Documentación de terceros más allá de wikis/README que citan el "navegador
  interno" (sí hay que actualizarlas, ver criterios de finalización).

## Criterios de finalización

1. El catálogo de dependencias (`libs.versions.toml`) y `settings.gradle.kts`
   no referencian GeckoView ni `maven.mozilla.org`; `./gradlew test` verde;
   `assembleRelease` / `assembleDebug` produce un APK sin `libxul.so` y de
   ~30–60 MB.
2. En dispositivo (A12): tap en enlace http/https del terminal con ajuste
   interno → Custom Tab se abre y back devuelve a Terminal; ajuste externo →
   navegador normal; en un sistema sin navegador con Custom Tabs instalado →
   cauce externo sin crash.
3. La entrada del drawer "Navegador" se convierte en "Abrir en navegador" y
   lanza un Custom Tab (o el fallback externo si no hay proveedor).
4. La pantalla de licencias ya no lista GeckoView; los strings actualizados
   ×3 (en/es-VE/pt-rBR); sin literales visibles en Compose.
5. La wiki (`wiki/`) y el README/`public/` no citan ya "navegador interno" ni
   GeckoView; `update-site.py` sigue reescribiendo tamaño/fecha de la release.
6. `MEMORY.md` actualizado con la decisión y los tamaños medidos; el pin de
   Gecko queda como "revertido en spec 025".

## Resultados de factibilidad y verificación (final)

- **F0 — Línea base (2026-11-09):** `./gradlew test` verde (antes de tocar nada).
- **T1–T11 (2026-11-09):** implementadas. `androidx.browser:browser:1.10.0` resuelve y
  compila; GV completamente fuera (grep limpio en src/); APK debug universal **42,5 MB**
  (era ~140,8 MB con GV), sin `libxul.so`/`libmozglue.so` (`unzip -l` + `unzip -t` OK);
  `./gradlew test` verde.
- **T12 — Build final (2026-11-09):** APKs debug (universal y arm64-v8a) generados y
  verificados (**42,5 MB**) con `minSdkVersionForDexing: 24`. El «assembleDebug FAIL»
  inicial fue el harness cortando el daemon al expirar el timeout tras generarse los
  artefactos, no un fallo de compilación; rehecho en incremental, todo UP-TO-DATE verde.
  El `assembleRelease` con R8 se verifica en la CI/release (la build de release requiere
  `key.properties`, es del mantenedor/CI).
- **T13 — Dispositivo (2026-11-09):** verificado por el mantenedor en el A12 (drawer → Custom Tab a google.com con back a Terminal; enlace tapado con ajuste ON/OFF; `mailto:`/`file://` → externo; comportamiento del fallback correcto).

## Dudas abiertas

- Ninguna (cerradas 2026-11-09 por el mantenedor):
  - URL inicial del drawer: **`https://www.google.com`**.
  - **`minSdk` → 24** (único motivo de 26 era GV).
  - **`compileSdk` se queda en 37.2** (decisión del mantenedor).
