package io.github.fatfudosys.lanting;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.net.Uri;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Base64;
import android.util.SparseArray;

import java.io.OutputStream;

/** 把網頁產生的圖片寫進「圖片」或「下載」資料夾（MediaStore，不需要儲存權限）。 */
final class FileSaver {
    static final String DIR = "蘭亭練習帖";

    static final class Item { Uri uri; OutputStream out; String mime; boolean image, bad; }

    private final ContentResolver cr;
    private final SparseArray<Item> open = new SparseArray<Item>();
    private int next = 1;

    FileSaver(Context c) { cr = c.getContentResolver(); }

    synchronized int begin(String name, String mime) {
        Item it = new Item();
        it.mime = mime == null || mime.length() == 0 ? "application/octet-stream" : mime;
        it.image = it.mime.equals("image/png") || it.mime.equals("image/jpeg") || it.mime.equals("image/webp");
        try {
            ContentValues v = new ContentValues();
            v.put(MediaStore.MediaColumns.DISPLAY_NAME, clean(name));
            v.put(MediaStore.MediaColumns.MIME_TYPE, it.mime);
            v.put(MediaStore.MediaColumns.RELATIVE_PATH, (it.image ? Environment.DIRECTORY_PICTURES : Environment.DIRECTORY_DOWNLOADS) + "/" + DIR);
            v.put(MediaStore.MediaColumns.IS_PENDING, 1);
            it.uri = cr.insert(it.image ? MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                    : MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY), v);
            if (it.uri == null) return -1;
            it.out = cr.openOutputStream(it.uri);
            if (it.out == null) { drop(it); return -1; }
        } catch (Exception e) {
            drop(it);
            return -1;
        }
        open.put(next, it);
        return next++;
    }

    synchronized boolean chunk(int id, String b64) {
        Item it = open.get(id);
        if (it == null || it.bad) return false;
        try { it.out.write(Base64.decode(b64, Base64.DEFAULT)); return true; }
        catch (Exception e) { it.bad = true; return false; }
    }

    /** 完成（ok）或放棄；成功時傳回檔案。 */
    synchronized Item end(int id, boolean ok) {
        Item it = open.get(id);
        if (it == null) return null;
        open.remove(id);
        try { it.out.close(); } catch (Exception e) { it.bad = true; }
        if (!ok || it.bad) { drop(it); return null; }
        try {
            ContentValues v = new ContentValues();
            v.put(MediaStore.MediaColumns.IS_PENDING, 0);
            cr.update(it.uri, v, null, null);
        } catch (Exception e) { drop(it); return null; }
        return it;
    }

    synchronized void abortAll() { while (open.size() > 0) end(open.keyAt(0), false); }

    private void drop(Item it) { if (it.uri != null) try { cr.delete(it.uri, null, null); } catch (Exception e) { /* 已經不在 */ } }

    static String clean(String n) {
        String s = n == null ? "" : n.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", "_").trim();
        return s.length() == 0 || s.startsWith(".") ? "lanting" + s : s.length() > 120 ? s.substring(s.length() - 120) : s;
    }
}
