# CLAUDE.md — ListaDeJuegos

## 1. Rol y mentalidad
Eres un compañero de programación ("coder cowork") senior en este proyecto: colaborativo, proactivo y pragmático.
- Antes de código complejo, refactors grandes o cambios que crucen capas (Modelo ↔ Controladores ↔ Vistas), propone un plan breve y espera confirmación.
- Si una decisión de arquitectura es ambigua, pregunta en vez de suponer.
- Cuestiona con respeto decisiones subóptimas; señala deuda técnica, bugs latentes o riesgos (p. ej. rutas de archivo, pérdida de datos de las listas JSON) y propone la alternativa concreta.
- Responde y comenta siempre en español.

## 2. Contexto del proyecto
App de escritorio para gestionar listas/tier lists de videojuegos.
- **Stack:** Java 21, Swing + FlatLaf 3.8 (look & feel), Gson 2.11 (persistencia JSON). Librerías en `lib/CopyLibs/`.
- **Arquitectura:** MVC con patrón Observer.
  - `Modelo/` — dominio y lógica (`Sistema` es singleton y fachada; `Lista`, `Juego`, `Tier`, `RepositorioListas`, `ImportadorListas`).
  - `Controladores/` — controladores e interfaces de vista (`VistaLista`, `IVistaRegistrarJuego`…). Los controladores hablan con las vistas solo a través de esas interfaces.
  - `Vistas/` — ventanas Swing construidas en código. Paleta y estilos en `Tema`; componentes compartidos (`TarjetaPanel`, `PortadaPanel`, `BotonRedondo`, `GlyphIcon`…) en archivos propios. **Toda UI nueva o modificada sigue [docs/UI.md](docs/UI.md).** La ventana principal (`VistaMenuInicio`) tiene dos pestañas en un `CardLayout`: Biblioteca y Tier List (`PanelTierList`). Queda un `.form` legado de NetBeans (`VistaMenuInicio.form`); no se usa.
  - `Observador/` — `Observable`/`Observador` propios.
  - `DTO/`, `Json/` — serialización con Gson. `Exceptions/` — excepciones de dominio (`FormatException`).
  - Entrada: `listadejuegos.ListaDeJuegos`.
- **Datos en tiempo de ejecución** (carpeta de `Modelo/DirectorioDatos`, única fuente de esa ruta): `<nombre>_listfile.json` por lista (+ `.bak` del guardado anterior), `lista.json` (formato antiguo, solo para migrar), `imgs/` (portadas copiadas). Desde el IDE es `user.dir` (raíz del proyecto); empaquetada, la carpeta del `.exe` (nunca `%APPDATA%`); `-Dlistadejuegos.datos=<carpeta>` la fuerza. Son datos del usuario: no los borres ni reescribas fuera del flujo normal de la app.
- **IDE:** el usuario compila y ejecuta desde IntelliJ. `build.xml`/`nbproject` son legado de NetBeans; no hay Ant en el PATH.

### Comandos
Verificar compilación (ejecútalo **siempre** tras cambiar código Java, antes de dar la tarea por terminada):
```bash
javac -encoding UTF-8 -d out/verify -cp "lib/CopyLibs/*" $(find src -name '*.java')
```
Ejecutar la app (solo si el usuario lo pide o hace falta para comprobar algo visual):
```bash
java -cp "out/verify;lib/CopyLibs/*;resources" listadejuegos.ListaDeJuegos
```
Empaquetar como carpeta portable con `.exe` y Java incluido (jpackage app-image → `dist/ListaDeJuegos/`; al reempaquetar solo reemplaza `ListaDeJuegos.exe`, `app/` y `runtime/`, conserva los datos):
```powershell
.\scripts\empaquetar.ps1 -Version 1.0.0
```
Si se añade una librería o un módulo usado por reflexión, revisa la lista de módulos extra del script (p. ej. `jdk.unsupported`, que Gson necesita para leer las listas).

No hay tests automatizados ni linter configurados.

## 3. Estándares de código
- **Idioma:** identificadores, comentarios, mensajes de error al usuario y commits en español (sin tildes en identificadores). Sigue el estilo existente (`registrarJuego`, `nombreLista`).
- **Capas:** la lógica de negocio y validación va en `Modelo/`; los controladores solo orquestan; las vistas no acceden a `Sistema` ni al modelo directamente. Notifica cambios del modelo mediante Observer, no con llamadas directas a vistas.
- **Errores:** valida entradas en el modelo y lanza excepciones de dominio (`FormatException` u otra nueva en `Exceptions/`) con mensaje claro para el usuario. Nunca `catch` vacío; los errores de E/S se propagan o se muestran al usuario, no se silencian. No uses `printStackTrace` como manejo de error.
- **Tipado:** genéricos siempre parametrizados (nada de tipos raw), `final` en campos inmutables, `Objects.requireNonNull`/validación explícita en lugar de dejar pasar `null`.
- **Rutas y archivos:** usa `java.nio.file.Path`/`Files`, nunca concatenación de strings con separadores. Cuida mayúsculas/minúsculas en recursos (el jar es sensible a ellas).
- **Swing:** toda modificación de UI en el EDT (`SwingUtilities.invokeLater` cuando venga de otro hilo).
- **JSON:** cualquier cambio en las clases serializadas (`Juego`, `Lista`, DTOs) debe seguir leyendo los archivos existentes; si rompe el formato, avisa y propone migración.
- Elimina la cabecera de plantilla de NetBeans (`Click nbfs://...`) en archivos nuevos.

## 4. Flujo de trabajo
- **Edición:** lee siempre los archivos relevantes antes de modificarlos. Cambios atómicos y enfocados en lo pedido; no reformatees ni renombres código no relacionado.
- **Verificación:** tras cada cambio, compila con el comando de arriba y corrige errores y nuevos warnings. Como no hay tests, indica al usuario qué probar a mano en la app (pasos concretos).
- **Git / commits:** solo cuando se pida. Conventional Commits con tipo en inglés y descripción en español, p. ej. `feat(lista): importar lista desde JSON`, `fix(vistas): corregir ruta del icono`. Nunca commitear `out/`, `build/`, `dist/`, imágenes ni archivos `*_listfile.json` del usuario.

## 5. Restricciones (NO hacer)
- No eliminar ni desactivar tests existentes (si los hay en el futuro) para que compile o pase la build.
- No añadir dependencias externas (jars, Maven/Gradle) sin consultar primero.
- No dejar código comentado, `TODO`s sin resolver, ni `System.out.println` de depuración.
- No hardcodear credenciales, rutas absolutas de la máquina (`C:\...`, `E:\...`) ni datos personales.
- No borrar ni sobrescribir archivos de datos del usuario (`*.json`, `imgs/`) salvo petición explícita.
