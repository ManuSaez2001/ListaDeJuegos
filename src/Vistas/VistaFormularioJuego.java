package Vistas;

import Controladores.IVistaRegistrarJuego;
import Controladores.ListaController;
import Modelo.RutasImagenes;
import Modelo.Tier;
import com.formdev.flatlaf.util.SystemFileChooser;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Frame;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.imageio.ImageIO;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.Icon;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

import static Vistas.Tema.*;

/**
 * Formulario comun de Registrar y Editar juego, con el estilo de la vista de la
 * lista (docs/UI.md): portada con fondo desenfocado a la izquierda y los datos a
 * la derecha. Las subclases solo deciden que hacer al guardar.
 */
abstract class VistaFormularioJuego extends JDialog implements IVistaRegistrarJuego {

    protected final ListaController controller;

    protected final JTextField txtNombre = campoTexto("Nombre del juego", null);
    protected final JComboBox<Tier> slcTier = combo();
    protected final JTextField txtRank = campoTexto("1", null);
    protected final SelectorFecha selFecha = new SelectorFecha();
    protected final JTextField txtHoras = campoTexto("Opcional, p. ej. 42,5", Glifo.RELOJ);
    protected final JCheckBox chkPlatinado = new JCheckBox("Completado al 100%");
    protected final JCheckBox chkRejugado = new JCheckBox("Lo jugué más de una vez");

    private final PortadaPanel portada = new PortadaPanel();
    private final JLabel lblArchivo = new JLabel();
    private final JLabel lblMensaje = new JLabel(" ");
    private final BotonRedondo btnQuitarImagen =
            new BotonRedondo("", Glifo.BASURA, ROJO_OSCURO, HOVER_ROJO, ROJO);

    /** Ruta absoluta de la imagen elegida, o "" si el juego queda sin imagen. */
    private String rutaImagen = "";
    /** La imagen viene del portapapeles (rutaImagen es un PNG temporal, no un archivo del usuario). */
    private boolean imagenPegada;

    /**
     * @param conRanking  muestra el campo Ranking (solo al editar)
     */
    protected VistaFormularioJuego(Frame parent, boolean modal, ListaController controller,
                                   String titulo, String textoGuardar, Glifo glifoGuardar, boolean conRanking) {
        super(parent, titulo, modal);
        this.controller = controller;
        controller.setVistaRegJuego(this);
        for (Tier tier : controller.ObtenerTiers()) {
            slcTier.addItem(tier);
        }
        construirUI(titulo, textoGuardar, glifoGuardar, conRanking);
    }

    /** Llama al controlador; devuelve true si se guardo (entonces se cierra el dialogo). */
    protected abstract boolean guardar(String nombre, Object tier, String rank, String imagen,
                                       LocalDate fecha, boolean platinado, boolean rejugado, String horas);

    @Override
    public void mostrarError(String error) {
        lblMensaje.setText(error == null || error.isBlank() ? " " : error);
    }

    /** Muestra la imagen de 'ruta' (absoluta) o, si no hay, el placeholder del nombre. */
    protected final void setImagen(String ruta) {
        rutaImagen = ruta == null ? "" : ruta;
        imagenPegada = false;
        actualizarPortada();
    }

    // =====================================================================
    //  Construccion
    // =====================================================================
    private void construirUI(String titulo, String textoGuardar, Glifo glifoGuardar, boolean conRanking) {
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        getRootPane().putClientProperty("JRootPane.titleBarHeight", 44);
        getContentPane().setBackground(FONDO);
        getContentPane().setLayout(new BorderLayout(12, 0));
        ((JComponent) getContentPane()).setBorder(new EmptyBorder(14, 14, 14, 14));

        getContentPane().add(crearTarjetaPortada(), BorderLayout.WEST);
        getContentPane().add(crearTarjetaDatos(titulo, textoGuardar, glifoGuardar, conRanking), BorderLayout.CENTER);

        // Esc cierra, Enter guarda
        getRootPane().registerKeyboardAction(e -> dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);

        // Sin imagen, el placeholder sigue al nombre mientras se escribe
        txtNombre.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { alCambiarNombre(); }
            @Override public void removeUpdate(DocumentEvent e) { alCambiarNombre(); }
            @Override public void changedUpdate(DocumentEvent e) { alCambiarNombre(); }
        });

        // Tambien se puede arrastrar la portada desde el Explorador a cualquier parte del dialogo
        // o pegarla con Ctrl+V (archivo copiado en el Explorador o "Copiar imagen" del navegador)
        SoltarArchivos.instalar(getRootPane(), "Suelta la imagen para usarla como portada",
                this::alSoltarArchivos, this::alPegarImagen);

        setSize(1000, conRanking ? 820 : 770);
        setMinimumSize(new Dimension(900, conRanking ? 780 : 740));
        setLocationRelativeTo(getParent());
        actualizarPortada();
    }

    private JPanel crearTarjetaPortada() {
        TarjetaPanel tarjeta = new TarjetaPanel(PANEL, BORDE);
        tarjeta.setLayout(new BorderLayout(0, 12));
        tarjeta.setBorder(new EmptyBorder(16, 16, 16, 16));
        tarjeta.setPreferredSize(new Dimension(360, 100));

        tarjeta.add(portada, BorderLayout.CENTER);

        JPanel sur = new JPanel();
        sur.setOpaque(false);
        sur.setLayout(new BoxLayout(sur, BoxLayout.Y_AXIS));

        lblArchivo.setFont(fuente(Font.PLAIN, 15));
        lblArchivo.setForeground(TEXTO_SECUNDARIO);
        lblArchivo.setAlignmentX(Component.LEFT_ALIGNMENT);
        sur.add(lblArchivo);
        sur.add(Box.createVerticalStrut(10));

        BotonRedondo btnElegir = new BotonRedondo("Seleccionar imagen", Glifo.IMAGEN,
                PANEL_SECUNDARIO, HOVER_SECUNDARIO, BORDE);
        btnElegir.addActionListener(e -> elegirImagen());
        btnElegir.setToolTipText("También puedes arrastrar una imagen al formulario o pegarla con Ctrl+V");
        btnQuitarImagen.addActionListener(e -> setImagen(""));

        JPanel botones = new JPanel(new BorderLayout(12, 0));
        botones.setOpaque(false);
        botones.setAlignmentX(Component.LEFT_ALIGNMENT);
        botones.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        botones.add(btnElegir, BorderLayout.CENTER);
        btnQuitarImagen.setToolTipText("Quitar imagen");
        btnQuitarImagen.setIconTextGap(0);
        btnQuitarImagen.setPreferredSize(new Dimension(48, 48));
        botones.add(btnQuitarImagen, BorderLayout.EAST);
        sur.add(botones);

        tarjeta.add(sur, BorderLayout.SOUTH);
        return tarjeta;
    }

    private JPanel crearTarjetaDatos(String titulo, String textoGuardar, Glifo glifoGuardar, boolean conRanking) {
        TarjetaPanel tarjeta = new TarjetaPanel(PANEL, BORDE);
        tarjeta.setLayout(new BorderLayout(0, 14));
        tarjeta.setBorder(new EmptyBorder(18, 20, 18, 20));

        // ----- Titulo -----
        JPanel norte = new JPanel();
        norte.setOpaque(false);
        norte.setLayout(new BoxLayout(norte, BoxLayout.Y_AXIS));
        JLabel lblTitulo = titulo(titulo);
        lblTitulo.setAlignmentX(Component.LEFT_ALIGNMENT);
        norte.add(lblTitulo);
        norte.add(Box.createVerticalStrut(14));
        norte.add(separador());
        tarjeta.add(norte, BorderLayout.NORTH);

        // ----- Campos -----
        JPanel campos = new JPanel(new GridBagLayout());
        campos.setOpaque(false);
        int fila = 0;
        agregarFila(campos, fila++, "Nombre:", txtNombre);
        agregarFila(campos, fila++, "Tier:", slcTier);
        if (conRanking) {
            agregarFila(campos, fila++, "Ranking:", txtRank);
        }
        agregarFila(campos, fila++, "Finalizado en:", selFecha);
        txtHoras.setToolTipText("Horas que te tomó completarlo (opcional): solo números y una coma");
        FiltroHoras.instalar(txtHoras);
        agregarFila(campos, fila++, "Horas jugadas:", txtHoras);
        agregarFila(campos, fila++, "Platinado:",
                filaCheck(chkPlatinado, InsigniaPlatino.icono(26), "Platinado / 100%"));
        agregarFila(campos, fila++, "Rejugado:",
                filaCheck(chkRejugado, InsigniaRejugado.icono(26), "Rejugado: lo jugaste más de una vez"));
        // Relleno: empuja las filas hacia arriba
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = fila;
        c.weighty = 1;
        campos.add(Box.createGlue(), c);
        tarjeta.add(campos, BorderLayout.CENTER);

        // ----- Mensaje + botones -----
        JPanel sur = new JPanel();
        sur.setOpaque(false);
        sur.setLayout(new BoxLayout(sur, BoxLayout.Y_AXIS));

        lblMensaje.setFont(fuente(Font.PLAIN, 16));
        lblMensaje.setForeground(ROJO.brighter());
        lblMensaje.setAlignmentX(Component.LEFT_ALIGNMENT);
        sur.add(lblMensaje);
        sur.add(Box.createVerticalStrut(10));
        sur.add(separador());
        sur.add(Box.createVerticalStrut(14));

        BotonRedondo btnGuardar = new BotonRedondo(textoGuardar, glifoGuardar, ACENTO, ACENTO.brighter(), null);
        btnGuardar.addActionListener(e -> alGuardar());
        BotonRedondo btnCancelar = new BotonRedondo("Cancelar", Glifo.CRUZ, PANEL_SECUNDARIO, HOVER_SECUNDARIO, BORDE);
        btnCancelar.addActionListener(e -> dispose());
        getRootPane().setDefaultButton(btnGuardar);

        JPanel botones = new JPanel(new GridLayout(1, 2, 12, 0));
        botones.setOpaque(false);
        botones.setAlignmentX(Component.LEFT_ALIGNMENT);
        botones.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        botones.add(btnGuardar);
        botones.add(btnCancelar);
        sur.add(botones);

        tarjeta.add(sur, BorderLayout.SOUTH);
        return tarjeta;
    }

    /** Check (plain 18, cursor mano) con el icono que lo representa en la tier list a su derecha. */
    private static JPanel filaCheck(JCheckBox check, Icon icono, String tooltipIcono) {
        check.setFont(fuente(Font.PLAIN, 18));
        check.setForeground(TEXTO);
        check.setOpaque(false);
        check.setFocusPainted(false);
        check.setIconTextGap(10);
        check.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        JLabel lblIcono = new JLabel(icono);
        lblIcono.setToolTipText(tooltipIcono);
        JPanel fila = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        fila.setOpaque(false);
        fila.add(check);
        fila.add(Box.createHorizontalStrut(10));
        fila.add(lblIcono);
        return fila;
    }

    private static void agregarFila(JPanel panel, int fila, String titulo, JComponent campo) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = fila;
        c.insets = new Insets(8, 0, 8, 0);
        c.anchor = GridBagConstraints.WEST;

        c.gridx = 0;
        panel.add(etiquetaFila(titulo), c);

        c.gridx = 1;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        panel.add(campo, c);
    }

    private static JPanel separador() {
        JPanel linea = new JPanel();
        linea.setBackground(BORDE);
        linea.setPreferredSize(new Dimension(10, 1));
        linea.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        linea.setAlignmentX(Component.LEFT_ALIGNMENT);
        return linea;
    }

    // =====================================================================
    //  Acciones
    // =====================================================================
    private void alGuardar() {
        mostrarError(" ");
        if (!selFecha.esValida()) {
            mostrarError("La fecha no es valida: " + SelectorFecha.ayudaFormato());
            return;
        }
        if (guardar(txtNombre.getText(), slcTier.getSelectedItem(), txtRank.getText(), rutaImagen,
                selFecha.getFecha(), chkPlatinado.isSelected(), chkRejugado.isSelected(), txtHoras.getText())) {
            dispose();
        }
    }

    private void elegirImagen() {
        SystemFileChooser fc = new SystemFileChooser();
        fc.setDialogTitle("Selecciona la portada");
        String[] extensiones = RutasImagenes.EXTENSIONES.toArray(new String[0]);
        fc.addChoosableFileFilter(new SystemFileChooser.FileNameExtensionFilter(
                "Imagenes (*." + String.join(", *.", extensiones) + ")", extensiones));
        if (fc.showOpenDialog(this) != SystemFileChooser.APPROVE_OPTION) {
            return;
        }
        usarImagen(fc.getSelectedFile());
    }

    private void alSoltarArchivos(List<File> archivos) {
        if (archivos.size() != 1) {
            mostrarError("Arrastra una sola imagen");
            return;
        }
        File archivo = archivos.get(0);
        if (!archivo.isFile() || !RutasImagenes.esFormatoValido(archivo.getName())) {
            mostrarError("\"" + archivo.getName() + "\" no es una imagen valida (se aceptan "
                    + String.join(", ", RutasImagenes.EXTENSIONES) + ")");
            return;
        }
        usarImagen(archivo);
    }

    /**
     * Imagen pegada del portapapeles: se guarda en un PNG temporal para seguir el mismo camino
     * que un archivo elegido (al guardar, Sistema la copia a imgs/<nombre del juego>.png).
     */
    private void alPegarImagen(BufferedImage imagen) {
        try {
            Path temporal = Files.createTempFile("ListaDeJuegos-portada-", ".png");
            temporal.toFile().deleteOnExit();
            if (!ImageIO.write(imagen, "png", temporal.toFile())) {
                mostrarError("No se pudo usar la imagen pegada");
                return;
            }
            mostrarError(" ");
            setImagen(temporal.toString());
            imagenPegada = true;
            actualizarPortada();
        } catch (IOException ex) {
            mostrarError("No se pudo usar la imagen pegada: " + ex.getMessage());
        }
    }

    /** Usa 'archivo' como portada si se puede leer; si no, muestra el error. */
    private void usarImagen(File archivo) {
        if (leerImagen(archivo.getAbsolutePath()) == null) {
            mostrarError("No se pudo leer la imagen " + archivo.getName());
            return;
        }
        mostrarError(" ");
        setImagen(archivo.getAbsolutePath());
    }

    private void alCambiarNombre() {
        if (rutaImagen.isEmpty()) {
            actualizarPortada();
        }
    }

    private void actualizarPortada() {
        BufferedImage img = rutaImagen.isEmpty() ? null : leerImagen(rutaImagen);
        boolean tieneImagen = img != null;
        if (!tieneImagen) {
            String nombre = txtNombre.getText().isBlank() ? "?" : txtNombre.getText();
            img = PortadaPlaceholder.generar(nombre, 240, 320, 0);
        }
        portada.setImagen(img);
        if (!tieneImagen) {
            lblArchivo.setText("Sin imagen (se usará un placeholder)");
        } else {
            lblArchivo.setText(imagenPegada ? "Imagen pegada del portapapeles" : new File(rutaImagen).getName());
        }
        lblArchivo.setToolTipText(tieneImagen && !imagenPegada ? rutaImagen : null);
        btnQuitarImagen.setEnabled(tieneImagen);
        btnQuitarImagen.setVisible(tieneImagen);
    }

    private static BufferedImage leerImagen(String ruta) {
        try {
            return ImageIO.read(new File(ruta));
        } catch (IOException ex) {
            Logger.getLogger(VistaFormularioJuego.class.getName()).log(Level.WARNING, "No se pudo leer " + ruta, ex);
            return null;
        }
    }
}
