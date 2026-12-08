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
    // The old spinner: 0 the phone's own touch feedback, 1 off, 2–4 the fixed levels.
    // Kept only so the launcher can migrate it once; nothing writes this key now.
    static final String KEY_HAPTIC = "haptic";

    // System touch feedback on, or the vibrator driven by the two values below.
    static final String KEY_HAPTIC_SYSTEM = "haptic_system";
    // The vibrator's amplitude, 0–255, where 0 is off, and how long each tick lasts.
    static final String KEY_HAPTIC_STRENGTH = "haptic_strength";
    static final String KEY_HAPTIC_LENGTH = "haptic_length";

    static final int DEFAULT_HAPTIC_STRENGTH = 180;
    static final int DEFAULT_HAPTIC_LENGTH = 20;

    static final String DEFAULT_DIR = "/storage/emulated/0/GTA-SA";
    static final String RENDERER = "gles2";

    private LauncherSettings() {
    }
}
