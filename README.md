# Crate: digging de música para DJs

O DJ descreve a **sensação** que quer passar, desenha a **curva de energia** do set, escolhe vertentes e referências e define o **mix de popularidade** (quantas faixas conhecidas, medianas e raras). O **Claude pesquisa na web** (Beatport, Bandcamp, Traxsource, Discogs, tracklists) faixas que combinam com o pedido, e um **motor de set em Python** coloca as faixas na ordem certa: segue a curva de energia, encaixa os tons pela roda Camelot e evita saltos de BPM. No fim sai uma **nota de fluidez**, com a avaliação de cada transição.

Quem usa entra com **GitHub ou Google** e tem uma **cota diária** (por padrão, 3 crates e 20 trocas de faixa). A chave da API do Claude fica só no servidor: ninguém precisa ter chave, e o dono da instalação controla o gasto.

| Camada | Tecnologia | Responsabilidade |
|---|---|---|
| `frontend/` | React 19 + TypeScript + Vite | Interface: briefing, curva arrastável, progresso ao vivo, tracklist |
| `backend/` | Java 21 + Spring Boot 4 (arquitetura hexagonal) | API, regras de negócio, login OAuth2, cota diária, integração com o Claude (SDK oficial) |
| `sequencer/` | Python 3.13 + FastAPI + NumPy/SciPy | Algoritmo de ordenação do set e nota de fluidez |

```mermaid
flowchart LR
  UI[React + TS] -- "POST /api/crates (SSE)" --> API[Spring Boot]
  API -- "web_search + web_fetch" --> Claude[(API do Claude)]
  API -- "POST /v1/sequence" --> SEQ[FastAPI · motor de set]
  API -- "progresso ao vivo" --> UI
```

A arquitetura, as decisões e como estender o projeto estão em [docs/architecture.md](docs/architecture.md).

## Usar o Claude desta máquina (sem chave da API)

Se o Claude Code está instalado e logado na sua máquina (`claude` no terminal), o Crate usa essa conta direto, sem `ANTHROPIC_API_KEY`. Vale só no modo local (`CRATE_AUTH_MODE=local`), com você como único usuário: a assinatura do Claude é pessoal e não pode atender outras pessoas. Com login de várias pessoas, o Crate exige a chave da API.

O backend precisa rodar fora do Docker para enxergar o seu `claude`. Cada comando num terminal, a partir da raiz:

```powershell
docker compose up -d sequencer
```

```powershell
mvn -f backend/pom.xml spring-boot:run "-Dspring-boot.run.arguments=--crate.auth.mode=local"
```

```powershell
npm --prefix frontend run dev
```

Abra http://localhost:5173. No log do backend aparece `Motor: Claude Code desta máquina`. Cada crate gasta do limite da sua assinatura, e o Claude Code roda só com busca e leitura de páginas liberadas, numa pasta temporária vazia, sem MCP e sem salvar a sessão. Se ele não estiver logado, rode `claude` uma vez e faça login.

## Rodar com Docker (mais simples)

1. Copie `.env.example` para `.env` e cole sua chave da API (https://platform.claude.com → **API Keys**; a busca na web precisa estar liberada na organização).
2. Configure o login (veja [Login](#login)) ou, só para testar na sua máquina, use `CRATE_AUTH_MODE=local`.
3. Rode:

```powershell
docker compose up --build
```

4. Abra http://localhost:5173

## Rodar em desenvolvimento

Requisitos: Java 21, Maven, Python 3.12+, Node 22+. Cada parte roda num terminal.

**Motor de set** (porta 8000):

```powershell
cd sequencer
python -m venv .venv
.venv\Scripts\pip install -e ".[dev]"
.venv\Scripts\uvicorn crate_sequencer.api:app --app-dir src --port 8000
```

**Backend** (porta 8090; lê o `.env` da raiz):

```powershell
cd backend
mvn spring-boot:run
```

**Frontend** (porta 5173; `/api` é encaminhado para o backend):

```powershell
cd frontend
npm install
npm run dev
```

Sem o motor de set no ar, o crate continua funcionando, só que na ordem sugerida pelo Claude e sem nota de fluidez.

## Login

O login é OAuth2: o Crate nunca vê senha. Só aparecem na tela os provedores com client id configurado.

**GitHub** (o mais rápido de configurar): em https://github.com/settings/developers → **New OAuth App**

| Campo | Valor |
|---|---|
| Homepage URL | `http://localhost:5173` |
| Authorization callback URL | `http://localhost:5173/login/oauth2/code/github` |

Copie o Client ID e gere um Client Secret para `GITHUB_CLIENT_ID` e `GITHUB_CLIENT_SECRET` no `.env`.

**Google** (opcional): em https://console.cloud.google.com/apis/credentials crie um **ID do cliente OAuth** do tipo "Aplicativo da Web", com o URI de redirecionamento `http://localhost:5173/login/oauth2/code/google`, e preencha `GOOGLE_CLIENT_ID` e `GOOGLE_CLIENT_SECRET`.

Em produção, troque `http://localhost:5173` pelo endereço público do site nos dois provedores.

**Modo local** (`CRATE_AUTH_MODE=local`): sem login, todo mundo entra como o mesmo usuário. Serve para desenvolver; não publique assim.

**Cota diária (só com login OAuth):** no modo local não há limite, porque é um usuário só, na própria conta. Com login de várias pessoas, cada usuário pode gerar `CRATE_CRATES_PER_DAY` crates e fazer `CRATE_REPLACEMENTS_PER_DAY` trocas por dia. Renova à meia-noite (fuso `CRATE_QUOTA_ZONE`). Se o Claude falhar, o uso é devolvido. A contagem fica num banco H2 em `backend/data/` (no Docker, no volume `crate-data`); o SQL é portável para PostgreSQL. Para o gasto total nunca passar de um valor, defina também um limite mensal no Console da Anthropic.

## Testes

```powershell
cd backend; mvn test
```

```powershell
cd sequencer; .venv\Scripts\pytest
```

```powershell
cd frontend; npm test; npm run typecheck
```

- **Backend:** testes do domínio, dos casos de uso (com portas falsas), da cota (inclusive a virada do dia e pedidos simultâneos no banco), da leitura da resposta do Claude, testes de integração da API e da segurança (401, CSRF, logout, modo local) e testes ArchUnit que **quebram o build** se alguma camada importar o que não deve.
- **Motor de set:** regras Camelot, custos, otimizador e API.
- **Frontend:** regras da curva de energia e checagem de tipos estrita.

## Configuração

| Variável | Padrão | Efeito |
|---|---|---|
| `ANTHROPIC_API_KEY` | (sem padrão) | Chave da API. Obrigatória com login de várias pessoas |
| `CRATE_CLAUDE_ENGINE` | `auto` | `api`, `cli` (Claude Code desta máquina, só no modo local) ou `auto` (chave se houver; senão, no modo local, o Claude Code) |
| `CRATE_CLAUDE_CLI` | `claude` | Comando do Claude Code |
| `CRATE_CLAUDE_CLI_TIMEOUT` | `10m` | Tempo máximo de uma pesquisa pelo Claude Code |
| `CRATE_AUTH_MODE` | `oauth` | `oauth` (GitHub/Google) ou `local` (sem login, só desenvolvimento) |
| `GITHUB_CLIENT_ID` / `GITHUB_CLIENT_SECRET` | (vazio) | Liga o "Entrar com GitHub" |
| `GOOGLE_CLIENT_ID` / `GOOGLE_CLIENT_SECRET` | (vazio) | Liga o "Entrar com Google" |
| `CRATE_CRATES_PER_DAY` | `3` | Crates por usuário por dia, só com login OAuth (`-1` sem limite, `0` desliga) |
| `CRATE_REPLACEMENTS_PER_DAY` | `20` | Trocas de faixa por usuário por dia, só com login OAuth (`-1` sem limite) |
| `CRATE_QUOTA_ZONE` | `America/Sao_Paulo` | Fuso em que o dia da cota vira |
| `CRATE_DB_URL` | H2 em `./data/crate` | Banco da contagem de uso |
| `CRATE_MODEL` | `claude-opus-5-5` | Modelo usado |
| `CRATE_EFFORT` | `medium` | `high` pesquisa mais a fundo, mas demora e custa mais |
| `CRATE_MAX_SEARCHES` | `10` | Teto de buscas na web por crate |
| `CRATE_SEQUENCER_URL` | `http://localhost:8000` | Onde está o motor de set |
| `PORT` | `8090` | Porta do backend |

Cada crate faz algumas buscas e lê várias páginas, então custa mais que uma pergunta comum. Acompanhe os gastos no Console da Anthropic.
