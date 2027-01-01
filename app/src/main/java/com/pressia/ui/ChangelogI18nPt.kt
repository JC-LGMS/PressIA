// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
package com.pressia.ui

/** Entrées du journal en pt, chargées à la première ouverture dans cette langue. */
internal val CHANGELOG_PT: Map<String, ChangelogTranslation> = mapOf(
    "2027-01-01|22:34|Correctifs d'audit : défilement, recherche, sauvegarde et dates" to ChangelogTranslation(
    "Correções de auditoria: deslizar, pesquisa, backup e datas",
    "Correções de auditoria: marcar como lido ao deslizar já não marca sem deslizar um artigo acabado de chegar ou reposto como não lido; o filtro de não lidos da pesquisa e dos widgets de regra volta a mostrar favoritos e Read later; o backup restaura os followers dos feeds partilhados; a cópia automática já não é reescrita só por lastRunAt das regras e as regras sem ações em massa já não listam toda a base de dados; um registo de contas temporariamente ilegível já não é substituído; eliminar o proprietário de um feed partilhado mantém a fila da conta que o assume; as ligações e imagens relativas de um feed local são resolvidas; uma entrada sem data recebe a data da sua primeira sincronização; o widget anterior ao Android 12 já não bloqueia duas vezes para configuração e artigos; quatro cadeias não utilizadas são removidas."
    ),
    "2026-12-19|09:12|Correctifs d'audit : flux partagés, file et lecture" to ChangelogTranslation(
    "Correções de auditoria: feeds partilhados, fila e leitura",
    "- Feeds partilhados: leituras, estrelas e «marcar tudo como lido» vão para cada conta que segue o feed (seguidores memorizados, conta de origem por artigo); apagar uma conta conserva as ações pendentes do gémeo.\n- Marcações em massa: pesquisa, duplicados e regras já não tocam favoritos nem «Read later»; «marcar tudo como lido» local continua uma única consulta; uma conta expirada já não é chamada.\n- Sincronização: a cópia automática acompanha a adição de um feed, «Read later» já não volta a descarregar um serviço sem alterações e criar uma pasta Feedly vazia cancela o movimento se o regresso falhar.\n- Interface: o leitor YouTube já não expõe a sua ponte a outros sites, o deslizar agrupa as atualizações, as imagens partilhadas têm um nome único e o diálogo Instapaper pede apenas uma sessão.\n- Testes: acompanhamento de feeds partilhados, migração 12→13, operações de pastas e passagem de imagens.\n- Verificações de auditoria: retirar uma estrela vai para cada conta do mesmo serviço que segue o feed, a reconciliação lê os feeds partilhados seguidos pela conta, uma desinscrição parcial limpa seguidores e fila da conta retirada, limpar a cache espera pelo fim de uma sincronização e a pasta de partilha guarda apenas uma imagem."
    ),
    "2026-12-19|01:35|Marquer lu au défilement des listes" to ChangelogTranslation(
    "Marcar lido ao deslizar nas listas",
    "Um novo ajuste « Marcar lido ao deslizar » (Listas de artigos, desligado por omissão) marca como lido cada artigo não lido que ultrapassa um limiar situado a cerca de um artigo do topo ao deslizar uma lista com o dedo, incluindo favoritos e « Read later »; a vista revista segue a mesma regra e nada é desenhado no ecrã. Os saltos pelos botões cima/baixo não marcam nada, e o estado chega às contas como uma leitura normal."
    ),
    "2026-12-19|00:31|Article : bouton Readability retiré, lien navigateur renforcé" to ChangelogTranslation(
    "Artigo: botão Readability removido, link para o navegador reforçado",
    "O botão Readability no fim do artigo é removido; o botão «Abrir no navegador» recebe uma borda mais marcada e texto seminegrito."
    ),
    "2026-12-18|23:25|Accueil : marge à gauche des flux sans dossier" to ChangelogTranslation(
    "Início: margem esquerda para os feeds sem pasta",
    "Na página Início, os feeds sem pasta recebem uma margem esquerda de 10 dp."
    ),
    "2026-12-18|23:18|Article : menu en haut à gauche et actions dans ⋮" to ChangelogTranslation(
    "Artigo: menu geral em cima à esquerda e ações em ⋮",
    "Num artigo aberto, o atalho ao menu geral passa para cima à esquerda; os ícones de ação configurados ficam em cima à direita e as restantes ações passam para um menu ⋮."
    ),
    "2026-12-18|23:12|Réglages réorganisés en sommaire et barres compactes" to ChangelogTranslation(
    "Definições reorganizadas em menu e barras compactas",
    "A página Definições passa a ser um menu de sete entradas (Geral, Aparência, Listas de artigos, Num artigo, Leitura em voz alta, Offline e sincronização, Armazenamento e favicons), cada uma com o valor atual resumido e a sua própria subpágina; todas as barras adotam a barra compacta dos widgets."
    ),
    "2026-12-18|12:11|Corrections d'audit : sessions web, sauvegarde et restauration" to ChangelogTranslation(
    "Correções de auditoria: sessões web, cópia de segurança e restauro",
    "Correções dos primeiros 13 pontos da auditoria (a divisão de PressRepository, ponto 14, continua em análise).\n\n" +
        "- Sessões web: o perfil WebView (cookies e localStorage de Feedly/Inoreader) está excluído da cópia do Google; desligar uma conta apaga os cookies do serviço (domínios incluídos) e o armazenamento das páginas de início de sessão.\n" +
        "- Contas: eliminar e OAuth já não falham se o Keystore falhar; o registo restante é cifrado antes de qualquer escrita e a desconexão mostra um erro em vez de um falso sucesso.\n" +
        "- Cópia: as definições numéricas são validadas na importação (`max_items` a 0 já não limpa a biblioteca), a exportação com tokens é recusada se um segredo cifrado for ilegível e os lidos locais são restaurados numa única transação.\n" +
        "- Cópia automática: o restauro é serializado com a escrita (`ON_PAUSE`, os workers de fundo e os widgets restauram antes de sincronizar).\n" +
        "- Vídeo: os cartazes de `<video>` são resolvidos e limitados a http(s), e descodificados com subamostragem (sem bitmap de tamanho completo em memória).\n" +
        "- Widgets: o botão de atualização passa por um recetor não exportado e os erros de renderização são isolados; o progresso do aprovisionamento já não recua.\n" +
        "- Rede e OAuth: o cookie de sessão já não é enviado num redirecionamento para outro servidor, o cookie de domínio do Inoreader é realmente apagado e um estado OAuth consumido não pode ser repetido."
    ),
    "2026-12-18|00:30|Vidéo : lecture écran éteint, notification média complète et déverrouillage" to ChangelogTranslation(
    "Vídeo: reprodução com o ecrã desligado, notificação multimédia completa e desbloqueio",
    "Reprodução de vídeo com o ecrã desligado: um serviço em primeiro plano `mediaPlayback` segue a reprodução real dos vídeos do YouTube e das etiquetas `<video>` e mantém a rede disponível quando a atividade para (sem ele o Android corta DNS e transferência, e o vídeo parava no fim do buffer), enquanto um bloqueio parcial mantém o processador acordado. A sua notificação é um cartão multimédia `MediaStyle` com `MediaSessionCompat` — visível mesmo sem `POST_NOTIFICATIONS` — que mostra o título do vídeo, o canal, o cartaz e um botão de pausa funcional (o título e o cartaz do artigo para uma `<video>` local). Ao acordar e desbloquear, a WebView mantém-se visível enquanto o leitor está composto: o YouTube deixa de pausar; sair da aplicação com o ecrã ligado continua a pausá-lo, e o logótipo do YouTube abre a página de visualização fora da WebView."
    ),
    "2026-12-17|23:33|Bouton descendre : l'arrêt compte les favoris et Read later" to ChangelogTranslation(
    "Botão de descer: a paragem conta favoritos e Read later",
    "A seta de descer das listas parava no último não lido ignorando os artigos com estrela ou guardados em \u201CRead later\u201D: por isso parava antes deles. Continuam não lidos depois de uma marcação em massa, por isso contam agora como os outros e a paragem vai até ao último não lido real da lista."
    ),
    "2026-12-17|23:17|Lecture vidéo écran éteint et corrections d'audit" to ChangelogTranslation(
    "Vídeo com ecrã desligado e correções de auditoria",
    "Vídeo com ecrã desligado: o som continua com o ecrã desligado (bloqueio parcial libertado ao pausar ou ao terminar), o leitor pausa ao sair da aplicação com o ecrã ligado e o logótipo do YouTube abre a página de reprodução fora da WebView; correções dos outros 15 pontos da auditoria.\n\n" +
        "- Reconciliação do Feedly: um perfil inacessível torna a enumeração impossível e já não guarda um marcador nem uma data de verificação completa.\n" +
        "- Read later: conteúdo vazio que contradiz identificadores não vazios já não esvazia a lista, e eliminar uma conta esquece a sua impressão digital e as suas caches de reconciliação.\n" +
        "- Estatísticas: uma só linha por abertura (atualização e inserção numa transação, gravação única após ON_STOP).\n" +
        "- 'Marcar tudo como lido': uma pasta mista local + nuvem marca os feeds locais diretamente e mantém uma linha em massa por feed na nuvem.\n" +
        "- Pastas unidas: um novo nome recusado restaura o nome antigo nas contas já renomeadas.\n" +
        "- Apresentação: datas, etiquetas e ordenação seguem a língua da aplicação; 'Início' e 'favorito' estão traduzidos; os avisos das regras acumulam-se em vez de se substituírem; uma passagem de favicons recusada já não é memorizada durante um mês.\n" +
        "- Robustez: uma falha do Keystore recusa escrever tokens em claro, os inícios de sessão Miniflux e NewsBlur leem com limite, a configuração dos widgets verifica o seu fornecedor, o lint de release está novamente ativo (com formatos de cadeias corrigidos) e 231 importações não utilizadas são removidas."
    ),
    "2026-12-17|14:14|Flèche « descendre » : descente rapide et arrivée complète" to ChangelogTranslation(
    "Seta «para baixo»: descida rápida e chegada completa",
    "Numa lista com várias centenas de artigos, a seta para baixo esperava três segundos e carregava páginas desnecessárias antes de começar: a verificação de um não lido mais antigo contava o próprio artigo mais antigo já carregado como «mais antigo». Agora só pede uma página quando falta realmente uma, e a descida animada tem duração limitada como a subida em vez de usar `animateScrollToItem` em listas longas."
    ),
    "2026-12-17|09:14|Corrections d'audit : comptes, file montante, sauvegarde et affichage" to ChangelogTranslation(
    "Correções de auditoria: contas, fila de saída, cópia de segurança e apresentação",
    "Correções dos 14 pontos da auditoria.\n\n" +
        "- Feeds e pastas de uma base antiga (proprietário escrito como «feedly») são associados à conta migrada, para que a propriedade de um feed partilhado e a eliminação de uma conta os voltem a encontrar.\n" +
        "- Cópia de segurança: um ficheiro exportado sem tokens já não substitui as contas do dispositivo.\n" +
        "- SQLite: os identificadores são divididos em lotes de 500 nos pacotes de imagens e nas movimentações de feeds; eliminar uma conta só a retira do registo depois de a base ser limpa.\n" +
        "- Fila de saída: o anular distingue duas ações no mesmo milissegundo pela ordem da fila, «marcar tudo como lido» não envia nada quando nenhum artigo é marcado e a recuperação já não relê a fila em cada página.\n" +
        "- Contas: os 429 são seguidos por conta (duas contas Inoreader já não se sobrepõem), a janela dos identificadores Inoreader permite escolher a conta e as alternâncias rápidas de leitura/estrela são serializadas.\n" +
        "- Interface: «Ontem» tem em conta a mudança de hora, os formatos de data são guardados em cache, os padrões de estilo de texto são pré-compilados e a introdução de um servidor Miniflux/FreshRSS partilha uma única normalização de endereço."
    ),
    "2026-12-17|02:20|Ajout d'un flux depuis une vidéo ou un Short YouTube ou un tweet" to ChangelogTranslation(
    "Adicionar um feed a partir de um vídeo ou Short do YouTube ou de um tweet",
    "Colar o URL de um vídeo ou Short do YouTube no campo de adicionar feed adiciona o feed RSS do canal que o publicou; colar o URL de um tweet adiciona a linha temporal da sua conta X, normalizada em `x.com/<conta>`. Quando o URL do tweet não traz o nome (`x.com/i/status/…`), o relé fxtwitter encontra o seu autor. A resolução aplica-se independentemente da conta PressIA escolhida (Local ou agregador): um agregador recebe o endereço do feed resolvido, e a escolha da conta continua a ser proposta quando estão configuradas várias contas."
    ),
    "2026-12-17|01:39|Miniflux et NewsBlur : deux agrégateurs cloud de plus" to ChangelogTranslation(
    "Miniflux e NewsBlur: mais dois agregadores na nuvem",
    "Dois novos serviços ligam-se em Contas, com pastas, subscrições, lido/não lido, favoritos e marcação em massa anulável.\n\n" +
        "- Miniflux: servidor auto-alojado (API REST nativa), ligação com nome de utilizador e palavra-passe (é criada uma chave de API com descrição única e só essa é guardada) ou com uma chave de API; pastas criadas, renomeadas e eliminadas na conta (os feeds são movidos antes para outra pasta, pois eliminar uma pasta também elimina os seus feeds; recusado se for a última), feeds adicionados ou retirados na conta; uma mudança para «Feeds sem pasta» é recusada (o Miniflux arquiva sempre numa pasta).\n" +
        "- NewsBlur: ligação com nome de utilizador e palavra-passe (só o cookie de sessão é guardado), pastas, feeds, marcação lido/não lido e favoritos («Saved stories») sincronizados; as pastas aninhadas são mostradas no primeiro nível e a sua eliminação é recusada.\n" +
        "- Ambos os serviços alimentam o seu próprio conjunto de favoritos («Favoritos - Miniflux», «Favoritos - NewsBlur»), partilham a identidade do feed por URL com as outras contas (um mesmo feed seguido por várias contas fica numa só linha) e passam pelas mesmas regras e pela mesma sincronização."
    ),
    "2026-12-17|00:01|Audit de contrôle : flux partagés, ajout de flux, journal et migration Room" to ChangelogTranslation(
    "Auditoria de controlo: feeds partilhados, adição de feeds, diário e migração Room",
    "Correções dos pontos restantes da auditoria.\n\nUm feed partilhado entre duas contas mantém agora a pasta do seu primeiro proprietário mesmo quando este não o arquivou em lado nenhum (a pasta já não salta a cada sincronização). Adicionar um feed aplica de imediato as regras ativas e atualiza os widgets. Uma recusa definitiva na fila é registada com o rótulo completo da conta, que o estado do feed encontra. Os widgets esperam pelo fim da sua atualização antes de devolver o controlo (sem perda se o processo morrer logo após uma leitura). As estatísticas por pasta distinguem as pastas homónimas por serviço, e um teste instrumentado verifica toda a cadeia de migrações Room v1 → v12."
    ),
    "2026-12-16|23:28|Corrections d'audit : comptes, règles, widgets et statistiques" to ChangelogTranslation(
    "Correções de auditoria: contas, regras, widgets e estatísticas",
    "Várias correções de fiabilidade e apresentação.\n\nOs IDs de aplicação Inoreader introduzidos para OAuth só são guardados após uma troca bem-sucedida: uma introdução errada já não quebra todas as contas Inoreader. O registo de contas já não mantém o seu bloqueio durante as chamadas de rede ao adicionar uma conta, e a recuperação inicial de uma conta preserva o proprietário de um feed partilhado. A aplicação das regras está serializada (destaques e notificações já não se sobrepõem) e uma notificação de regra abre a pesquisa certa no arranque a frio. Os artigos dos feeds locais já não enchem a fila de saída. Os widgets atualizam-se após eliminar uma conta ou um feed e após a primeira sincronização, e as suas atualizações são agrupadas durante a leitura rápida. As estatísticas por feed já não juntam dois feeds com o mesmo nome nem dividem por zero. As notificações de regra atualizam a sua intenção, dois rótulos de acessibilidade estão traduzidos e o esquema Room é exportado."
    ),
    "2026-12-16|01:20|Lecture vocale : la notification média réutilise l'activité ouverte" to ChangelogTranslation(
    "Leitura de voz: a notificação multimédia reutiliza a atividade aberta",
    "Abrir o artigo a partir da notificação multimédia durante a leitura criava uma segunda atividade com a sua própria sessão de leitura inativa: a barra de leitura parecia fechada e o seu botão não controlava a leitura em curso. `MainActivity` passa a `singleTop` no manifesto e a intenção da notificação usa um código de pedido distinto: a atividade já aberta recebe o toque e reencontra a sessão em curso."
    ),
    "2026-12-16|01:13|Lecture vocale : la notification rouvre l'article sans couper la lecture, boutons réparés" to ChangelogTranslation(
    "Leitura de voz: a notificação reabre o artigo sem cortar a leitura, botões reparados",
    "Tocar na notificação multimédia empilhava uma segunda atividade (barra de leitura fechada, sessão nova inativa) e uma segunda página de artigo cujo fecho cortava a leitura: a intenção reutiliza a atividade já aberta e a navegação não muda quando o artigo em leitura já está mostrado. Os botões anterior / reproduzir-pausar / seguinte da notificação passam por um recetor próprio da PressIA (o `MediaButtonReceiver` do AndroidX exige um serviço multimédia ausente): reproduzir, pausar e mudar de artigo voltam a responder."
    ),
    "2026-12-16|01:06|Lecture vocale : la carte média du volet n'est plus bloquée par la permission de notifications" to ChangelogTranslation(
    "Leitura de voz: o cartão multimédia do painel já não é bloqueado pela permissão de notificações",
    "A leitura áudio de um artigo não mostrava os seus controlos nem no painel de notificações nem na barra de estado quando a aplicação não tinha a permissão de notificações (Android 13+): a PressIA só a pede para as notificações de regras, e uma proteção da aplicação bloqueava a notificação multimédia que o sistema, no entanto, isenta. Agora é publicada sem essa condição; o sistema só a mostra se o utilizador não tiver desligado as notificações da aplicação."
    ),
    "2026-12-16|00:48|Articles YouTube : vidéo en tête et description mise en forme" to ChangelogTranslation(
    "Artigos do YouTube: vídeo no topo e descrição formatada",
    "Um feed de canal do YouTube só traz a descrição: o vídeo não está no HTML e o artigo abria sem ele. Agora é retirado da ligação da entrada e mostrado no topo do artigo, sem duplicar quando o feed já integra o seu vídeo. A descrição, entregue em texto simples, mantém os parágrafos e as quebras de linha, as linhas de separação (____), os endereços web e as hashtags clicáveis (a página da hashtag no YouTube), e as linhas de título isoladas tornam-se subtítulos; o texto dos artigos também tem um pouco mais de espaço entre parágrafos."
    ),
    "2026-12-15|23:56|Widgets d'écran : articles non lus, compteur et actualisation" to ChangelogTranslation(
    "Widgets de ecrã: artigos não lidos, contador e atualização",
    "Dois widgets de ecrã principal da PressIA e a respetiva atualização.\n\n" +
        "- Widget grande: os artigos não lidos mais recentes de tudo, de uma regra, de um feed ou de uma pasta, ou das últimas X horas (1, 3, 6, 12 ou 24 h), numa lista com deslocamento; aparência ajustável (opacidade, cor de fundo, cor do texto, tamanhos dos títulos e das fontes, arredondamento de 0 a 60 dp, títulos em 1, 2 ou 3 linhas, título visível ou oculto, 1 a 100 artigos); título livre.\n" +
        "- Widget pequeno contador: o número de não lidos de tudo ou de um feed / pasta, com título livre visível ou oculto, fonte e tamanho de fonte ajustáveis e a mesma aparência.\n" +
        "- Atualização: o botão lança uma verdadeira sincronização em segundo plano (WorkManager) e roda até ao fim; um artigo lido desaparece do widget e os widgets atualizam-se após qualquer leitura, marcação ou sincronização.\n" +
        "- Configuração: uma pré-visualização ao vivo e controlos compactos; as configurações dos widgets viajam na secção Opções da cópia de segurança."
    ),
    "2026-12-15|02:28|Audit : sauvegarde chiffrée, pagination du balayage et corrections" to ChangelogTranslation(
    "Auditoria: cópia cifrada, paginação do deslizar e correções",
    "Correções da auditoria completa do repositório.\n\n" +
        "- Cópia de segurança: o registo de contas e o token histórico são decifrados na exportação quando os tokens são incluídos, e novamente cifrados na importação; restaurar um ficheiro com tokens funciona e já não apaga as contas locais.\n" +
        "- Feedly: o armazenamento web da página de início de sessão é limpo ao abrir; um token antigo já não reconecta a conta anterior.\n" +
        "- Sessão expirada: atualizar o registo de alertas usa o seu próprio bloqueio; um início de sessão concorrente já não perde o alerta de outra conta.\n" +
        "- Artigos: apenas URLs http/https abrem fora da aplicação (ligações do corpo e botão «Abrir no navegador»).\n" +
        "- Reconciliação: um «marcar tudo como lido» pendente já não é reaberto pelo delta de leitura.\n" +
        "- Deslizar artigos: a lista de vizinhos é carregada por páginas (limitada a 4 000 IDs) em vez de recarregar tudo em cada extremidade.\n" +
        "- O recurso Feedly por conteúdos é limitado (páginas e estagnação); as respostas FreshRSS, Instapaper e oEmbed são lidas com limite; a impressão digital da cópia automática segue o limite de leituras; Favoritos recomeça na primeira página ao mudar o âmbito; a chave do Keystore fica em memória; os dois notificadores partilham código e foram removidos imports mortos.\n" +
        "- Importação: um token não textual no ficheiro é ignorado em vez de fazer falhar a restauração.\n" +
        "- Feedly: criar uma pasta vazia devolve o feed à sua pasta original sem o deixar também na nova.\n" +
        "- A palavra-passe do Instapaper e as chaves secretas da aplicação são cifradas em repouso pelo Keystore, decifradas na exportação com tokens e novamente cifradas na importação.\n" +
        "- Leitura em voz alta: um erro do motor fecha a notificação e liberta a sessão de multimédia.\n" +
        "- Diário: o estado de um feed já não mostra o erro de outra conta.\n" +
        "- Miniaturas perdidas: uma nova transferência falhada é repetida na sincronização seguinte da sessão.\n" +
        "- Abertura externa: um link não web deixa de ser marcado como lido sem abrir nada; Favoritos repõe a paginação antes do pedido e foram removidos imports mortos do ecrã Estatísticas."
    ),
    "2026-12-15|01:33|Notification des nouveaux articles reçus en arrière-plan" to ChangelogTranslation(
    "Notificação de artigos novos recebidos em segundo plano",
    "A sincronização em segundo plano, até agora silenciosa, pode agora anunciar o que recebeu.\n" +
        "\n" +
        "- Nova definição em Definições, ao lado de «Sincronização em segundo plano»: «Avisar-me de artigos novos». Uma passagem em segundo plano que recebe pelo menos um artigo novo publica uma notificação do sistema («Artigos novos», com o número); tocar nela abre o PressIA.\n" +
        "- Desligada por defeito; o Android 13+ pede a permissão ao ativá-la. A notificação não é publicada se as notificações da aplicação estiverem desligadas no sistema.\n" +
        "- A definição acompanha a cópia de segurança e o restauro (`background_sync_notify`), e não altera as passagens manuais nem as da aplicação aberta."
    ),
    "2026-12-15|00:59|Règles par notification, jetons chiffrés, lecture pilotée depuis le volet" to ChangelogTranslation(
    "Notificações de regras, tokens cifrados, leitura a partir do painel",
    "Três adições desde a 1.58.\n" +
        "\n" +
        "- As regras têm duas definições distintas: o aviso na aplicação e uma notificação do sistema (mesmo com a aplicação fechada) que, tocada, abre a pesquisa da regra. O Android 13+ pede a permissão ao ativá-la.\n" +
        "- Os tokens das contas são cifrados em repouso pelo Keystore do Android: um ficheiro de preferências copiado já não contém nenhum token legível. Uma cópia de segurança restaurada noutro dispositivo não os consegue decifrar — as contas têm de ser reconectadas.\n" +
        "- A leitura do artigo controla-se a partir do painel de notificações e do ecrã de bloqueio (reproduzir / pausar, artigo anterior / seguinte), com o título do artigo; tocar na notificação reabre o artigo lido. Continua no ecrã de bloqueio e em segundo plano, mas sem serviço em primeiro plano: para se o Android fechar a aplicação."
    ),
    "2026-12-14|01:39|Images : un article lu ne déclenche plus de téléchargement" to ChangelogTranslation(
    "Imagens: um artigo lido já não desencadeia transferências",
    "As imagens de um artigo já lido deixaram de ser mostradas em qualquer sítio, mas a sincronização continuava a transferi-las em segundo plano: a passagem repetia sem fim endereços de que ninguém precisava, e os artigos lidos ocupavam a fila à frente dos não lidos.\n" +
        "\n" +
        "- A passagem de imagens só pega artigos não lidos (`imageCached = 0 AND unread = 1`, páginas seguintes incluídas); o levantamento das miniaturas desaparecidas do disco segue a mesma regra.\n" +
        "- As imagens de um artigo lido chegam ao abri-lo, como antes (ficheiro local se existir, rede caso contrário).\n" +
        "- Um artigo reposto como não lido volta à fila; o seu indicador `imageCached` pode ficar a 0 enquanto está lido, sem bloquear nada.\n" +
        "- Sem migração: o filtro junta-se às consultas, o índice sobre `imageCached` mantém-se igual."
    ),
    "2026-12-14|01:20|Sélection de texte : les actions passent par le menu du système" to ChangelogTranslation(
    "Seleção de texto: as ações passam para o menu do sistema",
    "O Compose 1.12 desenha o próprio menu de seleção: a aplicação passa a desenhar o seu, que mantém as entradas do sistema e acrescenta as suas.\n" +
        "\n" +
        "- O menu mantém os comandos de texto do sistema e as ações de outras aplicações (o «Traduzir» do Google Tradutor, por exemplo) e acrescenta as três ações de leitura: Pesquisar na aplicação, Pesquisar na Internet, Traduzir.\n" +
        "- Essas ações só chegam se o manifesto as declarar (`<queries>`): desde o Android 11 o sistema esconde as outras aplicações e o menu não mostrava nenhuma.\n" +
        "- O texto selecionado é lido diretamente, sem passar pela área de transferência.\n" +
        "- A tradução mantém a estrutura do texto: título, subtítulos, pontos e citações vão cada um na sua própria linha, marcados como tal.\n" +
        "- A barra caseira e o sinalizador experimental do Compose que a mantinha desaparecem."
    ),
    "2026-12-12|23:53|Sélection d'article : le menu reste après « Tout sélectionner »" to ChangelogTranslation(
    "Seleção de artigo: o menu mantém-se depois de «Selecionar tudo»",
    "O menu de seleção de um artigo (pressão longa) fechava-se assim que tocavas em «Selecionar tudo»: tinhas de voltar a premir o texto para copiar, pesquisar ou traduzir. Agora mantém-se aberto, colocado sobre a seleção completa, para escolheres logo uma ação."
    ),
    "2026-12-12|23:25|Interface multilingue : six langues" to ChangelogTranslation(
    "Interface multilíngue: seis línguas",
    "Tradução completa da interface, com recursos Android.\n" +
        "\n" +
        "- Línguas adicionadas: inglês, espanhol, alemão, italiano e português; o francês continua a ser a língua original. Toda a interface passa por recursos, mensagens de sincronização e erros incluídos.\n" +
        "- Configurações → « Idioma »: sistema ou uma das seis línguas. O Android 13+ passa pelo `LocaleManager` (a escolha também aparece nas definições do sistema); as versões anteriores por um espelho de preferências, mantido atualizado durante a sessão.\n" +
        "- Datas, horas, tamanhos, durações e vozes de leitura seguem o idioma escolhido; o diário de alterações e os seis README também estão traduzidos."
    ),
    "2026-12-11|01:41|Audit : comptes et « Read later » extraits, quinze corrections" to ChangelogTranslation(
    "Auditoria: contas e « Read later » extraídos, quinze correções",
    "Auditoria completa do repositório, depois correções.\n" +
        "\n" +
        "Divisão:\n" +
        "- `AccountService`: registo das contas, tokens, renovação Inoreader e sessões expiradas; as suas três fechaduras vivem agora ali.\n" +
        "- `ReadLaterService`: tabela « Read later » das contas, a sua impressão digital e a sua fechadura.\n" +
        "- `PressRepository` já não toca diretamente nas contas, nas sessões expiradas nem nas impressões digitais « Read later »; a importação de cópia de segurança e a cópia automática passam pelos serviços.\n" +
        "\n" +
        "Correções:\n" +
        "- Passagem de imagens lida por páginas (cursor `published, id`): a biblioteca e todos os seus URLs deixam de ficar em memória.\n" +
        "- « Marcar tudo como lido » decide os favoritos sob a fechadura dos artigos; o cancelamento passa pela marca `readAt`, sem guardar a lista, e as atualizações deixam de tocar nos artigos já lidos.\n" +
        "- Mudança de nome de uma pasta fundida: para no primeiro recusar da conta.\n" +
        "- Eliminação de uma conta offline: fim das chamadas de rede em série sob a fechadura de sincronização.\n" +
        "- Importação OPML agrupada: fim das varreduras da tabela inteira por feed.\n" +
        "- Impressão digital da cópia automática calculada antes da exportação.\n" +
        "- Fim de sincronização comum à sincronização normal e à primeira ligação.\n" +
        "- Contador de novidades sem duplicados, formatadores de data reutilizados por thread, código morto removido.\n" +
        "- Testes instrumentados: ciclo de vida de uma conta (feed partilhado, eliminação, recurso « Read later ») e cancelamento de uma marcação em massa."
    ),
    "2026-12-11|00:11|Journal : encodage de l'entrée 1.50 corrigé" to ChangelogTranslation(
    "Diário: codificação da entrada 1.50 corrigida",
    "Os acentos da entrada 1.50 do diário (importação de cópia de segurança, imagens, olho, regras, barra de deslocamento) eram substituídos pelo caráter de substituição U+FFFD desde a sua adição: « fusionn? » em vez de « fusionné ». O texto foi reescrito com os seus acentos e « œil » foi reposto."
    ),
    "2026-12-11|00:00|Découpage interne : la passe images sort du dépôt" to ChangelogTranslation(
    "Divisão interna: a passagem de imagens sai do repositório",
    "Continuação da divisão da 1.51. `PressRepository` passa de cerca de 4 020 para 3 780 linhas; a fechadura das imagens muda de dono.\n" +
        "\n" +
        "- `ImagePass` é dono da passagem de imagens e da sua fechadura: miniaturas declaradas, imagens do corpo, pré-carregamento Coil, deteção dos ficheiros de miniatura em falta, falhas e relatório. O repositório mantém `syncImagesSafely` em delegação e as propriedades `imageFailures` / `imagesInterrupted` lidas pelo ecrã.\n" +
        "- A marca « imagens deste artigo presentes » toca na mesma linha que `storeArticles`: fica sob a fechadura dos artigos, fornecida por um callback (`markCached`). O componente nunca recebe `articlesMutex`.\n" +
        "- O diário de sincronização e a permissão de rede (« Imagens offline », « Apenas Wi-Fi ») são injetados; « Limpar a cache » repõe a deteção a zero com `resetAudit()`.\n" +
        "- Verificado: 234 testes unitários, 41 testes instrumentados (incluindo os dois testes de concorrência), APK debug e release."
    ),
    "2026-12-10|21:39|Recherche : l'œil « non-lus » est mémorisé" to ChangelogTranslation(
    "Pesquisa: o olho « não lidos » é memorizado",
    "O filtro do ecrã Pesquisa perdia-se a cada fecho (voltava a « todos os resultados »). Passa a viver na preferência `search_unread_only`, como o olho das listas: sobrevive ao reinício e acompanha uma cópia de segurança."
    ),
    "2026-12-10|09:33|Découpage interne : dossiers, recherche, stats, cache et favicons sortis du dépôt" to ChangelogTranslation(
    "Divisão interna: pastas, pesquisa, estatísticas, cache e favicons saídos do repositório",
    "Refactorização sem mudança de comportamento: `PressRepository` passa de cerca de 5 600 para 4 190 linhas, e as fechaduras ficam nele.\n" +
        "\n" +
        "- Regras puras de sincronização saídas para `PressPlanning.kt` (janelas de histórico, fila ascendente, pastas, quotas) e `PressText.kt` (formatos, estatísticas, FTS); `buildDatabase` em `Database.kt`. Nenhuma fechadura deslocada.\n" +
        "- `FolderService`: pastas (criação na conta, mudança de nome, eliminação, deslocação, ordem) e leitura das subscrições. Recebe o registo das contas e a fábrica de fornecedores, não as suas fechaduras.\n" +
        "- `SearchService` (índice FTS4 e SQL em bruto), `StatsService` (estatísticas e reposição), `DbMaintenance` (medição da cache, `VACUUM`) e `FaviconService` (passagem mensal, pré-carregamento): nenhuma toma da fechadura de sincronização.\n" +
        "- Os métodos públicos do repositório mantêm-se como delegações de uma linha: a interface e os testes instrumentados não mudam. `applyRules`, os artigos (`articlesMutex`), a sincronização e o registo das contas ficam no repositório.\n" +
        "- Verificado: 234 testes unitários, 39 testes instrumentados no emulador dedicado, APK debug e release.\n" +
        "\n" +
        "Não retido: dividir a fila ascendente e a passagem de imagens, que têm as fechaduras `pushMutex` e `imagesMutex`; será um passo separado, com um teste de concorrência."
    ),
    "2026-12-10|00:36|Import de sauvegarde : comptes fusionnés, flux sans propriétaire écartés" to ChangelogTranslation(
    "Importação de cópia de segurança: contas fundidas, feeds sem dono descartados",
    "Correções da auditoria do repositório.\n" +
        "\n" +
        "- Importação de uma cópia de segurança com tokens: o registo das contas é **fundido** com o do dispositivo em vez de ser substituído. Uma conta ligada depois da cópia de segurança deixa de ser apagada (os seus feeds ficavam sem dono: nunca mais sincronizados e impossíveis de « desligar »). Um feed de conta só é importado se a sua conta existir no dispositivo; o seu identificador de conta segue o do dispositivo quando o token mudou (mesmo utilizador). Testes adicionados.\n" +
        "- Passagem de imagens: o levantamento das miniaturas cujo ficheiro desapareceu do disco já não acontece a cada sincronização (dois `exists()` por URL em toda a biblioteca) mas uma vez por arranque, ou após um esvaziamento da cache.\n" +
        "- Olho « apenas não lidos »: a preferência é escrita numa única atualização DataStore; duas alternâncias seguidas em dois feeds deixam de perder a escolha de um deles.\n" +
        "- Regras: o apagamento dos realces fica sob a fechadura dos artigos, tal como a sua aplicação (gravar uma regra durante uma sincronização podia repor uma marca apagada). A passagem é coberta por um teste numa base de dados real.\n" +
        "- Barra de deslocamento: uma só implementação (artigo, listas, diário); a do diário, que ficara no cálculo antigo em número de elementos, passa a contar os pixels como as outras.\n" +
        "- Leitura em voz alta: cinco acessores nunca chamados removidos. Abertura de um artigo: um só pedido para o nome do feed (dois antes). « Limpar a cache » deixa de esvaziar duas vezes a cache de imagens."
    ),
    "2026-12-09|23:48|Read later : plus de marques perdues, « Tout marquer lu » plus annulé, flux locaux allégés" to ChangelogTranslation(
    "Read later: fim das marcas perdidas, « Marcar tudo como lido » já não anulado, feeds locais aliviados",
    "Verificação dos pontos da auditoria, depois correção dos que se confirmaram.\n" +
        "\n" +
        "- « Read later »: a impressão digital da tabela é limpa **antes** do apagamento das marcas locais. Uma interrupção do processo entre as duas deixava os artigos desmarcados e a impressão digital inalterada, logo nunca reimportados — a lista ficava vazia até à mais pequena mudança no servidor.\n" +
        "- Reconciliação: um « marcar tudo como lido » ainda em fila deixa de provocar a reabertura dos artigos que abrange. O servidor ainda não o viu e anuncia-os como não lidos: reabri-los anulava o gesto do utilizador quando o envio falhava (429, corte, 5xx). Teste alargado.\n" +
        "- Feeds locais: o documento XML já não é analisado duas vezes (artigos e depois título), e as expressões regulares (imagem da entrada, extensão da imagem, charset, primeira imagem de uma entrada de conta) são compiladas uma vez em vez de uma por artigo.\n" +
        "- Feeds locais: duas entradas diferentes que caem no mesmo `hashCode` já não se sobrepõem ao gravar (a segunda recebe um sufixo); uma entrada realmente repetida mantém o mesmo identificador.\n" +
        "- Contas X: a pontuação que segue um URL (« …/page). ») fica no texto em vez de desaparecer. Teste adicionado.\n" +
        "- Cópia de segurança: `expired_accounts` retirada das opções — era sempre filtrada tanto na exportação como na importação, logo nunca escrita.\n" +
        "\n" +
        "Não retido após verificação: a duplicação do codificador de URL entre OAuth e Instapaper (um codifica o espaço em `%20`, o outro em `+`, para um corpo de formulário), e a ausência de consumo do « unread » em `undoneReadRows` (a fila é esvaziada entre duas páginas, o estado final fica correto)."
    ),
    "2026-12-09|17:24|Images AVIF : proxy refusé, repli sur l'origine et décodage" to ChangelogTranslation(
    "Imagens AVIF: proxy recusado, recurso à origem e descodificação",
    "O FrAndroid serve as suas imagens AVIF através de um proxy de redimensionamento que as recusa (HTTP 400): a miniatura era pedida a cada sincronização e ficava ausente.\n" +
        "\n" +
        "- Uma imagem AVIF que o proxy recusa (4xx) é pedida à sua origem, sem o pedido de redimensionamento (`avifOriginUrl`, `avifOriginInterceptor`, aplicado tanto à passagem das miniaturas como à cache das imagens do corpo).\n" +
        "- Descodificação com `ImageDecoder` (Android 12+) no tamanho mostrado, tanto para a miniatura como para as imagens do corpo (descodificador Coil): o `BitmapFactory` devolve as dimensões de um AVIF grande mas recusa a descodificação, tanto subamostrada como inteira.\n" +
        "- Antes do Android 12 o formato não é conhecido do sistema: o detalhe das imagens não recuperadas diz « AVIF não suportado ».\n" +
        "- Limite: o descodificador AV1 do emulador recusa os frames com mais de 4 000 px de largura (5000×3713 verificado); a imagem fica não recuperada.\n" +
        "- Testes: deteção de um AVIF, endereço de origem de um AVIF atrás de um proxy (e os casos em que não há nada a repetir).\n" +
        "\n" +
        "Verificado no emulador: mais nenhuma linha « HTTP 400 » para os AVIF, uma miniatura AVIF de 640 Ko descodificada de novo após eliminação do ficheiro local, e a imagem de 5000×3713 ainda recusada pelo descodificador do sistema."
    ),
    "2026-12-09||Recherche : estompage immédiat des articles lus, bandeau des règles vers la recherche" to ChangelogTranslation(
    "Pesquisa: esbatimento imediato dos artigos lidos, banner das regras para a pesquisa",
    "Duas lentidões na apresentação lido/não lido, nos resultados de pesquisa e ao abrir um artigo.\n" +
        "\n" +
        "- Menu de pressão longa « marcar lidos os mais recentes / os mais antigos »: a ação partia, mas as linhas dos resultados de pesquisa continuavam a negrito. Este ecrã mostra um instantâneo dos resultados, que não segue o fluxo principal; agora é atualizado no local, antes mesmo do envio à conta (que o atrasaria vários segundos), e relido quando o olho mostra apenas os não lidos.\n" +
        "- Abrir um artigo marca-o como lido **logo**, antes da análise do seu HTML: a escrita esperava pela descodificação da página (até 300 Ko) e por dois pedidos, pelo que ao voltar depressa à lista a linha continuava a negrito mais um segundo antes de esbater.\n" +
        "- Banner « Regra « X »: n novos artigos »: « Ver » abre agora a **pesquisa da regra** (a sua consulta, o seu âmbito, a opção « incluir o texto ») em vez da página Regras. Cada regra tem **o seu próprio banner**: « Ver » e a cruz fecham apenas esse, os outros ficam; o banner deixa de ser apagado por uma sincronização sem novidades, que por vezes o retirava antes de ter sido visto (e o texto já não diz « nouvelaux »). Só aparece nas listas de conteúdo — Início, pasta, feed, « Todos os artigos » —, nunca por cima de um artigo ou de um ecrã utilitário, e passa **para trás do menu** quando a gaveta está aberta (aparecia por cima, botões incluídos).\n" +
        "- Banners das regras: **três e meio** no ecrã, o quarto meio cortado a mostrar que há mais — o resto ao deslocar (seis regras notificantes ocupavam um terço da lista); desvanecem-se ao mesmo tempo que a página no regresso a uma lista, em vez de aparecerem antes dela. Fechar um banner deixa de acender o efeito de pressão noutro (o Compose reutilizava a posição do banner removido para o vizinho).\n" +
        "- Página Regras: um cartão por regra encurtado para um quarto — o interruptor passa a ser o único a mostrar o estado ativo (a menção « Ativa » repetia-o), critérios e ações cabem numa linha e os botões têm altura reduzida.\n" +
        "- Barra de deslocamento: numa página cujos elementos começam todos no ecrã, mesmo o último cortado, nunca aparecia (sete cartões de regras julgavam-se todos visíveis). O seu comprimento passa a ter em conta os pixels e não o número de elementos — beneficiam a página Regras, as subscrições e o diário.\n" +
        "- Nova regra: o campo « Nome » abre com o texto pesquisado já escrito, em vez de vazio (« nvidia », « RTX »… é quase sempre o que lá se põe)."
    ),
    "2026-12-09||Dépendances à jour et ressources élaguées à l'emballage" to ChangelogTranslation(
    "Dependências atualizadas e recursos podados no empacotamento",
    "Nenhuma mudança no ecrã: são os blocos por baixo da aplicação que seguem a sua versão corrente, e o APK release deixa de guardar recursos que não sejam realmente usados (lint: NotShrinkingResources).\n" +
        "\n" +
        "- AndroidX: core 1.19, lifecycle 2.11, activity 1.13, navigation 2.10, browser 1.10, DataStore 1.3, WorkManager 2.12 (testes: junit-ext 1.3, runner 1.7).\n" +
        "- Rede: Retrofit 3, OkHttp 5, kotlinx-serialization 1.13, coroutines 1.11. Contas, sincronização, imagens e tabelas « a ler mais tarde » verificadas em release.\n" +
        "- Jsoup 1.24: a extração Readability agrupava os parágrafos com `+=` sobre uma lista de nós, forma que a nova versão tipa de outra maneira; o nó é adicionado explicitamente, comportamento inalterado."
    ),
    "2026-12-08||Désabonnement : un compte injoignable n'est plus pris pour un abonné" to ChangelogTranslation(
    "Desinscrição: uma conta inalcançável deixa de ser tomada por subscritora",
    "A eliminação de um feed ficava sem efeito quando uma conta não respondia durante a operação (sessão expirada, quota atingida, sincronização em curso): a PressIA tomava esse silêncio por « esta conta segue o feed ».\n" +
        "\n" +
        "- O feed passava então por « seguido por várias contas », com uma conta fantasma na janela de escolha. A remoção partia para uma conta que não o subscrevia; a sua recusa anulava tudo, incluindo a eliminação no dispositivo, e o feed continuava a aparecer.\n" +
        "- Só as contas que **confirmaram** seguir o feed são agora retidas. A conta dona da linha local continua a ser tentada quando uma verificação falhou, para não esquecer de o remover nela: um feed que ela segue mesmo não volta na sincronização seguinte.\n" +
        "- A mensagem deixa de falar de uma conta que não se pôde interrogar como de um subscritor: uma recusa passa a ser nomeada para a conta que realmente recusou."
    ),
    "2026-12-09|00:48|Écouter l'article : lecture vocale, pause et vitesse" to ChangelogTranslation(
    "Ouvir o artigo: leitura em voz alta, pausa e velocidade",
    "**Depois de ativar a opção**, um botão de auscultadores no canto inferior direito do ecrã de artigo abre a leitura pela síntese de voz do sistema (o motor TTS instalado no dispositivo) — nada é enviado para a rede.\n" +
        "\n" +
        "- São lidos o título, os parágrafos e o conteúdo das tabelas; imagens e vídeos ficam mudos. O texto é cortado no fim da frase, pelo que nenhuma palavra é dividida.\n" +
        "- A barra de comandos propõe leitura/pausa, a **escolha da velocidade** numa lista (passos de 0,5× a 2×, memorizada) e a paragem. No fim do artigo a barra continua aberta e o ícone passa a « reler » (a leitura deixa de se fechar sozinha). A pausa para o motor e retoma no início do trecho em curso (algumas frases): é o limite do Android, que não expõe uma verdadeira pausa.\n" +
        "- **A voz escolhe-se** em Configurações → Num artigo → « Voz da leitura »: motor apresentado, filtros por idioma, vozes instaladas ordenadas por qualidade com o seu arranque, o seu modo (offline ou rede), o seu código de idioma e o seu identificador, e um **excerto audível** para cada uma (na velocidade e no tom definidos). « Automática », em primeiro e destacada, **indica a voz que o motor designará** (qualidade, modo, identificador) e porquê: é a sua escolha predefinida para o idioma do dispositivo, que a PressIA não substitui.\n" +
        "- O **tom da voz** também se regula nas Configurações (0,8 a 1,2, 1,0 por omissão) e aplica-se a todos os artigos.\n" +
        "- **Sair do artigo corta o som logo**, mas a sessão fica aberta: abrir outro artigo relança a leitura nesse.\n" +
        "- A definição « **Passar ao artigo seguinte (mais antigo)** », desmarcada por omissão, anuncia « Artigo seguinte » e passa ao seguinte na lista no fim da leitura, até ao último.\n" +
        "- O idioma é o do dispositivo; sem motor de síntese (ou sem voz para esse idioma), uma mensagem diz isso.\n" +
        "- A opção está **desligada por omissão** (Configurações → Num artigo → « Ouvir o artigo (síntese de voz) »): sem ela, o ecrã de artigo não mostra qualquer botão de auscultadores."
    ),
    "2026-12-07|17:19|Journal : le gras et le code des messages de commit sont rendus" to ChangelogTranslation(
    "Diário: o negrito e o código das mensagens de commit são renderizados",
    "Os detalhes do diário retomam as mensagens de commit, escritas em Markdown: os marcadores ficavam visíveis à volta de « 404 » e de « api.fxtwitter.com ». O negrito (entre asteriscos duplos) aparece agora a negrito e o código (entre acentos graves) em tipo de largura fixa; um marcador sem fecho fica em texto simples. A pesquisa continua a realçar o termo no texto depois de limpo."
    ),
    "2026-12-07|16:39|Informations du flux : adresses, provenance et état de synchronisation" to ChangelogTranslation(
    "Informações do feed: endereços, proveniência e estado de sincronização",
    "O menu « ⋮ » de um feed deixa de dizer « Estado da sincronização » e passa a dizer « Informações do feed »: a janela acrescenta, por cima do estado (último sucesso, último erro e a sua causa), o título do feed, o endereço do seu site, o endereço do seu feed e a sua proveniência — « Feed local » ou a conta de agregação. Os dois endereços são links: abrem no navegador. O menu de pressão longa de um artigo também leva a estas informações (de « Todos os artigos » como das outras listas), e o de um feed a partir do Início."
    ),
    "2026-12-07|16:02|Compte X : deux nouvelles tentatives à l'ajout, puis une seule par passe" to ChangelogTranslation(
    "Conta X: duas novas tentativas ao adicionar, depois apenas uma por passagem",
    "O relay `api.fxtwitter.com` devolve por vezes **404** quando a conta existe (a sua própria recolha no X falha às vezes: medido 4 vezes em 10). A PressIA tomava esse 404 por definitivo e anunciava « conta X não encontrada », sem tentar nada de novo — um feed adicionado ficava então vazio.\n" +
        "\n" +
        "**Ao adicionar um feed X**, a leitura tenta agora mais duas vezes, com 1,5 s de intervalo. Se o relay ainda responder 404 após as três tentativas, a mensagem diz isso: « conta X @… não encontrada após 3 tentativas (conta inexistente ou relay X em falha) » — em vez de fazer crer num endereço errado.\n" +
        "\n" +
        "As sincronizações seguintes, essas, tentam apenas **uma vez**: as tentativas adicionais não devem multiplicar os pedidos ao relay a cada passagem. Os outros códigos mantêm o seu sentido (429: demasiados pedidos; 5xx: falha do relay)."
    ),
    "2026-12-07|17:00|Sauvegarde : le fichier est lu avant le choix, et un import ne détruit plus rien" to ChangelogTranslation(
    "Cópia de segurança: o ficheiro é lido antes da escolha, e uma importação deixa de destruir nada",
    "**Restaurar** abre o ficheiro antes de perguntar o que restaurar: a janela deixa de mostrar uma lista padrão e passa a mostrar as secções realmente presentes no ficheiro (« Opções », « Estatísticas », « Contas e feeds », « Favoritos e lidos », « Regras »), com a sua versão e a sua data, e indica se os tokens de ligação lá estão ou não — a caixa « Incluir os tokens » da importação, que não fazia nada, desaparece. Um ficheiro mais recente, truncado ou alheio à PressIA é recusado antes de qualquer escrita.\n" +
        "\n" +
        "Uma importação deixa de esvaziar o diário de sincronização (não é exportado nem restaurado), e o espelho da conta (`provider`) só é restaurado com os tokens: um ficheiro vindo de um dispositivo sem conta deixa de poder fazer crer ao modelo que passou a RSS local e esvaziar a fila ascendente. As leituras de um ficheiro sem identificador de artigo são descartadas, o relatório só conta os estados aplicados ou colocados em fila, e uma importação interrompida di-lo (« algumas secções podem ter sido aplicadas »).\n" +
        "\n" +
        "**Exportação**: escrita truncante (`wt` — um ficheiro mais curto deixa de manter o fim do antigo) e sob a fechadura de sincronização (o ficheiro deixa de misturar dois estados). A cópia automática coloca o seu marcador após um restauro Google bem-sucedido: uma biblioteca esvaziada depois deixa de ressuscitar no arranque seguinte."
    ),
    "2026-12-07|01:14|Ajout d'un flux depuis l'URL d'un site, et « Rechercher dans l'application » réparé" to ChangelogTranslation(
    "Adicionar um feed a partir do URL de um site, e « Pesquisar na aplicação » reparado",
    "**Adicionar um feed.** Colar o endereço de um site (e não o do seu feed) passa a procurar os feeds que a página anuncia, em vez de responder « não é um feed RSS ».\n" +
        "\n" +
        "- A descoberta lê as declarações padrão do `<head>` (`<link rel=\"alternate\" type=\"application/rss+xml\">`, Atom e JSON Feed); os endereços relativos são resolvidos contra a página (e o seu endereço final após redirecionamentos), os duplicados descartados.\n" +
        "- Quando a página anuncia **vários** feeds (artigos, comentários, podcast…), são propostos para marcar, todos marcados de início: adiciona-se o que se quer, ou vários de uma vez.\n" +
        "- Um feed já válido é adicionado diretamente (nenhuma escolha a fazer), e uma página sem feed di-lo claramente em vez de anunciar uma adição vazia.\n" +
        "- A descoberta só se aplica aos **feeds locais**: Feedly, Inoreader e FreshRSS resolvem eles próprios o endereço de um site.\n" +
        "- Nenhum caminho convencional experimentado (`/feed`, `/rss.xml`…): cada tentativa é um pedido a mais num site que talvez não tenha feed nenhum.\n" +
        "\n" +
        "**Pesquisar na aplicação.** A preparação do ecrã Pesquisa (`prepareSearch`, abertura a partir de um menu) limpa a consulta anterior desde a 1.44. A ação do menu de seleção escrevia, no entanto, o texto escolhido **antes** de chamar essa preparação: era apagado, e `runSearch` saía sem lançar nada — ecrã Pesquisa aberto, campo vazio, nenhum resultado.\n" +
        "\n" +
        "O texto da seleção passa a ser escrito depois da preparação do âmbito, e depois a pesquisa parte. Teste instrumentado: pressão longa no corpo, « Pesquisar na aplicação », a linha de resultados aparece e o campo contém bem a seleção."
    ),
    "2026-12-07|00:47|Audit : « tout marquer lu » n'était plus perdu, une synchro annulée ne se croit plus à jour" to ChangelogTranslation(
    "Auditoria: « marcar tudo como lido » deixou de se perder, uma sincronização anulada deixa de se crer atualizada",
    "Uma auditoria completa do código encontrou uma vintena de defeitos, corrigidos aqui.\n" +
        "\n" +
        "- « Marcar tudo como lido » (vista « Todos os artigos ») parte agora numa **linha por conta**: uma conta com sessão expirada mantém a sua em fila até à reconexão. Antes, a linha única era retirada assim que uma só conta tinha respondido — a conta expirada nunca sabia da marcação, e a reconciliação reabria na sua reconexão todos os artigos que o utilizador acabara de marcar como lidos.\n" +
        "- Uma sincronização **anulada** (desconexão, mudança de conta) deixa de prosseguir a sua pipeline: já não se declara « atualizada », e a passagem seguinte deixa de ser saltada.\n" +
        "- Os feeds locais são recebidos **lote a lote**: um parque de feeds locais já não devolve dezenas de milhares de artigos de uma vez (até ao OutOfMemoryError). O diário dos feeds deixa de ser sobrescrito por uma passagem que se sobrepõe.\n" +
        "- As enumerações dos não lidos são **limitadas** (páginas e identificadores): um servidor cíclico deixa de fazer correr « marcar tudo como lido » para o infinito.\n" +
        "- O « Read later » de um serviço é apagado em **todos** os seus artigos: um feed seguido por dois serviços guardava a marca do que a tinha retirado.\n" +
        "- A miniatura de uma lista deixa de ser procurada no disco a cada recomposição (era três vezes por linha, na thread da interface).\n" +
        "- A ligação a um servidor FreshRSS **em HTTP** pede confirmação: a palavra-passe e o token passam lá em claro.\n" +
        "- O diário de sincronização deixa de ser exportado (dizia « nunca exportado » mas saía no ficheiro de cópia de segurança).\n" +
        "- **Acessibilidade**: as miniaturas e as imagens de artigo, que abrem o visualizador, são anunciadas (« Imagem do artigo », « Imagem em ecrã inteiro ») em vez de ficarem mudas.\n" +
        "- **Inoreader**: um feed cujo endereço tem `?` ou `#` (Google News, WordPress `?feed=…`) chegava truncado ao servidor e nunca subia os seus artigos; os dois caracteres passam a ser escapados no caminho.\n" +
        "- **Datas dos feeds**: Atom (WordPress) escreve `updated` antes de `published`; é a publicação que vale, seja qual for a ordem. Uma data fora do calendário fica desconhecida em vez de ser deslizada (2026-13-01 → 2027).\n" +
        "- **Deslizar entre artigos**: a lista do ecrã de origem (Favoritos, Pesquisa, Duplicados) vive com a entrada de navegação — sobrevive a um desvio e deixa de servir para o artigo seguinte aberto noutro lado.\n" +
        "- **Read later**: o apagamento de um serviço usa o índice dos favoritos (varria a tabela inteira, HTML incluído); a marcação em massa e as listas enviadas em `IN (…)` são cortadas, e os pedidos de uma pasta passam por uma subconsulta (fim do limite de ~1 000 feeds).\n" +
        "- As **regras** colocam os seus favoritos num lote (uma escrita por pacote, um empurrão) em vez de uma ida e volta por artigo.\n" +
        "- Um **artigo eliminado** enquanto se estava noutro lado devolve à lista em vez de deixar um ecrã branco; o sinalizador « dedo no leitor » é reposto a zero quando o corpo do artigo é substituído.\n" +
        "- Os parênteses « Pesquisa » abertos a partir de um menu cancelam a pesquisa em voo; a contagem das pastas importadas em OPML deixa de contar as pastas reutilizadas.\n" +
        "- Vários: respostas OAuth fechadas e **lidas com limite**, estado de segurança OAuth próprio de cada serviço, fronteira de autoridade no retorno OAuth, link OAuth não reexecutado após a morte do processo, cache de identificador limitada, escape HTML completo, chaves estáveis nas listas do diário e dos duplicados, estado HTTP testado antes de ler o corpo, pesquisa que deixa de guardar uma consulta obsoleta, olho e pesquisa que deixam de se atropelar, uma conta eliminada deixa de enviar as suas ações em fila à conta gémea, fim dos endereços de feed nos logs do sistema."
    ),
    "2026-12-06|01:33|Favicons : une passe par mois, plus de reprise quotidienne" to ChangelogTranslation(
    "Favicons: uma passagem por mês, fim da repetição diária",
    "Um ícone ausente da cache deixa de relançar uma passagem de favicons todos os dias (um site que nunca serve nenhum relançava-a indefinidamente, visível no fim de cada sincronização): a passagem só acontece no primeiro uso, à chegada de um feed, com a cache limpa, uma vez por mês, ou em « Atualizar favicons ». Os ícones em falta recarregam-se sozinhos ao mostrar as listas."
    ),
    "2026-12-06|00:40|Comptes X/Twitter : suivre un compte comme un flux local" to ChangelogTranslation(
    "Contas X/Twitter: seguir uma conta como um feed local",
    "Um endereço x.com/<conta> (ou twitter.com) adiciona-se como qualquer feed local e as suas publicações recentes tornam-se artigos: texto, links clicáveis, fotos e miniatura de vídeo, autor, data e link para a publicação. O X deixou de oferecer feeds RSS e a sua API exige um token pago: a leitura passa pelo relay público api.fxtwitter.com, sem conta nem chave. Lê-se uma só página por sincronização (~20 publicações), e uma conta desconhecida ou um limite de pedidos é anunciado claramente."
    ),
    "2026-12-05|23:49|Sauvegarde : les règles de recherche ont leur section" to ChangelogTranslation(
    "Cópia de segurança: as regras de pesquisa têm a sua secção",
    "O ecrã Cópia de segurança/Restauro propõe « Regras de pesquisa automática » como escolha de pleno direito, tanto na exportação como na importação. As opções deixam de as levar consigo (desmarcar « Regras » deixa-as de fora), um ficheiro mais antigo que as guardava com as definições continua legível, e a importação funde por identificador: as regras criadas depois da cópia de segurança não se perdem. A cópia automática do telemóvel (cópia de segurança Google) também as inclui."
    ),
    "2026-12-05|23:50|Article : le balayage au bout du flux s'annonce comme un retour" to ChangelogTranslation(
    "Artigo: o deslizar no fim do feed anuncia-se como um regresso",
    "No último artigo de uma lista, o deslizar para o mais antigo (ou para o mais recente a partir do primeiro) segue agora o dedo como uma verdadeira mudança de artigo e mostra o ícone de lista, em vez de ficar imóvel sem anunciar nada. Largar devolve à lista, como antes; a mensagem que explica que não há artigo a mais mantém-se. O mesmo para os deslizares para cima e para baixo no bordo do artigo."
    ),
    "2026-12-05|00:55|Licence AGPL-3.0, en-têtes SPDX et écran des composants" to ChangelogTranslation(
    "Licença AGPL-3.0, cabeçalhos SPDX e ecrã dos componentes",
    "A PressIA declara a sua licença: GNU AGPL-3.0 « only » (AGPL-3.0-only), no topo de cada ficheiro de código com o nome e o endereço do autor, no README e sob o número de versão do ecrã Acerca (« Distribuído sob GNU AGPL-3.0 »). Um tópico « Licenças e código-fonte » lista as bibliotecas montadas e a sua licença (Apache-2.0, MIT). O CONTRIBUTING.md descreve a assinatura DCO exigida às contribuições, necessária à dupla licença AGPL / comercial."
    ),
    "2026-12-05|00:20|Règles de recherche automatique" to ChangelogTranslation(
    "Regras de pesquisa automática",
    "Nova página « Regras » (menu): uma regra retoma uma pesquisa (palavras-chave, âmbito, só título ou título + texto) sob um nome. A partir do ecrã Pesquisa, o botão « Regra » guarda-a; a janela escolhe as ações automáticas — marcar como lidos os artigos encontrados, adicioná-los aos favoritos, realçá-los — e uma notificação dos novos artigos numa faixa. As regras ativas aplicam-se após cada sincronização; « Pesquisar » relança a pesquisa de uma regra e « Editar » reabre-a parametrizada. A página permite eliminar uma regra e ativá-la ou desativá-la. Os artigos realçados têm um fundo colorido em todas as listas. A pesquisa « só título » está corrigida (o índice FTS fazia-a recair sobre o texto completo) e a lista de resultados ocupa toda a largura, com a barra de deslocamento no bordo como em « Todos os artigos »."
    ),
    "2026-12-04|23:21|Journal : onglet Synchronisation (48 h) et état d'un flux" to ChangelogTranslation(
    "Diário: separador Sincronização (48 h) e estado de um feed",
    "A página do Diário (aberta pelo número de versão) tem dois separadores: « Alterações » (o antigo diário das alterações) e « Sincronização » (as últimas 48 horas: passagens bem-sucedidas, falhas de conta e de feed local com a sua causa, imagens não recuperadas com causa e endereço copiável com um gesto, recusas definitivas da fila com o porquê). O separador tem um campo de pesquisa, texto selecionável e uma barra de deslocamento; o menu « ⋮ » de um feed traz « Estado da sincronização »: último sucesso, último erro, o seu tipo e a sua causa. O link « Diário » do menu desaparece."
    ),
    "2026-12-04|23:21|Barres du haut : menu « ⋮ »" to ChangelogTranslation(
    "Barras de topo: menu « ⋮ »",
    "No Início e em « Todos os artigos », « Atualizar », « Adicionar um feed » e « Nova pasta » passam para um menu « ⋮ »; a página de uma pasta ou de um feed só lá põe « Atualizar ». O olho lido/não lido e a marcação em grupo continuam como ícones."
    ),
    "2026-12-04|23:21|Favicons : une icône déclarée en SVG ne laisse plus l'avatar vide" to ChangelogTranslation(
    "Favicons: um ícone declarado em SVG deixa de deixar o avatar vazio",
    "O Dealabs (e outros sites) declaram primeiro o seu ícone em SVG. O AndroidSVG representa mal as cores CSS modernas que emprega (`color(display-p3 …)`), e a imagem saía transparente: o avatar do feed ficava vazio. A escolha passa a preferir um formato bitmap (PNG, WebP, JPEG, GIF — `apple-touch-icon` incluído) antes do SVG, depois o ícone declarado e o maior tamanho. O ícone fornecido pela Feedly para o Dealabs devolve 404: passa a ser o favicon do site que é retomado."
    ),
    "2026-12-04|13:33|Audit 5 : sauvegarde restaurée, synchro, dossiers et recherche" to ChangelogTranslation(
    "Auditoria 5: cópia de segurança restaurada, sincronização, pastas e pesquisa",
    "- Cópia automática: deixa de sobrescrever a cópia de segurança Google acabada de restaurar antes de o restauro a ter lido (base vazia e marcador ausente impedem-no) — os feeds locais, os favoritos e os lidos locais deixam de poder desaparecer na primeira passagem para segundo plano.\n" +
        "\n" +
        "- Artigo completo: a extração Readability e o seu regresso ao extrato RSS passam para sob a fechadura dos artigos; uma sincronização concorrente deixa de as sobrescrever.\n" +
        "\n" +
        "- Reconciliação lido/não lido: as suas escritas tomam a mesma fechadura, para que um aprovisionamento paralelo não reabra os artigos que ela acabou de fechar.\n" +
        "\n" +
        "- Eliminação de uma pasta: todas as chamadas à conta partem antes da mínima escrita local (fim da pasta a meio quando a segunda recusava), e uma pasta fundida local + conta finalmente elimina-se.\n" +
        "\n" +
        "- Artigo: o texto colocado num <div> ao lado de uma imagem deixa de se perder.\n" +
        "\n" +
        "- Favicons: fonte « em direto » por omissão (só os sites seguidos são contactados); o agregador Google passa a ser uma escolha explícita, com uma mensagem sob a opção.\n" +
        "\n" +
        "- Estrela: com duas contas do mesmo serviço, a remoção de um « Read later » parte para a conta dona do feed em vez da primeira do serviço, e o ícone do ecrã de artigo deixa de ficar aceso após uma remoção.\n" +
        "\n" +
        "- Feeds locais: o corpo deixa de ser guardado duas vezes (summary e content); a pasta das miniaturas é listada uma só vez por sincronização.\n" +
        "\n" +
        "- Pesquisa: uma entrada demasiado curta ou a cruz limpam os resultados antigos, e uma pesquisa em voo é cancelada ao mudar de âmbito ou de filtro.\n" +
        "\n" +
        "- Desempenho: ler um artigo deixa de reler os contadores de não lidos (dois pedidos em vez de oito), e « fila não vazia » pergunta-se com um pedido.\n" +
        "\n" +
        "- Diário das alterações: o cabeçalho de uma versão mostra a data e a hora da sua última alteração, como anunciado."
    ),
    "2026-12-04|01:35|Barres de titre à 54 dp" to ChangelogTranslation(
    "Barras de título a 54 dp",
    "O espaço entre a barra de estado e o topo do título passa a cerca de 19 dp (24 dp com a barra Material de 64 dp, 14 dp com os 44 dp da 1.37), e o espaço entre o título e a lista ou o conteúdo do artigo acompanha."
    ),
    "2026-12-04|01:35|Journal des modifications : recherche" to ChangelogTranslation(
    "Diário de alterações: pesquisa",
    "Um campo de pesquisa filtra as alterações pelo título e pelo detalhe, ignorando maiúsculas e minúsculas, e realça o termo encontrado; a contagem acompanha e a lista volta ao topo a cada pesquisa."
    ),
    "2026-12-04|01:35|Menu : version sans la date de build" to ChangelogTranslation(
    "Menu: versão sem a data de build",
    "O rodapé do menu deixa de mostrar senão « v1.38 » (a data de build fica no ecrã Acerca); o número continua a abrir o diário das alterações."
    ),
    "2026-12-04|01:35|Recherche : nombre total de résultats" to ChangelogTranslation(
    "Pesquisa: número total de resultados",
    "O ecrã Pesquisa mostra o número total de resultados (uma contagem sobre o mesmo predicado) em vez de « 200+ … desliza »; a lista continua a carregar por páginas de 200 ao deslocar, e o contador acompanha o olho « não lidos »."
    ),
    "2026-12-04|01:35|Vue compacte : favicon plus petit" to ChangelogTranslation(
    "Vista compacta: favicon mais pequeno",
    "O favicon passa de 24 para 20 dp na vista compacta; a área clicável fica em 28 dp."
    ),
    "2026-12-04|01:21|Marges et ascenseurs harmonisés, double appui réparé" to ChangelogTranslation(
    "Margens e barras de deslocamento harmonizadas, duplo toque reparado",
    "- Bordas do ecrã: as margens exteriores passam para metade - linhas de artigos (de 12 para 6 dp, magazine de 8 para 4 dp), página de artigo (de 16 para 8 dp), Pesquisa, Duplicados, Configurações, Estatísticas, Cópia de segurança, Acerca, Conta e gaveta (de 16 para 8 dp, de 12 para 6 dp, de 24 para 12 dp).\n" +
        "\n" +
        "- Barras de deslocamento: todas com o mesmo formato (3 dp de largura, a 1,5 dp da borda do ecrã) - a das Estatísticas, mais espessa (4 dp), fica alinhada. As páginas Acerca, Cópia de segurança e Duplicados recebem uma.\n" +
        "\n" +
        "- A vista de lista mantém a margem interna do seu componente Material (16 dp), não ajustável nesta versão.\n" +
        "\n" +
        "- Página de artigo: o duplo toque recupera a sua ação (Readability por omissão). Desde o Compose 1.12, a seleção de texto tomava o segundo toque para selecionar a palavra, e o seu menu substituía a ação. O duplo toque numa imagem também mantém a sua ação (o toque simples abre o visualizador), e um dedo num leitor de vídeo continua a ser dele.\n" +
        "\n" +
        "- Seleção de texto: um toque ao lado do menu fecha-o e retira a seleção, num só gesto (eram precisos dois), e a página deixa de se atualizar na passagem (era reconstruída para apagar a seleção).\n" +
        "\n" +
        "- Links: uma pressão longa num link seleciona a palavra como em qualquer lado; abria o endereço. O menu de seleção deixa de saltar de sítio ao aparecer.\n" +
        "\n" +
        "- Barras de sistema: nova definição (Configurações → Apresentação → Barra de estado) para a pintar a preto ou com a cor de fundo. Em automático fica preta quando o telemóvel tem botões de navegação em baixo, e toma o fundo da aplicação com a navegação por gestos. Com botões, a aplicação deixa de passar por baixo; por gestos, a faixa de sincronização sobe para deixar de ser cortada pela barra e pelos cantos arredondados.\n" +
        "\n" +
        "- Barras de título mais baixas (44 dp em vez de 64): o espaço entre a barra de estado e o título, e depois entre o título e a lista ou o conteúdo do artigo, fica reduzido a metade.\n" +
        "\n" +
        "- Barra de progresso da sincronização: duas vezes mais fina (3 dp), em sobreposição logo abaixo da barra de estado (ficava escondida quando a barra de estado é preta) e deixa de fazer descer o título durante a sincronização."
    ),
    "2026-12-03|22:29|Pile à jour : Android 17 (SDK 37), AGP 9, Compose 1.12" to ChangelogTranslation(
    "Stack atualizada: Android 17 (SDK 37), AGP 9, Compose 1.12",
    "- Compilação: Gradle 9.9.1, AGP 9.5.1, Kotlin fornecido pelo AGP, Compose 1.12.1 (BOM 2026.09.00), Material3 1.4 e Room 2.8.5; `compileSdk`/`targetSdk` passam de 34 para 37, `minSdk` fica em 26.\n" +
        "\n" +
        "- Seleção de texto: o Compose 1.12 mostrava o seu próprio menu (« Copiar », « Ler em voz alta ») no lugar das ações da aplicação; o menu da PressIA (pesquisa na app, pesquisa na Internet, tradução) fica reposto.\n" +
        "\n" +
        "- Verificado no ecrã: listas, artigo, Readability, pesquisa, configurações, seleção, visualizador, sincronização Feedly/Inoreader e o APK release (R8).\n" +
        "\n" +
        "- Auditoria do código: um HTML de artigo demasiado aninhado deixa de fechar a aplicação (profundidade limitada a 100 níveis, o resto lido em texto simples); uma falha de escrita (disco cheio) passa a ser registada no log em vez de fechar a app; a passagem de imagens descarrega em pacotes de 200 em vez de lançar uma coroutine por imagem. O ecrã de artigo está dividido (blocos, leitor, ecrã) e os ecrãs secundários em quatro ficheiros."
    ),
    "2026-12-03|01:00|Fiabilité : recherche, synchronisation et marquages" to ChangelogTranslation(
    "Fiabilidade: pesquisa, sincronização e marcações",
    "- Pesquisa: índice FTS4 (título, autor, resumo, corpo) em vez de um `LIKE` que relia o HTML de todos os artigos; os resultados chegam por páginas de 200, e uma nova entrada cancela a pesquisa anterior.\n" +
        "\n" +
        "- Sincronização: uma resposta de subscrições **vazia** quando o dispositivo conhece algumas é recusada, em vez de apagar todos os artigos, estrelas e « Read later » da conta. As falhas são nomeadas por conta (duas contas do mesmo serviço deixam de se confundir), e a primeira ligação é mais rápida (recuperação de três feeds de cada vez).\n" +
        "\n" +
        "- Lido/não lido: as marcações em grupo deixam de se perder se uma sincronização as cruzar; desligar uma conta conserva os favoritos locais dos feeds ainda seguidos (e o « Read later » de outro serviço num feed partilhado).\n" +
        "\n" +
        "- Pastas e importações de cópia de segurança passam sob a fechadura de sincronização: fim da pasta criada e depois reescrita por uma passagem em curso.\n" +
        "\n" +
        "- Rede: descarregar uma imagem, um feed local ou uma página para a direito quando a operação é cancelada (20 a 90 s de fechadura retida antes).\n" +
        "\n" +
        "- Artigo: o HTML é analisado fora da thread principal (abertura mais fluida), o leitor YouTube deixa de ter acesso aos ficheiros do dispositivo, e um título aninhado numa citação mantém o seu formato.\n" +
        "\n" +
        "- Estatísticas: os registos com mais de três anos vão-se com as sincronizações.\n" +
        "\n" +
        "- Favicons: a contagem dos ícones em falta deixa de ser calculada a cada sincronização. Remoções de passagem: um sinalizador de sessão Instapaper nunca relido, um contador de não lidos exportado para nada, campos de marcadores Feedly ignorados pelo serviço, e dois logs de ligação Feedly que ainda falavam em release."
    ),
    "2026-12-02|20:41|Réglages : « Images hors-ligne » expliqué, et un article supprimé emporte ses images" to ChangelogTranslation(
    "Configurações: « Imagens offline » explicado, e um artigo eliminado leva as suas imagens",
    "- O pré-carregamento das imagens (miniaturas e corpo dos artigos) está descrito sob o seu interruptor; desligado, as imagens só chegam ao mostrar e ficam em cache, sem nada pronto offline para o resto.\n" +
        "\n" +
        "- Um artigo retirado da base de dados (retenção, artigo sem feed, desinscrição, conta eliminada) deixa de deixar a sua miniatura e as suas imagens no dispositivo: vão com ele. O texto e o HTML já eram a linha eliminada."
    ),
    "2026-12-02|00:55|Audit 3 : flux fantôme, Read later partagé et compteurs" to ChangelogTranslation(
    "Auditoria 3: feed fantasma, Read later partilhado e contadores",
    "- Desinscrição do lado do servidor: um feed só é reatribuído a outra conta se estiver **verificado** que ainda o segue; uma verificação impossível guarda a linha para a passagem seguinte em vez de apagar os seus artigos e as suas estrelas. Fim das idas e voltas entre duas contas do mesmo serviço (e do VACUUM a cada passagem).\n" +
        "\n" +
        "- Estrela: um artigo « Read later » de um feed que já não se segue aparece finalmente com estrela nas listas e no detalhe, e a sua remoção parte para a conta certa em vez de ficar local.\n" +
        "\n" +
        "- « Read later »: o apagamento de uma reimportação é próprio do serviço — um feed seguido por Feedly e Inoreader deixa de perder as marcas do outro, e a remoção de uma estrela parte para o serviço que detém a marcação. As ações ainda em fila são relidas **depois** da importação, por ordem (a última ganha).\n" +
        "\n" +
        "- Fila: um « marcar tudo como lido » deixa de visar uma conta já expirada (retinha a linha e a faixa « envio das alterações » a cada passagem); duas linhas do mesmo milissegundo mantêm a sua ordem de inserção.\n" +
        "\n" +
        "- Leitura e estrela: o empurrão da fila acontece fora da fechadura dos artigos; a sincronização e as imagens deixam de esperar pela rede.\n" +
        "\n" +
        "- Visualizador: a cópia local (offline) continua a ser mostrada; um botão « ver a imagem original », presente apenas em ecrã inteiro, carrega o original a pedido e volta à cópia local se estiver indisponível.\n" +
        "\n" +
        "- Contadores: o título, a gaveta e as pastilhas acompanham uma leitura logo (instantâneo atualizado) em vez de esperar pela sincronização.\n" +
        "\n" +
        "- Identificadores Inoreader: validados antes de serem gravados; um App ID/Key recusado é anulado e os antigos são conservados, em vez de quebrar todas as contas com uma mensagem que acusava o token.\n" +
        "\n" +
        "- Pastas Inoreader/FreshRSS: a mudança de nome trata os nomes com « / » (« TV / Films ») sem criar uma pasta com o nome errado.\n" +
        "\n" +
        "- Estatísticas: as janelas de 7 e 30 dias são em dias de calendário, sem desvio de uma hora na mudança de hora.\n" +
        "\n" +
        "- Favoritos: a mensagem vazia nomeia o quadro certo (Inoreader, FreshRSS). Instapaper: a desconexão pede confirmação.\n" +
        "\n" +
        "- Feed local reparado: os artigos, os seus lidos e as suas estrelas são conservados (reescrita dos identificadores) em vez de serem descarregados de novo.\n" +
        "\n" +
        "- Limpeza: diário de diagnóstico temporário removido."
    ),
    "2026-11-28|01:55|Session expirée : la synchro s'arrête, et la reconnexion n'en lance plus deux" to ChangelogTranslation(
    "Sessão expirada: a sincronização para, e a reconexão deixa de lançar duas",
    "- Conta desligada: recebida a recusa, a passagem deixa de prosseguir com imagens, « Read later » e favicons — para nos artigos e a faixa anuncia a reconexão, em vez de parecer continuar para nada.\n" +
        "\n" +
        "- Reconexão: a passagem em curso (lançada com o token antigo) é parada antes de lançar a nova, que espera pela fechadura de sincronização; o ecrã Contas reaberto deixa de lançar uma terceira passagem por cima."
    ),
    "2026-11-27|00:01|Audit 2 : file sans compteur d'essais, désabonnement multi-comptes" to ChangelogTranslation(
    "Auditoria 2: fila sem contador de tentativas, desinscrição multi-conta",
    "- Fila ascendente: fim do contador de tentativas e da limpeza no limite. Uma recusa explícita (4xx exceto 401/403/408) retira a linha logo; rede, quota, sessão expirada e falha do servidor (5xx) deixam-na em fila para a retoma.\n" +
        "\n" +
        "- Desinscrição: o feed é procurado em **todos** os serviços; seguido por várias contas, uma janela pergunta de quais o retirar, e a linha (artigos, estrelas, lidos) fica na conta sobrevivente. A eliminação de uma conta reatribui da mesma forma os feeds que outro serviço ainda segue.\n" +
        "\n" +
        "- Configurações: uma só escrita DataStore por alteração (35 antes) e um só instantâneo à abertura (35 recolhas).\n" +
        "\n" +
        "- Regresso do sistema num artigo: mesma proteção que a seta (uma saída por entrada), gaveta fechada primeiro.\n" +
        "\n" +
        "- Estrela: só os sinalizadores são relidos, já não o HTML (até 600 Ko por toque).\n" +
        "\n" +
        "- Duplicados: deixa de mostrar o cancelamento de uma marcação feita noutro lado.\n" +
        "\n" +
        "- Cache: uma só medição para o total e o detalhe."
    ),
    "2026-11-26|16:44|Accueil : le nombre de non-lus s'affiche jusqu'à 9999" to ChangelogTranslation(
    "Início: o número de não lidos aparece até 9999",
    "- As pastilhas das pastas e dos feeds mostram a contagem real até 9 999 (e « 9999+ » acima disso) em vez de pararem em « 999+ »."
    ),
    "2026-11-26|00:01|Réconciliation : non-lus Inoreader en IDs seuls, énumération Feedly bornée" to ChangelogTranslation(
    "Reconciliação: não lidos Inoreader em IDs só, enumeração Feedly limitada",
    "- Inoreader e FreshRSS: o controlo completo dos não lidos usa `stream/items/ids` (200 identificadores por página) em vez de `stream/contents` — a versão anterior descarregava os artigos inteiros, HTML incluído, para guardar só os identificadores (913 não lidos: ~20 s e vários megabytes).\n" +
        "\n" +
        "- Feedly: a enumeração dos não lidos fica limitada à janela de auto-leitura do serviço (31 dias), o que reduz o número de páginas sem arriscar fechar um não lido de 30 a 31 dias. Quando se atinge o limite de 5 000 identificadores, a enumeração fica parcial e nenhum artigo é marcado como lido (o diário assinala-o) — o delta mantém o seu papel."
    ),
    "2026-11-26|01:30|Audit : file de synchro, Readability, recherche et sauvegarde" to ChangelogTranslation(
    "Auditoria: fila de sincronização, Readability, pesquisa e cópia de segurança",
    "- Fila ascendente: só as recusas definitivas gastam o contador de tentativas; as linhas no limite são limpas e os contadores de reconciliação e de « Read later » ignoram-nas. Três cortes de rede deixam de congelar a reconciliação para sempre.\n" +
        "\n" +
        "- Readability: uma faixa curta (120–199 caracteres) volta a ser um bloqueio; a regra de página guarda os dois limites (bytes e texto), fim do corpo vazio em cache.\n" +
        "\n" +
        "- Pesquisa: o cancelamento volta para o menu de pressão longa e a alternância do olho; a normalização dos apóstrofos só é aplicada se a entrada tiver um (fim da cópia de todo o HTML na pesquisa em texto integral).\n" +
        "\n" +
        "- Cópia de segurança: a importação deixa de ser anulável e os botões ficam desativados; a cópia automática guarda os lidos sem data, limita « sem limite » a 12 meses e repõe as proteções a zero mesmo quando a importação falha (registado no log); as definições são restauradas numa única escrita; uma entrada sem identificador é ignorada.\n" +
        "\n" +
        "- Contas: mover um feed Feedly conserva as suas outras coleções; Feedly, Inoreader, FreshRSS e Instapaper têm um tempo limite total; uma falha do GET do token CSRF deixa de ser uma escrita sem token.\n" +
        "\n" +
        "- Feeds locais: `description` e `content:encoded` deixam de ser concatenados. Interface: Duplicados atualiza-se ao marcar como lido, Favoritos valida também a pasta, o toast de deslocação deixa de mentir, a gaveta deixa de ler cinco estados não usados.\n" +
        "\n" +
        "- Testes: fila de tentativas, faixa curta, description + conteúdo, coleções Feedly, apóstrofos, limite de 12 meses."
    ),
    "2026-11-25|23:43|Recherche : apostrophes et « tout marquer lu » après une nouvelle recherche" to ChangelogTranslation(
    "Pesquisa: apóstrofos e «marcar tudo como lido» depois de uma nova pesquisa",
    "- Pesquisa: o apóstrofo tipográfico (`’`, o dos feeds) e o direito (`'`, o do teclado) valem o mesmo — «l'Asus» encontra «l’Asus» em vez de zero resultados. As colunas são normalizadas nas duas consultas de pesquisa.\n" +
        "\n" +
        "- Depois de «marcar tudo como lido» numa pesquisa, uma nova pesquisa volta a propor «marcar todos os resultados como lidos»: o anular da anterior já não deixa a barra bloqueada em «Anular»."
    ),
    "2026-11-25|23:27|Audit : articles courts, Instapaper, copie automatique et APK allégé" to ChangelogTranslation(
    "Auditoria: artigos curtos, Instapaper, cópia automática e APK mais leve",
    "- Readability: um artigo curto (menos de 120 caracteres extraídos) ou que fala de Cloudflare, de um captcha ou de um acesso negado já não é declarado «site protegido»; o extrato curto continua utilizável e já não é transferido de novo a cada abertura.\n" +
        "\n" +
        "- Instapaper: uma falha de rede já não é anunciada como uma palavra-passe errada («Ligação impossível: verifica a rede»).\n" +
        "\n" +
        "- Cópia automática: os lidos guardados ficam limitados pela «Duração do histórico fora dos favoritos» (os favoritos ficam sem limite), o JSON é compacto e a cópia já não é reescrita quando nada mudou.\n" +
        "\n" +
        "- Pesquisa: o anular já não aparece para uma marcação feita noutro lado. Favoritos: um feed cancelado repõe o âmbito em «Todos os artigos» em vez de uma lista vazia. Mover um feed: uma pasta desaparecida entretanto é sinalizada como recusada, e não como sucesso.\n" +
        "\n" +
        "- Providers: os cancelamentos já não são engolidos pelos fallbacks de não lidos e de «Read later».\n" +
        "\n" +
        "- Build: o R8 reduz finalmente o código da aplicação (`-keepnames` em vez de `-keep`); o APK release é mais pequeno. Limpeza: parâmetro `categoryId` morto de `syncDown`, dois comentários desatualizados."
    ),
    "2026-11-25|01:19|Audit complet : extraction, flux locaux, synchro et import corrigés" to ChangelogTranslation(
    "Auditoria completa: extração, feeds locais, sincronização e importação corrigidos",
    "- Artigo: a extração Readability volta a funcionar quando o servidor não anuncia um charset (frandroid, numerama, debian…); o corpo do artigo anterior já não fica sob o título do novo durante um deslize; com «só não lidos», o deslize mantém os seus vizinhos e já não remete para a lista.\n" +
        "\n" +
        "- Sincronização: atualizar durante uma passagem já não a cancela; um perfil Feedly inacessível é sinalizado como falha (fim do «terminado» vazio); os clientes cloud e os feeds locais têm um tempo limite total; o «Read later» é reimportado por serviço (duas contas do mesmo serviço já não se apagam); a reconciliação já não relê todos os não lidos a cada pacote; um lido ou uma estrela postos durante uma reimportação já não são sobrepostos.\n" +
        "\n" +
        "- Feeds e contas: um URL local inválido já não trava a sincronização de todos os feeds; o identificador devolvido pelo quickadd do Inoreader é mantido; uma pasta fundida já não é renomeada pela metade.\n" +
        "\n" +
        "- Dados: importação da cópia de segurança transacional; as estatísticas do dispositivo já não são ocultadas por `stats_since` importado sozinho; o Instapaper é realmente desligado (cookie do anfitrião); as imagens panorâmicas são subamostradas (fim do bitmap de 29 MB).\n" +
        "\n" +
        "- Build: renomeação dos APK por variante (uma build debug já não produz uma release falsa); `local.properties` é lido para os identificadores OAuth.\n" +
        "\n" +
        "- Interface: a lista já não se recompõe a cada frame de deslize; a exportação e a importação OPML passam para fora da thread principal. `ReadingTimer` e duas consultas DAO não usadas são removidos."
    ),
    "2026-11-25|00:57|Titre sur 3 lignes en vue compacte" to ChangelogTranslation(
    "Título em 3 linhas na vista compacta",
    "- Definições → Listas de artigos: um interruptor «Título em 3 linhas (vista compacta)» deixa o título dos artigos espalhar-se por três linhas em vez de duas; as outras vistas não mudam."
    ),
    "2026-11-25|00:57|Écran noir après un retour d'article trop rapide" to ChangelogTranslation(
    "Ecrã preto depois de um regresso do artigo demasiado rápido",
    "- Um artigo já só é retirado da pilha uma vez: dois regressos seguidos (roda muito rápida, deslizes em rajada) retiravam o artigo e depois a lista por baixo dele, e o ecrã ficava preto até reiniciar a aplicação. Uma pilha de navegação vazia reabre agora a página de partida."
    ),
    "2026-11-25|00:57|Readability : Puissance Nintendo et News fr" to ChangelogTranslation(
    "Readability: Puissance Nintendo e News fr",
    "- Puissance Nintendo: a extração devolvia o painel de início de sessão (10 <p> curtos, oculto em CSS) em vez do artigo; o corpo, escrito em <div> nus, é agora reconhecido e os comentários de fim de artigo são descartados.\n" +
        "\n" +
        "- News fr (fóruns logic-sunrise): era extraída uma resposta do tópico, mais longa que o assunto; o primeiro post do tópico é que conta, e o seu texto sem parágrafos aparece na mesma."
    ),
    "2026-11-25|00:57|Un geste d'article, un seul axe" to ChangelogTranslation(
    "Um gesto de artigo, um único eixo",
    "- Começa um deslize esquerda/direita: o conteúdo já não sobe e desce durante o gesto, e o deslize cima/baixo já não se ativa ao mesmo tempo (e vice-versa). Um gesto diagonal segue o eixo dominante."
    ),
    "2026-11-25|00:57|Journal : une seule date et heure par version" to ChangelogTranslation(
    "Diário: uma só data e hora por versão",
    "- A data e a hora de uma versão aparecem uma vez, ao lado do seu número (as do seu último cambio); as linhas de alterações já não as levam, o que deixa toda a largura ao texto."
    ),
    "2026-11-24|00:53|Audit : comptes, imports, synchronisation et recherche de sélection" to ChangelogTranslation(
    "Auditoria: contas, importações, sincronização e pesquisa da seleção",
    "- Artigo: o menu de seleção do texto propõe «Pesquisar na aplicação» — a biblioteca local, no feed do artigo, lançada de imediato.\n" +
        "\n" +
        "- Contas: apagar uma conta já não destrói um feed partilhado com outra conta do mesmo serviço (artigos e estrelas locais mantidos) e só as imagens dos artigos apagados saem da cache — os outros feeds mantêm as suas imagens offline. Uma conta reconectada recupera a sua tabela «Read later», e um token que já pertence a outra conta do serviço é recusado mesmo que o identificador guardado estivesse vazio.\n" +
        "\n" +
        "- Cópia de segurança: a importação lê o ficheiro escolhido com um limite (20 MB, fora da thread principal) — um ficheiro errado já não fecha a aplicação; o OPML respeita o charset declarado pelo ficheiro; a reparação de um feed local é feita numa transação e a falha de escrita da cópia automática é registada no log.\n" +
        "\n" +
        "- Sincronização: uma continuation cíclica (servidor auto-alojado) já não faz entrar em ciclo «marcar tudo como lido» nem a reconciliação; uma tabela «Read later» truncada pelo limite de páginas já não é anunciada como completa; o total do Inoreader já não conta as pastas em duplicado; o envio da fila relê uma página em vez de toda a fila e consulta a base de dados uma vez por feed.\n" +
        "\n" +
        "- Interface: os Favoritos têm o seu próprio contador de paginação (deslizar os favoritos já não carrega o feed principal inteiro), só um vídeo pode tocar de cada vez, os identificadores do Inoreader aparecem realmente depois de guardados, o corpo do artigo já não se recompõe a cada frame de deslize, e as barras de deslocamento passam todas pelo mesmo desenho (o duplicado é removido).\n" +
        "\n" +
        "- Definições: um DataStore corrompido é substituído em vez de fazer rebentar cada arranque; a sonda do Feedly espaça e trava as suas tentativas; o replaneamento da sincronização em segundo plano e o Instapaper já não perdem um cancelamento em silêncio.\n" +
        "\n" +
        "- Testes: pacotes de HTML, ordem das escolhas de âmbito, extensão da imagem copiada, token Feedly plausível, importação de subscrições tolerante."
    ),
    "2026-11-23|23:44|Audit : synchronisation, lecture et réseau corrigés" to ChangelogTranslation(
    "Auditoria: sincronização, leitura e rede corrigidos",
    "- Sincronização: a renovação do token Inoreader é serializada (os 401 paralelos reutilizam o mesmo token), a data da última sincronização já não avança quando uma conta falhou, e as subscrições de um primeiro carregamento são substituídas numa transação.\n" +
        "\n" +
        "- Dados pesados: o HTML é relido em pacotes dimensionados (remoção de um feed, preservação Readability, passagem de imagens), em vez de 200 a 500 corpos de 300 kB que saturavam a janela do cursor Android.\n" +
        "\n" +
        "- Pesquisa: «marcar todos os resultados como lidos» abrange toda a pesquisa, não só as páginas carregadas no ecrã.\n" +
        "\n" +
        "- Definições: uma sincronização em segundo plano restaurada é replaneada logo, e uma mudança de frequência aplica-se sem esperar o fim do intervalo anterior.\n" +
        "\n" +
        "- Ligação: substituir um token levanta «sessão expirada», os identificadores do Inoreader introduzidos aplicam-se também ao worker de segundo plano, e o retorno OAuth só aceita Feedly e Inoreader.\n" +
        "\n" +
        "- Leitura: uma rotação já não conta uma segunda visita (hora de chegada e tempo já lido mantidos, atualização sem nunca encurtar a visita).\n" +
        "\n" +
        "- Rede: o charset declarado por um feed é respeitado, uma entrada malformada já não leva consigo todo o feed, a paginação «Read later» tem um limite, e uma imagem demasiado pesada liberta a sua ligação.\n" +
        "\n" +
        "- Interface: o diário e as definições partilham uma só barra de deslocamento. A renomeação dos APK já não copia um ficheiro depois de uma compilação falhada."
    ),
    "2026-11-22|00:12|Session expirée annoncée tôt, et comptes à égalité" to ChangelogTranslation(
    "Sessão expirada anunciada cedo, e contas em pé de igualdade",
    "- Sessão expirada: com uma só conta ligada, o aviso assinala-o logo no início da sincronização (e logo que a recusa é recebida, se surgir a caminho) em vez de esperar a mensagem final; o atalho «Reconectar» está lá logo. O aviso já não se fecha sozinho: fica enquanto a sessão não for restabelecida, e volta aos ecrãs de conteúdo se tiver sido fechado para abrir a página de início de sessão.\n" +
        "\n" +
        "- Várias contas: o anúncio espera pelo fim da sincronização das outras (as suas etapas passam no mesmo aviso), e depois fica mostrado da mesma forma.\n" +
        "\n" +
        "- Contas em pé de igualdade: acabou a «conta ativa» e o botão de opção no ecrã Contas — cada conta mostra o seu número de feeds e todas são sincronizadas a cada passagem. A frase «a conta ativa é a que é sincronizada primeiro» desaparece (era falsa: as contas partem em paralelo). A definição interna `active_account` e o código morto que a acompanhava são removidos; o fallback histórico provider/token continua a ser mantido pela primeira conta."
    ),
    "2026-11-21|00:47|Audit : sécurité des connexions, données des comptes et confort de lecture" to ChangelogTranslation(
    "Auditoria: segurança das ligações, dados das contas e conforto de leitura",
    "- Ligação: acabaram os cookies de sessão do Inoreader nos logs e o cabeçalho da conta fica mascarado; as páginas de início de sessão só carregam web (nem ficheiro, nem intent, nem javascript:), o retorno OAuth funciona como antes.\n" +
        "\n" +
        "- Pesquisa: «%» e «_» são procurados como texto; a estrela aparece e retira-se nos resultados.\n" +
        "\n" +
        "- Feeds locais: uma entrada sem data fica sem data, o Atom mantém o link «alternate», uma página HTML que responde 200 é sinalizada como feed inválido, e os artigos são escritos em pacotes (fim do limite global entre feeds).\n" +
        "\n" +
        "- Histórico: a paginação já não descarta a página que atravessa a janela — um feed Inoreader ou FreshRSS podia chegar vazio.\n" +
        "\n" +
        "- «Ler mais tarde»: uma tabela esvaziada na conta retira as marcas locais, incluindo para os feeds que já não segues; apagar uma conta já não apaga as da conta gémea do mesmo serviço.\n" +
        "\n" +
        "- Subscrições: um feed seguido por duas contas do mesmo serviço mantém um proprietário estável e é cancelado em todas as que o seguem; adição e remoção passam sob o bloqueio de sincronização.\n" +
        "\n" +
        "- Leitura offline: um envio falhado (quota, rede) já não faz reabrir os artigos lidos na descida seguinte.\n" +
        "\n" +
        "- Artigo: cronómetro creditado ao artigo certo, blocos de vídeo próprios de cada artigo, uma extração terminada durante um deslize já não sobrepõe o ecrã, divisão do texto fora da thread principal.\n" +
        "\n" +
        "- Pastas: renomear uma pasta fundida age mesmo; criar um nome existente reutiliza-a; desligação limpa numa transação, sincronização em curso esperada.\n" +
        "\n" +
        "- Conforto: os Favoritos mantêm o seu conjunto no arranque, vizinhos de deslize corretos, «Limpar a cache» confirmado, cursores das Definições guardados ao largar, sonda do Inoreader espaçada e limitada.\n" +
        "\n" +
        "- Cópias de segurança: cópia automática sob bloqueio e anti-ressurreição, formato não inteiro recusado, preferências do dispositivo nunca restauradas, decisão de restauro testada; miniaturas perdidas nomeadas; OPML sem caracteres de controlo.\n" +
        "\n" +
        "- Build: verdadeiro wrapper Gradle, duas dependências não usadas e duas preferências mortas removidas."
    ),
    "2026-11-18|16:58|Synchronisation en arrière-plan, sans ouvrir l'application" to ChangelogTranslation(
    "Sincronização em segundo plano, sem abrir a aplicação",
    "- Definições → «Sincronização em segundo plano»: um cursor de 0 (desativada, predefinição) a 24 horas, para uma passagem automática com a aplicação fechada — os mesmos artigos, imagens e «Read later» do botão, sem nada no ecrã. O Android decide o momento exato, e a passagem salta se uma sincronização terminou bem há menos do que o intervalo escolhido.\n" +
        "\n" +
        "- «Apenas Wi-Fi» aplica-se também a estas passagens: fora do Wi-Fi, esperam pela rede.\n" +
        "\n" +
        "- O tempo de leitura das estatísticas só conta a aplicação em primeiro plano: para logo que abres o Chrome (ou desligas o ecrã, ou passas a outra aplicação) e retoma ao voltar ao artigo. Uma ida e volta continua a ser uma só leitura, mas o seu tempo — antes contado por inteiro, navegador e noite com o ecrã desligado incluídos — já não é inflacionado."
    ),
    "2026-11-18|00:26|Liste sans plantage, et balayages haut/bas qui se voient dans un article" to ChangelogTranslation(
    "Lista sem rebentar, e deslizes cima/baixo que se veem num artigo",
    "- As listas já não leem o texto dos artigos: só as informações mostradas (título, fonte, data, imagem, lido/não lido, estrela). Uma página de 200 artigos levava as duas versões do texto, e a memória de leitura do Android (cerca de 2 MB) transbordava: a linha que já não cabia era ilegível e a aplicação fechava-se. O ecrã do artigo relê, ele, o texto completo pelo seu identificador, como antes.\n" +
        "\n" +
        "- Efeito colateral bem-vindo: a lista abre mais depressa e ocupa menos memória, já que os textos dos artigos já não são carregados em vão.\n" +
        "\n" +
        "- Num artigo, os deslizes para cima e para baixo levam a página com o dedo, como os deslizes horizontais: vê-se que o gesto vai fazer algo antes de o largar. O ícone do que vai ser ativado aparece durante o gesto, nos quatro sentidos: escuro enquanto a corrida é curta demais, na cor de destaque assim que o largar agir. O limiar é de 300 px para cima e para baixo, 120 px para a esquerda e a direita.\n" +
        "\n" +
        "- Sobre texto selecionado, um toque ao lado do menu fecha-o; o toque seguinte retira a seleção, sem ter de tocar nas pegas."
    ),
    "2026-11-17|23:30|Article complet, et flèche « descendre » jusqu'au plus ancien non lu" to ChangelogTranslation(
    "Artigo completo, e seta «descer» até ao não lido mais antigo",
    "- Uma extração já não toma uma coluna «últimos artigos» pelo corpo: os blocos em que mais de metade do texto é feito de links são descartados. No MacGeneration, o artigo da sondagem AirPods mostrava a lista dos títulos vizinhos.\n" +
        "\n" +
        "- Quando o contentor escolhido engloba o artigo e a sua coluna lateral, é o artigo que fica: a lista dos últimos artigos já não segue o texto no fim.\n" +
        "\n" +
        "- A seta «descer» chega ao não lido mais antigo do feed inteiro, e já não só da página carregada: as páginas seguintes são pedidas enquanto a base de dados anunciar um não lido mais antigo. O segundo toque vai até ao fundo, a seta de cima sempre até ao topo."
    ),
    "2026-11-17|22:12|Synchronisation : moins d'attente et moins de réseau" to ChangelogTranslation(
    "Sincronização: menos espera e menos rede",
    "- As contas e os feeds locais sincronizam-se ao mesmo tempo, o aprovisionamento dos feeds é feito três de cada vez e a reconciliação dos estados lidos já não se junta à frente do resto. Um servidor que não responde já não é tentado de novo (só um 429 ou um 5xx o são: esses responderam).\n" +
        "\n" +
        "- A cabeça já não pede um mês de artigos e o respetivo HTML: pede o que pode ter mudado desde a última sincronização, menos um dia de margem. Um histórico definido para além de um mês já não pede ao Feedly uma data que ele recusa (limite a 31 dias).\n" +
        "\n" +
        "- Ler vários artigos seguidos já não dispara um envio de rede por artigo: um só para todo o lote.\n" +
        "\n" +
        "- A passagem das miniaturas órfãs só corre uma vez por sincronização, e o seu cálculo dos nomes caiu de 2,8 s para 40 ms: as miniaturas já descarregadas mantêm o mesmo nome.\n" +
        "\n" +
        "- As imagens são descarregadas em paralelo (a fila do OkHttp só deixava cinco pedidos por anfitrião), uma miniatura já não é lida inteira em memória (descodificação em fluxo), e um JPEG já não é analisado à procura de transparência: não pode ter.\n" +
        "\n" +
        "- A reconciliação dos estados lidos segue os eventos de leitura do Feedly: um pedido em vez de 12 a 15 páginas, com um controlo completo a cada seis horas. Um artigo lido noutro dispositivo já não escapa à passagem quando um novo artigo chega ao mesmo tempo.\n" +
        "\n" +
        "- A marcação em massa parte em pacotes de 500 identificadores em vez de 100: cinco vezes menos pedidos para «marcar tudo como lido»."
    ),
    "2026-11-15|22:28|Flux et dossiers : ajout, désabonnement, ordre" to ChangelogTranslation(
    "Feeds e pastas: adição, cancelamento, ordem",
    "- Um ícone «adicionar um feed» (logótipo RSS e «+») junta-se à barra do Início, ao menu de uma pasta e ao ecrã Contas. A janela pede o URL e depois «Adicionar em»: Local, ou a conta pretendida. Feedly, Inoreader e FreshRSS são subscritos a sério — o feed parte para a conta antes de ser escrito no dispositivo — e «Cancelar subscrição», no menu de um feed, retira-o também da conta, sem o que a sincronização seguinte o trazia de volta. Confirmação e resultado nomeiam a conta; uma recusa não deixa nada atrás de si.\n" +
        "\n" +
        "- O cancelamento anuncia-se no aviso de baixo, passo a passo (remoção na conta, depois eliminação dos artigos e das imagens do dispositivo).\n" +
        "\n" +
        "- «Subir» e «Descer» seguem a lista mostrada, feeds como pastas: uma pasta fundida (mesmo nome em duas contas) não mexia, ou saltava várias linhas, e os feeds ocultos pelo filtro «sem não lidos» são agora saltados em condições. A ordem das pastas parte para o Feedly; o Inoreader não a tem."
    ),
    "2026-11-14|16:20|Synchronisation : file débloquée, comptes en échec nommés" to ChangelogTranslation(
    "Sincronização: fila desbloqueada, contas em falha nomeadas",
    "- Offline, marcar artigos como lidos já não tenta a rede artigo por artigo (um envio agrupado, depois a fila). Um erro de rede já não faz recair o envio para a unidade: só uma recusa do serviço o justifica.\n" +
        "\n" +
        "- Uma conta cuja sessão morreu já não bloqueia as outras: as suas ações ficam na fila para a reconexão, a passagem continua com as contas seguintes, e o aviso propõe «Reconectar».\n" +
        "\n" +
        "- Uma conta em falha (tempo esgotado, DNS, HTTP 500) é nomeada na mensagem final em vez de anunciar «Sincronização terminada».\n" +
        "\n" +
        "- Uma sincronização substituída (puxar repetidamente para baixo, desligação) já não mostra «Falha na sincronização: verifica a ligação».\n" +
        "\n" +
        "- O registo das contas é escrito sob bloqueio: uma reconexão e uma renovação de token simultâneas já não perdem uma das duas."
    ),
    "2026-11-14|16:20|Données : transactions, index, mémoire" to ChangelogTranslation(
    "Dados: transações, índices, memória",
    "- Pastas e subscrições de uma conta são substituídas numa só transação: um processo morto entre o apagar e a reinserção já não deixa uma conta sem subscrições nem feeds separados das suas pastas.\n" +
        "\n" +
        "- Cancelamento de um feed e desligação: a ordem das eliminações já não deixa artigos órfãos, e os artigos sem feed são removidos no fim da sincronização.\n" +
        "\n" +
        "- Índices em falta adicionados (fila de sincronização, `imageUrl`): migração 9 → 10. A fila já não é varrida inteira a cada leitura, e a limpeza das miniaturas já não relê o HTML dos artigos.\n" +
        "\n" +
        "- Passagem de imagens, ecrã Duplicados e restauro: as colunas pesadas são lidas em pacotes, e as listas de identificadores divididas (limite SQLite dos Androids antigos).\n" +
        "\n" +
        "- A página de um artigo é analisada uma vez em vez de três, e a escolha do corpo calcula-se numa só passagem: fim do O(n²) nas páginas longas.\n" +
        "\n" +
        "- O artigo completo extraído e a data de passagem a lido sobrevivem à ressincronização: «passados a lido sem abrir» já não voltam a zero e a extração já não é para refazer."
    ),
    "2026-11-14|01:15|Inoreader : les non-lus de plus de 30 jours ne se referment plus" to ChangelogTranslation(
    "Inoreader: os não lidos com mais de 30 dias já não se fecham",
    "O Inoreader também varre os artigos não lidos: passados 30 dias, marca-os como lidos por si, e a sua ajuda precisa que um artigo mais antigo fica lido faça-se o que se fizer. O PressIA aplica por isso o mesmo limite do Feedly (31 dias): para lá disso, o estado local dos artigos já conhecidos é conservado e a reconciliação já não os fecha. O FreshRSS e os feeds locais, que não varrem nada, ficam sem limite. A definição «Manter não lido para além dos 31 dias» corta esta proteção nos dois serviços; o serviço, esse, considera-os de qualquer forma lidos — é a aplicação que os mantém não lidos."
    ),
    "2026-11-14|01:15|Supprimer un dossier le supprime aussi chez le compte" to ChangelogTranslation(
    "Apagar uma pasta apaga-a também na conta",
    "O caixote da pasta só mexia nas pastas locais: uma pasta de uma conta ficava no servidor e voltava na sincronização seguinte. Agora parte para a conta (o Feedly apaga a pasta, o Inoreader e o FreshRSS retiram-lhe a etiqueta de cada feed, e o serviço apaga a que fica vazia). Os feeds continuam subscritos e voltam a «Feeds sem pasta». Uma recusa da conta deixa a pasta no sítio e di-lo."
    ),
    "2026-11-13|00:38|Dossiers : créés chez le compte, déplacements qui tiennent" to ChangelogTranslation(
    "Pastas: criadas na conta, movimentos que duram",
    "- Mover um feed para uma pasta só durava até à sincronização seguinte, que reescrevia a sua pasta com o que a conta dizia: o movimento parte agora para o serviço (o Feedly reescreve a subscrição, o Inoreader e o FreshRSS mudam a etiqueta), e uma recusa da conta deixa o feed no sítio com uma mensagem. Uma pasta que só existe na aplicação é criada na conta do primeiro feed que lá se arruma.\n" +
        "\n" +
        "- Criar uma pasta pergunta **em que conta** deve viver logo que há escolha, e é aí criada vazia (o Feedly guarda-a; o Inoreader não guarda pastas vazias, recebe-a no primeiro feed lá arrumado); renomeá-la também parte para a conta. Em «Mover para uma pasta», a conta aparece em pequeno sob cada pasta, em linhas mais apertadas."
    ),
    "2026-11-12|23:54|Flèche « descendre » : jusqu'au dernier article du flux" to ChangelogTranslation(
    "Seta «descer»: até ao último artigo do feed",
    "- A lista de artigos é paginada: a seta de baixo parava no último artigo carregado (200), e era preciso voltar a premê-la para cada página seguinte. Agora pede as páginas a descer e fica no último artigo do âmbito mostrado (pasta, feed, Favoritos, resultados de pesquisa). A paragem no último não lido continua a ser o primeiro toque, exceto quando já não segue nenhum artigo lido. Para cima nada muda: as páginas acrescentam-se por baixo, o topo da lista já é o mais recente."
    ),
    "2026-11-12|23:21|Durée d'historique : les articles plus vieux partent vraiment" to ChangelogTranslation(
    "Duração do histórico: os artigos mais antigos vão mesmo embora",
    "- «Duração do histórico fora dos favoritos» só limitava o que a sincronização trazia: um artigo já guardado ficava lá indefinidamente, só a quota por feed o fazia sair. A definição é agora um limite de retenção: a cada sincronização, os artigos mais antigos do que a janela são apagados da aplicação (favoritos e «ler mais tarde» conservados, como os artigos sem data). O texto de ajuda da definição di-lo."
    ),
    "2026-11-12|00:57|FreshRSS : serveur personnel pris en charge" to ChangelogTranslation(
    "FreshRSS: servidor pessoal suportado",
    "- Um terceiro agregador: o FreshRSS, auto-alojado. Liga-se pelo endereço do seu servidor, um identificador e uma palavra-passe (Contas → Ligar a um servidor FreshRSS), trocados pelo token da sua API Google Reader — que tem de estar ativa para o utilizador; a palavra-passe não é guardada. Todo o resto é comum com o Inoreader: pastas, subscrições, artigos, lido/não lido enviado, marcação em massa reversível, miniaturas e imagens, reconciliação, sessão expirada sinalizada com regresso a Contas. A estrela do PressIA escreve nos favoritos do servidor, e o ecrã Favoritos ganha o conjunto «Favoritos - FreshRSS». Um servidor sem certificado é introduzido com «http://» à frente do endereço."
    ),
    "2026-11-12|00:10|Recherche de l'écran À propos : termes surlignés" to ChangelogTranslation(
    "Pesquisa no ecrã Acerca: termos realçados",
    "- A pesquisa retém um tópico logo que o seu título ou o seu resumo contém o termo, e o termo fica agora realçado — todas as suas ocorrências, maiúsculas ignoradas. Vê-se portanto de relance porque está um tópico ali, a palavra aparecendo por vezes só no fim do parágrafo. O realce segue o tema e o fundo escolhido."
    ),
    "2026-11-12|00:02|Import et export OPML des flux locaux" to ChangelogTranslation(
    "Importação e exportação OPML dos feeds locais",
    "- O ecrã Cópia de segurança/Restauro importa e exporta um ficheiro OPML, o formato de troca das subscrições RSS (Feedly, Inoreader, FreshRSS). Cada feed do ficheiro torna-se um feed local, arrumado na sua pasta — criada se for preciso — e a sua primeira sincronização segue a importação. Um feed já subscrito — numa conta como em local, mesmo escrito de outra forma — é deixado como está e contado, pelo que reimportar a exportação de um serviço ligado não cria duplicados. A exportação escreve os feeds locais agrupados por pasta, com as entidades XML escapadas: as subscrições de uma conta não figuram lá, já que o serviço sabe exportá-las."
    ),
    "2026-11-11|23:36|Rappel de sauvegarde quand des réglages ont changé" to ChangelogTranslation(
    "Lembrete de cópia de segurança quando as definições mudaram",
    "- Um modal «Lembra-te de fazer uma cópia de segurança» aparece no arranque quando as definições mudaram desde a última exportação ou importação (na falta dela, desde a instalação), no máximo uma vez por mês. Uma instalação nova não mostra nada: o estado do primeiro arranque serve de referência, e o lembrete espera uma verdadeira modificação. A impressão digital das definições é própria do dispositivo (opções guardadas, sem os tokens nem o estado da sessão); exportar ou importar repõe a referência, por isso fazer uma cópia silencia o lembrete."
    ),
    "2026-11-11|23:05|Journal des modifications : en-tête allégé" to ChangelogTranslation(
    "Diário de alterações: cabeçalho mais leve",
    "- A página abre diretamente na contagem das alterações: o título, a versão instalada com a sua data de build e o lembrete «Toca no número de versão…» são retirados. A versão continua acessível onde se tocava nela (fundo do painel, ecrã Acerca), e a contagem das alterações está sempre no topo da página."
    ),
    "2026-11-11|23:05|Sauvegarde : un fichier d'un format plus récent est refusé" to ChangelogTranslation(
    "Cópia de segurança: um ficheiro de um formato mais recente é recusado",
    "- O ficheiro de cópia de segurança traz desde sempre a sua versão de formato («backupVersion»), mas ninguém a lia: uma versão antiga da aplicação restaurava um ficheiro recente em silêncio e a menos, as secções e as definições que não conhece sendo simplesmente ignoradas. O formato é agora verificado na abertura: para além do que esta versão sabe ler, a importação é recusada com uma mensagem clara em vez de ser aplicada em parte, e essa mensagem nomeia a versão que escreveu o ficheiro e a versão atual («cópia da versão 1.9 (formato 2); esta versão (1.6) não a sabe ler»). Um ficheiro sem este campo continua aceite (os anteriores ao versionamento valem a versão 1). A cópia automática, essa, simplesmente não é reimportada. Nada muda para os ficheiros no formato atual."
    ),
    "2026-11-11|23:05|Avertissements de compilation corrigés" to ChangelogTranslation(
    "Avisos de compilação corrigidos",
    "- Os trinta avisos do compilador são tratados: ícones movidos para as suas variantes «AutoMirrored» (seta de voltar, Readability, lista, anular, abrir num navegador, mover para uma pasta) — viram-se sozinhos na leitura da direita para a esquerda —, `KeyboardOptions` construído com `autoCorrectEnabled`, `LocalLifecycleOwner` lido de `lifecycle-runtime-compose` e opt-in declarado onde o código usa de propósito uma API experimental (cache em disco do Coil, `flatMapLatest`). Uma condição que se tornou sempre verdadeira no ecrã inteiro de vídeo é retirada. Nada muda no ecrã."
    ),
    "2026-11-11|23:05|Miniatures orphelines : nettoyage à chaque synchronisation" to ChangelogTranslation(
    "Miniaturas órfãs: limpeza a cada sincronização",
    "- Os ficheiros de `filesDir/thumbs` que nenhum artigo reclama (imagem do feed substituída, passagem de descarregamento interrompida, artigo retirado fora dos caminhos que já limpavam) acumulavam-se até ao próximo ultrapassar da quota. `gcThumbs()` passa agora no fim de cada sincronização, uma vez atualizada a tabela dos artigos, e o log diz quantos ficheiros removeu. Medido na primeira passagem: 10 ficheiros."
    ),
    "2026-11-11|23:05|Suppression d'un compte : ses favoris partent avec lui" to ChangelogTranslation(
    "Eliminação de uma conta: os seus favoritos vão com ela",
    "- Os artigos da tabela «Read later» de uma conta apagada mantinham a marcação do serviço: os de um feed ainda subscrito (outra conta, feed local) ficavam em «Todos os favoritos», e o conjunto do serviço desaparecia do seletor por falta de conta — deixavam por isso de ser alcançáveis em qualquer sítio. O apagar da conta apaga agora a marcação do seu serviço (`clearLaterOf`). Verificado numa cópia da base de dados: 20 favoritos → 18, os dois artigos Inoreader retirados."
    ),
    "2026-11-11|23:05|Miniatures : les images transparentes gardent leur PNG" to ChangelogTranslation(
    "Miniaturas: as imagens transparentes mantêm o seu PNG",
    "- Uma imagem cujos píxeis são mesmo transparentes (logótipos, ilustrações) é agora guardada em PNG em vez de ser achatada sobre fundo branco em JPEG; as outras ficam em JPEG — uma fotografia fornecida em PNG RGBA opaco pesaria dez vezes mais. As duas extensões convivem na cache (`<impressão>.jpg` ou `.png`): pesquisa e limpeza das órfãs conhecem as duas. Verificado no emulador com um logótipo transparente servido em local: miniatura «.png» de 264 bytes; um PNG opaco do mesmo lote fica em «.jpg»."
    ),
    "2026-11-11|23:05|Balayage d'un article à l'autre : la suite des voisins se charge au besoin" to ChangelogTranslation(
    "Deslize de um artigo para o outro: o resto dos vizinhos carrega-se quando é preciso",
    "- Os vizinhos do deslize paravam no 400.º artigo do âmbito quando a lista mostra até 2000: passado esse limite, o gesto anunciava «nenhum artigo mais antigo» e voltava à lista. Ao aproximar-se do fundo, o resto é pedido (mais 400 identificadores, a consulta só lê os identificadores) até ao limite da lista. Nada muda nos primeiros artigos."
    ),
    "2026-11-11|23:05|Liste d'articles paginée : plus de plafond à 2000" to ChangelogTranslation(
    "Lista de artigos paginada: fim do limite de 2000",
    "- A lista carrega agora 200 artigos e depois a página seguinte ao aproximar-se do fundo (feed principal como Favoritos), em vez de carregar tudo de uma vez até 2000. Uma grande biblioteca fica por isso em memória às fatias, e o deslize de um artigo para o outro continua tão longe quanto o âmbito vai. Mudar de feed, de filtro não lidos ou de conjunto de favoritos recomeça na primeira página."
    ),
    "2026-11-11|23:05|Vidéo : le lecteur ne se compose qu'à l'appui" to ChangelogTranslation(
    "Vídeo: o leitor só se compõe ao toque",
    "O bloco de vídeo seguia duas lógicas: a iframe do YouTube compunha logo o `YoutubePlayer` (com o seu próprio estado «reprodução iniciada» e o seu próprio cartaz), enquanto um ficheiro de media esperava pelo toque no `VideoPlayer`. O `VideoPlayer` leva agora o cartaz e o único estado de reprodução para os dois casos, e o `YoutubePlayer` só é composto — logo, a WebView e a página de integração só são criadas — depois de o bloco ser tocado. Um vídeo que ninguém vê já não carrega nada. O título sob o vídeo continua a aparecer antes do toque (abre o YouTube), e o seu pedido é o mesmo de antes."
    ),
    "2026-11-11|01:37|Balayages haut et bas dans un article : action réglable, navigation par défaut" to ChangelogTranslation(
    "Deslizes para cima e para baixo num artigo: ação configurável, navegação por predefinição",
    "- No fundo de um artigo, um deslize para cima abre o artigo mais antigo; no topo, um deslize para baixo abre o artigo mais recente. Noutro sítio, o gesto continua a fazer deslocar o artigo: só conta depois de atingir a margem.\n" +
        "- Estes dois sentidos configuram-se como os deslizes esquerda e direita (Definições → Num artigo): artigo mais antigo, artigo mais recente, Favoritos, Lido/não lido, Partilhar, Instapaper, Pesquisa ou Nenhum. Sem artigo vizinho nesse sentido, uma mensagem di-lo e o regresso leva à lista, como nos deslizes esquerda e direita."
    ),
    "2026-11-11|01:11|Images : menu d'appui long (copier l'image), zoom au double appui dans la visionneuse" to ChangelogTranslation(
    "Imagens: menu de toque longo (copiar a imagem), zoom com duplo toque no visualizador",
    "- Num artigo como na imagem aberta em ecrã inteiro, um toque longo numa imagem abre um menu: «Copiar a imagem», «Partilhar» e «Pesquisar na Internet» (Google Lens, que pesquisa a partir da imagem). «Copiar a imagem» põe a própria imagem na área de transferência, e «Partilhar» envia o ficheiro da imagem: cola-se ou envia-se como uma fotografia, sem passar pelo seu endereço. O toque simples continua a abrir a imagem em ecrã inteiro, e o duplo toque mantém a sua ação.\n" +
        "- Visualizador: o duplo toque faz zoom (2,5×), um segundo duplo toque reduz, e um duplo toque mantido e depois arrastado regula o zoom com o dedo enquanto não for largado. O deslocamento de uma imagem ampliada segue agora o dedo: era preciso puxar cinco vezes mais longe a 5× (medido: 300 px de dedo = 300 px de imagem)."
    ),
    "2026-11-11|00:14|Inoreader : tout marquer lu réversible, étoile = « Read later », Favoris par compte" to ChangelogTranslation(
    "Inoreader: marcar tudo como lido reversível, estrela = «Read later», Favoritos por conta",
    "- «Marcar tudo como lido» já não usa o «tudo como lido» da API do Inoreader: este último avança o limite do feed e o serviço recusa depois reabrir um artigo mais antigo, pelo que o anular só durava até à sincronização seguinte. Os artigos não lidos do âmbito são marcados como lidos no servidor aos lotes: «Anular» (pastilha em baixo ou seta da barra) reabre-os também do lado do Inoreader, e as etiquetas custam um pedido por página de fila em vez de um por artigo.\n" +
        "- Um artigo do Inoreader posto nos favoritos junta-se à tabela «Read later» da conta (a etiqueta «starred», que o site do Inoreader chama «Read later»); retirá-lo retira-o, e a tabela desce na sincronização. Uma estrela posta no site aparece por isso nos Favoritos, e vice-versa. Os favoritos dos feeds locais ficam locais.\n" +
        "- O filtro dos Favoritos distingue «Ler mais tarde - Feedly» e «Ler mais tarde - Inoreader»: cada tabela só mostra os artigos da sua conta, incluindo os de um feed cancelado. A entrada só aparece se a conta estiver ligada, e desligá-la repõe o filtro em «Todos os favoritos», que continua a ser a união das estrelas PressIA e das tabelas.\n" +
        "- A proveniência da tabela é guardada com o artigo (atualização da base de dados): a sincronização seguinte reimporta uma vez cada tabela para a pôr."
    ),
    "2026-11-10|14:14|Téléchargement des images : le compteur avance même quand une image échoue" to ChangelogTranslation(
    "Descarregamento das imagens: o contador avança mesmo quando uma imagem falha",
    "- Sincronização, etapa «Descarregamento das imagens… n/total»: o contador só avançava nas imagens bem-sucedidas. Ficava por isso preso no número de sucessos («42/78») enquanto as imagens restantes esgotavam o seu tempo limite (30 s cada, seis de cada vez) — a sincronização parecia bloqueada quando estava a avançar. Cada imagem terminada conta agora, falha incluída, e o contador chega sempre ao total; as imagens não recuperadas continuam a ser anunciadas no fim da sincronização, com o seu detalhe. Tempo limite apertado: 5 s quando a imagem não responde, 20 s no total quando responde mas desce devagar. O total, esse, é normal: conta as imagens (uma a duas por artigo), não os artigos."
    ),
    "2026-11-10|02:12|Délai de bascule réglable, progression des marquages groupés, version 1.x" to ChangelogTranslation(
    "Atraso de comutação configurável, progresso das marcações em grupo, versão 1.x",
    "- Modo automático: o atraso de comutação torna-se uma definição (1 a 20 s, 3 s por predefinição, em vez de 5 s fixos). Como o limiar, aplica-se logo que se modifica — o ouvinte do sensor só era registado uma vez e mantinha o valor antigo até reiniciar.\n" +
        "- Marcação em grupo que parte artigo por artigo (anular um «marcar tudo como lido», conta sem marcação em massa, favoritos excluídos): uma barra em baixo mostra o envio ao servidor logo a partir de 10 artigos, uma etapa por conta (Feedly, Inoreader). Não recomeça do zero se se anular durante o envio, e as marcações ainda não partidas são anuladas — o servidor nunca as vê.\n" +
        "- Versão: o número avança agora por versão menor (1.1, 1.2…) em vez do corretivo 1.0.x."
    ),
    "2026-11-10|00:55|Menu de sélection au bon endroit, recherche complète, échecs de synchro détaillés" to ChangelogTranslation(
    "Menu de seleção no sítio certo, pesquisa completa, falhas de sincronização detalhadas",
    "- Menu de seleção: distância constante de 40 dp do dedo, acima quando há espaço, senão abaixo — já não cobre a linha tocada. O Compose 1.7 fornece um retângulo de seleção deslocado ~65 dp para cima (medido no ecrã), daí um menu posto várias linhas demasiado acima.\n" +
        "- O mesmo menu (copiar, selecionar tudo, pesquisar, traduzir) serve também o Acerca e o diário de alterações, cujo texto fica selecionável.\n" +
        "- Pesquisa: os resultados chegam em páginas de 200 ao deslizar (a contagem mostra «200+» enquanto restarem); o estado (consulta, âmbito, opção) sobrevive à abertura de um artigo; escolher um âmbito fecha o painel e relança a pesquisa em curso; o olho anuncia «Só os não lidos» ou «Todos os resultados»; depois de uma marcação em grupo, «anular» continua visível mesmo quando os lidos estão ocultos e restabelece a lista.\n" +
        "- Fim da sincronização: uma falha por conta (sessão expirada, quota, rede) é conservada e nomeada, e o botão «Ver o detalhe» abre um modal que lista as contas em falha e as imagens não recuperadas.\n" +
        "- Cabeçalho do artigo: a conta (Feedly, Inoreader, Local) é mostrada ao lado do nome do feed, em cinzento escuro — o nome do feed fica na cor primária.\n" +
        "- Miniatura do artigo: é retida a primeira imagem anexada (ganhava a última, ao contrário do feed).\n" +
        "- Deslize do artigo: a lista dos vizinhos está limitada a 400 identificadores, como os artigos colantes da sessão.\n" +
        "- O WorkManager é retirado: nada planeia já a sincronização (só corre com a aplicação aberta)."
    ),
    "2026-11-09|00:05|Feedly sans plafond, images par priorité, extraction neutre" to ChangelogTranslation(
    "Feedly sem limite, imagens por prioridade, extração neutra",
    "- Feedly «marcar tudo como lido»: a enumeração dos não lidos vai até ao esgotamento (fim do limite de 5000) — um feed ou a conta inteira para lá disso deixava os mais antigos não lidos no servidor, reabertos na sincronização seguinte.\n" +
        "- Imagens: a fila segue a prioridade — artigo mais recente primeiro, a sua miniatura e depois as imagens do seu corpo — em vez de todas as miniaturas e depois todos os corpos.\n" +
        "- Extração Readability: acabou o cabeçalho Referer «google.com» (não tinha qualquer motivo); o título do YouTube (oEmbed) passa pelo cliente partilhado, com um tempo limite total em vez de nenhum.\n" +
        "- Feedly: o identificador da conta é posto em cache por token, já não num campo único que nunca era preenchido e teria misturado duas contas."
    ),
    "2026-11-08|23:36|Images : détail des échecs, SVG, plafond de taille" to ChangelogTranslation(
    "Imagens: detalhe das falhas, SVG, limite de tamanho",
    "- Fim da sincronização: «Imagens não obtidas: 3 imagens» com um botão «Ver o detalhe» — feed, artigo, causa e endereço de cada imagem, lista deslizante com o seu indicador; tocar num endereço copia-o (e a janela confirma-o). O banner fica 5 s quando tem este botão.\n" +
        "- Causa de cada falha: código HTTP, tempo esgotado, anfitrião não encontrado, ligação cortada, imagem demasiado pesada, imagem vazia ou ilegível.\n" +
        "- Os SVG são suportados: miniaturas, imagens do corpo e favicons.\n" +
        "- Limite de 10 MB em qualquer imagem (o corpo incluído) e tempo total de 30 s: os originais de 30 MB servidos por alguns CDN são cortados e anunciados como «imagem demasiado pesada» em vez de acabarem em «tempo esgotado»."
    ),
    "2026-11-08|11:15|Inoreader : « tout marquer lu », jeton de renouvellement, À propos" to ChangelogTranslation(
    "Inoreader: «marcar tudo como lido», token de renovação, Acerca",
    "- «Marcar tudo como lido» passa agora pelo botão do site: marcação em massa do lado do Inoreader, um pedido por feed, a conta inteira para a vista «Todos os artigos» — o servidor fica logo atualizado.\n" +
        "- Renovação do token OAuth: o token de renovação devolvido pelo Inoreader é sempre retomado; sem novo token, o antigo continua válido (RFC 6749).\n" +
        "- Acerca: o Inoreader aparece na apresentação e nas funcionalidades (marcação em bloco, estado lido/não lido) com o seu limite — anular uma marcação em bloco fica local, o site não reabre um artigo mais antigo."
    ),
    "2026-11-08|10:30|Nommage des APK : PressIA-<version>-<type>-<date>.apk" to ChangelogTranslation(
    "Nome dos APK: PressIA-<version>-<type>-<date>.apk",
    "Os APK de debug e release têm agora um nome explícito que inclui o número de versão, o tipo (debug/release) e a data da build (ex.: PressIA-1.0.49-release-20261108.apk). Implementado com a tarefa renameApks ligada a assemble* em build.gradle.kts."
    ),
    "2026-11-08|01:37|Thème auto sur la lumière, Réglages réorganisés, action Recherche, compte dans les menus" to ChangelogTranslation(
    "Tema automático pela luz, Definições reorganizadas, ação Pesquisar, conta nos menus",
    "- Modo automático: com um sensor de luminosidade, o tema segue a luz ambiente em relação a um limiar ajustável (Definições → Ecrã, 1 lux por predefinição, cursor 0–200 lux com a luminosidade atual mostrada em direto): a esse valor ou menos, escuro; acima, claro. Começa escuro enquanto o sensor não falou, a primeira leitura aplica-se logo no arranque, e as alterações seguintes esperam 5 segundos de condições estáveis nos dois sentidos — passagem a escuro como regresso a claro. Sem sensor, aplica-se o tema do sistema como antes.\n" +
        "- Definições: dois blocos nítidos, «Listas de artigos» e «Num artigo» — os ícones de ação do ecrã do artigo passam para o segundo.\n" +
        "- Ação «Pesquisar» em todo o lado onde se escolhe uma ação (botão de atalho, deslizamentos, duplo toque, varrimentos); abre a pesquisa no feed do artigo, e o ícone Pesquisar é adicionado ao topo dos ícones de ação predefinidos.\n" +
        "- Menu de toque longo de uma pasta, de um feed ou de um artigo: entrada «Pesquisar» com o âmbito da linha; as entradas do menu do artigo têm o seu ícone (lupa, setas cima/baixo).\n" +
        "- A conta do feed (ou «Local») aparece no topo destes menus e, no artigo, colada ao nome do feed com « - », mesmo tipo de letra e mesma cor («Mediapart - Feedly») — só quando coexistem várias contas ou feeds locais; caso contrário, a menção fica escondida."
    ),
    "2026-11-08|00:24|Images : délai réseau ramené à 10 secondes" to ChangelogTranslation(
    "Imagens: tempo limite de rede reduzido para 10 segundos",
    "Os downloads de imagens esperavam até 30 s (duração total) antes de desistir: uma única imagem morta prendia a passagem e a sincronização. Tanto as miniaturas (`ThumbStore`) como as imagens do corpo e os favicons (cliente OkHttp do Coil) estão agora limitados a 10 s na ligação, na leitura e no total; uma imagem que não responde é contada como falha e o seu feed é nomeado na mensagem final."
    ),
    "2026-11-08|00:15|Images en timeout : les flux concernés sont nommés, la synchro reste réussie" to ChangelogTranslation(
    "Imagens com tempo esgotado: os feeds em causa são nomeados, a sincronização continua bem-sucedida",
    "Uma imagem que não chega (tempo esgotado, 404…) já não faz a sincronização passar por falha: com os artigos e o resto tratados, a hora da última sincronização é atualizada normalmente, e a mensagem final nomeia os feeds a que falta uma imagem («Imagens não obtidas: FrAndroid, …», quatro nomes depois «e N outros feeds»). A própria passagem de imagens é não bloqueante: um erro inesperado é sinalizado sem interromper a sincronização."
    ),
    "2026-11-07|23:31|Vue liste : le bouton de raccourci reste à droite sur un article sans image" to ChangelogTranslation(
    "Vista de lista: o botão de atalho fica à direita num artigo sem imagem",
    "Num artigo sem imagem, a vista de lista deslocava o círculo lido/não lido para o lugar da imagem e retirava o botão de atalho do bordo direito. O espaço vazio mostra agora o favicon do feed (como as vistas cartão e compacta) e o botão de atalho mantém a posição à direita, qualquer que seja a definição (lido/não lido, favoritos, partilha, Instapaper)."
    ),
    "2026-11-07|23:15|Réglages encadrés et note replacée ; la recherche suit la vue des articles" to ChangelogTranslation(
    "Definições com moldura e nota reposicionada; a pesquisa segue a vista dos artigos",
    "- Cada definição está agora numa moldura fina, com a sua etiqueta, a sua opção e a sua explicação: a página lê-se de um relance, sem confundir um interruptor com o parágrafo ao lado.\n" +
        "- A nota «Um único ajuste de volume…» abria o meio dos interruptores de sincronização; subiu para baixo do título da sua secção, onde anuncia o volume e a frequência que se ajustam mais abaixo.\n" +
        "- Os resultados da Pesquisa seguem a vista escolhida nas Definições (compacta, lista, cartão, magazine) em vez de estarem sempre em lista."
    ),
    "2026-11-07|22:56|Liste d'articles : plus de fermeture sur un article au corps énorme (CursorWindow)" to ChangelogTranslation(
    "Lista de artigos: fim do fecho num artigo com corpo enorme (CursorWindow)",
    "O Android lê os resultados SQLite por janelas de cerca de 2 MB: um único artigo cujo HTML ultrapassava esse tamanho tornava toda a consulta ilegível — «Couldn't read row 54, col 0 from CursorWindow» — e a aplicação fechava-se ao mostrar a lista. O HTML está agora limitado a 300 000 caracteres na escrita (corpo do feed como extração Readability), e uma migração corta uma vez os corpos já guardados, para os telefones já afetados."
    ),
    "2026-11-07|22:44|Un flux local déjà abonné est reconnu quelle que soit l'écriture de l'URL" to ChangelogTranslation(
    "Um feed local já subscrito é reconhecido seja qual for a grafia do URL",
    "A comparação era feita sobre o URL exato: o mesmo endereço introduzido com «http://» em vez de «https://», com ou sem «www.», com uma barra final a mais ou com maiúsculas diferentes, era aceite como novo feed — duas linhas para um só feed, dois downloads e artigos duplicados nas listas. A chave de comparação (feedUrlKey) ignora o esquema, o «www.» inicial, as barras finais e as maiúsculas: «HTTP://MiniMachines.NET/Feed/» e «https://www.minimachines.net/feed» são o mesmo feed. A porta, o caminho e os parâmetros ficam na chave (em minúsculas): dois feeds distintos do mesmo anfitrião continuam separados."
    ),
    "2026-11-07|22:27|Ajout d'un flux local dans un dossier fusionné : plus de plantage" to ChangelogTranslation(
    "Adição de um feed local numa pasta fundida: fim do fecho inesperado",
    "A adição escrevia a pasta escolhida tal como estava em subscriptions.categoryId, quando uma pasta fundida não tem identificador na base de dados («merged:informatique»): a chave estrangeira recusava a escrita e a aplicação fechava-se (SQLiteConstraintException). A adição passa agora pelo deslocamento comum (moveFeedsToFolder), que encontra a pasta real do feed e a cria localmente se existir só numa conta; um identificador entretanto desconhecido simplesmente já não faz nada em vez de rebentar a base de dados."
    ),
    "2026-11-07|21:34|Accueil : espace sous le dernier flux ; flux local déjà abonné ; synchro locale nommée" to ChangelogTranslation(
    "Início: espaço sob o último feed; feed local já subscrito; sincronização local nomeada",
    "- Início: 72 dp de margem em baixo da lista, o último feed já não passa sob os botões cima/baixo.\n" +
        "- Adição de um feed local: um URL já subscrito já não faz nada (nem deslocação de pasta, nem ressincronização) e diz-o (toast em Contas, mensagem sob o campo).\n" +
        "- Sincronização dos feeds locais: o banner nomeia o feed recebido à medida («Receção dos artigos… (feeds locais 2/3: MiniMachines.net)») e mostra o número de imagens descarregadas, como para os agregadores.\n" +
        "- AGENTS.md: caminho do JDK 17 completo (a cópia 17.0.20.1 já não tem javac)."
    ),
    "2026-11-07|16:15|Marquer lu : la file montante se vide enfin (réponses texte d'Inoreader)" to ChangelogTranslation(
    "Marcar como lido: a fila ascendente esvazia-se finalmente (respostas de texto do Inoreader)",
    "Os dois pedidos do Inoreader que respondem em texto simples — edit-tag («OK») e o token CSRF — estavam declarados como String, logo entregues ao conversor JSON: cada envio de um lido falhava com JsonDecodingException mesmo que o servidor tivesse aplicado a marcação. A linha ficava na fila, repetida a cada sincronização sem nunca terminar, e o lido local era reposto pela sincronização seguinte. O edit-tag já não devolve nada (Unit) e o token CSRF é lido em texto; uma falha de envio passa a ser registada em vez de ficar muda. Constatado em direto numa sessão cookie do Inoreader."
    ),
    "2026-11-07|00:21|Dossiers et date de synchro perdus à chaque relance (copie automatique)" to ChangelogTranslation(
    "Pastas e data de sincronização perdidas a cada relançamento (cópia automática)",
    "A cópia automática era reimportada a cada arranque assim que não se tinha nem feeds locais nem favoritos — caso de uma conta Feedly sozinha. Como só contém as pastas locais, cada feed da conta perdia a sua pasta (caíam todos em «Feeds sem pasta») e a data da última sincronização voltava a «Nunca sincronizado»; a sincronização seguinte repunha-os. Já só é reimportada quando a base de dados está mesmo vazia (nenhuma subscrição, nenhum favorito), e o ficheiro já só contém os feeds locais."
    ),
    "2026-11-06|23:46|À propos à jour, journal plus large" to ChangelogTranslation(
    "Acerca atualizado, diário mais largo",
    "O ecrã Acerca credita o DeepSeek 4.1 Flash e indica Android 8.0 (API 26) como mínimo. O resumo «Funcionalidades e regras» foi revisto e completado: sincronização à frequência definida enquanto a aplicação está aberta, formatação e tabelas do artigo, vídeos YouTube e iframes não vídeo, varrimento que segue a lista de onde se vem (Favoritos, Pesquisa, Duplicados), regra Feedly dos 31 dias, cópia de segurança Google, estatísticas, credenciais Inoreader e feeds locais em HTTP. No diário de alterações, o número de mudanças por versão desaparece e a coluna da data estreita-se em favor do texto."
    ),
    "2026-11-06|23:31|Compose 1.7.8 et Material3 1.3.2 (plafond du SDK 34)" to ChangelogTranslation(
    "Compose 1.7.8 e Material3 1.3.2 (teto do SDK 34)",
    "O Compose passa de 1.7.4 para 1.7.8 (BOM 2025.03.01) e o Material3 de 1.3.1 para 1.3.2, os ícones Material seguem em 1.7.8 (última versão publicada). É o máximo compatível com compileSdk 34: o Compose 1.8 exige o SDK 35, o Compose 1.12 o SDK 37 e o AGP 9.1. Kotlin, AGP, Gradle e targetSdk ficam inalterados, daí nenhuma mudança de comportamento esperada."
    ),
    "2026-11-06|22:58|File montante vidée jusqu'au bout, balayage Recherche et Doublons, plafonds" to ChangelogTranslation(
    "Fila ascendente esvaziada até ao fim, varrimento Pesquisa e Duplicados, limites",
    "A fila das modificações pendentes já não tem limite de páginas: é empurrada até estar vazia (uma grande marcação em bloco já não fica a três quartos em espera). O varrimento de um artigo aberto a partir da Pesquisa ou dos Duplicados segue agora a lista do ecrã, como os Favoritos. Os títulos dos vídeos YouTube são guardados numa cache limitada (200) em vez de se acumularem. Um feed ou uma página cujo tamanho anunciado ultrapassa o limite é recusado ainda antes de ser descarregado. O diário de alterações já só é construído na abertura da sua página."
    ),
    "2026-11-06|22:18|Sauvegarde Google des données locales, balayage des favoris et nettoyages" to ChangelogTranslation(
    "Cópia de segurança Google dos dados locais, varrimento dos favoritos e limpezas",
    "A cópia de segurança Google guarda os tokens das contas mas já não o conteúdo dos artigos: a base de dados (HTML) e as miniaturas são excluídas, senão os 25 MB de quota faziam falhar a cópia inteira. Os feeds RSS locais, os favoritos PressIA e os lidos desses feeds são recopiados para um pequeno ficheiro (files/sauvegarde-auto.json), reescrito a cada passagem para segundo plano e após cada sincronização, depois reimportado na primeira abertura após um restauro; as proteções de sincronização da antiga base de dados são repostas a zero, senão a primeira passagem era considerada «recente» e saltada. O varrimento de um artigo aberto a partir dos Favoritos segue agora a lista dos favoritos (voltava atrás em vez de passar ao favorito seguinte). Limpezas: dois hooks JavaScript mortos do leitor YouTube, quatro métodos DAO sem chamadores, três dependências Paging inutilizadas, identificador impossível para a pasta vazia (NUL em vez de string vazia), e readCapped movido para data/Bytes.kt. O restauro de um grande conjunto de favoritos é dividido em pacotes de 500 (limite de variáveis SQLite dos Android antigos)."
    ),
    "2026-11-06|19:37|Texte barré des articles" to ChangelogTranslation(
    "Texto riscado dos artigos",
    "O texto riscado mostra-se como tal: etiquetas <s>, <del> e <strike> dos feeds, e estilo em linha line-through. Os dois traços (sublinhado e riscado) combinam-se no mesmo trecho."
    ),
    "2026-11-06|19:25|Soulignement des articles" to ChangelogTranslation(
    "Sublinhado dos artigos",
    "O texto sublinhado mostra-se como tal: etiquetas <u> e <ins> dos feeds, e estilo em linha text-decoration: underline. A formatação não corta a frase: é um trecho do texto, como o negrito e o itálico."
    ),
    "2026-11-06|10:44|Iframe non vidéo, tableaux lisibles et surlignage" to ChangelogTranslation(
    "Iframe não vídeo, tabelas legíveis e realce",
    "Um iframe de um artigo já não é tomado por um vídeo: só o YouTube, Vimeo, Dailymotion e Twitch dão um leitor, os outros (mapa de outro artigo, formulário, comentários) aparecem como ligação. Uma tabela tem agora uma linha de cabeçalho com fundo mais marcado e linhas de fundo alternado. O realce dos artigos (etiqueta <mark>) é desenhado com a cor do tema."
    ),
    "2026-11-06|08:04|Balises HTML des articles, extraction Next et échec Readability" to ChangelogTranslation(
    "Etiquetas HTML dos artigos, extração Next e falha Readability",
    "O HTML do feed é melhor apresentado: títulos (h1 a h6), negrito, itálico, listas com marcas, citações e legendas de imagem têm o seu estilo. Uma tabela perdia-se por completo; agora aparece em linhas e colunas, cabeçalho incluído. O Readability extrai o corpo dos artigos do Next sem lá misturar os comentários. E quando a extração falha, o artigo continua mostrado na sua versão do feed RSS com uma mensagem que explica porquê (proteção do site ou página inacessível) - em vez de substituir o texto por um extrato truncado, e libertando o alfinete Readability."
    ),
    "2026-11-05|09:53|Plafond de taille pour les flux et les pages d'articles" to ChangelogTranslation(
    "Limite de tamanho para os feeds e as páginas dos artigos",
    "Os corpos dos feeds e as páginas dos artigos iam inteiros para memória, sem limite: oito feeds interrogados em paralelo, um servidor que responde um arquivo ou um corpo sem fim, e a sincronização morria em OutOfMemory. Aplica-se agora o mesmo limite de uma miniatura - 5 MB para um feed, 8 MB para uma página de artigo - e uma ultrapassagem é uma falha de obtenção, registada para o feed local em causa."
    ),
    "2026-11-05|08:42|Minuterie de synchronisation au premier plan" to ChangelogTranslation(
    "Temporizador de sincronização em primeiro plano",
    "O regresso a primeiro plano ressincronizava, mas uma aplicação deixada aberta no mesmo ecrã nunca se ressincronizava também: faltava o temporizador. Enquanto o ecrã está visível, um ciclo dorme até ao prazo da definição «Frequência de sincronização» e passa depois pela mesma porta (opção, fontes e frescura reverificadas), e espera o fim da passagem. Pára quando a aplicação passa para segundo plano; frequência «manual»: não sincroniza mas fica à escuta de uma mudança de definição. Uma tentativa falhada não é repetida a cada minuto."
    ),
    "2026-11-05|08:11|Synchronisation au retour dans l'application" to ChangelogTranslation(
    "Sincronização no regresso à aplicação",
    "A sincronização automática só partia na criação da atividade: uma aplicação deixada em segundo plano e depois reaberta (processo ainda vivo) nunca ressincronizava, e «Última sincronização» podia datar da véspera apesar de uma definição a dez minutos. Cada regresso a primeiro plano passa agora pela mesma porta — opção e janela de frescura reverificadas — e não anula uma sincronização já em curso."
    ),
    "2026-11-05|00:55|Vidéo : un seul lecteur, celui du site ; le retour fonctionne" to ChangelogTranslation(
    "Vídeo: um só leitor, o do site; o Voltar funciona",
    "A definição «Vídeos do YouTube» desaparece, e com ela o leitor caseiro: o vídeo vê-se agora na página de incorporação do YouTube, com os seus próprios comandos (reprodução, barra de avanço, qualidade, legendas) — e já não se põe em pausa sozinho poucos segundos após o início, o que fazia a página de visionamento (o seu leitor julga-se invisível). Outra correção: quando o vídeo estava a dar, o toque em Voltar era consumido antes da aplicação — já não saía do artigo, e até parava a reprodução à passagem. A tecla é agora devolvida à aplicação, em ecrã inteiro como no artigo: primeiro fecha-se o ecrã inteiro, depois sai-se do artigo."
    ),
    "2026-11-04|08:58|Statistiques indexées, rafraîchissement allégé" to ChangelogTranslation(
    "Estatísticas indexadas, atualização mais leve",
    "«Passados a lido sem abrir» procurava, para cada artigo lido, um evento de leitura: a subconsulta varria toda a tabela de eventos, uma vez por artigo. As colunas articles.readAt, reading_events.articleId e reading_events.openedAt estão indexadas (base de dados 6 → 7). E cada atualização carregava 2000 artigos completos, HTML incluído, para só guardar os identificadores do varrimento: uma consulta de identificadores apenas fornece-os."
    ),
    "2026-11-04|08:06|Inoreader, doublons et comptes parallèles : requêtes et verrous" to ChangelogTranslation(
    "Inoreader, duplicados e contas paralelas: pedidos e bloqueios",
    "«Marcar tudo como lido» no Inoreader pedia o token CSRF artigo por artigo, ou seja, dois pedidos HTTP por artigo: agora é pedido uma vez para o ciclo. «Marcar como lidos todos os duplicados» esvaziava a fila de sincronização uma vez por duplicado; um único envio em bloco esvazia-a uma vez. Por fim, contas sincronizadas em paralelo perdiam preferências (sessões expiradas, totais de reconciliação): estas tabelas JSON do DataStore passam a modificar-se sob bloqueio."
    ),
    "2026-11-04|01:43|Dossier vide : plus aucun article ; articles collants bornés" to ChangelogTranslation(
    "Pasta vazia: nenhum artigo; artigos colados limitados",
    "Uma pasta sem feeds mostrava todos os artigos da aplicação: a consulta tomava «pasta vazia» por «nenhuma pasta». Agora já não mostra nada, e «marcar tudo como lido» já lá não marca a conta inteira (mesma confusão). Por outro lado, os artigos mantidos visíveis após a leitura durante a sessão acumulavam-se sem limite, cada um ligado um a um na consulta: a lista está limitada a 400, os mais recentes mantidos."
    ),
    "2026-11-04|01:27|Sélection : chercher et traduire ; Feedly garde ses non-lus" to ChangelogTranslation(
    "Seleção: pesquisar e traduzir; o Feedly guarda os seus não lidos",
    "O menu de seleção de um artigo oferecia «Copiar» e «Selecionar tudo»; acrescenta «Pesquisar na Internet» e «Traduzir», que abrem o navegador no texto selecionado. O Compose não entrega a seleção a este menu: as duas ações fazem-na copiar, depois releem a área de transferência (o texto é portanto copiado à passagem). Do lado das definições, uma opção «Feedly: manter não lido além de 31 dias», ativa por predefinição, impede as sincronizações de fechar os artigos que o Feedly marca lidos de si mesmo passado esse prazo: o seu estado não lido é conservado."
    ),
    "2026-11-03|00:04|Retour sur un article : c'est bien celui qu'on avait laissé" to ChangelogTranslation(
    "Ao voltar a um artigo: é mesmo o que tinhas deixado",
    "O artigo mostrado era um valor único da aplicação, reescrito a cada abertura: após um desvio pelos Favoritos (ou pela Pesquisa), voltar ao artigo aberto antes devolvia o que se tinha acabado de abrir a partir dos Favoritos. Cada entrada de navegação transporta agora o seu próprio artigo, incluindo o alcançado pelo varrimento horizontal: o regresso devolve exatamente o artigo deixado nesse ponto. A correção anterior continua válida (regresso dos Favoritos à página de onde se vinha)."
    ),
    "2026-11-02|23:48|Retour depuis Favoris : l'article ne se rouvre plus" to ChangelogTranslation(
    "Regresso dos Favoritos: o artigo já não se reabre",
    "A partir dos Favoritos, abrir um artigo e voltar à lista deixava o artigo como «última página de conteúdo»: o regresso seguinte, em vez de devolver a página de onde se vinha, retirava para um destino desaparecido e depois recriava-o — o artigo reabria-se. O destino do regresso é agora lido na pilha de navegação (a primeira página de conteúdo realmente situada sob o ecrã utilitário), a memória da última página servindo só de recurso. Abrir os Favoritos a partir de um artigo lá volta sempre, como antes."
    ),
    "2026-11-02|23:14|Liste : le bouton haut remonte d'un trait" to ChangelogTranslation(
    "Lista: o botão para cima sobe de uma vez",
    "Numa lista muito longa, o botão «voltar ao topo» avançava por etapas: cada salto reestimava a altura das linhas e relançava a animação, pelo que a corrida durava dezenas de segundos e acabava artigo a artigo. A subida é agora um deslizamento contínuo, à velocidade máxima que a lista consegue compor, limitada no tempo: bastam poucas imagens seja qual for o número de artigos, depois a lista assenta exatamente no topo. As três listas (artigos, vista magazine, subscrições) beneficiam disso."
    ),
    "2026-11-02|22:53|Favoris : un article lu depuis la liste ne s'y invite plus" to ChangelogTranslation(
    "Favoritos: um artigo lido a partir da lista já não se lá convida",
    "A lista «colada» mantém visíveis os artigos passados a lidos durante a sessão, para não desaparecerem debaixo do dedo. Essa cortesia ignorava o âmbito: o artigo aberto a partir de «Todos os artigos» reaparecia portanto no topo dos Favoritos mesmo lá não estando com estrela. Os artigos retidos só ficam dispensados do filtro «apenas não lidos»: o feed mostrado e o conjunto dos favoritos também se lhes aplicam."
    ),
    "2026-11-01|16:31|Liste : l'appui long ne fait plus sauter la vue" to ChangelogTranslation(
    "Lista: o toque longo já não faz saltar a vista",
    "O menu de toque longo («marcar como lidos os mais recentes / mais antigos») escrevia na base de dados ANTES de devolver os artigos «colados». Sob o filtro «apenas não lidos» (predefinição), a lista reativa retirava-os portanto durante uma emissão, e depois voltava a mostrá-los: as linhas desapareciam e voltavam, e o deslizamento saltava de posição em vez de ficar no artigo que se estava a ver. Os identificadores são agora adicionados aos artigos «colados» antes da escrita, como numa simples leitura: ficam no lugar, simplesmente esbatidos."
    ),
    "2026-11-01|02:00|Vidéo YouTube : bouton plein écran à deux icônes" to ChangelogTranslation(
    "Vídeo YouTube: botão de ecrã inteiro com dois ícones",
    "O botão de ecrã inteiro da barra do leitor não se distinguia de um canto da imagem: um quadrado vazio, apenas mais claro em ecrã inteiro, e os comandos do site (CC, roda, ⤢, avanço) apareciam sobre os nossos no mesmo canto assim que o vídeo era suficientemente grande — daí toques que reduziam o vídeo em vez de o pôr em pausa, e outros que o repunham. O botão tem agora os dois ícones da aplicação (aumentar / reduzir) e fica vermelho em ecrã inteiro, os comandos do YouTube estão escondidos, e o mini-leitor do site já não se instala. De passagem, a reprodução e a paragem passam pela API do leitor YouTube (como os seus botões): já não provocam um recarregamento do vídeo, e o ícone reproduzir/pausa segue o estado real do leitor."
    ),
    "2026-10-31|10:42|Vidéo YouTube : interface au choix, plein écran natif" to ChangelogTranslation(
    "Vídeo YouTube: interface à escolha, ecrã inteiro nativo",
    "Uma definição «Vídeos do YouTube» escolhe a apresentação do leitor: «Controlos PressIA» (predefinição) mantém a página de visionamento, onde o YouTube oferece um leitor sem comandos e onde a imagem é composta de forma fiável — a aplicação põe os seus (reproduzir/pausa, ±10 s, barra, som, velocidades, repetição); «Interface YouTube» carrega a página de incorporação com um User-Agent de navegador, e o YouTube mostra então os seus próprios controlos, que são botões reais. O ecrã inteiro é agora o da aplicação: a vista é deslocada para toda a janela, na horizontal, sem recarregar a página — portanto sem relançar o vídeo —, e ✕ (ou Voltar) repõe-na no lugar. Em modo PressIA, uma proteção impede o YouTube de anular a reprodução no regresso do ecrã inteiro: ignorava cada retoma, o vídeo ficava bloqueado em pausa."
    ),
    "2026-10-31|04:17|Article : liens dans le texte, texte sélectionnable" to ChangelogTranslation(
    "Artigo: ligações no texto, texto selecionável",
    "Uma ligação do corpo do artigo passava à linha: formava um bloco à parte no meio de uma frase. Um contentor (p, li, título, citação) é agora composto de um só bloco, sendo as suas ligações apenas trechos clicáveis — cor dominante, sublinhadas — cujo toque abre o navegador. Só uma ligação fora de qualquer parágrafo permanece um bloco à parte. De passagem, o texto em linha (negrito, itálico, span) já não se perde: não era nem texto, nem ligação, nem media, e desaparecia do parágrafo. O texto do artigo é além disso selecionável (toque longo): pegas e «Copiar / Selecionar tudo», sem atrapalhar o varrimento de um artigo para o outro."
    ),
    "2026-10-27|20:50|Vidéo YouTube : des contrôles qui répondent" to ChangelogTranslation(
    "Vídeo YouTube: controlos que respondem",
    "Os controlos do leitor móvel do YouTube são pintados num canvas: pausa, definições e barra de avanço ficavam sem efeito, qualquer que fosse o local tocado. O leitor recebe agora os seus próprios controlos, como elementos reais da página: um toque na imagem põe em pausa ou retoma, um duplo toque à esquerda/direita recua ou avança 10 s, e uma barra em baixo dá reproduzir/pausa, tempo decorrido e duração, avanço (toque e deslize), som e definições. O menu das definições propõe a velocidade de reprodução (0,5× a 2×) e a reprodução em ciclo. O som mantém-se ativo mesmo quando o leitor o corta de si mesmo, exceto se o cortares a partir da barra."
    ),
    "2026-10-27|19:56|Vidéo YouTube : la barre d'avancée avance vraiment" to ChangelogTranslation(
    "Vídeo YouTube: a barra de avanço avança mesmo",
    "No leitor móvel, a barra de avanço é pintada num canvas: nenhum toque nem deslize produzia uma procura (no máximo a imagem do tempo visado, depois a reprodução retomava no tempo anterior), e o documento não contém qualquer elemento de barra para tornar clicável. Uma barra própria do leitor é portanto injetada na página: recebe os gestos diretamente (e não o navegador, que anulava o gesto com um `pointercancel` logo após alguns píxeis de curso) e desloca `video.currentTime`. O bloco de vídeo já não é pintado de preto antes de ter o seu tamanho — fim do quadro negro em todo o ecrã ao tocar — e um dedo pousado num leitor já não é tomado por um varrimento de artigo."
    ),
    "2026-10-27|12:45|Démarrage : le filtre « non-lus seuls » ne peut plus planter" to ChangelogTranslation(
    "Arranque: o filtro «apenas não lidos» já não pode falhar",
    "A definição do filtro era lida no construtor do ViewModel: quando o DataStore responde sem suspender (preferências já em memória), a atribuição caía durante a construção, antes de o estado Compose existir — NullPointerException no arranque. A propriedade está declarada antes do bloco de inicialização, e a leitura de arranque é agora planeada em `Dispatchers.Main` sem `.immediate`: executa-se após o construtor, qualquer que seja a ordem das declarações. `loaded`, atribuído pelo primeiro preenchimento, subiu da mesma forma."
    ),
    "2026-10-27|08:39|Vidéo : plus de lecture à l'ouverture de l'article" to ChangelogTranslation(
    "Vídeo: fim da reprodução na abertura do artigo",
    "O leitor YouTube integrado arrancava sozinho: a página de visionamento lança-se por si uma vez carregada, e a WebView era criada logo na visualização do artigo — o som partia antes de qualquer gesto. Nada é agora carregado sem toque: o bloco mostra a capa do vídeo, e é o toque que abre o leitor. O tempo limite de socorro (20 s) já só corre a partir desse toque, senão teria declarado a falha enquanto a capa ainda estava à vista. Capa e botão são agora um só componente, partilhado pelo leitor YouTube, pelo vídeo `<video>` e pelo recurso «abrir no YouTube»."
    ),
    "2026-10-26|00:55|YouTube : l'image revient ; lecteur natif corrigé" to ChangelogTranslation(
    "YouTube: a imagem volta; leitor nativo corrigido",
    "O leitor YouTube integrado mostrava o som sem a imagem: a página de incorporação (`youtube.com/embed/…`) alimenta bem o descodificador de vídeo, mas nenhuma imagem chega ao ecrã — enquanto a página de visionamento (`m.youtube.com/watch`), documento de primeiro nível, apresenta o vídeo normalmente na mesma WebView. É também o que faz o toque no título da incorporação, e é o que funcionava. O leitor carrega portanto a página de visionamento, vestida com uma folha de estilo injetada que esconde o cabeçalho e os conteúdos acessórios e fixa o leitor no topo: o bloco 16/9 só mostra o vídeo. A leitura do erro na página, que fazia passar à capa, desaparece (acionava-se indevidamente e abria a aplicação YouTube). Por fim, o leitor `<video>` nativo arrancava antes da sua preparação — portanto nunca: lança a reprodução em `onPrepared`, e já não é criado fora da janela."
    ),
    "2026-10-26|00:32|Article : barre de défilement ; journal : barre plus fine" to ChangelogTranslation(
    "Artigo: barra de deslizamento; diário: barra mais fina",
    "O ecrã do artigo desenha finalmente uma barra de deslizamento no bordo direito: um cursor cujo comprimento é a parte visível do artigo e a posição o avanço (calculados na fase de desenho, um deslize não recompõe nada). Largura 3 dp, na margem de 16 dp do texto; comprimento mínimo 36 dp para ficar visível num artigo muito longo; nada é desenhado quando o texto cabe no ecrã, nem durante um varrimento (o ícone do gesto ocupa esse bordo). A do diário passa de 6 dp para 3 dp, para o mesmo marco discreto."
    ),
    "2026-10-26|00:16|Démarrage : plus de plantage du filtre « non-lus seuls »" to ChangelogTranslation(
    "Arranque: fim do crash com o filtro «não lidos»",
    "O ViewModel atribuía o filtro lido/não lido antes de o seu estado Compose ser criado: quando as preferências já estavam em memória (processo acordado pela sincronização, atividade recriada), a atribuição acontecia durante a construção e a aplicação ia abaixo (NullPointerException). A propriedade passa a ser declarada antes do bloco de inicialização, com a regra em comentário."
    ),
    "2026-10-25|23:52|Feedly : les vieux non-lus ne sont plus refermés par la synchro" to ChangelogTranslation(
    "Feedly: os não lidos antigos deixam de ser fechados pela sincronização",
    "O Feedly marca automaticamente como lido todos os artigos não lidos com mais de 31 dias. O estado lido/não lido do serviço deixa por isso de ser aplicado para além desse prazo: um artigo já conhecido mantém o estado local (lido ou não lido) e a reconciliação deixa de fechar os não lidos mais antigos que a janela. Um artigo que chega pela primeira vez fica com o estado anunciado pelo servidor."
    ),
    "2026-10-25|22:41|Version : un incrément par évolution, pas par compilation" to ChangelogTranslation(
    "Versão: um incremento por evolução, não por compilação",
    "O número de versão deixa de avançar a cada compilação: enquanto a evolução em curso não estiver commitada, mantém o número que recebeu na primeira build. Corrigir e recompilar dez vezes já não faz avançar dez correções; o commit seguinte abre a versão seguinte."
    ),
    "2026-10-25|01:50|Session expirée : raccourci « Reconnecter » dans le bandeau" to ChangelogTranslation(
    "Sessão expirada: atalho «Reconectar» na faixa",
    "A mensagem de sessão expirada tem um botão «Reconectar» que abre diretamente a página de início de sessão do serviço da conta em causa (Feedly, Inoreader), sem passar por Contas; o Instapaper e um identificador desconhecido remetem para Contas. A faixa fica visível 12 s em vez de 4 s para dar tempo de tocar no atalho."
    ),
    "2026-10-25|01:50|Reconnexion d'un compte récent : synchro normale" to ChangelogTranslation(
    "Reconexão de uma conta recente: sincronização normal",
    "Uma reconexão (mesma conta, novo token) cuja última sincronização bem-sucedida tem menos de um mês lança a sincronização normal em vez da primeira sincronização do histórico: o histórico já está na base de dados. Uma conta desconhecida, ou que ficou mais de um mês sem sincronizar, retoma a passagem completa."
    ),
    "2026-10-25|01:50|À propos : fonctionnalités et règles à jour" to ChangelogTranslation(
    "Acerca de: funcionalidades e regras atualizadas",
    "Contas Inoreader, reconexão sem histórico, atalho de sessão expirada, pesquisa local (título por omissão, opção texto, limite de 200 resultados, marcação anulável), duplicados em todos os não lidos, origem dos favoritos preservada e nova entrada «Versão e registo de alterações»."
    ),
    "2026-10-25|01:41|Journal des modifications : barre de défilement" to ChangelogTranslation(
    "Registo de alterações: barra de deslocamento",
    "O registo mostra uma barra de deslocamento no bordo direito da lista: o comprimento do cursor indica a parte visível das 200 e tal alterações. Só aparece se a lista ultrapassar o ecrã."
    ),
    "2026-10-25|01:34|Journal des modifications : heure et minute sous chaque date" to ChangelogTranslation(
    "Registo de alterações: hora e minuto sob cada data",
    "Cada alteração do registo mostra agora a hora do commit (`HH:mm`) sob a sua data, o que distingue duas alterações do mesmo dia. O histórico foi regenerado com esses horários."
    ),
    "2026-10-25|01:29|Journal des modifications" to ChangelogTranslation(
    "Registo de alterações",
    "Página acessível tocando no número de versão e na data da build (menu lateral, Acerca de). O número de versão avança automaticamente a cada alteração da aplicação: já não é preciso pensar nisso."
    ),
    "2026-10-25|00:43|Choix de portee unifie et source des favoris conservee" to ChangelogTranslation(
    "Escolha de âmbito unificada e origem dos favoritos preservada",
    "- Pesquisa: «marcar todos como lidos» passa a ser um ícone (DoneAll, depois Undo para anular)\n" +
        "- Pesquisa e Favoritos: listas de âmbito pela ordem do Início, com ícone de pasta e favicon do feed\n" +
        "- Favoritos: a escolha do feed desliza (altura limitada antes do deslocamento)\n" +
        "- articles.feedTitle (migração de 5 para 6): a origem fica fixada com o artigo, os favoritos de um feed eliminado mantêm a sua proveniência"
    ),
    "2026-10-25|00:08|Ecran Recherche : etat conserve, titre par defaut, marquage annulable" to ChangelogTranslation(
    "Ecrã Pesquisa: estado conservado, título por omissão, marcação anulável",
    "- O estado da pesquisa (pedido, âmbito, opção texto, resultados) passa para o\n" +
        "  PressVM: abrir um artigo ou passar por outra página e voltar\n" +
        "  reencontra a lista e a sua posição. Só desaparece ao fechar\n" +
        "  a aplicação.\n" +
        "- Pesquisa no título por omissão (autor incluído), interruptor «Incluir o\n" +
        "  texto» para acrescentar resumo e conteúdo: o texto integral sistemático\n" +
        "  trazia muitos resultados fora do tema. Mudar de âmbito ou de opção\n" +
        "  apaga os resultados, que já não corresponderiam à etiqueta mostrada.\n" +
        "- Página aberta sem pedido: campo ativo e teclado aberto (FocusRequester).\n" +
        "  Campo subido, botão e interruptor na mesma linha, área de resultados\n" +
        "  aumentada na mesma medida.\n" +
        "- Nova pesquisa: a lista é reconstruída (searchEpoch) e volta ao\n" +
        "  topo, sem perder a posição numa simples releitura.\n" +
        "- Botão «Marcar todos como lidos» nos resultados, com anulação\n" +
        "  («Anular - N artigos marcados como lidos»); marcação e anulação releem a\n" +
        "  pesquisa para que os círculos lido/não lido acompanhem, mesmo num toque isolado."
    ),
    "2026-10-24|23:42|Recherche limitee a la base locale, doublons sur tous les non lus" to ChangelogTranslation(
    "Pesquisa limitada à base local, duplicados em todos os não lidos",
    "- Pesquisa: nenhuma chamada à conta, só a base local é consultada\n" +
        "  (os artigos que o leitor pode abrir). A pesquisa da conta, sendo\n" +
        "  parcial, escondia resultados e a contagem mostrada não era\n" +
        "  a da biblioteca. O ecrã assinala o limite de apresentação (200) em vez\n" +
        "  de deixar crer que a lista acaba ali.\n" +
        "- Duplicados: o pedido cobre todos os não lidos, sem LIMIT (um limite ordenado\n" +
        "  por data tornava invisíveis os duplicados antigos e o ecrã anunciava\n" +
        "  «nenhum duplicado»). O agrupamento passa por uma função pura testada\n" +
        "  (groupDuplicates) e o ecrã passa a ser uma LazyColumn para aguentar a carga.\n" +
        "- Teste: grupos de duplicados ordenados, mais recente à frente, hash vazio ignorado."
    ),
    "2026-10-24|08:51|Recherche, doublons, Instapaper : corrections d'audit (2.5, 2.9, 2.10)" to ChangelogTranslation(
    "Pesquisa, duplicados, Instapaper: correções de auditoria (2.5, 2.9, 2.10)",
    "- Pesquisa: a base local é consultada primeiro; a pesquisa da conta,\n" +
        "  parcial (o Feedly só devolve algumas entradas), escondia os resultados\n" +
        "  já na base (3 em vez de 200). O painel de âmbito tem altura limitada\n" +
        "  e desliza, e a lista de resultados ocupa o espaço restante: o botão\n" +
        "  «Procurar» e os resultados deixam de sair do ecrã.\n" +
        "- Duplicados: «Marcar todos como lidos exceto o mais recente» propõe agora uma\n" +
        "  anulação (pastilha, mais um botão no ecrã que continua acessível\n" +
        "  depois de a pastilha desaparecer) e a anulação realimenta a lista de grupos.\n" +
        "- Instapaper: uma arrumação em pasta ou uma aplicação de etiquetas recusadas pelo\n" +
        "  serviço são anunciadas, em vez de um «Enviado para o Instapaper» enganador."
    ),
    "2026-10-23|23:58|Article : lecteur video integre (balise video) et liens cliquables" to ChangelogTranslation(
    "Artigo: leitor de vídeo integrado (etiqueta video) e links clicáveis",
    ""
    ),
    "2026-10-23|23:22|Inoreader session : logs de diagnostic pour le fallback JS" to ChangelogTranslation(
    "Sessão Inoreader: registos de diagnóstico para o fallback JS",
    "Acrescenta registos detalhados a cada etapa do fluxo de verificação de sessão:\n" +
        "- tryConnect: número de candidatos, estado busy/done, presença de webView/jsInterface\n" +
        "- verifyWebSession: estado de appId/appKey/webView/jsInterface antes do fallback JS\n" +
        "- checkSessionViaJs: início da chamada, resposta do callback, conteúdo do resultado\n" +
        "- Botão «Estou conectado»: registo ao clicar\n" +
        "\n" +
        "Isto permite diagnosticar com precisão porque é que a sessão não é detetada."
    ),
    "2026-10-23|23:04|Corrige l'import AndroidView et restaure la WebView Inoreader" to ChangelogTranslation(
    "Corrige o import de AndroidView e repõe a WebView do Inoreader",
    "- ArticleScreen.kt: o import de AndroidView usava o pacote errado\n" +
        "  (androidx.compose.ui.platform em vez de androidx.compose.ui.viewinterop).\n" +
        "  Isto bloqueava toda a compilação do módulo.\n" +
        "- InoreaderSignInScreen.kt: a WebView usa agora fillMaxHeight(0.6f)\n" +
        "  em vez de weight(1f) para garantir a apresentação na Column mãe.\n" +
        "  Botão «Estou conectado no Inoreader» acrescentado para desencadear a\n" +
        "  verificação depois do início de sessão do utilizador."
    ),
    "2026-10-23|09:09|Inoreader session : vérification via JavaScript dans la WebView" to ChangelogTranslation(
    "Sessão Inoreader: verificação via JavaScript na WebView",
    "Acrescenta um fallback JavaScript quando os cookies nativos (CookieManager)\n" +
        "não permitem autenticar a API Reader a partir do OkHttp:\n" +
        "\n" +
        "- InoreaderJsInterface: interface JavaScript exposta à WebView para\n" +
        "  receber o resultado do fetch\n" +
        "- checkSessionViaJs: injeta um script que chama\n" +
        "  simple_api/?AppId=...&AppKey=...&get_user_info com credentials:\n" +
        "  'same-origin' a partir do contexto da página web, reproduzindo\n" +
        "  exatamente o comportamento da extensão Inoreader (cookies de\n" +
        "  sessão enviados automaticamente pelo navegador, HttpOnly incluídos)\n" +
        "- Timeout de 10 s na chamada JS para não bloquear a interface\n" +
        "\n" +
        "O cookie de sessão (ssid) é usado como token se o JS resultar.\n" +
        "Nota: este token pode não funcionar a partir do OkHttp para as chamadas\n" +
        "API seguintes — o caminho OAuth continua a ser o recomendado."
    ),
    "2026-10-23|08:40|Contenu HTML article : liens cliquables vers le navigateur externe" to ChangelogTranslation(
    "Conteúdo HTML do artigo: links clicáveis para o navegador externo",
    ""
    ),
    "2026-10-23|08:33|Vue magazine : icone du balayage dans la bande decouverte ; Doublons : bouton desactive avec spinner" to ChangelogTranslation(
    "Vista magazine: ícone do deslize na faixa de descoberta; Duplicados: botão desativado com spinner",
    "Na vista magazine a estrela do deslize fica à direita, na linha de meta (era desenhada do lado do círculo, logo escondida sob a linha deslocada: o gesto não mostrava nada). O botão Duplicados desativa-se e mostra um spinner durante a análise."
    ),
    "2026-10-23|00:34|Inoreader session : un hôte à la fois pour le cookie" to ChangelogTranslation(
    "Sessão Inoreader: um anfitrião de cada vez para o cookie",
    "O cookie de sessão é agora enviado por anfitrião (www.inoreader.com\n" +
        "primeiro) em vez de ser concatenado em 8 anfitriões, o que corresponde ao\n" +
        "comportamento do navegador (credentials: same-origin)."
    ),
    "2026-10-23|00:22|Inoreader session : mécanisme d'authentification corrigé (selon l'extension)" to ChangelogTranslation(
    "Sessão Inoreader: mecanismo de autenticação corrigido (segundo a extensão)",
    "A extensão do Inoreader (v6.0.12) NÃO usa o cabeçalho\n" +
        "Authorization: GoogleLogin auth= com reader/api/0/user-info. Passa\n" +
        "AppId e AppKey como parâmetros de pedido no URL (?AppId=...&AppKey=...),\n" +
        "usa o endpoint simple_api/ (?get_user_info) e autentica-se através do\n" +
        "cookie de sessão (credentials: same-origin).\n" +
        "\n" +
        "- CloudApis.kt: novo método userInfoSimple com AppId/AppKey em\n" +
        "  @Query e cabeçalho Cookie, endpoint simple_api/\n" +
        "- Providers.kt: verifyWebSession usa o cookie completo + simple_api/\n" +
        "  em vez dos tokens individuais + reader/api/0/ + GoogleLogin auth=\n" +
        "- InoreaderSignInScreen.kt: sessionCandidates() devolve o cookie\n" +
        "  completo como primeiro elemento (cabeçalho Cookie), depois os tokens extraídos\n" +
        "\n" +
        "O caminho «sessão WebView» deve agora funcionar quando\n" +
        "o utilizador tem sessão iniciada em inoreader.com na WebView."
    ),
    "2026-10-22|23:53|Inoreader session : diagnostics élargis, capture document.cookie" to ChangelogTranslation(
    "Sessão Inoreader: diagnóstico alargado, captura de document.cookie",
    "O cookie de sessão do Inoreader é agora bem capturado (8 anfitriões, entre eles\n" +
        "ssid/bsid/al), mas nenhum é um token válido da API Reader (todos 401).\n" +
        "\n" +
        "- INOREADER_SESSION_COOKIES: acrescenta SSID e BSID aos nomes reconhecidos\n" +
        "- Leitura de document.cookie via JavaScript como fonte complementar\n" +
        "  (o CookieManager pode falhar os cookies HttpOnly, e vice-versa)\n" +
        "- Registos detalhados por anfitrião para identificar que cookie está presente\n" +
        "- WebSession «null» regista o número de candidatos e o estado do AppAuth\n" +
        "\n" +
        "O bloqueio mantém-se: o cookie de sessão web do Inoreader (ssid/bsid/al)\n" +
        "não é aceite como token GoogleLogin auth pela API user-info. É preciso\n" +
        "encontrar o mecanismo certo de troca cookie→token, ou usar\n" +
        "o preenchimento manual do token (já disponível no ecrã)."
    ),
    "2026-10-22|23:22|Inoreader session : diagnostiquer et élargir la capture du cookie" to ChangelogTranslation(
    "Sessão Inoreader: diagnosticar e alargar a captura do cookie",
    "O cookie de sessão do Inoreader nem sempre era capturado:\n" +
        "\n" +
        "- INOREADER_COOKIE_HOSTS só cobria 2 variantes (https, sem barra final);\n" +
        "  faltavam http, www/apex e as formas com ou sem barra final, conforme\n" +
        "  o domínio exato em que o Inoreader coloca o cookie.\n" +
        "- Não era emitido nenhum diagnóstico quando o cookie não aparecia: o utilizador\n" +
        "  via uma mensagem genérica «Sessão Inoreader inválida» sem saber se\n" +
        "  o problema era o cookie em falta, o App ID/Key ausente ou a API.\n" +
        "- Providers.kt: um token (t) estava mal nomeado no registo de verifyWebSession.\n" +
        "\n" +
        "Registos (PressIA) ajudam agora a identificar onde encrava:\n" +
        "  * Inoreader cookie: aucun cookie trouve sur les N hotes\n" +
        "  * Inoreader verifyWebSession SID... : 401/403/reseau...\n" +
        "  * Inoreader verifyWebSession: null - N candidat(s) - AppAuth=OK/MANQUANT"
    ),
    "2026-10-22|22:17|Vignettes : ne plus perdre l'image connue ; flux local : titre de la chaine au lieu de l'URL" to ChangelogTranslation(
    "Miniaturas: deixar de perder a imagem conhecida; feed local: título do canal em vez do URL",
    ""
    ),
    "2026-10-22|22:01|OAuth : retour traite aussi sur une activite deja vivante (onNewIntent)" to ChangelogTranslation(
    "OAuth: retorno tratado também numa atividade já viva (onNewIntent)",
    "O link pressia://oauth recebido em onNewIntent alimenta agora o estado elevado que o consome, como no primeiro arranque. Acerca de: a justificação já não existe nas definições."
    ),
    "2026-10-22|00:57|Inoreader : renouvellement automatique du jeton OAuth" to ChangelogTranslation(
    "Inoreader: renovação automática do token OAuth",
    "O token de acesso OAuth expira depressa (na ordem da hora no Inoreader) e o\n" +
        "PressIA só conservava ESSE: o `refresh_token` entregue na troca do código era\n" +
        "deitado fora, `Prefs.REFRESH` nunca era alimentado e nenhuma chamada\n" +
        "`grant_type=refresh_token` existia. A conta morria portanto na expiração —\n" +
        "era preciso refazer todo o processo de início de sessão.\n" +
        "\n" +
        "- `OAuth.inoreaderTokens` obtém OS DOIS tokens (acesso + renovação);\n" +
        "  `OAuth.inoreaderRefresh` pede um novo. Uma resposta sem\n" +
        "  `refresh_token` mantém o antigo (continua válido).\n" +
        "- O token de renovação acompanha a conta no registo\n" +
        "  (`CloudAccount.refreshToken`, serializado com a conta — logo coberto por\n" +
        "  `SECRET_PREFS`, nunca exportado sem consentimento explícito).\n" +
        "- `InoreaderProvider.call` envolve cada chamada API: em 401 renova\n" +
        "  UMA só vez e repete a chamada. Uma `CancellationException` nunca é\n" +
        "  confundida com um token a renovar.\n" +
        "- `PressRepository.renewInoreaderToken` faz a renovação — é o\n" +
        "  único a saber onde ler e reescrever o token de renovação — e mantém\n" +
        "  a identidade da conta: as suas pastas, as suas subscrições e os seus artigos\n" +
        "  seguem.\n" +
        "\n" +
        "O caminho OAuth torna-se assim o mais duradouro dos dois (fim da reconexão\n" +
        "mensal), e o caminho por sessão (cookie da WebView) continua disponível\n" +
        "para quem não tem uma aplicação registada."
    ),
    "2026-10-22|00:47|Comptes : bouton « Identifiants Inoreader » plus discret" to ChangelogTranslation(
    "Contas: botão «Identificadores Inoreader» mais discreto",
    "O botão de acesso ao diálogo dos identificadores não é uma ação de\n" +
        "início de sessão: é uma consulta técnica. Passa por isso a `TextButton`\n" +
        "em vez do `OutlinedButton` das ligações aos agregadores — sem bordo,\n" +
        "ícone de 15 dp, etiqueta em `bodySmall` e com cor atenuada, alinhado à\n" +
        "esquerda. A distinção vê-se de relance.\n" +
        "\n" +
        "O parágrafo de ajuda sob o botão desaparece: o diálogo explica\n" +
        "ele próprio o que são os três valores."
    ),
    "2026-10-22|00:29|Comptes : bouton « Identifiants Inoreader » (affichage et remplacement)" to ChangelogTranslation(
    "Contas: botão «Identificadores Inoreader» (apresentação e substituição)",
    "No ecrã Contas, secção Inoreader: um botão abre um diálogo que mostra\n" +
        "os identificadores usados pela aplicação e permite substituí-los.\n" +
        "\n" +
        "- App ID e App Key: a «autenticação de aplicação» do Inoreader, exigida em\n" +
        "  cada chamada. Um identificador igual ao valor por omissão é guardado VAZIO: o\n" +
        "  valor por omissão mantém-se assim vivo.\n" +
        "- AUTH: o cabeçalho `Authorization: GoogleLogin auth=...` da conta com sessão iniciada, com\n" +
        "  o cabeçalho completo repetido sob o campo (é ele que conta, o campo\n" +
        "  transportando só o token nu). Os valores secretos estão mascarados por omissão\n" +
        "  (botão olho): uma vista de olhos no ecrã de outra pessoa não deve chegar para\n" +
        "  ler um token.\n" +
        "\n" +
        "`PressRepository.replaceAccountToken` substitui o token NO PRÓPRIO SÍTIO: a conta\n" +
        "mantém o seu `id`, logo as suas pastas, as suas subscrições e os seus artigos. O novo\n" +
        "token é verificado junto do serviço antes de ser escrito — recusado se não for\n" +
        "aceite, e recusado também se pertencer a OUTRO utilizador (um token válido\n" +
        "mas alheio não deve apoderar-se dos dados da conta)."
    ),
    "2026-10-22|00:20|Inoreader : identifiants d'application par defaut (ceux de l'extension)" to ChangelogTranslation(
    "Inoreader: identificadores de aplicação por omissão (os da extensão)",
    "A API do Inoreader exige uma dupla autenticação: a «autenticação de\n" +
        "aplicação» (AppId / AppKey) em CADA chamada, ao lado da autenticação do\n" +
        "utilizador. Os cabeçalhos estavam ausentes -> 403 em todas as chamadas\n" +
        "ao Inoreader.\n" +
        "\n" +
        "Por omissão, retomam-se os da extensão oficial do navegador\n" +
        "(Inoreader Browser Extension, «Innologica»):\n" +
        "  APP_ID  = 1000001524\n" +
        "  APP_KEY = uxILTlPQilTphfcf4xwBEspL_0EDaUZL\n" +
        "Públicos por construção (a extensão é JavaScript do lado do cliente) e\n" +
        "idênticos em todos os seus bundles (background, popup, subscribe, toast).\n" +
        "Servem para a «autenticação de aplicação», não para o OAuth.\n" +
        "\n" +
        "`local.properties` ou o ambiente substituem-nos: uma aplicação\n" +
        "declarada pelo programador continua prioritária.\n" +
        "\n" +
        "Consequência no ecrã Contas: o bloco OAuth Inoreader começa agora\n" +
        "com campos VAZIOS. O identificador por omissão não tem o nosso URL de\n" +
        "redirecionamento (`pressia://oauth/inoreader`) declarado — o Inoreader recusaria o\n" +
        "retorno. O caminho «por sessão» (cookie da WebView), esse, não precisa\n" +
        "de nenhuma aplicação registada.\n" +
        "\n" +
        "Os cabeçalhos continuam omitidos quando faltam os identificadores: é inútil\n" +
        "enviar um cabeçalho vazio, a recusa seria a mesma."
    ),
    "2026-10-22|00:14|Inoreader : connexion par session (cookie de la WebView) + en-tetes AppId/AppKey" to ChangelogTranslation(
    "Inoreader: início de sessão por sessão (cookie da WebView) + cabeçalhos AppId/AppKey",
    "Mecanismo da extensão oficial do Inoreader para o navegador, transposto para\n" +
        "aplicação nativa: a página www.inoreader.com abre numa WebView,\n" +
        "o utilizador inicia sessão nela e o cookie de sessão é obtido da caixa\n" +
        "nativa (CookieManager). O cookie transporta o identificador de sessão (SID,\n" +
        "protocolo ClientLogin), que a API Reader aceita no cabeçalho\n" +
        "`Authorization: GoogleLogin auth=...` — o mesmo esquema do token OAuth,\n" +
        "logo nada a distinguir do lado do provider.\n" +
        "\n" +
        "- `InoreaderSession.kt` (puro, testado): extração dos valores candidatos do\n" +
        "  cookie, SID/LSID primeiro (o Inoreader conta os pedidos na quota).\n" +
        "- `InoreaderSignInScreen.kt`: WebView + captura do cookie, como\n" +
        "  `FeedlySignInScreen`. A validação faz-se com uma chamada API REAL\n" +
        "  (`user-info`), nunca com uma simples semelhança.\n" +
        "- `FeedProvider.verifyWebSession` + `WebSession`: contrato de verificação\n" +
        "  de uma sessão web (por omissão: não suportado).\n" +
        "- `AppId` / `AppKey`: a API do Inoreader exige-os em cada chamada (403\n" +
        "  caso contrário). Estavam ausentes — publicados em `InoreaderAppAuth` e injetados\n" +
        "  no cabeçalho pelo interceptor do cliente Retrofit. Cabeçalhos omitidos quando\n" +
        "  faltam os identificadores (a recusa seria a mesma).\n" +
        "- O início de sessão OAuth do Inoreader continua disponível (Contas -> «Início de sessão\n" +
        "  OAuth Inoreader»): os dois caminhos coexistem.\n" +
        "\n" +
        "O «sessão bloqueada?» só dispara se o formulário de início de sessão\n" +
        "tiver desaparecido sem cookie legível — senão seria um simples utilizador\n" +
        "ainda a introduzir as suas credenciais.\n" +
        "\n" +
        "Contém também os trabalhos em curso do repositório (política de rede, navegação\n" +
        "hierárquica, CSRF OAuth, preferências, renderização das listas)."
    ),
    "2026-10-20|23:34|Sauvegarde : exclut la date de dernière synchro de l'export et de l'import" to ChangelogTranslation(
    "Cópia de segurança: exclui a data da última sincronização da exportação e da importação",
    "LAST_SYNC_AT é uma proteção de frescura própria do aparelho: restaurar uma\n" +
        "cópia antiga importava aí a data do aparelho de origem, o que fazia\n" +
        "saltar ou relançar uma sincronização sem relação. A chave junta-se a\n" +
        "NON_EXPORTED_PREFS (filtrado tanto na exportação como na importação) e sai de ENTRIES, como\n" +
        "os outros estados locais (favoritos restaurados, caches de favicons).\n" +
        "\n" +
        "Teste: last_sync_at ausente de ENTRIES e presente em NON_EXPORTED_PREFS; exportação\n" +
        "real verificada no emulador (o JSON produzido já não contém a chave)."
    ),
    "2026-10-20|08:36|Page d'accueil prise en compte immédiatement ; le retour mène à l'accueil configuré" to ChangelogTranslation(
    "Página inicial aplicada imediatamente; o retrocesso leva ao início configurado",
    "- homeRoute segue a definição em direto: o retrocesso sobe até ao início configurado e só\n" +
        "  fecha a aplicação depois de lá chegar (Definições → última página de conteúdo → nova\n" +
        "  página inicial).\n" +
        "- Arranque determinístico: a navegação só é composta depois de ler a definição (senão o\n" +
        "  NavController mantinha o início por omissão); a rota de partida fica fixa para não\n" +
        "  expulsar o utilizador das Definições.\n" +
        "- goHome() traz tudo para o Início em modo clássico; hierarquia inalterada em modo\n" +
        "  «Todos os artigos».\n" +
        "- AGENTS.md: regra de retrocesso e nota sobre a definição da página de arranque."
    ),
    "2026-10-20|08:14|Navigation hiérarchique quand « Tous les articles » est l'accueil ; réglage de page d'accueil" to ChangelogTranslation(
    "Navegação hierárquica quando «Todos os artigos» é o início; definição da página inicial",
    "- Hierarquia raiz («Todos os artigos») → Início → pasta/feed: o retrocesso e o\n" +
        "  deslize para a direita sobem um nível; um artigo volta à lista do feed.\n" +
        "- Na raiz o deslize abre o menu lateral (marcador «menu»); noutro sítio sobe um\n" +
        "  nível (marcador «Início»).\n" +
        "- Deslize de retrocesso partilhado entre StreamScaffold e SubscriptionsScreen\n" +
        "  (rememberBackSwipeState, Modifier.backSwipe, SwipeBackHint): parte da interlinha da\n" +
        "  data, fora das linhas de artigos que mantêm o seu próprio gesto.\n" +
        "- Página de arranque: homeScreen começa a null e a rota da sessão fica fixa na\n" +
        "  primeira leitura; a definição «Todos os artigos» volta a aplicar-se no arranque e\n" +
        "  a escolha feita nas Definições já não recria a navegação (fica-se lá).\n" +
        "- AGENTS.md: navegação, deslize, definição da página de arranque."
    ),
    "2026-10-19|23:49|Titres : liste 16 sp, article et barre 19 sp ; icône dossier dans le titre" to ChangelogTranslation(
    "Títulos: lista 16 sp, artigo e barra 19 sp; ícone de pasta no título",
    "- Título por omissão das listas reposto a 16 sp (anula os 15 sp do lote anterior).\n" +
        "- Barra superior a 19 sp em todo o lado: StreamScreen, ViewTitle (Início), Favoritos,\n" +
        "  Início de sessão Feedly e OAuth.\n" +
        "- Título de uma pasta: ícone de pasta ao lado da etiqueta."
    ),
    "2026-10-19|23:40|Barre de titre à 16 sp (StreamScreen et ViewTitle)" to ChangelogTranslation(
    "Barra de título a 16 sp (StreamScreen e ViewTitle)",
    ""
    ),
    "2026-10-19|23:35|Titres réduits, swipe de fin d'article et balayage retour des listes" to ChangelogTranslation(
    "Títulos reduzidos, deslize de fim de artigo e deslize de retrocesso nas listas",
    "- Títulos por omissão: lista 15 sp, artigo 19 sp.\n" +
        "- Ecrã do artigo: um deslize de navegação sem vizinho volta à lista (toast mantido).\n" +
        "- Lista de pasta ou feed: o deslize de retrocesso faz o conteúdo seguir o dedo.\n" +
        "- Documentos de auditoria acrescentados à raiz (ANALYSIS_NETWORK_SECURITY.md, AUDIT_FFR.md,\n" +
        "  AUDIT_REPORT.md)."
    ),
    "2026-10-19|23:30|Corrige le plantage au démarrage (NPE sur unreadOnly)" to ChangelogTranslation(
    "Corrige o crash no arranque (NPE em unreadOnly)",
    "O setter privado do delegado mutableStateOf tinha sido removido pelo R8; unreadOnly volta\n" +
        "a ser uma propriedade pública, como as outras definições de sessão."
    ),
    "2026-10-19|23:08|Manifeste : retire android:targetApi (artefact de fusion debug)" to ChangelogTranslation(
    "Manifesto: remove android:targetApi (artefacto de fusão debug)",
    "O atributo não existe em <application>; vinha de um ficheiro fundido em debug."
    ),
    "2026-10-19|23:05|Lot de 10 points : menu, favicons, marquage groupé, sauvegarde" to ChangelogTranslation(
    "Lote de 10 pontos: menu, favicons, marcação em grupo, cópia de segurança",
    "- Menu lateral: data da última sincronização bem-sucedida (ou «Nunca sincronizado»).\n" +
        "- Imagem do artigo: o duplo toque desencadeia a ação configurada (Readability, estrela, …).\n" +
        "- Visualizador: mostra a cópia local (miniatura ou cache Coil) em vez de voltar a descarregar.\n" +
        "- Favicons: passagem condicionada (primeira vez, novo feed, cache limpa, uma vez por mês).\n" +
        "- Início: pressão longa num feed ou numa pasta para «marcar todos como lidos» no seu âmbito.\n" +
        "- Títulos das listas: contador de não lidos entre parênteses (feed, pasta, todos os artigos).\n" +
        "- Lista de pasta ou feed: deslize para a direita com marcador «Início».\n" +
        "- Restauração: a fila dos favoritos soma-se em vez de ser substituída.\n" +
        "- Exportação: verificação da escrita real do ficheiro.\n" +
        "- Acerca de: conteúdo completo."
    ),
    "2026-10-19|22:57|Fix: enable cleartext traffic for Android 14+ targetSdk 34" to ChangelogTranslation(
    "Fix: ativa o tráfego em texto simples para Android 14+ targetSdk 34",
    ""
    ),
    "2026-10-19|14:06|Synchro : toutes les images des articles, vignettes au gabarit de l'ecran" to ChangelogTranslation(
    "Sincronização: todas as imagens dos artigos, miniaturas no formato do ecrã",
    "- Formato das miniaturas (ThumbStore): um quadrado da largura do ecrã, em vez de\n" +
        "  largura x 180 dp. A imagem de topo de um artigo, mostrada a toda a largura, deixa de ser\n" +
        "  ampliada (medição: origem 2400x1600 -> 1080x720, contra 742x495 antes); uma imagem\n" +
        "  mais pequena que o formato mantém o tamanho original.\n" +
        "- `syncThumbs` -> `syncImages`: a passagem recolhe a miniatura declarada pelo feed\n" +
        "  (ficheiro ThumbStore) **e** as imagens do corpo (pré-carregamento da cache de disco Coil,\n" +
        "  mesmo mecanismo dos favicons: `ImageRequest` + `execute`, cache de memória desligada e\n" +
        "  tamanho mínimo — é o disco que conta). As imagens do corpo são demasiadas\n" +
        "  para um ficheiro dedicado ao formato.\n" +
        "- Acompanhamento por artigo: `imageCached` = «todas as imagens deste artigo estão cá».\n" +
        "  Uma imagem em falta deixa o artigo em espera, é retomado na sincronização seguinte\n" +
        "  (antes, a marcação seguia o URL da miniatura).\n" +
        "- `refreshFavicons()` já não limpa toda a cache de disco (remove apenas as entradas\n" +
        "  de favicons): «Atualizar favicons» deitava fora, de contrário, as imagens pré-carregadas, e\n" +
        "  de vez (`imageCached` ficava a 1).\n" +
        "- Detalhe da cache: «imagens» (cache Coil) em vez de «imagens mostradas»; textos\n" +
        "  de ajuda e notas AGENTS atualizados; `articleImageUrls()` fatoriza o levantamento das imagens\n" +
        "  de um artigo (sincronização e eliminação de um feed).\n" +
        "- Testes: 85 (`articleImageUrls`: miniatura declarada depois corpo, sem duplicados, URL não\n" +
        "  http descartado).\n" +
        "\n" +
        "Verificado em direto no emulator-5554, servidor RSS de teste local: na sincronização, um\n" +
        "pedido por imagem — incluindo a 2.ª imagem do corpo (0 antes, 1 pedido na abertura);\n" +
        "na abertura dos artigos, zero pedidos (ficheiro local para a miniatura, cache Coil\n" +
        "para o corpo); depois de «Atualizar favicons», sempre zero e a cache de imagens\n" +
        "intacta (antes, toda a cache de disco recomeçava)."
    ),
    "2026-10-19|12:53|Article : banniere et images du corps reutilisent la miniature deja telechargee" to ChangelogTranslation(
    "Artigo: banner e imagens do corpo reutilizam a miniatura já descarregada",
    "Sem enclosure, imageUrl é a primeira <img> do corpo: abri-lo voltava a descarregar a mesma imagem em tamanho real. As imagens do ecrã do artigo passam por thumbModel() (ficheiro local, se existir). Visualizador inalterado (URL original)."
    ),
    "2026-10-19|08:48|Local : suppression confirmee, stats conservees, cache rendu, retour accueil" to ChangelogTranslation(
    "Local: eliminação confirmada, estatísticas conservadas, cache devolvida, regresso ao início",
    "- Eliminação de um feed local: diálogo de confirmação («Anular a subscrição deste feed?»),\n" +
        "  como para a desconexão de uma conta. O caixote eliminava ao primeiro toque.\n" +
        "- Estatísticas: os registos de leitura/extração deixam de ir-se embora com um feed ou com\n" +
        "  uma conta eliminada (era isto que repunha as estatísticas a zero). As leituras de um feed\n" +
        "  desaparecido aparecem sob «Feed eliminado». Reposição a zero agora manual: botão\n" +
        "  + confirmação no ecrã Estatísticas, limite `Prefs.STATS_SINCE` (`statsLowerBound`), porque\n" +
        "  «passados a lidos sem abrir» deduz-se de `articles.readAt`, que a reposição a zero não\n" +
        "  deve tocar. Chave acrescentada a `Prefs.ENTRIES` + teste das preferências.\n" +
        "- Cache: `VACUUM` + `PRAGMA wal_checkpoint(TRUNCATE)` depois de uma eliminação em massa\n" +
        "  (conta, feed, reposição a zero) — sem o checkpoint o VACUUM só reescrevia\n" +
        "  o WAL e «Cache utilizada» subia (medição: 1,8 MB -> 120 KB). Detalhe da cache\n" +
        "  renomeado: «artigos / imagens mostradas / miniaturas», e documentação atualizada.\n" +
        "- Definições: reserva no fim da lista para que a última secção (Favicons) continue\n" +
        "  legível quando a faixa de sincronização é mostrada por cima.\n" +
        "- Adição de um feed local: a sua primeira sincronização é anunciada como as outras\n" +
        "  (faixa + snackbar) em vez de ficar muda durante o descarregamento.\n" +
        "- Navegação: um feed ou uma pasta eliminados a partir de outro ecrã (Contas) repõem o\n" +
        "  âmbito em «Todos os artigos» e o destino de retrocesso no início, mesmo\n" +
        "  depois de uma passagem por outra página secundária.\n" +
        "- Testes: 84 (limite inferior das estatísticas acrescentado).\n" +
        "\n" +
        "Verificado em direto no emulator-5554, com um servidor RSS de teste local (feed de 3 e de\n" +
        "400 artigos): confirmação de eliminação, estatísticas conservadas depois da eliminação do feed\n" +
        "então repostas a zero, cache 1,8 MB -> 120 KB, margem inferior das Definições sob a faixa,\n" +
        "snackbar na adição, regresso ao início depois da eliminação (+ passagem pelas Definições). Imagens:\n" +
        "miniaturas descarregadas na sincronização (3 pedidos /thumb para 3 artigos, um\n" +
        "só para 400 artigos que partilham o URL), imagens em tamanho real apenas na visualização."
    ),
    "2026-10-18|22:49|File montante : verrou de poussee, et « tout marquer lu » pousse a tous les comptes" to ChangelogTranslation(
    "Fila ascendente: bloqueio de envio, e «marcar todos como lidos» envia para todas as contas",
    "Dois defeitos encontrados ao esclarecer os «envios de várias centenas de linhas»:\n" +
        "\n" +
        "- pushQueue() partia de sete sítios, cinco deles fora do bloqueio de sincronização. Dois\n" +
        "  pedidos que se sobrepunham reliam a mesma página de fila (a leitura precede o\n" +
        "  envio, que dura uma ida e volta de rede) e enviavam duas vezes as mesmas linhas:\n" +
        "  dois «file: N linhas enviadas» idênticos no registo para uma só marcação. Um\n" +
        "  bloqueio dedicado (pushMutex), e não syncMutex: o pipeline já o detém quando\n" +
        "  chama a fila, um Mutex não sendo reentrante, seria um impasse.\n" +
        "\n" +
        "- Uma linha sem feed («marcar todos como lidos» a partir de «Todos os artigos») era enviada\n" +
        "  só para a primeira conta cloud: os artigos das outras ficavam não lidos do lado\n" +
        "  do servidor, que a reconciliação seguinte reabria localmente. pushPage envia\n" +
        "  agora a marcação global a todas as contas.\n" +
        "\n" +
        "Verificado a sério no emulador, com uma conta Feedly reconectada: leitura de um\n" +
        "artigo e regresso a não lido -> um POST /v3/markers e um «file: 1 linhas enviadas\n" +
        "(1 páginas)» de cada vez, sem mais nenhum duplicado."
    ),
    "2026-10-18|17:34|Flux RSS locaux : etat lu conserve, ajout verrouille, suppression complete, sans plafond" to ChangelogTranslation(
    "Fluxos RSS locais: estado lido conservado, adição bloqueada, eliminação completa, sem limite",
    "Cinco pontos sobre os fluxos inseridos à mão:\n" +
        "\n" +
        "- Estado lido: `storeArticles` retoma `unread`/`readAt` dos artigos já conhecidos de um fluxo\n" +
        "  local (`keepRead`), via `mergeIncomingArticle` e `ArticleFlags` alargado. O ficheiro RSS não\n" +
        "  traz nenhuma informação de leitura: cada sincronização voltava a pô-los todos como não lidos.\n" +
        "  As contas cloud mantêm o contrário (o estado remoto é que manda).\n" +
        "- Adição: `PressVM.localFeedAdding` cobre o registo + a primeira sincronização; o\n" +
        "  botão do ecrã Contas fica desativado e mostra «Adição em curso…», `done` é chamado em\n" +
        "  todos os casos (falha incluída).\n" +
        "- Eliminação de um fluxo local: artigos, registos de extração/leitura, miniaturas órfãs\n" +
        "  (`gcThumbs`) e imagens de tamanho real da cache Coil (`articleMediaOfFeed` + `htmlImageUrls` →\n" +
        "  `purgeImages`), mantendo os URLs ainda reclamados por outro fluxo.\n" +
        "- Sem limite de 30 fluxos: `LocalProvider.stream` interroga todos os fluxos (paralelismo 8\n" +
        "  mantido); o `take(30)` deixava uma parte das subscrições sem artigos.\n" +
        "- Miniaturas: `syncThumbs` passa para `thumbsMutex` e `syncReadLater` já não relança uma passagem\n" +
        "  (o pipeline já lança uma em paralelo) — duas passagens simultâneas descarregavam duas\n" +
        "  vezes as mesmas imagens.\n" +
        "\n" +
        "Verificado ao vivo no emulador com um servidor RSS local (32 fluxos, imagens): 32 fluxos servidos\n" +
        "(30 antes), estado lido conservado após sincronização, eliminação de um fluxo = 1 imagem purgada da\n" +
        "cache Coil + miniatura apagada + artigos/registos a zero, botão desativado durante a adição,\n" +
        "e um só pedido por imagem quando era tentada uma passagem redundante (26/32 em duplicado sem\n" +
        "o bloqueio). 83 testes unitários, +4 (preservação das flags, imagens de um HTML)."
    ),
    "2026-10-18|13:28|Écran article, listes et Réglages : tiroir refermable, Readability, sections, balayage retour, compteur de flux" to ChangelogTranslation(
    "Ecrã de artigo, listas e Definições: gaveta fechável, Readability, secções, deslizar de retorno, contador de fluxos",
    "- Gaveta fechável em todo o lado, ecrã do artigo incluído: o deslizar a partir da margem\n" +
        "  é reposto com a gaveta aberta, o que reativa o clique fora do painel (o onClose do\n" +
        "  scrim Material segue gesturesEnabled); continua cortado onde o gesto para a\n" +
        "  direita já tem um sentido (artigo anterior, regresso a uma lista de fluxos).\n" +
        "- Readability «persistente» desligado: o modo completo fixado cai assim que se\n" +
        "  sai da vista do artigo, e já não apenas no regresso ao início; o\n" +
        "  deslizar de um artigo para o outro conserva-o.\n" +
        "- Definições reorganizadas em secções (SettingsSection): Visualização, Início,\n" +
        "  Leitura dos artigos, Listas de artigos, Tamanhos de letra, Offline e\n" +
        "  sincronização, Favicons.\n" +
        "- Lista de uma pasta ou de um fluxo: o deslizar para a direita sob os artigos faz\n" +
        "  a ação de retroceder (como o botão de retroceder) em vez de abrir a gaveta.\n" +
        "- Faixa de sincronização: «Receção dos artigos… (Feedly, fluxo 1/1)» durante\n" +
        "  a passagem por fluxo de uma conta (descoberta e depois recuperação), sendo o total\n" +
        "  o do trabalho da fase em curso."
    ),
    "2026-10-18|11:06|Article : Readability reversible, images doubles, gestes bornes" to ChangelogTranslation(
    "Artigo: Readability reversível, imagens duplicadas, gestos limitados",
    "Sete pontos assinalados após uma sessão de leitura:\n" +
        "\n" +
        "- «marcar tudo como lido» passa a seta de anulação logo ao toque e o toast de\n" +
        "  sucesso desaparece: a anulação é proposta antes da escrita e do envio\n" +
        "  à conta (que podem demorar segundos), o botão já não diz mais nada.\n" +
        "- Deslizar num artigo sem vizinho: um toast diz que não há artigo mais\n" +
        "  antigo (para a esquerda) ou mais recente (para a direita). O percurso do dedo é\n" +
        "  seguido mesmo quando o conteúdo não se move (o gesto não tinha qualquer resposta).\n" +
        "- Readability desligado fica desligado: o artigo reaberto mostra a versão do fluxo.\n" +
        "  Desligar reescreve `content` e repõe `fullFetched` a 0; antes de substituir `content`\n" +
        "  por uma extração, a versão do fluxo é guardada em `summary` se for\n" +
        "  mais rica do que o extrato RSS — um artigo de fluxo «completo» (Next) já não\n" +
        "  volta truncado ao pequeno extrato depois de uma ida e volta ao Readability.\n" +
        "- Miniatura do fluxo e imagem inline: `isSameImage` limpa as variantes CDN\n" +
        "  (`…-1024x495.webp`, `…__800_800__overflow.jpg`), a mesma foto já não aparece\n" +
        "  duas vezes no artigo (Les Numeriques, Next).\n" +
        "- Corpo do artigo em texto simples (`…texto…<br><img …>`, Les Numeriques): os nós\n" +
        "  de texto de primeiro nível são envolvidos num `<p>`, caso contrário o artigo mostrava\n" +
        "  a imagem sem o seu texto.\n" +
        "- Nota AGENTS.md sobre as duas armadilhas acima. Mais 3 testes (79 verdes).\n" +
        "\n" +
        "Verificado ao vivo em emulator-5554 (Next, Les Numeriques, MiniMachines) e na\n" +
        "base: a ida e volta «marcar tudo como lido» devolve os 8 não lidos de MiniMachines,\n" +
        "o artigo Next volta a 3986 bytes (versão do fluxo) com fullFetched = 0."
    ),
    "2026-10-18|00:28|« Tout marquer lu » Feedly : par identifiants, pas par marqueur de masse" to ChangelogTranslation(
    "«Marcar tudo como lido» Feedly: por identificadores, não por marcador de massa",
    "O Feedly aceita e depois ignora os seus marcadores de massa (tipo «feeds» como\n" +
        "«categories», com ou sem `asOf`): HTTP 200, corpo vazio, `markers/counts`\n" +
        "inalterado (constatado ao vivo num fluxo com 3 não lidos). Só `type\":\"entries\"`\n" +
        "é aplicado: por isso `FeedlyProvider.markAllRead` / `markAllReadGlobal` enumeram\n" +
        "os não lidos do fluxo do lado do servidor (`streams/ids`) e marcam-nos em\n" +
        "lotes de 100 identificadores.\n" +
        "\n" +
        "Efeito colateral desejado: os artigos que o servidor ainda julga não lidos quando\n" +
        "a app os marcou como lidos (marcação em massa das versões anteriores, caída\n" +
        "no vazio) são recuperados na passagem; caso contrário a reconciliação seguinte\n" +
        "reabria-os, já que o servidor é que manda.\n" +
        "\n" +
        "Verificado ao vivo: fluxo «Le comptoir du hardware» (3 não lidos do lado do servidor,\n" +
        "0 localmente) → «marcar tudo como lido» → GET streams/ids (3) e depois POST markers\n" +
        "entries (200) → 0 não lidos do lado do servidor, lista local vazia e estável após uma\n" +
        "sincronização manual. Testes +2 (payload `entries`, fluxo global)."
    ),
    "2026-10-17|23:38|« Tout marquer lu » atteint vraiment le serveur (et la file se vide)" to ChangelogTranslation(
    "«Marcar tudo como lido» chega mesmo ao servidor (e a fila esvazia-se)",
    "- A marcação em grupo não chegava ao Feedly na vista «Todos os artigos»: a linha\n" +
        "  de fila sem fluxo era descartada sem rede, por isso a sincronização seguinte reabria os artigos.\n" +
        "  Passa a valer «toda a conta» (o Feedly não tem tipo global: a sua categoria\n" +
        "  `global.all`), e `bulkMarkAllRead` força um recuo artigo a artigo numa conta que\n" +
        "  não sabe marcar em bloco.\n" +
        "- A fila de envio já não se esvazia a cada arranque: o estado inicial de `provider` é\n" +
        "  «local» enquanto a preferência não é lida, e o coletor esvaziava a fila a *cada*\n" +
        "  criação do ViewModel (as ações em espera nunca partiam) — filtrado por `drop(1)`.\n" +
        "- `pendingSync` só devolve 100 linhas: `pushQueue` encadeia-as (20 páginas no máximo) em vez de\n" +
        "  parar na primeira, e a reconciliação protege **toda** a fila (`pendingReadIds`)\n" +
        "  em vez da sua primeira página — é isto que reabria os artigos marcados localmente mas\n" +
        "  ainda não enviados. Mesma correção para o Read later.\n" +
        "- O ícone «marcar tudo como lido» passa a «anular» na barra de topo enquanto não se\n" +
        "  saiu da página; a pastilha de baixo, essa, apaga-se após 6 s."
    ),
    "2026-10-17|19:52|File montante poussee dans l'ordre + badges de geste article + voisins rattrapes" to ChangelogTranslation(
    "Fila de envio enviada por ordem + badges de gesto artigo + vizinhos recuperados",
    "pushQueue: esvaziamento por segmentos consecutivos do mesmo tipo (syncActionRuns) em vez do agrupamento por tipo. Uma anulação ('unread') adicionada depois de um markAllRead ainda em fila parte agora DEPOIS dele: o servidor deixa de repassar todo o fluxo como lido e a reconciliação deixa de reesmagar a anulação. Corrige também a inversão read/unread offline.\n" +
        "\n" +
        "ArticleScreen: durante o deslizar, o ícone segue a ação definida nesse sentido (estrela, lido/não lido, partilhar, Instapaper, Readability); a seta de navegação só aparece se o sentido navegar mesmo para um vizinho existente.\n" +
        "\n" +
        "ArticleScreen: os vizinhos congelados são recuperados enquanto a lista capturada estiver vazia (retoma após a morte do processo): chega de deslizar para navegação morta."
    ),
    "2026-10-17|17:55|Corrige le crash a l'ouverture d'un flux (liste imbriquee) + tirage capte sous le dernier article" to ChangelogTranslation(
    "Corrige o crash ao abrir um fluxo (lista aninhada) + arrasto captado sob o último artigo",
    ""
    ),
    "2026-10-17|17:34|Pull-to-refresh: LazyColumn toujours présent pour détecter le geste même en zone vide" to ChangelogTranslation(
    "Pull-to-refresh: LazyColumn sempre presente para detetar o gesto mesmo em zona vazia",
    ""
    ),
    "2026-10-17|17:02|Gestes article configurables + undo + Readability icone + historique 31j + newerThan serveur" to ChangelogTranslation(
    "Gestos de artigo configuráveis + undo + ícone Readability + histórico 31d + newerThan servidor",
    ""
    ),
    "2026-10-17|17:01|Pull-to-refresh: zone vide détectée (LazyColumn toujours présent)" to ChangelogTranslation(
    "Pull-to-refresh: zona vazia detetada (LazyColumn sempre presente)",
    ""
    ),
    "2026-10-16|23:42|Article: double-tap et pastille unifies sur toggleReadability, meme icone, espace bandeau" to ChangelogTranslation(
    "Artigo: duplo toque e pastilha unificados em toggleReadability, mesmo ícone, espaço da faixa",
    ""
    ),
    "2026-10-16|23:17|Readability: icone pleine si epingle ou complet, coupure toujours possible" to ChangelogTranslation(
    "Readability: ícone cheio se fixado ou completo, desligar sempre possível",
    ""
    ),
    "2026-10-16|22:51|Feedly newerThan serveur a 1 mois (31j) + message lenteur au-dela" to ChangelogTranslation(
    "Feedly newerThan servidor a 1 mês (31d) + mensagem de lentidão além",
    ""
    ),
    "2026-10-16|22:30|Historique: 1 mois = 31 jours fixes (Feedly), 2+ calendaires" to ChangelogTranslation(
    "Histórico: 1 mês = 31 dias fixos (Feedly), 2+ de calendário",
    ""
    ),
    "2026-10-16|22:24|Historique par defaut: 3 mois -> 1 mois (fenetre Feedly)" to ChangelogTranslation(
    "Histórico por omissão: 3 meses -> 1 mês (janela Feedly)",
    ""
    ),
    "2026-10-16|22:05|Reglages: detail du cache (articles, images, miniatures)" to ChangelogTranslation(
    "Definições: detalhe da cache (artigos, imagens, miniaturas)",
    ""
    ),
    "2026-10-16|20:03|Sync: tete parallele, compteurs mutualises, repli dossier conditionne" to ChangelogTranslation(
    "Sync: cabeça em paralelo, contadores partilhados, recuo de pasta condicionado",
    ""
    ),
    "2026-10-16|19:11|Sauvegarde: readlater_hashes et favicon_resolved exclus (caches, jamais restaures)" to ChangelogTranslation(
    "Cópia de segurança: readlater_hashes e favicon_resolved excluídos (caches, nunca restaurados)",
    ""
    ),
    "2026-10-16|19:03|Readability: icone epinglable + persistance reglable (defaut: coupe a l accueil)" to ChangelogTranslation(
    "Readability: ícone fixável + persistência regulável (omissão: desligado no início)",
    ""
    ),
    "2026-10-16|18:43|A propos: retrait des mentions Inoreader" to ChangelogTranslation(
    "Sobre: removidas as menções Inoreader",
    ""
    ),
    "2026-10-16|18:39|A propos: resume cherchable des fonctionnalites et regles" to ChangelogTranslation(
    "Sobre: resumo pesquisável de funcionalidades e regras",
    ""
    ),
    "2026-10-16|18:17|Sauvegarde: dossiers locaux seuls, en-tete et compteurs dedupliques" to ChangelogTranslation(
    "Cópia de segurança: só pastas locais, cabeçalho e contadores deduplicados",
    ""
    ),
    "2026-10-16|18:06|Menu appui long: largeur au contenu (IntrinsicSize.Max)" to ChangelogTranslation(
    "Menu de toque longo: largura ao conteúdo (IntrinsicSize.Max)",
    ""
    ),
    "2026-10-16|18:02|Menu appui long: fond neutre, largeur au contenu" to ChangelogTranslation(
    "Menu de toque longo: fundo neutro, largura ao conteúdo",
    ""
    ),
    "2026-10-16|17:57|Menu appui long: libelles complets visibles, menu decale a gauche si besoin" to ChangelogTranslation(
    "Menu de toque longo: rótulos completos visíveis, menu deslocado à esquerda se preciso",
    ""
    ),
    "2026-10-16|17:46|Menu appui long: une seule ligne par option, compteur en suffixe" to ChangelogTranslation(
    "Menu de toque longo: uma só linha por opção, contador em sufixo",
    ""
    ),
    "2026-10-16|17:15|Menu appui long: libelles complets (2 lignes), ombre portee" to ChangelogTranslation(
    "Menu de toque longo: rótulos completos (2 linhas), sombra",
    ""
    ),
    "2026-10-16|17:04|Menu appui long: ancre au point d appui (surface explicite), bascule en bas de liste" to ChangelogTranslation(
    "Menu de toque longo: ancorado ao ponto de toque (surface explícita), invertido no fim da lista",
    ""
    ),
    "2026-10-16|01:28|Instapaper : tri alphabétique des tags, recherche pour filtrer les tags, boutons fixes en bas de la modale" to ChangelogTranslation(
    "Instapaper: ordenação alfabética das tags, pesquisa para filtrar as tags, botões fixos no fundo da janela",
    ""
    ),
    "2026-10-16|00:53|Sauvegarde : ajout des infos version/build au fichier de sauvegarde et à l'écran ; harmonisation de la source de date de build ; remplacement d'export/import par sauvegarde/restauration" to ChangelogTranslation(
    "Cópia de segurança: adicionadas as informações de versão/build ao ficheiro de cópia e ao ecrã; harmonização da fonte da data de build; substituição de exportar/importar por cópia/restauro",
    ""
    ),
    "2026-10-15|20:10|Correction : position du menu contextuel d'appui long près de l'article tapé" to ChangelogTranslation(
    "Correção: posição do menu contextual de toque longo junto ao artigo tocado",
    ""
    ),
    "2026-10-15|17:58|Correction : ancrage du menu d'appui long à la position du tap plutôt qu'au centre" to ChangelogTranslation(
    "Correção: menu de toque longo ancorado à posição do toque em vez do centro",
    ""
    ),
    "2026-10-15|16:36|Menu appui long: marquer lus les plus récents/anciens articles" to ChangelogTranslation(
    "Menu de toque longo: marcar como lidos os artigos mais recentes/antigos",
    "- Toque longo no corpo de uma linha → menu centrado com duas ações:\n" +
        "  marcar como lidos os artigos mais recentes ou mais antigos do que a âncora\n" +
        "- A âncora e os favoritos/Read-later ficam excluídos da marcação\n" +
        "- splitAround() testada unitariamente (âncora no topo, no fim, desconhecida)\n" +
        "- markFeedRead() recai em markArticlesRead() quando há excluídos\n" +
        "  (favoritos/read-later), em vez da marcação por fluxo silenciosa\n" +
        "- DAO: allUnreadExcludedIds, feedsUnreadExcludedIds, allMarkableIds,\n" +
        "  feedsMarkableIds, feedOfIds, enqueueAll + ArticleFeed\n" +
        "\n" +
        "Co-authored-by: Auto Commit"
    ),
    "2026-10-15|15:53|Favicons directs: icone declaree du site (link rel=icon) + repli initiale" to ChangelogTranslation(
    "Favicons diretos: ícone declarado do site (link rel=icon) + recuo na inicial",
    ""
    ),
    "2026-10-15|15:08|Bouton bas: arret centre sur dernier non-lu simple (hors etoile/read later)" to ChangelogTranslation(
    "Botão baixo: paragem centrada no último não lido simples (fora estrela/read later)",
    ""
    ),
    "2026-10-15|14:52|Bouton bas: 1er appui fin des non-lus, 2e tout en bas (hors favoris/read later)" to ChangelogTranslation(
    "Botão baixo: 1.º toque fim dos não lidos, 2.º no fundo (fora favoritos/read later)",
    ""
    ),
    "2026-10-15|14:19|Navigation: fondu 700ms -> 150ms, reset perimetre resserre" to ChangelogTranslation(
    "Navegação: fundido 700ms -> 150ms, reset do perímetro apertado",
    ""
    ),
    "2026-10-15|14:12|Retour accueil: reset perimetre apres le fondu (delay 1s)" to ChangelogTranslation(
    "Regresso ao início: reset do perímetro após o fundido (delay 1s)",
    ""
    ),
    "2026-10-15|13:57|Retour accueil: reset perimetre a l arrivee, ecran quitte intact" to ChangelogTranslation(
    "Regresso ao início: reset do perímetro à chegada, ecrã deixado intacto",
    ""
    ),
    "2026-10-15|12:07|Changement de flux: plus de flash des anciens articles (initial null)" to ChangelogTranslation(
    "Mudança de fluxo: fim do flash dos artigos antigos (initial null)",
    ""
    ),
    "2026-10-15|12:00|Teinte fin de ligne sombre: outlineVariant natif (#49454F)" to ChangelogTranslation(
    "Tinta de fim de linha escura: outlineVariant nativo (#49454F)",
    ""
    ),
    "2026-10-15|11:53|Teinte fin de ligne sombre: contour pur (0.0)" to ChangelogTranslation(
    "Tinta de fim de linha escura: contorno puro (0.0)",
    ""
    ),
    "2026-10-15|11:50|Teinte fin de ligne: sombre 0.15, clair eclairci (0.07 vers noir)" to ChangelogTranslation(
    "Tinta de fim de linha: escuro 0.15, claro clareado (0.07 para preto)",
    ""
    ),
    "2026-10-15|11:44|Bouton de fin de ligne: teinte unique assombrie (sombre + clair, toutes actions)" to ChangelogTranslation(
    "Botão de fim de linha: tinta única escurecida (escuro + claro, todas as ações)",
    ""
    ),
    "2026-10-15|11:38|Nuit: snackbar et rond lu/non-lu legerement assombris" to ChangelogTranslation(
    "Noturno: snackbar e ponto lido/não lido ligeiramente mais escuros",
    ""
    ),
    "2026-10-15|11:22|Desabonnement local: purge aussi les miniatures orphelines" to ChangelogTranslation(
    "Cancelamento local: limpa também as miniaturas órfãs",
    ""
    ),
    "2026-10-15|11:02|Comptes: reconnexion remplace le jeton sur place (plus de doublon)" to ChangelogTranslation(
    "Contas: a reconexão substitui o token no local (sem mais duplicados)",
    ""
    ),
    "2026-10-15|10:48|Premier chargement: repli dossier immediat via healFeed (sans attendre les compteurs)" to ChangelogTranslation(
    "Primeiro carregamento: recurso imediato à pasta via healFeed (sem esperar pelos contadores)",
    ""
    ),
    "2026-10-15|10:29|Snackbar fantome et compteur local: syncStep remis a null, account recharge" to ChangelogTranslation(
    "Snackbar fantasma e contador local: syncStep reposto a null, account recarregado",
    ""
    ),
    "2026-10-15|10:07|Synchro: file par lot, favicons paralleles, drapeaux en 1 requete, timings" to ChangelogTranslation(
    "Sincronização: fila por lotes, favicons em paralelo, flags numa só chamada, timings",
    ""
    ),
    "2026-10-15|09:23|Rattrapage: nouvel essai compteurs + avertissement si injoignables" to ChangelogTranslation(
    "Recuperação: nova tentativa dos contadores + aviso se inacessíveis",
    ""
    ),
    "2026-10-15|08:56|Premier chargement: verification des flux integree (decouverte + rattrapage)" to ChangelogTranslation(
    "Primeiro carregamento: verificação dos feeds integrada (descoberta + recuperação)",
    ""
    ),
    "2026-10-15|00:13|Découpe FavorisScreen en son propre fichier" to ChangelogTranslation(
    "Separa FavorisScreen num ficheiro próprio",
    "Move FavorisScreen e os seus helpers privados (FavScopeChip, FavScopeChooser,\n" +
        "FavChoiceRow) de StreamScreen.kt para um novo ficheiro FavorisScreen.kt,\n" +
        "coerente com a estrutura 1 ecrã = 1 ficheiro (ArticleScreen.kt,\n" +
        "SubscriptionsScreen.kt, etc.). Limpa imports mortos e variáveis\n" +
        "não usadas (snackbar, scope)."
    ),
    "2026-10-14|23:23|Rattrapage: repli par dossier quand le flux propre est muet" to ChangelogTranslation(
    "Recuperação: recurso à pasta quando o feed próprio está mudo",
    ""
    ),
    "2026-10-14|23:15|Rattrapage des flux sous-approvisionnes + pages vides suivies (borne 3)" to ChangelogTranslation(
    "Recuperação dos feeds com poucos artigos + páginas vazias seguidas (limite 3)",
    ""
    ),
    "2026-10-14|22:29|Connexion: premiere synchro en un seul passage (plus de synchro + backfill)" to ChangelogTranslation(
    "Ligação: primeira sincronização numa só passagem (sem mais sincronização + backfill)",
    ""
    ),
    "2026-10-14|22:20|Filtre lu/non-lu memorise par flux (defaut global conserve)" to ChangelogTranslation(
    "Filtro lido/não lido memorizado por feed (predefinição global mantida)",
    ""
    ),
    "2026-10-14|22:01|Sauvegarde/Restauration: vue dediee sous Comptes + date de derniere sauvegarde" to ChangelogTranslation(
    "Cópia de segurança/Restauro: vista dedicada em Contas + data da última cópia",
    ""
    ),
    "2026-10-14|15:54|Cache et desabonnement: purger aussi le contenu Readability (content, traces)" to ChangelogTranslation(
    "Cache e cancelamento: limpa também o conteúdo Readability (content, vestígios)",
    ""
    ),
    "2026-10-14|15:36|Backfill par flux avec arret au quota; read-later pagine jusqu epuisement" to ChangelogTranslation(
    "Backfill por feed com paragem na quota; read-later paginado até ao fim",
    ""
    ),
    "2026-10-14|14:58|Backfill: rafraichit listes et compteurs apres la taille (sinon perimes)" to ChangelogTranslation(
    "Backfill: atualiza listas e contadores após o corte (senão ficam desatualizados)",
    ""
    ),
    "2026-10-14|14:18|Desabonnement serveur: articles et miniatures des flux retires supprimes" to ChangelogTranslation(
    "Cancelamento no servidor: artigos e miniaturas dos feeds removidos apagados",
    ""
    ),
    "2026-10-14|13:42|Nouveau flux: approvisionnement dedie a la decouverte (memes bornes)" to ChangelogTranslation(
    "Novo feed: carregamento dedicado à descoberta (mesmos limites)",
    ""
    ),
    "2026-10-14|13:20|Reglages: historique renomme (3 mois defaut, hors favoris), echelle accueil rebesee, source favicons + regle export" to ChangelogTranslation(
    "Definições: histórico renomeado (3 meses por omissão, fora dos favoritos), escala do ecrã inicial redimensionada, origem dos favicons + regra de exportação",
    ""
    ),
    "2026-10-14|12:47|Backfill: etapes taille et miniatures annoncees (plus de bandeau fige)" to ChangelogTranslation(
    "Backfill: etapas de corte e miniaturas anunciadas (sem mais barra bloqueada)",
    ""
    ),
    "2026-10-14|12:38|Backfill: compteur historique borne au plafond (lus/plafond, jamais inverse)" to ChangelogTranslation(
    "Backfill: contador histórico limitado ao teto (lidos/teto, nunca invertido)",
    ""
    ),
    "2026-10-14|11:26|Deconnexion: annulation non avalee, menage ordonne, balayage orphelins" to ChangelogTranslation(
    "Desconexão: cancelamento não engolido, limpeza ordenada, varrimento de órfãos",
    ""
    ),
    "2026-10-14|10:34|Backfill borne au quota et a la fenetre historique (reglage mois exporte, compteur X/Y)" to ChangelogTranslation(
    "Backfill limitado à quota e à janela histórica (definição dos meses exportada, contador X/Y)",
    ""
    ),
    "2026-10-14|08:56|1ere connexion: accueil vivant de suite, synchro puis historique sequences, deconnexion annule tout" to ChangelogTranslation(
    "Primeira ligação: ecrã inicial logo vivo, sincronização e depois histórico em sequência, a desconexão cancela tudo",
    ""
    ),
    "2026-10-14|08:18|Connexion Feedly: retour Accueil des le jeton, premiere synchro ensuite" to ChangelogTranslation(
    "Ligação Feedly: regresso ao ecrã inicial assim que chega o token, primeira sincronização a seguir",
    ""
    ),
    "2026-10-14|01:12|Backfill: taille au quota avant les miniatures (ni images perdues ni repousse)" to ChangelogTranslation(
    "Backfill: corte na quota antes das miniaturas (nem imagens perdidas nem adiadas)",
    ""
    ),
    "2026-10-14|01:03|Synchro manuelle sans source: message au lieu du pipeline a vide (dont favicons)" to ChangelogTranslation(
    "Sincronização manual sem fontes: mensagem em vez do pipeline vazio (favicons incluídos)",
    ""
    ),
    "2026-10-14|00:53|Doc: Feedly sans client ID (page integree + jeton de session), OAuth generique pour Inoreader" to ChangelogTranslation(
    "Doc: Feedly sem client ID (página integrada + token de sessão), OAuth genérico para o Inoreader",
    ""
    ),
    "2026-10-14|00:30|OAuth: retour Accueil (pas Comptes) avant la premiere synchro" to ChangelogTranslation(
    "OAuth: regresso ao ecrã inicial (não Contas) antes da primeira sincronização",
    ""
    ),
    "2026-10-14|00:23|Lancement: pas de synchro sans source; pas de favicons au lancement (manuel inchange)" to ChangelogTranslation(
    "Arranque: sem sincronização sem fontes; sem favicons no arranque (manual inalterado)",
    ""
    ),
    "2026-10-14|00:16|OAuth webview: retour comptes des le jeton, premiere synchro dans le scope du modele" to ChangelogTranslation(
    "OAuth webview: regresso às contas assim que chega o token, primeira sincronização no scope do modelo",
    ""
    ),
    "2026-10-14|00:11|Deconnexion: le dialogue annonce la suppression des articles et miniatures" to ChangelogTranslation(
    "Desconexão: o diálogo anuncia a eliminação dos artigos e miniaturas",
    ""
    ),
    "2026-10-14|00:05|OAuth webview: retour automatique a la page des comptes apres connexion reussie" to ChangelogTranslation(
    "OAuth webview: regresso automático à página das contas após ligação bem-sucedida",
    ""
    ),
    "2026-10-13|23:59|429: delai via X-RateLimit-Reset de Feedly (affiche le header), libelle heures" to ChangelogTranslation(
    "429: espera via X-RateLimit-Reset do Feedly (mostra o header), rótulo em horas",
    ""
    ),
    "2026-10-13|23:51|Bandeau: boutons haut-bas a 8dp; accueil vide explique; 429 Feedly avec delai; reconciliation/read-later insensibles aux erreurs" to ChangelogTranslation(
    "Barra: botões cima-baixo a 8dp; ecrã inicial vazio explicado; 429 do Feedly com espera; reconciliação/read-later insensíveis aos erros",
    ""
    ),
    "2026-10-13|23:26|Boutons haut-bas souleves au-dessus du bandeau quand il est visible" to ChangelogTranslation(
    "Botões cima-baixo levantados acima da barra quando está visível",
    ""
    ),
    "2026-10-13|23:21|Read later: saute l import quand le tableau est inchange (hash des IDs)" to ChangelogTranslation(
    "Read later: salta a importação quando a lista está inalterada (hash dos IDs)",
    ""
    ),
    "2026-10-13|22:55|Synchro: Read later en parallele des miniatures (supervisorScope, Read later silencieux)" to ChangelogTranslation(
    "Sincronização: Read later em paralelo às miniaturas (supervisorScope, Read later silencioso)",
    ""
    ),
    "2026-10-13|22:51|Synchro sans perimetre, y compris sur les favoris Read later (supprime reloadReadLater)" to ChangelogTranslation(
    "Sincronização sem âmbito, incluindo nos favoritos Read later (remove reloadReadLater)",
    ""
    ),
    "2026-10-13|22:37|Retention: ne balaie que les flux en depassement (GROUP BY au lieu de tous les flux)" to ChangelogTranslation(
    "Retenção: varre apenas os feeds acima do limite (GROUP BY em vez de todos os feeds)",
    ""
    ),
    "2026-10-12|23:55|Reconciliation: fusionne les deux lectures en une requete (id, unread) par paquet" to ChangelogTranslation(
    "Reconciliação: junta as duas leituras numa só chamada (id, unread) por lote",
    ""
    ),
    "2026-10-12|23:49|Uniformise les paquets SQLite a 500 (miniatures, etats lus, suppressions)" to ChangelogTranslation(
    "Uniformiza os lotes SQLite em 500 (miniaturas, estados lidos, eliminações)",
    ""
    ),
    "2026-10-12|23:43|Miniatures: palier de progression temporel (200 ms max) au lieu du palier par nombre" to ChangelogTranslation(
    "Miniaturas: atualização da progressão por tempo (200 ms máx.) em vez de por número",
    ""
    ),
    "2026-10-12|23:38|Miniatures: palier de progression adaptatif (5 pour cent du total, min 1)" to ChangelogTranslation(
    "Miniaturas: patamar de progresso adaptativo (5 por cento do total, mín 1)",
    ""
    ),
    "2026-10-12|23:30|Miniatures: compteur 0/total immediat; index couvrant pour pendingThumbUrls (DB v5)" to ChangelogTranslation(
    "Miniaturas: contador 0/total imediato; índice de cobertura para pendingThumbUrls (DB v5)",
    ""
    ),
    "2026-10-12|23:17|Supprime la synchro planifiee Worker (synchro uniquement app ouverte)" to ChangelogTranslation(
    "Remove a sincronização agendada Worker (sincro só com a app aberta)",
    ""
    ),
    "2026-10-12|23:05|Sync: etape Reception precise la source (Feedly/flux locaux); message Pas de reseau sans reseau" to ChangelogTranslation(
    "Sync: a fase Receção indica a origem (Feedly/fluxos locais); mensagem Sem rede sem rede",
    ""
    ),
    "2026-10-12|22:53|Refresh sans indicateur; Worker sur pipeline partage avec indicateurs (barre+bandeau)" to ChangelogTranslation(
    "Refresh sem indicador; Worker no pipeline partilhado com indicadores (barra+banner)",
    ""
    ),
    "2026-10-12|17:39|Retention au seul quota par flux, purge 30 jours supprimee" to ChangelogTranslation(
    "Retenção apenas com a quota por fluxo, purga de 30 dias removida",
    ""
    ),
    "2026-10-12|17:20|Toast applicatif remonte au-dessus du bandeau (setGravity sans effet depuis API 30)" to ChangelogTranslation(
    "Toast da app sobe acima do banner (setGravity sem efeito desde a API 30)",
    ""
    ),
    "2026-10-12|17:16|Actualiser favicons : progression dans la snackbar (syncMsg), plus de toasts" to ChangelogTranslation(
    "Atualizar favicons: progresso na snackbar (syncMsg), sem mais toasts",
    ""
    ),
    "2026-10-12|16:57|Actualiser favicons : favicons uniquement, ne touche plus aux miniatures" to ChangelogTranslation(
    "Atualizar favicons: apenas favicons, já não mexe nas miniaturas",
    ""
    ),
    "2026-10-12|16:52|Vider le cache ne supprime plus les articles (images uniquement)" to ChangelogTranslation(
    "Limpar a cache já não elimina os artigos (apenas imagens)",
    ""
    ),
    "2026-10-12|16:41|Synchro: pas de bandeau sans message (refresh allume syncing sans syncMsg) + effet unique" to ChangelogTranslation(
    "Sincro: sem banner sem mensagem (refresh liga syncing sem syncMsg) + efeito único",
    ""
    ),
    "2026-10-12|16:30|Synchro: bandeau flottant d'origine (padding 12dp du slot par defaut) + bandeau persistant jusqu'au message final" to ChangelogTranslation(
    "Sincro: banner flutuante original (padding 12dp do slot predefinido) + banner persistente até à mensagem final",
    ""
    ),
    "2026-10-12|16:21|Synchro: bandeau via SnackbarHost d'origine + slot live (meme geometrie, compteur sans flicker)" to ChangelogTranslation(
    "Sincro: banner via SnackbarHost original + slot live (mesma geometria, contador sem flicker)",
    ""
    ),
    "2026-10-12|16:12|Synchro: compteur de miniatures dans le bandeau (Téléchargement des miniatures… X/Y)" to ChangelogTranslation(
    "Sincro: contador de miniaturas no banner (Transferência das miniaturas… X/Y)",
    ""
    ),
    "2026-10-12|14:21|Ajout de la date de génération de l'APK sous la version" to ChangelogTranslation(
    "Adicionada a data de geração do APK sob a versão",
    ""
    ),
    "2026-10-12|02:26|Synchro: barre au-dessus du titre sur toutes les vues (Column explicite pour ne pas etre couverte par TopAppBar)" to ChangelogTranslation(
    "Sincro: barra acima do título em todas as vistas (Column explícita para não ser coberta pela TopAppBar)",
    ""
    ),
    "2026-10-11|23:20|UI: barre de progression de synchronisation (SyncProgress) visible depuis toutes les vues" to ChangelogTranslation(
    "UI: barra de progresso da sincronização (SyncProgress) visível a partir de todas as vistas",
    ""
    ),
    "2026-10-11|22:56|UI: snackbar de synchronisation persistante au niveau racine avec durée indéfinie par étape et mise à jour lors des changements de vue" to ChangelogTranslation(
    "UI: snackbar de sincronização persistente ao nível da raiz, com duração indefinida por fase e atualização ao mudar de vista",
    ""
    ),
    "2026-10-11|16:45|Reglages: bouton favicons resserre (padding + retour ligne)" to ChangelogTranslation(
    "Definições: botão de favicons mais compacto (padding + quebra de linha)",
    ""
    ),
    "2026-10-11|16:36|Reglages: bouton favicons/miniatures tonal avec icone + progression" to ChangelogTranslation(
    "Definições: botão favicons/miniaturas tonal com ícone + progresso",
    ""
    ),
    "2026-10-11|16:30|Reglages: actualisation images dans le modele (survit a la navigation) + toasts etapes, bouton renomme" to ChangelogTranslation(
    "Definições: atualização de imagens no modelo (sobrevive à navegação) + toasts das fases, botão renomeado",
    ""
    ),
    "2026-10-11|16:13|Synchro: etapes miniatures + favicons (syncFavicons a chaque synchro)" to ChangelogTranslation(
    "Sincro: fases miniatura + favicons (syncFavicons a cada sincro)",
    ""
    ),
    "2026-10-11|16:07|Synchro: grandes etapes dans le bandeau (envoi, articles, Read later)" to ChangelogTranslation(
    "Sincro: fases principais no banner (envio, artigos, Read later)",
    ""
    ),
    "2026-10-11|16:00|Accueil: pull-to-refresh (rond geste uniquement); delai rond 300->100ms" to ChangelogTranslation(
    "Início: pull-to-refresh (círculo apenas no gesto); atraso do círculo 300->100 ms",
    ""
    ),
    "2026-10-11|15:54|Pull-to-refresh: le rond s'efface au relachement, la synchro garde barre+bouton" to ChangelogTranslation(
    "Pull-to-refresh: o círculo desaparece ao largar, a sincro mantém barra+botão",
    ""
    ),
    "2026-10-11|15:43|Pull-to-refresh: le rond ne suit que le geste, plus les synchros de fond" to ChangelogTranslation(
    "Pull-to-refresh: o círculo só segue o gesto, já não as sincros em segundo plano",
    ""
    ),
    "2026-10-11|15:35|Favicons: Actualiser vide et re-telecharge aussitot (abonnements + miniatures)" to ChangelogTranslation(
    "Favicons: Atualizar limpa e volta a descarregar de imediato (subscrições + miniaturas)",
    ""
    ),
    "2026-10-11|15:10|Synchro manuelle: annulee (pas de queue) si une synchro est en cours" to ChangelogTranslation(
    "Sincro manual: cancelada (sem fila) se uma sincro estiver em curso",
    ""
    ),
    "2026-10-11|15:04|Synchro: verrou partage (un seul telechargement a la fois), fraicheur reverify sous verrou" to ChangelogTranslation(
    "Sincro: bloqueio partilhado (só um download de cada vez), frescura reverificada sob bloqueio",
    ""
    ),
    "2026-10-11|14:37|Synchro: lancement, bouton et planifiee identiques (file + articles + Read later); lancement coupe = rien recupere" to ChangelogTranslation(
    "Sincro: arranque, botão e agendada idênticos (fila + artigos + Read later); arranque cortado = nada recuperado",
    ""
    ),
    "2026-10-11|00:19|Favoris: filtre par défaut défini sur « Tous les favoris » (all)" to ChangelogTranslation(
    "Favoritos: filtro predefinido definido em « Todos os favoritos » (all)",
    ""
    ),
    "2026-10-11|00:04|Build: sign release build with debug key for testing/installation" to ChangelogTranslation(
    "Build: assina a build release com a chave debug para testes/instalação",
    ""
    ),
    "2026-10-10|23:55|Build & features: ajout sauvegarde des lus locaux, correction de recherche, APK release" to ChangelogTranslation(
    "Build e funcionalidades: adicionada a cópia dos lidos locais, correção da pesquisa, APK release",
    ""
    ),
    "2026-10-10|23:17|Etoile Feedly = Read Later du compte (markAsSaved/markAsUnsaved)" to ChangelogTranslation(
    "Estrela Feedly = Read Later da conta (markAsSaved/markAsUnsaved)",
    ""
    ),
    "2026-10-10|22:17|Vues liste/compacte: espace sous le dernier article (boutons haut/bas)" to ChangelogTranslation(
    "Vistas lista/compacta: espaço sob o último artigo (botões cima/baixo)",
    ""
    ),
    "2026-10-10|22:12|Comptes Instapaper: retire la ligne d'etat dossiers+tags" to ChangelogTranslation(
    "Contas Instapaper: removida a linha de estado pastas+tags",
    ""
    ),
    "2026-10-10|21:58|Sessions expirees: detection 401/403 + reinvite dans Comptes" to ChangelogTranslation(
    "Sessões expiradas: deteção 401/403 + novo convite em Contas",
    ""
    ),
    "2026-10-10|21:49|Instapaper: session web auto a la connexion, plus de second bouton" to ChangelogTranslation(
    "Instapaper: sessão web automática na ligação, sem mais segundo botão",
    ""
    ),
    "2026-10-10|21:43|Comptes Instapaper: options d'envoi seulement si connecte" to ChangelogTranslation(
    "Contas Instapaper: opções de envio só se ligado",
    ""
    ),
    "2026-10-10|18:06|Instapaper: dossiers + tags via session web, sans cle ni OAuth" to ChangelogTranslation(
    "Instapaper: pastas + tags via sessão web, sem chave nem OAuth",
    ""
    ),
    "2026-10-10|00:17|Instapaper: dossier + tags au choix via API v2 (mode direct inchange)" to ChangelogTranslation(
    "Instapaper: pasta + tags à escolha via API v2 (modo direto inalterado)",
    ""
    ),
    "2026-10-09|23:45|Swipes liste: seuil double (144 px, course 320 px)" to ChangelogTranslation(
    "Swipes na lista: limiar duplo (144 px, curso 320 px)",
    ""
    ),
    "2026-10-09|23:40|Synchro lancement: meme message que synchro manuelle" to ChangelogTranslation(
    "Sincro no arranque: mesma mensagem da sincro manual",
    ""
    ),
    "2026-10-09|23:35|Worker: meme fenetre anti-doublon qu'au lancement" to ChangelogTranslation(
    "Worker: mesma janela anti-duplicado do arranque",
    ""
    ),
    "2026-10-09|23:09|Lancement sans synchro: ni animation ni chargement bruyant" to ChangelogTranslation(
    "Arranque sem sincronização: nem animação nem carregamento ruidoso",
    ""
    ),
    "2026-10-09|22:57|Synchro sautee au lancement: totalement silencieuse" to ChangelogTranslation(
    "Sincronização saltada no arranque: totalmente silenciosa",
    ""
    ),
    "2026-10-09|22:36|Synchro lancement: fenetre = frequence (defaut 10 min)" to ChangelogTranslation(
    "Sincronização no arranque: janela = frequência (predefinição 10 min)",
    ""
    ),
    "2026-10-09|19:51|Reglages: icones d'article dans une modale" to ChangelogTranslation(
    "Definições: ícones do artigo numa janela modal",
    ""
    ),
    "2026-10-09|19:15|Article: icones d'action configurables (choix + ordre)" to ChangelogTranslation(
    "Artigo: ícones de ação configuráveis (escolha + ordem)",
    ""
    ),
    "2026-10-09|19:02|Article: le voisin ouvert par swipe repart du haut" to ChangelogTranslation(
    "Artigo: o vizinho aberto com o swipe começa do topo",
    ""
    ),
    "2026-10-09|11:27|Listes de flux: tirer vers le bas synchronise" to ChangelogTranslation(
    "Listas de feeds: puxar para baixo sincroniza",
    ""
    ),
    "2026-10-08|23:21|Article: ajout du bouton Instapaper à gauche du bouton favoris" to ChangelogTranslation(
    "Artigo: adicionado o botão Instapaper à esquerda do botão de favoritos",
    ""
    ),
    "2026-10-08|18:14|A propos: mention OpenCode, Muse Spark et auteur" to ChangelogTranslation(
    "Acerca de: menção a OpenCode, Muse Spark e autor",
    ""
    ),
    "2026-10-08|18:03|Sauvegarde: secrets proteges, stats sans doublons, favoris affiches" to ChangelogTranslation(
    "Cópia de segurança: segredos protegidos, estatísticas sem duplicados, favoritos apresentados",
    ""
    ),
    "2026-10-08|17:32|Swipe vers la droite configurable (memes options que vers la gauche)" to ChangelogTranslation(
    "Swipe para a direita configurável (mesmas opções que para a esquerda)",
    ""
    ),
    "2026-10-08|15:09|Reconcile: IDs seuls + skip si total inchange (1 appel au lieu de N pages)" to ChangelogTranslation(
    "Reconciliação: apenas IDs + skip se o total não muda (1 chamada em vez de N páginas)",
    ""
    ),
    "2026-10-08|14:51|Images: plus de borne, tout le stock en une passe (recents d'abord)" to ChangelogTranslation(
    "Imagens: sem limite, todo o stock numa passagem (recentes primeiro)",
    ""
    ),
    "2026-10-08|14:36|Images: 120 recentes par passe, plafond 10 Mo, marquage groupe" to ChangelogTranslation(
    "Imagens: 120 recentes por passagem, limite de 10 MB, marcação agrupada",
    ""
    ),
    "2026-10-08|12:28|Sync: flux RSS locaux et comptes en parallele, miniatures x6, log duree" to ChangelogTranslation(
    "Sincronização: feeds RSS locais e contas em paralelo, miniaturas x6, log da duração",
    ""
    ),
    "2026-10-08|12:20|Titres de vues: icone du drawer a gauche (favicon seul en flux precis)" to ChangelogTranslation(
    "Títulos das vistas: ícone do drawer à esquerda (só favicon no feed específico)",
    ""
    ),
    "2026-10-08|12:14|Curseur position Stats/Reglages/Comptes + Favoris en tete du raccourci" to ChangelogTranslation(
    "Cursor de posição Estatísticas/Definições/Contas + Favoritos no topo do atalho",
    ""
    ),
    "2026-10-08|12:06|Reglages: raccourci et glissement en listes deroulantes" to ChangelogTranslation(
    "Definições: atalho e deslize em listas pendentes",
    ""
    ),
    "2026-10-08|12:01|Reglages: lignes de pastilles defilantes (Aucun accessible)" to ChangelogTranslation(
    "Definições: linhas de pastilhas deslizantes («Nenhum» acessível)",
    ""
    ),
    "2026-10-08|11:57|Swipe article configurable: favoris (defaut), lu/non-lu, partager, Instapaper, aucun" to ChangelogTranslation(
    "Swipe do artigo configurável: favoritos (predefinição), lido/não lido, partilhar, Instapaper, nenhum",
    ""
    ),
    "2026-10-08|11:50|Comptes: 3 sections (agregateur + Vos comptes, RSS locaux, services tiers)" to ChangelogTranslation(
    "Contas: 3 secções (agregador + As tuas contas, RSS locais, serviços de terceiros)",
    ""
    ),
    "2026-10-08|11:40|Comptes: Feedly/RSS d'abord, comptes tiers (Inoreader, Instapaper) ensuite" to ChangelogTranslation(
    "Contas: primeiro Feedly/RSS, depois as contas de terceiros (Inoreader, Instapaper)",
    ""
    ),
    "2026-10-08|09:27|Instapaper: compte dans Comptes + envoi via raccourci (Simple API)" to ChangelogTranslation(
    "Instapaper: conta em Contas + envio pelo atalho (Simple API)",
    ""
    ),
    "2026-10-08|00:42|Listes: indicateur visuel de position verticale" to ChangelogTranslation(
    "Listas: indicador visual da posição vertical",
    ""
    ),
    "2026-10-08|00:23|Accueil: logo + boutons haut/bas; article: swipe precedent/suivant" to ChangelogTranslation(
    "Início: logótipo + botões cima/baixo; artigo: swipe anterior/seguinte",
    ""
    ),
    "2026-10-08|00:00|Tailles texte: 100% = ancien 125% (menu) et 110% (accueil)" to ChangelogTranslation(
    "Tamanhos de texto: 100% = antigo 125% (menu) e 110% (início)",
    ""
    ),
    "2026-10-07|23:43|Sync: indicateur compteur + Worker + repli sans animations; lu/non-lu sans flash; taille texte Accueil; message fin Synchronisation terminée" to ChangelogTranslation(
    "Sincronização: indicador contador + Worker + fallback sem animações; lido/não lido sem flash; tamanho do texto Início; mensagem final «Sincronização concluída»",
    ""
    ),
    "2026-10-07|22:45|Theme: fond jour defaut #D0D0CE" to ChangelogTranslation(
    "Tema: fundo claro predefinido #D0D0CE",
    ""
    ),
    "2026-10-07|22:42|Sessions auto: readability, filtre non-lus, entites HTML, divers UI" to ChangelogTranslation(
    "Sessões automáticas: readability, filtro não lidos, entidades HTML, vários UI",
    ""
    ),
    "2026-10-07|22:37|Theme: fond jour defaut #FAFAFA, parseHexColor corrige (plantage picker)" to ChangelogTranslation(
    "Tema: fundo claro predefinido #FAFAFA, parseHexColor corrigido (crash do picker)",
    ""
    ),
    "2026-10-07|00:17|Readability Frandroid: conteneurs explicites + anti-bruit tolerant; masque source en flux mono-site; version en bas du drawer" to ChangelogTranslation(
    "Readability Frandroid: contentores explícitos + anti-ruído tolerante; fonte oculta em feeds mono-site; versão no fundo do drawer",
    ""
    ),
    "2026-10-07|00:03|Filtre non-lus: l'oeil masque les lus collants; titre article -> navigateur externe; decode entites HTML des titres" to ChangelogTranslation(
    "Filtro não lidos: o olho esconde os lidos fixos; título do artigo -> navegador externo; descodificação das entidades HTML nos títulos",
    ""
    ),
    "2026-10-06|23:31|Feedly: connexion via OAuth PKCE, echange du code intercepte" to ChangelogTranslation(
    "Feedly: ligação via OAuth PKCE, troca do código intercetada",
    ""
    ),
    "2026-10-06|21:58|Nettoyage: supprime le code mort (requetes, providers, VM, worker)" to ChangelogTranslation(
    "Limpeza: removido o código morto (queries, providers, VM, worker)",
    ""
    ),
    "2026-10-06|02:27|Offline: miniatures d'articles en local (ThumbStore)" to ChangelogTranslation(
    "Offline: miniaturas dos artigos em local (ThumbStore)",
    "ThumbStore: um ficheiro por URL (SHA-1), descodificação subamostrada no formato magazine (largura do ecrã x 180dp), JPEG q85, transparência achatada sobre branco, gc órfãos/.tmp ; imageCached sobrevive a upsertArticles (REPLACE) via thumbFlagsOf, syncThumbs depois de syncDown/readLater/backfill/eliminação de conta, semáforo 4, respeito de Imagens offline e só Wi-Fi ; SyncWorker prefetch Coil substituído por repo.syncThumbs ; cacheSize inclui as miniaturas, clearCache/clearImages reiniciam o acompanhamento ; UI: miniaturas magazine/card/lista servidas do ficheiro local (thumbModel), toque no favicon/miniatura = lido/não lido nas 4 vistas (leadTap, senão abre o artigo), opção movida para o topo das definições com explicação ; DAO: pendingThumbUrls/allThumbUrls/markThumbCached/resetThumbsCached, prune devolve Int ; 3 testes ThumbStore"
    ),
    "2026-10-06|01:35|Backup: sortOrder dossiers/flux, file restauree non exportee, setByName sur" to ChangelogTranslation(
    "Cópia de segurança: sortOrder de pastas/feeds, fila restaurada não exportada, setByName seguro",
    "export/import de categories+subscriptions com sortOrder (fallback 0), RESTORED_STARRED em NON_EXPORTED_PREFS, a importação filtra tipos desconhecidos e conta apenas as escritas bem-sucedidas, fila restaurada intacta se a cópia não tiver favoritos, PrefEntry.LongPref para last_sync_at, setByName devolve Boolean (cast seguro, Int/Long interoperáveis), 2 testes unitários"
    ),
    "2026-10-06|01:24|UI compact: meta calee sur le titre, etoile de swipe superposee au bouton" to ChangelogTranslation(
    "UI compacta: meta alinhada ao título, estrela do swipe sobreposta ao botão",
    "favicon 24dp numa caixa clicável de 28dp, recuo da meta 36dp + fim no botão, SwipeToStar(starEnd, metaH), MetaLine alpha 0.7 e entrelinha reduzida, espaço 8dp antes de cada cabeçalho de dia, AGENTS.md: pilotagem ADB/UIAutomator"
    ),
    "2026-10-06|00:44|UI: tap favicon/avatar pour marquer lu/non-lu (pref tap_favicon_read)" to ChangelogTranslation(
    "UI: toque no favicon/avatar para marcar lido/não lido (pref tap_favicon_read)",
    "compacta: favicon clicável alinhado ao título, meta indentada, título não a negrito ; lista: imagem clicável, maxLines 3 ; Favoritos: scope bar em dois chips ; adicionado AGENTS.md (notas para agentes)"
    ),
    "2026-10-05|23:24|Ajout pref tap_favicon_read (tap favicon = marquer lu), exposee dans PressVM" to ChangelogTranslation(
    "Adicionada pref tap_favicon_read (toque no favicon = marcar lido), exposta em PressVM",
    ""
    ),
    "2026-10-05|01:09|Fix: favScopeArg retourne une portee vide pour le flux ordinaire (ne filtre plus sur starred)" to ChangelogTranslation(
    "Fix: favScopeArg devolve um âmbito vazio para o feed normal (já não filtra por starred)",
    ""
    ),
    "2026-10-05|00:56|Initial commit" to ChangelogTranslation(
    "Commit inicial",
    ""
    ),
)
