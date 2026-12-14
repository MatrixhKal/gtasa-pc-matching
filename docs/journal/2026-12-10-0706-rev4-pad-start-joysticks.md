# 2026-12-10: the pad's Start opens the menu for a game controller only, after #5565 (rev4, #4427)

rev4 reviewed zsrv's pull requests merged on 2026-12-10 for effects on other callers, platforms, devices and files
(the results are on #4427). This is a regression it proved.

**Found.** #5565 made pad 0's JOY12 just pressed open and close the pause menu, as Escape does, because the ports give
an SDL game controller's Start as JOY12 (PC's PlayStation 2 adapter layout). #5571 kept Windows out, where DirectInput's
numbers are the driver's. But the ports also pass any joystick SDL knows by type and has no game controller mapping for
(a wheel, a flight stick, an arcade stick, a throttle...) with SDL's own button numbers (#4644), and there JOY12 is just
the device's twelfth button, unbound by PC's defaults (`InitDefaultControlConfigJoyPad` skips JOY12). On such a device
that button now paused the game.

**Measured.** The i386 port (SDL window on the dummy video driver, null renderer, bwrap with its own `/dev`, fpsF's save
through the scene hook, padA's kit, a scratch trace of `m_field5c`), with an unmapped virtual joystick as pad 0
(`$GTASA_PORT_TEST_PAD_EXTRA`, and a scratch `xbutton` line to press its buttons):

| pad 0 | its button 12 (JOY12) | main | with the fix |
|---|---|---|---|
| flight stick, no mapping | pressed twice | menu on, then off | nothing (JOY12 still reaches the game) |
| wheel, no mapping | pressed twice | menu on, then off (same code) | nothing |
| the test game controller | Start, twice | menu on, then off | menu on, then off |

Escape opened and closed the menu in every run; the flight stick's button 11 (JOY11) did nothing in both builds.

**The change.** `PortPadInfo` says whether a pad is an SDL game controller; the port's DirectInput gives it
`DI8DEVTYPE_GAMEPAD` and any other joystick `DI8DEVTYPE_JOYSTICK` (`GetCapabilities`, `EnumDevices`; PC's code reads
only the caps' button count). `PadStartJustDown` (Frontend.cpp, the ports only) asks pad 0's caps and takes JOY12 as
Start only on a gamepad. Windows is unchanged (PC's Escape alone, #5571).
