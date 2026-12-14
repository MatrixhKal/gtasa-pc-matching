# 2026-12-10: the pad's Start opens and closes the pause menu (padA, #5547)

MarcosG171 (#5547) can't open the pause menu with a Bluetooth pad's Start button.

**Done.**

- **What PC does.** `CMenuManager::SwitchMenuOnAndOff` opens the menu in play, and closes it from the pause menu
  and the save screens, only when `GetEscapeJustDown` says the keyboard's Escape was pressed. Nothing reads a pad
  there: `InitDefaultControlConfigJoyPad` binds nothing to JOY12, the button PC's `UpdateJoyInConfigMenus_ButtonDown`
  calls Start (and sets `Start` for pad two, the debug pad, only). So on every PC build a player with only a pad
  couldn't pause, though the menus take the pad once open. A PlayStation 2's Start pauses.
- **Now.** `PadStartJustDown` (Frontend.cpp): pad 0's JOY12 down this frame and not the last
  (`ControlsManager.m_NewJoyState`/`m_OldJoyState`, which `CapturePad(0)` fills each frame), unless an action is
  bound to JOY12 in the controls menu, where the binding stays the button's only use. `SwitchMenuOnAndOff` takes it
  wherever it takes Escape. The Linux and macOS ports give a game controller's Start as JOY12. On Windows a pad's
  button numbers are its driver's: a PlayStation 2 pad on a USB adapter (PC's layout) has Start on 12; an Xbox pad
  has 10 buttons (Start is 8) and is unchanged; a DualShock 4 through DirectInput has R3 on 12, which now pauses
  unless bound.
- **Checked** (i386, SDL window on the dummy video driver, null renderer, bwrap with its own `/dev`; SDL's virtual
  pad; fpsF's save; a scratch trace of `m_field5c`): before, Start (JOY12) reached the game and the menu stayed shut;
  after, Start opened the pause menu (screen 41) and Start closed it, Escape still opened it and Start closed it, Back
  (JOY9) and Guide did nothing. With JOY12 bound to an action (a scratch `SetControllerKeyAssociatedWithAction`), Start
  opened nothing, and Escape still did.

**Decided.** It changes PC's behaviour, so the PR says so for Almamu to decide.
