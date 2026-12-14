# 2026-12-11: the next start's crash notice on Linux and macOS (crashB, #5619)

**Done.** #5635's crash reports are now told to the player once: `platform/crash_notice.cpp`'s `PortCrashNotice`, called
by `main` right after SDL starts and before the selection window (before any window on macOS). If the user folder has a
`crash-<date>-<time>.txt` whose name comes after settings.ini's `CrashReportShown`, a message box (the new
`PortWindowAsk`, SDL's `SDL_ShowMessageBox`) says where it is (home folder as `~`) and where to send it (the Crash
report issue template), with **Open folder** (`posix_spawnp` of `xdg-open`, or `open` on macOS, reaped on a thread)
and **OK** (Return, Escape, closing). The newest report's name is recorded before the box, so it's said once; several
new ones are said as the newest plus a count. Starts with no box (the headless build, `GTASA_PORT_NO_MESSAGE_BOX`,
`GTASA_HEADLESS_FRAMES`, `GTASA_PORT_TEST_PAD`) print it on stderr and record nothing. New ctest `crash_notice_test`.

**Checked.** A `GTASA_PORT_CRASH_TEST=main` crash on the i386 headless build (fpsF's save, a private home), then starts
of the x86-64 SDL build on a private 1280x800 Xvfb with resA's miniwm, in that home:
- origin/main's build: the selection window, nothing about the crash;
- this branch: the box first, naming `~/.local/share/gtasa-pc/crash-20261210-191003.txt`; Return pressed OK (no
  folder opened) and recorded `CrashReportShown=crash-20261210-191003.txt`; the next start went straight to the
  selection window;
- clicking **Open folder** ran (a stand-in first on PATH) `xdg-open <the user folder>`;
- the headless i386 build with `GTASA_HEADLESS_FRAMES=200`: the notice on stderr, ran its frames and ended, nothing
  recorded.
- ctest on i386 (headless build) and x86-64 (SDL build): all pass.

**Learned.** Under sdl2-compat (SDL 3), X11's message box focuses its first button and Return presses the focused one,
whatever `SDL_MESSAGEBOX_BUTTON_RETURNKEY_DEFAULT` says, and it draws buttons left to right regardless of the order
flag. So the default button goes first in the array (OK, on the left there).

**Next.** Windows: the same with `MessageBox` and `ShellExecute` on top of #5636's reports, as a second PR.
