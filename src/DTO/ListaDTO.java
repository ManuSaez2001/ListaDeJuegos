package DTO;

import Modelo.Juego;
import java.util.ArrayList;

/**
 * Lo que se guarda en un archivo de lista (&lt;nombre&gt;_listfile.json).
 * <p>
 * Formato 2 (el actual): "version": 2, "tiers" (cada uno con id, nombre, color y el orden de
 * sus juegos por nombre) y "juegos" (cada uno con el id de su tier en "tier").
 * <p>
 * Formato 1 (anterior, solo se lee): sin "version" ni "tiers"; los 5 tiers fijos y el orden en
 * "rankLifeChanger", "rankS", "rankA", "rankB" y "rankC" (copias de los juegos). Esos campos
 * quedan en null al guardar, asi que Gson no los escribe. ListaManager distingue los formatos.
 * <p>
 * Para una lista nueva usar ListaManager.dtoVacio(): un ListaDTO recien construido no tiene
 * version, y se leeria como del formato anterior.
 */
public class ListaDTO {
    /** null en el formato 1. */
    public Integer version;
    /** null en el formato 1. */
    public ArrayList<TierDTO> tiers;
    public ArrayList<Juego> juegos = new ArrayList<>();

    // Formato 1 (solo lectura)
    public ArrayList<Juego> rankLifeChanger;
    public ArrayList<Juego> rankS;
    public ArrayList<Juego> rankA;
    public ArrayList<Juego> rankB;
    public ArrayList<Juego> rankC;
}
