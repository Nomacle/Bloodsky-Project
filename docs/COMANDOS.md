# Comandos do BloodSky 1.6.0.1

A campanha em sobrevivência dispensa comandos. A raiz é `/bloodsky` e exige permissão de nível 2. Use Tab para completar nomes. Execute os exemplos como jogador. Use cheats habilitados no singleplayer ou permissão de operador no multiplayer. O modo de jogo não altera o acesso. As operações ainda verificam o estado da campanha. Um sonho usa Aventura temporariamente, mas ainda aceita o retorno pelo comando ou pelo atalho do diário.

## Conquistas e amuleto

Use Tab para escolher um ID curto como ritual ou stone2. Em advancement, [jogadores] usa o próprio executor por padrão. No console, informe um alvo. Aceita nomes de jogadores conectados e os seletores @s, @p e @a.

| Comando | Efeito |
|---|---|
| /bloodsky advancement list [jogadores] | Lista os 30 IDs. + obtida, - ausente, * pendente, × revogada, ! arquivo ou critério ausente. |
| /bloodsky advancement diagnose [jogadores] | Confere carregamento, progresso nativo, provas, fase e assistência. |
| /bloodsky advancement repair [jogadores] | Reavalia registros, remove bloqueios de revogação e tenta entregas pendentes. |
| /bloodsky advancement grant <id> [jogadores] | Concede apenas a conquista nativa. |
| /bloodsky advancement grant all [jogadores] | Concede todas sem executar a história nem entregar itens. |
| /bloodsky advancement revoke <id> [jogadores] | Retira o critério. Preserva os fatos da campanha. |
| /bloodsky advancement revoke all [jogadores] | Revoga somente as 30 conquistas do BloodSky. |
| /bloodsky amulet give <jogador> | Insere uma cópia de teste se houver espaço. Preserva o registro da entrega legítima. |
| /bloodsky amulet status <jogador> | Mostra equipamento, entrega, pendência e recargas em segundos. |
| /bloodsky amulet cooldown reset <jogador> | Libera as duas habilidades. |
| /bloodsky amulet diagnose <jogador> | Inclui modificador de saúde, vida máxima, espaço e cura. |

Os anúncios nativos seguem a gamerule announceAdvancements. As confirmações administrativas aparecem separadamente para quem executou o comando.

O comando progress complete ritual simula a etapa. Para a recompensa, conclua o ritual fisicamente com o diário na mão principal. A conquista é Descorrupção, com ID ritual. O comando de concessão altera somente o progresso nativo. A raiz também pode voltar a ser ativada pelo gatilho nativo do inventário.

## Sessões e conquistas

| Comando | Efeito |
|---|---|
| `/bloodsky dimension wonderland` | Inspeção sem limite de tempo ou prêmios. Também aceita dream e nightmare. Saia com return. |
| `/bloodsky dream wonderland 120` | Sessão completa de 120 segundos. Aceita normal, nightmare e wonderland com 5 a 600 segundos. Sem duração, usa 30 segundos. |
| `/bloodsky advancement test on` | Permite conceder conquistas em testes para o próprio operador. As conquistas concedidas persistem. |
| `/bloodsky advancement test off` | Retorna ao filtro normal. A opção de teste também se desliga ao desconectar. |

As sessões completas usam a mesma lista persistente de prêmios do sono natural. O modo de teste controla conquistas e não interfere na entrega de itens. Os três baús do País das Maravilhas oferecem o mesmo disco uma única vez por participante e ciclo. A concessão artificial de pedras ou a alteração do relógio marca a respectiva progressão até o próximo ciclo.

## Controles da versão 1.5

| Comando | Alcance |
|---|---|
| `/bloodsky day get` e `/bloodsky day set <1–20>` | Consulte o calendário ou altere o dia real do mundo ativo. A troca cancela eventos, recalcula as chegadas e tira a simulação visual. Definir 20 inicia o encerramento. |
| `/bloodsky event list` e `/bloodsky event status` | Catálogo e estado individual. Os cinco últimos IDs são registros de campanha. |
| `/bloodsky event trigger <id>` | Substitui o evento atual e tenta executar o ID no local. Requer campanha ativa, dimensão compatível e alvos válidos. Ignora o sorteio. A execução entra no registro real. Consulte [os 43 IDs](PROJETO.md). |
| `/bloodsky event stop [id]` | Encerra o evento ou cancela a preparação. Com um ID, verifica se ele está em curso. |
| `/bloodsky spawn <id> [1–20]` | Solicita até 20. A quantidade realizada depende dos limites e do terreno. |
| `/bloodsky corruption get`, `/bloodsky corruption set <0–20>` e `/bloodsky corruption auto` | Consulta, fixa o estágio visual na sessão ou retorna à curva natural. O estágio é um índice, de 0 a 20. O dia do mundo é independente. |
| `/bloodsky debug on` e `/bloodsky debug off` | Mostra ou oculta dados técnicos na última página. Vale para a sessão atual. |
| `/bloodsky give stone <id ou all>` | Entrega as pedras legítimas. IDs aceitos são hour, echo, name, distance e absence, com ou sem o sufixo _stone. Solicitar uma pedra posterior completa os pré-requisitos. Repetir recupera a cópia ausente do inventário. |
| `/bloodsky unlock portal <1–5 ou all>` | Avança até a abertura narrativa, agenda as ilhas e os destinos e sai da preparação isolada. Consulte portal status para acompanhar o carregamento. |
| `/bloodsky unlock dimension <id ou all>` | Equivalente pelo nome curto ou interno de uma das cinco dimensões. |
| `/bloodsky unlock chapter <id ou all>` | Libera a leitura individual. Aceita os cinco nomes curtos, bestiary e dreams. Não concede itens. |
| `/bloodsky progress get` | Lê fase, dia, pedras e resumo do diretor. |
| `/bloodsky progress set <1–10>` e `/bloodsky progress advance` | Progride até a etapa ou avança uma. Etapas 1 a 4 correspondem à abertura, folha erguida, sinal no céu e primeira entrada. Etapas 5 a 9 registram as cinco pedras em ordem. A 10 quebra a maldição. A escolha continua reservada ao responsável. |
| `/bloodsky progress complete <objetivo>` | Aceita first_gate, hour_stone, echo_stone, name_stone, distance_stone, absence_stone ou ritual. |
| `/bloodsky progress repair` | Recalcula a sequência de pedras, conserva créditos fora de ordem, retoma pedidos pendentes e encerra o evento atual. Preserva a escolha final. |

As mudanças de progresso são coletivas, só avançam e ficam bloqueadas durante visitas de teste, viagem pendente e após a cura. Use o reinício confirmado se precisar recomeçar. Em inventário cheio, libere espaço e use a recuperação pelo livro. O número de pedras no estado do mundo define a progressão.

## Diagnóstico de entidades e estruturas

| Comando | Resultado esperado |
|---|---|
| `/bloodsky entity list` | Lista os 15 IDs válidos. |
| `/bloodsky spawn vulto` | Busca um ponto seguro a 10–15 blocos, de preferência fora do centro da visão. O ID alternativo é `silhouette`. |
| `/bloodsky spawn mimic` | Invoca um ator pelo ID. Só anuncia a posição se a criação tiver sucesso. |
| `/bloodsky debug spawn wanderer` | Mostra dia, contagem local, chance específica do Vulto quando aplicável e espera natural em ticks. Também tenta invocar. A invocação manual ignora o sorteio diário. |
| `/bloodsky debug structures` | Mostra os cinco prazos, janelas de sorteio já resolvidas, pedidos pendentes, construção concluída, liberação narrativa, índice de busca e vistoria atual. Os indicadores usam 0 ou 1. |
| `/bloodsky debug corruption` | Mostra dia real, estágio visual, posição consultada e grau calculado de 0 a 5. O valor é uma previsão, não uma leitura do quadro renderizado. |

## Consultas e testes

| Comando | Efeito |
|---|---|
| `/bloodsky help` | Resume os grupos disponíveis. |
| `/bloodsky status` | Exibe dia, estágio visual, fase, total de pedras, rotas liberadas, estruturas e estado da maldição. |
| `/bloodsky skip day 10` | Define o dia entre 1 e 20 em uma campanha ativa, cancela o teste visual e atualiza as revelações iniciais. Recuar o dia preserva as conquistas. O dia 20 inicia o colapso real. |
| `/bloodsky corruption 19` | Simula só a aparência de um dia de 0 a 20 na sessão. Zero restaura a imagem. O 20 não dispara o final. |
| `/bloodsky corruption auto` | Volta a seguir o calendário. Uma troca de dimensão também recria a sessão. |
| `/bloodsky dimension list` | Lista os destinos aceitos. |
| `/bloodsky dimension meadow` | Prepara e visita um destino. As cinco visitas usam enigmas separados por jogador e não registram pedras da campanha. |
| `/bloodsky return` | Cancela uma viagem pendente ou retorna da visita ou do sonho. |
| `/bloodsky dream normal` | Prepara o sonho normal independentemente do sorteio natural. |
| `/bloodsky dream nightmare` | Prepara o pesadelo. |
| `/bloodsky dream wonderland` | Prepara o País das Maravilhas. |
| `/bloodsky dream stop` | Cancela a preparação ou acorda antes do limite escolhido. |
| `/bloodsky locate portal` | Verifica a próxima entrada da história, ou a primeira após a quinta pedra. |
| `/bloodsky locate portal red` | Confere a entrada indicada, inclusive se for necessário aguardar os chunks. |
| `/bloodsky locate structure archive` | Verifica a estrutura essencial pelo ID. A linha de coordenadas indica o portal. Clicar sugere um teletransporte para um piso próximo quando disponível. Confirme no chat. |
| `/bloodsky portal status` | Consulta a construção das cinco entradas, os cinco destinos e as liberações narrativas. |
| `/bloodsky portal prepare interior` | Solicita estrutura e destino para teste. Aguarde a montagem e use dimension interior para abrir a visita de teste. |
| `/bloodsky portal release interior` | Retira a marca administrativa da entrada. A estrutura fica no lugar. As regras narrativas voltam a valer. |
| `/bloodsky event list` | Lista os 43 identificadores, incluindo os registros de campanha. |
| `/bloodsky event footsteps` | Atalho para event trigger footsteps. Registra a ocorrência. |
| `/bloodsky event stop` | Interrompe o acontecimento e os efeitos ainda canceláveis. |
| `/bloodsky appear silhouette` | Solicita uma entidade perto da direção observada. Pode falhar se não houver espaço ou se o limite local tiver sido atingido. |

## Identificadores

| ID para dimension, portal e locate | Entrada | Nome interno para visit | Pedra |
|---|---|---|---|
| meadow | Casa | the_meadow | Hora |
| interior | Escola | the_interior | Eco |
| archive | Torre | the_archive | Nome |
| red | Arco | the_red | Distância |
| null | Janela | null | Ausência |

`dimension` também aceita `dream`, `nightmare`, `wonderland` e `overworld`. As consultas `locate portal` e `locate structure` também reconhecem o nome interno e o ID do bloco, como `archive_gate`. Mantiveram-se os atalhos `/bloodsky day 8`, `/bloodsky locate 1` a `5`, `/bloodsky locate meadow`, `/bloodsky visit the_meadow` e `/bloodsky dream 0` a `5`. Os índices de sonho 0/3, 1/4 e 2/5 formam pares.

Entidades disponíveis em `spawn`, `debug spawn`, `appear` e nos ovos do Criativo

`witness`, `other`, `shepherd`, `forgotten`, `tall_grass`, `listener`, `sleeper`, `mother`, `administrator`, `silhouette`, `mimic`, `wanderer`, `grinning_one`, `conductor`, `forgotten_echo`.

O ID antigo `forgotten` continua associado ao Arquivista da placa. O novo Esquecido fragmentado usa `forgotten_echo`. O Maestro aparece naturalmente apenas no País das Maravilhas. Os ovos e os comandos permitem testar fora de seu contexto.

## Reinício

- **`/bloodsky reset world confirm`** reinicia a campanha de todos no mundo atual, inclusive antes do dia 20. Recomeçam o calendário, a história, os registros de pedras, as sessões, os eventos e a geração de atores. Preserva construções, inventários e estruturas já instaladas. Itens antigos não substituem o registro de conclusão. Use em cópia de teste se deseja guardar o progresso.
- **`/bloodsky reset instance confirm`** restaura os indicadores locais do menu do jogador. Um mundo local perdido fica marcado para reiniciar a história ao entrar como dono. O comando não reinicia um servidor dedicado nem fecha o cliente em uma partida.

Depois do selo, a viagem de teste fica bloqueada. A recuperação local também pode ser feita pelo menu secreto descrito em INSTALACAO.md.
