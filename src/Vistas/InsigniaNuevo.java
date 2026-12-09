package Vistas;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

import static Vistas.Tema.fuente;
import static Vistas.Tema.textoSobre;

/**
 * Marca de los juegos "nuevos" de la tier list: recuadro rojo alrededor de la portada y una
 * etiqueta "NUEVO" abajo al centro (arriba a la derecha va el trofeo de platino). Se dibuja
 * igual en pantalla y en la imagen exportada, sin cambiar el tamaño de la portada.
 */
final class InsigniaNuevo {

    /**
     * Rojo brillante (mas vivo que Tema.ROJO, que es el de las acciones destructivas): se
     * distingue de ACENTO (seleccion) y del platino, y resalta sobre la fila oscura.
     */
    static final Color COLOR = new Color(255, 59, 59);
    /** Linea oscura por dentro del recuadro: separa el rojo de portadas claras o rojas. */
    private static final Color CONTORNO = new Color(10, 12, 24, 200);
    private static final int GROSOR = 4;
    private static final String TEXTO = "NUEVO";
    private static final int TAMANO_TEXTO = 11;

    private InsigniaNuevo() {
    }

    /** Dibuja la marca sobre una portada de 'ancho' x 'alto' px que empieza en (0, 0). */
    static void dibujar(Graphics2D g, int ancho, int alto) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            // Recuadro por dentro del borde de la portada (no la agranda ni tapa la de al lado)
            g2.setColor(COLOR);
            g2.setStroke(new BasicStroke(GROSOR));
            g2.drawRect(GROSOR / 2, GROSOR / 2, ancho - GROSOR, alto - GROSOR);
            g2.setColor(CONTORNO);
            g2.setStroke(new BasicStroke(1));
            g2.drawRect(GROSOR, GROSOR, ancho - 2 * GROSOR - 1, alto - 2 * GROSOR - 1);

            // Etiqueta "NUEVO" abajo al centro, apoyada en el recuadro
            Font f = fuente(Font.BOLD, TAMANO_TEXTO);
            FontMetrics fm = g2.getFontMetrics(f);
            int anchoTexto = fm.stringWidth(TEXTO);
            int w = Math.min(anchoTexto + 12, ancho - 2 * GROSOR);
            int h = fm.getAscent() + 4;
            int x = (ancho - w) / 2;
            int y = alto - GROSOR - h;
            g2.setColor(COLOR);
            g2.fillRoundRect(x, y, w, h + GROSOR, 8, 8);
            g2.setFont(f);
            g2.setColor(textoSobre(COLOR));
            g2.drawString(TEXTO, (ancho - anchoTexto) / 2, y + 2 + fm.getAscent() - 1);
        } finally {
            g2.dispose();
        }
    }

    /** Copia de 'portada' con la marca (para la imagen exportada y el arrastre). */
    static BufferedImage conMarca(BufferedImage portada) {
        BufferedImage copia = new BufferedImage(portada.getWidth(), portada.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = copia.createGraphics();
        try {
            g.drawImage(portada, 0, 0, null);
            dibujar(g, portada.getWidth(), portada.getHeight());
        } finally {
            g.dispose();
        }
        return copia;
    }
}
