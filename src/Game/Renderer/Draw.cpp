#include "Draw.h"
// the original's file works out Camera.h's constants at startup (8546d0, #383)
#include "../Core/Camera.h"
#include "../FrontEnd/Frontend.h"

// The number left bare in this file (#4452) is ms_fFOV's 45.0f to start with, as Android has it. Named since: the wide
// screen aspect ratios (Draw.h)
#include "../skeleton/skeleton.h"
#include "sprite2d.h"

int32 CDraw::Drawn;
int32 CDraw::NotDrawn;
UInt8 CDraw::FadeValue;
UInt8 CDraw::FadeBlue;
UInt8 CDraw::FadeGreen;
UInt8 CDraw::FadeRed;
float CDraw::ms_fAspectRatio;
float CDraw::ms_fNearClipZ;
float CDraw::ms_fFarClipZ;
float CDraw::ms_fLODDistance;
float CDraw::ms_fFOV = 45.0f;
// Android's Draw.cpp:19-22. Nothing on PC reads them, but the original's .bss has their 8 bytes at c3ef90-c3ef97,
// ahead of ms_fLODDistance (the precompiled header lays out the last defined first), which LINK 7.0 needs (#3736)
extern "C" int32 gnNumSimple;
extern "C" int32 gnNumMLO;
int32 gnNumSimple;
int32 gnNumMLO;

void CDraw::SetFOV(float fFOV)
{
#ifdef PLATFORM_LINUX
    // Android's SetFOV (Draw.cpp:26): the screen's shape widens the field eleven degrees for the whole 4:3-to-16:9
    // step (0.44444 is 16/9 - 4/3). PC's widescreen option can only say 4:3 or 16:9, so on a 20:9 phone the game
    // projected a 4:3 view across the whole raster and the world stretched; with the shape in the field, 20:9 keeps
    // it at about 92 by 50 degrees, as the mobile build does
    fFOV += (ms_fAspectRatio - DEFAULT_ASPECTRATIO) * 11.0f / 0.44444f;
#endif
    ms_fFOV = fFOV;
}

// Widescreen (#5554, always on: the user, 2026-12-10): 4:3, from which the vertical field of view is worked out,
// cutscene borders or not; the screen's extra width is GetWideScreenScale's. PC gave 16:9 with Display Setup's
// Widescreen row on (its Vert- world) and squashed the picture to 5:4 under the cutscene borders with it off. The row
// is gone (Menus.cpp); m_PrefsUseWideScreen stays in the settings (sa.ini's Widescreen), as PC's format had it, and is ignored
float CDraw::CalculateAspectRatio()
{
#ifdef PLATFORM_LINUX
    // Android's CalculateAspectRatio (Draw.cpp:33-36): the screen's own shape, not the widescreen option, which has no
    // 20:9 to say. The screen here is the raster the present blit keeps its aspect with (CameraSize sets it)
    ms_fAspectRatio = (float)RsGlobal.screenWidth / (float)RsGlobal.screenHeight;
#else
    ms_fAspectRatio = DEFAULT_ASPECTRATIO;
#endif
    return ms_fAspectRatio;
}

float CDraw::GetWideScreenScale()
{
#ifdef PLATFORM_LINUX
    // the port's widescreen is the screen's own shape in ms_fAspectRatio and the field of view (SetFOV), as
    // Android's mobile build has it; the 4:3 box's extra width is not applied a second time. HudWideScreenScale is
    // 1 with it, so the HUD keeps PC's own scale across the screen (HUD_MULT_X is the width over 640)
    return 1.0f;
#else
    if (RsGlobal.screenWidth <= 0 || RsGlobal.screenHeight <= 0)
        return 1.0f;

    return (float)RsGlobal.screenWidth / RsGlobal.screenHeight / DEFAULT_ASPECTRATIO;
#endif
}

float HudWideScreenScale()
{
    // the 2D transform is on (CSprite2d::BeginCentred43): what's drawn is laid out stretched, as PC's, and the
    // transform makes it 4:3, so nothing is narrowed twice
    if (CSprite2d::ms_bCentred43)
        return 1.0f;

    const float scale = CDraw::GetWideScreenScale();
    return scale > 1.0f ? scale : 1.0f;
}
