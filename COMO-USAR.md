# Como usar os dois agentes

Você manda uma mensagem ao **coordenador**. Ele chama o **desenvolvedor**, testa o resultado, devolve o que falhou e só passa para a próxima entrega depois de aprovar.

## 1. Preparar (uma vez)

1. No GitHub, crie um repositório **privado** e vazio, por exemplo `app-financas`.
2. No VS Code, abra uma pasta nova e copie para ela tudo o que está neste pacote, inclusive a pasta `.claude` e os arquivos que começam com ponto.
3. No terminal do VS Code, troque `SEU-USUARIO` e rode:

   ```bash
   git init -b main
   git add .
   git commit -m "Configurar agentes e requisitos"
   git remote add origin https://github.com/SEU-USUARIO/app-financas.git
   git push -u origin main
   ```

4. Entre em https://claude.ai/code, conecte o GitHub e instale o aplicativo do Claude no repositório: https://github.com/apps/claude/installations/new

## 2. Rodar com o PC desligado

1. Em https://claude.ai/code, comece uma sessão nova só com o repositório `app-financas`. Não use uma conversa do projeto: lá as configurações do repositório não são aplicadas.
2. No menu **+**, em **Permission mode**, escolha **Auto**.
3. Cole a mensagem da entrega 1:

   ```text
   /goal A entrega 1 está "aprovada" em docs/progresso.md, com scripts/verificar.sh terminando em código 0 e o resultado mostrado nesta conversa, ou está "bloqueada" com a causa registrada. Siga .claude/agents/coordenador.md como seu papel e use o agente desenvolvedor para programar.
   ```

4. Pode fechar tudo. Acompanhe pelo app do Claude no celular ou pelo arquivo `docs/progresso.md` no GitHub.

Se `/goal` não for reconhecido, envie o mesmo texto sem ele.

Quando a entrega 1 estiver do seu gosto, envie na mesma sessão:

   ```text
   /goal As entregas 2 a 6 estão "aprovadas" em docs/progresso.md, com scripts/verificar.sh terminando em código 0 e o resultado mostrado nesta conversa, ou uma delas está "bloqueada" com a causa registrada. Siga .claude/agents/coordenador.md como seu papel e use o agente desenvolvedor para programar.
   ```

## 3. Ver o resultado no VS Code

A sessão envia o trabalho para um branch no GitHub. Para abri-lo, com o nome que aparece na sessão:

   ```bash
   git fetch
   git switch NOME-DO-BRANCH
   ```

O `README.md` criado na entrega 1 explica como rodar o app no Windows. Se gostar, crie o pull request na sessão e faça o merge no GitHub.

## Rodar no próprio VS Code

Também funciona: ligue o Docker Desktop, abra o painel do Claude, escolha **Auto** no seletor de modo e cole a mesma mensagem. O PC precisa ficar ligado e sem suspender.

Neste repositório, uma conversa nova já começa como coordenador.

## O que pode parar o trabalho

| Situação | O que fazer |
| --- | --- |
| Acabou o limite de uso do plano | Quando o limite voltar, veja se a sessão continuou; se não, envie `continue` |
| Sessão perdida ou encerrada | Comece outra a partir do branch que ela criou e cole a mesma mensagem; o coordenador lê `docs/progresso.md` e continua |
| Entrega `bloqueada` | Leia a causa em `docs/progresso.md` e responda na sessão |
| Várias ações negadas pelo modo Auto | A sessão pode voltar a pedir aprovação; responda pelo celular |
