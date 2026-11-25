# Plan — Spec 032

## Archivos y responsabilidades

| Archivo | Responsabilidad | RF |
|---|---|---|
| `filemanager/.../compose/FileManagerBookmarks.kt` (nuevo) | Función pura que construye los marcadores fijos | RF-1, RNF-2 |
| `filemanager/src/test/.../FileManagerBookmarksTest.kt` (nuevo) | Test de la lista y de la papelera | RNF-2 |
| `filemanager/.../compose/FileManagerViewModel.kt` | Usa la función pura; expone y crea `fm_trash` | RF-1, RF-2 |
| `filemanager/.../compose/FileManagerDrawerContent.kt` | `verticalScroll` en el contenido del drawer standalone | RF-3 |
| `app/.../compose/NavigationDrawerContent.kt` | `verticalScroll` en la zona superior; acciones fijas abajo | RF-3, RF-4 |
| `filemanager/src/main/res/values*/strings.xml` | `filemanager_trash` en EN/es/pt | RF-5 |
| `MEMORY.md` | Cierre de la spec | — |

## Función pura

```kotlin
object FileManagerBookmarks {
    fun fixed(
        homeDir: File?,
        sdCardDir: File,
        trashDir: File,
        trashLabel: String
    ): List<Pair<String, File>> = buildList {
        if (homeDir != null) add("Home" to homeDir)
        add("SDCard" to sdCardDir)
        add(trashLabel to trashDir)   // RF-1: entre SDCard y Root
        add("Root" to File("/"))
    }
}
```

El ViewModel decide si `homeDir` existe (`takeIf { it.isDirectory }`), mantiene `Environment`
fuera de la función pura y obtiene la etiqueta con `getString(R.string.filemanager_trash)`.

## Scroll del drawer global

`ModalDrawerSheet` contiene hoy un único `Column(fillMaxHeight)`. Se divide:

```
Column(fillMaxHeight, padding):
    Column(weight(1f), verticalScroll(rememberScrollState())):
        Text(título)
        NavigationDrawerItem(gestor / X11 / navegador / ajustes)
        bookmarks()   // sección opcional de la pestaña FileManager activa
    NavigationDrawerItem(Nueva sesión)     // fijas, sin scroll
    NavigationDrawerItem(Alternar teclado) // fijas, sin scroll
```

`weight(1f)` da altura acotada al `Column` desplazable; por eso `verticalScroll` funciona y el
antiguo `Spacer(weight(1f))` desaparece. Alternativa descartada: envolver todo el `Column` en
`verticalScroll`, que deja las acciones fuera de pantalla (RF-4).

El drawer standalone envuelve `FileManagerDrawerContent` en un `Column(fillMaxHeight)` con
`verticalScroll`.

**Corrección tras crash en dispositivo (2026-11-25)**: `FileManagerDrawerContent` NO lleva
`verticalScroll`. Al llevarlo dentro del `Column` desplazable del drawer global se anidaban dos
componentes desplazables y el interno recibía `Constraints.Infinity` de altura →
`IllegalStateException` al medir. El scroll lo aporta siempre el host: el `Column(weight(1f))`
del drawer global o el `Column(fillMaxHeight)` del drawer standalone.

## Estrategia de tests

1. Test en rojo: `FileManagerBookmarksTest.fixed_includesTrashBetweenSdCardAndRoot` y
   `fixed_withoutHome_stillHasTrash`.
2. Implementar la función pura y usarla desde `bookmarkDirs()`; verde.
3. Cablear scroll y strings; `./gradlew test`, `:filemanager:test`, `assembleDebug`.
4. Verificación en dispositivo.
