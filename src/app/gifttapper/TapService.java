package app.gifttapper;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.view.*;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityWindowInfo;
import android.widget.*;

public final class TapService extends AccessibilityService {
    static TapService connected;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable tick = this::tapNext;
    private WindowManager windows;
    private SharedPreferences config;
    private View overlay;
    private Cycle cycle;
    private boolean paused;
    private boolean inFlight;
    private long readyAt;

    @Override protected void onServiceConnected() {
        connected = this;
        windows = getSystemService(WindowManager.class);
        config = getSharedPreferences("config", MODE_PRIVATE);
        showMenu(false);
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent event) {
        if (cycle != null && !matchesTarget()) stop("게임 화면이 바뀌어 중지했어요.");
    }

    @Override public void onInterrupt() { stop(null); }

    @Override public void onDestroy() {
        if (connected == this) connected = null;
        stop(null);
        removeOverlay();
        super.onDestroy();
    }

    void showMenu(boolean expanded) {
        removeOverlay();
        if (!expanded) {
            TextView circle = new TextView(this);
            circle.setText("선물");
            circle.setTextColor(Color.WHITE);
            circle.setTextSize(12);
            circle.setGravity(Gravity.CENTER);
            circle.setContentDescription("선물 탭 메뉴 열기");
            GradientDrawable background = new GradientDrawable();
            background.setShape(GradientDrawable.OVAL);
            background.setColor(cycle != null && !paused ? 0xff0b8069 : 0xff253752);
            circle.setBackground(background);
            circle.setOnClickListener(v -> showMenu(true));
            attach(circle, dp(48), dp(48), dp(8), dp(8));
            return;
        }

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(8), dp(4), dp(8), dp(4));
        panel.setBackgroundColor(0xfff4f7fc);
        addButton(panel, "자동 뽑기 (" + config.getInt("count", 3) + "회)", cycle == null, this::start);
        addButton(panel, "멈추기", cycle != null && !paused, () -> {
            paused = true;
            handler.removeCallbacks(tick);
            showMenu(false);
        });
        addButton(panel, "재개하기", cycle != null && paused, () -> {
            paused = false;
            showMenu(false);
            schedule();
        });
        addButton(panel, "계속 뽑기 위치 지정" + mark("continue"), cycle == null, () -> pick("continue"));
        addButton(panel, "상자 위치 지정" + mark("box"), cycle == null, () -> pick("box"));
        addButton(panel, "종료하기", true, () -> {
            stop(null);
            removeOverlay();
        });
        addButton(panel, "메뉴 접기", true, () -> showMenu(false));
        attach(panel, -2, -2, dp(8), dp(8));
    }

    private String mark(String key) { return config.contains(key + "X") ? " ✓" : ""; }

    private void addButton(LinearLayout panel, String label, boolean enabled, Runnable action) {
        Button button = new Button(this);
        button.setText(label);
        button.setEnabled(enabled);
        button.setOnClickListener(v -> action.run());
        panel.addView(button);
    }

    private void pick(String key) {
        String target = activePackage();
        if (target.isEmpty() || target.equals(getPackageName()) || !landscape()) {
            tell("쿠키런을 가로로 연 상태에서 위치를 지정하세요.");
            return;
        }
        String layout = layoutKey();
        removeOverlay();
        android.widget.FrameLayout picker = new android.widget.FrameLayout(this);
        picker.setBackgroundColor(0x22000000);
        TextView hint = new TextView(this);
        hint.setText(key.equals("continue") ? "‘계속 뽑기’ 버튼을 한 번 터치하세요" : "고를 상자 위치를 한 번 터치하세요");
        hint.setTextColor(Color.WHITE);
        hint.setBackgroundColor(0xdd253752);
        hint.setPadding(dp(12), dp(8), dp(12), dp(8));
        FrameLayout.LayoutParams top = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        picker.addView(hint, top);
        Button cancel = new Button(this);
        cancel.setText("취소");
        cancel.setOnClickListener(v -> showMenu(false));
        picker.addView(cancel, new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.LEFT));
        picker.setOnTouchListener((view, event) -> {
            if (event.getActionMasked() == MotionEvent.ACTION_UP) {
                if (!target.equals(activePackage()) || !layout.equals(layoutKey())) {
                    tell("화면이 바뀌었어요. 다시 지정하세요.");
                } else {
                    config.edit().putFloat(key + "X", event.getRawX()).putFloat(key + "Y", event.getRawY())
                        .putString(key + "App", target).putString(key + "Layout", layout).apply();
                    tell("위치를 저장했어요.");
                }
                showMenu(false);
            }
            return true;
        });
        attach(picker, -1, -1, 0, 0);
    }

    private void start() {
        if (!matchesTarget()) {
            tell("같은 게임과 가로 방향에서 두 위치를 지정하세요.");
            return;
        }
        cycle = new Cycle(config.getInt("count", 3));
        paused = false;
        showMenu(false);
        // Let the menu close and the triggering touch finish before dispatching.
        readyAt = android.os.SystemClock.uptimeMillis() + 250;
        schedule();
    }

    private void schedule() {
        handler.removeCallbacks(tick);
        if (cycle != null && !paused && !inFlight) handler.postAtTime(tick, readyAt);
    }

    private void tapNext() {
        Cycle current = cycle;
        if (current == null || paused) return;
        if (!matchesTarget()) {
            stop("게임 화면이 바뀌어 중지했어요.");
            return;
        }
        if (current.isDone()) {
            stop("설정한 횟수만큼 탭을 보냈어요.");
            return;
        }
        String point = current.isContinue() ? "continue" : "box";
        Path path = new Path();
        path.moveTo(config.getFloat(point + "X", 0), config.getFloat(point + "Y", 0));
        GestureDescription gesture = new GestureDescription.Builder()
            .addStroke(new GestureDescription.StrokeDescription(path, 0, 45)).build();
        inFlight = true;
        if (!dispatchGesture(gesture, new GestureResultCallback() {
            @Override public void onCompleted(GestureDescription unused) {
                inFlight = false;
                if (cycle == current) readyAt = android.os.SystemClock.uptimeMillis() + current.advance();
                schedule();
            }
            @Override public void onCancelled(GestureDescription unused) {
                inFlight = false;
                if (cycle == current) stop("탭이 취소되어 중지했어요.");
                else schedule();
            }
        }, handler)) {
            inFlight = false;
            stop("탭을 보내지 못해 중지했어요.");
        }
    }

    private boolean matchesTarget() {
        String target = activePackage();
        String layout = layoutKey();
        return !target.isEmpty() && landscape()
            && target.equals(config.getString("continueApp", ""))
            && target.equals(config.getString("boxApp", ""))
            && layout.equals(config.getString("continueLayout", ""))
            && layout.equals(config.getString("boxLayout", ""));
    }

    private String activePackage() {
        // Touching the overlay can make it active. Use the input-focused app window.
        for (AccessibilityWindowInfo window : getWindows()) {
            if (window.getType() != AccessibilityWindowInfo.TYPE_APPLICATION || !window.isFocused()) continue;
            AccessibilityNodeInfo root = window.getRoot();
            if (root != null && root.getPackageName() != null) return root.getPackageName().toString();
        }
        return "";
    }

    private boolean landscape() {
        Rect bounds = windows.getMaximumWindowMetrics().getBounds();
        return bounds.width() > bounds.height();
    }

    private String layoutKey() {
        Rect bounds = windows.getMaximumWindowMetrics().getBounds();
        return bounds.width() + "x" + bounds.height() + "/" + windows.getDefaultDisplay().getRotation();
    }

    private void stop(String message) {
        handler.removeCallbacks(tick);
        cycle = null;
        paused = false;
        if (message != null && overlay != null) {
            showMenu(false);
            tell(message);
        }
    }

    private void tell(String message) { Toast.makeText(this, message, Toast.LENGTH_SHORT).show(); }

    private void attach(View view, int width, int height, int x, int y) {
        WindowManager.LayoutParams params = new WindowManager.LayoutParams(width, height,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                | WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
            PixelFormat.TRANSLUCENT);
        params.gravity = Gravity.TOP | Gravity.LEFT;
        params.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS;
        params.x = x;
        params.y = y;
        windows.addView(view, params);
        overlay = view;
    }

    private void removeOverlay() {
        if (overlay != null) {
            windows.removeViewImmediate(overlay);
            overlay = null;
        }
    }

    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }
}
