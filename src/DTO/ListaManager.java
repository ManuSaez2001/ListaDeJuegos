package DTO;

import Modelo.Juego;
import Modelo.Lista;
import Modelo.Tier;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Conversion entre Lista y ListaDTO. Lee los dos formatos de archivo (ver ListaDTO) y
 * siempre escribe el actual.
 */
public final class ListaManager {

    /** Version del formato que se escribe. */
    public static final int VERSION_ACTUAL = 2;

    private ListaManager() {
    }

    /** true si el dto es del formato anterior (5 tiers fijos), que hay que migrar. */
    public static boolean esFormatoViejo(ListaDTO dto) {
        return dto.version == null || dto.tiers == null;
    }

    /** Una lista nueva, vacia y con los tiers por defecto, en el formato actual. */
    public static ListaDTO dtoVacio() {
        return fromListaToDTO(new Lista());
    }

    public static void fromDTOToLista(ListaDTO dto, Lista lista) {
        List<Juego> juegos = dto.juegos == null ? new ArrayList<>() : dto.juegos;
        if (esFormatoViejo(dto)) {
            cargarFormatoViejo(dto, juegos, lista);
        } else {
            cargarFormatoActual(dto, juegos, lista);
        }
    }

    /**
     * Formato 1: los tiers por defecto (sus ids son los de las constantes de antes) y el orden
     * de los rank*. Gson crea objetos distintos para 'juegos' y para cada rank: cada copia se
     * cambia por el juego igual (mismo nombre y fecha) de 'juegos', para que editar o mover un
     * juego se vea igual en la biblioteca y en la tier list.
     */
    private static void cargarFormatoViejo(ListaDTO dto, List<Juego> juegos, Lista lista) {
        List<Tier> tiers = Tier.porDefecto();
        List<List<Juego>> ranks = new ArrayList<>();
        Collections.addAll(ranks, dto.rankLifeChanger, dto.rankS, dto.rankA, dto.rankB, dto.rankC);
        Set<Juego> usados = Collections.newSetFromMap(new IdentityHashMap<>());
        Map<String, List<Juego>> orden = new HashMap<>();
        for (int i = 0; i < tiers.size(); i++) {
            List<Juego> resueltos = new ArrayList<>();
            List<Juego> rank = ranks.get(i);
            if (rank != null) {
                for (Juego copia : rank) {
                    if (copia == null) {
                        continue;
                    }
                    Juego original = buscar(juegos, usados, j -> j.equals(copia));
                    resueltos.add(original != null ? original : copia);
                    usados.add(original != null ? original : copia);
                }
            }
            orden.put(tiers.get(i).getId(), resueltos);
        }
        lista.cargar(tiers, juegos, orden);
    }

    /**
     * Formato 2. Se descartan los tiers sin id o con id repetido; sin ninguno valido se usan los
     * por defecto. El orden es por nombre: si hubiera dos juegos con el mismo nombre (listas de
     * antes de que fueran unicos) se prefiere el que dice estar en ese tier.
     */
    private static void cargarFormatoActual(ListaDTO dto, List<Juego> juegos, Lista lista) {
        Map<String, TierDTO> validos = new LinkedHashMap<>();
        for (TierDTO t : dto.tiers) {
            if (t != null && t.id != null && !t.id.isBlank() && !validos.containsKey(t.id)) {
                validos.put(t.id, t);
            }
        }
        List<Tier> tiers = new ArrayList<>();
        Map<String, List<Juego>> orden = new HashMap<>();
        Set<Juego> usados = Collections.newSetFromMap(new IdentityHashMap<>());
        for (TierDTO t : validos.values()) {
            tiers.add(new Tier(t.id, t.nombre == null || t.nombre.isBlank() ? t.id : t.nombre, t.color));
            List<Juego> resueltos = new ArrayList<>();
            if (t.orden != null) {
                for (String nombre : t.orden) {
                    if (nombre == null) {
                        continue;
                    }
                    Juego j = buscar(juegos, usados,
                            x -> nombre.equals(x.getName()) && t.id.equals(x.getTierId()));
                    if (j == null) {
                        j = buscar(juegos, usados, x -> nombre.equals(x.getName()));
                    }
                    if (j != null) {
                        usados.add(j);
                        resueltos.add(j);
                    }
                }
            }
            orden.put(t.id, resueltos);
        }
        if (tiers.isEmpty()) {
            tiers.addAll(Tier.porDefecto());
        }
        lista.cargar(tiers, juegos, orden);
    }

    /** El primer juego de 'juegos' que cumple la condicion y no esta en 'usados', o null. */
    private static Juego buscar(List<Juego> juegos, Set<Juego> usados, Predicate<Juego> cumple) {
        for (Juego j : juegos) {
            if (j != null && !usados.contains(j) && cumple.test(j)) {
                return j;
            }
        }
        return null;
    }

    public static ListaDTO fromListaToDTO(Lista lista) {
        ListaDTO dto = new ListaDTO();
        dto.version = VERSION_ACTUAL;
        dto.tiers = new ArrayList<>();
        for (Tier t : lista.getTiers()) {
            TierDTO tdto = new TierDTO();
            tdto.id = t.getId();
            tdto.nombre = t.getNombre();
            tdto.color = t.getColor();
            for (Juego j : lista.getLista(t)) {
                tdto.orden.add(j.getName());
            }
            dto.tiers.add(tdto);
        }
        dto.juegos = lista.getJuegos();
        return dto;
    }
}
