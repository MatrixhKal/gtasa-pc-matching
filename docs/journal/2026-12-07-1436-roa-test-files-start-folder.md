# 2026-12-07: the test variables' files are the starting folder's, not the data folder's (roA, #4427)

Part of #4427: the ports with a read-only data folder (a distribution's package, Flatpak, Snap, AppImage). roA.

**Done.** The x86-64 SDL2 port (Vulkan on lavapipe, a private Xvfb) of main with the scene hook ran on a symlink
shadow of the game's files with its folders read-only (the install bind-mounted read-only, `bwrap --ro-bind`), started
in a writable folder of its own, under `strace -f`, with the port's test variables given relative names:
`GTASA_PORT_SELECT=ok GTASA_PORT_SELECT_SHOT=select.ppm GTASA_PORT_SCREENSHOT=600:shot.ppm
GTASA_PORT_VULKAN_SHADER_LOG=shaders.txt`.

**Learned.**

| file | main | with the change |
|---|---|---|
| `GTASA_PORT_SELECT_SHOT` | the data folder's (the current folder when the dialog draws): `EACCES`, "selection: can't write select.ppm" | the starting folder's, written |
| `GTASA_PORT_SCREENSHOT` | the data folder's (#5470's start folder, taken after `main` changed to it): `EACCES`, nothing said | the starting folder's, written; a frame that can't be written says so |
| `GTASA_PORT_VULKAN_SHADER_LOG` | the data folder's: 24 appends, each `EACCES` | the starting folder's, written |

A relative name was the data folder's because `PortSelectDataDirectory` changes to it before anything else, and the
renderer's start folder (`rwmbr_os.cpp`) and the selection dialog's `fopen` came after. A package's data folder is
read-only, and a test's files have no business in the game's files anyway.

**Decided.** `paths.cpp` keeps the folder the game was started in (`PortStartDirectory`, taken before the change to the
data folder), and `PortStartPath` makes a user's relative name a path from it, as any command's file is. The renderer's
start folder is that one on the ports; the Windows exe keeps its working folder (the game's). A screenshot that can't
be written says so on stderr, as the dialog's did. Absolute names are unchanged, so `side-by-side.py` (which passes
absolute paths) is unaffected.
