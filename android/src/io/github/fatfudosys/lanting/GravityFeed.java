package io.github.fatfudosys.lanting;

import android.app.Activity;
import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.SystemClock;

/** 平板的重力方向（螢幕座標）。有變化才送，最多每秒約 15 次。 */
final class GravityFeed implements SensorEventListener {
    private final Activity act;
    private final PenStream out;
    private final SensorManager sm;
    private final Sensor sensor;
    private final boolean raw;
    private final float[] g = new float[3];
    private float[] last;
    private boolean have;
    private long sent;

    GravityFeed(Activity a, PenStream out) {
        act = a;
        this.out = out;
        sm = (SensorManager) a.getSystemService(Context.SENSOR_SERVICE);
        Sensor s = sm == null ? null : sm.getDefaultSensor(Sensor.TYPE_GRAVITY);
        raw = s == null;
        sensor = s != null || sm == null ? s : sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
    }

    void start() { last = null; have = false; if (sensor != null) sm.registerListener(this, sensor, 50000); }

    void stop() { if (sensor != null) sm.unregisterListener(this); }

    /** 網頁重新載入後要再送一次。 */
    void resend() { last = null; }

    @Override public void onSensorChanged(SensorEvent e) {
        float k = raw && have ? .12f : 1f;   // 沒有重力感測器時，用加速度計平滑後代替
        for (int i = 0; i < 3; i++) g[i] += (e.values[i] - g[i]) * k;
        have = true;
        long now = SystemClock.uptimeMillis();
        if (now - sent < 66 || !out.isReady()) return;
        float[] v = PenStream.toScreen(g[0], g[1], g[2], act.getWindowManager().getDefaultDisplay().getRotation());
        if (v == null || last != null && v[0] * last[0] + v[1] * last[1] + v[2] * last[2] > .99996f) return;   // 小於約 0.5° 不送
        last = v;
        sent = now;
        out.gravity(now, v[0], v[1], v[2]);
        out.flush(now);
    }

    @Override public void onAccuracyChanged(Sensor s, int a) { }
}
