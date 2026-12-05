/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package Vistas;

import Modelo.Juego;
import Modelo.Tier;
import java.awt.Color;
import java.awt.Component;
import java.awt.Image;
import javax.swing.DefaultListCellRenderer;
import javax.swing.ImageIcon;
import javax.swing.JList;
import javax.swing.ListCellRenderer;

/**
 *
 * @author Nico
 */
public class Renderer extends DefaultListCellRenderer implements ListCellRenderer<Object> {
    @Override
    public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus){
        Juego juego = (Juego) value;
        setText(juego.getName());
        Image imagen = PortadaPlaceholder.imagenOPlaceholder(juego.getRutaImagenAbsoluta(), juego.getName(), 75, 100);
        setIcon(scaleImageIcon(new ImageIcon(imagen), 100, 100));
        switch(juego.getTier()){
            case Tier.LIFECHANGER :
                setBackground(new Color(255,127,127));
                break;
            case Tier.S :
                setBackground(new Color(255,191,127));
                break;
            case Tier.A :
                setBackground(new Color(255,223,127));
                break;
            case Tier.B :
                setBackground(new Color(255,255,127));
                break;
            case Tier.C :
                setBackground(new Color(191,255,127));
                break;
            default :
                setBackground(list.getBackground());
                break;
        }
        if(isSelected){
            setBackground(list.getSelectionBackground());
            setForeground(list.getSelectionForeground());
        }else{
            setForeground(list.getForeground());
        }
        setEnabled(true);
        setFont(list.getFont());
        return this;
    }
    public static ImageIcon scaleImageIcon(ImageIcon icon, int maxWidth, int maxHeight) {
        Image img = icon.getImage();
        int width = img.getWidth(null);
        int height = img.getHeight(null);

        // Calcular la escala manteniendo la relación de aspecto
        double scaleX = (double) maxWidth / width;
        double scaleY = (double) maxHeight / height;
        double scale = Math.min(scaleX, scaleY);

        int newWidth = (int) (width * scale);
        int newHeight = (int) (height * scale);

        // Crear una nueva imagen escalada
        Image scaledImage = img.getScaledInstance(newWidth, newHeight, Image.SCALE_SMOOTH);
        return new ImageIcon(scaledImage);
    }
}
