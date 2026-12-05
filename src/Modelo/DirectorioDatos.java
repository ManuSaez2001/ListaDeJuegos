package Modelo;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Carpeta donde viven los datos del usuario: las listas (<nombre>_listfile.json), el
 * lista.json del formato anterior y la carpeta imgs. Es la unica fuente de esa ruta.
 * <ol>
 * <li>{@code -Dlistadejuegos.datos=<carpeta>}: si se indica, manda (util para pruebas).</li>
 * <li>Empaquetada con jpackage: la carpeta del .exe (el lanzador define
 *     {@code jpackage.app-path} con la ruta del ejecutable). Los datos quedan junto a la
 *     aplicacion, no en %APPDATA%.</li>
 * <li>Desde el IDE: el directorio de trabajo (la raiz del proyecto).</li>
 * </ol>
 */
public final class DirectorioDatos {

    public static final String PROPIEDAD = "listadejuegos.datos";
    private static final String PROPIEDAD_JPACKAGE = "jpackage.app-path";

    private static final Path RAIZ = calcular();

    private DirectorioDatos() {
    }

    public static Path raiz() {
        return RAIZ;
    }

    /**
     * Comprueba que se pueda escribir en la carpeta de datos. Si la app se instalo en una
     * carpeta protegida (por ejemplo Program Files) avisa con un mensaje claro en vez de
     * fallar luego al guardar.
     */
    static void verificarEscritura() throws IOException {
        Files.createDirectories(RAIZ);
        Path prueba = null;
        try {
            prueba = Files.createTempFile(RAIZ, ".escritura", ".tmp");
        } catch (IOException e) {
            throw new IOException("No se puede escribir en la carpeta de la aplicacion (" + RAIZ + ").\n"
                    + "Mueve la carpeta de la aplicacion a una ubicacion con permisos de escritura "
                    + "(por ejemplo Documentos) y vuelve a abrirla.", e);
        } finally {
            if (prueba != null) {
                Files.deleteIfExists(prueba);
            }
        }
    }

    private static Path calcular() {
        Path elegida = desdePropiedad(System.getProperty(PROPIEDAD), false);
        if (elegida == null) {
            elegida = desdePropiedad(System.getProperty(PROPIEDAD_JPACKAGE), true);
        }
        if (elegida == null) {
            elegida = Paths.get(System.getProperty("user.dir"));
        }
        return elegida.toAbsolutePath().normalize();
    }

    /** La ruta de la propiedad (o su carpeta si es la del ejecutable); null si no hay o no es valida. */
    private static Path desdePropiedad(String valor, boolean esEjecutable) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        try {
            Path p = Paths.get(valor).toAbsolutePath();
            return esEjecutable ? p.getParent() : p;
        } catch (InvalidPathException e) {
            return null;
        }
    }
}
