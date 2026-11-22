/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package Modelo;

import Observador.Observable;
import java.io.File;
import java.util.ArrayList;
import java.util.Collections;

/**
 *
 * @author Nico
 */
public class Lista extends Observable {
    private ArrayList<Juego> juegos = new ArrayList<>();
    private ArrayList<Juego> rankLifeChanger = new ArrayList<>();
    private ArrayList<Juego> rankS = new ArrayList<>();
    private ArrayList<Juego> rankA = new ArrayList<>();
    private ArrayList<Juego> rankB = new ArrayList<>();
    private ArrayList<Juego> rankC = new ArrayList<>();

    

    public enum Eventos{nuevoJuego};
    
    public Lista(){
        
    }
    public void setJuegos(ArrayList<Juego> juegos) {
        this.juegos = juegos;
    }

    public void setLifeChanger(ArrayList<Juego> rankLifeChanger) {
        this.rankLifeChanger = rankLifeChanger;
    }

    public void setS(ArrayList<Juego> rankS) {
        this.rankS = rankS;
    }

    public void setA(ArrayList<Juego> rankA) {
        this.rankA = rankA;
    }

    public void setB(ArrayList<Juego> rankB) {
        this.rankB = rankB;
    }

    public void setC(ArrayList<Juego> rankC) {
        this.rankC = rankC;
    }
    public ArrayList<Juego> getJuegos(){
        return juegos;
    }
    public ArrayList<Juego> getLifeChanger(){
        return rankLifeChanger;
    }
    public ArrayList<Juego> getS(){
        return rankS;
    }
    public ArrayList<Juego> getA(){
        return rankA;
    }
    public ArrayList<Juego> getB(){
        return rankB;
    }
    public ArrayList<Juego> getC(){
        return rankC;
    }
    public void registrarJuego(Juego juegoNuevo){
        switch(juegoNuevo.getTier()){
            case Tier.LIFECHANGER :
                addInTier(rankLifeChanger, juegoNuevo);
                break;
            case Tier.S :
                addInTier(rankS, juegoNuevo);
                break;
            case Tier.A :
                addInTier(rankA, juegoNuevo);
                break;
            case Tier.B :
                addInTier(rankB, juegoNuevo);
                break;
            case Tier.C :
                addInTier(rankC, juegoNuevo);
                break;
            default : 
                break;
        }
        avisar(Eventos.nuevoJuego);
    }
    
    public void addInTier(ArrayList<Juego> listaTier,Juego juegoNuevo){
        for(Juego j:listaTier){
            if(j.getRank() == juegoNuevo.getRank()){
                return;
            }
        }
        juegos.add(juegoNuevo);
        listaTier.add(juegoNuevo);
        listaTier.sort((j1, j2) -> Integer.compare(j1.getRank(), j2.getRank()));
    }
    
    public Juego buscarJuegoPorNombre(String nombre) {
        for(Juego j: juegos){
            if(j.getName().equals(nombre)){
                return j;
            }
        }
        return null;
    }
    public void eliminarJuego(Juego juego) {
        juegos.remove(juego);
        File imagen = new File(juego.getImage());
        imagen.delete();
        switch(juego.getTier()){
            case Tier.LIFECHANGER :
                rankLifeChanger.remove(juego);
                break;
            case Tier.S :
                rankS.remove(juego);
                break;
            case Tier.A :
                rankA.remove(juego);
                break;
            case Tier.B :
                rankB.remove(juego);
                break;
            case Tier.C :
                rankC.remove(juego);
                break;
            default : 
                break;
        }
        avisar(Eventos.nuevoJuego);
    }
}
