# 2026-12-05: GTASA_PORT_SANITIZE, the port's sanitizer build (#4427, sanA)

**Done:** port/linux/CMakeLists.txt has `GTASA_PORT_SANITIZE` (off by default): `-fsanitize=address,undefined
-fno-sanitize=return -fsanitize-recover=address -fno-omit-frame-pointer` on everything the port compiles and links,
through `gtasa_port_flags`. docs/linux-port.md's new [Sanitizers](../linux-port.md#sanitizers) section has the build,
the run's options and what to expect.

**Learned** (the port's first sanitizer run, #4427):
- the nix shell's clang 21 has the i386 AddressSanitizer runtime, so the default i386 build takes it (checked: the
  headless null-renderer build, and the SDL2 build's GL ES 2 and Vulkan backends on llvmpipe and lavapipe on a private
  Xvfb); `ctest` passes in it;
- `-fsanitize=return` stops the run at PC's `vorbisCloseCB` (no return, as cl's eax), so it's left out;
- the GL ES 2 and Vulkan build reports every game global as an ODR violation: tools/prefix-backend.py's renamed backend
  objects each keep an `asan.module_ctor` (19 against the null build's 1), and each registers the executable's globals.
  `detect_odr_violation=0`;
- in 32 bits the GL ES 2 and Vulkan builds on software drivers reach ~2.7 GB of address space at once (the null build
  ~0.95 GB, flat over 10 minutes of driving) and lavapipe's LLVM can run out after a few minutes.

**Next:** PC's own reports are listed on #4427 and left as they are; the port's one bug the run found is #5331.

**Gates:** in the PR.
