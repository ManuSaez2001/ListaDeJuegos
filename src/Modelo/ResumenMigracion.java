package Modelo;

import java.util.List;

/**
 * Resultado de pasar todas las listas al formato actual.
 *
 * @param migradas nombres de las listas que se convirtieron
 * @param errores  un mensaje por cada lista que no se pudo convertir (quedo sin tocar)
 */
public record ResumenMigracion(List<String> migradas, List<String> errores) {

    public ResumenMigracion {
        migradas = List.copyOf(migradas);
        errores = List.copyOf(errores);
    }
}
