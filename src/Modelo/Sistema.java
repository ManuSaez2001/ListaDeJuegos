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
import java.nio.file.InvalidPathException;
import java.nio.file.StandardCopyOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 *
 * @author Nico
 */
public class Sistema {
    private static Sistema instancia;
    private Lista lista;

    // Carpeta de datos: aqui viven las listas (<nombre>_listfile.json) y la carpeta imgs.
    private static final Path RAIZ = DirectorioDatos.raiz();
    // El archivo del formato anterior (una sola lista). Solo se usa para migrarlo.
    private final Path rutaVieja = RAIZ.resolve("lista.json");
    private final RepositorioListas repositorio = new RepositorioListas(RAIZ);

    private String nombreLista;   // null mientras no haya ninguna lista abierta
    private Path rutaActual;      // archivo de la lista abierta

    private Sistema() throws IOException{
        lista = new Lista();
        DirectorioDatos.verificarEscritura();
        crearCarpetaImagenes();
        String inicial = repositorio.listaInicial();
        if(inicial != null){
            abrirLista(inicial);
        }
    }

    public static Sistema getInstancia() throws IOException{
        if(instancia == null){
            instancia = new Sistema();
        }
        return instancia;
    }

    /**
     * Registra el juego y guarda la lista en el acto. FormatException: datos invalidos (no se
     * registro nada). IOException: el juego quedo registrado pero no se pudo guardar el archivo.
     */
    public void registrarJuego(String name, Tier tier, String imageRoute, Date endDate, boolean platinado)
            throws FormatException, IOException {
        if(name == null || name.isBlank()){
            throw new FormatException("El nombre del juego no puede estar vacio");
        }
        validarNombreLibre(name, null);
        Path archivo = RutasImagenes.resolver(imageRoute);
        // Sin imagen se guarda "" y las vistas muestran el placeholder
        String rutaNueva = archivo == null ? "" : copiarImagenADirectorio(archivo, name, null);
        Juego nuevoJuego = new Juego(name,tier,rutaNueva,endDate,platinado);
        lista.registrarJuego(nuevoJuego);
        guardarDatos();
    }
    public ArrayList<String> getTiers(){
        ArrayList<String> resultado = new ArrayList<>();
        for(Tier tier: Tier.values()){
            resultado.add(tier.getNombre());
        }
        return resultado;
    }

    // ------------------------------------------------------------------
    //  Administracion de listas
    // ------------------------------------------------------------------

    public boolean hayListaAbierta() {
        return nombreLista != null;
    }

    public String getNombreListaActual() {
        return nombreLista;
    }

    public List<String> listarListas() throws IOException {
        return repositorio.listar();
    }

    /** Crea una lista vacia con ese nombre y la abre. */
    public void crearLista(String nombre) throws IOException {
        Path ruta = repositorio.crear(nombre);   // valida el nombre y nunca pisa una existente
        abrirLista(RepositorioListas.nombreDe(ruta));
    }

    /** Hay un lista.json del formato anterior que todavia no se migro? */
    public boolean hayListaVieja() {
        return Files.isRegularFile(rutaVieja);
    }

    /** Copia el lista.json anterior a <nombre>_listfile.json y lo abre (el original no se toca). */
    public void adoptarListaVieja(String nombre) throws IOException {
        Path ruta = repositorio.adoptar(rutaVieja, nombre);
        abrirLista(RepositorioListas.nombreDe(ruta));
    }

    /**
     * Guarda la lista abierta y carga otra. Se usa la MISMA instancia de Lista
     * (los observadores siguen registrados); solo cambia su contenido.
     */
    public void abrirLista(String nombre) throws IOException {
        Path ruta = repositorio.rutaDe(nombre);
        if(!Files.isRegularFile(ruta)){
            throw new IOException("No existe la lista \"" + nombre + "\"");
        }
        // 1) Leer primero: si el archivo esta danado se lanza el error y NO se toca nada.
        ListaDTO dto;
        try {
            dto = Generador.cargarLista(ruta.toString());
        } catch (IOException | RuntimeException e) {   // Gson lanza JsonParseException (runtime)
            throw new IOException(mensajeListaDanada(nombre, ruta), e);
        }
        if(dto == null){
            throw new IOException(mensajeListaDanada(nombre, ruta));
        }
        // 2) Guardar la que estaba abierta.
        if(nombreLista != null){
            guardarDatos();
        }
        // 3) Cambiar el contenido.
        lista.limpiar();
        ListaManager.fromDTOToLista(dto, lista);
        lista.unificarInstancias();
        nombreLista = nombre;
        rutaActual = ruta;
        if(migrarRutasImagenes()){
            guardarDatos();
        }
        repositorio.setUltimaLista(nombre);
        lista.avisar(Lista.Eventos.nuevoJuego);
    }

    private static String mensajeListaDanada(String nombre, Path ruta) {
        String mensaje = "No se pudo leer la lista \"" + nombre + "\" (archivo vacio o danado).";
        Path copia = Generador.rutaCopiaSeguridad(ruta);
        if (Files.isRegularFile(copia)) {
            mensaje += "\nHay una copia del guardado anterior en " + copia.getFileName()
                    + ": puedes renombrarla a " + ruta.getFileName() + " para recuperarla.";
        }
        return mensaje;
    }

    /** Pasa las rutas absolutas del formato anterior a "imgs/<archivo>". Devuelve si cambio alguna. */
    private boolean migrarRutasImagenes() {
        boolean cambio = false;
        for(Juego juego : lista.getJuegos()){
            String normalizada = RutasImagenes.normalizar(juego.getImage());
            if(!Objects.equals(normalizada, juego.getImage())){
                juego.setImage(normalizada);
                cambio = true;
            }
        }
        return cambio;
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

    /**
     * Elimina el juego, guarda la lista y despues borra su portada si ningun otro juego
     * (de esta u otra lista) la usa. Si falla el guardado la portada no se toca.
     */
    public void eliminarJuego(Juego juego) throws IOException {
        Path imagen = RutasImagenes.resolver(juego.getImage());
        lista.eliminarJuego(juego);
        guardarDatos();
        borrarImagenSiNoSeUsa(imagen, juego);
    }

    private void validarNombreLibre(String name, Juego excepto) throws FormatException {
        if (lista.existeNombre(name, excepto)) {
            throw new FormatException("Ya existe un juego llamado \"" + name.strip() + "\" en esta lista");
        }
    }

    public void guardarDatos() throws IOException {
        if(rutaActual == null){
            return;   // todavia no hay lista abierta: no hay donde guardar
        }
        Generador.actualizarListaEnJson(ListaManager.fromListaToDTO(lista), rutaActual.toString());
    }

    /**
     * Edita el juego y guarda la lista en el acto. FormatException: datos invalidos o no se pudo
     * copiar la imagen nueva (no se cambio nada). IOException: los cambios quedaron aplicados pero
     * fallo el guardado o el borrado de la portada anterior.
     */
    public void editarJuego(String name, Tier tierReal, int rango, String imageRoute,
                            Date fechaFin, boolean platinado, Juego juegoOg) throws FormatException, IOException {
        if (name == null || name.isBlank()) {
            throw new FormatException("El nombre del juego no puede estar vacio");
        }
        validarNombreLibre(name, juegoOg);

        String rutaNueva = juegoOg.getImage();
        // Se comparan rutas absolutas: la guardada es relativa y la de la vista puede no serlo
        Path archivoViejo = RutasImagenes.resolver(juegoOg.getImage());
        Path archivoElegido = RutasImagenes.resolver(imageRoute);

        boolean cambioImagen = !Objects.equals(archivoElegido, archivoViejo);
        boolean cambioNombre = !name.equals(juegoOg.getName());
        // La portada anterior se borra al final (tras guardar) y solo si nadie mas la usa
        Path aBorrar = null;

        if (archivoElegido == null) {
            // Se quito la imagen: el juego pasa a usar el placeholder
            aBorrar = archivoViejo;
            rutaNueva = "";
        } else if (cambioImagen || cambioNombre) {
            // Pisar la portada anterior solo si es exclusivamente de este juego
            Path pisable = archivoViejo != null && !imagenEnUso(archivoViejo, juegoOg) ? archivoViejo : null;
            rutaNueva = copiarImagenADirectorio(archivoElegido, name, pisable);
            Path archivoNuevo = RutasImagenes.resolver(rutaNueva);
            if (archivoViejo != null && !archivoViejo.equals(archivoNuevo)) {
                aBorrar = archivoViejo;
            }
        }

        lista.editarJuego(juegoOg, name, tierReal, rango - 1, rutaNueva, fechaFin, platinado);
        guardarDatos();
        borrarImagenSiNoSeUsa(aBorrar, juegoOg);
    }

    /**
     * Las portadas viven todas en imgs/ y un mismo archivo puede estar referenciado por mas
     * de un juego (por ejemplo el mismo juego en las listas 2025 y 2026, o listas migradas
     * del formato anterior). true si otro juego de la lista abierta o de cualquier otra lista
     * usa 'archivo'. Si otra lista no se puede leer se asume que si (nunca borrar de mas).
     */
    private boolean imagenEnUso(Path archivo, Juego excepto) {
        for (Juego j : lista.getJuegos()) {
            if (j != excepto && archivo.equals(RutasImagenes.resolver(j.getImage()))) {
                return true;
            }
        }
        return imagenEnOtraLista(archivo);
    }

    /** true si alguna lista que no sea la abierta usa 'archivo' (o si alguna no se puede leer). */
    private boolean imagenEnOtraLista(Path archivo) {
        try {
            for (String otra : repositorio.listar()) {
                if (otra.equals(nombreLista)) {
                    continue;
                }
                ListaDTO dto = Generador.cargarLista(repositorio.rutaDe(otra).toString());
                if (dto == null || dto.juegos == null) {
                    continue;
                }
                for (Juego j : dto.juegos) {
                    // Las listas sin abrir pueden tener aun rutas absolutas del formato anterior
                    if (archivo.equals(RutasImagenes.resolver(RutasImagenes.normalizar(j.getImage())))) {
                        return true;
                    }
                }
            }
        } catch (IOException | RuntimeException e) {
            return true;
        }
        return false;
    }

    /**
     * Elimina la lista abierta. Su archivo (y la copia .bak) van a la papelera de reciclaje,
     * igual que las portadas que ninguna otra lista usa, asi que se puede recuperar desde ahi.
     * Despues se abre otra lista; si no queda ninguna, hayListaAbierta() pasa a ser false.
     * <p>
     * IOException: si no se pudo quitar el archivo de la lista no se cambio nada. Si fallo
     * solo una portada o abrir la siguiente lista, la lista ya se elimino y el mensaje lo dice.
     */
    public void eliminarListaActual() throws IOException {
        if (nombreLista == null) {
            throw new IOException("No hay ninguna lista abierta");
        }
        String nombre = nombreLista;
        Path archivo = rutaActual;
        Set<Path> portadas = new LinkedHashSet<>();
        for (Juego j : lista.getJuegos()) {
            Path portada = RutasImagenes.resolver(j.getImage());
            if (portada != null) {
                portadas.add(portada);
            }
        }

        // Primero el archivo de la lista: si falla, la lista sigue abierta y sin cambios
        Papelera.mover(archivo);
        nombreLista = null;
        rutaActual = null;   // asi nadie vuelve a guardarla (por ejemplo al cerrar la app)
        lista.limpiar();

        List<String> pendientes = new ArrayList<>();
        Path copia = Generador.rutaCopiaSeguridad(archivo);
        try {
            Papelera.mover(copia);
        } catch (IOException e) {
            pendientes.add(copia.getFileName().toString());
        }
        for (Path portada : portadas) {
            // Fuera de imgs/ no es una copia de la app; las que usa otra lista se quedan
            if (!RutasImagenes.carpetaImagenes().equals(portada.getParent()) || imagenEnOtraLista(portada)) {
                continue;
            }
            try {
                Papelera.mover(portada);
            } catch (IOException e) {
                pendientes.add(portada.getFileName().toString());
            }
        }

        String siguiente = repositorio.listaInicial();
        if (siguiente == null) {
            lista.avisar(Lista.Eventos.nuevoJuego);
        } else {
            try {
                abrirLista(siguiente);
            } catch (IOException e) {
                lista.avisar(Lista.Eventos.nuevoJuego);
                throw new IOException("La lista \"" + nombre + "\" se elimino, pero no se pudo abrir \""
                        + siguiente + "\": " + e.getMessage(), e);
            }
        }
        if (!pendientes.isEmpty()) {
            throw new IOException("La lista \"" + nombre + "\" se elimino, pero no se pudieron quitar: "
                    + String.join(", ", pendientes));
        }
    }

    /** Borra la portada si existe, esta en imgs/ y ningun otro juego la usa. */
    private void borrarImagenSiNoSeUsa(Path archivo, Juego excepto) throws IOException {
        if (archivo == null || !RutasImagenes.carpetaImagenes().equals(archivo.getParent())
                || imagenEnUso(archivo, excepto)) {
            return;   // fuera de imgs/ no es una copia de la app: nunca se borra
        }
        try {
            Files.deleteIfExists(archivo);
        } catch (IOException e) {
            throw new IOException("Los cambios se guardaron, pero no se pudo borrar la imagen anterior ("
                    + archivo.getFileName() + "): " + e.getMessage(), e);
        }
    }

    /**
     * Mueve un juego a otro tier y/o posicion (indice 0 = primero del tier). Si cambia de
     * tier sale del original y entra en el nuevo; los demas se corren. Se guarda en el acto.
     */
    public void moverJuego(Juego juego, Tier tier, int indice) throws IOException {
        lista.moverJuego(juego, tier, indice);
        guardarDatos();
    }

    public int obtenerRangoDeJuego(Juego juego){
        return lista.getRank(juego);
    }

    /**
     * Copia la imagen a imgs/<nombreJuego>.<ext> (o "<nombreJuego> (2).<ext>"... si ese nombre
     * ya esta ocupado) y devuelve la ruta relativa que se guarda en el JSON. Solo se sobrescribe
     * 'sePuedePisar': la portada anterior del mismo juego, si ningun otro juego la usa.
     */
    private String copiarImagenADirectorio(Path origen, String nombreJuego, Path sePuedePisar)
            throws FormatException {
        if (origen == null) {
            throw new FormatException("La ruta de la imagen no es valida");
        }
        if (!Files.isRegularFile(origen)) {
            throw new FormatException("No se encontro la imagen " + origen.getFileName());
        }
        String ext = RutasImagenes.extension(origen);
        Path carpeta = RutasImagenes.carpetaImagenes();
        try {
            // El nombre del juego puede tener : ? / ...: el archivo usa la version segura
            Path preferido = carpeta.resolve(RutasImagenes.nombreArchivo(nombreJuego) + ext).normalize();
            if (preferido.equals(origen)) {
                return RutasImagenes.aRelativa(preferido);   // ya esta en su sitio
            }
            if (preferido.equals(sePuedePisar) && preferido.getParent().equals(carpeta)) {
                Files.copy(origen, preferido, StandardCopyOption.REPLACE_EXISTING);
                return RutasImagenes.aRelativa(preferido);
            }
            Path destino = RutasImagenes.destinoLibre(carpeta, nombreJuego, ext);
            Files.copy(origen, destino);
            return RutasImagenes.aRelativa(destino);
        } catch (IOException | InvalidPathException e) {
            throw new FormatException("No se pudo copiar la imagen: " + e.getMessage());
        }
    }

    private void crearCarpetaImagenes() throws IOException {
        Files.createDirectories(RutasImagenes.carpetaImagenes());
    }

    /**
     * Nombre de lista que trae el archivo (<nombre>_listfile.json), o null si no
     * tiene uno (por ejemplo un lista.json del formato anterior).
     */
    public static String nombreDeArchivoImportado(File file) {
        String archivo = file.getName();
        if(!archivo.endsWith(RepositorioListas.SUFIJO)){
            return null;
        }
        String nombre = RepositorioListas.nombreDe(file.toPath());
        return nombre.isBlank() ? null : nombre;
    }

    public boolean existeLista(String nombre) {
        return Files.exists(repositorio.rutaDe(RepositorioListas.validarNombre(nombre)));
    }

    /**
     * Crea <nombre>_listfile.json en la raiz con los juegos de 'file' en el formato
     * actual (sin rank, imagenes copiadas a imgs con ruta relativa) y la abre.
     * El archivo de origen no se modifica.
     */
    /** Comprueba que 'file' sea un archivo de lista sin importar nada (IOException con el motivo si no). */
    public void validarArchivoDeLista(File file) throws IOException {
        ImportadorListas.leer(file);
    }

    public String importarLista(File file, String nombre) throws IOException {
        // Se lee antes de crear nada: si el archivo esta danado no queda una lista vacia
        ListaDTO dto = ImportadorListas.leer(file);
        if(existeLista(nombre)){
            throw new IllegalArgumentException("Ya existe una lista llamada \"" + nombre.trim() + "\"");
        }
        crearLista(nombre);
        String resumen = ImportadorListas.importar(dto, file, lista, RutasImagenes.carpetaImagenes()).toString();
        guardarDatos();
        lista.avisar(Lista.Eventos.nuevoJuego);
        return resumen;
    }
}