/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package Controladores;

import Modelo.Juego;
import Modelo.Lista;
import Modelo.Sistema;
import Modelo.Tier;
import Observador.Observable;
import Observador.Observador;
import Vistas.VistaRegistrarJuego;
import java.io.File;
import java.io.IOException;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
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

    public boolean registrarJuego(String name, Object tier,String imageRoute, String date) {
        try{
            Tier tierReal = Tier.fromNombre((String)tier);
            Date fechaFin = dateParser(date);
            File archivo = new File(imageRoute);
            if(!archivo.exists() || !archivo.isFile()){
                vistaRegJuego.mostrarError("La ruta especificada está corrupta o no es correcta");
                return false;
            }
            String lowerCase = imageRoute.toLowerCase();
            if(!lowerCase.endsWith(".jpg") && !lowerCase.endsWith(".jpeg") && !lowerCase.endsWith(".png")){
                vistaRegJuego.mostrarError("Tipo de archivo incorrecto");
                return false;
            }
            sistema.registrarJuego(name, tierReal, imageRoute, fechaFin);
            return true;
        }catch(NumberFormatException e){
            vistaRegJuego.mostrarError("Por favor ingrese un numero mayor a cero");
        }catch(ParseException e){
            vistaRegJuego.mostrarError("Asegurese de usar el formato dd/MM/yyyy");
        }catch(Exception e){
            vistaRegJuego.mostrarError("Error inesperado");
            System.out.println(e.getMessage());
            System.out.println(Arrays.toString(e.getStackTrace()));
        }
        return false;
    }

    public void observarLista() throws IOException {
        sistema.getLista().agregarObservador(this);
    }

    public void setVistaRegJuego(VistaRegistrarJuego aThis) {
        vistaRegJuego = aThis;
    }

    public Juego buscarJuegoPorNombre(String nombre) {
        return sistema.buscarJuegoPorNombre(nombre);
    }

    public void eliminarJuego(Juego juego){
        sistema.eliminarJuego(juego);
    }

    public void guardarDatosLista() throws IOException {
        sistema.guardarDatos();
    }

    public boolean editarJuego(String name, Object tier, String rank,String imageRoute, String date, Juego juegoOg) {
        try{
            Tier tierReal = Tier.fromNombre((String)tier);
            int rango = Integer.parseInt(rank);
            if(rango < 0){
                throw new NumberFormatException();
            }
            Date fechaFin = dateParser(date);
            File archivo = new File(imageRoute);
            if(!archivo.exists() || !archivo.isFile()){
                vistaRegJuego.mostrarError("La ruta especificada está corrupta o no es correcta");
                return false;
            }
            String lowerCase = imageRoute.toLowerCase();
            if(!lowerCase.endsWith(".jpg") && !lowerCase.endsWith(".jpeg") && !lowerCase.endsWith(".png")){
                vistaRegJuego.mostrarError("Tipo de archivo incorrecto");
                return false;
            }
            sistema.editarJuego(name, tierReal, rango, imageRoute, fechaFin,juegoOg);
            return true;
        }catch(NumberFormatException e){
            vistaRegJuego.mostrarError("Por favor ingrese un numero mayor a cero");
        }catch(ParseException e){
            vistaRegJuego.mostrarError("Asegurese de usar el formato dd/MM/yyyy");
        }catch(Exception e){
            vistaRegJuego.mostrarError("Error inesperado");
            System.out.println(e.getMessage());
            System.out.println(Arrays.toString(e.getStackTrace()));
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
    public String importarLista(File file) throws IOException {
        return sistema.importarLista(file);
    }
    
    
    
}
