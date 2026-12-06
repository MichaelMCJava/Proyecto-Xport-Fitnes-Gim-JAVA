<#
.SYNOPSIS
    Backup comprimido del proyecto Xport Fitness Gym (sin target/ ni .git/).

.DESCRIPTION
    Genera XportFitnessGym_AAAA-MM-DD_HH-mm-ss.zip en C:\Backups\XportFitnessGym\
    y conserva solo los ultimos N backups (por defecto 14).

.EXAMPLE
    powershell -NoProfile -ExecutionPolicy Bypass -File scripts\backup_proyecto.ps1
    powershell -NoProfile -ExecutionPolicy Bypass -File scripts\backup_proyecto.ps1 -Destino D:\Respaldos -Retener 30
#>
param(
    [string]$Destino = 'C:\Backups\XportFitnessGym',
    [int]$Retener = 14
)

$ErrorActionPreference = 'Stop'
$ProgressPreference = 'SilentlyContinue'   # sin barra de progreso: Compress-Archive es mucho mas rapido y funciona sin consola

# La raiz del proyecto es la carpeta que contiene "scripts"
$origen = Split-Path -Parent $PSScriptRoot
$marca  = Get-Date -Format 'yyyy-MM-dd_HH-mm-ss'
$zip    = Join-Path $Destino "XportFitnessGym_$marca.zip"
$temp   = Join-Path $env:TEMP "XportFitnessGym_bk_$marca"

try {
    New-Item -ItemType Directory -Force -Path $Destino | Out-Null

    # Copia a una carpeta temporal sin target/ ni .git/ (evita archivos bloqueados y carpetas pesadas)
    # robocopy: codigos 0-7 son exito; 8 o mas son error
    robocopy $origen $temp /E /XD target .git /XF *.war /LOG:"$temp.log" /NP | Out-Null
    if ($LASTEXITCODE -ge 8) { throw "robocopy fallo con codigo $LASTEXITCODE" }

    Compress-Archive -Path (Join-Path $temp '*') -DestinationPath $zip -CompressionLevel Optimal -Force

    $mb = [math]::Round((Get-Item $zip).Length / 1MB, 2)
    Write-Host "Backup creado: $zip ($mb MB)"

    # Retencion: borra los backups mas antiguos
    Get-ChildItem $Destino -Filter 'XportFitnessGym_*.zip' |
        Sort-Object LastWriteTime -Descending |
        Select-Object -Skip $Retener |
        ForEach-Object { Remove-Item $_.FullName -Force; Write-Host "Eliminado backup antiguo: $($_.Name)" }

    exit 0
}
catch {
    Write-Error "Backup fallido: $($_.Exception.Message)"
    exit 1
}
finally {
    Remove-Item "$temp.log" -Force -ErrorAction SilentlyContinue
    if (Test-Path $temp) { Remove-Item $temp -Recurse -Force -ErrorAction SilentlyContinue }
}
