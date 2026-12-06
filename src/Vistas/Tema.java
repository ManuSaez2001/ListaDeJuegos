package Vistas;

import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Insets;
import javax.swing.DefaultListCellRenderer;
import javax.swing.Icon;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;

/** Paleta, fuentes y estilos compartidos por todas las vistas (ver docs/UI.md). */
public final class Tema {

    public static final Color FONDO = new Color(18, 20, 32);
    public static final Color PANEL = new Color(25, 28, 43);
    public static final Color PANEL_SECUNDARIO = new Color(33, 37, 55);
    public static final Color HOVER_SECUNDARIO = new Color(45, 50, 72);
    public static final Color SELECCION = new Color(65, 61, 120);
    public static final Color ACENTO = new Color(123, 97, 255);
    public static final Color TEXTO = new Color(235, 237, 248);
    public static final Color TEXTO_SECUNDARIO = new Color(160, 166, 190);
    public static final Color ROJO = new Color(190, 55, 75);
    public static final Color ROJO_OSCURO = new Color(95, 32, 45);
    public static final Color HOVER_ROJO = new Color(125, 40, 58);
    public static final Color BORDE = new Color(48, 52, 73);
    public static final String ESTILO_ITEM_MENU = "selectionBackground:#7B61FF;selectionForeground:#FFFFFF";

    public static final String FUENTE = "Segoe UI";

    private static final String ESTILO_COMBO = "popupBackground:#191C2B;buttonBackground:#121420;"
            + "buttonEditableBackground:#121420;focusedBackground:#121420;buttonFocusedBackground:#121420;"
            + "buttonArrowColor:#A0A6BE;buttonHoverArrowColor:#EBEDF8;buttonSeparatorColor:#303449";

    /** Margen interior de campos y combos: que texto e iconos no toquen el borde redondeado. */
    public static final Insets PADDING_CAMPO = new Insets(0, 14, 0, 14);
    private static final String ESTILO_CAMPO = "iconTextGap:10";
    /** Separacion entre el borde y el icono de un campo (el texto queda a la misma altura que sin icono + icono). */
    private static final int MARGEN_ICONO = 12;

    private Tema() {
    }

    public static Font fuente(int estilo, int tamano) {
        return new Font(FUENTE, estilo, tamano);
    }

    /** Campo de texto como el buscador de la lista. 'icono' puede ser null. */
    public static JTextField campoTexto(String placeholder, Glifo icono) {
        JTextField campo = new JTextField();
        campo.setFont(fuente(Font.PLAIN, 18));
        campo.setBackground(FONDO);
        campo.setForeground(TEXTO);
        campo.setCaretColor(TEXTO);
        campo.setPreferredSize(new Dimension(100, 44));
        campo.putClientProperty("JTextField.placeholderText", placeholder);
        estilizarCampo(campo, icono == null ? null : new GlyphIcon(icono, 18, TEXTO_SECUNDARIO));
        return campo;
    }

    /**
     * Bordes redondeados, contorno y margen interior comunes a todos los campos de texto.
     * FlatLaf solo aplica el padding al texto, asi que el icono lleva su propio margen
     * (y entonces el texto ya no necesita margen izquierdo extra).
     */
    public static void estilizarCampo(JTextField campo, Icon iconoIzquierdo) {
        campo.putClientProperty("JComponent.roundRect", true);
        campo.putClientProperty("JComponent.outline", BORDE);
        campo.putClientProperty("FlatLaf.style", ESTILO_CAMPO);
        if (iconoIzquierdo == null) {
            campo.putClientProperty("JTextField.padding", PADDING_CAMPO);
        } else {
            campo.putClientProperty("JTextField.leadingIcon", conMargenIzquierdo(iconoIzquierdo, MARGEN_ICONO));
            campo.putClientProperty("JTextField.padding",
                    new Insets(PADDING_CAMPO.top, 0, PADDING_CAMPO.bottom, PADDING_CAMPO.right));
        }
    }

    private static Icon conMargenIzquierdo(Icon icono, int margen) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                icono.paintIcon(c, g, x + margen, y);
            }

            @Override
            public int getIconWidth() {
                return icono.getIconWidth() + margen;
            }

            @Override
            public int getIconHeight() {
                return icono.getIconHeight();
            }
        };
    }

    /** Combo con los colores del campo de texto; seleccion del popup en ACENTO. */
    public static <T> JComboBox<T> combo() {
        JComboBox<T> combo = new JComboBox<>();
        combo.setFont(fuente(Font.PLAIN, 18));
        combo.setBackground(FONDO);
        combo.setForeground(TEXTO);
        combo.setPreferredSize(new Dimension(100, 44));
        combo.putClientProperty("JComponent.roundRect", true);
        combo.putClientProperty("JComponent.outline", BORDE);
        combo.putClientProperty("FlatLaf.style", ESTILO_COMBO);
        combo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                setFont(fuente(Font.PLAIN, 18));
                boolean enPopup = index >= 0;
                // index -1 = valor mostrado en el propio combo: mismo margen que los campos
                setBorder(enPopup ? new EmptyBorder(6, 14, 6, 14)
                        : new EmptyBorder(0, PADDING_CAMPO.left + 6, 0, 4));
                setOpaque(enPopup);
                setBackground(isSelected && enPopup ? ACENTO : PANEL);
                setForeground(isSelected && enPopup ? Color.WHITE : TEXTO);
                return this;
            }
        });
        return combo;
    }

    /** Etiqueta de fila ("Nombre:", "Tier:"...) como en el detalle de la lista. */
    public static JLabel etiquetaFila(String texto) {
        JLabel lbl = new JLabel(texto);
        lbl.setFont(fuente(Font.BOLD, 20));
        lbl.setForeground(TEXTO_SECUNDARIO);
        lbl.setPreferredSize(new Dimension(170, 36));
        return lbl;
    }

    /**
     * Negro o blanco: el que mas contraste tenga sobre 'fondo' (luminancia relativa de WCAG).
     * Para el texto sobre el color de un tier, que elige el usuario.
     */
    public static Color textoSobre(Color fondo) {
        double l = luminancia(fondo);
        double contrasteNegro = (l + 0.05) / 0.05;
        double contrasteBlanco = 1.05 / (l + 0.05);
        return contrasteNegro >= contrasteBlanco ? Color.BLACK : Color.WHITE;
    }

    private static double luminancia(Color c) {
        return 0.2126 * canalLineal(c.getRed()) + 0.7152 * canalLineal(c.getGreen())
                + 0.0722 * canalLineal(c.getBlue());
    }

    private static double canalLineal(int valor) {
        double v = valor / 255.0;
        return v <= 0.04045 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4);
    }

    /** Texto del usuario (p. ej. el nombre de un tier) listo para ir dentro de una etiqueta HTML. */
    public static String escaparHtml(String texto) {
        return texto.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }

    /** Titulo de seccion / valor destacado. */
    public static JLabel titulo(String texto) {
        JLabel lbl = new JLabel(texto);
        lbl.setFont(fuente(Font.BOLD, 26));
        lbl.setForeground(TEXTO);
        return lbl;
    }
}
