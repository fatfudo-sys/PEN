package io.github.fatfudosys.lanting;

import java.util.ArrayList;
import java.util.List;

/** 執行：javac -d out PenStream.java PenStreamTest.java && java -cp out io.github.fatfudosys.lanting.PenStreamTest */
public final class PenStreamTest {
    static int bad;
    static void ok(String n, boolean v) { if (!v) bad++; System.out.println((v ? "ok   " : "FAIL ") + n); }
    static boolean near(float[] a, double x, double y, double z) { return Math.abs(a[0] - x) < 1e-3 && Math.abs(a[1] - y) < 1e-3 && Math.abs(a[2] - z) < 1e-3; }

    public static void main(String[] z) {
        final List<String> out = new ArrayList<String>();
        PenStream p = new PenStream(new PenStream.Sink() { public void send(String s) { out.add(s); } });
        p.add(PenStream.HOVER, 1, 1, 1, 0, 9, 0, 0, 0); p.flush(2);
        ok("網頁還沒準備好時不送", out.isEmpty());
        p.setReady(true);
        p.add(PenStream.HOVER, 100, 1.5f, 2, 0, 33, .5f, -1, 0); p.flush(101);
        ok("第一批立刻送", out.size() == 1 && out.get(0).equals("__spen([101,4,100,1.5,2.0,0.0,33.0,0.5,-1.0,0])"));
        p.add(PenStream.EXIT, 102, 1, 2, 0, 3, 0, 0, 0); p.flush(102);
        p.add(PenStream.DOWN, 102, 1, 2, .1f, 0, 0, 0, 1); p.flush(103);
        ok("處理中先累積", out.size() == 1);
        p.done(110);
        ok("完成後合成一批、順序不變", out.size() == 2 && out.get(1).equals("__spen([110,5,102,1.0,2.0,0.0,3.0,0.0,0.0,0,0,102,1.0,2.0,0.1,0.0,0.0,0.0,1])"));
        p.done(111);
        ok("沒有資料就不送", out.size() == 2);
        p.add(PenStream.MOVE, 112, Float.NaN, Float.POSITIVE_INFINITY, 1, 0, 0, 0, 0); p.flush(112);
        ok("不合法的數字換成 0", out.get(2).equals("__spen([112,1,112,0,0,1.0,0.0,0.0,0.0,0])"));
        p.setReady(false); p.done(113); p.setReady(true); p.gravity(114, 0, 0, 1); p.flush(114);
        ok("重新載入後重新開始", out.size() == 4 && out.get(3).equals("__spen([114,6,114,0.0,0.0,1.0,0.0,0.0,0.0,0])"));
        ok("側鍵自訂動作", PenStream.standardAction(211) == 0 && PenStream.standardAction(212) == 1 && PenStream.standardAction(213) == 2 && PenStream.standardAction(214) == 3 && PenStream.standardAction(5) == 5);
        ok("平放", near(PenStream.toScreen(0, 0, 9.81f, 0), 0, 0, 1));
        // 直立拿（自然方向）：讀數 +y 朝上 → 螢幕上方 = y 負
        ok("直立・自然方向", near(PenStream.toScreen(0, 9.81f, 0, 0), 0, -1, 0));
        // 不論轉到哪個方向，只要畫面正著看，「上」都在螢幕上方。ROTATION_90＝裝置逆時針轉，裝置的 +x 邊朝上
        ok("直立・轉 90", near(PenStream.toScreen(9.81f, 0, 0, 1), 0, -1, 0));
        ok("直立・轉 180", near(PenStream.toScreen(0, -9.81f, 0, 2), 0, -1, 0));
        ok("直立・轉 270", near(PenStream.toScreen(-9.81f, 0, 0, 3), 0, -1, 0));
        System.exit(bad);
    }
}
