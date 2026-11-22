/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package Modelo;

/**
 *
 * @author Nico
 */
public enum Tier {
    LIFECHANGER("Life Changer"),S("Actually Solid"),A("Pretty Good"),B("Not bad"),C("It fell");

    private final String nombre;
    Tier(String nom){
        this.nombre = nom;
    }
    public String getNombre(){
        return nombre;
    }
    public static Tier fromNombre(String nombre) {
        for (Tier tier : Tier.values()) {
            if (tier.getNombre().equalsIgnoreCase(nombre)) {
                return tier;
            }
        }
        return null;
    }
}
