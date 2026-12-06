package Modelo;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Un tier de una lista: identificador, nombre visible y color de la etiqueta. Cada lista tiene
 * los suyos, en orden del mejor al peor (ver Lista.getTiers).
 * <p>
 * El id no cambia nunca (renombrar solo cambia el nombre) y es lo que guarda cada juego en el
 * JSON. Los 5 tiers por defecto usan como id los nombres de las constantes del formato anterior
 * (LIFECHANGER, S, A, B, C), asi los "tier" de los archivos viejos siguen siendo validos.
 * <p>
 * El color se guarda como texto "#RRGGBB" para que el modelo no dependa de java.awt.
 */
public final class Tier {

    /** Color de un tier sin color valido (por ejemplo, un archivo editado a mano). */
    public static final String COLOR_POR_DEFECTO = "#C8C8C8";
    private static final Pattern COLOR = Pattern.compile("#[0-9A-Fa-f]{6}");
    /** Largo maximo del nombre (la etiqueta de la tier list mide 150 px). */
    public static final int MAX_NOMBRE = 30;

    private final String id;
    private String nombre;
    private String color;

    public Tier(String id, String nombre, String color) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("El tier no tiene id");
        }
        this.id = id;
        this.nombre = Objects.requireNonNull(nombre, "nombre");
        this.color = esColorValido(color) ? color.toUpperCase(Locale.ROOT) : COLOR_POR_DEFECTO;
    }

    /** Los tiers con los que empieza una lista nueva (y los de las listas del formato anterior). */
    public static List<Tier> porDefecto() {
        return List.of(
                new Tier("LIFECHANGER", "Life Changer", "#FF7F7F"),
                new Tier("S", "Actually Solid", "#FFBF7F"),
                new Tier("A", "Pretty Good", "#FFDF7F"),
                new Tier("B", "Not Bad Not Good", "#FFFF7F"),
                new Tier("C", "It Fell", "#BFFF7F"));
    }

    public static boolean esColorValido(String color) {
        return color != null && COLOR.matcher(color).matches();
    }

    public String getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    /** "#RRGGBB" */
    public String getColor() {
        return color;
    }

    void setNombre(String nombre) {
        this.nombre = Objects.requireNonNull(nombre, "nombre");
    }

    void setColor(String color) {
        if (!esColorValido(color)) {
            throw new IllegalArgumentException("Color invalido: " + color);
        }
        this.color = color.toUpperCase(Locale.ROOT);
    }

    /** Copia independiente (mismo id), para pasar los tiers de una lista a otra. */
    Tier copia() {
        return new Tier(id, nombre, color);
    }

    /** Dos tiers son el mismo si tienen el mismo id (aunque se haya renombrado). */
    @Override
    public boolean equals(Object o) {
        return this == o || (o instanceof Tier otro && id.equals(otro.id));
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    /** El nombre: lo que muestran el combo del formulario y similares. */
    @Override
    public String toString() {
        return nombre;
    }
}
