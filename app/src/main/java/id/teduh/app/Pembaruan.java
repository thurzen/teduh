package id.teduh.app;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInstaller;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Locale;

/** Cek rilis di GitHub lalu pasang. Internet hanya dipakai saat tombolnya ditekan. */
final class Pembaruan {
    static final String REPO = "thurzen/teduh", AKSI = "id.teduh.app.PASANG";

    interface Kabar {
        /** lanjut != null berarti ketukan berikutnya menjalankannya. */
        void kabar(String teks, boolean sibuk, Runnable lanjut);
    }

    private static Kabar penonton;
    private final Context c;
    private final Kabar kabar;
    private final Handler h = new Handler(Looper.getMainLooper());

    Pembaruan(Context c, Kabar kabar) {
        this.c = c.getApplicationContext();
        this.kabar = kabar;
        penonton = kabar;
    }

    private void beri(String t, boolean sibuk, Runnable r) {
        h.post(() -> kabar.kabar(t, sibuk, r));
    }

    void cek() {
        kabar.kabar("Mengecek versi terbaru", true, null);
        new Thread(() -> {
            try {
                JSONObject o;
                try (InputStream s = buka("https://api.github.com/repos/" + REPO + "/releases/latest").getInputStream()) {
                    ByteArrayOutputStream b = new ByteArrayOutputStream();
                    salin(s, b, -1);
                    o = new JSONObject(b.toString("UTF-8"));
                }
                String versi = o.getString("tag_name").replaceFirst("^v", "");
                if (!lebihBaru(versi, BuildConfig.VERSION_NAME)) {
                    beri("Versi " + BuildConfig.VERSION_NAME + " sudah yang terbaru", false, null);
                    return;
                }
                JSONArray as = o.getJSONArray("assets");
                for (int i = 0; i < as.length(); i++) {
                    JSONObject x = as.getJSONObject(i);
                    if (!x.getString("name").endsWith(".apk")) continue;
                    String url = x.getString("browser_download_url");
                    long besar = x.getLong("size");
                    beri(String.format(Locale.GERMANY, "Versi %s tersedia, %.1f MB. Ketuk untuk memasang", versi, besar / 1e6),
                            false, () -> unduh(url, besar));
                    return;
                }
                beri("Versi " + versi + " belum punya berkas APK", false, null);
            } catch (Exception e) {
                beri("Gagal mengecek. Periksa internet, lalu ketuk lagi", false, null);
            }
        }).start();
    }

    private void unduh(String url, long besar) {
        kabar.kabar("Mengunduh", true, null);
        new Thread(() -> {
            PackageInstaller pi = c.getPackageManager().getPackageInstaller();
            int id = -1;
            try {
                PackageInstaller.SessionParams sp = new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
                sp.setAppPackageName(c.getPackageName());
                id = pi.createSession(sp);
                try (PackageInstaller.Session ses = pi.openSession(id)) {
                    try (InputStream s = buka(url).getInputStream(); OutputStream o = ses.openWrite("teduh.apk", 0, besar)) {
                        salin(s, o, besar);
                        ses.fsync(o);
                    }
                    beri("Setujui pemasangan di layar berikutnya", false, null);
                    int f = PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_MUTABLE : 0);
                    ses.commit(PendingIntent.getBroadcast(c, 3, new Intent(c, Penerima.class).setAction(AKSI), f).getIntentSender());
                }
            } catch (Exception e) {
                if (id >= 0) {
                    try {
                        pi.abandonSession(id);
                    } catch (RuntimeException ignored) {
                        // Sesi sudah ditutup sistem.
                    }
                }
                beri("Unduhan gagal. Periksa internet, lalu ketuk lagi", false, null);
            }
        }).start();
    }

    /** Dipanggil Penerima saat pemasang paket memberi kabar. */
    static void hasil(Context c, Intent in) {
        int st = in.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE);
        if (st == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            Intent k = in.getParcelableExtra(Intent.EXTRA_INTENT);
            if (k != null) c.startActivity(k.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } else if (st != PackageInstaller.STATUS_SUCCESS && penonton != null) {
            penonton.kabar("Pemasangan dibatalkan atau gagal. Ketuk untuk mencoba lagi", false, null);
        }
    }

    private static HttpURLConnection buka(String url) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(15000);
        c.setReadTimeout(20000);
        c.setRequestProperty("User-Agent", "Teduh-Android");
        if (c.getResponseCode() != 200) throw new IOException("HTTP " + c.getResponseCode());
        return c;
    }

    private void salin(InputStream s, OutputStream o, long besar) throws IOException {
        byte[] b = new byte[1 << 15];
        long n = 0;
        int lalu = -1;
        for (int x; (x = s.read(b)) > 0; ) {
            o.write(b, 0, x);
            n += x;
            int ps = besar > 0 ? (int) (n * 100 / besar) : -1;
            if (ps != lalu) {
                lalu = ps;
                beri("Mengunduh " + ps + "%", true, null);
            }
        }
        if (besar > 0 && n != besar) throw new IOException("Berkas tidak utuh");
    }

    static boolean lebihBaru(String x, String y) {
        String[] p = x.split("\\."), q = y.split("\\.");
        for (int i = 0; i < Math.max(p.length, q.length); i++) {
            int m = angka(p, i), n = angka(q, i);
            if (m != n) return m > n;
        }
        return false;
    }

    private static int angka(String[] s, int i) {
        String t = i < s.length ? s[i].replaceAll("\\D.*", "") : "";
        return t.isEmpty() ? 0 : Integer.parseInt(t);
    }
}
