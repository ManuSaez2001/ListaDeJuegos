package Vistas;

import Modelo.Tier;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.Transferable;
import java.awt.datatransfer.UnsupportedFlavorException;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import static Vistas.Tema.FONDO;
import static Vistas.Tema.TEXTO;
import static Vistas.Tema.TEXTO_SECUNDARIO;
import static Vistas.Tema.fuente;

/**
 * Imagen de la tier list completa (todas las filas, no solo lo visible) con un ancho fijo,
 * para copiarla al portapapeles o guardarla como PNG. Se dibuja con Java2D a partir de las
 * portadas ya cargadas: no depende del tamano de la ventana.
 */
final class ImagenTierList {

    /** Ancho fijo: con 60+ juegos la imagen sigue siendo aceptada por Discord y similares. */
    static final int ANCHO = 1000;
    private static final int MARGEN = 20;
    private static final int ALTO_CABECERA = 56;
    private static final int SEPARACION_FILAS = 6;
    private static final int PADDING_ETIQUETA = 10;

    private ImagenTierList() {
    }

    /**
     * @param titulo  texto de la cabecera (p. ej. el nombre de la lista)
     * @param portadas portadas de cada tier, en orden, ya escaladas a 'altoPortada'
     */
    static BufferedImage dibujar(String titulo, Map<Tier, List<BufferedImage>> portadas,
            Map<Tier, Color> colores, Color fondoFila,
            int anchoEtiqueta, int separacionEtiqueta, int altoPortada, int separacion) {
        Objects.requireNonNull(portadas, "portadas");
        int anchoPortadas = ANCHO - 2 * MARGEN - anchoEtiqueta - separacionEtiqueta;
        int altoMinimo = altoPortada + 10;

        // Primero se mide cada fila para saber el alto total
        Tier[] tiers = Tier.values();
        int[] altos = new int[tiers.length];
        int total = MARGEN + ALTO_CABECERA;
        for (int i = 0; i < tiers.length; i++) {
            altos[i] = Math.max(altoMinimo, distribuir(null, portadas.get(tiers[i]), 0, 0, anchoPortadas, separacion));
            total += altos[i] + SEPARACION_FILAS;
        }
        total += MARGEN - SEPARACION_FILAS;

        // RGB sin transparencia: el portapapeles de Windows la descarta de todas formas
        BufferedImage img = new BufferedImage(ANCHO, total, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
            g.setColor(FONDO);
            g.fillRect(0, 0, ANCHO, total);

            dibujarCabecera(g, titulo, contar(portadas));

            int y = MARGEN + ALTO_CABECERA;
            int xPortadas = MARGEN + anchoEtiqueta + separacionEtiqueta;
            for (int i = 0; i < tiers.length; i++) {
                Tier tier = tiers[i];
                g.setColor(colores.get(tier));
                g.fillRect(MARGEN, y, anchoEtiqueta, altos[i]);
                dibujarNombre(g, tier.getNombre(), MARGEN, y, anchoEtiqueta, altos[i]);
                g.setColor(fondoFila);
                g.fillRect(xPortadas, y, anchoPortadas, altos[i]);
                distribuir(g, portadas.get(tier), xPortadas, y, anchoPortadas, separacion);
                y += altos[i] + SEPARACION_FILAS;
            }
        } finally {
            g.dispose();
        }
        return img;
    }

    /** Copia la imagen al portapapeles del sistema. */
    static void copiar(BufferedImage imagen) {
        Clipboard portapapeles = Toolkit.getDefaultToolkit().getSystemClipboard();
        portapapeles.setContents(new ImagenTransferible(imagen), null);
    }

    private static int contar(Map<Tier, List<BufferedImage>> portadas) {
        int n = 0;
        for (List<BufferedImage> l : portadas.values()) {
            n += l.size();
        }
        return n;
    }

    private static void dibujarCabecera(Graphics2D g, String titulo, int juegos) {
        Font fTitulo = fuente(Font.BOLD, 26);
        FontMetrics fm = g.getFontMetrics(fTitulo);
        int base = MARGEN + fm.getAscent();
        g.setFont(fTitulo);
        g.setColor(TEXTO);
        g.drawString(titulo, MARGEN, base);

        String detalle = juegos == 1 ? "1 juego" : juegos + " juegos";
        Font fDetalle = fuente(Font.PLAIN, 16);
        FontMetrics fmDetalle = g.getFontMetrics(fDetalle);
        g.setFont(fDetalle);
        g.setColor(TEXTO_SECUNDARIO);
        g.drawString(detalle, ANCHO - MARGEN - fmDetalle.stringWidth(detalle), base);
    }

    /** Nombre del tier centrado, en negro bold 20, partido en lineas si no entra. */
    private static void dibujarNombre(Graphics2D g, String nombre, int x, int y, int ancho, int alto) {
        Font f = fuente(Font.BOLD, 20);
        FontMetrics fm = g.getFontMetrics(f);
        List<String> lineas = partir(nombre, fm, ancho - 2 * PADDING_ETIQUETA);
        g.setFont(f);
        g.setColor(Color.BLACK);
        int yLinea = y + (alto - lineas.size() * fm.getHeight()) / 2 + fm.getAscent();
        for (String linea : lineas) {
            g.drawString(linea, x + (ancho - fm.stringWidth(linea)) / 2, yLinea);
            yLinea += fm.getHeight();
        }
    }

    private static List<String> partir(String texto, FontMetrics fm, int ancho) {
        List<String> lineas = new ArrayList<>();
        StringBuilder actual = new StringBuilder();
        for (String palabra : texto.split(" ")) {
            String prueba = actual.length() == 0 ? palabra : actual + " " + palabra;
            if (actual.length() > 0 && fm.stringWidth(prueba) > ancho) {
                lineas.add(actual.toString());
                actual.setLength(0);
                actual.append(palabra);
            } else {
                actual.setLength(0);
                actual.append(prueba);
            }
        }
        lineas.add(actual.toString());
        return lineas;
    }

    /**
     * Mismo flujo que PanelPortadas: de izquierda a derecha con saltos de linea.
     * Con g == null solo mide. Devuelve el alto ocupado.
     */
    private static int distribuir(Graphics2D g, List<BufferedImage> portadas, int x0, int y0, int ancho, int sep) {
        int x = sep;
        int y = sep;
        int altoLinea = 0;
        for (BufferedImage p : portadas) {
            if (x > sep && x + p.getWidth() + sep > ancho) {
                x = sep;
                y += altoLinea + sep;
                altoLinea = 0;
            }
            if (g != null) {
                g.drawImage(p, x0 + x, y0 + y, null);
            }
            x += p.getWidth() + sep;
            altoLinea = Math.max(altoLinea, p.getHeight());
        }
        return y + altoLinea + sep;
    }

    /** Contenido de portapapeles que solo ofrece una imagen. */
    private static final class ImagenTransferible implements Transferable {
        private final Image imagen;

        ImagenTransferible(Image imagen) {
            this.imagen = imagen;
        }

        @Override
        public DataFlavor[] getTransferDataFlavors() {
            return new DataFlavor[]{DataFlavor.imageFlavor};
        }

        @Override
        public boolean isDataFlavorSupported(DataFlavor flavor) {
            return DataFlavor.imageFlavor.equals(flavor);
        }

        @Override
        public Object getTransferData(DataFlavor flavor) throws UnsupportedFlavorException {
            if (!isDataFlavorSupported(flavor)) {
                throw new UnsupportedFlavorException(flavor);
            }
            return imagen;
        }
    }
}
