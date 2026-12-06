package Vistas;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.JComponent;

import static Vistas.Tema.textoSobre;

/** La etiqueta del tier tal como se vera en la Tier List (mismo tamano, letra y contraste). */
final class VistaPreviaTier extends JComponent {
    private String nombre = "";
    private Color color = Color.GRAY;

    VistaPreviaTier() {
        Dimension d = new Dimension(PanelTierList.ANCHO_ETIQUETA, PanelTierList.ALTO_PORTADA + 10);
        setPreferredSize(d);
        setMinimumSize(d);
        setMaximumSize(d);
    }

    void setNombre(String nombre) {
        this.nombre = nombre == null ? "" : nombre.strip();
        repaint();
    }

    String getNombre() {
        return nombre;
    }

    void setColor(Color color) {
        this.color = color;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setColor(color);
            g2.fillRect(0, 0, getWidth(), getHeight());
            if (nombre.isEmpty()) {
                return;
            }
            ImagenTierList.NombreTier ajustado = ImagenTierList.ajustarNombre(nombre, g2::getFontMetrics,
                    getWidth(), getHeight());
            g2.setFont(ajustado.fuente());
            g2.setColor(textoSobre(color));
            FontMetrics fm = g2.getFontMetrics();
            int y = (getHeight() - ajustado.lineas().size() * fm.getHeight()) / 2 + fm.getAscent();
            for (String linea : ajustado.lineas()) {
                g2.drawString(linea, (getWidth() - fm.stringWidth(linea)) / 2, y);
                y += fm.getHeight();
            }
        } finally {
            g2.dispose();
        }
    }
}
