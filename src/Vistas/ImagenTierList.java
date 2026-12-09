package Vistas;

import Modelo.Tier;
import java.awt.BasicStroke;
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
import java.util.function.Function;

import static Vistas.Tema.FONDO;
import static Vistas.Tema.TEXTO;
import static Vistas.Tema.TEXTO_SECUNDARIO;
import static Vistas.Tema.fuente;
import static Vistas.Tema.textoSobre;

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
    /** Margen horizontal del nombre dentro de la etiqueta del tier (tambien en la tier list). */
    static final int PADDING_ETIQUETA = 10;
    private static final int TAMANO_NOMBRE = 20;
    private static final int TAMANO_MINIMO_NOMBRE = 13;

    private ImagenTierList() {
    }

    /**
     * @param titulo  texto de la cabecera (p. ej. el nombre de la lista)
     * @param portadas una fila por tier, en el orden de la lista (el mapa tiene que mantener el
     *                 orden, p. ej. LinkedHashMap), con sus portadas ya escaladas a 'altoPortada'
     *                 y con sus marcas (platino, nuevo) ya dibujadas
     * @param nuevos   cuantos juegos estan marcados como nuevos; si hay, la cabecera lleva la leyenda
     */
    static BufferedImage dibujar(String titulo, Map<Tier, List<BufferedImage>> portadas, int nuevos, Color fondoFila,
            int anchoEtiqueta, int separacionEtiqueta, int altoPortada, int separacion) {
        Objects.requireNonNull(portadas, "portadas");
        int anchoPortadas = ANCHO - 2 * MARGEN - anchoEtiqueta - separacionEtiqueta;
        int altoMinimo = altoPortada + 10;

        // Primero se mide cada fila para saber el alto total
        List<Tier> tiers = new ArrayList<>(portadas.keySet());
        int[] altos = new int[tiers.size()];
        int total = MARGEN + ALTO_CABECERA;
        for (int i = 0; i < tiers.size(); i++) {
            altos[i] = Math.max(altoMinimo, distribuir(null, portadas.get(tiers.get(i)), 0, 0, anchoPortadas, separacion));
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

            dibujarCabecera(g, titulo, contar(portadas), nuevos);

            int y = MARGEN + ALTO_CABECERA;
            int xPortadas = MARGEN + anchoEtiqueta + separacionEtiqueta;
            for (int i = 0; i < tiers.size(); i++) {
                Tier tier = tiers.get(i);
                Color fondo = Color.decode(tier.getColor());
                g.setColor(fondo);
                g.fillRect(MARGEN, y, anchoEtiqueta, altos[i]);
                g.setColor(textoSobre(fondo));
                dibujarNombre(g, tier.getNombre(), MARGEN, y, anchoEtiqueta, altos[i], altoMinimo);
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

    private static void dibujarCabecera(Graphics2D g, String titulo, int juegos, int nuevos) {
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
        int xDetalle = ANCHO - MARGEN - fmDetalle.stringWidth(detalle);
        g.drawString(detalle, xDetalle, base);
        if (nuevos > 0) {
            dibujarLeyendaNuevos(g, nuevos, MARGEN + fm.stringWidth(titulo) + 24, xDetalle - 28, base, fmDetalle);
        }
    }

    /**
     * "[recuadro rojo] 3 nuevos desde la última vez", terminando en 'xFin': explica la marca a
     * quien ve la imagen sin conocer la app. Si no cabe despues del titulo (que termina antes de
     * 'xMinimo') queda solo "3 nuevos".
     */
    private static void dibujarLeyendaNuevos(Graphics2D g, int nuevos, int xMinimo, int xFin, int base,
                                             FontMetrics fm) {
        String corto = nuevos == 1 ? "1 nuevo" : nuevos + " nuevos";
        String texto = corto + " desde la última vez";
        int lado = 16;
        if (xFin - fm.stringWidth(texto) - 10 - lado < xMinimo) {
            texto = corto;
        }
        int xTexto = xFin - fm.stringWidth(texto);
        int xMuestra = xTexto - 10 - lado;
        int yMuestra = base - fm.getAscent() + (fm.getAscent() - lado) / 2 + 1;
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setColor(InsigniaNuevo.COLOR);
            g2.setStroke(new BasicStroke(3));
            g2.drawRect(xMuestra, yMuestra, lado, lado);
        } finally {
            g2.dispose();
        }
        g.setColor(TEXTO);
        g.drawString(texto, xTexto, base);
    }

    /** Nombre del tier centrado, en el color ya puesto en 'g' (ver ajustarNombre). */
    private static void dibujarNombre(Graphics2D g, String nombre, int x, int y, int ancho, int alto,
                                      int altoMinimo) {
        NombreTier ajustado = ajustarNombre(nombre, g::getFontMetrics, ancho, altoMinimo);
        FontMetrics fm = g.getFontMetrics(ajustado.fuente());
        List<String> lineas = ajustado.lineas();
        g.setFont(ajustado.fuente());
        int yLinea = y + (alto - lineas.size() * fm.getHeight()) / 2 + fm.getAscent();
        for (String linea : lineas) {
            g.drawString(linea, x + (ancho - fm.stringWidth(linea)) / 2, yLinea);
            yLinea += fm.getHeight();
        }
    }

    /** Fuente y lineas con las que se escribe el nombre de un tier en su etiqueta. */
    record NombreTier(Font fuente, List<String> lineas) {
    }

    /**
     * Nombre de un tier para una etiqueta de 'ancho' x 'alto' px (con PADDING_ETIQUETA a los
     * lados): bold 20 partido por espacios; si una palabra no entra entera o las lineas no
     * caben en el alto, se prueba con letra mas chica (hasta TAMANO_MINIMO_NOMBRE). Solo si ni
     * asi entra, se parten las palabras por caracteres. La usan la tier list y la imagen
     * exportada, asi se ven igual.
     */
    static NombreTier ajustarNombre(String nombre, Function<Font, FontMetrics> medir, int ancho, int alto) {
        int util = ancho - 2 * PADDING_ETIQUETA;
        for (int tamano = TAMANO_NOMBRE; tamano >= TAMANO_MINIMO_NOMBRE; tamano--) {
            Font f = fuente(Font.BOLD, tamano);
            FontMetrics fm = medir.apply(f);
            boolean palabrasEnteras = true;
            for (String palabra : nombre.strip().split("\\s+")) {
                palabrasEnteras &= fm.stringWidth(palabra) <= util;
            }
            List<String> lineas = partir(nombre, fm, util);
            if (palabrasEnteras && lineas.size() * fm.getHeight() <= alto) {
                return new NombreTier(f, lineas);
            }
        }
        Font f = fuente(Font.BOLD, TAMANO_MINIMO_NOMBRE);
        return new NombreTier(f, partir(nombre, medir.apply(f), util));
    }

    /**
     * Parte 'texto' en lineas de como mucho 'ancho' px: por espacios y, si una palabra sola no
     * entra, por caracteres.
     */
    private static List<String> partir(String texto, FontMetrics fm, int ancho) {
        List<String> lineas = new ArrayList<>();
        StringBuilder actual = new StringBuilder();
        for (String entera : texto.strip().split("\\s+")) {
            String palabra = entera;
            // Los trozos que no entran ni solos en una linea van en lineas propias
            while (fm.stringWidth(palabra) > ancho && palabra.length() > 1) {
                if (actual.length() > 0) {
                    lineas.add(actual.toString());
                    actual.setLength(0);
                }
                int corte = palabra.length() - 1;
                while (corte > 1 && fm.stringWidth(palabra.substring(0, corte)) > ancho) {
                    corte--;
                }
                lineas.add(palabra.substring(0, corte));
                palabra = palabra.substring(corte);
            }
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
