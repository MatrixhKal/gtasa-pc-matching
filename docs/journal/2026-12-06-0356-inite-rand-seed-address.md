# 2026-12-06: the port's start state follows the building pool's address, not the environment (initE, #4427)

initD's heap differential (#4427) hit a trap it didn't trace: some runs of the i386 ASan port started with another
`rand()` state at the first logged frame, after loading fpsF's save through the scene hook. initD put this down to the
environment's size and padded every run's environment to 4,096 bytes. initE looked for what consumes `rand()`.

**Done.**
- **Env size and padding.** initD's kit and binaries, some 80 runs: environment sizes from 1 byte to 130 KB (with and
  without the inherited environment), pads of 1, 4, 8 and 16 bytes, CPU pinning, 12 identical runs at once, and other
  ASan and UBSan options. None changed the start state (`5fdc7a0d`). initD's other state (`e290ea0d`, 15 of 646 runs,
  all between 20:02 and 20:18) didn't come back.
- **Every `srand`, under gdb.** During the load, the only seeds are 8 from `CEntity::CreateEffects`: `day + this` for
  each entry-exit with `EEFLAG_RANDOMLY_CLOSED`. These are eight LA houses (`compfukhouse3`, `ganghous01/02/05_LAx`,
  buildings 9605-9991 of the pool), seeded at day 1. `CEntryExitManager::AddOne` then tosses a coin for each, and every
  `rand()` number after that continues from the last seed.
- **Moving the pool.** A preload that maps 1 MB before `main` moved the pool 13 MB lower. The seeds and the start state
  changed with it (`dc70ea0d`).
- **The seed from the index, under gdb.** gdb rewrote the seed to `day + pool index`. Then the shifted and unshifted
  runs matched in every logged line (positions, speeds, rand, audio, Im2D, Im3D, scripts) for 2,048 frames.
- **The plain builds.** The i386 and x86-64 builds seed from the address in the same way: an environment of 1 byte and
  of 60 KB gave the same seeds, the 1 MB shift changed them, and ASLR (gdb's `disable-randomization off`) changed them
  on every launch.

**Learned.**
- **It's PC's design, not a read of unset memory.** The address stands for "this house", so the toss is the same all
  day. Android's code also seeds from the address (`(day - 1) & this`). In practice the toss happens when the world is
  made, at day 1, so each launch's memory layout decides it. Nothing in it is undefined, so there's no `GTA_FIXES`
  change.
- **initD's two states come from the same cause.** The MSVC generator's low bits have short periods. Two seeds that
  differ by a multiple of 4,096 give states whose low 12 bits agree, from then on. `5fdc7a0d` and `e290ea0d` agree in
  their low 12 bits (1 chance in 4,096 for unrelated states). Working back over the 860 `rand()` calls between the last
  seed and the first frame (a6's count), they are the pool 2,825 pages (11 MB) apart. The same sum gives 3,337 pages for
  the 1 MB shift, as measured. So in initD's 15 runs, something allocated before `CPools::Initialise` was different. The
  environment's size didn't do it here.
- **For differential runs:** docs/linux-port.md's hook section now says what keeps the pool in one place (`setarch -R`,
  the same binary, preloads and sanitizer options), and how to read a start state that differs.
