package Vistas;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.imageio.ImageIO;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Portada generada para los juegos sin imagen: las iniciales del nombre sobre
 * un degradado cuyo color depende del nombre (cada juego siempre el mismo).
 * No se guarda en disco: se dibuja la primera vez y queda en cache.
 */
public final class PortadaPlaceholder {

    static final int MAX_CARACTERES = 5;
    private static final String FUENTE = "Segoe UI";
    private static final int MAX_CACHE = 300;

    /** Palabras de enlace: aparecen como inicial en minuscula ("Ghost of Tsushima" -> "GoT"). */
    private static final Set<String> MENORES = Set.of(
            "of", "the", "a", "an", "in", "on", "at", "to", "and", "for", "or",
            "de", "del", "la", "el", "los", "las", "y", "en");
    private static final Pattern ROMANO = Pattern.compile("[IVXLC]+");
    private static final Pattern SEPARADORES = Pattern.compile("[\\s:\\-_.,/]+");

    private static final Map<String, BufferedImage> CACHE = new HashMap<>();

    private PortadaPlaceholder() {
    }

    /** Placeholder de w x h con esquinas redondeadas de radio 'arco' (0 = rectas). */
    public static synchronized BufferedImage generar(String nombre, int w, int h, int arco) {
        int ancho = Math.max(1, w);
        int alto = Math.max(1, h);
        String clave = nombre + "|" + ancho + "x" + alto + "|" + arco;
        BufferedImage img = CACHE.get(clave);
        if (img == null) {
            if (CACHE.size() >= MAX_CACHE) {
                CACHE.clear();
            }
            img = dibujar(nombre == null ? "" : nombre, ancho, alto, arco);
            CACHE.put(clave, img);
        }
        return img;
    }

    /**
     * La portada en 'ruta' si existe; si no, un placeholder de w x h (sin esquinas
     * redondeadas) para que quien llame lo escale igual que una portada real.
     */
    public static Image imagenOPlaceholder(String ruta, String nombre, int w, int h) {
        // ImageIO (no ImageIcon/Toolkit): asi se usan sus plugins, como el de WebP
        if (ruta != null && new File(ruta).isFile()) {
            try {
                BufferedImage img = ImageIO.read(new File(ruta));
                if (img != null) {
                    return img;
                }
            } catch (IOException ex) {
                Logger.getLogger(PortadaPlaceholder.class.getName()).log(Level.WARNING, "No se pudo leer " + ruta, ex);
            }
        }
        return generar(nombre, w, h, 0);
    }

    /**
     * Iniciales de cada palabra (las de enlace en minuscula); los numeros y los
     * numeros romanos van enteros. Una sola palabra: hasta 3 letras.
     * Ej: "Persona 3 Reload" -> "P3R", "Final Fantasy XVI" -> "FFXVI".
     */
    static String iniciales(String nombre) {
        String[] palabras = SEPARADORES.split(nombre.trim());
        StringBuilder sb = new StringBuilder();
        int palabrasConTexto = 0;
        for (String p : palabras) {
            if (p.isEmpty()) {
                continue;
            }
            palabrasConTexto++;
            if (Character.isDigit(p.charAt(0))) {
                sb.append(p.replaceAll("\\D.*", ""));          // "1st" -> "1", "12" -> "12"
            } else if (ROMANO.matcher(p).matches() && p.length() > 1 || p.equals("V")) {
                sb.append(p);                                  // "XVI", "II", "V"
            } else if (MENORES.contains(p.toLowerCase(Locale.ROOT)) && sb.length() > 0) {
                sb.append(Character.toLowerCase(p.charAt(0)));
            } else {
                sb.append(Character.toUpperCase(p.charAt(0)));
            }
        }
        if (palabrasConTexto == 1) {
            String unica = SEPARADORES.matcher(nombre).replaceAll("");
            sb.setLength(0);
            sb.append(unica.length() <= MAX_CARACTERES
                    ? unica.toUpperCase(Locale.ROOT)
                    : unica.substring(0, 3).toUpperCase(Locale.ROOT));
        }
        if (sb.length() == 0) {
            return "?";
        }
        return sb.length() > MAX_CARACTERES ? sb.substring(0, MAX_CARACTERES) : sb.toString();
    }

    private static BufferedImage dibujar(String nombre, int w, int h, int arco) {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);

        // Tono segun el nombre; saturacion y brillo fijos para que combine con el tema oscuro
        float tono = (nombre.toLowerCase(Locale.ROOT).hashCode() & 0x7fffffff) % 360 / 360f;
        Color arriba = Color.getHSBColor(tono, 0.45f, 0.42f);
        Color abajo = Color.getHSBColor(tono, 0.55f, 0.22f);
        g.setPaint(new GradientPaint(0, 0, arriba, 0, h, abajo));
        if (arco > 0) {
            g.fill(new RoundRectangle2D.Float(0, 0, w, h, arco, arco));
        } else {
            g.fillRect(0, 0, w, h);
        }

        String texto = iniciales(nombre);
        // Tamano de letra: el mayor que entre en el 80% del ancho y el 40% del alto
        int tam = Math.max(6, h * 2 / 5);
        Font fuente = new Font(FUENTE, Font.BOLD, tam);
        FontMetrics fm = g.getFontMetrics(fuente);
        int maxAncho = w * 4 / 5;
        if (fm.stringWidth(texto) > maxAncho) {
            tam = Math.max(6, tam * maxAncho / fm.stringWidth(texto));
            fuente = new Font(FUENTE, Font.BOLD, tam);
            fm = g.getFontMetrics(fuente);
        }
        g.setFont(fuente);
        int x = (w - fm.stringWidth(texto)) / 2;
        int y = (h - fm.getHeight()) / 2 + fm.getAscent();
        g.setColor(new Color(0, 0, 0, 90));
        g.drawString(texto, x + Math.max(1, tam / 24), y + Math.max(1, tam / 24));
        g.setColor(new Color(255, 255, 255, 230));
        g.drawString(texto, x, y);
        g.dispose();
        return img;
    }
}
