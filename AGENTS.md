# AGENTS.md

Android nativo: Kotlin, Jetpack Compose, MVVM, Room, DataStore.
Arquitetura em [`ARCHITECTURE.md`](ARCHITECTURE.md): consulte só a seção relevante.
Se uma regra conflitar com o código existente, **pare e pergunte**.

## Vocabulário

- **core/**: infraestrutura compartilhada. Não conhece features.
- **feature**: fatia vertical em `features/<nome>/` (underscore, nunca hífen). Pode ser um modo de jogo (registrado no `ModeCatalog`) ou não (`hub`, `ai_settings`).
- **subfeature**: parte interna de uma feature, em `features/<feature>/<sub>/` (ex.: `oracle/history`). Mesma divisão `domain/data/ui`.

A lista de features é a pasta `features/`; não duplique aqui.

## Onde colocar o código

| O que é | Onde |
|---|---|
| Regra de negócio pura (sem Android) | `features/<nome>/domain/` |
| Tela, ViewModel, componente visual | `features/<nome>/ui/` |
| Banco, rede, armazenamento **da feature** | `features/<nome>/data/` |
| Usado por 2+ features | `core/` (extraia o contrato, não a implementação) |
| Tema, navegação, formatação, TTS | `core/ui/` |
| Aleatoriedade, entropia, relógio | `core/entropy/` |
| Registro de ViewModel e serviços | `core/di/ViewModelFactory.kt`, `core/di/AppContainer.kt` |
| Texto exibido ao usuário | `res/values/strings.xml` |

Feature nova que é modo de jogo: registre no `ModeCatalog` com id novo e estável, rota nova em `Routes.kt`, e ligue em `core/di`.

## Regras de arquitetura

- `features/X` não importa `features/Y`. `core/` não importa `features/` (exceto `core/di`).
- Subfeature: a feature-pai **não** importa a subfeature. Se a pai precisa acioná-la, defina a interface no `domain` da pai e implemente na subfeature; a ligação fica em `core/di`.
- Lógica de negócio nunca em `@Composable`. A UI nunca chama repositório: sempre ViewModel.
- Aleatoriedade e relógio só via `core/entropy` (`EntropySource`, `EntropyStream`). Nada de `Random`, `SecureRandom`, `Math.random()`, `System.currentTimeMillis()`, `Instant.now()`.
- `domain/` é Kotlin puro: sem `android.*`, `Context` ou Compose.
- Dependência Gradle nova só com aprovação. Nenhum segredo (chave de API, token) em código, teste ou log.

## ViewModel e Compose

- ViewModel: dependências pelo construtor, por interface (`IRepository`, `EntropySource`, `IOracleRepository`, `LlmClient`). Expõe `StateFlow<UiState>`; `UiState` é `@Immutable`.
- Estado de exibição (lista embaralhada, ordem, animação) é da `ui/`, não do ViewModel. Ver `features/randomize/ui/DisplaySequence.kt`.
- Dispatcher injetado; sem `GlobalScope`; sem `MutableStateFlow` público.
- Compose: state hoisting (tela recebe `UiState` + callbacks), `collectAsStateWithLifecycle()`, componente público com `modifier: Modifier = Modifier` como primeiro parâmetro opcional.

## Nunca renomear (dados já gravados no aparelho)

Rotas de `Routes.kt`, `@SerialName` de `StoredOutcome`, chaves do DataStore, `KEY_ALIAS`, id `"yes_no"` do `ModeCatalog`, nomes de tabela/coluna Room.

- Mover pacote/arquivo é permitido; mudar nome serializado ou de tabela não. Antes de mover, confira: Room usa o nome da classe como tabela se `@Entity(tableName)` não estiver fixo; classe polimórfica sem `@SerialName` serializa com o nome do pacote.
- Mudou entidade Room: suba a versão, escreva `Migration`, nunca `fallbackToDestructiveMigration`.
- Para mover código entre pacotes: um commit só (`git mv`), sem mudar comportamento.

## Testes: o mínimo

Orçamento fechado: **60** casos, teto verificado por `verifyTestBudget` (roda no `check`). Doc e trava mecânica agora alinhadas.

Não crie teste por padrão. Escreva apenas quando o erro seria **silencioso e caro**:

1. Lógica de `domain/` onde um bug passa despercebido (sorteio, distribuição, regras do jogo). Use semente fixa.
2. Migração Room (perder dado do usuário).
3. Leitura de dados já gravados (`StoredOutcome` e afins).

Não teste: ViewModel simples, UI/Composable, getters, mappers triviais, wiring de DI, nem código que só delega.
Ao mudar código que já tem teste, mantenha o teste passando; não amplie a cobertura por conta própria.
Testes ficam em `test/` espelhando o pacote de produção. ViewModels, quando testados, usam `MainDispatcherRule` (`test/core/testing/`).

## Comentários: só o necessário

O código deve se explicar por nomes. Comente apenas o que ele não consegue dizer.

- **KDoc (`/** */`)**: em API pública de `domain/` e `core/` cujo contrato não é óbvio pelo nome/assinatura (pré-condições, o que retorna em caso de falha, garantias de aleatoriedade). Primeira frase resume; use `@param`/`@return` só se acrescentarem algo.
- **`//`**: para o **porquê** de uma decisão não óbvia (workaround, restrição de dados já gravados, motivo de uma ordem). Nunca para o que a linha faz.
- **Não escreva**: comentário que repete o código, código comentado, banners de seção (`// ----- ViewModel -----`), histórico de mudança ("adicionado X"), `TODO` sem motivo, KDoc em getter, função privada simples, `@Composable` ou campo de `UiState`.
- Idioma: o já usado no código.

## Pronto quando

```
./gradlew assembleDebug testDebugUnitTest compileDebugAndroidTestKotlin
```

- verde;
- `grep -rn "\.features\." core/ --include=*.kt` só retorna `core/di` (ajuste ao pacote real);
- nenhum nome persistido alterado.

## Economia de contexto

- Use busca (Grep/Glob) antes de abrir arquivos; leia só o trecho necessário.
- Não cole arquivos grandes na resposta; cite caminho e linha.
- Ao terminar, reporte em poucas linhas: arquivos alterados, comandos rodados e resultado, regras contornadas. Se não rodou o Gradle, diga isso.
