package Vistas;

import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

import static Vistas.Imagenes.*;
import static Vistas.Tema.*;

class GlyphIcon implements Icon {
    private final Glifo glifo;
    private final int size;
    private final Color color;

    /** color == null: usa el foreground del componente. */
    GlyphIcon(Glifo glifo, int size, Color color) {
        this.glifo = glifo;
        this.size = size;
        this.color = color;
    }

    @Override
    public void paintIcon(Component c, Graphics g, int x, int y) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g2.setColor(color != null ? color : c.getForeground());
        g2.translate(x, y);
        float s = size;
        g2.setStroke(new BasicStroke(s * 0.11f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

        switch (glifo) {
            case MAS: {
                g2.draw(new Line2D.Float(s * 0.5f, s * 0.15f, s * 0.5f, s * 0.85f));
                g2.draw(new Line2D.Float(s * 0.15f, s * 0.5f, s * 0.85f, s * 0.5f));
                break;
            }
            case LAPIZ: {
                g2.setStroke(new BasicStroke(s * 0.2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
                g2.draw(new Line2D.Float(s * 0.32f, s * 0.68f, s * 0.78f, s * 0.22f));
                Path2D punta = new Path2D.Float();
                punta.moveTo(s * 0.12f, s * 0.88f);
                punta.lineTo(s * 0.2f, s * 0.6f);
                punta.lineTo(s * 0.4f, s * 0.8f);
                punta.closePath();
                g2.fill(punta);
                break;
            }
            case BASURA: {
                g2.draw(new Line2D.Float(s * 0.15f, s * 0.25f, s * 0.85f, s * 0.25f));
                Path2D asa = new Path2D.Float();
                asa.moveTo(s * 0.38f, s * 0.25f);
                asa.lineTo(s * 0.38f, s * 0.12f);
                asa.lineTo(s * 0.62f, s * 0.12f);
                asa.lineTo(s * 0.62f, s * 0.25f);
                g2.draw(asa);
                g2.fill(new RoundRectangle2D.Float(s * 0.22f, s * 0.33f, s * 0.56f, s * 0.55f, 3, 3));
                break;
            }
            case LUPA: {
                g2.draw(new Ellipse2D.Float(s * 0.12f, s * 0.12f, s * 0.5f, s * 0.5f));
                g2.draw(new Line2D.Float(s * 0.56f, s * 0.56f, s * 0.88f, s * 0.88f));
                break;
            }
            case BIBLIOTECA: {
                g2.fill(new RoundRectangle2D.Float(s * 0.10f, s * 0.15f, s * 0.20f, s * 0.70f, 2, 2));
                g2.fill(new RoundRectangle2D.Float(s * 0.38f, s * 0.15f, s * 0.20f, s * 0.70f, 2, 2));
                g2.fill(new RoundRectangle2D.Float(s * 0.66f, s * 0.22f, s * 0.20f, s * 0.63f, 2, 2));
                break;
            }
            case COPA: {
                Path2D copa = new Path2D.Float();
                copa.moveTo(s * 0.22f, s * 0.12f);
                copa.lineTo(s * 0.78f, s * 0.12f);
                copa.lineTo(s * 0.66f, s * 0.56f);
                copa.lineTo(s * 0.34f, s * 0.56f);
                copa.closePath();
                g2.fill(copa);
                g2.fill(new RoundRectangle2D.Float(s * 0.44f, s * 0.56f, s * 0.12f, s * 0.2f, 2, 2));
                g2.fill(new RoundRectangle2D.Float(s * 0.28f, s * 0.76f, s * 0.44f, s * 0.12f, 3, 3));
                g2.setStroke(new BasicStroke(s * 0.08f));
                g2.draw(new Ellipse2D.Float(s * 0.04f, s * 0.18f, s * 0.2f, s * 0.24f));
                g2.draw(new Ellipse2D.Float(s * 0.76f, s * 0.18f, s * 0.2f, s * 0.24f));
                break;
            }
            case IMPORTAR: {
                g2.draw(new Line2D.Float(s * 0.5f, s * 0.1f, s * 0.5f, s * 0.62f));
                Path2D flecha = new Path2D.Float();
                flecha.moveTo(s * 0.28f, s * 0.42f);
                flecha.lineTo(s * 0.5f, s * 0.64f);
                flecha.lineTo(s * 0.72f, s * 0.42f);
                g2.draw(flecha);
                g2.draw(new Line2D.Float(s * 0.15f, s * 0.88f, s * 0.85f, s * 0.88f));
                break;
            }
            case IMAGEN: {
                g2.draw(new RoundRectangle2D.Float(s * 0.1f, s * 0.18f, s * 0.8f, s * 0.64f, 4, 4));
                g2.fill(new Ellipse2D.Float(s * 0.6f, s * 0.3f, s * 0.14f, s * 0.14f));
                Path2D monte = new Path2D.Float();
                monte.moveTo(s * 0.18f, s * 0.74f);
                monte.lineTo(s * 0.4f, s * 0.46f);
                monte.lineTo(s * 0.56f, s * 0.64f);
                monte.lineTo(s * 0.66f, s * 0.56f);
                monte.lineTo(s * 0.82f, s * 0.74f);
                g2.draw(monte);
                break;
            }
            case CHECK: {
                Path2D check = new Path2D.Float();
                check.moveTo(s * 0.15f, s * 0.52f);
                check.lineTo(s * 0.4f, s * 0.76f);
                check.lineTo(s * 0.86f, s * 0.26f);
                g2.draw(check);
                break;
            }
            case CRUZ: {
                g2.draw(new Line2D.Float(s * 0.22f, s * 0.22f, s * 0.78f, s * 0.78f));
                g2.draw(new Line2D.Float(s * 0.78f, s * 0.22f, s * 0.22f, s * 0.78f));
                break;
            }
            case CALENDARIO: {
                g2.draw(new RoundRectangle2D.Float(s * 0.12f, s * 0.2f, s * 0.76f, s * 0.68f, 4, 4));
                g2.draw(new Line2D.Float(s * 0.12f, s * 0.4f, s * 0.88f, s * 0.4f));
                g2.draw(new Line2D.Float(s * 0.32f, s * 0.1f, s * 0.32f, s * 0.26f));
                g2.draw(new Line2D.Float(s * 0.68f, s * 0.1f, s * 0.68f, s * 0.26f));
                break;
            }
            case RELOJ: {
                g2.draw(new Ellipse2D.Float(s * 0.12f, s * 0.12f, s * 0.76f, s * 0.76f));
                Path2D agujas = new Path2D.Float();
                agujas.moveTo(s * 0.5f, s * 0.28f);
                agujas.lineTo(s * 0.5f, s * 0.5f);
                agujas.lineTo(s * 0.66f, s * 0.62f);
                g2.draw(agujas);
                break;
            }
            case REJUGAR: {
                // Dos flechas en circulo, cada una de ~140 grados con su punta
                float r = s * 0.32f;
                float cx = s * 0.5f;
                float cy = s * 0.5f;
                for (int i = 0; i < 2; i++) {
                    float inicio = 30 + i * 180;
                    float barrido = 130;
                    g2.draw(new Arc2D.Float(cx - r, cy - r, 2 * r, 2 * r, inicio, barrido, Arc2D.OPEN));
                    // Arc2D gira en sentido antihorario: la punta sigue la tangente en el final del arco
                    double a = Math.toRadians(inicio + barrido);
                    double ex = cx + r * Math.cos(a);
                    double ey = cy - r * Math.sin(a);
                    double tx = -Math.sin(a);   // tangente (sentido del giro)
                    double ty = -Math.cos(a);
                    double nx = Math.cos(a);    // normal (hacia fuera)
                    double ny = -Math.sin(a);
                    double largo = s * 0.2;
                    Path2D punta = new Path2D.Double();
                    punta.moveTo(ex + tx * largo * 0.6, ey + ty * largo * 0.6);
                    punta.lineTo(ex + nx * largo * 0.55, ey + ny * largo * 0.55);
                    punta.lineTo(ex - nx * largo * 0.55, ey - ny * largo * 0.55);
                    punta.closePath();
                    g2.fill(punta);
                }
                break;
            }
            case ESTRELLA: {
                // Estrella de 5 puntas rellena
                Path2D estrella = new Path2D.Float();
                for (int i = 0; i < 10; i++) {
                    double radio = (i % 2 == 0 ? 0.42 : 0.18) * s;
                    double angulo = -Math.PI / 2 + i * Math.PI / 5;
                    float px = (float) (s * 0.5 + radio * Math.cos(angulo));
                    float py = (float) (s * 0.53 + radio * Math.sin(angulo));
                    if (i == 0) {
                        estrella.moveTo(px, py);
                    } else {
                        estrella.lineTo(px, py);
                    }
                }
                estrella.closePath();
                g2.fill(estrella);
                break;
            }
            case COPIAR: {
                g2.draw(new RoundRectangle2D.Float(s * 0.34f, s * 0.12f, s * 0.54f, s * 0.6f, 4, 4));
                Path2D atras = new Path2D.Float();
                atras.moveTo(s * 0.24f, s * 0.28f);
                atras.lineTo(s * 0.12f, s * 0.28f);
                atras.lineTo(s * 0.12f, s * 0.88f);
                atras.lineTo(s * 0.62f, s * 0.88f);
                atras.lineTo(s * 0.62f, s * 0.8f);
                g2.draw(atras);
                break;
            }
            case GUARDAR: {
                Path2D disco = new Path2D.Float();
                disco.moveTo(s * 0.14f, s * 0.14f);
                disco.lineTo(s * 0.7f, s * 0.14f);
                disco.lineTo(s * 0.86f, s * 0.3f);
                disco.lineTo(s * 0.86f, s * 0.86f);
                disco.lineTo(s * 0.14f, s * 0.86f);
                disco.closePath();
                g2.draw(disco);
                g2.fill(new RoundRectangle2D.Float(s * 0.3f, s * 0.14f, s * 0.34f, s * 0.2f, 2, 2));
                g2.draw(new RoundRectangle2D.Float(s * 0.3f, s * 0.56f, s * 0.4f, s * 0.3f, 2, 2));
                break;
            }
            case PALETA: {
                // Paleta de pintor: contorno con hueco para el pulgar y tres manchas de color
                Area paleta = new Area(new Ellipse2D.Float(s * 0.1f, s * 0.14f, s * 0.8f, s * 0.72f));
                paleta.subtract(new Area(new Ellipse2D.Float(s * 0.56f, s * 0.52f, s * 0.2f, s * 0.2f)));
                g2.draw(paleta);
                float d = s * 0.15f;
                g2.fill(new Ellipse2D.Float(s * 0.24f, s * 0.3f, d, d));
                g2.fill(new Ellipse2D.Float(s * 0.46f, s * 0.24f, d, d));
                g2.fill(new Ellipse2D.Float(s * 0.26f, s * 0.54f, d, d));
                break;
            }
            case FLECHA_ARRIBA:
            case FLECHA_ABAJO: {
                // Flecha vertical; la de abajo es la misma reflejada
                if (glifo == Glifo.FLECHA_ABAJO) {
                    g2.translate(0, s);
                    g2.scale(1, -1);
                }
                g2.draw(new Line2D.Float(s * 0.5f, s * 0.2f, s * 0.5f, s * 0.85f));
                Path2D punta = new Path2D.Float();
                punta.moveTo(s * 0.22f, s * 0.46f);
                punta.lineTo(s * 0.5f, s * 0.18f);
                punta.lineTo(s * 0.78f, s * 0.46f);
                g2.draw(punta);
                break;
            }
            case ACTUALIZAR: {
                // Circulo con una flecha hacia abajo dentro: descargar la version nueva
                g2.draw(new Ellipse2D.Float(s * 0.1f, s * 0.1f, s * 0.8f, s * 0.8f));
                g2.draw(new Line2D.Float(s * 0.5f, s * 0.28f, s * 0.5f, s * 0.68f));
                Path2D punta = new Path2D.Float();
                punta.moveTo(s * 0.33f, s * 0.52f);
                punta.lineTo(s * 0.5f, s * 0.69f);
                punta.lineTo(s * 0.67f, s * 0.52f);
                g2.draw(punta);
                break;
            }
            default:
                break;
        }
        g2.dispose();
    }

    @Override
    public int getIconWidth() {
        return size;
    }

    @Override
    public int getIconHeight() {
        return size;
    }
}
