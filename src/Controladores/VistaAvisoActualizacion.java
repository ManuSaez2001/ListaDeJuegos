package Controladores;

/** Avisos de actualizacion en la ventana principal. Todos los metodos se llaman en el EDT. */
public interface VistaAvisoActualizacion {

    /** La busqueda automatica al arrancar encontro una version nueva. */
    void avisarActualizacionDisponible(String versionNueva);

    /** La app se acaba de actualizar. 'detalle': lo que paso con las listas (puede estar vacio). */
    void avisarActualizado(String versionNueva, String detalle, boolean conErrores);
}
