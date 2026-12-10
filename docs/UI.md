# Guía de UI — ListaDeJuegos

Referencia: la vista de la lista (`VistaMenuInicio`). Toda ventana nueva o rediseñada debe seguir estas reglas.
Los valores viven en `Vistas/Tema.java` y los componentes en `Vistas/` (no redefinir colores ni copiar componentes).

## Base
- Look & feel: FlatLaf oscuro (`FlatDarkLaf.setup()` en `main`), decoraciones nativas, barra de título en `FONDO`.
- Las vistas se construyen en código (sin `.form` ni GUI Builder).
- Fuente: **Segoe UI** en todo.

## Paleta (`Tema`)
| Constante | RGB | Uso |
|---|---|---|
| `FONDO` | 18, 20, 32 | Fondo de ventana y de campos de texto |
| `PANEL` | 25, 28, 43 | Tarjetas y barra superior |
| `PANEL_SECUNDARIO` | 33, 37, 55 | Botones secundarios, fondo de la portada |
| `HOVER_SECUNDARIO` | 45, 50, 72 | Hover de botones secundarios |
| `SELECCION` | 65, 61, 120 | Fila seleccionada, píldora |
| `ACENTO` | 123, 97, 255 (#7B61FF) | Botón principal, borde de portada, ranking, subrayado de pestaña |
| `TEXTO` | 235, 237, 248 | Texto principal |
| `TEXTO_SECUNDARIO` | 160, 166, 190 | Etiquetas de campos, iconos de campos |
| `ROJO` / `ROJO_OSCURO` / `HOVER_ROJO` | 190,55,75 / 95,32,45 / 125,40,58 | Acciones destructivas y mensajes de error |
| `BORDE` | 48, 52, 73 | Bordes de tarjetas, campos y separadores |

## Tipografía
- Título / valor destacado: bold 26, `TEXTO`.
- Etiqueta de fila ("Nombre:", "Tier:"…): bold 20, `TEXTO_SECUNDARIO`, ancho fijo ~170 px.
- Valor / campo de texto: plain 18–22, `TEXTO`.
- Botones: plain 18 (16 en la barra superior).
- Ranking: bold 46, `ACENTO`.

## Componentes
- **TarjetaPanel**: fondo `PANEL`, borde `BORDE`, arco 22, padding 16.
- **PortadaPanel**: fondo `PANEL_SECUNDARIO`; la imagen desenfocada cubre todo el panel con un velo `rgba(10,12,24,130)`, encima la imagen nítida ajustada sin recortar; borde `ACENTO` 1.5 px, arco 20. Sin imagen → `PortadaPlaceholder`.
- **BotonRedondo**: arco 14, alto 48, icono `GlyphIcon` 20 px + 12 px de separación, cursor mano.
  - Principal: fondo `ACENTO`, hover `ACENTO.brighter()`, sin borde.
  - Secundario: `PANEL_SECUNDARIO`, hover `HOVER_SECUNDARIO`, borde `BORDE`.
  - Peligro: `ROJO_OSCURO`, hover `HOVER_ROJO`, borde `ROJO`.
  - Solo icono, discreto (acciones poco frecuentes como "Eliminar lista"): secundario de 38×38, glifo 16 px en `TEXTO_SECUNDARIO`, con tooltip. Las acciones destructivas piden confirmación con "Cancelar" como opción por defecto.
- **Campo de texto** (`Tema.campoTexto`, o `Tema.estilizarCampo` para uno ya creado): fondo `FONDO`, texto `TEXTO`, alto 44–48, `roundRect`, contorno `BORDE`, `placeholderText` de FlatLaf, icono opcional en `TEXTO_SECUNDARIO`.
  - Margen interior: texto a 14 px del borde (`PADDING_CAMPO`); el icono va a 12 px del borde y 10 px antes del texto. Nunca dejar texto ni iconos pegados al borde redondeado.
- **Combo** (`Tema.combo`): mismos colores y margen que el campo (el texto se alinea con el de los campos); su lista desplegable sigue las reglas de Desplegables.
- **Desplegables** (menús emergentes y lista de los combos): estilo global en `Tema.instalarEstilosGlobales()`, que `main` llama tras `FlatDarkLaf.setup()`; no se estilan sueltos.
  - Fondo `PANEL`, borde `BORDE` con arco 12, 6 px de aire arriba y abajo, sombra de FlatLaf.
  - Ítems plain 16 `TEXTO` con margen 8/12/8/14 y ancho mínimo 220; resaltado `ACENTO` con arco 10 y 6 px de separación a los lados, texto blanco. Desactivados en `TEXTO_SECUNDARIO` oscurecido.
  - Crear los menús con `Tema.menuEmergente()` y los ítems con `Tema.itemMenu(texto, glifo, destructivo, acción)`: icono `Glifo` de 16 px en `TEXTO_SECUNDARIO` (blanco al resaltar, apagado si está desactivado). Las acciones destructivas (Eliminar…) van en `ROJO` y se resaltan en `ROJO`.
  - Separadores en `BORDE` entre grupos de acciones. La marca de un `JCheckBoxMenuItem` (lista actual) en `ACENTO`.
  - Un menú que sale de un botón se abre 4 px por debajo y es al menos tan ancho como el botón.
- **Fecha** (`SelectorFecha`, LGoodDatePicker): campo con el estilo de los campos de texto + botón cuadrado de 44 px con `CALENDARIO`; calendario desplegable en `PANEL`, día elegido en `ACENTO`, cuadrícula en `BORDE`. Formato `dd/MM/yyyy`; vacío = sin fecha. Escrita a mano (`MascaraFecha`): solo dígitos, las barras se ponen solas y el año puede ir con 2 dígitos (24 = 2024); al salir del campo se normaliza a `dd/MM/yyyy`. Solo fechas entre 1970 y hoy. Un texto inválido se queda tal cual en rojo (no se sustituye por otra fecha) y Guardar muestra el error.
- **Check** (`JCheckBox`): plain 18 `TEXTO`, sin fondo, cursor mano.
- **Horas jugadas** (`Modelo/Horas`): campo de texto opcional con el glifo `RELOJ` y placeholder "Opcional, p. ej. 42,5"; solo admite dígitos y una coma decimal (`FiltroHoras`: hasta 5 enteros y 2 decimales; otra tecla o un pegado inválido no se aplica y suena el aviso). En la ficha se muestra "42,5 h" o "Sin registrar".
- **Trofeo de platino** (`InsigniaPlatino`): imagen `resources/images/platinum_trophy.png` (si falta, copa dibujada en color platino). En portadas va en la esquina superior derecha, 26 px sobre un círculo oscuro; en la ficha y el formulario, como icono junto al texto.
- **Rejugado** (`InsigniaRejugado`): glifo `REJUGAR` (dos flechas en círculo) en azul claro `110,190,255`. En portadas va en la esquina superior izquierda, 26 px sobre el mismo círculo oscuro que el trofeo; en la ficha y el formulario ("Lo jugué más de una vez"), como icono junto al texto.
- **PildoraLabel**: fondo `SELECCION`, borde `ACENTO`, totalmente redondeada. En la ficha del juego lleva delante un punto de 14 px del color del tier, con contorno `TEXTO` (se ve aunque el tier sea oscuro). Sin HTML: el nombre del tier lo escribe el usuario.
- **Separador**: línea de 1 px en `BORDE`.
- **Fila seleccionada** de lista: fondo `SELECCION` arco 14 con barra `ACENTO` de 5 px a la izquierda.
- **Iconos**: `Glifo` + `GlyphIcon` dibujados con Java2D (sin archivos).
- **Spinner** (carga): arco `ACENTO` girando sobre anillo `BORDE`, 56 px, centrado con un texto plain 18 `TEXTO_SECUNDARIO` debajo ("Cargando…"). Toda carga lenta (leer portadas, etc.) va en un `SwingWorker` fuera del EDT y muestra el spinner mientras tanto; los componentes Swing se crean en el EDT (`done()`).

## Ficha del juego (Biblioteca, tarjeta derecha)
- La portada (`PortadaPanel`) ocupa el 58 % del alto de la tarjeta (`LayoutProporcional`); el resto es para los datos y los botones. Si la ventana es tan baja que no caben, la portada cede lo necesario (los datos nunca se recortan).
- Datos compactos, de a pares (`GridBagLayout` de 4 columnas): Nombre (bold 22, fila entera, se corta con "…" y el completo va en el tooltip); Finalizado | Horas; Platinado | Rejugado; Tier (píldora) y Ranking (bold 28 `ACENTO`) en la misma fila. Etiquetas bold 15 `TEXTO_SECUNDARIO`, valores plain 18 `TEXTO`.
- Los datos van pegados a la portada y debajo, al fondo de la tarjeta, separador y los tres botones en una fila: Registrar (principal) / Editar (secundario) / Eliminar (peligro), letra 17, con tooltip. Tiene que caber todo sin cortes con la ventana al mínimo (900 × 600).

## Actualizaciones (`DialogoActualizacion`)
- Botón solo icono al final de la barra superior, con el estilo de "Eliminar lista": glifo `ACTUALIZAR` (círculo con flecha hacia abajo) y tooltip "Buscar actualizaciones". Si hay una versión nueva lleva un punto `ACENTO` de 7 px arriba a la derecha y el tooltip dice "Versión X disponible".
- El diálogo es una tarjeta como la de `DialogoNombreLista` (título bold 26 con el glifo en `ACENTO`, separadores, botones abajo) que cambia de estado sin abrir otras ventanas:
  - Buscando: `Spinner` de 56 px y "Buscando actualizaciones…" plain 18 `TEXTO_SECUNDARIO`, con Cancelar.
  - Al día / versión disponible / error: párrafo plain 17 `TEXTO_SECUNDARIO` de 470 px (el error en `ROJO.brighter()`). Con versión nueva, las notas del release van bajo "Novedades" en un área de texto `FONDO` con borde `BORDE` y scroll (180 px de alto); botones Actualizar (principal) y Ahora no (secundario, por defecto).
  - Progreso: texto de la fase y `JProgressBar` de 10 px (`ACENTO` sobre `BORDE`), indeterminada si no se sabe el total. Cancelar se desactiva al lanzar el instalador.
- Aviso automático al abrir: solo después de la primera ejecución (crear, migrar o importar la primera lista) y nunca encima de otro diálogo: si la ventana principal no está activa, espera a que vuelva a estarlo. Sin conexión no avisa de nada.

## Diálogos de nombre de lista (`DialogoNombreLista`)
- Nueva lista, primera lista (FTUE), migrar `lista.json` e importar usan el mismo diálogo: `TarjetaPanel` con título bold 26 e icono `ACENTO`, separador, explicación plain 17 `TEXTO_SECUNDARIO`, etiqueta "Nombre de la lista" y campo con placeholder.
- Los errores de validación se muestran debajo del campo (plain 16, `ROJO.brighter()`) y el diálogo sigue abierto; nada de ventanas de error encadenadas.
- Botón principal `ACENTO` a la izquierda, secundarios a la derecha (en el FTUE: Crear lista / Importar / Salir). Enter acepta, Esc cancela.
- No usar `JOptionPane.showInputDialog` para pedir datos.

## Soltar archivos (`SoltarArchivos`)
- Ventanas que aceptan archivos arrastrados desde el Explorador: `SoltarArchivos.instalar(rootPane, mensaje, accion)`. Mientras se arrastra, el glass pane muestra un velo `FONDO` translúcido, borde punteado `ACENTO` (arco 22, margen 14) y el icono `IMPORTAR` con el mensaje bold 22 centrado.
- Registrar/Editar juego: una imagen (`RutasImagenes.EXTENSIONES`) pasa a ser la portada; otro archivo muestra el error en el formulario. También se pega con Ctrl+V (archivo copiado en el Explorador o "Copiar imagen" del navegador), incluso con el foco en un campo de texto: si el portapapeles tiene imagen gana la imagen, si solo tiene texto se pega el texto. La imagen pegada se muestra como "Imagen pegada del portapapeles".
- Vista de lista: un `.json` que sea una lista pide confirmación ("Importar" / "Cancelar") y sigue el flujo de importar; varios archivos, otra extensión o un JSON que no es una lista muestran un error.

## Tier List (`PanelTierList`)
- Dentro de una `TarjetaPanel` como las de la Biblioteca. Filas con fondo `26,26,23` y etiqueta del color de su tier (excepción deliberada a la paleta; cada lista tiene sus tiers y el usuario elige el color), ancho 150. Texto bold 20 en negro o blanco, el que más contraste tenga sobre ese color (`Tema.textoSobre`). Nombres largos partidos por espacios; si una palabra no entra o las líneas no caben, la letra baja hasta 13 y solo entonces se parte por caracteres (`ImagenTierList.ajustarNombre`, el mismo cálculo en pantalla y en la imagen exportada). El nombre se escapa (`Tema.escaparHtml`) porque la etiqueta usa HTML.
- Edición de tiers (`DialogoTier`): clic (izquierdo o derecho) en la etiqueta abre un menú emergente (ver Desplegables) con Editar tier…, Insertar tier arriba… / Insertar tier debajo… (desactivados con 12 tiers), Mover arriba / Mover abajo (desactivados en los extremos) y Eliminar tier…; cursor mano y tooltip en la etiqueta. Botón secundario de 38 px "Añadir tier" en la barra (desactivado con 12 tiers).
  - Crear/editar: tarjeta como `DialogoNombreLista`, campo de nombre, paleta de 12 muestras de 34 px (elegida con anillo `ACENTO`, hover `TEXTO_SECUNDARIO`), botón "Personalizado…" con el glifo `PALETA` (si el color no es de la paleta, el botón lo muestra con un punto y su código) y vista previa de la etiqueta a tamaño real (150 × 120) con el mismo ajuste de nombre y contraste. Errores debajo, en el diálogo.
  - Color personalizado (`DialogoColor`, nunca el `JColorChooser` de Swing): misma tarjeta con título "Color personalizado" e icono `PALETA` en `ACENTO`; cuadro de saturación/brillo de 260 × 200 y barra de tono de 22 px, ambos con arco 12 y contorno `BORDE`, marcador circular blanco con sombra oscura (se ve sobre cualquier color) y cursor de cruz; a la derecha "Vista previa" (la etiqueta del tier con su nombre) y "Código" (campo `#RRGGBB`, acepta escribir o pegar, con o sin "#"). Un código inválido marca el campo en rojo, muestra el error debajo y desactiva "Usar este color". Botones "Usar este color" (principal) / "Cancelar"; Enter acepta, Esc cancela.
  - Eliminar: título con `BASURA` en `ROJO`, texto con el número de juegos y combo "Pasar sus juegos a" (por defecto el tier de abajo, o el de arriba si era el último); sin combo si está vacío. Botón de peligro + Cancelar, y Enter = Cancelar.
- Portadas de 110 px de alto en `PanelPortadas` (flujo con saltos de línea; la altura se ajusta al ancho de la ventana).
- Barra superior: aviso temporal (plain 16, `TEXTO_SECUNDARIO`) a la izquierda y botones secundarios de 38 px "Copiar imagen" / "Guardar PNG" a la derecha. La imagen exportada (`ImagenTierList`) tiene ancho fijo de 1000 px, cabecera con el nombre de la lista y el número de juegos, y todas las filas (no solo lo visible).
- Juegos platinados: trofeo en la esquina superior derecha de la portada; rejugados: flechas en círculo en la superior izquierda (las dos también en la portada arrastrada y en la imagen exportada).
- Juegos "nuevos" (para que quien vea la imagen sepa qué se jugó desde la última vez que se compartió): clic derecho en una portada abre un menú emergente con "Marcar como nuevo" (glifo `ESTRELLA`) o "Quitar marca de nuevo" (`CRUZ`) y, si hay marcados, "Quitar todas las marcas (N)". Solo en memoria (`Lista`): no se guardan en el JSON y se pierden al cerrar la app o abrir otra lista.
  - Marca (`InsigniaNuevo`): recuadro rojo `255,59,59` de 4 px por dentro del borde de la portada con una línea oscura interior, y etiqueta "NUEVO" bold 11 abajo al centro (el trofeo va arriba a la derecha). Igual en pantalla, en la portada arrastrada y en la imagen exportada; el tooltip añade "· Nuevo".
  - Con alguno marcado, la barra muestra a la izquierda de "Añadir tier" el botón secundario "Quitar nuevos (N)" con la estrella en el rojo de la marca. Marcar uno muestra el aviso temporal.
  - Imagen exportada: la cabecera añade, a la izquierda del número de juegos, un recuadro rojo de 16 px y "N nuevos desde la última vez" (`TEXTO`, plain 16); si no cabe después del título queda "N nuevos".
- Hover sobre una portada: tooltip con el nombre del juego (bold 15, `TEXTO` sobre `PANEL`, borde `BORDE`, padding 6/12). No aparece mientras se arrastra una portada; si estaba visible al empezar, se cierra.
- Drag & drop: la portada sigue al mouse (85 % opaca, borde `ACENTO`), un hueco punteado `ACENTO` marca dónde caerá y las demás se corren en tiempo real; autoscroll cerca de los bordes.

## Espaciado
- Márgenes exteriores 14; separación entre tarjetas 12; padding de tarjeta 16.
- Separación vertical entre bloques 10–14; entre botones 12.
