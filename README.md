<p align="center"><img src="config/banner_hd.png" width="640" alt="superTV"></p>

# superTV

Centro multimedia para Android TV, pensado para la **H96 MAX RK3528 (4 GB)**: televisión en castellano, plataformas gratuitas, radio, videoclips y tu disco duro, todo en un mismo sitio y manejable solo con el mando.

## Descarga

**https://github.com/supertxull/superTV/releases/latest/download/SuperTV.apk**

Este enlace siempre apunta a la última versión.

### Instalarla en la H96 MAX
1. En la TV Box, instala **Downloader** (de AFTVnews) desde la tienda.
2. Abre Downloader, escribe la dirección de arriba y pulsa *Go*.
3. Si te lo pide, permite a Downloader instalar aplicaciones desconocidas y pulsa *Instalar*.
4. superTV aparecerá en el menú de aplicaciones con su banner.

A partir de ahí, la propia app avisa cuando hay versión nueva: en **Ajustes → Instalar versión…** se actualiza sola, sin perder favoritos (todas las versiones van firmadas con la misma clave).

## Qué incluye

| Sección | Qué hay |
|---|---|
| **Inicio** | Portada con la información del canal enfocado, *Seguir viendo*, favoritos, TDT, noticias, música, radio, lo último de tu disco, cine, series, deportes, infantil y documentales. |
| **TV en directo** | Guía de tres columnas (categorías · canales · vista previa con programa actual y siguiente). Al detenerte en un canal empieza la vista previa; OK abre la pantalla completa. |
| **Plataformas** | Pluto TV, Samsung TV Plus, Plex, Rakuten TV, TDT y Mundo hispano como tarjetas, más todas tus apps instaladas (Plex, Pluto, RTVE Play, YouTube…) con atajo directo. |
| **Música** | Canales de videoclips en directo, radio por estilos (pop, rock, años 80…), radios musicales y tus álbumes. |
| **Radio** | Todas las emisoras de TDTChannels por categorías, favoritas, recientes y el directorio mundial de Radio Browser. Sigue sonando mientras navegas, con el título de la canción si la emisora lo envía. |
| **Mi disco** | Conecta el disco por USB y se ordena solo: películas (con carátula), series por temporadas, música por álbumes, fotos por carpetas. Recuerda por dónde ibas. |
| **Buscar** | Busca a la vez en canales, emisoras, películas, series y música. |
| **Ajustes** | Activar o desactivar fuentes, añadir tus propias listas M3U, comprobar qué canales funcionan, arrancar en el último canal, usar superTV como pantalla de inicio y actualizar. |

## Mando a distancia

| Dónde | Tecla | Acción |
|---|---|---|
| Cualquier tarjeta | OK | Abrir |
| Cualquier tarjeta | Mantener OK o MENÚ | Favorito |
| TV a pantalla completa | ↑ ↓ / CH+ CH− | Cambiar de canal |
| TV a pantalla completa | ← u OK (dos veces) | Lista de canales sin salir del vídeo |
| TV a pantalla completa | Números | Ir al canal directamente |
| TV a pantalla completa | → | Información del programa |
| Películas y series | OK | Pausa |
| Películas y series | ← → | −10 s / +10 s (manteniendo, 30 s) |
| Películas y series | ↓ | Audio y subtítulos |
| Fotos | ← → / OK | Pasar / presentación |
| General | ATRÁS | Volver (dos veces en Inicio para salir) |

## Para que tu disco se vea bonito
- **Películas:** `Películas/Matrix (1999)/Matrix (1999).mkv` y, si quieres carátula, un `poster.jpg` en la misma carpeta (o `Matrix (1999)-poster.jpg`).
- **Series:** `Series/Friends/Temporada 1/Friends S01E01.mkv` (también vale `1x01`). Un `poster.jpg` en la carpeta de la serie le pone carátula.
- **Música:** las etiquetas de los MP3/FLAC (artista, álbum, pista) y la carátula incrustada.

Si no hay carátula, superTV usa un fotograma del propio vídeo.

## Ideas tomadas de otros usuarios
- **TiviMate:** guía en columnas, vista previa al pasar por un canal, zapping con ↑↓ y números, favoritos con pulsación larga.
- **TDTChannels (Marc Vila / LaQuay):** la lista legal de referencia de TDT y radios de España, con guía de programación.
- **Comunidad de Channels DVR y app-m3u-generator:** listas de Pluto TV, Samsung TV Plus y Plex para España.
- **RakutenTV_HL (HelmerLuzo):** canales gratuitos de Rakuten TV España con guía.
- **Free-TV / iptv-org:** «calidad antes que cantidad». Los canales repetidos se fusionan en uno con fuentes de reserva y los caídos se ocultan solos.
- **Kodi / Plex local:** biblioteca por carpetas con `poster.jpg`, detección `S01E01` y «seguir viendo».
- **Projectivy / Google TV:** portada con la información del elemento enfocado y opción de usarla como pantalla de inicio.

## Tus propias listas (privadas)
En **Ajustes** puedes:
- **Importar archivo:** un `.txt` con una dirección por línea o directamente un archivo `.m3u`, por ejemplo desde un pendrive.
- **Exportar archivo:** guarda tus listas en `superTV-listas.txt` para tener copia o pasarlas a otra TV Box.
- **Editar desde el móvil:** la tele muestra una dirección y un código; ábrela en el navegador del móvil (misma wifi) y pega tus listas con su teclado. Se apaga sola a los 15 minutos.

Tus listas se guardan solo en la TV Box o en tus archivos, nunca en este repositorio.

## Cambiar las fuentes sin reinstalar
La app descarga `config/sources.json` de este repositorio cada vez que arranca. Si una lista deja de funcionar, basta con editar ese archivo en GitHub y la próxima vez que se abra superTV usará la nueva.

## Aviso
superTV no aloja ningún canal: solo reúne emisiones que sus propietarios ofrecen gratis en internet. Algunos canales pueden dejar de funcionar o estar limitados a España en cualquier momento.

## Compilación
Cada `push` a `main` compila automáticamente en GitHub Actions y publica la release `build-N` con `SuperTV.apk`.
