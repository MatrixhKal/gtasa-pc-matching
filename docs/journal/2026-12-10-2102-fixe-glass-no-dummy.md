# 2026-12-10: a glass object without a dummy is turned into nothing, not written through null (fixE, #4427)

**Done.** `CPopulation::ConvertToDummyObject` hid the related dummy of every glass object, even when there was no dummy,
and wrote through the null pointer then. Now it hides it only when there is one (bugInv's row 8). This is hardening:
zsrv approved it although the stock game can't reach it.

**Learned.** The random objects the stock game makes without a dummy are the gang peds' cigarettes (1485) and bottles
(1484), the looters' TV (1518), procedural objects and interior furniture. fixC's census found none of them is one of
the 44 code-glass models. In the 119-mission run, `ConvertToDummyObject` met 202 objects without a dummy: those three
models, none glass. A constructed random object of glass model 1007 with no dummy crashed (SIGSEGV) when the player
walked 300 m away (`ManageObject`) and when a game was loaded in play (`ShutDownForRestart`). With the fix, neither
crashes. A mod gets there by giving procobj.dat or the furniture data a glass model, or by making a random glass object
in code.

**Checked.** The before/after scratch runs above, and the 119 missions from fpsF's save (exact 30 fps,
`GTASA_SCENE_REPEATABLE`, 75 s each) with and without fixE's four fixes. 119 of 119 had the same trajectories and world
hashes. The i386 Linux port builds.
