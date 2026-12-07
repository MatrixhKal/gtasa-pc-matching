// Dear ImGui's overlay for the port (the Android build: GTASA_IMGUI). The game's frame is
// drawn as always; when the overlay is open, its windows are drawn over the presented frame
// in OS_ScreenSwapBuffers (rwmbr_gl.cpp), before the swap. The library and the two backends
// (SDL2's events, GL ES 2's renderer) are compiled by
// port/android/app/src/main/cpp/CMakeLists.txt.
//
// Threads: the SDL events are pulled on the main thread (MessageLoop's PortWindowPollEvent)
// and only queued here; the ImGui context, both backends, the GL calls and the drawing run on
// the render queue's thread, whose GL context is current at the swap. The queue and the open
// flag are the only state the two threads share, under the mutex and the atomics below.
#include <SDL.h>

#include <atomic>
#include <mutex>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>

#include <GLES2/gl2.h>

#include "imgui.h"
#include "backends/imgui_impl_sdl2.h"
#include "backends/imgui_impl_opengl3.h"

#include "imgui_overlay.h"
#include "platform.h"

namespace {

// The main thread's events waiting for the render thread. The input a frame can hold is far
// below this; a full queue drops the oldest event, so the newest (the pointer's position)
// always arrives.
const int EVENT_QUEUE_SIZE = 512;

SDL_Event eventQueue[EVENT_QUEUE_SIZE];
int queueHead, queueTail;  // [head, tail), modulo the size
std::mutex queueLock;

SDL_Window *overlayWindow;
void *overlayContext;
bool envRead;

std::atomic<bool> openFlag(false);

// The render thread's only: the ImGui context and both backends exist, and the overlay was
// open at the last frame (to reset ImGui's mouse when it closes with a button held).
bool initialised;
bool wasOpen;

bool demoWindow;

// The swap's rate, as PortWindowGetFps gives it, for the plot
float fpsHistory[120];
int fpsCursor;

float UiScale(int height)
{
    // ImGui's default font and sizes are for a 13 px font: the phone's panel is ~3 times
    // denser than that (1080 px of height), a desktop's about one to two
    float scale = (float)height / 360.0f;
    if (scale < 1.0f)
        scale = 1.0f;
    if (scale > 3.0f)
        scale = 3.0f;
    return scale;
}

bool FileExists(const char *path)
{
    FILE *file = fopen(path, "rb");
    if (!file)
        return false;
    fclose(file);
    return true;
}

// A font with the glyphs the game's own menus have: the phone's Roboto, a desktop's DejaVu.
// Without one, ImGui's small built-in font, scaled to the panel.
void LoadFont(float scale)
{
    static const char *candidates[] = {
#if defined(__ANDROID__)
        "/system/fonts/Roboto-Regular.ttf", "/system/fonts/NotoSans-Regular.ttf",
        "/system/fonts/RobotoCondensed-Regular.ttf", "/system/fonts/DroidSans.ttf",
#endif
        "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
        "/usr/share/fonts/truetype/liberation/LiberationSans-Regular.ttf",
        "/usr/share/fonts/TTF/DejaVuSans.ttf",
    };

    ImGuiIO &io = ImGui::GetIO();
    for (size_t i = 0; i < sizeof(candidates) / sizeof(candidates[0]); i++) {
        if (!FileExists(candidates[i]))
            continue;
        if (io.Fonts->AddFontFromFileTTF(candidates[i], 13.0f * scale))
            return;
    }
    io.Fonts->AddFontDefault();
    io.FontGlobalScale = scale;
}

bool Initialise(int height)
{
    if (initialised)
        return true;

    SDL_Window *window;
    void *context;
    {
        std::lock_guard<std::mutex> hold(queueLock);
        window = overlayWindow;
        context = overlayContext;
    }
    if (!window)
        return false;

    IMGUI_CHECKVERSION();
    ImGui::CreateContext();

    ImGuiIO &io = ImGui::GetIO();
    io.IniFilename = NULL;  // no imgui.ini beside the game's data: the windows start where they are put
    io.LogFilename = NULL;
    io.ConfigFlags |= ImGuiConfigFlags_NavEnableKeyboard;
    // the overlay is drawn on the render thread, and SDL's Android cursor calls reach the
    // Java view from there: on a touch screen nobody sees a cursor, so it is left alone
    io.ConfigFlags |= ImGuiConfigFlags_NoMouseCursorChange;

    ImGui::StyleColorsDark();
    ImGui::GetStyle().ScaleAllSizes(UiScale(height));
    LoadFont(UiScale(height));

    ImGui_ImplSDL2_InitForOpenGL(window, context);
    ImGui_ImplOpenGL3_Init("#version 100");  // GL ES 2

    initialised = true;
    return true;
}

void QueueEvent(const SDL_Event &event)
{
    std::lock_guard<std::mutex> hold(queueLock);
    int count = (queueTail - queueHead + EVENT_QUEUE_SIZE) % EVENT_QUEUE_SIZE;
    if (count == EVENT_QUEUE_SIZE - 1)
        queueHead = (queueHead + 1) % EVENT_QUEUE_SIZE;
    eventQueue[queueTail] = event;
    queueTail = (queueTail + 1) % EVENT_QUEUE_SIZE;
}

void ClearQueue()
{
    std::lock_guard<std::mutex> hold(queueLock);
    queueHead = queueTail = 0;
}

bool IsInputEvent(const SDL_Event &event)
{
    switch (event.type) {
    case SDL_KEYDOWN:
    case SDL_KEYUP:
    case SDL_TEXTINPUT:
    case SDL_MOUSEMOTION:
    case SDL_MOUSEBUTTONDOWN:
    case SDL_MOUSEBUTTONUP:
    case SDL_MOUSEWHEEL:
    case SDL_FINGERDOWN:
    case SDL_FINGERUP:
    case SDL_FINGERMOTION:
        return true;
    default:
        return false;
    }
}

void DrawWindows(int width, int height, float scale)
{
    static bool visible = true;
    visible = true;  // the overlay opens again with its window shown

    // the swap's rate, a frame per sample
    fpsHistory[fpsCursor] = (float)PortWindowGetFps();
    fpsCursor = (fpsCursor + 1) % IM_ARRAYSIZE(fpsHistory);
    float top = 60.0f;
    for (int i = 0; i < IM_ARRAYSIZE(fpsHistory); i++)
        if (fpsHistory[i] > top)
            top = fpsHistory[i];

    ImGui::SetNextWindowPos(ImVec2(16.0f * scale, 48.0f * scale), ImGuiCond_FirstUseEver);
    ImGui::SetNextWindowSize(ImVec2((float)width * 0.55f, 0.0f), ImGuiCond_FirstUseEver);
    if (ImGui::Begin("GTA San Andreas - port", &visible, ImGuiWindowFlags_NoCollapse)) {
        ImGui::Text("%u FPS", PortWindowGetFps());
        ImGui::SameLine();
        ImGui::TextDisabled("| %d x %d drawable", width, height);
        ImGui::PlotLines("##swap_rate", fpsHistory, IM_ARRAYSIZE(fpsHistory), fpsCursor, "the swap, last frames", 0.0f,
                         top * 1.1f, ImVec2(0.0f, 50.0f * scale));
        ImGui::Separator();
        ImGui::TextDisabled("Renderer: %s", (const char *)glGetString(GL_RENDERER));
        ImGui::TextDisabled("The game's mouse and keyboard are the overlay's while it is open.");
        ImGui::Separator();
        ImGui::Checkbox("Dear ImGui demo (every widget)", &demoWindow);
        if (ImGui::Button("Close"))
            visible = false;
        ImGui::SameLine();
        ImGui::TextDisabled("or F1, or a tap on the build tag");
    }
    ImGui::End();

    if (demoWindow)
        ImGui::ShowDemoWindow(&demoWindow);
    if (!visible)
        PortImGuiToggle();
}

}  // namespace

extern "C" void PortImGuiAttach(SDL_Window *window, void *gl_context)
{
    std::lock_guard<std::mutex> hold(queueLock);
    overlayWindow = window;
    overlayContext = gl_context;
    if (!envRead) {
        envRead = true;
        // $GTASA_IMGUI=1: open at the first frame, for a run that starts without a touch
        const char *value = getenv("GTASA_IMGUI");
        if (value && *value && strcmp(value, "0") != 0)
            openFlag.store(true);
    }
}

extern "C" int PortImGuiProcessEvent(const SDL_Event *event)
{
    if (!event)
        return 0;

    if (event->type == SDL_KEYDOWN && !event->key.repeat) {
        if (event->key.keysym.sym == SDLK_F1) {
            PortImGuiToggle();
            return 1;
        }
        if (event->key.keysym.sym == SDLK_ESCAPE && PortImGuiIsOpen()) {
            PortImGuiToggle();
            return 1;
        }
    }

    if (!PortImGuiIsOpen())
        return 0;

    QueueEvent(*event);
    return IsInputEvent(*event) ? 1 : 0;
}

extern "C" void PortImGuiRenderFrame(int width, int height)
{
    if (!PortImGuiIsOpen()) {
        if (wasOpen && initialised) {
            // a button the closing tap left held, or a key, must not be down at the next
            // open: ImGui applies these with its next frame
            ImGuiIO &io = ImGui::GetIO();
            for (int button = 0; button < 5; button++)
                io.AddMouseButtonEvent(button, false);
            io.AddMousePosEvent(-FLT_MAX, -FLT_MAX);
        }
        wasOpen = false;
        return;
    }

    if (!Initialise(height))
        return;
    wasOpen = true;

    if (width <= 0 || height <= 0)
        return;

    for (;;) {
        SDL_Event event;
        {
            std::lock_guard<std::mutex> hold(queueLock);
            if (queueHead == queueTail)
                break;
            event = eventQueue[queueHead];
            queueHead = (queueHead + 1) % EVENT_QUEUE_SIZE;
        }
        ImGui_ImplSDL2_ProcessEvent(&event);
    }

    ImGui_ImplOpenGL3_NewFrame();
    ImGui_ImplSDL2_NewFrame();

    // the window the game draws its frame into, in pixels: not SDL's window size, which is
    // the mode's on a desktop
    ImGuiIO &io = ImGui::GetIO();
    io.DisplaySize = ImVec2((float)width, (float)height);
    io.DisplayFramebufferScale = ImVec2(1.0f, 1.0f);

    ImGui::NewFrame();
    DrawWindows(width, height, UiScale(height));
    ImGui::Render();

    glViewport(0, 0, width, height);
    ImGui_ImplOpenGL3_RenderDrawData(ImGui::GetDrawData());
}

extern "C" int PortImGuiIsOpen(void) { return openFlag.load() ? 1 : 0; }

extern "C" int PortImGuiWantsInput(void) { return PortImGuiIsOpen(); }

extern "C" int PortImGuiToggle(void)
{
    bool open = !openFlag.load();
    openFlag.store(open);
    if (!open)
        ClearQueue();
    return open ? 1 : 0;
}

extern "C" void PortImGuiDetach(void)
{
    std::lock_guard<std::mutex> hold(queueLock);
    overlayWindow = NULL;
    overlayContext = NULL;
    // The context is being deleted: its GL objects die with it. ImGui's own state and the
    // backends' are left alone (freed by the process ending), so nothing GL is called after
    // the context is gone.
    queueHead = queueTail = 0;
}
