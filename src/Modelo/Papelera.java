package Modelo;

import java.awt.Desktop;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Borrado recuperable: manda el archivo a la papelera de reciclaje del sistema, asi un
 * borrado por error se puede deshacer desde ahi. Solo si el sistema no tiene papelera
 * (o no hay escritorio) se borra definitivamente.
 */
final class Papelera {

    private Papelera() {
    }

    static void mover(Path archivo) throws IOException {
        if (!Files.exists(archivo)) {
            return;
        }
        if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.MOVE_TO_TRASH)) {
            if (!Desktop.getDesktop().moveToTrash(archivo.toFile())) {
                throw new IOException("No se pudo mover a la papelera: " + archivo.getFileName());
            }
            return;
        }
        Files.delete(archivo);
    }
}
