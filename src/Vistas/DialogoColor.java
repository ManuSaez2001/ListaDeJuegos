package Vistas;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LinearGradientPaint;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.util.regex.Pattern;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

import static Vistas.DialogoNombreLista.agregar;
import static Vistas.DialogoNombreLista.separador;
import static Vistas.Tema.*;

/**
 * Selector de color personalizado del tier, con el estilo de la app (docs/UI.md) en lugar del
 * JColorChooser de Swing: cuadro de saturacion/brillo, barra de tono, codigo #RRGGBB editable
 * y la vista previa de la etiqueta con el nombre del tier.
 */
final class DialogoColor extends JDialog {

    private static final Pattern HEX = Pattern.compile("#?[0-9A-Fa-f]{6}");
    private static final int ANCHO_CUADRO = 260;
    private static final int ALTO_SELECTOR = 200;
    private static final int ANCHO_TONO = 22;
    private static final int ARCO = 12;

    /** Color elegido en HSB (0..1). */
    private float tono;
    private float saturacion;
    private float brillo;

    private final CuadroSaturacion cuadro = new CuadroSaturacion();
    private final BarraTono barra = new BarraTono();
    private final VistaPreviaTier vista = new VistaPreviaTier();
    private final JTextField campoHex = campoTexto("#RRGGBB", null);
    private final JLabel lblError = new JLabel(" ");
    private final BotonRedondo usar = new BotonRedondo("Usar este color", Glifo.CHECK, ACENTO, ACENTO.brighter(), null);
    /** Evita que actualizar el campo desde el selector se lea como texto escrito. */
    private boolean actualizandoCampo;
    private String resultado;

    private DialogoColor(Window owner, String colorInicial, String nombreTier) {
        super(owner, "Color personalizado", ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        getRootPane().putClientProperty("JRootPane.titleBarHeight", 44);
        getContentPane().setBackground(FONDO);
        getContentPane().setLayout(new BorderLayout());
        ((JComponent) getContentPane()).setBorder(new EmptyBorder(14, 14, 14, 14));
        getRootPane().registerKeyboardAction(e -> dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);

        TarjetaPanel tarjeta = new TarjetaPanel(PANEL, BORDE);
        tarjeta.setLayout(new BoxLayout(tarjeta, BoxLayout.Y_AXIS));
        tarjeta.setBorder(new EmptyBorder(18, 20, 18, 20));
        JLabel titulo = Tema.titulo("Color personalizado");
        titulo.setIcon(new GlyphIcon(Glifo.PALETA, 26, ACENTO));
        titulo.setIconTextGap(12);
        agregar(tarjeta, titulo, 14);
        agregar(tarjeta, separador(), 16);

        // Izquierda: cuadro + barra de tono. Derecha: vista previa y codigo.
        JPanel selector = new JPanel(new BorderLayout(12, 0));
        selector.setOpaque(false);
        selector.add(cuadro, BorderLayout.CENTER);
        selector.add(barra, BorderLayout.EAST);

        vista.setNombre(nombreTier == null || nombreTier.isBlank() ? "Tier" : nombreTier);
        campoHex.setPreferredSize(new Dimension(PanelTierList.ANCHO_ETIQUETA, 44));
        campoHex.setMaximumSize(new Dimension(PanelTierList.ANCHO_ETIQUETA, 44));
        campoHex.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                leerCampo();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                leerCampo();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                leerCampo();
            }
        });

        JPanel derecha = new JPanel();
        derecha.setOpaque(false);
        derecha.setLayout(new BoxLayout(derecha, BoxLayout.Y_AXIS));
        agregar(derecha, DialogoTier.etiqueta("Vista previa"), 8);
        agregar(derecha, vista, 16);
        agregar(derecha, DialogoTier.etiqueta("Código"), 8);
        agregar(derecha, campoHex, 0);

        JPanel cuerpo = new JPanel(new BorderLayout(24, 0));
        cuerpo.setOpaque(false);
        cuerpo.add(selector, BorderLayout.CENTER);
        cuerpo.add(derecha, BorderLayout.EAST);
        agregar(tarjeta, cuerpo, 10);

        lblError.setFont(fuente(Font.PLAIN, 16));
        lblError.setForeground(ROJO.brighter());
        agregar(tarjeta, lblError, 10);
        agregar(tarjeta, separador(), 14);

        usar.addActionListener(e -> {
            resultado = hex();
            dispose();
        });
        BotonRedondo cancelar = new BotonRedondo("Cancelar", Glifo.CRUZ, PANEL_SECUNDARIO, HOVER_SECUNDARIO, BORDE);
        cancelar.addActionListener(e -> dispose());
        getRootPane().setDefaultButton(usar);
        agregar(tarjeta, DialogoTier.botones(usar, cancelar), 0);

        ponerColor(Color.decode(colorInicial));
        getContentPane().add(tarjeta, BorderLayout.CENTER);
        pack();
        setResizable(false);
        setLocationRelativeTo(owner);
        SwingUtilities.invokeLater(() -> {
            campoHex.requestFocusInWindow();
            campoHex.selectAll();
        });
    }

    /**
     * Muestra el selector y espera a que se cierre.
     *
     * @param colorInicial "#RRGGBB" con el que empieza
     * @param nombreTier   para la vista previa de la etiqueta
     * @return el color elegido ("#RRGGBB") o null si se cancelo
     */
    static String elegir(Window owner, String colorInicial, String nombreTier) {
        DialogoColor d = new DialogoColor(owner, colorInicial, nombreTier);
        d.setVisible(true);
        return d.resultado;
    }

    private String hex() {
        return DialogoTier.aHex(new Color(Color.HSBtoRGB(tono, saturacion, brillo)));
    }

    private void ponerColor(Color c) {
        float[] hsb = Color.RGBtoHSB(c.getRed(), c.getGreen(), c.getBlue(), null);
        tono = hsb[0];
        saturacion = hsb[1];
        brillo = hsb[2];
        cambio(true);
    }

    /** El color cambio: repinta todo y, si viene del selector, escribe el codigo. */
    private void cambio(boolean actualizarCampo) {
        cuadro.repaint();
        barra.repaint();
        vista.setColor(new Color(Color.HSBtoRGB(tono, saturacion, brillo)));
        if (actualizarCampo) {
            actualizandoCampo = true;
            campoHex.setText(hex());
            actualizandoCampo = false;
            marcarError(false);
        }
    }

    /** Texto escrito en el campo: si es un color valido se aplica; si no, se avisa debajo. */
    private void leerCampo() {
        if (actualizandoCampo) {
            return;
        }
        String texto = campoHex.getText().strip();
        if (!HEX.matcher(texto).matches()) {
            marcarError(true);
            return;
        }
        marcarError(false);
        Color c = Color.decode(texto.startsWith("#") ? texto : "#" + texto);
        float[] hsb = Color.RGBtoHSB(c.getRed(), c.getGreen(), c.getBlue(), null);
        tono = hsb[0];
        saturacion = hsb[1];
        brillo = hsb[2];
        cambio(false);
    }

    /** Con un codigo invalido no se puede aceptar: se usaria un color distinto del escrito. */
    private void marcarError(boolean error) {
        campoHex.putClientProperty("JComponent.outline", error ? "error" : null);
        usar.setEnabled(!error);
        lblError.setText(error ? "Escribe el color como #RRGGBB (por ejemplo #7F7FFF)" : " ");
    }

    private static Shape forma(JComponent c) {
        return new RoundRectangle2D.Float(0.5f, 0.5f, c.getWidth() - 1f, c.getHeight() - 1f, ARCO, ARCO);
    }

    /** Marcador: circulo blanco con contorno oscuro, visible sobre cualquier color. */
    private static void dibujarMarcador(Graphics2D g2, float x, float y, float diametro) {
        Ellipse2D circulo = new Ellipse2D.Float(x - diametro / 2, y - diametro / 2, diametro, diametro);
        g2.setStroke(new BasicStroke(4f));
        g2.setColor(new Color(0, 0, 0, 140));
        g2.draw(circulo);
        g2.setStroke(new BasicStroke(2f));
        g2.setColor(Color.WHITE);
        g2.draw(circulo);
    }

    private abstract static class Arrastrable extends JComponent {
        Arrastrable(int ancho, int alto) {
            setPreferredSize(new Dimension(ancho, alto));
            setCursor(Cursor.getPredefinedCursor(Cursor.CROSSHAIR_CURSOR));
            MouseAdapter raton = new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    elegir(e.getX(), e.getY());
                }

                @Override
                public void mouseDragged(MouseEvent e) {
                    elegir(e.getX(), e.getY());
                }
            };
            addMouseListener(raton);
            addMouseMotionListener(raton);
        }

        abstract void elegir(int x, int y);

        static float limitar(float v) {
            return Math.max(0f, Math.min(1f, v));
        }
    }

    /** Saturacion de izquierda (0) a derecha (1) y brillo de abajo (0) a arriba (1), para el tono actual. */
    private final class CuadroSaturacion extends Arrastrable {
        CuadroSaturacion() {
            super(ANCHO_CUADRO, ALTO_SELECTOR);
        }

        @Override
        void elegir(int x, int y) {
            saturacion = limitar((float) x / Math.max(1, getWidth() - 1));
            brillo = 1f - limitar((float) y / Math.max(1, getHeight() - 1));
            cambio(true);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Shape forma = forma(this);
                int w = getWidth();
                int h = getHeight();
                g2.setPaint(new GradientPaint(0, 0, Color.WHITE, w, 0, new Color(Color.HSBtoRGB(tono, 1f, 1f))));
                g2.fill(forma);
                g2.setPaint(new GradientPaint(0, 0, new Color(0, 0, 0, 0), 0, h, Color.BLACK));
                g2.fill(forma);
                g2.setColor(BORDE);
                g2.setStroke(new BasicStroke(1f));
                g2.draw(forma);
                dibujarMarcador(g2, saturacion * (w - 1), (1f - brillo) * (h - 1), 14);
            } finally {
                g2.dispose();
            }
        }
    }

    /** Tono de arriba (rojo, 0) a abajo (rojo otra vez, 1). */
    private final class BarraTono extends Arrastrable {
        BarraTono() {
            super(ANCHO_TONO, ALTO_SELECTOR);
        }

        @Override
        void elegir(int x, int y) {
            tono = limitar((float) y / Math.max(1, getHeight() - 1));
            cambio(true);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                float[] pasos = {0f, 1f / 6, 2f / 6, 3f / 6, 4f / 6, 5f / 6, 1f};
                Color[] colores = new Color[pasos.length];
                for (int i = 0; i < pasos.length; i++) {
                    colores[i] = new Color(Color.HSBtoRGB(pasos[i], 1f, 1f));
                }
                Shape forma = forma(this);
                g2.setPaint(new LinearGradientPaint(0, 0, 0, getHeight(), pasos, colores));
                g2.fill(forma);
                g2.setColor(BORDE);
                g2.setStroke(new BasicStroke(1f));
                g2.draw(forma);
                dibujarMarcador(g2, getWidth() / 2f, tono * (getHeight() - 1), getWidth() - 6);
            } finally {
                g2.dispose();
            }
        }
    }
}
