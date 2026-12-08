# 2026-12-07: a heat haze no longer stops for good at exactly its LOD distance (castA, #4427)

Part of #4427 (castA: float-to-integer conversions out of range or NaN, and where arm64 differs from PC). This is the
one NaN the sweep found that is a bug of its own; the sweep's results are on #4427.

**Done.** The i386 and x86-64 headless (null renderer) Linux ports, built with clang 21 and
`-fsanitize=float-cast-overflow` and a scratch handler that counts every hit, played fpsF's save under the soak
director. `FxEmitter_c::CreateParticles` converted a NaN `m_particleCount` to `int32` (fxEmitter.cpp, the loop's
`(int32)m_particleCount` and the subtraction after it): 68 to 195 frames in a run, in the deaths, vehicles and import/export
soaks and the missions pass, on both architectures. A scratch log at the sum gave, every time, the `fire` system
(hash 91b41b84), its `heathaze` emitter, LOD start 10, LOD end 10 and a distance to the camera of exactly 10, with the
wasted camera (`MODE_PED_DEAD_BABY`) or the car's follow camera (`MODE_CAM_ON_A_STRING`) active.

**Learned.** The fade's last arm is `1 - (dist - lodStart) / (lodEnd - lodStart)`. effects.fxp gives every heat haze
the same LOD start and end (10 and 10 m: fire, fire_bike, fire_car, fire_med, flamethrower, jetpack, nitro; 15 and 15:
fire_large; camflash's emitter, 60 and 60, and shootlight's four, 300 and 300). With the system exactly that far away, neither
`< lodStart` nor `> lodEnd` holds, and the arm divides 0 by 0. The NaN fade makes the count NaN, and nothing brings it
back: the `< 1.0f` test, the conversions and the subtraction all keep it NaN until `Reset` or `Init`. So that emitter
made no particle again while its fire burned (the log's later frames: distances 10.06, 10.13 ... all with a NaN
count). PC's x87 code does the same 0 / 0, and its `__ftol2` gives 0 for NaN, so PC lost the haze too: this isn't a
port difference (x86's `cvttss2si` gives INT_MIN and arm64's `fcvtzs` 0, and the loop runs no time on any of them).

**Decided.** The arm takes the formula only when the LOD end is past the start; with equal ones the fade is full, as
the formula gives at `lodStart`. A comment at it says what PC did. Every other emitter and distance is unchanged.

**Checked.** Release builds (the nix shell's default compiler, RelWithDebInfo), i386 and x86-64, of main and of this
change: in fxEmitter.cpp's object only `FxEmitter_c::CreateParticles` changes. The sanitizer builds, the same soaks
before (PC's arm, by a scratch switch) and after, on both architectures: before, 69 to 195 NaN conversions in the runs
that met it; after, none, and the new arm was taken once in each of those runs (the frame at exactly 10 m).
