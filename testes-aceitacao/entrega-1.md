# Casos de aceitação da entrega 1

Escritos antes do código. Requisitos: ACE-01 a ACE-04, CAD-01, CAD-02, CAD-05 a CAD-08 e RT08 (exclusão da conta).
Pronto quando: um usuário entra, faz seus cadastros e não acessa os de outro.

Usuários dos testes: Ana (primeiro usuário) e Bruno (segundo usuário).
A entrega não tem regra RN com cálculo próprio; RN11 é da entrega 5 (aqui só o campo peso).

## ACE-01 Criar conta
| Nº | Ação | Esperado |
| --- | --- | --- |
| A01 | Criar conta com nome, e-mail e senha válidos | Sucesso; o usuário consegue entrar |
| A02 | Repetir o e-mail, inclusive com maiúsculas e espaços nas pontas | Recusa (409) com aviso claro |
| A03 | Nome vazio, e-mail sem formato, senha curta, corpo vazio, JSON quebrado | 400 com mensagem por campo, em português; nunca 500 |
| A04 | Senha maior que 72 bytes; nome com 1000 caracteres | 400; nunca 500 nem corte silencioso |
| A05 | Olhar a tabela de usuários | Só o hash da senha (RT02); nenhuma resposta da API devolve senha ou hash |

## ACE-02 Entrar
| Nº | Ação | Esperado |
| --- | --- | --- |
| B01 | Entrar com e-mail e senha corretos (e-mail em maiúsculas também) | Recebe JWT com expiração |
| B02 | Senha errada e e-mail inexistente | 401 com a mesma mensagem nos dois casos |
| B03 | Chamar cada endpoint protegido sem token, com token alterado, expirado, com `alg: none` e assinado com outra chave | 401 |
| B04 | Subir o servidor sem o segredo do JWT | Não sobe (não há segredo padrão versionado) |
| B05 | Na tela: entrar, recarregar a página, sair; abrir uma rota protegida sem estar logado | Continua logado ao recarregar; ao sair volta para a entrada; rota protegida redireciona |

## ACE-03 Cada um vê só o seu
| Nº | Ação | Esperado |
| --- | --- | --- |
| C01 | Bruno lista categorias, formas e configurações | Nada da Ana aparece |
| C02 | Bruno consulta, edita, desativa e exclui categoria e forma da Ana pelo id na URL | 404; os dados da Ana não mudam |
| C03 | Bruno envia id, usuarioId ou dono da Ana no corpo | Ignorado ou recusado; nada da Ana muda |
| C04 | Na tela: Ana sai e Bruno entra no mesmo navegador | Nenhum dado da Ana aparece, nem por um instante |
| C05 | Ler o código: toda consulta e alteração filtra pelo usuário autenticado (RT03) | Sim |

## ACE-04 Recuperar a senha
| Nº | Ação | Esperado |
| --- | --- | --- |
| D01 | Pedir recuperação para e-mail cadastrado | E-mail chega ao servidor local com um link para a tela |
| D02 | Pedir para e-mail não cadastrado | Mesma resposta de D01; nenhum e-mail |
| D03 | Usar o link e definir nova senha | Senha nova entra; a antiga não |
| D04 | Usar o mesmo link de novo; código inventado; código expirado | Recusa com mensagem clara |
| D05 | Pedir dois links e usar o mais antigo | Recusa |
| D06 | Nova senha inválida | 400; o link continua valendo |
| D07 | Token JWT emitido antes da troca de senha | Deixa de valer |
| D08 | Olhar o banco | O código de recuperação não está em texto puro |
| D09 | Fazer o fluxo inteiro pela tela | Funciona em 390 px e 1280 px |

## CAD-01 Categorias
| Nº | Ação | Esperado |
| --- | --- | --- |
| E01 | Criar uma categoria de cada tipo (Despesa, Receita, Guardar, Retirar), com natureza Fixa e Variável | Criadas e listadas |
| E02 | Editar nome, tipo, natureza | Salvo |
| E03 | Criar "Água" e depois "agua", " ÁGUA ", "Água" com espaços duplos no meio de nome composto; renomear outra para "agua" | 409 |
| E04 | Bruno cria "Água" | Permitido |
| E05 | Nome vazio ou só espaços, longo demais, tipo ou natureza inválidos ou ausentes | 400 com mensagem; nunca 500 |
| E06 | Enviar ao mesmo tempo várias criações com o mesmo nome | Só uma é criada; as outras dão 409, nunca 500 |

## CAD-02 Formas de pagamento
| Nº | Ação | Esperado |
| --- | --- | --- |
| F01 | Criar, listar e editar uma forma | Funciona |
| F02 | Nome repetido (mesma comparação de E03), vazio ou longo demais | 409 ou 400 |
| F03 | Bruno cria forma com o mesmo nome | Permitido |

## CAD-05 e CAD-06 Configurações
| Nº | Ação | Esperado |
| --- | --- | --- |
| G01 | Usuário novo abre as configurações | Limite 85% e ano inicial = ano atual (do Clock) |
| G02 | Mudar limite e ano inicial, recarregar | Salvos |
| G03 | Ver a lista de meses | 36 meses, de janeiro do ano inicial a dezembro do terceiro ano |
| G04 | Limite 0, negativo, acima de 100, com texto; ano 0, 99999, vazio | 400 com mensagem; nada muda |
| G05 | Bruno muda as configurações dele | As da Ana não mudam |

## CAD-07 Peso
| Nº | Ação | Esperado |
| --- | --- | --- |
| H01 | Criar categoria de despesa sem informar peso | Peso 1 |
| H02 | Editar o peso para 4, e para 0 | Salvo |
| H03 | Peso negativo, fracionado, texto, enorme | 400 |
| H04 | Categoria de outro tipo | A tela não oferece peso |

## CAD-08 Excluir ou desativar
| Nº | Ação | Esperado |
| --- | --- | --- |
| I01 | Excluir categoria e forma nunca usadas | Excluídas, com confirmação na tela |
| I02 | Desativar e reativar | Muda o estado; a desativada continua visível como tal |
| I03 | Simular uso (tabela temporária com chave estrangeira para o registro) e excluir | 409 com mensagem que sugere desativar; registro continua |
| I04 | Depois de I03, desativar o registro usado | Permitido |

## RT08 Exclusão da conta
| Nº | Ação | Esperado |
| --- | --- | --- |
| J01 | Excluir a conta sem a senha ou com senha errada | Recusa; nada é apagado |
| J02 | Excluir com a senha certa | Nenhuma linha do usuário sobra em nenhuma tabela |
| J03 | Usar o JWT antigo; entrar de novo | 401 |
| J04 | Dados de Bruno | Intactos |
| J05 | Criar conta nova com o mesmo e-mail | Permitido, sem dados antigos |
| J06 | Pela tela | Pede confirmação e volta para a entrada |

## Telas e projeto
| Nº | Ação | Esperado |
| --- | --- | --- |
| K01 | Todas as telas em 390 px e 1280 px | Sem rolagem horizontal, nada cortado, campos com rótulo |
| K02 | Carregando, vazio, erro (servidor fora) e sucesso em cada tela | Tratados, com mensagem que diz como corrigir |
| K03 | Console do navegador | Sem erros inesperados |
| K04 | `bash scripts/verificar.sh` | Código 0; roda backend, tipos, lint, testes e build do frontend e Playwright; para no primeiro erro |
| K05 | Procurar segredos versionados; `.env.example`, `docker-compose.yml`, `README.md` para Windows | Sem segredos; arquivos presentes e corretos |
| K06 | Testes de backend usam MySQL de verdade | Sim, sem H2 |
| K07 | Seguir o README a partir de um clone limpo | O app sobe |
