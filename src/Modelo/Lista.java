package Modelo;

import Observador.Observable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Los juegos de una lista y sus tiers. Cada lista tiene sus propios tiers, en orden del mejor
 * al peor; cada juego guarda el id de su tier y su posicion es la que ocupa en la lista de ese
 * tier (ver getRank). Siempre hay al menos un tier.
 */
public class Lista extends Observable {
    private ArrayList<Juego> juegos = new ArrayList<>();
    private final ArrayList<Tier> tiers = new ArrayList<>();
    /** Juegos de cada tier, en orden de ranking. Clave: id del tier. */
    private final Map<String, ArrayList<Juego>> porTier = new LinkedHashMap<>();
    /**
     * Juegos marcados como "nuevos" para destacarlos en la imagen exportada de la tier list.
     * Solo en memoria (no se guarda en el archivo): se vacia al cerrar la app o cargar otra
     * lista. Por identidad: dos juegos iguales segun equals son marcas distintas.
     */
    private final Set<Juego> nuevos = Collections.newSetFromMap(new IdentityHashMap<>());

    /** Cuantos tiers puede tener una lista (siempre al menos 1). */
    public static final int MAX_TIERS = 12;

    /**
     * nuevoJuego: cambio un juego (alta, baja, edicion o movimiento) o se cargo otra lista.
     * tiers: se agrego, edito, movio o elimino un tier (los juegos de un tier eliminado ya
     * estan en su tier de destino).
     * nuevos: se marco o desmarco un juego como "nuevo" (no cambia nada que se guarde).
     */
    public enum Eventos{nuevoJuego, tiers, nuevos};

    public Lista(){
        ponerTiers(Tier.porDefecto());
    }

    public ArrayList<Juego> getJuegos(){
        return juegos;
    }

    /** Los tiers, del mejor al peor. */
    public List<Tier> getTiers() {
        return Collections.unmodifiableList(tiers);
    }

    /** El tier con ese id, o null si la lista no lo tiene. */
    public Tier getTier(String id) {
        for (Tier t : tiers) {
            if (t.getId().equals(id)) {
                return t;
            }
        }
        return null;
    }

    /** El tier en el que esta el juego. */
    public Tier getTierDe(Juego juego) {
        return getTier(juego.getTierId());
    }

    /** Devuelve la lista (ordenada) de un tier. */
    public ArrayList<Juego> getLista(Tier tier) {
        ArrayList<Juego> lista = porTier.get(tier.getId());
        if (lista == null) {
            throw new IllegalArgumentException("La lista no tiene el tier " + tier.getNombre());
        }
        return lista;
    }

    private ArrayList<Juego> listaDe(Juego juego) {
        return porTier.get(juego.getTierId());
    }

    /** Vacia todo el contenido y vuelve a los tiers por defecto. Conserva los observadores. */
    public void limpiar() {
        juegos = new ArrayList<>();
        nuevos.clear();
        ponerTiers(Tier.porDefecto());
    }

    /**
     * Reemplaza los tiers de una lista vacia (al importar una lista que tiene los suyos).
     * Se usan copias: los tiers de otra lista no se comparten.
     */
    void reemplazarTiers(List<Tier> nuevos) {
        if (!juegos.isEmpty()) {
            throw new IllegalStateException("Solo se pueden reemplazar los tiers de una lista vacia");
        }
        List<Tier> copias = new ArrayList<>();
        for (Tier t : nuevos) {
            copias.add(t.copia());
        }
        ponerTiers(copias);
    }

    private void ponerTiers(List<Tier> nuevos) {
        if (nuevos.isEmpty()) {
            throw new IllegalArgumentException("Una lista necesita al menos un tier");
        }
        tiers.clear();
        porTier.clear();
        for (Tier t : nuevos) {
            if (porTier.containsKey(t.getId())) {
                throw new IllegalArgumentException("Tier repetido: " + t.getId());
            }
            tiers.add(t);
            porTier.put(t.getId(), new ArrayList<>());
        }
    }

    /**
     * Carga el contenido leido de un archivo (reemplaza el actual).
     * <ul>
     * <li>Cada tier toma, en ese orden, los juegos de 'ordenPorTier' (clave: id del tier).</li>
     * <li>Los juegos que no aparecen en ningun orden van al final de su tier; si su tier no
     * existe (o no tienen), al final del ultimo.</li>
     * <li>Un juego de un orden que no esta en 'juegos' se agrega a la lista.</li>
     * </ul>
     * Cada juego queda en un solo tier y su id de tier coincide con el de ese tier.
     */
    public void cargar(List<Tier> nuevosTiers, List<Juego> nuevosJuegos, Map<String, List<Juego>> ordenPorTier) {
        Objects.requireNonNull(nuevosJuegos, "nuevosJuegos");
        Objects.requireNonNull(ordenPorTier, "ordenPorTier");
        ponerTiers(nuevosTiers);
        juegos = new ArrayList<>();
        nuevos.clear();
        Set<Juego> ubicados = Collections.newSetFromMap(new IdentityHashMap<>());
        Set<Juego> enJuegos = Collections.newSetFromMap(new IdentityHashMap<>());
        for (Juego j : nuevosJuegos) {
            if (j != null && enJuegos.add(j)) {
                juegos.add(j);
            }
        }
        for (Tier t : tiers) {
            for (Juego j : ordenPorTier.getOrDefault(t.getId(), List.of())) {
                if (j == null || !ubicados.add(j)) {
                    continue;
                }
                j.setTierId(t.getId());
                porTier.get(t.getId()).add(j);
                if (enJuegos.add(j)) {
                    juegos.add(j);
                }
            }
        }
        Tier ultimo = tiers.get(tiers.size() - 1);
        for (Juego j : juegos) {
            if (ubicados.contains(j)) {
                continue;
            }
            if (getTier(j.getTierId()) == null) {
                j.setTierId(ultimo.getId());
            }
            listaDe(j).add(j);
        }
    }

    // ------------------------------------------------------------------
    //  Edicion de tiers. Sistema valida los datos (nombre, color, limites) y guarda.
    // ------------------------------------------------------------------

    /** Agrega un tier vacio en la posicion 'indice' (0 = el mejor; mas alla del final, al final) y lo devuelve. */
    Tier agregarTier(String nombre, String color, int indice) {
        if (tiers.size() >= MAX_TIERS) {
            throw new IllegalStateException("La lista ya tiene " + MAX_TIERS + " tiers");
        }
        Tier nuevo = new Tier(idLibre(), nombre, color);
        tiers.add(Math.max(0, Math.min(indice, tiers.size())), nuevo);
        porTier.put(nuevo.getId(), new ArrayList<>());
        avisar(Eventos.tiers);
        return nuevo;
    }

    /** "T1", "T2"...: el primero que no usa ningun tier. El id no cambia aunque se renombre. */
    private String idLibre() {
        for (int n = 1; ; n++) {
            String id = "T" + n;
            if (!porTier.containsKey(id)) {
                return id;
            }
        }
    }

    /** Cambia nombre y color de un tier; sus juegos no se mueven. */
    void editarTier(Tier tier, String nombre, String color) {
        Tier propio = propio(tier);
        propio.setNombre(nombre);
        propio.setColor(color);
        avisar(Eventos.tiers);
    }

    /** Lleva el tier a la posicion 'indice' (0 = el mejor); los demas se corren. */
    void moverTier(Tier tier, int indice) {
        Tier propio = propio(tier);
        tiers.remove(propio);
        tiers.add(Math.max(0, Math.min(indice, tiers.size())), propio);
        avisar(Eventos.tiers);
    }

    /**
     * Elimina un tier. Sus juegos pasan, en el mismo orden, al final de 'destino' (puede ser
     * null solo si el tier esta vacio). No se puede eliminar el ultimo tier que queda.
     */
    void eliminarTier(Tier tier, Tier destino) {
        Tier propio = propio(tier);
        if (tiers.size() == 1) {
            throw new IllegalStateException("La lista necesita al menos un tier");
        }
        ArrayList<Juego> suyos = porTier.get(propio.getId());
        if (!suyos.isEmpty()) {
            Tier otro = propio(Objects.requireNonNull(destino, "destino"));
            if (otro == propio) {
                throw new IllegalArgumentException("El destino no puede ser el tier que se elimina");
            }
            for (Juego j : suyos) {
                j.setTierId(otro.getId());
            }
            porTier.get(otro.getId()).addAll(suyos);
        }
        tiers.remove(propio);
        porTier.remove(propio.getId());
        avisar(Eventos.tiers);
    }

    /**
     * true si otro tier (distinto de 'excepto', que puede ser null) ya se llama asi, sin
     * distinguir mayusculas ni espacios de los extremos.
     */
    public boolean existeNombreTier(String nombre, Tier excepto) {
        String buscado = nombre.strip();
        for (Tier t : tiers) {
            if (!t.equals(excepto) && t.getNombre().strip().equalsIgnoreCase(buscado)) {
                return true;
            }
        }
        return false;
    }

    /** La instancia de esta lista con el id de 'tier' (las vistas pueden tener una copia vieja). */
    private Tier propio(Tier tier) {
        Tier propio = getTier(tier.getId());
        if (propio == null) {
            throw new IllegalArgumentException("La lista no tiene el tier " + tier.getNombre());
        }
        return propio;
    }

    /** Ranking dentro de su tier (1 = el mejor). Devuelve 0 si el juego no esta en la lista. */
    public int getRank(Juego juego) {
        ArrayList<Juego> lista = listaDe(juego);
        return lista == null ? 0 : lista.indexOf(juego) + 1;
    }

    /** Alta: el juego se agrega al final de su tier, que tiene que ser de esta lista. */
    public void registrarJuego(Juego juegoNuevo){
        ArrayList<Juego> destino = listaDe(juegoNuevo);
        if (destino == null) {
            throw new IllegalArgumentException("La lista no tiene el tier " + juegoNuevo.getTierId());
        }
        juegos.add(juegoNuevo);
        destino.add(juegoNuevo);
        avisar(Eventos.nuevoJuego);
    }

    /**
     * Mueve un juego a un tier y a una posicion concreta (indice 0 = primero).
     * Los demas se corren una posicion. Si el indice es mayor que el tamano, queda al final.
     * Sirve tanto para cambiar de tier como para reordenar dentro del mismo
     * (el drag and drop del tier list usara este metodo).
     */
    public void moverJuego(Juego juego, Tier nuevoTier, int indice) {
        ArrayList<Juego> destino = getLista(nuevoTier);
        listaDe(juego).remove(juego);
        juego.setTierId(nuevoTier.getId());
        insertar(destino, juego, indice);
        avisar(Eventos.nuevoJuego);
    }

    /**
     * Edicion completa. 'indice' es la posicion (base 0) dentro del tier elegido;
     * si el usuario escribe rank N, pasar N - 1.
     */
    public void editarJuego(Juego juego, String nombre, Tier tier, int indice, String imagen, Date fecha,
                            boolean platinado, boolean rejugado, Double horas) {
        ArrayList<Juego> destino = getLista(tier);
        listaDe(juego).remove(juego);   // se saca del tier ANTERIOR
        juego.setName(nombre);
        juego.setTierId(tier.getId());
        juego.setImage(imagen);
        juego.setEndDate(fecha);
        juego.setPlatinado(platinado);
        juego.setRejugado(rejugado);
        juego.setHoras(horas);
        insertar(destino, juego, indice);
        avisar(Eventos.nuevoJuego);
    }

    private static void insertar(ArrayList<Juego> destino, Juego juego, int indice) {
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
        listaDe(juego).remove(juego);
        nuevos.remove(juego);
        avisar(Eventos.nuevoJuego);
    }

    // ---------- Juegos "nuevos" (solo en memoria) ----------

    public boolean esNuevo(Juego juego) {
        return nuevos.contains(juego);
    }

    public int cantidadNuevos() {
        return nuevos.size();
    }

    /** Marca o desmarca 'juego' como nuevo. Un juego que no es de esta lista no se marca. */
    public void marcarNuevo(Juego juego, boolean nuevo) {
        Objects.requireNonNull(juego, "juego");
        if (nuevo && !contiene(juego)) {
            throw new IllegalArgumentException("El juego no es de esta lista: " + juego.getName());
        }
        boolean cambio = nuevo ? nuevos.add(juego) : nuevos.remove(juego);
        if (cambio) {
            avisar(Eventos.nuevos);
        }
    }

    /** Quita todas las marcas de nuevo. */
    public void quitarNuevos() {
        if (!nuevos.isEmpty()) {
            nuevos.clear();
            avisar(Eventos.nuevos);
        }
    }

    /** Por identidad (Juego.equals compara nombre y fecha). */
    private boolean contiene(Juego juego) {
        for (Juego j : juegos) {
            if (j == juego) {
                return true;
            }
        }
        return false;
    }
}
