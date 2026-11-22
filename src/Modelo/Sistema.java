/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package Modelo;

import DTO.ListaDTO;
import DTO.ListaManager;
import Exceptions.FormatException;
import Json.Generador;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Date;
import java.util.Objects;

/**
 *
 * @author Nico
 */
public class Sistema {
    private static Sistema instancia;
    private Lista lista;
    private final String rutaBase = System.getProperty("user.dir")+"/" + "lista.json";
    
    private Sistema() throws IOException{
        lista = new Lista();
        cargarLista();
        crearCarpetaImagenes();
    }
    
    public static Sistema getInstancia() throws IOException{
        if(instancia == null){
            instancia = new Sistema();
        }
        return instancia;
    }
    
    public void registrarJuego(String name, Tier tier, String imageRoute, Date endDate) throws FormatException{
        if(name == null || name.isBlank()){
            throw new FormatException("El nombre del juego no puede estar vacio");
        }
        String rutaNueva = copiarImagenADirectorio(imageRoute, name,"/imgs");
        Juego nuevoJuego = new Juego(name,tier,rutaNueva,endDate);
        lista.registrarJuego(nuevoJuego);
        
    }
    public ArrayList<String> getTiers(){
        ArrayList<String> resultado = new ArrayList<>();
        for(Tier tier: Tier.values()){
            resultado.add(tier.getNombre());
        }
        return resultado;
    }

    private void cargarLista() throws IOException {
        ListaDTO dto = Generador.cargarLista(rutaBase);
        if(dto != null){
            ListaManager.fromDTOToLista(dto, lista);
        }
        lista.avisar(Lista.Eventos.nuevoJuego);
    }

    public ArrayList<Juego> getListaCompletaJuegos() {
        return lista.getJuegos();
    }

    public Lista getLista() throws IOException {
        return lista;
    }

    public Juego buscarJuegoPorNombre(String nombre) {
        return lista.buscarJuegoPorNombre(nombre);
    }

    public void eliminarJuego(Juego juego) {
        lista.eliminarJuego(juego);
    }

    public void guardarDatos() throws IOException {
        Generador.actualizarListaEnJson(ListaManager.fromListaToDTO(lista), rutaBase);
    }

    public void editarJuego(String name, Tier tierReal, int rango, String imageRoute,
                            Date fechaFin, Juego juegoOg) throws FormatException {
        if (name == null || name.isBlank()) {
            throw new FormatException("El nombre del juego no puede estar vacio");
        }

        String rutaVieja = juegoOg.getImage();
        String rutaNueva = rutaVieja;

        boolean cambioImagen = !Objects.equals(imageRoute, rutaVieja);
        boolean cambioNombre = !name.equals(juegoOg.getName());

        if (cambioImagen || cambioNombre) {
            rutaNueva = copiarImagenADirectorio(imageRoute, name, "/imgs");
            // Se borra la vieja solo despues de copiar bien, y solo si es otro archivo
            if (rutaVieja != null && !rutaVieja.equals(rutaNueva)) {
                new File(rutaVieja).delete();
            }
        }

        lista.editarJuego(juegoOg, name, tierReal, rango - 1, rutaNueva, fechaFin);
    }
    public int obtenerRangoDeJuego(Juego juego){
        return lista.getRank(juego);
    }

    private String copiarImagenADirectorio(String imageRoute,String nombreJuego,String carpeta) {
        File originalFile = new File(imageRoute);
        String tipo = "";
        int dotIndex = imageRoute.lastIndexOf('.');
        if (dotIndex > 0) {
            tipo = "."+imageRoute.substring(dotIndex + 1);
        }
        File nuevoFile = new File(System.getProperty("user.dir") + carpeta, nombreJuego+tipo);
        try{
            Files.copy(originalFile.toPath(),nuevoFile.toPath());
            return nuevoFile.getAbsolutePath();
        }catch(Exception e){
            System.out.println(e.getMessage());
            return "";
        }
    }

    private void crearCarpetaImagenes() {
        String rootDir = System.getProperty("user.dir");
        String folderName = "imgs";
        File newFolder = new File(rootDir, folderName);
        if (!newFolder.exists()) {
            boolean isCreated = newFolder.mkdir();
            if (isCreated) {
                System.out.println("Folder created successfully: " + newFolder.getAbsolutePath());
            } else {
                System.out.println("Failed to create the folder.");
            }
        } else {
            System.out.println("Folder already exists: " + newFolder.getAbsolutePath());
        }
    }
    public String importarLista(File file) throws IOException {
        return ImportadorListas.importar(file,lista, Paths.get(System.getProperty("user.dir"), "imgs")).toString();
    }
}
