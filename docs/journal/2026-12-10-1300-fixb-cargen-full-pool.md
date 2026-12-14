# 2026-12-10: a car generator waits while the vehicle pool is full (fixB, #4427)

**Done.** `CCarGenerator::DoInternalProcessing` made its vehicle (`new CAutomobile`, `CBike`, `CBoat`...) without
testing the vehicle pool for a free slot. With all 110 slots in use, `CPool::New` gives NULL. PC's cl 13 tests that
before the constructor, then the generator uses the vehicle it didn't get: a crash on PC. Clang assumes the result
isn't NULL, so the ports crash in the constructor. soakC's vehicles soak reached it (#4427 comment 7454408895), with the
pool filled by left vehicles and released mission trains. Android has the same code.

The generator now returns without making a car while the pool is full. That's where it already waits for its model to
load, and it leaves its state as that wait does: `GenerateCount` and `NextGen` unchanged. So it tries again on its
next pass (one in four frames) and makes its car once a slot is free. A mission's generator switched on for a number
of cars still makes all of them.

**Learned.**
- PC's generator has three ways of skipping a pass, and each treats its state differently:
  - a model not loaded yet, or no ground under the spot: a plain return, so it tries again on its next pass;
  - something in the way (`CheckForBlockage`): `NextGen` moves 4 ms on;
  - a car made: `GenerateCount` goes down by one (since #5090), and `NextGen` is set again.

  A full pool is a wait of the first kind.
- Mission cars count in `TotalCarsOnMap`, so a pool full of them stops the random traffic, and in the probe nothing but
  the generator tried to make a vehicle. Other places that make vehicles (scripts' `CREATE_CAR`, trains, planes, the
  emergency services) don't test the pool either. This fixes the one the soak reached.

**Checked.** See the PR: a scratch probe filled the pool and switched on a mission-style generator by the player, and
the 119-mission A/B run showed the same trajectories with and without the change.
