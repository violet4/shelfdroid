# Android database options for a ShelfDroid fork: Room, SQLDelight, fork-table designs

Researched 2026-12-23 for Todo:11272. Companion to
[sqldelight-fork-migrations.md](sqldelight-fork-migrations.md), which holds the SQLDelight
findings. Constraint from violet: every page load and page switch takes 1 to 2 s at most, a slow
page usually means a bad schema, and a design that cannot guarantee that speed or that complicates
maintenance is rejected. Fork target: pull upstream indefinitely with no manual labor
([fork routine](../../../../git/docs/routine.md)).

## 1. Room against SQLDelight's one integer per database

Read: developer.android.com/training/data-storage/room/migrating-db-versions.

- Room versions a database with one integer, `@Database(version = N)`. A path is declared as
  `AutoMigration(from = 1, to = 2)` or a manual `Migration(startVersion, endVersion)`. A missing
  path throws `IllegalStateException` unless `fallbackToDestructiveMigration` is set, which
  "permanently deletes all data". So Room has the same single integer line per database as
  SQLDelight.
- Room needs `exportSchema` and one exported JSON schema file per version under version control
  for AutoMigration and its test helper (`MigrationTestHelper`). SQLDelight's equivalent is the
  committed `.db` snapshots that `verifySqlDelightMigration` compares.
- A Room `Migration(1, 3)` names a start and an end, so a path need not step through every
  integer. SQLDelight derives each step from a numbered file and rejects gaps. This is the one
  structural difference, and it does not help a fork: an upstream written against SQLDelight
  ships `.sqm` files, so a Room fork would have to re-express every upstream migration by hand at
  each pull. That is more manual labor than today.
- Verdict: Room does not remove the integer-per-database constraint and costs a rewrite of the
  data layer. Rejected for the fork target.

## 2. A second database or extension tables: can each page stay one indexed read?

Both designs can, because a page's read touches one table or a keyed join. Measured, not cited,
on a desktop (SQLite 3.47.1, Python `sqlite3`, 300 repetitions each, one run, so figures show
order of magnitude and not PDA timing):

| Rows in `track` | Rows read per page | Query | Median | Max |
|---|---|---|---|---|
| 1,113 | 5 | `track` only, indexed on item | 0.020 ms | 0.050 ms |
| 1,113 | 5 | join to `track_ext` in the same file | 0.025 ms | 0.075 ms |
| 1,113 | 5 | join to `track_ext` in an `ATTACH`ed file | 0.035 ms | 0.084 ms |
| 100,000 | 500 | `track` only | 1.114 ms | 1.540 ms |
| 100,000 | 500 | join, same file | 2.066 ms | 3.255 ms |
| 100,000 | 500 | join, `ATTACH`ed file | 2.094 ms | 2.659 ms |

- A keyed join (`track_ext.track_id` is the primary key) costs a small constant per row and the
  `ATTACH` boundary adds no measurable cost over the same-file join. Every figure is below 4 ms,
  three orders of magnitude under the 1 to 2 s limit.
- SQLite documents the model: an indexed lookup is "proportional to logN rather than being
  proportional to N as in a full table scan", and a query returning K rows costs "proportional to
  (K+1)*logN" (sqlite.org/queryplanner.html, read; that page does not cover joins).
- What breaks speed is a missing index, a decoded blob per row, or a join without the key. The
  fork tables must therefore have the upstream id as primary key or an indexed column. Todo:11218's
  plain `contentUrl` and `filename` columns already follow this rule.
- Costs that remain with a second file:
  - `PRAGMA user_version` is per file, and each file has its own SQLDelight schema object
    (see the companion doc).
  - Under WAL, a transaction across attached files is atomic per file only (sqlite.org/lang_attach.html,
    read). Fork data that must change atomically with an upstream row belongs in an extension
    table in the upstream file or must tolerate a missing row.
  - A query across `ATTACH` is not compile-checked by SQLDelight. This is an inference, not tested.
  - Not measured: PDA cold-open time of a second file, and the measured cost under concurrent
    writes. Measure them on the PDA before adopting.

## 3. Other options, one line each

- **Plain SQLite with a hand-rolled `user_version` ladder:** fits the fork target only as the
  guarded idempotent step (shape B in the companion doc): no upstream numbering, but no compile
  checking and a maintenance burden that violet's constraint rejects as the default.
- **DataStore:** the Android docs say "If you need to support large or complex datasets, partial
  updates, or referential integrity, consider using Room instead of DataStore"
  (developer.android.com/topic/libraries/architecture/datastore, read). It fits settings and
  flags, and fails for per-track data.
- **Realm:** not read. Not evaluated.
- **ObjectBox:** not read. Not evaluated.
  Both are non-SQLite stores that would replace upstream's data layer, which already fails the
  fork target regardless of their merits.

## Recommendation

Keep SQLDelight. Put fork-only data in a second SQLDelight database file keyed to upstream ids,
with the upstream id as primary key or an indexed column, and no fork columns on upstream tables.
Reads stay one indexed read per page, joined by `ATTACH` or by two reads, at a measured cost below
4 ms on 100,000 rows. Verify PDA cold-open time and write behaviour before committing to it.
