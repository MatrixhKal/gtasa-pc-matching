# 2026-12-05: a new script menu takes the first free slot, so a third never writes past the two (GTA_FIXES, hairB, #5338)

From #5338 (the x86-64 port crashed in `CMenuSystem` at Reece's, during Ryder's INTRO2; hairA put the crash in
`CMenuSystem::Process` / `InputStandardMenu` from `CHud::Draw` but couldn't reproduce it). The matching builds don't
define `GTA_FIXES`, so their bytes are unchanged.

**Cause.** `CreateNewMenu` gives a new menu `NumMenusInUse()` as its id, and nothing stops it reaching
`MAX_NUM_MENUS` (2). With two menus in use the next one writes `MenuNumber[2]` and `MenuInUse[2]` past the arrays: on PC
that is `MenuInUse`, `CurrentMenuInUse` and `num_menus_in_use` themselves (`.bss` 0xba82d8-0xba82e3), in the x86-64
port `CRadar::MapLegendCounter` and `num_menus_in_use`. `Initialise` (each load and new game) switches off the menus in
use but never resets the count. Android's `CMenuSystem` is the same as PC's.

**Which scripts leave a menu up.** A simulator of every path of a script's menu commands against PC's bookkeeping
(the agent's scratch kit, not in the repo) over script.img's shop and gym scripts and the main.scm missions that make
menus, then checked in the game:
- barber, clothes, tattoo, junkfud, carmod1, wardrobe, and TORENO1, DESERT5, PIMP, BLOOD, BCOUR: one menu at a time,
  each switched off before the next is made, on every path found. The drift the count allows (a lower menu switched off
  first, then a new one taking the higher one's slot) doesn't happen in them.
- gymbike, gymbench, gymdumb, gymtread: the level menu's loop leaves on `IS_CHAR_DEAD` without `DELETE_MENU`, and the
  script ends (`TERMINATE_THIS_SCRIPT`) once CJ is out of the machine's brain range. The menu stays in use, drawn by
  `CHud::Draw`, until a load or new game.

**Reproduced** (x86-64 port, ASan, scene hook with #5342, 1.0 data, fpsF's "Los Sepulcros" save): CJ put at Ganton
gym's exercise bike, TRIANGLE for its level menu (id 0), killed with `TASK_DIE` while it is up: after the hospital
the menu is still in use (count 1). The same again: the second menu takes id 1 and stays too (count 2). The third time
the menu takes id 2: ASan's global-buffer-overflow WRITEs of `MenuNumber[2]` and `MenuInUse[2]` in `CreateNewMenu`
(MenuSystem.cpp:52, :54) and UBSan's index 2 out of bounds. One such menu under a shop's menu with the pause map's
legend menu (space held) on top makes id 2 the same way.

**Fix.** Under `GTA_FIXES`, `CreateNewMenu` takes the first free slot. Nothing is written past the arrays, and the
count stays the number of menus in use. The gym scripts' missing `DELETE_MENU` is the data's own (main.scm/script.img,
#5055's ground).

*Note (hairC, after Almamu's review):* the first version switched the last slot's menu off when both were in use. Now
a new menu with both in use gets `MENU_NONE`, decided before the `new`, with a message on stderr, and the functions that
take an id leave it alone (2026-12-05-2357-hairc-switchoffmenu-bound-first.md). The same gym run then: the third gym
menu isn't made, the message is printed, and nothing is written past the arrays.

This doesn't show the #5338 reporter's exact sequence (new game, INTRO2, barber); a menu left up by a gym before a
new game would not survive it, as `Initialise` switches it off. *Note (hairC):* the reporter's crash was another bug,
SwitchOffMenu's read past `MenuInUse` (2026-12-05-2357-hairc-switchoffmenu-bound-first.md). Only the Steam exe is in
deps/, not Steam's scripts, so whether Steam's data differs here wasn't checked.
