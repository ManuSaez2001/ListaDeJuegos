package Vistas;

import Controladores.TierListController;
import Exceptions.FormatException;
import Modelo.Juego;
import Modelo.Lista;
import Modelo.Tier;
import com.formdev.flatlaf.util.SystemFileChooser;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.JOptionPane;
import javax.swing.Timer;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JLayeredPane;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JToolTip;
import javax.swing.ToolTipManager;
import javax.swing.border.EmptyBorder;
import javax.swing.JViewport;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

import static Vistas.Tema.ACENTO;
import static Vistas.Tema.BORDE;
import static Vistas.Tema.HOVER_SECUNDARIO;
import static Vistas.Tema.PANEL;
import static Vistas.Tema.PANEL_SECUNDARIO;
import static Vistas.Tema.TEXTO;
import static Vistas.Tema.TEXTO_SECUNDARIO;
import static Vistas.Tema.escaparHtml;
import static Vistas.Tema.fuente;
import static Vistas.Tema.itemMenu;
import static Vistas.Tema.menuEmergente;
import static Vistas.Tema.textoSobre;

/**
 * Pestana Tier List de la ventana principal.
 * Una fila por tier: etiqueta de color a la izquierda y las portadas en orden de ranking.
 * <ul>
 * <li>Las portadas se leen en segundo plano (con spinner) y quedan en cache: al volver a
 *     construir la vista solo se leen las que falten.</li>
 * <li>Drag and drop: se arrastra una portada (la imagen sigue al mouse), las filas abren un
 *     hueco en tiempo real donde caeria y al soltar se guarda el nuevo tier y posicion.</li>
 * </ul>
 */
class PanelTierList extends JPanel {

    static final int ALTO_PORTADA = 110;
    static final int ANCHO_ETIQUETA = 150;
    private static final Color FONDO_FILA = new Color(26, 26, 23);
    private static final int SEPARACION_ETIQUETA = 6;
    /** Lado del trofeo de platino y del icono de rejugado en las esquinas de la portada (en pantalla y en la imagen exportada). */
    private static final int LADO_INSIGNIA = 26;
    /** Tiempo con el mouse quieto sobre una portada hasta que aparece su nombre. */
    private static final int RETRASO_TOOLTIP_MS = 600;
    /** Pixeles que hay que mover el mouse con el click presionado para empezar a arrastrar. */
    private static final int UMBRAL_ARRASTRE = 5;
    /** Distancia al borde del scroll en la que se desplaza solo mientras se arrastra. */
    private static final int ZONA_AUTOSCROLL = 40;
    private static final int MAX_CACHE = 600;
    /** Tiempo que se muestra el aviso "copiada" / "guardada". */
    private static final int DURACION_AVISO_MS = 2500;

    private static final String CARTA_CONTENIDO = "contenido";
    private static final String CARTA_CARGANDO = "cargando";

    private final TierListController controller;
    /** Filas que se muestran, en el orden de los tiers de la lista. Solo EDT. */
    private final Map<Tier, PanelPortadas> portadasPorTier = new LinkedHashMap<>();
    private final Map<Tier, JPanel> filaPorTier = new LinkedHashMap<>();
    /** Tiers (id, nombre y color) con los que se construyeron las filas; si cambian se rehacen. */
    private String firmaFilas = "";
    private final CardLayout cartas = new CardLayout();
    private final FilasPanel filas = new FilasPanel();
    private JScrollPane scroll;
    private final JLabel aviso = new JLabel(" ");
    private final BotonRedondo btnAgregarTier =
            new BotonRedondo("Añadir tier", Glifo.MAS, PANEL_SECUNDARIO, HOVER_SECUNDARIO, BORDE);
    /** Solo visible si hay juegos marcados como nuevos. */
    private final BotonRedondo btnQuitarNuevos =
            new BotonRedondo("", Glifo.ESTRELLA, PANEL_SECUNDARIO, HOVER_SECUNDARIO, BORDE);
    private final Timer borrarAviso = new Timer(DURACION_AVISO_MS, e -> aviso.setText(" "));
    private boolean desactualizada = true;
    /** Hay una portada arrastrandose: ninguna portada muestra su tooltip. */
    private boolean arrastrandoPortada;
    /** Portadas ya escaladas, por archivo (+ fecha de modificacion) o por nombre si no hay imagen. Solo EDT. */
    private final Map<String, BufferedImage> cache = new HashMap<>();
    /** Carga en curso; una recarga nueva la cancela y sus resultados se descartan. */
    private SwingWorker<Map<String, BufferedImage>, Void> carga;

    PanelTierList() throws IOException {
        controller = new TierListController();
        setLayout(cartas);
        setOpaque(false);

        filas.setLayout(new BoxLayout(filas, BoxLayout.Y_AXIS));
        filas.setOpaque(false);

        scroll = new JScrollPane(filas);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(24);
        // La altura de cada fila depende del ancho del viewport: recalcular al redimensionar
        scroll.getViewport().addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                filas.revalidate();
            }
        });

        // La barra va dentro de la carta de contenido: mientras carga (spinner) no se puede exportar
        JPanel contenido = new JPanel(new BorderLayout(0, 12));
        contenido.setOpaque(false);
        contenido.add(crearBarra(), BorderLayout.NORTH);
        contenido.add(scroll, BorderLayout.CENTER);

        add(contenido, CARTA_CONTENIDO);
        add(crearCargando(), CARTA_CARGANDO);
    }

    /** Aviso a la izquierda; Quitar nuevos (si hay), Añadir tier, Copiar imagen y Guardar PNG a la derecha. */
    private JPanel crearBarra() {
        aviso.setFont(fuente(Font.PLAIN, 16));
        aviso.setForeground(TEXTO_SECUNDARIO);
        borrarAviso.setRepeats(false);

        btnAgregarTier.setFont(fuente(Font.PLAIN, 16));
        btnAgregarTier.setPreferredSize(new Dimension(160, 38));
        btnAgregarTier.addActionListener(e -> agregarTier(Integer.MAX_VALUE));

        btnQuitarNuevos.setFont(fuente(Font.PLAIN, 16));
        btnQuitarNuevos.setIcon(new GlyphIcon(Glifo.ESTRELLA, 20, InsigniaNuevo.COLOR));   // el rojo de la marca
        btnQuitarNuevos.setToolTipText("Quita la marca de nuevo de todos los juegos. "
                + "Las marcas no se guardan: se pierden al cerrar la app o abrir otra lista");
        btnQuitarNuevos.addActionListener(e -> controller.quitarNuevos());
        btnQuitarNuevos.setVisible(false);

        BotonRedondo copiar = new BotonRedondo("Copiar imagen", Glifo.COPIAR, PANEL_SECUNDARIO, HOVER_SECUNDARIO, BORDE);
        copiar.setFont(fuente(Font.PLAIN, 16));
        copiar.setPreferredSize(new Dimension(180, 38));
        copiar.setToolTipText("Copia la tier list completa (" + ImagenTierList.ANCHO + " px de ancho) al portapapeles. "
                + "Clic derecho en una portada para marcarla como nueva");
        copiar.addActionListener(e -> copiarImagen());

        BotonRedondo guardar = new BotonRedondo("Guardar PNG", Glifo.GUARDAR, PANEL_SECUNDARIO, HOVER_SECUNDARIO, BORDE);
        guardar.setFont(fuente(Font.PLAIN, 16));
        guardar.setPreferredSize(new Dimension(170, 38));
        guardar.addActionListener(e -> guardarImagen());

        JPanel botones = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        botones.setOpaque(false);
        botones.add(btnQuitarNuevos);
        botones.add(btnAgregarTier);
        botones.add(copiar);
        botones.add(guardar);

        JPanel barra = new JPanel(new BorderLayout());
        barra.setOpaque(false);
        barra.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 4));
        barra.add(aviso, BorderLayout.CENTER);
        barra.add(botones, BorderLayout.EAST);
        return barra;
    }

    /** Spinner centrado con un texto, mientras se leen las portadas. */
    private static JPanel crearCargando() {
        JPanel centro = new JPanel();
        centro.setOpaque(false);
        centro.setLayout(new BoxLayout(centro, BoxLayout.Y_AXIS));
        Spinner spinner = new Spinner(56);
        spinner.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel texto = new JLabel("Cargando tier list...");
        texto.setFont(fuente(Font.PLAIN, 18));
        texto.setForeground(TEXTO_SECUNDARIO);
        texto.setAlignmentX(Component.CENTER_ALIGNMENT);
        centro.add(spinner);
        centro.add(Box.createVerticalStrut(16));
        centro.add(texto);

        JPanel cargando = new JPanel(new GridBagLayout());   // centra el bloque
        cargando.setOpaque(false);
        cargando.add(centro);
        return cargando;
    }

    /** La lista cambio (alta, baja, edicion, movimiento o se abrio otra): reconstruir al mostrarse. */
    void marcarDesactualizada() {
        desactualizada = true;
    }

    /** Llamar al mostrar la pestana. */
    void alMostrar() {
        if (desactualizada) {
            recargar();
        }
    }

    private JPanel crearFila(Tier tier) {
        JPanel fila = new JPanel(new BorderLayout(SEPARACION_ETIQUETA, 0));
        fila.setOpaque(false);
        fila.setBorder(BorderFactory.createEmptyBorder(0, 0, 6, 0));

        // Mismo tamano de letra y lineas que en la imagen exportada (ver ImagenTierList.ajustarNombre).
        // El nombre lo elige el usuario: se escapa para el HTML.
        JLabel etiqueta = new JLabel("", SwingConstants.CENTER);
        etiqueta.setBorder(BorderFactory.createEmptyBorder(0, ImagenTierList.PADDING_ETIQUETA, 0, ImagenTierList.PADDING_ETIQUETA));
        ImagenTierList.NombreTier nombre = ImagenTierList.ajustarNombre(tier.getNombre(), etiqueta::getFontMetrics,
                ANCHO_ETIQUETA, ALTO_PORTADA + 10);
        etiqueta.setFont(nombre.fuente());
        StringBuilder html = new StringBuilder("<html><div style='text-align:center'>");
        for (int i = 0; i < nombre.lineas().size(); i++) {
            html.append(i == 0 ? "" : "<br>").append(escaparHtml(nombre.lineas().get(i)));
        }
        etiqueta.setText(html.append("</div></html>").toString());
        etiqueta.setOpaque(true);
        Color fondo = Color.decode(tier.getColor());
        etiqueta.setBackground(fondo);
        etiqueta.setForeground(textoSobre(fondo));   // negro o blanco segun el color elegido
        etiqueta.setPreferredSize(new Dimension(ANCHO_ETIQUETA, ALTO_PORTADA + 10));
        etiqueta.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        etiqueta.setToolTipText("Editar, mover o eliminar este tier");
        etiqueta.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                // Clic izquierdo o derecho: el menu del tier sale donde se hizo clic
                mostrarMenuTier(tier, etiqueta, e.getX(), e.getY());
            }
        });
        fila.add(etiqueta, BorderLayout.WEST);

        PanelPortadas portadas = new PanelPortadas(ANCHO_ETIQUETA + SEPARACION_ETIQUETA);
        portadas.setBackground(FONDO_FILA);
        portadasPorTier.put(tier, portadas);
        filaPorTier.put(tier, fila);
        fila.add(portadas, BorderLayout.CENTER);
        return fila;
    }

    /** Cada lista tiene sus tiers: si no son los de las filas actuales, se rehacen las filas. */
    private void reconstruirFilasSiCambiaron(Iterable<Tier> tiers) {
        StringBuilder firma = new StringBuilder();
        for (Tier t : tiers) {
            firma.append(t.getId()).append('\u0000').append(t.getNombre()).append('\u0000')
                    .append(t.getColor()).append('\u0001');
        }
        if (firma.toString().equals(firmaFilas)) {
            return;
        }
        firmaFilas = firma.toString();
        filas.removeAll();
        portadasPorTier.clear();
        filaPorTier.clear();
        for (Tier tier : tiers) {
            filas.add(crearFila(tier));
        }
        filas.revalidate();
        filas.repaint();
    }

    // =====================================================================
    //  Edicion de tiers
    // =====================================================================

    private void mostrarMenuTier(Tier tier, Component origen, int x, int y) {
        List<Tier> tiers = controller.getTiers();
        int indice = tiers.indexOf(tier);
        boolean puedeAgregar = controller.puedeAgregarTier();
        JPopupMenu menu = menuEmergente();
        menu.add(item("Editar tier...", Glifo.LAPIZ, false, true, () -> editarTier(tier)));
        menu.add(item("Insertar tier arriba...", Glifo.MAS, false, puedeAgregar, () -> agregarTier(indice)));
        menu.add(item("Insertar tier debajo...", Glifo.MAS, false, puedeAgregar, () -> agregarTier(indice + 1)));
        menu.addSeparator();
        menu.add(item("Mover arriba", Glifo.FLECHA_ARRIBA, false, indice > 0, () -> moverTier(tier, indice - 1)));
        menu.add(item("Mover abajo", Glifo.FLECHA_ABAJO, false, indice < tiers.size() - 1,
                () -> moverTier(tier, indice + 1)));
        menu.addSeparator();
        menu.add(item("Eliminar tier...", Glifo.BASURA, true, controller.puedeEliminarTier(), () -> eliminarTier(tier)));
        menu.show(origen, x, y);
    }

    private static JMenuItem item(String texto, Glifo glifo, boolean destructivo, boolean activo, Runnable accion) {
        JMenuItem item = itemMenu(texto, glifo, destructivo, accion);
        item.setEnabled(activo);
        return item;
    }

    /** Nuevo tier en la posicion 'indice' (Integer.MAX_VALUE = al final). */
    private void agregarTier(int indice) {
        DialogoTier.editar(SwingUtilities.getWindowAncestor(this), null,
                (nombre, color) -> aplicar(() -> controller.agregarTier(nombre, color, indice)));
    }

    private void editarTier(Tier tier) {
        DialogoTier.editar(SwingUtilities.getWindowAncestor(this), tier,
                (nombre, color) -> aplicar(() -> controller.editarTier(tier, nombre, color)));
    }

    private void moverTier(Tier tier, int indice) {
        String error = aplicar(() -> controller.moverTier(tier, indice));
        if (error != null) {
            JOptionPane.showMessageDialog(this, error, "No se pudo mover el tier", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void eliminarTier(Tier tier) {
        int juegos;
        try {
            juegos = controller.cantidadDeJuegos(tier);
        } catch (IOException ex) {
            mostrarError("No se pudo leer la lista", ex);
            return;
        }
        DialogoTier.eliminar(SwingUtilities.getWindowAncestor(this), tier, juegos, controller.getTiers(),
                destino -> aplicar(() -> controller.eliminarTier(tier, destino)));
    }

    /** Una operacion sobre los tiers que puede fallar por datos invalidos o al guardar. */
    private interface OperacionTier {
        void ejecutar() throws FormatException, IOException;
    }

    /**
     * Ejecuta la operacion. Devuelve null si salio bien o el error de validacion (para el
     * dialogo). Si fallo el guardado el cambio ya esta hecho: el dialogo se cierra y el error se
     * muestra despues (se reintenta guardar al cerrar o cambiar de lista).
     */
    private String aplicar(OperacionTier operacion) {
        try {
            operacion.ejecutar();
            return null;
        } catch (FormatException ex) {
            return ex.getMessage();
        } catch (IOException ex) {
            SwingUtilities.invokeLater(() -> mostrarError("No se pudo guardar la lista", ex));
            return null;
        }
    }

    // =====================================================================
    //  Carga de portadas
    // =====================================================================

    /**
     * Reconstruye las filas con el orden actual del modelo. Si todas las portadas estan en
     * cache es inmediato; si faltan, se leen en segundo plano mostrando el spinner.
     */
    private void recargar() {
        if (carga != null) {
            carga.cancel(true);
            carga = null;
        }
        desactualizada = false;

        // Copia de los datos en el EDT: el modelo solo se toca desde este hilo
        Map<Tier, List<Juego>> juegos = new LinkedHashMap<>();
        try {
            for (Tier tier : controller.getTiers()) {
                juegos.put(tier, new ArrayList<>(controller.getJuegos(tier)));
            }
        } catch (IOException ex) {
            mostrarError("No se pudo leer la lista", ex);
            return;
        }
        reconstruirFilasSiCambiaron(juegos.keySet());
        btnAgregarTier.setEnabled(controller.puedeAgregarTier());
        btnAgregarTier.setToolTipText(controller.puedeAgregarTier() ? "Agrega un tier al final de la lista"
                : "Una lista puede tener como mucho " + Lista.MAX_TIERS + " tiers");
        actualizarBotonNuevos();

        Map<String, Juego> faltan = new HashMap<>();
        for (List<Juego> js : juegos.values()) {
            for (Juego j : js) {
                String clave = clave(j);
                if (!cache.containsKey(clave)) {
                    faltan.put(clave, j);
                }
            }
        }
        if (faltan.isEmpty()) {
            mostrarPortadas(juegos);
            cartas.show(this, CARTA_CONTENIDO);
            return;
        }

        cartas.show(this, CARTA_CARGANDO);
        // En segundo plano solo se generan imagenes; los componentes se crean en el EDT (done)
        SwingWorker<Map<String, BufferedImage>, Void> nueva = new SwingWorker<>() {
            @Override
            protected Map<String, BufferedImage> doInBackground() {
                Map<String, BufferedImage> leidas = new HashMap<>();
                for (Map.Entry<String, Juego> e : faltan.entrySet()) {
                    if (isCancelled()) {
                        break;
                    }
                    leidas.put(e.getKey(), portada(e.getValue()));
                }
                return leidas;
            }

            @Override
            protected void done() {
                if (isCancelled() || carga != this) {
                    return;   // la reemplazo una recarga mas nueva
                }
                carga = null;
                try {
                    if (cache.size() + faltan.size() > MAX_CACHE) {
                        cache.clear();
                    }
                    cache.putAll(get());
                    mostrarPortadas(juegos);
                } catch (InterruptedException | ExecutionException ex) {
                    mostrarError("No se pudieron cargar las portadas", ex);
                    desactualizada = true;   // reintentar la proxima vez que se muestre la pestana
                }
                cartas.show(PanelTierList.this, CARTA_CONTENIDO);
            }
        };
        carga = nueva;
        nueva.execute();
    }

    private void actualizarBotonNuevos() {
        int n = controller.cantidadNuevos();
        btnQuitarNuevos.setVisible(n > 0);
        btnQuitarNuevos.setText("Quitar nuevos (" + n + ")");
        btnQuitarNuevos.setPreferredSize(null);
        // Ancho segun el texto (cambia con el numero), con el mismo aire que los demas botones
        btnQuitarNuevos.setPreferredSize(new Dimension(btnQuitarNuevos.getPreferredSize().width + 24, 38));
        btnQuitarNuevos.revalidate();
    }

    // =====================================================================
    //  Juegos "nuevos" (se destacan en la imagen exportada)
    // =====================================================================

    /** Menu del clic derecho en una portada. */
    private void mostrarMenuPortada(Juego juego, Component origen, int x, int y) {
        boolean nuevo = controller.esNuevo(juego);
        JPopupMenu menu = menuEmergente();
        if (nuevo) {
            menu.add(itemMenu("Quitar marca de nuevo", Glifo.CRUZ, false, () -> controller.marcarNuevo(juego, false)));
        } else {
            menu.add(itemMenu("Marcar como nuevo", Glifo.ESTRELLA, false, () -> {
                controller.marcarNuevo(juego, true);
                mostrarAviso("\"" + juego.getName() + "\" saldrá destacado como nuevo en la imagen");
            }));
        }
        int total = controller.cantidadNuevos();
        if (total > 0) {
            menu.addSeparator();
            menu.add(itemMenu("Quitar todas las marcas (" + total + ")", null, false, controller::quitarNuevos));
        }
        menu.show(origen, x, y);
    }

    /** Portada tal como sale en la imagen exportada (y al arrastrarla): con sus marcas. */
    private BufferedImage imagenConMarcas(PortadaArrastrable p) {
        BufferedImage img = p.juego.isPlatinado() ? InsigniaPlatino.conInsignia(p.imagen, LADO_INSIGNIA) : p.imagen;
        if (p.juego.isRejugado()) {
            img = InsigniaRejugado.conInsignia(img, LADO_INSIGNIA);
        }
        return controller.esNuevo(p.juego) ? InsigniaNuevo.conMarca(img) : img;
    }

    /** Si cambia el archivo (o su fecha de modificacion) la clave cambia y se vuelve a leer. */
    private static String clave(Juego j) {
        String ruta = j.getRutaImagenAbsoluta();
        File archivo = ruta == null ? null : new File(ruta);
        if (archivo == null || !archivo.isFile()) {
            return "sin-imagen:" + j.getName();
        }
        return ruta + "|" + archivo.lastModified();
    }

    private void mostrarPortadas(Map<Tier, List<Juego>> juegos) {
        for (Map.Entry<Tier, List<Juego>> fila : juegos.entrySet()) {
            PanelPortadas portadas = portadasPorTier.get(fila.getKey());
            portadas.removeAll();
            for (Juego j : fila.getValue()) {
                BufferedImage img = cache.get(clave(j));
                if (img == null) {   // no deberia pasar; por las dudas, placeholder
                    img = PortadaPlaceholder.generar(j.getName(), ALTO_PORTADA * 3 / 4, ALTO_PORTADA, 0);
                }
                portadas.add(new PortadaArrastrable(j, img));
            }
        }
        filas.revalidate();
        filas.repaint();
    }

    /** Se ejecuta fuera del EDT: lee y escala la imagen completa aqui (no de forma diferida al pintar). */
    private static BufferedImage portada(Juego j) {
        BufferedImage img = leer(j.getRutaImagenAbsoluta());
        if (img == null) {
            return PortadaPlaceholder.generar(j.getName(), ALTO_PORTADA * 3 / 4, ALTO_PORTADA, 0);
        }
        int ancho = Math.max(1, img.getWidth() * ALTO_PORTADA / img.getHeight());
        return Imagenes.escalar(img, ancho, ALTO_PORTADA);
    }

    private static BufferedImage leer(String ruta) {
        if (ruta == null || !new File(ruta).isFile()) {
            return null;
        }
        try {
            return ImageIO.read(new File(ruta));
        } catch (IOException ex) {
            Logger.getLogger(PanelTierList.class.getName()).log(Level.WARNING, "No se pudo leer " + ruta, ex);
            return null;
        }
    }

    // =====================================================================
    //  Exportar imagen
    // =====================================================================

    /** Imagen de toda la tier list con las portadas que se estan mostrando. */
    private BufferedImage generarImagen() {
        Map<Tier, List<BufferedImage>> imagenes = new LinkedHashMap<>();
        for (Map.Entry<Tier, PanelPortadas> fila : portadasPorTier.entrySet()) {
            List<BufferedImage> l = new ArrayList<>();
            for (Component c : fila.getValue().getComponents()) {
                if (c instanceof PortadaArrastrable p) {
                    l.add(imagenConMarcas(p));
                }
            }
            imagenes.put(fila.getKey(), l);
        }
        return ImagenTierList.dibujar(tituloImagen(), imagenes, controller.cantidadNuevos(), FONDO_FILA,
                ANCHO_ETIQUETA, SEPARACION_ETIQUETA, ALTO_PORTADA, PanelPortadas.SEPARACION);
    }

    private String tituloImagen() {
        String nombre = controller.getNombreLista();
        return nombre == null ? "Tier list" : "Tier list - " + nombre;
    }

    private void copiarImagen() {
        try {
            ImagenTierList.copiar(generarImagen());
            mostrarAviso("Tier list copiada al portapapeles");
        } catch (IllegalStateException ex) {
            // Otra aplicacion tiene el portapapeles tomado en este momento
            JOptionPane.showMessageDialog(this, "El portapapeles esta ocupado por otra aplicacion. Intentalo de nuevo.",
                    "No se pudo copiar", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void guardarImagen() {
        SystemFileChooser fc = new SystemFileChooser();
        fc.setDialogTitle("Guardar tier list como PNG");
        fc.addChoosableFileFilter(new SystemFileChooser.FileNameExtensionFilter("Imagen PNG (*.png)", "png"));
        String nombre = controller.getNombreLista();
        fc.setSelectedFile(new File((nombre == null ? "tierlist" : nombre + "_tierlist") + ".png"));
        if (fc.showSaveDialog(this) != SystemFileChooser.APPROVE_OPTION) {
            return;
        }
        File archivo = fc.getSelectedFile();
        if (!archivo.getName().toLowerCase(Locale.ROOT).endsWith(".png")) {
            archivo = new File(archivo.getParentFile(), archivo.getName() + ".png");
            // El dialogo solo pregunta por el nombre que se escribio; con la extension agregada, preguntar aqui
            if (archivo.exists() && JOptionPane.showConfirmDialog(this,
                    "\"" + archivo.getName() + "\" ya existe. ¿Reemplazarlo?", "Guardar PNG",
                    JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) != JOptionPane.YES_OPTION) {
                return;
            }
        }
        try {
            ImageIO.write(generarImagen(), "png", archivo);
            mostrarAviso("Guardada en " + archivo.getName());
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "No se pudo guardar la imagen: " + ex.getMessage(),
                    "Guardar PNG", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void mostrarError(String titulo, Exception ex) {
        Throwable causa = ex instanceof ExecutionException && ex.getCause() != null ? ex.getCause() : ex;
        Logger.getLogger(PanelTierList.class.getName()).log(Level.SEVERE, titulo, causa);
        JOptionPane.showMessageDialog(this, causa.getMessage(), titulo, JOptionPane.ERROR_MESSAGE);
    }

    private void mostrarAviso(String texto) {
        aviso.setText(texto);
        borrarAviso.restart();
    }

    // =====================================================================
    //  Drag and drop
    // =====================================================================

    /** Una portada que se puede arrastrar a cualquier tier y posicion. */
    private class PortadaArrastrable extends JLabel {
        private final Juego juego;
        private final BufferedImage imagen;

        PortadaArrastrable(Juego juego, BufferedImage imagen) {
            super(new ImageIcon(imagen));
            this.juego = juego;
            this.imagen = imagen;
            // Antes de setToolTipText: este listener tiene que recibir mouseEntered antes que el ToolTipManager
            addMouseListener(RETRASO_TOOLTIP);
            setToolTipText(juego.getName());   // registra la portada en el ToolTipManager
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            Arrastre arrastre = new Arrastre(this);
            addMouseListener(arrastre);
            addMouseMotionListener(arrastre);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (controller.esNuevo(juego)) {
                InsigniaNuevo.dibujar((Graphics2D) g, getWidth(), getHeight());
            }
            if (juego.isPlatinado()) {
                InsigniaPlatino.dibujarEnEsquina((Graphics2D) g, getWidth(), LADO_INSIGNIA);
            }
            if (juego.isRejugado()) {
                InsigniaRejugado.dibujarEnEsquina((Graphics2D) g, LADO_INSIGNIA);
            }
        }

        @Override
        public String getToolTipText(MouseEvent e) {
            if (arrastrandoPortada) {
                return null;
            }
            return controller.esNuevo(juego) ? juego.getName() + " · Nuevo" : juego.getName();
        }

        @Override
        public JToolTip createToolTip() {
            JToolTip tip = super.createToolTip();
            tip.setFont(fuente(Font.BOLD, 15));
            tip.setForeground(TEXTO);
            tip.setBackground(PANEL);
            tip.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(BORDE),
                    new EmptyBorder(6, 12, 6, 12)));
            return tip;
        }
    }

    /**
     * Mismo retraso para todos los tooltips de portada: el hover para ver el nombre tiene que
     * ser intencional. Swing muestra al instante el siguiente tooltip si se pasa a otro
     * componente poco despues de cerrar uno (reshow); al entrar en una portada se reinicia ese
     * estado (mousePressed del ToolTipManager solo cierra el tooltip y lo reinicia) y se aplica
     * el retraso propio, que se restaura al salir para no cambiar el resto de tooltips de la app.
     */
    private static final MouseAdapter RETRASO_TOOLTIP = new MouseAdapter() {
        private int retrasoAnterior = -1;

        @Override
        public void mouseEntered(MouseEvent e) {
            ToolTipManager tooltips = ToolTipManager.sharedInstance();
            tooltips.mousePressed(e);
            if (retrasoAnterior < 0) {
                retrasoAnterior = tooltips.getInitialDelay();
            }
            tooltips.setInitialDelay(RETRASO_TOOLTIP_MS);
        }

        @Override
        public void mouseExited(MouseEvent e) {
            if (retrasoAnterior >= 0) {
                ToolTipManager.sharedInstance().setInitialDelay(retrasoAnterior);
                retrasoAnterior = -1;
            }
        }
    };

    /** Hueco punteado que marca donde caeria la portada al soltarla. No recibe eventos. */
    private static class Hueco extends JComponent {
        Hueco(Dimension tamano) {
            setPreferredSize(tamano);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(ACENTO.getRed(), ACENTO.getGreen(), ACENTO.getBlue(), 45));
            g2.fillRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 10, 10);
            g2.setColor(ACENTO);
            g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f, new float[]{6f, 5f}, 0f));
            g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 10, 10);
            g2.dispose();
        }
    }

    /** Imagen semitransparente que sigue al mouse, en la capa de arrastre de la ventana. */
    private static class ImagenFlotante extends JComponent {
        private final BufferedImage imagen;

        ImagenFlotante(BufferedImage imagen) {
            this.imagen = imagen;
            setSize(imagen.getWidth(), imagen.getHeight());
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.85f));
            g2.drawImage(imagen, 0, 0, null);
            g2.setComposite(AlphaComposite.SrcOver);
            g2.setColor(ACENTO);
            g2.setStroke(new BasicStroke(2f));
            g2.drawRect(1, 1, getWidth() - 3, getHeight() - 3);
            g2.dispose();
        }
    }

    /**
     * Maneja el arrastre de una portada. La portada original NO sale de su panel mientras
     * dura el arrastre (Swing dejaria de enviarle los eventos del mouse): se marca fuera del
     * flujo y en su lugar se mueve un Hueco entre las filas.
     */
    private class Arrastre extends MouseAdapter {
        private final PortadaArrastrable portada;
        private Point inicio;           // donde se presiono, en coordenadas de la portada
        private boolean arrastrando;
        private Hueco hueco;
        private ImagenFlotante flotante;
        private JLayeredPane capa;
        private Tier tierHueco;
        private int indiceHueco = -1;

        Arrastre(PortadaArrastrable portada) {
            this.portada = portada;
        }

        @Override
        public void mousePressed(MouseEvent e) {
            if (SwingUtilities.isLeftMouseButton(e)) {
                inicio = e.getPoint();
            } else if (SwingUtilities.isRightMouseButton(e) && !arrastrando) {
                ocultarTooltip(portada);
                mostrarMenuPortada(portada.juego, portada, e.getX(), e.getY());
            }
        }

        @Override
        public void mouseDragged(MouseEvent e) {
            if (inicio == null) {
                return;
            }
            if (!arrastrando) {
                if (inicio.distance(e.getPoint()) < UMBRAL_ARRASTRE) {
                    return;
                }
                empezar();
            }
            Point enFilas = SwingUtilities.convertPoint(portada, e.getPoint(), filas);
            moverFlotante(e);
            autoscroll(enFilas);
            enFilas = SwingUtilities.convertPoint(portada, e.getPoint(), filas);   // tras el autoscroll
            ubicarHueco(enFilas);
        }

        @Override
        public void mouseReleased(MouseEvent e) {
            if (!arrastrando) {
                inicio = null;
                return;
            }
            Tier tier = tierHueco;
            int indice = indiceHueco;
            terminar();
            Juego juego = portada.juego;
            // Fuera del dispatch del evento: mover reconstruye las filas (con la cache, sin spinner)
            SwingUtilities.invokeLater(() -> {
                try {
                    controller.moverJuego(juego, tier, indice);
                } catch (IOException ex) {
                    // El movimiento ya se ve en pantalla; se reintentara guardar al cerrar
                    mostrarError("No se pudo guardar el movimiento", ex);
                }
            });
        }

        private void empezar() {
            arrastrando = true;
            arrastrandoPortada = true;
            ocultarTooltip(portada);
            hueco = new Hueco(portada.getPreferredSize());
            Container padre = portada.getParent();
            padre.add(hueco, indiceEnPadre(portada));
            portada.putClientProperty(PanelPortadas.FUERA_DEL_FLUJO, true);
            tierHueco = tierDe(padre);
            indiceHueco = indiceDeHueco();
            padre.revalidate();
            padre.repaint();

            capa = SwingUtilities.getRootPane(PanelTierList.this).getLayeredPane();
            flotante = new ImagenFlotante(imagenConMarcas(portada));
            capa.add(flotante, JLayeredPane.DRAG_LAYER);
            portada.setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR));
        }

        private void terminar() {
            arrastrando = false;
            arrastrandoPortada = false;
            inicio = null;
            capa.remove(flotante);
            capa.repaint(flotante.getBounds());
            flotante = null;
            Container padreHueco = hueco.getParent();
            padreHueco.remove(hueco);
            portada.putClientProperty(PanelPortadas.FUERA_DEL_FLUJO, null);
            portada.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            filas.revalidate();
            filas.repaint();
        }

        /** Si el tooltip ya estaba visible al empezar a arrastrar, se cierra. */
        private void ocultarTooltip(JComponent c) {
            ToolTipManager.sharedInstance().mouseExited(
                    new MouseEvent(c, MouseEvent.MOUSE_EXITED, System.currentTimeMillis(), 0, 0, 0, 0, false));
        }

        private void moverFlotante(MouseEvent e) {
            Point p = SwingUtilities.convertPoint(portada, e.getPoint(), capa);
            flotante.setLocation(p.x - inicio.x, p.y - inicio.y);
            capa.repaint();
        }

        /** Cerca del borde superior/inferior del scroll, lo desplaza en esa direccion. */
        private void autoscroll(Point enFilas) {
            JViewport vp = scroll.getViewport();
            Rectangle visible = vp.getViewRect();
            int dy = 0;
            if (enFilas.y < visible.y + ZONA_AUTOSCROLL) {
                dy = -Math.max(4, (visible.y + ZONA_AUTOSCROLL - enFilas.y) / 2);
            } else if (enFilas.y > visible.y + visible.height - ZONA_AUTOSCROLL) {
                dy = Math.max(4, (enFilas.y - (visible.y + visible.height - ZONA_AUTOSCROLL)) / 2);
            }
            if (dy != 0) {
                int max = Math.max(0, filas.getHeight() - visible.height);
                int y = Math.max(0, Math.min(max, visible.y + dy));
                vp.setViewPosition(new Point(visible.x, y));
            }
        }

        /** Calcula tier e indice bajo el mouse y, si cambiaron, mueve el hueco ahi. */
        private void ubicarHueco(Point enFilas) {
            Tier tier = tierEn(enFilas);
            PanelPortadas destino = portadasPorTier.get(tier);
            Point enDestino = SwingUtilities.convertPoint(filas, enFilas, destino);
            int indice = indiceEn(destino, enDestino);
            if (tier == tierHueco && indice == indiceHueco) {
                return;
            }
            Container anterior = hueco.getParent();
            anterior.remove(hueco);
            destino.add(hueco, indiceDeComponente(destino, indice));
            tierHueco = tier;
            indiceHueco = indice;
            anterior.revalidate();
            anterior.repaint();
            filas.revalidate();
            filas.repaint();
        }

        /** Tier de la fila bajo el punto; por encima de la primera o debajo de la ultima, esas. */
        private Tier tierEn(Point enFilas) {
            Tier ultimo = null;
            for (Map.Entry<Tier, JPanel> e : filaPorTier.entrySet()) {
                ultimo = e.getKey();
                if (enFilas.y < e.getValue().getY() + e.getValue().getHeight()) {
                    return ultimo;
                }
            }
            return ultimo;
        }

        /**
         * Posicion (entre las demas portadas, sin contar la arrastrada) donde caeria el punto:
         * antes de la primera portada que esta en una linea posterior, o en su misma linea
         * con el centro a la derecha del punto.
         */
        private int indiceEn(PanelPortadas panel, Point p) {
            int indice = 0;
            for (Component c : panel.getComponents()) {
                if (!esOtraPortada(c)) {
                    continue;
                }
                Rectangle r = c.getBounds();
                boolean lineaPosterior = p.y < r.y - PanelPortadas.SEPARACION;
                boolean mismaLinea = p.y <= r.y + r.height + PanelPortadas.SEPARACION;
                if (lineaPosterior || (mismaLinea && p.x < r.x + r.width / 2)) {
                    return indice;
                }
                indice++;
            }
            return indice;
        }

        /** Indice de hijo del panel en el que insertar el hueco para quedar en la posicion 'indice'. */
        private int indiceDeComponente(PanelPortadas panel, int indice) {
            int vistas = 0;
            Component[] hijos = panel.getComponents();
            for (int i = 0; i < hijos.length; i++) {
                if (esOtraPortada(hijos[i])) {
                    if (vistas == indice) {
                        return i;
                    }
                    vistas++;
                }
            }
            return hijos.length;
        }

        /** Posicion actual del hueco entre las otras portadas de su panel. */
        private int indiceDeHueco() {
            int indice = 0;
            for (Component c : hueco.getParent().getComponents()) {
                if (c == hueco) {
                    return indice;
                }
                if (esOtraPortada(c)) {
                    indice++;
                }
            }
            return indice;
        }

        private boolean esOtraPortada(Component c) {
            return c instanceof PortadaArrastrable && c != portada;
        }

        private int indiceEnPadre(Component c) {
            Component[] hijos = c.getParent().getComponents();
            for (int i = 0; i < hijos.length; i++) {
                if (hijos[i] == c) {
                    return i;
                }
            }
            return hijos.length;
        }

        private Tier tierDe(Container panel) {
            for (Map.Entry<Tier, PanelPortadas> e : portadasPorTier.entrySet()) {
                if (e.getValue() == panel) {
                    return e.getKey();
                }
            }
            throw new IllegalStateException("La portada no esta en ninguna fila");
        }
    }

    /** Contenedor de las filas que ocupa el ancho del scroll (las portadas hacen saltos de linea). */
    private static class FilasPanel extends JPanel implements Scrollable {
        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visible, int orientacion, int direccion) {
            return 24;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visible, int orientacion, int direccion) {
            return visible.height;
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }
}
