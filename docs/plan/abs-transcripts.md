# Audiobookshelf transcripts and subtitles: server state, standards, prior work

Researched 2026-12-23 for Todo:11256. Server source read at `audiobookshelf/audiobookshelf` master,
commit `0ef0a302784931d42eeed35a5a4582351a3d9213` (2026-12-23). The repository moved from
`advplyr/audiobookshelf` to the `audiobookshelf` organisation; the old URL redirects, but the
GitHub search API rejects it, so search with the new name.

## 1. Does the server have a transcript or subtitle place? No.

Read from source (grep of `server/` for transcript, subtitle, caption, vtt, srt, webvtt):

- No model, column, migration, route or controller handles transcripts. The newest migration is
  `v2.35.0-add-last-refresh-token.js`; none touches captions.
- `subtitle` in `server/` is the book's subtitle (`Book.subtitle`, folder-name parsing in
  `scandir.js`, OPF `dc:subtitle`). It is unrelated.
- `server/utils/globals.js` has `SupportedAudioTypes`, `SupportedEbookTypes` and
  `TextFileTypes: ['txt', 'nfo']`. `.vtt` and `.srt` are not in any list, so a sidecar caption
  file is stored only as an unclassified entry in the item's `libraryFiles` (JSON column) and the
  API returns it there with no link to an audio file or episode.
- Podcast RSS parsing (`server/utils/podcastUtils.js`) reads `enclosure`, `guid` and
  `podcast:chapters` (stored in `PodcastEpisode.chapters`, a JSON column; the chapters file is
  fetched from its URL). It never reads `podcast:transcript`. `Feed.js` only declares the
  `podcast` namespace for the RSS the server publishes.
- `PodcastEpisode` has an `extraData` JSON column (it holds `guid` today). It is the only
  existing extensibility hook on the episode row.

Consequence for the client: today the only discovery path is scanning `libraryFiles` and matching
filenames to audio files (issue 5683 states this).

## 2. The standard to follow

The Podcast Namespace `podcast:transcript` tag is the one cross-vendor standard with a defined
data shape. Verbatim from `docs/tags/transcript.md` in the Podcastindex-org/podcast-namespace
repository (read, raw file):

- Parent `<item>`, count "Multiple" ("Multiple tags can be present for multiple transcript
  formats").
- `url` (required): "URL of the podcast transcript."
- `type` (required): "Mime type of the file such as `text/plain`, `text/html`, `text/vtt`,
  `application/json`, `application/x-subrip`".
- `language` (optional): "If there is no language attribute given, the linked file is assumed to
  be the same language that is specified by the RSS `<language>` element."
- `rel` (optional): "If the `rel="captions"` attribute is present, the linked file is considered
  to be a closed captions file, regardless of what the mime type is. In that scenario, time codes
  are assumed to be present in the file in some capacity."

Format guidance, from `docs/examples/transcripts/transcripts.md` (read, raw file):

- "WebVTT is used by Apple Podcasts for ingest, and also natively supported by web browsers.
  Because the WebVTT format is the most flexible, it's an ideal choice if you can only support one
  format." Listed under "Recommended", with `<v Name>` voice spans for speakers.
- HTML (`<cite>` speaker, `<time>`, `<p>`) is the low-fidelity, searchable form. Listed under
  "Recommended".
- JSON ("In use"): `{"version": "1.0.0", "segments": [{"speaker", "startTime", "endTime",
  "body"}]}`. It is the only listed form that carries word-level timing (one segment per word).
- SRT is `application/x-subrip`. Plain text is `text/plain`.
- A browser-based player needs CORS headers on the transcript URL.

Implication for a data model: one row per (episode or audio file, transcript variant) with
`url`/source, `mime type`, `language`, `rel`, plus where the bytes live locally. Apple's ingest
format is WebVTT, so a sidecar `.vtt` is the interoperable local form. Apple and Spotify
developer documents were not read; do not cite them from this file.

## 3. Issues, pull requests and forks

Searched `audiobookshelf/audiobookshelf` (issues and PRs) for transcript, subtitle(s), caption,
vtt, srt, whisper, lyrics, synced, `podcast:transcript`. None defines a schema. Summary:

| Item | State | What it is | Schema? |
|---|---|---|---|
| Issue 2919 | open | mfcar's umbrella: tasks for VTT/SRT parsing, `podcast:transcript`, same-name sidecar, auto-download, multi-language file prefix `en-`/`es-` | No: a checklist; proposes a filename-prefix language convention only |
| PR 2918 | open, 2024 WIP | Web player; endpoint `api/items/:id/file/:fileid/transcript` returns the `.vtt` sharing the audio file's basename; `<track>` element | No table; matching by filename. Diff (branch `mfcar/audiobookshelf:mf/vttSupport`, 9 commits from 2024-05) touches `LibraryFile.js`, `AudioTrack.js`, `globals.js`, `LibraryItemController.js` only |
| Issue 5683 | open, 2026-10-29 | Download `podcast:transcript`; per-episode metadata "could include the format, language, download status and a version indicator for caching, with an empty list when no transcripts are available" | Proposal in prose, closest to a schema; no code |
| Issue 1723 | open | Whisper generation; maintainer reply 2023-04-26: "Maybe we first add support for an `srt` subtitle file" | No |
| Issue 2257 | open | SRT sidecar mapping to tracks | No |
| Issue 4909 | open | Mobile app does not download or show `.srt` listed under Library Files | No |
| Issue 4661, 5285 (closed), 189, 2544 | | Auto-transcription and summaries, whisper-style sync, full-text search | No |
| Issue 5446 | closed | Upload a VTT/SRT sidecar into an existing item; a forced rescan is needed before it shows up | No |
| PR 5816, PR 5825 | open | Podcast catalogue and metadata (already known) | Not transcript schemas; not re-read here |

Forks:

- mfcar (`mfcar/audiobookshelf`, last push 2026-11-06). In issue 5683 (2026-11-18) mfcar wrote:
  "I added full support for transcriptions on ABS and hope to show something in the next few
  days." No transcript branch was found: the 31 branches have only `mf/vttSupport` (2024). A
  `mfcar/audiobookshelf-client-react` repository exists. The schema work, if any, is not public.
- Vito0912 (`Vito0912/audiobookshelf`, active 2026-12-23): said in issue 2919 (2026-08-01) that
  their fork has "subtitle generation (to webvtt, also supporting karaoke style)" and that a client
  uses WebVTT. No branch with that name is visible among 60 branches; GitHub commit search on the
  fork returned nothing. Unverified, so treat as no public schema. They also state that frontend
  pull requests to the Vue client are not merged.
- michalisb: comments in 2919 (2026-08-10) that they work on transcription, favour TTML for
  karaoke-style display and have a "VVT export/embed solution". No `audiobookshelf` fork exists
  under that account (the four public repositories are unrelated).
- Searches of the app repository (`audiobookshelf/audiobookshelf-app`) for transcript PRs returned
  a 422 and were not completed.

Unreached: Discord (where Vito0912 and mfcar discuss their forks) and the Reddit threads.

Reading of the evidence: upstream has no design to align with. An independent client model that
follows `podcast:transcript` attributes will not conflict with anything merged upstream, and
5683's field list (format, language, download status, version) matches it.

## 4. SQLDelight migration numbering

Source read: `sqldelight/sqldelight` master, commit `20a8d09f703e9bf9764e8be1b87ddebf34d948e4`
(2026-12-22).

- File naming: the documentation says "Migration files are named `<version to upgrade from>.sqm`"
  and shows only contiguous numbering. It does not mention gaps.
- Gaps are rejected. `VerifyMigrationTask.kt` (`checkForGaps`, called from `execute()`) walks the
  migration files in order and fails with `Gap in migrations detected. Expected migration N, got
  M.`. The task is `verifySqlDelightMigration`, which the documentation says runs as part of
  `check`. Gaps therefore cannot be used when that task runs.
- Without that task, the generated `migrate` code (`DatabaseGenerator.kt`) tolerates gaps: it
  sorts files by `version`, emits one `if (oldVersion <= V && newVersion > V)` block per file and
  sets the schema version to the highest file number plus one. The same task also compares the
  migrated schema with the committed `.db` snapshots of earlier versions (`checkMigration`).
- A file's version is the leading digits of its name; other characters after them are ignored; no
  digits gives 0.

Answer for the fork routine ([../../../../git/docs/migrations.md](../../../../git/docs/migrations.md),
whose "Open" line this resolves): numbering gaps are unusable while `verifySqlDelightMigration`
runs in `check`. Renumbering the imported upstream migration to the next free number after ours is
the only approach compatible with it. An upstream migration that arrives after we shipped the
same number is imported as the next number, with guarded statements. This is a consequence of the
tool's check, not a published practice; no source recommending another approach was found.
