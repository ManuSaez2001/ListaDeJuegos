/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package Json;
import DTO.ListaDTO;
import Modelo.Lista;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.awt.List;
import java.io.File;
import java.io.FileReader;

import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
/**
 *
 * @author Nico
 */
public class Generador {
    private static Gson gson = new GsonBuilder().setPrettyPrinting().create();
    
    
    public static void actualizarListaEnJson(ListaDTO lista, String rutaArchivo) throws IOException {
        try (FileWriter writer = new FileWriter(rutaArchivo)) {
            gson.toJson(lista, writer);
        }
    }

    public static ListaDTO cargarLista(String rutaArchivo) throws IOException {
        File archivo = new File(rutaArchivo);
        if(!archivo.exists()){
            inicializarJson(rutaArchivo);
        }
        try (FileReader reader = new FileReader(rutaArchivo)) {
            return gson.fromJson(reader, ListaDTO.class);
        }
    }

    private static void inicializarJson(String rutaArchivo) throws IOException {
        ListaDTO lista = new ListaDTO(); // Crear una instancia vacía
        try (FileWriter writer = new FileWriter(rutaArchivo)) {
            gson.toJson(lista, writer); // Serializar la instancia vacía
        }
    }
    
}
