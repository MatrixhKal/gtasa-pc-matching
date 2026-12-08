# 2026-12-06: the entry-exit stack takes no fifth entry (GTA_FIXES, fixH, #4427)

A write past an array in PC's own code that soakE left (#4427, comment 7457638898). The matching builds don't define
`GTA_FIXES`, so their bytes are unchanged.

**PC.** `CEntryExitManager::AddEntryExitToStack` (0x43e410) pops the stack when the player goes back out through the
door he came in by, empties it when he comes out on the main map, and otherwise pushes the door with no test:
`mov [0x96a720 + eax*4], edx`. The stack has `ENTRYEXIT_STACK_SIZE` (4) places. A fifth entry writes
`ms_bBurglaryHousesEnabled` (0x96a730), a sixth `ms_oldAreaCode`, then `ms_visibleEntityList`. Android's is the same.

**How deep play gets.** The pool's 376 entry exits were dumped from the game and its doors walked:
- Through doors alone the stack never gets past 2. The only doors from one interior to another are Caligula's two
  `MAFCAS2` markers (the casino floor and the upper floor, both area 1) and the `CHANGER` wardrobes, from each
  safehouse to the changing room (area 14) and back. Every other door inside an interior leads out to the main map.
  Caligula's basement and the planning department aren't doors in the pool at all. The burglary houses aren't in
  it unless enabled, and each has only its own door out.
- soakA's interiors walk (in through every door of the main map, out through the nearest marker): 2,251 trips, stack
  at most 1.
- The stack is only cleared by a door out to the main map, `SET_CHAR_AREA_VISIBLE` with the player and area 0, a
  restart after death or arrest, or `GotoEntryExit`. Anything else that takes the player out of an interior leaves its
  door on the stack. soakE's director did that by setting the area itself. Each such trip adds one, and the fifth
  overflows. No such path was looked for in main.scm.

**Reproduced** (the x86-64 headless port, clang-23, `setarch -R`, fpsF's save, a scratch director that puts the player
on markers, so the game's own transitions take him through, and teleports him out by setting the area). Four
interiors were entered and left by teleport, then Caligula's, its upper floor, back down and out through the door.
-O3: SIGSEGV at the fifth push, since in the port the write lands on `ms_entryExitStackPosn`. ASan:
global-buffer-overflow in `AddEntryExitToStack` and in `GetPositionRelativeToOutsideWorld`. The stack reached 7, and
after the door out it still held 5.

**Fix.** Under `GTA_FIXES`, a fifth entry isn't pushed, and the oldest 4 stay. Dropping the oldest instead was
measured and rejected. It keeps the newest door on top, so the door out to the main map finds its own entry, pops it,
and leaves the older ones behind on the main map. With the push refused, that door doesn't find its entry on top, so it
empties the stack, as it does from any depth. The same walk then held 4 and emptied at the door out, the map position
was the player's own again, and ASan reported nothing. The doors-only walk is the same as without the fix.
