# 2026-12-07: a damaged gta_sa.set's out-of-range bindings are left unbound (setA, #4427)

**Done.** setA's check of `gta_sa.set` (#4427) loaded 66 damaged files into the i386, x86-64 and arm64 ports:
- empty;
- cut at 21 places;
- 2,100 bytes too long;
- versions 0, 5, 7, 100 and -1;
- the "not valid yet" header;
- random bytes;
- broken check bytes and action numbers;
- each menu field out of its range.

All three builds gave the same state for every file. The empty, cut, random, older-version and broken files gave PC's
defaults (the bindings stay the file's when only the menu part after them is cut, as on PC). A file with an
out-of-range menu value loads it and plays into a game.

One case crashed. `CControllerConfigManager::LoadSettings` checks only the action numbers, and takes each binding as
the file has it. One keyboard binding of 0xe45e0055 (any value from 0x80000000 that lands outside mapped memory) made
`GetIsKeyboardKeyDown` read `kAscii` some 460 MB below the array. That crashed every start in game state 2, before the
menu where the binding could be changed: signal 11 on i386 and x86-64, both on PC's code. A file with all 236 bindings
random (107 of them at 0x80000000 or above) did the same.

**Fixed** (`ControllerConfig.cpp`, plain code): after the bindings are read, any whose key, button or order its way of
control can't have is cleared, as `ClearSettingsAssociatedWithAction` clears it. The limits are: keys up to `rsNULL`,
mouse buttons up to `SECOND_MS_X_BUTTON`, pad buttons up to `JOYBUTTON_SIXTEEN`, orders up to `FOURTH`. Then:
- the crashing file plays into a game, with that one binding unbound;
- the game's next save writes it unbound;
- 2,029 gta_sa.set files that PC, the Windows exes and the ports wrote (every agent's runs) have no binding outside
  those limits, so a good file loads the same as before (checked on four of them, state and resaved bytes).

**Next.** Out-of-range menu values (language, radio station, radar mode, antialiasing, frame limiter...) load as they
are and don't crash in a game. They are PC's behaviour, left alone.
