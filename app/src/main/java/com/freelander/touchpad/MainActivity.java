package com.freelander.touchpad;

import android.app.Activity;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.Bundle;
import android.os.Handler;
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
        hint.setText("1 палец: курсор и клик  ·  2: прокрутка, масштаб, назад/вперёд  ·  3: вкладки  ·  2 касания: ПКМ");
        hint.setTextColor(COLOR_MUTED);
        hint.setTextSize(9);
        hint.setMaxLines(2);
        hint.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams hintParams = new LinearLayout.LayoutParams(-1, dp(30));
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
        private static final int MODE_IDLE = 0;
        private static final int MODE_ONE_FINGER = 1;
        private static final int MODE_TWO_FINGERS = 2;
        private static final int MODE_THREE_FINGERS = 3;

        private static final int TWO_PENDING = 0;
        private static final int TWO_SCROLL = 1;
        private static final int TWO_PINCH = 2;
        private static final int TWO_HORIZONTAL_SWIPE = 3;

        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float touchSlop = ViewConfiguration.get(MainActivity.this).getScaledTouchSlop();
        private final float pinchSlop = dp(10);
        private final Handler touchHandler = new Handler();
        private final Runnable armLongPress = new Runnable() {
            @Override
            public void run() {
                // Drag starts only after a stationary long press followed by movement.
                if (fingerDown && gestureMode == MODE_ONE_FINGER && !moved) {
                    longPressReady = true;
                }
            }
        };

        private float sensitivity = 1.8f;

        // One-finger cursor / drag state.
        private float lastX;
        private float lastY;
        private float downX;
        private float downY;
        private float movementRemainderX;
        private float movementRemainderY;
        private long downTime;
        private boolean moved;
        private boolean dragging;
        private boolean fingerDown;
        private boolean longPressReady;

        // Multi-touch state. Pointer IDs are retained so pointer order does not matter.
        private int gestureMode = MODE_IDLE;
        private int pointerA = -1;
        private int pointerB = -1;
        private int twoFingerMode = TWO_PENDING;
        private float twoStartCenterX;
        private float twoStartCenterY;
        private float twoLastCenterX;
        private float twoLastCenterY;
        private float twoStartDistance;
        private float twoLastDistance;
        private float scrollAccumulator;
        private float zoomAccumulator;
        private boolean twoFingerTapCandidate;
        private long multiGestureStartTime;
        private float multiTotalX;
        private float multiTotalY;

        // Three-finger swipe state.
        private float threeStartCenterX;
        private float threeStartCenterY;
        private float threeLastCenterX;
        private float threeLastCenterY;
        private boolean threeFingerMoved;

        TouchSurface() {
            super(MainActivity.this);
            setBackgroundColor(COLOR_PAD);
            setFocusable(true);
            setClickable(true);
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
            canvas.drawText("1 палец: курсор  ·  2 пальца: жесты", cx, cy + dp(42), paint);
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            final int action = event.getActionMasked();

            switch (action) {
                case MotionEvent.ACTION_DOWN:
                    beginSingleFinger(event);
                    return true;

                case MotionEvent.ACTION_POINTER_DOWN:
                    if (event.getPointerCount() == 2) {
                        beginTwoFingerGesture(event);
                    } else if (event.getPointerCount() == 3) {
                        beginThreeFingerGesture(event);
                    } else {
                        cancelCurrentGesture();
                        gestureMode = MODE_IDLE;
                    }
                    return true;

                case MotionEvent.ACTION_MOVE:
                    if (gestureMode == MODE_ONE_FINGER && event.getPointerCount() == 1) {
                        handleSingleFingerMove(event);
                    } else if (gestureMode == MODE_TWO_FINGERS && event.getPointerCount() >= 2) {
                        handleTwoFingerMove(event);
                    } else if (gestureMode == MODE_THREE_FINGERS && event.getPointerCount() >= 3) {
                        handleThreeFingerMove(event);
                    }
                    return true;

                case MotionEvent.ACTION_POINTER_UP:
                    if (gestureMode == MODE_TWO_FINGERS && event.getPointerCount() == 2) {
                        finishTwoFingerGesture(event.getEventTime());
                    } else if (gestureMode == MODE_THREE_FINGERS && event.getPointerCount() == 3) {
                        finishThreeFingerGesture();
                    }
                    return true;

                case MotionEvent.ACTION_UP:
                    if (gestureMode == MODE_ONE_FINGER) {
                        finishSingleFinger(event);
                    }
                    resetGestureState();
                    return true;

                case MotionEvent.ACTION_CANCEL:
                    cancelCurrentGesture();
                    resetGestureState();
                    return true;
            }
            return true;
        }

        private void beginSingleFinger(MotionEvent event) {
            touchHandler.removeCallbacks(armLongPress);
            gestureMode = MODE_ONE_FINGER;
            fingerDown = true;
            longPressReady = false;
            downX = lastX = event.getX(0);
            downY = lastY = event.getY(0);
            downTime = event.getEventTime();
            moved = false;
            dragging = false;
            movementRemainderX = 0f;
            movementRemainderY = 0f;
            touchHandler.postDelayed(armLongPress, ViewConfiguration.getLongPressTimeout());
        }

        private void handleSingleFingerMove(MotionEvent event) {
            float x = event.getX(0);
            float y = event.getY(0);
            float totalX = x - downX;
            float totalY = y - downY;

            if (!moved && (Math.abs(totalX) > touchSlop || Math.abs(totalY) > touchSlop)) {
                moved = true;
                touchHandler.removeCallbacks(armLongPress);
                if (longPressReady && !dragging) {
                    dragging = true;
                    if (server != null) server.button(1, true);
                }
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

        private void finishSingleFinger(MotionEvent event) {
            touchHandler.removeCallbacks(armLongPress);
            fingerDown = false;
            if (dragging) {
                if (server != null) server.button(1, false);
            } else if (event.getEventTime() - downTime < ViewConfiguration.getLongPressTimeout()
                    && !moved) {
                if (server != null) {
                    server.button(1, true);
                    server.button(1, false);
                }
                performClick();
            }
        }

        private void beginTwoFingerGesture(MotionEvent event) {
            touchHandler.removeCallbacks(armLongPress);
            releaseDragIfNeeded();
            fingerDown = false;
            gestureMode = MODE_TWO_FINGERS;
            twoFingerMode = TWO_PENDING;
            pointerA = event.getPointerId(0);
            pointerB = event.getPointerId(1);

            float x1 = event.getX(0);
            float y1 = event.getY(0);
            float x2 = event.getX(1);
            float y2 = event.getY(1);
            twoStartCenterX = twoLastCenterX = (x1 + x2) / 2f;
            twoStartCenterY = twoLastCenterY = (y1 + y2) / 2f;
            twoStartDistance = twoLastDistance = distance(x1, y1, x2, y2);
            multiGestureStartTime = event.getEventTime();
            multiTotalX = 0f;
            multiTotalY = 0f;
            scrollAccumulator = 0f;
            zoomAccumulator = 0f;
            twoFingerTapCandidate = true;
        }

        private void handleTwoFingerMove(MotionEvent event) {
            int indexA = event.findPointerIndex(pointerA);
            int indexB = event.findPointerIndex(pointerB);
            if (indexA < 0 || indexB < 0) return;

            float x1 = event.getX(indexA);
            float y1 = event.getY(indexA);
            float x2 = event.getX(indexB);
            float y2 = event.getY(indexB);
            float centerX = (x1 + x2) / 2f;
            float centerY = (y1 + y2) / 2f;
            float currentDistance = distance(x1, y1, x2, y2);
            multiTotalX = centerX - twoStartCenterX;
            multiTotalY = centerY - twoStartCenterY;

            float centerTravel = (float) Math.sqrt(multiTotalX * multiTotalX + multiTotalY * multiTotalY);
            float pinchChange = currentDistance - twoStartDistance;

            if (twoFingerMode == TWO_PENDING) {
                // A pinch changes the distance between the contacts; scrolling/swiping
                // mainly translates their centre. Compare both to avoid false zooms.
                if (Math.abs(pinchChange) > pinchSlop && Math.abs(pinchChange) > centerTravel * 0.70f) {
                    twoFingerMode = TWO_PINCH;
                    twoFingerTapCandidate = false;
                    applyPinchDelta(pinchChange);
                } else if (centerTravel > touchSlop * 1.5f) {
                    if (Math.abs(multiTotalX) > Math.abs(multiTotalY) * 1.20f) {
                        twoFingerMode = TWO_HORIZONTAL_SWIPE;
                        twoFingerTapCandidate = false;
                    } else if (Math.abs(multiTotalY) > Math.abs(multiTotalX) * 1.15f) {
                        twoFingerMode = TWO_SCROLL;
                        twoFingerTapCandidate = false;
                        applyScrollDelta(centerY - twoLastCenterY);
                    }
                }
            } else if (twoFingerMode == TWO_SCROLL) {
                applyScrollDelta(centerY - twoLastCenterY);
            } else if (twoFingerMode == TWO_PINCH) {
                applyPinchDelta(currentDistance - twoLastDistance);
            }

            if (centerTravel > touchSlop * 1.2f || Math.abs(pinchChange) > pinchSlop) {
                twoFingerTapCandidate = false;
            }
            twoLastCenterX = centerX;
            twoLastCenterY = centerY;
            twoLastDistance = currentDistance;
        }

        private void applyScrollDelta(float deltaY) {
            scrollAccumulator += -deltaY * 3.0f;
            while (scrollAccumulator >= 120f) {
                if (server != null) server.scroll(120);
                scrollAccumulator -= 120f;
            }
            while (scrollAccumulator <= -120f) {
                if (server != null) server.scroll(-120);
                scrollAccumulator += 120f;
            }
        }

        private void applyPinchDelta(float deltaDistance) {
            // Ctrl + mouse wheel is understood by browsers, document viewers and many apps.
            zoomAccumulator += deltaDistance * 4.0f;
            while (zoomAccumulator >= 120f) {
                if (server != null) server.zoom(120);
                zoomAccumulator -= 120f;
            }
            while (zoomAccumulator <= -120f) {
                if (server != null) server.zoom(-120);
                zoomAccumulator += 120f;
            }
        }

        private void finishTwoFingerGesture(long eventTime) {
            if (twoFingerMode == TWO_HORIZONTAL_SWIPE) {
                float threshold = Math.max(dp(70), getWidth() * 0.16f);
                if (Math.abs(multiTotalX) >= threshold && Math.abs(multiTotalX) > Math.abs(multiTotalY) * 1.20f) {
                    // Swipe right = browser/document back; swipe left = forward.
                    if (server != null) server.navigateBack(multiTotalX > 0f);
                }
            } else if (twoFingerMode == TWO_PENDING && twoFingerTapCandidate
                    && eventTime - multiGestureStartTime <= 350L) {
                // A two-finger tap behaves like a right mouse click.
                if (server != null) {
                    server.button(2, true);
                    server.button(2, false);
                }
                performClick();
            }
            gestureMode = MODE_IDLE;
            pointerA = -1;
            pointerB = -1;
            twoFingerTapCandidate = false;
        }

        private void beginThreeFingerGesture(MotionEvent event) {
            touchHandler.removeCallbacks(armLongPress);
            releaseDragIfNeeded();
            fingerDown = false;
            gestureMode = MODE_THREE_FINGERS;
            threeStartCenterX = threeLastCenterX = averageX(event, 3);
            threeStartCenterY = threeLastCenterY = averageY(event, 3);
            multiGestureStartTime = event.getEventTime();
            multiTotalX = 0f;
            multiTotalY = 0f;
            threeFingerMoved = false;
        }

        private void handleThreeFingerMove(MotionEvent event) {
            float centerX = averageX(event, 3);
            float centerY = averageY(event, 3);
            multiTotalX = centerX - threeStartCenterX;
            multiTotalY = centerY - threeStartCenterY;
            float travel = (float) Math.sqrt(multiTotalX * multiTotalX + multiTotalY * multiTotalY);
            if (travel > touchSlop * 1.5f) threeFingerMoved = true;
            threeLastCenterX = centerX;
            threeLastCenterY = centerY;
        }

        private void finishThreeFingerGesture() {
            float threshold = Math.max(dp(75), getWidth() * 0.17f);
            if (threeFingerMoved && Math.abs(multiTotalX) >= threshold
                    && Math.abs(multiTotalX) > Math.abs(multiTotalY) * 1.20f) {
                // Swipe left = next tab; swipe right = previous tab.
                if (server != null) server.switchTab(multiTotalX < 0f);
            }
            gestureMode = MODE_IDLE;
        }

        private float averageX(MotionEvent event, int count) {
            float total = 0f;
            int n = Math.min(count, event.getPointerCount());
            for (int i = 0; i < n; i++) total += event.getX(i);
            return n == 0 ? 0f : total / n;
        }

        private float averageY(MotionEvent event, int count) {
            float total = 0f;
            int n = Math.min(count, event.getPointerCount());
            for (int i = 0; i < n; i++) total += event.getY(i);
            return n == 0 ? 0f : total / n;
        }

        private float distance(float x1, float y1, float x2, float y2) {
            float dx = x2 - x1;
            float dy = y2 - y1;
            return (float) Math.sqrt(dx * dx + dy * dy);
        }

        private void releaseDragIfNeeded() {
            if (dragging && server != null) server.button(1, false);
            dragging = false;
        }

        private void cancelCurrentGesture() {
            touchHandler.removeCallbacks(armLongPress);
            fingerDown = false;
            releaseDragIfNeeded();
        }

        private void resetGestureState() {
            touchHandler.removeCallbacks(armLongPress);
            fingerDown = false;
            gestureMode = MODE_IDLE;
            pointerA = -1;
            pointerB = -1;
            moved = false;
            dragging = false;
            longPressReady = false;
            twoFingerTapCandidate = false;
            twoFingerMode = TWO_PENDING;
        }

        @Override
        protected void onDetachedFromWindow() {
            cancelCurrentGesture();
            resetGestureState();
            super.onDetachedFromWindow();
        }

        @Override
        public boolean performClick() {
            super.performClick();
            return true;
        }
    }
}