package mu.alma.gtasa.port;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.util.Log;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;

import org.libsdl.app.SDLActivity;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The on-screen PlayStation pad, drawn over SDL's surface.
 *
 * The port attaches a virtual SDL game controller at start ("Phone Controls"), so GTA San
 * Andreas runs in its console (joypad) mode even with no controller in the phone. This view
 * feeds that controller:
 *
 *  - the left stick is the pad's left stick (analog movement; the value is scaled by where
 *    the thumb is, so a small push walks and a full push sprints),
 *  - there is no drawn right stick: dragging a finger anywhere on the right part of the
 *    screen turns the camera, like a regular Android game. The drag is sent to the game as
 *    relative mouse motion, the input its third-person camera reads on foot and in a vehicle
 *    (the pad's right stick only drives the camera while aiming),
 *  - the face buttons are the PlayStation diamond: Triangle (jump / handbrake), Circle
 *    (enter / exit a vehicle), Cross (fire / accelerate) and Square (sprint / brake),
 *  - L1/R1 and L2/R2 sit where a DualShock's shoulders do: L2/R2 cycle weapons on foot and
 *    look left/right in a vehicle, R1 aims or pulls the handbrake, L1 answers the phone or
 *    fires the alternate weapon,
 *  - Start pauses, Select changes the camera, L3 ducks or sounds the horn, R3 looks behind.
 *
 * The game's own Controller Setup menu therefore works, and the pad changes only its labels
 * between foot and vehicle. In a menu the overlay sends the arrow keys and Enter/Escape that
 * the PC front-end already understands, so navigation is the same as before.
 *
 * The pad follows the game: in a vehicle Cross accelerates, Square brakes, Triangle pulls the
 * handbrake, Circle exits and R1 is the handbrake, while L2/R2 look sideways. In a menu the
 * shoulder and stick buttons disappear so a stray tap can't press a game control. A new
 * touch, a lost pointer, the activity pausing, losing focus or being hidden all release every
 * button and centre every stick, so a missed ACTION_UP can't leave CJ walking.
 *
 * Custom looks: PNG files in a folder the player chooses (the game folder's "controls")
 * replace the drawn buttons and sticks, one file per control, and anything without a file
 * keeps the default look. See loadTextures for the file names.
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

    // the PlayStation symbols drawn inside the face buttons
    private static final int SYMBOL_NONE = 0, SYMBOL_TRIANGLE = 1, SYMBOL_CIRCLE = 2,
            SYMBOL_CROSS = 3, SYMBOL_SQUARE = 4;

    // what the game's default pad configuration makes of each (ControllerConfig.cpp's
    // InitDefaultControlConfigJoyPad): Cross fires, Square sprints/accelerates, Triangle
    // jumps/brakes, Circle enters and exits, R1 aims/handbrakes, L2 and R2 cycle weapons and
    // look left and right, Select changes the camera, Start pauses, L3 ducks/honks and R3
    // looks behind.
    private static final float STICK_DEAD = 0.30f;   // the game's own pad dead zone
    private static final float MENU_ON = 0.34f;
    private static final float MENU_OFF = 0.22f;

    // touch look: mouse counts sent per pixel of drag, before the launcher's slider. The game
    // scales them again (field of view and its mouse sensitivity). Negative inverts an axis.
    private static final float LOOK_GAIN_X = 1.0f;
    private static final float LOOK_GAIN_Y = 1.0f;

    private static final String TAG = "TouchControls";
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
        final String label;
        String menuLabel;          // what the front-end calls it, or null for the same label
        final int padButton;       // -1 for a trigger axis
        final int triggerAxis;     // -1 for a button
        final int menuKey;         // 0: not used in the front-end
        final float nx, ny, nr;    // position and radius, as fractions of the screen
        final int symbol;          // a PlayStation face symbol, or SYMBOL_NONE
        final boolean pill;        // shoulders and Start/Select are rounded bars

        boolean showInVehicle = true;
        boolean showOnFoot = true;
        boolean showInMenu = false;
        boolean alwaysKey = false;  // a front-end key in play too (the pause button)

        float x, y, r;
        int pointerId = -1;
        boolean pressed;

        // the player's own images, loaded in the background; null draws the default look
        volatile Bitmap texture;         // <name>.png
        volatile Bitmap texturePressed;  // <name>_pressed.png, optional
        volatile Bitmap textureMenu;     // <name>_menu.png, optional: used in the front-end

        Control(String label, int padButton, int triggerAxis, int menuKey, float nx, float ny, float nr,
                int symbol, boolean pill) {
            this.label = label;
            this.padButton = padButton;
            this.triggerAxis = triggerAxis;
            this.menuKey = menuKey;
            this.nx = nx;
            this.ny = ny;
            this.nr = nr;
            this.symbol = symbol;
            this.pill = pill;
        }

        boolean visible(boolean inVehicle, boolean frontend) {
            return frontend ? showInMenu : (inVehicle ? showInVehicle : showOnFoot);
        }

        String label(boolean frontend) {
            return frontend && menuLabel != null ? menuLabel : label;
        }
    }

    private final float scale;
    private final float opacity;
    private final float lookSensitivity;

    private final List<Control> controls = new ArrayList<Control>();
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint border = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint symbolPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path symbolPath = new Path();
    private final RectF pillRect = new RectF();
    private final Paint texturePaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final RectF textureRect = new RectF();
    private volatile Bitmap stickBaseTexture, stickKnobTexture;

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
    private static final String BUILD_TAG = "PS PAD 1.0.6";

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

        // the face buttons, bottom right, in the PlayStation diamond. Their position is set in
        // onSizeChanged so the four stay an even diamond on every screen shape.
        Control cross = add("CROSS", PAD_A, -1, KeyEvent.KEYCODE_ENTER, 0f, 0f, 0.057f,
                SYMBOL_CROSS, false);
        cross.showInMenu = true;
        cross.menuLabel = "OK";
        Control circle = add("CIRCLE", PAD_B, -1, KeyEvent.KEYCODE_ESCAPE, 0f, 0f, 0.057f,
                SYMBOL_CIRCLE, false);
        circle.showInMenu = true;
        circle.menuLabel = "BACK";
        add("SQUARE", PAD_X, -1, 0, 0f, 0f, 0.057f, SYMBOL_SQUARE, false);
        add("TRIANGLE", PAD_Y, -1, 0, 0f, 0f, 0.057f, SYMBOL_TRIANGLE, false);

        // shoulders and triggers, at the top corners where index fingers rest: L1/R1 are
        // the upper bumpers, L2/R2 the triggers below them, as on a DualShock
        add("L1", PAD_LEFT_SHOULDER, -1, 0, 0.075f, 0.105f, 0.040f, SYMBOL_NONE, true);
        add("L2", -1, AXIS_TRIGGER_LEFT, 0, 0.075f, 0.220f, 0.040f, SYMBOL_NONE, true);
        add("R2", -1, AXIS_TRIGGER_RIGHT, 0, 0.925f, 0.220f, 0.040f, SYMBOL_NONE, true);
        add("R1", PAD_RIGHT_SHOULDER, -1, 0, 0.925f, 0.105f, 0.040f, SYMBOL_NONE, true);

        // Select and Start, in the middle, as on the pad
        add("SELECT", PAD_BACK, -1, 0, 0.455f, 0.085f, 0.034f, SYMBOL_NONE, true);
        Control start = add("START", PAD_START, -1, KeyEvent.KEYCODE_ESCAPE, 0.545f, 0.085f,
                0.034f, SYMBOL_NONE, true);
        start.showInMenu = true;
        start.alwaysKey = true;
        start.menuLabel = "PAUSE";

        // pressing a stick: L3 ducks on foot and sounds the horn in a vehicle, R3 looks behind
        add("L3", PAD_LEFT_STICK, -1, 0, 0.285f, 0.600f, 0.040f, SYMBOL_NONE, false);
        add("R3", PAD_RIGHT_STICK, -1, 0, 0.700f, 0.940f, 0.036f, SYMBOL_NONE, false);

        labelPaint.setTextAlign(Paint.Align.CENTER);
        labelPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));

        loadTextures(textureDir);
    }

    private Control add(String label, int padButton, int triggerAxis, int menuKey, float nx, float ny, float nr,
                        int symbol, boolean pill) {
        Control control = new Control(label, padButton, triggerAxis, menuKey, nx, ny, nr, symbol, pill);
        controls.add(control);
        return control;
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

        // the PlayStation diamond: Triangle top, Circle right, Cross bottom, Square left
        float faceCx = w * 0.850f;
        float faceCy = h * 0.700f;
        float faceOffset = unit * 0.112f;

        for (Control c : controls) {
            if (c.symbol != SYMBOL_NONE) {
                c.x = faceCx;
                c.y = faceCy;
                if (c.symbol == SYMBOL_TRIANGLE)
                    c.y -= faceOffset;
                else if (c.symbol == SYMBOL_CIRCLE)
                    c.x += faceOffset;
                else if (c.symbol == SYMBOL_CROSS)
                    c.y += faceOffset;
                else if (c.symbol == SYMBOL_SQUARE)
                    c.x -= faceOffset;
            } else {
                c.x = w * c.nx;
                c.y = h * c.ny;
            }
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
     * stall the game's start. Every file is optional:
     *
     *   cross.png circle.png square.png triangle.png   the face buttons
     *   l1.png l2.png r1.png r2.png                    shoulders and triggers
     *   select.png start.png l3.png r3.png             the rest
     *   stick_base.png stick_knob.png                  the movement stick
     *
     * and for any button, <name>_pressed.png while it is held and <name>_menu.png while a
     * menu is open (without them the normal image is used).
     */
    private void loadTextures(final File dir) {
        if (dir == null)
            return;
        final List<Control> all = new ArrayList<Control>(controls);
        Thread loader = new Thread(new Runnable() {
            @Override
            public void run() {
                if (!dir.isDirectory()) {
                    Log.i(TAG, "no custom controls folder at " + dir);
                    return;
                }
                int loaded = 0;
                for (Control c : all) {
                    String name = c.label.toLowerCase(Locale.ROOT);
                    c.texture = loadBitmap(new File(dir, name + ".png"));
                    c.texturePressed = loadBitmap(new File(dir, name + "_pressed.png"));
                    c.textureMenu = loadBitmap(new File(dir, name + "_menu.png"));
                    if (c.texture != null)
                        loaded++;
                }
                stickBaseTexture = loadBitmap(new File(dir, "stick_base.png"));
                stickKnobTexture = loadBitmap(new File(dir, "stick_knob.png"));
                Log.i(TAG, "custom controls from " + dir + ": " + loaded + " buttons"
                        + (stickBaseTexture != null ? ", stick base" : "")
                        + (stickKnobTexture != null ? ", stick knob" : ""));
                postInvalidate();
            }
        }, "touch-textures");
        loader.setDaemon(true);
        loader.start();
    }

    private static Bitmap loadBitmap(File file) {
        if (!file.isFile())
            return null;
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

    /** The image to show for a button now, or null for the default look. */
    private Bitmap textureFor(Control c) {
        if (frontend && c.textureMenu != null)
            return c.textureMenu;
        if (c.pressed && c.texturePressed != null)
            return c.texturePressed;
        return c.texture;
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

    // ---- drawing ---------------------------------------------------------

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int a = (int) (opacity * 255f);

        // the left stick
        drawStick(canvas, stickX, stickY, stickRadius, knobX, knobY, 0.42f, a);

        // the buttons
        for (Control c : controls) {
            if (!c.visible(inVehicle, frontend))
                continue;

            // the player's own image, drawn in the button's area at the launcher's opacity;
            // with no separate pressed image the normal one shrinks a little while held
            Bitmap tex = textureFor(c);
            if (tex != null) {
                float zoom = (c.pressed && tex != c.texturePressed) ? 0.92f : 1f;
                drawTexture(canvas, tex, c.x, c.y, c.pill ? c.r * 1.45f : c.r, c.r, zoom, a);
                continue;
            }

            int accent = accentColor(c);
            int ar = Color.red(accent), ag = Color.green(accent), ab = Color.blue(accent);

            // dark buttons with the PlayStation colour on the rim and the symbol, as on the pad
            int fillAlpha = (int) (a * (c.pressed ? 0.55f : 0.30f));
            fill.setStyle(Paint.Style.FILL);
            fill.setColor(Color.argb(fillAlpha, 16, 18, 22));
            drawShape(canvas, c, fill);

            border.setStyle(Paint.Style.STROKE);
            border.setStrokeWidth(Math.max(2f, c.r * 0.075f));
            border.setColor(Color.argb(c.pressed ? a : (int) (a * 0.88f), ar, ag, ab));
            drawShape(canvas, c, border);

            if (c.symbol != SYMBOL_NONE && !frontend) {
                drawSymbol(canvas, c, accent, a);
            } else {
                drawLabel(canvas, c, c.label(frontend), a);
            }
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
        // the base fills a square as wide as the ring; the knob, one half as wide as the ring
        Bitmap baseTexture = stickBaseTexture;
        if (baseTexture != null) {
            drawTexture(canvas, baseTexture, cx, cy, radius, radius, 1f, a);
        } else {
            fill.setStyle(Paint.Style.FILL);
            fill.setColor(Color.argb((int) (a * 0.26f), 10, 12, 14));
            canvas.drawCircle(cx, cy, radius, fill);
            border.setStyle(Paint.Style.STROKE);
            border.setStrokeWidth(Math.max(2f, radius * 0.045f));
            border.setColor(Color.argb((int) (a * 0.52f), 235, 238, 240));
            canvas.drawCircle(cx, cy, radius, border);
        }

        Bitmap knobTexture = stickKnobTexture;
        if (knobTexture != null) {
            drawTexture(canvas, knobTexture, kx, ky, radius * 0.5f, radius * 0.5f, 1f, a);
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

    /** Draws the PlayStation symbol: Triangle, Circle, Cross or Square. */
    private void drawSymbol(Canvas canvas, Control c, int color, int a) {
        symbolPaint.setStyle(Paint.Style.STROKE);
        symbolPaint.setStrokeWidth(Math.max(2f, c.r * 0.105f));
        symbolPaint.setStrokeCap(Paint.Cap.ROUND);
        symbolPaint.setStrokeJoin(Paint.Join.ROUND);
        symbolPaint.setColor(Color.argb(a, Color.red(color), Color.green(color), Color.blue(color)));

        float s = c.r * 0.50f;
        switch (c.symbol) {
            case SYMBOL_TRIANGLE:
                symbolPath.reset();
                symbolPath.moveTo(c.x, c.y - s * 1.05f);
                symbolPath.lineTo(c.x + s * 0.95f, c.y + s * 0.62f);
                symbolPath.lineTo(c.x - s * 0.95f, c.y + s * 0.62f);
                symbolPath.close();
                canvas.drawPath(symbolPath, symbolPaint);
                break;
            case SYMBOL_CIRCLE:
                canvas.drawCircle(c.x, c.y, s * 0.92f, symbolPaint);
                break;
            case SYMBOL_CROSS:
                canvas.drawLine(c.x - s * 0.72f, c.y - s * 0.72f, c.x + s * 0.72f, c.y + s * 0.72f,
                        symbolPaint);
                canvas.drawLine(c.x + s * 0.72f, c.y - s * 0.72f, c.x - s * 0.72f, c.y + s * 0.72f,
                        symbolPaint);
                break;
            case SYMBOL_SQUARE:
                canvas.drawRect(c.x - s * 0.70f, c.y - s * 0.70f, c.x + s * 0.70f, c.y + s * 0.70f,
                        symbolPaint);
                break;
            default:
                break;
        }
    }

    private void drawLabel(Canvas canvas, Control c, String label, int a) {
        float maxWidth = c.pill ? c.r * 2.55f : c.r * 1.55f;
        float textSize = Math.min(c.r * 1.05f, maxWidth / (0.60f * Math.max(1, label.length())));
        textSize = Math.max(c.r * 0.42f, textSize);
        labelPaint.setTextSize(textSize);
        labelPaint.setColor(Color.argb(a, 245, 247, 248));
        Paint.FontMetrics f = labelPaint.getFontMetrics();
        canvas.drawText(label, c.x, c.y - (f.ascent + f.descent) * 0.5f, labelPaint);
    }

    /** The PlayStation pad's colours: Cross blue, Circle red, Square pink, Triangle green. */
    private int accentColor(Control c) {
        switch (c.symbol) {
            case SYMBOL_TRIANGLE:
                return 0xFF58B85C;
            case SYMBOL_CIRCLE:
                return 0xFFE05A4D;
            case SYMBOL_CROSS:
                return 0xFF4D8FE0;
            case SYMBOL_SQUARE:
                return 0xFFE05A9E;
            default:
                break;
        }
        switch (c.padButton) {
            case PAD_LEFT_SHOULDER:
            case PAD_RIGHT_SHOULDER:
                return 0xFFB8C0C6;
            case PAD_START:
                return 0xFFE8ECEE;
            case PAD_BACK:
                return 0xFFA9B4BB;
            default:
                return 0xFF8FA0AC;
        }
    }

    // ---- the game's state ------------------------------------------------

    /**
     * Called when the game starts or stops a vehicle and when a menu opens or closes.
     * The pad changes with it, and a menu releases everything so a direction held when the
     * menu opened cannot move CJ behind it.
     */
    public void setGameState(boolean vehicle, boolean menu) {
        if (vehicle != inVehicle) {
            for (Control c : controls) {
                if (c.pressed && !c.visible(vehicle, frontend)) {
                    release(c);
                    c.pointerId = -1;
                }
            }
            inVehicle = vehicle;
            invalidate();
        }
        if (menu != frontend) {
            releaseAll();
            frontend = menu;
            invalidate();
        }
    }

    // ---- touch -----------------------------------------------------------

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                // A down starts a gesture. Anything still marked held is a touch Android never
                // sent the end of: let it go before this one starts, or a lost up leaves CJ
                // walking on his own.
                releaseAll();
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
            if (!c.visible(inVehicle, frontend))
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
        c.pressed = true;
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

    private void release(Control c) {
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

    /** Releases everything: called when the game pauses, loses focus, or opens a menu. */
    public void releaseAll() {
        for (Control c : controls) {
            if (c.pointerId != -1 || c.pressed) {
                release(c);
                c.pointerId = -1;
            }
        }
        releaseStick();
        releaseLook();
        for (int d = 0; d < 4; d++)
            setMenuDirection(d, false);
        setAxis(AXIS_TRIGGER_LEFT, TRIGGER_RELEASED);
        setAxis(AXIS_TRIGGER_RIGHT, TRIGGER_RELEASED);
        invalidate();
    }
}
