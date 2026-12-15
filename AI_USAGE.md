# AI Usage
- AI tool used: Kilo coding agent (implementation, tests, and documentation).
- AI was used for planning, code generation and edits, test execution, and drafting this README.
- Every AI suggestion was reviewed against the actual code/config before acceptance.
- Changes were verified by reading diffs and running the backend tests and frontend build.
- Unverified suggestions were rejected (e.g. a vue-router 5 upgrade conflicting with Vite 6 peer requirements).
- Genuine AI mistake: the initial Docker Compose config used hardcoded PostgreSQL credentials.
- Correction: credentials were moved to environment variables (`infra/docker-compose.yml` now uses `${POSTGRES_*}`).
- No AI-generated test result, Git history, or implementation claim in this repo is accepted without local verification.
