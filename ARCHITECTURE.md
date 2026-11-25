# Arquitetura

> Documento normativo: explica **o que** vale e **por quê**. O resumo operacional para assistentes de IA está em [`AGENTS.md`](AGENTS.md).
> Se o código divergir daqui, um dos dois está errado: decida qual e conserte.

## Princípio fundamental

**Core vs. Features. A dependência aponta para dentro.**

- `core/` — infraestrutura compartilhada. **NUNCA** importa de `features/`.
- `features/` — cada feature é autocontida. Depende **só** de `core/` (e de si mesma).
- **Composition root** — `core/di/AppContainer.kt`, `core/di/ViewModelFactory.kt` e `core/ui/navigation/AppNavigation.kt` são os **únicos** arquivos que conhecem todas as features.

**Por quê:** adicionar, mudar ou remover um modo não pode exigir mexer nos outros, e a infraestrutura (entropia, banco, IA) existe uma única vez.

```
com.ogos.apprandomizador
├── MainActivity.kt                 ← monta o Scaffold e delega ao AppNavigation
├── RandomApplication.kt            ← cria o AppContainer
├── core/
│   ├── ai/
│   │   ├── domain/                 LlmClient, AiSettingsRepository, LlmRetry, ApiErrorMapper, SecretStore
│   │   └── data/                   OpenAiCompatibleClient, AiSettingsDataStore, KeystoreSecretStore
│   ├── data/                       IRepository, IRouletteSource, IDefaultInitialization
│   ├── database/                   AppDatabase (Room), DAOs, Converters
│   ├── datastore/                  DataStoreManager
│   ├── di/                         AppContainer, ViewModelFactory   ← composition root
│   ├── entropy/                    EntropySource, SecureEntropySource, EntropyStream, MonotonicClock
│   ├── model/                      RaffleItem, ItemList, DrawHistoryEntry
│   ├── outcome/                    StoredOutcome, IOracleRepository, OracleRepository
│   └── ui/                         MainViewModel, navigation (AppNavigation ← composition root), theme, component, format, voice
└── features/
    ├── ai_settings/  ui/
    ├── fingers/      domain/, ui/
    ├── hub/          ui/           ← ModeCatalog (catálogo de modos)
    ├── oracle/       domain/, ui/
    │   └── history/  domain/, data/, ui/   ← subfeature: histórico do Oráculo (lê o mesmo banco)
    ├── randomize/    data/, domain/, ui/
    └── tarot/        data/, domain/, ui/
```

## Vocabulário

| Termo | Significado |
|---|---|
| **feature** | Fatia vertical autônoma em `features/<nome>/` (underscore, nunca hífen). |
| **modo** | Feature registrada no `ModeCatalog` (jogável pelo usuário). `hub` e `ai_settings` são features, não modos. |
| **subfeature** | Parte interna de uma feature, em `features/<feature>/<sub>/`, com o mesmo corte `domain/data/ui`. Não aparece como pasta de primeiro nível. |

## Estrutura de uma feature

Toda feature segue o mesmo corte. Só crie a pasta de que precisa.

| Pasta | Contém | Pode depender de |
|---|---|---|
| `domain/` | Regras puras, modelos, casos de uso, interfaces. Kotlin puro. | stdlib e contratos do `core/` |
| `data/` | Implementações de contrato: banco, rede, DataStore. | `domain/` e `core/` |
| `ui/` | Telas Compose, ViewModel, componentes, formatação de apresentação. | `domain/` e `core/` (a implementação de `data/` chega por DI) |

`data/` e `ui/` dependem de `domain/`; `domain/` não depende de nenhuma das duas e não importa `android.*` nem `androidx.*`.

## Subfeatures

- A dependência é de mão única: a subfeature pode usar o `domain/` da feature-pai; a pai **não** importa a subfeature.
- Se a pai precisa acioná-la, a interface fica no `domain/` da pai, a implementação na subfeature, e a ligação em `core/di`.
- Subfeature não registra modo no `ModeCatalog` nem cria rota de primeiro nível sem necessidade explícita.
- O histórico do Oráculo (`oracle/history`) lê os resultados gravados via `core/outcome`.

**Por quê:** o histórico só existe por causa do oráculo; tratá-lo como feature irmã sugeria uma independência que ele não tem.

## Regras de ouro

1. **O ViewModel não guarda estado de apresentação.** Ordem de exibição, seleção visual, animação e ciclo de revelação pertencem à View. A sequência da roleta, por exemplo, é construída por `buildDisplaySequence` em `features/randomize/ui/DisplaySequence.kt`: o ViewModel entrega o vencedor, a UI decide como exibir. *Por quê:* o resultado do sorteio é decidido uma vez e não pode mudar por recomposição ou rotação de tela.
2. **`domain/` é Kotlin puro.** Zero Android/Compose. Se precisa de `Context`, `Uri` ou `Log`, não é domínio. *Por quê:* roda na JVM, sem emulador.
3. **Injeção de dependência explícita.** Serviços nascem em `AppContainer`; ViewModels em `ViewModelFactory`. ViewModel recebe **interfaces** (`IRepository`, `EntropySource`, `IOracleRepository`, `LlmClient`), nunca classes concretas. *Por quê:* troca de implementação e teste com fakes.
4. **Aleatoriedade é criptográfica.** Proibido `kotlin.random.Random`. A entropia vem de `EntropySource` (`SecureEntropySource`) e o sorteio é derivado por `EntropyStream` (SHA-256, `uniformInt`, `pickWinnerIndex`, `deriveSpinStream`, `deriveShuffleStream`, `cryptoShuffled`). *Por quê:* o resultado não pode ser previsível nem enviesado, e a fonte única mantém isso verificável.

## Como adicionar um modo

Tocam-se estes pontos, e **nenhuma feature existente**:

1. Criar `features/nome_do_modo/` (`domain/`, `ui/` e, se precisar, `data/`).
2. Registrar o modo em `features/hub/ui/ModeCatalog.kt`, com id novo e estável.
3. Adicionar a rota em `core/ui/navigation/Routes.kt` e o destino em `AppNavigation.kt`.
4. Registrar serviços em `AppContainer` e o ViewModel em `ViewModelFactory`.
5. Textos em `res/values/strings.xml`.

Id e rota, depois de publicados, nunca mudam (ver *Compatibilidade*).

## Contratos compartilhados

| Contrato | Onde | Implementação |
|---|---|---|
| `IRepository` / `IRouletteSource` | `core/data` | `features/randomize/data/ItemListRepository` |
| `IDefaultInitialization` | `core/data` | `features/randomize/data/DefaultInitialize` |
| `IOracleRepository` | `core/outcome` | `core/outcome/OracleRepository` |
| `IOracleHistoryRepository` | `features/oracle/history/domain` | `features/oracle/history/data/OracleHistoryRepositoryImpl` |
| `LlmClient` | `core/ai/domain` | `core/ai/data/OpenAiCompatibleClient` |
| `AiSettingsRepository` | `core/ai/domain` | `core/ai/data/AiSettingsRepositoryImpl` |
| `SecretStore` | `core/ai/domain` | `core/ai/data/KeystoreSecretStore` |
| `EntropySource` | `core/entropy` | `core/entropy/SecureEntropySource` |
| `DeckProvider` / `ReadingInterpreter` | `features/tarot/domain` | `FullTarotDeck` / `OfflineReadingInterpreter` |

## Fluxo de dados

```
Compose (ui/)
  └─ ViewModel (ui/)  ── StateFlow<UiState @Immutable>
       └─ domínio puro (domain/)  ── EntropyStream para qualquer sorteio
            └─ contrato (core/data|outcome|ai)
                 └─ implementação (data/ ou core/*/data)
                      └─ Room / DataStore / Keystore / HTTP
```

A UI nunca chama repositório direto. O ViewModel nunca importa `androidx.compose.*` além de `@Immutable`.

## Compatibilidade que não pode quebrar

Estes valores são contrato com dados já gravados no aparelho do usuário. Renomear quebra histórico e estatísticas.

- `Routes.*`: strings fixas (`home_randomize`, `mode_oracle`, `mode_tarot`, `mode_ai_settings`, etc.).
- `ModeCatalog`: o modo Sim/Não usa `id = "yes_no"`. `ORACLE_MODE_ID` (`"yes_no"`) é o mesmo identificador, também usado pelo histórico.
- `StoredOutcome`: chaves `@SerialName("yes_no")`, `"oracle"`, `"tarot"`, `"fingers"`. Campos novos de `Oracle` (`question`, `answerColor`, `aiReading`) são opcionais, então registros antigos continuam válidos.
- `DataStoreManager`: nomes de arquivo e chaves de preferência.
- `KEY_ALIAS` do Keystore.
- Room: nomes de tabela e coluna. Mudou entidade → subir a versão e escrever `Migration`; nunca `fallbackToDestructiveMigration`.

**Mover código é permitido; mudar nome gravado não.** Antes de mover um pacote, confira dois casos: o Room usa o nome da classe como tabela se `@Entity(tableName)` não estiver fixo, e classe polimórfica sem `@SerialName` serializa com o nome do pacote.

## Isolamento entre features

Não existe import de uma feature para outra. O que for compartilhado sobe para o `core/`, extraindo o **contrato**, não a implementação específica. Casos já resolvidos:

- constantes de política de IA: `core/ai/domain/AiServicePolicy.kt` (antes estavam no tarot);
- matemática de cor: `core/ui/format/ColorUtils.kt` (antes estava na roleta);
- contratos de repositório, entropia e IA: `core/data`, `core/entropy`, `core/ai/domain`.

## Testes

Mínimo necessário. Teste só onde um erro seria **silencioso e caro**:

1. lógica de `domain/` em que um bug passa despercebido (sorteio, distribuição, regras do jogo), com semente fixa;
2. migração do Room;
3. leitura de dados já gravados (`StoredOutcome` e afins).

Não se testa: ViewModel simples, UI/Composable, getters, mappers triviais, wiring de DI.

- A árvore de testes espelha a de produção: `app/src/test/.../core` e `.../features`; idem em `androidTest`. Nada de teste na raiz do pacote.
- `MainDispatcherRule` mora em `test/core/testing/` e serve aos ViewModels que forem testados.
- Mudou código que já tem teste: o teste continua passando.

## Evolução

A estrutura atual permite migrar para módulos Gradle (um por feature, mais `core`) sem reescrever nada, já que cada feature só depende do `core`. Só vale fazer se o tempo de build começar a incomodar ou se houver necessidade de impor as fronteiras pelo compilador. Até lá, a regra é verificada pelo checklist abaixo.

## Checklist antes de commitar

- [ ] `core/` não importa `features/` (exceto os três arquivos do composition root).
- [ ] `domain/` novo não importa `android.*`/`androidx.*`.
- [ ] Nenhum `kotlin.random` no caminho do sorteio.
- [ ] Nenhuma rota, `@SerialName`, chave de DataStore, nome Room ou `KEY_ALIAS` renomeado.
- [ ] `./gradlew assembleDebug testDebugUnitTest compileDebugAndroidTestKotlin` verde.
