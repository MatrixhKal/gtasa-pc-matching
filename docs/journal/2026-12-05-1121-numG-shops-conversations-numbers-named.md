# 2026-12-05: (numG) the shops' and conversations' numbers named (#4452)

shopping.cpp/.h and conversations.cpp/.h had no #4452 note yet. conversations.h's tuning was named by #4609; this
takes what's left with a meaning and puts the note on the rest.

## Done

- shopping.h, invented and marked `real name unknown` (Android has the literals): `SHOPPING_MAX_PRICES`,
  `SHOPPING_MAX_PRICE_MODIFIERS`, `SHOPPING_SHOP_NAME_SIZE`, `SHOPPING_MAX_ITEMS_IN_SHOP`, `SHOPPING_MAX_BUYABLE_ITEMS`
  (the keys, stat changes and bought flags, and the two loops over them) and `SHOPPING_NAME_TAG_SIZE` (the price's
  text key, and LoadPrices' `strncpy`).
- shopping.cpp, existing names: Stats.h's `FAT`, `RESPECT_CLOTHES`, `SEX_APPEAL_CLOTHES`, `HEALTH` (the stats
  screen's line, 335), `STAMINA` and `CALORIES` for GetStatFromChangingStatIndex's table, in the order of
  GetChangingStatIndex's strings, and the two for IncrementStat2's `case`s; Vehicle.h's `NUM_VEHICLE_UPGRADES` for the
  stored mods and their three loops; Game.h's `MAX_LEVELS` for gPriceMultipliers' size.
- conversations.h, invented: `CONVERSATION_NODE_NAME_SIZE` (the nodes' name and link buffers, beside
  `CONVERSATION_NODE_NAME_LEN`'s 6 characters copied) and `P2P_LOOK_AT_PRIORITY` (the ped's and player's look at each
  other: 8, where IKChain.h's `LOOK_AT_DEFAULT_PRIORITY` is 3).

## Decided

- A note in each .cpp for what stays bare, all Android's literals too: shopping.cpp's indices into the stat table, the
  7 letters of "section", the 32-character section name, the tens and the Las Vegas prices; conversations.cpp's
  subtitle colour argument, the car ratings as `case`s (carctrl.h's `CARRATING_*`: the unit doesn't include carctrl.h,
  so the note names them), the eyeing chance's value, the attack rolls and the stand-still blend delta.
- `#define`s and existing names only, no new includes. Same bytes.

`tools/bare-literals.py --per-file`: shopping.cpp 23 → 7, shopping.h 8 → 0, conversations.cpp 16 → 14,
conversations.h 4 → 0.
