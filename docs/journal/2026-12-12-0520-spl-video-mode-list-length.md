# 2026-12-12: the video mode list is freed by its own length, not the new adapter's (spL, #5007)

Part of #5007 (SilentPatch's fixes). SilentPatch's "Crash when entering advanced display options on a dual monitor
machine" (`GetNumVideoModes_Store` / `_Retrieve`). #5007's 12-04 inventory left it out as a D3D9/display option, from
before sa_modern shipped Windows exes of its own.

**Done.** `GetVideoModeStringArray_` (src/Game/win/osw.cpp) keeps the list's length, and `FreeVideoModeList` frees that
many entries.

**Learned.** The list of mode names (the start-up dialog's and Display Setup's) is made for the adapter that is current
then, and made again when the adapter has changed (`nVideoModeListSubSystem`). PC's `FreeVideoModeList` freed
`RwEngineGetNumVideoModes()` entries, which by then is the new adapter's count. The start-up dialog makes the list for
the saved adapter (`DialogInitDialog`); picking the other monitor there switches the subsystem, and the next request
(Display Setup's resolution row) frees the old list with the new count. When the new adapter has more modes, the loop
reads past the list's end and frees whatever pointers lie there. The Linux and macOS ports have their own copy in
osw_linux.cpp with one subsystem, so it stays as it is.

**Checked.** Wine under Xvfb shows one D3D9 adapter even with two Xinerama heads, so the switch can't be made there.
A scratch harness compiles both versions of the two functions over a stand-in for the subsystems (adapter 0 with 20
modes, adapter 1 with 40), under AddressSanitizer: PC's form stops with a heap-buffer-overflow read in
`FreeVideoModeList` (0 bytes after the 160-byte list); the fix's runs clean and lists adapter 1's 40 modes.
