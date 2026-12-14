# 2026-12-12: the Windows exes hold the cursor inside the game window (clipA, #5007)

Part of #5007 (SilentPatch's fixes): "Clip the cursor to the game window bounds" (SilentPatch's
`ClipCursorToGameWindow`), the one fix spL's second audit found still missing from the Windows exes.

**Done.** `ClipCursorToGameWindow` (src/Game/win/osw.cpp) clips the cursor to the window's client area. WinMain calls
it after each frame of play (`GS_PLAYING_GAME`, after `rsIDLE`): held outside the menu, freed in it.
`MainWndProc` frees it on `WM_ACTIVATE` (inactive: Alt+Tab, minimising, a click elsewhere), `WM_ENTERSIZEMOVE`,
`WM_WINDOWPOSCHANGED` and `WM_DISPLAYCHANGE`, and the next frame of play holds it again with the window's new
rectangle. PC's `ClipCursor(NULL)` in `WM_DESTROY`/`WM_CLOSE` frees it at the end.

**Learned.** The mouse is DirectInput's, non-exclusive since the "Mouse fix" (6b037463d), so the camera reads raw
movement and the Windows cursor moves freely under it. PC's only hold on it is `Idle`'s `RsMouseSetPos` to the window's
middle, once a frame. A flick faster than a frame takes it past the edge first, and a click there goes to whatever is
under it (another monitor's window, the desktop), which takes the focus from the game. PC imported `ClipCursor` but
only ever called it with NULL, at the end. Both Windows renderer paths reach `MainWndProc`: port/windows's
`WindowProc` (GL and Vulkan) passes every message on to it.

**Decided.** SilentPatch's conditions, written as plain code: its hook in `Idle` (before `RsCameraShowRaster`) became
a call after `rsIDLE` in WinMain, so that all of it stays in the Windows-only osw.cpp. Its `bWantsCursorClip` flag isn't
needed: no frame runs inside the modal move/size loop, and none runs while the window is inactive (`ForegroundApp`).
The rectangle keeps SilentPatch's 1 px off the right and bottom. SilentPatch also removed `Idle`'s re-centring
("instead of re-centering"). It stays here: it's harmless inside the clip, it decides where the menu's cursor starts,
and `Idle` is shared with the Linux and macOS ports, whose SDL relative mode uses the warp as the place it frees the
cursor. The ports are out of scope (SDL holds their cursor already). In windowed mode the cursor now stays in the
window during play, as with SilentPatch; to leave, open the menu or Alt+Tab.

**Checked.** CI-built x86 exes of main and of the fix (scratch branches whose verify.yml only built and uploaded the
exes, since deleted), under Wine 11.0 in a private prefix on a private 3840x1080 Xvfb. The game runs in an 800x600 Wine
virtual desktop on the left (the game's monitor), and the rest of the screen stands in for a second monitor. Xvfb's
Xinerama puts every head at 0,0, so a real second screen couldn't be made. In play (the intro, the menu off), one
1400 px `xdotool mousemove_relative` and a click at once: main's pointer ends at x=1801, outside the game, and the click
takes the focus away; the fix's stops at x=799 (Wine grabs the pointer for the game's `ClipCursor`), and the click stays
in the game. A user32 relay of the fix's `ClipCursor` calls gives the cycle: held in play; freed by `MainWndProc` on
`WM_ACTIVATE` when Wine's notepad took the focus (the flick then left the window); not held in the pause menu that the
return opened; held again when the menu closed (flick stopped at x=799); freed by WinMain when Escape opened the menu;
held again after it. Main's exe made no `ClipCursor` call.

**Learned (Wine, for the next test).** Inside Wine's virtual desktop, an X window outside it taking the focus (a click
on it, openbox's Alt+Tab) never deactivates the game: no `WM_ACTIVATE` comes, so a focus change has to be made by
another Wine window in the same desktop (notepad, opened with `explorer /desktop=<name>`). xdotool's `alt+Tab` also
sends Alt to the game: since #5098, `WM_SYSKEYUP` of Alt reaches `DefWindowProcA`, which makes it `SC_KEYMENU` and a
modal menu loop, as SilentPatch's Alt+F4 fix does. Wine's `taskkill` and a click on the game didn't make the game the
foreground window again after notepad; a helper that calls `SetForegroundWindow` (run in the same desktop) did.
