/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Main.java to edit this template
 */
package listadejuegos;

import Controladores.ActualizacionController;
import Vistas.Tema;
import Vistas.VistaMenuInicio;

import static Vistas.Tema.FONDO;
import static Vistas.Tema.TEXTO;

import java.awt.*;
import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;
import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLaf;

import javax.swing.*;

/**
 *
 * @author Nico
 */
public class ListaDeJuegos {
    /**
     * @param args the command line arguments
     */

    public static void main(String[] args) {
        // El instalador de actualizaciones vuelve a abrir la app con la version anterior como argumento
        ActualizacionController.registrarArgumentos(args);
        FlatDarkLaf.setup();
        // Menus emergentes y combos con el estilo de docs/UI.md
        Tema.instalarEstilosGlobales();

        // Enable FlatLaf window decorations
        FlatLaf.setUseNativeWindowDecorations(true);
        // Configure title bar
        UIManager.put("TitlePane.unifiedBackground", false);
        UIManager.put("TitlePane.background", FONDO);
        UIManager.put("TitlePane.inactiveBackground", FONDO);
        UIManager.put("TitlePane.foreground", TEXTO);
        UIManager.put("TitlePane.inactiveForeground", TEXTO);
        UIManager.put("TitlePane.font", new Font("SansSerif", Font.BOLD, 12));
        UIManager.put("TitlePane.iconSize", new Dimension(35, 30));
        // Swing solo desde el EDT
        SwingUtilities.invokeLater(() -> {
            try {
                new VistaMenuInicio().setVisible(true);
            } catch (IOException e) {
                // Sin ventana principal no hay app: se informa y se sale
                Logger.getLogger(ListaDeJuegos.class.getName()).log(Level.SEVERE, "No se pudo iniciar", e);
                JOptionPane.showMessageDialog(null, "No se pudo iniciar la aplicacion:\n" + e.getMessage(),
                        "Lista de videojuegos", JOptionPane.ERROR_MESSAGE);
                System.exit(1);
            }
        });
    }
}
