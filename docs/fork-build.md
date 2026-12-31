# Building the fork on the PDA

`pda dev integrate-build-install` builds and installs the fork on the PDA. By default it first rebuilds `integrations` from `main` plus every `feature/*` branch, so a commit on any `feature/*` branch is in the build once it is committed, and a hand edit to `integrations` is overwritten. `--no-integrate` builds the checked-out branch alone, and violet uses the `.dev` app as the only app, so use it only to check a compile.

Run it in the background (a build takes about 3 minutes) and read its log; the last line `pda: built and installed ...` confirms the install. The commit-in-build check is `git merge-base --is-ancestor SHA integrations`.

The fork routine is in [the fork routine](../../../../git/docs/routine.md).

## Building a stack that is not `integrations`

`--no-integrate --source WORKTREE` builds a worktree's checkout (detached is fine), for a hand-merged stack: `git worktree add --detach DIR main`, then `git merge` or `git cherry-pick` the branches wanted. Merge only branches with the same base: a branch rebased onto upstream `main` 9efa4921 conflicts in seven player and download files with a `feature/*` branch still on the older `main` 43058fc1. A stack on 9efa4921 also fails dependency verification until the whole debug runtime classpath is pinned (Todo:12051). Check the stack carries `core-database/src/main/sqldelight/migrations/` 8 and 9 before installing over an existing app, or it crashes on launch.
