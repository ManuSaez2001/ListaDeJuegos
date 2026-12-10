package Modelo;

import java.net.URI;
import java.util.Objects;

/**
 * Una version publicada en GitHub Releases que se puede instalar.
 *
 * @param version la version publicada
 * @param notas   notas del release (texto plano, puede estar vacio)
 * @param urlZip  descarga del zip del programa
 * @param sha256  suma SHA-256 del zip en hexadecimal (la que publica GitHub para el archivo)
 * @param tamano  tamano del zip en bytes
 */
public record InfoActualizacion(Version version, String notas, URI urlZip, String sha256, long tamano) {

    public InfoActualizacion {
        Objects.requireNonNull(version, "version");
        Objects.requireNonNull(urlZip, "urlZip");
        Objects.requireNonNull(sha256, "sha256");
        notas = notas == null ? "" : notas.strip();
    }
}
