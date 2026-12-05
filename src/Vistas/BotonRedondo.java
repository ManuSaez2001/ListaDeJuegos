package Vistas;

import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

import static Vistas.Imagenes.*;
import static Vistas.Tema.*;

/** Boton con esquinas redondeadas, hover e icono. */
class BotonRedondo extends JButton {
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
