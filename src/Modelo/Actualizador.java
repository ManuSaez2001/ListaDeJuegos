package Modelo;

import Exceptions.ActualizacionException;
import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.google.gson.annotations.SerializedName;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.Writer;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Actualizaciones desde GitHub Releases.
 * <ol>
 * <li>{@link #buscar()}: consulta el ultimo release publicado y lo compara con la version
 *     instalada (la del manifiesto del jar, que pone empaquetar.ps1).</li>
 * <li>{@link #preparar}: descarga el zip del release a "&lt;carpeta del .exe&gt;/.actualizacion",
 *     comprueba su SHA-256 con el que publica GitHub y lo descomprime.</li>
 * <li>{@link #lanzarInstalador}: arranca resources/actualizador/instalar.ps1, que espera a que
 *     la app se cierre, reemplaza SOLO los archivos que trae el paquete nuevo (el .exe, app\,
 *     runtime\...), vuelve a abrir la app y, si algo falla, deja la version anterior.</li>
 * </ol>
 * Las listas, sus copias y la carpeta imgs\ no se tocan nunca. Solo funciona en la app
 * empaquetada (desde el IDE no hay .exe que reemplazar ni version en el manifiesto).
 */
public final class Actualizador {

    /** Argumento con el que el instalador vuelve a abrir la app: "--actualizado-desde=2.1.0". */
    public static final String ARGUMENTO_ACTUALIZADO = "--actualizado-desde=";

    private static final Logger LOG = Logger.getLogger(Actualizador.class.getName());
    private static final URI API_ULTIMO_RELEASE =
            URI.create("https://api.github.com/repos/ManuSaez2001/ListaDeJuegos/releases/latest");
    private static final String AGENTE = "ListaDeJuegos-actualizador";
    private static final String PREFIJO_ZIP = "ListaDeJuegos-";
    private static final String EJECUTABLE = "ListaDeJuegos.exe";
    private static final String CARPETA_TEMPORAL = ".actualizacion";
    private static final String RECURSO_SCRIPT = "/actualizador/instalar.ps1";
    private static final String LOG_INSTALACION = "actualizacion.log";
    /** Lo que trae el paquete (lo que el instalador aparta como <nombre>.old al reemplazarlo). */
    private static final List<String> PROGRAMA = List.of(EJECUTABLE, "app", "runtime", "CHANGELOG.txt");
    private static final Duration TIEMPO_CONEXION = Duration.ofSeconds(10);
    private static final Duration TIEMPO_RESPUESTA = Duration.ofSeconds(20);
    private static final long ESPERA_LANZADOR_SEGUNDOS = 30;
    private static final Gson GSON = new Gson();

    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(TIEMPO_CONEXION)
            .followRedirects(HttpClient.Redirect.NORMAL)   // las descargas redirigen a otro host de GitHub
            .build();
    private final Version instalada;   // null fuera de la app empaquetada
    private final Path ejecutable;     // null fuera de la app empaquetada

    public Actualizador() {
        this.instalada = leerVersionInstalada();
        this.ejecutable = leerEjecutable();
    }

    /** La version instalada, o null si la app no esta empaquetada (por ejemplo desde el IDE). */
    public Version getVersionInstalada() {
        return instalada;
    }

    /** Solo la app empaquetada (.exe con version) puede buscar e instalar actualizaciones. */
    public boolean puedeActualizarse() {
        return instalada != null && ejecutable != null;
    }

    /** La version anterior si la app se abrio justo despues de actualizarse; vacio si no. */
    public static Optional<Version> versionAnteriorDe(String[] argumentos) {
        for (String arg : argumentos) {
            if (arg.startsWith(ARGUMENTO_ACTUALIZADO)) {
                try {
                    return Optional.of(Version.parse(arg.substring(ARGUMENTO_ACTUALIZADO.length())));
                } catch (IllegalArgumentException e) {
                    LOG.log(Level.WARNING, "Argumento de actualizacion no valido: " + arg, e);
                }
            }
        }
        return Optional.empty();
    }

    // =====================================================================
    //  Buscar
    // =====================================================================

    /** El release a instalar si hay uno mas nuevo que la version instalada; vacio si no. */
    public Optional<InfoActualizacion> buscar() throws ActualizacionException, InterruptedException {
        exigirAppEmpaquetada();
        HttpRequest pedido = HttpRequest.newBuilder(API_ULTIMO_RELEASE)
                .timeout(TIEMPO_RESPUESTA)
                .header("Accept", "application/vnd.github+json")
                .header("X-GitHub-Api-Version", "2022-11-28")
                .header("User-Agent", AGENTE)
                .GET()
                .build();
        HttpResponse<String> respuesta;
        try {
            respuesta = http.send(pedido, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new ActualizacionException("No se pudo conectar con GitHub para buscar actualizaciones.\n"
                    + "Comprueba tu conexión a internet e inténtalo de nuevo.", e);
        }
        int estado = respuesta.statusCode();
        if (estado == 404) {
            return Optional.empty();   // todavia no hay ningun release publicado
        }
        if (estado == 403 || estado == 429) {
            throw new ActualizacionException("GitHub ha limitado las consultas por un rato. Inténtalo más tarde.");
        }
        if (estado != 200) {
            throw new ActualizacionException("GitHub respondió con un error (" + estado + "). Inténtalo más tarde.");
        }
        Release release;
        try {
            release = GSON.fromJson(respuesta.body(), Release.class);
        } catch (JsonParseException e) {
            throw new ActualizacionException("GitHub devolvió una respuesta inesperada. Inténtalo más tarde.", e);
        }
        if (release == null || release.etiqueta == null) {
            throw new ActualizacionException("GitHub devolvió una respuesta inesperada. Inténtalo más tarde.");
        }
        Version publicada;
        try {
            publicada = Version.parse(release.etiqueta);
        } catch (IllegalArgumentException e) {
            throw new ActualizacionException("El último release (\"" + release.etiqueta
                    + "\") no tiene un número de versión válido.", e);
        }
        if (!publicada.esMayorQue(instalada)) {
            return Optional.empty();
        }
        return Optional.of(aInfo(release, publicada));
    }

    private static InfoActualizacion aInfo(Release release, Version publicada) throws ActualizacionException {
        Archivo zip = null;
        if (release.archivos != null) {
            for (Archivo a : release.archivos) {
                if (a.nombre != null && a.nombre.startsWith(PREFIJO_ZIP)
                        && a.nombre.toLowerCase(Locale.ROOT).endsWith(".zip")) {
                    zip = a;
                    break;
                }
            }
        }
        if (zip == null || zip.url == null) {
            throw new ActualizacionException("La versión " + publicada + " no incluye el programa para descargar.");
        }
        String prefijoSha = "sha256:";
        if (zip.digest == null || !zip.digest.startsWith(prefijoSha)) {
            throw new ActualizacionException("La versión " + publicada
                    + " no publica la suma de verificación del archivo; no se puede instalar de forma segura.");
        }
        URI url;
        try {
            url = URI.create(zip.url);
        } catch (IllegalArgumentException e) {
            throw new ActualizacionException("La dirección de descarga de la versión " + publicada + " no es válida.", e);
        }
        if (!"https".equalsIgnoreCase(url.getScheme())) {
            throw new ActualizacionException("La dirección de descarga de la versión " + publicada + " no es segura.");
        }
        return new InfoActualizacion(publicada, release.notas, url, zip.digest.substring(prefijoSha.length()), zip.tamano);
    }

    // =====================================================================
    //  Descargar y preparar
    // =====================================================================

    /**
     * Descarga y descomprime el release junto al .exe. Devuelve la carpeta con el programa nuevo
     * (la que contiene ListaDeJuegos.exe). InterruptedException: se cancelo; lo descargado se borra.
     */
    public Path preparar(InfoActualizacion info, ProgresoActualizacion progreso)
            throws ActualizacionException, InterruptedException {
        exigirAppEmpaquetada();
        Objects.requireNonNull(info, "info");
        Objects.requireNonNull(progreso, "progreso");
        Path base = carpetaTemporal();
        boolean listo = false;
        try {
            borrarRecursivo(base);
            Files.createDirectories(base);
            Path zip = base.resolve("descarga.zip");
            String sha256 = descargar(info, zip, progreso);

            progreso.avanzar(ProgresoActualizacion.Fase.VERIFICANDO, 0, 0);
            if (!sha256.equalsIgnoreCase(info.sha256())) {
                throw new ActualizacionException("La descarga llegó dañada (la suma de verificación no coincide).\n"
                        + "Inténtalo de nuevo.");
            }

            progreso.avanzar(ProgresoActualizacion.Fase.PREPARANDO, 0, 0);
            Path extraido = base.resolve("nueva");
            descomprimir(zip, extraido);
            Files.delete(zip);
            Path app = localizarPrograma(extraido);
            validarPrograma(app);
            listo = true;
            return app;
        } catch (IOException e) {
            throw new ActualizacionException("No se pudo preparar la actualización: " + e.getMessage(), e);
        } finally {
            if (!listo) {
                limpiarRestos();
            }
        }
    }

    /** Descarga el zip a 'destino' y devuelve su SHA-256 en hexadecimal. */
    private String descargar(InfoActualizacion info, Path destino, ProgresoActualizacion progreso)
            throws ActualizacionException, IOException, InterruptedException {
        HttpRequest pedido = HttpRequest.newBuilder(info.urlZip())
                .timeout(TIEMPO_RESPUESTA)
                .header("Accept", "application/octet-stream")
                .header("User-Agent", AGENTE)
                .GET()
                .build();
        HttpResponse<InputStream> respuesta;
        try {
            respuesta = http.send(pedido, HttpResponse.BodyHandlers.ofInputStream());
        } catch (IOException e) {
            throw new ActualizacionException("No se pudo descargar la actualización.\n"
                    + "Comprueba tu conexión a internet e inténtalo de nuevo.", e);
        }
        MessageDigest sha = sha256();
        long total = info.tamano() > 0 ? info.tamano()
                : respuesta.headers().firstValueAsLong("Content-Length").orElse(-1);
        long hecho = 0;
        try (InputStream entrada = respuesta.body(); OutputStream salida = Files.newOutputStream(destino)) {
            if (respuesta.statusCode() != 200) {
                throw new ActualizacionException("GitHub respondió con un error al descargar ("
                        + respuesta.statusCode() + "). Inténtalo más tarde.");
            }
            byte[] bufer = new byte[64 * 1024];
            int leidos;
            progreso.avanzar(ProgresoActualizacion.Fase.DESCARGANDO, 0, total);
            while ((leidos = entrada.read(bufer)) != -1) {
                if (Thread.currentThread().isInterrupted()) {
                    throw new InterruptedException("Descarga cancelada");
                }
                salida.write(bufer, 0, leidos);
                sha.update(bufer, 0, leidos);
                hecho += leidos;
                progreso.avanzar(ProgresoActualizacion.Fase.DESCARGANDO, hecho, total);
            }
        } catch (IOException e) {
            if (Thread.currentThread().isInterrupted()) {
                throw new InterruptedException("Descarga cancelada");
            }
            throw new ActualizacionException("Se cortó la descarga de la actualización. Inténtalo de nuevo.", e);
        }
        if (info.tamano() > 0 && hecho != info.tamano()) {
            throw new ActualizacionException("La descarga quedó incompleta. Inténtalo de nuevo.");
        }
        return HexFormat.of().formatHex(sha.digest());
    }

    private static MessageDigest sha256() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            // Todas las JVM estan obligadas a tener SHA-256
            throw new IllegalStateException("La JVM no tiene SHA-256", e);
        }
    }

    /** Descomprime sin dejar que una entrada escriba fuera de 'destino' ("zip slip"). */
    private static void descomprimir(Path zip, Path destino)
            throws IOException, ActualizacionException, InterruptedException {
        Files.createDirectories(destino);
        try (ZipInputStream zipEntrada = new ZipInputStream(new BufferedInputStream(Files.newInputStream(zip)))) {
            ZipEntry entrada;
            while ((entrada = zipEntrada.getNextEntry()) != null) {
                if (Thread.currentThread().isInterrupted()) {
                    throw new InterruptedException("Actualizacion cancelada");
                }
                // Los zip creados con .NET Framework pueden traer '\' como separador
                String nombre = entrada.getName().replace('\\', '/');
                Path salida;
                try {
                    salida = destino.resolve(nombre).normalize();
                } catch (InvalidPathException e) {
                    throw new ActualizacionException("El archivo descargado no es válido.", e);
                }
                if (!salida.startsWith(destino)) {
                    throw new ActualizacionException("El archivo descargado no es válido.");
                }
                if (nombre.endsWith("/")) {
                    Files.createDirectories(salida);
                } else {
                    Files.createDirectories(salida.getParent());
                    Files.copy(zipEntrada, salida, StandardCopyOption.REPLACE_EXISTING);
                }
            }
        }
    }

    /** La carpeta con ListaDeJuegos.exe: la raiz del zip o su unica subcarpeta (el zip trae "ListaDeJuegos\"). */
    private static Path localizarPrograma(Path extraido) throws IOException, ActualizacionException {
        if (Files.isRegularFile(extraido.resolve(EJECUTABLE))) {
            return extraido;
        }
        List<Path> hijos;
        try (Stream<Path> s = Files.list(extraido)) {
            hijos = s.toList();
        }
        if (hijos.size() == 1 && Files.isRegularFile(hijos.get(0).resolve(EJECUTABLE))) {
            return hijos.get(0);
        }
        throw new ActualizacionException("El archivo descargado no contiene " + EJECUTABLE + ".");
    }

    /**
     * El paquete tiene que traer el programa completo y nada con nombre de datos del usuario:
     * el instalador reemplaza todo lo que viene en el paquete.
     */
    private static void validarPrograma(Path app) throws IOException, ActualizacionException {
        if (!Files.isDirectory(app.resolve("app")) || !Files.isDirectory(app.resolve("runtime"))) {
            throw new ActualizacionException("El archivo descargado no contiene el programa completo.");
        }
        try (Stream<Path> s = Files.list(app)) {
            for (Path p : s.toList()) {
                String nombre = p.getFileName().toString().toLowerCase(Locale.ROOT);
                if (nombre.equals("imgs") || nombre.equals(CARPETA_TEMPORAL) || nombre.endsWith(".json")
                        || nombre.endsWith(".bak") || nombre.endsWith(".log")) {
                    throw new ActualizacionException("El archivo descargado no es válido (incluye \""
                            + p.getFileName() + "\").");
                }
            }
        }
    }

    // =====================================================================
    //  Instalar
    // =====================================================================

    /**
     * Arranca el instalador, que espera a que esta app termine. Quien llama tiene que guardar
     * los datos y cerrar la app enseguida.
     */
    public void lanzarInstalador(Path nuevaApp) throws ActualizacionException, InterruptedException {
        exigirAppEmpaquetada();
        Objects.requireNonNull(nuevaApp, "nuevaApp");
        try {
            Path temporal = Files.createTempDirectory("listadejuegos-actualizador");
            Path script = temporal.resolve("instalar.ps1");
            try (InputStream recurso = Actualizador.class.getResourceAsStream(RECURSO_SCRIPT)) {
                if (recurso == null) {
                    throw new ActualizacionException("Falta el instalador dentro de la aplicación ("
                            + RECURSO_SCRIPT + ").");
                }
                Files.copy(recurso, script);
            }

            Map<String, Object> config = new LinkedHashMap<>();
            config.put("procesos", procesosAEsperar());
            config.put("origen", nuevaApp.toString());
            config.put("destino", ejecutable.getParent().toString());
            config.put("ejecutable", ejecutable.toString());
            config.put("versionAnterior", instalada.toString());
            config.put("temporal", carpetaTemporal().toString());
            config.put("log", ejecutable.getParent().resolve(LOG_INSTALACION).toString());
            Path archivoConfig = temporal.resolve("config.json");
            try (Writer w = Files.newBufferedWriter(archivoConfig, StandardCharsets.UTF_8)) {
                GSON.toJson(config, w);
            }

            ProcessBuilder pb = new ProcessBuilder(powershell().toString(), "-NoProfile", "-NonInteractive",
                    "-ExecutionPolicy", "Bypass", "-WindowStyle", "Hidden",
                    "-File", script.toString(), "-Config", archivoConfig.toString());
            pb.redirectErrorStream(true);
            pb.redirectOutput(temporal.resolve("lanzador.log").toFile());
            Process proceso = pb.start();
            // El script solo deja el instalador corriendo por su cuenta y termina enseguida
            if (!proceso.waitFor(ESPERA_LANZADOR_SEGUNDOS, TimeUnit.SECONDS)) {
                proceso.destroyForcibly();
                throw new ActualizacionException("El instalador no respondió. Inténtalo de nuevo.");
            }
            if (proceso.exitValue() != 0) {
                throw new ActualizacionException("No se pudo iniciar el instalador (código " + proceso.exitValue()
                        + "). Detalles en " + temporal.resolve("lanzador.log"));
            }
        } catch (IOException e) {
            throw new ActualizacionException("No se pudo iniciar el instalador: " + e.getMessage(), e);
        }
    }

    /**
     * Procesos que tienen abierto el .exe: esta JVM y, si el lanzador de jpackage se volvio a
     * ejecutar a si mismo, el lanzador padre.
     */
    private List<Long> procesosAEsperar() {
        List<Long> ids = new ArrayList<>();
        ProcessHandle actual = ProcessHandle.current();
        ids.add(actual.pid());
        actual.parent().ifPresent(padre -> {
            boolean esLanzador = padre.info().command()
                    .map(c -> c.equalsIgnoreCase(ejecutable.toString()))
                    .orElse(false);
            if (esLanzador) {
                ids.add(padre.pid());
            }
        });
        return ids;
    }

    private static Path powershell() {
        String raiz = System.getenv("SystemRoot");
        if (raiz != null) {
            Path p = Paths.get(raiz, "System32", "WindowsPowerShell", "v1.0", "powershell.exe");
            if (Files.isRegularFile(p)) {
                return p;
            }
        }
        return Paths.get("powershell.exe");
    }

    /**
     * Borra lo que haya quedado de una actualizacion anterior (cancelada, fallida o los .old que
     * el instalador no pudo borrar). Si no se puede, se registra y se sigue: solo ocupa espacio
     * y la proxima actualizacion lo reemplaza.
     */
    public void limpiarRestos() {
        if (ejecutable == null) {
            return;
        }
        List<Path> restos = new ArrayList<>();
        restos.add(carpetaTemporal());
        for (String nombre : PROGRAMA) {
            restos.add(ejecutable.getParent().resolve(nombre + ".old"));
        }
        for (Path resto : restos) {
            try {
                borrarRecursivo(resto);
            } catch (IOException e) {
                LOG.log(Level.WARNING, "No se pudo borrar " + resto, e);
            }
        }
    }

    private Path carpetaTemporal() {
        return ejecutable.getParent().resolve(CARPETA_TEMPORAL);
    }

    private static void borrarRecursivo(Path carpeta) throws IOException {
        if (!Files.exists(carpeta)) {
            return;
        }
        try (Stream<Path> s = Files.walk(carpeta)) {
            for (Path p : s.sorted(Comparator.reverseOrder()).toList()) {
                Files.delete(p);
            }
        }
    }

    private void exigirAppEmpaquetada() throws ActualizacionException {
        if (!puedeActualizarse()) {
            throw new ActualizacionException("Las actualizaciones solo funcionan en la aplicación instalada "
                    + "(" + EJECUTABLE + ").");
        }
    }

    // =====================================================================
    //  Version y ejecutable instalados
    // =====================================================================

    private static Version leerVersionInstalada() {
        String texto = Actualizador.class.getPackage().getImplementationVersion();
        if (texto == null) {
            return null;   // desde el IDE no hay manifiesto con version
        }
        try {
            return Version.parse(texto);
        } catch (IllegalArgumentException e) {
            LOG.log(Level.WARNING, "Version del manifiesto no valida: " + texto, e);
            return null;
        }
    }

    /** El .exe de jpackage (el lanzador define jpackage.app-path); null fuera de la app empaquetada. */
    private static Path leerEjecutable() {
        String ruta = System.getProperty("jpackage.app-path");
        if (ruta == null || ruta.isBlank()) {
            return null;
        }
        try {
            Path p = Paths.get(ruta).toAbsolutePath().normalize();
            return Files.isRegularFile(p) ? p : null;
        } catch (InvalidPathException e) {
            LOG.log(Level.WARNING, "Ruta del ejecutable no valida: " + ruta, e);
            return null;
        }
    }

    // ---------- Respuesta de la API de GitHub (solo los campos que se usan) ----------

    private static final class Release {
        @SerializedName("tag_name")
        String etiqueta;
        @SerializedName("body")
        String notas;
        @SerializedName("assets")
        List<Archivo> archivos;
    }

    private static final class Archivo {
        @SerializedName("name")
        String nombre;
        @SerializedName("browser_download_url")
        String url;
        @SerializedName("size")
        long tamano;
        @SerializedName("digest")
        String digest;
    }
}
