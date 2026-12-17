# PressIA - lector RSS moderno para Android, sucesor de Press

Lector RSS/Atom 100 % Jetpack Compose, primero sin conexión: Feedly, Inoreader,
FreshRSS, Miniflux, NewsBlur o canales locales, con carpetas, leído/no leído, favoritos, artículo
completo e imágenes conservados en el dispositivo.

[Français](README.md) · [English](README.en.md) · **Español** · [Deutsch](README.de.md) · [Italiano](README.it.md) · [Português](README.pt.md)

## Qué hace la aplicación

- **Cuentas**: Feedly e Inoreader mediante su página oficial integrada (token o
  cookie de sesión recogidos automáticamente), FreshRSS mediante la dirección del
  servidor con usuario y contraseña, Miniflux mediante la dirección del servidor
  con usuario y contraseña (o una clave de API), NewsBlur con usuario y
  contraseña, y canales RSS/Atom introducidos a mano, sin cuenta. Varias cuentas
  conviven sin confundirse.
- **Carpetas**: fusionadas (mismo nombre en todas las cuentas) o separadas (una
  carpeta por cuenta). Crear, renombrar o eliminar una carpeta se envía a la cuenta
  que la posee; la aplicación la crea allí con el primer canal que se coloque
  dentro, y muestra la cuenta bajo cada carpeta al mover. «Subir» y «Bajar»
  reordenan la pantalla, carpeta fusionada incluida, y el orden se envía a Feedly
  (Inoreader no tiene orden de carpetas).
- **Canales**: un icono «+» (Inicio, menú de una carpeta, Cuentas) añade un canal
  local o en la cuenta elegida: la suscripción se envía a la cuenta antes de
  escribirse en el dispositivo, y un rechazo no deja nada. «Cancelar suscripción»
  también lo retira de la cuenta, borra sus artículos e imágenes, y se anuncia en
  el aviso inferior, paso a paso. La URL de un vídeo o Short de YouTube añade el
  feed de su canal, y la de un tuit el de su cuenta de X.
- **Lectura**: cuatro vistas (lista, tarjeta, revista, compacta - el título de la
  compacta puede ocupar tres líneas), cuatro tamaños de fuente, tema
  claro/oscuro/AMOLED y apariencia automática según la luz ambiental. La barra de
  estado toma el color de fondo o permanece negra (negra por defecto cuando el
  teléfono tiene botones de navegación). Un artículo abierto se conserva sin
  conexión (extracto del canal, imágenes).
- **Selección**: el texto de un artículo se selecciona (pulsación larga) y el menú
  ofrece «Buscar en la aplicación» (biblioteca local, en el canal del artículo),
  «Buscar en Internet» o «Traducir».
- **Artículo completo**: extracción Readability propia (Jsoup) con doble toque,
  conservada en la base y preservada por las resincronizaciones.
- **Vídeos**: YouTube se reproduce dentro del artículo (reproductor integrado,
  pantalla completa de la aplicación, título bajo el reproductor); un feed de canal
  de YouTube muestra su vídeo al principio del artículo y su descripción en
  párrafos (enlaces y hashtags clicables); un archivo de vídeo de un canal se
  reproduce en la página.
- **Escuchar un artículo**: el botón de auriculares lee en voz alta el título y el
  texto; reproducir y pausar, artículo anterior y siguiente se controlan desde el
  panel de notificaciones y la pantalla de bloqueo (tarjeta multimedia del
  sistema), y al tocar la notificación se reabre el artículo leído. Sin servicio en
  primer plano: la lectura se detiene si Android cierra la aplicación.
- **Reglas**: una búsqueda guardada aplica automáticamente sus acciones (marcar
  leído, favorito, resaltar) tras cada sincronización; anuncia los artículos nuevos
  con un aviso en la aplicación o una notificación del sistema que abre su búsqueda
  al tocarla (Android 13+ pide el permiso).
- **Búsqueda local** (título, autor o texto), **duplicados** (título normalizado,
  agrupados, «todo excepto el más reciente»), **estadísticas de lectura**
  (aperturas, tiempo por canal, actividad por día, marcados como leídos sin abrir
  - solo cuenta el tiempo con la aplicación en primer plano).
- **Sin conexión**: cola de salida de leídos/estrellas enviada al volver la red,
  imágenes y miniaturas descargadas bajo un límite, ajustes «Solo Wi-Fi», cuota
  por canal y duración del historial.
- **Sincronización en segundo plano** (opción, desactivada por defecto): una pasada
  cada X horas (1 a 24), con la aplicación cerrada - los mismos artículos, imágenes
  y «Read later» que el botón, sin mostrar nada salvo si «Avisarme de artículos
  nuevos» está activado: una notificación del sistema anuncia entonces los artículos
  nuevos recibidos (Android 13+ pide el permiso). Android decide el momento exacto;
  «Solo Wi-Fi» se convierte en una restricción y la pasada espera a la red.
- **Copia de seguridad**: exportación/importación JSON por secciones (ajustes,
  estadísticas, cuentas, favoritos y leídos, tokens solo si se piden), importación
  limitada a 20 MB, OPML para canales locales (charset del archivo respetado), y
  copia automática silenciosa para la copia de Google del teléfono. Los tokens de
  las cuentas se cifran en el dispositivo con el Keystore de Android: una copia
  restaurada en otro dispositivo no puede descifrarlos y hay que reconectar las
  cuentas.
- **Widgets de pantalla**: widget grande desplazable con los últimos artículos no
  leídos (todo, una regla, un feed o carpeta, o desde hace 1/3/6/12/24 h) y
  pequeño contador de no leídos; apariencia ajustable (opacidad, colores,
  tamaños, redondeo de 0 a 60 dp, títulos en 1 a 3 líneas), título libre,
  actualización mediante una sincronización real en segundo plano; sus
  configuraciones viajan en la sección Opciones de la copia de seguridad.

## Estructura

- `data/local`: Room (`categories`, `subscriptions`, `articles`, `sync_queue`,
  `reading_events`, `extract_events`) + DataStore `Prefs`.
- `data/remote`: contrato `FeedProvider` y sus implementaciones (`FeedlyProvider`,
  `InoreaderProvider` - FreshRSS hereda de él -, `MinifluxProvider`,
  `NewsBlurProvider`, `LocalProvider`), servicios Retrofit (`CloudApis.kt`),
  analizador RSS/Atom (`LocalRssFetcher.kt`), OAuth (`OAuth.kt`).
- `data`: `PressRepository` (sincronización descendente y ascendente, cola de
  salida, retención, aplicación de reglas), cuentas (`AccountService.kt`,
  `Accounts.kt`), «Read later» (`ReadLaterService.kt`), carpetas
  (`FolderService.kt`), búsqueda (`SearchService.kt`), estadísticas
  (`StatsService.kt`), caché y `VACUUM` (`DbMaintenance.kt`), favicons
  (`FaviconService.kt`), pasada de imágenes (`ImagePass.kt`), reglas puras de
  sincronización (`PressPlanning.kt`, `PressText.kt`) y de base (`Database.kt`),
  copia de seguridad (`Backup.kt`, `AutoBackup.kt`, `Opml.kt`), lecturas limitadas
  (`Bytes.kt`).
- `data/sync`: pasada de fondo periódica (`BackgroundSync.kt`, WorkManager).
- `data/readability`: extracción del cuerpo del artículo (Jsoup).
- `di/Locator.kt`: instanciación compartida del repositorio.
- `widget`: los dos widgets de pantalla (`RemoteViews`, configuración Compose,
  actualización WorkManager), y `data/WidgetConfig.kt` para su configuración.
- `ui`: Compose Material3 alrededor de `PressVM` (lista, artículo, suscripciones,
  búsqueda, duplicados, favoritos, estadísticas, ajustes, cuentas, diario).
- `AppLanguage.kt`: elección manual de idioma (sistema, francés, inglés, español,
  alemán; Android 13+ usa `LocaleManager`, las versiones anteriores un espejo de
  preferencias aplicado por `attachBaseContext`).

Sin vistas XML para los artículos: las cuatro presentaciones son ramas del mismo
composable (`ArticleRow`); solo los widgets de pantalla usan plantillas XML
(`res/layout/widget_*.xml`).

## Cuentas

**Feedly**: «Iniciar sesión con Feedly» abre la página oficial en una WebView; el
token de sesión se recoge y se verifica, sin credenciales de aplicación que crear.

**Inoreader**: mismo principio (página del sitio, cookie `al`), o inicio de sesión
OAuth si declaras tu propia aplicación (`pressia://oauth/inoreader`). La API exige
también la «autenticación de aplicación» (`AppId`/`AppKey`), proporcionada por
defecto con las de la extensión oficial y sustituible en Cuentas.

**FreshRSS**: dirección del servidor (API Google Reader activa), usuario y
contraseña. Un servidor en HTTP simple se introduce con `http://`.

**Miniflux**: dirección del servidor (API nativa activa), usuario y contraseña — se
crea una clave de API en la cuenta y solo se conserva esa —, o una clave de API
pegada en el campo de la contraseña con el usuario vacío. Un servidor en HTTP simple
se introduce con `http://`.

**NewsBlur**: usuario y contraseña; solo se conserva la cookie de sesión devuelta
por el servicio.

**Límites de estos dos servicios**: en Miniflux, un canal permanece siempre en una
carpeta («Canales sin carpeta» se rechaza; eliminar una carpeta mueve primero sus
canales a otra carpeta, y se rechaza si es la última); en NewsBlur, las subcarpetas
se muestran en el primer nivel y se rechaza eliminar una carpeta que las contenga.
Un mismo canal seguido por varias cuentas ocupa una sola fila.

## Idioma

Ajustes → Idioma ofrece Sistema, Français, English, Español, Deutsch, Italiano y
Português. En Android 13+ la elección también está disponible en los ajustes del
sistema para la aplicación; en versiones anteriores la guarda la aplicación. Las
cadenas de la interfaz viven en `values/` (referencia francesa), `values-en`,
`values-es`, `values-de`, `values-it` y `values-pt`; una clave que falte la
rechaza `TranslationsTest`.

## Compilación

```powershell
./gradlew :app:assembleDebug          # APK debug
./gradlew :app:testDebugUnitTest      # pruebas unitarias (JVM)
./gradlew :app:connectedDebugAndroidTest   # pruebas instrumentadas (emulador dedicado)
```

Las pruebas instrumentadas **vacían la base y las preferencias de la aplicación**:
ejecutarlas en un emulador dedicado, nunca en el que contiene tus cuentas (ver
`AGENTS.md`).

Min SDK 26, target/compile 37 (Android 17), AGP 9.5 / Gradle 9.9. Kotlin 2.2.10
proporcionado por AGP, elevado a 2.4.20 por los plugins Compose y serialización.
Compose 1.12.1 (BOM 2026.09.00), Material3 1.4, Room 2.8.5, DataStore 1.3, Coil
2.7 (SVG incluido), WorkManager 2.12, Retrofit 3.0 / OkHttp 5.5 /
kotlinx-serialization 1.13, Jsoup 1.24.

## Versión y diario

El número de versión avanza con cada cambio entregado. Tocar el número de versión
(parte inferior del menú lateral o pantalla Acerca de) abre el diario de cambios,
que enumera cada cambio con su fecha, hora y detalle.

## Licencia

Copyright © 2026 Jean-Cyril Poiraud.

PressIA se distribuye bajo la **GNU Affero General Public License v3.0, y nada
más** - `AGPL-3.0-only`, no «o cualquier versión posterior» (ver `LICENSE`): uso,
modificación y redistribución libres, siempre que se conserven los avisos de
copyright y se ponga a disposición el código fuente correspondiente - incluso
cuando el software se ofrece como servicio de red.

Un **uso comercial sin las obligaciones de la AGPL** (integración en un producto
cerrado, servicio en línea sin publicar las fuentes) requiere una **licencia
comercial**, concedida previa solicitud: ver `LICENSING.md`.
