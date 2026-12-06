<#
.SYNOPSIS
    Empaqueta ListaDeJuegos como una carpeta con su propio .exe y Java incluido (jpackage app-image).

.DESCRIPTION
    Resultado: dist\ListaDeJuegos\ListaDeJuegos.exe (+ app\ y runtime\). No hace falta tener Java
    instalado para usarla. Las listas (*_listfile.json) y la carpeta imgs\ se guardan junto al .exe,
    asi que la carpeta debe estar en un lugar con permisos de escritura (no en Program Files).

    Ademas genera dist\ListaDeJuegos-<version>.zip con SOLO el programa (sin listas ni imgs\):
    es el archivo para compartir la app con otra persona.

    Si dist\ListaDeJuegos ya existe solo se reemplazan los archivos del programa (el .exe, app\ y
    runtime\): los datos del usuario que haya dentro se conservan.

.PARAMETER Version
    Version de la aplicacion (solo numeros, p. ej. 1.0.0).

.EXAMPLE
    .\scripts\empaquetar.ps1 -Version 1.0.0
#>
param(
    [ValidatePattern('^\d+(\.\d+){0,2}$')]
    [string]$Version = "1.0.0"
)

$ErrorActionPreference = "Stop"
$Nombre = "ListaDeJuegos"
$ClasePrincipal = "listadejuegos.ListaDeJuegos"

$raiz = Split-Path -Parent $PSScriptRoot
$build = Join-Path $raiz "build\empaquetado"
$clases = Join-Path $build "clases"
$entrada = Join-Path $build "entrada"
$paquete = Join-Path $build "jpackage"
$icono = Join-Path $build "$Nombre.ico"
$destino = Join-Path $raiz "dist\$Nombre"

function Buscar-HerramientaJdk([string]$herramienta) {
    $comando = Get-Command "$herramienta.exe" -ErrorAction SilentlyContinue
    if ($comando) { return $comando.Source }
    $candidatos = @()
    if ($env:JAVA_HOME) { $candidatos += Join-Path $env:JAVA_HOME "bin\$herramienta.exe" }
    # java.home del java que este en el PATH
    $java = Get-Command "java.exe" -ErrorAction SilentlyContinue
    if ($java) {
        # java escribe las propiedades en stderr: en PowerShell 5.1 eso no debe cortar el script
        $ErrorActionPreference = "Continue"
        $propiedades = & $java.Source -XshowSettings:properties -version 2>&1 | Out-String
        if ($propiedades -match 'java\.home = (.+)') {
            $candidatos += Join-Path $Matches[1].Trim() "bin\$herramienta.exe"
        }
    }
    foreach ($c in $candidatos) {
        if (Test-Path $c) { return $c }
    }
    throw "No se encontro $herramienta. Instala un JDK 21 (no solo el JRE) o define JAVA_HOME."
}

function Invocar([string]$exe, [string[]]$argumentos) {
    & $exe @argumentos
    if ($LASTEXITCODE -ne 0) {
        throw "$(Split-Path -Leaf $exe) termino con codigo $LASTEXITCODE"
    }
}

# Icono .ico (varios tamanos, PNG dentro del ICO) generado a partir de resources\images\icon.png
function Crear-Icono([string]$png, [string]$ico) {
    Add-Type -AssemblyName System.Drawing
    $original = [System.Drawing.Image]::FromFile($png)
    try {
        $tamanos = @(16, 24, 32, 48, 64, 128, 256)
        $imagenes = @()
        foreach ($t in $tamanos) {
            $bmp = New-Object System.Drawing.Bitmap $t, $t
            $g = [System.Drawing.Graphics]::FromImage($bmp)
            $g.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
            $g.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::HighQuality
            $g.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::HighQuality
            $g.DrawImage($original, 0, 0, $t, $t)
            $g.Dispose()
            $ms = New-Object System.IO.MemoryStream
            $bmp.Save($ms, [System.Drawing.Imaging.ImageFormat]::Png)
            $bmp.Dispose()
            $imagenes += , $ms.ToArray()
        }
    } finally {
        $original.Dispose()
    }
    $salida = New-Object System.IO.MemoryStream
    $w = New-Object System.IO.BinaryWriter $salida
    $w.Write([UInt16]0); $w.Write([UInt16]1); $w.Write([UInt16]$tamanos.Count)
    $offset = 6 + 16 * $tamanos.Count
    for ($i = 0; $i -lt $tamanos.Count; $i++) {
        $lado = if ($tamanos[$i] -ge 256) { 0 } else { $tamanos[$i] }
        $w.Write([byte]$lado); $w.Write([byte]$lado); $w.Write([byte]0); $w.Write([byte]0)
        $w.Write([UInt16]1); $w.Write([UInt16]32)
        $w.Write([UInt32]$imagenes[$i].Length); $w.Write([UInt32]$offset)
        $offset += $imagenes[$i].Length
    }
    foreach ($datos in $imagenes) { $w.Write($datos) }
    $w.Flush()
    [System.IO.File]::WriteAllBytes($ico, $salida.ToArray())
    $w.Dispose()
}

$javac = Buscar-HerramientaJdk "javac"
$jar = Buscar-HerramientaJdk "jar"
$jdeps = Buscar-HerramientaJdk "jdeps"
$jpackage = Buscar-HerramientaJdk "jpackage"

Write-Host "1/7 Limpiando build\empaquetado"
if (Test-Path $build) { Remove-Item -Recurse -Force $build }
New-Item -ItemType Directory -Force $clases, $entrada | Out-Null

Write-Host "2/7 Compilando"
$librerias = Get-ChildItem (Join-Path $raiz "lib\CopyLibs") -Filter *.jar
$fuentes = Get-ChildItem (Join-Path $raiz "src") -Recurse -Filter *.java | ForEach-Object { $_.FullName }
$listaFuentes = Join-Path $build "fuentes.txt"
# Rutas entre comillas y con / : javac lee el archivo @ con su propio parser
$fuentes | ForEach-Object { '"' + ($_ -replace '\\', '/') + '"' } | Set-Content -Encoding ascii $listaFuentes
$classpath = ($librerias | ForEach-Object { $_.FullName }) -join ';'
Invocar $javac @('--release', '21', '-encoding', 'UTF-8', '-nowarn', '-d', $clases, '-cp', $classpath, "@$listaFuentes")

Write-Host "3/7 Creando $Nombre.jar"
$jarPrincipal = Join-Path $entrada "$Nombre.jar"
Invocar $jar @('--create', '--file', $jarPrincipal, '--main-class', $ClasePrincipal,
    '-C', $clases, '.', '-C', (Join-Path $raiz "resources"), '.')
$librerias | Copy-Item -Destination $entrada

Write-Host "4/7 Calculando los modulos de Java necesarios"
$jars = Get-ChildItem $entrada -Filter *.jar | ForEach-Object { $_.FullName }
$modulos = (& $jdeps --print-module-deps --ignore-missing-deps --multi-release 21 @jars | Out-String).Trim()
if ($LASTEXITCODE -ne 0 -or -not $modulos) { throw "jdeps no pudo calcular los modulos" }
# Modulos que jdeps no detecta porque se usan por reflexion:
#  jdk.unsupported: Gson crea Juego (sin constructor vacio) con sun.misc.Unsafe; sin el no se lee ninguna lista
#  jdk.localedata: formatos en espanol; jdk.charsets: windows-1252 al importar listas antiguas
$modulos = "$modulos,jdk.unsupported,jdk.localedata,jdk.charsets"
Write-Host "    $modulos"

Write-Host "5/7 Generando icono y ejecutable (jpackage)"
Crear-Icono (Join-Path $raiz "resources\images\icon.png") $icono
Invocar $jpackage @(
    '--type', 'app-image',
    '--name', $Nombre,
    '--app-version', $Version,
    '--description', 'Lista y tier list de videojuegos',
    '--input', $entrada,
    '--main-jar', "$Nombre.jar",
    '--main-class', $ClasePrincipal,
    '--icon', $icono,
    '--dest', $paquete,
    '--java-options', '-Dfile.encoding=UTF-8',
    '--add-modules', $modulos,
    '--jlink-options', '--strip-debug --no-man-pages --no-header-files --strip-native-commands --include-locales=es,en'
)

Write-Host "6/7 Copiando a dist\$Nombre (los datos del usuario no se tocan)"
$nuevo = Join-Path $paquete $Nombre
# El changelog va junto al .exe (y por tanto tambien en el zip)
Copy-Item (Join-Path $raiz "CHANGELOG.txt") $nuevo
New-Item -ItemType Directory -Force $destino | Out-Null
foreach ($item in Get-ChildItem $nuevo) {
    $enDestino = Join-Path $destino $item.Name
    if (Test-Path $enDestino) { Remove-Item -Recurse -Force $enDestino }
    Copy-Item -Recurse $item.FullName $destino
}

Write-Host "7/7 Creando el zip para compartir (sin datos del usuario)"
# Se comprime la salida de jpackage, no dist\$Nombre: esa puede tener las listas e imgs\ de quien empaqueta
$zip = Join-Path $raiz "dist\$Nombre-$Version.zip"
if (Test-Path $zip) { Remove-Item -Force $zip }
Add-Type -AssemblyName System.IO.Compression.FileSystem
[System.IO.Compression.ZipFile]::CreateFromDirectory($nuevo, $zip,
    [System.IO.Compression.CompressionLevel]::Optimal, $true)

$tamanoPrograma = (Get-ChildItem -Recurse $nuevo -File | Measure-Object Length -Sum).Sum / 1MB
$tamanoZip = (Get-Item $zip).Length / 1MB
Write-Host ("Listo: {0}\{1}.exe (programa {2:N0} MB)" -f $destino, $Nombre, $tamanoPrograma)
Write-Host ("Para compartir: {0} ({1:N0} MB)" -f $zip, $tamanoZip)
