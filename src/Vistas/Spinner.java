package Vistas;

import java.awt.BasicStroke;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;
import javax.swing.JComponent;
import javax.swing.Timer;

import static Vistas.Tema.ACENTO;
import static Vistas.Tema.BORDE;

/** Indicador de carga: un arco de ACENTO girando sobre un anillo de BORDE. Solo anima mientras esta visible. */
class Spinner extends JComponent {

    private static final int GROSOR = 5;
    private final Timer timer;
    private int angulo;

    Spinner(int tamano) {
        setPreferredSize(new Dimension(tamano, tamano));
        setMinimumSize(getPreferredSize());
        setMaximumSize(getPreferredSize());
        setOpaque(false);
        timer = new Timer(16, e -> {
            if (isShowing()) {   // oculto (otra pestana de un CardLayout): no repintar
                angulo = (angulo + 6) % 360;
                repaint();
            }
        });
    }

    @Override
    public void addNotify() {
        super.addNotify();
        timer.start();
    }

    @Override
    public void removeNotify() {
        timer.stop();
        super.removeNotify();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int lado = Math.min(getWidth(), getHeight()) - GROSOR;
        float x = (getWidth() - lado) / 2f;
        float y = (getHeight() - lado) / 2f;
        g2.setStroke(new BasicStroke(GROSOR, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(BORDE);
        g2.draw(new Arc2D.Float(x, y, lado, lado, 0, 360, Arc2D.OPEN));
        g2.setColor(ACENTO);
        g2.draw(new Arc2D.Float(x, y, lado, lado, -angulo, 100, Arc2D.OPEN));
        g2.dispose();
    }
}
