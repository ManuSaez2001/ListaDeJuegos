/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package Controladores;

import Modelo.Juego;
import Modelo.Sistema;
import Vistas.VistaTierListInicio;
import java.io.IOException;
import java.util.ArrayList;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 *
 * @author Nico
 */
public class TierListController{
    
    VistaTierListInicio vista;
    Sistema sistema;
    public TierListController(VistaTierListInicio vst){
        vista = vst;
        try {
            sistema = Sistema.getInstancia();
        } catch (IOException ex) {
            Logger.getLogger(TierListController.class.getName()).log(Level.SEVERE, null, ex);
        }
    }

    public ArrayList<Juego> getLifeChanger() {
        try {
            return sistema.getLista().getLifeChanger();
        } catch (IOException ex) {
            Logger.getLogger(TierListController.class.getName()).log(Level.SEVERE, null, ex);
            return null;
        }
    }

    public ArrayList<Juego> getS() {
        try {
            return sistema.getLista().getS();
        } catch (IOException ex) {
            Logger.getLogger(TierListController.class.getName()).log(Level.SEVERE, null, ex);
            return null;
        }
    }

    public ArrayList<Juego> getA() {
        try {
            return sistema.getLista().getA();
        } catch (IOException ex) {
            Logger.getLogger(TierListController.class.getName()).log(Level.SEVERE, null, ex);
            return null;
        }
    }

    public ArrayList<Juego> getB() {
        try {
            return sistema.getLista().getB();
        } catch (IOException ex) {
            Logger.getLogger(TierListController.class.getName()).log(Level.SEVERE, null, ex);
            return null;
        }
    }

    public ArrayList<Juego> getC() {
        try {
            return sistema.getLista().getC();
        } catch (IOException ex) {
            Logger.getLogger(TierListController.class.getName()).log(Level.SEVERE, null, ex);
            return null;
        }
    }
    
    
    
}
