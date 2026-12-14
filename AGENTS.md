# Instructions for AI agents (AGENTS.md: the same as CLAUDE.md)

Read [CONTRIBUTING.md](CONTRIBUTING.md) before changing anything, and follow its **Rules** in every task. The ones
agents most often miss:

- **Show what changed.** Every change a player can see or feel needs BEFORE / AFTER screenshots or a short video
  (captions burned into the images, BEFORE left or top), hosted in the wiki repository's `images/<issue>/` and
  embedded in the issue, the pull request and the wiki entry. The required `evidence` check fails a pull request
  that changes code unless its description embeds them, or says `No visible change: <why>` when nothing a player can
  see or feel changes (use the pull request template's "Before / after" section).
- **Test runs never touch a player's own files:** scratch `HOME` and `XDG_*` folders (or `GTASA_USER_DIR`), input
  devices hidden. Keep `XDG_RUNTIME_DIR` short if you set it (Unix socket paths stop at 108 characters).
- **Sources:** only the Android decompilation and its IDA database for code; SilentPatch SA for fixes, credited. No
  other GTA decompilation, reimplementation or mod.
- **Every platform builds** (`gates`), each piece of work adds a `docs/journal/` entry, and fixes go on the wiki's
  Fixes / Port fixes pages.
