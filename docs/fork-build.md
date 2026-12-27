# Building the fork on the PDA

`pda dev integrate-build-install` builds and installs the fork on the PDA. By default it first rebuilds `integrations` from `main` plus every `feature/*` branch, so a commit on any `feature/*` branch is in the build once it is committed, and a hand edit to `integrations` is overwritten. `--no-integrate` builds the checked-out branch alone, and violet uses the `.dev` app as the only app, so use it only to check a compile.

Run it in the background (a build takes about 3 minutes) and read its log; the last line `pda: built and installed ...` confirms the install. The commit-in-build check is `git merge-base --is-ancestor SHA integrations`.

[scripts/check-episode-list](../scripts/check-episode-list) drives the podcast episode list on the PDA over adb (cover tap, Listened filter, Last played sort, direction flip) and saves a screenshot per step into the directory given as its argument. It force-stops the app first because filter and sort state survive a relaunch of a live activity, and it waits 6 seconds after the cover tap because the header shifts until the list has loaded. Tap coordinates are for the 1080x2424 PDA.

[scripts/check-speed-list](../scripts/check-speed-list) and [scripts/check-player-progress](../scripts/check-player-progress) do the same for the player's speed list and its time row: they relaunch the app, tap through to the screen and save screenshots into the directory given as their argument. Both need an item as the current item, so the expanded player opens on launch. The speed button is at (726, 1601) on the 1080x2424 PDA.

Unit tests run with `~/dev/shelfdroid-patched/scripts/sandbox-build --task :core-ui:testDebugUnitTest . OUTDIR`. It prints no pass/fail line, so redirect its output to a file and append `echo "exit=$?"` in the same command, then read the file for `FAILED` and `tests completed`; piping it through `tail` makes the call's exit status `tail`'s, which is 0 after a failed build. To tell a regression from an old failure, run the task on `git worktree add --detach DIR REV` at the earlier revision and compare.

The fork routine is in [the fork routine](../../../../git/docs/routine.md).
