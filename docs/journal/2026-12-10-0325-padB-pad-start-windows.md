# 2026-12-10: the pad's Start toggle on the ports only, after #5565 (padB, #5547)

#5565 made pad 0's JOY12 just pressed open and close the pause menu, as Escape does, on every build. JOY12 is Start
where the Linux and macOS ports give an SDL game controller in PC's PlayStation 2 adapter layout. The Windows exes
read the pad through PC's own DirectInput (osw.cpp `diPadInit`, `CapturePad`), where the numbers are the driver's.

**Found.** DirectInput's numbers for the common pads, from SDL's community database (mdqinc/SDL_GameControllerDB,
`gamecontrollerdb.txt`, its `platform:Windows` lines, buttons from 0; JOY is that plus one):

| pad | Start | JOY12 | buttons |
| --- | --- | --- | --- |
| Xbox 360 / One / One S (045e:028e, 02d1, 02dd, 02ea), through the XInput HID driver | JOY8 | none | 10 |
| DualShock 4 (054c:05c4, 09cc) | JOY10 (Options) | R3 | 14 |
| DualSense, DualSense Edge (054c:0ce6, 0df2) | JOY10 (Options) | R3 | 15 |
| PS2 USB adapters (0810:0001, 0810:0003, 0b43:0003: 12 of the 17 PS1/PS2 lines; 3 more have Start on JOY9) | JOY10 | R3 (15 of 17) | 12 |
| 8BitDo pads in DirectInput mode (2dc8, 69 of 71 lines) | JOY12 | Start | varies |

Over all 874 Windows lines, JOY12 is R3 on 333, nothing on 299 and Start on 157 (mostly 8BitDo's and Android-layout
Bluetooth pads). PC's `InitDefaultControlConfigJoyPad` binds JOY1-11 and 13-16 (JOY12 falls through to JOY11), so
JOY12 is free and R3 on a DualShock 4, a DualSense or most adapters opened the pause menu in play with #5565. The real
Starts are bound by PC's defaults: JOY10 horn and crouch, JOY8 handbrake and lock-on. So identifying the pad by its
vendor and product ids on Windows would change nothing unless the player unbinds those. The Windows exes don't link
XInput.

**Done.** `PadStartJustDown` (Frontend.cpp) tests JOY12 only under `PLATFORM_LINUX` (the Linux and macOS ports);
on Windows it is false and the menu takes Escape alone, as PC's does. docs/linux-port.md says so.

**Checked.**
- A model (scratch, not committed): Frontend.cpp's `PadStartJustDown` text, cut out by awk, compiled with g++ on
  stand-ins for `ControlsManager` with PC's default joypad bindings, the pads' numbers from the table. With #5565's
  text on Windows, R3 paused on the DualShock 4, DualSense and adapter and Start on the 8BitDo; with this one nothing
  pauses on Windows. With `-DPLATFORM_LINUX` Start (JOY12) pauses, R3 (JOY11) doesn't, and a JOY12 binding stops it.
- The i386 Linux port (null renderer, SDL dummy video, bwrap with its own `/dev`, SDL's virtual pad, padA's kit and
  fpsF's save): Start opens the pause menu (screen 41) and closes it, Back and Guide do nothing, Escape as before.
- No Wine run: Wine's DirectInput sees only the host's real input devices, and a uinput pad would be seen by the
  user's session too.

**Decided.** Windows stays PC's, so a Windows player with only a pad still can't pause (as on PC). A Windows pad's
Start would need its own number and a free binding.
