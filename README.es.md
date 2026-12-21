# PressIA - lector RSS moderno para Android, sucesor de Press

Lector RSS/Atom sin conexión: Feedly, Inoreader,
FreshRSS, Miniflux, NewsBlur o canales locales, con carpetas, leído/no leído, favoritos, artículo
completo e imágenes conservados en el dispositivo.

[Français](README.md) · [English](README.en.md) · **Español** · [Deutsch](README.de.md) · [Italiano](README.it.md) · [Português](README.pt.md)

## Qué hace la aplicación

- **Cuentas**: Feedly, Inoreader, FreshRSS, Miniflux, NewsBlur y canales RSS/Atom locales; varias cuentas a la vez.
- **Carpetas y canales**: crear, renombrar, mover o eliminar carpetas y suscripciones; una URL de vídeo de YouTube o de tuit sigue a su canal o cuenta.
- **Lectura**: cuatro vistas, tamaños de texto ajustables, temas claro, oscuro, AMOLED o automático; leído/no leído, favoritos y «Read later» siguen las cuentas; textos e imágenes guardados sin conexión.
- **Artículo completo**: página completa extraída a petición, conservada y mantenida en las sincronizaciones.
- **Selección y búsqueda**: seleccionar texto para buscar en la aplicación, en Internet o traducirlo; búsqueda local, duplicados y estadísticas de lectura.
- **Vídeos**: reproductor de YouTube integrado con pantalla completa, vídeo al inicio de los artículos de canales de YouTube y archivos de vídeo de los canales.
- **Escucha**: lectura en voz alta, controles desde el panel de notificaciones y la pantalla bloqueada.
- **Reglas**: marcan leído, favorito o resaltado automáticamente desde una búsqueda guardada y avisan de artículos nuevos.
- **Comodidad de lista**: marcar leído al desplazar, botón «bajar» hasta el último no leído, gestos y acciones rápidas configurables.
- **Sincronización en segundo plano**: opcional, con el intervalo elegido y notificación de artículos nuevos.
- **Copia de seguridad**: exportación/importación por secciones, OPML para canales locales y copia automática en la copia de Google.
- **Widgets**: últimos artículos no leídos y contador de no leídos, con aspecto y título ajustables.

### En detalle

En el uso diario: las carpetas pueden fusionarse entre cuentas o separarse, y su orden se envía a Feedly; añadir o quitar un canal también se aplica a la cuenta elegida, y la URL de un vídeo de YouTube o de un tuit añade el feed de su canal o de su cuenta.

Un artículo abierto conserva su extracto e imágenes sin conexión; al seleccionar texto se ofrece «Buscar en la aplicación», «Buscar en Internet» o «Traducir», y el doble toque extrae el artículo completo, conservado y preservado por las resincronizaciones.

Los vídeos de YouTube se reproducen dentro del artículo con pantalla completa y título; la lectura en voz alta se controla desde el panel de notificaciones y la pantalla de bloqueo (sin servicio en primer plano).

Las reglas aplican marcado leído, favorito o resaltado y anuncian los artículos nuevos con un aviso o una notificación.

La búsqueda abarca título, autor o texto, con duplicados y estadísticas de lectura (tiempo contado solo en primer plano).

Sin conexión, la cola de leídos y estrellas se envía al volver la red; la sincronización en segundo plano opcional (1 a 24 h, solo Wi-Fi) puede avisar de artículos nuevos.

La copia de seguridad exporta/importa por secciones en JSON (20 MB máximo, tokens opcionales), OPML para canales locales, con copia automática para la copia de Google; los tokens de las cuentas se cifran con el Keystore de Android y hay que reconectar las cuentas en otro dispositivo.

Los widgets muestran los últimos no leídos (todo, una regla, un canal o carpeta, o desde hace 1/3/6/12/24 h) o un contador de no leídos, con aspecto y título ajustables y actualización mediante una sincronización real en segundo plano.

## Estructura

- `data/local`: Room (`categories`, `subscriptions`, `articles`, `sync_queue`,
  `reading_events`, `extract_events`) + DataStore `Prefs`.
- `data/remote`: contrato `FeedProvider` y sus implementaciones (`FeedlyProvider`,
  `InoreaderProvider` - FreshRSS hereda de él -, `MinifluxProvider`,
  `NewsBlurProvider`, `LocalProvider`), servicios Retrofit (`CloudApis.kt`),
  analizador RSS/Atom (`LocalRssFetcher.kt`).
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
