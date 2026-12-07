// Dear ImGui's overlay, the port's debug windows over the presented frame. Built only when
// GTASA_IMGUI is defined (the Android build: port/android/app/src/main/cpp/CMakeLists.txt
// compiles imgui_overlay.cpp and the library, and port/android/game/CMakeLists.txt defines
// GTASA_IMGUI for the two units that call these):
//
//  - window_sdl2.cpp hands every SDL event to PortImGuiProcessEvent, which queues the input
//    for the render thread and reports the ones the game must not also act on: while the
//    overlay is open it holds the mouse and the keyboard; F1 (and Escape, while it is open)
//    toggles it. PortImGuiWantsInput also zeroes DirectInput's mouse state, which the game
//    reads without events;
//  - rwmbr_gl.cpp's OS_ScreenSwapBuffers calls PortImGuiRenderFrame on the render queue's
//    thread, with the GL context current, after the game's frame was blitted to the window
//    and before the swap: the overlay's windows are drawn over it.
//
// The touch overlay (TouchControlsView) toggles it from its build tag and, while it is open,
// sends the touches as an absolute mouse. Depth holds: the functions are C so main.c's JNI
// exports can call them too.
#pragma once

#if defined(GTASA_IMGUI)

struct SDL_Window;
union SDL_Event;

#ifdef __cplusplus
extern "C" {
#endif

// The window and the GL context, from PortWindowCreateGLContext (any thread; the overlay's
// own context is made on the render thread at the first frame). A new context after the old
// one went away: called again.
void PortImGuiAttach(SDL_Window *window, void *gl_context);
// Called from the window's event pump, on the main thread. Queues the event for the next
// frame and returns non-zero when the game must not also receive it (its mouse and keyboard
// while the overlay is open). Handles the toggle keys itself.
int PortImGuiProcessEvent(const SDL_Event *event);
// On the render queue's thread, with the GL context current: processes the queued events,
// builds the windows and draws them over the presented frame. width and height are the
// window's drawable size. Does nothing while the overlay is closed.
void PortImGuiRenderFrame(int width, int height);
int PortImGuiIsOpen(void);
// true while the overlay is open: the game's mouse and keyboard are its own then
int PortImGuiWantsInput(void);
// Opens or closes it; the new state (1 open, 0 closed)
int PortImGuiToggle(void);
// The window layer is going away: the GL context is deleted after this, so the overlay's GL
// objects are left to it rather than freed through a context that is no longer current.
void PortImGuiDetach(void);

#ifdef __cplusplus
}
#endif

#endif
