package Vistas;

import Controladores.ActualizacionController;
import Controladores.IVistaActualizacion;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Frame;
import java.awt.GridLayout;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.Objects;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;

import static Vistas.Tema.*;

/**
 * Dialogo de actualizacion (docs/UI.md): una tarjeta que va cambiando de estado. Buscando
 * (spinner), sin novedades, version nueva disponible (pregunta), progreso de la descarga,
 * reiniciando y error.
 */
final class DialogoActualizacion extends JDialog implements IVistaActualizacion {

    private static final int ANCHO_TEXTO = 470;
    private static final int ESPERA_CIERRE_MS = 900;

    private final ActualizacionController controller;
    private final Frame owner;
    private final JLabel lblTitulo = Tema.titulo("Actualizaciones");
    private final JPanel cuerpo = new JPanel();
    private final JPanel botones = new JPanel(new GridLayout(1, 0, 12, 0));
    /** Cerrar la ventana (X o Escape) cancela lo que este en curso; false mientras se instala. */
    private boolean cerrable = true;
    // Estado de progreso: se reutiliza entre avisos para no reconstruir la tarjeta en cada paquete
    private JLabel lblProgreso;
    private JProgressBar barra;
    private BotonRedondo btnCancelarProgreso;

    private DialogoActualizacion(Frame owner, ActualizacionController controller) {
        super(owner, "Actualizaciones", true);
        this.owner = owner;
        this.controller = Objects.requireNonNull(controller, "controller");
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                cerrarDialogo();
            }
        });
        getRootPane().putClientProperty("JRootPane.titleBarHeight", 44);
        getContentPane().setBackground(FONDO);
        getContentPane().setLayout(new BorderLayout());
        ((JComponent) getContentPane()).setBorder(new EmptyBorder(14, 14, 14, 14));

        TarjetaPanel tarjeta = new TarjetaPanel(PANEL, BORDE);
        tarjeta.setLayout(new BoxLayout(tarjeta, BoxLayout.Y_AXIS));
        tarjeta.setBorder(new EmptyBorder(18, 20, 18, 20));

        lblTitulo.setIcon(new GlyphIcon(Glifo.ACTUALIZAR, 26, ACENTO));
        lblTitulo.setIconTextGap(12);
        DialogoNombreLista.agregar(tarjeta, lblTitulo, 14);
        DialogoNombreLista.agregar(tarjeta, DialogoNombreLista.separador(), 16);

        cuerpo.setOpaque(false);
        cuerpo.setLayout(new BoxLayout(cuerpo, BoxLayout.Y_AXIS));
        DialogoNombreLista.agregar(tarjeta, cuerpo, 16);
        DialogoNombreLista.agregar(tarjeta, DialogoNombreLista.separador(), 14);

        botones.setOpaque(false);
        botones.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        DialogoNombreLista.agregar(tarjeta, botones, 0);

        getContentPane().add(tarjeta, BorderLayout.CENTER);
        getRootPane().registerKeyboardAction(e -> cerrarDialogo(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        setResizable(false);
    }

    /** Boton "Buscar actualizaciones": abre el dialogo buscando. */
    static void buscar(Frame owner, ActualizacionController controller) {
        DialogoActualizacion d = new DialogoActualizacion(owner, controller);
        controller.buscar(d);
        d.setVisible(true);
    }

    /** Aviso automatico: abre el dialogo con la version ya encontrada. */
    static void mostrarDisponible(Frame owner, ActualizacionController controller) {
        DialogoActualizacion d = new DialogoActualizacion(owner, controller);
        controller.mostrarDisponible(d);
        d.setVisible(true);
    }

    // =====================================================================
    //  IVistaActualizacion
    // =====================================================================

    @Override
    public void mostrarBuscando() {
        Spinner spinner = new Spinner(56);
        spinner.setAlignmentX(Component.CENTER_ALIGNMENT);
        JPanel centro = new JPanel();
        centro.setOpaque(false);
        centro.setLayout(new BoxLayout(centro, BoxLayout.Y_AXIS));
        centro.add(spinner);
        centro.add(Box.createVerticalStrut(14));
        JLabel texto = new JLabel("Buscando actualizaciones…", SwingConstants.CENTER);
        texto.setFont(fuente(Font.PLAIN, 18));
        texto.setForeground(TEXTO_SECUNDARIO);
        texto.setAlignmentX(Component.CENTER_ALIGNMENT);
        centro.add(texto);
        centro.setPreferredSize(new Dimension(ANCHO_TEXTO, centro.getPreferredSize().height + 12));
        mostrar("Buscando actualizaciones", true, centro, cancelar());
    }

    @Override
    public void mostrarSinNovedades(String versionInstalada) {
        mostrar("Ya estás al día", true, parrafo("Tienes la última versión (" + versionInstalada + ")."),
                principal("Cerrar", Glifo.CHECK, this::dispose));
    }

    @Override
    public void mostrarDisponible(String versionNueva, String versionInstalada, String notas) {
        JPanel contenido = new JPanel();
        contenido.setOpaque(false);
        contenido.setLayout(new BoxLayout(contenido, BoxLayout.Y_AXIS));
        DialogoNombreLista.agregar(contenido, parrafo("Hay una versión nueva: " + versionNueva
                + " (tienes la " + versionInstalada + ").\n¿Quieres actualizar ahora? La aplicación se cerrará "
                + "y volverá a abrirse sola. Tus listas e imágenes no se tocan."), notas.isBlank() ? 0 : 14);
        if (!notas.isBlank()) {
            JLabel lblNotas = new JLabel("Novedades");
            lblNotas.setFont(fuente(Font.BOLD, 17));
            lblNotas.setForeground(TEXTO_SECUNDARIO);
            DialogoNombreLista.agregar(contenido, lblNotas, 8);
            DialogoNombreLista.agregar(contenido, areaNotas(notas), 0);
        }
        BotonRedondo actualizar = principal("Actualizar", Glifo.ACTUALIZAR, () -> controller.actualizar(this));
        BotonRedondo ahoraNo = secundario("Ahora no", Glifo.CRUZ, this::dispose);
        mostrar("Versión " + versionNueva + " disponible", true, contenido, actualizar, ahoraNo);
        getRootPane().setDefaultButton(ahoraNo);
    }

    @Override
    public void mostrarProgreso(String texto, int porcentaje, boolean cancelable) {
        if (barra == null) {
            JLabel etiqueta = new JLabel(texto);
            etiqueta.setFont(fuente(Font.PLAIN, 17));
            etiqueta.setForeground(TEXTO_SECUNDARIO);
            JProgressBar nueva = new JProgressBar(0, 100);
            nueva.setForeground(ACENTO);
            nueva.setBackground(BORDE);
            nueva.setBorder(BorderFactory.createEmptyBorder());
            nueva.setPreferredSize(new Dimension(ANCHO_TEXTO, 10));
            nueva.setMaximumSize(new Dimension(Integer.MAX_VALUE, 10));
            JPanel contenido = new JPanel();
            contenido.setOpaque(false);
            contenido.setLayout(new BoxLayout(contenido, BoxLayout.Y_AXIS));
            DialogoNombreLista.agregar(contenido, etiqueta, 12);
            DialogoNombreLista.agregar(contenido, nueva, 4);
            BotonRedondo cancelar = cancelar();
            mostrar("Actualizando", true, contenido, cancelar);
            lblProgreso = etiqueta;
            barra = nueva;
            btnCancelarProgreso = cancelar;
        }
        lblProgreso.setText(texto);
        barra.setIndeterminate(porcentaje < 0);
        if (porcentaje >= 0) {
            barra.setValue(porcentaje);
        }
        cerrable = cancelable;
        btnCancelarProgreso.setEnabled(cancelable);
    }

    @Override
    public void mostrarReiniciando() {
        mostrar("Reiniciando", false, parrafo("Todo listo. La aplicación se cerrará y volverá a abrirse "
                + "con la versión nueva en unos segundos."));
    }

    @Override
    public void mostrarError(String mensaje) {
        JLabel texto = parrafo(mensaje);
        texto.setForeground(ROJO.brighter());
        mostrar("No se pudo actualizar", true, texto, principal("Cerrar", Glifo.CHECK, this::dispose));
    }

    @Override
    public void cerrarAplicacion() {
        // Una pausa para que se lea el aviso; los datos ya se guardaron
        Timer salir = new Timer(ESPERA_CIERRE_MS, e -> {
            dispose();
            owner.dispose();
            System.exit(0);
        });
        salir.setRepeats(false);
        salir.start();
    }

    // =====================================================================
    //  Construccion de cada estado
    // =====================================================================

    /** Cambia de estado. El de progreso guarda su barra despues de llamar a este metodo. */
    private void mostrar(String titulo, boolean sePuedeCerrar, JComponent contenido, BotonRedondo... acciones) {
        barra = null;
        cerrable = sePuedeCerrar;
        lblTitulo.setText(titulo);
        cuerpo.removeAll();
        cuerpo.add(contenido);
        botones.removeAll();
        for (BotonRedondo b : acciones) {
            botones.add(b);
        }
        botones.setVisible(acciones.length > 0);
        getRootPane().setDefaultButton(acciones.length > 0 ? acciones[0] : null);
        cuerpo.revalidate();
        botones.revalidate();
        pack();
        setLocationRelativeTo(owner);
        repaint();
    }

    private void cerrarDialogo() {
        if (!cerrable) {
            return;
        }
        controller.cancelar();
        dispose();
    }

    private BotonRedondo cancelar() {
        return secundario("Cancelar", Glifo.CRUZ, this::cerrarDialogo);
    }

    private static BotonRedondo principal(String texto, Glifo glifo, Runnable accion) {
        BotonRedondo b = new BotonRedondo(texto, glifo, ACENTO, ACENTO.brighter(), null);
        b.addActionListener(e -> accion.run());
        return b;
    }

    private static BotonRedondo secundario(String texto, Glifo glifo, Runnable accion) {
        BotonRedondo b = new BotonRedondo(texto, glifo, PANEL_SECUNDARIO, HOVER_SECUNDARIO, BORDE);
        b.addActionListener(e -> accion.run());
        return b;
    }

    /** Texto plain 17 TEXTO_SECUNDARIO con ancho fijo (salta de linea solo). */
    private static JLabel parrafo(String texto) {
        JLabel lbl = new JLabel("<html><div style='width:" + ANCHO_TEXTO + "px'>"
                + escaparHtml(texto).replace("\n", "<br>") + "</div></html>");
        lbl.setFont(fuente(Font.PLAIN, 17));
        lbl.setForeground(TEXTO_SECUNDARIO);
        return lbl;
    }

    /** Notas del release tal cual (texto plano, sin HTML), con scroll si son largas. */
    private static JScrollPane areaNotas(String notas) {
        JTextArea area = new JTextArea(notas);
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(fuente(Font.PLAIN, 15));
        area.setForeground(TEXTO);
        area.setBackground(FONDO);
        area.setBorder(new EmptyBorder(10, 12, 10, 12));
        area.setCaretPosition(0);
        JScrollPane scroll = new JScrollPane(area);
        scroll.setBorder(BorderFactory.createLineBorder(BORDE));
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.setPreferredSize(new Dimension(ANCHO_TEXTO + 30, 180));
        scroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, 180));
        return scroll;
    }
}
