# 2026-12-05: (numJ) five RenderWare files' numbers named (#4452)

num3's #4987 explained bameshop.c, cpuext.c, bacamera.c, linear.c and palquant.c in block comments, and named
cpuext.c's three feature bits. num6's #5046 row then left the five as covered by those comments. None of the comments
said #4452, and some of the numbers they explained have a meaning a name can carry. This pass keeps #4987's choices
and comments and extends them.

## Done

All the names are invented and marked `real name unknown`. Neither RenderWare's headers nor the Platform SDK's have
names for them.

- cpuext.c:
  - cpuid's leaves `CPUIDLEAFVENDOR` (0), `CPUIDLEAFFEATURES` (1), `CPUIDLEAFEXTFEATURES` (0x80000001) and
    `CPUIDLEAFBRAND` (0x80000002, then `+ 1` and `+ 2`).
  - The ports' regs, as portcpu.h fills them: `CPUIDNUMREGS` and `CPUIDREGEAX`/`EBX`/`ECX`/`EDX`. The brand string's
    and the vendor's copies are now `sizeof(regs)` and `sizeof(regs[0])`.
  - `CPUIDVENDORLENGTH` (12), `CPUIDBRANDLENGTH` (48), and `CPUIDEXTFEATURE3DNOW` written as `(1 << 31)`. It stays a
    signed int: the function's comment says why the SDK object needs that.
  - The families both vendors' switches test: `CPUIDFAMILY486`, `586`, `686` and `PENTIUM4` (4, 5, 6, 15).
- bacamera.h/bacamera.c:
  - The frustum planes' order, `rwCAMERAFRUSTUMFAR`, `NEAR`, `NEGRIGHT`, `POSUP`, `POSRIGHT` and `NEGUP` (0-5), at all
    63 subscripts in both clip plane builders. They're named by the camera's right and up vectors, as #4987's comment
    describes the planes, not by screen sides.
  - `rwCAMERANUMFRUSTUMPLANECORNERS` (4): the perspective builder's loop over the near corners and the far corner
    `i + 4` behind each.
- bameshop.c:
  - `TRISTRIPNUMBINS` (#4585's) now also sizes RpTriStripMeshQuick's adjList and bounds both bin walks.
  - `TRISTRIPNUMTRIALS` (#4585's) for the real pass's `4` passed to TriStripMarkTriUsed/TriStripFollow. Without
    preprocessing, the attempt now starts at `TRISTRIPNUMTRIALS - 1`, the last trial.
  - New: RpTriStripDefaultCost's weights `TRISTRIPCOSTBASE` (40000) and `TRISTRIPCOSTFAN` (10000), and TriStripJoin's
    stitching room `TRISTRIPJOINEXTRA` (6).
- palquant.c: `RWPALQUANT_NUMCHANNELS` (4, as rwcore.h's `_rwPalQuantRGBABox` has `col0[4]`) for the origin,
  suborigin, cut and cutvar arrays and nCut's loop.
- linear.c: a note only (below).

`tools/bare-literals.py --per-file`: bameshop.c 92 → 82, cpuext.c 76 → 28, bacamera.c 74 → 39, linear.c 57 → 57,
palquant.c 55 → 50.

## Decided

- linear.c's `uv[0]`-`uv[5]` stay subscripts. rpuvanim.h's own comment on `RpUVAnimLinearKeyFrameData` lays the
  matrix out by them (`| uv[0] uv[1] - | (right)`), so a name would be invented over the SDK's own description. The 2x2
  products in MulRecip and Add read as the matrix entries they are.
- bacamera.c's corner subscripts (0-7) stay bare. #4987's comment gives each corner's signs, and the builders'
  statements set them in that order. Names like "near, +right, -up" would be longer than the statements they're in.
- cpuext.c's inline asm keeps the original's immediates and offsets (the matching build's code). The names are only
  used in C: the shared code and the ports' branches. The model cases and Windows versions stay bare: the strings printed beside
  them name them.
- palquant.c's channel subscripts (0-3, a channel a line) and FindBestCut's channel argument stay bare, as #4987's
  comment explains. So do the image depths (4, 8, 32 bits a pixel, which aren't rwRASTERFORMAT values), 255.99f/255
  and 0xf0.
- bameshop.c keeps #4987's triangle 3s and 6 directions, the bitset's word arithmetic, the free lists' sizes and the
  tunneller's 0.001f. The bins' and adjList's heads stay cleared one subscript a line.
- The five files' notes now say `(#4452)`, so a grep finds them.
- `#define`s only, no new includes. Same bytes.
