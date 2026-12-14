# 2026-12-11: CJ no longer dies climbing out of a drop at high frame rates (climb1, #4956)

Part of #4427 and #4956. The user's report (2026-12-11, main c6b8daf81, x86-64 Linux port, Vulkan, uncapped): "there's
still ways to die while vaulting on grove street on high fps, from the house on the left to sweet's house at the top".
Earlier fixes for climbing and falls: #5177 (the climb's hold snap), #5445 (the vault test at an angle), #5189, #5229 and
#5240 (a long fall's landing).

**Done.** A measuring tree of main with the scene hook and a scratch test block (not committed), on the headless x86-64
null-renderer port, from a copy of the user's save moved to Grove Street, CJ proof against everything but falls (gang
members shoot at him there), his health set to 1000 so a try never ends in a death and the damage can be summed. Each
rate is a fixed game time a frame; "jitter" is a fixed sequence of frames of 0.5-6 ms (or 0.3-3 ms), as an uncapped frame
rate's uneven frames. The block logs every climb frame, every landing hurt and fall-anim hit, and every health loss.

- A scan of every climbable edge from the ground and from the roofs round Grove Street (2440-2545, -1720 to -1630, 1 m
  apart, 8 headings, three surface levels): 3,166 edges, 1,167 distinct. Each climbed with a run-up, jump tapped and
  held, pressed 0.8 and 1.5 m from it (4,668 tries) at 30, 60, 144, 300 and 1000 fps: drops under 12 m cost the same
  at every rate, and no try hurt CJ in a climb. Only 14-16 m drops off the freeway's ramp west of Grove differ: the
  fall brushes the ramp's side at 30 fps and not at 144 (different paths, not a per-frame amount).
- The Grove houses' edges only (2446 and east, up to 3.6 m), head-on and at ±40 degrees (4,290 tries): one death,
  with the jitter, on Sweet's roof: CJ took 5 health 77 frames in a row while climbing.
- That spot's family (Sweet's roof, 2539, -1671: run headings 85-115 degrees, the jump pressed 0.3-1.6 m from the edge,
  tapped and held: 112 tries a rate). Per rate: tries that cost health / the most one try cost / tries costing 100 or
  more (a death) / mean cost:

| rate | PC | fix |
| --- | --- | --- |
| 25 fps | 14 / 5 / 0 / 0.6 | 14 / 5 / 0 / 0.6 |
| 30 fps | 18 / 5 / 0 / 0.8 | 18 / 5 / 0 / 0.8 |
| 60 fps | 20 / 5 / 0 / 0.9 | 20 / 5 / 0 / 0.9 |
| 144 fps | 28 / 59 / 0 / 2.2 | 26 / 5 / 0 / 1.2 |
| 300 fps | 40 / 302 / 6 / 12.5 | 32 / 5 / 0 / 1.4 |
| 1000 fps | 60 / 1000+ / 10 / 41.5 | 50 / 5 / 0 / 2.2 |
| jitter 0.5-6 ms | 55 / 1000+ / 13 / 57.4 | 49 / 5 / 0 / 2.2 |
| jitter 0.3-3 ms | 53 / 1000+ / 8 / 51.8 | 42 / 5 / 0 / 1.9 |

(1000+: all of the test's 1000 health.) The fall-anim hits inside a climb: none at 25, 30 and 60 fps, 24 at 144, 250 at
300, 708 at 1000, 766-1,076 with the jitter; none at any rate with the fix. The 5s left are single landings off the roof
after the climb, the fall anim's own 15 (5 for CJ); at high rates more of the tries end up dropping off the roof.

**Learned.** The cause is in `CPed::ProcessEntityCollision`: a landing with the fall anim (`ANIM_STD_FALL`) on costs 15
(5 health for CJ) when the ped wasn't standing and comes down faster than `0.016 * time step`. It happens once because
the ped is standing from then on. `CTaskSimpleClimb::ProcessPed` clears the ped's standing every frame, so when CJ
grabs an edge out of a drop (the in-air grab, `CTaskSimpleInAir`'s `TestForClimb`: stepping off a roof onto a wall or
a lower roof) with the fall anim on, every frame of the climb where his leg line meets the ground while the fall anim
blends out (-3.84 a second, about a quarter of a second) was another landing. The downward speeds there are tiny
(0.004-0.05 a time step: the climb's hold and gravity), and the threshold is two frames of gravity, 0.032 at 25 fps
but 0.0008 at 1000 fps. At 25-60 fps it never happened in these runs; at 144 fps it cost up to 59 health, from 300 fps
up to all of it.

**Decided.** The fall-anim hit doesn't count while a climb holds the ped (`GetTaskClimb()`): a climb isn't a landing.
25, 30 and 60 fps come out identical, try for try. The landing after the climb (the vault's drop, the fall off the roof)
still counts.

**Next.** The regression sweep over the Grove houses' 4,290 tries (30 fps, 300 fps and the jitter) with the fix, in the
PR.
