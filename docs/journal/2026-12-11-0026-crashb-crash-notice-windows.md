# 2026-12-11: the next start's crash notice on Windows (crashB, #5619)

**Done.** #5636's crash reports are now told to the player once on Windows, as the ports do (#5640):
`crashreport.cpp`'s `CrashReportNotice`, called in WinMain right after `rsINITIALIZE` (the user folder is known, no
window exists yet). If the user folder has a `crash-<date>-<time>.txt` whose name comes after the registry's
`CrashReportShown` (beside `Renderer` in the game's key), a message box says where it is (`%USERPROFILE%` for the
profile folder, as the report writes it) and where to send it (the Crash report issue template, with the `.dmp`). Its
buttons are **Open folder** (`ShellExecuteA` "open" of the folder) and **OK**. They are `MB_OKCANCEL`'s, relabelled
by a thread-local `WH_CBT` hook at `HCBT_ACTIVATE`, so Escape and the close box are OK too, and `MB_DEFBUTTON2` makes
Return OK. The newest name is recorded before the box. `GTASA_PORT_NO_MESSAGE_BOX` or `GTASA_HEADLESS_FRAMES`: no
box, nothing recorded (the text goes to `OutputDebugString`).

**Checked.** CI's MSVC exes (x86 and x64, from a scratch branch's upload, since deleted) under Wine 11, in a private
prefix (a copy of crashA's) on a private 1920x1080 Xvfb with openbox:
- x64 with `GTASA_PORT_CRASH_TEST=main`: `crash-20261210-192321.txt` and `.dmp`;
- #5636's exe (no notice): the Device Selection dialog, nothing about the crash;
- this branch, x64 and x86: the box before the dialog, naming
  `%USERPROFILE%\Documents\GTA San Andreas User Files\crash-20261210-192321.txt`. Return pressed OK and recorded
  `CrashReportShown`. The next start went straight to the dialog;
- clicking **Open folder** opened Wine's explorer on the user folder (the `.txt` and the `.dmp` in it), then the
  dialog;
- `GTASA_PORT_NO_MESSAGE_BOX=1` with no record: no box, and nothing recorded.

**Learned.** Wine's virtual desktop in that prefix is 1920x1080, so a smaller Xvfb cuts off a centred box.
