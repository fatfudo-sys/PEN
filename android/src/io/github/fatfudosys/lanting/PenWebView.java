package io.github.fatfudosys.lanting;

import android.content.Context;
import android.os.Build;
import android.os.SystemClock;
import android.view.InputDevice;
import android.view.MotionEvent;
import android.view.View;
import android.webkit.ValueCallback;
import android.webkit.WebView;

/** 會把 S Pen 的懸浮高度、傾角、壓力和每個歷史取樣一起交給網頁的 WebView。 */
final class PenWebView extends WebView implements PenStream.Sink {
    final PenStream pen = new PenStream(this);
    private final ValueCallback<String> done = new ValueCallback<String>() {
        @Override public void onReceiveValue(String v) { pen.done(SystemClock.uptimeMillis()); }
    };

    PenWebView(Context c) {
        super(c);
        setOnLongClickListener(new View.OnLongClickListener() {
            @Override public boolean onLongClick(View v) { return true; }   // 寫字時不要跳出選字
        });
        setLongClickable(false);
        setHapticFeedbackEnabled(false);
        setOverScrollMode(OVER_SCROLL_NEVER);
        setVerticalScrollBarEnabled(false);
        setHorizontalScrollBarEnabled(false);
        if (Build.VERSION.SDK_INT >= 33) setAutoHandwritingEnabled(false);
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        if (Build.VERSION.SDK_INT >= 30) requestUnbufferedDispatch(InputDevice.SOURCE_CLASS_POINTER);   // 不等畫面更新，取樣一到就送
    }

    @Override public void send(String js) { evaluateJavascript(js, done); }

    private static boolean stylus(MotionEvent e) {
        int t = e.getToolType(e.getActionIndex());
        return t == MotionEvent.TOOL_TYPE_STYLUS || t == MotionEvent.TOOL_TYPE_ERASER;
    }

    private static int button(MotionEvent e, int raw) {
        int b = e.getButtonState();
        return raw >= 211 && raw <= 214 || (b & (MotionEvent.BUTTON_STYLUS_PRIMARY | MotionEvent.BUTTON_STYLUS_SECONDARY | MotionEvent.BUTTON_SECONDARY)) != 0 ? 1 : 0;
    }

    private void put(int act, MotionEvent e, int i, int btn) {
        for (int h = 0, n = act == PenStream.MOVE || act == PenStream.HOVER ? e.getHistorySize() : 0; h < n; h++)
            pen.add(act, e.getHistoricalEventTime(h), e.getHistoricalX(i, h), e.getHistoricalY(i, h), e.getHistoricalPressure(i, h),
                    e.getHistoricalAxisValue(MotionEvent.AXIS_DISTANCE, i, h), e.getHistoricalAxisValue(MotionEvent.AXIS_TILT, i, h),
                    e.getHistoricalOrientation(i, h), btn);
        pen.add(act, e.getEventTime(), e.getX(i), e.getY(i), e.getPressure(i), e.getAxisValue(MotionEvent.AXIS_DISTANCE, i),
                e.getAxisValue(MotionEvent.AXIS_TILT, i), e.getOrientation(i), btn);
    }

    @Override public boolean dispatchTouchEvent(MotionEvent e) {
        if (pen.isReady() && stylus(e)) {
            int raw = e.getActionMasked(), i = e.getActionIndex(), b = button(e, raw), act = -1;
            switch (PenStream.standardAction(raw)) {
                case MotionEvent.ACTION_DOWN: case MotionEvent.ACTION_POINTER_DOWN: act = PenStream.DOWN; break;
                case MotionEvent.ACTION_MOVE: act = PenStream.MOVE; break;
                case MotionEvent.ACTION_UP: case MotionEvent.ACTION_POINTER_UP: act = PenStream.UP; break;
                case MotionEvent.ACTION_CANCEL: act = PenStream.CANCEL; break;
                default:
            }
            if (act >= 0) { put(act, e, i, b); pen.flush(SystemClock.uptimeMillis()); }
        }
        return super.dispatchTouchEvent(e);
    }

    @Override protected boolean dispatchHoverEvent(MotionEvent e) {
        if (pen.isReady() && stylus(e)) {
            int a = e.getActionMasked();
            put(a == MotionEvent.ACTION_HOVER_EXIT ? PenStream.EXIT : PenStream.HOVER, e, e.getActionIndex(), button(e, a));
            pen.flush(SystemClock.uptimeMillis());
        }
        return super.dispatchHoverEvent(e);
    }
}
