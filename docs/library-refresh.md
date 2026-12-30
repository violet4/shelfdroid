# Library refresh traffic

Fork feature `feature/RefreshOnlyChangedItems` (Todo:12032).

`LibraryItemRepository.refreshLibrary` reads the minified item list (`minified=1`: id and `updatedAt` per item), compares each `updatedAt` with the stored `LibraryItemEntity.updatedAt` (`changedItemIds`), and batch-fetches only the changed or new items. Book cleanup compares the stored books with the full remote id set; podcast episode cleanup looks only at the refetched podcasts.

Before this, every refresh downloaded the full non-minified list and then every item in full. Measured on the PDA with `pda netstats --start/--stop` (force-quit, launch, open the Security Now episode list, Wi-Fi):

| | rx | tx |
|---|---|---|
| before | 5,630,327 B | 56,022 B |
| after | 169,438 B and 169,403 B (two runs) | 21,348 B and 19,514 B |

## The remaining traffic, per request

A temporary network interceptor logged each request's `Content-Length` (not committed). Force-quit, then launch, on the PDA over Wi-Fi:

| Request | Bytes |
|---|---|
| `POST /api/authorize` | 42,414 |
| `GET /api/libraries/{id}/items?minified=1` (3 libraries) | 43,457 + 31,327 + 2,660 |
| `GET /api/users/{id}/listening-stats` (2 users) | 16,703 + 81 |
| `GET /api/libraries` | 2,371 |
| `GET /api/users` | 1,402 |
| `GET /api/tags` | 11 |
| Total | 140,441 |

No response carried a `Content-Encoding` header at the network interceptor, so the server sent them uncompressed. Compressing responses on the server or its reverse proxy would shrink these JSON bodies more than any app change; that is outside this repository and not measured.

The launch-time listening-stats fetch moved data only the user-info screen reads, and that screen fetches its own user's stats when opened. `feature/NoBackgroundListeningStats` removes it: launch requests 140,441 B to 123,642 B. Integrated build, force-quit, launch and the Security Now list: 147,939 B rx (was 169,438 B).

The authorize call and the minified item lists remain: the first carries the progress sync and the second is the change detection `changedItemIds` needs. Covers go through the API client, so a separate image tag would split them; the log above shows no cover request at launch.
