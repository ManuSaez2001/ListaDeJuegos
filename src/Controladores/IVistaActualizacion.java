package Controladores;

/** Dialogo de actualizacion: un estado a la vez. Todos los metodos se llaman en el EDT. */
public interface IVistaActualizacion {

    /** Buscando en GitHub (spinner). */
    void mostrarBuscando();

    /** No hay nada mas nuevo que la version instalada. */
    void mostrarSinNovedades(String versionInstalada);

    /** Hay una version nueva: se pregunta si actualizar. 'notas' puede estar vacio. */
    void mostrarDisponible(String versionNueva, String versionInstalada, String notas);

    /**
     * Descargando / preparando / instalando. 'porcentaje' entre 0 y 100, o -1 si no se sabe (barra
     * indeterminada). 'cancelable': false cuando ya no se puede volver atras (lanzando el instalador).
     */
    void mostrarProgreso(String texto, int porcentaje, boolean cancelable);

    /** Todo listo: la app se va a cerrar para que el instalador la reemplace. */
    void mostrarReiniciando();

    void mostrarError(String mensaje);

    /** Cierra la app sin preguntar (los datos ya se guardaron) para que el instalador siga. */
    void cerrarAplicacion();
}
