# 2026-12-10: a convoy or police chase car with no ground under it is deleted (fixB, #4427)

**Done.** `CCarCtrl::CreateConvoy` and `CCarCtrl::CreatePoliceChase` look for the road's height with a vertical line up
and one down. `ClosestZ` starts at `CAR_NO_GROUND_Z` (1e9), and only ground that a line finds replaces it. Both then
tested `ClosestZ > CAR_NO_GROUND_Z`, which never holds. So a car with no ground found under it wasn't deleted but put
1e9 up:
- a convoy car, with its driver;
- a police car, with its cops, and the chase went ahead: its leader sped off as a mad driver, its occupants wanted,
  with no police car anywhere near.

Both now test `== CAR_NO_GROUND_Z`, as `GenerateOneRandomCar` and `GenerateOneEmergencyServicesCar` do. bugInv found the
convoy's (its source comment called it an original bug). The police chase has the same test a hundred lines up, so it's
fixed with it. Android has both as PC does.

**Learned.**
- No ground is found where the collision isn't loaded (300 m out from Grove Street in the probe had none) or where
  there's none to find. The convoy's cars are placed behind their leader, and the chase's at the node the leader came
  from, so neither spot is the one `GenerateOneRandomCar` checked.
- Vehicles are removed by their 2D distance from the player, so a car 1e9 up over a spot in range stays until the
  other removal rules take it.

**Checked.** See the PR: a scratch probe made a leader 300 m out and called each function there, and the 119-mission
A/B run showed the same trajectories with and without the change.
