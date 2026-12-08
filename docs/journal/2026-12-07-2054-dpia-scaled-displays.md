# 2026-12-07: the ports on scaled displays (dpiA, #4427)

Do the ports draw in real pixels on a scaled display (125%, 150%, 200%: GNOME's and KDE's fractional scaling on
Wayland, macOS Retina)? Is the menu's mouse right there, and the mode list in pixels? dpiA.

**Done.** An x86-64 Linux port of main (GL ES 2 and Vulkan, lavapipe/llvmpipe) ran on SDL's Wayland driver
(sdl2-compat 2.32.72 on SDL 3.4.16) in a nested sway 1.12 on wlroots' headless backend. Its output HEADLESS-1 was
1920x1080 at scales 1, 1.25, 1.5 and 2, with a full-screen and a windowed (`GTASA_PORT_WINDOWED`) game on each
renderer. A local trace logged the window's points and the drawable's pixels at each mode set and size change, beside
the Vulkan swapchain's extent. Each run took the window's frame (`GTASA_PORT_SCREENSHOT_WINDOW`) and grim's capture of
the output, and compared them pixel for pixel at the window's place. A wlr virtual pointer moved the pointer, in
absolute logical coordinates, to points on the main menu's empty parts. The game's own cursor, found in its frame,
showed where the game put the mouse. Then the pointer clicked OPTIONS. More runs: a second output at another scale,
with the window moved there; the 1920x1080 and 1280x720 modes in play; `SDL_VIDEO_WAYLAND_SCALE_TO_DISPLAY=0`; and X11
on a private Xvfb with `Xft.dpi` 144/192 and `GDK_SCALE`/`QT_SCALE_FACTOR` 2.

**Learned.**

- **sdl2-compat's default is right as it was.** It sets `SDL_VIDEO_WAYLAND_SCALE_TO_DISPLAY=1`, so a window's points
  are its pixels:

| case | scales | window (logical) | SDL window / drawable | swapchain | grim vs frame | cursor (game px) | OPTIONS click |
|---|---|---|---|---|---|---|---|
| full screen, GL/Vulkan | 1, 1.25, 1.5, 2 | 1920x1080, 1536x864, 1280x720, 960x540 | 1920x1080 / 1920x1080 | 1920x1080 | RMSE 0 | within 0.6 | right |
| windowed 800x600, GL/Vulkan | 1, 1.25, 2 | 800x600, 640x480, 400x300 | 800x600 / 800x600 | 800x600 | RMSE 0 | exact | right |
| windowed 800x600, GL/Vulkan | 1.5 | 533x400 | 800x600 / 800x600 | 800x600 | 2.3% (resampled) | exact | right |
| moved to a scale-2 output (windowed GL, full-screen Vulkan) | 1 to 2 | 400x300, 960x540 | 800x600, 1920x1080 | 1920x1080 | | exact, 0.6 | right |
| mode 1920x1080 in play, full screen Vulkan | 1.5 | 1280x720 | back buffer 1920x1080 = drawable | 1920x1080 | | | |
| mode 1280x720 in play, windowed GL | 2 | 640x360 | 1280x720 / 1280x720 | | | | |

  The mode list is the display's pixels at every scale (desktop 1920x1080, up to 1920x1080). The one inexact case is
  the 800x600 window at 1.5: its logical width is 533.33, which Wayland's integer logical sizes can't hold, so the
  compositor resamples 800 pixels into 799.5. No client can avoid that at that size. Full screen at 1.5 is exact.
- **Where SDL leaves the scale to the program, the drawable was the points.** That's SDL 3 with
  `SDL_VIDEO_WAYLAND_SCALE_TO_DISPLAY=0`, and classic SDL 2's Wayland driver, which reports the desktop in logical
  size the same way (SDL 2.32's `SDL_waylandvideo.c`). The GL and Vulkan windows had no `SDL_WINDOW_ALLOW_HIGHDPI`, so
  at 1.5 a full-screen game was a 1280x720 drawable, and at 2 a 960x540 one, stretched by the compositor: blurred,
  with a 1920x1080 mode drawn into 1280x720 first. Metal's window always had the flag.
- **Not the port's:** classic SDL 2 picks X11 (XWayland) first, and X11 has no per-window scale. With `Xft.dpi` 192
  and `GDK_SCALE=2` the window was still 800x600 pixels, with the cursor exact. XWayland's scaling is the compositor's.
  (On a bare Xvfb with no window manager, full screen can't be tried.)
- **macOS (read only, no Mac here):** the Metal window is points with a pixel layer; `GameRect` maps points, so the
  mouse is right. The modes are SDL 3's Cocoa modes through sdl2-compat, which are in points (`CGDisplayModeGetWidth`;
  the pixel density is dropped), so the largest is the desktop's points (1512x982 on a 3024x1964 panel), and the swap
  scales it up 2x. Rendering at the panel's pixels would need the display's density, which SDL 2's API doesn't give.
  Left as a note: it can't be tested here.

**Decided.** One change: every game window asks for `SDL_WINDOW_ALLOW_HIGHDPI` (`window_sdl2.cpp`'s `MakeWindow`), as
the Metal one did. The renderers already size to `PortWindowGetDrawableSize`, and the mouse and `GameRect` were already
in points. With `SCALE_TO_DISPLAY=0`, after the change:

| case | scales | SDL window / drawable | swapchain | grim vs frame | cursor (game px) | OPTIONS click |
|---|---|---|---|---|---|---|
| full screen, GL/Vulkan | 1.5, 2 | 1280x720, 960x540 / 1920x1080 | 1920x1080 | RMSE 0 (before: drawable 1280x720, 960x540) | within 0.6 | right |
| windowed 800x600, GL/Vulkan | 1.5, 2 | 800x600 / 1200x900, 1600x1200 | same | | within 0.7 | right |

The default (sdl2-compat's `SCALE_TO_DISPLAY=1`) is unchanged: at 1.25 and 2, all eight cases have the same sizes as
before, grim against the frame is RMSE 0, the cursor is exact and the click is right. docs/linux-port.md has a Scaled
displays paragraph under Video modes.

**Next.** macOS's mode list in pixels, on a Mac (the desktop's density from `NSScreen.backingScaleFactor`, or a
window's drawable against its points). The clang Windows exe's manifest declares no DPI awareness, so at 150% Windows
may stretch its borderless full-screen window. That's untested, and Wine can't show it.
