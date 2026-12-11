#include "Draw.h"
// the original's file works out Camera.h's constants at startup (8546d0, #383)
#include "../Core/Camera.h"
#include "../FrontEnd/Frontend.h"

// The number left bare in this file (#4452) is ms_fFOV's 45.0f to start with, as Android has it. Named since: the wide
// screen aspect ratios (Draw.h)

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

float CDraw::CalculateAspectRatio()
{
#ifdef PLATFORM_LINUX
    // Android's CalculateAspectRatio (Draw.cpp:33-36): the screen's own shape, not the widescreen option, which has no
    // 20:9 to say. The screen here is the raster the present blit keeps its aspect with (CameraSize sets it)
    ms_fAspectRatio = (float)RsGlobal.screenWidth / (float)RsGlobal.screenHeight;
#else
    if (FrontEndMenuManager.m_PrefsUseWideScreen)
    {
        // both arms are the same, but the original still reads m_WideScreenOn on this path, which only identical arms
        // give (CCamera::AvoidTheGeometry has identical arms on m_PrefsUseWideScreen, docs/symptoms 2026-11-09-0313)
        if (TheCamera.m_WideScreenOn)
            ms_fAspectRatio = WIDESCREEN_ASPECTRATIO;
        else
            ms_fAspectRatio = WIDESCREEN_ASPECTRATIO;
    }
    else
    {
        if (TheCamera.m_WideScreenOn)
            ms_fAspectRatio = WIDESCREEN_BORDERS_ASPECTRATIO;
        else
            ms_fAspectRatio = DEFAULT_ASPECTRATIO;
    }
#endif

    return ms_fAspectRatio;
}
