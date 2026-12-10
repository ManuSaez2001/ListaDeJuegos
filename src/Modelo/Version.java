package Modelo;

import java.util.Arrays;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Version de la aplicacion con el formato de empaquetar.ps1: 1 a 3 numeros separados por puntos
 * ("2", "2.1", "2.1.0"), opcionalmente con una "v" delante como en las etiquetas de GitHub
 * ("v2.1.0"). Se comparan numero a numero: 2.10.0 es mayor que 2.9.3 y 2.1 es igual a 2.1.0.
 */
public final class Version implements Comparable<Version> {

    private static final Pattern FORMATO = Pattern.compile("\\d{1,9}(\\.\\d{1,9}){0,2}");

    private final int[] partes;

    private Version(int[] partes) {
        this.partes = partes;
    }

    /** IllegalArgumentException si el texto no es una version valida. */
    public static Version parse(String texto) {
        Objects.requireNonNull(texto, "texto");
        String limpio = texto.strip();
        if (limpio.startsWith("v") || limpio.startsWith("V")) {
            limpio = limpio.substring(1);
        }
        if (!FORMATO.matcher(limpio).matches()) {
            throw new IllegalArgumentException("Version no valida: \"" + texto + "\"");
        }
        String[] trozos = limpio.split("\\.");
        int[] partes = new int[3];
        for (int i = 0; i < trozos.length; i++) {
            partes[i] = Integer.parseInt(trozos[i]);
        }
        return new Version(partes);
    }

    public boolean esMayorQue(Version otra) {
        return compareTo(otra) > 0;
    }

    @Override
    public int compareTo(Version otra) {
        return Arrays.compare(partes, otra.partes);
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Version v && Arrays.equals(partes, v.partes);
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(partes);
    }

    /** Siempre con tres numeros: "2.1.0". */
    @Override
    public String toString() {
        return partes[0] + "." + partes[1] + "." + partes[2];
    }
}
