package Vistas;

import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.imageio.ImageIO;
import javax.swing.Icon;

/**
 * Trofeo de platino de los juegos platinados (100%). La imagen es el recurso
 * /images/platinum_trophy.png; si falta o no se puede leer se dibuja una copa en color
 * platino, asi la app funciona igual sin el archivo.
 */
final class InsigniaPlatino {

    /** Color platino de la copa de respaldo. */
    static final Color PLATINO = new Color(214, 222, 235);
    private static final String RECURSO = "/images/platinum_trophy.png";
    private static final Color FONDO_CIRCULO = new Color(10, 12, 24, 190);

    /** null = no hay recurso (se usa la copa dibujada). Se lee una sola vez, en el EDT. */
    private static BufferedImage imagen;
    private static boolean cargada;
    /** El recurso es grande (~2000 px): se reduce una vez por tamaño. Solo EDT. */
    private static final Map<Integer, BufferedImage> reducidas = new HashMap<>();

    private InsigniaPlatino() {
    }

    /** Icono de 'lado' px, para etiquetas (ficha del juego, formulario). */
    static Icon icono(int lado) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                try {
                    dibujarTrofeo(g2, x, y, lado);
                } finally {
                    g2.dispose();
                }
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

    /**
     * Insignia para la esquina superior derecha de una portada de 'anchoPortada' px de ancho:
     * el trofeo sobre un circulo oscuro, para que se vea sobre cualquier portada.
     */
    static void dibujarEnEsquina(Graphics2D g, int anchoPortada, int lado) {
        int margen = Math.max(3, lado / 6);
        int x = anchoPortada - lado - margen;
        int y = margen;
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(FONDO_CIRCULO);
            g2.fillOval(x, y, lado, lado);
            int interior = Math.round(lado * 0.72f);
            int d = (lado - interior) / 2;
            dibujarTrofeo(g2, x + d, y + d, interior);
        } finally {
            g2.dispose();
        }
    }

    /** Copia de 'portada' con la insignia en la esquina (para la imagen exportada). */
    static BufferedImage conInsignia(BufferedImage portada, int lado) {
        BufferedImage copia = new BufferedImage(portada.getWidth(), portada.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = copia.createGraphics();
        try {
            g.drawImage(portada, 0, 0, null);
            dibujarEnEsquina(g, portada.getWidth(), lado);
        } finally {
            g.dispose();
        }
        return copia;
    }

    private static void dibujarTrofeo(Graphics2D g2, int x, int y, int lado) {
        BufferedImage img = imagen();
        if (img == null) {
            new GlyphIcon(Glifo.COPA, lado, PLATINO).paintIcon(null, g2, x, y);
            return;
        }
        BufferedImage r = reducidas.computeIfAbsent(lado, l -> reducir(img, l));
        g2.drawImage(r, x + (lado - r.getWidth()) / 2, y + (lado - r.getHeight()) / 2, null);
    }

    /**
     * Ajustada sin deformar dentro de un cuadrado de 'lado' px. Se reduce a la mitad en varios
     * pasos: de 2000 px a 20 de una sola vez la interpolacion pierde detalle y se ve pixelada.
     */
    private static BufferedImage reducir(BufferedImage img, int lado) {
        double escala = Math.min((double) lado / img.getWidth(), (double) lado / img.getHeight());
        int wFinal = Math.max(1, (int) Math.round(img.getWidth() * escala));
        int hFinal = Math.max(1, (int) Math.round(img.getHeight() * escala));
        BufferedImage actual = img;
        int w = img.getWidth();
        int h = img.getHeight();
        do {
            w = Math.max(wFinal, w / 2);
            h = Math.max(hFinal, h / 2);
            BufferedImage paso = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = paso.createGraphics();
            try {
                g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
                g.drawImage(actual, 0, 0, w, h, null);
            } finally {
                g.dispose();
            }
            actual = paso;
        } while (w != wFinal || h != hFinal);
        return actual;
    }

    private static BufferedImage imagen() {
        if (!cargada) {
            cargada = true;
            try (InputStream in = InsigniaPlatino.class.getResourceAsStream(RECURSO)) {
                imagen = in == null ? null : ImageIO.read(in);
            } catch (IOException ex) {
                Logger.getLogger(InsigniaPlatino.class.getName()).log(Level.WARNING,
                        "No se pudo leer " + RECURSO + "; se usa la copa dibujada", ex);
            }
        }
        return imagen;
    }
}
