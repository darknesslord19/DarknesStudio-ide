package com.tom.rv2ide.artificial.agent;

import android.content.Context;
import android.graphics.Color;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;

import org.json.JSONObject;

/** Animasyonlu robot. Onerilen boyut 92dp x 92dp. Surukleyince yer degistirir. */
public class RobotView extends FrameLayout {
    private final WebView web;
    private final View touch;
    private boolean ready = false;
    private String pending = "";
    private Runnable onSettingsClosed;
    private Host host;
    private boolean settingsOpen = false;

    /** Robotu tasiyan pencere (sistem ustu veya uygulama ici). */
    public interface Host {
        void onDragStart();
        void onDrag(float dx, float dy);
        void onDragEnd();
        void onSettingsOpen();
        void onSettingsClose();
    }

    public void setHost(Host h) { host = h; }

    public RobotView(Context context) {
        super(context);
        web = new WebView(context);
        web.setBackgroundColor(Color.TRANSPARENT);
        web.setVerticalScrollBarEnabled(false);
        web.setHorizontalScrollBarEnabled(false);
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                ready = true;
                web.evaluateJavascript("skBot.mini();" + pending, null);
                pending = "";
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                if (url.startsWith("skbot://") && onSettingsClosed != null) onSettingsClosed.run();
                return true;
            }
        });
        web.loadUrl("file:///android_asset/robot.html");
        addView(web, new LayoutParams(-1, -1));

        touch = new View(context);
        addView(touch, new LayoutParams(-1, -1));
        final int slop = ViewConfiguration.get(context).getScaledTouchSlop();
        touch.setOnTouchListener(new OnTouchListener() {
            private float downX, downY, startX, startY;
            private boolean moved;
            private boolean longDone;
            private final Runnable longPress = new Runnable() {
                @Override
                public void run() {
                    longDone = true;
                    performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS);
                    openSettings(null);
                }
            };

            @Override
            public boolean onTouch(View v, MotionEvent e) {
                switch (e.getAction()) {
                    case MotionEvent.ACTION_DOWN:
                        downX = e.getRawX();
                        downY = e.getRawY();
                        startX = getX();
                        startY = getY();
                        moved = false;
                        longDone = false;
                        if (host != null) host.onDragStart();
                        if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                        removeCallbacks(longPress);
                        postDelayed(longPress, ViewConfiguration.getLongPressTimeout());
                        return true;
                    case MotionEvent.ACTION_MOVE:
                        float dx = e.getRawX() - downX;
                        float dy = e.getRawY() - downY;
                        if (Math.hypot(dx, dy) > slop) { moved = true; removeCallbacks(longPress); }
                        if (moved && !longDone) {
                            if (host != null) host.onDrag(dx, dy);
                            else { setX(startX + dx); setY(startY + dy); }
                        }
                        return true;
                    case MotionEvent.ACTION_CANCEL:
                        removeCallbacks(longPress);
                        return true;
                    case MotionEvent.ACTION_UP:
                        removeCallbacks(longPress);
                        if (moved && host != null) host.onDragEnd();
                        if (!moved && !longDone) {
                            run("document.getElementById('gbot').click()");
                            performClick();
                        }
                        return true;
                }
                return false;
            }
        });
    }

    private void run(String code) {
        if (ready) web.evaluateJavascript(code, null);
        else pending += code + ";";
    }

    /** Donen renkli isik ve kayan yazi. */
    public void say(String text) {
        run("skBot.say(" + JSONObject.quote(text) + ")");
    }

    /** Bos durusa doner. */
    public void stop() {
        run("skBot.stop()");
    }

    /** Renk: 0-359 */
    public void setHue(int degrees) {
        run("skBot.hue(" + degrees + ")");
    }

    /** happy, heart, wink, side, wow, sleepy, roll, angry, sad, star, dizzy, laugh, scan */
    public void express(String name) {
        run("skBot.express(" + JSONObject.quote(name) + ")");
    }

    /** Ayar penceresi. Cagirmadan once gorunumu tam ekran yap, kapaninca kucult. */
    public void openSettings(final Runnable closed) {
        onSettingsClosed = new Runnable() {
            private Runnable after;
            { after = closed; }
            @Override
            public void run() {
                touch.setVisibility(VISIBLE);
                settingsOpen = false;
                if (host != null) host.onSettingsClose();
                if (after != null) after.run();
            }
        };
        if (settingsOpen) return;
        settingsOpen = true;
        if (host != null) host.onSettingsOpen();
        touch.setVisibility(GONE);
        run("skBot.edit()");
    }
}
