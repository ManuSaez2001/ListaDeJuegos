package Modelo;

import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Las portadas viven siempre en <raiz de la app>/imgs. En los JSON se guarda la
 * ruta relativa a la raiz ("imgs/<archivo>") para que las listas sigan
 * funcionando aunque se mueva la carpeta del proyecto.
 */
public final class RutasImagenes {

    static final Path RAIZ = DirectorioDatos.raiz();
    static final String CARPETA = "imgs";
    /** Formatos de portada aceptados (webp gracias al plugin TwelveMonkeys de ImageIO). */
    public static final List<String> EXTENSIONES = List.of("jpg", "jpeg", "png", "webp");
    /** Largo maximo del nombre del archivo de una portada (sin extension). */
    static final int MAX_NOMBRE_ARCHIVO = 120;
    /** Nombres de dispositivo de Windows: no se pueden usar como nombre de archivo. */
    private static final Set<String> RESERVADOS = Set.of("CON", "PRN", "AUX", "NUL",
            "COM1", "COM2", "COM3", "COM4", "COM5", "COM6", "COM7", "COM8", "COM9",
            "LPT1", "LPT2", "LPT3", "LPT4", "LPT5", "LPT6", "LPT7", "LPT8", "LPT9");

    private RutasImagenes() {
    }

    public static Path carpetaImagenes() {
        return RAIZ.resolve(CARPETA);
    }

    /** true si el nombre del archivo termina en una de las EXTENSIONES (sin importar mayusculas). */
    public static boolean esFormatoValido(String ruta) {
        String minusculas = ruta.toLowerCase(Locale.ROOT);
        return EXTENSIONES.stream().anyMatch(ext -> minusculas.endsWith("." + ext));
    }

    /**
     * Archivo libre en 'carpeta' para la portada de 'nombreJuego': "<nombre><ext>" o, si ya
     * existe, "<nombre> (2)<ext>", "(3)"... Nunca devuelve un archivo existente, asi que copiar
     * ahi no pisa la portada de otro juego ni la de otra lista.
     */
    static Path destinoLibre(Path carpeta, String nombreJuego, String ext) {
        String base = nombreArchivo(nombreJuego);
        Path destino = carpeta.resolve(base + ext);
        for (int n = 2; Files.exists(destino); n++) {
            destino = carpeta.resolve(base + " (" + n + ")" + ext);
        }
        return destino;
    }

    /**
     * Nombre de archivo (sin extension) valido en Windows para la portada de 'nombreJuego'. El
     * nombre del juego se guarda tal cual en la lista; solo el archivo usa esta version:
     * <ul>
     * <li>"Zelda: Breath of the Wild" -> "Zelda - Breath of the Wild"; / \ | -> "-";
     * comillas dobles -> simples; ? * < > y caracteres de control se quitan.</li>
     * <li>Sin puntos ni espacios al final (Windows los descarta y el archivo no se encontraria).</li>
     * <li>Los nombres reservados (CON, NUL, COM1...) lo son aunque lleven extension: se les
     * añade "_".</li>
     * <li>Como mucho {@link #MAX_NOMBRE_ARCHIVO} caracteres, para no pasar el limite de ruta de Windows.</li>
     * </ul>
     */
    static String nombreArchivo(String nombreJuego) {
        String base = nombreJuego == null ? "" : nombreJuego
                .replaceAll("\\s*:\\s*", " - ")
                .replaceAll("[/\\\\|]", "-")
                .replace('"', '\'')
                .replaceAll("[?*<>\\p{Cntrl}]", "")
                .replaceAll("\\s+", " ")
                .strip();
        if (base.length() > MAX_NOMBRE_ARCHIVO) {
            base = base.substring(0, MAX_NOMBRE_ARCHIVO);
        }
        base = base.replaceAll("[. ]+$", "");
        if (base.isEmpty()) {
            return "juego";
        }
        int punto = base.indexOf('.');
        String raiz = (punto >= 0 ? base.substring(0, punto) : base).strip();
        if (RESERVADOS.contains(raiz.toUpperCase(Locale.ROOT))) {
            base = base + "_";
        }
        return base;
    }

    /** Extension del archivo con el punto (".jpg"), o "" si no tiene. */
    static String extension(Path archivo) {
        String nombre = archivo.getFileName().toString();
        int punto = nombre.lastIndexOf('.');
        return punto > 0 ? nombre.substring(punto) : "";
    }

    /** Ruta que se guarda en el JSON para un archivo de la carpeta imgs. */
    static String aRelativa(Path archivo) {
        return CARPETA + "/" + archivo.getFileName();
    }

    /** Ruta absoluta del archivo, o null si no hay imagen o la ruta no es valida. */
    public static Path resolver(String ruta) {
        if (ruta == null || ruta.isBlank()) {
            return null;
        }
        try {
            Path p = Paths.get(ruta);
            return (p.isAbsolute() ? p : RAIZ.resolve(p)).normalize();
        } catch (InvalidPathException e) {
            return null;
        }
    }

    /**
     * Convierte una ruta absoluta del formato anterior a relativa, si existe un
     * archivo con ese nombre en la carpeta imgs. Si no, la deja como esta.
     */
    static String normalizar(String ruta) {
        Path absoluta = resolver(ruta);
        if (absoluta == null || !Paths.get(ruta).isAbsolute()) {
            return ruta;
        }
        Path enCarpeta = carpetaImagenes().resolve(absoluta.getFileName());
        return Files.isRegularFile(enCarpeta) ? aRelativa(enCarpeta) : ruta;
    }
}
