# AGENTS.md

Android nativo: Kotlin, Jetpack Compose, MVVM, Room, DataStore.
Arquitetura e motivos em [`ARCHITECTURE.md`](ARCHITECTURE.md): consulte só a seção relevante.
Padrões visuais e de interação em [`DESIGN.md`](DESIGN.md): consulte só a seção relevante em tarefas de UI.
Se uma regra conflitar com o código existente, **pare e pergunte**.

## Filosofia de trabalho

Projeto pessoal: prefira a solução mais simples que satisfaça os requisitos aprovados. Não crie abstrações, tratamentos defensivos, otimizações, refatorações ou funcionalidades sem benefício concreto. Não altere código funcional fora do escopo da tarefa. Preserve a correção da lógica e a integridade dos dados da versão atual.

## Vocabulário

- **core/**: infraestrutura compartilhada. Não conhece features.
- **feature**: fatia vertical em `features/<nome>/` (underscore, nunca hífen). Pode ser um modo de jogo (registrado no `ModeCatalog`) ou não (`hub`, `ai_settings`).
- **subfeature**: parte interna de uma feature, em `features/<feature>/<sub>/` (ex.: `oracle/history`). Mesma divisão `domain/data/ui`.
- **composition root**: os únicos três arquivos que conhecem todas as features: `core/di/AppContainer.kt`, `core/di/ViewModelFactory.kt`, `core/ui/navigation/AppNavigation.kt`.

A lista de features é a pasta `features/`; não duplique aqui.

## Onde colocar o código

| O que é | Onde |
|---|---|
| Regra de negócio pura (sem Android) | `features/<nome>/domain/` |
| Tela, ViewModel, componente visual | `features/<nome>/ui/` |
| Banco, rede, armazenamento **da feature** | `features/<nome>/data/` |
| Componente visual compartilhado entre features | `core/ui/component/` |
| Contrato ou infraestrutura compartilhada entre features | `core/` |
| Tema, navegação, formatação, TTS | `core/ui/` |
| Aleatoriedade, entropia, relógio | `core/entropy/` |
| Registro de ViewModel e serviços | `core/di/ViewModelFactory.kt`, `core/di/AppContainer.kt` |
| Texto exibido ao usuário | `res/values/strings.xml` (pt-BR) |

Feature nova que é modo de jogo: registre no `ModeCatalog` (`core/ui/navigation/`) com id novo e estável, rota nova em `Routes.kt`, e ligue em `core/di`.

## Regras de arquitetura

- `features/X` não importa `features/Y`. `core/` não importa `features/`, exceto os três arquivos do composition root.
- Subfeature: a feature-pai **não** importa a subfeature. Se a pai precisa acioná-la, defina a interface no `domain` da pai e implemente na subfeature; a ligação fica em `core/di`.
- Lógica de negócio nunca em `@Composable`. A UI nunca chama repositório: sempre ViewModel.
- Aleatoriedade e relógio só via `core/entropy` (`EntropySource`, `EntropyStream`). Nada de `Random`, `SecureRandom`, `Math.random()`, `System.currentTimeMillis()`, `Instant.now()`.
- `domain/` é Kotlin puro: sem `android.*`, `Context` ou Compose.
- Dependência Gradle nova só com aprovação. Nenhum segredo (chave de API, token) em código, teste ou log.

## ViewModel e Compose

- ViewModel: dependências pelo construtor, por interface (`IRepository`, `EntropySource`, `IOracleRepository`, `LlmClient`). Prefira `StateFlow<UiState>` quando um estado agregado fizer sentido; `UiState` é `@Immutable`. ViewModels existentes que expõem múltiplos `StateFlow` somente leitura podem manter esse formato. Não refatore apenas para unificar estados.
- Estado de exibição (lista embaralhada, ordem, animação) é da `ui/`, não do ViewModel. Ver `features/randomize/ui/DisplaySequence.kt`.
- Dispatcher injetado; sem `GlobalScope`; sem `MutableStateFlow` público.
- Compose: state hoisting (tela recebe `UiState` + callbacks), `collectAsStateWithLifecycle()`, componente público com `modifier: Modifier = Modifier` como primeiro parâmetro opcional.

## Componentização e reuso

- Antes de implementar, procure componentes, contratos e soluções existentes que atendam à mesma responsabilidade. Prefira reutilizar ou adaptar uma implementação existente a criar outra equivalente.
- No primeiro uso, implemente no menor escopo necessário, com responsabilidade clara e possibilidade de extração futura. Não antecipe abstrações, extensibilidade ou pontos de configuração sem necessidade concreta.
- A partir do segundo uso equivalente, avalie obrigatoriamente o reuso antes de duplicar a implementação. Quando os usos compartilham responsabilidade, comportamento e expectativas de evolução, prefira uma implementação única.
- Componentize por responsabilidade compartilhada, não apenas por semelhança visual ou estrutural. Implementações semelhantes que precisam evoluir independentemente devem permanecer separadas.
- Ao extrair, reúna apenas a parte efetivamente comum em uma API pequena, adapte os consumidores envolvidos e remova a duplicação substituída. A implementação compartilhada passa a ser o padrão para novos usos equivalentes.
- Componentes compartilhados não devem conhecer seus consumidores. Evite parâmetros, condicionais e dependências específicas de cada chamador. Se a API começar a acumular exceções, reavalie os limites da abstração.
- Coloque o código no menor escopo que atende aos consumidores, respeitando as dependências entre feature e subfeature. Entre features, compartilhe componentes visuais genéricos em `core/ui/component/` e contratos ou infraestrutura em `core/`.
- Mantenha regras de negócio específicas, persistência e decisões de apresentação da feature na camada de origem.
- A extração necessária para evitar duplicação introduzida pela tarefa faz parte do seu escopo. Não aproveite a oportunidade para refatorar componentes ou consumidores não relacionados.

## Interface e experiência do usuário

- Use os padrões existentes descritos em `DESIGN.md`, preservando a identidade própria de cada modo. Não uniformize telas com responsabilidades diferentes.
- Reutilize soluções de UI conforme a regra de componentização acima. Não introduza componentes ou regras visuais antecipadamente.
- Ao implementar um padrão visual aprovado com relevância para outros usos, atualize a seção correspondente de `DESIGN.md`. Não transforme ideias de backlog em padrões implementados.
- Valide os estados e os temas afetados pela alteração quando possível. Se não houver verificação visual, declare a limitação. Não altere telas não relacionadas para aplicar o guia.

## Compatibilidade e persistência

Projeto pessoal, sem obrigação de recuperar formatos legados. Atualizações comuns (correções, UI, refatorações e novas funcionalidades) devem preservar os dados atuais legíveis. Se precisar alterar um contrato persistido de forma incompatível, peça aprovação explícita do dono do projeto.

Contratos: rotas e IDs persistidos de modos/listas, `@SerialName`, campos obrigatórios e enums serializados, formatos JSON, arquivos/chaves do DataStore, aliases e formatos criptográficos, tabelas/colunas Room.

- Alterações estruturais aprovadas podem descartar dados anteriores. Não implemente migrações, leitores legados ou recuperação de dados antigos sem solicitação explícita.
- Quando o descarte for aprovado, prefira recriar o banco limpo. É permitido reiniciar o esquema Room na versão 1, com banco anterior removido ou substituído intencionalmente. Não introduza um reset destrutivo silencioso e permanente como comportamento normal.
- Falhas de leitura não autorizam apagar dados/credenciais nem criar ou substituir chaves durante a descriptografia.
- Mantenha a integridade dos dados da versão atual: operações relacionadas devem permanecer consistentes; não apague dados fora do escopo aprovado.
- Ao excluir uma roleta, exclua suas configurações, histórico de sorteios e dados estatísticos associados. Resultados independentes de outros modos não devem ganhar dependências novas por causa desta regra; alterações nesses históricos exigem decisão explícita.
- Mover pacote/arquivo é permitido; antes de mover, confira: Room usa o nome da classe como tabela se `@Entity(tableName)` não estiver fixo; classe polimórfica sem `@SerialName` serializa com o nome do pacote.
- Para mover código entre pacotes: um commit só (`git mv`), sem mudar comportamento.
- Exceção intencional, não "corrija": `core/outcome` (`StoredOutcome`) guarda os nomes serializados dos modos (`oracle`, `tarot`, `fingers`) como strings, sem importar `features/`.

## Testes: o mínimo

Teto dinâmico: **linhas úteis de `src/main` / 200 + 1** (arredondado para cima, piso **10**), aplicado no `doLast` de toda task `Test`. Linhas úteis ignoram branco, comentário, `import` e `package`.
Se estourar, avalie os casos de menor risco. Quando a lógica justificar mais testes, apresente a necessidade ao dono do projeto; não exceda o teto nem altere a fórmula ou o mecanismo de verificação sem aprovação.

Não crie teste por padrão. Escreva apenas quando o erro seria **silencioso e caro**:

1. Lógica de `domain/` onde um bug passa despercebido (sorteio, distribuição, regras do jogo). Use semente fixa.
2. Persistência da versão atual, quando houver risco concreto de inconsistência silenciosa.
3. Leitura de dados gravados pela versão atual (`StoredOutcome` e afins). Migrações e formatos legados só entram se forem explicitamente solicitados.

Não teste: ViewModel simples, UI/Composable, getters, mappers triviais, wiring de DI, nem código que só delega.
Ao mudar código que já tem teste, mantenha o teste passando; não amplie a cobertura por conta própria.
Testes ficam em `test/` espelhando o pacote de produção. ViewModels, quando testados, usam `MainDispatcherRule` (`test/core/testing/`).

## Comentários: só o necessário

O código deve se explicar por nomes. Comente apenas o que ele não consegue dizer.

- **KDoc (`/** */`)**: em API pública de `domain/` e `core/` cujo contrato não é óbvio pelo nome/assinatura (pré-condições, o que retorna em caso de falha, garantias de aleatoriedade). Primeira frase resume; use `@param`/`@return` só se acrescentarem algo.
- **`//`**: para o **porquê** de uma decisão não óbvia (workaround, restrição de dados já gravados, motivo de uma ordem). Nunca para o que a linha faz.
- **Não escreva**: comentário que repete o código, código comentado, banners de seção (`// ----- ViewModel -----`), histórico de mudança ("adicionado X"), `TODO` sem motivo, KDoc em getter, função privada simples, `@Composable` ou campo de `UiState`.
- Idioma: o já usado no código.

## Comandos

```
./gradlew testDebugUnitTest --tests "com.ogos.apprandomizador.<pacote>.<Classe>"   # um teste só
./gradlew lintDebug                                                                # lint
./gradlew assembleDebug testDebugUnitTest compileDebugAndroidTestKotlin            # completo
```

## Pronto quando

- o comando completo acima está verde;
- `grep -rl "\.features\." core/ --include=*.kt` retorna no máximo os três arquivos do composition root (ajuste ao pacote real);
- nenhum nome persistido ou esquema alterado fora do escopo aprovado; se houver descarte de dados autorizado, reportá-lo e indicar como iniciar com o banco limpo.

## Limites do agente

Você não vê a tela. Para mudança de UI, diga "não verifiquei visualmente" em vez de afirmar que ficou bom.

## Economia de contexto

- Use busca (Grep/Glob) antes de abrir arquivos; leia só o trecho necessário.
- Não cole arquivos grandes na resposta; cite caminho e linha.
- Ao terminar, reporte em poucas linhas: arquivos alterados, comandos rodados e resultado, regras contornadas. Se não rodou o Gradle, diga isso.
