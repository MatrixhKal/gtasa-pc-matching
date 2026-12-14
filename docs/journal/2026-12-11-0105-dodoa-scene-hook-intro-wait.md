# 2026-12-11: the scene hook waits for the intro's cutscene at very high frame rates (dodoA, #4956)

fixH's side finding on #4956 (comment 7601575653) was that a Dodo coasting on the runway with nobody leaving it stopped
in 0.57 s at 700 fps but kept its speed at 25 and 300 fps, and that at 1000 fps and over CJ didn't stay in the plane.

**Done.**

- **Reproduced** with fixH's method: the scene hook, a scratch test block (CJ put in the scene's vehicle, 10 m/s
  forwards 1 s later, nothing pressed), exact 1000/R ms frames, the i386 headless port. The Dodo kept its speed
  (8.47-8.52 m/s after 3 s) at 25-320 fps and stopped in 0.57 s at every rate from 333 to 700 fps. At 1000 and 2000 fps
  CJ was out at once. The threshold didn't move with the starting speed (5, 10 or 20 m/s), so it was the rate itself.
  An Infernus, a PCJ-600, a Beagle and a Stuntplane stopped as well at 700 fps.
- **The cause was the hook, not the game.** Per-frame logs put the whole loss in the wheels: from 333 fps the plane
  had its brake at 1 and its handbrake on. `CPlane::ProcessControlInputs` does that, and caps the speed at 14 m/s,
  while the pad's `DisablePlayerControls` is set, and it was set to `DISABLE_CONTROLS_CUTSCENES`. The hook waits for
  the new game's intro cutscene to be skipped, or for 1000 quiet frames if none comes. The cutscene starts 3.1 s of
  game time in (`MAKE_PLAYER_SAFE_FOR_CUTSCENE`), and 1000 frames are shorter than that from about 325 fps. The scene
  was then applied first, and the cutscene started under it and held the player's controls. At 1000 fps and over it
  started during the test and took CJ out of the vehicle. The game's own handling is the same at every rate.
- **The fix (tools only).** With no cutscene seen yet, the hook waits 1000 quiet frames and 10 s of game time. Below
  100 fps 1000 frames are longer than 10 s, so nothing changes there, and after a cutscene it still waits 100 frames.
  docs/linux-port.md says so.
- **Checked.** With the new wait, the Dodo, Beagle, Stuntplane, Infernus and PCJ-600 coast alike at 25, 30, 60, 140,
  300, 500, 700, 1000 and 2000 fps. The Dodo's speed after 3 s is 8.47 m/s at 25 fps and 8.51-8.52 from 300 fps; the
  Stuntplane's is the most spread, at 7.17 and 6.98. The 25, 30 and 60 fps logs are byte-identical to the old hook's.
- **For earlier measurements:** a new-game scene through the hook at about 325 fps or more had the intro's cutscene
  holding the player's controls, so a vehicle test there measured the brake. fixH's J10 above 500 fps was one.
