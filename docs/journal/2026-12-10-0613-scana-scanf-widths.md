# 2026-12-10: the data loaders' %s conversions get their buffers' widths (scanA, #4427)

**Done.**
- 203 `%s` conversions in the game's sscanf calls had no width, each into a fixed buffer. They're in 12 files:
  FileLoader, FileLoader_overlay, Init_overlay, fxLoad, SurfaceTable, Stats, CutsceneMgr_overlay, InteriorInit_overlay,
  ProcObjects, PedType, font and gridref. Each now has the width of its buffer less one, so a long token in a modded
  data file can't run past the buffer.
- `LoadPathHeader`'s `%s` gets `(char *)PathName` and `%83s`. The buffer is the DWARF's array of 21 pointers, 84 bytes
  on i386 and more on 64-bit.
- `CPedAttractor` copied the effect's script name with `sprintf(dst, name)`, the name as the format. It uses `strcpy`
  now.
- PlayerSkin's `sprintf` lost an argument its format never used.
- The port's CMake asks for `-Wformat`, as a warning.

**Learned.**
- A width changes the parse only for a token at least as long as the buffer, and on PC such a token wrote past the
  buffer. So no defined PC behaviour changes.
- The buffer sizes came from clang itself. With every `%s` turned into `%4000s` in a scratch copy, `-Wfortify-source`
  names each destination's size (`'sscanf' may overflow; destination buffer in argument N has size S`).
- PC's data never fills a buffer. Four tokens are exactly one shorter than theirs and still fit:
  - a garage's name (`vgshngr`, 8 bytes);
  - vehicles.ide's `trailer` (8 bytes);
  - stats' `lessthan` (9 bytes) and a 7-character text key (8 bytes).
- Left alone: `skeleton.cpp`'s preset-view reader. Its `"%[^\0]"` ends the format at the NUL, so it reads no
  description. It's RenderWare's skeleton, and the game never reads that file.
- Also left alone: a text 2dfx ped queue's `scriptName` is read into 128 bytes but `strcpy`'d into the effect's 8.
  PC's data has no such line.

**Checked.**
- Scratch builds of the i386 headless port, before and after, each run into a new game on PC 1.0's data (the user's
  install, whose text files match sa_data_files' `pc-1.0`), with a log of every sscanf's outputs.
- The 77,736 calls of the load give the same values. 178 of the conversions ran; the other 25 have no line in PC's data
  (object variants, text 2dfx particles, ped queues and road signs, path headers, old fx versions).
- A 12,000-frame run into the intro cutscene parses its subtitle keys (`PRO@01`... `MOBRING`, at most 7 characters, into
  8 bytes) the same.
- With clang's default warnings, the only format warnings left in `src/` are the two writes #5591 fixes.
