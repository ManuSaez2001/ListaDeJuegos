package Vistas;

import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

import static Vistas.Imagenes.*;
import static Vistas.Tema.*;

/** Etiqueta con forma de pildora (tier). */
class PildoraLabel extends JLabel {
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
