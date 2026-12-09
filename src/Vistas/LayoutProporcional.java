package Vistas;

import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Insets;
import java.awt.LayoutManager;
import java.util.Objects;

/**
 * Dos componentes en columna: 'arriba' ocupa una fraccion fija del alto disponible y 'abajo' el
 * resto, a todo el ancho. Si 'abajo' no cabe en su parte, 'arriba' cede lo necesario (nunca se
 * recorta 'abajo'). Para la ficha del juego: la portada mantiene su proporcion aunque cambien
 * los datos de debajo.
 */
final class LayoutProporcional implements LayoutManager {

    private final Component arriba;
    private final Component abajo;
    private final double fraccion;
    private final int separacion;

    /** 'fraccion': parte del alto (sin la separacion) para 'arriba', entre 0 y 1. */
    LayoutProporcional(Component arriba, Component abajo, double fraccion, int separacion) {
        if (fraccion <= 0 || fraccion >= 1) {
            throw new IllegalArgumentException("La fraccion tiene que estar entre 0 y 1: " + fraccion);
        }
        this.arriba = Objects.requireNonNull(arriba, "arriba");
        this.abajo = Objects.requireNonNull(abajo, "abajo");
        this.fraccion = fraccion;
        this.separacion = separacion;
    }

    @Override
    public void layoutContainer(Container padre) {
        Insets in = padre.getInsets();
        int ancho = Math.max(0, padre.getWidth() - in.left - in.right);
        int alto = Math.max(0, padre.getHeight() - in.top - in.bottom - separacion);
        int minimoAbajo = abajo.getPreferredSize().height;
        int altoArriba = Math.max(0, Math.min((int) Math.round(alto * fraccion), alto - minimoAbajo));
        arriba.setBounds(in.left, in.top, ancho, altoArriba);
        abajo.setBounds(in.left, in.top + altoArriba + separacion, ancho, alto - altoArriba);
    }

    @Override
    public Dimension preferredLayoutSize(Container padre) {
        Dimension a = arriba.getPreferredSize();
        Dimension b = abajo.getPreferredSize();
        Insets in = padre.getInsets();
        // Alto con el que 'abajo' ocupa justo su parte
        int alto = Math.max(a.height + separacion + b.height,
                (int) Math.ceil(b.height / (1 - fraccion)) + separacion);
        return new Dimension(Math.max(a.width, b.width) + in.left + in.right, alto + in.top + in.bottom);
    }

    @Override
    public Dimension minimumLayoutSize(Container padre) {
        Dimension b = abajo.getMinimumSize();
        Insets in = padre.getInsets();
        return new Dimension(b.width + in.left + in.right, b.height + separacion + in.top + in.bottom);
    }

    @Override
    public void addLayoutComponent(String nombre, Component c) {
        // Los dos componentes se reciben en el constructor
    }

    @Override
    public void removeLayoutComponent(Component c) {
        // Los dos componentes se reciben en el constructor
    }
}
