# 2026-12-12: the stream semaphore has no name, so GTA III or Vice City running no longer freezes the loads (spL, #5007)

Part of #5007 (SilentPatch's fixes). SilentPatch's "unnamed CdStream semaphore" (CHANGELOG-SA: "Fixed an issue that
would cause games to freeze if III/VC/SA were running at the same time"). #5007's 12-04 inventory left it out as
"Windows-only; not located in SilentPatchSA's source", from before sa_modern shipped Windows exes of its own.

**Done.** `CdStreamInitThread` (src/Game/IOP/cdstream/eecdstream_osw.cpp) creates the stream semaphore with no name.

**Learned.** PC named it "CdStream", and GTA III and Vice City name theirs the same. A named semaphore is one kernel
object for every process that creates it, so with two of the games running each stream thread wakes on the other's
posts. `CdStreamRead` queues the read and posts once; when another process takes that post, this game's stream thread
never starts the read, and the next `CdStreamSync` on that channel waits forever. The Linux and macOS ports' POSIX
layer (port/linux/platform/win32.cpp) ignores semaphore names, so only the Windows exes had it.

**Checked.** Under Wine 12.0-rc1 (private prefix and display), a stand-in for III/VC's stream thread (a small exe that
creates "CdStream" and waits on it in a loop) was started first, then New Game. v0.2.4's x86 exe: the stand-in took a
post and the loading screen stopped at half its bar from 75 s to the end of the run (140 s); without the stand-in the
same run reaches the intro. This branch's x86 exe (CI's) with the stand-in: the stand-in took nothing and the intro
played. The kit is in zsrv's scratch (fm/spL/kit, thief/).
