# Tareas — Spec 034 (Estructura adaptativa de Ajustes)

- [x] **T1. Catálogo puro y filtro de búsqueda.** RF-5, RNF-1
  - Hecho cuando: `SettingsCatalog.kt` define secciones, categorías y entradas
    buscables con normalización y filtrado sin Android; `SettingsCatalogTest`
    falla en rojo primero y pasa después; `./gradlew test` verde.

- [x] **T2. Componentes compartidos del patrón.** RF-1, RF-3, RF-4, RF-5, RNF-3
  - Hecho cuando: `SettingsComponents.kt` expone `groupedCardShape`, cabecera
    de sección, buscador, tarjeta de categoría y fila de resultado; ningún
    texto visible es un literal en Compose.

- [x] **T3. Root responsive con tres anchos.** RF-1, RF-3, RF-4, RF-5, RF-6
  - Hecho cuando: `SettingsScreen` elige móvil (<600 dp), tablet (600–839 dp)
    o PC (≥840 dp) desde el ancho disponible; el overview y el buscador
    funcionan en móvil y los dos paneles en tablet/PC, con el detalle centrado
    y con ancho máximo en PC.

- [x] **T4. Navegación y BackHandler.** RF-2, RF-6, RF-7, RF-9
  - Hecho cuando: en móvil una categoría abre su detalle y atrás vuelve al
    overview; en dos paneles la selección cambia el detalle y atrás sale de
    Ajustes; rotación conserva selección y búsqueda; la categoría transitoria
    «Ajustes generales» muestra íntegro el contenido actual.

- [x] **T5. Contenido embebido de X11, Acerca de y Licencias.** RF-8
  - Hecho cuando: las tres pantallas aceptan `embedded = true` (sin barra ni
    `BackHandler` propios por defecto) y se muestran dentro del esqueleto; el
    acceso a Licencias desde Acerca de sigue funcionando.

- [x] **T6. Simplificación de `SettingsComposeActivity`.** RF-8
  - Hecho cuando: la Activity ya no gestiona destinos, pasa los dos ViewModel y
    el picker de fuentes al esqueleto; importar una fuente vuelve a Ajustes con
    el valor seleccionado.

- [x] **T7. Textos en los tres idiomas.** RNF-3
  - Hecho cuando: todos los textos nuevos están en `values/strings.xml`,
    `values-es-rVE/strings.xml` y `values-pt-rBR/strings.xml`, y el grep de
    literales de la constitución no devuelve nada nuevo.

- [ ] **T8. Validación y cierre.** RNF-5
  - Hecho cuando: `./gradlew test`, `./gradlew :filemanager:test` y
    `./gradlew assembleDebug` pasan; verificación en tres anchos y rotación;
    `MEMORY.md` y el estado de la spec actualizados.
  - Progreso 2026-11-26: tests y `assembleDebug` en verde, grep de literales
    limpio. **Pendiente**: verificación en dispositivo (no hay adb conectado;
    `192.168.100.43:40033` da «No route to host»).

- [x] **T9. Categoría efectiva resaltada en two-pane (enmienda 2026-11-27).** RF-3
  - Hecho cuando: `SettingsCatalog.effectiveCategoryId` devuelve la seleccionada
    o la primera, y esa única tarjeta se resalta en tablet/PC; el modo two-pane
    ya no se deduce de la selección. Test puro en verde y build verde.

- [x] **T10. Detalles con LazyColumn y contentPadding (enmienda 2026-11-27).** RF-7
  - Hecho cuando: detalle móvil, panel tablet/PC y pantalla X11 usan
    `LazyColumn` con `contentPadding`; sin `Column(verticalScroll)` en el
    contenido. Tests y build verdes.
