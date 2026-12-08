# 2026-12-06: ADD_ATTRACTOR gives its effect back when the sequence isn't valid (GTA_FIXES, soakA, #4427)

A slow leak in PC's own code, found by a long soak run of the Linux port (#4427, soakA). The matching builds don't
define `GTA_FIXES`, so their bytes are unchanged.

**Found.** The headless port logged the fill of every fixed table once a game minute. In a run that walks through
every interior entrance in turn, `CScripted2dEffects`' 64 slots stayed near 0 for four game hours, then filled in the
next two and stayed full. A dump of the taken slots showed most of them empty (type 0 at 0,0,0), and a probe on
`ADD_ATTRACTOR`'s failure branch showed the casino's ambient script (`casamb`) asking with sequence -1.

**Cause.** `COMMAND_ADD_ATTRACTOR` takes a slot with `AddScripted2DEffect` before it checks the sequence it was given.
With no valid sequence it gives the script -1, so nothing ever returns the slot. Sequences run out when the ambient
half of `CTaskSequences`' slots is full (the strip clubs' `strip` script keeps one per visit, a main.scm fault, posted
on #5055). From then on every ambient `ADD_ATTRACTOR` keeps one slot, and once all 64 are kept every
`ADD_ATTRACTOR` fails, missions' too.

Android's command is the same.

**Fix.** Under `GTA_FIXES`, the failure branch gives the slot back, as `CLEAR_ATTRACTOR` does.

**Checked.** See the PR.
