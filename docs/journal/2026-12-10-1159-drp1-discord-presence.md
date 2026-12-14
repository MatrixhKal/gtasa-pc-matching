# 2026-12-10: Discord Rich Presence (drp1, #5599)

**Done.** The player's Discord profile shows the mission, the zone and the time played, on Linux, macOS and the
Windows exes (`port/linux/platform/discord_presence.cpp`, in the CMake build and the vs2025 project). The owner's
choices (2026-12-10): on by default, with an off switch (settings.ini / registry `DiscordPresence` and a Display Setup >
Advanced row); details = the mission's name, else "Free roam", or "In the main menu" / "Paused"; state = the zone and
its city; elapsed time since the game started; application ID `1580542412986519562`, large image `logo` when uploaded.

- Our own client of Discord's local IPC: handshake (op 0), READY, `SET_ACTIVITY` (op 1), ping/pong, close. Unix socket
  `discord-ipc-N` in `$XDG_RUNTIME_DIR` (else TMPDIR/TMP/TEMP, /tmp) plus Flatpak's and Snap's folders, `$TMPDIR` on
  macOS, `\\.\pipe\discord-ipc-N` on Windows.
- A thread of its own does the I/O: retry every 20 s, send only on change, at most every 15 s (the latest state wins),
  clear on the switch's Off and at `rsTERMINATE`. The game's thread gathers the strings once a second.
- src/ hooks: `AppEventHandler` (idle events, terminate), script.cpp's `PRINT_BIG` in the title style, the menu row
  (Menus.cpp/.h, Frontend.cpp, Frontend_PC.cpp). `FED_DRP` in all five languages: sa_data_files#10, merged; the
  `datafiles/sources` pin moves to it.

**Learned.**
- main.scm's mission triggers set `flag_player_on_mission` (`$ONMISSION`), then `PRINT_BIG <key> 1000 2` (the title,
  `BIG_MESSAGE_TITLE`), then `LOAD_AND_LAUNCH_MISSION`; the same key is `REGISTER_MISSION_PASSED`'s. So the first
  title-style big message on a mission is its name. In the Beginning (intro.sc) prints none: "On a mission".
- `CTheZones::Init`'s navigation zone 0 is `SAN_AND`, the whole map ("San Andreas"); the city or county is the largest
  of the others around the player (info.zon's LA, SF, VE, RED, FLINTC, WHET, BONE, ROBAD).
- The presence starts at the first idle event: the front end's (`rsFRONTENDIDLE`), not during the start-up movies.
- On Windows, a pipe made by an elevated process (the laptop's ssh session) can't be opened for writing by the game in
  the user's session; the test's fake server had to run in the user's session, where Discord runs.

**Checked:** see the PR (headless x86-64 port against a fake IPC server; the Windows x64 and x86 exes on the laptop
against a fake named-pipe server). Not checked: a real Discord client (no login), macOS at run time (CI builds it).
