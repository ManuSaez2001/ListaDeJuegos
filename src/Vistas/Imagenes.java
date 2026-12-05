package Vistas;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;

/** Utilidades de escalado, desenfoque y recorte de portadas. */
final class Imagenes {

    private Imagenes() {
    }

    /** Escala con reducciones sucesivas a la mitad (mejor calidad que una sola pasada). */
    static BufferedImage escalar(BufferedImage src, int w, int h) {
        BufferedImage actual = src;
        int cw = src.getWidth();
        int ch = src.getHeight();
        while (cw / 2 >= w && ch / 2 >= h) {
            cw /= 2;
            ch /= 2;
            actual = dibujarEscalada(actual, cw, ch);
        }
        return dibujarEscalada(actual, w, h);
    }

    static BufferedImage dibujarEscalada(BufferedImage src, int w, int h) {
        BufferedImage dst = new BufferedImage(Math.max(1, w), Math.max(1, h), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = dst.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(src, 0, 0, dst.getWidth(), dst.getHeight(), null);
        g.dispose();
        return dst;
    }

    /** Desenfoque gaussiano aproximado: varias pasadas de desenfoque de caja (horizontal + vertical). */
    static BufferedImage desenfocar(BufferedImage src, int radio, int pasadas) {
        int w = src.getWidth();
        int h = src.getHeight();
        int[] a = src.getRGB(0, 0, w, h, null, 0, w);
        int[] b = new int[a.length];
        for (int i = 0; i < pasadas; i++) {
            caja(a, b, w, h, radio, true);
            caja(b, a, w, h, radio, false);
        }
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        out.setRGB(0, 0, w, h, a, 0, w);
        return out;
    }

    static void caja(int[] in, int[] out, int w, int h, int r, boolean horizontal) {
        int largo = horizontal ? w : h;
        int lineas = horizontal ? h : w;
        int n = 2 * r + 1;
        for (int l = 0; l < lineas; l++) {
            for (int i = 0; i < largo; i++) {
                int sr = 0, sg = 0, sb = 0;
                for (int k = -r; k <= r; k++) {
                    int j = Math.min(largo - 1, Math.max(0, i + k));
                    int p = horizontal ? in[l * w + j] : in[j * w + l];
                    sr += (p >> 16) & 255;
                    sg += (p >> 8) & 255;
                    sb += p & 255;
                }
                int idx = horizontal ? l * w + i : i * w + l;
                out[idx] = 0xFF000000 | ((sr / n) << 16) | ((sg / n) << 8) | (sb / n);
            }
        }
    }

    /** Llena w x h recortando el centro, con esquinas redondeadas. */
    static BufferedImage recortarRelleno(BufferedImage src, int w, int h, int arco) {
        double s = Math.max((double) w / src.getWidth(), (double) h / src.getHeight());
        int sw = Math.max(w, (int) Math.ceil(src.getWidth() * s));
        int sh = Math.max(h, (int) Math.ceil(src.getHeight() * s));
        BufferedImage grande = escalar(src, sw, sh);

        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setClip(new RoundRectangle2D.Float(0, 0, w, h, arco, arco));
        g.drawImage(grande, (w - sw) / 2, (h - sh) / 2, null);
        g.dispose();
        return out;
    }
}
