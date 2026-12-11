<div align="center">

<img src="fantasylab-frontend/public/favicon.svg" width="88" alt="FantasyLab" />

# FantasyLab

**Simulador de futebol fantasy com mercado, escalação, rodadas simuladas ao vivo, valorização de jogadores e rankings.**

Angular 20 · PrimeNG 20 · Java 25 · Spring Boot 4 · PostgreSQL 17 · Server-Sent Events · Docker

[English version](README.en.md) · [Licença MIT](LICENSE)

![Java](https://img.shields.io/badge/Java-25-orange?logo=openjdk)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.1-6DB33F?logo=springboot)
![Angular](https://img.shields.io/badge/Angular-20-DD0031?logo=angular)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-17-4169E1?logo=postgresql)
![Docker](https://img.shields.io/badge/Docker-Compose-2496ED?logo=docker)
![License](https://img.shields.io/badge/license-MIT-green)

<img src="docs/images/live.png" alt="Central ao vivo do FantasyLab" width="100%" />

</div>

> Projeto demonstrativo: **todos os clubes, jogadores, escudos e avatares são fictícios e gerados pelo próprio sistema.** Não há dados reais de futebol, imagens de atletas, APIs externas nem CDNs. As credenciais existem apenas para demonstração.

---

## Sumário

- [Visão geral](#visão-geral)
- [Telas](#telas)
- [Funcionalidades](#funcionalidades)
- [Como executar](#como-executar)
- [Usuários de demonstração](#usuários-de-demonstração)
- [Roteiro de demonstração](#roteiro-de-demonstração)
- [Regras do jogo](#regras-do-jogo)
- [Arquitetura](#arquitetura)
- [Simulação e tempo real](#simulação-e-tempo-real)
- [API REST](#api-rest)
- [Modelo de dados](#modelo-de-dados)
- [Testes](#testes)
- [Estrutura do repositório](#estrutura-do-repositório)
- [Segurança](#segurança)
- [Limitações conhecidas](#limitações-conhecidas)
- [Próximos passos](#próximos-passos)
- [Licença](#licença)

## Visão geral

O FantasyLab reproduz o ciclo completo de um fantasy game de futebol em um campeonato fictício de **20 clubes, 400 jogadores e 38 rodadas**:

1. **Mercado aberto:** cada participante tem **FC$ 100,00** para montar 11 titulares em uma formação e escolher um capitão.
2. **Rodada em andamento:** o administrador inicia a rodada, o mercado fecha e as escalações são congeladas (snapshot).
3. **Simulação minuto a minuto:** um motor determinístico gera gols, assistências, desarmes, defesas, cartões, substituições etc. a partir dos atributos dos jogadores, e tudo é transmitido ao vivo via **Server-Sent Events**.
4. **Fechamento:** pontuações consolidadas, preços recalculados, rankings atualizados e mercado reaberto para a próxima rodada.

O ambiente sobe com **um único comando** e já traz 10 participantes, times montados e **3 rodadas disputadas**, para que histórico, gráficos e rankings tenham conteúdo desde o primeiro acesso.

## Telas

| Login com acesso rápido | Painel |
|---|---|
| ![Login](docs/images/login.png) | ![Painel](docs/images/dashboard.png) |

| Mercado (filtros, ordenação, paginação) | Escalação no campo |
|---|---|
| ![Mercado](docs/images/market.png) | ![Escalação](docs/images/lineup.png) |

| Central ao vivo (SSE) | Administração (rodada em andamento) |
|---|---|
| ![Ao vivo](docs/images/live-early.png) | ![Admin](docs/images/admin-running.png) |

| Campeonato | Rankings |
|---|---|
| ![Campeonato](docs/images/championship.png) | ![Rankings](docs/images/ranking.png) |

| Histórico de escalações | Perfil do jogador |
|---|---|
| ![Histórico](docs/images/history-lineups.png) | ![Jogador](docs/images/player.png) |

| Regras e pontuação | Tema claro + inglês |
|---|---|
| ![Regras](docs/images/rules.png) | ![Tema claro](docs/images/dashboard-light-en.png) |

<p align="center">
  <img src="docs/images/mobile-dashboard.png" width="260" alt="Painel no celular" />
  &nbsp;&nbsp;
  <img src="docs/images/mobile-lineup.png" width="260" alt="Escalação no celular" />
</p>

## Funcionalidades

**Participante**
- Painel com patrimônio, posição, pontuação, evolução do patrimônio e dos pontos (gráficos), time em campo, mais valorizados, maiores pontuadores e jogos da rodada.
- Mercado com busca por nome, clube, posição, faixa de preço, média mínima, status, “só valorizados”, ordenação e paginação no servidor; compra e venda com validação de saldo, vaga na formação e disponibilidade.
- Escalação visual no campo: 5 formações (4-3-3, 4-4-2, 3-5-2, 3-4-3, 5-3-2), capitão (×1,5), rascunho ou confirmação, lista de ajustes quando a formação muda e atalho “vaga livre → mercado filtrado pela posição”.
- Central ao vivo: placares, minuto, progresso, lances (gols com assistência agrupada, cartões, defesas, substituições), pontuação parcial do meu time e ranking parcial — com reconexão automática e recuperação de estado.
- Campeonato: classificação com forma recente, calendário das 38 rodadas e detalhes de cada partida (linha do tempo e pontuação dos jogadores).
- Rankings geral (com variação de posição), por rodada e por patrimônio, com pódio.
- Histórico: pontos e posição por rodada, escalações congeladas, eventos paginados, resultados e evolução de preço.
- Perfil do jogador: atributos, histórico de preço e pontuações.
- Tema escuro/claro, **pt-BR e inglês** em tempo de execução, layout responsivo, skeletons, toasts e estados vazios.

**Administrador**
- Visão geral (usuários, times, clubes, jogadores, eventos).
- Iniciar rodada escolhendo a velocidade (rápida ≈ 15 s, normal ≈ 45 s, detalhada ≈ 90 s), acompanhar o progresso e **retomar execuções interrompidas**.
- Abrir/fechar mercado, editar a tabela de pontuação (vale a partir da próxima rodada), consultar execuções e erros.
- Reiniciar os dados de demonstração (confirmação digitando `RESET`).

## Como executar

**Pré-requisitos:** Docker com Docker Compose v2. Nada mais é necessário na máquina.

```bash
docker compose up --build -d
```

| Serviço | Container | Endereço |
|---|---|---|
| Aplicação (Angular + Nginx) | `fantasylab-frontend` | http://localhost:4200 |
| API (Spring Boot) | `fantasylab-backend` | http://localhost:8080 |
| Swagger UI | `fantasylab-backend` | http://localhost:8080/swagger-ui.html |
| PostgreSQL | `fantasylab-postgres` | `localhost:55432` (usuário/senha `fantasylab`) |

A primeira subida compila as imagens e cria os dados de demonstração (~8 s após o backend iniciar). Os containers só ficam disponíveis depois que os *health checks* passam (`postgres → backend → frontend`). Os dados ficam no volume `fantasylab-postgres-data`.

```bash
docker compose ps            # estado e saúde dos containers
docker compose logs -f fantasylab-backend
docker compose down          # para os containers (mantém os dados)
docker compose down -v       # para e apaga o volume (dados recriados na próxima subida)
```

Variáveis opcionais estão em [`.env.example`](.env.example) (copie para `.env` para sobrescrever portas, segredo JWT etc.).

> **Rede com inspeção HTTPS (antivírus/proxy corporativo):** se o build falhar com `certificate verify failed`/`PKIX`, coloque o certificado raiz (PEM, `.crt`) do antivírus ou proxy em `fantasylab-backend/certs/` e `fantasylab-frontend/certs/`. Esses certificados são confiados **apenas no estágio de build** e são ignorados pelo Git.

### Desenvolvimento local (sem Docker para a aplicação)

```bash
# Banco
docker run -d --name fantasylab-db -e POSTGRES_DB=fantasylab -e POSTGRES_USER=fantasylab \
  -e POSTGRES_PASSWORD=fantasylab -p 5433:5432 postgres:17-alpine

# Backend (Java 25)
cd fantasylab-backend
DB_URL=jdbc:postgresql://localhost:5433/fantasylab ./mvnw spring-boot:run

# Frontend (Node 22+), com proxy de /api para :8080
cd fantasylab-frontend
npm ci && npm start            # http://localhost:4200
```

## Usuários de demonstração

A tela de login tem botões de **acesso rápido** que preenchem as credenciais.

| Perfil | Usuário | Senha | Time |
|---|---|---|---|
| Administrador | `admin` | `admin123` | Laboratório FC |
| Jogador | `demo` | `demo123` | Demolidores FC |
| Jogadores | `maria`, `joao`, `lucas`, `carla`, `pedro`, `julia`, `rafael`, `beatriz` | `fantasy123` | times próprios |

## Roteiro de demonstração

1. **Explorar o painel** — entre como `demo`: veja patrimônio, posição, gráficos das 3 rodadas já disputadas e o time em campo.
2. **Negociar no mercado** — filtre por posição/preço, ordene por média; tente comprar um jogador caro (saldo insuficiente) ou de uma posição completa (mensagem traduzida do Problem Detail); venda um titular e compre outro.
3. **Ajustar a escalação** — troque a formação (ex.: 4-4-2 → 3-5-2) e observe a lista de ajustes; clique em uma vaga livre para ir ao mercado já filtrado; escolha o capitão e **confirme**.
4. **Rodar uma rodada ao vivo** — em outra janela (anônima), entre como `admin`, abra **Administração**, escolha a velocidade e clique em **Iniciar rodada**. Na janela do `demo`, abra **Ao vivo**: placares, lances, pontos do seu time e ranking parcial mudam em tempo real; o mercado aparece fechado.
5. **Fechamento da rodada** — ao fim, o toast “Rodada encerrada” aparece, o mercado reabre, os preços variam (veja *Mais valorizados* e o perfil de um jogador) e os rankings são consolidados.
6. **Histórico e regras** — em **Histórico**, compare as escalações congeladas de cada rodada; em **Regras**, veja a tabela usada em uma rodada passada. Como `admin`, edite a tabela (vale para a próxima rodada).
7. **Resiliência** — durante uma rodada, rode `docker compose restart fantasylab-backend`: a execução é marcada como *interrompida*, o frontend reconecta sozinho e o admin pode **Retomar** a partir do último minuto persistido, sem duplicar eventos.

## Regras do jogo

### Escalação
- Orçamento inicial **FC$ 100,00**; 11 titulares (sem banco e sem técnico).
- Formações: 4-3-3, 4-4-2, 3-5-2, 3-4-3, 5-3-2 (GOL / LAT / ZAG / MEI / ATA).
- Capitão obrigatório para confirmar; pontua **×1,5**, inclusive quando negativo.
- Rascunho permitido; quando a rodada começa, a escalação confirmada (ou a última válida) é congelada.
- Jogadores lesionados ou suspensos não podem ser comprados.

### Tabela de pontuação (padrão)

| Evento | Pontos | Evento | Pontos |
|---|---:|---|---:|
| Gol | +8,0 | Falta cometida | −0,3 |
| Assistência | +5,0 | Cartão amarelo | −1,0 |
| Desarme | +1,2 | Cartão vermelho | −3,0 |
| Finalização defendida | +1,0 | Gol contra | −5,0 |
| Finalização na trave | +3,0 | Pênalti perdido | −4,0 |
| Defesa (goleiro) | +1,5 | Gol sofrido (goleiro) | −1,0 |
| Pênalti defendido | +7,0 | | |
| Jogo sem sofrer gol (GOL/LAT/ZAG, ≥ 60 min) | +5,0 | | |

As regras ficam no banco, são editáveis pelo administrador e **cada rodada guarda um snapshot** das regras usadas. Todos os cálculos usam `BigDecimal` (2 casas, `HALF_UP`).

### Valorização
```
variação = (pontos na rodada − média anterior) × 0,20
limite: ±20% do preço atual · preço mínimo FC$ 1,00 · 2 casas decimais
```
Jogadores que não entram em campo não variam. Todo preço tem histórico por rodada.

### Patrimônio e rankings
- **Patrimônio** = saldo + valor atual dos jogadores do time.
- Rankings **geral**, **por rodada** e **por patrimônio**.
- Desempate: maior pontuação na última rodada → maior patrimônio → menor id do time.

## Arquitetura

```mermaid
flowchart LR
    U([Navegador]) -->|HTTP :4200| N[Nginx<br/>fantasylab-frontend]
    N -->|SPA estática| A[Angular 20 + PrimeNG]
    N -->|/api/*| B[Spring Boot<br/>fantasylab-backend]
    N -->|/api/events/stream<br/>sem buffering| B
    B -->|JPA + JDBC| P[(PostgreSQL 17<br/>fantasylab-postgres)]
    B -->|Flyway| P
```

### Backend — arquitetura hexagonal

```mermaid
flowchart TB
    subgraph IN[Adaptadores de entrada]
        REST[REST Controllers<br/>Problem Details]
        SSE[SSE Controller + SseHub]
        SCH[Scheduler da simulação]
    end
    subgraph APP[Aplicação]
        UC[Serviços de caso de uso<br/>@Transactional]
        SIM[SimulationTickService<br/>RoundFinalizer]
        SEED[Seed de demonstração]
    end
    subgraph DOM[Domínio puro - sem Spring/JPA]
        M[Modelos: Lineup, FantasyTeam, Player, Round...]
        S[Serviços: ScoringEngine, MatchEngine,<br/>ValuationPolicy, RankingPolicy, ScheduleGenerator]
        PIN[Portas de entrada]
        POUT[Portas de saída]
    end
    subgraph OUT[Adaptadores de saída]
        JPA[Persistência JPA/JDBC]
        SEC[JWT + BCrypt]
        PUB[Publicador SSE]
    end
    REST --> PIN
    SCH --> PIN
    PIN -.implementadas por.-> UC
    UC --> M & S
    SIM --> S
    UC --> POUT
    POUT -.implementadas por.-> JPA & SEC & PUB
```

- Pacote `br.com.fantasylab` dividido em `domain`, `application`, `infrastructure` e `shared`.
- O **domínio não depende de Spring nem de JPA**: regras de escalação, pontuação, valorização, ranking, calendário e o motor de partidas são classes Java puras e testadas isoladamente.
- Entidades JPA ficam na infraestrutura e são convertidas por um `EntityMapper`; os controllers expõem *views* imutáveis.
- Esquema versionado pelo **Flyway** (`ddl-auto: validate`), erros no formato **RFC 9457 Problem Details** com um `code` estável que o frontend traduz.

### Frontend

- Angular 20 *standalone*, **Signals** para estado, RxJS para HTTP/streams, Reactive Forms, rotas *lazy* e guards por perfil.
- Organização `core/` (API, auth, interceptor, guards, i18n, SSE, tema), `shared/` (escudo SVG, avatar SVG, campo, badges, gráficos), `layout/` e `features/` (auth, dashboard, market, lineup, championship, simulation, ranking, history, rules, administration).
- PrimeNG 20 (preset Aura customizado em verde), Chart.js e PrimeIcons empacotados localmente — **nenhuma CDN**.
- **Escudos e avatares são SVG gerados**: o escudo combina cores e padrão do clube (listras, faixas, diagonal, chevron, aros, quartos, cruz); o avatar é derivado de forma determinística do `avatarSeed` do jogador.

## Simulação e tempo real

```mermaid
sequenceDiagram
    autonumber
    actor Admin
    participant API as SimulationService
    participant SCH as Scheduler
    participant TICK as SimulationTickService
    participant DB as PostgreSQL
    participant HUB as SseHub
    actor Player as Participante

    Admin->>API: POST /api/simulations {speed}
    API->>DB: congela escalações (snapshots) + regras, fecha mercado
    API-->>Admin: 202 Accepted (execução RUNNING)
    API->>HUB: ROUND_STARTED, MARKET_STATUS_CHANGED (após commit)
    loop a cada tick (sem Thread.sleep na requisição)
        SCH->>TICK: tick(executionId)
        TICK->>DB: reconstrói estado a partir dos eventos persistidos
        TICK->>DB: grava eventos, placares, pontuações (upsert)
        TICK->>HUB: ROUND_PROGRESS, MATCH_EVENT, MATCH_SCORE_UPDATED,<br/>PLAYER_SCORE_UPDATED, TEAM_SCORE_UPDATED (privado), RANKING_UPDATED
        HUB-->>Player: event-stream (id, type, roundId, timestamp, payload)
    end
    TICK->>DB: consolida pontos, valoriza preços, rankings, abre mercado
    TICK->>HUB: PLAYER_PRICE_UPDATED, ROUND_FINISHED
```

**Garantias da simulação**
- **Determinística**: cada minuto usa um `SplittableRandom` derivado de (semente, rodada, partida, minuto); eventos dependem dos atributos (ataque, finalização, defesa, goleiro, disciplina…), com mando de campo e regras de consistência (expulso não volta, assistência sempre ligada a um gol, gol sofrido para o goleiro em campo etc.).
- **Idempotente e retomável**: o estado é reconstruído dos eventos persistidos a cada tick; `(match_id, sequence)` é único, pontuações usam *upsert* e existe índice parcial garantindo **uma única execução RUNNING**. Execuções órfãs (ex.: restart do backend) viram `INTERRUPTED` e podem ser retomadas sem duplicar nada.
- **Assíncrona**: a requisição retorna imediatamente; os ticks rodam num `ThreadPoolTaskScheduler`; 3 falhas seguidas interrompem a execução e registram o erro.

**SSE**
- `GET /api/events/stream` autenticado pelo header `Authorization` — o frontend usa `fetch()` com *streaming* (o `EventSource` nativo não envia headers), **o JWT nunca vai na URL**.
- Cada evento tem `id`, `type`, `roundId`, `timestamp`, `payload`; reconexão com *back-off* envia `Last-Event-ID` e o servidor reenvia o que ficou para trás (buffer de 2000 eventos). Depois de reconectar, as telas também recarregam o estado pela API.
- *Heartbeat* a cada 15 s; o cliente derruba e reabre a conexão após 40 s de silêncio.
- `TEAM_SCORE_UPDATED` é **privado** (só o dono do time recebe).
- Nginx com `proxy_buffering off`, `X-Accel-Buffering: no` e timeout longo para o stream.

| Evento | Quando |
|---|---|
| `ROUND_STARTED` / `ROUND_FINISHED` | início e fim da rodada |
| `ROUND_PROGRESS` | a cada tick (minuto, %) |
| `MATCH_STARTED` / `MATCH_SCORE_UPDATED` / `MATCH_FINISHED` | estado das partidas |
| `MATCH_EVENT` | lances de destaque (gol, assistência, cartões, defesas, pênaltis, trave, substituição) |
| `PLAYER_SCORE_UPDATED` | pontuação parcial dos jogadores afetados |
| `TEAM_SCORE_UPDATED` | pontuação do time do usuário (privado) |
| `RANKING_UPDATED` | ranking parcial/consolidado |
| `PLAYER_PRICE_UPDATED` | novos preços após a rodada |
| `MARKET_STATUS_CHANGED` / `SIMULATION_INTERRUPTED` | mercado e falhas |

## API REST

Documentação interativa: **http://localhost:8080/swagger-ui.html** (OpenAPI em `/v3/api-docs`). Todas as rotas, exceto login e health, exigem `Authorization: Bearer <token>`.

| Contexto | Endpoints principais |
|---|---|
| Auth | `POST /api/auth/login`, `GET /api/auth/me` |
| Painel | `GET /api/dashboard` |
| Clubes / jogadores | `GET /api/clubs`, `/api/clubs/{id}`, `/api/clubs/{id}/players`, `/api/players/{id}`, `/api/players/{id}/prices` |
| Mercado | `GET /api/market/players` (filtros, ordenação, paginação), `GET /api/market/status`, `POST /api/market/players/{id}/buy`, `POST /api/market/players/{id}/sell`, `GET /api/market/transactions` |
| Times | `GET /api/teams`, `GET/PUT /api/teams/me` |
| Escalação | `GET /api/formations`, `GET /api/lineups/me`, `PUT /api/lineups/me/formation`, `PUT /api/lineups/me/captain`, `POST /api/lineups/me/confirm`, `POST /api/lineups/me/draft` |
| Campeonato | `GET /api/championships/current`, `/api/championships/current/standings`, `/api/rounds`, `/api/rounds/{n}`, `/api/matches`, `/api/matches/{id}` |
| Rankings | `GET /api/rankings/general`, `/api/rankings/round?round=`, `/api/rankings/patrimony` |
| Histórico | `GET /api/history/lineups`, `/rounds`, `/scores?round=`, `/events`, `/prices/{playerId}`, `/results` |
| Pontuação | `GET /api/scoring-rules`, `GET /api/scoring-rules/rounds/{n}`, `PUT /api/scoring-rules` *(admin)* |
| Simulação | `POST /api/simulations` *(admin)*, `POST /api/simulations/{id}/resume` *(admin)*, `GET /api/simulations/live`, `GET /api/simulations` *(admin)*, `GET /api/simulations/{id}`, `GET /api/simulations/errors` *(admin)* |
| Eventos | `GET /api/events/stream` (SSE) |
| Admin | `GET /api/admin/overview`, `POST /api/admin/market/open`, `POST /api/admin/market/close`, `POST /api/admin/reset` |

Exemplo de erro (RFC 9457):

```json
{
  "type": "about:blank",
  "title": "Unprocessable Content",
  "status": 422,
  "detail": "Insufficient balance: required FC$ 16.87, available FC$ 0.12",
  "code": "INSUFFICIENT_BALANCE",
  "params": { "required": 16.87, "available": 0.12 }
}
```

## Modelo de dados

```mermaid
erDiagram
    USERS ||--o| FANTASY_TEAMS : possui
    CLUBS ||--o{ PLAYERS : tem
    PLAYERS ||--|| PLAYER_ATTRIBUTES : tem
    CHAMPIONSHIPS ||--o{ ROUNDS : tem
    ROUNDS ||--o{ MATCHES : tem
    MATCHES ||--o{ MATCH_EVENTS : gera
    FANTASY_TEAMS ||--o{ LINEUPS : monta
    LINEUPS ||--o{ LINEUP_PLAYERS : contem
    ROUNDS ||--o{ LINEUP_SNAPSHOTS : congela
    LINEUP_SNAPSHOTS ||--o{ LINEUP_SNAPSHOT_PLAYERS : contem
    ROUNDS ||--o{ PLAYER_SCORES : pontua
    ROUNDS ||--o{ FANTASY_TEAM_SCORES : pontua
    ROUNDS ||--o{ SCORING_RULE_SNAPSHOTS : usa
    PLAYERS ||--o{ PLAYER_PRICE_HISTORY : varia
    ROUNDS ||--o{ RANKING_HISTORY : registra
    FANTASY_TEAMS ||--o{ MARKET_TRANSACTIONS : negocia
    ROUNDS ||--o{ SIMULATION_EXECUTIONS : executa
    SIMULATION_EXECUTIONS ||--o{ SIMULATION_ERRORS : registra
```

O esquema completo (restrições `CHECK`, chaves únicas, índices e controle otimista por `version`) está em [`V1__initial_schema.sql`](fantasylab-backend/src/main/resources/db/migration/V1__initial_schema.sql). Os dados de demonstração usam semente fixa (`20260611`) e são **idempotentes**: só são criados se o banco estiver vazio.

## Testes

```bash
# Backend: unitários (domínio, Mockito) + integração com Testcontainers (requer Docker)
cd fantasylab-backend && ./mvnw test

# Frontend: Karma/Jasmine em Chrome headless
cd fantasylab-frontend && npm test -- --watch=false --browsers=ChromeHeadless
```

| Suíte | Cobertura principal | Resultado na última execução |
|---|---|---|
| Domínio (8 classes) | pontuação e capitão (inclusive negativo), valorização (limites ±20%, mínimo, sem jogo), escalação/formações/ajustes, saldo, desempates de ranking, calendário de turno e returno, status dos jogadores, motor de partidas (consistência em 15 sementes, determinismo, retomada) | ✅ |
| `MarketServiceTest` (Mockito) | mercado fechado, saldo insuficiente, compra/venda | ✅ |
| `FantasyLabIntegrationTest` (Testcontainers + PostgreSQL real) | seed e idempotência, segurança 401/403, regras do mercado, simulação completa, retomada sem duplicar eventos, histórico preservado | ✅ |
| **Backend total** | **68 testes** | **68 aprovados, 0 falhas** |
| Frontend (4 specs) | AuthService, interceptor (token só no header, 401), guards por perfil, i18n, tradução de Problem Details, parser SSE, campo/escudo/variação, login com acesso rápido | **21 aprovados, 0 falhas** |

Além das suítes automatizadas, o fluxo ponta a ponta foi verificado com `docker compose up --build -d` (os 3 containers *healthy*) e com um navegador automatizado: login, todas as telas sem erros de console/HTTP e uma rodada completa assistida ao vivo pelo Nginx (minuto 0 → 90 em ~47 s na velocidade normal). Esses scripts de navegador foram usados apenas para verificação e para as capturas de tela; não fazem parte do repositório.

## Estrutura do repositório

```
fantasylab/
├── docker-compose.yml          # postgres + backend + frontend, health checks, volume
├── .env.example
├── docs/images/                # capturas de tela
├── fantasylab-backend/         # Java 25 · Spring Boot 4 · Maven Wrapper
│   ├── Dockerfile              # build multi-stage → JRE Alpine, usuário não-root
│   └── src/main/java/br/com/fantasylab/
│       ├── domain/             # modelos, enums, exceções, serviços e portas (Java puro)
│       ├── application/        # casos de uso, simulação, seed, DTOs
│       ├── infrastructure/     # REST, SSE, JPA/JDBC, segurança, scheduler, config
│       └── shared/
└── fantasylab-frontend/        # Angular 20 · PrimeNG 20
    ├── Dockerfile              # build Node → Nginx
    ├── nginx.conf              # SPA + proxy /api + SSE sem buffering
    └── src/app/
        ├── core/               # API, auth, guards, interceptor, i18n, SSE, tema
        ├── shared/             # escudo, avatar, campo, badges, gráficos
        ├── layout/             # sidebar + topbar
        └── features/           # auth, dashboard, market, lineup, simulation, ...
```

## Segurança

- JWT HS256 assinado com segredo configurável (`JWT_SECRET`), expiração de 12 h, senhas com **BCrypt**.
- Perfis `PLAYER` e `ADMIN` validados **no backend** (regras por rota + `@PreAuthorize`) e refletidos no frontend (guards e menus).
- O token trafega **somente no header `Authorization`** — inclusive no stream SSE; nunca em parâmetros de URL.
- Sessão *stateless*, CORS restrito às origens configuradas, Nginx com `X-Content-Type-Options`, `X-Frame-Options` e `Referrer-Policy`.
- Eventos privados (`TEAM_SCORE_UPDATED`) filtrados por usuário no servidor.
- Imagem do backend roda como usuário não-root.
- ⚠️ Credenciais, segredo JWT e senha do banco são **apenas demonstrativos** — troque-os via `.env` em qualquer ambiente que não seja local.

## Limitações conhecidas

- **Instância única:** o buffer de reenvio do SSE e o agendador de ticks ficam em memória; vários backends exigiriam um broker/estado compartilhado (fora do escopo, que exclui filas e microsserviços).
- O token fica no `localStorage` (simples para a demonstração; cookies `HttpOnly` + proteção CSRF seriam o caminho em produção).
- Não há cadastro de novos usuários nem recuperação de senha — os 10 participantes vêm do seed.
- Os testes do frontend cobrem serviços centrais e componentes compartilhados/login; as páginas de funcionalidade foram validadas manualmente e por automação de navegador, não por specs unitárias próprias.
- As capturas e verificações foram feitas em Chrome (desktop e viewport móvel); outros navegadores não foram testados.

## Próximos passos

- Ligas privadas com convite e múltiplos campeonatos.
- Banco de reservas, técnico e substituição automática.
- Notificações (Web Push) para início/fim de rodada.
- Testes E2E versionados (Playwright) e pipeline de CI.
- Métricas (Micrometer/Prometheus) e tracing da simulação.

## Licença

Distribuído sob a [licença MIT](LICENSE).
