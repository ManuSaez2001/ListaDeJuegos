package Controladores;

import Modelo.Juego;
import Modelo.Sistema;
import Modelo.Tier;
import java.io.IOException;
import java.util.ArrayList;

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

    public ArrayList<Juego> getJuegos(Tier tier) throws IOException {
        return sistema.getLista().getLista(tier);
    }

    /** Drag and drop: deja 'juego' en 'tier' en la posicion 'indice' (0 = primero) y guarda. */
    public void moverJuego(Juego juego, Tier tier, int indice) throws IOException {
        sistema.moverJuego(juego, tier, indice);
    }
}
