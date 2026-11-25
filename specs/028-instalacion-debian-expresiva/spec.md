# Spec 028 — Instalación de Debian: pantalla Expressive y consentimiento

Estado: cerrada (2026-11-24, verificada en dispositivo)

## Contexto y objetivo

La pantalla de instalación del rootfs Debian (`DebianInstallerScreen`) hoy es un overlay
funcional pero visualmente plano: un `LinearProgressIndicator` centrado, texto de estado y,
solo en error, dos botones. Por otro lado, la primera instalación arranca sin que el usuario
confirme la descarga de ~40 MB, y no existe opción de limitarla a Wi-Fi.

Se busca (a) aplicar Material 3 Expressive a esa pantalla y (b) pedir consentimiento la
primera vez, con una preferencia persistida de «solo Wi-Fi» que se respeta en instalaciones
posteriores.

## Usuarios

- Usuario que abre la app por primera vez en un dispositivo sin rootfs.
- Usuario que reaparece tras borrar el rootfs o tras un fallo de instalación.
- Usuario con conexión medida (datos móviles) que quiere evitar la descarga.

## Historias de usuario

- HU-1. Como usuario nuevo, quiero ver qué se va a descargar y confirmar antes de aceptar,
  para no consumir datos sin saberlo.
- HU-2. Como usuario con datos limitados, quiero descargar solo por Wi-Fi, para controlar el
  consumo.
- HU-3. Como usuario que ya aceptó, quiero que no me vuelvan a preguntar, para no repetir el
  mismo paso.
- HU-4. Como usuario, quiero ver el progreso de forma clara y saber si algo falló, para poder
  reintentar o abrir un shell de emergencia.

## Definiciones

- **Intro**: paso de la pantalla de instalación anterior a la descarga; contiene el glifo
  terminal, el texto explicativo, el checkbox Wi-Fi y el botón Descargar.
- **Progreso**: paso posterior al inicio de la instalación; muestra el indicador ondulado y
  el estado de la fase.
- **Primera vez**: el pref de consentimiento no existe o es `false`. No se reapete tras
  borrar manualmente el rootfs: el pref permanece.

## Requisitos funcionales

- RF-1: CUANDO no hay rootfs instalado, no es una sesión failsafe y el consentimiento no
  fue aceptado, EL SISTEMA muestra la pantalla en paso Intro con glifo `>_`, título, texto
  de ~40 MB, checkbox «Descargar contenido solo con una conexión Wi-Fi» y botón Descargar.
- RF-2: CUANDO el usuario pulsa Descargar y la validación de red pasa, EL SISTEMA persiste el
  consentimiento y la preferencia Wi-Fi y arranca la instalación.
- RF-3: SI la preferencia «solo Wi-Fi» está activa y la red activa no tiene transporte Wi-Fi,
  ENTONCES EL SISTEMA muestra un error inline en el Intro, no persiste el consentimiento y no
  inicia la descarga.
- RF-4: CUANDO el consentimiento ya fue aceptado, EL SISTEMA inicia la instalación sin
  mostrar el Intro, usando la preferencia Wi-Fi guardada (incluido el reintento).
- RF-5: CUANDO la instalación está en curso, EL SISTEMA muestra un
  `LinearWavyProgressIndicator` determinado si hay `progress` e indeterminado si es `null`,
  junto al texto de estado.
- RF-6: SI la instalación falla, ENTONCES EL SISTEMA muestra el error con Reintentar y Shell
  de emergencia; en el Intro el error es inline y permite corregir y volver a pulsar Descargar.
- RF-7: EL SISTEMA conserva el paso (Intro/Progreso) y el estado del checkbox tras una
  recreación de la actividad (rotación).
- RF-8: EL SISTEMA obtiene todo texto visible de `strings.xml` en los tres locales
  (`values`, `values-es-rVE`, `values-pt-rBR`), sin literales en Compose.
- RF-9: MIENTRAS se muestra la pantalla, EL SISTEMA usa tokens semánticos M3 (sin colores
  literales) y botones/casillas con objetivo táctile ≥48 dp.

## Requisitos no funcionales

- RNF-1: No se añaden dependencias. `material3 1.5.0-alpha28` ya expone las APIs Expressive;
  el opt-in `@OptIn(ExperimentalMaterial3ExpressiveApi::class)` es explícito.
- RNF-2: Las decisiones (mostrar consentimiento, bloquear por Wi-Fi) son funciones puras con
  test JUnit que corre sin Android (constitución, principio 3).
- RNF-3: El único gate es `./gradlew test` (más `:filemanager:test`). No hay lint/formatter.

## Casos límite

- La sesión failsafe no instala rootfs: no muestra Intro ni comprueba Wi-Fi (comportamiento
  intacto).
- Sin red activa: `getActiveNetwork()` es `null` → se trata como «no Wi-Fi» y, si el checkbox
  está activo, se muestra el error inline.
- El pref de consentimiento se escribe solo tras pasar la validación de red, para que un
  primer intento fallido no cuente como consentimiento.
- Rotación durante el Intro: el ViewModel conserva `step` y `wifiOnly`.
- Si la red cambia a datos móviles a mitad de descarga, no se re-valida (fuera de alcance).

## Fuera de alcance

- Modificar `DebianInstaller.java`, su descarga streaming ni su lógica de reintento interna.
- Re-validar la red durante la descarga.
- Cambios al tema global (`TermuxExpressiveTheme`).
- Pedir consentimiento de nuevo si el rootfs se borra manualmente.
- Tests instrumentados o tests de UI Compose (no hay infraestructura en CI).

## Criterios de finalización

- `./gradlew test` y `./gradlew :filemanager:test` en verde.
- `./gradlew assembleDebug` compila con el opt-in Expressive.
- Verificado en dispositivo de referencia: primer arranque muestra Intro; Wi-Fi activo con
  datos móviles muestra error inline; sin Wi-Fi requerido descarga; rotación conserva estado;
  segundo arranque no muestra Intro; error en progreso ofrece Reintentar/Failsafe.
- Sin literales de texto en `DebianInstallerScreen.kt`.

## Dudas abiertas

Ninguna. Decisión de alcance A+B confirmada por el usuario el 2026-11-24.
