/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Main.java to edit this template
 */
package listadejuegos;

import Vistas.VistaMenuInicio;
import java.io.IOException;
import com.formdev.flatlaf.FlatDarkLaf;

/**
 *
 * @author Nico
 */
public class ListaDeJuegos {

    /**
     * @param args the command line arguments
     */
    public static void main(String[] args) {
        FlatDarkLaf.setup();
        try{
            new VistaMenuInicio().setVisible(true);
        }catch(IOException e){
            e.printStackTrace();
            return;
        }
    }
    
}
