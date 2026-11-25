# Plan — Spec 030

## Archivos y responsabilidades

| Archivo | Responsabilidad | RF |
|---|---|---|
| `filemanager/.../compose/FileManagerDrawerContent.kt` (nuevo) | Composable público con marcadores y favoritos, hoy dentro de `FileManagerScreen` | RF-1, RF-5, RF-7 |
| `filemanager/.../compose/FileManagerScreen.kt` | Modo "drawer externo": no monta su drawer y delega el hamburguesa | RF-4, RF-6 |
| `app/.../compose/FileManagerDrawerContentHolder.kt` (nuevo) | Registro del contenido del drawer de la pestaña FileManager enfocada | RF-1, RF-3, RNF-3 |
| `app/.../compose/FileManagerSessionHost.kt` | Registra el contenido (VM + permisos + cierre) y pasa los callbacks al Screen | RF-1, RF-3, RF-5 |
| `app/.../compose/NavigationDrawerContent.kt` | Slot opcional `bookmarks` dentro del `ModalDrawerSheet` | RF-1, RF-2 |
| `app/.../compose/TermuxMainScreen.kt` | Pasa el slot según `activeSessionModel` y los callbacks de apertura/cierre | RF-1, RF-2, RF-4, RF-5 |
| `MEMORY.md` | Cierre de la spec | — |

`FileManagerComposeActivity.kt` no cambia: sigue usando `FileManagerScreen` sin drawer externo (RF-6).

## Interfaz

```kotlin
// filemanager, nuevo archivo
@Composable
fun FileManagerDrawerContent(
    viewModel: FileManagerViewModel,
    onEnsureStorageAccess: (File, () -> Unit) -> Unit,
    onCloseDrawer: () -> Unit,
    modifier: Modifier = Modifier
)

// filemanager, FileManagerScreen: parámetro nuevo
onOpenExternalDrawer: (() -> Unit)? = null   // null => drawer propio (standalone)

// app, holder
object FileManagerDrawerContentHolder {
    var content: (@Composable () -> Unit)? = null
}

// app, TermuxNavigationDrawer: parámetro nuevo
bookmarks: (@Composable () -> Unit)? = null
```

## Algoritmo

```
FileManagerSessionHost (solo isActivePane == true):
    al entrar:  holder.content = { FileManagerDrawerContent(viewModel, ensureStorageAccess, onCloseDrawer) }
    al salir:   holder.content = null

TermuxMainScreen:
    si activeSessionModel es FileManager:
        drawer.bookmarks = holder.content
    si no:
        drawer.bookmarks = null

FileManagerScreen (modo pestaña):
    hamburguesa onClick -> onOpenExternalDrawer()
    Scaffold se envuelve en un OptionalDrawer(enabled = false) que no monta ModalNavigationDrawer
```

`OptionalDrawer` es un helper privado con el mismo `content` slot, para no extraer el cuerpo
enorme del `Scaffold` de `FileManagerScreen`.

## Decisiones justificadas

- **Contenido del drawer como composable público del módulo**, en vez de pasar lista de marcadores
  como datos: evita duplicar el formato de filas y mantiene la dependencia `app → filemanager` (el
  módulo no puede conocer el drawer global). Alternativa descartada: mover los marcadores a `app`.
- **Holder con alta/baja por pestaña activa**, mismo patrón que `FileManagerKeyHandlerHolder`:
  evita que dos panes FileManager en split registren contenido a la vez. Alternativa descartada:
  buscar el ViewModel por clave desde `app` (acoplaría el host a la clave `filemanager_<id>`).
- **Callbacks de apertura/cierre por parámetro** desde `TermuxMainScreen` hasta el host: explícitos
  y sin un registro global adicional. Alternativa descartada: otro holder para abrir/cerrar.
- **Standalone con drawer propio**: no tiene `TermuxViewModel` ni drawer global.

## Estrategia de tests

No hay lógica de negocio nueva (RNF-2): los marcadores, favoritos y navegación siguen en
`FileManagerViewModel` y sus tests actuales. Verificación: `./gradlew test`,
`./gradlew :filemanager:test`, `./gradlew assembleDebug` y prueba en dispositivo de los RF.
