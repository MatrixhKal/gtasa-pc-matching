# 2026-12-06: a script command past the handlers' table ends its script (GTA_FIXES, saveB, #4427)

A memory-safety fix of PC's own code that saveA's save fuzzing left (#4427, comment 7460083236). The matching builds
don't define `GTA_FIXES`, so their bytes are unchanged.

**PC.** `CRunningScript::ProcessOneCommand` (0x469eb0) reads the command word, masks off its NOT bit and calls
`processCommandFuncs[command / 100]` with no test. The table (0x8a6168) has 27 handlers, 0 to 2699, and PC's last
command is `COMMAND_DO_DEBUG_STUFF` (2638). A command from 2700 to 32767 reads one of the 301 words after it as a member
function pointer: the first is `DbgLineColour` (0xffff), then `CShopping::ms_sectionNames`' string pointers in `.rdata`.
PC calls it, which crashes (or runs the string's bytes). Android sends 2700 and up to its last handler, which has its
own 2700-2704. Every handler, PC's and Android's, falls out of its switch with -1 for a command it doesn't have, and the
script carries on next frame two bytes on, so only the table's end is unchecked.

**Reproduced** with saveA's kit (the x86-64 headless null-renderer port, clang-23 -O3, ASan+UBSan, `setarch -R`,
saveA's `GTASAsf3.b`; each mutation's checksum fixed, the save loaded with `GTASA_LOAD_SLOT` and played for 150 frames).
saveA's SCRIPTS plan (411 field, 1,632 record and 1,000 random-byte mutations) gave 23 runs that crashed at the dispatcher
(UBSan "index 30 to 248 out of bounds for type 'ScriptFunction[27]'", then SIGSEGV): saved PCs and cutscene-skip PCs
(`EndOfScriptedCutscenePC`) inside the script space but not at a command, and random bytes in the scripts' records.

**Fix.** Under `GTA_FIXES`, a command past the table ends its script as `TERMINATE_THIS_SCRIPT` does (that command's
own code is called), with a line on stderr naming the script, the command and its offset (the first ten times). A
command inside the table that a handler doesn't have is left as PC has it.

**Checked.** All 23 now load and play the 150 frames, each with one stderr line (`main`, `la1fin`, `kicks`, `colls`,
`cranes`, `hotr`, `tri`, `valet_l`). The SCRIPTS block's crashes went from 45 to 22 of 3,043 runs (random bytes 15 to 8,
records 12 to 6, fields 18 to 8). What's left is garbage run as commands that exist: a PC inside a command's arguments
reads a handle or an index from the wrong bytes, and the handlers use what `GetAt` gives (NULL) or index their arrays
with it, as they do for any script. The 19 real saves of fpsF's kit load as before: the re-save on the first frame is
the same byte for byte but for its time stamp and checksum, and initA's fixed-frame log is the same for 300 frames.

**Not fixed: the player's handle moved** (saveA's other gap). See the results comment on #4427: no load-time test can
tell a moved handle from a real one.
