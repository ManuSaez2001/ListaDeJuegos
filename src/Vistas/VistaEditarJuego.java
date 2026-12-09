package Vistas;

import Controladores.ListaController;
import Modelo.Juego;
import java.awt.Frame;
import java.io.File;
import java.time.LocalDate;

/** Dialogo para editar un juego existente. */
public class VistaEditarJuego extends VistaFormularioJuego {

    private final Juego juego;

    public VistaEditarJuego(Frame parent, boolean modal, ListaController controller, Juego juego) {
        super(parent, modal, controller, "Editar juego", "Guardar cambios", Glifo.CHECK, true);
        this.juego = juego;
        cargarDatosJuego();
    }

    @Override
    protected boolean guardar(String nombre, Object tier, String rank, String imagen,
                              LocalDate fecha, boolean platinado, boolean rejugado, String horas) {
        return controller.editarJuego(nombre, tier, rank, imagen, fecha, platinado, rejugado, horas, juego);
    }

    private void cargarDatosJuego() {
        txtNombre.setText(juego.getName());
        slcTier.setSelectedItem(controller.getTierDe(juego));
        txtRank.setText(String.valueOf(controller.getGameRank(juego)));
        selFecha.setFecha(ListaController.aLocalDate(juego.getEndDate()));
        chkPlatinado.setSelected(juego.isPlatinado());
        chkRejugado.setSelected(juego.isRejugado());
        txtHoras.setText(ListaController.horasATexto(juego.getHoras()));
        // Si la portada guardada ya no existe, el juego se edita como "sin imagen"
        String ruta = juego.getRutaImagenAbsoluta();
        setImagen(ruta != null && new File(ruta).isFile() ? ruta : "");
    }
}
