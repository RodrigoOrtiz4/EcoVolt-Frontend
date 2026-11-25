# Genera la versión web de EcoVolt y la copia a webApp/deploy/sitio para publicarla con nginx/Docker.
# Uso (PowerShell, desde la carpeta del proyecto que tiene settings.gradle.kts):
#     .\webApp\deploy\preparar-web.ps1
$ErrorActionPreference = "Stop"
$raiz = Resolve-Path (Join-Path $PSScriptRoot "..\..")
Set-Location $raiz

# Gradle necesita Java. Si JAVA_HOME no está definido se usa el Java que trae Android Studio.
if (-not $env:JAVA_HOME) {
    $jbr = "C:\Program Files\Android\Android Studio\jbr"
    if (Test-Path "$jbr\bin\java.exe") {
        $env:JAVA_HOME = $jbr
    } else {
        Write-Error "No encontré Java. Define JAVA_HOME (Android Studio → Settings → Build Tools → Gradle → Gradle JDK muestra la ruta)."
    }
}

.\gradlew.bat :webApp:wasmJsBrowserDistribution
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

$origen = Join-Path $raiz "webApp\build\dist\wasmJs\productionExecutable"
$destino = Join-Path $raiz "webApp\deploy\sitio"
if (Test-Path $destino) { Remove-Item $destino -Recurse -Force }
Copy-Item $origen $destino -Recurse
Write-Host "Listo: el sitio está en $destino"
