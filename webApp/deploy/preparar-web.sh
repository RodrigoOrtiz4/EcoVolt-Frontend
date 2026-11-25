#!/usr/bin/env sh
# Genera la versión web de EcoVolt y la copia a webApp/deploy/sitio para publicarla con nginx/Docker.
# Uso (Linux/macOS, desde la carpeta del proyecto que tiene settings.gradle.kts):
#     sh webApp/deploy/preparar-web.sh
set -e
cd "$(dirname "$0")/../.."
./gradlew :webApp:wasmJsBrowserDistribution
rm -rf webApp/deploy/sitio
cp -R webApp/build/dist/wasmJs/productionExecutable webApp/deploy/sitio
echo "Listo: el sitio está en webApp/deploy/sitio"
