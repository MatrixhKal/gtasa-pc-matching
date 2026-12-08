package mu.alma.gtasa.port;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.app.AlertDialog;
import android.view.Display;
import android.view.KeyEvent;
import android.view.SurfaceHolder;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.RelativeLayout;
import android.widget.TextView;

import org.libsdl.app.SDLActivity;
import org.libsdl.app.SDLSurface;

import java.io.File;

/**
 * SDL's activity with the on-screen gamepad on top. The launcher (GateActivity)
 * writes the player's settings to SharedPreferences and to launcher.conf, which
 * the native entry point reads before starting the game.
 */
public class GameActivity extends SDLActivity {

    private TouchControlsView controls;
    private AlertDialog missionDialog;
    private boolean missionDialogAnswered;

    private TextView fpsView;
    private final Handler fpsHandler = new Handler(Looper.getMainLooper());
    private final Runnable fpsUpdate = new Runnable() {
        @Override
        public void run() {
            if (fpsView == null)
                return;
            fpsView.setText(nativeFps() + " FPS");
            fpsHandler.postDelayed(this, 500);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        requestDisplayRate(60f);

        SharedPreferences prefs = getSharedPreferences(LauncherSettings.PREFS, MODE_PRIVATE);
        if (mLayout != null && prefs.getBoolean(LauncherSettings.KEY_CONTROLS, true)) {
            // the player's own button images: PNG files in "controls" inside the game folder
            File textureDir = new File(
                    prefs.getString(LauncherSettings.KEY_DIR, LauncherSettings.DEFAULT_DIR), "controls");
            controls = new TouchControlsView(this,
                    prefs.getInt(LauncherSettings.KEY_CONTROL_SCALE, 100) / 100f,
                    prefs.getInt(LauncherSettings.KEY_CONTROL_OPACITY, 55) / 100f,
                    prefs.getInt(LauncherSettings.KEY_LOOK_SENSITIVITY, 100) / 100f,
                    textureDir,
                    prefs.getBoolean(LauncherSettings.KEY_HAPTIC_SYSTEM, true),
                    prefs.getInt(LauncherSettings.KEY_HAPTIC_STRENGTH,
                            LauncherSettings.DEFAULT_HAPTIC_STRENGTH),
                    prefs.getInt(LauncherSettings.KEY_HAPTIC_LENGTH,
                            LauncherSettings.DEFAULT_HAPTIC_LENGTH));
            mLayout.addView(controls,
                    new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT));
        }

        if (mLayout instanceof RelativeLayout && prefs.getBoolean(LauncherSettings.KEY_FPS, true))
            addFpsView((RelativeLayout) mLayout);
    }

    /**
     * SDL's surface, with a word to the port when it has an EGL surface again: the system
     * destroys it when the app goes to the background, and the render thread has to bind the
     * GL context to the new one or the first frame back is black.
     */
    @Override
    protected SDLSurface createSDLSurface(Context context) {
        return new PortSurface(context);
    }

    private static final class PortSurface extends SDLSurface {
        PortSurface(Context context) {
            super(context);
        }

        @Override
        public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {
            super.surfaceChanged(holder, format, width, height);
            // the skip case (a surface of the wrong orientation) is not ready: the next change tells
            if (mIsSurfaceReady)
                nativeSurfaceReady();
        }
    }

    /**
     * The frame rate the swap has presented (platform/window_sdl2.cpp counts it), over the game: a per-second
     * counter drawn by the activity, so the renderer and the game's own text are untouched.
     */
    private void addFpsView(RelativeLayout layout) {
        fpsView = new TextView(this);
        fpsView.setText("-- FPS");
        fpsView.setTextColor(0xFF9CCC65);
        fpsView.setTextSize(13);
        fpsView.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        fpsView.setShadowLayer(2f, 1f, 1f, 0xFF000000);
        fpsView.setPadding(dp(6), dp(2), dp(6), dp(2));
        fpsView.setBackgroundColor(0x66000000);
        fpsView.setClickable(false);
        fpsView.setFocusable(false);
        RelativeLayout.LayoutParams params = new RelativeLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.addRule(RelativeLayout.ALIGN_PARENT_TOP);
        params.addRule(RelativeLayout.ALIGN_PARENT_RIGHT);
        params.topMargin = dp(8);
        params.rightMargin = dp(8);
        layout.addView(fpsView, params);
    }

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    /**
     * The panel runs at 90 or 120 Hz and Android picks its rate for an app that doesn't ask: a game paced at 60 is then
     * held for one refresh and then two, which a camera move shows as a stutter while the frame counter reads 60. Ask
     * for 60: the loop's limit is 60 (the port's default), and each frame lands on a refresh of its own.
     */
    private void requestDisplayRate(float hz) {
        WindowManager.LayoutParams params = getWindow().getAttributes();
        params.preferredRefreshRate = hz;
        // And the display's mode at that rate, where the panel has one: a phone that offers 90 and 60 Hz switches to 60
        // for the window (API 23), and a 60-paced loop then lands every frame on a refresh of its own. preferredRefreshRate
        // alone is a hint the compositor may keep at 90 with a frame-rate vote.
        Display display = getWindowManager().getDefaultDisplay();
        Display.Mode[] modes = null;
        try {
            modes = display.getSupportedModes();
        } catch (RuntimeException ignored) {
            modes = null;  // a display that doesn't say
        }
        if (modes != null) {
            int best = -1;
            float bestDelta = 3.5f;  // half a frame either way
            for (Display.Mode mode : modes) {
                float delta = Math.abs(mode.getRefreshRate() - hz);
                if (delta < bestDelta) {
                    bestDelta = delta;
                    best = mode.getModeId();
                }
            }
            if (best >= 0)
                params.preferredDisplayModeId = best;
        }
        getWindow().setAttributes(params);
    }

    @Override
    protected void onResume() {
        super.onResume();
        // the surface comes back with its own rate: ask again for the display's
        requestDisplayRate(60f);
        // the game waits at the swap while the app is away: back now, so a load resumes
        // where it stopped (setAppForeground, below)
        setAppForeground(true);
        fpsHandler.removeCallbacks(fpsUpdate);
        if (fpsView != null)
            fpsHandler.post(fpsUpdate);
    }

    @Override
    protected void onPause() {
        // before the activity is torn down: the game stops at the end of the frame it's
        // drawing instead of loading or fading unseen
        setAppForeground(false);
        fpsHandler.removeCallbacks(fpsUpdate);
        if (controls != null)
            controls.releaseAll();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        // SDLActivity.onDestroy sends the quit event and joins the game thread; while the app
        // is away the game waits at the swap, so let it run to that event first, or the join
        // waits on a frame that never ends
        setAppForeground(true);
        super.onDestroy();
    }

    /**
     * The game reports where the player is (on foot, driving, in a menu), which weapon he
     * holds, what vehicle he is in and whether the game is on screen or a cutscene is
     * playing through SDL_AndroidSendMessage from the port's frame loop, so the on-screen
     * pad can change with it. The constant is SDLActivity's COMMAND_USER + 1.
     */
    @Override
    protected boolean onUnhandledMessage(int command, Object param) {
        if (command == COMMAND_USER + 1 && param instanceof Integer) {
            int state = (Integer) param;
            if (controls != null)
                controls.setGameState(state);
            return true;
        }
        // The game reports a failed mission: (failures << 1) | skipAvailable, or
        // 0 when the prompt must go away. See platform/mission_tools.cpp.
        if (command == COMMAND_USER + 2 && param instanceof Integer) {
            int value = (Integer) param;
            if (value == 0)
                dismissMissionDialog();
            else
                showMissionDialog(value >> 1, (value & 1) != 0);
            return true;
        }
        return super.onUnhandledMessage(command, param);
    }

    private void showMissionDialog(int failures, boolean canSkip) {
        dismissMissionDialog();
        if (isFinishing() || isDestroyed())
            return;

        missionDialogAnswered = false;
        String message = failures <= 1
                ? "Retry the mission from its start?"
                : "Failed " + failures + " times. Retry the mission from its start?";

        AlertDialog.Builder builder = new AlertDialog.Builder(this)
                .setTitle("Mission failed")
                .setMessage(message)
                .setCancelable(true)
                .setPositiveButton("Retry", (dialog, which) -> {
                    missionDialogAnswered = true;
                    nativeMissionRetry();
                })
                .setNegativeButton("Not now", (dialog, which) -> {
                    missionDialogAnswered = true;
                    nativeMissionDismiss();
                });
        if (canSkip)
            builder.setNeutralButton("Skip mission", (dialog, which) -> {
                missionDialogAnswered = true;
                nativeMissionSkip();
            });

        missionDialog = builder.create();
        missionDialog.setOnDismissListener(dialog -> {
            if (!missionDialogAnswered)
                nativeMissionDismiss();
            missionDialog = null;
        });
        missionDialog.show();
    }

    private void dismissMissionDialog() {
        if (missionDialog != null) {
            missionDialogAnswered = true;
            missionDialog.dismiss();
            missionDialog = null;
        }
    }

    private static native void nativeMissionRetry();

    private static native void nativeMissionSkip();

    private static native void nativeMissionDismiss();

    private static native int nativeFps();

    /** The SurfaceView has an EGL surface again: the render thread re-binds the context to it. */
    private static native void nativeSurfaceReady();

    /**
     * The app's foreground state: while it's false the game waits at the end of the frame, so
     * the loading screens' fades and chunk loads stop with it (their clock stops too) instead
     * of running unseen and skipping when it's back.
     */
    private static native void nativeAppForeground(boolean foreground);

    /** The native side isn't there when the game's libraries failed to load (SDLActivity's error). */
    private static void setAppForeground(boolean foreground) {
        if (!SDLActivity.mBrokenLibraries)
            nativeAppForeground(foreground);
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        // the notification shade and the system's dialogs take the focus without pausing the
        // activity: the game stops too
        setAppForeground(hasFocus);
        if (!hasFocus && controls != null)
            controls.releaseAll();
    }

    /**
     * Back pauses the game (Escape, as on the PC) instead of killing it on a
     * stray press; the game's own menu quits it.
     */
    @Override
    public void onBackPressed() {
        SDLActivity.onNativeKeyDown(KeyEvent.KEYCODE_ESCAPE);
        SDLActivity.onNativeKeyUp(KeyEvent.KEYCODE_ESCAPE);
    }
}
