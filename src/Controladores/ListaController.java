/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package Controladores;

import Exceptions.FormatException;
import Modelo.Horas;
import Modelo.Juego;
import Modelo.RutasImagenes;
import Modelo.Lista;
import Modelo.Sistema;
import Modelo.Tier;
import Observador.Observable;
import Observador.Observador;
import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 *
 * @author Nico
 */
public class ListaController implements Observador{
    VistaLista vistaLista;
    IVistaRegistrarJuego vistaRegJuego;
    Sistema sistema;
    public ListaController(VistaLista vst) throws IOException{
        vistaLista = vst;
        sistema = Sistema.getInstancia();
        this.observarLista();
        vistaLista.actualizarLista(sistema.getListaCompletaJuegos());
    }
    @Override
    public void actualizar(Object evento, Observable origen) {
        vistaLista.actualizarLista(sistema.getListaCompletaJuegos());
    }

    /** Los tiers de la lista abierta, del mejor al peor (para el combo del formulario). */
    public List<Tier> ObtenerTiers() {
        return sistema.getTiers();
    }

    /** Tier en el que esta el juego. */
    public Tier getTierDe(Juego juego) {
        return sistema.getTierDe(juego);
    }
    /** La fecha es opcional: null = sin fecha de finalizacion. */
    private static Date aDate(LocalDate fecha) {
        return fecha == null ? null : Date.from(fecha.atStartOfDay(ZoneId.systemDefault()).toInstant());
    }

    /** Para cargar en el formulario la fecha guardada de un juego (null si no tiene). */
    public static LocalDate aLocalDate(Date fecha) {
        return fecha == null ? null : fecha.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }

    /** Para cargar en el formulario las horas guardadas de un juego ("" si no tiene). */
    public static String horasATexto(Double horas) {
        return Horas.aTexto(horas);
    }

    /** Para la ficha del juego: "42,5 h", o null si no tiene horas. */
    public static String horasParaMostrar(Double horas) {
        return Horas.aTextoConUnidad(horas);
    }

    /** Mensaje de error para la ruta de imagen, o null si es valida. Vacia = sin imagen (placeholder). */
    private static String validarImagen(String imageRoute) {
        if(imageRoute == null || imageRoute.isBlank()){
            return null;
        }
        if(!new File(imageRoute).isFile()){
            return "La ruta especificada está corrupta o no es correcta";
        }
        if(!RutasImagenes.esFormatoValido(imageRoute)){
            return "Tipo de archivo incorrecto (se aceptan " + String.join(", ", RutasImagenes.EXTENSIONES) + ")";
        }
        return null;
    }

    public boolean registrarJuego(String name, Object tier, String imageRoute, LocalDate fecha, boolean platinado,
                                  boolean rejugado, String horas) {
        try{
            Tier tierReal = tier instanceof Tier t ? t : null;   // Sistema avisa si no es valido
            Date fechaFin = aDate(fecha);
            Double horasJugadas = Horas.parsear(horas);
            String errorImagen = validarImagen(imageRoute);
            if(errorImagen != null){
                vistaRegJuego.mostrarError(errorImagen);
                return false;
            }
            sistema.registrarJuego(name, tierReal, imageRoute, fechaFin, platinado, rejugado, horasJugadas);
            return true;
        }catch(IOException e){
            // El juego quedo registrado; se reintentara guardar al cerrar o cambiar de lista
            vistaLista.mostrarError("No se pudo guardar la lista", e.getMessage());
            return true;
        }catch(NumberFormatException e){
            vistaRegJuego.mostrarError("Por favor ingrese un numero mayor a cero");
        }catch(FormatException e){
            vistaRegJuego.mostrarError(e.getMessage());
        }catch(Exception e){
            vistaRegJuego.mostrarError("Error inesperado: " + e.getMessage());
            Logger.getLogger(ListaController.class.getName()).log(Level.SEVERE, "Error inesperado", e);
        }
        return false;
    }

    public void observarLista() throws IOException {
        sistema.getLista().agregarObservador(this);
    }

    public void setVistaRegJuego(IVistaRegistrarJuego aThis) {
        vistaRegJuego = aThis;
    }

    public Juego buscarJuegoPorNombre(String nombre) {
        return sistema.buscarJuegoPorNombre(nombre);
    }

    public void eliminarJuego(Juego juego){
        try {
            sistema.eliminarJuego(juego);
        } catch (IOException e) {
            vistaLista.mostrarError("No se pudo eliminar por completo", e.getMessage());
        }
    }

    public void guardarDatosLista() throws IOException {
        sistema.guardarDatos();
    }

    public boolean editarJuego(String name, Object tier, String rank, String imageRoute, LocalDate fecha,
                               boolean platinado, boolean rejugado, String horas, Juego juegoOg) {
        try{
            Tier tierReal = tier instanceof Tier t ? t : null;   // Sistema avisa si no es valido
            int rango = Integer.parseInt(rank);
            if(rango < 1){   // el ranking empieza en 1 (0 daria indice -1)
                throw new NumberFormatException();
            }
            Date fechaFin = aDate(fecha);
            Double horasJugadas = Horas.parsear(horas);
            String errorImagen = validarImagen(imageRoute);
            if(errorImagen != null){
                vistaRegJuego.mostrarError(errorImagen);
                return false;
            }
            sistema.editarJuego(name, tierReal, rango, imageRoute, fechaFin, platinado, rejugado, horasJugadas, juegoOg);
            return true;
        }catch(IOException e){
            // Los cambios quedaron aplicados; el error es del guardado o de borrar la portada vieja
            vistaLista.mostrarError("No se pudo completar la edicion", e.getMessage());
            return true;
        }catch(NumberFormatException e){
            vistaRegJuego.mostrarError("Por favor ingrese un numero mayor a cero");
        }catch(FormatException e){
            vistaRegJuego.mostrarError(e.getMessage());
        }catch(Exception e){
            vistaRegJuego.mostrarError("Error inesperado: " + e.getMessage());
            Logger.getLogger(ListaController.class.getName()).log(Level.SEVERE, "Error inesperado", e);
        }
        return false;
    }
    public int getGameRank(Juego juego){
        return sistema.obtenerRangoDeJuego(juego);
    }

    public void prepararCerrar() {
        try {
            sistema.getLista().quitarObservador(this);
        } catch (IOException ex) {
            Logger.getLogger(ListaController.class.getName()).log(Level.SEVERE, null, ex);
        }
    }
    public String nombreDeArchivoImportado(File file) {
        return Sistema.nombreDeArchivoImportado(file);
    }

    public boolean existeLista(String nombre) {
        return sistema.existeLista(nombre);
    }

    public void validarArchivoDeLista(File file) throws IOException {
        sistema.validarArchivoDeLista(file);
    }

    public String importarLista(File file, String nombre) throws IOException {
        return sistema.importarLista(file, nombre);
    }

    // ---------- Listas (archivos <nombre>_listfile.json) ----------

    public boolean hayListaAbierta() {
        return sistema.hayListaAbierta();
    }

    public String getNombreListaActual() {
        return sistema.getNombreListaActual();
    }

    public List<String> listarListas() throws IOException {
        return sistema.listarListas();
    }

    /** Elimina la lista abierta (va a la papelera) y abre otra si queda alguna. */
    public void eliminarListaActual() throws IOException {
        sistema.eliminarListaActual();
    }

    public int cantidadDeJuegos() {
        return sistema.getListaCompletaJuegos().size();
    }

    public void crearLista(String nombre) throws IOException {
        sistema.crearLista(nombre);
    }

    public void abrirLista(String nombre) throws IOException {
        sistema.abrirLista(nombre);
    }

    public boolean hayListaVieja() {
        return sistema.hayListaVieja();
    }

    public void adoptarListaVieja(String nombre) throws IOException {
        sistema.adoptarListaVieja(nombre);
    }
}