# 2026-12-06: real play on clang 23 builds of the port: identical to clang 21 but for three reads (GTA_FIXES, ubE)

Users build the port with their distro's newest clang. clang 22 and 23 at -O3 use undefined behaviour that our CI's
clang 21 leaves alone (#5338's menu crash, #5349; ubD's slot searches, #5353-#5356). ubD's runs never got CJ out of the
house, so nothing had driven, walked or fought on such a build. ubE played the game on one.

**Done.**
- One scratch tree: origin/main with ubD's open #5353, #5354 and #5356, #5331, #5333, #5342 (the hook), #5347, and
  initC's deterministic kit (every frame 1000/30 ms, the streaming reads done at once, a hash of every ped's, vehicle's
  and object's position and speed, and of rand's state, each frame). Built x86-64, headless, null renderer, Release
  (-O3) with `-fstack-protector-strong` and the nix wrapper's hardening off, three ways: clang 21.1.8 (the nix shell's),
  clang 23.1.6, and clang 23.1.6 with `-fsanitize=address,undefined`; clang 22.1.8 too, for 12 of the scenarios.
- 24 scenarios from fpsF's "Los Sepulcros" save, the same on every build, five real minutes each (50 minutes to 7 hours
  of game time: the headless build runs 300 to 2,500 frames a second; the ASan build a third of that): on foot (walking,
  sprinting, punching, wanted 2 and 3, in Pershing Square and by Unity Station; the pad mashed), driving 32 vehicle models
  (cars, bikes, the bus, an ambulance, a fire truck, the Rhino, a police car, the SWAT truck, a Sandking) through Los Santos'
  and San Fierro's traffic at wanted 2, 3 and 4, a gym (GYMLS, the bench, the bike's level menu, a fight in the gym),
  Reece's barber (12 cuts tried, 6 bought, through CShopping as barber.scm does) and the barber and Binco's interiors with the pad mashed, TransFender (20 rounds of
  the colour menus), seven missions through the hook (SWEET1, GUNS1, RYDER2, SMOKE2, CRASH1, CESAR1, SWEET4) with
  fpsMis's blip autopilot, and a save made in CJ's house then loaded and driven.

**Learned.**
- **No crash, and the same game.** Every clang 23 and clang 22 run ran its five minutes. Frame for frame, the clang 21
  and clang 23 runs had the same positions, speeds and rand state for 100,000 to 745,000 frames per scenario, in all
  but one; clang 22's matched clang 21's in all. The one, a Sandking in San Fierro's bay, parted in the last bit of one
  speed: #4956's water-drag fix in `CAutomobile::ProcessBuoyancy` calls `Pow(x, 2.0f)`, which clang 21 and 22 make
  `x * x` and clang 23 leaves a call to `powf`. That's no undefined behaviour, only a different rounding.
- **Three reads outside an array**, none on sanA's, ubB's, ubC's or ubD's lists:
  - `CRadar::ClipRadarPoly` takes `radarCorners[-1]`, the stack below a local array, when its backward search finds no
    edge leaving the radar (ASan: stack-buffer-underflow, once in five minutes of driving). The vertex is whatever the
    build left there, and clang 21's and clang 23's frames differ. Fixed: the corners start at the first.
  - `CMenuSystem`'s item searches read `ItemActive` and `Item[0]` at an index before testing it: -1 when scrolling up
    from the first item (seen at the gym's level menu), 12 past a full menu's last. clang 21 and 23 compile them as
    written; gcc bounds loops by member arrays (ubD, #5355), so they are fixed with #5355's shape: the bound first.
  - `CTaskSimpleCarSlowDragPedOut::ProcessPed`'s `pPassengers[-1]` for the driver's door is ubB's
    `GoToCarDoorAndStandStill` case again: `pDriver`, read the same by both compilers. Left.
- With the three fixes, the clang 21, 22 and 23 runs (foot, drive4) matched in everything hashed, Im3D and Im2D too,
  and the ASan and UBSan runs that had hit the radar and the menu (the same frames, deterministic) no longer did.
- **The port's null renderer** wrote 4 bytes for every render state. The texture raster is a pointer, so on x86-64
  `RwRenderStateGet`'s raster had the caller's stack in its top half, and fxEmitter's `RenderBegin` set the raster or
  not by the build's stack layout: the one difference between the clang 21 and clang 23 runs' Im3D output. Fixed in
  the port.
- **Bisecting a divergence between two compilers**: link one build's objects with some of the other's (the
  Itanium ABI is the same), run the same deterministic scenario, and halve the set. Two halvings found Automobile.cpp
  and fxEmitter.cpp.
- `CEntity`'s entry-exit seed is `day + this`, so any change of the heap's layout changes rand's whole sequence after a
  closed shop's test: a differential between builds needs it made stable first (scratch only).
- Noise, not causes: 904 x86-64-only "misaligned address" reports (8-byte pointers in data laid out for 4; x86 doesn't
  fault and nothing needs 16); `1 << 31` in RenderWare's bameshop.c (a plain `shl`); enum and float-to-integer values
  out of range (sanA's families). A save made with CJ in a car, outside a safehouse, crashes every build when loaded
  (`GET_CHAR_AREA_VISIBLE` on a NULL player before he's made): not a path the game offers.

**Decided.** Three PRs: the radar's corners (GTA_FIXES), the menus' searches (GTA_FIXES), and the null renderer
(port). `Pow(x, 2.0f)` stays: the rounding is valid either way.

**Next.** gcc can't build the port yet (ubD); once it can, the same scenarios on gcc 16 would test the member-array
family for real.
