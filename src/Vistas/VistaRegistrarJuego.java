package Vistas;

import Controladores.ListaController;
import java.awt.Frame;
import java.time.LocalDate;

/** Dialogo para registrar un juego nuevo (la imagen es opcional). */
public class VistaRegistrarJuego extends VistaFormularioJuego {

    public VistaRegistrarJuego(Frame parent, boolean modal, ListaController controller) {
        super(parent, modal, controller, "Registrar juego", "Registrar juego", Glifo.MAS, false);
    }

    @Override
    protected boolean guardar(String nombre, Object tier, String rank, String imagen,
                              LocalDate fecha, boolean platinado, boolean rejugado, String horas) {
        return controller.registrarJuego(nombre, tier, imagen, fecha, platinado, rejugado, horas);
    }
}
