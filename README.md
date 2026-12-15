# SmartInvest AI Agent

SmartInvest helps investors explore three seeded opportunities, compare their
risks and lock-ins, calculate hypothetical investment amounts, read exit
conditions, and ask an AI assistant grounded in backend data:

- Is it safe?
- How is it different?
- What if I want out?

## Technology Stack

| Layer | Technology |
|---|---|
| Backend | Java 21, Spring Boot 3.4.5 (`backend/pom.xml`) |
| Database | PostgreSQL 16, Flyway migrations, JPA `validate` |
| Frontend | Vue 3.5, TypeScript 5.7, Vite 6, Vue Router 4.5, Axios |
| AI provider | Groq OpenAI-compatible API, model `openai/gpt-oss-120b` (configurable) |
| Infra | Docker Compose — PostgreSQL only (`infra/docker-compose.yml`) |

## Architecture

```text
Vue SPA (frontend/, :5173)
  views: Opportunities / OpportunityDetail / Profile / Chat
  api/:  Axios clients (opportunities, profiles, chat) -> /api on :8080
        |
Spring Boot REST API (backend/, :8080)
  OpportunityController   GET  /api/opportunities, GET /{code}, POST /compare (2–5 codes)
  InvestorProfileController POST /api/profiles
  AgentController         POST /api/agent/chat
  ConversationController  GET  /api/conversations/{id}
        |
  AgentOrchestrator -> AiProvider (Groq) tool-calling loop (MAX_TOKENS = 2048)
  Seven tools: listOpportunities, getOpportunityByCode, compareOpportunities,
               calculateHypotheticalReturn, checkSuitability,
               getExitConditions, getInvestorProfile
        |
  Java services (CalculationService with BigDecimal, SuitabilityService)
  JPA repositories -> PostgreSQL (opportunities, investor_profiles,
                                  conversations, messages, audit events)
```

Chat flow: the frontend requires a locally stored investor profile before
`/chat`. The backend loads at most the 10 most recent messages (with a
4000-character budget in `ConversationService`, always keeping at least 2 when
available), passes a validated numeric profile ID as request context, and the
LLM may only call the approved backend tools above. Java services — never the
LLM — perform calculations.

## Engineering Decisions

- **Grounding:** tool/database results are the source of truth. The system
  prompt requires INR (₹) amounts, exact repetition of lock-in/exit wording,
  no invented fees, sectors, payout schedules, or exit terms, no return-period
  annualization or profit figures, and no universal "winner" in comparisons.
  `unitsLeft` is remaining inventory only.
- **Deterministic suitability:** exact risk-tolerance match; long-term horizon
  matches lock-ins >= 36 months (`SuitabilityService`); budget and liquidity
  are reported as unknown because the profile does not contain them.
- **Calculations are labelled hypothetical** and use `BigDecimal`
  (`CalculationService`); the return range is passed through as supplied.
- **Safe error handling:** tool and provider errors shown to users never expose
  stack traces, credentials, or internal exception text.
- **Bounded provider use:** one retry only for a `rate_limit_error` with a
  parsed wait of at most 30 seconds; per-call and per-chat token usage is
  logged by counts only (no user content or PII).
- **Secure rendering:** assistant messages are rendered as sanitized Markdown
  (marked + DOMPurify, external links `rel="noopener noreferrer"`); user
  messages are plain text interpolation. Images are stripped by design.
- **Input bounds:** chat messages are capped at 2000 characters on both the
  frontend (`maxlength`) and backend (`@Size(max = 2000)`).
- **Config:** all secrets come from environment variables (`application.yml`
  placeholders); CORS allows only `http://localhost:5173`.

## Opportunity Data (seed, `V2__seed_opportunities.sql`)

| Code | Name | Unit Price (₹) | Units Left | Expected Return % | Risk | Lock-in | Exit |
|---|---|---:|---:|---|---|---:|---|
| OPP-101 | Bengaluru Cold Storage Fund | 25000 | 40 | 9-11 | Low | 24 months | Units can be sold back only after the lock-in, subject to buyer availability. |
| OPP-102 | Vintage Whisky Cask Pool | 50000 | 3 | 12-16 | Medium | 60 months | No early exit. |
| OPP-103 | Indie Film Slate 2027 | 10000 | 500 | 0-30 | High | 36 months | Returns depend on box office. Capital can be lost. |

`description` is `NULL` for all three seed rows, and expected-return periods
are unspecified; the app must not invent either.

## What Works

- Opportunity list, detail, and compare (2–5 codes) via real REST APIs.
- Investor profile creation, stored client-side by numeric ID.
- Chat with persisted conversations, history reload by conversation ID,
  new-conversation reset, suggestion prompts, Enter-to-send / Shift+Enter.
- Seven backend tools, hypothetical-return calculation with availability
  safeguards, exit-condition lookup, and suitability assessment.
- Full backend test suite (see Testing) and a strict frontend production
  build (`vue-tsc -b && vite build`).

## Known Limitations

- **Live Groq validation is BLOCKED in this environment:** no `AI_API_KEY` is
  configured (verified by presence-only check of process/user/machine env and
  `.env` files), so live answer quality is unverified — see the evaluation
  report. Mocked/deterministic tests passing does not prove live grounding.
- No authentication: `profileId` is a validated existing ID supplied by the
  client, not an authenticated identity.
- No fees, sectors, payout schedules, or secondary-market data exist in the
  seed data; answers must state these as unavailable.
- Suitability covers risk and long-term horizon only; budget/liquidity are
  always unknown, and non-long-term horizons have no defined threshold.
- No frontend test runner and no streaming responses; assistant Markdown is
  rendered after the full response completes.
- `application.yml` contains a development-only default DB password
  (`change-me`); real deployments must set `DB_PASSWORD`.

## Local Setup

Prerequisites: Java 21, Node.js/npm, Docker.

1. Database env: copy `.env.example` to `.env` (used by Docker Compose).
2. Backend env: export the variables in `backend/.env.example`, especially a
   real `AI_API_KEY` and `DB_PASSWORD`. Never commit secrets.
3. Frontend env: copy `frontend/.env.example` to `frontend/.env`
   (`VITE_API_BASE_URL=http://localhost:8080/api`).

```powershell
docker compose -f infra/docker-compose.yml up -d
# backend (needs DB + live DB_PASSWORD; AI_API_KEY needed for chat answers)
cd backend; .\mvnw.cmd spring-boot:run
# frontend (use npm.cmd if PowerShell blocks npm.ps1)
cd frontend; npm.cmd install; npm.cmd run dev
```

## Testing

```powershell
# Backend — full suite (from backend/)
.\mvnw.cmd test
# Backend — one class
.\mvnw.cmd "-Dtest=AgentOrchestratorTest" test
# Frontend — production build (from frontend/)
npm.cmd run build
```

Live evaluation is opt-in and guarded by `-Dsmartinvest.live-eval=true`
(`LiveChatEvaluationTest`); without a secure `AI_API_KEY` it is reported as
BLOCKED, never PASS. Results are recorded in
`backend/target/chatbot-evaluation-report.md`.

Latest verified results (2026-12-15, this workspace): backend **262 run /
0 failures / 0 errors / 1 skipped** (the guarded live harness), BUILD
SUCCESS; frontend build PASS (107 modules). Live Groq cases remain **BLOCKED**
— no `AI_API_KEY` configured in this environment.

## Safety

No guaranteed returns, no "completely safe" claims, no invented financial
facts, no annualization of unspecified return periods, and no automatic
investment, purchase, sale, or payment execution. Lock-ins and exit
restrictions are explained as supplied in the data.

## Next Steps

1. Configure a secure `AI_API_KEY` and run the guarded live evaluation; fix
   only defects it actually demonstrates.
2. Add a frontend test runner and browser-level UI checks.
3. Add authoritative seed fields (e.g. descriptions, fees) only from verified
   sources — never invent them.
4. Consider real authentication before any non-local deployment.
