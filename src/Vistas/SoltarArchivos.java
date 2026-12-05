package Vistas;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.Transferable;
import java.awt.datatransfer.UnsupportedFlavorException;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.JComponent;
import javax.swing.JList;
import javax.swing.JRootPane;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.TransferHandler;
import javax.swing.text.JTextComponent;

import static Vistas.Tema.ACENTO;
import static Vistas.Tema.FONDO;
import static Vistas.Tema.TEXTO;
import static Vistas.Tema.fuente;

/**
 * Permite soltar archivos (arrastrados desde el Explorador) en cualquier parte de una
 * ventana. Mientras se arrastra encima se muestra una capa con un borde punteado y un texto
 * ("Suelta la imagen..."); al soltar se llama a la accion con los archivos, ya en el EDT y
 * fuera del arrastre (asi puede abrir dialogos).
 * <p>
 * Los campos de texto y las listas tienen su propio TransferHandler (copiar/pegar): se
 * envuelve para que acepten archivos y sigan copiando y pegando texto como antes.
 */
final class SoltarArchivos {

    /** Sin nuevos avisos de arrastre en este tiempo, el mouse salio de la ventana: ocultar la capa. */
    private static final int OCULTAR_MS = 250;

    private SoltarArchivos() {
    }

    /**
     * @param ventana  root pane de la ventana (su glass pane pasa a ser la capa de aviso)
     * @param mensaje  texto de la capa mientras se arrastra
     * @param accion   recibe los archivos soltados
     */
    static void instalar(JRootPane ventana, String mensaje, Consumer<List<File>> accion) {
        instalar(ventana, mensaje, accion, null);
    }

    /**
     * Como {@link #instalar(JRootPane, String, Consumer)} y ademas acepta imagenes (por ejemplo
     * "Copiar imagen" en el navegador): soltadas o pegadas con Ctrl+V en cualquier parte de la
     * ventana. En un campo de texto, Ctrl+V sigue pegando texto si el portapapeles no tiene imagen.
     *
     * @param accionImagen recibe la imagen; null = no se aceptan imagenes sueltas
     */
    static void instalar(JRootPane ventana, String mensaje, Consumer<List<File>> accion,
                         Consumer<BufferedImage> accionImagen) {
        Objects.requireNonNull(accion, "accion");
        Capa capa = new Capa(mensaje);
        ventana.setGlassPane(capa);
        Timer ocultar = new Timer(OCULTAR_MS, e -> capa.setVisible(false));
        ocultar.setRepeats(false);
        Receptor receptor = new Receptor(capa, ocultar, accion, accionImagen);
        JComponent contenido = (JComponent) ventana.getContentPane();
        contenido.setTransferHandler(new Manejador(receptor, null));
        envolverHijos(contenido, receptor);
        if (accionImagen != null) {
            // Fuera de un campo de texto (foco en un boton, en el combo...) Ctrl+V tambien pega.
            // Los campos de texto tienen su propio Ctrl+V, que llega antes y pasa por su Manejador.
            ventana.registerKeyboardAction(e -> pegar(contenido),
                    KeyStroke.getKeyStroke(KeyEvent.VK_V, InputEvent.CTRL_DOWN_MASK),
                    JComponent.WHEN_IN_FOCUSED_WINDOW);
        }
    }

    private static void pegar(JComponent destino) {
        Transferable contenido;
        try {
            contenido = Toolkit.getDefaultToolkit().getSystemClipboard().getContents(null);
        } catch (IllegalStateException ex) {
            return;   // otra aplicacion tiene el portapapeles tomado: se ignora este Ctrl+V
        }
        if (contenido == null) {
            return;
        }
        TransferHandler.TransferSupport soporte = new TransferHandler.TransferSupport(destino, contenido);
        if (destino.getTransferHandler().canImport(soporte)) {
            destino.getTransferHandler().importData(soporte);
        }
    }

    /** La imagen del portapapeles como BufferedImage (Windows ya la entrega asi casi siempre). */
    private static BufferedImage aBufferedImage(Image imagen) {
        if (imagen instanceof BufferedImage b) {
            return b;
        }
        BufferedImage copia = new BufferedImage(Math.max(1, imagen.getWidth(null)),
                Math.max(1, imagen.getHeight(null)), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = copia.createGraphics();
        g.drawImage(imagen, 0, 0, null);
        g.dispose();
        return copia;
    }

    /** Campos de texto y listas: interceptan el arrastre antes que el content pane. */
    private static void envolverHijos(Container padre, Receptor receptor) {
        for (Component c : padre.getComponents()) {
            if ((c instanceof JTextComponent || c instanceof JList<?>) && c instanceof JComponent jc) {
                jc.setTransferHandler(new Manejador(receptor, jc.getTransferHandler()));
            }
            if (c instanceof Container hijo) {
                envolverHijos(hijo, receptor);
            }
        }
    }

    /** Lo comun a todos los manejadores de una ventana: la capa y la accion. */
    private record Receptor(Capa capa, Timer ocultar, Consumer<List<File>> accion,
                            Consumer<BufferedImage> accionImagen) {
        boolean aceptaImagenes() {
            return accionImagen != null;
        }

        void imagen(BufferedImage img) {
            ocultar.stop();
            capa.setVisible(false);
            SwingUtilities.invokeLater(() -> accionImagen.accept(img));
        }

        void arrastrando() {
            capa.setVisible(true);
            ocultar.restart();
        }

        void soltado(List<File> archivos) {
            ocultar.stop();
            capa.setVisible(false);
            // Fuera del drop: si la accion abre un dialogo modal no bloquea al Explorador
            SwingUtilities.invokeLater(() -> accion.accept(archivos));
        }
    }

    /** Acepta listas de archivos; lo demas (texto) se lo deja al manejador original. */
    private static final class Manejador extends TransferHandler {
        private final Receptor receptor;
        private final TransferHandler original;

        Manejador(Receptor receptor, TransferHandler original) {
            this.receptor = receptor;
            this.original = original;
        }

        /** Archivos, o una imagen si la ventana las acepta (la imagen gana al texto que la acompane). */
        private boolean esNuestro(TransferSupport soporte) {
            return soporte.isDataFlavorSupported(DataFlavor.javaFileListFlavor)
                    || receptor.aceptaImagenes() && soporte.isDataFlavorSupported(DataFlavor.imageFlavor);
        }

        @Override
        public boolean canImport(TransferSupport soporte) {
            if (esNuestro(soporte)) {
                if (soporte.isDrop()) {
                    soporte.setShowDropLocation(false);
                    if ((soporte.getSourceDropActions() & COPY) != 0) {
                        soporte.setDropAction(COPY);
                    }
                    receptor.arrastrando();
                }
                return true;
            }
            return original != null && original.canImport(soporte);
        }

        @Override
        public boolean importData(TransferSupport soporte) {
            if (!esNuestro(soporte)) {
                return original != null && original.importData(soporte);
            }
            try {
                if (!soporte.isDataFlavorSupported(DataFlavor.javaFileListFlavor)) {
                    Object imagen = soporte.getTransferable().getTransferData(DataFlavor.imageFlavor);
                    if (!(imagen instanceof Image img)) {
                        return false;
                    }
                    receptor.imagen(aBufferedImage(img));
                    return true;
                }
                List<File> archivos = new ArrayList<>();
                for (Object o : (List<?>) soporte.getTransferable().getTransferData(DataFlavor.javaFileListFlavor)) {
                    if (o instanceof File f) {
                        archivos.add(f);
                    }
                }
                receptor.soltado(archivos);
                return true;
            } catch (UnsupportedFlavorException | IOException ex) {
                Logger.getLogger(SoltarArchivos.class.getName()).log(Level.WARNING, "No se pudo leer lo soltado", ex);
                receptor.soltado(List.of());
                return false;
            }
        }

        @Override
        public int getSourceActions(JComponent c) {
            return original == null ? NONE : original.getSourceActions(c);
        }

        @Override
        public void exportToClipboard(JComponent comp, Clipboard clip, int action) {
            if (original != null) {
                original.exportToClipboard(comp, clip, action);
            }
        }
    }

    /** Capa semitransparente con borde punteado ACENTO y el mensaje centrado. */
    private static final class Capa extends JComponent {
        private final String mensaje;

        Capa(String mensaje) {
            this.mensaje = mensaje;
            setOpaque(false);
            setVisible(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g2.setColor(new Color(FONDO.getRed(), FONDO.getGreen(), FONDO.getBlue(), 200));
                g2.fillRect(0, 0, getWidth(), getHeight());

                int m = 14;
                g2.setColor(new Color(ACENTO.getRed(), ACENTO.getGreen(), ACENTO.getBlue(), 40));
                g2.fillRoundRect(m, m, getWidth() - 2 * m, getHeight() - 2 * m, 22, 22);
                g2.setColor(ACENTO);
                g2.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                        1f, new float[]{10f, 8f}, 0f));
                g2.drawRoundRect(m, m, getWidth() - 2 * m, getHeight() - 2 * m, 22, 22);

                int lado = 56;
                GlyphIcon icono = new GlyphIcon(Glifo.IMPORTAR, lado, ACENTO);
                Font f = fuente(Font.BOLD, 22);
                FontMetrics fm = g2.getFontMetrics(f);
                int alto = lado + 18 + fm.getHeight();
                int y = (getHeight() - alto) / 2;
                icono.paintIcon(this, g2, (getWidth() - lado) / 2, y);
                g2.setFont(f);
                g2.setColor(TEXTO);
                g2.drawString(mensaje, (getWidth() - fm.stringWidth(mensaje)) / 2, y + lado + 18 + fm.getAscent());
            } finally {
                g2.dispose();
            }
        }
    }
}
