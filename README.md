# Crate: digging de música para DJs

O DJ descreve a **sensação** que quer passar, desenha a **curva de energia** do set, escolhe vertentes e referências. O **Claude pesquisa na web** (Beatport, Bandcamp, Traxsource, Discogs, tracklists) faixas que combinam com o pedido, e um **motor de set em Python** coloca as faixas na ordem certa: segue a curva de energia, encaixa os tons pela roda Camelot e evita saltos de BPM. No fim sai uma **nota de fluidez**, com a avaliação de cada transição.

| Camada | Tecnologia | Responsabilidade |
|---|---|---|
| `frontend/` | React 19 + TypeScript + Vite | Interface: briefing, curva arrastável, progresso ao vivo, tracklist |
| `backend/` | Java 21 + Spring Boot 4 (arquitetura hexagonal) | API, regras de negócio, integração com o Claude (SDK oficial) |
| `sequencer/` | Python 3.13 + FastAPI + NumPy/SciPy | Algoritmo de ordenação do set e nota de fluidez |

```mermaid
flowchart LR
  UI[React + TS] -- "POST /api/crates (SSE)" --> API[Spring Boot]
  API -- "web_search + web_fetch" --> Claude[(API do Claude)]
  API -- "POST /v1/sequence" --> SEQ[FastAPI · motor de set]
  API -- "progresso ao vivo" --> UI
```

A arquitetura, as decisões e como estender o projeto estão em [docs/architecture.md](docs/architecture.md).

## Rodar com Docker (mais simples)

1. Copie `.env.example` para `.env` e cole sua chave da API (https://platform.claude.com → **API Keys**; a busca na web precisa estar liberada na organização).
2. Rode:

```powershell
docker compose up --build
```

3. Abra http://localhost:5173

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

- **Backend:** testes do domínio, dos casos de uso (com portas falsas), da leitura da resposta do Claude, um teste de integração da API e testes ArchUnit que **quebram o build** se alguma camada importar o que não deve.
- **Motor de set:** regras Camelot, custos, otimizador e API.
- **Frontend:** regras da curva de energia e checagem de tipos estrita.

## Configuração

| Variável | Padrão | Efeito |
|---|---|---|
| `ANTHROPIC_API_KEY` | (sem padrão) | Obrigatória para gerar crates |
| `CRATE_MODEL` | `claude-opus-5-5` | Modelo usado |
| `CRATE_EFFORT` | `medium` | `high` pesquisa mais a fundo, mas demora e custa mais |
| `CRATE_MAX_SEARCHES` | `10` | Teto de buscas na web por crate |
| `CRATE_SEQUENCER_URL` | `http://localhost:8000` | Onde está o motor de set |
| `PORT` | `8090` | Porta do backend |

Cada crate faz algumas buscas e lê várias páginas, então custa mais que uma pergunta comum. Acompanhe os gastos no Console da Anthropic.
