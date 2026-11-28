# Spec 035 — Pantallas dedicadas de Ajustes

Estado: **cerrada (2026-11-27; implementada y verificada en dispositivo)**

## Contexto y objetivo

La spec 034 dejó el esqueleto adaptativo de Ajustes con una categoría
transitoria «Ajustes generales» que contiene todavía todas las preferencias en
una sola lista. El usuario pidió seis pantallas dedicadas: Apariencia,
Terminal, Teclado, Depuración, Experimental y GPU, además de mantener X11 y
Acerca de como categorías de primer nivel.

Objetivo: repartir las preferencias existentes entre esas seis pantallas, sin
añadir ni quitar ajustes, sin cambiar ninguna clave de preferencias y sin
modificar el comportamiento de los ViewModel. La categoría transitoria
desaparece.

## Usuarios

- Usuario en móvil o tablet: quiere entrar directamente en la pantalla del
  tema que le interesa y encontrar solo los ajustes de esa categoría.
- Usuario de X11: quiere llegar a los ajustes de teclado X11 desde la pantalla
  de Teclado, además de desde la categoría X11.
- Mantenedor: quiere que cada pantalla tenga un único propietario de contenido
  y que el panel GPU siga siendo honesto sobre el estado del dispositivo.

## Historias de usuario

- HU-1. Como usuario, quiero una pantalla de Apariencia con fuente, tamaño y
  colores, sin tener que buscarlos entre opciones de depuración.
- HU-2. Como usuario, quiero una pantalla de Terminal con las opciones de
  visualización del terminal.
- HU-3. Como usuario, quiero una pantalla de Teclado con el teclado virtual y
  un acceso directo a los ajustes de teclado X11.
- HU-4. Como usuario, quiero una pantalla de Depuración con registros,
  notificaciones y niveles de log de plugins.
- HU-5. Como usuario, quiero una pantalla de Experimental con el renderer
  nativo, la fuerza de 60 Hz y las opciones de enlaces e imágenes.
- HU-6. Como usuario, quiero una pantalla de GPU con el estado honesto del
  chip, las acciones de instalación, VirGL y los hilos de llvmpipe.
- HU-7. Como mantenedor, quiero que al repartir no se pierda ningún ajuste ni
  se duplique una clave de preferencias.

## Definiciones

- **Pantalla dedicada**: contenido de una única categoría, mostrado por el
  esqueleto adaptativo de la spec 034 (móvil o panel de detalle).
- **Propietario único**: cada preferencia aparece en una sola pantalla; no se
  duplica en dos categorías.

## Requisitos funcionales (EARS)

- RF-1: CUANDO el usuario elige Apariencia, EL SISTEMA muestra tamaño de fuente,
  selector de fuente, importación de fuente, ligaduras y esquema de color
  personalizado, y nada de ese grupo aparece en otra pantalla.
- RF-2: CUANDO el usuario elige Terminal, EL SISTEMA muestra teclas extra,
  margen del terminal y mantener pantalla encendida; EL SISTEMA conserva el
  comportamiento actual de cada interruptor.
- RF-3: CUANDO el usuario elige Teclado, EL SISTEMA muestra las dos preferencias
  del teclado virtual y una acción que abre la categoría X11.
- RF-4: CUANDO el usuario elige Depuración, EL SISTEMA muestra nivel de log,
  registro de teclas, notificaciones de error y de crash, y los niveles de log
  de los plugins instalados; SI no hay plugins instalados, EL SISTEMA no muestra
  esa subsección.
- RF-5: CUANDO el usuario elige Experimental, EL SISTEMA muestra el renderer
  Compose nativo, la fuerza de 60 Hz, los enlaces del terminal, las imágenes
  del terminal y la apertura de enlaces internamente (enmienda 2026-11-26).
- RF-6: CUANDO el usuario elige GPU, EL SISTEMA muestra el panel de estado del
  GPU con sus botones de instalación/desinstalación, el interruptor VirGL con
  su estado honesto y los hilos de llvmpipe, exactamente como estaban.
- RF-7: EL SISTEMA retira la categoría «Ajustes generales»; CUANDO se abre
  Ajustes, EL SISTEMA ofrece solo Apariencia, Terminal, Teclado, Depuración,
  Experimental, GPU, X11 y Acerca de.
- RF-8: CUANDO se cambia cualquier preferencia en su pantalla dedicada, EL
  SISTEMA persiste el mismo valor y con la misma clave que antes del reparto.
- RF-9: CUANDO se consulta la búsqueda de Ajustes, EL SISTEMA abre la categoría
  dedicada que contiene el ajuste encontrado.

## Requisitos no funcionales

- RNF-1 (regla 3): el reparto no introduce lógica nueva; la lógica de GPU,
  llvmpipe y búsqueda sigue en las funciones puras ya existentes y sus tests.
- RNF-2 (regla 1): cero dependencias nuevas.
- RNF-3 (regla 6): todo texto visible viene de los recursos ya existentes; no
  se añaden literales en Compose.
- RNF-4 (regla 5): no se toca ninguna clave de `TermuxAppSharedPreferences` ni
  ningún setter del ViewModel; no se borra ni se re-serializa nada.
- RNF-5: `./gradlew test`, `./gradlew :filemanager:test` y
  `./gradlew assembleDebug` en verde.

## Casos límite

- Plugins instalados parcialmente: solo aparecen los niveles disponibles.
- Fuente personalizada ausente: la opción «Custom» sigue sin ofrecerse.
- GPU sin rootfs o sin datos: el panel mantiene su línea honesta y sus botones
  actuales (o su ausencia), sin adivinar familia.
- Rotación dentro de una pantalla dedicada: se mantiene la categoría activa.
- Búsqueda que apunta a un ajuste movido: abre la nueva categoría propietaria.

## Fuera de alcance (explícito)

- Cambiar el contenido o el efecto de los ajustes X11 (spec 036).
- Añadir ajustes nuevos, cambiar nombres visibles o traducciones.
- Cambiar el esqueleto adaptativo de la spec 034.

## Criterios de finalización

- Spec, plan y tareas aprobados y ejecutados en orden.
- Tests existentes en verde; `assembleDebug` sin regresiones; grep de literales
  limpio.
- Verificación en dispositivo: las seis pantallas se abren desde el overview y
  desde la búsqueda, cada valor se ve en una sola pantalla y persiste al
  cerrar y reabrir Ajustes.
- `MEMORY.md` y el estado de la spec actualizados.
