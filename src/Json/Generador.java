package Json;

import DTO.ListaDTO;
import DTO.ListaManager;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

/**
 * Lectura y escritura de las listas en JSON.
 * <p>
 * El guardado es a prueba de cortes: se escribe primero en "<archivo>.tmp" y luego se
 * reemplaza el original con un movimiento atomico, asi que si la app se cierra a mitad de
 * escritura el archivo anterior queda intacto. Antes de reemplazarlo se deja una copia del
 * guardado anterior en "<archivo>.bak".
 */
public final class Generador {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String EXT_TEMPORAL = ".tmp";
    private static final String EXT_COPIA = ".bak";

    private Generador() {
    }

    public static void actualizarListaEnJson(ListaDTO lista, String rutaArchivo) throws IOException {
        Path destino = Paths.get(rutaArchivo);
        Path temporal = destino.resolveSibling(destino.getFileName() + EXT_TEMPORAL);
        try (Writer writer = Files.newBufferedWriter(temporal, StandardCharsets.UTF_8)) {
            GSON.toJson(lista, writer);
        } catch (IOException | RuntimeException e) {
            Files.deleteIfExists(temporal);
            throw e;
        }
        if (Files.isRegularFile(destino) && Files.size(destino) > 0) {
            Files.copy(destino, rutaCopiaSeguridad(destino), StandardCopyOption.REPLACE_EXISTING);
        }
        try {
            Files.move(temporal, destino, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(temporal, destino, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    /** Si el archivo no existe se crea con una lista vacia. */
    public static ListaDTO cargarLista(String rutaArchivo) throws IOException {
        Path archivo = Paths.get(rutaArchivo);
        if (!Files.exists(archivo)) {
            actualizarListaEnJson(ListaManager.dtoVacio(), rutaArchivo);
        }
        // InputStreamReader (no newBufferedReader): reemplaza bytes invalidos en vez de fallar, como antes FileReader
        try (Reader reader = new InputStreamReader(Files.newInputStream(archivo), StandardCharsets.UTF_8)) {
            return GSON.fromJson(reader, ListaDTO.class);
        }
    }

    /** Copia del guardado anterior de 'archivo' ("<archivo>.bak"). */
    public static Path rutaCopiaSeguridad(Path archivo) {
        return archivo.resolveSibling(archivo.getFileName() + EXT_COPIA);
    }
}
