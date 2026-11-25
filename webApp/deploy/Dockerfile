# Imagen de la versión web de EcoVolt con nginx.
# Antes de construirla hay que generar el sitio (ver preparar-web.ps1 o preparar-web.sh), que deja
# los archivos en webApp/deploy/sitio/. Luego, desde esta carpeta (webApp/deploy):
#     docker build -t ecovolt-web .
#     docker run -p 8080:8080 ecovolt-web        → http://localhost:8080
# En Render (Web Service con Docker) el puerto llega en la variable PORT y nginx lo usa solo.
FROM nginx:1.27-alpine

# Puerto por defecto; Render y otros servicios lo cambian con la variable PORT
ENV PORT=8080

# mime.types con application/wasm y la configuración del sitio
COPY nginx/mime.types /etc/nginx/mime.types
RUN rm -f /etc/nginx/conf.d/default.conf
COPY nginx/ecovolt.conf.template /etc/nginx/templates/ecovolt.conf.template

# El sitio ya compilado (index.html, ecovolt.js, *.wasm, composeResources/...)
COPY sitio/ /usr/share/nginx/html/

EXPOSE 8080
