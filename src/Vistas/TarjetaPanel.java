package Vistas;

import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

import static Vistas.Imagenes.*;
import static Vistas.Tema.*;

/** Panel con fondo redondeado y borde. */
class TarjetaPanel extends JPanel {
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
