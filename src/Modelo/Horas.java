package Modelo;

import Exceptions.FormatException;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Horas que tomo completar un juego (opcional). Se escriben como "42", "42,5" o "42.5"
 * (con una "h" final opcional), como mucho con dos decimales.
 */
public final class Horas {

    /** Tope razonable para detectar errores de tipeo. */
    public static final double MAXIMO = 99_999;

    private static final Pattern FORMATO = Pattern.compile("\\d{1,5}([.,]\\d{1,2})?");

    private Horas() {
    }

    /** null si el texto esta vacio (sin horas). FormatException si no es un numero valido. */
    public static Double parsear(String texto) throws FormatException {
        if (texto == null) {
            return null;
        }
        String limpio = texto.strip();
        if (limpio.endsWith("h") || limpio.endsWith("H")) {
            limpio = limpio.substring(0, limpio.length() - 1).strip();
        }
        if (limpio.isEmpty()) {
            return null;
        }
        if (!FORMATO.matcher(limpio).matches()) {
            throw new FormatException("Las horas deben ser un número, p. ej. 42 o 42,5 (como mucho 2 decimales)");
        }
        double horas = Double.parseDouble(limpio.replace(',', '.'));
        if (horas <= 0 || horas > MAXIMO) {
            throw new FormatException("Las horas deben ser mayores que 0 y como mucho " + (int) MAXIMO);
        }
        return horas;
    }

    /** true si 'horas' es un valor que se puede guardar (los archivos editados a mano pueden traer basura). */
    public static boolean esValida(Double horas) {
        return horas != null && Double.isFinite(horas) && horas > 0 && horas <= MAXIMO;
    }

    /** Para el campo del formulario: "42,5" (sin "h"); "" si no hay horas. */
    public static String aTexto(Double horas) {
        return esValida(horas) ? formato().format(horas) : "";
    }

    /** Para mostrar: "42,5 h"; null si no hay horas. */
    public static String aTextoConUnidad(Double horas) {
        return esValida(horas) ? formato().format(horas) + " h" : null;
    }

    private static DecimalFormat formato() {
        return new DecimalFormat("0.##", DecimalFormatSymbols.getInstance(Locale.forLanguageTag("es")));
    }
}
