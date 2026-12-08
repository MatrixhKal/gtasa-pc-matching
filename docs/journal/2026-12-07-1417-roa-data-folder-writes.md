# 2026-12-07: nothing written into the game's data folder when the user folder can't be used (roA, #4427)

Part of #4427: the ports with a read-only data folder (a distribution's package under `/usr/share`, Flatpak, Snap,
AppImage). roA.

**Done.** Every file write in `src/` and `port/` was read and its folder found (the table in docs/linux-port.md,
"Packaging: the data folder can be read-only"). Then an x86-64 headless port (null renderer) and an SDL2 one (Vulkan on
lavapipe, a private Xvfb) of main with the scene hook and a test block (not committed) ran on a symlink shadow of the
game's files: real folders with a link per file, the folders made read-only (`chmod a-w`), and the install itself
bind-mounted read-only (`bwrap --ro-bind`), under `strace -f` for every `open` for writing, `rename`, `unlink` and
`mkdir`. The block loads fpsF's save, saves to a slot, changes a setting (gta_sa.set and settings.ini), writes the
stats, takes a gallery photo, scans "User Tracks" with three tracks and saves a replay (`SaveReplayToHD`, the F2 key).

**Learned.**

| user folder | main | with the change |
|---|---|---|
| usable (`$GTASA_USER_DIR`, or `$XDG_DATA_HOME/gtasa-pc` with `$XDG_CACHE_HOME`) | every write in the user folder; Vulkan's SPIR-V and pipeline caches and Mesa's in the cache folder | the same |
| under a read-only parent, data folder read-only | `gta_sa.set`, `stats.html`, `replay.rep` and `Gallery/gallery1.jpg` opened by their bare names in the data folder (`EACCES`, `ENOENT`); nothing said | nothing opened outside the user folder; the start says the user folder can't be used |
| under a read-only parent, data folder writable | `gta_sa.set`, `stats.html` and `replay.rep` written into the data folder | nothing written |

`CFileMgr::SetDirMyDocuments` `chdir`s to the user folder and didn't say whether it worked: when it failed, the current
folder stayed the game's, and the writers that open their files by bare names wrote them there. That's how pathA's
run put `gta_sa.set` and `stats.html` into the real install. On PC it's the same when "My Documents\GTA San Andreas
User Files" can't be made. A cancelled user-tracks scan (`CancelScan`) deletes `sa-ufiles.dat` and `sa-utrax.dat` the
same way. The saves (full paths), the scan's own files (full paths since #5467) and the port's files (settings.ini,
data-folder, the hang watchdog's reports, the Vulkan caches) never went there. The saving of a replay crashed when
`replay.rep` couldn't be opened (a read-only user folder too): repA's #5516 fixes that, and the change here makes
`SaveReplayToHD` return before its open when the user folder isn't current, so it doesn't depend on it.

**Decided.** `SetDirMyDocuments` returns whether the user folder is the current one, and `SaveSettings`,
`SaveStatsToFile`, `SaveReplayToHD`, the gallery's photo and `CancelScan` write or delete nothing when it isn't. The
readers after it (`gta_sa.set`, the mission packs, `sa-utrax.dat`) are left as PC's: a read from the data folder
changes nothing there. On the ports, `PortUserDirectory` says once on stderr when the user folder can't be made or
written. Windows keeps PC's "data" fallback for a documents folder the registry doesn't give.

**Next.** The test variables' files (`GTASA_PORT_SCREENSHOT`, `GTASA_PORT_VULKAN_SHADER_LOG`,
`GTASA_PORT_SELECT_SHOT`): a relative name is the data folder's, which a read-only one can't take.
