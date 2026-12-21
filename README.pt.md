# PressIA - leitor RSS moderno para Android, sucessor do Press

Leitor RSS/Atom sem ligação: Feedly, Inoreader,
FreshRSS, Miniflux, NewsBlur ou feeds locais, com pastas, lido/não lido, favoritos, artigo completo e
imagens guardados no dispositivo.

[Français](README.md) · [English](README.en.md) · [Español](README.es.md) · [Deutsch](README.de.md) · [Italiano](README.it.md) · **Português**

## O que a aplicação faz

- **Contas**: Feedly, Inoreader, FreshRSS, Miniflux, NewsBlur e feeds RSS/Atom locais; várias contas ao mesmo tempo.
- **Pastas e feeds**: criar, renomear, mover ou eliminar pastas e subscrições; um URL de vídeo do YouTube ou de tweet segue o seu canal ou conta.
- **Leitura**: quatro vistas, tamanhos de texto ajustáveis, temas claro, escuro, AMOLED ou automático; lido/não lido, favoritos e « Read later » seguem as contas; textos e imagens guardados sem ligação.
- **Artigo completo**: página completa extraída a pedido, guardada e preservada nas sincronizações.
- **Seleção e pesquisa**: selecionar texto para pesquisar na aplicação, na Internet ou traduzir; pesquisa local, duplicados e estatísticas de leitura.
- **Vídeos**: leitor YouTube integrado com ecrã inteiro, vídeo no início dos artigos de canais do YouTube e ficheiros de vídeo dos feeds.
- **Ouvir**: leitura em voz alta, controlos a partir do painel de notificações e do ecrã bloqueado.
- **Regras**: marcam automaticamente lido, favorito ou realçado a partir de uma pesquisa guardada e avisam de novos artigos.
- **Conforto das listas**: marcar lido ao deslizar, botão «descer» até ao último não lido, gestos e ações rápidas configuráveis.
- **Sincronização em segundo plano**: opcional, no intervalo escolhido, com notificação de novos artigos.
- **Cópia de segurança**: exportação/importação por secções, OPML para feeds locais e cópia automática na cópia de segurança da Google.
- **Widgets**: últimos artigos não lidos e contador de não lidos, com aspeto e título ajustáveis.

### Em detalhe

No dia a dia: as pastas podem ser fundidas entre contas ou separadas, e a sua ordem vai para o Feedly; adicionar ou remover um feed aplica-se também à conta escolhida, e o URL de um vídeo do YouTube ou de um tweet adiciona o feed do seu canal ou conta.

Um artigo aberto guarda o extrato e as imagens sem ligação; ao selecionar texto surgem «Pesquisar na aplicação», «Pesquisar na Internet» ou «Traduzir», e o duplo toque extrai o artigo completo, guardado e preservado nas ressincronizações.

Os vídeos do YouTube reproduzem-se no artigo com ecrã inteiro e título; a leitura em voz alta controla-se a partir do painel de notificações e do ecrã bloqueado (sem serviço em primeiro plano).

As regras marcam lido, favorito ou realçado e avisam de novos artigos com aviso ou notificação.

A pesquisa abrange título, autor ou texto, com duplicados e estatísticas de leitura (tempo contado apenas em primeiro plano).

Sem ligação, a fila de lidos e favoritos parte quando a rede regressa; a sincronização em segundo plano opcional (1 a 24 h, só Wi-Fi) pode notificar novos artigos.

A cópia de segurança exporta/importa por secções em JSON (máx. 20 MB, tokens opcionais), OPML para feeds locais, com cópia automática para a cópia de segurança da Google; os tokens das contas são cifrados pelo Keystore Android e têm de ser reconectados noutro dispositivo.

Os widgets mostram os últimos não lidos (todos, uma regra, um feed ou pasta, ou desde há 1/3/6/12/24 h) ou um contador de não lidos, com aspeto e título ajustáveis e atualização através de uma sincronização real em segundo plano.

## Estrutura

- `data/local`: Room (`categories`, `subscriptions`, `articles`, `sync_queue`,
  `reading_events`, `extract_events`) + DataStore `Prefs`.
- `data/remote`: contrato `FeedProvider` e as suas implementações
  (`FeedlyProvider`, `InoreaderProvider` - o FreshRSS herda dele -,
  `MinifluxProvider`, `NewsBlurProvider`, `LocalProvider`), serviços Retrofit
  (`CloudApis.kt`), analisador RSS/Atom (`LocalRssFetcher.kt`).
- `data`: `PressRepository` (sincronização descendente e ascendente, fila de envio,
  retenção, aplicação das regras), contas (`AccountService.kt`, `Accounts.kt`), "Ler
  mais tarde" (`ReadLaterService.kt`), pastas (`FolderService.kt`), pesquisa
  (`SearchService.kt`), estatísticas (`StatsService.kt`), cache e `VACUUM`
  (`DbMaintenance.kt`), favicons (`FaviconService.kt`), passagem de imagens
  (`ImagePass.kt`), regras puras de sincronização (`PressPlanning.kt`,
  `PressText.kt`) e regras da base de dados (`Database.kt`), cópia de segurança
  (`Backup.kt`, `AutoBackup.kt`, `Opml.kt`), leituras limitadas (`Bytes.kt`).
- `data/sync`: passagem periódica em segundo plano (`BackgroundSync.kt`,
  WorkManager).
- `data/readability`: extração do corpo do artigo (Jsoup).
- `di/Locator.kt`: instanciação partilhada do repositório.
- `widget`: os dois widgets de ecrã (`RemoteViews`, configuração Compose,
  atualização WorkManager), e `data/WidgetConfig.kt` para a sua configuração.
- `ui`: Compose Material3 em torno de `PressVM` (lista, artigo, subscrições,
  pesquisa, duplicados, favoritos, estatísticas, definições, contas, jornal).
- `AppLanguage.kt`: escolha manual da língua (sistema, francês, inglês, espanhol,
  alemão; o Android 13+ usa `LocaleManager`, as versões anteriores um espelho de
  preferências aplicado por `attachBaseContext`).

Sem vistas XML para os artigos: as quatro apresentações são ramos do mesmo
composable (`ArticleRow`); só os widgets de ecrã usam modelos XML
(`res/layout/widget_*.xml`).

## Língua

Definições → Língua oferece Sistema, Français, English, Español, Deutsch,
Italiano e Português. No Android 13+ a escolha também está nas definições de
aplicação do sistema; nas versões anteriores é guardada pela aplicação. As
cadeias da interface estão em `values/` (referência francesa), `values-en`,
`values-es`, `values-de`, `values-it` e `values-pt`; uma chave em falta é recusada
por `TranslationsTest`.

## Compilação

```powershell
./gradlew :app:assembleDebug          # debug APK
./gradlew :app:testDebugUnitTest      # unit tests (JVM)
./gradlew :app:connectedDebugAndroidTest   # instrumented tests (dedicated emulator)
```

Os testes instrumentados **apagam a base de dados e as preferências da
aplicação**: corre-os num emulador dedicado, nunca no que guarda as tuas contas
(ver `AGENTS.md`).

SDK mínimo 26, target/compile 37 (Android 17), AGP 9.5 / Gradle 9.9. Kotlin 2.2.10
fornecido pelo AGP, elevado a 2.4.20 pelos plugins Compose e serialização.
Compose 1.12.1 (BOM 2026.09.00), Material3 1.4, Room 2.8.5, DataStore 1.3, Coil
2.7 (SVG incluído), WorkManager 2.12, Retrofit 3.0 / OkHttp 5.5 /
kotlinx-serialization 1.13, Jsoup 1.24.

## Versão e jornal

O número de versão avança a cada alteração entregue. Tocar no número de versão
(fundo do painel lateral ou ecrã Acerca) abre o jornal de alterações, que lista
cada mudança com a data, a hora e os detalhes.

## Licença

Copyright © 2026 Jean-Cyril Poiraud.

A PressIA é distribuída sob a **GNU Affero General Public License v3.0, e nada
mais** - `AGPL-3.0-only`, não "ou qualquer versão posterior" (ver `LICENSE`):
utilização, modificação e redistribuição livres, desde que conserves os avisos de
copyright e tornes o código-fonte correspondente disponível - incluindo quando o
software é oferecido como serviço de rede.

**Utilização comercial sem as obrigações da AGPL** (integração num produto
fechado, serviço em linha sem publicar os fontes) exige uma **licença comercial**,
concedida a pedido: ver `LICENSING.md`.
