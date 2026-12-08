# 2026-12-05: (numD) specialfx's numbers named, second pass (#4452)

num4's #5008 named the streak's quad, the mirror's render targets, the checkpoint types and the map-read sentinel, and
commented the geometry blocks. This pass names the three other pieces of immediate-mode geometry whose counts appear as
array sizes, loop bounds and buffer steps, and adds the int note under num1's float note.

## Done

- specialfx.cpp, invented (Android has the literals): `MIRROR_NUM_VERTICES`/`MIRROR_NUM_INDICES` (MirrorVertex,
  MirrorIndex, the full-screen draw and the screens' and mirror's quads, whose index copy runs over
  `MIRROR_NUM_INDICES / 2` pairs), `TRACE_NUM_VERTICES`/`TRACE_NUM_INDICES` (a bullet trace's crossed quads), and
  `TRAFFICLIGHT_NUM_VERTICES`/`_NUM_INDICES` and `TRAFFICLIGHT_SMALL_NUM_VERTICES`/`_NUM_TRIANGLES` (the big lights'
  hexagon in TrafficLightsSide/Up/Indices and the small lights' fan; its index step is `_NUM_TRIANGLES * 3`).
- An int note under num1's float note, as num6's #5104 wrote them: colours, the overlays, the trace lives, the temp
  buffers' headroom, the markers' pulse, rotate rate and on-screen test, the through-torus's rings, the alpha nudge and
  the screens' camera cycle.

## Decided

- Left as num4 left them: the colours (RGBA literals), the overlays' and camera cycle's comments, the shiny texts' quad
  and the mirror's world corners. One-off tuning (AddTrace's 300 ms, the 2000 ms on-screen test) stays in the note.
- `#define`s only, no new includes. Same bytes.

`tools/bare-literals.py --per-file`: specialfx.cpp 400 → 379 counted literals.
