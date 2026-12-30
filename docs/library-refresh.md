# Library refresh traffic

Fork feature `feature/RefreshOnlyChangedItems` (Todo:12032).

`LibraryItemRepository.refreshLibrary` reads the minified item list (`minified=1`: id and `updatedAt` per item), compares each `updatedAt` with the stored `LibraryItemEntity.updatedAt` (`changedItemIds`), and batch-fetches only the changed or new items. Book cleanup compares the stored books with the full remote id set; podcast episode cleanup looks only at the refetched podcasts.

Before this, every refresh downloaded the full non-minified list and then every item in full. Measured on the PDA with `pda netstats --start/--stop` (force-quit, launch, open the Security Now episode list, Wi-Fi):

| | rx | tx |
|---|---|---|
| before | 5,630,327 B | 56,022 B |
| after | 169,438 B and 169,403 B (two runs) | 21,348 B and 19,514 B |

The remaining 169 KB is not yet split further: the minified list, the other launch requests and covers all count under the API tag `0x4150`. Covers go through the same client as the API, so a separate image tag would split them.
