package Modelo;

/**
 * Tiers de una lista, del mejor al peor. En el JSON se guarda el nombre de la constante
 * (LIFECHANGER, S...), asi que el nombre visible se puede cambiar sin romper los archivos.
 * Es la unica fuente de los nombres que se muestran (combo, pildora, tier list, imagen).
 */
public enum Tier {
    LIFECHANGER("Life Changer"), S("Actually Solid"), A("Pretty Good"), B("Not Bad Not Good"), C("It Fell");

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
