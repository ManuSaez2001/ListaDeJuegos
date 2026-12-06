package DTO;

import java.util.ArrayList;

/** Un tier en el archivo de lista (formato 2). */
public class TierDTO {
    public String id;
    public String nombre;
    /** "#RRGGBB" */
    public String color;
    /** Nombres de sus juegos, del mejor al peor. */
    public ArrayList<String> orden = new ArrayList<>();
}
