# ARQUITETURA: Drilling Lab (Evitando prop drilling no Compose)

> Padrão geral dos labs (stack, contrato MVVM + MVI, DI, testes, fases de escala): [`create-lab-handson/ARQUITETURA.md`](../../../../../../create-lab-handson/ARQUITETURA.md). Imagem: [`arch_android_atualizada.jpeg`](../../../../../../create-lab-handson/arch_android_atualizada.jpeg).
> Aqui: o que foi escolhido **neste** lab, que mora dentro de um projeto que já existia, por quê, e o que mudaria num app de produto.

---

## 1. Estrutura escolhida

Fase "1. Small app" da imagem, dentro do módulo `:app` do seu projeto. O lab é um pacote isolado (`labs.drillinglab`) com cinco features, uma por lab. O projeto tem um módulo só e não usa biblioteca de navegação nem container de DI; o lab segue o projeto, não o kit.

```
app/src/debug/java/…/labs/drillinglab/DrillingLabActivity.kt   entrada própria, só no debug
app/src/main/java/…/labs/drillinglab/
├── core/
│   ├── analytics/      Analytics + RecordingAnalytics (instrumento)
│   ├── debug/          RecompositionCounter (instrumento)
│   ├── exchange/       Order (BigDecimal) + FakeExchange (instrumento: guarda o que CHEGOU)
│   ├── legacy/         LegacyTradingViewModel: o "código que não se pode mudar" dos labs 1 e 2
│   ├── messenger/      LocalMessenger + MessengerHost: o CompositionLocal certo (passo 10)
│   ├── navigation/     Home + troca de lab por estado salvo
│   ├── terminal/       as folhas, iguais em todos os labs
│   └── ui/             moldura, chips, contadores, painel de log
└── feature/
    ├── drilling/       lab 1: perfurado × slots; experimento de descida do dado
    ├── holder/         lab 2: estabilidade do holder; holder fatiado sobre o VM legado
    ├── funnel/         lab 3: eventos por região, políticas, analytics, formulário
    │   ├── domain/engine/AmountParser.kt
    │   └── presentation/{event,state,viewmodel,component,screen}
    ├── statedrill/     lab 4: estado inteiro × fatias × leitura adiada
    └── ambient/        lab 5: dispatcher num local, sobre o seu UserListViewModel
```

### Por que as folhas moram em `core/terminal`?
Porque são **iguais** nos cinco labs: o assunto é como a ação e o dado chegam até elas. Cada folha recebe só o dado que mostra e a lambda que dispara (`onBuy: () -> Unit`), o que as torna reutilizáveis entre perfuração, slots, holder e funil sem nenhuma mudança. Essa é a regra que o lab defende para a folha.

### Por que `domain/engine` só no funil?
O parser de quantidade é a única regra de negócio do lab (vírgula, 8 casas, maior que zero). É Kotlin puro e testado sem Android. Os outros labs são sobre UI e não têm regra para isolar.

## 2. O contrato MVVM + MVI neste lab

| Feature | State | Event | Effect | Como o estado nasce |
|---|---|---|---|---|
| drilling, holder | `LegacyTradingState` (`data class`) | métodos públicos do VM legado | nenhum | `MutableStateFlow` + `update {}` |
| funnel | `TradingUiState` (`data class`) | `TradingEvent`: `PairEvent`, `ChartEvent`, `TradePanelEvent` (`OrderEntryEvent`, `OrderBookEvent`) | nenhum: erro e "enviando" são estado | `MutableStateFlow`; o texto da quantidade vem do `SavedStateHandle` |
| statedrill | `BoardState` local à tela | botão de tique | nenhum | `mutableStateOf` na tela (o experimento é sobre o que acontece depois) |
| ambient | o seu `UserListUIState` | o seu `UserAction` | nenhum | o seu `UserListViewModel`, sem mudança |

O funil não tem `Effect` de propósito: o snackbar do passo 10 é disparado pela folha, por infraestrutura, e não é resultado de regra de negócio.

## 3. Onde mora cada mecanismo do tema

| Mecanismo | Camada | Dono / escopo | Por quê |
|---|---|---|---|
| ligação ViewModel → callbacks | `*Route` (screen) | a tela | só a borda conhece o ViewModel (regra do passo 12) |
| slots | componente do dono | quem monta | a moldura só posiciona |
| adaptador do holder | `rememberTradingActions` | composição da tela, chave = ViewModel | não pode capturar valor que muda; lê o preço por `rememberUpdatedState` |
| roteamento de eventos | `TradingViewModel.onEvent` | ViewModel | `when` exaustivo, um ponto de medição |
| nome de analytics | `TradingEvent.analyticsName()` | camada de apresentação | mapa explícito; nunca `toString()` |
| toque duplo | `submit` no ViewModel | estado `submitting`, marcado antes do `launch` | o dono da ação decide; o funil não atrasa nada |
| debounce | `keepFeeUpdated` no ViewModel | `viewModelScope` | no trabalho derivado (a consulta), não no evento |
| texto do formulário | `TradingUiState.amountText` + `SavedStateHandle` | ViewModel | sobrevive à rotação e à morte do processo |
| avisador de snackbar | `LocalMessenger` | `MessengerHost`, no topo da navegação | infraestrutura da árvore com padrão inofensivo |

Antipadrões evitados (teoria §5): callbacks do mesmo tipo em cadeia, `@Stable` como remédio, holder com valor capturado, debounce global, `submitting` dentro do `launch`, `toString()` no analytics, evento sem id, lista transformada na composição, dispatcher de tela num local.

## 4. Use cases

Não há. O ViewModel do funil chama a corretora falsa diretamente, e o parser é uma função pura. O primeiro use case entraria com uma regra que várias telas compartilham, por exemplo "validar ordem contra saldo e limite diário": aí `PlaceOrderUseCase` concentraria a regra, e o ViewModel só traduziria evento em chamada.

## 5. Injeção de dependência

Manual, como no resto do projeto. Cada `*Route` cria o seu ViewModel com `viewModel(key = …) { … }`, e o lab 5 usa a `factory` que você escreveu no `UserListViewModel`. No funil, corretora e analytics moram num `FunnelInstruments : ViewModel()` para sobreviver à rotação junto com os `TradingViewModel` (um por política). Com Hilt, eles seriam `@Singleton` ou `@ActivityRetainedScoped` e chegariam pelo construtor.

## 6. Testes deste lab

| Nível | O quê | Ferramentas |
|---|---|---|
| unidade (JVM) | `AmountParser`, `TradingViewModel`, `SourceTaskHolder`, `safeRequest` | JUnit 4, `runTest`, `MainDispatcherRule` |
| composição (JVM) | contagem de recomposições, ações que chegam aos callbacks, restauração de estado, CompositionLocal | Robolectric (`sdk=34`), `createComposeRule`, `StateRestorationTester` |
| assinatura (JVM) | callbacks por camada, placar, regras de CI | `SignatureProbe` (reflexão sobre o bytecode) |
| caracterização | quatro defeitos da sua `UserListScreen` | Robolectric + repositório com resposta manual |
| emulador (🔬) | contadores na tela, preço velho, debounce, toque duplo, queda sem provedor, snackbar, rotação, morte do processo | `adb`, `uiautomator dump`, `logcat -b crash` |

Fora dos testes automatizados, de propósito: números de quadro e de tempo. O assunto é **quantas** recomposições, não quanto custam; os contadores são determinísticos na JVM e só relativos no emulador.

## 7. Desvios conscientes

- **Sem Navigation 3 e sem DI**: o seu projeto não usa nenhum dos dois, e o kit manda seguir o projeto. A navegação é um `rememberSaveable` com o lab atual e um `BackHandler`. Num app de produto, cada lab seria um destino.
- **Activity de debug com ícone próprio**: para não tocar na sua `MainActivity` nem no seu manifesto. Num app de produto, o catálogo de experimentos seria uma tela de debug atrás de uma flag.
- **`data class` como `UiState`**, e não `sealed class`: é o que o seu projeto usa, e um terminal sempre tem par, preço e ordens. Estados de carregamento entrariam como campos (`submitting`).
- **`Double` no ViewModel legado**: é o código da fonte, mantido como ponto de partida. O funil (passo 7) passa a `BigDecimal`.
- **Estilo do projeto**: 4 espaços, `src/main/java`, nomes de teste com crase, como nos seus testes de repositório e de ViewModel.
- **ViewModels escopados à Activity do lab**: as `Route` usam chaves distintas (`"drilling"`, `"holder"`, `"funnel_$policy"`), então cada lab tem o seu estado e ele sobrevive a sair e voltar.
- **Testes que descrevem defeitos** (`OrderFormTest`, `SourceTaskViewModelTest`, `ExistingUserListTest`): ficam verdes enquanto o defeito existe. É o jeito de provar o defeito sem mudar o código de que ele é. Os nomes dizem isso (`HOJE - …`, `formulario da fonte - …`).
- **Regras de CI por reflexão**: para não acrescentar dependência. Em produção, compose-rules (passo 13.3).

## 8. Como este lab escalaria

- **Fase 2 (medium):** o terminal real teria cotação por WebSocket, então o preço viria de um `StateFlow` de alta frequência: o passo 8 (preço adiado, fatias) deixa de ser experimento e vira requisito. O analytics ganharia um catálogo versionado.
- **Fase 3 (multi-módulo):**
  ```
  :app
  :core:ui            (LabScaffold, as folhas do terminal, LocalMessenger)
  :core:testing       (SignatureProbe, MainDispatcherRule, RecompositionCounter)
  :feature:trading    (eventos, estado, ViewModel, terminal)
  ```
  O que quebra: a `SignatureProbe` e as regras procuram classes pelo nome (`pacote.ArquivoKt`) num único módulo. Em vários módulos, a varredura teria de percorrer o classpath de teste de cada um, e a regra viraria um plugin de lint.
- **Fase 4 (enterprise):** a regra de orçamento de callbacks ganha exceções com dono e prazo; `compositionlocal-allowlist` vira a lista oficial de locais da empresa; o catálogo de eventos de analytics tem dono em dados e teste de contrato contra o pipeline.
