package mu.alma.gtasa.port;

/** Keys and defaults shared by the launcher and the game activity. */
final class LauncherSettings {
    static final String PREFS = "launcher";

    static final String KEY_DIR = "game_dir";
    static final String KEY_RESOLUTION = "resolution";
    static final String KEY_FULLSCREEN = "fullscreen";
    static final String KEY_FPS = "show_fps";
    static final String KEY_RENDERER = "renderer";
    static final String KEY_CONTROLS = "show_controls";
    static final String KEY_AUDIO = "audio";
    static final String KEY_CONTROL_SCALE = "control_scale";
    static final String KEY_CONTROL_OPACITY = "control_opacity";
    static final String KEY_LOOK_SENSITIVITY = "look_sensitivity";
    static final String KEY_HAPTIC = "haptic";

    // KEY_HAPTIC: 0 the phone's own touch feedback (the system setting gates it), 1 off,
    // 2 light, 3 medium, 4 strong — TouchControlsView's HAPTIC_* values
    static final int DEFAULT_HAPTIC = 0;

    static final String DEFAULT_DIR = "/storage/emulated/0/GTA-SA";
    static final String RENDERER = "gles2";

    private LauncherSettings() {
    }
}
