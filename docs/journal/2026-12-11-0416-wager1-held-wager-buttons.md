# 2026-12-11: holding the raise/lower button on the wager screens ran up the bet faster at high frame rates (wager1, #5649)

**Done.** The user, 2026-12-11: "we also need to check why increasing wager on some minigames is fps-sensitive". Every
stake input in `scm/sources` was read, the casino ones measured on the port and the 1.0 exe, and the scripts fixed in
two sa_scm_sources pull requests; this PR moves the pin.

- **Which screens.** Five change a held bet by one step every pass of their `WAIT 0` loop, so one step a frame:
  blackjack (`blackj.sc`), the wheel of fortune (`wheelo.sc`), pool's wager (`pool.sc`), the lowrider challenge's
  (`lowr.sc`) and "Cesar Vialpando"'s (`sweet6.sc`). Most paths step at the press and then every pass once the button
  has been held 500 ms of TIMERA. Blackjack's lower and the wheel's raise step every pass from the press, because their
  flag is cleared every pass (blackjack's "reset cross button flag" clears `circle_is_pressed`, the wheel's CROSS test
  `cross_is_pressed`). Roulette is on the game clock (500 ms, then 80 ms), but set from the frame that placed the chip,
  so a chip comes on the first frame past it: 120 ms at 25 fps, 100 at 30, 81 uncapped. Video poker's "bet one", the
  horse betting's stake buttons (otb1 measured its race) and the slot machines (a fixed $ per pull) act once per press.
  The game code has no repeat of its own: `IS_BUTTON_PRESSED` is the held state.
- **Kit.** The x86-64 port (Vulkan on RADV, private Xvfb, `bwrap` without input devices, scratch HOME/XDG/user folders,
  a short `XDG_RUNTIME_DIR`). A scratch branch of `scm/sources` (never pushed, `tools/build-scm.py --rev`) put CJ at a
  Four Dragons table (interior 10; the tables' places from `int_veg_stream0.ipl` in `gta_int.img`) in place of the
  intro, with $5,000,000, the tables fixed at $1,000 (blackjack, wheel) or $20 chips (roulette) and every table given
  its script (1.0 gives each one a 50-60% chance, which looked like a frame-rate effect at first). A monitor script
  printed the stake on every change and its value 3000 ms of game time after the increase key (Shift, the pad's
  square) went down, and showed it on screen. A scratch game patch printed `SAVE_*_TO_DEBUG_FILE` and switched the
  frame limit from 30 to the run's once the table's help showed. The 1.0 exe ran the same main.scm under wine at its
  25 fps, the driver waiting for a magenta square the test script drew.

| bet 3 s after the key went down | 1.0 exe, 25 fps | 25 fps | 30 fps | 60 fps | 140 fps | uncapped |
| --- | --- | --- | --- | --- | --- | --- |
| blackjack, before | $72-73 | $73 | $85 | $700 | $1,000 (max) | $1,000 (max, in 0.77 s) |
| blackjack, after | | $73 | $73 | $73 | $73 | $73 |
| wheel of fortune, before | $76-77 | $77 | $92 | $920 | $1,000 (max) | $1,000 (max, in 0.26 s) |
| wheel of fortune, after | | $77 | $77 | $77 | $77 | $77 |
| roulette, before | $440 | $440 | $520 | | | $640 |
| roulette, after | | $440 | $440 | | | $440 |

- **Fixed in scripts:** Almamu/sa_scm_sources#20 (the five screens): a step waits for 40 ms of TIMERA, one 1.0 frame.
  A 500 ms path's flag gets a third state (held, waiting); a step takes 40 off TIMERA and keeps up to 40 ms of the
  rest; the from-the-press paths step once TIMERA passes 39, and TIMERA rests at 40 with neither button held so a press
  steps at once. No local is added (blackjack's script has all 32 a streamed script may have).
  Almamu/sa_scm_sources#21 (roulette): the next chip is due 120 ms after the one before was due (`+= 120`), with a late
  one on the next frame. At 25 fps both give the same frames as before (checked within 1 ms on the port). The lower
  buttons: blackjack about 25 steps a second at 30 fps and uncapped (before 30 a second, and to the minimum at once
  uncapped); the wheel's the same $84/$59 after 1 s/2 s at both.
- **Not played:** pool, the lowrider challenge and SWEET6 have blackjack's raise path's code and the same change, compiled
  and read. main.scm's main part keeps its bytes (194,146); neither missions nor streamed scripts are saved.

**Learned.**
- A casino table without a croupier or help isn't the frame rate: `ALLOCATE_STREAMED_SCRIPT_TO_OBJECT`'s percentage
  (50 for blackjack and the wheel, 60 for roulette) is rolled for each table as it's made.
- The Four Dragons' IPL rotations are stored conjugated: a table at quaternion (0, 0, 0.707, 0.707) faces -90 degrees.
- The test pad's `down` through `xdotool` lands up to 1.2 s after it's sent (the window focus first), so hold times come
  from the game's own log, not the driver's.

**Decided.** The two cleared flags (blackjack's lower and the wheel's raise start repeating at the press) are 1.0's
behaviour and stay; only the rate is fixed. The lowrider challenge's "bet placed" wait reads TIMERA without setting it,
so after a long hold it can wait up to 1.5 s longer than in 1.0 (as 1.0 does after a short press): left.

**Next.** Roulette's selection cursor has the same frame-quantized repeat (`dpad*_timer = game_timer + 80`), a little
faster at high frame rates; it moves the cursor, not a bet, and is left for #4956.
