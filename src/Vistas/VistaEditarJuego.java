package Vistas;

import Controladores.ListaController;
import Modelo.Juego;
import java.awt.Frame;
import java.io.File;
import java.text.SimpleDateFormat;

/** Dialogo para editar un juego existente. */
public class VistaEditarJuego extends VistaFormularioJuego {

    private final Juego juego;

    public VistaEditarJuego(Frame parent, boolean modal, ListaController controller, Juego juego) {
        super(parent, modal, controller, "Editar juego", "Guardar cambios", Glifo.CHECK, true);
        this.juego = juego;
        cargarDatosJuego();
    }

    @Override
    protected boolean guardar(String nombre, Object tier, String rank, String imagen, String fecha) {
        return controller.editarJuego(nombre, tier, rank, imagen, fecha, juego);
    }

    private void cargarDatosJuego() {
        txtNombre.setText(juego.getName());
        slcTier.setSelectedIndex(juego.getTier().ordinal());
        txtRank.setText(String.valueOf(controller.getGameRank(juego)));
        if (juego.getEndDate() != null) {
            txtFecha.setText(new SimpleDateFormat("dd/MM/yyyy").format(juego.getEndDate()));
        }
        // Si la portada guardada ya no existe, el juego se edita como "sin imagen"
        String ruta = juego.getRutaImagenAbsoluta();
        setImagen(ruta != null && new File(ruta).isFile() ? ruta : "");
    }
}
