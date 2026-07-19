# Development Mandate — Deliverables Index

This repository satisfies the **development mandate** for AI-assisted delivery. Use this page as the checklist and entry point.

## Mandate checklist

| Requirement | Location | Status |
|-------------|----------|--------|
| **README.md** | [`../README.md`](../README.md) (repo root) | ✅ Included |
| **Agents.md** | [`AGENTS.md`](./AGENTS.md) | ✅ Included |
| **Skills used during development** | [`SKILLS.md`](./SKILLS.md) | ✅ Included |
| **All raw files used during development** | [`DEVELOPMENT-RAW-FILES.md`](./DEVELOPMENT-RAW-FILES.md) | ✅ Included |

## What each file contains

### README.md (root)

Project overview, setup (Docker / local), API summary, test suite, links to all design and API docs. **Canonical setup and run guide.**

### AGENTS.md

Cursor Agent instructions used during development: architecture mandate, layer rules, error handling, logging, documentation sync, workflow expectations, and pointers to `.cursor/rules/*.mdc`.

### SKILLS.md

Cursor **Agent Skills** referenced or applied while building this service (`create-rule`, `review-bugbot`, etc.), with paths and usage notes.

### DEVELOPMENT-RAW-FILES.md

Inventory of source artifacts in the repo (278 files excluding `target/` and `.git/`): Java sources, tests, docs, Cursor rules, mock JSON payloads, Docker, scripts, and private prep notes.

## Related documentation

| Document | Purpose |
|----------|---------|
| [REQUIREMENTS.md](./REQUIREMENTS.md) | Business requirements |
| [DESIGNDOCUMENTATION.md](./DESIGNDOCUMENTATION.md) | Architecture and schema |
| [API-DOCUMENTATIONS.md](./API-DOCUMENTATIONS.md) | API contracts |
| [TRADEOFFS.md](./TRADEOFFS.md) | Design decisions |
