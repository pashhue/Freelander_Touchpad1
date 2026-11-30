package com.freelander.touchpad;

import android.app.Activity;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.Bundle;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

public class MainActivity extends Activity {
    private static final int COLOR_BG = 0xFF10151D;
    private static final int COLOR_PANEL = 0xFF1A2430;
    private static final int COLOR_PAD = 0xFF151E28;
    private static final int COLOR_TEXT = 0xFFEAF0F5;
    private static final int COLOR_MUTED = 0xFF91A0AE;
    private static final int COLOR_ACCENT = 0xFFB7F34A;

    private TouchpadServer server;
    private TextView statusView;
    private TextView sensitivityValue;
    private TouchSurface touchSurface;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        buildInterface();

        server = new TouchpadServer(new TouchpadServer.StatusListener() {
            @Override
            public void onStatus(final String message, final boolean connected) {
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (statusView != null) {
                            statusView.setText(message);
                            statusView.setTextColor(connected ? COLOR_ACCENT : COLOR_MUTED);
                        }
                    }
                });
            }
        });
        server.start();
    }

    private void buildInterface() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(16), dp(10), dp(16), dp(12));
        root.setBackgroundColor(COLOR_BG);

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        TextView title = new TextView(this);
        title.setText("FREELANDER  /  TOUCHPAD");
        title.setTextColor(COLOR_TEXT);
        title.setTextSize(17);
        title.setTypeface(null, 1);
        header.addView(title, new LinearLayout.LayoutParams(0, dp(36), 1));

        statusView = new TextView(this);
        statusView.setText("Запуск сервера...");
        statusView.setTextColor(COLOR_MUTED);
        statusView.setTextSize(13);
        statusView.setGravity(Gravity.CENTER_VERTICAL | Gravity.RIGHT);
        header.addView(statusView, new LinearLayout.LayoutParams(-2, dp(36)));
        root.addView(header, new LinearLayout.LayoutParams(-1, dp(38)));

        LinearLayout sensitivityRow = new LinearLayout(this);
        sensitivityRow.setOrientation(LinearLayout.HORIZONTAL);
        sensitivityRow.setGravity(Gravity.CENTER_VERTICAL);
        sensitivityRow.setPadding(dp(2), 0, dp(2), dp(5));

        TextView sensitivityLabel = new TextView(this);
        sensitivityLabel.setText("Чувствительность");
        sensitivityLabel.setTextColor(COLOR_MUTED);
        sensitivityLabel.setTextSize(12);
        sensitivityRow.addView(sensitivityLabel, new LinearLayout.LayoutParams(dp(125), dp(34)));

        SeekBar sensitivity = new SeekBar(this);
        sensitivity.setMax(250);
        sensitivity.setProgress(130); // 1.8x by default
        sensitivityRow.addView(sensitivity, new LinearLayout.LayoutParams(0, dp(34), 1));

        sensitivityValue = new TextView(this);
        sensitivityValue.setText("1.8×");
        sensitivityValue.setTextColor(COLOR_ACCENT);
        sensitivityValue.setTextSize(13);
        sensitivityValue.setGravity(Gravity.CENTER_VERTICAL | Gravity.RIGHT);
        sensitivityRow.addView(sensitivityValue, new LinearLayout.LayoutParams(dp(48), dp(34)));
        root.addView(sensitivityRow, new LinearLayout.LayoutParams(-1, dp(40)));

        touchSurface = new TouchSurface();
        LinearLayout.LayoutParams padParams = new LinearLayout.LayoutParams(-1, 0, 1);
        padParams.topMargin = dp(4);
        padParams.bottomMargin = dp(10);
        root.addView(touchSurface, padParams);

        LinearLayout buttons = new LinearLayout(this);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        buttons.setGravity(Gravity.CENTER);

        TextView leftButton = createMouseButton("ЛЕВАЯ КНОПКА", true);
        LinearLayout.LayoutParams leftParams = new LinearLayout.LayoutParams(0, dp(54), 1);
        leftParams.rightMargin = dp(6);
        buttons.addView(leftButton, leftParams);

        TextView rightButton = createMouseButton("ПРАВАЯ КНОПКА", false);
        LinearLayout.LayoutParams rightParams = new LinearLayout.LayoutParams(0, dp(54), 1);
        rightParams.leftMargin = dp(6);
        buttons.addView(rightButton, rightParams);
        root.addView(buttons, new LinearLayout.LayoutParams(-1, dp(54)));

        TextView hint = new TextView(this);
        hint.setText("1 палец: курсор и клик   ·   2 пальца: прокрутка   ·   долгое удержание: перетаскивание");
        hint.setTextColor(COLOR_MUTED);
        hint.setTextSize(10);
        hint.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams hintParams = new LinearLayout.LayoutParams(-1, dp(24));
        hintParams.topMargin = dp(3);
        root.addView(hint, hintParams);

        sensitivity.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                float value = 0.5f + (progress / 100.0f);
                if (touchSurface != null) touchSurface.setSensitivity(value);
                sensitivityValue.setText(String.format(java.util.Locale.US, "%.1f×", value));
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) { }
            @Override public void onStopTrackingTouch(SeekBar seekBar) { }
        });

        setContentView(root);
        touchSurface.setSensitivity(1.8f);
    }

    private TextView createMouseButton(String text, final boolean left) {
        final TextView button = new TextView(this);
        button.setText(text);
        button.setTextColor(COLOR_TEXT);
        button.setTextSize(12);
        button.setTypeface(null, 1);
        button.setGravity(Gravity.CENTER);
        button.setBackgroundColor(COLOR_PANEL);
        button.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View view, MotionEvent event) {
                int action = event.getAction();
                int buttonCode = left ? 1 : 2;
                if (action == MotionEvent.ACTION_DOWN) {
                    button.setBackgroundColor(0xFF344354);
                    if (server != null) server.button(buttonCode, true);
                    return true;
                }
                if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                    button.setBackgroundColor(COLOR_PANEL);
                    if (server != null) server.button(buttonCode, false);
                    return true;
                }
                return true;
            }
        });
        return button;
    }

    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    @Override
    protected void onDestroy() {
        if (server != null) {
            server.stop();
            server = null;
        }
        super.onDestroy();
    }

    private class TouchSurface extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float touchSlop = ViewConfiguration.get(MainActivity.this).getScaledTouchSlop();
        private float sensitivity = 1.8f;
        private float lastX;
        private float lastY;
        private float downX;
        private float downY;
        private float lastScrollY;
        private float scrollAccumulator;
        private float movementRemainderX;
        private float movementRemainderY;
        private long downTime;
        private boolean moved;
        private boolean dragging;
        private int gestureMode; // 1 = one finger, 2 = two-finger scroll

        TouchSurface() {
            super(MainActivity.this);
            setBackgroundColor(COLOR_PAD);
            setFocusable(true);
        }

        void setSensitivity(float value) {
            sensitivity = value;
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            float w = getWidth();
            float h = getHeight();
            float inset = dp(1);

            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(dp(1));
            paint.setColor(0xFF2A3847);
            canvas.drawRoundRect(new RectF(inset, inset, w - inset, h - inset), dp(12), dp(12), paint);

            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xFF253241);
            float cx = w / 2f;
            float cy = h / 2f;
            canvas.drawCircle(cx, cy - dp(16), dp(14), paint);
            paint.setColor(COLOR_PAD);
            canvas.drawCircle(cx, cy - dp(16), dp(5), paint);

            paint.setColor(COLOR_TEXT);
            paint.setTextSize(dp(15));
            paint.setTextAlign(Paint.Align.CENTER);
            canvas.drawText("СЕНСОРНАЯ ОБЛАСТЬ", cx, cy + dp(18), paint);
            paint.setColor(COLOR_MUTED);
            paint.setTextSize(dp(11));
            canvas.drawText("Проводите пальцем, чтобы двигать курсор", cx, cy + dp(42), paint);
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            int action = event.getActionMasked();
            switch (action) {
                case MotionEvent.ACTION_DOWN:
                    gestureMode = 1;
                    downX = lastX = event.getX(0);
                    downY = lastY = event.getY(0);
                    downTime = event.getEventTime();
                    moved = false;
                    dragging = false;
                    scrollAccumulator = 0f;
                    movementRemainderX = 0f;
                    movementRemainderY = 0f;
                    return true;

                case MotionEvent.ACTION_POINTER_DOWN:
                    if (event.getPointerCount() >= 2) {
                        gestureMode = 2;
                        lastScrollY = (event.getY(0) + event.getY(1)) / 2f;
                        scrollAccumulator = 0f;
                        moved = true;
                    }
                    return true;

                case MotionEvent.ACTION_MOVE:
                    if (gestureMode == 2 && event.getPointerCount() >= 2) {
                        float currentY = (event.getY(0) + event.getY(1)) / 2f;
                        float dy = currentY - lastScrollY;
                        lastScrollY = currentY;
                        scrollAccumulator += -dy * 3.0f;
                        while (scrollAccumulator >= 120f) {
                            if (server != null) server.scroll(120);
                            scrollAccumulator -= 120f;
                        }
                        while (scrollAccumulator <= -120f) {
                            if (server != null) server.scroll(-120);
                            scrollAccumulator += 120f;
                        }
                    } else if (gestureMode == 1 && event.getPointerCount() == 1) {
                        float x = event.getX(0);
                        float y = event.getY(0);
                        float totalX = x - downX;
                        float totalY = y - downY;
                        if (!moved && (Math.abs(totalX) > touchSlop || Math.abs(totalY) > touchSlop)) {
                            moved = true;
                        }

                        long heldMs = event.getEventTime() - downTime;
                        if (!dragging && heldMs >= 450 && moved) {
                            dragging = true;
                            if (server != null) server.button(1, true);
                        }

                        if (moved) {
                            float scaledX = (x - lastX) * sensitivity + movementRemainderX;
                            float scaledY = (y - lastY) * sensitivity + movementRemainderY;
                            int dx = Math.round(scaledX);
                            int dy = Math.round(scaledY);
                            movementRemainderX = scaledX - dx;
                            movementRemainderY = scaledY - dy;
                            if (server != null) server.move(dx, dy);
                        }
                        lastX = x;
                        lastY = y;
                    }
                    return true;

                case MotionEvent.ACTION_POINTER_UP:
                    return true;

                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    if (dragging) {
                        if (server != null) server.button(1, false);
                    } else if (action == MotionEvent.ACTION_UP && gestureMode == 1 && !moved && (event.getEventTime() - downTime) < 450) {
                        if (server != null) {
                            server.button(1, true);
                            server.button(1, false);
                        }
                        performClick();
                    }
                    gestureMode = 0;
                    dragging = false;
                    moved = false;
                    return true;
            }
            return true;
        }

        @Override
        public boolean performClick() {
            super.performClick();
            return true;
        }
    }
}
