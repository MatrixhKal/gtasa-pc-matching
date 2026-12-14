# 2026-12-10: the minigames' full-screen pictures get black sides on wide screens (mini1, #5632)

**Done.** The user, 2026-12-10: "can you check all the minigames and ensure on widescreen it shows a black background
instead of what's in the world?". Since #5573 (ws2) the scripts' 2D is drawn in a 4:3 box in the middle of a wide
screen, so a minigame that draws its own full-screen picture left the 3D world showing at the sides, and what it draws
past PC's 640 x 448 screen (scrolling tiles, the bee game's sky, enemies coming in) showed there too.

Every script that draws sprites or rectangles (`DRAW_SPRITE`, `DRAW_RECT`, in `scm/sources`), and how:

| Screen | Script | Its picture | Sides on main |
|---|---|---|---|
| Let's Get Ready to Bumble (bee game) | `grav.sc` | six 256-px sky tiles from x 0 to 768, the TV set | world left, sky spilling right |
| Duality | `dual.sc` | black and white halves, scrolling tiles, the TV set | world |
| Go Go Space Monkey | `shtr.sc` | star tiles, the TV set | world, stars and enemies spilling |
| They Crawled from Uranus | `none.sc` | `DRAW_RECT` black across 640 x 448, the TV set | already black (#5573's full-screen rectangle) |
| Video poker | `vidpok.sc` | tiles (or a blue `DRAW_RECT` across the screen), the TV set | blue (#5573's full-screen rectangle) when untiled, the world when tiled |
| Inside Track betting and race | `otb.sc` | black `DRAW_RECT`, a 640 x 448 backdrop; the race's scrolling layers | world (the black rectangle is drawn on the first frame only) |
| Bike, boat, driving and flight schools' menus | `bikesch.sc`, `boat.sc`, `farlie1.sc`, `desert5.sc` | the TV set around the test's 3D picture, black bands above and below | world |
| Airport ticket machine | `planes.sc` | black boxes, the airline picture, the TV set | world |
| Blackjack, roulette, slot machines, pool | `blackj.sc`, `roulette.sc`, `slot_machine.sc`, `pool.sc` | cards, chips, reels, the ball: small sprites over the 3D table | world, meant (unchanged) |
| Lowrider and dance contests | `beatdisplay.sc` | the arrows over the 3D picture | world, meant (unchanged) |
| Tattoo parlour, race tour menu, bike and triathlon races, `desert1.sc` | | a small picture or bars | world, meant (unchanged) |
| Basketball, gym, girlfriends, betting shop ambience, wheel of fortune | | text only, or none | unchanged |

`smoke1.sc`'s full-screen photo (`LD_bum`) is commented out in the 1.0 source: it's never drawn.

**Decided.** `CTheScripts::DrawScriptSpritesAndRectangles`: at the end of each pass (before and after the fade), when
the box is covered by that pass's opaque (alpha 255) sprites and solid rectangles together, the sides are filled black,
as the front end's are (`drawMenu`). "Covered" is a 16 x 12 grid of points across the 640 x 448 screen, each inside one
of them, so tiled backgrounds count. A sprite's see-through texels still count: the TV set's four corner sprites cover
the box, and the schools' and the airport's TV screens show their 3D picture through it, with black around the set
now. The black is drawn over what the pass drew, so what the picture draws past the stretched screen's edge, which
PC's screen cut off, is cut off again. Nothing in normal play covers the box, so the HUD keeps the world at its sides;
the table games' and contests' small sprites don't either. A 4:3 screen has no sides: nothing is drawn there.

There is no script state for "a full-screen minigame" to use instead: `SET_MINIGAME_IN_PROGRESS` is set by video poker but also by
blackjack, roulette, the slot machines, basketball, the dance contest, the shops and the cranes, which show the world,
and not by the arcade games or the schools.

**Checked.** The x86-64 port headless (Vulkan on RADV, a private Xvfb, `bwrap` without input devices, scratch HOME,
XDG, user folders and a short `XDG_RUNTIME_DIR`), origin/main (before) against this branch (after), at 1280x720,
2560x1080 and 1024x768. A test main.scm per screen on a scratch branch of `scm/sources` (never pushed, compiled with
`tools/build-scm.py --rev`): `main.sc`'s start of `intro.sc` replaced by a start of the screen (`LOAD_AND_LAUNCH_MISSION`
of the arcade games, `otb.sc`, `bikesch.sc`, `boat.sc`; video poker's script started on a `NEIL_SLOT` made next to CJ;
CJ put on the airport's ticket marker), and normal play at Grove Street.

- 16:9 and 21:9: the bee game, Duality and Go Go Space Monkey (title and play), video poker, the betting screen, the
  bike and boat schools' menus and the airport's ticket machine had the world (video poker: blue) at the sides on main
  and are black at the sides now; the sky, tiles and enemies past the box's edges are gone. They Crawled from Uranus is
  the same in both (its own black rectangle already covered the screen). Normal play at Grove Street keeps the world at
  the sides, with the HUD unchanged.
- 1024x768: the bee game's title and the ticket machine are 0 pixels apart before and after at 30, 40 and 50 s; the
  other screens differ only in what's random per run (the horses' names, the stars, peds).
- Not captured: the Inside Track race (it needs a bet placed), the driving and flight schools (`farlie1.sc`,
  `desert5.sc`: the bike school's drawing, the same TV set and bands) and the table games, contests and the rest of the
  unchanged list, whose sprites are small by construction.

Images: the wiki's `images/5632/`, in the PR and on the wiki's Port fixes, Rendering page.
