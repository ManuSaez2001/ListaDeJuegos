package Vistas;

import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

import static Vistas.Imagenes.*;
import static Vistas.Tema.*;

/** Pestana superior con subrayado de acento. */
class BotonPestana extends JButton {
    private boolean activa;

    BotonPestana(String texto, Glifo glifo, boolean activa) {
        super(texto);
        this.activa = activa;
        setIcon(new GlyphIcon(glifo, 22, null));
        setIconTextGap(12);
        setFont(new Font(FUENTE, Font.PLAIN, 19));
        setForeground(activa ? TEXTO : TEXTO_SECUNDARIO);
        setOpaque(false);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setBorder(new EmptyBorder(0, 26, 0, 26));
        setPreferredSize(new Dimension(getPreferredSize().width + 20, 58));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                setForeground(TEXTO);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                setForeground(BotonPestana.this.activa ? TEXTO : TEXTO_SECUNDARIO);
            }
        });
    }

    boolean isActiva() {
        return activa;
    }

    /** Marca la pestana como la visible (texto claro y subrayado de acento). */
    void setActiva(boolean activa) {
        this.activa = activa;
        setForeground(activa ? TEXTO : TEXTO_SECUNDARIO);
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        if (activa) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(ACENTO);
            g2.fillRoundRect(12, getHeight() - 4, getWidth() - 24, 4, 4, 4);
            g2.dispose();
        }
        super.paintComponent(g);
    }
}
