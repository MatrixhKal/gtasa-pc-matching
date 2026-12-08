# 2026-12-07: quitting during the user-tracks scan no longer breaks the user tracks (lifeB, #4427)

Part of #4427: the game's lifecycle on the ports, the cases lifeA left (its results comment on #4427). lifeB.

**Done.** A scratch build of the i386 port (SDL2 window, null renderer; and the same with ASan and UBSan) ran on a
private Xvfb with openbox, with a test block, not committed, that starts the menu's Scan User Tracks 30 menu frames in
and logs the scan's progress. "User Tracks" held 75,000 generated files (60,000 of them tracks) in 15 x 20 nested
folders, and the user folder held the files of an earlier, whole scan of it. The game was quit by the window's close
(WM_DELETE_WINDOW), SIGTERM, and the menu's Quit after leaving the scan's screen with Esc, at 2,000, 20,000 and 50,000
tracks and while sa-utrax.dat was written, and with a slow disk (50 µs a track) at 6,000, 30,000 and 56,000; and by
SIGKILL at 20,000. Then the game was started again, and a second test block read every track's path as the stream
thread does (`GetTrackPath`) and checked the file is there with the type its record gives.

**Learned.**

| quit during the scan | main (PC's code) | with the change |
|---|---|---|
| close, SIGTERM, menu's Quit (42 runs, + 21 with ASan) | 24 of 42 (12 of 21) left `sa-ufiles.dat` cut short beside the earlier scan's `sa-utrax.dat`; the next start found 2,721-53,296 of the 60,000 tracks pointing past its end | 0; the earlier scan's files, whole (`ok` 60,000 of 60,000) |
| SIGKILL at 20,000 (3) | 3 of 3 cut short, ~40,000 tracks broken | 0; a `sa-ufiles.dat.tmp` is left, which the next scan overwrites |
| exit | 0 in 0.03-0.21 s (the menu's Quit 2.5 s, its keys) | the same (0.03-0.22 s); the scan stops within one file |

One run with the change never quit: the menu's keys were missed and the game stayed in the menu (it never reached
`CAudioEngine::Shutdown`); the case ran again 5 times with each build, every one exiting. The other runs on main quit
after the scan had written sa-ufiles.dat (the quit is read a frame later, and the menu's keys take
2.5 s), and left whole files. PC's scan (`writeUtraxThread`) opens `sa-ufiles.dat` with "wb", writes every path into
it, and only then rewrites `sa-utrax.dat`, and nothing stops or waits for its thread at the end. Leaving the scan's
screen with Esc leaves the scan running, so the menu's Quit can come in the middle of it as well as the window's
close. The next start's `readSaUtraxDat` takes the old `sa-utrax.dat` whole; a track past the new file's end is read
as a path of uninitialised bytes (`GetTrackPath`'s `Read` comes back short), it can't be opened and doesn't play
(the radio goes on to an advert, as #5467 saw for such a track), until the player scans again (the auto media scan is off by default). Nothing crashed, and ASan found nothing:
the thread touches no object with a destructor that the exit runs before it's killed.

Also seen, PC's and left as they are: `m_nNumTracks` is 16 bits, so more than 65,535 tracks wrap the count; and a
scan that finds nothing leaves `m_nNumTracks` at the earlier scan's.

**Decided.** The scan writes `sa-ufiles.dat.tmp` and `sa-utrax.dat.tmp` and, once both are whole, deletes the old
`sa-utrax.dat` and moves the two over (`MoveFileExA(MOVEFILE_REPLACE_EXISTING | MOVEFILE_WRITE_THROUGH)`, as #5504's
save). A stop between the moves leaves no tracks rather than the old index over the new paths. `CAudioEngine::Shutdown`'s
call into the user tracks (`Func4f2fb0`) stops a scan that's still running: the folder walk ends at its next file, and
the game waits up to 5 s for its thread, which then throws its files away. The files' bytes are PC's (a whole scan's
are byte for byte the same as main's). The port's `WaitForSingleObject` now keeps a thread wait's time limit, as
Win32's does (it waited for ever); `win32_handles_test` checks it.

**Next.** The static destructors on Xlib's `exit(1)` (a separate pull request).

*Also:* #5505's journal entry said "3 of 3" hung quits, lifeA's first count; its final one, in #5505's body, is 6 of 6.
The entry now says so, with a note.
