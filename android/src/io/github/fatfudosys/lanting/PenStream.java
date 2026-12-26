package io.github.fatfudosys.lanting;

/**
 * 把筆的取樣排成一串數字交給網頁。純 Java，不碰 Android 類別，方便單獨測試。
 *
 * 格式：送出時刻, 然後每筆 9 個數：動作, 時刻, x, y, 壓力, 距離, 傾角, 方位, 側鍵
 * 動作：0 按下 1 移動 2 放開 3 取消 4 懸浮 5 離開感應範圍 6 重力（x,y,z 放在第 2–4 個）
 *
 * 一次只送一批：上一批還沒處理完時，新的取樣先累積，處理完再一起送，順序不會亂也不會塞車。
 */
final class PenStream {
    static final int DOWN = 0, MOVE = 1, UP = 2, CANCEL = 3, HOVER = 4, EXIT = 5, GRAVITY = 6;
    /** 網頁長時間沒回應時（例如剛啟動）最多留多少字元；超過就丟掉最舊的懸浮資料。 */
    private static final int LIMIT = 400000;

    interface Sink { void send(String js); }

    private final Sink sink;
    private final StringBuilder buf = new StringBuilder(4096);
    private boolean ready, busy;

    PenStream(Sink sink) { this.sink = sink; }

    void setReady(boolean on) { ready = on; busy = false; buf.setLength(0); }

    boolean isReady() { return ready; }

    void add(int act, long t, float x, float y, float p, float d, float tilt, float orient, int btn) {
        if (!ready) return;
        if (buf.length() > LIMIT) buf.setLength(0);
        buf.append(',').append(act).append(',').append(t);
        num(x); num(y); num(p); num(d); num(tilt); num(orient);
        buf.append(',').append(btn);
    }

    void gravity(long t, float x, float y, float z) { add(GRAVITY, t, x, y, z, 0, 0, 0, 0); }

    private void num(float v) {
        buf.append(',');
        if (Float.isNaN(v) || Float.isInfinite(v)) { buf.append('0'); return; }
        buf.append(v);
    }

    void flush(long now) {
        if (!ready || busy || buf.length() == 0) return;
        busy = true;
        String s = "__spen([" + now + buf + "])";
        buf.setLength(0);
        sink.send(s);
    }

    /** 網頁處理完一批後呼叫。 */
    void done(long now) { busy = false; flush(now); }

    /**
     * Samsung 按著 S Pen 側鍵碰螢幕時，部分機種送的是自訂動作 211–214，換回標準動作。
     * 回傳標準動作；其他動作原樣傳回。
     */
    static int standardAction(int a) {
        switch (a) {
            case 211: return 0;   // ACTION_DOWN
            case 212: return 1;   // ACTION_UP
            case 213: return 2;   // ACTION_MOVE
            case 214: return 3;   // ACTION_CANCEL
            default: return a;
        }
    }

    /**
     * 裝置座標的「向上」方向（重力感測在靜止時的讀數）換成螢幕座標：x 向右、y 向下、z 離開螢幕。
     * rotation 是 Surface.ROTATION_*（0–3）。
     */
    static float[] toScreen(float x, float y, float z, int rotation) {
        float sx, sy;
        switch (rotation) {
            case 1: sx = -y; sy = x; break;
            case 2: sx = -x; sy = -y; break;
            case 3: sx = y; sy = -x; break;
            default: sx = x; sy = y;
        }
        float n = (float) Math.sqrt(sx * sx + sy * sy + z * z);
        if (n < 1e-3f) return null;
        return new float[]{sx / n, -sy / n, z / n};
    }
}
