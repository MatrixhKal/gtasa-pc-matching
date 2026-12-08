# 2026-12-07: the mouse wheel turns the same way with natural scrolling on (inpA, #4427)

**Done.** inpA compared the ports' input layer (`port/linux/platform/window_sdl2.cpp`, `dinput_port.cpp`,
`osw_linux.cpp`) with what PC's code expects. One cause is fixed here: the mouse wheel's direction.

PC reads the wheel through DirectInput (`DIMOUSESTATE2.lZ`, 120 a notch). That count is the device's own: positive when
the wheel turns away from the player, whatever the system's scrolling setting. SDL gives the wheel as the system
scrolls instead. Under "natural" scrolling (macOS's default, and a Wayland compositor's setting) the content follows the
fingers, so a notch away from the player comes as `y = -1`. SDL marks such events `SDL_MOUSEWHEEL_FLIPPED` and says to
multiply by -1 for the wheel's own direction. The port didn't, so with natural scrolling every wheel action went the
other way: the weapon cycle, the sniper's and camera's zoom, the radio station and the map menu's zoom.

**Fixed** (`window_sdl2.cpp`, port code): a flipped wheel event's `y` is turned back before it's counted, so the game
gets DirectInput's direction on every system.

**Checked** on the i386 port with an SDL2 window on a private Xvfb, fpsF's day-22 save, 30 fps:
- a real X11 wheel notch away from the player (XTest button 4): wheel up, weapon slot 0 -> 11, before and after;
- a notch injected through the port's event switch as SDL gives it with natural scrolling (away: `y -1`, flipped):
  before, wheel down and the weapon cycled back (9 -> 11); after, wheel up and on (9 -> 8);
- a flipped notch towards the player (`y +1`, flipped): wheel down after the fix (8 -> 9).

Xvfb can't make a flipped event itself (X11 has no scrolling direction: a natural-scrolling X server swaps buttons 4 and
5, which neither PC nor the port can tell), so the flipped events were injected. Not run on a Mac or a Wayland
compositor with natural scrolling.

**Learned** (the rest of inpA's check, no change needed): keys follow the layout's characters as PC's virtual keys do
(AZERTY's Z key is `Z`, its W key moves forward, HESOYAM typed by the letters works on AZERTY, QWERTZ, Dvorak and
Russian); Shift, Caps Lock and AltGr don't change a key's code (PC's `MapVirtualKey` is unshifted too); key repeat
never reaches the "just pressed" tests; a focus change clears held keys as PC's `WM_ACTIVATE` does; pads plug in and
out in play, two at once, and redefine their bindings through the menu; mouse look turns the same at 30, 144 and 1000
fps. A layout's dead keys (German `^` and `´`, French `^`) give the port no key at all, where PC's `MapVirtualKeyA`
gives their character (`ControllerConfig.cpp` even names German's `^`): see #4427's results comment.
