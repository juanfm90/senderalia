# Senderalia

Graba tus rutas con el GPS del móvil y revívelas en 3D sobre foto aérea real. Para senderismo, caminar, correr, bici y coche.

Es una app web, `index.html`, y también una app Android que graba con el móvil bloqueado. No hay que instalar nada y funciona sin registro. Si creas una cuenta, tus actividades se guardan también en la nube.

## Qué hace

- **Eliges cómo te mueves** y el icono se guarda con la actividad. En bici y coche mide en km/h; a pie, en min/km.
- **Graba** la actividad y la dibuja en vivo sobre un mapa pensado para el monte, el mapa de relieve o la foto aérea.
- **El mapa propio** destaca sendas, pistas, curvas de nivel, picos, fuentes, refugios y miradores.
- **Guarda mapas** para usarlos sin conexión, en 2D y en 3D (solo en la app Android).
- **Te sitúa en el mapa** al abrirla y, mientras grabas, te sigue con tu avance hacia arriba o con el norte arriba.
- **Muestra los datos:** distancia, tiempo, ritmo, velocidad, altitud, pendiente y subida acumulada.
- **Enseña la ruta en 3D**, con la línea coloreada según la pendiente y los nombres de pueblos, picos y ríos.
- **Repite la actividad** con el mapa en grande y el perfil de altitud debajo, volando detrás de ti o con el norte arriba, y con botones para acercar y alejar.
- **Exporta** en GPX (para Strava, Garmin o Wikiloc), como imagen y como vídeo del recorrido en 3D, sin botones. En la app Android, el vídeo va a la galería.
- **Amplía las gráficas** a pantalla completa, también al girar el móvil, y pellizca para ver un tramo.
- **Bici estática:** sesión libre, por tiempo o por intervalos, con avisos en cada cambio. Guarda la distancia que escribas y muestra tu pulso.
- **Calorías estimadas** con tu peso: por ritmo y desnivel a pie, y por el pulso en bici si lo hay.
- **Zonas de pulso** configurables, con el tiempo que pasas en cada una en la bici estática.
- **Añade el pulso de tu reloj** a cada actividad, a través de Health Connect (solo en la app, con Android 14 o posterior).
- **Objetivo semanal:** eliges cuántas actividades quieres hacer y un anillo te dice cuántas llevas. Cuenta la bici estática; el coche, no.
- **Progreso** por semana, mes o año, con una montaña por actividad, un calendario y el historial.
- **Avisa por voz** del ritmo en cada kilómetro, o de la media cada 5 km en bici. Se apaga en **Perfil**.
- **Recupera** la grabación si la página se cierra a medias.
- **Sincroniza** las actividades entre dispositivos, si creas una cuenta.
- **Hace copias de seguridad** en un archivo, con o sin cuenta.

Incluye dos simulaciones para probarla sin salir de casa: de Guadalajara a la Peña Hueva y la subida a Peñalara desde Cotos.

## App Android

Descarga el instalador desde [la última versión](https://github.com/juanfm90/senderalia/releases/latest) y ábrelo en el móvil. Necesita Android 8 o posterior.

La app lleva dentro la misma web y le añade un servicio en Kotlin que graba el GPS con la pantalla apagada o con otra app abierta. Mientras graba, muestra una notificación fija con la distancia, el tiempo y el ritmo, también en la pantalla bloqueada, y un botón para pausar. Si tu móvil corta la grabación, quita la restricción de batería desde **Perfil**.

GitHub Actions compila un instalador nuevo cada vez que cambia la app. Está en `android/`.

### Ruta del reloj, desde Garmin Connect

El GPS del reloj suele ser más preciso que el del móvil en el bolsillo. Si conectas Garmin en **Perfil**, la app busca cada actividad en Garmin Connect y usa la ruta y el pulso que grabó el reloj. Donde el reloj no tenga datos, sigue la ruta del móvil. Si Garmin falla o no tiene la actividad, no cambia nada, y en el resumen puedes volver a la del móvil.

Usa la [API personal de Garmin](https://developer.garmin.com/gc-developer-program/personal/personal-api/): cada persona crea su propia clave, que solo permite leer sus datos y caduca como mucho en un año.

### Pulso del reloj

La app lee el pulso que tu reloj deja en Health Connect. Con un Garmin, activa Health Connect en Garmin Connect, graba la ruta con Senderalia y lleva el reloj puesto grabando también. Después de sincronizarlo, abre la actividad y toca **Añadir** la primera vez. Android solo deja leer datos desde 30 días antes de dar el permiso.

### Mapas sin conexión

Toca **Guardar mapa** después de abrir el mapa desde Inicio, para guardar la zona que ves, o al abrir una actividad, para guardar la ruta y sus alrededores. Se descargan el mapa y las altitudes; la foto aérea, no. Los mapas guardados están en **Perfil > Mapas sin conexión**, donde puedes borrarlos. Se quedan en el móvil y no se copian a la nube.

### El código

- `MainActivity.kt` muestra la web y le presta las funciones del móvil.
- `Live.kt` lleva la cuenta de distancia y tiempo para la notificación y la voz.
- `Voice.kt` lee los avisos con la voz del móvil.
- `Pulse.kt` lee el pulso de Health Connect.
- `Garmin.kt` descarga de Garmin Connect el archivo que grabó el reloj.
- `RecorderService.kt` graba el GPS en segundo plano.
- `Track.kt` guarda los puntos en un archivo hasta que la web los recoge.

La llave de firma del repositorio, `pruebas.keystore`, es pública y solo sirve para probar. Antes de repartir la app hay que cambiarla por una privada.

## Cómo usar la web

El navegador solo da acceso al GPS en direcciones **https**. Lo más sencillo es GitHub Pages:

1. En el repositorio, entra en **Settings > Pages**.
2. En **Source**, elige **Deploy from a branch**, y después la rama `main` y la carpeta `/ (root)`.
3. Guarda y espera un par de minutos. La dirección aparece en esa misma página.
4. Ábrela en el móvil, toca **Grabar** y acepta el permiso de ubicación.

### Gestos en 3D

| Gesto | Qué hace |
| --- | --- |
| Un dedo | Mueve el mapa |
| Pellizcar | Acerca o aleja |
| Girar dos dedos | Rota la vista |
| Subir o bajar dos dedos | Inclina la cámara |
| Doble toque | Acerca |

## Limitaciones

- En **Relieve**, los nombres giran con el mapa, porque es una imagen. En el mapa propio se ven siempre derechos.
- **En la web, la pantalla tiene que estar encendida y la página a la vista.** Si bloqueas el móvil o cambias de app, deja de grabar. Es un límite de los navegadores; la app Android no lo tiene.
- Sin cuenta, las actividades se borran si limpias los datos del navegador. Descarga una copia de vez en cuando.
- Las simulaciones no se suben a la nube, ni tampoco las actividades que pasen de 1 MB comprimidos.
- Sin cobertura solo se ven los mapas que hayas guardado en la app. En la web no se ve ninguno, pero la ruta se sigue grabando si la página ya estaba abierta.
- El mapa propio depende de los datos de OpenStreetMap: puede faltar algún camino o refugio, y las curvas de nivel son aproximadas.
- La foto aérea solo cubre España. Fuera se usa el mapa topográfico.
- Las altitudes salen de un modelo del terreno y son aproximadas. No uses la app como única referencia para orientarte en la montaña.
- Las rutas de las simulaciones son ejemplos. No se ha comprobado el estado de los caminos.

## Privacidad

- **Sin cuenta,** las actividades se guardan solo en tu navegador.
- **Con cuenta,** tu correo y tus actividades se guardan en Firebase, un servicio de Google. Las reglas impiden que otros usuarios los lean. Quien administra el proyecto de Firebase sí puede verlos.
- **Tu peso, edad, sexo y zonas de pulso** se guardan solo en el móvil. No van a la nube ni a la copia de seguridad.
- **Tu clave de Garmin** se guarda cifrada en el móvil. No va a la nube ni a la copia de seguridad, y solo se envía a Garmin.
- **Si usas cuenta,** la nube guarda la ruta que se ve, la del reloj o la del móvil. La otra se queda en el móvil.
- **El pulso** se guarda solo en el móvil. No se sube a la nube, pero sí va dentro de la copia de seguridad que descargues.
- Puedes borrar la cuenta y sus datos en la nube desde la propia app.
- Al cargar los mapas, sus servidores ven tu dirección IP y la zona que consultas, como en cualquier web con mapa.
- La app no usa analítica ni publicidad.

## Nube con Firebase

Si copias este proyecto, usa tu propio Firebase: activa el acceso con correo y contraseña, crea una base de datos Firestore y cambia el bloque `FIREBASE` de `index.html`. Esos datos identifican el proyecto y pueden ser públicos. Lo que protege las actividades son estas reglas de Firestore:

```
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    match /usuarios/{uid}/{doc=**} {
      allow read, write: if request.auth != null
        && request.auth.uid == uid;
    }
  }
}
```

## Ajustes

Al principio del código de `index.html` hay un bloque llamado «Ajustes que puedes tocar», con la precisión mínima del GPS, el filtro de desnivel y los colores de la pendiente.

## Créditos

En los mapas, las fuentes se pliegan en el botón «i» a los 5 segundos. No lo quites: las licencias piden que se puedan consultar.

**Mapas y datos**

- Mapa propio y nombres: [OpenFreeMap](https://openfreemap.org) © [OpenMapTiles](https://openmaptiles.org), con datos de © colaboradores de [OpenStreetMap](https://www.openstreetmap.org/copyright), ODbL
- Refugios libres (`lib/mapa/refugios.json`) y rutas de ejemplo: © colaboradores de OpenStreetMap, ODbL
- Mapa de relieve: © [OpenTopoMap](https://opentopomap.org), CC-BY-SA
- Foto aérea: PNOA CC BY 4.0 [scne.es](https://www.scne.es)
- Altitudes: Terrain Tiles, de Mapzen y Tilezen ([fuentes y atribución](https://github.com/tilezen/joerd/blob/master/docs/attribution.md))

OpenFreeMap admite descargas de hasta 3.000 teselas y 50 MB cada una, con 4 peticiones a la vez. La app respeta esos límites. Los servidores de OpenTopoMap están pensados para un uso moderado: si la app llega a tener muchos usuarios, habrá que cambiar de proveedor.

**Software**

Las librerías están en `lib/`, con sus licencias.

- [MapLibre GL JS](https://maplibre.org), BSD de 3 cláusulas
- [maplibre-contour](https://github.com/onthegomap/maplibre-contour), BSD de 3 cláusulas
- [mp4-muxer](https://github.com/Vanilagy/mp4-muxer), MIT
- Iconos de actividad: [Tabler Icons](https://tabler.io/icons), MIT
- [Firebase JavaScript SDK](https://github.com/firebase/firebase-js-sdk), Apache 2.0
- Tipografías Lexend y Noto Sans, SIL Open Font License
