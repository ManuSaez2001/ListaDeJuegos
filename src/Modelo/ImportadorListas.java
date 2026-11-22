package Modelo;

// Ajusta el package / import de ListaDTO segun donde lo tengas.
import DTO.ListaDTO;
import com.google.gson.Gson;
import com.google.gson.JsonParseException;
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

/**
 * Importa los juegos de otro lista.json (por ejemplo, del formato viejo con rank)
 * dentro de la Lista actual. No modifica nada en la carpeta de origen.
 *
 * - El 'rank' viejo se ignora: cada lista por tier ya se guardaba ordenada por rank,
 *   asi que se respeta ese orden y los juegos quedan al final de cada tier.
 * - Los juegos que ya existen (mismo nombre y fecha, ver Juego.equals) se omiten,
 *   por lo que importar dos veces no duplica nada.
 * - Las imagenes se buscan por nombre de archivo en <carpeta del json>/imgs
 *   (no se confia en la ruta absoluta guardada) y se copian a imgsDestino.
 */
public final class ImportadorListas {

    private ImportadorListas() {
    }

    public static class Resultado {
        public int importados;
        public int omitidos;
        public int sinImagen;

        @Override
        public String toString() {
            return importados + " juegos importados, "
                    + omitidos + " omitidos (ya existian o eran invalidos), "
                    + sinImagen + " sin imagen.";
        }
    }

    public static Resultado importar(File jsonOrigen, Lista lista, Path imgsDestino) throws IOException {
        ListaDTO dto;
        try {
            dto = new Gson().fromJson(leerTexto(jsonOrigen), ListaDTO.class);
        } catch (JsonParseException e) {
            throw new IOException("El archivo no tiene el formato esperado.", e);
        }
        if (dto == null) {
            throw new IOException("El archivo esta vacio o no es una lista valida.");
        }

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
                        || lista.getJuegos().contains(viejo)) {
                    res.omitidos++;
                    continue;
                }

                String rutaImagen = "";
                File origen = buscarImagen(viejo, carpetaOrigen);
                if (origen != null) {
                    try {
                        rutaImagen = copiarImagen(origen, viejo.getName(), imgsDestino);
                    } catch (IOException e) {
                        System.out.println("No se pudo copiar la imagen de " + viejo.getName() + ": " + e.getMessage());
                    }
                }
                if (rutaImagen.isEmpty()) {
                    res.sinImagen++;
                }

                lista.registrarJuego(new Juego(viejo.getName(), viejo.getTier(), rutaImagen, viejo.getEndDate()));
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
        File original = new File(ruta);
        return original.isFile() ? original : null;
    }

    /** Copia con un nombre seguro para Windows y sin pisar archivos existentes. */
    private static String copiarImagen(File origen, String nombreJuego, Path dirDestino) throws IOException {
        String nombre = origen.getName();
        int punto = nombre.lastIndexOf('.');
        String ext = punto > 0 ? nombre.substring(punto) : "";

        String base = nombreJuego.replaceAll("[\\\\/:*?\"<>|]", "_").trim();
        if (base.isEmpty()) {
            base = "juego";
        }

        Path destino = dirDestino.resolve(base + ext);
        for (int n = 2; Files.exists(destino); n++) {
            destino = dirDestino.resolve(base + " (" + n + ")" + ext);
        }
        Files.copy(origen.toPath(), destino);
        return destino.toAbsolutePath().toString();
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
