# Design e experiência do usuário

> Guia evolutivo do Aleastra. Registra os padrões visuais e de interação compartilhados, com referência às implementações existentes. Regras de trabalho em [`AGENTS.md`](AGENTS.md); organização técnica em [`ARCHITECTURE.md`](ARCHITECTURE.md).
> Consulte apenas a seção relevante. Se houver divergência entre este guia e o código, informe o conflito e peça decisão antes de alterar qualquer um deles.

## 1. Filosofia visual

Padronize a estrutura e os comportamentos equivalentes, preserve a personalidade de cada modo. O Aleastra não exige que todas as telas tenham a mesma composição, paleta de conteúdo ou animação.

- Use Material 3 e os componentes existentes como base. Personalize quando houver benefício concreto para a experiência ou para a identidade do modo.
- Mantenha uma hierarquia clara de título, conteúdo, ação principal e ações secundárias. Não adicione controles sem função definida.
- Procure soluções existentes antes de criar outra. Aplique a regra do segundo uso equivalente de `AGENTS.md`; não crie um componente genérico apenas por semelhança visual.
- Não replique padrões específicos de um modo em outro com necessidades diferentes. Não refatore telas fora do escopo aprovado.

## 2. Tema, cores e tipografia

A identidade padrão é Prisma Neon. O tema central é `AppRandomizadorTheme`, em `core/ui/theme/Theme.kt`, com paleta independente (`ThemePalette.kt`, `Color.kt`) e luminosidade (`ThemeMode.kt`). A tela de aparência usa cartões de prévia e aplicação imediata. Material You usa as cores dinâmicas do Android 12+, com Prisma Neon como alternativa em versões incompatíveis. As cores persistidas dos itens e a tipografia (`Type.kt`) não mudam com a paleta.

- Respeite os quatro modos existentes: sistema, claro, escuro e AMOLED. AMOLED deriva do tema escuro com superfícies próprias.
- Use os papéis semânticos de `MaterialTheme.colorScheme` para superfícies, textos, ações, bordas e erros. Combine cores de superfície com seus papéis `on*` correspondentes; não copie hexadecimais do tema para telas.
- Cores próprias são válidas quando representam conteúdo, identidade de um modo ou um efeito específico (cartas, itens da roleta, acentos do catálogo). Mantenha contraste e distinção entre conteúdo e controles. O fundo específico da roleta já é fornecido por `LocalRouletteBackground`.
- Use `MaterialTheme.typography` para a hierarquia textual. A tipografia atual personaliza `bodyLarge`; os demais estilos seguem a base Material 3. Não imponha uma fonte única a conteúdo cuja personalização seja parte do modo.
- Use `stringResource` para textos de interface, conforme `AGENTS.md`. Não dependa apenas da cor para comunicar seleção, erro ou bloqueio.

## 3. Layout, formas e ações

Use medidas existentes do componente ou da tela equivalente como referência. Não há uma escala global de espaçamentos ou raios personalizada obrigatória.

- Preserve respiros, alinhamento e hierarquia coerentes dentro da mesma tela. Como referências locais, o catálogo usa margens horizontais de 16 dp e espaçamento de 12 dp entre cartões; a tela de aparência usa margens horizontais de 16 dp.
- Ações principais e secundárias devem ser distinguíveis. Use componentes Material 3 adequados e cor de erro para ações destrutivas quando pertinente. Não use destaque visual para substituir confirmação ou descrição de uma ação.
- Use `ConfirmationDialog` quando seu contrato atender à confirmação necessária. Não force seu uso em fluxos com requisitos diferentes.
- Preserve estados de seleção, pressão, desabilitado, carregamento e erro quando aplicáveis. Não acrescente estados ou animações sem necessidade funcional.

## 4. Ícones e campos de pergunta

O catálogo central de modos é `core/ui/navigation/ModeCatalog.kt`. `CatalogModeIcon` representa ícones do catálogo, inclusive recursos vetoriais próprios e ícones Material. O tamanho usado pelo componente é 24 dp; outros contextos podem exigir dimensões diferentes.

Oráculo e Tarô são a referência existente para modos de pergunta com apresentação temática:

- Use os símbolos do catálogo também na apresentação interna: bola de cristal (`ic_mode_oracle`) e cartas (`ic_mode_tarot`). Não troque a identidade por símbolos diferentes em cada contexto.
- `ModeHeroIcon` compartilha o halo pulsante e o símbolo central: contêiner de 116 dp, halo de 108 dp, círculo de 88 dp e ícone de 36 dp. Esses valores pertencem ao componente, não são regras para todo ícone do aplicativo.
- `QuestionTextField` é o componente compartilhado de pergunta/intenção. Atualmente é um `OutlinedTextField` com raio de 18 dp, altura de uma a três linhas visuais, contador baseado em `AiServicePolicy.MAX_QUESTION_CHARS` e indicação de proximidade do limite. As quebras de linha digitadas são normalizadas; o teclado usa ação Done. O microfone próprio do campo continua presente nesta versão.
- Preserve rótulos e placeholders próprios do modo, sem avisos redundantes de opcionalidade. O ícone principal é decorativo; não o transforme em atalho de reconhecimento de voz.
- O Oráculo interpreta a resposta sorteada em uma voz mística e concisa. O Tarô conecta os arquétipos, as posições e as orientações das cartas em uma leitura intuitiva. A informação geral sobre o caráter simbólico das leituras e a orientação profissional fica em Configurações. Resultados e detalhes do histórico dispensam rodapés repetitivos. Preserve orientações de cuidado pertinentes ao contexto da leitura.

Não imponha `QuestionTextField` a editores de listas, pesquisa ou outros campos de finalidade diferente.

## 5. Navegação e catálogo de modos

A estrutura comum de navegação está em `core/ui/navigation/AppNavigation.kt`, com rotas em `Routes.kt` e barras em `core/ui/component/`. Preserve a distinção entre entrada por atalho (`Origin.TAB`) e pelo catálogo (`Origin.CATALOG`).

- Use `TopBar`, `TopBarState` e `TopBarAction` para a barra superior comum. Respeite exceções funcionais existentes, como a barra própria do histórico do Tarô.
- A `BottomBar` é um dock com quatro posições configuráveis (duas de cada lado) e o botão central elevado de Modos. Posições vazias permitem configuração; atalhos preenchidos abrem o modo e permitem edição por toque longo. Use `ShortcutPicker` e as preferências de navegação existentes.
- Modos mantém o toque simples e oferece um arco de ações rápidas por pressão prolongada. A seleção acontece no mesmo gesto, arrastando e soltando sobre o alvo; soltar fora cancela. Surpreenda-me existe exclusivamente nesse arco: o gesto semântico de toque longo também abre o arco, nunca inicia diretamente o sorteio. Ao abrir o radial, cada ícone sai de Modos e desliza até sua posição. Sua linha tracejada escura cresce junto, com um espaço entre o início da linha e o botão Modos. Enquanto o dedo estiver sobre o alvo, a linha e o ícone ganham destaque juntos. A abertura, a seleção e as etapas do sorteio têm retorno tátil. Com os efeitos sonoros ativos, a roleta toca ao girar e ao revelar o resultado, e um som de passagem acompanha o zoom e pode terminar já na tela do modo. O giro começa depois que a roleta chega ao centro. A tela do modo sorteado começa a ser montada no início do zoom e aparece na parte final, enquanto o ícone de tamanho limitado e o fundo se dissolvem. Cinco posições são previstas, com a ação atual no topo central e duas posições de cada lado, sem mostrar atalhos fictícios. O arco é uma camada sobre a interface e não modifica as medidas do dock.
- Preserve a geometria compartilhada entre abertura da borda e botão central. Atualmente as duas metades mantêm largura fixa e a expansão de atalhos não desloca o centro. Se o desenho do centro mudar em tarefa aprovada, borda, botão e rótulo devem acompanhar a mesma geometria, sem atravessar o texto.
- O dock é exibido no catálogo e nos modos acessados como atalhos válidos. Não o duplique dentro das telas ou imponha sua exibição a rotas de detalhe.
- `ModesHubScreen` usa `LazyVerticalStaggeredGrid`, com duas colunas independentes, espaçamento de 12 dp e cartões com altura conforme conteúdo. Preserve a distribuição sem espaços artificiais de uma grade de linhas alinhadas. Novos modos entram pelo `ModeCatalog`, não por duplicação de cartões manuais.
- Preserve padding e insets fornecidos pela navegação; conteúdo rolável deve conseguir chegar ao último item sem ficar encoberto pelo dock. Não acumule padding de sistema em vários níveis.

## 6. Movimento e feedback

A animação deve explicar transições, reforçar interação ou enriquecer a identidade do modo. Não precisa existir uma animação diferente para cada tela, nem uma animação universal.

- Reutilize a linguagem e os componentes existentes quando a finalidade for equivalente: halo de `ModeHeroIcon`, animações do dock em `BottomBar`, revelação do histórico em `HistoryReveal.kt`.
- Preserve continuidade entre posição, tamanho, contorno, cor e rótulo de controles que participam da mesma transição. Evite que animações mudem a área útil ou deixem controles sobrepostos.
- As transições de navegação ficam no `NavHost`, com implementação em `NavigationTransitions.kt`: entre destinos principais, fade through (240 ms); ao entrar/sair de um nível, fade e escala inversa (270 ms); ao abrir um modo pelo catálogo ou uma lista para sorteio, use transição contextual (300 ms) como base. As durações são valores iniciais para validação visual. Não associe o eixo horizontal à ordem configurável dos modos.
- Use `NavigationSharedTransitions.kt` para a transformação contextual real (320 ms): o `sharedBounds` liga o cartão do catálogo à tela aberta por `Origin.CATALOG`, ou o cartão de lista em Sortear à tela de execução. As chaves distinguem tipo e ID; a entrada por atalho, o Embaralhar e os históricos não ganham esse efeito. A transição contextual básica permanece como fallback quando não há par de elementos composto. O conteúdo conserva suas restrições finais durante a transformação; o recorte evita extravasamento dos bounds.
- Cada destino mantém a própria TopBar e seu padding durante entrada/saída. O dock continua único: `NavigationDock` conserva a medida e recebe a progressão da transição de visibilidade dos destinos (380 ms), deslizando a altura total da barra, inclusive no retorno preditivo. Entre destinos com dock, as contribuições se complementam; em uma prévia de retorno a partir de uma tela sem dock, a barra pode aparecer, mas suas ações continuam vinculadas à rota confirmada. O overlay de elementos compartilhados permanece no conteúdo, abaixo do dock.
- Use as transições nativas do Compose e o retorno preditivo do Navigation Compose. O editor intercepta o retorno quando precisa preservar o descarte/estado de trabalho; o histórico do Tarô continua interceptando quando há seleção ativa. O NavHost define as transições de retorno por botão e por gesto; não use uma animação independente para simular o gesto. Respeite a escala de duração do sistema com as APIs nativas de animação. Confirme em dispositivo real o cancelamento do gesto, a escala zero e navegações rápidas.
- Em Surpreenda-me, o ícone selecionado parte do alvo real, expande em uma roleta de modos, gira até o segmento já sorteado e amplia o ícone vencedor a partir da posição real no disco (zoom de 480 ms). A abertura usa Origin.CATALOG, mesmo para atalhos fixados, sem dock e sem repetir a transformação compartilhada do cartão. Em janelas compactas, o arco pode reduzir-se à posição central; se nem ela couber com segurança, não abre. O disco central é proporcional ao diâmetro. O gesto exige deslocamento de pelo menos 24 dp e soltura dentro do alvo. Arco e giro bloqueiam teclado e semântica do fundo e são canceláveis por retorno ou interrupção da tela. A escala de animação do sistema governa o movimento, não o resultado.
- Em Sortear, Rodar e Embaralhar formam duas ações adjacentes com cantos externos arredondados, as mesmas cores de botão e área de toque mínima de 48 dp. O ícone Shuffle encolhe levemente enquanto pressionado. Embaralhar altera só a ordem temporária dos cartões ativos, com movimento de troca, som conforme a preferência global e retorno tátil do sistema; não inicia sorteio.
- O movimento apresenta um resultado; não deve determinar ou alterar a regra de negócio do sorteio. Respeite a separação de responsabilidades de `ARCHITECTURE.md`.
- Respeite as preferências existentes de som e voz. Consulte `core/ui/voice/`, `FingersAudio` e os usos de `TickPlayer` antes de criar outro mecanismo. Efeitos específicos podem permanecer locais ao modo.

## 7. Históricos, privacidade e configurações

Os históricos de Oráculo e Tarô têm conteúdo e fluxos próprios. Não crie uma tela universal para todos os históricos por antecipação.

- Para comportamentos equivalentes, use como referência `LockedHistoryStrip`, `HistoryRevealFab` e `HistoryDetailActions`. A autenticação existente é `rememberDeviceAuthentication`, em `core/ui/DeviceAuthentication.kt`.
- Com proteção ativada, preserve o bloqueio de conteúdo sensível até autenticação bem-sucedida. Considere também detalhes, busca, filtros, rótulos, ações e estados temporários que possam revelar conteúdo protegido. Não confunda ocultação de interface com criptografia em armazenamento.
- Confirme exclusões definitivas e deixe claro seu alcance. Tarô e Oráculo usam seleção por pressionamento prolongado, barra contextual com contagem, cancelamento e exclusão em lote; sem seleção, a ação de limpar atua no escopo atual. Com filtros estruturados ativos (Tarô), a limpeza apaga apenas os IDs correspondentes confirmados, informando a quantidade. Sem filtro, apaga apenas o histórico daquele modo. Não há busca textual nem ação Selecionar todos. A seleção e as confirmações são canceladas quando a sessão protegida termina. Históricos futuros devem seguir esse padrão, sem criar uma feature universal.
- Diferencie histórico vazio de filtro sem resultados quando a tela oferece esses recursos. Preserve os estados de erro e proteção existentes.
- Nas configurações, use `SettingsSectionHeader`, `SettingsGroupCard`, `SettingsRow` e `SettingsSwitchRow` quando adequados. Mantenha controles, descrições e estado selecionado previsíveis.

- A geração com IA no editor de roletas usa uma ação de brilho (`AutoAwesome`) na Top App Bar e uma Modal Bottom Sheet com descrição, seleção opcional de cores, progresso/cancelamento e proposta completa para revisão. Aplicar modifica apenas o rascunho; o salvamento permanece explícito.
- A opção Visibilidade de roletas nas Configurações lista todas as roletas com interruptores independentes por modo e acesso à edição, inclusive quando todas as opções estão ocultas. Ocultar não apaga ou desativa itens, e não invalida a fonte já configurada do Oráculo.
- Em Configurações, o grupo Modos e roletas concentra as estratégias de cores (com amostras das paletas fixas) e a fonte inicial do Oráculo; as escolhas são apresentadas em painéis inferiores com seleção única.

## 8. Acessibilidade e validação visual

Diretrizes para telas novas ou alteradas, sem exigir auditoria geral ou refatoração retroativa:

- Verifique legibilidade e contraste nos temas claro, escuro e AMOLED (e sistema quando pertinente), especialmente em texto secundário, estados selecionados e cores de conteúdo.
- Preserve alvos de toque adequados (preferencialmente 48 dp ou mais) e descrições acessíveis para ícones acionáveis sem rótulo. Ícones decorativos não precisam repetir informação já anunciada.
- Considere telas estreitas, escala de fonte ampliada, textos longos, teclado aberto, rolagem e insets. Use dimensões responsivas quando houver necessidade concreta.
- Em alterações de navegação, confira atalho vazio/preenchido, edição, seleção, retorno e abertura pelo catálogo. Em alterações de histórico protegido, confira bloqueio, autenticação e retorno ao estado protegido conforme o fluxo.
- Faça a verificação prática no emulador ou dispositivo quando possível. Preview, compilação e leitura de código não comprovam acabamento visual. Se não verificou a tela, reporte isso, conforme `AGENTS.md`.

## 9. Manutenção deste guia

Os caminhos de código são referências relativas a `app/src/main/java/com/ogos/apprandomizador/`. O código é a referência para detalhes de implementação; este documento registra a intenção dos padrões, sem reproduzir toda a implementação.

Registre aqui apenas padrões aprovados com relevância para usos futuros. Preferências específicas e decisões ainda não implementadas ficam no planejamento da funcionalidade até sua aprovação e implementação. Não transforme backlog, hipóteses de design ou valores locais em requisitos globais. Não crie novos módulos, arquivos de tokens ou componentes somente para atender a este guia.
