// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia.ui

/** Entrées du journal en es, chargées à la première ouverture dans cette langue. */
internal val CHANGELOG_ES: Map<String, ChangelogTranslation> = mapOf(
    "2027-01-01|22:34|Correctifs d'audit : défilement, recherche, sauvegarde et dates" to ChangelogTranslation(
    "Correcciones de auditoría: desplazamiento, búsqueda, copia y fechas",
    "Correcciones de auditoría: marcar al desplazar ya no marca sin desplazamiento un artículo recién llegado o vuelto a no leído; el filtro de no leídos de la búsqueda y de los widgets de regla vuelve a mostrar favoritos y Read later; la copia de seguridad restaura los followers de los feeds compartidos; la copia automática ya no se reescribe solo por lastRunAt de las reglas y las reglas sin acciones masivas ya no enumeran toda la base; un registro de cuentas temporalmente ilegible ya no se sobrescribe; borrar el propietario de un feed compartido conserva la cola de la cuenta que lo recibe; los enlaces e imágenes relativos de un feed local se resuelven; una entrada sin fecha recibe la fecha de su primera sincronización; el widget anterior a Android 12 ya no bloquea dos veces para su configuración y sus artículos; se eliminan cuatro cadenas sin uso."
    ),
    "2026-12-19|09:12|Correctifs d'audit : flux partagés, file et lecture" to ChangelogTranslation(
    "Correcciones de auditoría: feeds compartidos, cola y lectura",
    "- Feeds compartidos: lecturas, estrellas y «marcar todo leído» van a cada cuenta que sigue el feed (seguimiento guardado, cuenta de origen por artículo); borrar una cuenta conserva las acciones pendientes del gemelo.\n- Marcado masivo: búsqueda, duplicados y reglas ya no tocan favoritos ni «Read later»; «marcar todo leído» local sigue siendo una sola consulta; una cuenta caducada ya no se llama.\n- Sincronización: la copia automática sigue al añadir un feed, «Read later» ya no vuelve a descargar un servicio sin cambios y crear una carpeta vacía de Feedly cancela su movimiento si el retorno falla.\n- Interfaz: el reproductor de YouTube ya no expone su puente a otros sitios, el desplazamiento agrupa sus refrescos, las imágenes compartidas tienen un nombre único y el diálogo de Instapaper pide una sola sesión.\n- Pruebas: seguimiento de feeds compartidos, migración 12→13, operaciones de carpetas y pasada de imágenes.\n- Revisiones de auditoría: quitar una estrella se envía a cada cuenta del mismo servicio que sigue el feed, la reconciliación lee los feeds compartidos que sigue la cuenta, una baja parcial limpia los seguidores y la cola de la cuenta retirada, vaciar la caché espera a que termine una sincronización y la carpeta de compartir solo guarda una imagen."
    ),
    "2026-12-19|01:35|Marquer lu au défilement des listes" to ChangelogTranslation(
    "Marcar leído al desplazar las listas",
    "Un nuevo ajuste «Marcar leído al desplazar» (Listas de artículos, desactivado por defecto) marca como leído cada artículo no leído que supera un umbral situado a aproximadamente un artículo de la parte superior al desplazar una lista con el dedo, incluidos favoritos y «Read later»; la vista revista sigue la misma regla y no se dibuja nada en pantalla. Los desplazamientos con los botones arriba/abajo no marcan nada, y el estado llega a las cuentas como una lectura normal."
    ),
    "2026-12-19|00:31|Article : bouton Readability retiré, lien navigateur renforcé" to ChangelogTranslation(
    "Artículo: botón Readability retirado, enlace al navegador reforzado",
    "Se retira el botón Readability al final del artículo; el botón «Abrir en el navegador» recibe un borde más marcado y texto seminegrita."
    ),
    "2026-12-18|23:25|Accueil : marge à gauche des flux sans dossier" to ChangelogTranslation(
    "Inicio: margen izquierdo para los feeds sin carpeta",
    "En la página Inicio, los feeds sin carpeta reciben un margen izquierdo de 10 dp."
    ),
    "2026-12-18|23:18|Article : menu en haut à gauche et actions dans ⋮" to ChangelogTranslation(
    "Artículo: menú arriba a la izquierda y acciones en ⋮",
    "En un artículo abierto, el acceso al menú general pasa arriba a la izquierda, los iconos de acción configurados quedan arriba a la derecha y las demás acciones pasan a un menú ⋮."
    ),
    "2026-12-18|23:12|Réglages réorganisés en sommaire et barres compactes" to ChangelogTranslation(
    "Ajustes reorganizados en menú y deslizadores compactos",
    "La página Ajustes pasa a ser un menú de siete entradas (General, Apariencia, Listas de artículos, En un artículo, Lectura en voz alta, Sin conexión y sincronización, Almacenamiento y favicons), cada una con su valor actual resumido y su propia subpágina, y todos sus deslizadores adoptan el deslizador compacto de los widgets."
    ),
    "2026-12-18|12:11|Corrections d'audit : sessions web, sauvegarde et restauration" to ChangelogTranslation(
    "Correcciones de auditoría: sesiones web, copia de seguridad y restauración",
    "Correcciones de los 13 primeros puntos de la auditoría (la división de PressRepository, punto 14, sigue en análisis).\n\n" +
        "- Sesiones web: el perfil de WebView (cookies y localStorage de Feedly/Inoreader) queda excluido de la copia de Google; desconectar una cuenta borra las cookies del servicio (dominios incluidos) y el almacenamiento de las páginas de inicio de sesión.\n" +
        "- Cuentas: borrar y OAuth ya no fallan si el Keystore da error; el registro restante se cifra antes de cualquier escritura y la desconexión muestra un error en lugar de un falso éxito.\n" +
        "- Copia: los ajustes numéricos se validan al importar (un `max_items` a 0 ya no purga la biblioteca), la exportación con tokens se rechaza si no se puede leer un secreto cifrado y los leídos locales se restauran en una sola transacción.\n" +
        "- Copia automática: la restauración se serializa con la escritura (`ON_PAUSE`, los workers y widgets restauran antes de sincronizar).\n" +
        "- Vídeo: los pósteres de `<video>` se resuelven y limitan a http(s), y se decodifican submuestreados (sin bitmap a tamaño completo en memoria).\n" +
        "- Widgets: el botón de actualización pasa por un receptor no exportado y los errores de render se aíslan; el avance del aprovisionamiento ya no retrocede.\n" +
        "- Red y OAuth: el cookie de sesión ya no se envía en una redirección a otro servidor, el cookie de dominio de Inoreader se borra de verdad y un estado OAuth consumido no se puede repetir."
    ),
    "2026-12-18|00:30|Vidéo : lecture écran éteint, notification média complète et déverrouillage" to ChangelogTranslation(
    "Vídeo: reproducción con la pantalla apagada, notificación multimedia completa y desbloqueo",
    "Reproducción de vídeo con la pantalla apagada: un servicio en primer plano `mediaPlayback` sigue la reproducción real de los vídeos de YouTube y de las etiquetas `<video>` y mantiene la red disponible cuando la actividad se detiene (sin él Android corta DNS y descarga, y el vídeo se detenía al acabar el búfer), mientras un bloqueo parcial mantiene despierto el procesador. Su notificación es una tarjeta multimedia `MediaStyle` con `MediaSessionCompat` — visible incluso sin `POST_NOTIFICATIONS` — que muestra el título del vídeo, el canal, el póster y un botón de pausa funcional (el título y el póster del artículo para una `<video>` local). Al encender y desbloquear la pantalla, la WebView sigue visible mientras el reproductor está compuesto: YouTube ya no se pausa; salir de la aplicación con la pantalla encendida lo pausa igualmente, y el logo de YouTube abre la página de visualización fuera de la WebView."
    ),
    "2026-12-17|23:33|Bouton descendre : l'arrêt compte les favoris et Read later" to ChangelogTranslation(
    "Botón bajar: la parada incluye favoritos y Read later",
    "La flecha de bajar de las listas se detenía en el último no leído ignorando los artículos con estrella o guardados en \u201CRead later\u201D: por eso paraba antes que ellos. Siguen sin leer tras un marcado masivo, así que ahora cuentan como los demás y la parada llega hasta el último no leído real de la lista."
    ),
    "2026-12-17|23:17|Lecture vidéo écran éteint et corrections d'audit" to ChangelogTranslation(
    "Vídeo con pantalla apagada y correcciones de auditoría",
    "Vídeo con pantalla apagada: el sonido continúa con la pantalla apagada (bloqueo parcial liberado al pausar o al terminar), el reproductor se pausa al salir de la aplicación con la pantalla encendida y el logo de YouTube abre la página de reproducción fuera de la WebView; correcciones de los otros 15 puntos de la auditoría.\n\n" +
        "- Reconciliación de Feedly: un perfil inaccesible hace imposible la enumeración y ya no guarda un marcador ni una fecha de comprobación completa.\n" +
        "- Read later: un contenido vacío que contradice identificadores no vacíos ya no vacía la lista, y eliminar una cuenta olvida su huella y sus cachés de reconciliación.\n" +
        "- Estadísticas: una sola fila por apertura (actualización e inserción en una transacción, guardado único tras ON_STOP).\n" +
        "- 'Marcar todo como leído': una carpeta mixta local + nube marca los canales locales directamente y conserva una fila masiva por canal en la nube.\n" +
        "- Carpetas fusionadas: un cambio de nombre rechazado restaura el nombre antiguo en las cuentas ya renombradas.\n" +
        "- Visualización: fechas, etiquetas y orden siguen el idioma de la aplicación; 'Inicio' y 'favorito' están traducidos; los avisos de reglas se acumulan en lugar de sustituirse; una pasada de favicons rechazada ya no se recuerda durante un mes.\n" +
        "- Robustez: un fallo del Keystore rechaza escribir tokens en claro, las conexiones de Miniflux y NewsBlur leen con límite, la configuración de widgets verifica su proveedor, el lint de release vuelve a estar activo (con formatos de cadenas corregidos) y se eliminan 231 importaciones sin uso."
    ),
    "2026-12-17|14:14|Flèche « descendre » : descente rapide et arrivée complète" to ChangelogTranslation(
    "Flecha «ir abajo»: bajada rápida y llegada completa",
    "En una lista de varios cientos de artículos, la flecha hacia abajo esperaba tres segundos y cargaba páginas innecesarias antes de empezar: la comprobación de un no leído más antiguo contaba el propio artículo más antiguo ya cargado como «más antiguo». Ahora solo pide una página cuando falta de verdad, y el descenso animado tiene una duración acotada como la subida en lugar de usar `animateScrollToItem` en listas largas."
    ),
    "2026-12-17|09:14|Corrections d'audit : comptes, file montante, sauvegarde et affichage" to ChangelogTranslation(
    "Correcciones de auditoría: cuentas, cola saliente, copia de seguridad y visualización",
    "Correcciones de los 14 puntos de la auditoría.\n\n" +
        "- Los feeds y carpetas de una base antigua (propietario escrito como «feedly») se asocian a la cuenta migrada, para que la propiedad de un feed compartido y la eliminación de una cuenta los encuentren.\n" +
        "- Copia de seguridad: un archivo exportado sin tokens ya no sustituye las cuentas del dispositivo.\n" +
        "- SQLite: los identificadores se dividen en lotes de 500 en los paquetes de imágenes y los movimientos de feeds; eliminar una cuenta solo la quita del registro cuando la base está limpia.\n" +
        "- Cola saliente: la anulación desempata dos acciones del mismo milisegundo por el orden de la cola, «marcar todo como leído» no envía nada cuando no se marca ningún artículo, y la recuperación ya no relee la cola en cada página.\n" +
        "- Cuentas: los 429 se registran por cuenta (dos cuentas de Inoreader ya no se pisan), el diálogo de identificadores de Inoreader permite elegir la cuenta y los cambios rápidos de lectura/estrella se serializan.\n" +
        "- Interfaz: «Ayer» tiene en cuenta el cambio de hora, los formatos de fecha se almacenan en caché, los patrones de estilo de texto se precompilan y la introducción de un servidor Miniflux/FreshRSS comparte una única normalización de dirección."
    ),
    "2026-12-17|02:20|Ajout d'un flux depuis une vidéo ou un Short YouTube ou un tweet" to ChangelogTranslation(
    "Añadir un feed desde un vídeo o Short de YouTube o un tuit",
    "Al pegar la URL de un vídeo o Short de YouTube en el campo de añadir feed se añade el feed RSS del canal que lo publicó; al pegar la URL de un tuit se añade la línea de tiempo de su cuenta de X, normalizada en `x.com/<cuenta>`. Cuando la URL del tuit no incluye el usuario (`x.com/i/status/…`), el relé fxtwitter encuentra a su autor. La resolución se aplica sea cual sea la cuenta de PressIA elegida (Local o agregador): un agregador recibe la dirección del feed resuelto, y la elección de la cuenta sigue ofreciéndose cuando hay varias cuentas configuradas."
    ),
    "2026-12-17|01:39|Miniflux et NewsBlur : deux agrégateurs cloud de plus" to ChangelogTranslation(
    "Miniflux y NewsBlur: dos agregadores en la nube más",
    "Dos nuevos servicios se conectan en Cuentas, con carpetas, suscripciones, leído/no leído, favoritos y marcado masivo deshacible.\n\n" +
        "- Miniflux: servidor autoalojado (API REST nativa), conexión con usuario y contraseña (se crea una clave de API con descripción única y solo se conserva esa) o con una clave de API; carpetas creadas, renombradas y eliminadas en la cuenta (los canales se mueven antes a otra carpeta, ya que eliminar una carpeta también elimina sus canales; se rechaza si es la última), canales añadidos o retirados en la cuenta; un traslado a «Canales sin carpeta» se rechaza (Miniflux siempre archiva en una carpeta).\n" +
        "- NewsBlur: conexión con usuario y contraseña (solo se conserva la cookie de sesión), carpetas, canales, marcado leído/no leído y favoritos («Saved stories») sincronizados; las carpetas anidadas se muestran en el primer nivel y su eliminación se rechaza.\n" +
        "- Ambos servicios alimentan su propio conjunto de favoritos («Favoritos - Miniflux», «Favoritos - NewsBlur»), comparten la identidad de canal por URL con las demás cuentas (un mismo canal seguido por varias cuentas ocupa una sola fila) y pasan por las mismas reglas y la misma sincronización."
    ),
    "2026-12-17|00:01|Audit de contrôle : flux partagés, ajout de flux, journal et migration Room" to ChangelogTranslation(
    "Auditoría de control: feeds compartidos, alta de feeds, diario y migración de Room",
    "Correcciones de los puntos restantes de la auditoría.\n\nUn feed compartido entre dos cuentas conserva ahora la carpeta de su primer propietario aunque este no lo haya archivado en ninguna (la carpeta ya no salta en cada sincronización). Añadir un feed aplica de inmediato las reglas activas y actualiza los widgets. Un rechazo definitivo en la cola se registra con la etiqueta completa de la cuenta, que el estado del feed puede encontrar. Los widgets esperan a que termine su actualización antes de devolver el control (sin pérdida si el proceso muere justo después de una lectura). Las estadísticas por carpeta distinguen las carpetas homónimas por servicio, y una prueba instrumentada comprueba toda la cadena de migraciones de Room v1 → v12."
    ),
    "2026-12-16|23:28|Corrections d'audit : comptes, règles, widgets et statistiques" to ChangelogTranslation(
    "Correcciones de auditoría: cuentas, reglas, widgets y estadísticas",
    "Varias correcciones de fiabilidad y visualización.\n\nLos identificadores de aplicación de Inoreader introducidos para OAuth solo se guardan tras un intercambio correcto: una entrada errónea ya no rompe todas las cuentas de Inoreader. El registro de cuentas ya no mantiene su bloqueo durante las llamadas de red al añadir una cuenta, y la recuperación de una cuenta conserva el propietario de un feed compartido. La aplicación de reglas está serializada (los resaltados y las notificaciones ya no se solapan) y una notificación de regla abre la búsqueda correcta en el arranque en frío. Los artículos de los feeds locales ya no llenan la cola saliente. Los widgets se actualizan tras borrar una cuenta o un feed y tras la primera sincronización, y sus actualizaciones se agrupan durante la lectura rápida. Las estadísticas por feed ya no fusionan dos feeds con el mismo nombre y no dividen por cero. Las notificaciones de regla actualizan su intención, se traducen dos etiquetas de accesibilidad y se exporta el esquema de Room."
    ),
    "2026-12-16|01:20|Lecture vocale : la notification média réutilise l'activité ouverte" to ChangelogTranslation(
    "Lectura de voz: la notificación multimedia reutiliza la actividad abierta",
    "Abrir el artículo desde la notificación multimedia durante la lectura creaba una segunda actividad con su propia sesión de lectura inactiva: la barra de lectura parecía cerrada y su botón no controlaba la lectura en curso. `MainActivity` pasa a `singleTop` en el manifiesto y la intención de la notificación usa un código de solicitud distinto: la actividad ya abierta recibe el toque y encuentra la sesión en curso."
    ),
    "2026-12-16|01:13|Lecture vocale : la notification rouvre l'article sans couper la lecture, boutons réparés" to ChangelogTranslation(
    "Lectura de voz: la notificación reabre el artículo sin cortar la lectura y se reparan los botones",
    "Tocar la notificación multimedia apilaba una segunda actividad (barra de lectura cerrada, sesión nueva inactiva) y una segunda página de artículo cuya cierre cortaba la lectura: la intención reutiliza la actividad ya abierta y la navegación no se mueve cuando el artículo leído ya está en pantalla. Los botones anterior / reproducción-pausa / siguiente de la notificación pasan por un receptor propio de PressIA (el `MediaButtonReceiver` de AndroidX exige un servicio multimedia ausente): reproducir, pausar y cambiar de artículo vuelven a responder."
    ),
    "2026-12-16|01:06|Lecture vocale : la carte média du volet n'est plus bloquée par la permission de notifications" to ChangelogTranslation(
    "Lectura de voz: la tarjeta multimedia del panel ya no la bloquea el permiso de notificaciones",
    "La lectura de audio de un artículo no mostraba sus controles ni en el panel de notificaciones ni en la barra de estado cuando la aplicación no tenía el permiso de notificaciones (Android 13+): PressIA solo lo pide para las notificaciones de reglas, y una protección de la aplicación bloqueaba la notificación multimedia aunque el sistema la exime. Ahora se publica sin esa condición; el sistema solo la muestra si el usuario no ha desactivado las notificaciones de la aplicación."
    ),
    "2026-12-16|00:48|Articles YouTube : vidéo en tête et description mise en forme" to ChangelogTranslation(
    "Artículos de YouTube: vídeo al principio y descripción con formato",
    "Un feed de canal de YouTube solo entrega la descripción: el vídeo no está en el HTML y el artículo se abría sin él. Ahora se toma del enlace de la entrada y se muestra al principio del artículo, sin duplicarlo cuando el feed ya integra su vídeo. La descripción, entregada en texto plano, conserva sus párrafos y saltos de línea, sus líneas de separación (____), sus direcciones web y hashtags enlazados (la página del hashtag en YouTube), y las líneas de título aisladas se convierten en subtítulos; el texto de los artículos tiene además un poco más de aire entre párrafos."
    ),
    "2026-12-15|23:56|Widgets d'écran : articles non lus, compteur et actualisation" to ChangelogTranslation(
    "Widgets en pantalla: artículos no leídos, contador y actualización",
    "Dos widgets de pantalla de inicio de PressIA y su actualización.\n\n" +
        "- Widget grande: los últimos artículos no leídos de todo, de una regla, de un feed o de una carpeta, o desde hace X horas (1, 3, 6, 12 o 24 h), en una lista desplazable; apariencia ajustable (opacidad, color de fondo, color del texto, tamaños de títulos y fuentes, redondeo de 0 a 60 dp, títulos en 1, 2 o 3 líneas, título visible u oculto, de 1 a 100 artículos); título libre.\n" +
        "- Widget pequeño contador: el número de no leídos de todo o de un feed / carpeta, con título libre visible u oculto, fuente y tamaño de fuente ajustables y la misma apariencia.\n" +
        "- Actualización: el botón lanza una sincronización real en segundo plano (WorkManager) y gira hasta que termina; un artículo leído desaparece del widget y los widgets se actualizan tras cualquier lectura, marcado o sincronización.\n" +
        "- Configuración: una vista previa en directo y controles compactos; las configuraciones de los widgets viajan en la sección Opciones de la copia de seguridad."
    ),
    "2026-12-15|02:28|Audit : sauvegarde chiffrée, pagination du balayage et corrections" to ChangelogTranslation(
    "Auditoría: copia cifrada, paginación del deslizamiento y correcciones",
    "Correcciones de la auditoría completa del repositorio.\n\n" +
        "- Copia de seguridad: el registro de cuentas y el token histórico se descifran al exportar cuando se incluyen los tokens, y se vuelven a cifrar al importar; restaurar un archivo con tokens funciona y ya no borra las cuentas locales.\n" +
        "- Feedly: el almacenamiento web de la página de inicio de sesión se vacía al abrirla; un token antiguo ya no reconecta la cuenta anterior.\n" +
        "- Sesión caducada: actualizar el registro de avisos usa su bloqueo propio; un inicio de sesión concurrente ya no pierde el aviso de otra cuenta.\n" +
        "- Artículos: solo las URL http/https se abren fuera de la aplicación (enlaces del cuerpo y botón «Abrir en el navegador»).\n" +
        "- Reconciliación: un «marcar todo como leído» pendiente ya no se reabre por el delta de lectura.\n" +
        "- Deslizamiento de artículos: la lista de vecinos se carga por páginas (limitada a 4 000 identificadores) en lugar de recargar todo en cada extremo.\n" +
        "- El repliegue de Feedly por contenidos está acotado (páginas y estancamiento); las respuestas de FreshRSS, Instapaper y oEmbed se leen con límite; la huella de la copia automática sigue el límite de lecturas; Favoritos vuelve a la primera página al cambiar el ámbito; la clave del Keystore se guarda en memoria; los dos notificadores comparten código y se quitaron imports muertos.\n" +
        "- Importación: un token no textual del archivo se descarta en lugar de hacer fallar la restauración.\n" +
        "- Feedly: crear una carpeta vacía devuelve el canal a su carpeta original sin dejarlo también en la nueva.\n" +
        "- La contraseña de Instapaper y las claves secretas de aplicación se cifran en reposo con el Keystore, se descifran al exportar con tokens y se vuelven a cifrar al importar.\n" +
        "- Lectura en voz alta: un error del motor cierra la notificación y libera la sesión multimedia.\n" +
        "- Diario: el estado de un canal ya no muestra el error de otra cuenta.\n" +
        "- Miniaturas perdidas: una redescarga fallida se reintenta en la siguiente sincronización de la sesión.\n" +
        "- Apertura externa: un enlace no web ya no se marca como leído sin abrir nada; Favoritos reinicia su paginación antes de la consulta y se quitaron imports muertos de la pantalla Estadísticas."
    ),
    "2026-12-15|01:33|Notification des nouveaux articles reçus en arrière-plan" to ChangelogTranslation(
    "Notificación de artículos nuevos recibidos en segundo plano",
    "La sincronización en segundo plano, hasta ahora silenciosa, puede anunciar lo que ha recibido.\n" +
        "\n" +
        "- Nuevo ajuste en Ajustes, junto a «Sincronización en segundo plano»: «Avisarme de artículos nuevos». Una pasada en segundo plano que recibe al menos un artículo nuevo publica una notificación del sistema («Artículos nuevos», con su número); al tocarla se abre PressIA.\n" +
        "- Desactivado por defecto; Android 13+ pide el permiso al activarla. La notificación no se publica si las notificaciones de la aplicación están desactivadas en el sistema.\n" +
        "- El ajuste sigue la copia de seguridad y la restauración (`background_sync_notify`), y no cambia las pasadas manuales ni las de la aplicación abierta."
    ),
    "2026-12-15|00:59|Règles par notification, jetons chiffrés, lecture pilotée depuis le volet" to ChangelogTranslation(
    "Notificaciones de reglas, tokens cifrados, lectura desde el panel",
    "Tres añadidos desde la 1.58.\n" +
        "\n" +
        "- Las reglas tienen dos ajustes distintos: el aviso en la aplicación y una notificación del sistema (también con la aplicación cerrada) que abre la búsqueda de la regla al tocarla. Android 13+ pide el permiso al activarla.\n" +
        "- Los tokens de las cuentas se cifran en reposo con el Keystore de Android: un archivo de preferencias copiado ya no contiene ningún token legible. Una copia de seguridad restaurada en otro dispositivo no puede descifrarlos: hay que reconectar las cuentas.\n" +
        "- La lectura del artículo se controla desde el panel de notificaciones y la pantalla de bloqueo (reproducir / pausar, artículo anterior / siguiente), con el título del artículo; al tocar la notificación se reabre el artículo leído. Continúa en la pantalla de bloqueo y en segundo plano, pero sin servicio en primer plano: se detiene si Android cierra la aplicación."
    ),
    "2026-12-14|01:39|Images : un article lu ne déclenche plus de téléchargement" to ChangelogTranslation(
    "Imágenes: un artículo leído ya no provoca descargas",
    "Las imágenes de un artículo ya leído no se mostraban en ninguna parte, pero la sincronización seguía descargándolas en segundo plano: la pasada reintentaba sin fin direcciones que nadie necesitaba, y los artículos leídos ocupaban la cola delante de los no leídos.\n" +
        "\n" +
        "- La pasada de imágenes ya solo toma artículos no leídos (`imageCached = 0 AND unread = 1`, páginas siguientes incluidas); el recuento de miniaturas desaparecidas del disco sigue la misma regla.\n" +
        "- Las imágenes de un artículo leído llegan al abrirlo, como antes (archivo local si existe, red si no).\n" +
        "- Un artículo vuelto a no leído regresa a la cola; su indicador `imageCached` puede quedarse en 0 mientras esté leído, sin bloquear nada.\n" +
        "- Sin migración: el filtro se añade a las consultas, el índice sobre `imageCached` no cambia."
    ),
    "2026-12-14|01:20|Sélection de texte : les actions passent par le menu du système" to ChangelogTranslation(
    "Selección de texto: las acciones pasan al menú del sistema",
    "Compose 1.12 dibuja él mismo el menú de selección: la aplicación ahora dibuja el suyo, que conserva las entradas del sistema y añade las propias.\n" +
        "\n" +
        "- El menú conserva los comandos de texto del sistema y las acciones de otras aplicaciones (el «Traducir» de Google Traducción, por ejemplo), y añade las tres acciones de lectura: Buscar en la aplicación, Buscar en Internet, Traducir.\n" +
        "- Esas acciones solo llegan si el manifiesto las declara (`<queries>`): desde Android 11 el sistema oculta las demás aplicaciones y el menú no mostraba ninguna.\n" +
        "- El texto seleccionado se lee directamente, sin pasar por el portapapeles.\n" +
        "- La traducción conserva la estructura del texto: título, subtítulos, viñetas y citas van cada uno en su propia línea, marcados como tales.\n" +
        "- Desaparecen la barra propia y el indicador experimental de Compose que la mantenía."
    ),
    "2026-12-12|23:53|Sélection d'article : le menu reste après « Tout sélectionner »" to ChangelogTranslation(
    "Selección de artículo: el menú se mantiene tras «Seleccionar todo»",
    "El menú de selección de un artículo (pulsación larga) se cerraba en cuanto se tocaba «Seleccionar todo»: había que volver a pulsar el texto para copiar, buscar o traducir. Ahora se mantiene abierto, colocado sobre la selección completa, para encadenar directamente una acción."
    ),
    "2026-12-12|23:25|Interface multilingue : six langues" to ChangelogTranslation(
    "Interfaz multilingüe: seis idiomas",
    "Traducción completa de la interfaz, con recursos de Android.\n" +
        "\n" +
        "- Idiomas añadidos: inglés, español, alemán, italiano y portugués; el francés sigue siendo el idioma original. Toda la interfaz pasa por recursos, mensajes de sincronización y errores incluidos.\n" +
        "- Ajustes → «Idioma»: sistema o uno de los seis idiomas. Android 13+ usa `LocaleManager` (la elección también aparece en los ajustes del sistema); las versiones anteriores, un espejo de preferencias actualizado durante la sesión.\n" +
        "- Las fechas, horas, tamaños, duraciones y voces de lectura siguen el idioma elegido; el diario de cambios y los seis README también están traducidos."
    ),
    "2026-12-11|01:41|Audit : comptes et « Read later » extraits, quinze corrections" to ChangelogTranslation(
    "Auditoría: cuentas y «Read later» extraídos, quince correcciones",
    "Auditoría completa del repositorio y después correcciones.\n" +
        "\n" +
        "División:\n" +
        "- `AccountService`: registro de cuentas, tokens, renovación de Inoreader y sesiones caducadas; sus tres bloqueos viven ahora ahí.\n" +
        "- `ReadLaterService`: tabla «Read later» de las cuentas, su huella y su bloqueo.\n" +
        "- `PressRepository` ya no toca directamente las cuentas, las sesiones caducadas ni las huellas «Read later»; la importación de copia y la copia automática pasan por los servicios.\n" +
        "\n" +
        "Correcciones:\n" +
        "- Pasada de imágenes leída por páginas (cursor `published, id`): la biblioteca y todas sus URL ya no se mantienen en memoria.\n" +
        "- «Marcar todo leído» decide los favoritos bajo el bloqueo de artículos; la anulación pasa por la marca `readAt`, sin guardar la lista, y las actualizaciones ya no tocan los artículos ya leídos.\n" +
        "- Renombrado de una carpeta fusionada: se detiene en el primer rechazo de la cuenta.\n" +
        "- Eliminación de una cuenta sin conexión: sin llamadas de red en serie bajo el bloqueo de sincronización.\n" +
        "- Importación OPML agrupada: sin recorridos de tabla completa por canal.\n" +
        "- Huella de la copia automática calculada antes de la exportación.\n" +
        "- Fin de sincronización común a la sincronización normal y a la primera conexión.\n" +
        "- Contador de novedades sin duplicados, formateadores de fecha reutilizados por hilo, código muerto eliminado.\n" +
        "- Pruebas instrumentadas: ciclo de vida de una cuenta (canal compartido, eliminación, repliegue «Read later») y anulación de un marcado masivo."
    ),
    "2026-12-11|00:11|Journal : encodage de l'entrée 1.50 corrigé" to ChangelogTranslation(
    "Diario: corregida la codificación de la entrada 1.50",
    "Los acentos de la entrada 1.50 del diario (importación de copia, imágenes, ojo, reglas, barra de desplazamiento) se habían sustituido por el carácter de reemplazo U+FFFD desde que se añadió: «fusionn?» en lugar de «fusionné». El texto se reescribe con sus acentos y se restablece «œil»."
    ),
    "2026-12-11|00:00|Découpage interne : la passe images sort du dépôt" to ChangelogTranslation(
    "División interna: la pasada de imágenes sale del repositorio",
    "Continuación de la división de la 1.51. `PressRepository` pasa de unas 4 020 a 3 780 líneas; el bloqueo de imágenes cambia de dueño.\n" +
        "\n" +
        "- `ImagePass` posee la pasada de imágenes y su bloqueo: miniaturas declaradas, imágenes del cuerpo, precarga de Coil, recuento de los archivos de miniaturas que faltan, fallos e informe. El repositorio conserva `syncImagesSafely` como delegación y las propiedades `imageFailures` / `imagesInterrupted` que lee la pantalla.\n" +
        "- El marcado «imágenes de este artículo presentes» toca la misma fila que `storeArticles`: sigue bajo el bloqueo de artículos, proporcionado por una callback (`markCached`). El componente nunca recibe `articlesMutex`.\n" +
        "- El diario de sincronización y el permiso de red («Imágenes sin conexión», «Solo Wi-Fi») se inyectan; «Vaciar la caché» pone el recuento a cero con `resetAudit()`.\n" +
        "- Verificado: 234 pruebas unitarias, 41 pruebas instrumentadas (incluidas las dos de concurrencia), APK debug y release."
    ),
    "2026-12-10|21:39|Recherche : l'œil « non-lus » est mémorisé" to ChangelogTranslation(
    "Búsqueda: se recuerda el ojo «no leídos»",
    "El filtro de la pantalla de búsqueda se perdía al cerrar (volvía a «todos los resultados»). Ahora vive en la preferencia `search_unread_only`, como el ojo de las listas: sobrevive al reinicio y acompaña a una copia de seguridad."
    ),
    "2026-12-10|09:33|Découpage interne : dossiers, recherche, stats, cache et favicons sortis du dépôt" to ChangelogTranslation(
    "División interna: carpetas, búsqueda, estadísticas, caché y favicons salen del repositorio",
    "Refactorización sin cambio de comportamiento: `PressRepository` pasa de unas 5 600 a 4 190 líneas, y los bloqueos se quedan en él.\n" +
        "\n" +
        "- Reglas puras de sincronización movidas a `PressPlanning.kt` (ventanas de historial, cola de subida, carpetas, cuotas) y `PressText.kt` (formatos, estadísticas, FTS); `buildDatabase` en `Database.kt`. Ningún bloqueo se movió.\n" +
        "- `FolderService`: carpetas (creación en la cuenta, renombrado, eliminación, movimiento, orden) y lectura de suscripciones. Recibe el registro de cuentas y la fábrica de proveedores, no sus bloqueos.\n" +
        "- `SearchService` (índice FTS4 y SQL bruto), `StatsService` (estadísticas y puesta a cero), `DbMaintenance` (medición de la caché, `VACUUM`) y `FaviconService` (pasada mensual, precarga): sin tomar el bloqueo de sincronización.\n" +
        "- Los métodos públicos del repositorio se conservan como delegaciones de una línea: la interfaz y las pruebas instrumentadas no cambian. `applyRules`, los artículos (`articlesMutex`), la sincronización y el registro de cuentas se quedan en el repositorio.\n" +
        "- Verificado: 234 pruebas unitarias, 39 pruebas instrumentadas en el emulador dedicado, APK debug y release.\n" +
        "\n" +
        "No adoptado: dividir la cola de subida y la pasada de imágenes, que poseen los bloqueos `pushMutex` e `imagesMutex`; será un paso aparte, con una prueba de concurrencia."
    ),
    "2026-12-10|00:36|Import de sauvegarde : comptes fusionnés, flux sans propriétaire écartés" to ChangelogTranslation(
    "Importación de copia: cuentas fusionadas, canales sin propietario descartados",
    "Correcciones de la auditoría del repositorio.\n" +
        "\n" +
        "- Importación de una copia con tokens: el registro de cuentas se **fusiona** con el del dispositivo en lugar de sustituirse. Una cuenta conectada desde la copia ya no se borra (sus canales quedaban sin propietario: nunca más sincronizados e imposibles de «desconectar»). Un canal de cuenta solo se importa si su cuenta existe en el dispositivo; su identificador de cuenta sigue al del dispositivo cuando el token cambió (mismo usuario). Pruebas añadidas.\n" +
        "- Pasada de imágenes: el recuento de miniaturas cuyo archivo desapareció del disco ya no ocurre en cada sincronización (dos `exists()` por URL en toda la biblioteca) sino una vez por arranque, o tras vaciar la caché.\n" +
        "- Ojo «solo no leídos»: la preferencia se escribe en una sola actualización de DataStore; dos conmutaciones seguidas en dos canales ya no pierden la elección de uno.\n" +
        "- Reglas: el borrado de resaltados está bajo el bloqueo de artículos, como su aplicación (guardar una regla durante una sincronización podía volver a poner una marca borrada). La pasada está cubierta por una prueba sobre una base real.\n" +
        "- Barra de desplazamiento: una sola implementación (artículo, listas, diario); la del diario, que seguía con el cálculo antiguo por número de elementos, ahora cuenta píxeles como las demás.\n" +
        "- Lectura en voz alta: cinco accesores nunca llamados eliminados. Apertura de un artículo: una sola consulta para el nombre del canal (dos antes). «Vaciar la caché» ya no vacía dos veces la caché de imágenes."
    ),
    "2026-12-09|23:48|Read later : plus de marques perdues, « Tout marquer lu » plus annulé, flux locaux allégés" to ChangelogTranslation(
    "Read later: sin marcas perdidas, «Marcar todo leído» ya no se anula, canales locales más ligeros",
    "Verificación de los puntos de la auditoría y después corrección de los que se sostenían.\n" +
        "\n" +
        "- «Read later»: la huella de la tabla se vacía **antes** de borrar las marcas locales. Un corte del proceso entre ambos dejaba los artículos desmarcados y la huella sin cambios, así que nunca se reimportaban: la lista quedaba vacía hasta el menor cambio en el servidor.\n" +
        "- Reconciliación: un «marcar todo leído» aún en cola ya no abre la reapertura de los artículos que cubre. El servidor todavía no lo ha visto y los anuncia como no leídos: reabrirlos anulaba el gesto del usuario cuando el envío fallaba (429, corte, 5xx). Prueba ampliada.\n" +
        "- Canales locales: el documento XML ya no se analiza dos veces (artículos y luego título), y las expresiones regulares (imagen de entrada, extensión de imagen, charset, primera imagen de una entrada de cuenta) se compilan una vez en lugar de una por artículo.\n" +
        "- Canales locales: dos entradas distintas que caen en el mismo `hashCode` ya no se sobrescriben al guardar (la segunda recibe un sufijo); una entrada realmente repetida conserva el mismo identificador.\n" +
        "- Cuentas X: la puntuación que sigue a una URL («./page). ») se queda en el texto en lugar de desaparecer. Prueba añadida.\n" +
        "- Copia de seguridad: `expired_accounts` retirada de las opciones — siempre se filtraba tanto en la exportación como en la importación, así que nunca se escribía.\n" +
        "\n" +
        "No adoptado tras la verificación: la duplicación del codificador de URL entre OAuth e Instapaper (uno codifica el espacio como `%20`, el otro como `+`, para un cuerpo de formulario), y la falta de consumo del «unread» en `undoneReadRows` (la cola se vacía entre dos páginas, el estado final sigue siendo correcto)."
    ),
    "2026-12-09|17:24|Images AVIF : proxy refusé, repli sur l'origine et décodage" to ChangelogTranslation(
    "Imágenes AVIF: proxy rechazado, repliegue al origen y decodificación",
    "FrAndroid sirve sus imágenes AVIF mediante un proxy de redimensionado que las rechaza (HTTP 400): la miniatura se pedía de nuevo en cada sincronización y seguía ausente.\n" +
        "\n" +
        "- Una imagen AVIF rechazada por el proxy (4xx) se vuelve a pedir a su origen, sin la petición de redimensionado (`avifOriginUrl`, `avifOriginInterceptor`, aplicado a la pasada de miniaturas como a la caché de imágenes del cuerpo).\n" +
        "- Decodificación con `ImageDecoder` (Android 12+) al tamaño mostrado, tanto para la miniatura como para las imágenes del cuerpo (decodificador de Coil): `BitmapFactory` devuelve las dimensiones de un AVIF grande pero rechaza decodificarlo, con submuestreo o entero.\n" +
        "- Antes de Android 12 el sistema no conoce el formato: el detalle de las imágenes no recuperadas dice «AVIF no admitido».\n" +
        "- Límite: el decodificador AV1 del emulador rechaza tramas de más de 4 000 px de ancho (5000×3713 comprobado); la imagen sigue sin recuperarse.\n" +
        "- Pruebas: detección de un AVIF, dirección de origen de un AVIF tras un proxy (y los casos en que no hay nada que reintentar).\n" +
        "\n" +
        "Verificado en el emulador: ninguna línea «HTTP 400» para los AVIF, una miniatura AVIF de 640 KB recodificada tras borrar el archivo local, y la imagen de 5000×3713 todavía rechazada por el decodificador del sistema."
    ),
    "2026-12-09||Recherche : estompage immédiat des articles lus, bandeau des règles vers la recherche" to ChangelogTranslation(
    "Búsqueda: los artículos leídos se atenúan al instante, el aviso de reglas lleva a la búsqueda",
    "Dos lentitudes de la visualización leído/no leído, en los resultados de búsqueda y al abrir un artículo.\n" +
        "\n" +
        "- Menú de pulsación larga «marcar como leídos los más recientes / los más antiguos»: la acción salía, pero las líneas de los resultados de búsqueda seguían en negrita. Esa pantalla muestra una instantánea de los resultados, que no sigue el flujo principal; ahora se actualiza en el sitio, incluso antes del envío a la cuenta (que lo habría retrasado varios segundos), y se relee cuando el ojo solo muestra los no leídos.\n" +
        "- Abrir un artículo lo marca como leído **de inmediato**, antes del análisis de su HTML: la escritura esperaba la decodificación de la página (hasta 300 KB) y dos consultas, de modo que al volver rápido a la lista la línea seguía en negrita un segundo más antes de atenuarse.\n" +
        "- Aviso «Regla “X”: n artículos nuevos»: «Ver» abre ahora la **búsqueda de la regla** (su consulta, su ámbito, la opción «incluir el texto») en lugar de la página Reglas. Cada regla tiene **su propio aviso**: «Ver» y la cruz solo cierran ese, los demás se quedan; el aviso ya no lo borra una sincronización sin novedades, que a veces lo retiraba antes de haberlo visto (y el texto ya no dice «nuevos»). Solo aparece en las listas de contenido —Inicio, carpeta, canal, «Todos los artículos»—, nunca encima de un artículo o de una pantalla utilitaria, y pasa **detrás del menú** cuando el cajón está abierto (se mostraba encima, botones incluidos).\n" +
        "- Avisos de las reglas: **tres y medio** en pantalla, el cuarto a medio cortar mostrando que hay más — el resto al desplazar (seis reglas notificantes ocupaban un tercio de la lista); se funden a la vez que la página al volver a una lista, en lugar de aparecer antes que ella. Cerrar un aviso ya no enciende el efecto de pulsación en otro (Compose reutilizaba el hueco del aviso retirado para su vecino).\n" +
        "- Página Reglas: una tarjeta por regla acortada un cuarto — el interruptor lleva solo el estado activo (la mención «Activa» lo repetía), criterios y acciones caben en una línea y los botones tienen altura reducida.\n" +
        "- Barra de desplazamiento: en una página cuyos elementos empiezan todos en pantalla, aunque el último esté cortado, nunca se mostraba (siete tarjetas de reglas se creían todas visibles). Su longitud cuenta ahora píxeles, no número de elementos: la página Reglas, las suscripciones y el diario se benefician.\n" +
        "- Nueva regla: el campo «Nombre» se abre con el texto buscado ya escrito, en lugar de vacío («nvidia», «RTX»… casi siempre es lo que se pone)."
    ),
    "2026-12-09||Dépendances à jour et ressources élaguées à l'emballage" to ChangelogTranslation(
    "Dependencias al día y recursos podados al empaquetar",
    "Ningún cambio en pantalla: son las piezas bajo la aplicación las que siguen su versión actual, y el APK release ya solo conserva los recursos realmente usados (lint: NotShrinkingResources).\n" +
        "\n" +
        "- AndroidX: core 1.19, lifecycle 2.11, activity 1.13, navigation 2.10, browser 1.10, DataStore 1.3, WorkManager 2.12 (pruebas: junit-ext 1.3, runner 1.7).\n" +
        "- Red: Retrofit 3, OkHttp 5, kotlinx-serialization 1.13, coroutines 1.11. Cuentas, sincronización, imágenes y tablas «leer más tarde» verificadas en release.\n" +
        "- Jsoup 1.24: la extracción Readability agrupaba los párrafos con `+=` sobre una lista de nodos, forma que la nueva versión tipa de otro modo; el nodo se añade explícitamente, comportamiento sin cambios."
    ),
    "2026-12-08||Désabonnement : un compte injoignable n'est plus pris pour un abonné" to ChangelogTranslation(
    "Baja: una cuenta inaccesible ya no se toma por suscriptora",
    "Eliminar un canal no surtía efecto cuando una cuenta no respondía durante la operación (sesión caducada, cuota alcanzada, sincronización en curso): PressIA tomaba ese silencio por «esta cuenta sigue el canal».\n" +
        "\n" +
        "- El canal pasaba entonces por «seguido por varias cuentas», con una cuenta fantasma en la ventana de elección. La retirada iba a una cuenta que no lo suscribía; su rechazo anulaba todo, incluida la eliminación en el dispositivo, y el canal seguía mostrándose.\n" +
        "- Ahora solo se retienen las cuentas que **confirmaron** seguir el canal. La cuenta propietaria de la línea local sigue intentándose cuando una verificación falló, para no olvidar retirarlo en ella: un canal que realmente sigue no vuelve en la siguiente sincronización.\n" +
        "- El mensaje ya no habla de una cuenta que no se pudo consultar como suscriptora: un rechazo se nombra ahora para la cuenta que realmente rechazó."
    ),
    "2026-12-09|00:48|Écouter l'article : lecture vocale, pause et vitesse" to ChangelogTranslation(
    "Escuchar el artículo: lectura por voz, pausa y velocidad",
    "**Una vez activada la opción**, un botón de auriculares en la esquina inferior derecha de la pantalla del artículo inicia la lectura con la síntesis de voz del sistema (el motor TTS instalado en el dispositivo): no se envía nada por la red.\n" +
        "\n" +
        "- Se leen el título, los párrafos y el contenido de las tablas; las imágenes y los vídeos quedan mudos. El texto se corta al final de las frases, así que ninguna palabra se parte.\n" +
        "- La barra de mandos ofrece reproducir/pausar, la **elección de la velocidad** en una lista (pasos de 0,5× a 2×, memorizada) y la parada. Al final del artículo la barra sigue abierta y el icono pasa a «volver a leer» (la lectura ya no se cierra sola). La pausa detiene el motor y reanuda al principio del fragmento en curso (unas frases): es el límite de Android, que no ofrece una pausa real.\n" +
        "- **La voz se elige** en Ajustes → En un artículo → «Voz de la lectura»: motor mostrado, filtros por idioma, voces instaladas ordenadas por calidad con su arranque, su modo (sin conexión o red), su código de idioma y su identificador, y un **extracto escuchable** para cada una (a la velocidad y la altura ajustadas). «Automática», en cabeza y destacada, **indica la voz que designará el motor** (calidad, modo, identificador) y por qué: es su elección por defecto para el idioma del dispositivo, que PressIA no sustituye.\n" +
        "- La **altura de la voz** también se ajusta en Ajustes (0,8 a 1,2; 1,0 por defecto) y se aplica a todos los artículos.\n" +
        "- **Salir del artículo corta el sonido de inmediato**, pero la sesión sigue abierta: abrir otro artículo relanza la lectura sobre él.\n" +
        "- El ajuste «**Encadenar el artículo siguiente (más antiguo)**», desmarcado por defecto, anuncia «Artículo siguiente» y pasa al siguiente de la lista al terminar la lectura, hasta el último.\n" +
        "- El idioma es el del dispositivo; sin motor de síntesis (o sin voz para ese idioma), un mensaje lo dice.\n" +
        "- La opción está **desactivada por defecto** (Ajustes → En un artículo → «Escuchar el artículo (síntesis de voz)»): sin ella, la pantalla del artículo no muestra ningún botón de auriculares."
    ),
    "2026-12-07|17:19|Journal : le gras et le code des messages de commit sont rendus" to ChangelogTranslation(
    "Diario: se muestran la negrita y el código de los mensajes de commit",
    "Los detalles del diario retoman los mensajes de commit, escritos en Markdown: las marcas seguían visibles alrededor de «404» y «api.fxtwitter.com». La negrita (entre dobles asteriscos) se muestra ahora en negrita y el código (entre comillas invertidas) en fuente monoespaciada; una marca sin cierre queda en claro. La búsqueda sigue resaltando el término en el texto una vez limpiado."
    ),
    "2026-12-07|16:39|Informations du flux : adresses, provenance et état de synchronisation" to ChangelogTranslation(
    "Información del canal: direcciones, procedencia y estado de sincronización",
    "El menú «⋮» de un canal ya no dice «Estado de la sincronización» sino «Información del canal»: la ventana añade, encima del estado (último éxito, último error y su causa), el título del canal, la dirección de su sitio, la dirección de su canal y su procedencia — «Canal local» o la cuenta de agregador. Ambas direcciones son enlaces: se abren en el navegador. El menú de pulsación larga de un artículo también lleva a esta información (desde «Todos los artículos» como desde las demás listas), y el de un canal desde Inicio."
    ),
    "2026-12-07|16:02|Compte X : deux nouvelles tentatives à l'ajout, puis une seule par passe" to ChangelogTranslation(
    "Cuenta X: dos nuevos intentos al añadir y luego solo uno por pasada",
    "El relé `api.fxtwitter.com` a veces devuelve **404** aunque la cuenta exista (su propia consulta a X falla a ratos: medido 4 veces de 10). PressIA tomaba ese 404 por definitivo y anunciaba «cuenta X no encontrada», sin reintentar nada: un canal añadido así quedaba vacío.\n" +
        "\n" +
        "**Al añadir un canal X**, la lectura reintenta ahora dos veces, con 1,5 s de intervalo. Si el relé sigue respondiendo 404 tras los tres intentos, el mensaje lo dice: «cuenta X @… no encontrada tras 3 intentos (cuenta inexistente o relé X en fallo)», en lugar de hacer creer que la dirección es falsa.\n" +
        "\n" +
        "Las sincronizaciones siguientes, en cambio, lo intentan **una sola vez**: los intentos adicionales no deben multiplicar las peticiones al relé en cada pasada. Los demás códigos conservan su significado (429: demasiadas peticiones; 5xx: fallo del relé)."
    ),
    "2026-12-07|17:00|Sauvegarde : le fichier est lu avant le choix, et un import ne détruit plus rien" to ChangelogTranslation(
    "Copia de seguridad: el archivo se lee antes de elegir, y una importación ya no destruye nada",
    "**Restaurar** abre el archivo antes de preguntar qué restaurar: la ventana ya no muestra una lista estándar sino las secciones realmente presentes en el archivo («Opciones», «Estadísticas», «Cuentas y canales», «Favoritos y leídos», «Reglas»), con su versión y su fecha, e indica si los tokens de conexión están o no — la casilla «Incluir los tokens» de la importación, que no hacía nada, desaparece. Un archivo más reciente, truncado o ajeno a PressIA se rechaza antes de cualquier escritura.\n" +
        "\n" +
        "Una importación ya no vacía el diario de sincronización (no se exporta ni se restaura), y el espejo de cuenta (`provider`) solo se restaura con los tokens: un archivo venido de un dispositivo sin cuenta ya no puede hacer creer al modelo que pasó a RSS local ni vaciar la cola de subida. Las lecturas de un archivo sin identificador de artículo se descartan, el informe solo cuenta los estados aplicados o en espera, y una importación interrumpida lo dice («algunas secciones pueden haberse aplicado»).\n" +
        "\n" +
        "**Exportación**: escritura truncante (`wt` — un archivo más corto ya no deja el final del antiguo) y bajo el bloqueo de sincronización (el archivo ya no mezcla dos estados). La copia automática pone su marca tras una restauración de Google correcta: una biblioteca vaciada después ya no resucita en el siguiente arranque."
    ),
    "2026-12-07|01:14|Ajout d'un flux depuis l'URL d'un site, et « Rechercher dans l'application » réparé" to ChangelogTranslation(
    "Añadir un canal desde la URL de un sitio, y «Buscar en la aplicación» reparado",
    "**Añadir un canal.** Pegar la dirección de un sitio (y no la de su canal) busca ahora los canales que anuncia la página, en lugar de responder «no es un canal RSS».\n" +
        "\n" +
        "- El descubrimiento lee las declaraciones estándar del `<head>` (`<link rel=\"alternate\" type=\"application/rss+xml\">`, Atom y JSON Feed); las direcciones relativas se resuelven contra la página (y su dirección final tras las redirecciones), los duplicados se descartan.\n" +
        "- Cuando la página anuncia **varios** canales (artículos, comentarios, pódcast…), se ofrecen para marcar, todos marcados de entrada: se añade el que se quiera, o varios de una vez.\n" +
        "- Un canal ya válido se añade directamente (sin elección que hacer), y una página sin canal lo dice claramente en lugar de anunciar un alta vacía.\n" +
        "- El descubrimiento solo se aplica a los **canales locales**: Feedly, Inoreader y FreshRSS resuelven ellos mismos la dirección de un sitio.\n" +
        "- No se prueban rutas convencionales (`/feed`, `/rss.xml`…): cada intento es una petición más a un sitio que quizá no tenga ningún canal.\n" +
        "\n" +
        "**Buscar en la aplicación.** La preparación de la pantalla de búsqueda (`prepareSearch`, apertura desde un menú) vacía la consulta anterior desde la 1.44. La acción del menú de selección, sin embargo, escribía el texto elegido **antes** de llamar a esa preparación: se borraba y `runSearch` salía sin lanzar nada — pantalla de búsqueda abierta, campo vacío, ningún resultado.\n" +
        "\n" +
        "El texto de la selección se escribe ahora después de la preparación del ámbito, y luego arranca la búsqueda. Prueba instrumentada: pulsación larga en el cuerpo, «Buscar en la aplicación», aparece la línea de resultados y el campo lleva bien la selección."
    ),
    "2026-12-07|00:47|Audit : « tout marquer lu » n'était plus perdu, une synchro annulée ne se croit plus à jour" to ChangelogTranslation(
    "Auditoría: «marcar todo leído» ya no se pierde, una sincronización cancelada ya no se cree al día",
    "Una auditoría completa del código encontró una veintena de defectos, corregidos aquí.\n" +
        "\n" +
        "- «Marcar todo leído» (vista «Todos los artículos») sale ahora como **una línea por cuenta**: una cuenta con sesión caducada conserva la suya en cola hasta su reconexión. Antes, la línea única se retiraba en cuanto una sola cuenta había respondido: la cuenta caducada nunca se enteraba del marcado, y la reconciliación reabría al reconectarse todos los artículos que el usuario acababa de marcar como leídos.\n" +
        "- Una sincronización **cancelada** (desconexión, cambio de cuenta) ya no continúa su pipeline: no se declara «al día» y la pasada siguiente ya no se salta.\n" +
        "- Los canales locales se reciben **lote a lote**: un parque de canales locales ya no devolvía decenas de miles de artículos de golpe (hasta OutOfMemoryError). El diario de los canales ya no se sobrescribe con una pasada solapada.\n" +
        "- Las enumeraciones de no leídos están **acotadas** (páginas e identificadores): un servidor cíclico ya no hace que «marcar todo leído» bucle sin fin.\n" +
        "- El «Read later» de un servicio se borra en **todos** sus artículos: un canal seguido por dos servicios conservaba la marca del que la había retirado.\n" +
        "- La miniatura de una lista ya no se busca en el disco en cada recomposición (se hacía tres veces por línea, en el hilo de la interfaz).\n" +
        "- La conexión a un servidor FreshRSS **en HTTP** pide confirmación: la contraseña y el token viajan en claro.\n" +
        "- El diario de sincronización ya no se exporta (documentaba «nunca exportado» pero salía en el archivo de copia).\n" +
        "- **Accesibilidad**: las miniaturas y las imágenes de artículo, que abren la visionadora, se anuncian («Imagen del artículo», «Imagen a pantalla completa») en lugar de quedar mudas.\n" +
        "- **Inoreader**: un canal cuya dirección lleva `?` o `#` (Google News, WordPress `?feed=…`) llegaba truncado al servidor y nunca traía sus artículos; ambos caracteres se escapan ahora en la ruta.\n" +
        "- **Fechas de los canales**: Atom (WordPress) escribe `updated` antes de `published`; manda la publicación, sea cual sea el orden. Una fecha fuera del calendario se deja desconocida en lugar de deslizarse (2026-13-01 → 2027).\n" +
        "- **Recorrido de artículo**: la lista de la pantalla de origen (Favoritos, Búsqueda, Duplicados) vive con la entrada de navegación: sobrevive a un desvío y ya no se usa para el siguiente artículo abierto en otro sitio.\n" +
        "- **Read later**: el borrado de un servicio usa el índice de favoritos (recorría toda la tabla, HTML incluido); el marcado masivo y las listas enviadas en `IN (…)` se trocean, y las consultas de una carpeta pasan por una subconsulta (sin límite a unos 1 000 canales).\n" +
        "- Las **reglas** aplican sus favoritos en un lote (una escritura por paquete, un envío) en lugar de un ida y vuelta por artículo.\n" +
        "- Un **artículo eliminado** mientras se estaba en otro sitio devuelve a la lista en lugar de dejar una pantalla en blanco; el indicador «dedo en el reproductor» se reinicia cuando se sustituye el cuerpo del artículo.\n" +
        "- Los corchetes «Búsqueda» abiertos desde un menú cancelan la búsqueda en vuelo; el recuento de carpetas importadas en OPML ya no cuenta las carpetas reutilizadas.\n" +
        "- Varios: respuestas OAuth cerradas y **leídas bajo tope**, estado de seguridad OAuth propio de cada servicio, frontera de autoridad en el retorno OAuth, enlace OAuth no rejugado tras la muerte de un proceso, caché de identificador acotada, escape HTML completo, claves estables en las listas del diario y de duplicados, estado HTTP probado antes de leer el cuerpo, búsqueda que ya no guarda una consulta caducada, ojo y búsqueda que ya no se pisan, una cuenta eliminada ya no envía sus acciones pendientes a la cuenta gemela, sin direcciones de canales en los logs del sistema."
    ),
    "2026-12-06|01:33|Favicons : une passe par mois, plus de reprise quotidienne" to ChangelogTranslation(
    "Favicons: una pasada al mes, sin reanudación diaria",
    "Un icono ausente de la caché ya no relanza una pasada de favicons cada día (un sitio que nunca sirve uno la relanzaba sin fin, visible al final de cada sincronización): la pasada solo ocurre en el primer uso, al llegar un canal, al vaciar la caché, una vez al mes, o con «Actualizar favicons». Los iconos que faltan se recargan solos al mostrar las listas."
    ),
    "2026-12-06|00:40|Comptes X/Twitter : suivre un compte comme un flux local" to ChangelogTranslation(
    "Cuentas X/Twitter: seguir una cuenta como un canal local",
    "Una dirección x.com/<cuenta> (o twitter.com) se añade como cualquier canal local y sus publicaciones recientes se convierten en artículos: texto, enlaces clicables, fotos y miniatura de vídeo, autor, fecha y enlace a la publicación. X ya no ofrece un canal RSS y su API exige un token de pago: la lectura pasa por el relé público api.fxtwitter.com, sin cuenta ni clave. Se lee una sola página por sincronización (~20 publicaciones), y una cuenta desconocida o un límite de peticiones se anuncia con claridad."
    ),
    "2026-12-05|23:49|Sauvegarde : les règles de recherche ont leur section" to ChangelogTranslation(
    "Copia de seguridad: las reglas de búsqueda tienen su sección",
    "La pantalla Copia/Restauración ofrece «Reglas de búsqueda automática» como una sección propia, tanto en la exportación como en la importación. Las opciones ya no las llevan (desmarcar «Reglas» las deja aparte), un archivo más antiguo que las guardaba con los ajustes sigue siendo legible, y la importación fusiona por identificador: las reglas creadas desde la copia no se pierden. La copia automática del teléfono (copia de Google) también las incluye."
    ),
    "2026-12-05|23:50|Article : le balayage au bout du flux s'annonce comme un retour" to ChangelogTranslation(
    "Artículo: el deslizamiento al final del canal se anuncia como una vuelta",
    "En el último artículo de una lista, el deslizamiento hacia el más antiguo (o hacia el más reciente desde el primero) sigue ahora el dedo como un verdadero cambio de artículo y muestra el icono de lista, en lugar de quedarse inmóvil sin anunciar nada. Al soltar se vuelve a la lista, como antes; se conserva el mensaje que explica que no hay más artículos. Lo mismo para los deslizamientos arriba y abajo en el borde del artículo."
    ),
    "2026-12-05|00:55|Licence AGPL-3.0, en-têtes SPDX et écran des composants" to ChangelogTranslation(
    "Licencia AGPL-3.0, cabeceras SPDX y pantalla de componentes",
    "PressIA declara su licencia: GNU AGPL-3.0 «solo» (AGPL-3.0-only), al principio de cada archivo fuente con el nombre y la dirección del autor, en el README y bajo el número de versión de la pantalla Acerca de («Distribuido bajo GNU AGPL-3.0»). Un tema «Licencias y código fuente» enumera las bibliotecas ensambladas y su licencia (Apache-2.0, MIT). CONTRIBUTING.md describe la firma DCO exigida a las contribuciones, necesaria para la doble licencia AGPL / comercial."
    ),
    "2026-12-05|00:20|Règles de recherche automatique" to ChangelogTranslation(
    "Reglas de búsqueda automática",
    "Nueva página «Reglas» (menú): una regla retoma una búsqueda (palabras clave, ámbito, solo título o título + texto) bajo un nombre. Desde la pantalla de búsqueda, el botón «Regla» la guarda; el diálogo elige las acciones automáticas — marcar como leídos los artículos encontrados, añadirlos a favoritos, resaltarlos — y una notificación de nuevos artículos en un aviso. Las reglas activas se aplican tras cada sincronización; «Buscar» relanza la búsqueda de una regla y «Editar» la reabre parametrizada. La página permite eliminar una regla y activarla o desactivarla. Los artículos resaltados llevan un fondo de color en todas las listas. La búsqueda «solo título» está corregida (el índice FTS la hacía abarcar el texto completo) y la lista de resultados ocupa todo el ancho, con la barra en el borde como en «Todos los artículos»."
    ),
    "2026-12-04|23:21|Journal : onglet Synchronisation (48 h) et état d'un flux" to ChangelogTranslation(
    "Diario: pestaña Sincronización (48 h) y estado de un canal",
    "La página del Diario (abierta por el número de versión) tiene dos pestañas: «Cambios» (el antiguo diario de cambios) y «Sincronización» (las últimas 48 horas: pasadas correctas, fallos de cuenta y de canal local con su causa, imágenes no recuperadas con su causa y su dirección copiable con un gesto, rechazos definitivos de la cola con el porqué). La pestaña tiene un campo de búsqueda, texto seleccionable y una barra de desplazamiento; el menú «⋮» de un canal lleva «Estado de la sincronización»: último éxito, último error, su tipo y su causa. El enlace «Diario» del menú desaparece."
    ),
    "2026-12-04|23:21|Barres du haut : menu « ⋮ »" to ChangelogTranslation(
    "Barras superiores: menú «⋮»",
    "En Inicio y en «Todos los artículos», «Actualizar», «Añadir un canal» y «Nueva carpeta» pasan a un menú «⋮»; la página de una carpeta o de un canal solo pone «Actualizar». El ojo leído/no leído y el marcado masivo siguen como iconos."
    ),
    "2026-12-04|23:21|Favicons : une icône déclarée en SVG ne laisse plus l'avatar vide" to ChangelogTranslation(
    "Favicons: un icono declarado en SVG ya no deja el avatar vacío",
    "Dealabs (y otros sitios) declaran primero su icono en SVG. AndroidSVG representa mal los colores CSS modernos que emplea (`color(display-p3 …)`), y la imagen salía transparente: el avatar del canal quedaba vacío. La elección prefiere ahora un formato de mapa de bits (PNG, WebP, JPEG, GIF — `apple-touch-icon` incluido) antes que el SVG, y luego el icono declarado y el mayor tamaño. El icono que Feedly da para Dealabs responde 404: ahora se usa el favicon del sitio."
    ),
    "2026-12-04|13:33|Audit 5 : sauvegarde restaurée, synchro, dossiers et recherche" to ChangelogTranslation(
    "Auditoría 5: copia restaurada, sincronización, carpetas y búsqueda",
    "- Copia automática: ya no sobrescribe la copia de Google recién restaurada antes de que la restauración la haya leído (base vacía y marca ausente lo impiden): los canales locales, favoritos y leídos locales ya no pueden desaparecer en el primer paso a segundo plano.\n" +
        "\n" +
        "- Artículo completo: la extracción Readability y su vuelta al extracto RSS pasan bajo el bloqueo de artículos; una sincronización concurrente ya no los sobrescribe.\n" +
        "\n" +
        "- Reconciliación leído/no leído: sus escrituras toman el mismo bloqueo, para que un aprovisionamiento paralelo no reabra los artículos que acaba de cerrar.\n" +
        "\n" +
        "- Eliminación de una carpeta: todas las llamadas a la cuenta salen antes de cualquier escritura local (sin más carpeta a medio eliminar cuando la segunda rechazaba), y una carpeta fusionada local + cuenta por fin se elimina.\n" +
        "\n" +
        "- Artículo: el texto colocado en un <div> junto a una imagen ya no se pierde.\n" +
        "\n" +
        "- Favicons: fuente «en directo» por defecto (solo se contacta a los sitios seguidos); el agregador de Google pasa a ser una elección explícita, con un mensaje bajo la opción.\n" +
        "\n" +
        "- Estrella: con dos cuentas del mismo servicio, la retirada de un «Read later» va a la cuenta propietaria del canal en lugar de la primera del servicio, y el icono de la pantalla del artículo ya no queda encendido tras una retirada.\n" +
        "\n" +
        "- Canales locales: el cuerpo ya no se almacena dos veces (summary y content); la carpeta de miniaturas se lista una sola vez por sincronización.\n" +
        "\n" +
        "- Búsqueda: una entrada demasiado corta o la cruz vacían los resultados antiguos, y una búsqueda en vuelo se cancela al cambiar el ámbito o el filtro.\n" +
        "\n" +
        "- Rendimiento: abrir un artículo ya solo relee los contadores de no leídos (dos consultas en lugar de ocho), y «cola no vacía» se pregunta en una consulta.\n" +
        "\n" +
        "- Diario de cambios: la cabecera de una versión muestra la fecha y la hora de su último cambio, como se anunció."
    ),
    "2026-12-04|01:35|Barres de titre à 54 dp" to ChangelogTranslation(
    "Barras de título a 54 dp",
    "El espacio entre la barra de estado y la parte superior del título baja a unos 19 dp (24 dp con la barra Material de 64 dp, 14 dp con los 44 dp de la 1.37), y el que hay entre el título y la lista o el contenido del artículo lo sigue."
    ),
    "2026-12-04|01:35|Journal des modifications : recherche" to ChangelogTranslation(
    "Diario de cambios: búsqueda",
    "Un campo de búsqueda filtra los cambios por su título y su detalle, ignorando mayúsculas, y resalta el término encontrado; el recuento lo sigue y la lista vuelve arriba en cada búsqueda."
    ),
    "2026-12-04|01:35|Menu : version sans la date de build" to ChangelogTranslation(
    "Menú: versión sin la fecha de compilación",
    "El pie del menú ya solo muestra «v1.38» (la fecha de compilación sigue en la pantalla Acerca de); el número sigue abriendo el registro de cambios."
    ),
    "2026-12-04|01:35|Recherche : nombre total de résultats" to ChangelogTranslation(
    "Búsqueda: número total de resultados",
    "La pantalla Búsqueda muestra el número total de resultados (un recuento sobre el mismo predicado) en lugar de «200+ … desplázate»; la lista sigue cargándose por páginas de 200 al desplazarse, y el contador sigue el ojo «no leídos»."
    ),
    "2026-12-04|01:35|Vue compacte : favicon plus petit" to ChangelogTranslation(
    "Vista compacta: favicon más pequeño",
    "El favicon pasa de 24 a 20 dp en la vista compacta; la zona pulsable sigue en 28 dp."
    ),
    "2026-12-04|01:21|Marges et ascenseurs harmonisés, double appui réparé" to ChangelogTranslation(
    "Márgenes y barras de desplazamiento armonizados, doble pulsación reparada",
    "- Bordes de pantalla: los márgenes exteriores se reducen a la mitad - filas de artículos (12 a 6 dp, revista 8 a 4 dp), página del artículo (16 a 8 dp), Búsqueda, Duplicados, Ajustes, Estadísticas, Copia de seguridad, Acerca de, Cuenta y panel lateral (16 a 8 dp, 12 a 6 dp, 24 a 12 dp).\n" +
        "\n" +
        "- Barras de desplazamiento: todas con el mismo patrón (3 dp de ancho, a 1,5 dp del borde de la pantalla) - la de Estadísticas, más gruesa (4 dp), queda alineada. Las páginas Acerca de, Copia de seguridad y Duplicados reciben una.\n" +
        "\n" +
        "- La vista de lista conserva el margen interno de su componente Material (16 dp), no ajustable en esta versión.\n" +
        "\n" +
        "- Página del artículo: la doble pulsación recupera su acción (Readability por defecto). Desde Compose 1.12, la selección de texto tomaba la segunda pulsación para seleccionar la palabra, y su menú sustituía la acción. La doble pulsación sobre una imagen también conserva su acción (la pulsación simple abre el visor), y un dedo sobre un reproductor de vídeo le pertenece.\n" +
        "\n" +
        "- Selección de texto: una pulsación junto al menú lo cierra y retira la selección en un solo gesto (antes hacían falta dos), y la página ya no se refresca al hacerlo (se reconstruía para borrar la selección).\n" +
        "\n" +
        "- Enlaces: una pulsación larga sobre un enlace selecciona la palabra como en cualquier otro sitio; abría la dirección. El menú de selección ya no salta de sitio al aparecer.\n" +
        "\n" +
        "- Barras del sistema: nuevo ajuste (Ajustes → Pantalla → Barra de estado) para pintarla de negro o con el color de fondo. En automático, es negra cuando el teléfono tiene botones de navegación abajo, y toma el fondo de la aplicación con navegación por gestos. Con botones, la aplicación ya no pasa por debajo; con gestos, el aviso de sincronización sube para que la barra y las esquinas redondeadas no lo recorten.\n" +
        "\n" +
        "- Barras de título más bajas (44 dp en lugar de 64): el espacio entre la barra de estado y el título, y luego entre el título y la lista o el contenido del artículo, se reduce a la mitad.\n" +
        "\n" +
        "- Barra de progreso de sincronización: el doble de fina (3 dp), superpuesta justo bajo la barra de estado (quedaba oculta cuando la barra de estado es negra) y ya no baja el título durante la sincronización."
    ),
    "2026-12-03|22:29|Pile à jour : Android 17 (SDK 37), AGP 9, Compose 1.12" to ChangelogTranslation(
    "Pila al día: Android 17 (SDK 37), AGP 9, Compose 1.12",
    "- Compilación: Gradle 9.9.1, AGP 9.5.1, Kotlin proporcionado por AGP, Compose 1.12.1 (BOM 2026.09.00), Material3 1.4 y Room 2.8.5; `compileSdk`/`targetSdk` pasan de 34 a 37, `minSdk` sigue en 26.\n" +
        "\n" +
        "- Selección de texto: Compose 1.12 mostraba su propio menú («Copiar», «Leer en voz alta») en lugar de las acciones de la aplicación; se restablece el menú de PressIA (buscar en la app, buscar en Internet, traducir).\n" +
        "\n" +
        "- Verificado en pantalla: listas, artículo, Readability, búsqueda, ajustes, selección, visor, sincronización Feedly/Inoreader y el APK release (R8).\n" +
        "\n" +
        "- Auditoría del código: un HTML de artículo demasiado anidado ya no cierra la aplicación (profundidad limitada a 100 niveles, el resto se lee como texto plano); un fallo de escritura (disco lleno) se registra en el log en lugar de cerrar la app; la pasada de imágenes descarga por lotes de 200 en vez de lanzar una corrutina por imagen. La pantalla del artículo está dividida (bloques, reproductor, pantalla) y las pantallas secundarias en cuatro archivos."
    ),
    "2026-12-03|01:00|Fiabilité : recherche, synchronisation et marquages" to ChangelogTranslation(
    "Fiabilidad: búsqueda, sincronización y marcados",
    "- Búsqueda: índice FTS4 (título, autor, resumen, cuerpo) en lugar de un `LIKE` que releía el HTML de todos los artículos; los resultados llegan por páginas de 200, y una nueva entrada cancela la búsqueda anterior.\n" +
        "\n" +
        "- Sincronización: una respuesta de suscripciones **vacía** mientras el dispositivo conoce algunas se rechaza, en lugar de borrar todos los artículos, estrellas y «Read later» de la cuenta. Los fallos se nombran por cuenta (dos cuentas del mismo servicio ya no se confunden), y la primera conexión es más rápida (recuperación de tres flujos a la vez).\n" +
        "\n" +
        "- Leído/no leído: los marcados masivos ya no se pierden si una sincronización los cruza; desconectar una cuenta conserva los favoritos locales de los flujos aún seguidos (y el «Read later» de otro servicio en un flujo compartido).\n" +
        "\n" +
        "- Carpetas e importaciones de copia de seguridad pasan bajo el bloqueo de sincronización: se acabó la carpeta creada y luego sobrescrita por una pasada en curso.\n" +
        "\n" +
        "- Red: descargar una imagen, un flujo local o una página se detiene en seco cuando se cancela la operación (antes retenía el bloqueo de 20 a 90 s).\n" +
        "\n" +
        "- Artículo: el HTML se analiza fuera del hilo principal (apertura más fluida), el reproductor de YouTube ya no tiene acceso a los archivos del dispositivo, y un título anidado en una cita conserva su formato.\n" +
        "\n" +
        "- Estadísticas: los registros de más de tres años se van con las sincronizaciones.\n" +
        "\n" +
        "- Favicons: el recuento de iconos faltantes ya no se calcula en cada sincronización. Retiradas de paso: una bandera de sesión de Instapaper nunca releída, un contador de no leídos exportado para nada, campos de marcadores de Feedly ignorados por el servicio, y dos logs de conexión de Feedly que seguían hablando en release."
    ),
    "2026-12-02|20:41|Réglages : « Images hors-ligne » expliqué, et un article supprimé emporte ses images" to ChangelogTranslation(
    "Ajustes: «Imágenes sin conexión» explicado, y un artículo borrado se lleva sus imágenes",
    "- La precarga de imágenes (miniaturas y cuerpo de los artículos) se describe bajo su interruptor; desactivada, las imágenes solo llegan al mostrarse y quedan en caché, sin nada listo sin conexión para el resto.\n" +
        "\n" +
        "- Un artículo retirado de la base de datos (retención, artículo sin flujo, desuscripción, cuenta borrada) ya no deja su miniatura ni sus imágenes en el dispositivo: se van con él. El texto y el HTML ya eran la fila borrada."
    ),
    "2026-12-02|00:55|Audit 3 : flux fantôme, Read later partagé et compteurs" to ChangelogTranslation(
    "Auditoría 3: flujo fantasma, Read later compartido y contadores",
    "- Desuscripción del lado del servidor: un flujo solo se reasigna a otra cuenta si se **verifica** que esta lo sigue todavía; una verificación imposible conserva la fila para la siguiente pasada en lugar de borrar sus artículos y sus estrellas. Fin de los vaivenes entre dos cuentas del mismo servicio (y del VACUUM en cada pasada).\n" +
        "\n" +
        "- Estrella: un artículo «Read later» de un flujo que ya no se sigue por fin aparece con estrella en las listas y en el detalle, y su retirada va a la cuenta correcta en lugar de quedarse local.\n" +
        "\n" +
        "- «Read later»: el borrado de una recarga es propio del servicio — un flujo seguido por Feedly e Inoreader ya no pierde las marcas del otro, y la retirada de una estrella va al servicio que lleva el marcado. Las acciones aún en cola se releen **después** de la importación, en orden (la última gana).\n" +
        "\n" +
        "- Cola: «marcar todo como leído» ya no apunta a una cuenta ya caducada (retenía la fila y el aviso «enviando cambios» en cada pasada); dos filas del mismo milisegundo conservan su orden de inserción.\n" +
        "\n" +
        "- Lectura y estrella: el envío de la cola se hace fuera del bloqueo de los artículos; la sincronización y las imágenes ya no esperan la red.\n" +
        "\n" +
        "- Visor: la copia local (sin conexión) sigue mostrándose; un botón «ver imagen original», presente solo en pantalla completa, carga el original a petición y vuelve a la copia local si no está disponible.\n" +
        "\n" +
        "- Contadores: el título, el panel lateral y las insignias siguen una lectura al instante (instantánea actualizada) en lugar de esperar a la sincronización.\n" +
        "\n" +
        "- Credenciales de Inoreader: se validan antes de guardarse; un App ID/Key rechazado se anula y se conservan los anteriores, en lugar de romper todas las cuentas con un mensaje que culpaba al token.\n" +
        "\n" +
        "- Carpetas Inoreader/FreshRSS: el renombrado maneja nombres con «/» («TV / Films») sin crear una carpeta con el nombre equivocado.\n" +
        "\n" +
        "- Estadísticas: las ventanas de 7 y 30 días son en días naturales, sin desfase de una hora al cambiar la hora.\n" +
        "\n" +
        "- Favoritos: el mensaje vacío nombra la lista correcta (Inoreader, FreshRSS). Instapaper: la desconexión pide confirmación.\n" +
        "\n" +
        "- Flujo local reparado: se conservan los artículos, sus leídos y sus estrellas (reescritura de los identificadores) en lugar de volver a descargarlos desde cero.\n" +
        "\n" +
        "- Limpieza: se retira un registro de diagnóstico temporal."
    ),
    "2026-11-28|01:55|Session expirée : la synchro s'arrête, et la reconnexion n'en lance plus deux" to ChangelogTranslation(
    "Sesión caducada: la sincronización se detiene, y la reconexión ya no lanza dos",
    "- Cuenta desconectada: una vez recibido el rechazo, la pasada ya no sigue con las imágenes, el «Read later» y los favicons — se detiene en los artículos y el aviso anuncia la reconexión, en lugar de parecer continuar para nada.\n" +
        "\n" +
        "- Reconexión: la pasada en curso (lanzada con el token antiguo) se detiene antes de lanzar la nueva, que espera el bloqueo de sincronización; la pantalla Cuentas reabierta ya no lanza una tercera pasada encima."
    ),
    "2026-11-27|00:01|Audit 2 : file sans compteur d'essais, désabonnement multi-comptes" to ChangelogTranslation(
    "Auditoría 2: cola sin contador de intentos, desuscripción multicuenta",
    "- Cola de subida: se acabaron el contador de intentos y la purga al límite. Un rechazo explícito (4xx salvo 401/403/408) retira la fila de inmediato; red, cuota, sesión caducada y fallo del servidor (5xx) la dejan en cola para el reintento.\n" +
        "\n" +
        "- Desuscripción: el flujo se busca en **todos** los servicios; si lo siguen varias cuentas, un diálogo pregunta de cuáles retirarlo, y la fila (artículos, estrellas, leídos) queda en la cuenta superviviente. Borrar una cuenta reasigna igualmente los flujos que otro servicio sigue.\n" +
        "\n" +
        "- Ajustes: una sola escritura en DataStore por cambio (35 antes) y una sola instantánea al abrir (35 recogidas).\n" +
        "\n" +
        "- Retorno del sistema en un artículo: la misma protección que con la flecha (una salida por entrada), panel lateral cerrado antes.\n" +
        "\n" +
        "- Estrella: solo se releen las marcas, ya no el HTML (hasta 600 KB por pulsación).\n" +
        "\n" +
        "- Duplicados: ya no muestra la deshacer de un marcado hecho en otro sitio.\n" +
        "\n" +
        "- Caché: una sola medición para el total y el detalle."
    ),
    "2026-11-26|16:44|Accueil : le nombre de non-lus s'affiche jusqu'à 9999" to ChangelogTranslation(
    "Inicio: el número de no leídos se muestra hasta 9999",
    "- Las insignias de carpetas y flujos muestran el recuento real hasta 9.999 (y «9999+» por encima) en lugar de quedarse en «999+»."
    ),
    "2026-11-26|00:01|Réconciliation : non-lus Inoreader en IDs seuls, énumération Feedly bornée" to ChangelogTranslation(
    "Reconciliación: no leídos de Inoreader solo en IDs, enumeración de Feedly acotada",
    "- Inoreader y FreshRSS: la comprobación completa de no leídos usa `stream/items/ids` (200 identificadores por página) en lugar de `stream/contents` — la versión anterior descargaba los artículos enteros, HTML incluido, solo para quedarse con sus identificadores (913 no leídos: ~20 s y varios megabytes).\n" +
        "\n" +
        "- Feedly: la enumeración de no leídos se limita a la ventana de autolectura del servicio (31 días), lo que reduce el número de páginas sin arriesgar cerrar un no leído de 30 a 31 días. Cuando se alcanza el límite de 5.000 identificadores, la enumeración queda parcial y ningún artículo pasa a leído (el registro lo indica) — el delta conserva su papel."
    ),
    "2026-11-26|01:30|Audit : file de synchro, Readability, recherche et sauvegarde" to ChangelogTranslation(
    "Auditoría: cola de sincronización, Readability, búsqueda y copia de seguridad",
    "- Cola de subida: solo los rechazos definitivos consumen el contador de intentos; las filas en el límite se purgan y los contadores de reconciliación y de «Read later» las ignoran. Tres cortes de red ya no congelan la reconciliación para siempre.\n" +
        "\n" +
        "- Readability: un aviso corto (120–199 caracteres) vuelve a ser un bloqueo; la regla de página conserva ambos límites (bytes y texto), se acabó el cuerpo vacío en caché.\n" +
        "\n" +
        "- Búsqueda: la deshacer vuelve para el menú de pulsación larga y el cambio del ojo; la normalización de apóstrofos solo se aplica si la entrada contiene uno (se acabó copiar todo el HTML en la búsqueda de texto completo).\n" +
        "\n" +
        "- Copia de seguridad: la importación ya no se puede cancelar y los botones se desactivan; la copia automática conserva los leídos sin fecha, limita «sin límite» a 12 meses y restablece las protecciones incluso cuando la importación falla (con registro); los ajustes se restauran en una sola escritura; una entrada sin identificador se ignora.\n" +
        "\n" +
        "- Cuentas: mover un flujo de Feedly conserva sus otras colecciones; Feedly, Inoreader, FreshRSS e Instapaper tienen un tiempo límite total; un fallo del GET del token CSRF ya no es una escritura sin token.\n" +
        "\n" +
        "- Flujos locales: `description` y `content:encoded` ya no se concatenan. Interfaz: Duplicados se actualiza al marcar como leído, Favoritos también valida la carpeta, el aviso de movimiento ya no miente, el panel lateral ya no lee cinco estados sin usar.\n" +
        "\n" +
        "- Pruebas: cola de intentos, aviso corto, descripción + contenido, colecciones de Feedly, apóstrofos, límite de 12 meses."
    ),
    "2026-11-25|23:43|Recherche : apostrophes et « tout marquer lu » après une nouvelle recherche" to ChangelogTranslation(
    "Búsqueda: apóstrofos y «marcar todo como leído» tras una nueva búsqueda",
    "- Búsqueda: el apóstrofo tipográfico (`’`, el de los flujos) y el recto (`'`, el del teclado) valen igual — «l'Asus» encuentra «l’Asus» en lugar de cero resultados. Las columnas se normalizan en las dos consultas de búsqueda.\n" +
        "\n" +
        "- Tras «marcar todo como leído» en una búsqueda, una nueva búsqueda vuelve a ofrecer «marcar todos los resultados como leídos»: la deshacer de la anterior ya no deja la barra bloqueada en «Deshacer»."
    ),
    "2026-11-25|23:27|Audit : articles courts, Instapaper, copie automatique et APK allégé" to ChangelogTranslation(
    "Auditoría: artículos cortos, Instapaper, copia automática y APK más ligero",
    "- Readability: un artículo corto (menos de 120 caracteres extraídos) o que hable de Cloudflare, un captcha o un acceso denegado ya no se declara «sitio protegido»; el extracto corto sigue siendo utilizable y ya no se vuelve a descargar en cada apertura.\n" +
        "\n" +
        "- Instapaper: un fallo de red ya no se anuncia como una contraseña incorrecta («Conexión imposible: comprueba la red»).\n" +
        "\n" +
        "- Copia automática: los leídos guardados se detienen en la «Duración del historial sin favoritos» (los favoritos quedan sin límite), el JSON es compacto, y la copia ya no se reescribe cuando nada ha cambiado.\n" +
        "\n" +
        "- Búsqueda: la deshacer ya no aparece para un marcado hecho en otro sitio. Favoritos: un flujo desuscrito devuelve el ámbito a «Todos los artículos» en lugar de una lista vacía. Mover un flujo: una carpeta desaparecida entretanto se señala como rechazada, no como un éxito.\n" +
        "\n" +
        "- Providers: las cancelaciones ya no se las tragan los respaldos de no leídos y «Read later».\n" +
        "\n" +
        "- Build: R8 por fin reduce el código de la aplicación (`-keepnames` en lugar de `-keep`); el APK release es más pequeño. Limpieza: parámetro `categoryId` muerto de `syncDown`, dos comentarios obsoletos."
    ),
    "2026-11-25|01:19|Audit complet : extraction, flux locaux, synchro et import corrigés" to ChangelogTranslation(
    "Auditoría completa: extracción, flujos locales, sincronización e importación corregidos",
    "- Artículo: la extracción de Readability vuelve a funcionar cuando el servidor no anuncia charset (frandroid, numerama, debian…); el cuerpo del artículo anterior ya no se queda bajo el título del nuevo durante un deslizamiento; con «solo no leídos», el deslizamiento conserva sus vecinos y ya no devuelve a la lista.\n" +
        "\n" +
        "- Sincronización: actualizar durante una pasada ya no la cancela; un perfil de Feedly inaccesible se señala como un fallo (se acabó el «terminado» vacío); los clientes en la nube y los flujos locales tienen un tiempo límite total; el «Read later» se recarga por servicio (dos cuentas del mismo servicio ya no se borran mutuamente); la reconciliación ya no relee todos los no leídos en cada lote; un leído o una estrella puestos durante una reimportación ya no se sobrescriben.\n" +
        "\n" +
        "- Flujos y cuentas: una URL local no válida ya no detiene la sincronización de todos los flujos; se retiene el identificador que devuelve el quickadd de Inoreader; una carpeta fusionada ya no se renombra a medias.\n" +
        "\n" +
        "- Datos: importación de copia de seguridad transaccional; las estadísticas del dispositivo ya no quedan ocultas por un `stats_since` importado solo; Instapaper se desconecta de verdad (cookie del host); las imágenes panorámicas se submuestrean (se acabó el bitmap de 29 MB).\n" +
        "\n" +
        "- Build: renombrado de APK por variante (una compilación debug ya no fabrica un release falso); se lee `local.properties` para las credenciales OAuth.\n" +
        "\n" +
        "- Interfaz: la lista ya no se recompone con cada fotograma de desplazamiento; la exportación e importación OPML pasan fuera del hilo principal. Se eliminan `ReadingTimer` y dos consultas DAO sin usar."
    ),
    "2026-11-25|00:57|Titre sur 3 lignes en vue compacte" to ChangelogTranslation(
    "Título en 3 líneas en vista compacta",
    "- Ajustes → Listas de artículos: un interruptor «Título en 3 líneas (vista compacta)» deja que el título de los artículos se extienda por tres líneas en lugar de dos; las demás vistas no cambian."
    ),
    "2026-11-25|00:57|Écran noir après un retour d'article trop rapide" to ChangelogTranslation(
    "Pantalla negra tras volver de un artículo demasiado rápido",
    "- Un artículo solo se saca de la pila una vez: dos retornos seguidos (rueda muy rápida, deslizamientos en ráfaga) sacaban el artículo y luego la lista bajo él, y la pantalla quedaba negra hasta reiniciar la aplicación. Una pila de navegación vacía ahora reabre la página de inicio."
    ),
    "2026-11-25|00:57|Readability : Puissance Nintendo et News fr" to ChangelogTranslation(
    "Readability: Puissance Nintendo y News fr",
    "- Puissance Nintendo: la extracción devolvía el panel de inicio de sesión (10 <p> cortos, oculto por CSS) en lugar del artículo; el cuerpo, escrito en <div> desnudos, ahora se reconoce y los comentarios al final del artículo se descartan.\n" +
        "\n" +
        "- News fr (foros logic-sunrise): lo que se extraía era una respuesta del hilo, más larga que el tema; manda el primer mensaje del hilo, y su texto sin párrafos se muestra igualmente."
    ),
    "2026-11-25|00:57|Un geste d'article, un seul axe" to ChangelogTranslation(
    "Un gesto de artículo, un solo eje",
    "- Cuando empieza un deslizamiento izquierda/derecha: el contenido ya no sube y baja durante el gesto, y el deslizamiento arriba/abajo ya no se dispara a la vez (y al revés). Un gesto diagonal sigue el eje dominante."
    ),
    "2026-11-25|00:57|Journal : une seule date et heure par version" to ChangelogTranslation(
    "Registro de cambios: una sola fecha y hora por versión",
    "- La fecha y la hora de una versión se muestran una vez, junto a su número (la de su último cambio); las líneas de cambios ya no las llevan, lo que deja todo el ancho al texto."
    ),
    "2026-11-24|00:53|Audit : comptes, imports, synchronisation et recherche de sélection" to ChangelogTranslation(
    "Auditoría: cuentas, importaciones, sincronización y búsqueda desde la selección",
    "- Artículo: el menú de selección de texto ofrece «Buscar en la aplicación» — la biblioteca local, en el flujo del artículo, lanzada al instante.\n" +
        "\n" +
        "- Cuentas: borrar una cuenta ya no destruye un flujo compartido con otra cuenta del mismo servicio (artículos y estrellas locales conservados) y solo las imágenes de los artículos borrados salen de la caché — los demás flujos conservan sus imágenes sin conexión. Una cuenta reconectada recupera su lista «Read later», y un token que ya pertenece a otra cuenta del servicio se rechaza aunque el identificador guardado estuviera vacío.\n" +
        "\n" +
        "- Copia de seguridad: la importación lee el archivo elegido con un límite (20 MB, fuera del hilo principal) — un archivo malo ya no cierra la aplicación; el OPML respeta el charset declarado por el archivo; la reparación de un flujo local se hace en una transacción y el fallo de escritura de la copia automática se registra.\n" +
        "\n" +
        "- Sincronización: una continuación cíclica (servidor autoalojado) ya no hace entrar en bucle «marcar todo como leído» ni la reconciliación; una lista «Read later» truncada por el límite de páginas ya no se anuncia como completa; el total de Inoreader ya no cuenta las carpetas por duplicado; el envío de la cola relee una página en lugar de toda la cola y consulta la base una vez por flujo.\n" +
        "\n" +
        "- Interfaz: Favoritos tiene su propio contador de paginación (desplazar los favoritos ya no carga el flujo principal entero), solo un vídeo puede reproducirse a la vez, las credenciales de Inoreader se muestran de verdad tras guardarse, el cuerpo del artículo ya no se recompone con cada fotograma de deslizamiento, y todas las barras de desplazamiento pasan por el mismo dibujo (se elimina el duplicado).\n" +
        "\n" +
        "- Ajustes: un DataStore corrupto se sustituye en lugar de hacer fallar cada arranque; la sonda de Feedly espacia y detiene sus intentos; la reprogramación de la sincronización en segundo plano e Instapaper ya no pierden una cancelación en silencio.\n" +
        "\n" +
        "- Pruebas: lotes de HTML, orden de las opciones de ámbito, extensión de imagen copiada, token de Feedly plausible, importación de suscripciones tolerante."
    ),
    "2026-11-23|23:44|Audit : synchronisation, lecture et réseau corrigés" to ChangelogTranslation(
    "Auditoría: sincronización, lectura y red corregidos",
    "- Sincronización: la renovación del token de Inoreader está serializada (los 401 paralelos reutilizan el mismo token), la fecha de última sincronización ya no avanza cuando una cuenta ha fallado, y las suscripciones de una primera carga se sustituyen en una transacción.\n" +
        "\n" +
        "- Datos pesados: el HTML se relee por lotes dimensionados (borrado de un flujo, conservación de Readability, pasada de imágenes), en lugar de 200 a 500 cuerpos de 300 KB que saturaban la ventana de cursor de Android.\n" +
        "\n" +
        "- Búsqueda: «marcar todos los resultados como leídos» abarca toda la búsqueda, no solo las páginas cargadas en pantalla.\n" +
        "\n" +
        "- Ajustes: una sincronización en segundo plano restaurada se reprograma de inmediato, y un cambio de frecuencia se aplica sin esperar a que termine el plazo anterior.\n" +
        "\n" +
        "- Conexión: sustituir un token levanta «sesión caducada», las credenciales de Inoreader introducidas se aplican también al worker en segundo plano, y el retorno OAuth solo acepta Feedly e Inoreader.\n" +
        "\n" +
        "- Lectura: una rotación ya no cuenta una segunda visita (se conservan la hora de llegada y el tiempo ya leído, actualización sin acortar nunca la visita).\n" +
        "\n" +
        "- Red: se respeta el charset declarado por un flujo, una entrada malformada ya no se lleva todo el flujo, la paginación de «Read later» está limitada, y una imagen demasiado pesada libera su conexión.\n" +
        "\n" +
        "- Interfaz: el registro y los ajustes comparten una sola barra de desplazamiento. El renombrado de APK ya no copia un archivo tras una compilación rota."
    ),
    "2026-11-22|00:12|Session expirée annoncée tôt, et comptes à égalité" to ChangelogTranslation(
    "Sesión caducada anunciada antes, y cuentas en igualdad",
    "- Sesión caducada: con una sola cuenta conectada, el aviso lo indica desde el inicio de la sincronización (y desde el rechazo recibido, si cae por el camino) en lugar de esperar al mensaje final; el atajo «Reconectar» está ahí enseguida. El aviso ya no se cierra solo: permanece mientras la sesión no se restablezca, y vuelve en las pantallas de contenido si se cerró para abrir la página de inicio de sesión.\n" +
        "\n" +
        "- Varias cuentas: el anuncio espera al final de la sincronización de las demás (sus pasos desfilan en el mismo aviso), y luego queda mostrado de la misma forma.\n" +
        "\n" +
        "- Cuentas en igualdad: se acabaron la «cuenta activa» y el botón de opción en la pantalla Cuentas — cada cuenta muestra su número de flujos y todas se sincronizan en cada pasada. Desaparece la frase «la cuenta activa es la que se sincroniza primero» (era falsa: las cuentas salen en paralelo). Se retiran el ajuste interno `active_account` y el código muerto que lo acompañaba; el respaldo histórico provider/token sigue en manos de la primera cuenta."
    ),
    "2026-11-21|00:47|Audit : sécurité des connexions, données des comptes et confort de lecture" to ChangelogTranslation(
    "Auditoría: seguridad de las conexiones, datos de las cuentas y comodidad de lectura",
    "- Conexión: se acabó la cookie de sesión de Inoreader en los registros, y la cabecera de la cuenta va enmascarada; las páginas de inicio de sesión solo cargan web (ni archivo, ni intent, ni javascript:), el retorno OAuth funciona como antes.\n" +
        "\n" +
        "- Búsqueda: «%» y «_» se buscan como texto; la estrella aparece y se retira en los resultados.\n" +
        "\n" +
        "- Flujos locales: una entrada sin fecha sigue sin fecha, Atom retiene el enlace «alternate», una página HTML que responde 200 se señala como flujo no válido, y los artículos se escriben por lotes (se acabó el límite global entre flujos).\n" +
        "\n" +
        "- Historial: la paginación ya no descarta la página que cruza la ventana — un flujo de Inoreader o FreshRSS podía llegar vacío.\n" +
        "\n" +
        "- «Leer más tarde»: una lista vaciada en la cuenta retira las marcas locales, incluso para los flujos que ya no se siguen; borrar una cuenta ya no borra las de la cuenta gemela del mismo servicio.\n" +
        "\n" +
        "- Suscripciones: un flujo seguido por dos cuentas del mismo servicio mantiene un propietario estable y se desuscribe en todas las que lo siguen; el alta y la baja pasan bajo el bloqueo de sincronización.\n" +
        "\n" +
        "- Lectura sin conexión: un envío fallido (cuota, red) ya no hace reabrir los artículos leídos en la siguiente descarga.\n" +
        "\n" +
        "- Artículo: cronómetro acreditado al artículo correcto, bloques de vídeo propios de cada artículo, una extracción terminada durante un deslizamiento ya no sobrescribe la pantalla, análisis del texto fuera del hilo principal.\n" +
        "\n" +
        "- Carpetas: renombrar una carpeta fusionada funciona de verdad; crear un nombre existente la reutiliza; desconexión limpiada en una transacción, sincronización en curso esperada.\n" +
        "\n" +
        "- Comodidad: Favoritos conserva su conjunto al arrancar, vecinos de deslizamiento correctos, «Vaciar la caché» confirmado, cursores de Ajustes guardados al soltar, sonda de Inoreader espaciada y acotada.\n" +
        "\n" +
        "- Copias de seguridad: copia automática bajo bloqueo y anti-resurrección, formato no entero rechazado, preferencias del dispositivo nunca restauradas, decisión de restauración probada; miniaturas perdidas nombradas; OPML sin caracteres de control.\n" +
        "\n" +
        "- Build: wrapper real de Gradle, dos dependencias sin usar y dos preferencias muertas eliminadas."
    ),
    "2026-11-18|16:58|Synchronisation en arrière-plan, sans ouvrir l'application" to ChangelogTranslation(
    "Sincronización en segundo plano, sin abrir la aplicación",
    "- Ajustes → «Sincronización en segundo plano»: un control de 0 (desactivada, por defecto) a 24 horas, para una pasada automática con la aplicación cerrada — los mismos artículos, imágenes y «Read later» que el botón, sin nada en pantalla. Android decide el momento exacto, y la pasada se salta si una sincronización terminó bien hace menos del intervalo elegido.\n" +
        "\n" +
        "- «Solo Wi-Fi» se aplica también a estas pasadas: fuera de Wi-Fi, esperan a la red.\n" +
        "\n" +
        "- El tiempo de lectura de las estadísticas ahora solo cuenta la aplicación en primer plano: se detiene en cuanto se abre Chrome (o se apaga la pantalla, o se pasa a otra aplicación) y se reanuda al volver al artículo. Un ida y vuelta sigue siendo una sola lectura, pero su tiempo — antes contado entero, navegador y noche con la pantalla apagada incluidos — ya no se infla."
    ),
    "2026-11-18|00:26|Liste sans plantage, et balayages haut/bas qui se voient dans un article" to ChangelogTranslation(
    "Lista sin fallos, y deslizamientos arriba/abajo que se ven en un artículo",
    "- Las listas ya no leen el texto de los artículos: solo la información mostrada (título, fuente, fecha, imagen, leído/no leído, estrella). Una página de 200 artículos llevaba las dos versiones del texto, y la memoria de lectura de Android (unos 2 MB) se desbordaba: la fila que ya no cabía era ilegible y la aplicación se cerraba. La pantalla del artículo, por su parte, relee el texto completo por su identificador, como antes.\n" +
        "\n" +
        "- Efecto secundario bienvenido: la lista se abre más rápido y ocupa menos memoria, ya que los textos de los artículos ya no se cargan para nada.\n" +
        "\n" +
        "- En un artículo, los deslizamientos arriba y abajo llevan la página con el dedo, como los deslizamientos horizontales: se ve que el gesto va a hacer algo antes de soltar. El icono de lo que se va a activar aparece durante el gesto, en las cuatro direcciones: oscuro mientras el recorrido es demasiado corto, en color de acento en cuanto soltar actúe. El umbral es de 300 px para arriba y abajo, 120 px para izquierda y derecha.\n" +
        "\n" +
        "- Sobre texto seleccionado, una pulsación junto al menú lo cierra; la siguiente pulsación retira la selección, sin tener que tocar las asas."
    ),
    "2026-11-17|23:30|Article complet, et flèche « descendre » jusqu'au plus ancien non lu" to ChangelogTranslation(
    "Artículo completo, y flecha «abajo» hasta el no leído más antiguo",
    "- La extracción ya no toma una columna de «últimos artículos» por el cuerpo: se descartan los bloques cuyo texto es más de la mitad enlaces. En MacGeneration, el artículo de la encuesta de AirPods mostraba la lista de títulos vecinos.\n" +
        "\n" +
        "- Cuando el contenedor elegido engloba el artículo y su columna lateral, es el artículo el que se conserva: la lista de últimos artículos ya no sigue al texto al final.\n" +
        "\n" +
        "- La flecha «abajo» alcanza el no leído más antiguo del flujo entero, y no solo de la página cargada: se piden las páginas siguientes mientras la base indique un no leído más antiguo. La segunda pulsación va hasta abajo del todo, la flecha de arriba siempre hasta arriba."
    ),
    "2026-11-17|22:12|Synchronisation : moins d'attente et moins de réseau" to ChangelogTranslation(
    "Sincronización: menos espera y menos red",
    "- Las cuentas y los flujos locales se sincronizan a la vez, el aprovisionamiento de flujos se hace de tres en tres y la reconciliación de estados leídos ya no se pone delante del resto. Un servidor que no responde ya no se reintenta (solo un 429 o un 5xx: esos respondieron).\n" +
        "\n" +
        "- La cabecera ya no vuelve a pedir un mes de artículos y su HTML: pide lo que haya podido cambiar desde la última sincronización, menos un día de margen. Un historial configurado más allá de un mes ya no pide a Feedly una fecha que rechaza (limitada a 31 días).\n" +
        "\n" +
        "- Leer varios artículos seguidos ya no dispara un envío de red por artículo: uno solo para todo el lote.\n" +
        "\n" +
        "- El barrido de miniaturas huérfanas solo se ejecuta una vez por sincronización, y su cálculo de nombres bajó de 2,8 s a 40 ms: las miniaturas ya descargadas conservan el mismo nombre.\n" +
        "\n" +
        "- Las imágenes se descargan en paralelo (la cola de OkHttp solo dejaba cinco peticiones por host), una miniatura ya no se lee entera en memoria (decodificación en flujo), y un JPEG ya no se escanea por su transparencia: no puede tenerla.\n" +
        "\n" +
        "- La reconciliación de estados leídos sigue los eventos de lectura de Feedly: una llamada en lugar de 12 a 15 páginas, con una comprobación completa cada seis horas. Un artículo leído en otro dispositivo ya no se escapa al paso cuando llega un artículo nuevo a la vez.\n" +
        "\n" +
        "- El marcado masivo sale por lotes de 500 identificadores en lugar de 100: cinco veces menos llamadas para «marcar todo como leído»."
    ),
    "2026-11-15|22:28|Flux et dossiers : ajout, désabonnement, ordre" to ChangelogTranslation(
    "Flujos y carpetas: alta, desuscripción, orden",
    "- Un icono «añadir un flujo» (logo RSS y «+») se une a la barra de Inicio, al menú de una carpeta y a la pantalla Cuentas. La ventana pide la URL y luego «Añadir en»: Local, o la cuenta deseada. Feedly, Inoreader y FreshRSS se suscriben de verdad — el flujo va a la cuenta antes de escribirse en el dispositivo — y «Desuscribirse», en el menú de un flujo, también lo retira de la cuenta, sin lo cual la siguiente sincronización lo traería de vuelta. La confirmación y el resultado nombran la cuenta; un rechazo no deja nada detrás.\n" +
        "\n" +
        "- La desuscripción se anuncia en el aviso inferior, paso a paso (retirada en la cuenta, luego borrado de los artículos y las imágenes del dispositivo).\n" +
        "\n" +
        "- «Subir» y «Bajar» siguen la lista mostrada, tanto flujos como carpetas: una carpeta fusionada (mismo nombre en dos cuentas) no se movía, o hacía saltar varias filas, y los flujos ocultos por el filtro «sin no leídos» ahora se saltan limpiamente. El orden de las carpetas va a Feedly; Inoreader no tiene."
    ),
    "2026-11-14|16:20|Synchronisation : file débloquée, comptes en échec nommés" to ChangelogTranslation(
    "Sincronización: cola desbloqueada, cuentas en fallo nombradas",
    "- Sin conexión, marcar artículos como leídos ya no intenta la red artículo por artículo (un envío agrupado, luego la cola.) Un error de red ya no hace recaer el envío a la unidad: solo un rechazo del servicio lo justifica.\n" +
        "\n" +
        "- Una cuenta cuya sesión está muerta ya no bloquea a las demás: sus acciones quedan en cola para la reconexión, la pasada continúa con las siguientes cuentas, y el aviso ofrece «Reconectar».\n" +
        "\n" +
        "- Una cuenta en fallo (tiempo de espera agotado, DNS, HTTP 500) se nombra en el mensaje final en lugar de anunciar «Sincronización terminada».\n" +
        "\n" +
        "- Una sincronización sustituida (arrastre repetido hacia abajo, desconexión) ya no muestra «Error de sincronización: comprueba la conexión».\n" +
        "\n" +
        "- El registro de cuentas se escribe bajo bloqueo: una reconexión y una renovación de token simultáneas ya no pierden una de las dos."
    ),
    "2026-11-14|16:20|Données : transactions, index, mémoire" to ChangelogTranslation(
    "Datos: transacciones, índices, memoria",
    "- Las carpetas y suscripciones de una cuenta se sustituyen en una sola transacción: un proceso matado entre el borrado y la reinserción ya no deja una cuenta sin suscripciones ni flujos separados de sus carpetas.\n" +
        "\n" +
        "- Desuscribir un flujo y desconectar: el orden de los borrados ya no deja artículos huérfanos, y los artículos sin flujo se retiran al final de la sincronización.\n" +
        "\n" +
        "- Índices que faltaban añadidos (cola de sincronización, `imageUrl`): migración 9 → 10. La cola ya no se barre entera en cada lectura, y la limpieza de miniaturas ya no relee el HTML de los artículos.\n" +
        "\n" +
        "- Pasada de imágenes, pantalla Duplicados y restauración: las columnas pesadas se leen por lotes, y las listas de identificadores se dividen (límite de SQLite en Android antiguos).\n" +
        "\n" +
        "- La página de un artículo se analiza una vez en lugar de tres, y la elección del cuerpo se calcula en un recorrido: se acabó el O(n²) en páginas largas.\n" +
        "\n" +
        "- El artículo completo extraído y la fecha de paso a leído sobreviven a la resincronización: «pasados a leído sin abrir» ya no vuelve a cero y la extracción ya no hay que rehacerla."
    ),
    "2026-11-14|01:15|Inoreader : les non-lus de plus de 30 jours ne se referment plus" to ChangelogTranslation(
    "Inoreader: los no leídos de más de 30 días ya no se vuelven a cerrar",
    "Inoreader también barre los artículos no leídos: pasados 30 días, los marca como leídos por sí mismo, y su ayuda precisa que un artículo más antiguo sigue leído haga lo que haga. PressIA aplica por tanto el mismo límite que para Feedly (31 días): más allá, se conserva el estado local de los artículos ya conocidos y la reconciliación ya no los cierra. FreshRSS y los flujos locales, que no barren nada, quedan sin límite. El ajuste «Mantener no leído más allá de los 31 días» corta esta protección para los dos servicios; el servicio, por su parte, los da por leídos de todos modos — es la aplicación la que los mantiene no leídos."
    ),
    "2026-11-14|01:15|Supprimer un dossier le supprime aussi chez le compte" to ChangelogTranslation(
    "Borrar una carpeta también la borra en la cuenta",
    "La papelera de la carpeta solo tocaba las carpetas locales: una carpeta de una cuenta seguía en el servidor y volvía en la siguiente sincronización. Ahora va a la cuenta (Feedly borra la carpeta, Inoreader y FreshRSS retiran su etiqueta de cada flujo, y el servicio borra la que queda vacía). Los flujos siguen suscritos y vuelven a «Flujos sin carpeta». Un rechazo de la cuenta deja la carpeta en su sitio y lo dice."
    ),
    "2026-11-13|00:38|Dossiers : créés chez le compte, déplacements qui tiennent" to ChangelogTranslation(
    "Carpetas: creadas en la cuenta, movimientos que aguantan",
    "- Mover un flujo a una carpeta solo aguantaba hasta la siguiente sincronización, que reescribía su carpeta con lo que decía la cuenta: el movimiento va ahora al servicio (Feedly reescribe la suscripción, Inoreader y FreshRSS cambian la etiqueta), y un rechazo de la cuenta deja el flujo en su sitio con un mensaje. Una carpeta que solo existe en la aplicación se crea en la cuenta del primer flujo que se coloca dentro.\n" +
        "\n" +
        "- Crear una carpeta pregunta **en qué cuenta** debe vivir en cuanto hay elección, y allí se crea vacía (Feedly la conserva; Inoreader no conserva carpetas vacías, la recibe con el primer flujo colocado dentro); renombrarla va también a la cuenta. En «Mover a una carpeta», la cuenta se muestra pequeña bajo cada carpeta, en filas más apretadas."
    ),
    "2026-11-12|23:54|Flèche « descendre » : jusqu'au dernier article du flux" to ChangelogTranslation(
    "Flecha «abajo»: hasta el último artículo del flujo",
    "- La lista de artículos está paginada: la flecha de abajo se paraba en el último artículo cargado (200), y había que volver a pulsarla para cada página siguiente. Ahora pide las páginas al bajar y se posa en el último artículo del ámbito mostrado (carpeta, flujo, Favoritos, resultados de búsqueda). La parada en el último no leído sigue siendo la primera pulsación, salvo cuando ya no sigue ningún artículo leído. Hacia arriba, nada cambia: las páginas se añaden debajo, la parte superior de la lista ya es lo más reciente."
    ),
    "2026-11-12|23:21|Durée d'historique : les articles plus vieux partent vraiment" to ChangelogTranslation(
    "Duración del historial: los artículos más viejos se van de verdad",
    "- «Duración del historial sin favoritos» solo limitaba lo que la sincronización recuperaba: un artículo ya guardado se quedaba ahí indefinidamente, solo la cuota por flujo lo hacía salir. El ajuste es ahora un límite de retención: en cada sincronización, los artículos más antiguos que la ventana se borran de la aplicación (favoritos y «leer más tarde» conservados, como los artículos sin fecha). El texto de ayuda del ajuste lo dice."
    ),
    "2026-11-12|00:57|FreshRSS : serveur personnel pris en charge" to ChangelogTranslation(
    "FreshRSS: servidor personal admitido",
    "- Un tercer agregador: FreshRSS, autoalojado. Se conecta por la dirección de su servidor, un identificador y una contraseña (Cuentas → Conectar con un servidor FreshRSS), intercambiados por el token de su API Google Reader — que debe estar activa para el usuario; la contraseña no se conserva. Todo lo demás es común con Inoreader: carpetas, suscripciones, artículos, leído/no leído enviado, marcado masivo reversible, miniaturas e imágenes, reconciliación, sesión caducada señalada con vuelta a Cuentas. La estrella de PressIA escribe en los favoritos del servidor, y la pantalla Favoritos gana el conjunto «Favoritos - FreshRSS». Un servidor sin certificado se introduce con «http://» delante de la dirección."
    ),
    "2026-11-12|00:10|Recherche de l'écran À propos : termes surlignés" to ChangelogTranslation(
    "Búsqueda de la pantalla Acerca de: términos resaltados",
    "- La búsqueda retiene un tema en cuanto su título o su resumen contiene el término, y el término ahora está resaltado — todas sus apariciones, ignorando mayúsculas. Así se ve de un vistazo por qué está un tema, ya que la palabra a veces solo aparece al final del párrafo. El resaltado sigue el tema y el fondo elegido."
    ),
    "2026-11-12|00:02|Import et export OPML des flux locaux" to ChangelogTranslation(
    "Importación y exportación OPML de los flujos locales",
    "- La pantalla Copia de seguridad/Restauración importa y exporta un archivo OPML, el formato de intercambio de suscripciones RSS (Feedly, Inoreader, FreshRSS). Cada flujo del archivo se convierte en un flujo local, colocado en su carpeta — creada si hace falta — y su primera sincronización sigue a la importación. Un flujo ya suscrito — en una cuenta o en local, aunque esté escrito de otra forma — se deja tal cual y se cuenta, de modo que reimportar la exportación de un servicio conectado no crea duplicados. La exportación escribe los flujos locales agrupados por carpeta, con las entidades XML escapadas: las suscripciones de una cuenta no figuran en ella, ya que el servicio ya sabe exportarlas."
    ),
    "2026-11-11|23:36|Rappel de sauvegarde quand des réglages ont changé" to ChangelogTranslation(
    "Recordatorio de copia de seguridad cuando los ajustes han cambiado",
    "- Un diálogo «Piensa en hacer una copia de seguridad» aparece al arrancar cuando los ajustes han cambiado desde la última exportación o importación (o, en su defecto, desde la instalación), como máximo una vez al mes. Una instalación nueva no muestra nada: el estado del primer arranque sirve de referencia y el recordatorio espera un cambio real. La huella de los ajustes es propia del dispositivo (opciones guardadas, sin los tokens ni el estado de sesión); exportar o importar restablece la referencia, así que hacer una copia silencia el recordatorio."
    ),
    "2026-11-11|23:05|Journal des modifications : en-tête allégé" to ChangelogTranslation(
    "Registro de cambios: encabezado más ligero",
    "- La página se abre directamente en el recuento de cambios: se han quitado el título, la versión instalada con su fecha de compilación y el aviso «Toca el número de versión…». La versión sigue accesible donde se tocaba (parte inferior del cajón, pantalla Acerca de), y el recuento de cambios sigue siempre al principio de la página."
    ),
    "2026-11-11|23:05|Sauvegarde : un fichier d'un format plus récent est refusé" to ChangelogTranslation(
    "Copia de seguridad: se rechaza un archivo de formato más reciente",
    "- El archivo de copia de seguridad siempre ha llevado su versión de formato («backupVersion»), pero nadie la leía: una versión antigua de la aplicación restauraba un archivo reciente en silencio y de forma incompleta, ya que las secciones y los ajustes que no conocía simplemente se ignoraban. Ahora el formato se comprueba al abrirlo: más allá de lo que esta versión sabe leer, la importación se rechaza con un mensaje claro en lugar de aplicarse a medias, y ese mensaje nombra tanto la versión que escribió el archivo como la versión actual («copia de la versión 1.9 (formato 2); esta versión (1.6) no sabe leerla»). Un archivo sin ese campo se sigue aceptando (los anteriores al versionado valen la versión 1). La copia automática simplemente no se reimporta. Nada cambia para los archivos con el formato actual."
    ),
    "2026-11-11|23:05|Avertissements de compilation corrigés" to ChangelogTranslation(
    "Avisos de compilación corregidos",
    "- Se tratan los treinta avisos del compilador: iconos movidos a sus variantes «AutoMirrored» (flecha de volver, Readability, lista, deshacer, abrir en un navegador, mover a una carpeta) — se giran solos en lectura de derecha a izquierda —, `KeyboardOptions` construido con `autoCorrectEnabled`, `LocalLifecycleOwner` leído desde `lifecycle-runtime-compose` y opt-in declarado donde el código usa deliberadamente una API experimental (caché en disco de Coil, `flatMapLatest`). Se retira una condición que se había vuelto siempre verdadera en la pantalla completa de vídeo. Nada cambia en pantalla."
    ),
    "2026-11-11|23:05|Miniatures orphelines : nettoyage à chaque synchronisation" to ChangelogTranslation(
    "Miniaturas huérfanas: limpieza en cada sincronización",
    "- Los archivos de `filesDir/thumbs` que ningún artículo reclama (imagen del flujo sustituida, pasada de descarga interrumpida, artículo retirado fuera de las rutas que ya purgaban) se acumulaban hasta el siguiente exceso de cuota. `gcThumbs()` se ejecuta ahora al final de cada sincronización, una vez actualizada la tabla de artículos, y el registro dice cuántos archivos ha retirado. Medido en la primera pasada: 10 archivos."
    ),
    "2026-11-11|23:05|Suppression d'un compte : ses favoris partent avec lui" to ChangelogTranslation(
    "Eliminar una cuenta: sus favoritos se van con ella",
    "- Los artículos de la tabla «Read later» de una cuenta eliminada conservaban la marca del servicio: los de un flujo aún suscrito (otra cuenta, flujo local) seguían en «Todos los favoritos», y el conjunto del servicio desaparecía del selector por falta de cuenta — así que ya no eran alcanzables en ningún sitio. Ahora la eliminación de la cuenta borra la marca de su servicio (`clearLaterOf`). Verificado sobre una copia de la base: 20 favoritos → 18, los dos artículos de Inoreader retirados."
    ),
    "2026-11-11|23:05|Miniatures : les images transparentes gardent leur PNG" to ChangelogTranslation(
    "Miniaturas: las imágenes transparentes conservan su PNG",
    "- Una imagen cuyos píxeles son realmente transparentes (logos, ilustraciones) ahora se guarda en PNG en lugar de aplanarse sobre blanco en JPEG; las demás siguen en JPEG — una foto entregada en PNG RGBA opaco pesaría diez veces más. Las dos extensiones conviven en la caché (`<huella>.jpg` o `.png`): la búsqueda y la limpieza de huérfanas conocen ambas. Verificado en el emulador con un logo transparente servido en local: miniatura «.png» de 264 bytes; un PNG opaco del mismo lote sigue en «.jpg»."
    ),
    "2026-11-11|23:05|Balayage d'un article à l'autre : la suite des voisins se charge au besoin" to ChangelogTranslation(
    "Pasar de un artículo a otro: la continuación de los vecinos se carga cuando hace falta",
    "- Los vecinos del deslizamiento se detenían en el artículo 400 del ámbito mientras la lista muestra hasta 2000: pasado ese límite, el gesto anunciaba «no hay artículo más antiguo» y volvía a la lista. Al acercarse al final, se pide la continuación (400 identificadores más, la consulta solo lee los identificadores) hasta el tope de la lista. Nada cambia en los primeros artículos."
    ),
    "2026-11-11|23:05|Liste d'articles paginée : plus de plafond à 2000" to ChangelogTranslation(
    "Lista de artículos paginada: ya no hay tope en 2000",
    "- La lista carga ahora 200 artículos y luego la página siguiente al acercarse al final (flujo principal y Favoritos), en lugar de cargarlo todo de golpe hasta 2000. Una biblioteca grande se mantiene así en memoria por tramos, y el deslizamiento de un artículo a otro continúa hasta donde llega el ámbito. Cambiar de flujo, de filtro de no leídos o de conjunto de favoritos vuelve a empezar por la primera página."
    ),
    "2026-11-11|23:05|Vidéo : le lecteur ne se compose qu'à l'appui" to ChangelogTranslation(
    "Vídeo: el reproductor solo se compone al tocarlo",
    "El bloque de vídeo seguía dos lógicas: el iframe de YouTube componía desde el principio `YoutubePlayer` (con su propio estado de «reproducción iniciada» y su propio póster), mientras que un archivo multimedia esperaba el toque en `VideoPlayer`. Ahora `VideoPlayer` lleva el póster y el único estado de reproducción para los dos casos, y `YoutubePlayer` solo se compone —y por tanto la WebView y la página de inserción solo se crean— una vez tocado el bloque. Un vídeo que nadie mira ya no carga nada. El título bajo el vídeo sigue mostrándose antes del toque (abre YouTube), y su consulta es la misma que antes."
    ),
    "2026-11-11|01:37|Balayages haut et bas dans un article : action réglable, navigation par défaut" to ChangelogTranslation(
    "Deslizamientos arriba y abajo en un artículo: acción configurable, navegación por defecto",
    "- Al final de un artículo, un deslizamiento hacia arriba abre el artículo más antiguo; al principio, un deslizamiento hacia abajo abre el artículo más reciente. En el resto, el gesto sigue desplazando el artículo: solo cuenta una vez alcanzado el borde.\n" +
        "- Estos dos sentidos se ajustan como los deslizamientos izquierdo y derecho (Ajustes → Dentro de un artículo): artículo más antiguo, artículo más reciente, Favoritos, Leído/no leído, Compartir, Instapaper, Búsqueda o Ninguno. Sin artículo vecino en ese sentido, un mensaje lo dice y volver lleva a la lista, como con los deslizamientos izquierdo y derecho."
    ),
    "2026-11-11|01:11|Images : menu d'appui long (copier l'image), zoom au double appui dans la visionneuse" to ChangelogTranslation(
    "Imágenes: menú de pulsación larga (copiar la imagen), zoom con doble toque en el visor",
    "- Tanto en un artículo como en la imagen abierta a pantalla completa, una pulsación larga sobre una imagen abre un menú: «Copiar la imagen», «Compartir» y «Buscar en Internet» (Google Lens, que busca a partir de la imagen). «Copiar la imagen» pone la imagen en sí en el portapapeles, y «Compartir» envía el archivo de la imagen: se pega o se envía como una foto, sin pasar por su dirección. El toque simple sigue abriendo la imagen a pantalla completa, y el doble toque conserva su acción.\n" +
        "- Visor: el doble toque hace zoom (2,5×), un segundo doble toque lo reduce, y un doble toque mantenido y luego arrastrado ajusta el zoom con el dedo mientras no se suelte. El desplazamiento de una imagen ampliada sigue ahora al dedo: había que arrastrar cinco veces más a 5× (medido: 300 px de dedo = 300 px de imagen)."
    ),
    "2026-11-11|00:14|Inoreader : tout marquer lu réversible, étoile = « Read later », Favoris par compte" to ChangelogTranslation(
    "Inoreader: marcar todo como leído reversible, estrella = «Read later», favoritos por cuenta",
    "- «Marcar todo como leído» ya no usa el «marcar todo como leído» de la API de Inoreader: este último avanza el límite del flujo y el servicio se niega después a reabrir un artículo más antiguo, así que la anulación solo duraba hasta la siguiente sincronización. Los artículos no leídos del ámbito se marcan como leídos en el servidor por lotes: «Deshacer» (pastilla abajo o flecha de la barra) los reabre también en Inoreader, y las etiquetas cuestan una llamada por página de cola en lugar de una por artículo.\n" +
        "- Un artículo de Inoreader marcado como favorito se une a la tabla «Read later» de la cuenta (la etiqueta «starred», que el sitio de Inoreader llama «Read later»); quitarlo lo quita de allí, y la tabla se actualiza en la sincronización. Una estrella puesta en el sitio aparece por tanto en Favoritos, y al revés. Los favoritos de los flujos locales siguen siendo locales.\n" +
        "- El filtro de Favoritos distingue «Leer más tarde - Feedly» y «Leer más tarde - Inoreader»: cada tabla solo muestra los artículos de su cuenta, incluidos los de un flujo no suscrito. La entrada solo aparece si la cuenta está conectada, y desconectarla devuelve el filtro a «Todos los favoritos», que sigue siendo la unión de las estrellas de PressIA y de las tablas.\n" +
        "- La procedencia de la tabla se guarda con el artículo (actualización de la base): la siguiente sincronización reimporta una vez cada tabla para fijarla."
    ),
    "2026-11-10|14:14|Téléchargement des images : le compteur avance même quand une image échoue" to ChangelogTranslation(
    "Descarga de imágenes: el contador avanza aunque falle una imagen",
    "- Sincronización, paso «Descarga de las imágenes… n/total»: el contador solo avanzaba con las imágenes correctas. Se quedaba por tanto congelado en el número de aciertos («42/78») mientras las imágenes restantes agotaban su tiempo de espera (30 s cada una, seis a la vez) — la sincronización parecía bloqueada cuando en realidad avanzaba. Ahora cada imagen terminada cuenta, fallo incluido, y el contador siempre llega al total; las imágenes no recuperadas se siguen anunciando al final de la sincronización, con su detalle. Tiempo de espera ajustado: 5 s cuando la imagen no responde, 20 s en total cuando responde pero baja despacio. El total, por su parte, es normal: cuenta imágenes (una o dos por artículo), no artículos."
    ),
    "2026-11-10|02:12|Délai de bascule réglable, progression des marquages groupés, version 1.x" to ChangelogTranslation(
    "Retardo de cambio ajustable, progreso de los marcados masivos, versión 1.x",
    "- Modo automático: el retardo de cambio pasa a ser un ajuste (1 a 20 s, 3 s por defecto, en lugar de 5 s fijos). Como el umbral, se aplica en cuanto se modifica — el escucha del sensor solo se registraba una vez y conservaba el valor antiguo hasta reiniciar.\n" +
        "- Marcado masivo que va artículo por artículo (anulación de un «marcar todo como leído», cuenta sin marcado masivo, favoritos excluidos): una barra en la parte inferior muestra el envío al servidor a partir de 10 artículos, una etapa por cuenta (Feedly, Inoreader). No vuelve a cero si se anula durante el envío, y los marcados aún no enviados se cancelan — el servidor nunca los ve.\n" +
        "- Versión: el número avanza ahora por versión menor (1.1, 1.2…) en lugar del parche 1.0.x."
    ),
    "2026-11-10|00:55|Menu de sélection au bon endroit, recherche complète, échecs de synchro détaillés" to ChangelogTranslation(
    "Menú de selección en su sitio, búsqueda completa, fallos de sincronización detallados",
    "- Menú de selección: separación constante de 40 dp con el dedo, arriba cuando hay sitio, si no abajo — ya no cubre la línea tocada. Compose 1.7 proporciona un rectángulo de selección desplazado ~65 dp hacia arriba (medido en pantalla), de ahí un menú colocado varias líneas demasiado alto.\n" +
        "- El mismo menú (copiar, seleccionar todo, buscar, traducir) sirve también para Acerca de y el registro de cambios, cuyo texto pasa a ser seleccionable.\n" +
        "- Búsqueda: los resultados llegan por páginas de 200 al desplazarse (el recuento muestra «200+» mientras queden más); el estado (consulta, ámbito, opción) sobrevive a la apertura de un artículo; elegir un ámbito cierra el panel y relanza la búsqueda en curso; el ojo anuncia «Solo los no leídos» o «Todos los resultados»; tras un marcado masivo, «deshacer» sigue visible aunque los leídos estén ocultos y restablece la lista.\n" +
        "- Fin de sincronización: un fallo por cuenta (sesión caducada, cuota, red) se conserva y se nombra, y el botón «Ver el detalle» abre un diálogo que lista las cuentas en fallo y las imágenes no recuperadas.\n" +
        "- Encabezado de artículo: la cuenta (Feedly, Inoreader, Local) se muestra junto al nombre del flujo, en gris oscuro — el nombre del flujo sigue en color primario.\n" +
        "- Miniatura de artículo: se conserva la primera imagen adjunta (antes ganaba la última, al revés del flujo).\n" +
        "- Deslizamiento de artículo: la lista de vecinos está limitada a 400 identificadores, como los artículos fijados de la sesión.\n" +
        "- Se retira WorkManager: ya nada programa una sincronización (solo se ejecuta con la aplicación abierta)."
    ),
    "2026-11-09|00:05|Feedly sans plafond, images par priorité, extraction neutre" to ChangelogTranslation(
    "Feedly sin tope, imágenes por prioridad, extracción neutra",
    "- Feedly «marcar todo como leído»: la enumeración de los no leídos va hasta el final (ya no hay tope en 5000) — un flujo o la cuenta entera por encima dejaba los más antiguos sin leer en el servidor, reabiertos en la siguiente sincronización.\n" +
        "- Imágenes: la cola sigue la prioridad — artículo más reciente primero, su miniatura y luego las imágenes de su cuerpo — en lugar de todas las miniaturas y luego todos los cuerpos.\n" +
        "- Extracción Readability: ya no hay encabezado Referer «google.com» (no tenía motivo); el título de YouTube (oEmbed) pasa por el cliente compartido, con un tiempo de espera total en lugar de ninguno.\n" +
        "- Feedly: el identificador de cuenta se guarda en caché por token, ya no en un campo único que nunca se llenaba y habría mezclado dos cuentas."
    ),
    "2026-11-08|23:36|Images : détail des échecs, SVG, plafond de taille" to ChangelogTranslation(
    "Imágenes: detalle de los fallos, SVG, límite de tamaño",
    "- Fin de sincronización: «Imágenes no recuperadas: 3 imágenes» con un botón «Ver el detalle» — flujo, artículo, causa y dirección de cada imagen, lista desplazable con su indicador; tocar una dirección la copia (y el diálogo lo confirma). El aviso permanece 5 s cuando lleva este botón.\n" +
        "- Causa de cada fallo: código HTTP, tiempo agotado, host no encontrado, conexión cortada, imagen demasiado pesada, imagen vacía o ilegible.\n" +
        "- Los SVG se admiten: miniaturas, imágenes del cuerpo y favicons.\n" +
        "- Límite de 10 Mo en cualquier imagen (el cuerpo incluido) y tiempo total de 30 s: los originales de 30 Mo servidos por algunos CDN se cortan y se anuncian como «imagen demasiado pesada» en lugar de acabar en «tiempo agotado»."
    ),
    "2026-11-08|11:15|Inoreader : « tout marquer lu », jeton de renouvellement, À propos" to ChangelogTranslation(
    "Inoreader: «marcar todo como leído», token de renovación, Acerca de",
    "- «Marcar todo como leído» pasa ahora por el botón del sitio: marcado masivo en Inoreader, una llamada por flujo, toda la cuenta para la vista «Todos los artículos» — el servidor queda actualizado al instante.\n" +
        "- Renovación del token OAuth: el token de renovación devuelto por Inoreader siempre se recoge; sin token nuevo, el antiguo sigue siendo válido (RFC 6749).\n" +
        "- Acerca de: Inoreader aparece en la presentación y en las funcionalidades (marcado masivo, estado leído/no leído) con su límite — una anulación de marcado masivo sigue siendo local, el sitio no reabre un artículo más antiguo."
    ),
    "2026-11-08|10:30|Nommage des APK : PressIA-<version>-<type>-<date>.apk" to ChangelogTranslation(
    "Nombres de APK: PressIA-<version>-<tipo>-<fecha>.apk",
    "Los APK de debug y release llevan ahora un nombre explícito que incluye el número de versión, el tipo (debug/release) y la fecha de compilación (ej.: PressIA-1.0.49-release-20261108.apk). Implementado con la tarea renameApks enganchada a assemble* en build.gradle.kts."
    ),
    "2026-11-08|01:37|Thème auto sur la lumière, Réglages réorganisés, action Recherche, compte dans les menus" to ChangelogTranslation(
    "Tema automático según la luz, Ajustes reorganizados, acción Búsqueda, cuenta en los menús",
    "- Modo automático: con un sensor de luminosidad, el tema sigue la luz ambiente respecto a un umbral ajustable (Ajustes → Pantalla, 1 lux por defecto, control 0–200 lux con la luminosidad actual mostrada en directo): a ese valor o menos, oscuro; por encima, claro. Empieza oscuro hasta que el sensor hable, la primera lectura se aplica inmediatamente al arrancar, y los cambios siguientes esperan 5 segundos de condiciones estables en ambos sentidos — paso a oscuro y vuelta a claro. Sin sensor, se aplica el tema del sistema como antes.\n" +
        "- Ajustes: dos bloques claros, «Listas de artículos» y «Dentro de un artículo» — los iconos de acción de la pantalla de artículo se unen al segundo.\n" +
        "- Acción «Búsqueda» allí donde se elige una acción (botón de acceso directo, deslizamientos, doble toque, deslizamientos verticales); abre la búsqueda en el flujo del artículo, y el icono Búsqueda se añade en cabeza de los iconos de acción por defecto.\n" +
        "- Menú de pulsación larga de una carpeta, un flujo o un artículo: entrada «Búsqueda» con el ámbito de la fila; las entradas del menú de artículo llevan su icono (lupa, flechas arriba/abajo).\n" +
        "- La cuenta del flujo (o «Local») aparece en cabeza de estos menús y, en el artículo, pegada al nombre del flujo con «-», misma fuente y mismo color («Mediapart - Feedly») — solo cuando conviven varias cuentas o flujos locales; si no, la mención se oculta."
    ),
    "2026-11-08|00:24|Images : délai réseau ramené à 10 secondes" to ChangelogTranslation(
    "Imágenes: tiempo de red reducido a 10 segundos",
    "Las descargas de imágenes esperaban hasta 30 s (tiempo total) antes de abandonar: una sola imagen muerta retenía la pasada y la sincronización. Tanto las miniaturas (`ThumbStore`) como las imágenes del cuerpo y los favicons (cliente OkHttp de Coil) están ahora limitados a 10 s en conexión, lectura y total; una imagen que no responde se cuenta como fallo y su flujo se nombra en el mensaje de fin."
    ),
    "2026-11-08|00:15|Images en timeout : les flux concernés sont nommés, la synchro reste réussie" to ChangelogTranslation(
    "Imágenes con tiempo agotado: se nombran los flujos afectados, la sincronización sigue siendo correcta",
    "Una imagen que no llega (tiempo agotado, 404…) ya no hace que la sincronización cuente como fallo: habiendo pasado los artículos y el resto, la hora de última sincronización se actualiza con normalidad, y el mensaje final nombra los flujos a los que les falta una imagen («Imágenes no recuperadas: FrAndroid, …», cuatro nombres y luego «y N flujos más»). La pasada de imágenes en sí no bloquea: un error inesperado se señala sin interrumpir la sincronización."
    ),
    "2026-11-07|23:31|Vue liste : le bouton de raccourci reste à droite sur un article sans image" to ChangelogTranslation(
    "Vista de lista: el botón de acceso directo sigue a la derecha en un artículo sin imagen",
    "En un artículo sin imagen, la vista de lista desplazaba el círculo leído/no leído al hueco de la imagen y retiraba el botón de acceso directo del borde derecho. El hueco vacío muestra ahora el favicon del flujo (como las vistas de tarjeta y compacta) y el botón de acceso directo mantiene su posición a la derecha, sea cual sea el ajuste (leído/no leído, favoritos, compartir, Instapaper)."
    ),
    "2026-11-07|23:15|Réglages encadrés et note replacée ; la recherche suit la vue des articles" to ChangelogTranslation(
    "Ajustes enmarcados y nota reubicada; la búsqueda sigue la vista de los artículos",
    "- Cada ajuste está ahora en un fino borde, con su etiqueta, su opción y su explicación: la página se lee de un vistazo, sin confundir un interruptor con el párrafo vecino.\n" +
        "- La nota «Un solo ajuste de volumen…» abría en medio de los interruptores de sincronización; se ha subido bajo el título de su sección, donde anuncia el volumen y la frecuencia que se ajustan más abajo.\n" +
        "- Los resultados de la Búsqueda siguen la vista elegida en Ajustes (compacta, lista, tarjeta, revista) en lugar de estar siempre en lista."
    ),
    "2026-11-07|22:56|Liste d'articles : plus de fermeture sur un article au corps énorme (CursorWindow)" to ChangelogTranslation(
    "Lista de artículos: se acabaron los cierres por un artículo con un cuerpo enorme (CursorWindow)",
    "Android lee los resultados de SQLite en una ventana de unos 2 Mo: un solo artículo cuyo HTML superara ese tamaño volvía ilegible toda la consulta — «Couldn't read row 54, col 0 from CursorWindow» — y la aplicación se cerraba al mostrar la lista. El HTML está ahora limitado a 300 000 caracteres en la escritura (cuerpo del flujo y extracción Readability), y una migración recorta una vez los cuerpos ya guardados, para los teléfonos ya afectados."
    ),
    "2026-11-07|22:44|Un flux local déjà abonné est reconnu quelle que soit l'écriture de l'URL" to ChangelogTranslation(
    "Un flujo local ya suscrito se reconoce sea cual sea la forma de la URL",
    "La comparación se hacía sobre la URL exacta: la misma dirección introducida con «http://» en lugar de «https://», con o sin «www.», con una barra final de más o distinta capitalización, se aceptaba como un flujo nuevo — dos filas para un solo flujo, dos descargas y artículos duplicados en las listas. La clave de comparación (feedUrlKey) ignora el esquema, el «www.» inicial, las barras finales y la capitalización: «HTTP://MiniMachines.NET/Feed/» y «https://www.minimachines.net/feed» son el mismo flujo. El puerto, la ruta y los parámetros siguen en la clave (en minúsculas): dos flujos distintos de un mismo host siguen separados."
    ),
    "2026-11-07|22:27|Ajout d'un flux local dans un dossier fusionné : plus de plantage" to ChangelogTranslation(
    "Añadir un flujo local a una carpeta fusionada: se acabó el cuelgue",
    "La adición escribía la carpeta elegida tal cual en subscriptions.categoryId, mientras que una carpeta fusionada no tiene identificador en la base («merged:informatique»): la clave ajena rechazaba la escritura y la aplicación se cerraba (SQLiteConstraintException). La adición pasa ahora por el desplazamiento común (moveFeedsToFolder), que encuentra la carpeta real del flujo y la crea en local si solo existe en una cuenta; un identificador que ha dejado de existir simplemente ya no hace nada en lugar de tumbar la base."
    ),
    "2026-11-07|21:34|Accueil : espace sous le dernier flux ; flux local déjà abonné ; synchro locale nommée" to ChangelogTranslation(
    "Inicio: espacio bajo el último flujo; flujo local ya suscrito; sincronización local nombrada",
    "- Inicio: 72 dp de margen al final de la lista, el último flujo ya no pasa bajo los botones arriba/abajo.\n" +
        "- Añadir un flujo local: una URL ya suscrita ya no hace nada (ni desplazamiento de carpeta ni resincronización) y lo dice (toast en Cuentas, mensaje bajo el campo).\n" +
        "- Sincronización de flujos locales: el aviso nombra el flujo recibido sobre la marcha («Recepción de los artículos… (flujos locales 2/3: MiniMachines.net)») y muestra el número de imágenes descargadas, como para los agregadores.\n" +
        "- AGENTS.md: ruta completa del JDK 17 (la copia 17.0.20.1 ya no tiene javac)."
    ),
    "2026-11-07|16:15|Marquer lu : la file montante se vide enfin (réponses texte d'Inoreader)" to ChangelogTranslation(
    "Marcar como leído: la cola de subida por fin se vacía (respuestas de texto de Inoreader)",
    "Las dos llamadas de Inoreader que responden en texto plano — edit-tag («OK») y el token CSRF — estaban declaradas como String, y por tanto confiadas al convertidor JSON: cada envío de un leído fallaba con JsonDecodingException aunque el servidor hubiera aplicado bien el marcado. La fila se quedaba en la cola, reintentada en cada sincronización sin llegar nunca a término, y el leído local era retomado por la sincronización siguiente. edit-tag ya no devuelve nada (Unit) y el token CSRF se lee como texto; un fallo de envío ahora se registra en lugar de quedar mudo. Observado en directo en una sesión de cookie de Inoreader."
    ),
    "2026-11-07|00:21|Dossiers et date de synchro perdus à chaque relance (copie automatique)" to ChangelogTranslation(
    "Carpetas y fecha de sincronización perdidas en cada reinicio (copia automática)",
    "La copia automática se reimportaba en cada arranque en cuanto no había ni flujo local ni favorito — el caso de una cuenta Feedly sola. Como solo contiene las carpetas locales, cada flujo de la cuenta perdía su carpeta (todos caían en «Flujos sin carpeta») y la fecha de última sincronización volvía a «Nunca sincronizado»; la siguiente sincronización los volvía a colocar. Ahora solo se reimporta si la base está realmente vacía (ninguna suscripción, ningún favorito), y el archivo ya solo contiene los flujos locales."
    ),
    "2026-11-06|23:46|À propos à jour, journal plus large" to ChangelogTranslation(
    "Acerca de al día, registro más ancho",
    "La pantalla Acerca de acredita a DeepSeek 4.1 Flash e indica Android 8.0 (API 26) como mínimo. El resumen «Funcionalidades y reglas» se ha revisado y completado: sincronización a la frecuencia ajustada mientras la aplicación está abierta, formato y tablas del artículo, vídeos de YouTube e iframes que no son vídeo, deslizamiento que sigue la lista de donde se viene (Favoritos, Búsqueda, Duplicados), regla de Feedly de 31 días, copia de seguridad de Google, estadísticas, credenciales de Inoreader y flujos locales en HTTP. En el registro de cambios desaparece el número de cambios por versión y la columna de fecha se estrecha en favor del texto."
    ),
    "2026-11-06|23:31|Compose 1.7.8 et Material3 1.3.2 (plafond du SDK 34)" to ChangelogTranslation(
    "Compose 1.7.8 y Material3 1.3.2 (tope del SDK 34)",
    "Compose pasa de 1.7.4 a 1.7.8 (BOM 2025.03.01) y Material3 de 1.3.1 a 1.3.2, los iconos Material siguen en 1.7.8 (última versión publicada). Es el máximo compatible con compileSdk 34: Compose 1.8 exige el SDK 35, Compose 1.12 el SDK 37 y AGP 9.1. Kotlin, AGP, Gradle y targetSdk no cambian, de ahí que no se espere ningún cambio de comportamiento."
    ),
    "2026-11-06|22:58|File montante vidée jusqu'au bout, balayage Recherche et Doublons, plafonds" to ChangelogTranslation(
    "Cola de subida vaciada hasta el final, deslizamiento en Búsqueda y Duplicados, límites",
    "La cola de modificaciones pendientes ya no tiene tope de páginas: se envía hasta vaciarse (un gran marcado masivo ya no queda a tres cuartos pendiente). El deslizamiento de un artículo abierto desde Búsqueda o Duplicados sigue ahora la lista de esa pantalla, como los Favoritos. Los títulos de vídeos de YouTube se guardan en una caché limitada (200) en lugar de acumularse. Un flujo o una página cuyo tamaño anunciado supera el límite se rechaza antes incluso de descargarse. El registro de cambios ya solo se construye al abrir su página."
    ),
    "2026-11-06|22:18|Sauvegarde Google des données locales, balayage des favoris et nettoyages" to ChangelogTranslation(
    "Copia de seguridad de Google de los datos locales, deslizamiento de favoritos y limpiezas",
    "La copia de seguridad de Google conserva los tokens de cuenta pero ya no el contenido de los artículos: la base (HTML) y las miniaturas se excluyen, si no los 25 Mo de cuota hacían fallar la copia entera. Los flujos RSS locales, los favoritos de PressIA y los leídos de esos flujos se copian en un pequeño archivo (files/sauvegarde-auto.json), reescrito en cada paso a segundo plano y tras cada sincronización, luego reimportado en el primer arranque tras una restauración; los resortes de sincronización de la base antigua se ponen a cero, si no la primera pasada se consideraba «reciente» y se saltaba. El deslizamiento de un artículo abierto desde los Favoritos sigue ahora la lista de favoritos (volvía atrás en lugar de pasar al favorito siguiente). Limpiezas: dos enganches JavaScript muertos del reproductor de YouTube, cuatro métodos DAO sin llamador, tres dependencias Paging sin uso, identificador imposible para la carpeta vacía (NUL en lugar de cadena vacía), y readCapped movido a data/Bytes.kt. La restauración de un gran conjunto de favoritos se divide en paquetes de 500 (límite de variables SQLite de los Android antiguos)."
    ),
    "2026-11-06|19:37|Texte barré des articles" to ChangelogTranslation(
    "Texto tachado de los artículos",
    "El texto tachado se muestra como tal: etiquetas <s>, <del> y <strike> de los flujos, y estilo en línea line-through. Las dos líneas (subrayado y tachado) se combinan en el mismo rango."
    ),
    "2026-11-06|19:25|Soulignement des articles" to ChangelogTranslation(
    "Subrayado de los artículos",
    "El texto subrayado se muestra como tal: etiquetas <u> e <ins> de los flujos, y estilo en línea text-decoration: underline. El formato no corta la frase: es un rango del texto, como la negrita y la cursiva."
    ),
    "2026-11-06|10:44|Iframe non vidéo, tableaux lisibles et surlignage" to ChangelogTranslation(
    "Iframe que no es vídeo, tablas legibles y resaltado",
    "Un iframe de artículo ya no se toma por un vídeo: solo YouTube, Vimeo, Dailymotion y Twitch dan un reproductor, los demás (tarjeta de otro artículo, formulario, comentarios) se muestran como enlace. Una tabla tiene ahora una fila de encabezado con fondo más marcado y filas con fondo alterno. El resaltado de los artículos (etiqueta <mark>) se renderiza con el color del tema."
    ),
    "2026-11-06|08:04|Balises HTML des articles, extraction Next et échec Readability" to ChangelogTranslation(
    "Etiquetas HTML de los artículos, extracción de Next y fallo de Readability",
    "El HTML del flujo se muestra mejor: títulos (h1 a h6), negrita, cursiva, listas con viñetas, citas y pies de imagen tienen su estilo. Una tabla se perdía por completo, ahora se muestra en filas y columnas, encabezado incluido. Readability extrae el cuerpo de los artículos de Next sin mezclar los comentarios. Y cuando la extracción falla, el artículo sigue mostrándose en su versión del flujo RSS con un mensaje que explica por qué (protección del sitio o página inaccesible) - en lugar de sustituir el texto por un extracto truncado, y soltando la fijación de Readability."
    ),
    "2026-11-05|09:53|Plafond de taille pour les flux et les pages d'articles" to ChangelogTranslation(
    "Límite de tamaño para los flujos y las páginas de artículos",
    "Los cuerpos de flujo y las páginas de artículos se cargaban enteros en memoria, sin límite: ocho flujos consultados en paralelo, un servidor que responde un archivo o un cuerpo sin fin, y la sincronización moría en OutOfMemory. Ahora se aplica el mismo límite que a una miniatura - 5 Mo para un flujo, 8 Mo para una página de artículo - y un exceso es un fallo de recuperación, registrado para el flujo local afectado."
    ),
    "2026-11-05|08:42|Minuterie de synchronisation au premier plan" to ChangelogTranslation(
    "Temporizador de sincronización en primer plano",
    "Volver al primer plano resincronizaba, pero una aplicación dejada abierta en la misma pantalla tampoco se resincronizaba nunca: faltaba el temporizador. Mientras la pantalla está visible, un bucle duerme hasta el vencimiento del ajuste «Frecuencia de sincronización», luego pasa por la misma puerta (opción, fuentes y frescura verificadas de nuevo) y espera el final de la pasada. Se detiene cuando la aplicación pasa a segundo plano; con frecuencia «manual» no sincroniza, pero sigue atenta a un cambio de ajuste. Un intento fallido no se reintenta cada minuto."
    ),
    "2026-11-05|08:11|Synchronisation au retour dans l'application" to ChangelogTranslation(
    "Sincronización al volver a la aplicación",
    "La sincronización automática solo partía al crear la actividad: una aplicación dejada en segundo plano y luego reabierta (proceso aún vivo) nunca se resincronizaba, y «Última sincronización» podía datar del día anterior pese a un ajuste de diez minutos. Cada vuelta al primer plano pasa ahora por la misma puerta —opción y ventana de frescura verificadas de nuevo— y no cancela una sincronización ya en curso."
    ),
    "2026-11-05|00:55|Vidéo : un seul lecteur, celui du site ; le retour fonctionne" to ChangelogTranslation(
    "Vídeo: un solo reproductor, el del sitio; el retorno funciona",
    "El ajuste «Vídeos de YouTube» desaparece, y con él el reproductor propio: el vídeo se reproduce ahora en la página de inserción de YouTube, con sus propios controles (reproducción, barra de avance, calidad, subtítulos) —y ya no se pausa solo unos segundos después del inicio, lo que hacía la página de reproducción (su reproductor se cree invisible). Otro arreglo: cuando el vídeo se reproducía, la pulsación de Atrás se consumía antes de la aplicación —ya no salía del artículo, e incluso detenía la reproducción al pasar. La tecla vuelve ahora a la aplicación, tanto en pantalla completa como en el artículo: primero se cierra la pantalla completa, después se sale del artículo."
    ),
    "2026-11-04|08:58|Statistiques indexées, rafraîchissement allégé" to ChangelogTranslation(
    "Estadísticas indexadas, actualización más ligera",
    "«Pasados a leído sin abrir» buscaba, para cada artículo leído, un evento de lectura: la subconsulta recorría toda la tabla de eventos, una vez por artículo. Las columnas articles.readAt, reading_events.articleId y reading_events.openedAt están indexadas (base 6 → 7). Y cada actualización cargaba 2000 artículos completos, HTML incluido, para quedarse solo con los identificadores del deslizamiento: una consulta de identificadores solos los proporciona."
    ),
    "2026-11-04|08:06|Inoreader, doublons et comptes parallèles : requêtes et verrous" to ChangelogTranslation(
    "Inoreader, duplicados y cuentas en paralelo: peticiones y bloqueos",
    "«Marcar todo como leído» en Inoreader pedía el token CSRF artículo por artículo, es decir, dos peticiones HTTP por artículo: ahora se pide una vez para el bucle. «Marcar como leídos todos los duplicados» vaciaba la cola de sincronización una vez por duplicado; un solo envío agrupado la vacía una vez. Por último, las cuentas sincronizadas en paralelo perdían preferencias (sesiones caducadas, totales de reconciliación): estas tablas JSON de DataStore se modifican ahora bajo bloqueo."
    ),
    "2026-11-04|01:43|Dossier vide : plus aucun article ; articles collants bornés" to ChangelogTranslation(
    "Carpeta vacía: ningún artículo; artículos fijados limitados",
    "Una carpeta sin fuentes mostraba todos los artículos de la aplicación: la consulta tomaba «carpeta vacía» por «sin carpeta». Ahora no muestra nada, y «marcar todo como leído» ya no marca toda la cuenta allí (misma confusión). Por otro lado, los artículos mantenidos visibles tras la lectura durante la sesión se acumulaban sin límite, cada uno enlazado uno por uno en la consulta: la lista está limitada a 400, conservando los más recientes."
    ),
    "2026-11-04|01:27|Sélection : chercher et traduire ; Feedly garde ses non-lus" to ChangelogTranslation(
    "Selección: buscar y traducir; Feedly conserva sus no leídos",
    "El menú de selección de un artículo ofrecía «Copiar» y «Seleccionar todo»; añade «Buscar en Internet» y «Traducir», que abren el navegador con el texto seleccionado. Compose no entrega la selección a este menú: ambas acciones la hacen copiar y luego releen el portapapeles (el texto se copia, por tanto, de paso). En los ajustes, una opción «Feedly: mantener no leído más allá de 31 días», activada por defecto, impide que las sincronizaciones cierren los artículos que Feedly marca leídos por sí mismo pasado ese plazo: se conserva su estado no leído."
    ),
    "2026-11-03|00:04|Retour sur un article : c'est bien celui qu'on avait laissé" to ChangelogTranslation(
    "Retorno a un artículo: es bien el que se había dejado",
    "El artículo mostrado era un valor único de la aplicación, reescrito en cada apertura: tras un desvío por Favoritos (o la Búsqueda), volver al artículo abierto antes devolvía el que se acababa de abrir desde Favoritos. Cada entrada de navegación lleva ahora su propio artículo, incluido el alcanzado por deslizamiento horizontal: el retorno devuelve exactamente el artículo dejado en ese lugar. El arreglo anterior sigue aplicándose (retorno desde Favoritos a la página de la que se venía)."
    ),
    "2026-11-02|23:48|Retour depuis Favoris : l'article ne se rouvre plus" to ChangelogTranslation(
    "Retorno desde Favoritos: el artículo ya no se reabre",
    "Desde Favoritos, abrir un artículo y luego volver a la lista dejaba el artículo como «última página de contenido»: el siguiente retorno, en lugar de devolver la página de la que se venía, desapilaba hacia un destino desaparecido y luego lo recreaba —el artículo se reabría. El destino del retorno se lee ahora en la pila de navegación (la primera página de contenido realmente situada bajo la pantalla utilitaria), la memoria de la última página solo sirviendo de respaldo. Abrir Favoritos desde un artículo sigue llevando allí, como antes."
    ),
    "2026-11-02|23:14|Liste : le bouton haut remonte d'un trait" to ChangelogTranslation(
    "Lista: el botón superior sube de un tirón",
    "En una lista muy larga, el botón «subir arriba» avanzaba por etapas: cada salto reestimaba la altura de las filas y relanzaba la animación, de modo que el recorrido duraba decenas de segundos y terminaba artículo por artículo. La subida es ahora un desplazamiento continuo, a la velocidad máxima que la lista puede componer, limitado en el tiempo: unos pocos fotogramas bastan sea cual sea el número de artículos, y luego la lista se detiene exactamente arriba del todo. Las tres listas (artículos, vista revista, suscripciones) se benefician."
    ),
    "2026-11-02|22:53|Favoris : un article lu depuis la liste ne s'y invite plus" to ChangelogTranslation(
    "Favoritos: un artículo leído desde la lista ya no aparece allí",
    "La lista «pegajosa» mantiene visibles los artículos que pasaron a leídos durante la sesión, para que no desaparezcan bajo el dedo. Esta atención ignoraba el ámbito: el artículo abierto desde «Todos los artículos» reaparecía, por tanto, en cabeza de Favoritos aunque no esté destacado allí. Los artículos retenidos solo quedan exentos del filtro «solo no leídos»: el flujo mostrado y el conjunto de favoritos también se les aplican."
    ),
    "2026-11-01|16:31|Liste : l'appui long ne fait plus sauter la vue" to ChangelogTranslation(
    "Lista: la pulsación larga ya no hace saltar la vista",
    "El menú de pulsación larga («marcar como leídos los más recientes / más antiguos») escribía en la base ANTES de hacer los artículos «pegajosos». Con el filtro «solo no leídos» (por defecto), la lista reactiva los retiraba por tanto durante una emisión y luego los volvía a mostrar: las filas desaparecían y volvían, y el desplazamiento saltaba de posición en lugar de quedarse en el artículo mirado. Los identificadores se añaden ahora a los artículos «pegajosos» antes de la escritura, como en una lectura simple: se quedan en su sitio, simplemente atenuados."
    ),
    "2026-11-01|02:00|Vidéo YouTube : bouton plein écran à deux icônes" to ChangelogTranslation(
    "Vídeo de YouTube: botón de pantalla completa con dos iconos",
    "El botón de pantalla completa de la barra del reproductor no se distinguía de una esquina de la imagen: un cuadrado vacío, apenas más claro en pantalla completa, y los controles del sitio (CC, rueda, ⤢, progreso) se mostraban encima de los nuestros en la misma esquina una vez que el vídeo era suficientemente grande —de ahí pulsaciones que reducían el vídeo en lugar de pausarlo, y otras que lo restablecían. El botón lleva ahora los dos iconos de la aplicación (ampliar / reducir) y se vuelve rojo en pantalla completa, los controles de YouTube están ocultos y el mini-reproductor del sitio ya no se instala. De paso, la reproducción y la parada pasan por la API del reproductor de YouTube (como sus botones): ya no provocan una recarga del vídeo, y el icono de reproducción/pausa sigue el estado real del reproductor."
    ),
    "2026-10-31|10:42|Vidéo YouTube : interface au choix, plein écran natif" to ChangelogTranslation(
    "Vídeo de YouTube: interfaz a elegir, pantalla completa nativa",
    "Un ajuste «Vídeos de YouTube» elige la presentación del reproductor: «Controles PressIA» (por defecto) mantiene la página de reproducción, donde YouTube entrega un reproductor sin comandos y donde la imagen se compone de forma fiable —la aplicación pone los suyos (reproducción/pausa, ±10 s, barra, sonido, velocidades, bucle); «Interfaz de YouTube» carga la página de inserción con un User-Agent de navegador, y YouTube muestra entonces sus propios controles, que son botones reales. La pantalla completa es ahora la de la aplicación: la vista se traslada a toda la ventana, en horizontal, sin recargar la página —por tanto sin reiniciar el vídeo—, y ✕ (o Atrás) la devuelve a su sitio. En modo PressIA, una protección impide que YouTube cancele la reproducción al volver de la pantalla completa: ignoraba cada reanudación y el vídeo quedaba bloqueado en pausa."
    ),
    "2026-10-31|04:17|Article : liens dans le texte, texte sélectionnable" to ChangelogTranslation(
    "Artículo: enlaces en el texto, texto seleccionable",
    "Un enlace del cuerpo del artículo pasaba a la línea siguiente: formaba un bloque aparte en medio de una frase. Un contenedor (p, li, título, cita) se compone ahora de una sola pieza, siendo sus enlaces solo rangos pulsables —color dominante, subrayados— cuyo toque abre el navegador. Solo un enlace fuera de todo párrafo sigue siendo un bloque aparte. De paso, el texto en línea (negrita, cursiva, span) ya no se pierde: no era ni texto, ni enlace, ni medio, y desaparecía del párrafo. El texto del artículo es además seleccionable (pulsación larga): tiradores y «Copiar / Seleccionar todo», sin estorbar el deslizamiento de un artículo a otro."
    ),
    "2026-10-27|20:50|Vidéo YouTube : des contrôles qui répondent" to ChangelogTranslation(
    "Vídeo de YouTube: controles que responden",
    "Los controles del reproductor móvil de YouTube están pintados sobre un lienzo: pausa, ajustes y barra de avance seguían sin efecto, en cualquier lugar donde se pulsara. El reproductor recibe ahora sus propios controles, como elementos reales de la página: una pulsación en la imagen pausa o reanuda, una doble pulsación a izquierda/derecha retrocede o avanza 10 s, y una barra abajo da reproducción/pausa, tiempo transcurrido y duración, avance (pulsación y arrastre), sonido y ajustes. El menú de ajustes ofrece la velocidad de reproducción (0,5× a 2×) y la reproducción en bucle. El sonido sigue activo aunque el reproductor lo corte por sí mismo, salvo si se corta desde la barra."
    ),
    "2026-10-27|19:56|Vidéo YouTube : la barre d'avancée avance vraiment" to ChangelogTranslation(
    "Vídeo de YouTube: la barra de avance avanza de verdad",
    "En el reproductor móvil, la barra de avance está pintada sobre un lienzo: ninguna pulsación ni deslizamiento producía una búsqueda (como mucho la imagen del tiempo buscado, y luego la reproducción reanudaba en el tiempo anterior), y el documento no contiene ningún elemento de barra que hacer pulsable. Por eso se inyecta en la página una barra propia del reproductor: recibe los gestos directamente (y no el navegador, que anulaba el gesto con un `pointercancel` a los pocos píxeles de recorrido) y desplaza `video.currentTime`. El bloque de vídeo ya no se pinta de negro antes de tener su tamaño —se acabó la trama negra en toda la pantalla al pulsar— y un dedo puesto en un reproductor ya no se toma por un deslizamiento de artículo."
    ),
    "2026-10-27|12:45|Démarrage : le filtre « non-lus seuls » ne peut plus planter" to ChangelogTranslation(
    "Arranque: el filtro «solo no leídos» ya no puede fallar",
    "El ajuste del filtro se leía en el constructor del ViewModel: cuando DataStore responde sin suspender (preferencias ya en memoria), la asignación ocurría durante la construcción, antes de que existiera el estado de Compose —NullPointerException al arrancar. La propiedad se declara antes del bloque de inicialización, y la lectura de arranque se planifica ahora en `Dispatchers.Main` sin `.immediate`: se ejecuta después del constructor, sea cual sea el orden de declaraciones. `loaded`, asignado por el primer llenado, se sube de la misma forma."
    ),
    "2026-10-27|08:39|Vidéo : plus de lecture à l'ouverture de l'article" to ChangelogTranslation(
    "Vídeo: ya no se reproduce al abrir el artículo",
    "El reproductor de YouTube integrado se iniciaba solo: la página de reproducción se lanza por sí misma una vez cargada, y la WebView se creaba en cuanto se mostraba el artículo —el sonido partía antes de cualquier gesto. Ahora nada se carga sin pulsación: el bloque muestra el póster del vídeo, y es el toque el que abre el reproductor. El plazo de socorro (20 s) ya solo corre a partir de ese toque, de lo contrario habría declarado el fallo mientras el póster seguía mostrándose. El póster y el botón son ahora un solo componente, compartido por el reproductor de YouTube, el vídeo `<video>` y el respaldo «abrir en YouTube»."
    ),
    "2026-10-26|00:55|YouTube : l'image revient ; lecteur natif corrigé" to ChangelogTranslation(
    "YouTube: la imagen vuelve; reproductor nativo corregido",
    "El reproductor de YouTube integrado mostraba el sonido sin la imagen: la página de inserción (`youtube.com/embed/…`) alimenta bien el decodificador de vídeo, pero ninguna imagen llega a la pantalla —mientras que la página de reproducción (`m.youtube.com/watch`), documento de nivel superior, renderiza el vídeo normalmente en la misma WebView. Eso es también lo que hace el toque en el título de la inserción, y lo que funcionaba. El reproductor carga, por tanto, la página de reproducción, vestida con una hoja de estilo inyectada que oculta la cabecera y los contenidos anexos y fija el reproductor arriba: el bloque 16/9 solo muestra el vídeo. La lectura de error leída en la página, que hacía pasar al póster, desaparece (se disparaba erróneamente y abría la aplicación de YouTube). Por último, el reproductor `<video>` nativo arrancaba antes de su preparación —es decir, nunca: lanza la reproducción en `onPrepared`, y ya no se crea fuera de la ventana."
    ),
    "2026-10-26|00:32|Article : barre de défilement ; journal : barre plus fine" to ChangelogTranslation(
    "Artículo: barra de desplazamiento; diario: barra más fina",
    "La pantalla de artículo dibuja por fin una barra de desplazamiento en el borde derecho: un cursor cuya longitud es la parte visible del artículo y cuya posición es el avance (calculados en la fase de dibujo, un desplazamiento no recompone nada). Ancho 3 dp, dentro del margen de 16 dp del texto; longitud mínima 36 dp para seguir visible en un artículo muy largo; no se dibuja nada cuando el texto cabe en la pantalla, ni durante un deslizamiento (el icono del gesto ocupa ese borde). La del diario pasa de 6 dp a 3 dp, para el mismo indicador discreto."
    ),
    "2026-10-26|00:16|Démarrage : plus de plantage du filtre « non-lus seuls »" to ChangelogTranslation(
    "Arranque: se acabó el fallo del filtro «solo no leídos»",
    "El ViewModel asignaba el filtro leído/no leído antes de que se creara su estado de Compose: cuando las preferencias ya estaban en memoria (proceso despertado por la sincronización, actividad recreada), la asignación se hacía durante la construcción y la aplicación fallaba (NullPointerException). La propiedad se declara ahora antes del bloque de inicialización, con la regla en comentario."
    ),
    "2026-10-25|23:52|Feedly : les vieux non-lus ne sont plus refermés par la synchro" to ChangelogTranslation(
    "Feedly: la sincronización ya no cierra los viejos no leídos",
    "Feedly marca automáticamente como leídos todos los artículos no leídos de más de 31 días. El estado leído/no leído del servicio ya no se aplica, por tanto, más allá de ese plazo: un artículo ya conocido conserva su estado local (leído o no leído), y la reconciliación ya no cierra los no leídos más antiguos que la ventana. Un artículo que llega por primera vez conserva el estado anunciado por el servidor."
    ),
    "2026-10-25|22:41|Version : un incrément par évolution, pas par compilation" to ChangelogTranslation(
    "Versión: un incremento por evolución, no por compilación",
    "El número de versión ya no avanza en cada compilación: mientras la evolución en curso no esté confirmada, conserva el número que recibió en la primera compilación. Corregir y recompilar diez veces ya no hace avanzar diez correctivos; el commit siguiente abre la versión siguiente."
    ),
    "2026-10-25|01:50|Session expirée : raccourci « Reconnecter » dans le bandeau" to ChangelogTranslation(
    "Sesión caducada: atajo «Reconectar» en el aviso",
    "El mensaje de sesión caducada lleva un botón «Reconectar» que abre directamente la página de conexión del servicio de la cuenta afectada (Feedly, Inoreader), sin pasar por Cuentas; Instapaper y un identificador desconocido remiten a Cuentas. El aviso permanece mostrado 12 s en lugar de 4 s para dejar tiempo a tocar el atajo."
    ),
    "2026-10-25|01:50|Reconnexion d'un compte récent : synchro normale" to ChangelogTranslation(
    "Reconexión de una cuenta reciente: sincronización normal",
    "Una reconexión (misma cuenta, nuevo token) cuya última sincronización correcta tiene menos de un mes lanza la sincronización normal en lugar de la primera sincronización de historial: el historial ya está en la base. Una cuenta desconocida, o que lleva más de un mes sin sincronizar, retoma la pasada completa."
    ),
    "2026-10-25|01:50|À propos : fonctionnalités et règles à jour" to ChangelogTranslation(
    "Acerca de: funcionalidades y reglas al día",
    "Cuentas de Inoreader, reconexión sin historial, atajo de sesión caducada, búsqueda local (título por defecto, opción de texto, límite de 200 resultados, marcado anulable), duplicados en todos los no leídos, origen de los favoritos conservado, y nueva entrada «Versión y registro de cambios»."
    ),
    "2026-10-25|01:41|Journal des modifications : barre de défilement" to ChangelogTranslation(
    "Registro de cambios: barra de desplazamiento",
    "El diario muestra una barra de desplazamiento en el borde derecho de la lista: la longitud del cursor indica la parte visible de los 200 y pico cambios. Solo aparece si la lista supera la pantalla."
    ),
    "2026-10-25|01:34|Journal des modifications : heure et minute sous chaque date" to ChangelogTranslation(
    "Registro de cambios: hora y minuto bajo cada fecha",
    "Cada cambio del diario muestra ahora la hora del commit (`HH:mm`) bajo su fecha, lo que desempata dos cambios del mismo día. El historial se regeneró con estos horarios."
    ),
    "2026-10-25|01:29|Journal des modifications" to ChangelogTranslation(
    "Registro de cambios",
    "Página accesible tocando el número de versión y la fecha de compilación (cajón, Acerca de). El número de versión avanza automáticamente con cada modificación de la aplicación: ya no hay que pensarlo."
    ),
    "2026-10-25|00:43|Choix de portee unifie et source des favoris conservee" to ChangelogTranslation(
    "Selector de ámbito unificado y origen de los favoritos conservado",
    "- Búsqueda: marcar todo como leído pasa a ser un icono (DoneAll, luego Undo para cancelar)\n" +
        "- Búsqueda y Favoritos: listas de ámbito en el orden de Inicio, con icono de carpeta y favicon de la fuente\n" +
        "- Favoritos: el selector de fuentes se desplaza (altura limitada antes del desplazamiento)\n" +
        "- articles.feedTitle (migración 5 a 6): el origen queda fijado con el artículo, los favoritos de una fuente suprimida conservan su procedencia"
    ),
    "2026-10-25|00:08|Ecran Recherche : etat conserve, titre par defaut, marquage annulable" to ChangelogTranslation(
    "Pantalla de Búsqueda: estado conservado, título por defecto, marcado anulable",
    "- Estado de la búsqueda (consulta, ámbito, opción de texto, resultados) trasladado a\n" +
        "  PressVM: abrir un artículo o pasar por otra página y luego volver\n" +
        "  reencuentra la lista y su posición. Solo desaparece al cerrar la\n" +
        "  aplicación.\n" +
        "- Búsqueda en el título por defecto (autor incluido), interruptor «Incluir el\n" +
        "  texto» para añadir resumen y contenido: el texto íntegro sistemático\n" +
        "  devolvía muchos resultados fuera de tema. Cambiar de ámbito u opción\n" +
        "  borra los resultados, que ya no corresponderían a la etiqueta mostrada.\n" +
        "- Página abierta sin consulta: campo activo y teclado abierto (FocusRequester).\n" +
        "  Campo subido, botón e interruptor en una misma línea, zona de resultados\n" +
        "  ampliada en consecuencia.\n" +
        "- Nueva búsqueda: la lista se reconstruye (searchEpoch) y vuelve a empezar\n" +
        "  arriba, sin perder la posición en una simple relectura.\n" +
        "- Botón «Marcar todo como leído» en los resultados, con anulación\n" +
        "  («Anular - N artículos marcados como leídos»); marcado y anulación releen la\n" +
        "  búsqueda para que los círculos leído/no leído sigan, incluso para un toque aislado."
    ),
    "2026-10-24|23:42|Recherche limitee a la base locale, doublons sur tous les non lus" to ChangelogTranslation(
    "Búsqueda limitada a la base local, duplicados en todos los no leídos",
    "- Búsqueda: ya ninguna llamada a la cuenta, solo se consulta la base local\n" +
        "  (los artículos que el lector puede abrir). Al ser parcial la búsqueda de\n" +
        "  la cuenta, ocultaba resultados y el recuento mostrado no era\n" +
        "  el de la biblioteca. La pantalla señala el límite de visualización (200) en\n" +
        "  lugar de dejar creer que la lista termina ahí.\n" +
        "- Duplicados: la consulta cubre todos los no leídos, sin LIMIT (un tope ordenado\n" +
        "  por fecha hacía invisibles los duplicados antiguos y la pantalla anunciaba\n" +
        "  «ningún duplicado»). La agrupación pasa por una función pura probada\n" +
        "  (groupDuplicates) y la pantalla se convierte en una LazyColumn para soportar la carga.\n" +
        "- Prueba: grupos de duplicados ordenados, más reciente en cabeza, hash vacío ignorado."
    ),
    "2026-10-24|08:51|Recherche, doublons, Instapaper : corrections d'audit (2.5, 2.9, 2.10)" to ChangelogTranslation(
    "Búsqueda, duplicados, Instapaper: correcciones de auditoría (2.5, 2.9, 2.10)",
    "- Búsqueda: se consulta primero la base local; la búsqueda de la cuenta,\n" +
        "  parcial (Feedly solo devuelve unas pocas entradas), ocultaba los resultados\n" +
        "  ya en la base (3 en lugar de 200). El panel de ámbito está limitado en altura\n" +
        "  y desplazable, y la lista de resultados ocupa el espacio restante: el botón\n" +
        "  «Buscar» y los resultados ya no se salen de la pantalla.\n" +
        "- Duplicados: «Marcar todo como leído salvo el más reciente» propone ahora una\n" +
        "  anulación (pastilla, más un botón en la pantalla que sigue accesible una\n" +
        "  vez borrada la pastilla) y la anulación recarga la lista de grupos.\n" +
        "- Instapaper: un archivado en carpeta o una aplicación de etiquetas rechazados por el\n" +
        "  servicio se anuncian, en lugar de un engañoso «Enviado a Instapaper»."
    ),
    "2026-10-23|23:58|Article : lecteur video integre (balise video) et liens cliquables" to ChangelogTranslation(
    "Artículo: reproductor de vídeo integrado (etiqueta video) y enlaces pulsables",
    ""
    ),
    "2026-10-23|23:22|Inoreader session : logs de diagnostic pour le fallback JS" to ChangelogTranslation(
    "Sesión de Inoreader: registros de diagnóstico para el fallback JS",
    "Añade registros detallados en cada etapa del flujo de verificación de sesión:\n" +
        "- tryConnect: número de candidatos, estado busy/done, presencia de webView/jsInterface\n" +
        "- verifyWebSession: estado de appId/appKey/webView/jsInterface antes del fallback JS\n" +
        "- checkSessionViaJs: inicio de la llamada, respuesta del callback, contenido del resultado\n" +
        "- Botón «Estoy conectado»: registro al clic\n" +
        "\n" +
        "Esto permite diagnosticar con precisión por qué no se detecta la sesión."
    ),
    "2026-10-23|23:04|Corrige l'import AndroidView et restaure la WebView Inoreader" to ChangelogTranslation(
    "Corrige la importación de AndroidView y restaura la WebView de Inoreader",
    "- ArticleScreen.kt: la importación de AndroidView usaba el paquete equivocado\n" +
        "  (androidx.compose.ui.platform en lugar de androidx.compose.ui.viewinterop).\n" +
        "  Esto bloqueaba toda la compilación del módulo.\n" +
        "- InoreaderSignInScreen.kt: la WebView usa ahora fillMaxHeight(0.6f)\n" +
        "  en lugar de weight(1f) para garantizar su visualización en el Column padre.\n" +
        "  Botón «Estoy conectado en Inoreader» añadido para lanzar la\n" +
        "  verificación tras la conexión del usuario."
    ),
    "2026-10-23|09:09|Inoreader session : vérification via JavaScript dans la WebView" to ChangelogTranslation(
    "Sesión de Inoreader: verificación mediante JavaScript en la WebView",
    "Añade un fallback JavaScript cuando las cookies nativas (CookieManager)\n" +
        "no permiten autenticar la API Reader desde OkHttp:\n" +
        "\n" +
        "- InoreaderJsInterface: interfaz JavaScript expuesta a la WebView para\n" +
        "  recibir el resultado del fetch\n" +
        "- checkSessionViaJs: inyecta un script que llama a\n" +
        "  simple_api/?AppId=...&AppKey=...&get_user_info con credentials:\n" +
        "  'same-origin' desde el contexto de la página web, reproduciendo\n" +
        "  exactamente el comportamiento de la extensión de Inoreader (cookies de\n" +
        "  sesión enviadas automáticamente por el navegador, incluido HttpOnly)\n" +
        "- Timeout de 10 s en la llamada JS para no bloquear la interfaz\n" +
        "\n" +
        "La cookie de sesión (ssid) se usa como token si el JS tiene éxito.\n" +
        "Nota: este token puede no funcionar desde OkHttp para las llamadas\n" +
        "API posteriores — la vía OAuth sigue siendo recomendada."
    ),
    "2026-10-23|08:40|Contenu HTML article : liens cliquables vers le navigateur externe" to ChangelogTranslation(
    "Contenido HTML del artículo: enlaces pulsables hacia el navegador externo",
    ""
    ),
    "2026-10-23|08:33|Vue magazine : icone du balayage dans la bande decouverte ; Doublons : bouton desactive avec spinner" to ChangelogTranslation(
    "Vista revista: icono del deslizamiento en la franja de descubrimiento; Duplicados: botón desactivado con spinner",
    "En revista la estrella del deslizamiento se coloca a la derecha, en la línea de metadatos (se dibujaba del lado del círculo, por tanto oculta bajo la línea desplazada: el gesto no mostraba nada). El botón Duplicados se desactiva y muestra un spinner durante el análisis."
    ),
    "2026-10-23|00:34|Inoreader session : un hôte à la fois pour le cookie" to ChangelogTranslation(
    "Sesión de Inoreader: un host a la vez para la cookie",
    "La cookie de sesión se envía ahora por host (www.inoreader.com\n" +
        "primero) en lugar de concatenarse sobre 8 hosts, lo que corresponde al\n" +
        "comportamiento del navegador (credentials: same-origin)."
    ),
    "2026-10-23|00:22|Inoreader session : mécanisme d'authentification corrigé (selon l'extension)" to ChangelogTranslation(
    "Sesión de Inoreader: mecanismo de autenticación corregido (según la extensión)",
    "La extensión de Inoreader (v6.0.12) NO usa el encabezado\n" +
        "Authorization: GoogleLogin auth= con reader/api/0/user-info. Pasa\n" +
        "AppId y AppKey como parámetros de consulta en la URL (?AppId=...&AppKey=...),\n" +
        "usa el endpoint simple_api/ (?get_user_info) y se autentica mediante la\n" +
        "cookie de sesión (credentials: same-origin).\n" +
        "\n" +
        "- CloudApis.kt: nuevo método userInfoSimple con AppId/AppKey en\n" +
        "  @Query y encabezado Cookie, endpoint simple_api/\n" +
        "- Providers.kt: verifyWebSession usa la cookie completa + simple_api/\n" +
        "  en lugar de los tokens individuales + reader/api/0/ + GoogleLogin auth=\n" +
        "- InoreaderSignInScreen.kt: sessionCandidates() devuelve la cookie completa\n" +
        "  como primer elemento (encabezado Cookie), luego los tokens extraídos\n" +
        "\n" +
        "La ruta «sesión WebView» debería funcionar ahora cuando el\n" +
        "usuario está conectado en inoreader.com en la WebView."
    ),
    "2026-10-22|23:53|Inoreader session : diagnostics élargis, capture document.cookie" to ChangelogTranslation(
    "Sesión de Inoreader: diagnósticos ampliados, captura de document.cookie",
    "La cookie de sesión de Inoreader se captura ahora correctamente (8 hosts, entre ellos\n" +
        "ssid/bsid/al), pero ninguna es un token válido de la API Reader (todas 401).\n" +
        "\n" +
        "- INOREADER_SESSION_COOKIES: añade SSID y BSID a los nombres reconocidos\n" +
        "- Lectura de document.cookie mediante JavaScript como fuente complementaria\n" +
        "  (CookieManager puede perder las cookies HttpOnly, y viceversa)\n" +
        "- Logs detallados por host para identificar qué cookie está presente\n" +
        "- WebSession «null» registra el número de candidatos y el estado de AppAuth\n" +
        "\n" +
        "El bloqueo persiste: la cookie de sesión web de Inoreader (ssid/bsid/al)\n" +
        "no se acepta como token GoogleLogin auth por la API user-info. Hay\n" +
        "que encontrar el mecanismo correcto de intercambio cookie→token o usar\n" +
        "la introducción manual del token (ya disponible en la pantalla)."
    ),
    "2026-10-22|23:22|Inoreader session : diagnostiquer et élargir la capture du cookie" to ChangelogTranslation(
    "Sesión de Inoreader: diagnosticar y ampliar la captura de la cookie",
    "La cookie de sesión de Inoreader no siempre se capturaba:\n" +
        "\n" +
        "- INOREADER_COOKIE_HOSTS solo cubría 2 variantes (https, sin barra final);\n" +
        "  faltaban http, www/apex y las formas con o sin barra final según\n" +
        "  el dominio exacto en el que Inoreader coloca la cookie.\n" +
        "- No se emitía ningún diagnóstico cuando la cookie no se encontraba: el usuario\n" +
        "  veía un mensaje genérico «Sesión de Inoreader no válida» sin saber si\n" +
        "  el problema era la cookie ausente, el App ID/Key ausente o la API.\n" +
        "- Providers.kt: un token (t) estaba mal nombrado en el log de verifyWebSession.\n" +
        "\n" +
        "Los logs (PressIA) ayudan ahora a identificar dónde se atasca:\n" +
        "  * Inoreader cookie: no se encontró ninguna cookie en los N hosts\n" +
        "  * Inoreader verifyWebSession SID...: 401/403/red...\n" +
        "  * Inoreader verifyWebSession: null - N candidato(s) - AppAuth=OK/FALTA"
    ),
    "2026-10-22|22:17|Vignettes : ne plus perdre l'image connue ; flux local : titre de la chaine au lieu de l'URL" to ChangelogTranslation(
    "Miniaturas: no perder la imagen conocida; feed local: título del canal en lugar de la URL",
    ""
    ),
    "2026-10-22|22:01|OAuth : retour traite aussi sur une activite deja vivante (onNewIntent)" to ChangelogTranslation(
    "OAuth: el retorno se trata también en una actividad ya viva (onNewIntent)",
    "El enlace pressia://oauth recibido por onNewIntent alimenta ahora el estado elevado que lo consume, como en el primer arranque. Por cierto: la justificación ya no existe en los ajustes."
    ),
    "2026-10-22|00:57|Inoreader : renouvellement automatique du jeton OAuth" to ChangelogTranslation(
    "Inoreader: renovación automática del token OAuth",
    "El token de acceso OAuth caduca rápido (del orden de una hora en Inoreader) y\n" +
        "PressIA conservaba SOLO ese: el `refresh_token` entregado al intercambiar el código\n" +
        "se tiraba, `Prefs.REFRESH` nunca se rellenaba y no existía ninguna llamada\n" +
        "`grant_type=refresh_token`. La cuenta moría, por tanto, al expirar —\n" +
        "había que rehacer todo el procedimiento de conexión.\n" +
        "\n" +
        "- `OAuth.inoreaderTokens` obtiene los DOS tokens (acceso + renovación);\n" +
        "  `OAuth.inoreaderRefresh` pide uno nuevo. Una respuesta sin\n" +
        "  `refresh_token` conserva el antiguo (sigue siendo válido).\n" +
        "- El token de renovación acompaña a la cuenta en el registro\n" +
        "  (`CloudAccount.refreshToken`, serializado con la cuenta — por tanto cubierto por\n" +
        "  `SECRET_PREFS`, nunca exportado sin consentimiento explícito).\n" +
        "- `InoreaderProvider.call` envuelve cada llamada a la API: ante un 401, renueva\n" +
        "  UNA sola vez y repite la llamada. Una `CancellationException` nunca se\n" +
        "  confunde con un token que renovar.\n" +
        "- `PressRepository.renewInoreaderToken` hace la renovación — es el\n" +
        "  único que sabe dónde leer y reescribir el token de renovación — y conserva\n" +
        "  la identidad de la cuenta: sus carpetas, sus suscripciones y sus artículos\n" +
        "  siguen.\n" +
        "\n" +
        "La ruta OAuth se convierte así en la más duradera de las dos (sin más reconexión\n" +
        "mensual), y la ruta por sesión (cookie de la WebView) sigue disponible\n" +
        "para quien no tiene una aplicación registrada."
    ),
    "2026-10-22|00:47|Comptes : bouton « Identifiants Inoreader » plus discret" to ChangelogTranslation(
    "Cuentas: botón «Credenciales de Inoreader» más discreto",
    "El botón que abre el diálogo de credenciales no es una acción de\n" +
        "conexión: es una consulta técnica. Pasa por tanto a `TextButton`\n" +
        "en lugar del `OutlinedButton` de las conexiones a los agregadores — sin borde,\n" +
        "icono de 15 dp, etiqueta en `bodySmall` y en color atenuado, alineado a la\n" +
        "izquierda. La distinción se ve de un vistazo.\n" +
        "\n" +
        "El párrafo de ayuda bajo el botón desaparece: el diálogo explica\n" +
        "por sí mismo qué son los tres valores."
    ),
    "2026-10-22|00:29|Comptes : bouton « Identifiants Inoreader » (affichage et remplacement)" to ChangelogTranslation(
    "Cuentas: botón «Credenciales de Inoreader» (visualización y sustitución)",
    "En la pantalla Cuentas, sección Inoreader: un botón abre un diálogo que muestra\n" +
        "las credenciales que usa la aplicación y permite sustituirlas.\n" +
        "\n" +
        "- App ID y App Key: la «autenticación de aplicación» de Inoreader, exigida en\n" +
        "  cada llamada. Una credencial igual al valor por defecto se guarda VACÍA: el\n" +
        "  valor por defecto sigue así vivo.\n" +
        "- AUTH: el encabezado `Authorization: GoogleLogin auth=...` de la cuenta conectada, con\n" +
        "  el encabezado completo recordado bajo el campo (es él el que cuenta, el campo\n" +
        "  solo lleva el token desnudo). Los valores secretos se enmascaran por defecto\n" +
        "  (botón del ojo): un vistazo a la pantalla de otro no debe bastar para\n" +
        "  leer un token.\n" +
        "\n" +
        "`PressRepository.replaceAccountToken` sustituye el token EN SU SITIO: la cuenta\n" +
        "conserva su `id`, por tanto sus carpetas, sus suscripciones y sus artículos. El nuevo\n" +
        "token se verifica con el servicio antes de escribirlo — se rechaza si no es\n" +
        "aceptado, y también se rechaza si pertenece a OTRO usuario (un token válido pero\n" +
        "ajeno no debe apoderarse de los datos de la cuenta)."
    ),
    "2026-10-22|00:20|Inoreader : identifiants d'application par defaut (ceux de l'extension)" to ChangelogTranslation(
    "Inoreader: credenciales de aplicación por defecto (las de la extensión)",
    "La API de Inoreader exige una doble autenticación: la «autenticación de\n" +
        "aplicación» (AppId / AppKey) en CADA llamada, junto a la autenticación\n" +
        "de usuario. Los encabezados estaban ausentes -> 403 en todas las llamadas\n" +
        "a Inoreader.\n" +
        "\n" +
        "Por defecto, se reutilizan los de la extensión oficial del navegador\n" +
        "(Inoreader Browser Extension, «Innologica»):\n" +
        "  APP_ID  = 1000001524\n" +
        "  APP_KEY = uxILTlPQilTphfcf4xwBEspL_0EDaUZL\n" +
        "Públicos por construcción (la extensión es JavaScript del lado del cliente) e\n" +
        "idénticos en todos sus paquetes (background, popup, subscribe, toast).\n" +
        "Sirven para la «autenticación de aplicación», no para OAuth.\n" +
        "\n" +
        "`local.properties` o el entorno los sustituyen: una aplicación\n" +
        "declarada por el desarrollador sigue siendo prioritaria.\n" +
        "\n" +
        "Consecuencia en la pantalla Cuentas: el bloque OAuth de Inoreader arranca ahora\n" +
        "con campos VACÍOS. La credencial por defecto no tiene nuestra URL de\n" +
        "redirección (`pressia://oauth/inoreader`) declarada — Inoreader rechazaría el\n" +
        "retorno. La ruta «por sesión» (cookie de la WebView), en cambio, no necesita\n" +
        "ninguna aplicación registrada.\n" +
        "\n" +
        "Los encabezados se siguen omitiendo cuando faltan las credenciales: es inútil\n" +
        "enviar un encabezado vacío, el rechazo sería el mismo."
    ),
    "2026-10-22|00:14|Inoreader : connexion par session (cookie de la WebView) + en-tetes AppId/AppKey" to ChangelogTranslation(
    "Inoreader: conexión por sesión (cookie de la WebView) + encabezados AppId/AppKey",
    "Mecanismo de la extensión oficial de Inoreader para navegador, trasladado a una\n" +
        "aplicación nativa: la página www.inoreader.com se abre en una WebView,\n" +
        "el usuario inicia sesión allí y la cookie de sesión se recupera del almacén\n" +
        "nativo (CookieManager). La cookie lleva el identificador de sesión (SID,\n" +
        "protocolo ClientLogin), que la API Reader acepta en el encabezado\n" +
        "`Authorization: GoogleLogin auth=...` — el mismo esquema que el token OAuth,\n" +
        "por lo que no hay nada que distinguir en el proveedor.\n" +
        "\n" +
        "- `InoreaderSession.kt` (puro, probado): extracción de los valores candidatos de la\n" +
        "  cookie, SID/LSID primero (Inoreader cuenta las peticiones contra la cuota).\n" +
        "- `InoreaderSignInScreen.kt`: WebView + captura de la cookie, como\n" +
        "  `FeedlySignInScreen`. La validación se hace con una llamada API REAL\n" +
        "  (`user-info`), nunca por una simple semejanza.\n" +
        "- `FeedProvider.verifyWebSession` + `WebSession`: contrato de verificación\n" +
        "  de una sesión web (por defecto: no soportado).\n" +
        "- `AppId` / `AppKey`: la API de Inoreader los exige en cada llamada (403\n" +
        "  si no). Estaban ausentes — publicados en `InoreaderAppAuth` e inyectados\n" +
        "  como encabezados por el interceptor del cliente Retrofit. Encabezados omitidos cuando\n" +
        "  faltan las credenciales (el rechazo sería el mismo).\n" +
        "- La conexión OAuth de Inoreader sigue disponible (Cuentas -> «Conexión\n" +
        "  OAuth Inoreader»): las dos rutas coexisten.\n" +
        "\n" +
        "El aviso «¿conexión bloqueada?» solo se activa si el formulario de inicio de sesión\n" +
        "ha desaparecido sin cookie legible — si no, se trataría de un simple usuario\n" +
        "introduciendo sus credenciales.\n" +
        "\n" +
        "Contiene también los trabajos en curso del repositorio (política de red, navegación\n" +
        "jerárquica, CSRF de OAuth, preferencias, renderizado de las listas)."
    ),
    "2026-10-20|23:34|Sauvegarde : exclut la date de dernière synchro de l'export et de l'import" to ChangelogTranslation(
    "Copia de seguridad: excluye la fecha de la última sincronización de la exportación e importación",
    "LAST_SYNC_AT es una protección de frescura propia del dispositivo: restaurar una\n" +
        "copia antigua importaba la fecha del dispositivo de origen, lo que hacía\n" +
        "saltar o relanzar una sincronización sin relación. La clave pasa a\n" +
        "NON_EXPORTED_PREFS (filtrada tanto en la exportación como en la importación) y sale de ENTRIES, como\n" +
        "los demás estados locales (favoritos restaurados, cachés de favicons).\n" +
        "\n" +
        "Prueba: last_sync_at ausente de ENTRIES y presente en NON_EXPORTED_PREFS; exportación\n" +
        "real verificada en el emulador (el JSON producido ya no contiene la clave)."
    ),
    "2026-10-20|08:36|Page d'accueil prise en compte immédiatement ; le retour mène à l'accueil configuré" to ChangelogTranslation(
    "Página de inicio aplicada al instante; el retorno lleva al inicio configurado",
    "- homeRoute sigue el ajuste en directo: el retorno sube hacia el inicio configurado y solo\n" +
        "  cierra la aplicación una vez sobre él (Ajustes → última página de contenido → nueva\n" +
        "  página de inicio).\n" +
        "- Arranque determinista: la navegación solo se compone una vez leído el ajuste (si no, el\n" +
        "  NavController conservaba el inicio por defecto); la ruta de partida queda fijada para no\n" +
        "  expulsar al usuario de Ajustes.\n" +
        "- goHome() devuelve todo al Inicio en modo clásico; jerarquía sin cambios en modo\n" +
        "  «Todos los artículos».\n" +
        "- AGENTS.md: regla de retorno y nota sobre el ajuste de página de inicio."
    ),
    "2026-10-20|08:14|Navigation hiérarchique quand « Tous les articles » est l'accueil ; réglage de page d'accueil" to ChangelogTranslation(
    "Navegación jerárquica cuando «Todos los artículos» es el inicio; ajuste de página de inicio",
    "- Jerarquía raíz («Todos los artículos») → Inicio → carpeta/feed: el retorno y el\n" +
        "  deslizamiento hacia la derecha suben un nivel; un artículo vuelve a la lista del feed.\n" +
        "- En la raíz, el deslizamiento abre el cajón (indicador «menú»); en el resto sube un\n" +
        "  nivel (indicador «Inicio»).\n" +
        "- Deslizamiento de retorno compartido entre StreamScaffold y SubscriptionsScreen\n" +
        "  (rememberBackSwipeState, Modifier.backSwipe, SwipeBackHint): parte de la línea\n" +
        "  de fecha, fuera de las filas de artículos, que conservan su propio gesto.\n" +
        "- Página de inicio: homeScreen arranca en null y la ruta de la sesión se fija en la\n" +
        "  primera lectura; el ajuste «Todos los artículos» se aplica de nuevo al arrancar y\n" +
        "  la elección desde Ajustes ya no recrea la navegación (se permanece allí).\n" +
        "- AGENTS.md: navegación, deslizamiento, ajuste de página de inicio."
    ),
    "2026-10-19|23:49|Titres : liste 16 sp, article et barre 19 sp ; icône dossier dans le titre" to ChangelogTranslation(
    "Títulos: lista 16 sp, artículo y barra 19 sp; icono de carpeta en el título",
    "- Título por defecto de las listas vuelto a 16 sp (anula los 15 sp del lote anterior).\n" +
        "- Barra superior a 19 sp en todas partes: StreamScreen, ViewTitle (Inicio), Favoritos,\n" +
        "  Conexión Feedly y OAuth.\n" +
        "- Título de una carpeta: icono de carpeta junto a la etiqueta."
    ),
    "2026-10-19|23:40|Barre de titre à 16 sp (StreamScreen et ViewTitle)" to ChangelogTranslation(
    "Barra de título a 16 sp (StreamScreen y ViewTitle)",
    ""
    ),
    "2026-10-19|23:35|Titres réduits, swipe de fin d'article et balayage retour des listes" to ChangelogTranslation(
    "Títulos reducidos, deslizamiento de fin de artículo y deslizamiento de retorno en las listas",
    "- Títulos por defecto: lista 15 sp, artículo 19 sp.\n" +
        "- Pantalla de artículo: un deslizamiento de navegación sin vecino vuelve a la lista (toast conservado).\n" +
        "- Lista de carpeta o de feed: el deslizamiento de retorno hace que el contenido siga el dedo.\n" +
        "- Documentos de auditoría añadidos en la raíz (ANALYSIS_NETWORK_SECURITY.md, AUDIT_FFR.md,\n" +
        "  AUDIT_REPORT.md)."
    ),
    "2026-10-19|23:30|Corrige le plantage au démarrage (NPE sur unreadOnly)" to ChangelogTranslation(
    "Corrige el fallo al arrancar (NPE en unreadOnly)",
    "R8 eliminaba el setter privado del delegado mutableStateOf; unreadOnly vuelve a ser\n" +
        "una propiedad pública, como los demás ajustes de sesión."
    ),
    "2026-10-19|23:08|Manifeste : retire android:targetApi (artefact de fusion debug)" to ChangelogTranslation(
    "Manifiesto: elimina android:targetApi (artefacto de fusión debug)",
    "El atributo no existe en <application>; venía de un archivo fusionado en debug."
    ),
    "2026-10-19|23:05|Lot de 10 points : menu, favicons, marquage groupé, sauvegarde" to ChangelogTranslation(
    "Lote de 10 puntos: menú, favicons, marcado en bloque, copia de seguridad",
    "- Menú lateral: fecha de la última sincronización correcta (o «Nunca sincronizado»).\n" +
        "- Imagen de artículo: el doble toque activa la acción configurada (Readability, estrella, …).\n" +
        "- Visor: muestra la copia local (miniatura o caché de Coil) en lugar de volver a descargarla.\n" +
        "- Favicons: pasada condicionada (primera vez, feed nuevo, caché vaciada, una vez al mes).\n" +
        "- Inicio: pulsación larga en un feed o una carpeta para «marcar todo como leído» en su ámbito.\n" +
        "- Títulos de lista: contador de no leídos entre paréntesis (feed, carpeta, todos los artículos).\n" +
        "- Lista de carpeta o de feed: deslizamiento hacia la derecha con indicador «Inicio».\n" +
        "- Restauración: la cola de favoritos se suma en lugar de sobrescribirse.\n" +
        "- Exportación: verificación de la escritura real del archivo.\n" +
        "- Acerca de: contenido completo."
    ),
    "2026-10-19|22:57|Fix: enable cleartext traffic for Android 14+ targetSdk 34" to ChangelogTranslation(
    "Fix: enable cleartext traffic for Android 14+ targetSdk 34",
    ""
    ),
    "2026-10-19|14:06|Synchro : toutes les images des articles, vignettes au gabarit de l'ecran" to ChangelogTranslation(
    "Sincronización: todas las imágenes de los artículos, miniaturas con la plantilla de la pantalla",
    "- Plantilla de las miniaturas (ThumbStore): un cuadrado del ancho de la pantalla, en lugar de\n" +
        "  ancho x 180 dp. La imagen de cabecera de un artículo, mostrada a todo el ancho, ya no\n" +
        "  se amplía (medida: origen 2400x1600 -> 1080x720, frente a 742x495 antes); una imagen\n" +
        "  más pequeña que la plantilla conserva su tamaño original.\n" +
        "- `syncThumbs` -> `syncImages`: la pasada toma la miniatura declarada por el feed\n" +
        "  (archivo ThumbStore) **y** las imágenes del cuerpo (precarga de la caché de disco de Coil,\n" +
        "  mismo mecanismo que los favicons: `ImageRequest` + `execute`, caché de memoria desactivada y\n" +
        "  tamaño mínimo — es el disco lo que cuenta). Las imágenes del cuerpo son demasiado\n" +
        "  numerosas para un archivo dedicado a la plantilla.\n" +
        "- Seguimiento por artículo: `imageCached` = «todas las imágenes de este artículo están».\n" +
        "  Una imagen que falta deja el artículo pendiente, se retoma en la siguiente sincronización\n" +
        "  (antes, el marcado seguía la URL de la miniatura).\n" +
        "- `refreshFavicons()` ya no vacía toda la caché de disco (retira solo las entradas\n" +
        "  de favicons): «Actualizar favicons» tiraba de lo contrario las imágenes precargadas, y para\n" +
        "  siempre (`imageCached` quedándose en 1).\n" +
        "- Detalle de la caché: «images» (caché de Coil) en lugar de «images affichees»; textos\n" +
        "  de ayuda y notas de AGENTS al día; `articleImageUrls()` factoriza el relevo de las imágenes\n" +
        "  de un artículo (sincronización y supresión de un feed).\n" +
        "- Pruebas: 85 (`articleImageUrls`: miniatura declarada luego cuerpo, deduplicado, URL no\n" +
        "  http descartada).\n" +
        "\n" +
        "Verificado en directo en emulator-5554, servidor RSS de prueba local: en la sincronización, una\n" +
        "petición por imagen — incluida la 2.ª imagen del cuerpo (0 antes, 1 petición al abrir) ;\n" +
        "al abrir los artículos, cero peticiones (archivo local para la miniatura, caché de Coil\n" +
        "para el cuerpo) ; tras «Actualizar favicons», sigue en cero y la caché de imágenes\n" +
        "intacta (antes, toda la caché de disco se iba)."
    ),
    "2026-10-19|12:53|Article : banniere et images du corps reutilisent la miniature deja telechargee" to ChangelogTranslation(
    "Artículo: el banner y las imágenes del cuerpo reutilizan la miniatura ya descargada",
    "Sin enclosure, imageUrl es la primera <img> del cuerpo: abrirlo descargaba por segunda vez la misma imagen a tamaño completo. Las imágenes de la pantalla de artículo pasan por thumbModel() (archivo local si existe). Visor sin cambios (URL original)."
    ),
    "2026-10-19|08:48|Local : suppression confirmee, stats conservees, cache rendu, retour accueil" to ChangelogTranslation(
    "Local: supresión confirmada, estadísticas conservadas, caché liberada, vuelta al inicio",
    "- Supresión de un feed local: diálogo de confirmación («¿Desuscribirse de este feed?»),\n" +
        "  como para la desconexión de una cuenta. La papelera suprimía al primer toque.\n" +
        "- Estadísticas: las trazas de lectura/extracción ya no se van con un feed ni con\n" +
        "  una cuenta suprimida (eso era lo que ponía las estadísticas a cero). Las lecturas de un feed\n" +
        "  desaparecido se muestran bajo «Feed suprimido». Reinicio manual desde ahora: botón\n" +
        "  + confirmación en la pantalla Estadísticas, límite `Prefs.STATS_SINCE` (`statsLowerBound`), porque\n" +
        "  «pasados a leído sin abrir» se deduce de `articles.readAt`, que el reinicio no\n" +
        "  debe tocar. Clave añadida a `Prefs.ENTRIES` + prueba de las preferencias.\n" +
        "- Caché: `VACUUM` + `PRAGMA wal_checkpoint(TRUNCATE)` tras una supresión masiva\n" +
        "  (cuenta, feed, reinicio) — sin el punto de control el VACUUM solo reescribía\n" +
        "  el WAL y «Caché utilizada» subía (medida: 1,8 MB -> 120 KB). Detalle de la caché\n" +
        "  renombrado: «articles / images affichees / miniatures», y documentación al día.\n" +
        "- Ajustes: reserva al final de la lista para que la última sección (Favicons) siga\n" +
        "  legible cuando el banderín de sincronización se muestra encima.\n" +
        "- Añadir un feed local: su primera sincronización se anuncia como las demás\n" +
        "  (banderín + snackbar) en lugar de quedarse muda durante la descarga.\n" +
        "- Navegación: un feed o una carpeta suprimidos desde otra pantalla (Cuentas) devuelven el\n" +
        "  ámbito a «Todos los artículos» y el destino de retorno al inicio, incluso\n" +
        "  tras un desvío por otra página secundaria.\n" +
        "- Pruebas: 84 (límite inferior de las estadísticas añadido).\n" +
        "\n" +
        "Verificado en directo en emulator-5554, con un servidor RSS de prueba local (feeds de 3 y de\n" +
        "400 artículos): confirmación de supresión, estadísticas conservadas tras suprimir el feed\n" +
        "y luego reiniciadas, caché 1,8 MB -> 120 KB, margen inferior de Ajustes bajo el banderín,\n" +
        "snackbar al añadir, vuelta al inicio tras la supresión (+ desvío por Ajustes). Imágenes:\n" +
        "miniaturas descargadas en la sincronización (3 peticiones /thumb para 3 artículos, una\n" +
        "sola para 400 artículos que comparten la URL), imágenes a tamaño completo solo al mostrarse."
    ),
    "2026-10-18|22:49|File montante : verrou de poussee, et « tout marquer lu » pousse a tous les comptes" to ChangelogTranslation(
    "Cola de subida: bloqueo de envío, y «marcar todo como leído» envía a todas las cuentas",
    "Dos defectos encontrados al esclarecer los «envíos de varios cientos de líneas»:\n" +
        "\n" +
        "- pushQueue() partía de siete lugares, cinco de ellos fuera del bloqueo de sincronización. Dos\n" +
        "  llamadas que se solapaban releían la misma página de la cola (la lectura precede al\n" +
        "  envío, que dura un viaje de red) y enviaban dos veces las mismas líneas:\n" +
        "  dos «queue: N lines pushed» idénticos en el log para un solo marcado. Un\n" +
        "  bloqueo dedicado (pushMutex), y no syncMutex: el pipeline ya lo tiene cuando\n" +
        "  llama a la cola, y al no ser reentrante un Mutex, sería un interbloqueo.\n" +
        "\n" +
        "- Una línea sin feed («marcar todo como leído» desde «Todos los artículos») se enviaba\n" +
        "  solo a la primera cuenta cloud: los artículos de las demás seguían sin leer en el\n" +
        "  servidor, que la siguiente reconciliación reabría localmente. pushPage envía\n" +
        "  ahora el marcado global a todas las cuentas.\n" +
        "\n" +
        "Verificado de verdad en el emulador, con una cuenta Feedly reconectada: leer un\n" +
        "artículo y volver a no leído -> un POST /v3/markers y un «queue: 1 lines pushed\n" +
        "(1 pages)» cada vez, sin ningún duplicado más."
    ),
    "2026-10-18|17:34|Flux RSS locaux : etat lu conserve, ajout verrouille, suppression complete, sans plafond" to ChangelogTranslation(
    "Feeds RSS locales: estado leído conservado, adición bloqueada, supresión completa, sin tope",
    "Cinco puntos sobre los feeds introducidos a mano:\n" +
        "\n" +
        "- Estado leído: `storeArticles` recupera `unread`/`readAt` de los artículos ya conocidos para un feed\n" +
        "  local (`keepRead`), mediante `mergeIncomingArticle` y `ArticleFlags` ampliado. El archivo RSS no\n" +
        "  lleva ninguna información de lectura: cada sincronización los devolvía todos a no leídos.\n" +
        "  Las cuentas cloud mantienen lo contrario (el estado remoto manda).\n" +
        "- Adición: `PressVM.localFeedAdding` cubre el registro + la primera sincronización; el\n" +
        "  botón de la pantalla Cuentas está desactivado y muestra «Añadiendo…», `done` se llama en\n" +
        "  todos los casos (fallo incluido).\n" +
        "- Supresión de un feed local: artículos, trazas de extracción/lectura, miniaturas huérfanas\n" +
        "  (`gcThumbs`) e imágenes a tamaño completo de la caché de Coil (`articleMediaOfFeed` + `htmlImageUrls` →\n" +
        "  `purgeImages`), conservando las URL aún reclamadas por otro feed.\n" +
        "- Sin más tope de 30 feeds: `LocalProvider.stream` consulta todos los feeds (paralelismo 8\n" +
        "  conservado); el `take(30)` dejaba a una parte de las suscripciones sin artículos.\n" +
        "- Miniaturas: `syncThumbs` pasa bajo `thumbsMutex` y `syncReadLater` ya no relanza una pasada\n" +
        "  (el pipeline ya lanza una en paralelo) — dos pasadas simultáneas descargaban dos veces las mismas\n" +
        "  imágenes.\n" +
        "\n" +
        "Verificado en directo en el emulador con un servidor RSS local (32 feeds, imágenes): 32 feeds servidos\n" +
        "(30 antes), estado leído conservado tras la sincronización, supresión de un feed = 1 imagen purgada de la\n" +
        "caché de Coil + miniatura suprimida + artículos/trazas a cero, botón desactivado durante la adición,\n" +
        "y una sola petición por imagen aunque se intentara una pasada redundante (26/32 en duplicado sin\n" +
        "el bloqueo). 83 pruebas unitarias, +4 (preservación de indicadores, imágenes de un HTML)."
    ),
    "2026-10-18|13:28|Écran article, listes et Réglages : tiroir refermable, Readability, sections, balayage retour, compteur de flux" to ChangelogTranslation(
    "Pantalla de artículo, listas y Ajustes: cajón cerrable, Readability, secciones, deslizamiento de retorno, contador de feeds",
    "- Cajón cerrable en todas partes, pantalla de artículo incluida: el deslizamiento de borde\n" +
        "  se restablece allí con el cajón abierto, lo que reactiva el clic fuera del panel (el\n" +
        "  onClose del scrim de Material sigue gesturesEnabled); sigue cortado donde el gesto hacia\n" +
        "  la derecha ya tiene un sentido (artículo anterior, retorno en una lista de feeds).\n" +
        "- Readability «persistente» cortado: el modo completo fijado se desactiva en cuanto se\n" +
        "  sale de la vista de artículo, y ya no solo al volver al inicio; el\n" +
        "  deslizamiento de un artículo a otro lo conserva.\n" +
        "- Ajustes reorganizados en secciones (SettingsSection): Visualización, Inicio,\n" +
        "  Lectura de artículos, Listas de artículos, Tamaños de fuente, Sin conexión y\n" +
        "  sincronización, Favicons.\n" +
        "- Lista de una carpeta o de un feed: el deslizamiento a la derecha bajo los artículos hace\n" +
        "  la acción de retorno (como el botón de retorno) en lugar de abrir el cajón.\n" +
        "- Banderín de sincronización: «Recepción de los artículos… (Feedly, feed 1/1)» durante\n" +
        "  la pasada por feed de una cuenta (descubrimiento y luego recuperación), siendo el total\n" +
        "  el del trabajo de la fase en curso."
    ),
    "2026-10-18|11:06|Article : Readability reversible, images doubles, gestes bornes" to ChangelogTranslation(
    "Artículo: Readability reversible, imágenes duplicadas, gestos acotados",
    "Siete puntos señalados tras una sesión de lectura:\n" +
        "\n" +
        "- «marcar todo como leído» cambia a flecha de deshacer en cuanto se pulsa y el toast de\n" +
        "  éxito desaparece: el deshacer se propone antes de la escritura y del envío a la\n" +
        "  cuenta (que pueden tardar segundos), el botón ya no dice nada más.\n" +
        "- Deslizamiento de artículo sin vecino: un toast dice que no hay artículo más\n" +
        "  antiguo (hacia la izquierda) ni más reciente (hacia la derecha). Se sigue el recorrido del dedo\n" +
        "  aunque el contenido no se mueva (el gesto no tenía ninguna respuesta).\n" +
        "- Readability cortado sigue cortado: el artículo reabierto muestra la versión del feed.\n" +
        "  Cortar reescribe `content` y vuelve a poner `fullFetched` en 0; antes de sobrescribir `content`\n" +
        "  con una extracción, la versión del feed se guarda aparte en `summary` si es\n" +
        "  más rica que el extracto RSS — un artículo de feed «completo» (Next) ya no\n" +
        "  vuelve truncado al pequeño extracto tras un viaje de ida y vuelta por Readability.\n" +
        "- Miniatura del feed e imagen en línea: `isSameImage` limpia las variantes CDN\n" +
        "  (`…-1024x495.webp`, `…__800_800__overflow.jpg`), la misma foto ya no aparece\n" +
        "  dos veces en el artículo (Les Numeriques, Next).\n" +
        "- Cuerpo de artículo en texto desnudo (`…texto…<br><img …>`, Les Numeriques): los nodos\n" +
        "  de texto de primer nivel se envuelven en un `<p>`, si no el artículo mostraba\n" +
        "  su imagen sin su texto.\n" +
        "- Nota de AGENTS.md sobre las dos trampas anteriores. 3 pruebas más (79 en verde).\n" +
        "\n" +
        "Verificado en directo en emulator-5554 (Next, Les Numeriques, MiniMachines) y en la\n" +
        "base: el viaje de ida y vuelta de «marcar todo como leído» devuelve los 8 no leídos de MiniMachines,\n" +
        "el artículo de Next vuelve a 3986 bytes (versión del feed) con fullFetched = 0."
    ),
    "2026-10-18|00:28|« Tout marquer lu » Feedly : par identifiants, pas par marqueur de masse" to ChangelogTranslation(
    "«Marcar todo como leído» Feedly: por identificadores, no por marcador masivo",
    "Feedly acepta y luego ignora sus marcadores masivos (tipo «feeds» como\n" +
        "«categories», con o sin `asOf`): HTTP 200, cuerpo vacío, `markers/counts`\n" +
        "sin cambios (observado en directo en un feed con 3 no leídos). Solo `type\":\"entries\"`\n" +
        "se aplica: `FeedlyProvider.markAllRead` / `markAllReadGlobal` enumeran por tanto\n" +
        "los no leídos del feed en el servidor (`streams/ids`) y los marcan por\n" +
        "lotes de 100 identificadores.\n" +
        "\n" +
        "Efecto secundario buscado: los artículos que el servidor aún cree no leídos mientras\n" +
        "la app los marcó leídos (marcado masivo de versiones anteriores, que cayó\n" +
        "en el vacío) se recuperan de paso; si no, la siguiente reconciliación\n" +
        "los reabriría, mandando el servidor.\n" +
        "\n" +
        "Verificado en directo: feed «Le comptoir du hardware» (3 no leídos en el servidor,\n" +
        "0 en local) → «marcar todo como leído» → GET streams/ids (3) y luego POST markers\n" +
        "entries (200) → 0 no leído en el servidor, lista local vacía y estable tras una\n" +
        "sincronización manual. Pruebas +2 (carga útil `entries`, feed global)."
    ),
    "2026-10-17|23:38|« Tout marquer lu » atteint vraiment le serveur (et la file se vide)" to ChangelogTranslation(
    "«Marcar todo como leído» llega realmente al servidor (y la cola se vacía)",
    "- El marcado en bloque no llegaba a Feedly en la vista «Todos los artículos»: la línea\n" +
        "  de cola sin feed se tiraba sin red, así que la siguiente sincronización reabría los artículos.\n" +
        "  Ahora vale «toda la cuenta» (Feedly no tiene tipo global: su categoría\n" +
        "  `global.all`), y `bulkMarkAllRead` fuerza un repliegue artículo por artículo en una cuenta que\n" +
        "  no sabe marcar en bloque.\n" +
        "- La cola de subida ya no se vacía en cada arranque: el estado inicial de `provider` es\n" +
        "  «local» mientras no se lea la preferencia, y el colector vaciaba la cola en *cada*\n" +
        "  creación del ViewModel (las acciones pendientes nunca salían) — filtrado por `drop(1)`.\n" +
        "- `pendingSync` solo devuelve 100 líneas: `pushQueue` las encadena (20 páginas como máximo) en lugar de\n" +
        "  detenerse en la primera, y la reconciliación protege **toda** la cola (`pendingReadIds`)\n" +
        "  en lugar de su primera página — eso era lo que reabría los artículos marcados localmente pero\n" +
        "  aún no enviados. Misma corrección para Read later.\n" +
        "- El icono «marcar todo como leído» se convierte en «deshacer» en la barra superior mientras no se haya\n" +
        "  salido de la página; la pastilla inferior se borra tras 6 s."
    ),
    "2026-10-17|19:52|File montante poussee dans l'ordre + badges de geste article + voisins rattrapes" to ChangelogTranslation(
    "Cola de subida enviada en orden + distintivos de gesto de artículo + vecinos recuperados",
    "pushQueue: vaciado por segmentos consecutivos del mismo tipo (syncActionRuns) en lugar de agrupar por tipo. Un deshacer ('unread') añadido tras un markAllRead aún en cola sale ahora DESPUÉS de él: el servidor ya no vuelve a marcar todo el feed como leído y la reconciliación ya no sobrescribe el deshacer. También corrige la inversión read/unread sin conexión.\n" +
        "\n" +
        "ArticleScreen: durante el deslizamiento, el icono sigue la acción configurada en ese sentido (estrella, leído/no leído, compartir, Instapaper, Readability); la flecha de navegación solo aparece si el sentido navega realmente a un vecino existente.\n" +
        "\n" +
        "ArticleScreen: los vecinos congelados se recuperan mientras la lista capturada esté vacía (reanudación tras la muerte del proceso): ya no hay deslizamiento de navegación muerto."
    ),
    "2026-10-17|17:55|Corrige le crash a l'ouverture d'un flux (liste imbriquee) + tirage capte sous le dernier article" to ChangelogTranslation(
    "Corrige el fallo al abrir un feed (lista anidada) + arrastre captado bajo el último artículo",
    ""
    ),
    "2026-10-17|17:34|Pull-to-refresh: LazyColumn toujours présent pour détecter le geste même en zone vide" to ChangelogTranslation(
    "Pull-to-refresh: LazyColumn siempre presente para detectar el gesto incluso en zona vacía",
    ""
    ),
    "2026-10-17|17:02|Gestes article configurables + undo + Readability icone + historique 31j + newerThan serveur" to ChangelogTranslation(
    "Gestos de artículo configurables + deshacer + icono Readability + historial 31 d + newerThan servidor",
    ""
    ),
    "2026-10-17|17:01|Pull-to-refresh: zone vide détectée (LazyColumn toujours présent)" to ChangelogTranslation(
    "Pull-to-refresh: zona vacía detectada (LazyColumn siempre presente)",
    ""
    ),
    "2026-10-16|23:42|Article: double-tap et pastille unifies sur toggleReadability, meme icone, espace bandeau" to ChangelogTranslation(
    "Artículo: doble toque y pastilla unificados en toggleReadability, mismo icono, espacio del banderín",
    ""
    ),
    "2026-10-16|23:17|Readability: icone pleine si epingle ou complet, coupure toujours possible" to ChangelogTranslation(
    "Readability: icono relleno si está fijado o completo, corte siempre posible",
    ""
    ),
    "2026-10-16|22:51|Feedly newerThan serveur a 1 mois (31j) + message lenteur au-dela" to ChangelogTranslation(
    "Feedly newerThan servidor a 1 mes (31 d) + mensaje de lentitud más allá",
    ""
    ),
    "2026-10-16|22:30|Historique: 1 mois = 31 jours fixes (Feedly), 2+ calendaires" to ChangelogTranslation(
    "Historial: 1 mes = 31 días fijos (Feedly), 2+ calendario",
    ""
    ),
    "2026-10-16|22:24|Historique par defaut: 3 mois -> 1 mois (fenetre Feedly)" to ChangelogTranslation(
    "Historial por defecto: 3 meses -> 1 mes (ventana de Feedly)",
    ""
    ),
    "2026-10-16|22:05|Reglages: detail du cache (articles, images, miniatures)" to ChangelogTranslation(
    "Ajustes: desglose de la caché (artículos, imágenes, miniaturas)",
    ""
    ),
    "2026-10-16|20:03|Sync: tete parallele, compteurs mutualises, repli dossier conditionne" to ChangelogTranslation(
    "Sincronización: cabecera en paralelo, contadores compartidos, repliegue por carpeta condicionado",
    ""
    ),
    "2026-10-16|19:11|Sauvegarde: readlater_hashes et favicon_resolved exclus (caches, jamais restaures)" to ChangelogTranslation(
    "Copia de seguridad: readlater_hashes y favicon_resolved excluidos (cachés, nunca restaurados)",
    ""
    ),
    "2026-10-16|19:03|Readability: icone epinglable + persistance reglable (defaut: coupe a l accueil)" to ChangelogTranslation(
    "Readability: icono fijable + persistencia ajustable (por defecto: se corta al volver al inicio)",
    ""
    ),
    "2026-10-16|18:43|A propos: retrait des mentions Inoreader" to ChangelogTranslation(
    "Acerca de: eliminación de las menciones a Inoreader",
    ""
    ),
    "2026-10-16|18:39|A propos: resume cherchable des fonctionnalites et regles" to ChangelogTranslation(
    "Acerca de: resumen buscable de funciones y reglas",
    ""
    ),
    "2026-10-16|18:17|Sauvegarde: dossiers locaux seuls, en-tete et compteurs dedupliques" to ChangelogTranslation(
    "Copia de seguridad: solo carpetas locales, encabezado y contadores sin duplicados",
    ""
    ),
    "2026-10-16|18:06|Menu appui long: largeur au contenu (IntrinsicSize.Max)" to ChangelogTranslation(
    "Menú de pulsación larga: ancho ajustado al contenido (IntrinsicSize.Max)",
    ""
    ),
    "2026-10-16|18:02|Menu appui long: fond neutre, largeur au contenu" to ChangelogTranslation(
    "Menú de pulsación larga: fondo neutro, ancho ajustado al contenido",
    ""
    ),
    "2026-10-16|17:57|Menu appui long: libelles complets visibles, menu decale a gauche si besoin" to ChangelogTranslation(
    "Menú de pulsación larga: etiquetas completas visibles, menú desplazado a la izquierda si hace falta",
    ""
    ),
    "2026-10-16|17:46|Menu appui long: une seule ligne par option, compteur en suffixe" to ChangelogTranslation(
    "Menú de pulsación larga: una sola línea por opción, contador como sufijo",
    ""
    ),
    "2026-10-16|17:15|Menu appui long: libelles complets (2 lignes), ombre portee" to ChangelogTranslation(
    "Menú de pulsación larga: etiquetas completas (2 líneas), sombra",
    ""
    ),
    "2026-10-16|17:04|Menu appui long: ancre au point d appui (surface explicite), bascule en bas de liste" to ChangelogTranslation(
    "Menú de pulsación larga: anclado al punto de pulsación (superficie explícita), conmutador al final de la lista",
    ""
    ),
    "2026-10-16|01:28|Instapaper : tri alphabétique des tags, recherche pour filtrer les tags, boutons fixes en bas de la modale" to ChangelogTranslation(
    "Instapaper: orden alfabético de las etiquetas, búsqueda para filtrar etiquetas, botones fijos al pie de la ventana",
    ""
    ),
    "2026-10-16|00:53|Sauvegarde : ajout des infos version/build au fichier de sauvegarde et à l'écran ; harmonisation de la source de date de build ; remplacement d'export/import par sauvegarde/restauration" to ChangelogTranslation(
    "Copia de seguridad: información de versión/build añadida al archivo y a la pantalla; fuente de fecha de compilación unificada; exportación/importación sustituidas por copia/restauración",
    ""
    ),
    "2026-10-15|20:10|Correction : position du menu contextuel d'appui long près de l'article tapé" to ChangelogTranslation(
    "Corrección: posición del menú contextual de pulsación larga junto al artículo pulsado",
    ""
    ),
    "2026-10-15|17:58|Correction : ancrage du menu d'appui long à la position du tap plutôt qu'au centre" to ChangelogTranslation(
    "Corrección: menú de pulsación larga anclado a la posición del toque en lugar del centro",
    ""
    ),
    "2026-10-15|16:36|Menu appui long: marquer lus les plus récents/anciens articles" to ChangelogTranslation(
    "Menú de pulsación larga: marcar como leídos los artículos más recientes/antiguos",
    "- Pulsación larga en el cuerpo de una fila → menú centrado con dos acciones:\n" +
        "  marcar como leídos los artículos más recientes o más antiguos que el ancla\n" +
        "- El ancla y los favoritos/Read later quedan excluidos del marcado\n" +
        "- splitAround() probada unitariamente (ancla al inicio, al final, desconocida)\n" +
        "- markFeedRead() recurre a markArticlesRead() cuando hay exclusiones\n" +
        "  (favoritos/read later), en lugar del marcado por flujo silencioso\n" +
        "- DAO: allUnreadExcludedIds, feedsUnreadExcludedIds, allMarkableIds,\n" +
        "  feedsMarkableIds, feedOfIds, enqueueAll + ArticleFeed\n" +
        "\n" +
        "Co-authored-by: Auto Commit"
    ),
    "2026-10-15|15:53|Favicons directs: icone declaree du site (link rel=icon) + repli initiale" to ChangelogTranslation(
    "Favicons directos: icono declarado del sitio (link rel=icon) + repliegue a la inicial",
    ""
    ),
    "2026-10-15|15:08|Bouton bas: arret centre sur dernier non-lu simple (hors etoile/read later)" to ChangelogTranslation(
    "Botón abajo: se detiene en el último no leído simple (sin estrella/read later)",
    ""
    ),
    "2026-10-15|14:52|Bouton bas: 1er appui fin des non-lus, 2e tout en bas (hors favoris/read later)" to ChangelogTranslation(
    "Botón abajo: 1er toque al final de los no leídos, 2.º hasta el fondo (sin favoritos/read later)",
    ""
    ),
    "2026-10-15|14:19|Navigation: fondu 700ms -> 150ms, reset perimetre resserre" to ChangelogTranslation(
    "Navegación: fundido 700ms -> 150ms, reinicio del ámbito más ajustado",
    ""
    ),
    "2026-10-15|14:12|Retour accueil: reset perimetre apres le fondu (delay 1s)" to ChangelogTranslation(
    "Vuelta al inicio: reinicio del ámbito tras el fundido (retardo 1s)",
    ""
    ),
    "2026-10-15|13:57|Retour accueil: reset perimetre a l arrivee, ecran quitte intact" to ChangelogTranslation(
    "Vuelta al inicio: reinicio del ámbito al llegar, pantalla abandonada intacta",
    ""
    ),
    "2026-10-15|12:07|Changement de flux: plus de flash des anciens articles (initial null)" to ChangelogTranslation(
    "Cambio de flujo: ya no parpadean los artículos antiguos (inicial null)",
    ""
    ),
    "2026-10-15|12:00|Teinte fin de ligne sombre: outlineVariant natif (#49454F)" to ChangelogTranslation(
    "Tinte de fin de fila en oscuro: outlineVariant nativo (#49454F)",
    ""
    ),
    "2026-10-15|11:53|Teinte fin de ligne sombre: contour pur (0.0)" to ChangelogTranslation(
    "Tinte de fin de fila en oscuro: contorno puro (0.0)",
    ""
    ),
    "2026-10-15|11:50|Teinte fin de ligne: sombre 0.15, clair eclairci (0.07 vers noir)" to ChangelogTranslation(
    "Tinte de fin de fila: oscuro 0.15, claro aclarado (0.07 hacia negro)",
    ""
    ),
    "2026-10-15|11:44|Bouton de fin de ligne: teinte unique assombrie (sombre + clair, toutes actions)" to ChangelogTranslation(
    "Botón de fin de fila: tinte único oscurecido (oscuro + claro, todas las acciones)",
    ""
    ),
    "2026-10-15|11:38|Nuit: snackbar et rond lu/non-lu legerement assombris" to ChangelogTranslation(
    "Noche: snackbar y círculo leído/no leído ligeramente oscurecidos",
    ""
    ),
    "2026-10-15|11:22|Desabonnement local: purge aussi les miniatures orphelines" to ChangelogTranslation(
    "Desuscripción local: purga también las miniaturas huérfanas",
    ""
    ),
    "2026-10-15|11:02|Comptes: reconnexion remplace le jeton sur place (plus de doublon)" to ChangelogTranslation(
    "Cuentas: la reconexión sustituye el token en su sitio (sin duplicados)",
    ""
    ),
    "2026-10-15|10:48|Premier chargement: repli dossier immediat via healFeed (sans attendre les compteurs)" to ChangelogTranslation(
    "Primera carga: repliegue a la carpeta inmediato mediante healFeed (sin esperar a los contadores)",
    ""
    ),
    "2026-10-15|10:29|Snackbar fantome et compteur local: syncStep remis a null, account recharge" to ChangelogTranslation(
    "Snackbar fantasma y contador local: syncStep vuelto a null, account recargado",
    ""
    ),
    "2026-10-15|10:07|Synchro: file par lot, favicons paralleles, drapeaux en 1 requete, timings" to ChangelogTranslation(
    "Sincronización: cola por lotes, favicons en paralelo, indicadores en 1 consulta, tiempos",
    ""
    ),
    "2026-10-15|09:23|Rattrapage: nouvel essai compteurs + avertissement si injoignables" to ChangelogTranslation(
    "Recuperación: nuevos intentos de contadores + aviso si no responden",
    ""
    ),
    "2026-10-15|08:56|Premier chargement: verification des flux integree (decouverte + rattrapage)" to ChangelogTranslation(
    "Primera carga: verificación de flujos integrada (descubrimiento + recuperación)",
    ""
    ),
    "2026-10-15|00:13|Découpe FavorisScreen en son propre fichier" to ChangelogTranslation(
    "Divide FavorisScreen en su propio archivo",
    "Mueve FavorisScreen y sus helpers privados (FavScopeChip, FavScopeChooser,\n" +
        "FavChoiceRow) de StreamScreen.kt a un nuevo archivo FavorisScreen.kt,\n" +
        "coherente con la estructura 1 pantalla = 1 archivo (ArticleScreen.kt,\n" +
        "SubscriptionsScreen.kt, etc.). Limpia los imports muertos y las variables\n" +
        "sin usar (snackbar, scope)."
    ),
    "2026-10-14|23:23|Rattrapage: repli par dossier quand le flux propre est muet" to ChangelogTranslation(
    "Recuperación: repliegue por carpeta cuando el propio flujo no responde",
    ""
    ),
    "2026-10-14|23:15|Rattrapage des flux sous-approvisionnes + pages vides suivies (borne 3)" to ChangelogTranslation(
    "Recuperación de flujos con pocos artículos + páginas vacías seguidas (límite 3)",
    ""
    ),
    "2026-10-14|22:29|Connexion: premiere synchro en un seul passage (plus de synchro + backfill)" to ChangelogTranslation(
    "Conexión: primera sincronización en una sola pasada (ya no sincronización + backfill)",
    ""
    ),
    "2026-10-14|22:20|Filtre lu/non-lu memorise par flux (defaut global conserve)" to ChangelogTranslation(
    "Filtro leído/no leído memorizado por flujo (se mantiene el valor global por defecto)",
    ""
    ),
    "2026-10-14|22:01|Sauvegarde/Restauration: vue dediee sous Comptes + date de derniere sauvegarde" to ChangelogTranslation(
    "Copia de seguridad/Restauración: vista propia en Cuentas + fecha de la última copia",
    ""
    ),
    "2026-10-14|15:54|Cache et desabonnement: purger aussi le contenu Readability (content, traces)" to ChangelogTranslation(
    "Caché y baja de flujo: se purga también el contenido de Readability (content, rastros)",
    ""
    ),
    "2026-10-14|15:36|Backfill par flux avec arret au quota; read-later pagine jusqu epuisement" to ChangelogTranslation(
    "Backfill por flujo con parada al alcanzar la cuota; read-later paginado hasta agotarse",
    ""
    ),
    "2026-10-14|14:58|Backfill: rafraichit listes et compteurs apres la taille (sinon perimes)" to ChangelogTranslation(
    "Backfill: actualiza listas y contadores tras el recorte (si no, quedan obsoletos)",
    ""
    ),
    "2026-10-14|14:18|Desabonnement serveur: articles et miniatures des flux retires supprimes" to ChangelogTranslation(
    "Baja en el servidor: se eliminan artículos y miniaturas de los flujos retirados",
    ""
    ),
    "2026-10-14|13:42|Nouveau flux: approvisionnement dedie a la decouverte (memes bornes)" to ChangelogTranslation(
    "Nuevo flujo: aprovisionamiento dedicado al descubrimiento (mismos límites)",
    ""
    ),
    "2026-10-14|13:20|Reglages: historique renomme (3 mois defaut, hors favoris), echelle accueil rebesee, source favicons + regle export" to ChangelogTranslation(
    "Ajustes: historial renombrado (3 meses por defecto, sin favoritos), escala de inicio reducida, origen de los favicons + regla de exportación",
    ""
    ),
    "2026-10-14|12:47|Backfill: etapes taille et miniatures annoncees (plus de bandeau fige)" to ChangelogTranslation(
    "Backfill: se anuncian las etapas de recorte y de miniaturas (ya no hay banda congelada)",
    ""
    ),
    "2026-10-14|12:38|Backfill: compteur historique borne au plafond (lus/plafond, jamais inverse)" to ChangelogTranslation(
    "Backfill: contador de historial acotado al límite (leídos/límite, nunca invertido)",
    ""
    ),
    "2026-10-14|11:26|Deconnexion: annulation non avalee, menage ordonne, balayage orphelins" to ChangelogTranslation(
    "Desconexión: cancelación no silenciada, limpieza ordenada, barrido de huérfanos",
    ""
    ),
    "2026-10-14|10:34|Backfill borne au quota et a la fenetre historique (reglage mois exporte, compteur X/Y)" to ChangelogTranslation(
    "Backfill acotado a la cuota y a la ventana de historial (ajuste de meses exportado, contador X/Y)",
    ""
    ),
    "2026-10-14|08:56|1ere connexion: accueil vivant de suite, synchro puis historique sequences, deconnexion annule tout" to ChangelogTranslation(
    "Primera conexión: inicio activo de inmediato, sincronización y luego historial secuenciados, la desconexión cancela todo",
    ""
    ),
    "2026-10-14|08:18|Connexion Feedly: retour Accueil des le jeton, premiere synchro ensuite" to ChangelogTranslation(
    "Conexión Feedly: vuelta a Inicio en cuanto llega el token, primera sincronización después",
    ""
    ),
    "2026-10-14|01:12|Backfill: taille au quota avant les miniatures (ni images perdues ni repousse)" to ChangelogTranslation(
    "Backfill: recorte a la cuota antes de las miniaturas (sin imágenes perdidas ni retrasadas)",
    ""
    ),
    "2026-10-14|01:03|Synchro manuelle sans source: message au lieu du pipeline a vide (dont favicons)" to ChangelogTranslation(
    "Sincronización manual sin fuente: mensaje en lugar del pipeline vacío (favicons incluidos)",
    ""
    ),
    "2026-10-14|00:53|Doc: Feedly sans client ID (page integree + jeton de session), OAuth generique pour Inoreader" to ChangelogTranslation(
    "Doc: Feedly sin client ID (página integrada + token de sesión), OAuth genérico para Inoreader",
    ""
    ),
    "2026-10-14|00:30|OAuth: retour Accueil (pas Comptes) avant la premiere synchro" to ChangelogTranslation(
    "OAuth: vuelta a Inicio (no a Cuentas) antes de la primera sincronización",
    ""
    ),
    "2026-10-14|00:23|Lancement: pas de synchro sans source; pas de favicons au lancement (manuel inchange)" to ChangelogTranslation(
    "Arranque: sin sincronización si no hay fuente; sin favicons al arrancar (manual sin cambios)",
    ""
    ),
    "2026-10-14|00:16|OAuth webview: retour comptes des le jeton, premiere synchro dans le scope du modele" to ChangelogTranslation(
    "OAuth WebView: vuelta a cuentas en cuanto llega el token, primera sincronización en el scope del modelo",
    ""
    ),
    "2026-10-14|00:11|Deconnexion: le dialogue annonce la suppression des articles et miniatures" to ChangelogTranslation(
    "Desconexión: el diálogo avisa de la eliminación de artículos y miniaturas",
    ""
    ),
    "2026-10-14|00:05|OAuth webview: retour automatique a la page des comptes apres connexion reussie" to ChangelogTranslation(
    "OAuth WebView: vuelta automática a la página de cuentas tras una conexión correcta",
    ""
    ),
    "2026-10-13|23:59|429: delai via X-RateLimit-Reset de Feedly (affiche le header), libelle heures" to ChangelogTranslation(
    "429: espera mediante X-RateLimit-Reset de Feedly (muestra la cabecera), etiqueta en horas",
    ""
    ),
    "2026-10-13|23:51|Bandeau: boutons haut-bas a 8dp; accueil vide explique; 429 Feedly avec delai; reconciliation/read-later insensibles aux erreurs" to ChangelogTranslation(
    "Banda: botones arriba/abajo a 8dp; inicio vacío explicado; 429 de Feedly con espera; reconciliación/read-later insensibles a los errores",
    ""
    ),
    "2026-10-13|23:26|Boutons haut-bas souleves au-dessus du bandeau quand il est visible" to ChangelogTranslation(
    "Botones arriba/abajo elevados por encima de la banda cuando está visible",
    ""
    ),
    "2026-10-13|23:21|Read later: saute l import quand le tableau est inchange (hash des IDs)" to ChangelogTranslation(
    "Read later: omite la importación cuando la lista no ha cambiado (hash de los IDs)",
    ""
    ),
    "2026-10-13|22:55|Synchro: Read later en parallele des miniatures (supervisorScope, Read later silencieux)" to ChangelogTranslation(
    "Sincronización: Read later en paralelo con las miniaturas (supervisorScope, Read later silencioso)",
    ""
    ),
    "2026-10-13|22:51|Synchro sans perimetre, y compris sur les favoris Read later (supprime reloadReadLater)" to ChangelogTranslation(
    "Sincronización sin ámbito, también sobre los favoritos de Read later (elimina reloadReadLater)",
    ""
    ),
    "2026-10-13|22:37|Retention: ne balaie que les flux en depassement (GROUP BY au lieu de tous les flux)" to ChangelogTranslation(
    "Retención: solo barre los flujos que superan el límite (GROUP BY en vez de todos los flujos)",
    ""
    ),
    "2026-10-12|23:55|Reconciliation: fusionne les deux lectures en une requete (id, unread) par paquet" to ChangelogTranslation(
    "Reconciliación: fusiona las dos lecturas en una consulta (id, unread) por lote",
    ""
    ),
    "2026-10-12|23:49|Uniformise les paquets SQLite a 500 (miniatures, etats lus, suppressions)" to ChangelogTranslation(
    "Uniformiza los lotes de SQLite a 500 (miniaturas, estados leídos, eliminaciones)",
    ""
    ),
    "2026-10-12|23:43|Miniatures: palier de progression temporel (200 ms max) au lieu du palier par nombre" to ChangelogTranslation(
    "Miniaturas: paso de progreso temporal (200 ms máx.) en lugar del paso por número",
    ""
    ),
    "2026-10-12|23:38|Miniatures: palier de progression adaptatif (5 pour cent du total, min 1)" to ChangelogTranslation(
    "Miniaturas: paso de progreso adaptativo (5 por ciento del total, mín. 1)",
    ""
    ),
    "2026-10-12|23:30|Miniatures: compteur 0/total immediat; index couvrant pour pendingThumbUrls (DB v5)" to ChangelogTranslation(
    "Miniaturas: contador 0/total inmediato; índice cubriente para pendingThumbUrls (DB v5)",
    ""
    ),
    "2026-10-12|23:17|Supprime la synchro planifiee Worker (synchro uniquement app ouverte)" to ChangelogTranslation(
    "Elimina la sincronización programada del Worker (sincronización solo con la app abierta)",
    ""
    ),
    "2026-10-12|23:05|Sync: etape Reception precise la source (Feedly/flux locaux); message Pas de reseau sans reseau" to ChangelogTranslation(
    "Sync: la etapa Recepción indica la fuente (Feedly/flujos locales); mensaje Sin red cuando no hay red",
    ""
    ),
    "2026-10-12|22:53|Refresh sans indicateur; Worker sur pipeline partage avec indicateurs (barre+bandeau)" to ChangelogTranslation(
    "Actualización sin indicador; Worker sobre el pipeline compartido con indicadores (barra + banda)",
    ""
    ),
    "2026-10-12|17:39|Retention au seul quota par flux, purge 30 jours supprimee" to ChangelogTranslation(
    "Retención solo por la cuota de cada flujo, purga de 30 días eliminada",
    ""
    ),
    "2026-10-12|17:20|Toast applicatif remonte au-dessus du bandeau (setGravity sans effet depuis API 30)" to ChangelogTranslation(
    "Toast de la aplicación elevado por encima de la banda (setGravity sin efecto desde API 30)",
    ""
    ),
    "2026-10-12|17:16|Actualiser favicons : progression dans la snackbar (syncMsg), plus de toasts" to ChangelogTranslation(
    "Actualizar favicons: progreso en la snackbar (syncMsg), sin más toasts",
    ""
    ),
    "2026-10-12|16:57|Actualiser favicons : favicons uniquement, ne touche plus aux miniatures" to ChangelogTranslation(
    "Actualizar favicons: solo favicons, ya no toca las miniaturas",
    ""
    ),
    "2026-10-12|16:52|Vider le cache ne supprime plus les articles (images uniquement)" to ChangelogTranslation(
    "Vaciar la caché ya no elimina artículos (solo imágenes)",
    ""
    ),
    "2026-10-12|16:41|Synchro: pas de bandeau sans message (refresh allume syncing sans syncMsg) + effet unique" to ChangelogTranslation(
    "Sincronización: sin banda sin mensaje (refresh activa syncing sin syncMsg) + efecto único",
    ""
    ),
    "2026-10-12|16:30|Synchro: bandeau flottant d'origine (padding 12dp du slot par defaut) + bandeau persistant jusqu'au message final" to ChangelogTranslation(
    "Sincronización: banda flotante original (padding de 12dp del slot por defecto) + banda persistente hasta el mensaje final",
    ""
    ),
    "2026-10-12|16:21|Synchro: bandeau via SnackbarHost d'origine + slot live (meme geometrie, compteur sans flicker)" to ChangelogTranslation(
    "Sincronización: banda mediante el SnackbarHost original + slot en vivo (misma geometría, contador sin parpadeo)",
    ""
    ),
    "2026-10-12|16:12|Synchro: compteur de miniatures dans le bandeau (Téléchargement des miniatures… X/Y)" to ChangelogTranslation(
    "Sincronización: contador de miniaturas en la banda (Descargando miniaturas… X/Y)",
    ""
    ),
    "2026-10-12|14:21|Ajout de la date de génération de l'APK sous la version" to ChangelogTranslation(
    "Añadida la fecha de compilación del APK bajo la versión",
    ""
    ),
    "2026-10-12|02:26|Synchro: barre au-dessus du titre sur toutes les vues (Column explicite pour ne pas etre couverte par TopAppBar)" to ChangelogTranslation(
    "Sincronización: barra sobre el título en todas las vistas (Column explícita para que TopAppBar no la cubra)",
    ""
    ),
    "2026-10-11|23:20|UI: barre de progression de synchronisation (SyncProgress) visible depuis toutes les vues" to ChangelogTranslation(
    "UI: barra de progreso de sincronización (SyncProgress) visible desde todas las vistas",
    ""
    ),
    "2026-10-11|22:56|UI: snackbar de synchronisation persistante au niveau racine avec durée indéfinie par étape et mise à jour lors des changements de vue" to ChangelogTranslation(
    "UI: snackbar de sincronización persistente en el nivel raíz con duración indefinida por paso y actualización al cambiar de vista",
    ""
    ),
    "2026-10-11|16:45|Reglages: bouton favicons resserre (padding + retour ligne)" to ChangelogTranslation(
    "Ajustes: botón de favicons más compacto (padding + salto de línea)",
    ""
    ),
    "2026-10-11|16:36|Reglages: bouton favicons/miniatures tonal avec icone + progression" to ChangelogTranslation(
    "Ajustes: botón tonal de favicons/miniaturas con icono + progreso",
    ""
    ),
    "2026-10-11|16:30|Reglages: actualisation images dans le modele (survit a la navigation) + toasts etapes, bouton renomme" to ChangelogTranslation(
    "Ajustes: actualización de imágenes en el modelo (sobrevive a la navegación) + toasts por pasos, botón renombrado",
    ""
    ),
    "2026-10-11|16:13|Synchro: etapes miniatures + favicons (syncFavicons a chaque synchro)" to ChangelogTranslation(
    "Sincronización: pasos de miniaturas + favicons (syncFavicons en cada sincronización)",
    ""
    ),
    "2026-10-11|16:07|Synchro: grandes etapes dans le bandeau (envoi, articles, Read later)" to ChangelogTranslation(
    "Sincronización: pasos principales en la banda (envío, artículos, Read later)",
    ""
    ),
    "2026-10-11|16:00|Accueil: pull-to-refresh (rond geste uniquement); delai rond 300->100ms" to ChangelogTranslation(
    "Inicio: pull-to-refresh (el indicador solo sigue el gesto); retardo del indicador 300->100ms",
    ""
    ),
    "2026-10-11|15:54|Pull-to-refresh: le rond s'efface au relachement, la synchro garde barre+bouton" to ChangelogTranslation(
    "Pull-to-refresh: el indicador desaparece al soltar, la sincronización conserva barra+botón",
    ""
    ),
    "2026-10-11|15:43|Pull-to-refresh: le rond ne suit que le geste, plus les synchros de fond" to ChangelogTranslation(
    "Pull-to-refresh: el indicador solo sigue el gesto, no las sincronizaciones en segundo plano",
    ""
    ),
    "2026-10-11|15:35|Favicons: Actualiser vide et re-telecharge aussitot (abonnements + miniatures)" to ChangelogTranslation(
    "Favicons: Actualizar vacía y vuelve a descargar al instante (suscripciones + miniaturas)",
    ""
    ),
    "2026-10-11|15:10|Synchro manuelle: annulee (pas de queue) si une synchro est en cours" to ChangelogTranslation(
    "Sincronización manual: cancelada (sin cola) si ya hay una sincronización en curso",
    ""
    ),
    "2026-10-11|15:04|Synchro: verrou partage (un seul telechargement a la fois), fraicheur reverify sous verrou" to ChangelogTranslation(
    "Sincronización: bloqueo compartido (una sola descarga a la vez), frescura reverificada bajo el bloqueo",
    ""
    ),
    "2026-10-11|14:37|Synchro: lancement, bouton et planifiee identiques (file + articles + Read later); lancement coupe = rien recupere" to ChangelogTranslation(
    "Sincronización: inicio, botón y programada idénticos (cola + artículos + Read later); inicio interrumpido = nada recuperado",
    ""
    ),
    "2026-10-11|00:19|Favoris: filtre par défaut défini sur « Tous les favoris » (all)" to ChangelogTranslation(
    "Favoritos: filtro por defecto establecido en «Todos los favoritos» (all)",
    ""
    ),
    "2026-10-11|00:04|Build: sign release build with debug key for testing/installation" to ChangelogTranslation(
    "Build: firma del build release con la clave debug para pruebas/instalación",
    ""
    ),
    "2026-10-10|23:55|Build & features: ajout sauvegarde des lus locaux, correction de recherche, APK release" to ChangelogTranslation(
    "Build y funciones: añadido respaldo de los leídos locales, corrección de la búsqueda, APK release",
    ""
    ),
    "2026-10-10|23:17|Etoile Feedly = Read Later du compte (markAsSaved/markAsUnsaved)" to ChangelogTranslation(
    "Estrella de Feedly = Read Later de la cuenta (markAsSaved/markAsUnsaved)",
    ""
    ),
    "2026-10-10|22:17|Vues liste/compacte: espace sous le dernier article (boutons haut/bas)" to ChangelogTranslation(
    "Vistas lista/compacta: espacio bajo el último artículo (botones arriba/abajo)",
    ""
    ),
    "2026-10-10|22:12|Comptes Instapaper: retire la ligne d'etat dossiers+tags" to ChangelogTranslation(
    "Cuentas de Instapaper: eliminada la línea de estado de carpetas+etiquetas",
    ""
    ),
    "2026-10-10|21:58|Sessions expirees: detection 401/403 + reinvite dans Comptes" to ChangelogTranslation(
    "Sesiones caducadas: detección 401/403 + nueva invitación en Cuentas",
    ""
    ),
    "2026-10-10|21:49|Instapaper: session web auto a la connexion, plus de second bouton" to ChangelogTranslation(
    "Instapaper: sesión web automática al iniciar sesión, sin segundo botón",
    ""
    ),
    "2026-10-10|21:43|Comptes Instapaper: options d'envoi seulement si connecte" to ChangelogTranslation(
    "Cuentas de Instapaper: opciones de envío solo si hay conexión",
    ""
    ),
    "2026-10-10|18:06|Instapaper: dossiers + tags via session web, sans cle ni OAuth" to ChangelogTranslation(
    "Instapaper: carpetas + etiquetas vía sesión web, sin clave ni OAuth",
    ""
    ),
    "2026-10-10|00:17|Instapaper: dossier + tags au choix via API v2 (mode direct inchange)" to ChangelogTranslation(
    "Instapaper: carpeta + etiquetas a elección vía API v2 (modo directo sin cambios)",
    ""
    ),
    "2026-10-09|23:45|Swipes liste: seuil double (144 px, course 320 px)" to ChangelogTranslation(
    "Deslizamientos en la lista: umbral duplicado (144 px, recorrido 320 px)",
    ""
    ),
    "2026-10-09|23:40|Synchro lancement: meme message que synchro manuelle" to ChangelogTranslation(
    "Sincronización de inicio: mismo mensaje que la sincronización manual",
    ""
    ),
    "2026-10-09|23:35|Worker: meme fenetre anti-doublon qu'au lancement" to ChangelogTranslation(
    "Worker: misma ventana anti-duplicados que en el inicio",
    ""
    ),
    "2026-10-09|23:09|Lancement sans synchro: ni animation ni chargement bruyant" to ChangelogTranslation(
    "Inicio sin sincronización: sin animación ni carga ruidosa",
    ""
    ),
    "2026-10-09|22:57|Synchro sautee au lancement: totalement silencieuse" to ChangelogTranslation(
    "Sincronización omitida en el inicio: totalmente silenciosa",
    ""
    ),
    "2026-10-09|22:36|Synchro lancement: fenetre = frequence (defaut 10 min)" to ChangelogTranslation(
    "Sincronización de inicio: ventana = frecuencia (10 min por defecto)",
    ""
    ),
    "2026-10-09|19:51|Reglages: icones d'article dans une modale" to ChangelogTranslation(
    "Ajustes: iconos de artículo en un diálogo",
    ""
    ),
    "2026-10-09|19:15|Article: icones d'action configurables (choix + ordre)" to ChangelogTranslation(
    "Artículo: iconos de acción configurables (selección + orden)",
    ""
    ),
    "2026-10-09|19:02|Article: le voisin ouvert par swipe repart du haut" to ChangelogTranslation(
    "Artículo: el vecino abierto con el deslizamiento empieza desde arriba",
    ""
    ),
    "2026-10-09|11:27|Listes de flux: tirer vers le bas synchronise" to ChangelogTranslation(
    "Listas de fuentes: deslizar hacia abajo sincroniza",
    ""
    ),
    "2026-10-08|23:21|Article: ajout du bouton Instapaper à gauche du bouton favoris" to ChangelogTranslation(
    "Artículo: añadido el botón Instapaper a la izquierda del botón de favoritos",
    ""
    ),
    "2026-10-08|18:14|A propos: mention OpenCode, Muse Spark et auteur" to ChangelogTranslation(
    "Acerca de: mención de OpenCode, Muse Spark y autor",
    ""
    ),
    "2026-10-08|18:03|Sauvegarde: secrets proteges, stats sans doublons, favoris affiches" to ChangelogTranslation(
    "Copia de seguridad: secretos protegidos, estadísticas sin duplicados, favoritos mostrados",
    ""
    ),
    "2026-10-08|17:32|Swipe vers la droite configurable (memes options que vers la gauche)" to ChangelogTranslation(
    "Deslizamiento a la derecha configurable (mismas opciones que a la izquierda)",
    ""
    ),
    "2026-10-08|15:09|Reconcile: IDs seuls + skip si total inchange (1 appel au lieu de N pages)" to ChangelogTranslation(
    "Reconciliación: solo IDs + omisión si el total no cambia (1 llamada en vez de N páginas)",
    ""
    ),
    "2026-10-08|14:51|Images: plus de borne, tout le stock en une passe (recents d'abord)" to ChangelogTranslation(
    "Imágenes: sin límite, todo el fondo en una pasada (primero las recientes)",
    ""
    ),
    "2026-10-08|14:36|Images: 120 recentes par passe, plafond 10 Mo, marquage groupe" to ChangelogTranslation(
    "Imágenes: 120 recientes por pasada, límite de 10 MB, marcado por lotes",
    ""
    ),
    "2026-10-08|12:28|Sync: flux RSS locaux et comptes en parallele, miniatures x6, log duree" to ChangelogTranslation(
    "Sincronización: fuentes RSS locales y cuentas en paralelo, miniaturas x6, registro de duración",
    ""
    ),
    "2026-10-08|12:20|Titres de vues: icone du drawer a gauche (favicon seul en flux precis)" to ChangelogTranslation(
    "Títulos de vistas: icono del cajón a la izquierda (solo favicon en una fuente concreta)",
    ""
    ),
    "2026-10-08|12:14|Curseur position Stats/Reglages/Comptes + Favoris en tete du raccourci" to ChangelogTranslation(
    "Cursor de posición en Estadísticas/Ajustes/Cuentas + Favoritos al principio del atajo",
    ""
    ),
    "2026-10-08|12:06|Reglages: raccourci et glissement en listes deroulantes" to ChangelogTranslation(
    "Ajustes: atajo y deslizamiento en listas desplegables",
    ""
    ),
    "2026-10-08|12:01|Reglages: lignes de pastilles defilantes (Aucun accessible)" to ChangelogTranslation(
    "Ajustes: filas de chips desplazables («Ninguno» accesible)",
    ""
    ),
    "2026-10-08|11:57|Swipe article configurable: favoris (defaut), lu/non-lu, partager, Instapaper, aucun" to ChangelogTranslation(
    "Deslizamiento de artículo configurable: favorito (predeterminado), leído/no leído, compartir, Instapaper, ninguno",
    ""
    ),
    "2026-10-08|11:50|Comptes: 3 sections (agregateur + Vos comptes, RSS locaux, services tiers)" to ChangelogTranslation(
    "Cuentas: 3 secciones (agregador + Tus cuentas, RSS locales, servicios de terceros)",
    ""
    ),
    "2026-10-08|11:40|Comptes: Feedly/RSS d'abord, comptes tiers (Inoreader, Instapaper) ensuite" to ChangelogTranslation(
    "Cuentas: Feedly/RSS primero, cuentas de terceros (Inoreader, Instapaper) después",
    ""
    ),
    "2026-10-08|09:27|Instapaper: compte dans Comptes + envoi via raccourci (Simple API)" to ChangelogTranslation(
    "Instapaper: cuenta en Cuentas + envío mediante atajo (Simple API)",
    ""
    ),
    "2026-10-08|00:42|Listes: indicateur visuel de position verticale" to ChangelogTranslation(
    "Listas: indicador visual de posición vertical",
    ""
    ),
    "2026-10-08|00:23|Accueil: logo + boutons haut/bas; article: swipe precedent/suivant" to ChangelogTranslation(
    "Inicio: logo + botones arriba/abajo; artículo: deslizar anterior/siguiente",
    ""
    ),
    "2026-10-08|00:00|Tailles texte: 100% = ancien 125% (menu) et 110% (accueil)" to ChangelogTranslation(
    "Tamaños de texto: 100% = antiguo 125% (menú) y 110% (inicio)",
    ""
    ),
    "2026-10-07|23:43|Sync: indicateur compteur + Worker + repli sans animations; lu/non-lu sans flash; taille texte Accueil; message fin Synchronisation terminée" to ChangelogTranslation(
    "Sincronización: indicador con contador + Worker + repliegue sin animaciones; leído/no leído sin parpadeo; tamaño de texto Inicio; mensaje final «Sincronización completada»",
    ""
    ),
    "2026-10-07|22:45|Theme: fond jour defaut #D0D0CE" to ChangelogTranslation(
    "Tema: fondo claro por defecto #D0D0CE",
    ""
    ),
    "2026-10-07|22:42|Sessions auto: readability, filtre non-lus, entites HTML, divers UI" to ChangelogTranslation(
    "Sesiones automáticas: readability, filtro de no leídos, entidades HTML, varios de UI",
    ""
    ),
    "2026-10-07|22:37|Theme: fond jour defaut #FAFAFA, parseHexColor corrige (plantage picker)" to ChangelogTranslation(
    "Tema: fondo claro por defecto #FAFAFA, parseHexColor corregido (bloqueo del selector)",
    ""
    ),
    "2026-10-07|00:17|Readability Frandroid: conteneurs explicites + anti-bruit tolerant; masque source en flux mono-site; version en bas du drawer" to ChangelogTranslation(
    "Readability Frandroid: contenedores explícitos + eliminación de ruido tolerante; oculta la fuente en fuentes de un solo sitio; versión al pie del cajón",
    ""
    ),
    "2026-10-07|00:03|Filtre non-lus: l'oeil masque les lus collants; titre article -> navigateur externe; decode entites HTML des titres" to ChangelogTranslation(
    "Filtro de no leídos: el ojo oculta los leídos fijados; título del artículo -> navegador externo; decodifica entidades HTML de los títulos",
    ""
    ),
    "2026-10-06|23:31|Feedly: connexion via OAuth PKCE, echange du code intercepte" to ChangelogTranslation(
    "Feedly: conexión mediante OAuth PKCE, intercambio del código interceptado",
    ""
    ),
    "2026-10-06|21:58|Nettoyage: supprime le code mort (requetes, providers, VM, worker)" to ChangelogTranslation(
    "Limpieza: elimina el código muerto (consultas, providers, VM, worker)",
    ""
    ),
    "2026-10-06|02:27|Offline: miniatures d'articles en local (ThumbStore)" to ChangelogTranslation(
    "Sin conexión: miniaturas de artículos en local (ThumbStore)",
    "ThumbStore: un archivo por URL (SHA-1), decodificación con submuestreo al tamaño de revista (ancho de pantalla x 180dp), JPEG q85, transparencia aplanada sobre blanco, gc de huérfanos/.tmp; imageCached sobrevive a upsertArticles (REPLACE) mediante thumbFlagsOf, syncThumbs tras syncDown/readLater/backfill/eliminación de cuenta, semáforo 4, respeta Imágenes sin conexión y solo Wi-Fi; SyncWorker con prefetch de Coil sustituido por repo.syncThumbs; cacheSize incluye las miniaturas, clearCache/clearImages reinician el seguimiento; UI: miniaturas de revista/tarjeta/lista servidas desde el archivo local (thumbModel), tocar favicon/miniatura = leído/no leído en las 4 vistas (leadTap, si no abre el artículo), opción movida a lo alto de los ajustes con explicación; DAO: pendingThumbUrls/allThumbUrls/markThumbCached/resetThumbsCached, prune devuelve Int; 3 tests de ThumbStore"
    ),
    "2026-10-06|01:35|Backup: sortOrder dossiers/flux, file restauree non exportee, setByName sur" to ChangelogTranslation(
    "Copia de seguridad: sortOrder de carpetas/fuentes, cola restaurada no exportada, setByName activo",
    "exportación/importación de categories+subscriptions con sortOrder (repliegue 0), RESTORED_STARRED en NON_EXPORTED_PREFS, la importación filtra tipos desconocidos y solo cuenta las escrituras correctas, cola restaurada intacta si la copia no tiene favoritos, PrefEntry.LongPref para last_sync_at, setByName devuelve Boolean (cast seguro, Int/Long interoperables), 2 tests unitarios"
    ),
    "2026-10-06|01:24|UI compact: meta calee sur le titre, etoile de swipe superposee au bouton" to ChangelogTranslation(
    "UI compacta: meta alineada con el título, estrella del deslizamiento superpuesta al botón",
    "favicon 24dp en una caja pulsable de 28dp, sangría de la meta 36dp + final sobre el botón, SwipeToStar(starEnd, metaH), MetaLine alfa 0.7 e interlineado más ajustado, espacio de 8dp antes de cada encabezado de día, AGENTS.md: control por ADB/UIAutomator"
    ),
    "2026-10-06|00:44|UI: tap favicon/avatar pour marquer lu/non-lu (pref tap_favicon_read)" to ChangelogTranslation(
    "UI: tocar el favicon/avatar para marcar leído/no leído (pref tap_favicon_read)",
    "compacta: favicon pulsable alineado con el título, meta con sangría, título sin negrita; lista: imagen pulsable, maxLines 3; Favoritos: barra de alcance en dos chips; añadido AGENTS.md (notas para agentes)"
    ),
    "2026-10-05|23:24|Ajout pref tap_favicon_read (tap favicon = marquer lu), exposee dans PressVM" to ChangelogTranslation(
    "Añadida la preferencia tap_favicon_read (tocar el favicon = marcar como leído), expuesta en PressVM",
    ""
    ),
    "2026-10-05|01:09|Fix: favScopeArg retourne une portee vide pour le flux ordinaire (ne filtre plus sur starred)" to ChangelogTranslation(
    "Corrección: favScopeArg devuelve un alcance vacío para el flujo normal (ya no filtra por starred)",
    ""
    ),
    "2026-10-05|00:56|Initial commit" to ChangelogTranslation(
    "Initial commit",
    ""
    ),
)
