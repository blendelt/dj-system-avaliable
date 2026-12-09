# Arquitetura do Crate

## Visão geral

São três serviços, cada um com uma responsabilidade:

- **frontend** (React + TypeScript): só apresenta. Não tem regra de negócio além de desenhar a curva.
- **backend** (Java, Spring Boot): dono das regras. Decide quantas faixas cabem no set, qual energia cada slot pede, como pedir as faixas ao Claude e como validar o que volta. Também cuida do login e da cota diária de cada usuário.
- **sequencer** (Python): um algoritmo isolado, sem estado, que ordena faixas e dá a nota de fluidez. Pode ser trocado, escalado ou reescrito sem tocar no resto.

```mermaid
sequenceDiagram
  participant UI as Frontend
  participant API as Backend (Java)
  participant C as Claude (web search)
  participant S as Sequencer (Python)
  UI->>API: POST /api/crates (briefing, cookie de sessão + X-XSRF-TOKEN)
  API->>API: UsageQuota reserva 1 crate da cota do dia (ou recusa)
  API->>API: SlotPlanner divide o set em slots com energia-alvo
  API->>C: prompt + ferramentas web_search / web_fetch (streaming)
  C-->>API: buscas e páginas lidas (eventos)
  API-->>UI: SSE "progress" (Buscou "...", Abriu beatport.com)
  C-->>API: JSON com as faixas
  API->>S: POST /v1/sequence (energia, BPM, tom + alvos)
  S-->>API: ordem + nota de fluidez
  API-->>UI: SSE "done" (crate)
```

## Backend: arquitetura hexagonal (portas e adaptadores)

```
com.crate
├── domain/                 regras puras, Java sem framework
│   ├── model/              Brief, Track, CamelotKey, EnergyCurve, BpmRange, Slot, Crate, FlowReport,
│   │                       PopularityMix, Popularity, UserId, UsagePolicy, Allowance…
│   ├── service/            SlotPlanner
│   └── exception/          DomainException, InvalidBriefException, InvalidTrackException
├── application/            casos de uso, sem framework
│   ├── port/in/            GenerateCrateUseCase, ReplaceTrackUseCase, ScoreSetUseCase, GetUsageUseCase
│   ├── port/out/           TrackDiscoveryPort, SetSequencerPort, UsageLedgerPort (+ exceções da porta)
│   ├── service/            implementações dos casos de uso
│   ├── quota/              UsageQuota (reserva e devolve cota) + QuotaExceededException
│   └── progress/           ProgressEvent (sealed) + ProgressListener
├── adapter/
│   ├── in/web/             REST + SSE, DTOs, mapeamento HTTP ↔ domínio
│   │   └── auth/           usuário logado (GitHub/Google/local) → UserId
│   ├── out/claude/         SDK da Anthropic: prompts, streaming, parser
│   ├── out/sequencer/      cliente HTTP do motor Python
│   └── out/persistence/    contador de uso em SQL (JdbcClient + Flyway)
└── config/                 único lugar que monta as peças (Spring @Configuration, segurança)
```

A dependência sempre aponta **para dentro**: `adapter → application → domain`. O domínio não sabe que existe Spring, HTTP, Claude ou Python.

### Regras garantidas por teste (ArchUnit)

`HexagonalArchitectureTest` quebra o build se:

1. o domínio importar aplicação, adaptadores, Spring, Jackson ou o SDK da Anthropic;
2. a aplicação importar adaptadores ou frameworks;
3. um adaptador depender de outro (ex.: o web chamando o Claude direto);
4. alguma classe fora de `adapter.out.claude`/`config` usar o SDK da Anthropic;
5. alguma classe fora de `adapter.out.persistence`/`config` usar JDBC ou SQL;
6. alguma classe fora de `adapter.in.web`/`config` usar o Spring Security.

Ou seja: a arquitetura não depende de disciplina, ela é verificada a cada `mvn test`.

### Decisões

| Decisão | Por quê |
|---|---|
| Portas de saída para descoberta e ordenação | O núcleo pede "faixas" e "uma ordem"; quem atende pode ser o Claude, outro modelo, um banco próprio ou um mock nos testes. |
| `Track` com builder e `Optional` nos metadados | Lojas nem sempre publicam BPM/tom; o tipo deixa isso explícito em vez de espalhar `null`. Uma faixa só é `verified` se tiver fonte https. |
| `FlowReport.unavailable()` (objeto nulo) | Se o motor Python cair, o crate continua saindo; a interface só esconde a nota. |
| `ProgressEvent` como `sealed interface` | O compilador obriga o mapeamento para o frontend a tratar todo tipo de evento novo (`switch` exaustivo em `WebMapper`). |
| Erros do SDK traduzidos em `DiscoveryFailedException.Reason` | Nenhum detalhe do provedor vaza para fora do adaptador; o frontend recebe um código estável e uma mensagem em português. |
| SSE em vez de WebSocket | O fluxo é de mão única (servidor → navegador) e passa por proxies HTTP comuns. |
| Threads virtuais (Java 21) para as pesquisas | Cada pesquisa passa minutos esperando a rede; thread virtual custa quase nada parada. |
| Parser tolerante | Um campo ruim vira "ausente" em vez de derrubar o crate inteiro; JSON é extraído mesmo com texto em volta. |
| Login OAuth2 no próprio Crate, chave da API só no servidor | A Anthropic não permite que apps de terceiros usem o login do claude.ai como motor. O usuário entra com GitHub/Google e quem paga a API é o dono da instalação, protegido pela cota. |
| Motor alternativo: Claude Code da máquina (`ClaudeCliSession`) | Para uso pessoal, sem chave: o backend roda `claude -p` com a conta logada de quem o executa. Só no modo local, porque a assinatura é pessoal; com `CRATE_AUTH_MODE=oauth` a configuração recusa subir com `engine=cli`. As duas sessões implementam `SearchSession`, então prompt, parser e tradução de erros são os mesmos. O CLI roda com só `WebSearch`/`WebFetch`, numa pasta temporária vazia, sem MCP, sem comandos e sem salvar sessão. |
| Sessão em cookie HttpOnly + CSRF no modo SPA | O frontend é servido na mesma origem (Vite/nginx fazem proxy), então não há token em `localStorage` para roubar via XSS. |
| Sem cota no modo local | A cota protege quem paga a API quando várias pessoas entram. No modo local é um usuário só, na própria conta (ou no próprio Claude Code), então `UsagePolicy.unlimited()`: o uso continua sendo contado, só nunca barra. Com OAuth, `-1` também desliga o limite. |
| Cota reservada antes e devolvida só se a descoberta falhar | Erro do provedor não é culpa do usuário; já quem fecha a aba no meio gastou tokens e não recebe de volta (evita abuso). |
| Incremento atômico (`UPDATE ... WHERE used < limite`) | Dois pedidos ao mesmo tempo nunca passam da cota, sem lock na aplicação. Testado com 40 pedidos simultâneos. |
| Mix de popularidade em quantidades, não em "nível" | O DJ diz quantas faixas conhecidas, medianas e raras quer; `PopularityMix.distribute` (maior resto) fecha exatamente no total de faixas, e o frontend usa a mesma regra para mostrar os números. O prompt traz os critérios de cada tipo e cada faixa volta etiquetada, então dá para conferir. |
| Estrelas e cores ao lado da energia, não no lugar dela | A energia (0–10) continua guiando a curva e o motor de set. `Stars` (1–4, momento do set) e `TrackColor` (atmosfera, pelo código de cores do DJ) são classificados pelo Claude com os critérios no prompt. A `ColorJourney` opcional divide o set em trechos iguais, um por cor: cada `Slot` leva a cor-alvo, o prompt pede a atmosfera de cada slot e o motor de set soma um custo de cor (peso 0,9) para não embaralhar a jornada ao ordenar por tom e BPM. A troca de faixa mantém estrelas e cor do slot. |
| Playlists no servidor, com colunas para listar e o conteúdo em JSON versionado | A lista ordena e conta pelas colunas (`user_id`, `updated_at`); briefing, faixas e fluidez vão num documento (`PlaylistDocument`, `version`) que só o adaptador de persistência conhece, separado do contrato HTTP. Toda consulta filtra pelo dono, e a playlist de outra pessoa responde 404, como se não existisse. |
| Biblioteca de referências no servidor, uma linha por artista ou faixa | A chave sem diferença de maiúsculas (`name_key`) entra na chave primária, então a mesma referência não é guardada duas vezes nem com corrida entre requisições. Tirar é `POST /api/references/remove` com corpo, porque o nome pode ter qualquer caractere e não precisa ir na URL. |
| `UserId` = `provedor:id`, sem nome nem e-mail no banco | Guarda só o necessário para contar uso. Nome e foto vêm da sessão. |

## Motor de set (Python)

```
crate_sequencer/
├── camelot.py     notação Camelot e distância na roda
├── costs.py       custos normalizados (0–1): harmônico, BPM, energia × alvo
├── optimizer.py   CostModel (matrizes pré-calculadas) + SetOptimizer
├── scoring.py     nota de fluidez e qualidade de cada transição
├── model.py       tipos do domínio (dataclasses imutáveis)
└── api.py         FastAPI + Pydantic (contrato JSON em camelCase)
```

**Algoritmo:**

1. Atribuição ótima só pela energia com o algoritmo húngaro (`scipy.optimize.linear_sum_assignment`).
2. Busca local determinística: troca pares e inverte trechos (2-opt) enquanto o custo total cair, agora somando tom e BPM entre faixas vizinhas.

Custo total = `peso_energia × Σ desvio da curva` + `Σ (peso_tom × custo harmônico + peso_bpm × custo de BPM)` entre vizinhas. A nota de fluidez é `100 × (1 − custo / pior custo possível)`.

## Como estender

| Quero… | Onde mexer |
|---|---|
| Trocar o Claude por outra fonte de faixas | Novo adaptador implementando `TrackDiscoveryPort` + trocar o bean em `ClaudeConfig`. Nada mais muda. |
| Salvar crates num banco | Nova porta `CrateRepository` em `application/port/out`, adaptador em `adapter/out/persistence` (o banco e o Flyway já estão lá). |
| Outro provedor de login | Novo `case` em `SecurityConfig.provider` e a leitura dos atributos em `CurrentUsers`. |
| Planos com cotas diferentes | `UsagePolicy` por usuário (ex.: porta `PlanRepository`) em vez de uma política global. |
| Trocar H2 por PostgreSQL | Driver no `pom.xml` e `CRATE_DB_URL`; o SQL e a migração já são portáveis. |
| Analisar áudio (BPM/tom por prévia) | Novo módulo no `sequencer` (ex.: `analysis/` com librosa) e um endpoint; no backend, nova porta `AudioAnalysisPort`. |
| Mudar os pesos do algoritmo | `Weights` em `sequencer/model.py` (ou expor no request). |
| Novo tipo de evento de progresso | Adicionar um `record` em `ProgressEvent`; o compilador aponta o `switch` do `WebMapper` que precisa tratar o novo tipo. |
