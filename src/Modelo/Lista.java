package Modelo;

import Observador.Observable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;

public class Lista extends Observable {
    private ArrayList<Juego> juegos = new ArrayList<>();
    private ArrayList<Juego> rankLifeChanger = new ArrayList<>();
    private ArrayList<Juego> rankS = new ArrayList<>();
    private ArrayList<Juego> rankA = new ArrayList<>();
    private ArrayList<Juego> rankB = new ArrayList<>();
    private ArrayList<Juego> rankC = new ArrayList<>();

    // Se usa como "la lista cambio, refresca la vista" (altas, bajas, ediciones y movimientos).
    public enum Eventos{nuevoJuego};

    public Lista(){

    }

    public void setJuegos(ArrayList<Juego> juegos) {
        this.juegos = juegos;
    }

    public void setLifeChanger(ArrayList<Juego> rankLifeChanger) {
        this.rankLifeChanger = rankLifeChanger;
    }

    public void setS(ArrayList<Juego> rankS) {
        this.rankS = rankS;
    }

    public void setA(ArrayList<Juego> rankA) {
        this.rankA = rankA;
    }

    public void setB(ArrayList<Juego> rankB) {
        this.rankB = rankB;
    }

    public void setC(ArrayList<Juego> rankC) {
        this.rankC = rankC;
    }

    public ArrayList<Juego> getJuegos(){
        return juegos;
    }

    public ArrayList<Juego> getLifeChanger(){
        return rankLifeChanger;
    }

    public ArrayList<Juego> getS(){
        return rankS;
    }

    public ArrayList<Juego> getA(){
        return rankA;
    }

    public ArrayList<Juego> getB(){
        return rankB;
    }

    public ArrayList<Juego> getC(){
        return rankC;
    }

    /** Devuelve la lista (ordenada) de un tier. */
    public ArrayList<Juego> getLista(Tier tier) {
        switch (tier) {
            case LIFECHANGER:
                return rankLifeChanger;
            case S:
                return rankS;
            case A:
                return rankA;
            case B:
                return rankB;
            case C:
                return rankC;
            default:
                throw new IllegalArgumentException("Tier no soportado: " + tier);
        }
    }

    /** Vacia todo el contenido (se usa al cambiar de lista). Conserva los observadores. */
    public void limpiar() {
        juegos = new ArrayList<>();
        rankLifeChanger = new ArrayList<>();
        rankS = new ArrayList<>();
        rankA = new ArrayList<>();
        rankB = new ArrayList<>();
        rankC = new ArrayList<>();
    }

    /**
     * Llamar despues de cargar un JSON: Gson crea objetos distintos para 'juegos' y
     * para cada tier. Esto hace que compartan los mismos objetos, para que editar o
     * mover un juego se vea igual en la vista de lista y en la de tier list.
     */
    public void unificarInstancias() {
        for (ArrayList<Juego> porTier : Arrays.asList(rankLifeChanger, rankS, rankA, rankB, rankC)) {
            for (int i = 0; i < porTier.size(); i++) {
                int k = juegos.indexOf(porTier.get(i));
                if (k >= 0) {
                    porTier.set(i, juegos.get(k));
                }
            }
        }
    }

    /** Ranking dentro de su tier (1 = el mejor). Devuelve 0 si el juego no esta en la lista. */
    public int getRank(Juego juego) {
        return getLista(juego.getTier()).indexOf(juego) + 1;
    }

    /** Alta: el juego se agrega al final de su tier. */
    public void registrarJuego(Juego juegoNuevo){
        juegos.add(juegoNuevo);
        getLista(juegoNuevo.getTier()).add(juegoNuevo);
        avisar(Eventos.nuevoJuego);
    }

    /**
     * Mueve un juego a un tier y a una posicion concreta (indice 0 = primero).
     * Los demas se corren una posicion. Si el indice es mayor que el tamano, queda al final.
     * Sirve tanto para cambiar de tier como para reordenar dentro del mismo
     * (el drag and drop del tier list usara este metodo).
     */
    public void moverJuego(Juego juego, Tier nuevoTier, int indice) {
        getLista(juego.getTier()).remove(juego);
        juego.setTier(nuevoTier);
        insertar(juego, indice);
        avisar(Eventos.nuevoJuego);
    }

    /**
     * Edicion completa. 'indice' es la posicion (base 0) dentro del tier elegido;
     * si el usuario escribe rank N, pasar N - 1.
     */
    public void editarJuego(Juego juego, String nombre, Tier tier, int indice, String imagen, Date fecha,
                            boolean platinado) {
        getLista(juego.getTier()).remove(juego);   // se saca del tier ANTERIOR
        juego.setName(nombre);
        juego.setTier(tier);
        juego.setImage(imagen);
        juego.setEndDate(fecha);
        juego.setPlatinado(platinado);
        insertar(juego, indice);
        avisar(Eventos.nuevoJuego);
    }

    private void insertar(Juego juego, int indice) {
        ArrayList<Juego> destino = getLista(juego.getTier());
        int pos = Math.max(0, Math.min(indice, destino.size()));
        destino.add(pos, juego);
    }

    /**
     * true si otro juego de la lista (distinto de 'excepto', que puede ser null) ya se llama
     * asi, sin distinguir mayusculas ni espacios de los extremos. Los nombres son unicos:
     * con la fecha opcional, nombre + fecha ya no basta para distinguir dos juegos.
     */
    public boolean existeNombre(String nombre, Juego excepto) {
        String buscado = nombre.strip();
        for (Juego j : juegos) {
            if (j != excepto && j.getName() != null && j.getName().strip().equalsIgnoreCase(buscado)) {
                return true;
            }
        }
        return false;
    }

    public Juego buscarJuegoPorNombre(String nombre) {
        for(Juego j: juegos){
            if(j.getName().equals(nombre)){
                return j;
            }
        }
        return null;
    }

    /**
     * Baja: ArrayList.remove corre los siguientes un lugar, asi que no queda hueco.
     * La portada la borra Sistema, que sabe si otra lista la usa.
     */
    public void eliminarJuego(Juego juego) {
        juegos.remove(juego);
        getLista(juego.getTier()).remove(juego);
        avisar(Eventos.nuevoJuego);
    }
}