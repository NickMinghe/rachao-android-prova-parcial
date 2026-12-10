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
| 1 | Perfil | `ui/perfil/TelaPerfil.kt` + `PerfilViewModel.kt` | Nome (obrigatório, com validação), apelido opcional, posição e nível 1–5. O perfil é salvo no aparelho e pré-preenchido ao reabrir o app. |
| 2 | Quadras | `ui/quadras/TelaQuadras.kt` + `QuadrasViewModel.kt` | Saudação com apelido (ou nome), filtros (Todas / Cobertas / Ao ar livre), lista de quadras, puxar para atualizar e menu com "Simular falha de conexão". |
| 3 | Detalhe | `ui/detalhe/TelaDetalhe.kt` + `DetalheViewModel.kt` | Informações da quadra, regras da casa (quando existem), confirmados, vagas, entrar/sair do racha (salvo no aparelho) e "Sortear times" a partir de 6 confirmados. |
| 4 | Placar | `ui/placar/TelaPlacar.kt` + `PlacarViewModel.kt` | Recebe só o id da quadra e lê os times sorteados. Placar Laranja × Azul até 21, +1/+2/+3 e desfazer por time, histórico, banner de vencedor, elencos e "Nova partida". |

## Onde cada requisito foi atendido

- **Telas em Jetpack Compose, sem XML de layout** — não existe `res/layout`. Os únicos XML restantes são recursos (strings, cores, ícones vetoriais, manifest).
- **LazyColumn / LazyRow** — `LazyColumn` na lista de quadras, nos confirmados (detalhe) e no placar; `LazyRow` nos chips de filtro.
- **ViewModel** — um por tela. Cada um expõe um `StateFlow` com o estado imutável da tela (`collectAsStateWithLifecycle`) e funções para as ações do usuário. Eventos únicos (navegar, snackbar) usam `Channel`.
- **Coroutines** — `data/RachaoRepositorio.kt`: leitura do catálogo `assets/quadras.json`, leitura/gravação do perfil, das participações e do sorteio com `suspend` + `withContext(Dispatchers.IO)` (há um `delay` simulando a latência de rede). Os ViewModels chamam tudo em `viewModelScope.launch`; o sorteio roda em `Dispatchers.Default`.
- **Feedback dos estados assíncronos**
  - Quadras: `Carregando` (spinner), `Erro` (mensagem + "Tentar de novo"), `Vazio` (filtro sem quadras + "Ver todas"), `Sucesso` (lista); falha ao atualizar → snackbar mantendo a lista.
  - Detalhe: `Carregando`, `Erro`, `NaoEncontrada`, `Sucesso`; os botões entrar/sair e sortear mostram progresso e aviso de sucesso ou erro.
  - Placar: `Carregando`, `Erro`, `SemSorteio`, `EmAndamento`.
  - Perfil: carregando o perfil salvo, botão com progresso ao salvar, snackbar em caso de erro.
  - **Para ver os estados de erro:** na tela de Quadras, abra o menu ⋮ e marque **"Simular falha de conexão"**. Depois:
    - menu ⋮ › **Recarregar** → loading em tela cheia e depois a tela de erro com "Tentar de novo";
    - puxar a lista para baixo → a lista continua na tela e aparece um aviso de falha;
    - entrar/sair de um racha → aviso de falha.
    
    Desmarque a opção e toque em "Tentar de novo" para voltar ao normal.
- **Navigation 3 em uma única Activity** — `RachaoActivity` é a única Activity. `navegacao/Rotas.kt` define as chaves (`NavKey` `@Serializable`) e `navegacao/RachaoNavegacao.kt` usa `rememberNavBackStack` + `NavDisplay` + `entryProvider`. Com `rememberViewModelStoreNavEntryDecorator`, cada tela tem seu ViewModel, destruído quando sai da pilha.
- **Opcionais (`String?`, `Boolean?`, `Int?`…)** — `Jogador.apelido: String?` (`?:`, `?.let`, `orEmpty()`), `Quadra.temIluminacao: Boolean?` (Sim / Não / Não informado), `Quadra.regrasDaCasa: String?`, `Placar.vencedor: Time?`, `perfil: Jogador?`, `quadras[id]` devolvendo `Quadra?` para id inexistente, `JogadorJson.paraDominio(): Jogador?` para valores inválidos no JSON.
- **kotlinx.serialization** — `assets/quadras.json` é desserializado em `CatalogoJson` (campos opcionais com padrão `null`, `ignoreUnknownKeys`); perfil, participações e sorteios são serializados em JSON (`DadosUsuarioJson`) e salvos em `SharedPreferences`; as rotas de navegação são `@Serializable`.
- **Dados sensíveis** — o app não usa chaves nem senhas; `secrets.properties`, keystores e `.env` estão no `.gitignore`. O app **não escreve nada no Logcat** (nenhum `Log`/`println`) e mensagens técnicas de exceção não são exibidas nem registradas.

## Arquitetura

```
app/src/main/java/com/nick/rachao/
├── RachaoActivity.kt        única Activity (setContent + tema)
├── RachaoApplication.kt     cria o repositório (injeção de dependência manual)
├── navegacao/               Rotas (NavKey) e RachaoNavegacao (Navigation 3)
├── data/                    RachaoRepositorio e ModelosJson (formato do JSON + conversão para o domínio)
├── model/                   domínio: Jogador, Quadra, Time, Cesta, Partida, Posicao, TipoQuadra, Lado
├── ui/
│   ├── theme/               cores, tipografia e fonte do placar
│   ├── componentes/         barra superior, selos, item de jogador, estados (loading/erro/vazio)
│   ├── perfil/  quadras/  detalhe/  placar/   (Tela + ViewModel de cada tela)
└── util/Sorteio.kt          sorteio de times equilibrados ("draft em cobra")
```

Fluxo de dados: **Tela (Compose)** → chama função do **ViewModel** → **Repositório** (coroutines, JSON) → `StateFlow` → a tela recompõe com o novo estado.

Decisões de projeto:

- **Camadas separadas:** os modelos `*Json` (camada de dados) só existem dentro de `data/`; o resto do app usa os modelos de domínio de `model/`, que não dependem de JSON.
- **Mínimo de dados entre telas:** as rotas levam só ids (`RotaDetalhe(quadraId)`, `RotaPlacar(quadraId)`). O sorteio é salvo no repositório e o placar o busca pelo id da quadra.
- **Buscas em O(1):** jogadores e quadras ficam em `Map` indexado por id (`mapearJogadoresPorId`, `montarQuadras`), em vez de procurar na lista a cada acesso.
- **Nomes em português:** classes, funções e variáveis seguem camelCase em português; ficam em inglês só os nomes exigidos pelo Android/Compose (`onCreate`, `modifier`, sufixos `Activity`/`ViewModel`). Os recursos em `res/` usam snake_case.

## Testes

`app/src/test/` tem testes unitários da desserialização do JSON (opcionais, valores inválidos e dado corrompido), do salvamento do perfil e do sorteio, do cache, da falha simulada, do sorteio equilibrado e do `PlacarViewModel` (estados e regras do jogo).
