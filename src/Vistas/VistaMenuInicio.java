package Vistas;

import Controladores.ListaController;
import Controladores.VistaLista;
import Modelo.Juego;
import com.formdev.flatlaf.util.SystemFileChooser;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;

import static Vistas.Imagenes.*;
import static Vistas.Tema.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/**
 * Vista principal (Biblioteca), construida en codigo (sin .form).
 * Usar con FlatLaf: FlatDarkLaf.setup() antes de crear la ventana.
 */
public class VistaMenuInicio extends JFrame implements VistaLista {

    // ---------- Estado ----------
    private ListaController controller;
    private final DefaultListModel<Juego> dm = new DefaultListModel<>();
    private final ArrayList<Juego> todos = new ArrayList<>();
    private final Map<String, BufferedImage> imagenes = new HashMap<>();
    private final Map<String, ImageIcon> miniaturas = new HashMap<>();

    // ---------- Componentes ----------
    private JList<Juego> listaJuegos;
    private JTextField txtBuscar;
    private PortadaPanel portada;
    private JLabel txtNombre;
    private JLabel txtFechaFin;
    private JLabel txtRank;
    private PildoraLabel pildoraTier;
    private BotonRedondo btnRegistrarJuego;
    private BotonRedondo btnEditarJuego;
    private BotonRedondo btnEliminarJuego;
    private BotonRedondo btnListas;
    private BotonPestana pestanaBiblioteca;
    private BotonPestana pestanaTierList;
    private PanelTierList panelTierList;
    private final CardLayout pestanas = new CardLayout();
    private final JPanel contenido = new JPanel(pestanas);

    private static final String PESTANA_BIBLIOTECA = "biblioteca";
    private static final String PESTANA_TIER_LIST = "tierlist";

    public VistaMenuInicio() throws IOException {
        // Ruta en minusculas como el archivo: dentro del .jar los recursos distinguen mayusculas
        java.net.URL icono = getClass().getResource("/images/icon.png");
        if (icono != null) {
            setIconImage(new ImageIcon(icono).getImage());
        }
        construirUI();
        controller = new ListaController(this);
        actualizarTituloYBoton();
    }

    // =====================================================================
    //  Construccion de la interfaz
    // =====================================================================
    private void construirUI() throws IOException {
        // Se cierra desde formWindowClosing, que primero intenta guardar
        setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        getRootPane().putClientProperty("JRootPane.titleBarHeight", 44);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                formWindowClosing();
            }

            @Override
            public void windowOpened(WindowEvent e) {
                asegurarListaAbierta();
            }
        });

        getContentPane().setBackground(FONDO);
        getContentPane().setLayout(new BorderLayout());
        getContentPane().add(crearBarraPestanas(), BorderLayout.NORTH);

        // GridLayout reparte el ancho 50/50 sin importar el tamano preferido de cada tarjeta
        JPanel cuerpo = new JPanel(new GridLayout(1, 2, 12, 0));
        cuerpo.setOpaque(false);
        cuerpo.setBorder(new EmptyBorder(14, 14, 14, 14));
        cuerpo.add(crearTarjetaLista());
        cuerpo.add(crearTarjetaDetalle());

        // Tier List: otra pestana de la misma ventana (antes era una ventana aparte)
        panelTierList = new PanelTierList();
        JPanel tierList = new JPanel(new BorderLayout());
        tierList.setOpaque(false);
        tierList.setBorder(new EmptyBorder(14, 14, 14, 14));
        // Tarjeta como las de la Biblioteca: enmarca los colores de los tiers con la paleta de la app
        TarjetaPanel tarjetaTier = new TarjetaPanel(PANEL, BORDE);
        tarjetaTier.setLayout(new BorderLayout());
        tarjetaTier.setBorder(new EmptyBorder(14, 14, 14, 10));
        tarjetaTier.add(panelTierList, BorderLayout.CENTER);
        tierList.add(tarjetaTier, BorderLayout.CENTER);

        contenido.setOpaque(false);
        contenido.add(cuerpo, PESTANA_BIBLIOTECA);
        contenido.add(tierList, PESTANA_TIER_LIST);
        getContentPane().add(contenido, BorderLayout.CENTER);

        setMinimumSize(new Dimension(900, 600));
        setSize(1100, 700);
        setLocationRelativeTo(null);
        mostrarDetalle(null);
    }

    private JPanel crearBarraPestanas() {
        JPanel barra = new JPanel(new BorderLayout());
        barra.setBackground(PANEL);
        barra.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, BORDE),
                new EmptyBorder(0, 14, 0, 14)));

        JPanel pestanas = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        pestanas.setOpaque(false);
        pestanaBiblioteca = new BotonPestana("Biblioteca", Glifo.BIBLIOTECA, true);
        pestanaTierList = new BotonPestana("Tier List", Glifo.COPA, false);
        pestanaBiblioteca.addActionListener(e -> mostrarPestana(PESTANA_BIBLIOTECA));
        pestanaTierList.addActionListener(e -> mostrarPestana(PESTANA_TIER_LIST));
        pestanas.add(pestanaBiblioteca);
        pestanas.add(pestanaTierList);
        barra.add(pestanas, BorderLayout.WEST);

        btnListas = new BotonRedondo("Lista: -", Glifo.BIBLIOTECA,
                PANEL_SECUNDARIO, HOVER_SECUNDARIO, BORDE);
        btnListas.setFont(new Font(FUENTE, Font.PLAIN, 16));
        btnListas.setPreferredSize(new Dimension(200, 38));
        btnListas.addActionListener(e -> mostrarMenuListas());

        BotonRedondo importar = new BotonRedondo("Importar lista", Glifo.IMPORTAR,
                PANEL_SECUNDARIO, HOVER_SECUNDARIO, BORDE);
        importar.setFont(new Font(FUENTE, Font.PLAIN, 16));
        importar.setPreferredSize(new Dimension(180, 38));
        importar.addActionListener(e -> importarLista());

        JPanel derecha = new JPanel(new GridBagLayout());   // centra los botones verticalmente
        derecha.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(0, 0, 0, 10);
        derecha.add(btnListas, c);
        c.insets = new Insets(0, 0, 0, 0);
        derecha.add(importar, c);
        barra.add(derecha, BorderLayout.EAST);
        return barra;
    }

    private JPanel crearTarjetaLista() {
        TarjetaPanel tarjeta = new TarjetaPanel(PANEL, BORDE);
        tarjeta.setLayout(new BorderLayout(0, 10));
        tarjeta.setBorder(new EmptyBorder(16, 16, 12, 12));

        txtBuscar = new JTextField();
        txtBuscar.setFont(new Font(FUENTE, Font.PLAIN, 18));
        txtBuscar.setBackground(FONDO);
        txtBuscar.setForeground(TEXTO);
        txtBuscar.setCaretColor(TEXTO);
        txtBuscar.setPreferredSize(new Dimension(100, 48));
        // Propiedades de FlatLaf (se ignoran si no esta instalado)
        txtBuscar.putClientProperty("JTextField.placeholderText", "Buscar juegos...");
        estilizarCampo(txtBuscar, new GlyphIcon(Glifo.LUPA, 20, TEXTO_SECUNDARIO));
        txtBuscar.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { aplicarFiltro(); }
            @Override public void removeUpdate(DocumentEvent e) { aplicarFiltro(); }
            @Override public void changedUpdate(DocumentEvent e) { aplicarFiltro(); }
        });

        JPanel buscadorWrap = new JPanel(new BorderLayout());
        buscadorWrap.setOpaque(false);
        buscadorWrap.setBorder(new EmptyBorder(0, 0, 0, 4));
        buscadorWrap.add(txtBuscar, BorderLayout.CENTER);
        tarjeta.add(buscadorWrap, BorderLayout.NORTH);

        listaJuegos = new JList<>(dm);
        listaJuegos.setCellRenderer(new CeldaJuego());
        listaJuegos.setFixedCellHeight(120);
        listaJuegos.setBackground(PANEL);
        listaJuegos.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        listaJuegos.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                mostrarDetalle(listaJuegos.getSelectedValue());
            }
        });

        JScrollPane scroll = new JScrollPane(listaJuegos);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(PANEL);
        scroll.getVerticalScrollBar().setUnitIncrement(24);
        tarjeta.add(scroll, BorderLayout.CENTER);
        return tarjeta;
    }

    private JPanel crearTarjetaDetalle() {
        TarjetaPanel tarjeta = new TarjetaPanel(PANEL, BORDE);
        tarjeta.setLayout(new BorderLayout(0, 14));
        tarjeta.setBorder(new EmptyBorder(16, 16, 16, 16));

        portada = new PortadaPanel();
        tarjeta.add(portada, BorderLayout.CENTER);

        JPanel sur = new JPanel();
        sur.setOpaque(false);
        sur.setLayout(new javax.swing.BoxLayout(sur, javax.swing.BoxLayout.Y_AXIS));

        // ----- Informacion -----
        JPanel info = new JPanel(new GridBagLayout());
        info.setOpaque(false);
        info.setAlignmentX(Component.LEFT_ALIGNMENT);

        txtNombre = new JLabel("-");
        txtNombre.setFont(new Font(FUENTE, Font.BOLD, 26));
        txtNombre.setForeground(TEXTO);

        txtFechaFin = new JLabel("-");
        txtFechaFin.setFont(new Font(FUENTE, Font.PLAIN, 22));
        txtFechaFin.setForeground(TEXTO);

        pildoraTier = new PildoraLabel("-");

        txtRank = new JLabel("-");
        txtRank.setFont(new Font(FUENTE, Font.BOLD, 46));
        txtRank.setForeground(ACENTO);

        agregarFila(info, 0, "Nombre:", txtNombre);
        agregarFila(info, 1, "Finalizado en:", txtFechaFin);
        agregarFila(info, 2, "Tier:", pildoraTier);
        agregarFila(info, 3, "Ranking:", txtRank);
        sur.add(info);
        sur.add(javax.swing.Box.createVerticalStrut(10));

        // ----- Separador -----
        JPanel linea = new JPanel();
        linea.setBackground(BORDE);
        linea.setPreferredSize(new Dimension(10, 1));
        linea.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        linea.setAlignmentX(Component.LEFT_ALIGNMENT);
        sur.add(linea);
        sur.add(javax.swing.Box.createVerticalStrut(14));

        // ----- Botones -----
        btnRegistrarJuego = new BotonRedondo("Registrar nuevo juego", Glifo.MAS, ACENTO, ACENTO.brighter(), null);
        btnRegistrarJuego.addActionListener(e -> new VistaRegistrarJuego(this, true, controller).setVisible(true));
        btnRegistrarJuego.setAlignmentX(Component.LEFT_ALIGNMENT);
        btnRegistrarJuego.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        sur.add(btnRegistrarJuego);
        sur.add(javax.swing.Box.createVerticalStrut(12));

        btnEditarJuego = new BotonRedondo("Editar juego", Glifo.LAPIZ, PANEL_SECUNDARIO, HOVER_SECUNDARIO, BORDE);
        btnEditarJuego.addActionListener(e -> editarSeleccionado());
        btnEliminarJuego = new BotonRedondo("Eliminar juego", Glifo.BASURA, ROJO_OSCURO, HOVER_ROJO, ROJO);
        btnEliminarJuego.addActionListener(e -> eliminarSeleccionado());

        JPanel fila = new JPanel(new GridLayout(1, 2, 12, 0));
        fila.setOpaque(false);
        fila.setAlignmentX(Component.LEFT_ALIGNMENT);
        fila.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        fila.add(btnEditarJuego);
        fila.add(btnEliminarJuego);
        sur.add(fila);

        tarjeta.add(sur, BorderLayout.SOUTH);
        return tarjeta;
    }

    private void agregarFila(JPanel panel, int fila, String titulo, JComponent valor) {
        JLabel lbl = new JLabel(titulo);
        lbl.setFont(new Font(FUENTE, Font.BOLD, 20));
        lbl.setForeground(TEXTO_SECUNDARIO);
        lbl.setPreferredSize(new Dimension(170, 36));

        GridBagConstraints c = new GridBagConstraints();
        c.gridy = fila;
        c.insets = new Insets(4, 4, 4, 0);
        c.anchor = GridBagConstraints.WEST;

        c.gridx = 0;
        panel.add(lbl, c);

        c.gridx = 1;
        c.weightx = 1;
        panel.add(valor, c);
    }

    // =====================================================================
    //  Acciones
    // =====================================================================
    private void mostrarPestana(String pestana) {
        boolean esTierList = PESTANA_TIER_LIST.equals(pestana);
        pestanaBiblioteca.setActiva(!esTierList);
        pestanaTierList.setActiva(esTierList);
        pestanas.show(contenido, pestana);
        if (esTierList) {
            panelTierList.alMostrar();
        }
    }

    private void actualizarTituloYBoton() {
        String nombre = controller.getNombreListaActual();
        setTitle(nombre == null ? "Lista de videojuegos" : "Lista de videojuegos - " + nombre);
        btnListas.setText("Lista: " + (nombre == null ? "-" : nombre) + "  ▼");
    }

    private void mostrarMenuListas() {
        JPopupMenu menu = new JPopupMenu();
        menu.setBackground(PANEL_SECUNDARIO);
        menu.setBorder(BorderFactory.createMatteBorder(1,0,0,0,BORDE));
        try {
            String actual = controller.getNombreListaActual();
            for (String nombre : controller.listarListas()) {
                JCheckBoxMenuItem item = new JCheckBoxMenuItem(nombre, nombre.equals(actual));
                item.setFont(new Font(FUENTE, Font.PLAIN, 16));
                item.putClientProperty("FlatLaf.style", ESTILO_ITEM_MENU);
                item.addActionListener(e -> cambiarALista(nombre));
                menu.add(item);
            }
        } catch (IOException ex) {
            mostrarError("No se pudieron leer las listas", ex.getMessage());
        }
        JMenuItem nueva = new JMenuItem("Nueva lista...");
        nueva.setFont(new Font(FUENTE, Font.PLAIN, 16));
        nueva.addActionListener(e -> nuevaLista());
        nueva.putClientProperty("FlatLaf.style", ESTILO_ITEM_MENU);
        menu.add(nueva);
        menu.show(btnListas, 0, btnListas.getHeight());
    }

    private void cambiarALista(String nombre) {
        if (nombre.equals(controller.getNombreListaActual())) {
            return;
        }
        try {
            controller.abrirLista(nombre);
            txtBuscar.setText("");
            actualizarTituloYBoton();
        } catch (IOException | IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "No se pudo abrir la lista", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void nuevaLista() {
        String nombre = JOptionPane.showInputDialog(this,
                "Nombre de la lista (por ejemplo 2024):", "Nueva lista", JOptionPane.PLAIN_MESSAGE);
        if (nombre == null) {
            return;
        }
        try {
            controller.crearLista(nombre);
            txtBuscar.setText("");
            actualizarTituloYBoton();
        } catch (IOException | IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "No se pudo crear la lista", JOptionPane.ERROR_MESSAGE);
        }
    }

    /** Primera ejecucion: sin ninguna lista no se puede usar la app, asi que se pide una. */
    private void asegurarListaAbierta() {
        if (controller.hayListaAbierta()) {
            return;
        }
        boolean hayVieja = controller.hayListaVieja();
        String mensaje = hayVieja
                ? "Se encontro tu lista anterior (lista.json).\nPonle un nombre para migrarla (por ejemplo 2024):"
                : "Crea tu primera lista. Ponle un nombre (por ejemplo 2024):";
        while (true) {
            String nombre = JOptionPane.showInputDialog(this, mensaje, "Primera lista", JOptionPane.PLAIN_MESSAGE);
            if (nombre == null) {
                System.exit(0);
            }
            try {
                if (hayVieja) {
                    controller.adoptarListaVieja(nombre);
                } else {
                    controller.crearLista(nombre);
                }
                break;
            } catch (IOException | IllegalArgumentException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
        actualizarTituloYBoton();
    }

    private void importarLista() {
        SystemFileChooser fc = new SystemFileChooser();

        fc.setDialogTitle("Selecciona el lista.json a importar");
        fc.addChoosableFileFilter(
                new SystemFileChooser.FileNameExtensionFilter( "Lista (*.json)", "json") );
        if( fc.showOpenDialog( this ) != SystemFileChooser.APPROVE_OPTION ) {
            return;
        }
        File archivo = fc.getSelectedFile();
        String nombre = controller.nombreDeArchivoImportado(archivo);
        String mensaje = "Esta lista no tiene nombre. Ponle uno (por ejemplo 2024):";
        try {
            if (nombre != null && controller.existeLista(nombre)) {
                mensaje = "Ya existe una lista llamada \"" + nombre + "\". Elige otro nombre:";
                nombre = null;
            }
        } catch (IllegalArgumentException ex) {
            nombre = null;   // el nombre del archivo no sirve como nombre de lista: se pide uno
        }
        while (true) {
            if (nombre == null) {
                nombre = JOptionPane.showInputDialog(this, mensaje, "Importar lista", JOptionPane.PLAIN_MESSAGE);
                if (nombre == null) {
                    return;   // cancelado
                }
            }
            try {
                String resumen = controller.importarLista(archivo, nombre);
                txtBuscar.setText("");
                actualizarTituloYBoton();
                JOptionPane.showMessageDialog(this, "Lista \"" + nombre.trim() + "\" creada.\n" + resumen,
                        "Importacion terminada", JOptionPane.INFORMATION_MESSAGE);
                return;
            } catch (IllegalArgumentException ex) {
                // Nombre invalido o repetido: se vuelve a pedir
                mensaje = ex.getMessage() + "\nElige otro nombre:";
                nombre = null;
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this, "No se pudo importar: " + ex.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
        }
    }

    private void editarSeleccionado() {
        Juego juego = listaJuegos.getSelectedValue();
        if (juego == null) {
            return;
        }
        new VistaEditarJuego(this, true, controller, juego).setVisible(true);
    }

    private void eliminarSeleccionado() {
        Juego juego = listaJuegos.getSelectedValue();
        if (juego == null) {
            return;
        }
        JOptionPane opcion = new JOptionPane(
                "¿Estás seguro de que deseas eliminar \""
                        + juego.getName() + "\"?\nEsta acción no se puede deshacer.",
                JOptionPane.WARNING_MESSAGE,
                JOptionPane.YES_NO_OPTION,
                null,
                new String[]{"Sí", "No"},
                "No"
        );
        opcion.setBackground(PANEL);
        opcion.setForeground(TEXTO);
        JDialog dialogo = opcion.createDialog(this, "Confirmar eliminación");
        dialogo.getContentPane().setBackground(PANEL);
        dialogo.setVisible(true);
        Object respuesta = opcion.getValue();
        if ("Sí".equals(respuesta)) {
            controller.eliminarJuego(juego);
        }
        dialogo.dispose();
    }

    /** Guarda antes de salir; si falla, el usuario decide si cierra igual (perdiendo cambios) o no. */
    private void formWindowClosing() {
        try {
            controller.guardarDatosLista();
        } catch (IOException ex) {
            int opcion = JOptionPane.showOptionDialog(this,
                    "No se pudo guardar la lista: " + ex.getMessage()
                            + "\nSi cierras ahora se perderan los cambios sin guardar.",
                    "Error al guardar", JOptionPane.YES_NO_OPTION, JOptionPane.ERROR_MESSAGE, null,
                    new String[]{"Cerrar sin guardar", "Volver"}, "Volver");
            if (opcion != 0) {
                return;
            }
        }
        dispose();
        System.exit(0);
    }

    // =====================================================================
    //  Datos / VistaLista
    // =====================================================================
    @Override
    public void mostrarError(String titulo, String mensaje) {
        JOptionPane.showMessageDialog(this, mensaje, titulo, JOptionPane.ERROR_MESSAGE);
    }

    @Override
    public void actualizarLista(ArrayList<Juego> juegos) {
        todos.clear();
        todos.addAll(juegos);
        aplicarFiltro();
        // La tier list solo se reconstruye si esta a la vista; si no, al volver a ella
        panelTierList.marcarDesactualizada();
        if (pestanaTierList.isActiva()) {
            panelTierList.alMostrar();
        }
    }

    private void aplicarFiltro() {
        Juego seleccionado = listaJuegos.getSelectedValue();
        String filtro = txtBuscar.getText().trim().toLowerCase();

        dm.clear();
        for (Juego j : todos) {
            if (filtro.isEmpty() || j.getName().toLowerCase().contains(filtro)) {
                dm.addElement(j);
            }
        }
        int idx = seleccionado != null ? dm.indexOf(seleccionado) : -1;
        if (idx >= 0) {
            listaJuegos.setSelectedIndex(idx);
            listaJuegos.ensureIndexIsVisible(idx);
        }
    }

    private void mostrarDetalle(Juego j) {
        if (j == null) {
            txtNombre.setText("-");
            txtFechaFin.setText("-");
            pildoraTier.setText("-");
            txtRank.setText("-");
            portada.setImagen(null);
            return;
        }
        txtNombre.setText(j.getName());
        txtFechaFin.setText(j.getEndDate() != null
                ? new SimpleDateFormat("dd/MM/yyyy").format(j.getEndDate()) : "-");
        pildoraTier.setText(j.getTier().getNombre());
        pildoraTier.revalidate();
        txtRank.setText(String.valueOf(controller.getGameRank(j)));
        BufferedImage img = cargarImagen(j.getRutaImagenAbsoluta());
        portada.setImagen(img != null ? img : PortadaPlaceholder.generar(j.getName(), 240, 320, 0));
    }

    // =====================================================================
    //  Imagenes (ImageIO; WebP via el plugin TwelveMonkeys en lib/CopyLibs)
    // =====================================================================
    private BufferedImage cargarImagen(String ruta) {
        if (ruta == null) {
            return null;
        }
        if (imagenes.containsKey(ruta)) {
            return imagenes.get(ruta);
        }
        BufferedImage img = null;
        try {
            img = ImageIO.read(new File(ruta));
        } catch (IOException ex) {
            Logger.getLogger(VistaMenuInicio.class.getName()).log(Level.WARNING, "No se pudo leer " + ruta, ex);
        }
        imagenes.put(ruta, img);
        return img;
    }

    private ImageIcon miniatura(Juego j) {
        String ruta = j.getRutaImagenAbsoluta();
        // Sin imagen la clave es el nombre: cada juego tiene su propio placeholder
        String clave = ruta != null ? ruta : "sin-imagen:" + j.getName();
        ImageIcon icono = miniaturas.get(clave);
        if (icono == null) {
            BufferedImage img = cargarImagen(ruta);
            BufferedImage thumb = img != null
                    ? recortarRelleno(img, 84, 108, 14)
                    : PortadaPlaceholder.generar(j.getName(), 84, 108, 14);
            icono = new ImageIcon(thumb);
            miniaturas.put(clave, icono);
        }
        return icono;
    }

    /** Fila de la lista: miniatura + nombre. */
    private class CeldaJuego extends JPanel implements ListCellRenderer<Juego> {
        private final JLabel imagen = new JLabel();
        private final JLabel nombre = new JLabel();
        private boolean seleccionada;

        CeldaJuego() {
            setLayout(new BorderLayout(18, 0));
            setOpaque(false);
            setBorder(new EmptyBorder(6, 14, 6, 12));
            imagen.setPreferredSize(new Dimension(84, 108));
            nombre.setFont(new Font(FUENTE, Font.PLAIN, 21));
            nombre.setForeground(TEXTO);
            add(imagen, BorderLayout.WEST);
            add(nombre, BorderLayout.CENTER);
        }

        @Override
        public Component getListCellRendererComponent(JList<? extends Juego> list, Juego value,
                                                      int index, boolean isSelected, boolean cellHasFocus) {
            nombre.setText(value.getName());
            imagen.setIcon(miniatura(value));
            seleccionada = isSelected;
            return this;
        }

        @Override
        protected void paintComponent(Graphics g) {
            if (seleccionada) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(SELECCION);
                g2.fillRoundRect(2, 2, getWidth() - 8, getHeight() - 4, 14, 14);
                g2.setColor(ACENTO);
                g2.fillRoundRect(2, 2, 5, getHeight() - 4, 5, 5);
                g2.dispose();
            }
            super.paintComponent(g);
        }
    }

}
