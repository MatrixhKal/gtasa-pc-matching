# 2026-12-06: the stealth knife's sound timers keep PC's bits past 2^31 ms of game time (GTA_PORT, bitA, #4427)

A port-only conversion, from clkA's note on #4427 and checked by bitA: `CAEWeaponAudioEntity::UpdateParameters`'s
stealth-knife cases compare `(Int32)pSound->GetClientVariable() + 820` (and `+ 2200`) with `CurrentTimeMs`. The
client variable is `CTimer::GetTimeInMilliseconds()` stored as a float when the stab starts, so once the game's timer
passes 2^31 ms (about 24.9 days of game time, which a save carries on) the float is at least 2^31.

**PC.** cl converts through `__ftol2` and keeps the low 32 bits of a 64-bit integer: the time wraps negative, in step
with `CurrentTimeMs` (an `Int32` of the same timer), so the pitch changes after 820 ms and 2200 ms as before.

**Ports.** clang's `(Int32)` is one `cvttss2si`, on i386 (SSE2) and x86-64 alike, and gives 0x80000000 for anything
past 2^31: the test is true at once and the pitch changes as soon as the sound starts. So this isn't an x86-64
difference but a port one; arm64 would saturate instead.

**Fix.** Under `GTA_PORT` both tests convert through `ClFtol` (dma.h, #5385), which gives PC's bits. The matching
builds are unchanged.
