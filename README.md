# ResenhaCraft Web

Projeto independente para abrir e editar no VS Code. HTML, CSS, JavaScript e um servidor de desenvolvimento Node.js sem dependências externas. Não precisa executar npm install.

## Desenvolvimento local

1. Abra esta pasta no VS Code (ou clique em ABRIR-VSCODE.cmd).
2. Abra o terminal integrado com Ctrl+Shift+'.
3. Execute:

    npm.cmd run dev

4. Digite este endereço no Chrome ou Edge instalado no Windows:

    http://127.0.0.1:5173/

Mantenha o terminal do VS Code aberto. O servidor escuta apenas no loopback (não fica público na internet). Se a porta estiver ocupada:

    npm.cmd run dev -- --port 5174

Alternativamente, use INICIAR.cmd ou abra public/index.html diretamente para prévia offline.

Para rodar os testes:

    npm.cmd run check

## Estrutura

- public/index.html: conteúdo da página.
- public/styles.css: interface responsiva.
- public/world-motion.js: parallax leve, troca de paisagens e animações de entrada.
- public/app.js: navegação, cópia de IP, progresso da instalação e filtros dos mods.
- public/config.js: configurações de endereço, download e vídeo.
- public/assets/modpack.json e modpack.js: manifesto da versão.
- public/downloads/ResenhaCraft-Modpack-1.0.0.zip: ZIP local com o perfil atual.
- server.mjs: servidor HTTP estático local, com download em streaming e suporte a requisições parciais.
- scripts/check.mjs: verifica arquivos, âncoras e integridade do ZIP.

## Colocar o vídeo

Copie seu tutorial para public/assets/tutorial.mp4 e edite a propriedade videoUrl em public/config.js para "assets/tutorial.mp4".

Para YouTube não listado, use sua URL de incorporação, por exemplo:
https://www.youtube-nocookie.com/embed/ID_DO_VIDEO

## Alterar endereço

Edite serverAddress no arquivo public/config.js.
Atualmente: res3nhacraft.mcsh.gg.

## Atualizar modpack

O ZIP local é uma cópia integral do arquivo validado anteriormente: 74 JARs e pacotes de recursos/configurações selecionadas. O manifesto possui tamanho e SHA-256. Não inclua dados pessoais, mapas, saves ou contas. Ao trocar o ZIP, atualize também os dados do manifesto e a cópia modpack.js.

Antes de publicar o site com acesso público, conferir as licenças dos mods e pacotes de recursos. Se a redistribuição de algum arquivo não for permitida, preparar um instalador baseado nos canais oficiais. O site não verifica status ao vivo do servidor.

## Publicação GitHub + Vercel

O repositório Git deve conter somente o código, não o ZIP de 354 MiB. O build público é:

    npm.cmd run build

A Vercel usa o arquivo vercel.json para publicar dist/ sem dependências de framework.
O download público é o instalador ZIP em public/assets/ResenhaCraft-Instalador-1.0.0.zip. Ele consulta o Modrinth por SHA-512, prepara uma pasta independente e cria o ZIP final quando todos os 78 arquivos de mods e recursos forem validados. Arquivos indisponíveis exigem obtenção manual nos canais oficiais; o script informa quais, sem usar versões substitutas. As configurações estão incluídas. Não modifica .minecraft. Para atualizar, execute python scripts/make-installer.py com o ZIP local atualizado.

O pacote integral de 354 MiB permanece local: não foi incluído no repositório nem no deploy. O vídeo deve usar uma URL pública de incorporação.
  
O favicon, ícone do servidor e arte Open Graph são gerados por scripts/make-brand.py. O server-icon.png (64×64) deve ser enviado à raiz do servidor Minecraft; a imagem Open Graph usa 1200×630.

## Design atualizado
As paisagens em public/assets/valley.jpg, wilds.jpg e farm.jpg são artes conceituais originais geradas para este site, não capturas do servidor. A fonte local Resenha Pixel é criada pelo script scripts/make-font.py e não necessita acesso externo. O guia recomenda um perfil separado e preserva mundos pessoais.

## Interface e testes de navegador

O guia apresenta quatro etapas, com exemplos visuais ilustrativos e checklist salvo no próprio navegador. O pacote público é a base 1.0.0; confirme as atualizações exigidas pelo servidor. Parallax e transições respeitam a preferência por movimento reduzido.

No Windows com Edge e Chrome instalados, execute npm run check:browser para abrir os navegadores headless e verificar as interações e o layout. Os PNGs de teste ficam em browser-test/, que não é publicado.
