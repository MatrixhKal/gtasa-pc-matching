# 2026-12-07: the win32_handles test no longer depends on the runner's timing (flkA, #4427)

**Done.** CI's "linux / build (i386, Ubuntu's packages)" job failed twice today in ctest, on PRs that don't touch the
port's Win32 layer (#5509's first run, 47828287629; #5511's, 47830291117), and passed both times on a re-run. Both
failures were the same check, `port/linux/tests/win32_handles.cpp:111: ran == 66`, after the test's full 1-second wait
(the test took 1.20 s; it passes in about 0.2 s).

**Cause: the test, not the emulation.** `CheckThreads` starts two threads that run at the same time, `early` (made
suspended, resumed, its handle closed while it runs) and `late` (waited on), both on `ShortThread`, which sleeps 1 ms
and then counts itself with `*(volatile int *)parameter += 1`. On i386 that's one unlocked `incl (%esi)`: when both
threads' 1 ms sleeps end together (their timers can expire in the same tick, and the two run on two CPUs at once), both
read 64 and both write 65. The count then never reaches 66, and the wait runs out. The port's thread code
(`port/linux/platform/win32.cpp`: `CreateThread`, `ResumeThread`, `CloseHandle`, `WaitForSingleObject`) was read for
a lost wake-up or a thread that never runs and has none: the suspend count and the `ended` flag are both under the
thread's lock, waited on in `while` loops, and the object is freed only when both the handle and the thread let go.
ThreadSanitizer agrees: an x86-64 `-fsanitize=thread` build of the test reports the race at `ShortThread`'s `+= 1` on
every run, and nothing in `win32.cpp`.

**Reproduced** (i386, the nix shell's clang, `build/flka`, a 32-thread machine with 32 busy loops and 64 copies of the
test at a time): 1 failure in 19,968 runs, at line 111, the same check as CI's; 0 in 10,000 runs without the busy
loops. A scratch program that runs only the `early`/`late` pair, 32 processes x 40,000 rounds, found 1,577 rounds of
the 1,280,000 where both threads had run and the count was 65; with an atomic add, 0.

**Fixed** (`port/linux/tests/win32_handles.cpp` only): the values the test's threads share are read and written with
`__atomic` builtins, so the count's add is a `lock incl`, and the test is clean under ThreadSanitizer.
The wait for both threads is 10 seconds instead of 1, long for a loaded runner, and a thread that never ends still fails
it. The stack check's fixed 50 ms for 64 ended threads to go is a poll of up to 10 seconds until the mapped size is under
its bound: a stack that's kept never goes, so the longer wait hides no leak, and on an idle machine it ends at once.

**Measured after** (the same machine and load): 0 failures in 40,000 runs (64 at a time, 32 busy loops); `ctest -R
win32_handles --repeat until-fail:1500` passed all 1,500 while 32 busy loops and 31 more copies of the test ran beside
it (those copies: 46,842 runs, 0 failed); a first version with only the atomic add, 0 in 40,000 more.

**Learned.** A test's own data race looks like a timing flake: the 1 s bound was only where the lost count showed. A
count shared by two threads in a test wants an atomic even when it's "only a test".

**#5512** (lifeB, open as this was written) makes `WaitForSingleObject` keep a thread wait's time limit and adds a
check of it to this test. It doesn't touch `ShortThread` or the `early`/`late` pair, so it neither causes nor fixes this
flake: #5512's test failed once in 40,000 loaded runs at the same check, and the pair alone, linked with #5512's
`win32.cpp`, lost the count in 786 of 1,280,000 rounds. This branch is built on #5512's (merged into it), and its
atomics cover #5512's new `go` flag too.
