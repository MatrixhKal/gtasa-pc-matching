package mu.alma.gtasa.port;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Color;
import android.graphics.LightingColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.Build;
import android.os.SystemClock;
import android.os.VibrationAttributes;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;
import android.util.Log;
import android.view.Display;
import android.view.HapticFeedbackConstants;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;

import org.libsdl.app.SDLActivity;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The on-screen controls, drawn over SDL's surface and driving the PC game.
 *
 * The port attaches a virtual SDL game controller at start ("Phone Controls"), so GTA San
 * Andreas runs in its console (joypad) mode even with no controller in the phone. This view
 * feeds that controller:
 *
 *  - the left stick is the pad's left stick (analog movement; the value is scaled by where
 *    the thumb is, so a small push walks and a full push sprints). It is drawn as a ring with
 *    a knob, the Android HUD's "hud_circle" and "hud_analognub" when those images exist,
 *  - there is no drawn right stick: dragging a finger anywhere on the right part of the
 *    screen turns the camera, like a regular Android game. The drag is sent to the game as
 *    relative mouse motion, the input its third-person camera reads on foot and in a vehicle,
 *  - the buttons are the game's own functions on the virtual pad, with the Android HUD's
 *    texture names (see the table in the constructor and the names in loadTextures). On foot:
 *    fire (Circle), sprint (Cross), jump (Square), enter a vehicle
 *    (Triangle), aim (R1, a toggle), the weapon rocker (L2 and R2 on one button: drag left or
 *    right), phone (L1), duck (L3), camera (Select), pause (Start) and look behind (R3). In a
 *    vehicle: accelerate (Cross), brake (Square), fire (Circle), get out (Triangle), handbrake
 *    (R1), horn (L3), the same rocker to look left and right (the turret in the tank), camera,
 *    pause and look behind,
 *  - in the front-end the stick walks the menus with the d-pad, fire is OK (Enter) and
 *    get-out is Back (Escape). In play, Start pauses and R3 looks behind; the Android HUD
 *    has no widget for either, so they are plain buttons,
 *  - the player can change any texture (and move any button) in controls/buttons.cfg without
 *    touching the code.
 *
 * Because it is the same virtual controller, the game's own Controller Setup menu still
 * works. A new touch, a lost pointer, the activity pausing, losing focus or being hidden all
 * release every button and centre every stick, so a missed ACTION_UP can't leave CJ walking.
 *
 * The pad is only on screen while the game or its front-end is: the loading screens have no
 * buttons, and the logo and intro movies or a cutscene show a single SKIP button (the
 * virtual pad's Cross) so the scene is not covered.
 *
 * Custom looks: PNG files in a folder the player chooses (the game folder's "controls"),
 * named after the Android version's textures, replace the drawn buttons. Anything without a
 * file keeps the default look. See loadTextures.
 */
public class TouchControlsView extends View {

    // SDL_GameControllerAxis: the pads a game controller has
    private static final int AXIS_LEFT_X = 0, AXIS_LEFT_Y = 1, AXIS_RIGHT_X = 2, AXIS_RIGHT_Y = 3;
    private static final int AXIS_TRIGGER_LEFT = 4, AXIS_TRIGGER_RIGHT = 5;

    // SDL_GameControllerButton: the buttons a game controller has
    private static final int PAD_A = 0, PAD_B = 1, PAD_X = 2, PAD_Y = 3;
    private static final int PAD_BACK = 4, PAD_START = 6, PAD_LEFT_STICK = 7, PAD_RIGHT_STICK = 8;
    private static final int PAD_LEFT_SHOULDER = 9, PAD_RIGHT_SHOULDER = 10;

    // SDL's virtual pad keeps a released trigger at the bottom of its travel (-32768); 0 is
    // the middle. The game treats the middle of the travel as a press, and both triggers
    // held at once mean "look behind" in a vehicle, so a release must go all the way down.
    private static final int TRIGGER_RELEASED = -32768;
    private static final int TRIGGER_PRESSED = 32767;

    // the shortest a rocker side stays held: a press that lifts inside one game frame would
    // otherwise never be read (50 ms is more than a frame at 30 and 60 fps)
    private static final long ROCKER_MIN_HOLD_MS = 50;

    // The port's window code (window_sdl2.cpp, controllerButtons) numbers the virtual pad's
    // buttons the way a PlayStation 2 pad on a USB adapter numbers DirectInput's, which is what
    // the game's default joypad configuration (ControllerConfig.cpp's
    // InitDefaultControlConfigJoyPad) is written for: A is Cross, B is Circle, X is Square,
    // Y is Triangle, LB is L1, RB is R1, BACK is Select, L3 and R3 are the stick clicks,
    // START is Start. The virtual pad has no special vendor/product, so the game takes the
    // generic branch of that configuration: Circle fires, Cross sprints and accelerates,
    // Square jumps and brakes, Triangle enters and exits. So on foot B fires, A sprints, X
    // jumps, Y enters and exits a vehicle, R1 aims, L1 answers the phone, L2 and R2 cycle
    // weapons, Select changes the camera, L3 ducks and R3 looks behind; in a vehicle B fires,
    // A accelerates, X brakes, Y gets out, R1 is the handbrake, L3 the horn, L2 and R2 look
    // left and right. Start has no joypad binding: it is sent as the keyboard's pause.
    private static final float STICK_DEAD = 0.30f;   // the game's own pad dead zone
    private static final float MENU_ON = 0.34f;
    private static final float MENU_OFF = 0.22f;

    // touch look: mouse counts sent per pixel of drag, before the launcher's slider. The game
    // scales them again (field of view and its mouse sensitivity). Negative inverts an axis.
    private static final float LOOK_GAIN_X = 1.0f;
    private static final float LOOK_GAIN_Y = 1.0f;

    private static final String TAG = "TouchControls";
    private static final String LAYOUT_FILE = "buttons.cfg";

    // the three looks a button can have, as in the Android HUD
    private static final int STATE_FOOT = 0, STATE_VEHICLE = 1, STATE_MENU = 2;

    // The attack button's texture per weapon group, in the order platform/osw_linux.cpp's
    // PadAttackIcon() numbers them (the mobile build's WidgetButtonAttack.cpp).
    private static final String[] ATTACK_TEXTURES = {
            "shoot",            // 0: firearms and anything not named below
            "punch",            // 1: fists, parachute
            "hud_throw",        // 2: grenade, molotov, satchel charge
            "hud_chainsaw",     // 3
            "hud_knife|knife",  // 4
            "hud_bat",          // 5
            "hud_detonator",    // 6
            "hud_spraycan",     // 7
            "hud_teargas",      // 8
            "hud_extinguisher", // 9
            "brassknuckle",     // 10
            "flamethrower",     // 11
            "shovel",           // 12
            "goggles",          // 13: night vision, infrared
            "hud_dildo1",       // 14
            "hud_dildo2",       // 15
            "hud_flowers",      // 16
            "hud_cane",         // 17
            "hud_poolcue",      // 18
            "hud_golfclub",     // 19
            "hud_katana",       // 20
            "hud_nightstick",   // 21
    };

    // The enter/exit button's texture per vehicle, in the order platform/osw_linux.cpp's
    // PadVehicleIcon() numbers them (the mobile build's WidgetButtonEnterCar.cpp).
    private static final String[] VEHICLE_TEXTURES = {
            "hud_car",          // 0: on foot, or a car
            "hud_drop_jetpack", // 1: flying the jetpack
            "hud_boat",         // 2: boats, and the Vortex hovercraft
            "hud_monstertruck", // 3
            "hud_bike",         // 4: bikes and quadbikes
            "hud_chopper",      // 5: helicopters
            "hud_plane",        // 6
            "hud_train",        // 7
            "hud_bicycle",      // 8: the BMX
            "hud_trailer",      // 9
    };

    // a held button is tinted pale green (CWidgetButton::Update: 153, 204, 153)
    private static final ColorFilter PRESSED_TINT = new LightingColorFilter(0xFF99CC99, 0);
    // custom images are shrunk (by powers of two) until their longest side is at most this
    private static final int TEXTURE_MAX_SIZE = 512;

    private static final int FORWARD = 0, BACK = 1, LEFT = 2, RIGHT = 3;
    private static final int[][] MENU_KEYS = {
            {KeyEvent.KEYCODE_DPAD_UP},
            {KeyEvent.KEYCODE_DPAD_DOWN},
            {KeyEvent.KEYCODE_DPAD_LEFT},
            {KeyEvent.KEYCODE_DPAD_RIGHT},
    };

    private static final class Control {
        final String id;           // its name in buttons.cfg
        final int padButton;       // -1 for a trigger axis
        final int triggerAxis;     // -1 for a button
        final int menuKey;         // 0: not used in the front-end
        final boolean pill;        // Start is a rounded bar

        // position and radius per state, as fractions of the screen: the original HUD puts
        // a widget in a different place in each state (the brake is not where the jump is)
        final float[] nx = new float[3];
        final float[] ny = new float[3];
        final float[] nr = new float[3];
        final float[] x = new float[3];
        final float[] y = new float[3];
        final float[] r = new float[3];

        // what it is in each state: the Android texture it is made of, a second texture laid
        // over it, and the text of the default look. Not shown if unset.
        final boolean[] shown = new boolean[3];
        final String[] base = new String[3];
        final String[] icon = new String[3];
        final String[] text = new String[3];

        boolean alwaysKey;          // a front-end key in play too (the pause button)
        boolean dynamicFoot;        // its foot texture follows the game: the weapon, the water...
        boolean dynamicVehicle;     // its vehicle texture follows the vehicle (enter/exit)
        boolean toggle;             // a tap switches it on, the next tap off (lock-on)
        boolean latched;            // a toggle that is on
        boolean rocker;             // a drag holds L2 or R2: the weapon rocker

        int pointerId = -1;
        boolean pressed;

        Control(String id, int padButton, int triggerAxis, int menuKey, float nx, float ny, float nr,
                boolean pill) {
            this.id = id;
            this.padButton = padButton;
            this.triggerAxis = triggerAxis;
            this.menuKey = menuKey;
            this.pill = pill;
            for (int state = 0; state < 3; state++) {
                this.nx[state] = nx;
                this.ny[state] = ny;
                this.nr[state] = nr;
            }
        }

        private Control state(int state, String base, String icon, String text) {
            this.shown[state] = true;
            this.base[state] = base;
            this.icon[state] = icon;
            this.text[state] = text;
            return this;
        }

        Control foot(String base, String icon, String text) {
            return state(STATE_FOOT, base, icon, text);
        }

        Control vehicle(String base, String icon, String text) {
            return state(STATE_VEHICLE, base, icon, text);
        }

        Control menu(String base, String icon, String text) {
            return state(STATE_MENU, base, icon, text);
        }

        /** Where the control sits in one state; the other states keep their own places. */
        Control pos(int state, float nx, float ny, float nr) {
            this.nx[state] = nx;
            this.ny[state] = ny;
            this.nr[state] = nr;
            return this;
        }

        /** The weapon rocker: a horizontal drag holds L2 or R2, with no button of its own. */
        Control rocker() {
            this.rocker = true;
            return this;
        }
    }

    private final float scale;
    private final float opacity;
    private final float lookSensitivity;
    private final boolean systemHaptic;
    private final int hapticStrength;
    private final int hapticLengthMs;
    private final Vibrator vibrator;
    private final File hapticLog;
    private boolean hapticLogged;

    private final List<Control> controls = new ArrayList<Control>();
    private Control attackControl;
    private Control sprintControl;
    private Control enterControl;
    private Control weaponControl;
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint border = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF pillRect = new RectF();
    private final Paint texturePaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final RectF textureRect = new RectF();
    private final Path arrowPath = new Path();

    // the player's own images by lowercase texture name (and name_pressed), loaded in the
    // background; a name that is not here is drawn in the default look
    private final Map<String, Bitmap> images = new ConcurrentHashMap<String, Bitmap>();

    // the left stick: it appears where the thumb lands (the ring can be clipped at the
    // screen's edge, but its centre stays under the thumb, so a touch at the edge is not
    // already a push)
    private float stickX, stickY, stickRadius, knobX, knobY;
    private float stickHomeX, stickHomeY;
    private float stickOriginX, stickOriginY;
    private int stickPointer = -1;
    private int leftAxisX, leftAxisY;
    private final boolean[] directionHeld = new boolean[4];

    // touch look: the finger that is dragging the camera and where it was at its last event
    private int lookPointer = -1;
    private float lookLastX, lookLastY;
    private float lookRemX, lookRemY;   // the fraction of a mouse count not sent yet
    private int rightAxisX, rightAxisY;

    private int leftTrigger = TRIGGER_RELEASED, rightTrigger = TRIGGER_RELEASED;

    // the weapon rocker: the finger dragging it, where that finger landed, and the side it
    // holds (-1 L2, 1 R2, 0 neither). The side is held while the finger stays past the
    // threshold, so the vehicle's look keeps looking and the weapon cycle fires once.
    private int rockerPointer = -1;
    private float rockerAnchorX;
    private int rockerSide;
    private long rockerSideAt;
    private int rockerGeneration;

    private boolean inVehicle;
    private boolean frontend;

    // The game (or one of its movies) is on screen, and only a skip is useful because a
    // movie or a cutscene is playing. The first hides the pad; the second leaves only the
    // skip button. Both start false: the view asks for the game's last state when it
    // attaches, and before the game's first frame there is nothing to show, so the pad never
    // flashes over the splash.
    private boolean active;
    private boolean skipOnly;

    // Dear ImGui's debug overlay (native, platform/imgui_overlay.cpp): the build tag opens
    // it. While it is open the touches are its absolute mouse and the pad is not drawn; the
    // poll follows it when its own X or Close button ends it.
    private boolean imguiOpen;
    private int imguiPointer = -1;
    private final Runnable imguiPoll = new Runnable() {
        @Override
        public void run() {
            if (!imguiOpen)
                return;
            imguiOpen = nativeImGuiActive();
            if (!imguiOpen)
                releaseAll();
            invalidate();
            if (imguiOpen)
                postDelayed(this, 250);
        }
    };

    // ---- the layout editor -----------------------------------------------
    // The folder buttons.cfg lives in (null when the game has no controls folder), the
    // built-in positions for RESET, and the finger that is moving or sizing a button.
    private final File layoutDir;
    private float[][] defaultX, defaultY, defaultR;
    private boolean editing;
    private int editState = STATE_FOOT;
    private Control editControl;
    private boolean editResize;
    private int editPointer = -1;
    private float editGrabX, editGrabY;
    private final RectF chipRect = new RectF();
    private final RectF[] editBarRects = {new RectF(), new RectF(), new RectF(), new RectF()};
    private final Paint editPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private String editNote;
    private long editNoteUntil;

    /** Drawn on the overlay so a screenshot tells this build from an older one. */
    private static final String BUILD_TAG = "ANDROID HUD 1.4.2";
    // the display's rate beside the tag: a 60 fps game on a 90 Hz panel is held for one refresh and then two, which a
    // camera move shows. Read once a second, not every frame.
    private long rateCheckedAt;
    private int displayHz;

    // The launcher's haptic setting: the phone's own touch feedback, which the system
    // setting gates, or the vibrator driven with the sliders' strength and length. The
    // direct path is what a phone whose own tick is too soft is tuned with.
    public TouchControlsView(Context context, float scale, float opacity, float lookSensitivity) {
        this(context, scale, opacity, lookSensitivity, null, true,
                LauncherSettings.DEFAULT_HAPTIC_STRENGTH, LauncherSettings.DEFAULT_HAPTIC_LENGTH);
    }

    /**
     * @param textureDir the folder with the player's own button images (PNG), or null for none
     */
    public TouchControlsView(Context context, float scale, float opacity, float lookSensitivity,
                             File textureDir) {
        this(context, scale, opacity, lookSensitivity, textureDir, true,
                LauncherSettings.DEFAULT_HAPTIC_STRENGTH, LauncherSettings.DEFAULT_HAPTIC_LENGTH);
    }

    /**
     * @param textureDir     the folder with the player's own button images (PNG), or null
     * @param systemHaptic   the phone's own touch feedback instead of the vibrator
     * @param hapticStrength the vibrator's amplitude, 0–255, where 0 is off
     * @param hapticLengthMs how long each tick lasts
     */
    public TouchControlsView(Context context, float scale, float opacity, float lookSensitivity,
                             File textureDir, boolean systemHaptic, int hapticStrength,
                             int hapticLengthMs) {
        super(context);
        this.scale = scale;
        this.opacity = opacity;
        this.lookSensitivity = lookSensitivity;
        this.layoutDir = textureDir;
        this.systemHaptic = systemHaptic;
        this.hapticStrength = Math.max(0, Math.min(255, hapticStrength));
        this.hapticLengthMs = Math.max(1, Math.min(500, hapticLengthMs));
        this.vibrator = systemHaptic || this.hapticStrength == 0 ? null : defaultVibrator(context);
        File gameDir = textureDir != null ? textureDir.getParentFile() : null;
        this.hapticLog = gameDir != null ? new File(gameDir, "haptic.log") : null;

        setClickable(true);
        setFocusable(false);

        // The buttons of the game's joypad configuration, on the virtual controller's buttons,
        // with the texture each one has in the Android HUD (see buttons.cfg to change any of
        // them). A button that has no name in a state is not shown there. Widgets that share a
        // place are separate controls, one per state, so each is pressed through the pad button
        // its action is on: on foot the big button fires, in a vehicle it accelerates.

        // The original Android HUD's layout, from TouchDefaultPhoneWidescreen.cfg: its
        // 640x448 coordinates as fractions (x/640, y/448), and its SCALE_* sizes (with the
        // widescreen 0.85 factor) as radii over 448. On foot the right column is the phone,
        // enter, fire and sprint; in a vehicle it is the camera, horn, exit, handbrake, fire,
        // gas and brake. The buttons the original has no widget for (jump, aim, duck, the
        // weapon triggers, camera on foot, pause, look behind) keep this HUD's positions, and
        // the front-end keeps its own: the PC menus are not the mobile front-end.

        // lower right, the big button: fire on foot (its icon follows the weapon: fists, a
        // firearm, a melee weapon...), accelerate in a vehicle, OK in a menu
        attackControl = add("attack", PAD_B, -1, KeyEvent.KEYCODE_ENTER, 0.9484f, 0.6920f, 0.0455f, false)
                .foot("punch", null, "FIRE")
                .menu("hud_check", null, "OK")
                .pos(STATE_MENU, 0.8850f, 0.7350f, 0.0880f);
        attackControl.dynamicFoot = true;
        add("accelerate", PAD_A, -1, 0, 0.9406f, 0.8482f, 0.0550f, false)
                .vehicle("accelerate", null, "GAS");

        // inner right: run on foot (the icon turns to hud_swim in the water), fire the drive-by
        // in a vehicle
        sprintControl = add("sprint", PAD_A, -1, 0, 0.9422f, 0.8504f, 0.0550f, false)
                .foot("sprint", null, "RUN");
        sprintControl.dynamicFoot = true;
        add("carfire", PAD_B, -1, 0, 0.8656f, 0.6920f, 0.0455f, false)
                .vehicle("shoot", null, "FIRE");

        // jump on foot, brake in a vehicle: the same place, left of sprint (where the original
        // puts the brake)
        add("jump", PAD_X, -1, 0, 0.8453f, 0.8504f, 0.0550f, false)
                .foot("hud_crouch|crouch", null, "JUMP")
                .vehicle("brake", null, "BRAKE");

        // get into a vehicle or out of it; back in a menu. The icon is the one the game
        // reports: hud_car, hud_bike, hud_boat, hud_plane, hud_drop_jetpack...
        enterControl = add("enter", PAD_Y, -1, KeyEvent.KEYCODE_ESCAPE, 0.9484f, 0.5491f, 0.0455f, false)
                .foot("hud_car", null, "ENTER")
                .vehicle("hud_car", null, "EXIT")
                .menu("menu_back", null, "BACK")
                .pos(STATE_MENU, 0.8850f, 0.4700f, 0.0620f);
        enterControl.dynamicFoot = true;
        enterControl.dynamicVehicle = true;

        // lock on (a toggle: one tap holds R1 down and the next lets go, as on Android) on
        // foot, the handbrake in a vehicle
        Control aim = add("aim", PAD_RIGHT_SHOULDER, -1, 0, 0.8656f, 0.6920f, 0.0455f, false)
                .foot("hud_lockon", null, "AIM");
        aim.toggle = true;
        add("handbrake", PAD_RIGHT_SHOULDER, -1, 0, 0.9484f, 0.6920f, 0.0455f, false)
                .vehicle("handbrake", null, "E-BRAKE");

        // the weapon rocker: one control where the pad had two. Drag left or right of where
        // the thumb lands to hold L2 or R2 — cycle weapons on foot, look left and right in a
        // vehicle (the turret in the tank). The arrows on its ends show the two directions,
        // and the finger can cross the middle to change sides without lifting.
        weaponControl = add("weapon", -1, -1, 0, 0.9250f, 0.2050f, 0.0500f, true)
                .foot(null, null, "WEAPON")
                .vehicle(null, null, "LOOK")
                .rocker();

        // the phone on foot
        add("phone", PAD_LEFT_SHOULDER, -1, 0, 0.9469f, 0.4063f, 0.0455f, false)
                .foot("hud_Cellphone", null, "PHONE");

        // pressing the left stick: duck on foot, the horn in a vehicle
        add("duck", PAD_LEFT_STICK, -1, 0, 0.6000f, 0.8850f, 0.0500f, false)
                .foot("hud_crouch", null, "DUCK")
                .vehicle("horn", null, "HORN")
                .pos(STATE_VEHICLE, 0.9594f, 0.4263f, 0.0323f);

        // the middle: change the camera, and pause (the Android HUD has no widget for
        // either, so both are plain buttons; the front-end's Back is the enter button)
        add("camera", PAD_BACK, -1, 0, 0.4400f, 0.0850f, 0.0400f, false)
                .foot("cam-toggle", null, "CAM")
                .vehicle("cam-toggle", null, "CAM")
                .pos(STATE_VEHICLE, 0.9578f, 0.3192f, 0.0323f);
        Control start = add("start", PAD_START, -1, KeyEvent.KEYCODE_ESCAPE, 0.5600f, 0.0850f, 0.0340f, true)
                .foot(null, null, "START")
                .vehicle(null, null, "START");
        start.alwaysKey = true;

        // pressing the right stick looks behind (there is no widget texture for it)
        add("lookback", PAD_RIGHT_STICK, -1, 0, 0.7000f, 0.9400f, 0.0360f, false)
                .foot(null, null, "LOOK")
                .vehicle(null, null, "LOOK");

        // the player's changes to the above, before the images are looked for
        // (the positions as built are the editor's RESET)
        defaultX = new float[controls.size()][3];
        defaultY = new float[controls.size()][3];
        defaultR = new float[controls.size()][3];
        for (int i = 0; i < controls.size(); i++) {
            Control c = controls.get(i);
            for (int state = 0; state < 3; state++) {
                defaultX[i][state] = c.nx[state];
                defaultY[i][state] = c.ny[state];
                defaultR[i][state] = c.nr[state];
            }
        }
        if (textureDir != null)
            applyLayoutFile(new File(textureDir, LAYOUT_FILE));

        labelPaint.setTextAlign(Paint.Align.CENTER);
        labelPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));

        loadTextures(textureDir);
    }

    private Control add(String id, int padButton, int triggerAxis, int menuKey, float nx, float ny,
                        float nr, boolean pill) {
        Control control = new Control(id, padButton, triggerAxis, menuKey, nx, ny, nr, pill);
        controls.add(control);
        return control;
    }

    /**
     * Reads the player's controls/buttons.cfg, if there is one. One setting per line, "#"
     * starts a comment:
     *
     *   attack.foot = shoot              the texture of a button in a state (foot, vehicle, menu)
     *   sprint.foot = hud_circle + sprint  a texture with a second one laid over it
     *   phone.foot = none                not shown in that state
     *   attack.pos = 0.9484 0.6920 0.0455  centre x, centre y and radius, as fractions of the
     *                                    screen's width, height and height, in every state
     *   attack.menu.pos = 0.885 0.735 0.088  the same place, in one state only (a later
     *                                    attack.pos applies to all three, so the state lines
     *                                    come after it)
     *
     * Without an attack.foot line the attack button follows the player's weapon (punch for
     * fists, shoot for a firearm, and so on), the sprint button turns to hud_swim in the
     * water, and the enter/exit button follows the vehicle (hud_bike, hud_boat, hud_plane...).
     *
     * A texture name may list alternatives with "|" (the first that has a file is used).
     * The buttons are attack, accelerate, sprint, carfire, jump, enter, aim, handbrake,
     * weapon (the L2/R2 rocker), phone, duck, camera, start and lookback. A weaponprev or
     * weaponnext line in an old buttons.cfg is ignored: the two are one control now.
     *
     * The EDIT chip at the bottom left opens a layout editor: drag a button to move it, drag
     * the square at its top right to size it, SAVE writes the pos lines here. The state
     * button switches between on foot, vehicle and menu, and RESET puts back the built-in
     * positions. A malformed line is logged and skipped; the rest of the file still applies.
     */
    private void applyLayoutFile(File file) {
        if (!file.isFile())
            return;
        BufferedReader reader = null;
        try {
            reader = new BufferedReader(new FileReader(file));
            String line;
            while ((line = reader.readLine()) != null) {
                try {
                    applyLayoutLine(line);
                } catch (Exception e) {
                    // a typo costs only its line: the rest of the file still applies
                    Log.w(TAG, LAYOUT_FILE + ": bad line \"" + line + "\": " + e);
                }
            }
        } catch (Exception e) {
            Log.w(TAG, "could not read " + file.getName() + ": " + e);
        } finally {
            if (reader != null) {
                try {
                    reader.close();
                } catch (Exception ignored) {
                    // nothing to do
                }
            }
        }
    }

    /** One setting of buttons.cfg; a malformed line throws and is skipped by the caller. */
    private void applyLayoutLine(String line) {
        int hash = line.indexOf('#');
        if (hash != -1)
            line = line.substring(0, hash);
        int equals = line.indexOf('=');
        if (equals == -1)
            return;
        String key = line.substring(0, equals).trim().toLowerCase(Locale.ROOT);
        String value = line.substring(equals + 1).trim();
        String[] parts = key.split("\\.");
        Control c = null;
        for (Control candidate : controls) {
            if (candidate.id.equals(parts[0]))
                c = candidate;
        }
        if (c == null) {
            Log.w(TAG, LAYOUT_FILE + ": unknown setting " + key);
            return;
        }
        // "attack.foot", "attack.vehicle", "attack.menu": a texture, or "none";
        // "attack.pos": a place in every state; "attack.menu.pos": a place in one
        if (parts[parts.length - 1].equals("pos")) {
            int state = parts.length == 2 ? -2 : parts.length == 3 ? stateOf(parts[1]) : -1;
            if (state == -1) {
                Log.w(TAG, LAYOUT_FILE + ": unknown setting " + key);
                return;
            }
            String[] numbers = value.split("\\s+");
            float nx = Float.parseFloat(numbers[0]);
            float ny = Float.parseFloat(numbers[1]);
            float nr = Float.parseFloat(numbers[2]);
            for (int s = 0; s < 3; s++) {
                if (state == -2 || state == s) {
                    c.nx[s] = nx;
                    c.ny[s] = ny;
                    c.nr[s] = nr;
                }
            }
        } else if (parts.length == 2) {
            int state = stateOf(parts[1]);
            if (state == -1) {
                Log.w(TAG, LAYOUT_FILE + ": unknown setting " + key);
                return;
            }
            if (value.equalsIgnoreCase("none")) {
                c.shown[state] = false;
                if (state == STATE_FOOT)
                    c.dynamicFoot = false;
                else if (state == STATE_VEHICLE)
                    c.dynamicVehicle = false;
            } else {
                String[] names = value.split("\\+");
                c.shown[state] = true;
                c.base[state] = names[0].trim();
                c.icon[state] = names.length > 1 ? names[1].trim() : null;
                if (state == STATE_FOOT)
                    c.dynamicFoot = false;   // a fixed icon: the game no longer changes it
                else if (state == STATE_VEHICLE)
                    c.dynamicVehicle = false;
                if (c.text[state] == null)
                    c.text[state] = c.id.toUpperCase(Locale.ROOT);
            }
        } else {
            Log.w(TAG, LAYOUT_FILE + ": unknown setting " + key);
        }
    }

    private static native void nativePadAxis(int axis, int value);

    private static native void nativePadButton(int button, boolean down);

    // The pad state the game last reported (main.c's export on osw_linux.cpp's gVirtualPadState),
    // for a view that has just attached: the game only sends changes, so a recreated activity
    // would otherwise wait for the next one. -1 before the game's first frame.
    private static native int nativePadState();

    // Dear ImGui's overlay (main.c's JNI exports on platform/imgui_overlay.cpp): whether it
    // is open, and the toggle, which returns the new state
    private static native boolean nativeImGuiActive();

    private static native boolean nativeImGuiToggle();

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        // The game sends a state only when it changes. A view that attaches after the last
        // change (the activity recreated, the game already running) asks for it instead of
        // drawing the wrong pad until the player moves.
        try {
            int state = nativePadState();
            if (state >= 0)
                setGameState(state);
        } catch (UnsatisfiedLinkError e) {
            Log.w(TAG, "no pad state yet: " + e);
        }
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        float unit = Math.min(w, h);

        stickRadius = unit * 0.140f * scale;
        stickHomeX = w * 0.165f;
        stickHomeY = h * 0.725f;
        if (stickPointer == -1) {
            stickX = stickHomeX;
            stickY = stickHomeY;
            knobX = stickX;
            knobY = stickY;
        }

        layoutControls(w, h);

        // the editor's chip sits above the build tag, and its bar takes the tag's line
        float tagSize = Math.max(16f, w * 0.020f);
        float chipH = Math.max(40f, tagSize * 1.2f);
        float chipW = Math.max(tagSize * 2.4f, chipH * 1.8f);
        chipRect.set(w * 0.022f, h * 0.985f - tagSize * 1.25f - chipH,
                w * 0.022f + chipW, h * 0.985f - tagSize * 1.25f);
        float barW = Math.min(w * 0.125f, chipH * 3.1f);
        float barH = chipH;
        float barY = h * 0.985f - barH * 0.55f;
        float gap = Math.max(4f, w * 0.010f);
        for (int i = 0; i < editBarRects.length; i++) {
            float left = w * 0.022f + i * (barW + gap);
            editBarRects[i].set(left, barY - barH * 0.5f, left + barW, barY + barH * 0.5f);
        }
    }

    /** Places every button from its fractions: the size change and the editor's RESET both use it. */
    private void layoutControls(int w, int h) {
        float unit = Math.min(w, h);
        for (Control c : controls) {
            for (int state = 0; state < 3; state++) {
                c.x[state] = w * c.nx[state];
                c.y[state] = h * c.ny[state];
                c.r[state] = unit * c.nr[state] * scale;
            }
        }
    }

    // A touch can end without an ACTION_UP: the system takes the gesture, the activity goes
    // away, or the window is hidden. Releasing here is the safety net that keeps a held stick
    // or button from moving CJ while nobody is touching.
    @Override
    protected void onDetachedFromWindow() {
        removeCallbacks(imguiPoll);
        releaseAll();
        super.onDetachedFromWindow();
    }

    @Override
    protected void onWindowVisibilityChanged(int visibility) {
        if (visibility != VISIBLE)
            releaseAll();
        super.onWindowVisibilityChanged(visibility);
    }

    // ---- custom textures -------------------------------------------------

    /**
     * Looks in dir for the player's own images, on a background thread so a slow card can't
     * stall the game's start. Every file is a PNG named after a texture of the Android
     * version's HUD (any letter case), and every file is optional. Which texture a button uses
     * is its entry in the constructor, or in buttons.cfg if the player changed it; the names
     * are the Android HUD's:
     *
     *   shoot accelerate brake handbrake horn
     *       fire and the vehicle controls
     *   punch hud_throw hud_chainsaw hud_knife hud_bat hud_detonator hud_spraycan
     *   hud_teargas hud_extinguisher brassknuckle flamethrower shovel goggles
     *   hud_dildo1 hud_dildo2 hud_flowers hud_cane hud_poolcue hud_golfclub
     *   hud_katana hud_nightstick
     *       the attack button, chosen by the player's weapon (punch for fists, shoot for a
     *       firearm); a file named "knife" also works for the knife
     *   sprint hud_swim   the run button, and its look in the water
     *   hud_car hud_bike hud_bicycle hud_boat hud_chopper hud_plane hud_train
     *   hud_monstertruck hud_trailer hud_drop_jetpack
     *       the enter/exit button, chosen by the player's vehicle
     *   hud_circle hud_analognub   the movement stick's ring and knob
     *   hud_lockon hud_Cellphone hud_crouch cam-toggle
     *   hud_check menu_back
     *
     * and for any of the buttons, name_pressed.png while it is held (without it the image is
     * tinted pale green, as on Android). A name with no file is drawn in the default look.
     */
    private void loadTextures(final File dir) {
        if (dir == null)
            return;

        final Set<String> wanted = new LinkedHashSet<String>();
        for (Control c : controls) {
            for (int state = 0; state < 3; state++) {
                addNames(wanted, c.base[state]);
                addNames(wanted, c.icon[state]);
            }
        }
        wanted.add("hud_circle");
        wanted.add("hud_analognub");
        // the icons that follow the game are loaded up front: every weapon group, every
        // vehicle, and the swim one the sprint button turns into
        for (String name : ATTACK_TEXTURES)
            addNames(wanted, name);
        for (String name : VEHICLE_TEXTURES)
            addNames(wanted, name);
        wanted.add("hud_swim");

        Thread loader = new Thread(new Runnable() {
            @Override
            public void run() {
                File[] files = dir.listFiles();
                if (!dir.isDirectory() || files == null) {
                    Log.i(TAG, "no custom controls folder at " + dir);
                    return;
                }

                // by lowercase name without ".png", so "hud_Cellphone" matches any spelling
                Map<String, File> byName = new HashMap<String, File>();
                for (File file : files) {
                    String name = file.getName().toLowerCase(Locale.ROOT);
                    if (name.endsWith(".png"))
                        byName.put(name.substring(0, name.length() - 4), file);
                }

                int loaded = 0;
                for (String name : wanted) {
                    for (String variant : new String[] {name, name + "_pressed"}) {
                        File file = byName.remove(variant);
                        if (file == null)
                            continue;
                        Bitmap bitmap = loadBitmap(file);
                        if (bitmap != null) {
                            images.put(variant, bitmap);
                            loaded++;
                        }
                    }
                }
                for (File unused : byName.values())
                    Log.i(TAG, "ignored " + unused.getName() + ": no control has that name");
                Log.i(TAG, "custom controls from " + dir + ": " + loaded + " images");
                postInvalidate();
            }
        }, "touch-textures");
        loader.setDaemon(true);
        loader.start();
    }

    /** Adds each of the alternatives in "a|b" to the set, in lowercase. */
    private static void addNames(Set<String> names, String alternatives) {
        if (alternatives == null)
            return;
        for (String name : alternatives.split("\\|"))
            names.add(name.trim().toLowerCase(Locale.ROOT));
    }

    private static Bitmap loadBitmap(File file) {
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(file.getPath(), bounds);
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                Log.w(TAG, "not a readable image: " + file.getName());
                return null;
            }
            int sample = 1;
            while (Math.max(bounds.outWidth, bounds.outHeight) / sample > TEXTURE_MAX_SIZE)
                sample *= 2;
            BitmapFactory.Options options = new BitmapFactory.Options();
            options.inSampleSize = sample;
            options.inPreferredConfig = Bitmap.Config.ARGB_8888;
            return BitmapFactory.decodeFile(file.getPath(), options);
        } catch (Throwable t) {
            // a broken file or too little memory must never stop the game
            Log.w(TAG, "could not load " + file.getName() + ": " + t);
            return null;
        }
    }

    /** The player's image for a texture name, or null for the default look. */
    private Bitmap image(String names) {
        return image(names, "");
    }

    /** The first of the alternatives in "a|b" that has an image (name + suffix), or null. */
    private Bitmap image(String names, String suffix) {
        if (names == null)
            return null;
        for (String name : names.split("\\|")) {
            Bitmap bitmap = images.get(name.trim().toLowerCase(Locale.ROOT) + suffix);
            if (bitmap != null)
                return bitmap;
        }
        return null;
    }

    /** Draws a bitmap as large as fits in the box around (cx, cy), keeping its proportions. */
    private void drawTexture(Canvas canvas, Bitmap bitmap, float cx, float cy, float halfW,
                             float halfH, float zoom, int alpha) {
        float scale = Math.min(halfW * 2f / bitmap.getWidth(), halfH * 2f / bitmap.getHeight()) * zoom;
        float hw = bitmap.getWidth() * scale * 0.5f;
        float hh = bitmap.getHeight() * scale * 0.5f;
        textureRect.set(cx - hw, cy - hh, cx + hw, cy + hh);
        texturePaint.setAlpha(alpha);
        canvas.drawBitmap(bitmap, null, textureRect, texturePaint);
    }

    // ---- the game's state ------------------------------------------------

    private int stateIndex() {
        return frontend ? STATE_MENU : (inVehicle ? STATE_VEHICLE : STATE_FOOT);
    }

    private boolean visible(Control c) {
        return c.shown[stateIndex()];
    }

    // the game's state word (platform/osw_linux.cpp): bit 0 in a vehicle, bit 1 in a menu,
    // bits 2-6 the attack icon, bits 7-10 the enter/exit icon, bit 11 in the water, bit 12
    // in the tank, bit 13 the game or a movie is on screen, bit 14 only a skip is useful
    // (a movie or a cutscene)
    private static final int STATE_BIT_VEHICLE = 1;
    private static final int STATE_BIT_MENU = 2;
    private static final int STATE_SHIFT_ATTACK = 2;
    private static final int STATE_MASK_ATTACK = 0x1F;
    private static final int STATE_SHIFT_ENTER = 7;
    private static final int STATE_MASK_ENTER = 0xF;
    private static final int STATE_BIT_SWIMMING = 1 << 11;
    private static final int STATE_BIT_TANK = 1 << 12;
    private static final int STATE_BIT_ACTIVE = 1 << 13;
    private static final int STATE_BIT_SKIP_ONLY = 1 << 14;

    /**
     * Called when the game reports where the player is, which weapon he holds and what he is
     * in (platform/osw_linux.cpp's message, read by GameActivity). A state that hides a held
     * button releases it so it cannot act behind the new one, and the pad follows the screen:
     * hidden while the game is loading, one SKIP button during a movie or a cutscene.
     */
    public void setGameState(int state) {
        boolean vehicle = (state & STATE_BIT_VEHICLE) != 0;
        boolean menu = (state & STATE_BIT_MENU) != 0;
        boolean nowActive = (state & STATE_BIT_ACTIVE) != 0;
        boolean nowSkipOnly = (state & STATE_BIT_SKIP_ONLY) != 0;

        if (attackControl != null && attackControl.dynamicFoot)
            setStateTexture(attackControl, STATE_FOOT, textureAt(ATTACK_TEXTURES,
                    (state >> STATE_SHIFT_ATTACK) & STATE_MASK_ATTACK));
        if (sprintControl != null && sprintControl.dynamicFoot)
            setStateTexture(sprintControl, STATE_FOOT,
                    (state & STATE_BIT_SWIMMING) != 0 ? "hud_swim" : "sprint");
        if (enterControl != null) {
            String texture = textureAt(VEHICLE_TEXTURES, (state >> STATE_SHIFT_ENTER) & STATE_MASK_ENTER);
            if (enterControl.dynamicFoot)
                setStateTexture(enterControl, STATE_FOOT, texture);
            if (enterControl.dynamicVehicle)
                setStateTexture(enterControl, STATE_VEHICLE, texture);
        }
        // the rocker's name in a vehicle: the tank's L2/R2 turn the turret, not the camera
        if (weaponControl != null) {
            String label = (state & STATE_BIT_TANK) != 0 ? "TURRET" : "LOOK";
            if (!label.equals(weaponControl.text[STATE_VEHICLE])) {
                weaponControl.text[STATE_VEHICLE] = label;
                postInvalidate();
            }
        }

        if (vehicle != inVehicle) {
            for (Control c : controls) {
                if ((c.pressed || c.latched) && !c.shown[menu ? STATE_MENU : (vehicle ? STATE_VEHICLE : STATE_FOOT)]) {
                    releaseHard(c);
                    c.pointerId = -1;
                }
            }
            inVehicle = vehicle;
            postInvalidate();
        }
        if (menu != frontend) {
            releaseAll();
            frontend = menu;
            postInvalidate();
        }

        // the loading screens have no pad; a movie or a cutscene leaves only the skip button,
        // so the scene is not covered by controls that cannot be used
        if (nowActive != active) {
            active = nowActive;
            releaseAll();
            postInvalidate();
        }
        if (nowSkipOnly != skipOnly) {
            skipOnly = nowSkipOnly;
            releaseAll();
            postInvalidate();
        }
    }

    /** The name at an index of a texture table, or null when the game sent none. */
    private static String textureAt(String[] textures, int index) {
        return index >= 0 && index < textures.length ? textures[index] : null;
    }

    /** Puts a texture on a button's state, if it is not already there. */
    private void setStateTexture(Control c, int state, String texture) {
        if (texture != null && !texture.equals(c.base[state])) {
            c.base[state] = texture;
            postInvalidate();
        }
    }

    // ---- drawing ---------------------------------------------------------

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        // Dear ImGui's windows are drawn by the renderer (imgui_overlay.cpp): the pad stays
        // out of them, and follows the overlay when it closes itself
        imguiOpen = nativeImGuiActive();
        if (imguiOpen)
            return;

        // no pad over a loading screen
        if (!active)
            return;

        int a = (int) (opacity * 255f);

        // a movie or a cutscene: one SKIP button (the virtual pad's Cross), nothing else
        if (skipOnly) {
            drawSkipButton(canvas, a);
            return;
        }

        // the editor replaces the game's controls: no stick, no tag, one state at a time
        if (editing) {
            drawEditor(canvas, a);
            return;
        }

        // the left stick
        drawStick(canvas, stickX, stickY, stickRadius, knobX, knobY, 0.42f, a);

        // the buttons, as the game's state makes them
        int state = stateIndex();
        for (Control c : controls) {
            if (c.shown[state])
                drawButton(canvas, c, state, a);
        }

        // a small build tag, so a screenshot shows which controls are running
        labelPaint.setTextAlign(Paint.Align.LEFT);
        labelPaint.setTextSize(Math.max(16f, getWidth() * 0.020f));
        labelPaint.setColor(Color.argb((int) (a * 0.62f), 156, 204, 101));
        canvas.drawText(tagLine(), getWidth() * 0.022f, getHeight() * 0.985f, labelPaint);

        // the way into the layout editor, just above the tag
        editPaint.setStyle(Paint.Style.FILL);
        editPaint.setColor(Color.argb((int) (a * 0.30f), 12, 16, 20));
        canvas.drawRoundRect(chipRect, chipRect.height() * 0.32f, chipRect.height() * 0.32f, editPaint);
        editPaint.setStyle(Paint.Style.STROKE);
        editPaint.setStrokeWidth(Math.max(1.5f, chipRect.height() * 0.035f));
        editPaint.setColor(Color.argb((int) (a * 0.55f), 156, 204, 101));
        canvas.drawRoundRect(chipRect, chipRect.height() * 0.32f, chipRect.height() * 0.32f, editPaint);
        labelPaint.setTextAlign(Paint.Align.CENTER);
        labelPaint.setTextSize(chipRect.height() * 0.42f);
        labelPaint.setColor(Color.argb((int) (a * 0.72f), 235, 238, 240));
        Paint.FontMetrics chipFont = labelPaint.getFontMetrics();
        canvas.drawText("EDIT", chipRect.centerX(),
                chipRect.centerY() - (chipFont.ascent + chipFont.descent) * 0.5f, labelPaint);

        labelPaint.setTextAlign(Paint.Align.CENTER);
    }

    /** The only control a movie or a cutscene shows: the skip button, on the virtual pad's Cross. */
    private void drawSkipButton(Canvas canvas, int a) {
        float cx = sprintControl.x[STATE_FOOT];
        float cy = sprintControl.y[STATE_FOOT];
        float r = skipButtonRadius();
        float halfW = r * 1.45f;
        pillRect.set(cx - halfW, cy - r, cx + halfW, cy + r);

        fill.setStyle(Paint.Style.FILL);
        fill.setColor(Color.argb((int) (a * (sprintControl.pressed ? 0.62f : 0.36f)),
                16, 18, 22));
        canvas.drawRoundRect(pillRect, r, r, fill);

        border.setStyle(Paint.Style.STROKE);
        border.setStrokeWidth(Math.max(2f, r * 0.07f));
        if (sprintControl.pressed)
            border.setColor(Color.argb(a, 153, 204, 153));
        else
            border.setColor(Color.argb((int) (a * 0.88f), 235, 238, 240));
        canvas.drawRoundRect(pillRect, r, r, border);

        labelPaint.setTextAlign(Paint.Align.CENTER);
        labelPaint.setTextSize(r * 0.90f);
        labelPaint.setColor(Color.argb(a, 245, 247, 248));
        Paint.FontMetrics f = labelPaint.getFontMetrics();
        canvas.drawText("SKIP", cx, cy - (f.ascent + f.descent) * 0.5f, labelPaint);
    }

    /** The skip button's radius: the sprint button's, but never too small to hit. */
    private float skipButtonRadius() {
        return Math.max(sprintControl.r[STATE_FOOT], Math.min(getWidth(), getHeight()) * 0.065f);
    }

    private void drawStick(Canvas canvas, float cx, float cy, float radius, float kx, float ky,
                           float knobScale, int a) {
        // the ring is "hud_circle" and the knob "hud_analognub", a third of the ring's size
        texturePaint.setColorFilter(null);
        Bitmap ring = image("hud_circle");
        if (ring != null) {
            drawTexture(canvas, ring, cx, cy, radius, radius, 1f, a);
        } else {
            fill.setStyle(Paint.Style.FILL);
            fill.setColor(Color.argb((int) (a * 0.26f), 10, 12, 14));
            canvas.drawCircle(cx, cy, radius, fill);
            border.setStyle(Paint.Style.STROKE);
            border.setStrokeWidth(Math.max(2f, radius * 0.045f));
            border.setColor(Color.argb((int) (a * 0.52f), 235, 238, 240));
            canvas.drawCircle(cx, cy, radius, border);
        }

        Bitmap nub = image("hud_analognub");
        if (nub != null) {
            drawTexture(canvas, nub, kx, ky, radius / 3f, radius / 3f, 1f, a);
        } else {
            fill.setStyle(Paint.Style.FILL);
            fill.setColor(Color.argb((int) (a * 0.62f), 240, 243, 245));
            canvas.drawCircle(kx, ky, radius * knobScale, fill);
        }
    }

    /** A control's half width: the rocker is wider than a pill, for its arrows and name. */
    private static float halfWidth(Control c, int state) {
        return c.r[state] * (c.rocker ? 1.95f : c.pill ? 1.45f : 1f);
    }

    private void drawShape(Canvas canvas, Control c, int state, Paint paint) {
        float halfW = halfWidth(c, state);
        if (c.pill || c.rocker) {
            pillRect.set(c.x[state] - halfW, c.y[state] - c.r[state],
                    c.x[state] + halfW, c.y[state] + c.r[state]);
            canvas.drawRoundRect(pillRect, c.r[state], c.r[state], paint);
        } else {
            canvas.drawCircle(c.x[state], c.y[state], c.r[state], paint);
        }
    }

    /**
     * One button in its current state. The look is the player's image if there is one, else a
     * plain dark button with its text. A held button gets the player's name_pressed image, or
     * the same image tinted pale green as on Android.
     */
    private void drawButton(Canvas canvas, Control c, int state, int a) {
        if (c.rocker) {
            drawRocker(canvas, c, state, a);
            return;
        }

        // a finger on the button shrinks it a little: the tint alone is easy to miss under
        // the thumb. A latched toggle (the aim lock) is not a finger and keeps its size.
        boolean held = c.pressed && c.pointerId != -1;
        if (held) {
            canvas.save();
            canvas.scale(0.94f, 0.94f, c.x[state], c.y[state]);
        }

        String textureName = c.base[state];
        String iconName = c.icon[state];
        Bitmap baseImage = image(textureName);
        Bitmap iconImage = image(iconName);
        Bitmap pressedImage = c.pressed ? image(textureName, "_pressed") : null;

        texturePaint.setColorFilter(c.pressed && pressedImage == null ? PRESSED_TINT : null);
        float halfW = halfWidth(c, state);

        if (baseImage != null)
            drawTexture(canvas, pressedImage != null ? pressedImage : baseImage, c.x[state],
                    c.y[state], halfW, c.r[state], 1f, a);
        else
            drawDefaultLook(canvas, c, state, a);

        if (iconImage != null)
            drawTexture(canvas, iconImage, c.x[state], c.y[state], halfW, c.r[state], 0.76f, a);
        else if (baseImage == null || iconName != null)
            drawLabel(canvas, c, state, c.text[state], a);   // an image that is the whole button has no text

        texturePaint.setColorFilter(null);
        if (held)
            canvas.restore();
    }

    /**
     * The weapon rocker: a pill with an arrow on each end and the action's name between
     * them. The side the finger holds turns green, like a held button, and crossing the
     * middle changes sides without lifting the finger.
     */
    private void drawRocker(Canvas canvas, Control c, int state, int a) {
        float r = c.r[state];
        float halfW = halfWidth(c, state);
        float cx = c.x[state];
        float cy = c.y[state];

        pillRect.set(cx - halfW, cy - r, cx + halfW, cy + r);
        Bitmap baseImage = image(c.base[state]);
        if (baseImage != null) {
            // a texture from the player's controls folder, stretched across the pill
            drawTexture(canvas, baseImage, cx, cy, halfW, r, 1f, a);
        } else {
            fill.setStyle(Paint.Style.FILL);
            fill.setColor(Color.argb((int) (a * (rockerSide != 0 ? 0.52f : 0.34f)), 16, 18, 22));
            canvas.drawRoundRect(pillRect, r, r, fill);

            border.setStyle(Paint.Style.STROKE);
            border.setStrokeWidth(Math.max(2f, r * 0.07f));
            border.setColor(Color.argb((int) (a * 0.88f), 235, 238, 240));
            canvas.drawRoundRect(pillRect, r, r, border);
        }

        // the two directions, the held one in green
        fill.setStyle(Paint.Style.FILL);
        fill.setColor(rockerSide == -1 ? Color.argb(a, 156, 204, 101)
                : Color.argb((int) (a * 0.85f), 235, 238, 240));
        arrowPath.reset();
        arrowPath.moveTo(cx - halfW + r * 0.16f, cy);
        arrowPath.lineTo(cx - halfW + r * 0.72f, cy - r * 0.45f);
        arrowPath.lineTo(cx - halfW + r * 0.72f, cy + r * 0.45f);
        arrowPath.close();
        canvas.drawPath(arrowPath, fill);

        fill.setColor(rockerSide == 1 ? Color.argb(a, 156, 204, 101)
                : Color.argb((int) (a * 0.85f), 235, 238, 240));
        arrowPath.reset();
        arrowPath.moveTo(cx + halfW - r * 0.16f, cy);
        arrowPath.lineTo(cx + halfW - r * 0.72f, cy - r * 0.45f);
        arrowPath.lineTo(cx + halfW - r * 0.72f, cy + r * 0.45f);
        arrowPath.close();
        canvas.drawPath(arrowPath, fill);

        // the action's name, sized to the room between the arrows
        String label = c.text[state];
        if (label != null) {
            float maxWidth = (halfW - r * 0.80f) * 2f;
            float size = Math.min(r * 0.62f, maxWidth / (0.60f * Math.max(1, label.length())));
            labelPaint.setTextAlign(Paint.Align.CENTER);
            labelPaint.setTextSize(Math.max(r * 0.34f, size));
            labelPaint.setColor(Color.argb(a, 245, 247, 248));
            Paint.FontMetrics f = labelPaint.getFontMetrics();
            canvas.drawText(label, cx, cy - (f.ascent + f.descent) * 0.5f, labelPaint);
        }
    }

    private void drawDefaultLook(Canvas canvas, Control c, int state, int a) {
        fill.setStyle(Paint.Style.FILL);
        fill.setColor(Color.argb((int) (a * (c.pressed ? 0.55f : 0.30f)), 16, 18, 22));
        drawShape(canvas, c, state, fill);

        border.setStyle(Paint.Style.STROKE);
        border.setStrokeWidth(Math.max(2f, c.r[state] * 0.075f));
        if (c.pressed)
            border.setColor(Color.argb(a, 153, 204, 153));
        else
            border.setColor(Color.argb((int) (a * 0.88f), 235, 238, 240));
        drawShape(canvas, c, state, border);
    }

    private void drawLabel(Canvas canvas, Control c, int state, String label, int a) {
        if (label == null)
            return;
        float maxWidth = c.pill ? c.r[state] * 2.55f : c.r[state] * 1.55f;
        float textSize = Math.min(c.r[state] * 1.05f, maxWidth / (0.60f * Math.max(1, label.length())));
        textSize = Math.max(c.r[state] * 0.42f, textSize);
        labelPaint.setTextSize(textSize);
        labelPaint.setColor(Color.argb(a, 245, 247, 248));
        Paint.FontMetrics f = labelPaint.getFontMetrics();
        canvas.drawText(label, c.x[state], c.y[state] - (f.ascent + f.descent) * 0.5f, labelPaint);
    }

    // ---- touch -----------------------------------------------------------

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        // Dear ImGui's overlay: while it is open every touch is its mouse (one pointer), and
        // none of the pad's buttons or sticks see it
        // one look at the overlay per gesture: a JNI call on every move would cost the
        // touch thread more than the overlay's own polling does
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN)
            imguiOpen = nativeImGuiActive();
        if (imguiOpen) {
            forwardToImGui(event);
            return true;
        }
        if (!active)
            return true;
        if (skipOnly) {
            skipTouch(event);
            invalidate();
            return true;
        }
        if (editing) {
            editTouch(event);
            invalidate();
            return true;
        }
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                // A down starts a gesture. A held button whose finger Android never sent the end
                // of is let go before this one starts, or a lost up leaves CJ walking on his own.
                // A latched toggle (the aim lock) has no finger of its own and stays on: a tap
                // anywhere must not turn it off.
                releaseHeld();
                pointerDown(event, event.getActionIndex());
                break;
            case MotionEvent.ACTION_POINTER_DOWN:
                pointerDown(event, event.getActionIndex());
                break;
            case MotionEvent.ACTION_MOVE:
                pointerMove(event);
                releaseLostPointers(event);
                break;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_POINTER_UP:
                pointerUp(event, event.getActionIndex());
                break;
            case MotionEvent.ACTION_CANCEL:
            case MotionEvent.ACTION_OUTSIDE:
                releaseAll();
                break;
            default:
                break;
        }
        invalidate();
        return true;
    }

    /** Opens or closes Dear ImGui's overlay: the pad lets go of the game and steps out of its way. */
    private void setImGuiOpen(boolean open) {
        imguiOpen = open;
        if (open) {
            releaseAll();
            imguiPointer = -1;
            postDelayed(imguiPoll, 250);
        } else {
            removeCallbacks(imguiPoll);
        }
        invalidate();
    }

    /** The build tag with the panel's rate, as the display reports what it's running at now. */
    private String tagLine() {
        long now = SystemClock.elapsedRealtime();
        if (now - rateCheckedAt >= 1000) {
            rateCheckedAt = now;
            displayHz = 0;
            Display display = getDisplay();
            if (display != null) {
                try {
                    displayHz = Math.round(Build.VERSION.SDK_INT >= 23
                            ? display.getMode().getRefreshRate() : display.getRefreshRate());
                } catch (RuntimeException ignored) {
                    displayHz = 0;  // a display that doesn't say
                }
            }
        }
        return displayHz > 0 ? BUILD_TAG + "  " + displayHz + "Hz" : BUILD_TAG;
    }

    /** The build tag's line at the bottom left, where a tap is not a stick or a button. */
    private boolean buildTagHit(float x, float y) {
        float size = Math.max(16f, getWidth() * 0.020f);
        float left = getWidth() * 0.022f;
        float bottom = getHeight() * 0.985f;
        labelPaint.setTextSize(size);
        float width = labelPaint.measureText(tagLine());
        return x >= left - size * 0.35f && x <= left + width + size * 0.35f
                && y >= bottom - size * 1.05f && y <= bottom + size * 0.25f;
    }

    /**
     * A touch as Dear ImGui's mouse: the first pointer down moves and clicks, the others are
     * ignored. The view's coordinates are the SDL window's (the surface is the whole screen).
     */
    private void forwardToImGui(MotionEvent event) {
        int action = event.getActionMasked();
        int index = event.getActionIndex();
        switch (action) {
            case MotionEvent.ACTION_DOWN:
                imguiPointer = event.getPointerId(0);
                SDLActivity.onNativeMouse(1, MotionEvent.ACTION_DOWN, event.getX(0), event.getY(0), false);
                break;
            case MotionEvent.ACTION_MOVE: {
                int at = imguiPointer >= 0 ? event.findPointerIndex(imguiPointer) : -1;
                if (at >= 0)
                    SDLActivity.onNativeMouse(1, MotionEvent.ACTION_MOVE, event.getX(at), event.getY(at), false);
                break;
            }
            case MotionEvent.ACTION_POINTER_DOWN:
                // one pointer drives the overlay's mouse
                break;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_POINTER_UP:
                if (event.getPointerId(index) == imguiPointer) {
                    SDLActivity.onNativeMouse(0, MotionEvent.ACTION_UP, event.getX(index), event.getY(index), false);
                    imguiPointer = -1;
                }
                break;
            case MotionEvent.ACTION_CANCEL:
                if (imguiPointer >= 0) {
                    SDLActivity.onNativeMouse(0, MotionEvent.ACTION_UP, event.getX(index), event.getY(index), false);
                    imguiPointer = -1;
                }
                break;
            default:
                break;
        }
        // its own X or Close button may have ended it with this tap (the frame comes after
        // the touch): put the pad back then, else wait for the next poll
        if (!nativeImGuiActive())
            setImGuiOpen(false);
        else
            invalidate();
    }

    /** A movie's or a cutscene's only touch: the skip button. Everything else is ignored. */
    private void skipTouch(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN: {
                releaseHeld();
                int index = event.getActionIndex();
                if (skipButtonHit(event.getX(index), event.getY(index))
                        && sprintControl.pointerId == -1 && press(sprintControl))
                    sprintControl.pointerId = event.getPointerId(index);
                break;
            }
            case MotionEvent.ACTION_MOVE:
                releaseLostPointers(event);
                break;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_POINTER_UP:
                pointerUp(event, event.getActionIndex());
                break;
            case MotionEvent.ACTION_CANCEL:
            case MotionEvent.ACTION_OUTSIDE:
                releaseAll();
                break;
            default:
                break;
        }
    }

    private boolean skipButtonHit(float x, float y) {
        float cx = sprintControl.x[STATE_FOOT];
        float cy = sprintControl.y[STATE_FOOT];
        float r = skipButtonRadius();
        float halfW = r * 1.45f;
        return x >= cx - halfW && x <= cx + halfW && y >= cy - r && y <= cy + r;
    }

    private void pointerDown(MotionEvent event, int index) {
        int id = event.getPointerId(index);
        float x = event.getX(index);
        float y = event.getY(index);

        // the build tag at the bottom: a tap opens Dear ImGui's overlay, which takes the
        // touches as its mouse until it closes
        if (buildTagHit(x, y)) {
            tapFeedback();
            setImGuiOpen(nativeImGuiToggle());
            return;
        }

        // the editor chip, below the buttons and above the tag: a tap opens the layout editor
        if (chipRect.contains(x, y)) {
            tapFeedback();
            enterEditor();
            return;
        }

        // the weapon rocker: a drag left or right of where the finger lands holds L2 or R2.
        // It is not a button: nothing is pressed until the finger crosses the threshold.
        int state = stateIndex();
        if (rockerPointer == -1 && weaponControl != null && visible(weaponControl)
                && hitDistance(weaponControl, state, x, y) <= 1.10f) {
            rockerPointer = id;
            rockerAnchorX = x;
            setRockerSide(0);
            return;
        }

        // a button under the finger, nearest first
        Control hit = null;
        float best = Float.MAX_VALUE;
        for (Control c : controls) {
            if (!visible(c) || c.rocker)
                continue;
            float distance = hitDistance(c, state, x, y);
            if (distance <= 1.10f && distance < best) {
                hit = c;
                best = distance;
            }
        }
        if (hit != null) {
            if (hit.pointerId == -1 && press(hit))
                hit.pointerId = id;
            return;
        }

        // the left part of the screen is the movement stick: it appears where the thumb lands,
        // so it can be kept off the radar at the bottom left
        if (x < getWidth() * 0.45f) {
            if (stickPointer == -1) {
                stickPointer = id;
                // The ring is centred on the thumb even at the screen's edge. Clamping it
                // inward would leave the thumb off-centre, and a touch at the edge would
                // already be a push; the ring can be clipped instead.
                stickX = x;
                stickY = y;
                stickOriginX = x;
                stickOriginY = y;
                knobX = x;
                knobY = y;
                // a direction a lost touch left held goes with the new one
                for (int d = 0; d < 4; d++)
                    setMenuDirection(d, false);
            }
            return;
        }

        // everything else is touch look (but not behind a menu): drag anywhere to turn the camera
        if (!frontend && lookPointer == -1) {
            lookPointer = id;
            lookLastX = x;
            lookLastY = y;
            lookRemX = 0f;
            lookRemY = 0f;
        }
    }

    private static float hitDistance(Control c, int state, float x, float y) {
        float dx = x - c.x[state];
        float dy = y - c.y[state];
        if (c.pill || c.rocker) {
            float halfW = halfWidth(c, state);
            return Math.max(Math.abs(dx) / halfW, Math.abs(dy) / c.r[state]);
        }
        return (float) Math.hypot(dx, dy) / c.r[state];
    }

    private void pointerMove(MotionEvent event) {
        // The phone batches several samples per frame. The camera takes every one of them,
        // so a fast flick keeps the path the thumb drew instead of one jump per frame; the
        // stick and the rocker only need where the finger is now.
        int history = event.getHistorySize();
        for (int i = 0; i < event.getPointerCount(); i++) {
            int id = event.getPointerId(i);
            float x = event.getX(i);
            float y = event.getY(i);
            if (id == rockerPointer) {
                updateRocker(x);
            } else if (id == stickPointer) {
                updateStick(x, y);
            } else if (id == lookPointer) {
                for (int h = 0; h < history; h++)
                    trackLook(event.getHistoricalX(i, h), event.getHistoricalY(i, h));
                trackLook(x, y);
            }
        }
    }

    private void pointerUp(MotionEvent event, int index) {
        int id = event.getPointerId(index);
        for (Control c : controls) {
            if (c.pointerId == id) {
                release(c);
                c.pointerId = -1;
            }
        }
        if (id == rockerPointer)
            releaseRocker();
        if (id == stickPointer)
            releaseStick();
        if (id == lookPointer)
            releaseLook();
    }

    /**
     * A pointer we were tracking is gone from the event, though no ACTION_UP named it:
     * Android can lose one when a system gesture or a second window takes over. Releasing
     * it here keeps a direction or a button from staying held forever.
     */
    private void releaseLostPointers(MotionEvent event) {
        for (Control c : controls) {
            if (c.pointerId != -1 && event.findPointerIndex(c.pointerId) == -1) {
                release(c);
                c.pointerId = -1;
            }
        }
        if (rockerPointer != -1 && event.findPointerIndex(rockerPointer) == -1)
            releaseRocker();
        if (stickPointer != -1 && event.findPointerIndex(stickPointer) == -1)
            releaseStick();
        if (lookPointer != -1 && event.findPointerIndex(lookPointer) == -1)
            releaseLook();
    }

    private void releaseStick() {
        stickPointer = -1;
        stickX = stickHomeX;
        stickY = stickHomeY;
        knobX = stickX;
        knobY = stickY;
        if (frontend) {
            for (int d = 0; d < 4; d++)
                setMenuDirection(d, false);
        } else {
            setAxis(AXIS_LEFT_X, 0);
            setAxis(AXIS_LEFT_Y, 0);
        }
    }

    private void releaseLook() {
        lookPointer = -1;
        lookRemX = 0f;
        lookRemY = 0f;
        setAxis(AXIS_RIGHT_X, 0);
        setAxis(AXIS_RIGHT_Y, 0);
    }

    /** How far the finger must cross from where it landed before the rocker holds a side. */
    private float rockerThreshold() {
        return Math.max(20f, Math.min(getWidth(), getHeight()) * 0.024f);
    }

    /**
     * The weapon rocker's drag: past the threshold the side under the finger is held, and
     * coming back within a little more than half of it lets go. The hysteresis keeps a thumb
     * resting near the edge from flickering between L2 and R2.
     */
    private void updateRocker(float x) {
        float dx = x - rockerAnchorX;
        float enter = rockerThreshold();
        float leave = enter * 0.55f;
        int side;
        if (dx <= -enter)
            side = -1;
        else if (dx >= enter)
            side = 1;
        else if (rockerSide == -1 && dx < -leave)
            side = -1;
        else if (rockerSide == 1 && dx > leave)
            side = 1;
        else
            side = 0;
        setRockerSide(side);
    }

    /** Holds L2, R2 or neither for the rocker, with a tap when a side engages. */
    private void setRockerSide(int side) {
        if (side == rockerSide)
            return;
        if (rockerSide != 0)
            setAxis(rockerSide < 0 ? AXIS_TRIGGER_LEFT : AXIS_TRIGGER_RIGHT, TRIGGER_RELEASED);
        rockerSide = side;
        rockerGeneration++;
        if (side != 0) {
            rockerSideAt = SystemClock.uptimeMillis();
            setAxis(side < 0 ? AXIS_TRIGGER_LEFT : AXIS_TRIGGER_RIGHT, TRIGGER_PRESSED);
            tapFeedback();
        }
        postInvalidate();
    }

    /**
     * Lets the rocker go. On foot a press is one weapon cycle, read on the game's next
     * frame; a flick that presses and lifts inside that frame would be lost, so a side
     * held for less than a frame's time is released a moment later.
     */
    private void releaseRocker() {
        rockerPointer = -1;
        if (rockerSide != 0) {
            long held = SystemClock.uptimeMillis() - rockerSideAt;
            if (held < ROCKER_MIN_HOLD_MS) {
                final int generation = rockerGeneration;
                postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        if (rockerGeneration == generation)
                            setRockerSide(0);
                    }
                }, ROCKER_MIN_HOLD_MS - held);
                return;
            }
        }
        setRockerSide(0);
    }

    /** A short tap on a control: the phone's own tick, or the sliders' vibration. */
    private void tapFeedback() {
        if (systemHaptic) {
            performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
            return;
        }
        vibrateTap();
    }

    /** The launcher's strength and length, through the vibrator the phone reports. */
    private void vibrateTap() {
        if (vibrator == null || hapticStrength < 1 || !vibrator.hasVibrator())
            return;
        try {
            if (Build.VERSION.SDK_INT < 26 || !hasAmplitudeControl()) {
                // no amplitude control: the strength has nowhere to go, and a plain timed
                // buzz is what the motor can be trusted with
                vibrator.vibrate(hapticLengthMs);
            } else {
                VibrationEffect effect = VibrationEffect.createOneShot(hapticLengthMs,
                        hapticStrength);
                if (Build.VERSION.SDK_INT >= 33)
                    vibrator.vibrate(effect, VibrationAttributes.createForUsage(
                            VibrationAttributes.USAGE_TOUCH));
                else
                    vibrator.vibrate(effect);
            }
            logHaptic(null);
        } catch (Throwable error) {
            logHaptic(error);
        }
    }

    /** The vibrator the phone reports; VibratorManager is the API 31+ way to ask. */
    private static Vibrator defaultVibrator(Context context) {
        if (Build.VERSION.SDK_INT >= 31) {
            Object manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE);
            if (manager instanceof VibratorManager)
                return ((VibratorManager) manager).getDefaultVibrator();
        }
        return (Vibrator) context.getSystemService(Context.VIBRATOR_SERVICE);
    }

    private boolean hasAmplitudeControl() {
        return vibrator != null && Build.VERSION.SDK_INT >= 26 && vibrator.hasAmplitudeControl();
    }

    /**
     * Writes the first custom tap, and any failure, to "haptic.log" in the game folder: what
     * the phone reports is the only way to tell a motor that stays quiet from a setting that
     * never reached the game.
     */
    private void logHaptic(Throwable error) {
        if (hapticLog == null || (hapticLogged && error == null))
            return;
        hapticLogged = true;
        String line = System.currentTimeMillis()
                + " strength=" + hapticStrength
                + " length=" + hapticLengthMs
                + " hasVibrator=" + (vibrator != null && vibrator.hasVibrator())
                + " amplitudeControl=" + hasAmplitudeControl()
                + " sdk=" + Build.VERSION.SDK_INT
                + (error == null ? " ok" : " error=" + error);
        try {
            if (hapticLog.length() > 8192)
                new FileWriter(hapticLog, false).close();
            FileWriter writer = new FileWriter(hapticLog, true);
            writer.write(line + "\n");
            writer.close();
        } catch (IOException ignored) {
        }
    }

    private boolean press(Control c) {
        tapFeedback();
        // a toggle's second tap lets go of what the first one pressed
        if (c.toggle && c.latched) {
            releaseHard(c);
            return true;
        }
        c.pressed = true;
        c.latched = c.toggle;
        if (c.alwaysKey) {
            SDLActivity.onNativeKeyDown(c.menuKey);
        } else if (frontend) {
            if (c.menuKey != 0)
                SDLActivity.onNativeKeyDown(c.menuKey);
        } else if (c.triggerAxis != -1) {
            setAxis(c.triggerAxis, TRIGGER_PRESSED);
        } else {
            nativePadButton(c.padButton, true);
        }
        return true;
    }

    /** A finger lifted: a toggle that is on stays on until the next tap. */
    private void release(Control c) {
        if (c.toggle && c.latched)
            return;
        releaseHard(c);
    }

    /** Lets go of a button whatever the finger is doing: the game's state changed or paused. */
    private void releaseHard(Control c) {
        c.latched = false;
        if (!c.pressed)
            return;
        if (c.alwaysKey) {
            SDLActivity.onNativeKeyUp(c.menuKey);
        } else if (frontend) {
            if (c.menuKey != 0)
                SDLActivity.onNativeKeyUp(c.menuKey);
        } else if (c.triggerAxis != -1) {
            setAxis(c.triggerAxis, TRIGGER_RELEASED);
        } else {
            nativePadButton(c.padButton, false);
        }
        c.pressed = false;
    }

    private void updateStick(float x, float y) {
        // travel from where the thumb landed, not from the drawn ring's centre
        float dx = (x - stickOriginX) / stickRadius;
        float dy = (y - stickOriginY) / stickRadius;
        float length = (float) Math.hypot(dx, dy);

        float shownX = dx, shownY = dy;
        if (length > 1f) {
            shownX /= length;
            shownY /= length;
            length = 1f;
        }
        knobX = stickX + shownX * stickRadius * 0.62f;
        knobY = stickY + shownY * stickRadius * 0.62f;

        if (frontend) {
            updateMenuDirection(FORWARD, -dy);
            updateMenuDirection(BACK, dy);
            updateMenuDirection(LEFT, -dx);
            updateMenuDirection(RIGHT, dx);
            return;
        }

        // the pad's own dead zone is 0.3 of the radius in CapturePad; below it the stick is
        // centred, and the knob still follows the thumb so the pad feels alive
        if (length < STICK_DEAD) {
            setAxis(AXIS_LEFT_X, 0);
            setAxis(AXIS_LEFT_Y, 0);
            return;
        }
        setAxis(AXIS_LEFT_X, (int) (shownX * 32767f));
        setAxis(AXIS_LEFT_Y, (int) (shownY * 32767f));
    }

    /**
     * Sends how far the finger moved since the last event as relative mouse motion. Mouse
     * counts are whole numbers, so the fraction left over is carried to the next event and a
     * slow drag still turns the camera.
     */
    private void trackLook(float x, float y) {
        float ax = lookRemX + (x - lookLastX) * LOOK_GAIN_X * lookSensitivity;
        float ay = lookRemY + (y - lookLastY) * LOOK_GAIN_Y * lookSensitivity;
        lookLastX = x;
        lookLastY = y;

        int ix = (int) ax;
        int iy = (int) ay;
        lookRemX = ax - ix;
        lookRemY = ay - iy;
        if (ix != 0 || iy != 0)
            SDLActivity.onNativeMouse(0, MotionEvent.ACTION_MOVE, ix, iy, true);
    }

    private void setAxis(int axis, int value) {
        // only send a change: SDL's event queue and the game's pad code both read these, and
        // a stream of identical values would keep the event thread busy
        if (axis == AXIS_LEFT_X) {
            if (leftAxisX == value)
                return;
            leftAxisX = value;
        } else if (axis == AXIS_LEFT_Y) {
            if (leftAxisY == value)
                return;
            leftAxisY = value;
        } else if (axis == AXIS_RIGHT_X) {
            if (rightAxisX == value)
                return;
            rightAxisX = value;
        } else if (axis == AXIS_RIGHT_Y) {
            if (rightAxisY == value)
                return;
            rightAxisY = value;
        } else if (axis == AXIS_TRIGGER_LEFT) {
            if (leftTrigger == value)
                return;
            leftTrigger = value;
        } else if (axis == AXIS_TRIGGER_RIGHT) {
            if (rightTrigger == value)
                return;
            rightTrigger = value;
        }
        nativePadAxis(axis, value);
    }

    private void updateMenuDirection(int direction, float amount) {
        // hysteresis, so a thumb resting on a threshold doesn't scroll a menu forever
        float threshold = directionHeld[direction] ? MENU_OFF : MENU_ON;
        setMenuDirection(direction, amount > threshold);
    }

    private void setMenuDirection(int direction, boolean on) {
        if (directionHeld[direction] == on)
            return;
        directionHeld[direction] = on;
        for (int key : MENU_KEYS[direction]) {
            if (on)
                SDLActivity.onNativeKeyDown(key);
            else
                SDLActivity.onNativeKeyUp(key);
        }
    }

    /**
     * Lets go of buttons and pointers a lost touch left held, as a new gesture starts. A
     * latched toggle (the aim lock) is not a finger of its own and stays on until its button
     * is tapped again, so a tap anywhere else does not turn it off.
     */
    private void releaseHeld() {
        for (Control c : controls) {
            if (c.pointerId != -1 || (c.pressed && !c.latched)) {
                releaseHard(c);
                c.pointerId = -1;
            }
        }
        if (rockerPointer != -1)
            releaseRocker();
        if (stickPointer != -1)
            releaseStick();
        if (lookPointer != -1)
            releaseLook();
    }

    /** Releases everything: called when the game pauses, loses focus, or opens a menu. */
    public void releaseAll() {
        for (Control c : controls) {
            if (c.pointerId != -1 || c.pressed || c.latched) {
                releaseHard(c);
                c.pointerId = -1;
            }
        }
        releaseStick();
        releaseLook();
        releaseRocker();
        // a deferred rocker release must not run after everything is already up
        rockerGeneration++;
        rockerSide = 0;
        for (int d = 0; d < 4; d++)
            setMenuDirection(d, false);
        setAxis(AXIS_TRIGGER_LEFT, TRIGGER_RELEASED);
        setAxis(AXIS_TRIGGER_RIGHT, TRIGGER_RELEASED);
        postInvalidate();
    }

    // ---- the layout editor -----------------------------------------------

    /** Opens the editor: the game's controls are let go, and the state in play is the one shown. */
    private void enterEditor() {
        releaseAll();
        editing = true;
        editState = stateIndex();
        editControl = null;
        editResize = false;
        editPointer = -1;
        note("drag a button to move it, its square to resize");
        postInvalidate();
    }

    /** Leaves the editor: what was not saved stays in this run only. */
    private void exitEditor() {
        editing = false;
        editControl = null;
        editPointer = -1;
        releaseAll();
    }

    private void editTouch(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
            case MotionEvent.ACTION_POINTER_DOWN: {
                if (event.getActionMasked() == MotionEvent.ACTION_POINTER_DOWN && editPointer != -1)
                    break;
                int index = event.getActionIndex();
                float x = event.getX(index);
                float y = event.getY(index);
                for (int i = 0; i < editBarRects.length; i++) {
                    if (editBarRects[i].contains(x, y)) {
                        editBarAction(i);
                        return;
                    }
                }

                // the selected button's square first, then any button under the finger
                Control hit = editControl;
                boolean resize = hit != null && hit.shown[editState]
                        && editHandleHit(hit, editState, x, y);
                if (!resize) {
                    hit = null;
                    float best = Float.MAX_VALUE;
                    for (Control c : controls) {
                        if (!c.shown[editState])
                            continue;
                        float distance = hitDistance(c, editState, x, y);
                        if (distance <= 1.15f && distance < best) {
                            hit = c;
                            best = distance;
                        }
                    }
                    if (hit != null)
                        resize = editHandleHit(hit, editState, x, y);
                }
                if (hit != null) {
                    editControl = hit;
                    editResize = resize;
                    editPointer = event.getPointerId(index);
                    editGrabX = x - hit.x[editState];
                    editGrabY = y - hit.y[editState];
                }
                break;
            }
            case MotionEvent.ACTION_MOVE: {
                if (editPointer == -1 || editControl == null)
                    break;
                int index = event.findPointerIndex(editPointer);
                if (index == -1)
                    break;
                float x = event.getX(index);
                float y = event.getY(index);
                Control c = editControl;
                int w = getWidth();
                int h = getHeight();
                float unit = Math.min(w, h);
                if (editResize) {
                    // nr is before the launcher's size scale, so the on-screen radius the
                    // finger asks for is divided by it too
                    float r = (float) Math.hypot(x - c.x[editState], y - c.y[editState]);
                    c.nr[editState] = clamp(snap(r / (unit * scale)), 0.020f, 0.300f);
                } else {
                    c.nx[editState] = clamp(snap((x - editGrabX) / w), 0.015f, 0.985f);
                    c.ny[editState] = clamp(snap((y - editGrabY) / h), 0.015f, 0.985f);
                }
                c.x[editState] = w * c.nx[editState];
                c.y[editState] = h * c.ny[editState];
                c.r[editState] = unit * c.nr[editState] * scale;
                break;
            }
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_POINTER_UP:
                if (event.getPointerId(event.getActionIndex()) == editPointer)
                    editPointer = -1;
                break;
            case MotionEvent.ACTION_CANCEL:
                editPointer = -1;
                break;
            default:
                break;
        }
    }

    private static float clamp(float value, float min, float max) {
        return value < min ? min : (value > max ? max : value);
    }

    /** The editor's positions snap to half a percent of the screen, for clean layouts. */
    private static float snap(float value) {
        return Math.round(value / 0.005f) * 0.005f;
    }

    /** The little square at the top right of a button, which sizes it. */
    private static float editHandleHalf(Control c, int state) {
        return Math.max(10f, c.r[state] * 0.30f);
    }

    private static boolean editHandleHit(Control c, int state, float x, float y) {
        float halfW = halfWidth(c, state);
        float hx = c.x[state] + halfW * 0.85f;
        float hy = c.y[state] - c.r[state] * 0.85f;
        float half = editHandleHalf(c, state);
        return Math.abs(x - hx) <= half && Math.abs(y - hy) <= half;
    }

    private void editBarAction(int index) {
        tapFeedback();
        switch (index) {
            case 0:
                saveLayout();
                break;
            case 1:
                resetLayout();
                break;
            case 2:
                editState = (editState + 1) % 3;
                editControl = null;
                editPointer = -1;
                note("editing " + stateName(editState));
                break;
            case 3:
                exitEditor();
                break;
            default:
                break;
        }
        postInvalidate();
    }

    private static String stateName(int state) {
        return state == STATE_VEHICLE ? "VEHICLE" : state == STATE_MENU ? "MENU" : "ON FOOT";
    }

    /** The name of a state in buttons.cfg ("foot", "vehicle", "menu"), or -1 for none. */
    private static int stateOf(String name) {
        return name.equals("foot") ? STATE_FOOT : name.equals("vehicle") ? STATE_VEHICLE
                : name.equals("menu") ? STATE_MENU : -1;
    }

    private static String stateKey(int state) {
        return state == STATE_VEHICLE ? "vehicle" : state == STATE_MENU ? "menu" : "foot";
    }

    /** The first state a control is shown in: the one its .pos line is written from. */
    private static int firstShown(Control c) {
        for (int state = 0; state < 3; state++) {
            if (c.shown[state])
                return state;
        }
        return STATE_FOOT;
    }

    /** Puts every button back where the constructor had it; SAVE writes the result. */
    private void resetLayout() {
        for (int i = 0; i < controls.size(); i++) {
            Control c = controls.get(i);
            for (int state = 0; state < 3; state++) {
                c.nx[state] = defaultX[i][state];
                c.ny[state] = defaultY[i][state];
                c.nr[state] = defaultR[i][state];
            }
        }
        layoutControls(getWidth(), getHeight());
        note("reset to the built-in layout (tap SAVE to keep it)");
    }

    /**
     * Writes buttons.cfg into the controls folder, keeping the player's texture lines and
     * replacing only the positions. The editor's positions are what the next start reads.
     */
    private void saveLayout() {
        if (layoutDir == null) {
            note("no controls folder: the game has nowhere to save");
            return;
        }
        if (!layoutDir.isDirectory() && !layoutDir.mkdirs()) {
            note("could not create " + layoutDir);
            return;
        }

        File file = new File(layoutDir, LAYOUT_FILE);
        List<String> kept = new ArrayList<String>();
        if (file.isFile()) {
            BufferedReader reader = null;
            try {
                reader = new BufferedReader(new FileReader(file));
                String line;
                while ((line = reader.readLine()) != null) {
                    int hash = line.indexOf('#');
                    String body = hash == -1 ? line : line.substring(0, hash);
                    int equals = body.indexOf('=');
                    String key = equals == -1 ? ""
                            : body.substring(0, equals).trim().toLowerCase(Locale.ROOT);
                    if (!key.endsWith(".pos") && line.trim().length() > 0)
                        kept.add(line);
                }
            } catch (Exception e) {
                note("could not read the old " + LAYOUT_FILE + ": " + e.getMessage());
                return;
            } finally {
                if (reader != null) {
                    try {
                        reader.close();
                    } catch (Exception ignored) {
                        // nothing to do
                    }
                }
            }
        }

        // a temp file, renamed when complete: a half-written buttons.cfg would lose the
        // player's texture lines on the next start
        File temp = new File(layoutDir, LAYOUT_FILE + ".tmp");
        BufferedWriter writer = null;
        try {
            writer = new BufferedWriter(new FileWriter(temp));
            writer.write("# positions written by the HUD editor (" + BUILD_TAG + ")\n");
            writer.write("# id.pos = centre x, centre y, radius (fractions of the screen)\n");
            writer.write("# id.foot.pos, id.vehicle.pos, id.menu.pos = that state only\n\n");
            for (String line : kept) {
                writer.write(line);
                writer.newLine();
            }
            writer.newLine();
            for (Control c : controls) {
                int base = firstShown(c);
                writer.write(c.id + ".pos = " + number(c.nx[base]) + " " + number(c.ny[base])
                        + " " + number(c.nr[base]));
                writer.newLine();
                for (int state = 0; state < 3; state++) {
                    if (state == base || !c.shown[state])
                        continue;
                    if (c.nx[state] == c.nx[base] && c.ny[state] == c.ny[base]
                            && c.nr[state] == c.nr[base])
                        continue;
                    writer.write(c.id + "." + stateKey(state) + ".pos = " + number(c.nx[state])
                            + " " + number(c.ny[state]) + " " + number(c.nr[state]));
                    writer.newLine();
                }
            }
            writer.close();
            writer = null;
            if (!temp.renameTo(file)) {
                note("could not replace " + LAYOUT_FILE);
                temp.delete();
                return;
            }
            note("saved " + LAYOUT_FILE);
        } catch (Exception e) {
            note("could not save: " + e.getMessage());
            temp.delete();
        } finally {
            if (writer != null) {
                try {
                    writer.close();
                } catch (Exception ignored) {
                    // nothing to do
                }
            }
        }
    }

    private static String number(float value) {
        return String.format(Locale.US, "%.4f", value);
    }

    /** A line above the bar that fades after a few seconds. */
    private void note(String text) {
        editNote = text;
        editNoteUntil = SystemClock.uptimeMillis() + 3500L;
        postInvalidateDelayed(3600L);
    }

    private void drawEditor(Canvas canvas, int a) {
        int state = editState;

        // every button of the state being arranged
        for (Control c : controls) {
            if (c.shown[state])
                drawButton(canvas, c, state, a);
        }

        // outlines, the selected one in green with the resize square
        for (Control c : controls) {
            if (!c.shown[state])
                continue;
            boolean selected = c == editControl;
            border.setStyle(Paint.Style.STROKE);
            border.setStrokeWidth(Math.max(1.5f, c.r[state] * 0.035f));
            border.setColor(selected ? Color.argb(a, 156, 204, 101)
                    : Color.argb((int) (a * 0.55f), 235, 238, 240));
            drawShape(canvas, c, state, border);
            if (selected) {
                float halfW = halfWidth(c, state);
                float hx = c.x[state] + halfW * 0.85f;
                float hy = c.y[state] - c.r[state] * 0.85f;
                float half = editHandleHalf(c, state);
                editPaint.setStyle(Paint.Style.FILL);
                editPaint.setColor(Color.argb((int) (a * 0.85f), 156, 204, 101));
                canvas.drawRect(hx - half, hy - half, hx + half, hy + half, editPaint);
                editPaint.setStyle(Paint.Style.STROKE);
                editPaint.setStrokeWidth(Math.max(1.5f, half * 0.16f));
                editPaint.setColor(Color.argb(a, 245, 247, 248));
                canvas.drawRect(hx - half, hy - half, hx + half, hy + half, editPaint);
            }
        }

        // the title, and the selected button's numbers above the bar
        float unit = Math.min(getWidth(), getHeight());
        labelPaint.setTextAlign(Paint.Align.CENTER);
        labelPaint.setTextSize(Math.max(14f, unit * 0.022f));
        labelPaint.setColor(Color.argb((int) (a * 0.90f), 235, 238, 240));
        canvas.drawText("HUD EDITOR \u2014 drag to move, square to resize",
                getWidth() * 0.5f, getHeight() * 0.045f, labelPaint);

        labelPaint.setTextAlign(Paint.Align.LEFT);
        labelPaint.setTextSize(Math.max(12f, unit * 0.018f));
        float infoY = editBarRects[0].top - labelPaint.getTextSize() * 0.7f;
        if (editControl != null) {
            labelPaint.setColor(Color.argb((int) (a * 0.85f), 156, 204, 101));
            canvas.drawText(editControl.id + "   x " + number(editControl.nx[state]) + "   y "
                            + number(editControl.ny[state]) + "   r " + number(editControl.nr[state]),
                    getWidth() * 0.022f, infoY, labelPaint);
        }

        // the bar: SAVE, RESET, the state, DONE
        String[] labels = {"SAVE", "RESET", stateName(state), "DONE"};
        for (int i = 0; i < editBarRects.length; i++) {
            RectF rect = editBarRects[i];
            editPaint.setStyle(Paint.Style.FILL);
            editPaint.setColor(Color.argb((int) (a * (i == 0 ? 0.55f : 0.34f)),
                    i == 0 ? 46 : 12, i == 0 ? 74 : 16, i == 0 ? 46 : 20));
            canvas.drawRoundRect(rect, rect.height() * 0.28f, rect.height() * 0.28f, editPaint);
            editPaint.setStyle(Paint.Style.STROKE);
            editPaint.setStrokeWidth(Math.max(1.5f, rect.height() * 0.035f));
            editPaint.setColor(Color.argb((int) (a * 0.80f), 156, 204, 101));
            canvas.drawRoundRect(rect, rect.height() * 0.28f, rect.height() * 0.28f, editPaint);
            labelPaint.setTextAlign(Paint.Align.CENTER);
            labelPaint.setTextSize(rect.height() * 0.42f);
            labelPaint.setColor(Color.argb(a, 245, 247, 248));
            Paint.FontMetrics font = labelPaint.getFontMetrics();
            canvas.drawText(labels[i], rect.centerX(),
                    rect.centerY() - (font.ascent + font.descent) * 0.5f, labelPaint);
        }
        labelPaint.setTextAlign(Paint.Align.LEFT);

        // the note fades away on its own
        if (editNote != null && SystemClock.uptimeMillis() < editNoteUntil) {
            labelPaint.setTextSize(Math.max(12f, unit * 0.018f));
            labelPaint.setColor(Color.argb((int) (a * 0.80f), 255, 235, 160));
            canvas.drawText(editNote, getWidth() * 0.022f,
                    infoY - labelPaint.getTextSize() * 1.5f, labelPaint);
        }
        labelPaint.setTextAlign(Paint.Align.CENTER);
    }
}
