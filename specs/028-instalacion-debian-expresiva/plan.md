# Plan — Spec 028

## Archivos y responsabilidades

| Archivo | Responsabilidad | RF |
|---|---|---|
| `app/src/main/java/com/termux/terminal/compose/DebianInstallerFlowPolicy.kt` (nuevo) | Funciones puras de decisión del flujo | RF-2, RF-3, RF-4 |
| `app/src/test/java/com/termux/terminal/compose/DebianInstallerFlowPolicyTest.kt` (nuevo) | Tests JUnit sin Android | RNF-2 |
| `termux-shared/.../settings/preferences/TermuxPreferenceConstants.java` | Claves y defaults de las dos preferencias nuevas (`TERMUX_APP`) | RF-2, RF-4 |
| `termux-shared/.../settings/preferences/TermuxAppSharedPreferences.java` | Getters/setters de consentimiento y Wi-Fi | RF-2, RF-4 |
| `app/.../compose/TermuxUiState.kt` | `DebianInstallerStep` + `step`, `wifiOnly` en `DebianInstallerUiState` | RF-1, RF-5, RF-7 |
| `app/.../compose/TermuxViewModel.kt` | Transiciones de estado del instalador | RF-1, RF-5, RF-6, RF-7 |
| `app/.../compose/DebianInstallerScreen.kt` | UI Expressive (Intro, Progreso, Error) + preview | RF-1, RF-5, RF-6, RF-8, RF-9 |
| `app/.../app/TermuxComposeActivity.kt` | Cableado: consentimiento, red, preferencias, callbacks | RF-1..RF-4, RF-6 |
| `app/src/main/res/values*/strings.xml` (×3) | 6 textos nuevos en EN/es-VE/pt-BR | RF-8 |

## Algoritmo (pseudocódigo)

```
shouldShowConsent(consentAccepted, isFailSafe, rootfsInstalled):
    SI isFailSafe O rootfsInstalled → falso
    SI NO consentAccepted → verdadero
    falso

shouldBlockForWifi(wifiOnly, onWifi):
    wifiOnly Y NO onWifi

ensureProotAndDebian(isFailSafe):
    proot = installProotIfNeeded()
    SI proot != null → diálogo de error
    SI NO shouldShowConsent(pref.consent, isFailSafe, DebianInstaller.isInstalled()):
        startDebianInstall(isFailSafe, pref.wifiOnly)
    SINO:
        viewModel.showDebianInstaller(showIntro = verdadero)

confirmDebianInstall(wifiOnly):
    SI shouldBlockForWifi(wifiOnly, isOnWifi()):
        viewModel.setDebianInstallerError(R.string.debian_installer_wifi_required)
        RETORNAR                      // step sigue en Intro; pref no se escribe
    pref.setConsent(true); pref.setWifiOnly(wifiOnly)
    startDebianInstall(isFailSafe, wifiOnly)

startDebianInstall(isFailSafe, wifiOnly):
    mPendingWifiOnly = wifiOnly
    viewModel.showDebianInstaller(showIntro = falso, wifiOnly)
    SI shouldBlockForWifi(wifiOnly, isOnWifi()):
        viewModel.setDebianInstallerError(...)
        RETORNAR
    DebianInstaller.install(this, listener)

listener.onProgress → viewModel.updateProgress()   // step = PROGRESO, error = null
listener.onFinished → viewModel.hide() + addNewSession()
listener.onError    → viewModel.setError()         // step no cambia
```

`isOnWifi()` usa `ConnectivityManager.getActiveNetwork()` +
`NetworkCapabilities.hasTransport(TRANSPORT_WIFI)`; `null` ⇒ falso. API ≥23, minSdk 24.

## Decisiones justificadas

- **Pref persistida en `TermuxAppSharedPreferences`** en vez de un campo en el ViewModel:
  sobrevive a la muerte del proceso y es la fuente de verdad ya usada por el resto de la app.
  Descartado: guardar en un `Bundle` de la Activity (se pierde al rotar/matar).
- **Comprobación de red en la Activity**, no en `DebianInstaller`: evita tocar el instalador
  (su lógica de descarga y reintento está verificada en producción) y permite mostrar el error
  inline en el Intro sin cambiar el contrato del `Listener`. Descartado: pasar un flag
  `wifiOnly` a `install()` — obligaría a añadir estado estático al instalador.
- **`error` es transversal, sin paso ERROR**: el mismo campo se pinta inline en Intro y como
  superficie `errorContainer` en Progreso. Así un fallo de red en el Intro no expulsa al
  usuario del formulario. Descartado: un tercer `step = ERROR` que obligaría a reconstruir el
  checkbox.
- **`LinearWavyProgressIndicator` con/sin lambda `progress`**: el overloaded determinado e
  indeterminado cubren exactamente `progress != null` / `progress == null` del estado actual.
  Descartado: `LinearProgressIndicator` clásico (no expresivo) o `CircularProgressIndicator`.
- **Extraer `DebianInstallerContent` privado**: el `@Preview` no necesita un `ViewModel`
  real. El composable público solo hace `collectAsState` y delega.
- **Política pura con test**: cumple el principio 3 de la constitución; la parte Android
  (SharedPreferences, ConnectivityManager) queda como adaptador delgado.

## Estrategia de tests

- `DebianInstallerFlowPolicyTest`: 4 tests — consentimiento en primera vez, failsafe/rootfs,
  bloqueo Wi-Fi, y caso sin red.
- `./gradlew test` + `./gradlew :filemanager:test` + `./gradlew assembleDebug`.
- Verificación en dispositivo según criterios de finalización de la spec.
