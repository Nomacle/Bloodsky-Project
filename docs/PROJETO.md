# Projeto BloodSky

## Campanha

O diário apresenta o Resíduo e as falhas de um mundo que tenta conservar suas memórias. As entradas celestes levam ao Prado, Interior, Arquivo, The Red e NULL. As pistas conduzem pelas pedras da Hora, Eco, Nome, Distância e Ausência. Reúna também as cinco memórias opcionais antes de ativar o Núcleo de Memória. O ritual encerra a corrupção, fecha os portais e concede a Âncora da Realidade aos jogadores conectados. As escolhas e o epílogo continuam no diário. Sem a cura, o dia 20 desencadeia o colapso.

## Arquitetura

| Pacote | Função |
|---|---|
| campaign | Estado, calendário, eventos e regras de progressão |
| world | Persistência, portais, sonhos, comandos, conquistas e recompensa |
| event | Agendamento e execução dos acontecimentos pelo Event Director |
| entity e client | IA, modelos GeckoLib, animações, diário, áudio e ambiente |
| network | Sincronização de estado entre servidor e cliente |
| cinematic | Interfaces para cenas futuras e integração opcional |

## Limitações conhecidas na Alpha

- Em terreno sem espaço, bordas, chunks lentos ou após salto grande no calendário, a montagem de entradas pode ultrapassar o prazo.
- Em mundos da 1.5.0, a recuperação da Âncora depende dos registros de participação e ritual disponíveis no save.
- A entrega foi compilada e verificada fora do jogo. A navegação do Sorridente, as animações e o comportamento com outros mods ainda precisam de testes em partida.

## Planejamento

- **1.6.1** — Cutscene do final ruim e comando administrativo de finais.
- **1.6.2** — Cutscene do final bom.
- **2.0.0** — Marco de retomada com escopo a definir após os testes da Alpha.

O desenvolvimento está temporariamente suspenso. As versões planejadas não têm data.
