# SKILLS.md — Cursor Agent Skills Used During Development

This project was built with **Cursor Agent** assisted by **Agent Skills** (instruction files under the user's Cursor skills directory) and **project rules** (`.cursor/rules/*.mdc`).

Skills live at: `~/.cursor/skills-cursor/` (user-level, not committed to this repo).

---

## Skills applied on this project

| Skill | Path | How it was used |
|-------|------|-----------------|
| **create-rule** | `~/.cursor/skills-cursor/create-rule/SKILL.md` | Authored and maintained all seven [`.cursor/rules/`](../.cursor/rules/) project rule files (layer architecture, error handling, logging, Java conventions, design patterns, documentation standards, core index). |
| **create-skill** | `~/.cursor/skills-cursor/create-skill/SKILL.md` | Reference for skill structure when documenting agent workflow (this file). |
| **review-bugbot** | `~/.cursor/skills-cursor/review-bugbot/SKILL.md` | Available for PR-style bug review via Bugbot subagent (`Diff: branch changes`). |
| **review-security** | `~/.cursor/skills-cursor/review-security/SKILL.md` | Available for OWASP-aligned security review of local diffs. |
| **split-to-prs** | `~/.cursor/skills-cursor/split-to-prs/SKILL.md` | Available to split large change sets into reviewable PRs. |

---

## Skills available but not primary on this repo

| Skill | Purpose |
|-------|---------|
| `automate` | Cursor Automations |
| `babysit` | Keep PR merge-ready (CI, comments) |
| `canvas` | Rich visual artifacts / dashboards |
| `create-hook` | Cursor hooks (`hooks.json`) |
| `loop` | Recurring prompt execution |
| `sdk` | Cursor SDK (`@cursor/sdk`) programmatic agents |
| `statusline` | CLI status line customization |
| `update-cursor-settings` | VS Code / Cursor settings |

These were not required for core service delivery but remain available in the Cursor environment.

---

## User-level rules (not skills, always active)

Configured in Cursor **user rules** and applied alongside skills:

| Rule area | Effect on this project |
|-----------|------------------------|
| Git commit protocol | Commit only when user asks; HEREDOC messages; no destructive git |
| Pull request protocol | Use `gh` for PRs; push with `-u` when creating PR |
| Code principles | Minimal scope, no over-engineering, match conventions |
| Security (workspace) | `bb-cursor-security-rules` — OWASP SSDLC, strict enforcement |

---

## How skills + rules worked together

```mermaid
flowchart TD
    U[User request] --> A[Cursor Agent]
    A --> R[.cursor/rules/*.mdc]
    A --> S[Agent Skills when relevant]
    A --> D[docs/REQUIREMENTS + DESIGNDOCUMENTATION]
    R --> C[Java implementation]
    S --> C
    D --> C
    C --> T[mvn test - 135 tests]
    T --> API[docs/API-DOCUMENTATIONS.md sync]
```

1. **create-rule** established persistent project conventions (layers, errors, docs).
2. **Agent** implemented features against [DESIGNDOCUMENTATION.md](./DESIGNDOCUMENTATION.md).
3. **review-bugbot / review-security** available for optional pre-merge review.
4. **User git rules** gated all commits and pushes.

---

## Creating or extending skills for this repo

To add a project-specific skill:

1. Read `~/.cursor/skills-cursor/create-skill/SKILL.md`.
2. Place new skill under `~/.cursor/skills-cursor/<skill-name>/SKILL.md`.
3. Reference it from [AGENTS.md](./AGENTS.md) and this file.

Project rules (`.mdc`) are preferred for **always-on** conventions; skills for **task-specific** workflows (review, PR split, automation).

---

## Related

- [AGENTS.md](./AGENTS.md) — full agent instructions
- [DEVELOPMENT-MANDATE.md](./DEVELOPMENT-MANDATE.md) — mandate checklist
- [DEVELOPMENT-RAW-FILES.md](./DEVELOPMENT-RAW-FILES.md) — includes `.cursor/rules/` raw files
