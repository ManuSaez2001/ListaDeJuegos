package Exceptions;

/** Fallo al buscar, descargar o instalar una actualizacion. El mensaje es para el usuario. */
public class ActualizacionException extends Exception {

    public ActualizacionException(String mensaje) {
        super(mensaje);
    }

    public ActualizacionException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
