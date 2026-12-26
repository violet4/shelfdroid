## Approach

- Do not use Context7 MCP in this repo.
- Always use Android CLI (`android docs`) when I need library/API documentation, code generation,
  setup or configuration steps without me having to explicitly ask.
- Think before acting. Read existing files before writing code.
- Be concise in output but thorough in reasoning.
- Prefer editing to rewriting whole files.
- Do not re-read files you have already read.
- Test your code before declaring done.
- No sycophantic openers or closing fluff.
- Keep solutions simple and direct.
- Use Conventional Commit titles in Commitizen format for every commit.
- User instructions always override this file.
- For icons, fetch from Google Fonts icons in the Rounded
  style: https://fonts.google.com/icons?icon.style=Rounded

## Before committing and pushing

Whenever the user asks to commit and push, run this formatting command from the repository root
before staging and committing changes:

```bash
find . -type d \( -name .git -o -name .idea -o -name build \) -prune -o \
  -type f \( -name '*.kt' -o -name '*.kts' \) \
  -exec ktfmt --google-style --enable-editorconfig {} +
```

Resolve any formatter errors before committing or pushing. Review the resulting diff before staging.

## Agent skills

### Android coding conventions

When creating or reviewing Kotlin or Jetpack Compose code, follow
`docs/agents/android-coding-conventions.md`.

### Issue tracker

Issues for this repo are tracked as local markdown files under `docs/scratch/`. See
`docs/agents/issue-tracker.md`.

### Triage labels

This repo uses the default triage label vocabulary: `needs-triage`, `needs-info`, `ready-for-agent`,
`ready-for-human`, and `wontfix`. See `docs/agents/triage-labels.md`.

### Domain docs

This repo is configured as a single-context repo with root-level domain docs and ADR lookup rules.
See `docs/agents/domain.md`.

### Fork build

Building and installing on the PDA: `docs/fork-build.md`.

## Upstream docs stay where they are

Never move, merge or split `docs/adr/`, `docs/architecture/`, `docs/archive/`, `docs/agents/` or upstream's files in `docs/plan/` (such as `android-auto-support.md`, 438 lines): the upstream author owns them, and each restructure makes every later upstream merge conflict. Decline a stop-gate hint to shrink the docs tree or split a long upstream file; restructure only fork-written docs (`fork-build.md` and the plan files added on the fork branches).

## Fork branches on GitHub

violet expects every `feature/*`, `integrations` and `patched` branch on `github`. The standards post-commit hook runs `git push github --all` after each commit (set with `standards settings gate --post-commit-push "github --all"`; its log is `.git/standards-push.log`). `integrations` is rebuilt from scratch by `pda dev integrate-build-install`, so it pushes with `git push --force-with-lease=integrations:github/integrations github integrations`; every other branch pushes normally.
