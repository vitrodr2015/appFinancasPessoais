# App de finanças pessoais

Regras para qualquer agente que trabalhe neste repositório. Escreva código, commits e documentos em português do Brasil.

## Fontes de verdade
- `docs/requisitos.md`: o que construir. RN = regra de negócio, RT = requisito técnico, os demais códigos são requisitos por módulo. Se o código e este arquivo divergirem, o arquivo vence.
- `docs/progresso.md`: em que entrega estamos, quais propostas estão liberadas, problemas em aberto.

O texto das regras e requisitos só muda a pedido do Vitor. O coordenador apenas marca as caixas `- [ ]`.

## Tecnologia
- `backend/`: Java 21, Spring Boot, Maven, MySQL com migrações Flyway, JWT.
- `frontend/`: React com TypeScript e Vite, responsivo para celular e computador.
- React Native é da versão 2. Não criar nada para ele.
- MySQL em `docker-compose.yml`. Os testes usam MySQL de verdade, não H2, porque os dois se comportam de forma diferente.

## Regras que não se negociam
- Dinheiro: `BigDecimal` no Java e `DECIMAL(15,2)` no banco. No JavaScript, não calcular valores: a conta vem pronta do servidor.
- Toda consulta e alteração filtra pelo usuário autenticado, inclusive quando o id vem na URL ou no corpo.
- Regras de negócio ficam no servidor. A tela só apresenta.
- "Hoje" vem de um `Clock` injetado, para os testes fixarem a data.
- Totais, faturas e ocorrências são calculados na consulta, nunca gravados.
- Telas e textos são originais. Não reproduzir layout, textos nem fórmulas da planilha que inspirou o projeto.
- Segredos só em variável de ambiente. Nunca em arquivo versionado.
- Não apagar, pular nem afrouxar um teste para fazê-lo passar.

## Comandos
- `bash scripts/preparar-ambiente.sh`: na nuvem, liga o Docker. No PC, só confere se ele está ligado.
- `bash scripts/verificar.sh`: roda todas as verificações. Criado na entrega 1; precisa terminar com código 0 para uma entrega ser aprovada.
