/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package Controladores;

import Exceptions.FormatException;
import Modelo.Juego;
import Modelo.RutasImagenes;
import Modelo.Lista;
import Modelo.Sistema;
import Modelo.Tier;
import Observador.Observable;
import Observador.Observador;
import java.io.File;
import java.io.IOException;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.util.ArrayList;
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

    public ArrayList<String> ObtenerTiers() {
        return sistema.getTiers();
    }
    private Date dateParser(String date) throws ParseException{
        SimpleDateFormat formatter = new SimpleDateFormat("dd/MM/yyyy");
        return formatter.parse(date);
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

    public boolean registrarJuego(String name, Object tier,String imageRoute, String date) {
        try{
            Tier tierReal = Tier.fromNombre((String)tier);
            Date fechaFin = dateParser(date);
            String errorImagen = validarImagen(imageRoute);
            if(errorImagen != null){
                vistaRegJuego.mostrarError(errorImagen);
                return false;
            }
            sistema.registrarJuego(name, tierReal, imageRoute, fechaFin);
            return true;
        }catch(IOException e){
            // El juego quedo registrado; se reintentara guardar al cerrar o cambiar de lista
            vistaLista.mostrarError("No se pudo guardar la lista", e.getMessage());
            return true;
        }catch(NumberFormatException e){
            vistaRegJuego.mostrarError("Por favor ingrese un numero mayor a cero");
        }catch(ParseException e){
            vistaRegJuego.mostrarError("Asegurese de usar el formato dd/MM/yyyy");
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

    public boolean editarJuego(String name, Object tier, String rank,String imageRoute, String date, Juego juegoOg) {
        try{
            Tier tierReal = Tier.fromNombre((String)tier);
            int rango = Integer.parseInt(rank);
            if(rango < 1){   // el ranking empieza en 1 (0 daria indice -1)
                throw new NumberFormatException();
            }
            Date fechaFin = dateParser(date);
            String errorImagen = validarImagen(imageRoute);
            if(errorImagen != null){
                vistaRegJuego.mostrarError(errorImagen);
                return false;
            }
            sistema.editarJuego(name, tierReal, rango, imageRoute, fechaFin,juegoOg);
            return true;
        }catch(IOException e){
            // Los cambios quedaron aplicados; el error es del guardado o de borrar la portada vieja
            vistaLista.mostrarError("No se pudo completar la edicion", e.getMessage());
            return true;
        }catch(NumberFormatException e){
            vistaRegJuego.mostrarError("Por favor ingrese un numero mayor a cero");
        }catch(ParseException e){
            vistaRegJuego.mostrarError("Asegurese de usar el formato dd/MM/yyyy");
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