package Vistas;

import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

import static Vistas.Imagenes.*;
import static Vistas.Tema.*;

/** Portada con fondo desenfocado y la imagen nitida centrada. */
class PortadaPanel extends JPanel {
    private BufferedImage img;
    private BufferedImage borrosa;
    private BufferedImage ajustada;
    private int ajustadaW = -1;
    private int ajustadaH = -1;

    PortadaPanel() {
        setOpaque(false);
        setPreferredSize(new Dimension(300, 260));
    }

    void setImagen(BufferedImage nueva) {
        img = nueva;
        ajustada = null;
        ajustadaW = ajustadaH = -1;
        borrosa = null;
        if (nueva != null) {
            int w = Math.min(96, nueva.getWidth());
            int h = Math.max(1, w * nueva.getHeight() / nueva.getWidth());
            borrosa = desenfocar(escalar(nueva, w, h), 6, 3);
        }
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

        int pw = getWidth();
        int ph = getHeight();
        RoundRectangle2D forma = new RoundRectangle2D.Float(1, 1, pw - 3, ph - 3, 20, 20);

        g2.setClip(forma);
        g2.setColor(PANEL_SECUNDARIO);
        g2.fillRect(0, 0, pw, ph);

        if (img != null && borrosa != null) {
            // Fondo desenfocado: la miniatura ampliada para cubrir todo el panel
            double s = Math.max((double) pw / borrosa.getWidth(), (double) ph / borrosa.getHeight());
            int bw = (int) Math.ceil(borrosa.getWidth() * s);
            int bh = (int) Math.ceil(borrosa.getHeight() * s);
            g2.drawImage(borrosa, (pw - bw) / 2, (ph - bh) / 2, bw, bh, null);
            g2.setColor(new Color(10, 12, 24, 130));
            g2.fillRect(0, 0, pw, ph);

            // Imagen nitida ajustada (sin recortar)
            double f = Math.min((double) pw / img.getWidth(), (double) ph / img.getHeight());
            int w = Math.max(1, (int) (img.getWidth() * f));
            int h = Math.max(1, (int) (img.getHeight() * f));
            if (ajustada == null || w != ajustadaW || h != ajustadaH) {
                ajustada = escalar(img, w, h);
                ajustadaW = w;
                ajustadaH = h;
            }
            g2.drawImage(ajustada, (pw - w) / 2, (ph - h) / 2, null);
        }

        g2.setClip(null);
        g2.setColor(ACENTO);
        g2.setStroke(new BasicStroke(1.5f));
        g2.draw(forma);
        g2.dispose();
    }
}
