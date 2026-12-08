# 2026-12-06: a thread's stack goes when it ends, as on Windows (port, audA, #4427)

The first soak of the port's real audio backend (#4427: x86-64 headless null renderer with OpenAL Soft on its null
driver and FFmpeg's user tracks; all earlier soaks ran the null audio build) found one leak in the port's Win32 subset.

**PC.** The user track scan (`CUserTracksStuff::startUtraxThread`, the menu's "Scan user tracks" and the scan at start)
starts `writeUtraxThread` with `CreateThread` and never closes the handle (`m_hThread` is only passed to
`TerminateThread`, which nothing calls). On Windows that leaves a small kernel object per scan: the thread's stack is
freed when the thread ends, whatever happens to its handle.

**The port.** `CreateThread` made a joinable pthread, and only `CloseHandle` detached it (or `WaitForSingleObject`
joined it). A joinable thread that has ended keeps its stack until it's joined or detached, so every scan's thread kept
its 8 MB stack mapped for good. Measured in the audio soak's user track run (a scan every 45 s of game time): the
process's mapped size grew by 8-10 MB per scan, against flat in the same run without scans. The Win32 test made 64
threads that end with their handles never closed or waited on: 524,544 KB stayed mapped (64 x 8 MB).

**Fix.** A thread is a detached pthread, so its stack goes when it ends, as on Windows. Its handle object is shared by
the thread and the handle, as Windows' thread object is, and is deleted when both have let it go. `WaitForSingleObject`
waits on the thread's end through a condition, and an ended thread stays signalled. `TerminateThread` cancels only a
thread that hasn't ended, since an ended detached thread's id is no longer valid. A cancelled thread still runs its
end, through a cleanup handler, and the suspended wait lets its lock go when it's cancelled. The test above now passes
(the 64 ended threads leave under 64 MB, glibc's cache of reusable stacks). It also checks a handle closed while its
thread runs, a handle closed after it ends, a second wait, and a second close.
