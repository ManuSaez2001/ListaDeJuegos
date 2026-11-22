package Modelo;

// Ajusta los imports de Generador y ListaDTO segun tus paquetes.
import DTO.ListaDTO;
import Json.Generador;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.prefs.Preferences;
import java.util.regex.Pattern;

/**
 * Administra los archivos de lista: <raiz>/<nombre>_listfile.json
 * Solo se ocupa de los ARCHIVOS (crear, listar, recordar la ultima usada);
 * cargar y guardar el contenido sigue en Generador / Sistema.
 */
public class RepositorioListas {

    public static final String SUFIJO = "_listfile.json";
    private static final int LARGO_MAX = 50;
    private static final Pattern PROHIBIDOS = Pattern.compile("[\\\\/:*?\"<>|\\p{Cntrl}]");
    private static final Pattern RESERVADOS = Pattern.compile("(?i)(con|prn|aux|nul|com[1-9]|lpt[1-9])");

    private final Path raiz;
    private final Preferences prefs = Preferences.userNodeForPackage(RepositorioListas.class);

    public RepositorioListas(Path raiz) {
        this.raiz = raiz;
    }

    public Path getRaiz() {
        return raiz;
    }

    public Path rutaDe(String nombre) {
        return raiz.resolve(nombre + SUFIJO);
    }

    /**
     * Devuelve el nombre sin espacios sobrantes, o lanza IllegalArgumentException
     * con un mensaje listo para mostrarle al usuario (puedes envolverlo en tu FormatException).
     */
    public static String validarNombre(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("El nombre de la lista no puede estar vacio");
        }
        String n = nombre.trim();
        if (n.length() > LARGO_MAX) {
            throw new IllegalArgumentException("El nombre es demasiado largo (maximo " + LARGO_MAX + " caracteres)");
        }
        if (PROHIBIDOS.matcher(n).find()) {
            throw new IllegalArgumentException("El nombre no puede contener \\ / : * ? \" < > |");
        }
        if (n.endsWith(".")) {
            throw new IllegalArgumentException("El nombre no puede terminar en punto");
        }
        if (RESERVADOS.matcher(n).matches()) {
            throw new IllegalArgumentException("Ese nombre esta reservado por Windows");
        }
        return n;
    }

    public static String nombreDe(Path archivo) {
        String f = archivo.getFileName().toString();
        return f.endsWith(SUFIJO) ? f.substring(0, f.length() - SUFIJO.length()) : f;
    }

    /** Nombres de las listas existentes, ordenados. */
    public List<String> listar() throws IOException {
        List<String> nombres = new ArrayList<>();
        if (!Files.isDirectory(raiz)) {
            return nombres;
        }
        try (DirectoryStream<Path> ds = Files.newDirectoryStream(raiz, "*" + SUFIJO)) {
            for (Path p : ds) {
                nombres.add(nombreDe(p));
            }
        }
        Collections.sort(nombres, String.CASE_INSENSITIVE_ORDER);
        return nombres;
    }

    /** Crea una lista vacia. Nunca pisa una existente. */
    public Path crear(String nombre) throws IOException {
        String n = validarNombre(nombre);
        Path ruta = rutaDe(n);
        if (Files.exists(ruta)) {
            throw new IOException("Ya existe una lista llamada \"" + n + "\"");
        }
        Files.createDirectories(raiz);
        Generador.actualizarListaEnJson(new ListaDTO(), ruta.toString());
        return ruta;
    }

    /** Copia un JSON existente (por ejemplo el viejo lista.json) al esquema <nombre>_listfile.json. */
    public Path adoptar(Path existente, String nombre) throws IOException {
        String n = validarNombre(nombre);
        Path ruta = rutaDe(n);
        if (Files.exists(ruta)) {
            throw new IOException("Ya existe una lista llamada \"" + n + "\"");
        }
        Files.createDirectories(raiz);
        Files.copy(existente, ruta);
        return ruta;
    }

    public String getUltimaLista() {
        return prefs.get("ultimaLista", null);
    }

    public void setUltimaLista(String nombre) {
        prefs.put("ultimaLista", nombre);
    }

    /** Lista a abrir al iniciar: la ultima usada si sigue existiendo, si no la primera; null si no hay ninguna. */
    public String listaInicial() throws IOException {
        List<String> todas = listar();
        String ultima = getUltimaLista();
        if (ultima != null && todas.contains(ultima)) {
            return ultima;
        }
        return todas.isEmpty() ? null : todas.get(0);
    }
}
