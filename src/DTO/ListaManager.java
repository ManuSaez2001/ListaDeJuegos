/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package DTO;

import Modelo.Lista;

/**
 *
 * @author Nico
 */
public class ListaManager {
    
    public static void fromDTOToLista(ListaDTO dto, Lista lista){
        lista.setJuegos(dto.juegos);
        lista.setLifeChanger(dto.rankLifeChanger);
        lista.setS(dto.rankS);
        lista.setA(dto.rankA);
        lista.setB(dto.rankB);
        lista.setC(dto.rankC);
    }
    public static ListaDTO fromListaToDTO(Lista lista){
        ListaDTO dto = new ListaDTO();
        dto.juegos = lista.getJuegos();
        dto.rankLifeChanger = lista.getLifeChanger();
        dto.rankS = lista.getS();
        dto.rankA = lista.getA();
        dto.rankB = lista.getB();
        dto.rankC = lista.getC();
        return dto;
    }
    
}
