# Arquitetura

> Documento normativo: explica **o que** vale e **por quê**. As regras operacionais e os comandos para assistentes de IA estão em [`AGENTS.md`](AGENTS.md), que também define o vocabulário (feature, modo, subfeature, composition root).
> Se o código divergir daqui, um dos dois está errado: decida qual e conserte.

## Filosofia de desenvolvimento

O Aleastra é um projeto pessoal, de código aberto, que prioriza simplicidade, autonomia, correção funcional e organização arquitetural.

- Preferir a solução mais simples que satisfaça os requisitos reais.
- Não implementar funcionalidades ou abstrações baseadas exclusivamente em necessidades hipotéticas.
- Evitar otimizações prematuras e complexidade defensiva desproporcional.
- Não refatorar código funcional sem benefício concreto.
- Preservar a correção da lógica de negócio e a integridade dos dados da versão atual.
- Introduzir complexidade somente quando houver justificativa técnica ou funcional clara.

Boas práticas devem servir ao projeto, e não o contrário.

## Princípio fundamental

**Core vs. Features. A dependência aponta para dentro.**

- `core/` — infraestrutura compartilhada. **NUNCA** importa de `features/`, exceto nos três arquivos do composition root indicados abaixo.
- `features/` — cada feature é autocontida. Depende **só** de `core/` (e de si mesma).
- **Composition root** — `core/di/AppContainer.kt`, `core/di/ViewModelFactory.kt` e `core/ui/navigation/AppNavigation.kt` são os **únicos** arquivos que conhecem todas as features.

**Por quê:** adicionar, mudar ou remover um modo não pode exigir mexer nos outros, e a infraestrutura (entropia, banco, IA) existe uma única vez.

Exceção intencional: `core/outcome` (`StoredOutcome`) guarda como strings os nomes serializados dos modos (`oracle`, `tarot`, `fingers`). Não importa nenhuma feature; o acoplamento é só de nome, e preserva a identidade dos modos nos dados da versão atual.

> A árvore abaixo é o trecho que mais envelhece. Em caso de dúvida, vale a pasta real.

```
com.ogos.apprandomizador
├── MainActivity.kt                 ← monta o Scaffold e delega ao AppNavigation
├── RandomApplication.kt            ← cria o AppContainer
├── core/
│   ├── ai/
│   │   ├── domain/                 LlmClient, AiSettingsRepository, LlmRetry, ApiErrorMapper, SecretStore, AiServicePolicy, UntrustedText
│   │   └── data/                   OpenAiCompatibleClient, AiSettingsDataStore, KeystoreSecretStore
│   ├── data/                       IRepository, IRouletteSource, IDefaultInitialization
│   ├── database/                   AppDatabase (Room), DAOs, Converters
│   ├── datastore/                  DataStoreManager
│   ├── di/                         AppContainer, ViewModelFactory   ← composition root
│   ├── entropy/                    EntropySource, SecureEntropySource, EntropyStream, MonotonicClock
│   ├── model/                      RaffleItem, ItemList, DrawHistoryEntry
│   ├── outcome/                    StoredOutcome, IOracleRepository, OracleRepository
│   └── ui/                         MainViewModel, navigation (AppNavigation ← composition root, ModeCatalog ← catálogo de modos), theme, component, format, voice (SpeechChunking)
└── features/
    ├── ai_settings/  ui/
    ├── fingers/      domain/, ui/
    ├── hub/          ui/
    ├── oracle/       domain/, ui/ (OracleSpeechText)
    │   └── history/  domain/, data/, ui/   ← subfeature: histórico do Oráculo (lê o mesmo banco)
    ├── randomize/    data/, domain/, ui/ (component/SpinCurves)
    ├── settings/     ui/
    └── tarot/        data/, domain/ (AiReadingService, TarotPromptBuilder), ui/ (TarotSetup, TarotReading, TarotSpeechText)
```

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

1. **O ViewModel não guarda estado de apresentação.** Ordem de exibição, seleção visual, animação e ciclo de revelação pertencem à View. A sequência da roleta, por exemplo, é construída por `buildDisplaySequence` em `features/randomize/ui/DisplaySequence.kt`: o ViewModel entrega o vencedor, a UI decide como exibir. A ordem inicial segue a lista e o embaralhamento manual usa uma semente efêmera independente do giro, sem alterar a lista persistida. *Por quê:* o resultado do sorteio é decidido uma vez e não pode mudar por recomposição ou rotação de tela.
2. **`domain/` é Kotlin puro.** Zero Android/Compose. Se precisa de `Context`, `Uri` ou `Log`, não é domínio. *Por quê:* roda na JVM, sem emulador.
3. **Injeção de dependência explícita.** Serviços nascem em `AppContainer`; ViewModels em `ViewModelFactory`. ViewModel recebe **interfaces** (`IRepository`, `EntropySource`, `IOracleRepository`, `LlmClient`), nunca classes concretas. *Por quê:* troca de implementação e teste com fakes.
4. **Aleatoriedade é criptográfica.** Proibido `kotlin.random.Random`. A entropia vem de `EntropySource` (`SecureEntropySource`) e o sorteio é derivado por `EntropyStream` (SHA-256, `uniformInt`, `pickWinnerIndex`, `deriveSpinStream`, `cryptoShuffled`). *Por quê:* o resultado não pode ser previsível nem enviesado, e a fonte única mantém isso verificável.

## Como adicionar um modo

Tocam-se estes pontos, sem modificar as demais features existentes:

1. Criar `features/nome_do_modo/` (`domain/`, `ui/` e, se precisar, `data/`).
2. Registrar o modo em `core/ui/navigation/ModeCatalog.kt`, com id novo e estável.
3. Adicionar a rota em `core/ui/navigation/Routes.kt` e o destino em `AppNavigation.kt`.
4. Registrar serviços em `AppContainer` e o ViewModel em `ViewModelFactory`.
5. Textos em `res/values/strings.xml`.

Id e rota permanecem estáveis por padrão; alterações exigem aprovação explícita (ver *Compatibilidade e persistência*).

## Contratos compartilhados

| Contrato | Onde | Implementação |
|---|---|---|
| `IRepository` / `IRouletteSource` | `core/data` | `features/randomize/data/ItemListRepository` |
| `IAppSettings` | `core/data` | `core/datastore/DataStoreManager` (inclui estratégia global de cores e fonte inicial do Oráculo) |
| `IDefaultInitialization` | `core/data` | `features/randomize/data/DefaultInitialize` |
| `IOracleRepository` | `core/outcome` | `core/outcome/OracleRepository` |
| `IOracleHistoryRepository` | `features/oracle/history/domain` | `features/oracle/history/data/OracleHistoryRepositoryImpl` |
| `LlmClient` | `core/ai/domain` | `core/ai/data/OpenAiCompatibleClient` |
| `AiSettingsRepository` | `core/ai/domain` | `core/ai/data/AiSettingsRepositoryImpl` |
| `SecretStore` | `core/ai/domain` | `core/ai/data/KeystoreSecretStore` |
| `EntropySource` | `core/entropy` | `core/entropy/SecureEntropySource` |
| `DeckProvider` / `ReadingInterpreter` | `features/tarot/domain` | `FullTarotDeck` / `OfflineReadingInterpreter` |

Convenção de nomes: interfaces existentes com prefixo `I` são mantidas; interfaces novas seguem sem prefixo.

## Fluxo de dados

```
Compose (ui/)
  └─ ViewModel (ui/)  ── StateFlow somente leitura
       └─ domínio puro (domain/)  ── EntropyStream para qualquer sorteio
            └─ contrato (core/data|outcome|ai)
                 └─ implementação (data/ ou core/*/data)
                      └─ Room / DataStore / Keystore / HTTP
```

A UI nunca chama repositório direto. O ViewModel nunca importa `androidx.compose.*` além de `@Immutable`. Prefira um `StateFlow<UiState>` quando o estado agregado fizer sentido; múltiplos `StateFlow` somente leitura já existentes podem ser mantidos sem refatoração obrigatória.

## Compatibilidade e persistência

O Aleastra é um projeto pessoal em desenvolvimento ativo. Atualizações comuns devem preservar os dados atuais legíveis; não há obrigação de recuperar formatos legados. Contratos persistidos continuam estáveis por padrão.

- `Routes.*`: destinos tipados com `@SerialName` estável (`home_randomize`, `mode_oracle`, `mode_tarot`, `mode_ai_settings`, etc.).
- IDs persistidos de modos e listas: `ORACLE_MODE_ID` (`"oracle"`) é usado pelo catálogo, pelas estatísticas e pelo histórico.
- `StoredOutcome`: formatos JSON, campos obrigatórios, enums serializados e chaves `@SerialName("oracle")`, `"tarot"`, `"fingers"`. Os campos opcionais existentes podem ser mantidos; não criar compatibilidade legada nova sem necessidade aprovada.
- `DataStoreManager`: nomes de arquivo e chaves de preferência.
- Aliases e formatos criptográficos do Keystore. Os novos resultados do Oráculo têm o conteúdo cifrado com AES-GCM sob uma chave do Android Keystore exclusiva do histórico. O identificador do modo e a data ficam disponíveis para consulta e estatísticas.
- Room: nomes de tabela e coluna; modelos e relacionamentos coerentes com a versão atual.

Alterações nesses contratos exigem aprovação explícita do dono do projeto. Alterações estruturais aprovadas podem descartar os dados anteriores; não há obrigação de criar migrações Room, copiar chaves antigas ou manter leitores de formatos legados. Se o banco for reformulado, pode-se começar com um esquema Room na versão 1, removendo ou substituindo intencionalmente o banco anterior. O descarte aprovado não implica um mecanismo permanente de reset destrutivo em caso de erro ou incompatibilidade.

A integridade dos dados da versão atual continua obrigatória. Ao excluir uma roleta, excluir também suas configurações, histórico e dados estatísticos associados. Resultados independentes de outros modos seguem seus próprios ciclos de vida; não criar novas dependências entre históricos sem aprovação.

### Configurações históricas, visibilidade e utilização por modo

- O esquema Room atual começa na versão 1 com `item_list`, `draw_history`, `oracle_readings`, `list_snapshots` e `shuffle_history`. Instalações com o banco anterior precisam iniciar com os dados locais do app limpos.
- `RaffleItem.itemId` é independente da posição e dos campos editáveis. O editor e a proposta de IA conservam a identidade de linhas existentes; IDs de novas linhas são atribuídos pelo repositório usando a fonte de entropia do core.
- `ListConfiguration` captura a definição efetivamente usada na execução; `ListSnapshot` deduplica pelo conteúdo, incluindo ID da lista. Sortear e Embaralhar gravam referências e resultado em transação; Oráculo grava configuração em domínio separado e cifrada com a chave do histórico. As referências do Oráculo sobrevivem à exclusão da lista; a remoção do último registro referente elimina o snapshot. Configurações legadas desconhecidas permanecem nulas.
- `ItemList.uses/lastUsedAt` pertencem ao Sortear; `shuffleUses/shuffleLastUsedAt` pertencem ao Embaralhar. Os modos que gravam em `OracleRepository` mantêm um total e a data do último uso por modo em registros internos `usage:<modo>`, excluídos das consultas de histórico. O primeiro registro ou exclusão inicializa o total com o histórico disponível. As exclusões preservam os indicadores.
- A visibilidade é uma máscara persistida em `item_list`, independente dos itens e do sorteio. O repositório preserva uma única fonte de listas; consumidores filtram por `ListVisibility`, enquanto Configurações consulta todas. A edição atualiza apenas os campos da definição, sem sobrescrever estatísticas ou visibilidade.
- A chave DataStore `theme_palette` é independente de `theme_mode` e tem Prisma Neon como valor padrão para instalações existentes.

**Mover código é permitido; mudar nome gravado exige aprovação.** Antes de mover um pacote, confira dois casos: o Room usa o nome da classe como tabela se `@Entity(tableName)` não estiver fixo, e classe polimórfica sem `@SerialName` serializa com o nome do pacote.

Falhas de leitura não autorizam apagar dados ou credenciais automaticamente. A descriptografia apenas consulta a chave existente; a geração é reservada à criptografia de novas gravações.

## Isolamento entre features

Não existe import de uma feature para outra. O que for compartilhado sobe para o `core/`, extraindo o **contrato**, não a implementação específica. Casos já resolvidos:

- constantes de política de IA e sanitização de prompt: `core/ai/domain/AiServicePolicy.kt` e `core/ai/domain/UntrustedText.kt`;
- matemática de cor: `core/ui/format/ColorUtils.kt` (antes estava na roleta);
- contratos de repositório, entropia e IA: `core/data`, `core/entropy`, `core/ai/domain`.

## Testes

Mínimo necessário, com teto dinâmico de `linhas úteis de src/main / 200 + 1` (arredondado para cima, piso 10), verificado ao fim de cada task `Test`. Teste só onde um erro seria **silencioso e caro**: lógica de `domain/` com semente fixa, persistência e leitura de dados da versão atual (`StoredOutcome` e afins) quando houver risco concreto. Migrações e formatos legados só entram se solicitados. Se a complexidade de uma regra justificar superar o teto, peça aprovação antes de alterar a fórmula ou a verificação. O que não se testa está em `AGENTS.md`.

- A árvore de testes espelha a de produção: `app/src/test/.../core` e `.../features`; idem em `androidTest`. Nada de teste na raiz do pacote.
- `MainDispatcherRule` mora em `test/core/testing/` e serve aos ViewModels que forem testados.
