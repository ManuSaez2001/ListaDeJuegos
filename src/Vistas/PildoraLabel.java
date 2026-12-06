package Vistas;

import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

import static Vistas.Imagenes.*;
import static Vistas.Tema.*;

/** Etiqueta con forma de pildora (tier), con un punto del color del tier delante. */
class PildoraLabel extends JLabel {
    private static final int LADO_PUNTO = 14;

    PildoraLabel(String texto) {
        super(texto);
        setOpaque(false);
        putClientProperty("html.disable", Boolean.TRUE);   // el nombre del tier lo escribe el usuario
        setIconTextGap(10);
        setFont(new Font(FUENTE, Font.PLAIN, 18));
        setForeground(TEXTO);
        setBorder(new EmptyBorder(4, 18, 4, 18));
    }

    /** Punto del color del tier antes del texto; null lo quita. */
    void setColorTier(Color color) {
        setIcon(color == null ? null : new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(color);
                g2.fillOval(x, y, LADO_PUNTO, LADO_PUNTO);
                // Contorno claro: un tier negro o morado oscuro se perderia sobre la pildora
                g2.setColor(TEXTO);
                g2.drawOval(x, y, LADO_PUNTO - 1, LADO_PUNTO - 1);
                g2.dispose();
            }

            @Override
            public int getIconWidth() {
                return LADO_PUNTO;
            }

            @Override
            public int getIconHeight() {
                return LADO_PUNTO;
            }
        });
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
