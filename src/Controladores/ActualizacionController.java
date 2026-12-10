package Controladores;

import Exceptions.ActualizacionException;
import Modelo.Actualizador;
import Modelo.InfoActualizacion;
import Modelo.ProgresoActualizacion;
import Modelo.ResumenMigracion;
import Modelo.Sistema;
import Modelo.Version;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.SwingWorker;

/**
 * Orquesta las actualizaciones: la busqueda automatica al arrancar, el boton "Buscar
 * actualizaciones" y la instalacion. El trabajo lento (red, disco) va en SwingWorker; las
 * vistas solo se tocan en el EDT.
 */
public class ActualizacionController {

    private static final Logger LOG = Logger.getLogger(ActualizacionController.class.getName());

    /** Version desde la que se actualizo, si la app se abrio justo despues de actualizarse. */
    private static Optional<Version> versionAnterior = Optional.empty();

    private final Actualizador actualizador = new Actualizador();
    private final VistaAvisoActualizacion vistaPrincipal;
    private InfoActualizacion disponible;   // ultimo release mas nuevo encontrado
    private SwingWorker<?, ?> tarea;         // busqueda o descarga en curso del dialogo

    public ActualizacionController(VistaAvisoActualizacion vistaPrincipal) {
        this.vistaPrincipal = Objects.requireNonNull(vistaPrincipal, "vistaPrincipal");
    }

    /** Lo llama main con los argumentos de la linea de comandos (el instalador pasa la version anterior). */
    public static void registrarArgumentos(String[] argumentos) {
        versionAnterior = Actualizador.versionAnteriorDe(argumentos);
    }

    /** false desde el IDE: no hay .exe que actualizar. */
    public boolean actualizacionesDisponibles() {
        return actualizador.puedeActualizarse();
    }

    /** Hay una version nueva ya encontrada (por la busqueda automatica o el boton). */
    public boolean hayVersionNueva() {
        return disponible != null;
    }

    // =====================================================================
    //  Al arrancar
    // =====================================================================

    /**
     * Se llama cuando la ventana principal ya tiene una lista abierta (despues de la primera
     * ejecucion, para no tapar ese dialogo). Si la app se acaba de actualizar, migra las listas
     * y lo avisa; si no, busca en segundo plano y solo avisa si hay una version nueva (sin
     * conexion o con GitHub caido no molesta al usuario: el boton sigue disponible).
     */
    public void alArrancar() {
        if (!actualizador.puedeActualizarse()) {
            return;
        }
        actualizador.limpiarRestos();
        if (versionAnterior.isPresent()) {
            avisarActualizado(versionAnterior.get());
            versionAnterior = Optional.empty();
            return;
        }
        new SwingWorker<Optional<InfoActualizacion>, Void>() {
            @Override
            protected Optional<InfoActualizacion> doInBackground() throws Exception {
                return actualizador.buscar();
            }

            @Override
            protected void done() {
                try {
                    Optional<InfoActualizacion> info = get();
                    if (info.isPresent()) {
                        disponible = info.get();
                        vistaPrincipal.avisarActualizacionDisponible(disponible.version().toString());
                    }
                } catch (ExecutionException e) {
                    // Busqueda automatica: un fallo (sin internet, limite de GitHub) se registra pero no se muestra
                    LOG.log(Level.INFO, "No se pudo buscar actualizaciones al arrancar", e.getCause());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    private void avisarActualizado(Version anterior) {
        String nueva = String.valueOf(actualizador.getVersionInstalada());
        StringBuilder detalle = new StringBuilder("Se actualizó desde la versión ").append(anterior).append('.');
        boolean conErrores = false;
        try {
            ResumenMigracion resumen = Sistema.getInstancia().migrarTodasLasListas();
            List<String> migradas = resumen.migradas();
            if (!migradas.isEmpty()) {
                detalle.append("\n\n").append(migradas.size() == 1
                                ? "Se pasó al formato nuevo la lista \"" + migradas.get(0) + "\""
                                : "Se pasaron al formato nuevo " + migradas.size() + " listas")
                        .append(" (el archivo original queda como <nombre>_listfile.v1.json).");
            }
            if (!resumen.errores().isEmpty()) {
                conErrores = true;
                detalle.append("\n\nNo se pudieron pasar al formato nuevo:\n")
                        .append(String.join("\n", resumen.errores()));
            }
        } catch (IOException e) {
            conErrores = true;
            detalle.append("\n\nNo se pudieron revisar las listas: ").append(e.getMessage())
                    .append("\nCada lista se pasará al formato nuevo cuando la abras.");
        }
        vistaPrincipal.avisarActualizado(nueva, detalle.toString(), conErrores);
    }

    // =====================================================================
    //  Dialogo
    // =====================================================================

    /** Boton "Buscar actualizaciones": busca y muestra el resultado en el dialogo. */
    public void buscar(IVistaActualizacion dialogo) {
        Objects.requireNonNull(dialogo, "dialogo");
        if (!actualizador.puedeActualizarse()) {
            dialogo.mostrarError("Las actualizaciones solo funcionan en la aplicación instalada (ListaDeJuegos.exe), "
                    + "no al ejecutarla desde el código.");
            return;
        }
        dialogo.mostrarBuscando();
        SwingWorker<Optional<InfoActualizacion>, Void> busqueda = new SwingWorker<>() {
            @Override
            protected Optional<InfoActualizacion> doInBackground() throws Exception {
                return actualizador.buscar();
            }

            @Override
            protected void done() {
                if (isCancelled()) {
                    return;
                }
                try {
                    Optional<InfoActualizacion> info = get();
                    if (info.isPresent()) {
                        disponible = info.get();
                        mostrarDisponible(dialogo);
                    } else {
                        disponible = null;
                        dialogo.mostrarSinNovedades(actualizador.getVersionInstalada().toString());
                    }
                } catch (ExecutionException e) {
                    dialogo.mostrarError(mensajeDe(e.getCause()));
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        };
        tarea = busqueda;
        busqueda.execute();
    }

    /** Muestra en el dialogo la version ya encontrada (la del aviso automatico). */
    public void mostrarDisponible(IVistaActualizacion dialogo) {
        Objects.requireNonNull(dialogo, "dialogo");
        if (disponible == null) {
            buscar(dialogo);
            return;
        }
        dialogo.mostrarDisponible(disponible.version().toString(),
                actualizador.getVersionInstalada().toString(), disponible.notas());
    }

    /** El usuario acepto: descarga, guarda la lista abierta, lanza el instalador y cierra la app. */
    public void actualizar(IVistaActualizacion dialogo) {
        Objects.requireNonNull(dialogo, "dialogo");
        InfoActualizacion info = disponible;
        if (info == null) {
            buscar(dialogo);
            return;
        }
        dialogo.mostrarProgreso("Conectando…", -1, true);
        SwingWorker<Path, Paso> descarga = new SwingWorker<>() {
            @Override
            protected Path doInBackground() throws Exception {
                return actualizador.preparar(info, (fase, hecho, total) -> publish(paso(fase, hecho, total)));
            }

            @Override
            protected void process(List<Paso> pasos) {
                if (!isCancelled()) {
                    Paso ultimo = pasos.get(pasos.size() - 1);
                    dialogo.mostrarProgreso(ultimo.texto(), ultimo.porcentaje(), true);
                }
            }

            @Override
            protected void done() {
                if (isCancelled()) {
                    return;
                }
                try {
                    instalar(dialogo, get());
                } catch (ExecutionException e) {
                    dialogo.mostrarError(mensajeDe(e.getCause()));
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        };
        tarea = descarga;
        descarga.execute();
    }

    /** En el EDT: guarda la lista y lanza el instalador; si algo falla no se instala nada. */
    private void instalar(IVistaActualizacion dialogo, Path nuevaApp) {
        try {
            Sistema.getInstancia().guardarDatos();
        } catch (IOException e) {
            actualizador.limpiarRestos();
            dialogo.mostrarError("No se pudo guardar la lista antes de actualizar, así que no se instaló nada:\n"
                    + e.getMessage());
            return;
        }
        dialogo.mostrarProgreso("Instalando…", -1, false);
        SwingWorker<Void, Void> lanzar = new SwingWorker<>() {
            @Override
            protected Void doInBackground() throws Exception {
                actualizador.lanzarInstalador(nuevaApp);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    dialogo.mostrarReiniciando();
                    dialogo.cerrarAplicacion();
                } catch (ExecutionException e) {
                    actualizador.limpiarRestos();
                    dialogo.mostrarError(mensajeDe(e.getCause()));
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        };
        tarea = lanzar;
        lanzar.execute();
    }

    /** Cancela la busqueda o la descarga en curso (lo descargado se borra). */
    public void cancelar() {
        if (tarea != null && !tarea.isDone()) {
            tarea.cancel(true);
        }
        tarea = null;
    }

    /** Hay una descarga o instalacion que no se debe interrumpir cerrando el dialogo sin mas. */
    public boolean ocupado() {
        return tarea != null && !tarea.isDone();
    }

    private static String mensajeDe(Throwable causa) {
        if (causa instanceof ActualizacionException) {
            return causa.getMessage();
        }
        LOG.log(Level.SEVERE, "Error inesperado al actualizar", causa);
        return "Error inesperado al actualizar: " + causa;
    }

    // ---------- Progreso ----------

    private record Paso(String texto, int porcentaje) {
    }

    private static Paso paso(ProgresoActualizacion.Fase fase, long hecho, long total) {
        return switch (fase) {
            case DESCARGANDO -> total > 0
                    ? new Paso(String.format(Locale.forLanguageTag("es"), "Descargando… %.1f de %.1f MB",
                    hecho / 1048576.0, total / 1048576.0), (int) Math.min(100, hecho * 100 / total))
                    : new Paso(String.format(Locale.forLanguageTag("es"), "Descargando… %.1f MB", hecho / 1048576.0), -1);
            case VERIFICANDO -> new Paso("Comprobando la descarga…", -1);
            case PREPARANDO -> new Paso("Preparando la instalación…", -1);
        };
    }
}
