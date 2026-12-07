package mu.alma.gtasa.port;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Color;
import android.graphics.LightingColorFilter;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.util.Log;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;

import org.libsdl.app.SDLActivity;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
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
 *    (Triangle), aim (R1, a toggle), previous and next weapon (L2 and R2), phone (L1), duck
 *    (L3), camera (Select), pause (Start) and look behind (R3). In a vehicle: accelerate
 *    (Cross), brake (Square), fire (Circle), get out (Triangle), handbrake (R1), horn (L3),
 *    look left and right (L2 and R2), camera, pause and look behind,
 *  - in the front-end the stick walks the menus with the d-pad, fire is OK (Enter) and
 *    get-out is Back (Escape). Start pauses and R3 looks behind; the Android HUD has no
 *    widget for either, so they are plain buttons,
 *  - the player can change any texture (and move any button) in controls/buttons.cfg without
 *    touching the code.
 *
 * Because it is the same virtual controller, the game's own Controller Setup menu still
 * works. A new touch, a lost pointer, the activity pausing, losing focus or being hidden all
 * release every button and centre every stick, so a missed ACTION_UP can't leave CJ walking.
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
        float nx, ny, nr;          // position and radius, as fractions of the screen
        final boolean pill;        // Start is a rounded bar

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

        float x, y, r;
        int pointerId = -1;
        boolean pressed;

        Control(String id, int padButton, int triggerAxis, int menuKey, float nx, float ny, float nr,
                boolean pill) {
            this.id = id;
            this.padButton = padButton;
            this.triggerAxis = triggerAxis;
            this.menuKey = menuKey;
            this.nx = nx;
            this.ny = ny;
            this.nr = nr;
            this.pill = pill;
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
    }

    private final float scale;
    private final float opacity;
    private final float lookSensitivity;

    private final List<Control> controls = new ArrayList<Control>();
    private Control attackControl;
    private Control sprintControl;
    private Control enterControl;
    private Control weaponPrevControl;
    private Control weaponNextControl;
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint border = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF pillRect = new RectF();
    private final Paint texturePaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final RectF textureRect = new RectF();

    // the player's own images by lowercase texture name (and name_pressed), loaded in the
    // background; a name that is not here is drawn in the default look
    private final Map<String, Bitmap> images = new ConcurrentHashMap<String, Bitmap>();

    // the left stick: it appears where the thumb lands, inside the screen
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

    private boolean inVehicle;
    private boolean frontend;

    /** Drawn on the overlay so a screenshot tells this build from an older one. */
    private static final String BUILD_TAG = "ANDROID HUD 1.1.4";

    public TouchControlsView(Context context, float scale, float opacity, float lookSensitivity) {
        this(context, scale, opacity, lookSensitivity, null);
    }

    /**
     * @param textureDir the folder with the player's own button images (PNG), or null for none
     */
    public TouchControlsView(Context context, float scale, float opacity, float lookSensitivity,
                             File textureDir) {
        super(context);
        this.scale = scale;
        this.opacity = opacity;
        this.lookSensitivity = lookSensitivity;

        setClickable(true);
        setFocusable(false);

        // The buttons of the game's joypad configuration, on the virtual controller's buttons,
        // with the texture each one has in the Android HUD (see buttons.cfg to change any of
        // them). A button that has no name in a state is not shown there. Widgets that share a
        // place are separate controls, one per state, so each is pressed through the pad button
        // its action is on: on foot the big button fires, in a vehicle it accelerates.

        // lower right, the big button: fire on foot (its icon follows the weapon: fists, a
        // firearm, a melee weapon...), accelerate in a vehicle, OK in a menu
        attackControl = add("attack", PAD_B, -1, KeyEvent.KEYCODE_ENTER, 0.885f, 0.735f, 0.088f, false)
                .foot("punch", null, "FIRE")
                .menu("hud_check", null, "OK");
        attackControl.dynamicFoot = true;
        add("accelerate", PAD_A, -1, 0, 0.885f, 0.735f, 0.088f, false)
                .vehicle("accelerate", null, "GAS");

        // inner right: run on foot (the icon turns to hud_swim in the water), fire the drive-by
        // in a vehicle
        sprintControl = add("sprint", PAD_A, -1, 0, 0.715f, 0.805f, 0.068f, false)
                .foot("sprint", null, "RUN");
        sprintControl.dynamicFoot = true;
        add("carfire", PAD_B, -1, 0, 0.715f, 0.805f, 0.068f, false)
                .vehicle("shoot", null, "FIRE");

        // jump on foot, brake in a vehicle
        add("jump", PAD_X, -1, 0, 0.735f, 0.600f, 0.058f, false)
                .foot("hud_crouch|crouch", null, "JUMP")
                .vehicle("brake", null, "BRAKE");

        // get into a vehicle or out of it; back in a menu. The icon is the one the game
        // reports: hud_car, hud_bike, hud_boat, hud_plane, hud_drop_jetpack...
        enterControl = add("enter", PAD_Y, -1, KeyEvent.KEYCODE_ESCAPE, 0.885f, 0.470f, 0.062f, false)
                .foot("hud_car", null, "ENTER")
                .vehicle("hud_car", null, "EXIT")
                .menu("menu_back", null, "BACK");
        enterControl.dynamicFoot = true;
        enterControl.dynamicVehicle = true;

        // lock on (a toggle: one tap holds R1 down and the next lets go, as on Android) on
        // foot, the handbrake in a vehicle
        Control aim = add("aim", PAD_RIGHT_SHOULDER, -1, 0, 0.600f, 0.640f, 0.055f, false)
                .foot("hud_lockon", null, "AIM");
        aim.toggle = true;
        add("handbrake", PAD_RIGHT_SHOULDER, -1, 0, 0.600f, 0.640f, 0.055f, false)
                .vehicle("handbrake", null, "E-BRAKE");

        // the triggers: cycle weapons on foot, look left and right in a vehicle (in the tank
        // they are the turret's, with the hud_tank_left and hud_tank_right icons)
        weaponPrevControl = add("weaponprev", -1, AXIS_TRIGGER_LEFT, 0, 0.075f, 0.205f, 0.050f, false)
                .foot("hud_swapgun", null, "PREV")
                .vehicle("leftshoot", null, "LOOK L");
        weaponPrevControl.dynamicVehicle = true;
        weaponNextControl = add("weaponnext", -1, AXIS_TRIGGER_RIGHT, 0, 0.925f, 0.205f, 0.050f, false)
                .foot("hud_swapgun", null, "NEXT")
                .vehicle("shoot", null, "LOOK R");
        weaponNextControl.dynamicVehicle = true;

        // the phone on foot
        add("phone", PAD_LEFT_SHOULDER, -1, 0, 0.075f, 0.075f, 0.045f, false)
                .foot("hud_Cellphone", null, "PHONE");

        // pressing the left stick: duck on foot, the horn in a vehicle
        add("duck", PAD_LEFT_STICK, -1, 0, 0.600f, 0.885f, 0.050f, false)
                .foot("hud_crouch", null, "DUCK")
                .vehicle("horn", null, "HORN");

        // the middle: change the camera, and pause (Start is "PAUSE" and a front-end key in a
        // menu; the Android HUD has no widget for either, so both are plain buttons)
        add("camera", PAD_BACK, -1, 0, 0.440f, 0.085f, 0.040f, false)
                .foot("cam-toggle", null, "CAM")
                .vehicle("cam-toggle", null, "CAM");
        Control start = add("start", PAD_START, -1, KeyEvent.KEYCODE_ESCAPE, 0.560f, 0.085f, 0.034f, true)
                .foot(null, null, "START")
                .vehicle(null, null, "START")
                .menu(null, null, "PAUSE");
        start.alwaysKey = true;

        // pressing the right stick looks behind (there is no widget texture for it)
        add("lookback", PAD_RIGHT_STICK, -1, 0, 0.700f, 0.940f, 0.036f, false)
                .foot(null, null, "LOOK")
                .vehicle(null, null, "LOOK");

        // the player's changes to the above, before the images are looked for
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
     *   attack.pos = 0.885 0.735 0.088   centre x, centre y and radius, as fractions of the
     *                                    screen's width, height and height
     *
     * Without an attack.foot line the attack button follows the player's weapon (punch for
     * fists, shoot for a firearm, and so on), the sprint button turns to hud_swim in the
     * water, the enter/exit button follows the vehicle (hud_bike, hud_boat, hud_plane...),
     * and the vehicle look buttons become hud_tank_left and hud_tank_right in the tank;
     * a buttons.cfg line for one of them fixes that icon.
     *
     * A texture name may list alternatives with "|" (the first that has a file is used).
     * The buttons are attack, accelerate, sprint, carfire, jump, enter, aim, handbrake,
     * weaponprev, weaponnext, phone, duck, camera, start and lookback.
     */
    private void applyLayoutFile(File file) {
        if (!file.isFile())
            return;
        BufferedReader reader = null;
        try {
            reader = new BufferedReader(new FileReader(file));
            String line;
            while ((line = reader.readLine()) != null) {
                int hash = line.indexOf('#');
                if (hash != -1)
                    line = line.substring(0, hash);
                int equals = line.indexOf('=');
                if (equals == -1)
                    continue;
                String key = line.substring(0, equals).trim().toLowerCase(Locale.ROOT);
                String value = line.substring(equals + 1).trim();
                String[] parts = key.split("\\.");
                Control c = null;
                for (Control candidate : controls) {
                    if (parts.length == 2 && candidate.id.equals(parts[0]))
                        c = candidate;
                }
                if (c == null) {
                    Log.w(TAG, LAYOUT_FILE + ": unknown setting " + key);
                    continue;
                }
                int state = parts[1].equals("foot") ? STATE_FOOT : parts[1].equals("vehicle")
                        ? STATE_VEHICLE : parts[1].equals("menu") ? STATE_MENU : -1;
                if (state != -1) {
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
                } else if (parts[1].equals("pos")) {
                    String[] numbers = value.split("\\s+");
                    c.nx = Float.parseFloat(numbers[0]);
                    c.ny = Float.parseFloat(numbers[1]);
                    c.nr = Float.parseFloat(numbers[2]);
                } else {
                    Log.w(TAG, LAYOUT_FILE + ": unknown setting " + key);
                }
            }
        } catch (Exception e) {
            // a typo in the file must never stop the game: what was read before it stays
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

    private static native void nativePadAxis(int axis, int value);

    private static native void nativePadButton(int button, boolean down);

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

        for (Control c : controls) {
            c.x = w * c.nx;
            c.y = h * c.ny;
            c.r = unit * c.nr * scale;
        }
    }

    // A touch can end without an ACTION_UP: the system takes the gesture, the activity goes
    // away, or the window is hidden. Releasing here is the safety net that keeps a held stick
    // or button from moving CJ while nobody is touching.
    @Override
    protected void onDetachedFromWindow() {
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
     *   shoot leftshoot accelerate brake handbrake horn
     *       fire and the vehicle controls, and the tank's hud_tank_left hud_tank_right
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
     *   hud_lockon hud_swapgun hud_Cellphone hud_crouch cam-toggle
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
        wanted.add("hud_tank_left");
        wanted.add("hud_tank_right");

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
    // in the tank
    private static final int STATE_BIT_VEHICLE = 1;
    private static final int STATE_BIT_MENU = 2;
    private static final int STATE_SHIFT_ATTACK = 2;
    private static final int STATE_MASK_ATTACK = 0x1F;
    private static final int STATE_SHIFT_ENTER = 7;
    private static final int STATE_MASK_ENTER = 0xF;
    private static final int STATE_BIT_SWIMMING = 1 << 11;
    private static final int STATE_BIT_TANK = 1 << 12;

    /**
     * Called when the game reports where the player is, which weapon he holds and what he is
     * in (platform/osw_linux.cpp's message, read by GameActivity). A state that hides a held
     * button releases it so it cannot act behind the new one.
     */
    public void setGameState(int state) {
        boolean vehicle = (state & STATE_BIT_VEHICLE) != 0;
        boolean menu = (state & STATE_BIT_MENU) != 0;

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
        if (weaponPrevControl != null && weaponPrevControl.dynamicVehicle)
            setStateTexture(weaponPrevControl, STATE_VEHICLE,
                    (state & STATE_BIT_TANK) != 0 ? "hud_tank_left" : "leftshoot");
        if (weaponNextControl != null && weaponNextControl.dynamicVehicle)
            setStateTexture(weaponNextControl, STATE_VEHICLE,
                    (state & STATE_BIT_TANK) != 0 ? "hud_tank_right" : "shoot");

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
        int a = (int) (opacity * 255f);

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
        canvas.drawText(BUILD_TAG, getWidth() * 0.022f, getHeight() * 0.985f, labelPaint);
        labelPaint.setTextAlign(Paint.Align.CENTER);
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

    private void drawShape(Canvas canvas, Control c, Paint paint) {
        if (c.pill) {
            float halfW = c.r * 1.45f;
            pillRect.set(c.x - halfW, c.y - c.r, c.x + halfW, c.y + c.r);
            canvas.drawRoundRect(pillRect, c.r, c.r, paint);
        } else {
            canvas.drawCircle(c.x, c.y, c.r, paint);
        }
    }

    /**
     * One button in its current state. The look is the player's image if there is one, else a
     * plain dark button with its text. A held button gets the player's name_pressed image, or
     * the same image tinted pale green as on Android.
     */
    private void drawButton(Canvas canvas, Control c, int state, int a) {
        String textureName = c.base[state];
        String iconName = c.icon[state];
        Bitmap baseImage = image(textureName);
        Bitmap iconImage = image(iconName);
        Bitmap pressedImage = c.pressed ? image(textureName, "_pressed") : null;

        texturePaint.setColorFilter(c.pressed && pressedImage == null ? PRESSED_TINT : null);
        float halfW = c.pill ? c.r * 1.45f : c.r;

        if (baseImage != null)
            drawTexture(canvas, pressedImage != null ? pressedImage : baseImage, c.x, c.y, halfW,
                    c.r, 1f, a);
        else
            drawDefaultLook(canvas, c, a);

        if (iconImage != null)
            drawTexture(canvas, iconImage, c.x, c.y, halfW, c.r, 0.76f, a);
        else if (baseImage == null || iconName != null)
            drawLabel(canvas, c, c.text[state], a);   // an image that is the whole button has no text

        texturePaint.setColorFilter(null);
    }

    private void drawDefaultLook(Canvas canvas, Control c, int a) {
        fill.setStyle(Paint.Style.FILL);
        fill.setColor(Color.argb((int) (a * (c.pressed ? 0.55f : 0.30f)), 16, 18, 22));
        drawShape(canvas, c, fill);

        border.setStyle(Paint.Style.STROKE);
        border.setStrokeWidth(Math.max(2f, c.r * 0.075f));
        if (c.pressed)
            border.setColor(Color.argb(a, 153, 204, 153));
        else
            border.setColor(Color.argb((int) (a * 0.88f), 235, 238, 240));
        drawShape(canvas, c, border);
    }

    private void drawLabel(Canvas canvas, Control c, String label, int a) {
        if (label == null)
            return;
        float maxWidth = c.pill ? c.r * 2.55f : c.r * 1.55f;
        float textSize = Math.min(c.r * 1.05f, maxWidth / (0.60f * Math.max(1, label.length())));
        textSize = Math.max(c.r * 0.42f, textSize);
        labelPaint.setTextSize(textSize);
        labelPaint.setColor(Color.argb(a, 245, 247, 248));
        Paint.FontMetrics f = labelPaint.getFontMetrics();
        canvas.drawText(label, c.x, c.y - (f.ascent + f.descent) * 0.5f, labelPaint);
    }

    // ---- touch -----------------------------------------------------------

    @Override
    public boolean onTouchEvent(MotionEvent event) {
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

    private void pointerDown(MotionEvent event, int index) {
        int id = event.getPointerId(index);
        float x = event.getX(index);
        float y = event.getY(index);

        // a button under the finger, nearest first
        Control hit = null;
        float best = Float.MAX_VALUE;
        for (Control c : controls) {
            if (!visible(c))
                continue;
            float distance = hitDistance(c, x, y);
            if (distance <= 1.15f && distance < best) {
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
                stickX = Math.max(stickRadius * 0.7f,
                        Math.min(x, getWidth() * 0.45f - stickRadius * 0.3f));
                stickY = Math.max(stickRadius * 0.7f,
                        Math.min(y, getHeight() - stickRadius * 0.7f));
                // directions count from the ring the thumb can see, not from a clamped point
                stickOriginX = stickX;
                stickOriginY = stickY;
                knobX = stickX;
                knobY = stickY;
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

    private static float hitDistance(Control c, float x, float y) {
        float dx = x - c.x;
        float dy = y - c.y;
        if (c.pill) {
            float halfW = c.r * 1.45f;
            return Math.max(Math.abs(dx) / halfW, Math.abs(dy) / c.r);
        }
        return (float) Math.hypot(dx, dy) / c.r;
    }

    private void pointerMove(MotionEvent event) {
        for (int i = 0; i < event.getPointerCount(); i++) {
            int id = event.getPointerId(i);
            float x = event.getX(i);
            float y = event.getY(i);
            if (id == stickPointer) {
                updateStick(x, y);
            } else if (id == lookPointer) {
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

    private boolean press(Control c) {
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
        for (int d = 0; d < 4; d++)
            setMenuDirection(d, false);
        setAxis(AXIS_TRIGGER_LEFT, TRIGGER_RELEASED);
        setAxis(AXIS_TRIGGER_RIGHT, TRIGGER_RELEASED);
        postInvalidate();
    }
}
