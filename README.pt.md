# PressIA - leitor RSS moderno para Android, sucessor do Press

Leitor RSS/Atom 100 % Jetpack Compose, primeiro sem ligação: Feedly, Inoreader,
FreshRSS, Miniflux, NewsBlur ou feeds locais, com pastas, lido/não lido, favoritos, artigo completo e
imagens guardados no dispositivo.

[Français](README.md) · [English](README.en.md) · [Español](README.es.md) · [Deutsch](README.de.md) · [Italiano](README.it.md) · **Português**

## O que a aplicação faz

- **Contas**: Feedly e Inoreader através da sua página oficial integrada (token de
  sessão ou cookie recolhido automaticamente), FreshRSS através do endereço do
  servidor com nome de utilizador e palavra-passe, Miniflux através do endereço do
  servidor com nome de utilizador e palavra-passe (ou uma chave de API), NewsBlur
  com nome de utilizador e palavra-passe, e feeds RSS/Atom introduzidos à mão, sem
  conta. Várias contas coexistem sem se confundirem.
- **Pastas**: fundidas (mesmo nome em todas as contas) ou separadas (uma pasta por
  conta). Criar, renomear ou eliminar uma pasta vai para a conta que a possui; a
  aplicação cria-a lá com o primeiro feed nela arrumado, e mostra a conta sob cada
  pasta ao mover. "Subir" e "Descer" reordenam o ecrã, pasta fundida incluída, e a
  ordem vai para o Feedly (o Inoreader não tem ordem de pastas).
- **Feeds**: um ícone "+" (Início, menu de uma pasta, Contas) adiciona um feed -
  local, ou na conta escolhida: a subscrição vai para a conta antes de ser escrita
  no dispositivo, e uma recusa não deixa nada. "Anular subscrição" também o retira
  da conta, apaga os seus artigos e imagens, e informa no banner inferior, passo a
  passo. O URL de um vídeo ou Short do YouTube adiciona o feed do seu canal, e o de
  um tweet o da sua conta X.
- **Leitura**: quatro vistas (lista, cartão, revista, compacta - o título compacto
  pode ocupar três linhas), quatro tamanhos de letra, tema claro/escuro/AMOLED e
  aparência automática conforme a luz ambiente. A barra de estado assume a cor do
  fundo ou fica preta (preta por defeito quando o telefone tem botões de navegação).
  Um artigo aberto fica guardado sem ligação (excerto do feed, imagens).
- **Seleção**: o texto de um artigo pode ser selecionado (toque longo) e o menu
  oferece "Pesquisar na aplicação" (biblioteca local, no feed do artigo), "Pesquisar
  na Internet" ou "Traduzir".
- **Artigo completo**: extração Readability própria (Jsoup) com duplo toque,
  guardada na base de dados e preservada entre sincronizações.
- **Vídeos**: YouTube reproduzido dentro do artigo (leitor integrado, ecrã inteiro
  da aplicação, título sob o leitor); um feed de canal do YouTube mostra o seu
  vídeo no topo do artigo e a descrição em parágrafos (ligações e hashtags
  clicáveis); um ficheiro de vídeo de um feed é reproduzido na página.
- **Ouvir um artigo**: o botão dos auscultadores lê em voz alta o título e o texto;
  reproduzir e pausar, artigo anterior e seguinte controlam-se a partir do painel
  de notificações e do ecrã de bloqueio (cartão multimédia do sistema), tocar na
  notificação reabre o artigo lido. Sem serviço em primeiro plano: a leitura para
  se o Android fechar a aplicação.
- **Regras**: uma pesquisa guardada aplica automaticamente as suas ações (marcar
  lido, favorito, realce) após cada sincronização; assinala os artigos novos com
  uma faixa na aplicação ou uma notificação do sistema que abre a sua pesquisa
  quando tocada (Android 13+ pede a permissão).
- **Pesquisa local** (título, autor ou texto), **duplicados** (título normalizado,
  agrupados, "todos exceto os mais recentes"), **estatísticas de leitura**
  (aberturas, tempo por feed, atividade por dia, passados a lido sem abrir - só
  conta o tempo com a aplicação em primeiro plano).
- **Sem ligação**: fila ascendente de leituras/estrelas enviada quando a rede
  volta, imagens e miniaturas descarregadas sob um limite, regulações "Apenas
  Wi-Fi", quota por feed e duração do histórico.
- **Sincronização em segundo plano** (opção, desligada por defeito): uma passagem a
  cada X horas (1 a 24), com a aplicação fechada - os mesmos artigos, imagens e
  "Ler mais tarde" que o botão, sem mostrar nada a não ser que "Avisar-me de
  artigos novos" esteja ligado: uma notificação do sistema anuncia então os artigos
  novos recebidos (o Android 13+ pede a permissão). O Android decide o momento
  exato; "Apenas Wi-Fi" torna-se uma restrição e a passagem espera então pela rede.
- **Cópia de segurança**: exportação/importação JSON por secção (regulações,
  estatísticas, contas, favoritos e lidos, tokens só se os pedires), importação
  limitada a 20 MB, OPML para os feeds locais (charset do ficheiro respeitado), e
  cópia automática silenciosa para a cópia de segurança Google do telefone. Os
  tokens das contas são cifrados no dispositivo pelo Keystore do Android: uma
  cópia de segurança restaurada noutro dispositivo não os consegue decifrar e as
  contas têm de ser reconectadas.
- **Widgets de ecrã**: widget grande com deslocamento dos últimos artigos não
  lidos (tudo, uma regra, um feed ou pasta, ou desde há 1/3/6/12/24 h) e pequeno
  contador de não lidos; aparência ajustável (opacidade, cores, tamanhos,
  arredondamento de 0 a 60 dp, títulos em 1 a 3 linhas), título livre,
  atualização através de uma verdadeira sincronização em segundo plano; as suas
  configurações viajam na secção Opções da cópia de segurança.

## Estrutura

- `data/local`: Room (`categories`, `subscriptions`, `articles`, `sync_queue`,
  `reading_events`, `extract_events`) + DataStore `Prefs`.
- `data/remote`: contrato `FeedProvider` e as suas implementações
  (`FeedlyProvider`, `InoreaderProvider` - o FreshRSS herda dele -,
  `MinifluxProvider`, `NewsBlurProvider`, `LocalProvider`), serviços Retrofit
  (`CloudApis.kt`), analisador RSS/Atom (`LocalRssFetcher.kt`), OAuth (`OAuth.kt`).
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

## Contas

**Feedly**: "Iniciar sessão com o Feedly" abre a página oficial numa WebView; o
token de sessão é recolhido e verificado, sem credenciais de aplicação a criar.

**Inoreader**: mesmo princípio (página do site, cookie `al`), ou sessão OAuth se
declarares a tua própria aplicação (`pressia://oauth/inoreader`). A API exige
também "autenticação aplicativa" (`AppId`/`AppKey`), fornecida por defeito com as
da extensão oficial e substituível em Contas.

**FreshRSS**: endereço do servidor (API Google Reader ativada), nome de utilizador
e palavra-passe. Um servidor HTTP simples introduz-se com `http://`.

**Miniflux**: endereço do servidor (API nativa ativa), nome de utilizador e
palavra-passe — na conta é criada uma chave de API e só essa é guardada —, ou uma
chave de API colada no campo da palavra-passe com o nome de utilizador vazio. Um
servidor HTTP simples introduz-se com `http://`.

**NewsBlur**: nome de utilizador e palavra-passe; só o cookie de sessão devolvido
pelo serviço é guardado.

**Limites destes dois serviços**: no Miniflux, um feed fica sempre numa pasta («Feeds
sem pasta» é recusado; eliminar uma pasta move primeiro os seus feeds para outra
pasta, e é recusado se for a última); no NewsBlur, as subpastas são mostradas no
primeiro nível e a eliminação de uma pasta que as contenha é recusada. Um mesmo feed
seguido por várias contas fica numa só linha.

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
