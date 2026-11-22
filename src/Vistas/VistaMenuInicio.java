package Vistas;

import Controladores.ListaController;
import Controladores.VistaLista;
import Modelo.Juego;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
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
import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.ListCellRenderer;
import javax.swing.ListSelectionModel;
import javax.swing.WindowConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/**
 * Vista principal (Biblioteca), construida en codigo (sin .form).
 * Usar con FlatLaf: FlatDarkLaf.setup() antes de crear la ventana.
 */
public class VistaMenuInicio extends JFrame implements VistaLista {

    // ---------- Paleta ----------
    private static final Color FONDO = new Color(18, 20, 32);
    private static final Color PANEL = new Color(25, 28, 43);
    private static final Color PANEL_SECUNDARIO = new Color(33, 37, 55);
    private static final Color SELECCION = new Color(65, 61, 120);
    private static final Color ACENTO = new Color(123, 97, 255);
    private static final Color TEXTO = new Color(235, 237, 248);
    private static final Color TEXTO_SECUNDARIO = new Color(160, 166, 190);
    private static final Color ROJO = new Color(190, 55, 75);
    private static final Color ROJO_OSCURO = new Color(95, 32, 45);
    private static final Color BORDE = new Color(48, 52, 73);

    private static final String FUENTE = "Segoe UI";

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

    public VistaMenuInicio() throws IOException {
        construirUI();
        controller = new ListaController(this);
        setTitle("Lista de videojuegos");
    }

    // =====================================================================
    //  Construccion de la interfaz
    // =====================================================================
    private void construirUI() {
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                formWindowClosing();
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

        getContentPane().add(cuerpo, BorderLayout.CENTER);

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
        BotonPestana biblioteca = new BotonPestana("Biblioteca", Glifo.BIBLIOTECA, true);
        BotonPestana tierList = new BotonPestana("Tier List", Glifo.COPA, false);
        tierList.addActionListener(e -> abrirTierList());
        pestanas.add(biblioteca);
        pestanas.add(tierList);
        barra.add(pestanas, BorderLayout.WEST);

        BotonRedondo importar = new BotonRedondo("Importar lista", Glifo.IMPORTAR,
                PANEL_SECUNDARIO, new Color(45, 50, 72), BORDE);
        importar.setFont(new Font(FUENTE, Font.PLAIN, 16));
        importar.setPreferredSize(new Dimension(180, 38));
        importar.addActionListener(e -> importarLista());

        BotonRedondo crearLista = new BotonRedondo("Nueva lista", Glifo.MAS,
                PANEL_SECUNDARIO, new Color(45, 50, 72), BORDE);
        crearLista.setFont(new Font(FUENTE, Font.PLAIN, 16));
        crearLista.setPreferredSize(new Dimension(180, 38));
        crearLista.addActionListener(e -> CrearLista());

        int gap = 8;

        JPanel botones = new JPanel(
                new FlowLayout(FlowLayout.RIGHT, gap, 0)
        );
        botones.setOpaque(false);

        botones.add(crearLista);
        botones.add(importar);

        JPanel derecha = new JPanel(new GridBagLayout());
        derecha.setOpaque(false);
        derecha.add(botones);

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
        txtBuscar.putClientProperty("JTextField.leadingIcon", new GlyphIcon(Glifo.LUPA, 20, TEXTO_SECUNDARIO));
        txtBuscar.putClientProperty("JComponent.roundRect", true);
        txtBuscar.putClientProperty("JComponent.outline", BORDE);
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

        btnEditarJuego = new BotonRedondo("Editar juego", Glifo.LAPIZ, PANEL_SECUNDARIO, new Color(45, 50, 72), BORDE);
        btnEditarJuego.addActionListener(e -> editarSeleccionado());
        btnEliminarJuego = new BotonRedondo("Eliminar juego", Glifo.BASURA, ROJO_OSCURO, new Color(125, 40, 58), ROJO);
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
    private void abrirTierList() {
        new VistaTierListInicio().setVisible(true);
        try {
            controller.guardarDatosLista();
            controller.prepararCerrar();
            dispose();
        } catch (IOException ex) {
            Logger.getLogger(VistaMenuInicio.class.getName()).log(Level.SEVERE, null, ex);
        }
    }

    private void importarLista() {
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle("Selecciona el lista.json a importar");
        fc.setFileFilter(new FileNameExtensionFilter("Lista (*.json)", "json"));
        if (fc.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        try {
            String resumen = controller.importarLista(fc.getSelectedFile());
            JOptionPane.showMessageDialog(this, resumen, "Importacion terminada", JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "No se pudo importar: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void CrearLista(){
        return;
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
        controller.eliminarJuego(juego);
    }

    private void formWindowClosing() {
        try {
            controller.guardarDatosLista();
        } catch (IOException ex) {
            Logger.getLogger(VistaMenuInicio.class.getName()).log(Level.SEVERE, null, ex);
        }
    }

    // =====================================================================
    //  Datos / VistaLista
    // =====================================================================
    @Override
    public void actualizarLista(ArrayList<Juego> juegos) {
        todos.clear();
        todos.addAll(juegos);
        aplicarFiltro();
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
        portada.setImagen(cargarImagen(String.valueOf(j.getImage())));
    }

    // =====================================================================
    //  Imagenes (ImageIO: soporta WebP si agregas el plugin)
    // =====================================================================
    private BufferedImage cargarImagen(String ruta) {
        if (ruta == null || ruta.equals("null")) {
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
        String ruta = String.valueOf(j.getImage());
        ImageIcon icono = miniaturas.get(ruta);
        if (icono == null) {
            BufferedImage img = cargarImagen(ruta);
            BufferedImage thumb;
            if (img != null) {
                thumb = recortarRelleno(img, 84, 108, 14);
            } else {
                thumb = new BufferedImage(84, 108, BufferedImage.TYPE_INT_ARGB);
                Graphics2D g = thumb.createGraphics();
                g.setColor(PANEL_SECUNDARIO);
                g.fill(new RoundRectangle2D.Float(0, 0, 84, 108, 14, 14));
                g.dispose();
            }
            icono = new ImageIcon(thumb);
            miniaturas.put(ruta, icono);
        }
        return icono;
    }

    /** Escala con reducciones sucesivas a la mitad (mejor calidad que una sola pasada). */
    private static BufferedImage escalar(BufferedImage src, int w, int h) {
        BufferedImage actual = src;
        int cw = src.getWidth();
        int ch = src.getHeight();
        while (cw / 2 >= w && ch / 2 >= h) {
            cw /= 2;
            ch /= 2;
            actual = dibujarEscalada(actual, cw, ch);
        }
        return dibujarEscalada(actual, w, h);
    }

    private static BufferedImage dibujarEscalada(BufferedImage src, int w, int h) {
        BufferedImage dst = new BufferedImage(Math.max(1, w), Math.max(1, h), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = dst.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(src, 0, 0, dst.getWidth(), dst.getHeight(), null);
        g.dispose();
        return dst;
    }

    /** Desenfoque gaussiano aproximado: varias pasadas de desenfoque de caja (horizontal + vertical). */
    private static BufferedImage desenfocar(BufferedImage src, int radio, int pasadas) {
        int w = src.getWidth();
        int h = src.getHeight();
        int[] a = src.getRGB(0, 0, w, h, null, 0, w);
        int[] b = new int[a.length];
        for (int i = 0; i < pasadas; i++) {
            caja(a, b, w, h, radio, true);
            caja(b, a, w, h, radio, false);
        }
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        out.setRGB(0, 0, w, h, a, 0, w);
        return out;
    }

    private static void caja(int[] in, int[] out, int w, int h, int r, boolean horizontal) {
        int largo = horizontal ? w : h;
        int lineas = horizontal ? h : w;
        int n = 2 * r + 1;
        for (int l = 0; l < lineas; l++) {
            for (int i = 0; i < largo; i++) {
                int sr = 0, sg = 0, sb = 0;
                for (int k = -r; k <= r; k++) {
                    int j = Math.min(largo - 1, Math.max(0, i + k));
                    int p = horizontal ? in[l * w + j] : in[j * w + l];
                    sr += (p >> 16) & 255;
                    sg += (p >> 8) & 255;
                    sb += p & 255;
                }
                int idx = horizontal ? l * w + i : i * w + l;
                out[idx] = 0xFF000000 | ((sr / n) << 16) | ((sg / n) << 8) | (sb / n);
            }
        }
    }

    /** Llena w x h recortando el centro, con esquinas redondeadas. */
    private static BufferedImage recortarRelleno(BufferedImage src, int w, int h, int arco) {
        double s = Math.max((double) w / src.getWidth(), (double) h / src.getHeight());
        int sw = Math.max(w, (int) Math.ceil(src.getWidth() * s));
        int sh = Math.max(h, (int) Math.ceil(src.getHeight() * s));
        BufferedImage grande = escalar(src, sw, sh);

        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setClip(new RoundRectangle2D.Float(0, 0, w, h, arco, arco));
        g.drawImage(grande, (w - sw) / 2, (h - sh) / 2, null);
        g.dispose();
        return out;
    }

    // =====================================================================
    //  Componentes personalizados
    // =====================================================================

    /** Panel con fondo redondeado y borde. */
    private static class TarjetaPanel extends JPanel {
        private final Color fondo;
        private final Color borde;

        TarjetaPanel(Color fondo, Color borde) {
            this.fondo = fondo;
            this.borde = borde;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(fondo);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 22, 22);
            g2.setColor(borde);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 22, 22);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** Portada con fondo desenfocado y la imagen nitida centrada. */
    private static class PortadaPanel extends JPanel {
        private BufferedImage img;
        private BufferedImage borrosa;
        private BufferedImage ajustada;
        private int ajustadaW = -1;
        private int ajustadaH = -1;

        PortadaPanel() {
            setOpaque(false);
            setPreferredSize(new Dimension(300, 260));
        }

        void setImagen(BufferedImage nueva) {
            img = nueva;
            ajustada = null;
            ajustadaW = ajustadaH = -1;
            borrosa = null;
            if (nueva != null) {
                int w = Math.min(96, nueva.getWidth());
                int h = Math.max(1, w * nueva.getHeight() / nueva.getWidth());
                borrosa = desenfocar(escalar(nueva, w, h), 6, 3);
            }
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

            int pw = getWidth();
            int ph = getHeight();
            RoundRectangle2D forma = new RoundRectangle2D.Float(1, 1, pw - 3, ph - 3, 20, 20);

            g2.setClip(forma);
            g2.setColor(PANEL_SECUNDARIO);
            g2.fillRect(0, 0, pw, ph);

            if (img != null && borrosa != null) {
                // Fondo desenfocado: la miniatura ampliada para cubrir todo el panel
                double s = Math.max((double) pw / borrosa.getWidth(), (double) ph / borrosa.getHeight());
                int bw = (int) Math.ceil(borrosa.getWidth() * s);
                int bh = (int) Math.ceil(borrosa.getHeight() * s);
                g2.drawImage(borrosa, (pw - bw) / 2, (ph - bh) / 2, bw, bh, null);
                g2.setColor(new Color(10, 12, 24, 130));
                g2.fillRect(0, 0, pw, ph);

                // Imagen nitida ajustada (sin recortar)
                double f = Math.min((double) pw / img.getWidth(), (double) ph / img.getHeight());
                int w = Math.max(1, (int) (img.getWidth() * f));
                int h = Math.max(1, (int) (img.getHeight() * f));
                if (ajustada == null || w != ajustadaW || h != ajustadaH) {
                    ajustada = escalar(img, w, h);
                    ajustadaW = w;
                    ajustadaH = h;
                }
                g2.drawImage(ajustada, (pw - w) / 2, (ph - h) / 2, null);
            }

            g2.setClip(null);
            g2.setColor(ACENTO);
            g2.setStroke(new BasicStroke(1.5f));
            g2.draw(forma);
            g2.dispose();
        }
    }

    /** Etiqueta con forma de pildora (tier). */
    private static class PildoraLabel extends JLabel {
        PildoraLabel(String texto) {
            super(texto);
            setOpaque(false);
            setFont(new Font(FUENTE, Font.PLAIN, 18));
            setForeground(TEXTO);
            setBorder(new EmptyBorder(4, 18, 4, 18));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(SELECCION);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, getHeight(), getHeight());
            g2.setColor(ACENTO);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, getHeight(), getHeight());
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** Boton con esquinas redondeadas, hover e icono. */
    private static class BotonRedondo extends JButton {
        private final Color base;
        private final Color hover;
        private final Color borde;

        BotonRedondo(String texto, Glifo glifo, Color base, Color hover, Color borde) {
            super(texto);
            this.base = base;
            this.hover = hover;
            this.borde = borde;
            setIcon(new GlyphIcon(glifo, 20, null));
            setIconTextGap(12);
            setFont(new Font(FUENTE, Font.PLAIN, 18));
            setForeground(TEXTO);
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setRolloverEnabled(true);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setPreferredSize(new Dimension(100, 48));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color fondo = getModel().isPressed() ? hover.darker()
                    : getModel().isRollover() ? hover : base;
            g2.setColor(fondo);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
            if (borde != null) {
                g2.setColor(borde);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 14, 14);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** Pestana superior con subrayado de acento. */
    private static class BotonPestana extends JButton {
        private final boolean activa;

        BotonPestana(String texto, Glifo glifo, boolean activa) {
            super(texto);
            this.activa = activa;
            setIcon(new GlyphIcon(glifo, 22, null));
            setIconTextGap(12);
            setFont(new Font(FUENTE, Font.PLAIN, 19));
            setForeground(activa ? TEXTO : TEXTO_SECUNDARIO);
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setBorder(new EmptyBorder(0, 26, 0, 26));
            setPreferredSize(new Dimension(getPreferredSize().width + 20, 58));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    setForeground(TEXTO);
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    setForeground(BotonPestana.this.activa ? TEXTO : TEXTO_SECUNDARIO);
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            if (activa) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(ACENTO);
                g2.fillRoundRect(12, getHeight() - 4, getWidth() - 24, 4, 4, 4);
                g2.dispose();
            }
            super.paintComponent(g);
        }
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

    // =====================================================================
    //  Iconos dibujados con Java2D (sin archivos externos)
    // =====================================================================
    private enum Glifo { MAS, LAPIZ, BASURA, LUPA, BIBLIOTECA, COPA, IMPORTAR }

    private static class GlyphIcon implements Icon {
        private final Glifo glifo;
        private final int size;
        private final Color color;

        /** color == null: usa el foreground del componente. */
        GlyphIcon(Glifo glifo, int size, Color color) {
            this.glifo = glifo;
            this.size = size;
            this.color = color;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g2.setColor(color != null ? color : c.getForeground());
            g2.translate(x, y);
            float s = size;
            g2.setStroke(new BasicStroke(s * 0.11f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

            switch (glifo) {
                case MAS: {
                    g2.draw(new Line2D.Float(s * 0.5f, s * 0.15f, s * 0.5f, s * 0.85f));
                    g2.draw(new Line2D.Float(s * 0.15f, s * 0.5f, s * 0.85f, s * 0.5f));
                    break;
                }
                case LAPIZ: {
                    g2.setStroke(new BasicStroke(s * 0.2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
                    g2.draw(new Line2D.Float(s * 0.32f, s * 0.68f, s * 0.78f, s * 0.22f));
                    Path2D punta = new Path2D.Float();
                    punta.moveTo(s * 0.12f, s * 0.88f);
                    punta.lineTo(s * 0.2f, s * 0.6f);
                    punta.lineTo(s * 0.4f, s * 0.8f);
                    punta.closePath();
                    g2.fill(punta);
                    break;
                }
                case BASURA: {
                    g2.draw(new Line2D.Float(s * 0.15f, s * 0.25f, s * 0.85f, s * 0.25f));
                    Path2D asa = new Path2D.Float();
                    asa.moveTo(s * 0.38f, s * 0.25f);
                    asa.lineTo(s * 0.38f, s * 0.12f);
                    asa.lineTo(s * 0.62f, s * 0.12f);
                    asa.lineTo(s * 0.62f, s * 0.25f);
                    g2.draw(asa);
                    g2.fill(new RoundRectangle2D.Float(s * 0.22f, s * 0.33f, s * 0.56f, s * 0.55f, 3, 3));
                    break;
                }
                case LUPA: {
                    g2.draw(new Ellipse2D.Float(s * 0.12f, s * 0.12f, s * 0.5f, s * 0.5f));
                    g2.draw(new Line2D.Float(s * 0.56f, s * 0.56f, s * 0.88f, s * 0.88f));
                    break;
                }
                case BIBLIOTECA: {
                    g2.fill(new RoundRectangle2D.Float(s * 0.10f, s * 0.15f, s * 0.20f, s * 0.70f, 2, 2));
                    g2.fill(new RoundRectangle2D.Float(s * 0.38f, s * 0.15f, s * 0.20f, s * 0.70f, 2, 2));
                    g2.fill(new RoundRectangle2D.Float(s * 0.66f, s * 0.22f, s * 0.20f, s * 0.63f, 2, 2));
                    break;
                }
                case COPA: {
                    Path2D copa = new Path2D.Float();
                    copa.moveTo(s * 0.22f, s * 0.12f);
                    copa.lineTo(s * 0.78f, s * 0.12f);
                    copa.lineTo(s * 0.66f, s * 0.56f);
                    copa.lineTo(s * 0.34f, s * 0.56f);
                    copa.closePath();
                    g2.fill(copa);
                    g2.fill(new RoundRectangle2D.Float(s * 0.44f, s * 0.56f, s * 0.12f, s * 0.2f, 2, 2));
                    g2.fill(new RoundRectangle2D.Float(s * 0.28f, s * 0.76f, s * 0.44f, s * 0.12f, 3, 3));
                    g2.setStroke(new BasicStroke(s * 0.08f));
                    g2.draw(new Ellipse2D.Float(s * 0.04f, s * 0.18f, s * 0.2f, s * 0.24f));
                    g2.draw(new Ellipse2D.Float(s * 0.76f, s * 0.18f, s * 0.2f, s * 0.24f));
                    break;
                }
                case IMPORTAR: {
                    g2.draw(new Line2D.Float(s * 0.5f, s * 0.1f, s * 0.5f, s * 0.62f));
                    Path2D flecha = new Path2D.Float();
                    flecha.moveTo(s * 0.28f, s * 0.42f);
                    flecha.lineTo(s * 0.5f, s * 0.64f);
                    flecha.lineTo(s * 0.72f, s * 0.42f);
                    g2.draw(flecha);
                    g2.draw(new Line2D.Float(s * 0.15f, s * 0.88f, s * 0.85f, s * 0.88f));
                    break;
                }
                default:
                    break;
            }
            g2.dispose();
        }

        @Override
        public int getIconWidth() {
            return size;
        }

        @Override
        public int getIconHeight() {
            return size;
        }
    }
}