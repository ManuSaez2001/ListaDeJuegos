/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Interface.java to edit this template
 */
package Controladores;

import Modelo.Juego;
import java.util.ArrayList;

/**
 *
 * @author Nico
 */
public interface VistaLista {

    public void actualizarLista(ArrayList<Juego> juegos);

    /** Error que el usuario tiene que ver (por ejemplo, no se pudo guardar la lista). */
    public void mostrarError(String titulo, String mensaje);

}
