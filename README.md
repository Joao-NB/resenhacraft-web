# Res3nhaCraft — RPG 2.0

Site estático com parallax e cenas por seção, design original medieval em blocos e instalador gráfico.

## Desenvolvimento
- `npm run build`: gera dist.
- `npm run check`: valida o manifesto, links, hashes e arquivos de download.
- `node server.mjs --port 8765`: servidor local.
- `node scripts/browser-check.mjs`: teste Chromium (RC_BROWSER=edge para testar Edge).

## Instalação dos jogadores
Minecraft Java **1.21.1**, NeoForge **21.1.269**, Java **21**. Crie/abra o perfil no launcher e feche o jogo antes de instalar. O aplicativo procura um perfil ResenhaCraft conhecido; confirme o diretório no launcher. Se NeoForge não estiver instalado, clique em Obter NeoForge e instale a versão indicada.

Windows: abra o EXE. O launcher gráfico usa Java 17+ instalado (Java 21 recomendado). Linux: `java -jar ResenhaCraft-Installer.jar`. Não requer administrador. Nenhuma instrução para desligar antivírus; o EXE ainda não possui assinatura de editor.

A versão 2.1.0 corresponde ao perfil cliente de referência: 104 JARs, 5 ZIPs, 44 configs, teclas e seleção dos recursos. Os downloads usam Modrinth por hash e uma URL oficial CurseForge conhecida; a verificação SHA-512 compara com o perfil de referência. Se houver pendência, use o ZIP ou pasta local que contém os arquivos exatos. Nada é alterado até que todos os arquivos estejam disponíveis. Mods e packs anteriores, configs alteradas e options.txt são guardados no backup dentro do perfil. Saves e dados de conta não são distribuídos.

## Construção do instalador
Código em scripts/desktop: ResenhaInstaller.java (Java 17+), Launcher.cs (wrapper Windows), snapshot.py (gera o manifesto e os recursos selecionados a partir do perfil local, além de ZIP offline **privado**).
A pasta local-packs não vai para o Git nem para a Vercel. Não distribua publicamente JARs de terceiros sem verificar as permissões. O instalador público não contém esses JARs.

O arquivo installer-sha256.txt permite verificar os binários publicados. A instalação online de todos os arquivos depende das fontes oficiais; Linux precisa de validação em um computador com desktop Linux.

## Correções 2.1.0
Steam n Rails 1.8.2 substitui a versão 1.8.0; Visuality: Reforged e Particular Reforged foram removidos. A recuperação de acessórios no Corpse usa BaguetteLib e Corpse x Curios API Compat. LambDynamicLights usa fast, mantendo a luz da tocha na mão. Não alteramos os mods de geração de terreno nem a distância de visão do servidor.

## Performance 2.1.0
Com base no Spark, removemos AmbientSounds e Particular (Visuality permanece excluido), preservamos CreativeCore e incluimos Spark para diagnostico. Radar de entidades desabilitado, particulas reduzidas e iluminacao dinamica fast. Distancias, mundo, pacotes de recursos e limite de FPS preservados. Use ATUALIZAR-PERFORMANCE.cmd no perfil existente para aplicar somente as mudancas de desempenho.
