# 2026-12-11: Discord Rich Presence's end under its lock (tsanB, #4427)

**Done.** tsanB's ThreadSanitizer sweep (#4427) ran 56 missions that end through the main loop (rsTERMINATE), with a
stand-in for Discord's IPC socket in each run's own `XDG_RUNTIME_DIR`. Every one reported `DiscordPresenceShutdown`
against `WorkerLoop`: the game's end (`QuitRequested`) and the worker's "done" (`WorkerDone`) were `volatile bool`s
written on one thread and read on the other, outside the lock that already guards the rest of what they share (#5602).
`volatile` doesn't order anything across threads; on x86 it happened to work.

**Fix.** Both flags are read and written under the existing lock (`Acquire`/`Release`, a pthread mutex on the ports
and a critical section on Windows, so no compiler atomics in this unit, which MSVC also builds). The worker takes the
quit flag in the same locked step that copies the wanted activity, and the shutdown's half-second wait reads "done"
under the lock each 10 ms.

**Checked.** x86-64 TSan port: 56 of 56 runs before, 0 of 8 after (SWEET1, GUNS1, RYDER2, CRASH1, FramePacing on and
off), and none in a run with six hang reports. The end still clears the activity and disconnects ("the game's end:
disconnected", the stand-in's last frame a `SET_ACTIVITY` with no activity) in 8 of 8 runs. The 3 of 56 earlier runs
without it are runs where the stand-in had just dropped the connection, so there was nothing to clear.
