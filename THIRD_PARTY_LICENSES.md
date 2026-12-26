# Créditos e procedência

## Material do autor
O projeto BloodSky 0.1 e os recursos fornecidos são de GitStudio, Carlos, Linconl, João e Luís, conforme a autoria declarada na base. Referência histórica [Bloodsky-Project](https://github.com/Nomacle/Bloodsky-Project). A cópia local fornecida foi a origem do trabalho. A licença do projeto permanece indefinida em LICENSE.txt, com All Rights Reserved nos metadados. O trabalho não concede licença pública de redistribuição do projeto.

Foram conservados o logotipo, os PNGs originais de glitch, glitch_key, glitch_portal, blood_plate e steak_block e os indicadores de animação associados. Texturas de símbolos e fratura foram redesenhadas após a inspeção de cores. A pasta de substituições globais assets/minecraft do kit foi isolada em .local/legacy-overrides e excluída de ambos os pacotes. Incluía quatro OGG idênticos de menu (SHA-256 F672D61AA50FC1A22C5651F7D60B40C77AA90E79B747522B174E405AD25F6153), áudio de viagem, shaders, textos, panorama, botões e nuvens, sem documentação individual de direitos. Nenhum deles é utilizado. CREDITS.txt conserva os agradecimentos do kit.

## Novos recursos

O código, as formas, as traduções, os desenhos e os efeitos foram produzidos para esta entrega. As gravações instrumentais foram geradas para BloodSky com OpenAI Sound a partir da direção fornecida. A montagem da abertura e da resolução usa a mesma fonte, com ajuste de duração e ganho. OGG Vorbis em src/main/resources/assets/bloodsky/sounds. Os ruídos e impactos foram sintetizados para este projeto conforme o documento 08. Não foram incorporadas gravações de catálogo, amostras externas, fontes, texturas ou modelos de terceiros. O mod referencia blocos, tipografia e classes do jogo por suas APIs, sem distribuir o jogo.

## Componente de terceiros no pacote de fontes

| Recurso | Autor | Origem | Licença e texto | Alterações | Caminho |
|---|---|---|---|---|---|
| Gradle Wrapper recebido, distribuição alvo 8.8 | Gradle Inc. e colaboradores | [Gradle](https://github.com/gradle/gradle/tree/v8.8.0) | [Apache License 2.0](https://www.apache.org/licenses/LICENSE-2.0), texto local em licenses/Gradle-LICENSE.txt | Sem alterações no Wrapper | gradle/wrapper, gradlew, gradlew.bat |

O JAR não empacota Gradle, Forge, Java, Minecraft, Gson, Python, Pillow, NumPy nem SoundFile. A documentação de dependências descreve as ferramentas de compilação e de teste.

## Atualização 1.0.0

Os novos desenhos do livro, símbolos, ícones e texturas de portal são originais e reproduzíveis por tools/finish.py. As cores dos ovos usam o modelo nativo por referência. O Outro utiliza a aparência disponível no cliente durante a renderização. Nenhuma skin é copiada para o pacote. Não houve inclusão de novos recursos externos. A entrega conserva a autoria e a trilha da base local.

## Atualização 1.1.0

Os atlas UV, desenhos de materiais, objetos, ícones e máscaras celestes foram produzidos para o projeto em tools/upgrade.py. A inscrição do cenário usa a fonte padrão do Pillow rasterizada. Os dois sons do Vulto derivam de step_echo_0 e breath da base do BloodSky, com mudança de duração, ganho e eco. Nenhuma gravação externa foi acrescentada. A máscara de nuvens é consultada no pacote ativo do jogador. As texturas nativas dos modelos de blocos, as aparências de jogadores e a máscara de nuvens não são redistribuídas.

## Atualização 1.2.0

Materiais, ícones, campos dos portais, máscaras de rachadura e capa são desenhos originais do projeto reproduzíveis com tools/refine.py. O mod lê pixels do pacote de recursos local do jogador em memória. Nenhuma textura de Minecraft, capa de outro jogo ou faixa externa foi incluída. Os áudios da 1.1.0 foram mantidos.

O estudo de legibilidade usou a [entrevista da Mojang com Jasper Boerstra](https://www.minecraft.net/en-us/article/try-new-minecraft-textures) e o [guia de pixel art do Pixel Joint](https://pixeljoint.com/forum/forum_posts.asp?TID=11299). O [guia de modelos do Forge](https://docs.minecraftforge.net/en/1.20.1/rendering/modelloaders/bakedmodel/) serviu de referência técnica. Não houve incorporação de imagens nem de trechos desses trabalhos.

## Living Corruption 1.3.0

Os dois componentes externos exigidos em execução são fornecidos separadamente. Os binários de referência vieram da pasta libs do autor. As licenças e versões foram conferidas nos arquivos locais. Os JARs originais e seus avisos devem permanecer intactos.

| Projeto e autoria | Licença | Uso |
|---|---|---|
| [GeckoLib](https://github.com/bernie-g/geckolib) 4.8.3, equipe GeckoLib | [MIT](https://opensource.org/license/mit), texto em LICENSE no JAR fornecido | Leitura de geometria e clips, controladores, renderização. O componente mclib-20 permanece interno à distribuição da biblioteca. |
| [SmartBrainLib](https://github.com/Tslat/SmartBrainLib) 1.15, Tslat e colaboradores | [MPL 2.0](https://www.mozilla.org/MPL/2.0/) | Provedor de cérebro e sensor de jogadores próximos. Nenhum fonte da biblioteca foi alterado. |
| [Minecraft Forge](https://github.com/MinecraftForge/MinecraftForge) 47.4.32 | [LGPL 2.1](https://www.gnu.org/licenses/old-licenses/lgpl-2.1.html) | Plataforma externa de execução. |

Foram inspecionados Lodestone 1.6.4.1 (GPL 3.0) e player-animation-lib 1.0.2-rc1 para 1.20 (MIT). Nenhum deles foi integrado. O pacote não contém essas bibliotecas, Minecraft ou dependências de renderização de outros mods.

O [guia de modelagem do Blockbench](https://www.blockbench.net/wiki/guides/blockbench-overview/) orientou a divisão por articulação. As referências de pixel art e de modelos citadas acima orientaram a leitura de silhuetas e o contraste. Geometrias, mapas UV, animações e materiais adicionais foram criados neste projeto em tools/living.py, tools/refine.py e tools/finish13.py. O arquivo assets/minecraft/atlases/blocks.json contém somente a declaração da fonte de sprites própria. As variantes são calculadas a partir dos recursos do jogador em memória. A trilha e os efeitos da versão anterior foram preservados sem novas gravações.

## BloodSky 1.4.0 · Event Director

Esta seção atualiza a seleção de bibliotecas da 1.3.0. As quatro bibliotecas são mods externos, obrigatórios em ambos os lados. A distribuição do BloodSky não empacota os seus binários nem altera os respectivos fontes.

- [GeckoLib 4.8.3](https://github.com/bernie-g/geckolib/wiki), equipe GeckoLib, MIT. Renderização e animação de entidades. A distribuição fornecida contém mclib-20.
- [SmartBrainLib 1.15](https://github.com/Tslat/SmartBrainLib/wiki), Tslat e colaboradores, MPL 2.0. Cérebro, percepção e caminhada.
- [Player Animator 1.0.2-rc1+1.20](https://github.com/KosmX/minecraftPlayerAnimator), KosmX e colaboradores, [MIT](https://opensource.org/license/mit). Animação contextual do jogador.
- [Lodestone 1.20.1-1.6.4.1](https://github.com/LodestarMC/Lodestone), Lodestar e colaboradores, [GPLv3](https://www.gnu.org/licenses/gpl-3.0.html). Partículas e efeitos de transição.

Os novos desenhos do diário, ícones, modelos e animações são produzidos pelos geradores do projeto e por código próprio. A fotografia de referência do livro orientou a composição e não foi incorporada como textura. O novo disco utiliza a gravação familiar_places já existente no BloodSky. Permanecem os créditos e termos anteriores dos sons e músicas.

## BloodSky 1.5.0

As bibliotecas e licenças externas continuam as da 1.4.0. Nenhum binário adicional é necessário. A voz em inglês e o grito foram gerados para esta versão com OpenAI Sound e convertidos em Vorbis mono com envelopes suaves e níveis reduzidos. Os 50 áudios anteriores permanecem idênticos. Os arquivos privados de continuação ficam fora da distribuição.

Os novos modelos e texturas são originais. As referências do autor em images serviram para estudo de proporções e iluminação. A skin exibida durante a imitação vem do jogador carregado no cliente. A distribuição contém apenas texturas de reserva do próprio projeto.

## BloodSky 1.6.0

- Curios API 5.14.1+1.20.1 de C4, LGPL-3.0-or-later. Biblioteca externa obrigatória para o colar.
- Cutscene API 1.6.5 de TheWinNT, MIT. Integração opcional. Ambos os JARs foram fornecidos pelo autor do projeto e ficam fora do pacote.
- A arte da Âncora e os quadros da extensão dos braços são originais desta edição. O modelo e a textura do Sorridente, as músicas e os efeitos sonoros permanecem os da 1.5.0.
