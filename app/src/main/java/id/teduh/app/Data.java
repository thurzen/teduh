package id.teduh.app;

import android.content.Context;
import android.content.SharedPreferences;

/** Pengaturan dan catatan solat. Semua tersimpan di HP. */
final class Data {
    static final int BUNYI_ADZAN = 0, BUNYI_NADA = 1, BUNYI_SENYAP = 2;
    final SharedPreferences p;
    private final SharedPreferences log;

    Data(Context c) {
        p = c.getSharedPreferences("atur", Context.MODE_PRIVATE);
        log = c.getSharedPreferences("catatan", Context.MODE_PRIVATE);
    }

    Kota kota() {
        String s = p.getString("kota", null);
        return s == null ? null : Kota.dari(s);
    }

    void kota(Kota k) {
        p.edit().putString("kota", k.baris()).remove("lat").remove("lon").apply();
    }

    void titik(double la, double lo) {
        p.edit().putFloat("lat", (float) la).putFloat("lon", (float) lo).apply();
    }

    boolean subuh18() { return p.getBoolean("subuh18", false); }
    int bunyi() { return p.getInt("bunyi", BUNYI_ADZAN); }
    boolean notif(int i) { return (p.getInt("notif", 31) >> i & 1) == 1; }
    /** Menit setelah adzan untuk mengingatkan kalau belum dicatat. 0 = mati. */
    int ingat() { return p.getInt("ingat", 30); }

    int catatan(long hari) {
        return log.getInt(Long.toString(hari), 0);
    }

    boolean sudah(long hari, int i) {
        return (catatan(hari) >> i & 1) == 1;
    }

    void catat(long hari, int i, boolean ya) {
        int v = catatan(hari);
        log.edit().putInt(Long.toString(hari), ya ? v | 1 << i : v & ~(1 << i)).apply();
    }
}
