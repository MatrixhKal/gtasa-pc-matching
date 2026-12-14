# 2026-12-12: the start no longer loads DirectPlay's dpnhpast.dll (dplayA, #5668)

Part of #5668 (CanerKaraca23: "Remove DirectPlay Dependency"). On v0.2.4 the reporter's Windows asked to install
DirectPlay at the start; skipping it gave "Grand Theft Auto SA requires at least DirectX version 9.0" and the game quit.

**Done.** `GetDirectXVersion()` (src/Game/win/osw.cpp) no longer loads `dpnhpast.dll`. DDRAW, D3D8 (x86 only) and D3D9
still decide, as before. `DIRECTX_VERSION_8`, the probe's only result, is gone from win.h. Nothing else in src/ or
port/ loads a DirectPlay DLL (dpnet, dplayx, dpnhupnp, dpwsockx, dpnhpast) or creates a DirectPlay object.

**Learned.** The probe is PC's own: `dpnhpast.dll` is DirectPlay's NAT helper, which DirectX 9's runtime installed, so PC
used it as the "DirectX 8.1 or later" marker. Since Windows 8, DirectPlay is an optional legacy component: loading the
DLL makes Windows offer to install it, and if the player skips that the load fails, the function reports DirectX 8 and
`_InitInstance` shows `WIN_DX` and quits. A check of the exe's imports can't see it, as it's a `LoadLibraryA` at run
time. Under Wine with `WINEDEBUG=+loaddll`, v0.2.4's x86 and x64 exes load `dpnhpast.dll` between DDRAW/D3D8 and D3D9;
with Wine's `dpnhpast` disabled (`WINEDLLOVERRIDES=dpnhpast=d`, as a Windows without DirectPlay) they show the
reporter's box.

**Decided.** SilentPatch's fix (MIT, by Silent: "No DirectPlay dependency") makes the result DirectX 9 always. Here
only the DirectPlay test goes, so a missing D3D9.DLL still gives `WIN_DX`.

**Checked.** CI's x86 and x64 exes of this branch, under Wine 12.0-rc1 with `WINEDEBUG=+loaddll`: neither loads
`dpnhpast.dll` (DDRAW, D3D8 on x86, D3D9, then d3d9 for the game), and neither has the name in it. With Wine's
`dpnhpast` disabled both reach the device dialog, and x86 went on to the main menu, where v0.2.4 showed `WIN_DX`.
