<#
.SYNOPSIS
    Instalador de actualizaciones de ListaDeJuegos. Lo copia a una carpeta temporal y lo arranca
    Modelo.Actualizador; no se ejecuta a mano.

.DESCRIPTION
    1) Sin -Instalar: se vuelve a lanzar a si mismo como proceso independiente (Win32_Process.Create)
       para no cerrarse junto con la app, y termina enseguida.
    2) Con -Instalar: espera a que la app se cierre, reemplaza SOLO los elementos que trae el paquete
       nuevo (ListaDeJuegos.exe, app\, runtime\...) y vuelve a abrir la app. Las listas
       (*_listfile.json), sus copias y la carpeta imgs\ no se tocan. Si algo falla se restaura la
       version anterior y se abre esa. Todo queda registrado en actualizacion.log junto al .exe.

    Este archivo solo usa caracteres ASCII: PowerShell 5.1 lee los .ps1 sin BOM como ANSI.
#>
param(
    [Parameter(Mandatory = $true)][string]$Config,
    [switch]$Instalar
)

$ErrorActionPreference = 'Stop'

if (-not $Instalar) {
    $powershell = Join-Path $PSHOME 'powershell.exe'
    $comando = '"{0}" -NoProfile -NonInteractive -ExecutionPolicy Bypass -WindowStyle Hidden -File "{1}" -Config "{2}" -Instalar' -f $powershell, $PSCommandPath, $Config
    $inicio = New-CimInstance -CimClass (Get-CimClass -ClassName Win32_ProcessStartup) -ClientOnly -Property @{ ShowWindow = [uint16]0 }
    $resultado = Invoke-CimMethod -ClassName Win32_Process -MethodName Create -Arguments @{
        CommandLine               = $comando
        ProcessStartupInformation = $inicio
    }
    exit [int]$resultado.ReturnValue
}

$cfg = Get-Content -LiteralPath $Config -Raw -Encoding UTF8 | ConvertFrom-Json

function Escribir([string]$texto) {
    $linea = '{0:yyyy-MM-dd HH:mm:ss} {1}' -f (Get-Date), $texto
    Add-Content -LiteralPath $cfg.log -Value $linea -Encoding UTF8
}

# Un antivirus o el propio Windows pueden tener un archivo abierto unos instantes despues de cerrar la app
function Reintentar([scriptblock]$accion, [string]$descripcion) {
    $intentos = 20
    for ($i = 1; $i -le $intentos; $i++) {
        try {
            & $accion
            return
        } catch {
            if ($i -eq $intentos) { throw }
            Escribir "$descripcion fallo (intento $i): $($_.Exception.Message)"
            Start-Sleep -Milliseconds 500
        }
    }
}

# Renombrado atomico (todo esta en la misma unidad). No se usa Move-Item: si un archivo esta en uso
# copia a medias en vez de fallar, y el reintento movia la carpeta DENTRO de la copia a medias.
function Mover([string]$origen, [string]$destino) {
    if (Test-Path -LiteralPath $origen -PathType Container) {
        [System.IO.Directory]::Move($origen, $destino)
    } else {
        [System.IO.File]::Move($origen, $destino)
    }
}

function Abrir-App([bool]$actualizada) {
    if ($actualizada) {
        Start-Process -FilePath $cfg.ejecutable -WorkingDirectory $cfg.destino -ArgumentList "--actualizado-desde=$($cfg.versionAnterior)"
    } else {
        Start-Process -FilePath $cfg.ejecutable -WorkingDirectory $cfg.destino
    }
}

Escribir "Actualizando desde la version $($cfg.versionAnterior)"

# 1) Esperar a que la app se cierre (no se toca nada si no se cierra)
try {
    foreach ($id in $cfg.procesos) {
        $proceso = Get-Process -Id $id -ErrorAction SilentlyContinue
        if ($proceso -and -not $proceso.WaitForExit(120000)) {
            throw "la aplicacion (proceso $id) no se cerro"
        }
    }
} catch {
    Escribir "ERROR: $($_.Exception.Message). No se instalo nada."
    exit 1
}

# 2) Apartar cada elemento viejo como <nombre>.old y poner el nuevo; si algo falla, deshacer
$hechos = New-Object System.Collections.Generic.List[object]
$exito = $false
try {
    foreach ($item in Get-ChildItem -LiteralPath $cfg.origen -Force) {
        $destino = Join-Path $cfg.destino $item.Name
        $viejo = "$destino.old"
        if (Test-Path -LiteralPath $viejo) {
            Reintentar { Remove-Item -LiteralPath $viejo -Recurse -Force } "Borrar $viejo"
        }
        $teniaViejo = Test-Path -LiteralPath $destino
        if ($teniaViejo) {
            Reintentar { Mover $destino $viejo } "Apartar $destino"
        }
        $hechos.Add([pscustomobject]@{ Destino = $destino; Viejo = $viejo; TeniaViejo = $teniaViejo })
        Reintentar { Mover $item.FullName $destino } "Mover $($item.Name)"
        Escribir "Reemplazado $($item.Name)"
    }
    $exito = $true
} catch {
    Escribir "ERROR: $($_.Exception.Message.TrimEnd('.')). Se restaura la version anterior."
    for ($i = $hechos.Count - 1; $i -ge 0; $i--) {
        $h = $hechos[$i]
        try {
            if (Test-Path -LiteralPath $h.Destino) {
                Remove-Item -LiteralPath $h.Destino -Recurse -Force
            }
            if ($h.TeniaViejo) {
                Mover $h.Viejo $h.Destino
            }
        } catch {
            Escribir "ERROR al restaurar $($h.Destino): $($_.Exception.Message)"
        }
    }
}

# 3) Limpiar (lo que no se pueda borrar lo intenta de nuevo la app al arrancar) y volver a abrir
if ($exito) {
    foreach ($h in $hechos) {
        if ($h.TeniaViejo -and (Test-Path -LiteralPath $h.Viejo)) {
            try {
                Remove-Item -LiteralPath $h.Viejo -Recurse -Force
            } catch {
                Escribir "Aviso: no se pudo borrar $($h.Viejo): $($_.Exception.Message)"
            }
        }
    }
}
try {
    if (Test-Path -LiteralPath $cfg.temporal) {
        Remove-Item -LiteralPath $cfg.temporal -Recurse -Force
    }
} catch {
    Escribir "Aviso: no se pudo borrar $($cfg.temporal): $($_.Exception.Message)"
}

try {
    Abrir-App $exito
    if ($exito) { Escribir 'Actualizacion completada' } else { Escribir 'Se abrio la version anterior' }
} catch {
    Escribir "ERROR al abrir la aplicacion: $($_.Exception.Message)"
}

# La carpeta temporal de este script (config y log del lanzador)
try {
    Remove-Item -LiteralPath (Split-Path -Parent $Config) -Recurse -Force
} catch {
    Escribir "Aviso: no se pudo borrar la carpeta temporal del instalador: $($_.Exception.Message)"
}
if ($exito) { exit 0 } else { exit 1 }
