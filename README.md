# BloodSky 1.6.0.1 Alpha

Mod de horror psicológico para **Minecraft Java 1.20.1**, **Forge 47.4.32** e **Java 17**. O diário conduz uma campanha com corrupção do mundo, estruturas celestes, cinco pedras, sonhos e escolhas finais. A versão inclui o Event Director, 30 conquistas e a Âncora da Realidade.

O desenvolvimento está temporariamente suspenso. Esta versão é Alpha.

## Instalar e compilar

Baixe o JAR pela [Release](https://github.com/Nomacle/Bloodsky-Project/releases/tag/v1.6.0.1-alpha). Instale o mod e as cinco bibliotecas listadas abaixo na pasta de mods do cliente e, se aplicável, do servidor. Faça uma cópia antes de abrir um mundo antigo.

| Biblioteca | Arquivo Forge |
|---|---|
| [GeckoLib](https://www.curseforge.com/minecraft/mc-mods/geckolib/files/all?version=1.20.1) | geckolib-forge-1.20.1-4.8.3.jar |
| [SmartBrainLib](https://www.curseforge.com/minecraft/mc-mods/smartbrainlib/files) | SmartBrainLib-forge-1.20.1-1.15.jar |
| [Player Animator](https://www.curseforge.com/minecraft/mc-mods/playeranimator/files/4587214) | player-animation-lib-forge-1.0.2-rc1+1.20.jar |
| [Lodestone](https://modrinth.com/mod/lodestonelib/versions) | lodestone-1.20.1-1.6.4.1.jar |
| [Curios API](https://modrinth.com/mod/curios/version/5.14.1%2B1.20.1) | curios-forge-5.14.1+1.20.1.jar |

Para compilar com JDK 17, crie a pasta libs na raiz e coloque nela os cinco JARs com os nomes da tabela. Execute gradlew.bat build no Windows ou ./gradlew build no Linux. O primeiro build precisa de acesso aos repositórios do Gradle e do Forge. O resultado fica em build/libs. A [Cutscene API](https://modrinth.com/mod/cutscene-api) 1.6.5 é opcional.

- [Comandos administrativos](docs/COMANDOS.md)
- [Arquitetura, campanha, limitações e planejamento](docs/PROJETO.md)
- [Alterações por versão](CHANGELOG.md)
- [Créditos](CREDITS.txt) · [Licença do projeto](LICENSE.txt) · [Licenças de terceiros](THIRD_PARTY_LICENSES.md)
