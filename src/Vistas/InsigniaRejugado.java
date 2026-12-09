package Vistas;

import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import javax.swing.Icon;

/**
 * Insignia de los juegos rejugados: dos flechas en circulo (glifo REJUGAR) en azul claro. En
 * las portadas va en la esquina superior izquierda (la derecha es del trofeo de platino), sobre
 * el mismo circulo oscuro que el trofeo, para que se vea sobre cualquier portada.
 */
final class InsigniaRejugado {

    /** Azul claro: se distingue del platino, del ACENTO (seleccion) y del rojo de "nuevo". */
    static final Color COLOR = new Color(110, 190, 255);
    private static final Color FONDO_CIRCULO = new Color(10, 12, 24, 190);

    private InsigniaRejugado() {
    }

    /** Icono de 'lado' px, para etiquetas (ficha del juego, formulario). */
    static Icon icono(int lado) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                new GlyphIcon(Glifo.REJUGAR, lado, COLOR).paintIcon(c, g, x, y);
            }

            @Override
            public int getIconWidth() {
                return lado;
            }

            @Override
            public int getIconHeight() {
                return lado;
            }
        };
    }

    /** Insignia de 'lado' px en la esquina superior izquierda de una portada que empieza en (0, 0). */
    static void dibujarEnEsquina(Graphics2D g, int lado) {
        int margen = Math.max(3, lado / 6);
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(FONDO_CIRCULO);
            g2.fillOval(margen, margen, lado, lado);
            int interior = Math.round(lado * 0.72f);
            int d = (lado - interior) / 2;
            new GlyphIcon(Glifo.REJUGAR, interior, COLOR).paintIcon(null, g2, margen + d, margen + d);
        } finally {
            g2.dispose();
        }
    }

    /** Copia de 'portada' con la insignia en la esquina (para la imagen exportada y el arrastre). */
    static BufferedImage conInsignia(BufferedImage portada, int lado) {
        BufferedImage copia = new BufferedImage(portada.getWidth(), portada.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = copia.createGraphics();
        try {
            g.drawImage(portada, 0, 0, null);
            dibujarEnEsquina(g, lado);
        } finally {
            g.dispose();
        }
        return copia;
    }
}
