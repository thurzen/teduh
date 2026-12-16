package id.teduh.app;

import android.content.Context;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

final class Kota {
    final String nama, provinsi;
    final double lat, lon;
    final int tz, kelas;

    private Kota(String baris) {
        String[] b = baris.split("\t");
        nama = b[0];
        provinsi = b[1];
        lat = Double.parseDouble(b[2]);
        lon = Double.parseDouble(b[3]);
        tz = Integer.parseInt(b[4]);
        kelas = Integer.parseInt(b[5]);
    }

    static Kota dari(String baris) {
        return new Kota(baris);
    }

    String baris() {
        return nama + "\t" + provinsi + "\t" + lat + "\t" + lon + "\t" + tz + "\t" + kelas;
    }

    static List<Kota> semua(Context c) {
        List<Kota> l = new ArrayList<>(520);
        try (BufferedReader r = new BufferedReader(new InputStreamReader(c.getAssets().open("kota.txt"), StandardCharsets.UTF_8))) {
            for (String s; (s = r.readLine()) != null; ) if (!s.isEmpty()) l.add(new Kota(s));
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }
        return l;
    }

    double jarakKm(double la, double lo) {
        double x = Math.toRadians(lo - lon) * Math.cos(Math.toRadians((la + lat) / 2)), y = Math.toRadians(la - lat);
        return Math.hypot(x, y) * 6371;
    }

    static Kota terdekat(Context c, double la, double lo) {
        Kota p = null;
        for (Kota k : semua(c)) if (p == null || k.jarakKm(la, lo) < p.jarakKm(la, lo)) p = k;
        return p;
    }

    /** Arah Ka'bah, derajat dari utara sejati. */
    static double kiblat(double la, double lo) {
        double f1 = Math.toRadians(la), f2 = Math.toRadians(21.4225), d = Math.toRadians(39.8262 - lo);
        double b = Math.atan2(Math.sin(d), Math.cos(f1) * Math.tan(f2) - Math.sin(f1) * Math.cos(d));
        return (Math.toDegrees(b) + 360) % 360;
    }
}
