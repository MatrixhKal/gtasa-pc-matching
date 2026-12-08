# 2026-12-07: a dark screen frees the static shadows nobody stored (GTA_FIXES, capA, #4427)

Part of #4427. soakF's 95-game-minute soaks of the Linux port saw five tables reach their caps at 30 fps as well as at
high rates: `CShadows`' poly bunches (360), the permanent shadows (48), the entry/exit pool (400), the inform-friends
queue (8) and the coronas (64). It didn't say whether they fill with live entries (PC's design, harmless) or with stale
ones (a leak). capA looked at each table.

**Done.** A scratch tree of origin/main a37bb5ffa with soakF's measuring kit and a logger of its own (not committed).
The logger records each entry's kind, owner (the pool and model an ID or entity pointer belongs to, and whether that
slot is free now) and age. It also counts each add a full table refused, by kind, and writes a snapshot of the table
when it is full and when it refuses one. Seven scenarios ran for 95 game minutes each at 30 fps (headless x86-64
null-renderer port, fpsF's save): roam, gang wars, 20 missions, the clock and weather run fast, save/load, deaths and
arrests, and every main-map entry exit in turn. The results for all five tables are in the #4427 comment. Four tables
only ever held live entries, so they work as designed. The fifth, the poly bunches, held stale shadows after a dark
screen.

**Learned (the poly bunches).** A static shadow (a street light's pool of light, a car's, a permanent shadow's) is
stored again each frame by its owner. `CShadows::UpdateStaticShadows` frees any that weren't, and only `RenderScene`
calls it. `Idle` skips `RenderScene` (and `CRenderer::PreRender`) while the screen is `DARK_SCREEN`. So through an entry
exit's transition, a death or a mission's fade, the last area's light pools kept their bunches. In the interior soak
they were 1,000 to 2,700 m from the camera, and some owners had streamed out. On the first drawn frame `PreRender`
stores the new area's pools first, and `RenderScene` frees the old ones only after that. The new pools were refused,
which is harmless because they're tried again the next frame. Or they were cut short when the bunches ran out midway,
and `StoreStaticShadow` keeps a cut-short shadow as long as it's stored at the same place, so it stays cut short.

| interiors, 95 game min | PC | fixed |
| --- | --- | --- |
| refusals in the 2 frames after a dark screen | 172 | 83 |
| of them with stale shadows holding bunches | 73 (12,035 bunches, 165 a refusal) | 0 |
| shadows cut short in those frames | 39 | 13 |
| cut-short shadows kept for the whole 6 s stay | 39 | 19 |

The interiors' own lights still exceed the 360 bunches: one pool takes up to 143. That causes the remaining refusals
and cuts, and those cut-short pools come and go within a second as the light pools churn. In the 20 missions: 2
refusals with 337 stale bunches and 3 cut-short pools after fades with PC's code, none fixed. Roam, time, deaths,
save/load and gangs have no dark screen with lights in range, and their counters were identical with and without the fix.

**The change.** Under `GTA_FIXES`, `Idle`'s branch for an undrawn frame calls `CShadows::UpdateStaticShadows` when the
screen is `DARK_SCREEN`. The shadows nobody stored are freed as a drawn frame frees them. The permanent shadows, which
`CGame::Process` stores every frame, stay. A menu frame is left alone. The matching build is unchanged.

**Decided.** The other four tables are PC's design with live entries, so nothing changes there. The caps' sizes are the
maintainer's call, with the numbers on #4427. The entry/exit pool's 400 → 455 proposal is already there.

**Next.** None from this. A camera cut without a dark screen, such as a cutscene's, would leave the same one-frame
overlap, but none of the soaks measured one.
