package Vistas;

import Modelo.Tier;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.BiFunction;
import java.util.function.Function;
import javax.swing.BoxLayout;
import javax.swing.JColorChooser;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.border.EmptyBorder;

import static Vistas.DialogoNombreLista.agregar;
import static Vistas.DialogoNombreLista.separador;
import static Vistas.Tema.*;

/**
 * Dialogos de la Tier List para crear, editar y eliminar tiers, con el estilo de
 * DialogoNombreLista (docs/UI.md): tarjeta con titulo e icono, el error debajo de los campos y
 * el dialogo abierto hasta que la accion sale bien o se cancela.
 */
final class DialogoTier extends JDialog {

    /** Paleta rapida: los colores clasicos de una tier list. "Personalizado..." abre el selector. */
    static final List<String> PALETA = List.of(
            "#FF7F7F", "#FFBF7F", "#FFDF7F", "#FFFF7F", "#BFFF7F", "#7FFF7F",
            "#7FFFFF", "#7FBFFF", "#7F7FFF", "#FF7FFF", "#BF7FBF", "#C8C8C8");

    private static final int LADO_MUESTRA = 34;

    private final JLabel lblError = new JLabel(" ");
    private boolean aceptado;

    private DialogoTier(Window owner, String titulo) {
        super(owner, titulo, ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        getRootPane().putClientProperty("JRootPane.titleBarHeight", 44);
        getContentPane().setBackground(FONDO);
        getContentPane().setLayout(new BorderLayout());
        ((JComponent) getContentPane()).setBorder(new EmptyBorder(14, 14, 14, 14));
        getRootPane().registerKeyboardAction(e -> dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        lblError.setFont(fuente(Font.PLAIN, 16));
        lblError.setForeground(ROJO.brighter());
    }

    // =====================================================================
    //  Crear / editar
    // =====================================================================

    /**
     * Pide nombre y color. 'accion' recibe (nombre, "#RRGGBB") y devuelve null si salio bien
     * (el dialogo se cierra) o el error a mostrar.
     *
     * @param tier el que se edita, o null para uno nuevo
     * @return true si se guardo
     */
    static boolean editar(Window owner, Tier tier, BiFunction<String, String, String> accion) {
        Objects.requireNonNull(accion, "accion");
        boolean nuevo = tier == null;
        DialogoTier d = new DialogoTier(owner, nuevo ? "Nuevo tier" : "Editar tier");
        d.construirEdicion(nuevo, tier, accion);
        d.setVisible(true);
        return d.aceptado;
    }

    private void construirEdicion(boolean nuevo, Tier tier, BiFunction<String, String, String> accion) {
        TarjetaPanel tarjeta = tarjeta(nuevo ? "Nuevo tier" : "Editar tier", nuevo ? Glifo.MAS : Glifo.LAPIZ, ACENTO);

        Vista vista = new Vista();
        JTextField campo = campoTexto("Por ejemplo S", null);
        campo.setText(nuevo ? "" : tier.getNombre());
        campo.setPreferredSize(new Dimension(300, 44));
        campo.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        SelectorColor colores = new SelectorColor(nuevo ? PALETA.get(PALETA.size() - 1) : tier.getColor(), vista);
        campo.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                vista.setNombre(campo.getText());
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                vista.setNombre(campo.getText());
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                vista.setNombre(campo.getText());
            }
        });
        vista.setNombre(campo.getText());

        JPanel formulario = new JPanel();
        formulario.setOpaque(false);
        formulario.setLayout(new BoxLayout(formulario, BoxLayout.Y_AXIS));
        agregar(formulario, etiqueta("Nombre (hasta " + Tier.MAX_NOMBRE + " caracteres)"), 8);
        agregar(formulario, campo, 16);
        agregar(formulario, etiqueta("Color de la etiqueta"), 8);
        agregar(formulario, colores, 0);

        JPanel columnaVista = new JPanel();
        columnaVista.setOpaque(false);
        columnaVista.setLayout(new BoxLayout(columnaVista, BoxLayout.Y_AXIS));
        agregar(columnaVista, etiqueta("Vista previa"), 8);
        agregar(columnaVista, vista, 0);

        JPanel cuerpo = new JPanel(new BorderLayout(24, 0));
        cuerpo.setOpaque(false);
        cuerpo.add(formulario, BorderLayout.CENTER);
        cuerpo.add(columnaVista, BorderLayout.EAST);
        agregar(tarjeta, cuerpo, 12);
        agregar(tarjeta, lblError, 12);
        agregar(tarjeta, separador(), 14);

        BotonRedondo guardar = new BotonRedondo(nuevo ? "Crear tier" : "Guardar cambios",
                nuevo ? Glifo.MAS : Glifo.CHECK, ACENTO, ACENTO.brighter(), null);
        guardar.addActionListener(e -> {
            String error = accion.apply(campo.getText(), colores.getColor());
            if (error == null) {
                aceptado = true;
                dispose();
            } else {
                lblError.setText(error.isBlank() ? " " : error);
                campo.requestFocusInWindow();
            }
        });
        getRootPane().setDefaultButton(guardar);
        agregar(tarjeta, botones(guardar, botonCancelar()), 0);

        terminar(tarjeta);
        SwingUtilities.invokeLater(() -> {
            campo.requestFocusInWindow();
            campo.selectAll();
        });
    }

    // =====================================================================
    //  Eliminar
    // =====================================================================

    /**
     * Confirma la eliminacion de 'tier'. Si tiene juegos se elige a que tier pasan (por defecto
     * el siguiente, o el anterior si es el ultimo). 'accion' recibe ese destino (null si el
     * tier esta vacio) y devuelve null si salio bien o el error a mostrar. Enter = Cancelar.
     *
     * @param tiers todos los tiers de la lista, en orden
     * @return true si se elimino
     */
    static boolean eliminar(Window owner, Tier tier, int juegos, List<Tier> tiers, Function<Tier, String> accion) {
        Objects.requireNonNull(accion, "accion");
        DialogoTier d = new DialogoTier(owner, "Eliminar tier");
        d.construirEliminar(tier, juegos, tiers, accion);
        d.setVisible(true);
        return d.aceptado;
    }

    private void construirEliminar(Tier tier, int juegos, List<Tier> tiers, Function<Tier, String> accion) {
        TarjetaPanel tarjeta = tarjeta("Eliminar tier", Glifo.BASURA, ROJO.brighter());
        String nombre = "<b>" + escaparHtml(tier.getNombre()) + "</b>";
        String texto = juegos == 0
                ? "El tier " + nombre + " está vacío y se eliminará de esta lista."
                : "El tier " + nombre + " tiene " + (juegos == 1 ? "1 juego" : juegos + " juegos")
                + ". Elige a qué tier pasan: se agregan al final, en el mismo orden.";
        JLabel lblTexto = new JLabel("<html><div style='width:420px'>" + texto + "</div></html>");
        lblTexto.setFont(fuente(Font.PLAIN, 17));
        lblTexto.setForeground(TEXTO_SECUNDARIO);
        agregar(tarjeta, lblTexto, 16);

        JComboBox<Tier> destino = combo();
        if (juegos > 0) {
            List<Tier> otros = new ArrayList<>(tiers);
            int i = otros.indexOf(tier);
            otros.remove(tier);
            for (Tier t : otros) {
                destino.addItem(t);
            }
            destino.setSelectedIndex(Math.min(i, otros.size() - 1));   // el de abajo, o el de arriba si era el ultimo
            destino.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
            agregar(tarjeta, etiqueta("Pasar sus juegos a"), 8);
            agregar(tarjeta, destino, 8);
        }
        agregar(tarjeta, lblError, 12);
        agregar(tarjeta, separador(), 14);

        BotonRedondo eliminar = new BotonRedondo("Eliminar tier", Glifo.BASURA, ROJO_OSCURO, HOVER_ROJO, ROJO);
        eliminar.addActionListener(e -> {
            String error = accion.apply(juegos > 0 ? (Tier) destino.getSelectedItem() : null);
            if (error == null) {
                aceptado = true;
                dispose();
            } else {
                lblError.setText(error.isBlank() ? " " : error);
            }
        });
        BotonRedondo cancelar = botonCancelar();
        getRootPane().setDefaultButton(cancelar);   // accion destructiva: Enter cancela
        agregar(tarjeta, botones(eliminar, cancelar), 0);
        terminar(tarjeta);
        SwingUtilities.invokeLater(cancelar::requestFocusInWindow);
    }

    // =====================================================================
    //  Piezas comunes
    // =====================================================================

    private TarjetaPanel tarjeta(String titulo, Glifo glifo, Color colorIcono) {
        TarjetaPanel tarjeta = new TarjetaPanel(PANEL, BORDE);
        tarjeta.setLayout(new BoxLayout(tarjeta, BoxLayout.Y_AXIS));
        tarjeta.setBorder(new EmptyBorder(18, 20, 18, 20));
        JLabel lblTitulo = Tema.titulo(titulo);
        lblTitulo.setIcon(new GlyphIcon(glifo, 26, colorIcono));
        lblTitulo.setIconTextGap(12);
        agregar(tarjeta, lblTitulo, 14);
        agregar(tarjeta, separador(), 14);
        return tarjeta;
    }

    private static JLabel etiqueta(String texto) {
        JLabel lbl = new JLabel(texto);
        lbl.setFont(fuente(Font.BOLD, 17));
        lbl.setForeground(TEXTO_SECUNDARIO);
        return lbl;
    }

    private BotonRedondo botonCancelar() {
        BotonRedondo cancelar = new BotonRedondo("Cancelar", Glifo.CRUZ, PANEL_SECUNDARIO, HOVER_SECUNDARIO, BORDE);
        cancelar.addActionListener(e -> dispose());
        return cancelar;
    }

    private static JPanel botones(JComponent principal, JComponent secundario) {
        JPanel botones = new JPanel(new GridLayout(1, 2, 12, 0));
        botones.setOpaque(false);
        botones.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        botones.add(principal);
        botones.add(secundario);
        return botones;
    }

    private void terminar(TarjetaPanel tarjeta) {
        getContentPane().add(tarjeta, BorderLayout.CENTER);
        pack();
        setResizable(false);
        setLocationRelativeTo(getOwner());
    }

    static String aHex(Color c) {
        return String.format(Locale.ROOT, "#%02X%02X%02X", c.getRed(), c.getGreen(), c.getBlue());
    }

    /** La etiqueta del tier tal como se vera en la Tier List (mismo tamano, letra y contraste). */
    private static final class Vista extends JComponent {
        private String nombre = "";
        private Color color = Color.GRAY;

        Vista() {
            Dimension d = new Dimension(PanelTierList.ANCHO_ETIQUETA, PanelTierList.ALTO_PORTADA + 10);
            setPreferredSize(d);
            setMinimumSize(d);
            setMaximumSize(d);
        }

        void setNombre(String nombre) {
            this.nombre = nombre == null ? "" : nombre.strip();
            repaint();
        }

        void setColor(Color color) {
            this.color = color;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g2.setColor(color);
                g2.fillRect(0, 0, getWidth(), getHeight());
                if (nombre.isEmpty()) {
                    return;
                }
                ImagenTierList.NombreTier ajustado = ImagenTierList.ajustarNombre(nombre, g2::getFontMetrics,
                        getWidth(), getHeight());
                g2.setFont(ajustado.fuente());
                g2.setColor(textoSobre(color));
                FontMetrics fm = g2.getFontMetrics();
                int y = (getHeight() - ajustado.lineas().size() * fm.getHeight()) / 2 + fm.getAscent();
                for (String linea : ajustado.lineas()) {
                    g2.drawString(linea, (getWidth() - fm.stringWidth(linea)) / 2, y);
                    y += fm.getHeight();
                }
            } finally {
                g2.dispose();
            }
        }
    }

    /** Muestras de la PALETA y un boton "Personalizado..." con el selector de color de Swing. */
    private final class SelectorColor extends JPanel {
        private final Vista vista;
        private final List<Muestra> muestras = new ArrayList<>();
        private final BotonRedondo personalizado;
        private String color;

        SelectorColor(String inicial, Vista vista) {
            this.vista = vista;
            setOpaque(false);
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            JPanel grilla = new JPanel(new GridLayout(2, PALETA.size() / 2, 8, 8));
            grilla.setOpaque(false);
            for (String hex : PALETA) {
                Muestra m = new Muestra(hex);
                muestras.add(m);
                grilla.add(m);
            }
            JPanel fila = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
            fila.setOpaque(false);
            fila.add(grilla);
            agregar(this, fila, 12);

            personalizado = new BotonRedondo("Personalizado...", Glifo.LAPIZ, PANEL_SECUNDARIO, HOVER_SECUNDARIO, BORDE);
            personalizado.setFont(fuente(Font.PLAIN, 16));
            personalizado.setPreferredSize(new Dimension(220, 38));
            personalizado.setMaximumSize(new Dimension(220, 38));
            personalizado.addActionListener(e -> elegirPersonalizado());
            agregar(this, personalizado, 0);
            setColor(inicial);
        }

        String getColor() {
            return color;
        }

        private void setColor(String hex) {
            color = hex.toUpperCase(Locale.ROOT);
            Color c = Color.decode(color);
            vista.setColor(c);
            boolean enPaleta = false;
            for (Muestra m : muestras) {
                m.repaint();
                enPaleta |= m.hex.equals(color);
            }
            // Un color fuera de la paleta se ve en el boton, que pasa a ser "el elegido"
            personalizado.setIcon(enPaleta ? new GlyphIcon(Glifo.LAPIZ, 20, null) : new PuntoIcono(c));
            personalizado.setText(enPaleta ? "Personalizado..." : "Personalizado " + color);
        }

        private void elegirPersonalizado() {
            Color elegido = JColorChooser.showDialog(DialogoTier.this, "Color del tier", Color.decode(color));
            if (elegido != null) {
                setColor(aHex(elegido));
            }
        }

        /** Un color de la paleta: cuadrado redondeado; el elegido con anillo ACENTO. */
        private final class Muestra extends JComponent {
            private final String hex;
            private boolean encima;

            Muestra(String hex) {
                this.hex = hex;
                setPreferredSize(new Dimension(LADO_MUESTRA, LADO_MUESTRA));
                setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                setToolTipText(hex);
                addMouseListener(new MouseAdapter() {
                    @Override
                    public void mouseClicked(MouseEvent e) {
                        setColor(hex);
                    }

                    @Override
                    public void mouseEntered(MouseEvent e) {
                        encima = true;
                        repaint();
                    }

                    @Override
                    public void mouseExited(MouseEvent e) {
                        encima = false;
                        repaint();
                    }
                });
            }

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                try {
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    boolean elegida = hex.equals(color);
                    int m = 4;
                    g2.setColor(Color.decode(hex));
                    g2.fillRoundRect(m, m, getWidth() - 2 * m, getHeight() - 2 * m, 8, 8);
                    if (elegida || encima) {
                        g2.setColor(elegida ? ACENTO : TEXTO_SECUNDARIO);
                        g2.setStroke(new BasicStroke(2f));
                        g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 12, 12);
                    }
                } finally {
                    g2.dispose();
                }
            }
        }
    }

    /** Punto de color para el boton "Personalizado". */
    private record PuntoIcono(Color color) implements javax.swing.Icon {
        @Override
        public void paintIcon(java.awt.Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(color);
            g2.fillOval(x, y, 16, 16);
            g2.setColor(TEXTO);
            g2.drawOval(x, y, 15, 15);
            g2.dispose();
        }

        @Override
        public int getIconWidth() {
            return 16;
        }

        @Override
        public int getIconHeight() {
            return 16;
        }
    }
}
