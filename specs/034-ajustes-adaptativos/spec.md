# Spec 034 — Estructura adaptativa de Ajustes

Estado: **cerrada (2026-11-27; implementada y verificada en dispositivo)**

## Contexto y objetivo

La pantalla de Ajustes de la app es hoy una única columna desplazable donde
conviven preferencias de apariencia, terminal, teclado, depuración, GPU y
accesos a X11 y «Acerca de». En pantallas grandes el espacio sobra y el usuario
debe recorrer toda la lista para llegar a una sección concreta. El usuario ha
validado como referencia el patrón visual de `~/ui-polish-md3`: categorías con
tarjetas agrupadas, búsqueda, vista de detalle y dos paneles en pantallas
anchas.

Objetivo: dar a Ajustes una estructura de categorías con tres presentaciones
(móvil, tablet y PC) y búsqueda, manteniendo íntegro el contenido actual hasta
que la spec 035 lo reparta en pantallas dedicadas. Ningún ajuste desaparece ni
cambia de valor durante esta spec.

## Usuarios

- Usuario en móvil: quiere ver primero las categorías y entrar solo en la que
  le interesa, con un botón de vuelta fiable.
- Usuario en tablet o PC: quiere ver la lista de categorías y el detalle a la
  vez, sin tener que volver atrás para cambiar de sección.
- Usuario que busca un ajuste por nombre: quiere encontrarlo sin recorrer toda
  la lista.
- Mantenedor: quiere un esqueleto reutilizable para las seis pantallas
  dedicadas de la spec 035 y que todo texto siga siendo traducible.

## Historias de usuario

- HU-1. Como usuario en móvil, quiero una pantalla de categorías y una vista de
  detalle con vuelta atrás para no perderme en una lista larga.
- HU-2. Como usuario en tablet, quiero categorías a la izquierda y contenido a
  la derecha para cambiar de sección de un toque.
- HU-3. Como usuario en PC, quiero que el detalle no se estire sin límite y
  quede centrado para leerlo cómodamente.
- HU-4. Como usuario, quiero buscar «fuente», «gpu» o «x11» y saltar a la
  categoría que contiene ese ajuste.
- HU-5. Como usuario, quiero que X11 y «Acerca de» estén al mismo nivel que el
  resto de categorías, no escondidos al final de la lista.
- HU-6. Como mantenedor, quiero que la búsqueda y la selección sobrevivan a una
  rotación y que no se añadan dependencias nuevas.

## Definiciones

- **Categoría**: agrupación de ajustes con identificador estable, título,
  subtítulo, sección y palabras clave de búsqueda.
- **Overview**: vista móvil que muestra el buscador y las tarjetas de
  categorías, sin contenido de ajustes.
- **Detalle**: vista que muestra el contenido de una categoría.
- **Ancho efectivo**: ancho disponible de la ventana en dp. Umbrales: móvil
  por debajo de 600 dp, tablet desde 600 dp, PC desde 840 dp.

## Requisitos funcionales (EARS)

- RF-1: CUANDO se abre Ajustes con ancho efectivo inferior a 600 dp, EL SISTEMA
  muestra el overview con buscador y las tarjetas de categorías agrupadas por
  sección.
- RF-2: CUANDO el usuario toca una categoría en móvil, EL SISTEMA muestra su
  detalle con un botón de vuelta; CUANDO pulsa ese botón o el gesto de atrás,
  EL SISTEMA regresa al overview sin salir de Ajustes.
- RF-3: CUANDO el ancho efectivo está entre 600 y 839 dp, EL SISTEMA muestra el
  panel de categorías a la izquierda (entre 290 y 360 dp) y el detalle a la
  derecha; MIENTRAS no hay una categoría elegida, EL SISTEMA usa la primera como
  categoría efectiva y ES LA ÚNICA que aparece resaltada; al elegir otra
  categoría EL SISTEMA cambia solo el detalle y el resaltado a esa categoría.
  Enmienda 2026-11-27: el modo de dos paneles no depende de que haya selección.
- RF-4: CUANDO el ancho efectivo es de 840 dp o más, EL SISTEMA mantiene los dos
  paneles y centra el detalle con un ancho máximo, sin estirar las tarjetas.
- RF-5: MIENTRAS el buscador contiene texto, EL SISTEMA filtra categorías y
  entradas por título, subtítulo y palabras clave, sin distinguir mayúsculas;
  SI no hay coincidencias, EL SISTEMA muestra un mensaje de resultado vacío.
- RF-6: CUANDO cambia la configuración (rotación o redimensionado), EL SISTEMA
  conserva la categoría seleccionada, el texto buscado y el modo de presentación
  correspondiente al nuevo ancho.
- RF-7: EL SISTEMA ofrece como categorías de primer nivel Apariencia, Terminal,
  Teclado, Depuración, Experimental, GPU, X11 y Acerca de; MIENTRAS no se
  ejecute la spec 035, EL SISTEMA muestra en el detalle de las seis primeras el
  contenido completo actual bajo una única categoría transitoria «Ajustes
  generales», sin retirar ningún control ni cambiar su preferencia.
- RF-8: CUANDO se abre la categoría X11 o Acerca de, EL SISTEMA muestra su
  contenido existente dentro del esqueleto, sin barra superior duplicada; desde
  Acerca de EL SISTEMA conserva el acceso a Licencias y desde Ajustes EL SISTEMA
  conserva la importación de fuentes.
- RF-9: CUANDO el usuario pulsa atrás en el modo de dos paneles, EL SISTEMA sale
  de Ajustes; CUANDO está en el overview móvil, EL SISTEMA también sale de
  Ajustes.

## Requisitos no funcionales

- RNF-1 (regla 3): la normalización y el filtrado de búsqueda viven en una
  función pura con tests JUnit que corren sin Android; la UI solo lee y
  despacha.
- RNF-2 (regla 1): cero dependencias nuevas; se usan los módulos de Compose ya
  presentes en el catálogo.
- RNF-3 (regla 6): todo texto visible, incluidos títulos, subtítulos, buscador
  y mensaje vacío, sale de `strings.xml` en EN, `values-es-rVE` y
  `values-pt-rBR`; el grep de literales de la constitución no devuelve nada
  nuevo.
- RNF-4 (regla 5): no se modifica ninguna clave de preferencias ni ningún
  setter del ViewModel; el estado de navegación es solo de UI.
- RNF-5: `./gradlew test` y `./gradlew assembleDebug` pasan en verde.

## Casos límite

- Ancho exacto en 600 dp o 840 dp: aplica el modo correspondiente al umbral
  inclusive, sin parpadeo entre modos.
- Rotación con búsqueda activa y categoría seleccionada: se conservan ambos.
- Búsqueda con espacios al principio o al final, y con mayúsculas: se
  normaliza antes de comparar.
- Sin coincidencias: se muestra el mensaje vacío y no se abre ningún detalle.
- Categoría seleccionada que ya no existe (cambio de catálogo): se muestra el
  overview.
- Pulsar atrás desde Licencias: vuelve a la categoría Acerca de, no al
  overview.

## Fuera de alcance (explícito)

- Repartir el contenido en las seis pantallas dedicadas (spec 035).
- Cualquier cambio de comportamiento de los ajustes X11 (spec 036).
- Añadir ajustes nuevos, cambiar themes o tocar el renderer.
- Cambiar el `SettingsViewModel`, las preferencias o la lógica de GPU/VirGL.

## Criterios de finalización

- Spec, plan y tareas redactados en orden y aprobados.
- Tests rojos → verdes del catálogo puro; `./gradlew test` completo en verde.
- `./gradlew assembleDebug` sin regresiones y sin literales nuevos en Compose.
- Verificación en dispositivo o emulador en tres anchos: overview y detalle en
  móvil, dos paneles en tablet, detalle centrado en PC; búsqueda, rotación y
  accesos a X11/Acerca de/Licencias funcionan.
- `MEMORY.md` actualizado con el estado de la spec.
