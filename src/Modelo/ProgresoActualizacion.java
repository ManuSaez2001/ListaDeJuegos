package Modelo;

/** Avisos de progreso de Actualizador.preparar (se llaman desde el hilo que descarga). */
@FunctionalInterface
public interface ProgresoActualizacion {

    enum Fase { DESCARGANDO, VERIFICANDO, PREPARANDO }

    /**
     * @param hecho bytes descargados (solo en DESCARGANDO; 0 en las demas fases)
     * @param total bytes totales (solo en DESCARGANDO; 0 en las demas fases)
     */
    void avanzar(Fase fase, long hecho, long total);
}
