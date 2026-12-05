package Modelo;

import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Locale;

/**
 * Las portadas viven siempre en <raiz de la app>/imgs. En los JSON se guarda la
 * ruta relativa a la raiz ("imgs/<archivo>") para que las listas sigan
 * funcionando aunque se mueva la carpeta del proyecto.
 */
public final class RutasImagenes {

    static final Path RAIZ = Paths.get(System.getProperty("user.dir"));
    static final String CARPETA = "imgs";
    /** Formatos de portada aceptados (webp gracias al plugin TwelveMonkeys de ImageIO). */
    public static final List<String> EXTENSIONES = List.of("jpg", "jpeg", "png", "webp");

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
        String base = nombreJuego.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", "_").trim();
        if (base.isEmpty()) {
            base = "juego";
        }
        Path destino = carpeta.resolve(base + ext);
        for (int n = 2; Files.exists(destino); n++) {
            destino = carpeta.resolve(base + " (" + n + ")" + ext);
        }
        return destino;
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
