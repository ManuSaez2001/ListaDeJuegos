package Modelo;

// Ajusta el package / import de ListaDTO segun donde lo tengas.
import DTO.ListaDTO;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Importa los juegos de otro lista.json (por ejemplo, del formato viejo con rank)
 * dentro de una Lista (Sistema crea una nueva para cada importacion).
 * No modifica nada en la carpeta de origen.
 *
 * - El 'rank' viejo se ignora: cada lista por tier ya se guardaba ordenada por rank,
 *   asi que se respeta ese orden y los juegos quedan al final de cada tier.
 * - Los juegos cuyo nombre ya existe en la lista (ver Lista.existeNombre) se omiten,
 *   por lo que importar dos veces no duplica nada.
 * - Las imagenes se buscan por nombre de archivo en <carpeta del json>/imgs
 *   (no se confia en la ruta absoluta guardada) y se copian a imgsDestino.
 */
public final class ImportadorListas {

    /** Para que el dialogo de resumen no ocupe toda la pantalla. */
    private static final int MAX_NOMBRES_RESUMEN = 20;

    private ImportadorListas() {
    }

    public static class Resultado {
        public int importados;
        public int omitidos;
        /** Juegos importados sin portada (no se encontro o no se pudo copiar). */
        public final List<String> sinImagen = new ArrayList<>();

        @Override
        public String toString() {
            StringBuilder sb = new StringBuilder()
                    .append(importados).append(" juegos importados, ")
                    .append(omitidos).append(" omitidos (ya existian o eran invalidos), ")
                    .append(sinImagen.size()).append(" sin imagen.");
            if (!sinImagen.isEmpty()) {
                sb.append("\n\nSin imagen:");
                int mostrados = Math.min(sinImagen.size(), MAX_NOMBRES_RESUMEN);
                for (int i = 0; i < mostrados; i++) {
                    sb.append("\n  - ").append(sinImagen.get(i));
                }
                if (sinImagen.size() > mostrados) {
                    sb.append("\n  ... y ").append(sinImagen.size() - mostrados).append(" mas");
                }
            }
            return sb.toString();
        }
    }

    /** Claves de un archivo de lista (formato actual y anterior); un JSON sin ninguna no es una lista. */
    private static final List<String> CLAVES_DE_LISTA = List.of(
            "juegos", "rankLifeChanger", "rankS", "rankA", "rankB", "rankC");

    /**
     * Lee y valida el JSON de origen sin tocar nada. IOException con un mensaje para el
     * usuario si no es JSON o si es JSON pero no un archivo de lista (por ejemplo otro .json).
     */
    static ListaDTO leer(File jsonOrigen) throws IOException {
        ListaDTO dto;
        try {
            JsonElement raiz = JsonParser.parseString(leerTexto(jsonOrigen));
            if (!raiz.isJsonObject() || CLAVES_DE_LISTA.stream().noneMatch(raiz.getAsJsonObject()::has)) {
                throw new IOException("El archivo no es una lista de juegos.");
            }
            dto = new Gson().fromJson(raiz, ListaDTO.class);
        } catch (JsonParseException | IllegalStateException e) {
            throw new IOException("El archivo no es una lista de juegos (no tiene el formato esperado).", e);
        }
        if (dto == null) {
            throw new IOException("El archivo esta vacio o no es una lista valida.");
        }
        return dto;
    }

    /** Copia los juegos de 'dto' (leido de jsonOrigen) en 'lista', con sus imagenes. */
    static Resultado importar(ListaDTO dto, File jsonOrigen, Lista lista, Path imgsDestino) throws IOException {
        Files.createDirectories(imgsDestino);
        File carpetaOrigen = jsonOrigen.getAbsoluteFile().getParentFile();
        Resultado res = new Resultado();

        for (ArrayList<Juego> tier : Arrays.asList(
                dto.rankLifeChanger, dto.rankS, dto.rankA, dto.rankB, dto.rankC)) {
            if (tier == null) {
                continue;
            }
            for (Juego viejo : tier) {
                if (viejo == null || viejo.getTier() == null
                        || viejo.getName() == null || viejo.getName().isBlank()
                        || lista.existeNombre(viejo.getName(), null)) {
                    res.omitidos++;
                    continue;
                }

                String rutaImagen = "";
                File origen = buscarImagen(viejo, carpetaOrigen);
                if (origen == null) {
                    res.sinImagen.add(viejo.getName());
                } else {
                    try {
                        rutaImagen = copiarImagen(origen, viejo.getName(), imgsDestino);
                    } catch (IOException e) {
                        res.sinImagen.add(viejo.getName() + " (no se pudo copiar: " + e.getMessage() + ")");
                    }
                }

                lista.registrarJuego(new Juego(viejo.getName(), viejo.getTier(), rutaImagen, viejo.getEndDate(),
                        viejo.isPlatinado()));
                res.importados++;
            }
        }
        return res;
    }

    /** Primero <carpeta>/imgs/<nombre>, y si no esta, la ruta guardada originalmente. */
    private static File buscarImagen(Juego viejo, File carpetaOrigen) {
        String ruta = viejo.getImage();
        if (ruta == null || ruta.isBlank()) {
            return null;
        }
        File enCarpeta = new File(new File(carpetaOrigen, "imgs"), new File(ruta).getName());
        if (enCarpeta.isFile()) {
            return enCarpeta;
        }
        // Una ruta relativa ("imgs/x.jpg") es relativa a la carpeta del json de origen
        File original = new File(ruta);
        if (!original.isAbsolute()) {
            original = new File(carpetaOrigen, ruta);
        }
        return original.isFile() ? original : null;
    }

    /** Copia con un nombre seguro para Windows y sin pisar archivos existentes. */
    private static String copiarImagen(File origen, String nombreJuego, Path dirDestino) throws IOException {
        Path destino = RutasImagenes.destinoLibre(dirDestino, nombreJuego, RutasImagenes.extension(origen.toPath()));
        Files.copy(origen.toPath(), destino);
        return RutasImagenes.aRelativa(destino);
    }

    /**
     * Lee como UTF-8 y, si no es valido (archivo escrito con el charset por defecto
     * de Windows en JDKs viejos), cae a windows-1252 para no romper los acentos.
     */
    private static String leerTexto(File f) throws IOException {
        byte[] bytes = Files.readAllBytes(f.toPath());
        try {
            return StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes))
                    .toString();
        } catch (CharacterCodingException e) {
            return new String(bytes, Charset.forName("windows-1252"));
        }
    }
}
