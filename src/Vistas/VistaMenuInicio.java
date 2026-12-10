package Vistas;

import Controladores.ActualizacionController;
import Controladores.ListaController;
import Controladores.VistaAvisoActualizacion;
import Controladores.VistaLista;
import Modelo.Juego;
import Modelo.Tier;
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
import java.util.List;
import java.util.Locale;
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
public class VistaMenuInicio extends JFrame implements VistaLista, VistaAvisoActualizacion {

    // ---------- Estado ----------
    private ListaController controller;
    private ActualizacionController actualizaciones;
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
    private JLabel txtPlatinado;
    private JLabel txtRejugado;
    private JLabel txtHoras;
    private JLabel txtRank;
    private PildoraLabel pildoraTier;
    private BotonRedondo btnRegistrarJuego;
    private BotonRedondo btnEditarJuego;
    private BotonRedondo btnEliminarJuego;
    private BotonRedondo btnListas;
    private BotonRedondo btnEliminarLista;
    private BotonRedondo btnActualizar;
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
        // Arrastrar un .json a la ventana ofrece importarlo como lista
        SoltarArchivos.instalar(getRootPane(), "Suelta el archivo para importar la lista", this::alSoltarArchivos);
        controller = new ListaController(this);
        actualizaciones = new ActualizacionController(this);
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
                // Despues de la primera ejecucion: el aviso de actualizacion nunca tapa ese dialogo
                actualizaciones.alArrancar();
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

        // Discreto a proposito: solo icono, gris, al final de la barra
        btnEliminarLista = new BotonRedondo("", Glifo.BASURA, PANEL_SECUNDARIO, HOVER_SECUNDARIO, BORDE);
        btnEliminarLista.setIcon(new GlyphIcon(Glifo.BASURA, 16, null));
        btnEliminarLista.setForeground(TEXTO_SECUNDARIO);
        btnEliminarLista.setPreferredSize(new Dimension(38, 38));
        btnEliminarLista.setToolTipText("Eliminar la lista actual");
        btnEliminarLista.addActionListener(e -> eliminarListaActual());

        BotonRedondo importar = new BotonRedondo("Importar lista", Glifo.IMPORTAR,
                PANEL_SECUNDARIO, HOVER_SECUNDARIO, BORDE);
        importar.setFont(new Font(FUENTE, Font.PLAIN, 16));
        importar.setPreferredSize(new Dimension(180, 38));
        importar.addActionListener(e -> importarLista());

        // Igual de discreto que "Eliminar lista"; con un punto ACENTO si hay una version nueva
        btnActualizar = new BotonRedondo("", Glifo.ACTUALIZAR, PANEL_SECUNDARIO, HOVER_SECUNDARIO, BORDE);
        btnActualizar.setIcon(new IconoConAviso(new GlyphIcon(Glifo.ACTUALIZAR, 16, null), false));
        btnActualizar.setForeground(TEXTO_SECUNDARIO);
        btnActualizar.setPreferredSize(new Dimension(38, 38));
        btnActualizar.setToolTipText("Buscar actualizaciones");
        btnActualizar.addActionListener(e -> abrirActualizaciones());

        JPanel derecha = new JPanel(new GridBagLayout());   // centra los botones verticalmente
        derecha.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(0, 0, 0, 10);
        derecha.add(btnListas, c);
        c.insets = new Insets(0, 0, 0, 6);
        derecha.add(importar, c);
        derecha.add(btnEliminarLista, c);
        c.insets = new Insets(0, 0, 0, 0);
        derecha.add(btnActualizar, c);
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

    /** Parte del alto de la ficha para la portada (el resto, datos y botones). */
    private static final double PROPORCION_PORTADA = 0.58;

    private JPanel crearTarjetaDetalle() {
        TarjetaPanel tarjeta = new TarjetaPanel(PANEL, BORDE);
        tarjeta.setBorder(new EmptyBorder(16, 16, 16, 16));

        portada = new PortadaPanel();

        // ----- Informacion: los datos cortos de a pares, para que la portada conserve su espacio -----
        JPanel info = new JPanel(new GridBagLayout());
        info.setOpaque(false);

        txtNombre = new JLabel("-");
        txtNombre.setFont(new Font(FUENTE, Font.BOLD, 22));
        txtNombre.setForeground(TEXTO);
        // Ancho minimo: un nombre largo se corta con "..." (el completo va en el tooltip)
        txtNombre.setPreferredSize(new Dimension(10, txtNombre.getPreferredSize().height));

        txtFechaFin = valorFicha();
        txtHoras = valorFicha();
        txtPlatinado = valorFicha();
        txtPlatinado.setIconTextGap(8);
        txtRejugado = valorFicha();
        txtRejugado.setIconTextGap(8);

        pildoraTier = new PildoraLabel("-");

        txtRank = new JLabel("-");
        txtRank.setFont(new Font(FUENTE, Font.BOLD, 28));
        txtRank.setForeground(ACENTO);

        agregarDato(info, 0, 0, "Nombre:", txtNombre, 3);
        agregarDato(info, 1, 0, "Finalizado:", txtFechaFin, 1);
        agregarDato(info, 1, 2, "Horas:", txtHoras, 1);
        agregarDato(info, 2, 0, "Platinado:", txtPlatinado, 1);
        agregarDato(info, 2, 2, "Rejugado:", txtRejugado, 1);
        // Tier y ranking comparten la fila entera: el nombre del tier lo elige el usuario y puede ser largo
        JPanel tierYRanking = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        tierYRanking.setOpaque(false);
        tierYRanking.add(pildoraTier);
        tierYRanking.add(Box.createHorizontalStrut(20));
        tierYRanking.add(etiquetaDato("Ranking:"));
        tierYRanking.add(Box.createHorizontalStrut(8));
        tierYRanking.add(txtRank);
        agregarDato(info, 3, 0, "Tier:", tierYRanking, 3);

        // ----- Separador y botones (en una fila) -----
        JPanel acciones = new JPanel(new BorderLayout(0, 14));
        acciones.setOpaque(false);
        JPanel linea = new JPanel();
        linea.setBackground(BORDE);
        linea.setPreferredSize(new Dimension(10, 1));
        acciones.add(linea, BorderLayout.NORTH);

        btnRegistrarJuego = new BotonRedondo("Registrar", Glifo.MAS, ACENTO, ACENTO.brighter(), null);
        btnRegistrarJuego.setToolTipText("Registrar un juego nuevo");
        btnRegistrarJuego.addActionListener(e -> new VistaRegistrarJuego(this, true, controller).setVisible(true));
        btnEditarJuego = new BotonRedondo("Editar", Glifo.LAPIZ, PANEL_SECUNDARIO, HOVER_SECUNDARIO, BORDE);
        btnEditarJuego.setToolTipText("Editar el juego seleccionado");
        btnEditarJuego.addActionListener(e -> editarSeleccionado());
        btnEliminarJuego = new BotonRedondo("Eliminar", Glifo.BASURA, ROJO_OSCURO, HOVER_ROJO, ROJO);
        btnEliminarJuego.setToolTipText("Eliminar el juego seleccionado");
        btnEliminarJuego.addActionListener(e -> eliminarSeleccionado());

        JPanel botones = new JPanel(new GridLayout(1, 3, 12, 0));
        botones.setOpaque(false);
        // Tres en una fila: algo menos de margen y letra para que quepan con la ventana al minimo
        for (BotonRedondo b : new BotonRedondo[]{btnRegistrarJuego, btnEditarJuego, btnEliminarJuego}) {
            b.setFont(new Font(FUENTE, Font.PLAIN, 17));
            b.setIconTextGap(8);
            b.setMargin(new Insets(0, 8, 0, 8));
        }
        botones.add(btnRegistrarJuego);
        botones.add(btnEditarJuego);
        botones.add(btnEliminarJuego);
        acciones.add(botones, BorderLayout.SOUTH);

        // Datos pegados a la portada y botones al fondo; el espacio que sobre queda entre ambos
        JPanel sur = new JPanel(new BorderLayout(0, 10));
        sur.setOpaque(false);
        sur.add(info, BorderLayout.NORTH);
        sur.add(acciones, BorderLayout.SOUTH);

        tarjeta.setLayout(new LayoutProporcional(portada, sur, PROPORCION_PORTADA, 14));
        tarjeta.add(portada);
        tarjeta.add(sur);
        return tarjeta;
    }

    private static JLabel etiquetaDato(String titulo) {
        JLabel lbl = new JLabel(titulo);
        lbl.setFont(new Font(FUENTE, Font.BOLD, 15));
        lbl.setForeground(TEXTO_SECUNDARIO);
        return lbl;
    }

    private static JLabel valorFicha() {
        JLabel lbl = new JLabel("-");
        lbl.setFont(new Font(FUENTE, Font.PLAIN, 18));
        lbl.setForeground(TEXTO);
        return lbl;
    }

    /**
     * Etiqueta + valor en la fila 'fila' de la ficha, empezando en la columna 'col' (0 o 2).
     * 'ancho': columnas que ocupa el valor (3 = hasta el final de la fila).
     */
    private static void agregarDato(JPanel panel, int fila, int col, String titulo, JComponent valor, int ancho) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = fila;
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(3, col == 0 ? 2 : 12, 3, 8);
        c.gridx = col;
        panel.add(etiquetaDato(titulo), c);

        c.gridx = col + 1;
        c.gridwidth = ancho;
        c.weightx = 1;
        c.insets = new Insets(3, 0, 3, 0);
        // Lo que ocupa toda la fila se estira (el nombre se corta si no cabe); el resto, solo lo que necesita
        c.fill = ancho > 1 ? GridBagConstraints.HORIZONTAL : GridBagConstraints.NONE;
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
        btnEliminarLista.setEnabled(nombre != null);
    }

    /** Pide confirmacion y elimina la lista abierta; despues se muestra otra (o se pide crear una). */
    private void eliminarListaActual() {
        String nombre = controller.getNombreListaActual();
        if (nombre == null) {
            return;
        }
        int juegos = controller.cantidadDeJuegos();
        JOptionPane opcion = new JOptionPane(
                "¿Eliminar la lista \"" + nombre + "\"" + (juegos == 1 ? " y su juego?" : " y sus " + juegos + " juegos?")
                        + "\nEl archivo y las portadas que no use otra lista se moverán a la papelera de reciclaje.",
                JOptionPane.WARNING_MESSAGE,
                JOptionPane.YES_NO_OPTION,
                null,
                new String[]{"Eliminar", "Cancelar"},
                "Cancelar"
        );
        opcion.setBackground(PANEL);
        opcion.setForeground(TEXTO);
        JDialog dialogo = opcion.createDialog(this, "Eliminar lista");
        dialogo.getContentPane().setBackground(PANEL);
        dialogo.setVisible(true);
        Object respuesta = opcion.getValue();
        dialogo.dispose();
        if (!"Eliminar".equals(respuesta)) {
            return;
        }
        try {
            controller.eliminarListaActual();
        } catch (IOException ex) {
            mostrarError("Eliminar lista", ex.getMessage());
        }
        txtBuscar.setText("");
        actualizarTituloYBoton();
        asegurarListaAbierta();   // si era la ultima, se pide crear una nueva
    }

    private void mostrarMenuListas() {
        JPopupMenu menu = menuEmergente();
        try {
            String actual = controller.getNombreListaActual();
            for (String nombre : controller.listarListas()) {
                JCheckBoxMenuItem item = new JCheckBoxMenuItem(nombre, nombre.equals(actual));
                item.addActionListener(e -> cambiarALista(nombre));
                menu.add(item);
            }
        } catch (IOException ex) {
            mostrarError("No se pudieron leer las listas", ex.getMessage());
        }
        menu.addSeparator();
        menu.add(itemMenu("Nueva lista...", Glifo.MAS, false, this::nuevaLista));
        // Al menos tan ancho como el boton, y separado de el como los demas bloques
        menu.setPopupSize(Math.max(btnListas.getWidth(), menu.getPreferredSize().width), menu.getPreferredSize().height);
        menu.show(btnListas, 0, btnListas.getHeight() + 4);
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
        DialogoNombreLista.Resultado r = DialogoNombreLista.mostrar(this, "Nueva lista", Glifo.BIBLIOTECA,
                "Las listas agrupan los juegos que terminas, por ejemplo una por año.",
                "", "Crear lista", Glifo.MAS, "Cancelar", null,
                nombre -> intentar(() -> controller.crearLista(nombre)));
        if (r == DialogoNombreLista.Resultado.ACEPTADO) {
            txtBuscar.setText("");
            actualizarTituloYBoton();
        }
    }

    /** Ejecuta la accion de un dialogo de nombre: null si salio bien, si no el mensaje de error. */
    private static String intentar(AccionLista accion) {
        try {
            accion.ejecutar();
            return null;
        } catch (IOException | IllegalArgumentException ex) {
            return ex.getMessage();
        }
    }

    @FunctionalInterface
    private interface AccionLista {
        void ejecutar() throws IOException;
    }

    /**
     * Primera ejecucion (o se elimino la ultima lista): sin ninguna lista no se puede usar la
     * app, asi que se pide crear una, migrar el lista.json anterior o importar una.
     * Cancelar cierra la app.
     */
    private void asegurarListaAbierta() {
        while (!controller.hayListaAbierta()) {
            DialogoNombreLista.Resultado r;
            if (controller.hayListaVieja()) {
                r = DialogoNombreLista.mostrar(this, "Migrar tu lista anterior", Glifo.IMPORTAR,
                        "Encontramos tu lista del formato anterior (lista.json).\n"
                                + "Ponle un nombre para pasarla al formato nuevo. El archivo original no se modifica.",
                        "", "Migrar lista", Glifo.CHECK, "Salir", null,
                        nombre -> intentar(() -> controller.adoptarListaVieja(nombre)));
            } else {
                r = DialogoNombreLista.mostrar(this, "Crea tu primera lista", Glifo.COPA,
                        "Las listas agrupan los juegos que terminas, por ejemplo una por año.\n"
                                + "Ponle un nombre para empezar, o importa una lista que ya tengas.",
                        "", "Crear lista", Glifo.MAS, "Salir",
                        new DialogoNombreLista.Extra("Importar", Glifo.IMPORTAR),
                        nombre -> intentar(() -> controller.crearLista(nombre)));
            }
            if (r == DialogoNombreLista.Resultado.CANCELADO) {
                System.exit(0);
            }
            if (r == DialogoNombreLista.Resultado.EXTRA) {
                importarLista();   // si se cancela, el bucle vuelve a mostrar el dialogo
            }
        }
        txtBuscar.setText("");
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
        importarArchivo(fc.getSelectedFile());
    }

    /**
     * Archivos arrastrados a la ventana: si es un archivo de lista se pregunta si importarlo;
     * cualquier otra cosa (varios archivos, otra extension, un JSON que no es una lista) da error.
     */
    private void alSoltarArchivos(List<File> archivos) {
        if (archivos.size() != 1) {
            mostrarError("Importar lista", "Arrastra un solo archivo de lista (.json).");
            return;
        }
        File archivo = archivos.get(0);
        if (!archivo.isFile() || !archivo.getName().toLowerCase(Locale.ROOT).endsWith(".json")) {
            mostrarError("Importar lista", "\"" + archivo.getName() + "\" no es un archivo de lista (.json).");
            return;
        }
        try {
            controller.validarArchivoDeLista(archivo);
        } catch (IOException ex) {
            mostrarError("Importar lista", "\"" + archivo.getName() + "\" no es un archivo de lista valido.\n" + ex.getMessage());
            return;
        }
        JOptionPane opcion = new JOptionPane(
                "¿Quieres importar el archivo de lista \"" + archivo.getName() + "\"?"
                        + "\nSe creará una lista nueva; el archivo original no se modifica.",
                JOptionPane.QUESTION_MESSAGE,
                JOptionPane.YES_NO_OPTION,
                null,
                new String[]{"Importar", "Cancelar"},
                "Importar"
        );
        opcion.setBackground(PANEL);
        opcion.setForeground(TEXTO);
        JDialog dialogo = opcion.createDialog(this, "Importar lista");
        dialogo.getContentPane().setBackground(PANEL);
        dialogo.setVisible(true);
        Object respuesta = opcion.getValue();
        dialogo.dispose();
        if ("Importar".equals(respuesta)) {
            importarArchivo(archivo);
        }
    }

    /** Importa 'archivo' como lista nueva, pidiendo nombre si no trae uno valido y libre. */
    private void importarArchivo(File archivo) {
        String sugerido = controller.nombreDeArchivoImportado(archivo);
        String descripcion = "Esta lista no tiene nombre. Ponle uno para crearla.";
        try {
            if (sugerido != null && controller.existeLista(sugerido)) {
                descripcion = "Ya existe una lista llamada \"" + sugerido + "\". Elige otro nombre.";
                sugerido = null;
            }
        } catch (IllegalArgumentException ex) {
            sugerido = null;   // el nombre del archivo no sirve como nombre de lista: se pide uno
        }

        // Errores de E/S (archivo danado...) cierran el dialogo; los de nombre se muestran en el
        String[] resumen = new String[1];
        IOException[] fallo = new IOException[1];
        java.util.function.Function<String, String> importar = nombre -> {
            try {
                resumen[0] = controller.importarLista(archivo, nombre);
                return null;
            } catch (IllegalArgumentException ex) {
                return ex.getMessage();
            } catch (IOException ex) {
                fallo[0] = ex;
                return null;
            }
        };

        String nombre = sugerido;
        if (nombre != null) {
            // El archivo ya trae un nombre valido y libre: se importa sin preguntar
            String error = importar.apply(nombre);
            if (error != null) {
                nombre = null;
                descripcion = error;
            }
        }
        if (nombre == null) {
            String[] elegido = new String[1];
            DialogoNombreLista.Resultado r = DialogoNombreLista.mostrar(this, "Importar lista", Glifo.IMPORTAR,
                    descripcion + "\nSe creará una copia en el formato nuevo; el archivo original no se modifica.",
                    "", "Importar", Glifo.CHECK, "Cancelar", null,
                    n -> {
                        elegido[0] = n;
                        return importar.apply(n);
                    });
            if (r != DialogoNombreLista.Resultado.ACEPTADO) {
                return;
            }
            nombre = elegido[0];
        }
        if (fallo[0] != null) {
            mostrarError("No se pudo importar", fallo[0].getMessage());
            return;
        }
        txtBuscar.setText("");
        actualizarTituloYBoton();
        JOptionPane.showMessageDialog(this, "Lista \"" + nombre.trim() + "\" creada.\n" + resumen[0],
                "Importacion terminada", JOptionPane.INFORMATION_MESSAGE);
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
    //  Actualizaciones / VistaAvisoActualizacion
    // =====================================================================
    /** El aviso automatico espera a que el usuario vuelva a la ventana (ver avisarActualizacionDisponible). */
    private boolean avisoPendiente;

    private void abrirActualizaciones() {
        avisoPendiente = false;
        if (actualizaciones.hayVersionNueva()) {
            DialogoActualizacion.mostrarDisponible(this, actualizaciones);
        } else {
            DialogoActualizacion.buscar(this, actualizaciones);
        }
    }

    @Override
    public void avisarActualizacionDisponible(String versionNueva) {
        btnActualizar.setIcon(new IconoConAviso(new GlyphIcon(Glifo.ACTUALIZAR, 16, null), true));
        btnActualizar.setToolTipText("Versión " + versionNueva + " disponible");
        btnActualizar.repaint();
        if (isActive()) {
            DialogoActualizacion.mostrarDisponible(this, actualizaciones);
            return;
        }
        // Hay otro dialogo abierto o la app esta en segundo plano: se pregunta al volver a la ventana
        avisoPendiente = true;
        addWindowFocusListener(new WindowAdapter() {
            @Override
            public void windowGainedFocus(WindowEvent e) {
                removeWindowFocusListener(this);
                SwingUtilities.invokeLater(() -> {
                    if (avisoPendiente) {
                        avisoPendiente = false;
                        DialogoActualizacion.mostrarDisponible(VistaMenuInicio.this, actualizaciones);
                    }
                });
            }
        });
    }

    @Override
    public void avisarActualizado(String versionNueva, String detalle, boolean conErrores) {
        JOptionPane.showMessageDialog(this,
                "La aplicación se actualizó a la versión " + versionNueva + "." + (detalle.isBlank() ? "" : "\n" + detalle),
                "Actualización completada",
                conErrores ? JOptionPane.WARNING_MESSAGE : JOptionPane.INFORMATION_MESSAGE);
    }

    /** Icono del boton de actualizaciones: el glifo y, si hay una version nueva, un punto ACENTO arriba a la derecha. */
    private static final class IconoConAviso implements Icon {
        private static final int PUNTO = 7;
        private final Icon base;
        private final boolean aviso;

        IconoConAviso(Icon base, boolean aviso) {
            this.base = base;
            this.aviso = aviso;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            base.paintIcon(c, g, x, y);
            if (!aviso) {
                return;
            }
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            float px = x + getIconWidth() - PUNTO + 2;
            float py = y - 2;
            // Aro del color del boton para separar el punto del glifo
            g2.setColor(PANEL_SECUNDARIO);
            g2.fill(new Ellipse2D.Float(px - 2, py - 2, PUNTO + 4, PUNTO + 4));
            g2.setColor(ACENTO);
            g2.fill(new Ellipse2D.Float(px, py, PUNTO, PUNTO));
            g2.dispose();
        }

        @Override
        public int getIconWidth() {
            return base.getIconWidth();
        }

        @Override
        public int getIconHeight() {
            return base.getIconHeight();
        }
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
            txtNombre.setToolTipText(null);
            txtFechaFin.setText("-");
            txtPlatinado.setText("-");
            txtPlatinado.setIcon(null);
            txtRejugado.setText("-");
            txtRejugado.setIcon(null);
            txtHoras.setText("-");
            pildoraTier.setText("-");
            pildoraTier.setColorTier(null);
            txtRank.setText("-");
            portada.setImagen(null);
            return;
        }
        txtNombre.setText(j.getName());
        txtNombre.setToolTipText(j.getName());
        txtFechaFin.setText(j.getEndDate() != null
                ? new SimpleDateFormat("dd/MM/yyyy").format(j.getEndDate()) : "Sin fecha");
        String horas = ListaController.horasParaMostrar(j.getHoras());
        txtHoras.setText(horas != null ? horas : "Sin registrar");
        txtPlatinado.setText(j.isPlatinado() ? "Sí" : "No");
        txtPlatinado.setIcon(j.isPlatinado() ? InsigniaPlatino.icono(24) : null);
        txtRejugado.setText(j.isRejugado() ? "Sí" : "No");
        txtRejugado.setIcon(j.isRejugado() ? InsigniaRejugado.icono(24) : null);
        Tier tier = controller.getTierDe(j);
        pildoraTier.setText(tier == null ? "-" : tier.getNombre());
        pildoraTier.setColorTier(tier == null ? null : Color.decode(tier.getColor()));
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
