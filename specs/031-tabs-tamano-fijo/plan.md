# Plan — Spec 031

## Archivos y responsabilidades

| Archivo | Responsabilidad | RF |
|---|---|---|
| `app/.../compose/SessionTabs.kt` | Ancho fijo de 120 dp en la fila y en cada pestaña | RF-1, RF-2, RF-3, RF-4 |
| `specs/031-tabs-tamano-fijo/` | Spec, plan y tareas | — |
| `MEMORY.md` | Cierre de la spec | — |

`TermuxMainScreen.kt` no cambia: sigue pasando la misma lista de sesiones y callbacks.

## Decisión

`SecondaryScrollableTabRow` expone `minTabWidth` (por defecto 90 dp) y mide cada pestaña según
su contenido, repartiendo el espacio libre. Para fijar el ancho se actúa en dos sitios:

1. `minTabWidth = 120.dp` en la fila: evita que Material 3 mida pestañas por debajo de ese valor y
   hace que el `tabIndicatorOffset` calcule el indicador sobre posiciones de 120 dp.
2. `Modifier.width(120.dp)` en cada `Tab`: fija la medida exacta, porque `minTabWidth` solo es un
   mínimo y la fila podría seguir ensanchando las pestañas si sobra espacio.

La altura no se toca: el `Tab` de Material 3 ya tiene una altura fija (48 dp). Con este ancho caben
tres pestañas en una pantalla de 360 dp; a partir de cuatro, la fila se desplaza (RF-3).

Alternativa descartada: `PrimaryTabRow`/`TabRow` con pesos iguales — pierde el scroll horizontal y
sigue dependiendo del espacio disponible, por lo que no es tamaño fijo.

## Interfaz

Sin cambios públicos. `SessionTabs` conserva su firma; `SessionTab` es privada. Se aprovecha para
corregir el KDoc obsoleto que documenta `onNewSessionClick`, parámetro que ya no existe.

## Estrategia de tests

No hay lógica nueva (RNF-2): solo medida de composables. Verificación con `./gradlew test`,
`./gradlew assembleDebug` y prueba en dispositivo de los RF.
