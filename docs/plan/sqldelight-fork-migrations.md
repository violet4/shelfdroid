# SQLDelight: fork migrations beside upstream's without renumbering upstream's

Researched 2026-12-23 for Todo:11259. SQLDelight source read at `sqldelight/sqldelight` master,
commit `20a8d09f703e9bf9764e8be1b87ddebf34d948e4`. Target: pull and rebase upstream indefinitely
with no manual labor, never renumbering or rewriting upstream's migrations
([fork routine](../../../../git/docs/routine.md)). Companion to
[abs-transcripts.md](abs-transcripts.md) section 4.

## Answers

### 1. Is a non-integer or out-of-band migration identifier accepted? No.

`toMigrationVersion()` in `sqldelight-compiler/.../core/lang/MigrationFile.kt` takes the first run
of digits and separators from the file name, drops the separators `,:.-_T` and space, and reads
what remains as one `Long`. `8.1.sqm` therefore parses as version **81**, not "between 8 and 9".
A name with no digits parses as 0. The schema `version` is the highest file number plus one, and
`migrate` runs one `if (oldVersion <= V && newVersion > V)` block per file in numeric order
(`DatabaseGenerator.kt`). The version space is one integer line. `verifySqlDelightMigration`
rejects gaps (`VerifyMigrationTask.checkForGaps`), so a decimal such as `8.1` that parses as 81
fails the check unless 10 to 80 exist.

### 2. Can fork-owned and upstream-owned SQLDelight databases share one SQLite file? No.

- SQLite stores one `user_version` integer per database file (header offset 60), and "SQLite makes
  no use of the user-version itself" (sqlite.org/pragma.html, read).
- `AndroidSqliteDriver.Callback` hands `schema.version` to `SupportSQLiteOpenHelper.Callback` and
  calls `schema.migrate(oldVersion, newVersion)` from `onUpgrade` (driver source, read). One
  schema object owns that integer per file. Two schemas on one file would both write it.
- Two files work. `ATTACH DATABASE` adds the second file to a connection, and `PRAGMA
  schema.user_version` is per attached schema (sqlite.org, read). In WAL mode, a transaction that
  updates both files is atomic per file only: a crash during `COMMIT` can leave one updated and the
  other not (sqlite.org/lang_attach.html, read).
- SQLDelight compiles queries against one database's schema, so a query joining an attached
  fork database is not verified at build time. This is an inference from how the compiler reads
  one schema; it was not tested.

### 3. How others keep local schema independent of upstream numbering

Read:

- **Django.** Each app owns its migration history, and "the numbers are just there for developers'
  reference, Django just cares that each migration has a different name". Cross-app ordering uses
  dependency tuples `("app", "0004_name")`. A local app's history never collides with a
  third-party app's (docs.djangoproject.com/en/stable/topics/migrations/). The stored
  `django_migrations` table is not on that page; it is general knowledge, unverified here.
- **Flyway repeatable migrations.** "Repeatable migrations have a description and a checksum, but
  no version", are "(re-)applied ... every time their checksum changes", and are "always applied
  last, after all pending versioned migrations" (documentation.red-gate.com, read). This is the
  closest published form of a guarded idempotent step that runs after the versioned ones.
- **SQLite.** `ATTACH` and per-schema `user_version`, above.

Not read: Rails timestamp versions, Room, Alembic branches, Apple and Android fork case studies.
No source describing how a long-lived Android fork absorbs upstream SQLDelight migrations was
found; the options below are derived from the mechanisms above, not copied from a practice.

### 4. Shapes, and the recommendation

| Shape | Upstream renumbering | Cost |
|---|---|---|
| A. Second SQLDelight database in its own file, fork tables keyed to upstream ids | None, ever. Its numbering is independent. | Two drivers. No SQL foreign key or compile-checked join to upstream tables. Needs reads in two steps or `ATTACH` with unchecked SQL. Cross-file writes are not atomic in WAL. |
| B. Fork tables in the upstream file, created by a guarded idempotent step after `migrate` | None, if no fork change goes in `.sqm` files | The step lives outside SQLDelight's schema, so the compiler does not know the tables and queries on them are not build-checked. Hand-maintained `CREATE ... IF NOT EXISTS` and guarded `ALTER`. |
| C. Fork migrations in the upstream `.sqm` sequence (today) | Every upstream migration after ours collides and must be renumbered | The manual labor the fork target forbids. |

Recommendation: **A**, and put every fork-only column in a fork table keyed by the upstream row
id, never an added column on an upstream table. Reasons: it is the only shape in which both
sequences stay SQLDelight-native, compile-checked and gap-free, and the data is additive and
independent of upstream's rows, the condition the
[migrations doc](../../../../git/docs/migrations.md) names for a separate database. Use B only
for a table needing atomic writes with upstream's rows. The "separate database is not industry
practice" line in that doc is a judgement; this research found no source for or against it.

Costs for ShelfDroid, today: `8.sqm` and `9.sqm` already add track `contentUrl` and `filename`
to an upstream table and are installed on the PDA at `user_version` 9 (Todo:11218). They are
immutable. Moving to A is a **one-time** transition, after which upstream pulls need no
renumbering:

1. Stop adding fork columns to upstream tables. Create the fork database for future fork data.
2. Upstream's next migration will want the numbers 8 or 9, which installed databases already hold
   as the fork's. That collision cannot be avoided for already-installed databases. Treat it as
   the last renumber: import upstream's migrations from the first diverging number as
   guarded, idempotent statements, then keep the fork's old `8.sqm` and `9.sqm` content as-is.
3. Move the `contentUrl` and `filename` data into the fork database in the same release, leaving
   the old columns unused.

The exact upstream version at which the fork diverged was not checked in this research, so step
2's numbers need confirming against upstream's own `.sqm` list before it is done.
