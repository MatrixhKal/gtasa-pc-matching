# 2026-12-10: a player's own pad mappings, and each pad's GUID and mapping in the log (padA, #5547)

MarcosG171 (#5547) can't open the pause menu with the Start button of a Bluetooth phone pad (a "D3", the kind that
holds a phone in the middle). The issue doesn't say the platform.

**Done.**

- **Read the pad path.** The Linux and macOS ports take pads through SDL's game controller API
  (`window_sdl2.cpp`), shaped as the PlayStation 2 pad on a USB adapter that PC's defaults are written for: SDL's
  Start is the game's JOY12, Back is JOY9, Guide isn't given to the game. A joystick SDL has no mapping for is passed
  with SDL's own button numbers if SDL knows its type, or skipped. The Windows exes use PC's own DirectInput code, so
  a pad's buttons are numbered as its driver numbers them (an Xbox pad's Start is JOY8 there).
- **Tested with SDL's virtual pads** (i386, SDL window on SDL's dummy video driver, null renderer, in bwrap with a
  `/dev` of its own; fpsF's save loaded by the scene hook; a scratch trace of `m_field5c` and
  `GetJoyButtonJustDown`): a mapped pad's Start reaches the game as JOY12, and **doesn't open the pause menu**; nor
  does Back (JOY9) or Guide (nothing); Escape on the keyboard does. That is PC's own behaviour, on every build: PC's
  `CMenuManager::SwitchMenuOnAndOff` opens and closes the menu only on `GetEscapeJustDown`, the keyboard's Escape,
  and `InitDefaultControlConfigJoyPad` binds nothing to JOY12 (`UpdateJoyInConfigMenus_ButtonDown` sets `Start` only
  for pad two, the debug pad). Left for a separate change, for Almamu to decide.
- **This change (port).** Each pad's stderr line gives its GUID and SDL's mapping (or says it has none); a skipped
  joystick's gives its GUID; and `gamecontrollerdb.txt` in the user folder is read for a player's own mappings at
  the first enumeration (`SDL_GameControllerAddMappingsFromFile`). Checked: an `unknown` virtual joystick, skipped,
  became a game controller through a line in the file; a mapping putting Start on Back (`$SDL_GAMECONTROLLERCONFIG`)
  gave the game JOY9 for the Start button; a line in the file with `start:b5` made button 5 the game's JOY12.

**Learned.** Under sdl2-compat (SDL 3), `$SDL_GAMECONTROLLERCONFIG` mappings win over ones added through the API (SDL
3's user priority), so the file can't replace a mapping given in that variable; it does replace SDL's own database's
and its automatic ones.

**Next.** The reply on #5547 asks for the pad's line from the log. Whether a pad's Start should open the pause menu,
and gyro aiming, launcher remapping and lock-on (feature requests), are Almamu's to decide.
