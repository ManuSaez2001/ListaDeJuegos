package Controladores;

import Exceptions.FormatException;
import Modelo.Juego;
import Modelo.Lista;
import Modelo.Sistema;
import Modelo.Tier;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** Datos para la pestana Tier List: los juegos de cada tier, en orden de ranking. */
public class TierListController {

    private final Sistema sistema;

    public TierListController() throws IOException {
        sistema = Sistema.getInstancia();
    }

    /** Nombre de la lista abierta (cabecera de la imagen exportada). */
    public String getNombreLista() {
        return sistema.getNombreListaActual();
    }

    /** Los tiers de la lista abierta, del mejor al peor. */
    public List<Tier> getTiers() {
        return sistema.getTiers();
    }

    public ArrayList<Juego> getJuegos(Tier tier) throws IOException {
        return sistema.getLista().getLista(tier);
    }

    // Edicion de tiers. FormatException: datos invalidos (no cambio nada), con el mensaje para
    // el usuario. IOException: el cambio se hizo pero no se pudo guardar (se reintenta al cerrar).

    /** 'indice': posicion del nuevo tier (0 = el mejor; Integer.MAX_VALUE = al final). */
    public Tier agregarTier(String nombre, String color, int indice) throws FormatException, IOException {
        return sistema.agregarTier(nombre, color, indice);
    }

    public void editarTier(Tier tier, String nombre, String color) throws FormatException, IOException {
        sistema.editarTier(tier, nombre, color);
    }

    public void moverTier(Tier tier, int indice) throws FormatException, IOException {
        sistema.moverTier(tier, indice);
    }

    /** 'destino' recibe los juegos del tier eliminado (null si no tiene). */
    public void eliminarTier(Tier tier, Tier destino) throws FormatException, IOException {
        sistema.eliminarTier(tier, destino);
    }

    /** Cuantos juegos tiene el tier (para avisar antes de eliminarlo). */
    public int cantidadDeJuegos(Tier tier) throws IOException {
        return sistema.getLista().getLista(tier).size();
    }

    public boolean puedeAgregarTier() {
        return sistema.getTiers().size() < Lista.MAX_TIERS;
    }

    public boolean puedeEliminarTier() {
        return sistema.getTiers().size() > 1;
    }

    /** Drag and drop: deja 'juego' en 'tier' en la posicion 'indice' (0 = primero) y guarda. */
    public void moverJuego(Juego juego, Tier tier, int indice) throws IOException {
        sistema.moverJuego(juego, tier, indice);
    }

    // Juegos "nuevos": se destacan en la imagen exportada. Solo en memoria: no se guardan y se
    // pierden al cerrar la app o abrir otra lista.

    public boolean esNuevo(Juego juego) {
        return sistema.esNuevo(juego);
    }

    public int cantidadNuevos() {
        return sistema.cantidadNuevos();
    }

    public void marcarNuevo(Juego juego, boolean nuevo) {
        sistema.marcarNuevo(juego, nuevo);
    }

    public void quitarNuevos() {
        sistema.quitarNuevos();
    }
}
