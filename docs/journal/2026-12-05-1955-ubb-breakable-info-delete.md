# 2026-12-05: a breakable model's info is freed as the char array it was made as (GTA_FIXES, ubB, #4427)

A memory-safety fix of PC's own code, found by sanA's sanitizer run of the Linux port (#4427, comment 7442154497,
(b) 5). The matching builds don't define `GTA_FIXES`, so their bytes are unchanged.

**Done.** `BreakableStreamRead` (Objects/BreakObject.cpp) reads a breakable geometry's plugin data into one block made
with `new char[]`: the `BreakInfo_t` header followed by its vertex, triangle, group and texture arrays (about 10 KB for
a typical model). `BreakableDestructor` frees it with `delete pInfo`, as a single `BreakInfo_t`. That mismatch is
undefined. It's harmless as built: `BreakInfo_t` has no destructor and a `char` array has no count in front, so cl
13's runtime and the ports' (`-std=gnu++98`, no sized deallocation) both pass the same pointer to the same free. But a
C++14 build would call the sized `operator delete(void *, size_t)` with sizeof(BreakInfo_t), and an allocator that
trusts that size (tcmalloc's) would file a kilobytes block under the wrong size class. ASan reports it as an
alloc-dealloc-mismatch every time the streaming removes a breakable model, which made it the most frequent report of
the run (168 in sanA's).

Under `GTA_FIXES` it's freed with `delete[] (char *)pInfo`, matching its `new char[]`. Android's text has PC's
`delete pInfo`.

**Checked.** See the PR: sanA's scenarios on the i386 headless ASan build, PC's path against the fix.
