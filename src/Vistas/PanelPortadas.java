package Vistas;

import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Insets;
import java.awt.LayoutManager;
import javax.swing.JPanel;
import javax.swing.JViewport;
import javax.swing.SwingUtilities;

/**
 * Portadas de un tier en flujo de izquierda a derecha con saltos de linea.
 * A diferencia de un FlowLayout, la altura preferida se calcula con el ancho que el
 * panel tendra realmente (el del viewport menos lo que ocupa a su izquierda), asi
 * que al agrandar o achicar la ventana la fila se ajusta a las lineas que necesita.
 */
class PanelPortadas extends JPanel {

    static final int SEPARACION = 5;
    /**
     * Client property: la portada sigue en el panel (para no cortar el arrastre que la
     * mueve) pero no ocupa lugar ni se dibuja.
     */
    static final String FUERA_DEL_FLUJO = "PanelPortadas.fueraDelFlujo";
    /** Ancho que ocupa a la izquierda del panel dentro del viewport (etiqueta + separacion). */
    private final int anchoAIzquierda;

    PanelPortadas(int anchoAIzquierda) {
        this.anchoAIzquierda = anchoAIzquierda;
        setLayout(new Flujo());
    }

    /** Ancho disponible: el actual si ya se distribuyo, si no el del viewport. */
    private int anchoDisponible() {
        JViewport viewport = (JViewport) SwingUtilities.getAncestorOfClass(JViewport.class, this);
        if (viewport != null && viewport.getWidth() > 0) {
            return viewport.getWidth() - anchoAIzquierda;
        }
        return getWidth() > 0 ? getWidth() : Integer.MAX_VALUE;
    }

    private class Flujo implements LayoutManager {
        @Override
        public void addLayoutComponent(String name, Component comp) {
        }

        @Override
        public void removeLayoutComponent(Component comp) {
        }

        @Override
        public Dimension preferredLayoutSize(Container parent) {
            return new Dimension(0, distribuir(parent, anchoDisponible(), false));
        }

        @Override
        public Dimension minimumLayoutSize(Container parent) {
            return preferredLayoutSize(parent);
        }

        @Override
        public void layoutContainer(Container parent) {
            distribuir(parent, parent.getWidth(), true);
        }

        /** Coloca (o solo mide) los componentes visibles; devuelve el alto total. */
        private int distribuir(Container parent, int ancho, boolean colocar) {
            Insets in = parent.getInsets();
            int limite = ancho - in.right;
            int x = in.left + SEPARACION;
            int y = in.top + SEPARACION;
            int altoLinea = 0;
            for (Component c : parent.getComponents()) {
                if (!c.isVisible()) {
                    continue;
                }
                if (Boolean.TRUE.equals(((javax.swing.JComponent) c).getClientProperty(FUERA_DEL_FLUJO))) {
                    if (colocar) {
                        c.setBounds(0, 0, 0, 0);
                    }
                    continue;
                }
                Dimension d = c.getPreferredSize();
                if (x > in.left + SEPARACION && x + d.width + SEPARACION > limite) {
                    x = in.left + SEPARACION;
                    y += altoLinea + SEPARACION;
                    altoLinea = 0;
                }
                if (colocar) {
                    c.setBounds(x, y, d.width, d.height);
                }
                x += d.width + SEPARACION;
                altoLinea = Math.max(altoLinea, d.height);
            }
            return y + altoLinea + SEPARACION + in.bottom;
        }
    }
}
