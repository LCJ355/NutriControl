# herramientas/crear_apk_distribuible.ps1
#
# Compila la version de release firmada y copia los APK a la carpeta de reparto.
#
# Uso:
#   .\herramientas\crear_apk_distribuible.ps1
#
# La contrasena del almacen de claves no esta en el repositorio. Se toma de la
# variable de entorno NUTRICONTROL_STORE_PASSWORD o se pide por pantalla.

[CmdletBinding()]
param(
    [string]$Destino
)

$ErrorActionPreference = "Stop"
# herramientas/ -> raiz del proyecto Gradle
$raiz = Split-Path $PSScriptRoot -Parent
if (-not $Destino) {
    # Por defecto, la carpeta de reparto que hay junto al proyecto.
    $Destino = Join-Path (Split-Path $raiz -Parent) "APKs"
}
Set-Location $raiz

$almacen = Join-Path $raiz "keystore\nutricontrol-release.jks"
if (-not (Test-Path $almacen)) {
    Write-Error "No se encuentra el almacen de claves: $almacen"
}

if (-not $env:NUTRICONTROL_STORE_PASSWORD) {
    $seguro = Read-Host "Contrasena del almacen de claves" -AsSecureString
    $env:NUTRICONTROL_STORE_PASSWORD = [Runtime.InteropServices.Marshal]::PtrToStringAuto(
        [Runtime.InteropServices.Marshal]::SecureStringToBSTR($seguro)
    )
}
# Se usa la misma para la clave salvo que se indique otra.
if (-not $env:NUTRICONTROL_KEY_PASSWORD) {
    $env:NUTRICONTROL_KEY_PASSWORD = $env:NUTRICONTROL_STORE_PASSWORD
}

Write-Host "Compilando la version de release..." -ForegroundColor Cyan
& .\gradlew.bat :app:assembleRelease --console=plain
if ($LASTEXITCODE -ne 0) {
    Write-Error "La compilacion ha fallado."
}

$origen = Join-Path $raiz "app\build\outputs\apk\release"
$apks = Get-ChildItem "$origen\*.apk"
if (-not $apks) {
    Write-Error "No se ha generado ningun APK en $origen"
}

New-Item -ItemType Directory -Force -Path $Destino | Out-Null
foreach ($apk in $apks) {
    Copy-Item $apk.FullName -Destination $Destino -Force
    $mb = [math]::Round($apk.Length / 1MB, 1)
    Write-Host ("  {0}  ({1} MB)" -f $apk.Name, $mb) -ForegroundColor Green
}

# Se deja constancia de las huellas junto a los APK, para poder comprobarlos.
$lineas = Get-ChildItem "$Destino\*.apk" | ForEach-Object {
    $h = (Get-FileHash $_.FullName -Algorithm SHA256).Hash.ToLower()
    "$h  $($_.Name)"
}
$lineas | Set-Content -Path (Join-Path $Destino "SHA256SUMS.txt") -Encoding UTF8

Write-Host ""
Write-Host "APK listos en $Destino" -ForegroundColor Cyan
$lineas | ForEach-Object { Write-Host "  $_" }
