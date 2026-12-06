package Vistas;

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
import java.util.function.Function;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;

import static Vistas.Tema.*;

/**
 * Dialogo para ponerle nombre a una lista (nueva lista, primera lista, migrar o importar),
 * con el estilo de la app (docs/UI.md): tarjeta con titulo e icono, explicacion, campo de
 * nombre y el error debajo del campo en vez de en otra ventana.
 * <p>
 * La accion se ejecuta al aceptar: devuelve null si salio bien (el dialogo se cierra) o el
 * mensaje de error a mostrar (el dialogo sigue abierto para corregir el nombre).
 */
final class DialogoNombreLista extends JDialog {

    /** Como se cerro el dialogo. */
    enum Resultado { ACEPTADO, EXTRA, CANCELADO }

    /** Boton adicional opcional (por ejemplo "Importar lista" en la primera ejecucion). */
    record Extra(String texto, Glifo glifo) {
    }

    private static final int ANCHO_TEXTO = 470;

    private final JTextField campo = campoTexto("Por ejemplo 2025", Glifo.BIBLIOTECA);
    private final JLabel lblError = new JLabel(" ");
    private final Function<String, String> accion;
    private Resultado resultado = Resultado.CANCELADO;

    private DialogoNombreLista(Frame owner, String titulo, Glifo glifo, String descripcion, String valorInicial,
                               String textoAceptar, Glifo glifoAceptar, String textoCancelar, Extra extra,
                               Function<String, String> accion) {
        super(owner, titulo, true);
        this.accion = Objects.requireNonNull(accion, "accion");
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                cerrar(Resultado.CANCELADO);
            }
        });
        getRootPane().putClientProperty("JRootPane.titleBarHeight", 44);
        getContentPane().setBackground(FONDO);
        getContentPane().setLayout(new BorderLayout());
        ((JComponent) getContentPane()).setBorder(new EmptyBorder(14, 14, 14, 14));

        TarjetaPanel tarjeta = new TarjetaPanel(PANEL, BORDE);
        tarjeta.setLayout(new BoxLayout(tarjeta, BoxLayout.Y_AXIS));
        tarjeta.setBorder(new EmptyBorder(18, 20, 18, 20));

        JLabel lblTitulo = Tema.titulo(titulo);
        lblTitulo.setIcon(new GlyphIcon(glifo, 26, ACENTO));
        lblTitulo.setIconTextGap(12);
        agregar(tarjeta, lblTitulo, 14);
        agregar(tarjeta, separador(), 14);

        JLabel lblDescripcion = new JLabel("<html><div style='width:" + ANCHO_TEXTO + "px'>"
                + descripcion.replace("\n", "<br>") + "</div></html>");
        lblDescripcion.setFont(fuente(Font.PLAIN, 17));
        lblDescripcion.setForeground(TEXTO_SECUNDARIO);
        agregar(tarjeta, lblDescripcion, 16);

        JLabel lblCampo = new JLabel("Nombre de la lista");
        lblCampo.setFont(fuente(Font.BOLD, 17));
        lblCampo.setForeground(TEXTO_SECUNDARIO);
        agregar(tarjeta, lblCampo, 8);

        campo.setText(valorInicial == null ? "" : valorInicial);
        campo.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        agregar(tarjeta, campo, 8);

        lblError.setFont(fuente(Font.PLAIN, 16));
        lblError.setForeground(ROJO.brighter());
        agregar(tarjeta, lblError, 12);
        agregar(tarjeta, separador(), 14);

        BotonRedondo aceptar = new BotonRedondo(textoAceptar, glifoAceptar, ACENTO, ACENTO.brighter(), null);
        aceptar.addActionListener(e -> aceptar());
        getRootPane().setDefaultButton(aceptar);

        JPanel botones = new JPanel(new GridLayout(1, extra == null ? 2 : 3, 12, 0));
        botones.setOpaque(false);
        botones.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        botones.add(aceptar);
        if (extra != null) {
            BotonRedondo btnExtra = new BotonRedondo(extra.texto(), extra.glifo(),
                    PANEL_SECUNDARIO, HOVER_SECUNDARIO, BORDE);
            btnExtra.addActionListener(e -> cerrar(Resultado.EXTRA));
            botones.add(btnExtra);
        }
        BotonRedondo cancelar = new BotonRedondo(textoCancelar, Glifo.CRUZ, PANEL_SECUNDARIO, HOVER_SECUNDARIO, BORDE);
        cancelar.addActionListener(e -> cerrar(Resultado.CANCELADO));
        botones.add(cancelar);
        agregar(tarjeta, botones, 0);

        getContentPane().add(tarjeta, BorderLayout.CENTER);
        getRootPane().registerKeyboardAction(e -> cerrar(Resultado.CANCELADO),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);

        pack();
        setResizable(false);
        setLocationRelativeTo(owner);
        SwingUtilities.invokeLater(() -> {
            campo.requestFocusInWindow();
            campo.selectAll();
        });
    }

    /**
     * Muestra el dialogo y espera a que se cierre.
     *
     * @param extra boton adicional (puede ser null); si se pulsa devuelve EXTRA sin ejecutar la accion
     * @param accion recibe el nombre escrito; devuelve null si salio bien o el error a mostrar
     */
    static Resultado mostrar(Frame owner, String titulo, Glifo glifo, String descripcion, String valorInicial,
                             String textoAceptar, Glifo glifoAceptar, String textoCancelar, Extra extra,
                             Function<String, String> accion) {
        DialogoNombreLista d = new DialogoNombreLista(owner, titulo, glifo, descripcion, valorInicial,
                textoAceptar, glifoAceptar, textoCancelar, extra, accion);
        d.setVisible(true);
        return d.resultado;
    }

    private void aceptar() {
        String error = accion.apply(campo.getText());
        if (error == null) {
            cerrar(Resultado.ACEPTADO);
        } else {
            lblError.setText(error.isBlank() ? " " : error);
            campo.requestFocusInWindow();
            campo.selectAll();
        }
    }

    private void cerrar(Resultado r) {
        resultado = r;
        dispose();
    }

    /** Agrega 'c' alineado a la izquierda y deja 'espacioDebajo' px. Tambien lo usa DialogoTier. */
    static void agregar(JPanel panel, JComponent c, int espacioDebajo) {
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(c);
        if (espacioDebajo > 0) {
            panel.add(Box.createVerticalStrut(espacioDebajo));
        }
    }

    /** Linea de 1 px en BORDE. */
    static JPanel separador() {
        JPanel linea = new JPanel();
        linea.setBackground(BORDE);
        linea.setBorder(BorderFactory.createEmptyBorder());
        linea.setPreferredSize(new Dimension(10, 1));
        linea.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        return linea;
    }
}
