# 2026-12-10: particle steps spread across frames again after #5593 (tidyA, #4956)

**Done.** #5593 (detA) took `FxParticlesThisFrame`'s step offset from a number of the owner's own instead of its
address. For entities that's `RandomSeed` (a `rand()`, already spread), but explosions pass their slot in `gaExplosion`
and trail particles theirs in the fx manager's array: 0, 1, 2... As offsets of 0, 1, 2... ms of the 40 ms step, the
owners' steps came on the same frames. rev4's review measured it (#4427 comment 7578351895): at 144 and 240 fps the
busiest frame had 2 to 4 times the particles of the old address keys. The count a second was unchanged.

The offset is now the key's Fibonacci hash: `(UInt32)(((UInt64)(ownerKey * 2654435769u) * FX_FRAME_MS) >> 32)`, the key
times 2^32 / the golden ratio, and the product's top bits scaled to 40. Keys 0 to 7 land 0, 24, 9, 34, 18, 3, 28 and
13 ms into the step, and any 40 consecutive keys take 33 or 34 of the 40 offsets. It's still a function of the key
alone: deterministic, no address, the same on every build and platform.

**Checked.**
- **Scratch model** (rev4's `fxspread.c`, extended: fx.cpp's count verbatim apart from the offset; owners emitting
  once a 25 fps frame; 200,000 frames of the game's whole-millisecond clock; detA's x86-64 sizes, `CExplosion` 136 and
  `FxEmitterPrt_c` 72 bytes). Most particles on any one frame:

  | owners | rate | explosion addresses (before #5593) | trail-particle addresses | slots (#5593) | slots, hashed (this) |
  |---|---|---|---|---|---|
  | 4 | 144 fps | 1 | 2 | 4 | 2 |
  | 4 | 240 fps | 1 | 2 | 4 | 1 |
  | 8 | 60 fps | 4 | 4 | 8 | 4 |
  | 8 | 144 fps | 2 | 2 | 7 | 2 |
  | 8 | 240 fps | 2 | 2 | 5 | 2 |
  | 16 | 144 fps | 4 | 4 | 7 | 4 |
  | 16 | 240 fps | 3 | 3 | 5 | 3 |

  Every owner's count is 25.000 a second at 25, 30, 60, 144 and 240 fps with every key.
- **The reference rate:** a 40 ms frame (25 fps, PC's own limiter, the #4956 fixes' reference, Timer.h) gets exactly
  `countPerFrame` for every offset and start time (counts 1 to 8, all 40 offsets, 4,000 starts: no exceptions). So at
  25 fps the key can't change what PC did; at 30 fps (33-34 ms frames) only which frames get a particle changes, and the
  busiest frame is the address keys' again (8 owners: 7, as the explosions' addresses gave, against #5593's 8).
- **Layouts still don't matter** (detA's proof again, its kit): the x86-64 headless null port with detA's measuring
  tree and `$GTASA_SCENE_REPEATABLE` (#5595), and the same build with 65,552 bytes of `.text` padding (`g_fxMan` and
  `gaExplosion` 64 KB later). fpsF's save, the 12 missions (HEIST2, SMOKE3, SWEET3, SWEET4 and WUZI5 among them), exact
  30 fps, 75 s each: every frame's world hash is the same in both builds in all 12. DES3's log differs in one mission
  variable, the run-to-run `GET_RANDOM_CAR_OF_TYPE_IN_AREA_NO_SAVE` pick detA found.
- The Linux port (i386, nix shell) and CI's `gates` build.
