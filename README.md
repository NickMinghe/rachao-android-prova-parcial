# Rachão 🏀

App Android para organizar a pelada de basquete da rua: o jogador monta o perfil, escolhe uma quadra, entra no racha, sorteia times equilibrados e marca o placar ao vivo até 21 pontos.

Versão 2.0 — interface 100% **Jetpack Compose** (sem layouts XML), **uma única Activity** com **Navigation 3**, **ViewModel + StateFlow**, **coroutines** e **kotlinx.serialization**.

## Pré-requisitos

- **Android Studio** recente, com suporte ao Android Gradle Plugin 9.4 (Gradle 9.6 é baixado automaticamente pelo wrapper).
- **Android SDK 37** (compileSdk/targetSdk 37) — instale pelo *SDK Manager* se o Studio pedir.
- Emulador ou celular com **Android 7.0 (API 24) ou superior**.
- Internet no primeiro build (para baixar as dependências).

O projeto **não usa chaves de API, senhas nem backend**: não é necessário nenhum arquivo `secrets.properties`.

## Como compilar e executar

1. Clone o repositório:
   ```bash
   git clone https://github.com/NickMinghe/rachao-android-prova-final.git
   ```
2. No Android Studio, use **File › Open** e selecione a pasta `rachao-android-prova-final`.
3. Aguarde o **Gradle Sync** terminar (o `local.properties` com o caminho do SDK é gerado automaticamente).
4. Selecione um emulador em **Device Manager** (API 24+) ou conecte um celular com depuração USB.
5. Clique em **Run ▶** (`Shift + F10`) com a configuração `app`.

Pela linha de comando:

```bash
./gradlew assembleDebug        # gera app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest    # roda os testes unitários
```

## Telas

| # | Tela | Arquivos | O que faz |
|---|------|----------|-----------|
| 1 | Perfil | `ui/perfil/PerfilScreen.kt` + `PerfilViewModel.kt` | Nome (obrigatório, com validação), apelido opcional, posição e nível 1–5. O perfil é salvo no aparelho e pré-preenchido ao reabrir o app. |
| 2 | Quadras | `ui/quadras/QuadrasScreen.kt` + `QuadrasViewModel.kt` | Saudação com apelido (ou nome), filtros (Todas / Cobertas / Ao ar livre), lista de quadras, puxar para atualizar e menu com "Simular falha de conexão". |
| 3 | Detalhe | `ui/detalhe/DetalheScreen.kt` + `DetalheViewModel.kt` | Informações da quadra, regras da casa (quando existem), confirmados, vagas, entrar/sair do racha (salvo no aparelho) e "Sortear times" a partir de 6 confirmados. |
| 4 | Placar | `ui/placar/PlacarScreen.kt` + `PlacarViewModel.kt` | Placar Laranja × Azul até 21, +1/+2/+3 e desfazer por time, histórico, banner de vencedor, elencos e "Nova partida". |

## Onde cada requisito foi atendido

- **Telas em Jetpack Compose, sem XML de layout** — não existe `res/layout`. Os únicos XML restantes são recursos (strings, cores, ícones vetoriais, manifest).
- **LazyColumn / LazyRow** — `LazyColumn` na lista de quadras, nos confirmados (detalhe) e no placar; `LazyRow` nos chips de filtro.
- **ViewModel** — um por tela. Cada um expõe um `StateFlow` com o estado imutável da tela (`collectAsStateWithLifecycle`) e funções para as ações do usuário. Eventos únicos (navegar, snackbar) usam `Channel`.
- **Coroutines** — `data/RachaoRepository.kt`: leitura do catálogo `assets/quadras.json`, leitura/gravação do perfil e das participações com `suspend` + `withContext(Dispatchers.IO)` (há um `delay` simulando a latência de rede). Os ViewModels chamam tudo em `viewModelScope.launch`; o sorteio roda em `Dispatchers.Default`.
- **Feedback dos estados assíncronos**
  - Quadras: `Carregando` (spinner), `Erro` (mensagem + "Tentar de novo"), `Vazio` (filtro sem quadras + "Ver todas"), `Sucesso` (lista); falha ao atualizar → snackbar mantendo a lista.
  - Detalhe: `Carregando`, `Erro`, `NaoEncontrada`, `Sucesso`; o botão entrar/sair mostra progresso e snackbar de sucesso ou erro.
  - Perfil: carregando o perfil salvo, botão com progresso ao salvar, snackbar em caso de erro.
  - **Para ver o estado de erro:** na tela de Quadras, abra o menu ⋮ e marque **"Simular falha de conexão"**, depois puxe a lista para atualizar (ou entre/saia de um racha).
- **Navigation 3 em uma única Activity** — `MainActivity` é a única Activity. `navegacao/Rotas.kt` define as chaves (`NavKey` `@Serializable`) e `navegacao/RachaoNavDisplay.kt` usa `rememberNavBackStack` + `NavDisplay` + `entryProvider`. Com `rememberViewModelStoreNavEntryDecorator`, cada tela tem seu ViewModel, destruído quando sai da pilha.
- **Opcionais (`String?`, `Boolean?`, `Int?`…)** — `Jogador.apelido: String?` (`?:`, `?.let`, `orEmpty()`), `Quadra.temIluminacao: Boolean?` (Sim / Não / Não informado), `Quadra.regrasDaCasa: String?`, `RotaPlacar.nomeQuadra: String?`, `PlacarUiState.vencedor: Time?`, `perfil: Jogador?`, `firstOrNull` para quadra inexistente.
- **kotlinx.serialization** — `assets/quadras.json` é desserializado em `CatalogoDto` (campos opcionais com padrão `null`, `ignoreUnknownKeys`); perfil + participações são serializados em JSON (`DadosUsuario`) e salvos em `SharedPreferences`; as rotas de navegação (inclusive os times do placar) são `@Serializable`.
- **Dados sensíveis** — o app não usa chaves nem senhas; `secrets.properties`, keystores e `.env` estão no `.gitignore`. O app **não escreve nada no Logcat** (nenhum `Log`/`println`) e mensagens técnicas de exceção não são exibidas nem registradas.

## Arquitetura

```
app/src/main/java/com/nick/rachao/
├── MainActivity.kt          única Activity (setContent + tema)
├── RachaoApplication.kt     cria o repositório (injeção de dependência manual)
├── navegacao/               Rotas (NavKey) e RachaoNavDisplay (Navigation 3)
├── data/                    RachaoRepository, DTOs do JSON e montagem das quadras
├── model/                   Jogador, Quadra, Time, Cesta, Posicao, TipoQuadra, Lado
├── ui/
│   ├── theme/               cores, tipografia e fonte do placar
│   ├── componentes/         barra superior, selos, item de jogador, estados (loading/erro/vazio)
│   ├── perfil/  quadras/  detalhe/  placar/   (Screen + ViewModel de cada tela)
└── util/Sorteio.kt          sorteio de times equilibrados ("draft em cobra")
```

Fluxo de dados: **Tela (Compose)** → chama função do **ViewModel** → **Repositório** (coroutines, JSON) → `StateFlow` → a tela recompõe com o novo estado.

## Testes

`app/src/test/` tem testes unitários da desserialização do JSON (incluindo opcionais e dado corrompido), do salvamento do perfil, do cache, da falha simulada, do sorteio e das regras do placar.
