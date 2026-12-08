# 2026-12-05: the Vortex's engine pitch doesn't take its steering from an unset local (GTA_FIXES, initB, #4427)

An uninitialised stack read in PC's own code, found by a stack-init differential of the Linux port (#4427, initB). The
matching builds don't define `GTA_FIXES`, so their bytes are unchanged.

**Found.** The i386 headless null-renderer port was built twice, with clang's `-ftrivial-auto-var-init=zero` and
`=pattern`, and the same deterministic runs were made on both (initA's scenarios, a fixed 30 fps, null audio). A hash of
every value the game hands the audio device (each `PlaySound`, and each channel's volume, position and frequency) was
logged on every frame. In the runs that drove a Vortex, the audio hashes parted when the Vortex was driven without a
pedal down and once it had been left with its engine running. Game state didn't part.

**Cause.** `CAEVehicleAudioEntity::ProcessDummyHovercraft` sets `Gas` and `Brake` only when the hovercraft is the
player's, and `FreqAdd` only when one of them is above 0. Android's function starts all three at 0. PC's reads the
unset ones from the slot where it stored `fAngle` (the steering, 0 to 1). So:
- in the player's hovercraft with neither pedal down, `FreqAdd` is `fAngle`, which raises the engine's pitch by up to
  the steering on top of its own steering term;
- in a hovercraft that isn't the player's, `Gas` and `Brake` are the low 16 bits of `fAngle`'s float. So `FreqAdd` jumps
  between -0.05 (bits positive) and `fAngle` (bit 15 set) as the steering changes.

**Fix.** Under `GTA_FIXES`, `Gas`, `Brake` and `FreqAdd` start at 0, as Android's.

**Checked.** See the PR. With the fix, the zero and pattern builds give the same audio on every frame. A scratch
probe that gives the three PC's values measures how far PC's target pitch is off.
