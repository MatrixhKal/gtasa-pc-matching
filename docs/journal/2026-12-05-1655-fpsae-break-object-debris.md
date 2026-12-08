# 2026-12-05: a broken object's debris lasts as long at every frame rate (GTA_FIXES, fpsAE, #4956)

Part of #4956, from fpsAD's third static audit (D8 in its list on #4956). The reference for these fixes is 25 fps.

**How it was measured.** A measuring tree of main with the scene hook and a scratch test block (not committed):
headless i386 with the null renderer and null audio, address randomisation off, every frame exactly 1000/R ms of game
time ("uncapped" is the real clock, about 2,000 fps here). A runtime switch put the fix on and off in one binary. The
test makes a parktable1 (model 1281: 20 pieces as groups, 152 smashed) 3 m from CJ and runs the real BREAK_OBJECT
handler on it (`handle 0` for groups, `handle 1` smashed) through a `CRunningScript` whose PC points at the command. It
logs when the pieces stop tumbling (`m_age` 5), when the last comes to rest, and when the break object ends
(every timer out).

| groups (BREAK_OBJECT h 0) | 25 fps | 30 | 60 | 140 | 300 | uncapped |
| --- | --- | --- | --- | --- | --- | --- |
| tumble ends: PC | 0.20 s | 0.17 | 0.083 | 0.036 | 0.017 | 0.002 |
| fix | 0.20 | 0.20 | 0.20 | 0.20 | 0.17 | 0.18 |
| debris gone: PC | 11.5 s | 9.5 | 4.7 | 2.1 | 0.94 | 0.13 |
| fix | 11.5 | 11.4 | 11.4 | 11.5 | 11.3 | 11.4 |
| all pieces landed: PC | 1.6 s | 1.9 | 1.6 | never | never | never |
| fix | 1.6 | 1.9 | 1.8 | 2.2 | 1.9 | 2.2 |

| smashed (BREAK_OBJECT h 1) | 25 fps | 30 | 60 | 140 | 300 | uncapped |
| --- | --- | --- | --- | --- | --- | --- |
| debris gone: PC | 4.2 s | 4.2 | 2.9 | 2.65 | 2.4 | 0.13 |
| fix | 4.2 | 4.6 | 4.6 | 4.7 | 4.8 | 4.6 |

PC's smashed pieces mostly land before their timers run out (a landed piece's timer is reset to 32-64 frames), so they
lose less; uncapped they vanish before landing. Above 60 fps PC's grouped pieces were gone before the last had landed.
The fix's small differences are the landing's randomness.

**Cause.** `BreakObject_c::Update` counts the object's `m_age` up and every piece's `m_timer` (256-288 at the break,
32-64 when a smashed piece lands) down once a frame; the pieces tumble while `m_age` is under 5, and the object ends when
every timer is out. Their fall and spin are on the time step.

**Fix.** Under `GTA_FIXES` the age and the timers count once every 40 ms of the game clock (`BREAK_OBJECT_FRAME_MS`,
BreakObject.h), PC's 25 fps frame. The fade (alpha from the timer) steps with them. At 25 fps nothing changes.
