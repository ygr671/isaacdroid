package org.tboi.recomp;

import android.app.Activity;
import android.content.pm.ActivityInfo;
import android.os.Build;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.widget.FrameLayout;

/**
 * Single activity hosting the recompiled Repentance+:
 *   SurfaceView -> native EGL/GLES3 window (libisaac.so)
 *   ControlsView (on top) -> on-screen sticks/buttons + gamepad/keyboard routing
 *
 * The game runs on its own thread (SurfaceHolder callback starts it once);
 * the game files are looked up by the native side in
 * ExternalFilesDir/game and FilesDir/game:
 *     game/isaac.segs.bin
 *     game/guest/resources/...
 */
public class IsaacActivity extends Activity {
    private SurfaceView surfaceView;
    private ControlsView controls;
    private TypeBox typing;
    private boolean started;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        try { GameCode.load(); }
        catch (UnsatisfiedLinkError e) {
            android.util.Log.e("IsaacDuo", "game code", e);
            android.widget.Toast.makeText(this, R.string.code_failed, android.widget.Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                | WindowManager.LayoutParams.FLAG_FULLSCREEN);

        // the whole screen, camera and all: the picture in the middle of it and not beside
        WindowManager.LayoutParams wide = getWindow().getAttributes();
        wide.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS;
        getWindow().setAttributes(wide);
        FrameLayout root = new FrameLayout(this);
        surfaceView = new SurfaceView(this);
        root.addView(surfaceView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        controls = new ControlsView(this);
        controls.setPicture(surfaceView);
        controls.setDefaultFocusHighlightEnabled(false);      // Android's own focus frame, round the whole picture
        final android.content.SharedPreferences prefs = getSharedPreferences(Launcher.PREFS, MODE_PRIVATE);
        controls.setTouchMode(prefs.getInt(Launcher.PREF_TOUCH, Launcher.TOUCH_AUTO));
        NativeBridge.setSharp(prefs.getBoolean(Launcher.PREF_SHARP, false));
        NativeBridge.setSaveOnLeave(prefs.getBoolean(Launcher.PREF_SAVE_LEAVE, true));
        root.addView(controls, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        typing = new TypeBox(this, root, controls);
        setContentView(root);
        // WindowInsetsController needs the DecorView installed by setContentView.
        hideSystemBars();

        surfaceView.getHolder().addCallback(new SurfaceHolder.Callback() {
            @Override
            public void surfaceCreated(SurfaceHolder holder) {
                NativeBridge.setSurface(holder.getSurface());
                if (!started) {
                    started = true;
                    final String internal = getFilesDir().getAbsolutePath();
                    java.io.File extf = getExternalFilesDir(null);
                    final String external = extf != null ? extf.getAbsolutePath() : null;
                    Thread t = new Thread(null, new Runnable() {
                        @Override
                        public void run() {
                            java.io.File game = GameFiles.gameRoot(internal, external);
                            String bad = GameFiles.keepRuns(game);
                            if (!bad.isEmpty()) android.util.Log.w("IsaacDuo", "run copies: " + bad);
                            Files.putAwayOlder(IsaacActivity.this);
                            Progress.keep(IsaacActivity.this);
                            String lang = GameLanguage.current(IsaacActivity.this);
                            android.util.Log.i("IsaacDuo", "language: " + lang);
                            NativeBridge.setLanguage(GameLanguage.id(lang));
                            SteamAccount.play(IsaacActivity.this);
                            int rc = NativeBridge.start(internal, external);
                            runOnUiThread(new Runnable() {
                                @Override
                                public void run() {
                                    finish();
                                }
                            });
                        }
                    }, "isaac-main", 64L << 20);
                    t.start();
                }
            }

            @Override
            public void surfaceChanged(SurfaceHolder holder, int format, int w, int h) {
                NativeBridge.setDrawableSize(w, h);
            }

            @Override
            public void surfaceDestroyed(SurfaceHolder holder) {
                NativeBridge.setSurface(null);
            }
        });
    }

    private void hideSystemBars() {
        if (Build.VERSION.SDK_INT >= 30) {
            getWindow().setDecorFitsSystemWindows(false);
            WindowInsetsController c = getWindow().getInsetsController();
            if (c != null) {
                c.hide(WindowInsets.Type.systemBars());
                c.setSystemBarsBehavior(
                        WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            }
        } else {
            getWindow().getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                            | View.SYSTEM_UI_FLAG_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        }
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus && (typing == null || !typing.open())) hideSystemBars();
    }

    @Override
    protected void onResume() {
        super.onResume();
        MenuPad.read(this);
        NativeBridge.setPaused(0);
        away = false;
        SteamAccount.front(true);
        if (typing != null) typing.resume();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // The game keeps its state for as long as its process lives: the next time has to start in a new one.
        // Also when it is the icon's shortcut that closes it: onPause has saved the run, if "Save when leaving the app" is on.
        if (started && isFinishing()) new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> android.os.Process.killProcess(android.os.Process.myPid()), 300);
    }

    private volatile boolean away;
    /** In the background, once the game has written the run: one that it threw away comes back now, as from here the app may never
     *  come back. What is at half is left alone: the game may still be writing it. */
    private void runsBack() {
        away = true;
        final java.io.File root = Files.root(this);
        new Thread(() -> {
            android.os.SystemClock.sleep(2500);
            if (!away) return;
            int n = Runs.back(GameFiles.saves(root), GameFiles.copies(root));
            if (n > 0) android.util.Log.i("IsaacDuo", "runs put back: " + n);
        }, "runs-back").start();
    }

    @Override
    protected void onPause() {
        super.onPause();
        NativeBridge.setPaused(1);
        if (typing != null) typing.pause();
        SteamAccount.front(false);
        SteamAccount.pause(this);
        runsBack();
        controls.releaseAll();
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getAction() == KeyEvent.ACTION_DOWN || event.getAction() == KeyEvent.ACTION_UP) {
            if (typing != null && typing.open()) return typing.key(event) || super.dispatchKeyEvent(event);
            if (controls.handleKey(event)) return true;
        }
        return super.dispatchKeyEvent(event);
    }

    @Override
    public boolean dispatchGenericMotionEvent(MotionEvent event) {
        if (typing != null && typing.open()) return super.dispatchGenericMotionEvent(event);
        if (controls.handleMotion(event)) return true;
        return super.dispatchGenericMotionEvent(event);
    }
}
