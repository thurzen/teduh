package id.teduh.app;

import static java.lang.Math.*;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Jadwal solat dihitung di HP, tanpa internet.
 * Aturan (sudut, ihtiyat, pembulatan) dan titik kota dicocokkan ke jadwal Bimas Islam Kemenag.
 */
final class Waktu {
    static final String[] NAMA = {"Subuh", "Dzuhur", "Ashar", "Maghrib", "Isya"};
    private static final Locale ID = new Locale("id", "ID");

    /** Hasil sehari, dalam menit sejak tengah malam waktu kota. */
    static final class Hari {
        final long hari;
        final int[] solat = new int[5];
        int terbit;
        final int tz;

        Hari(long hari, int tz) {
            this.hari = hari;
            this.tz = tz;
        }

        long millis(int i) {
            return menit(solat[i]);
        }

        long menit(int m) {
            return (hari * 1440 + m - tz * 60L) * 60000L;
        }

        /** Waktunya sudah habis: Subuh sampai terbit, yang lain sampai waktu berikutnya. */
        boolean lewat(int i, long kini) {
            return kini >= menit(i == 0 ? terbit : i < 4 ? solat[i + 1] : solat[0] + 1440);
        }
    }

    static Hari hitung(Kota k, long hari, boolean subuh18) {
        double jd = hari + 2440587.5, lat = toRadians(k.lat);
        double transit = 720 + (k.tz * 15 - k.lon) * 4;
        double tengah = transit - matahari(jd, transit, k.tz)[1];
        // Kabupaten di pegunungan memakai ufuk yang lebih rendah.
        double ufuk = k.kelas > 0 ? -2 : -1, turun = k.kelas == 2 ? 1 : 0;
        Hari h = new Hari(hari, k.tz);
        h.solat[0] = (int) ceil(cari(jd, k.tz, lat, transit, tengah, -1, (subuh18 ? -18 : -20) - turun) + 2);
        h.terbit = (int) floor(cari(jd, k.tz, lat, transit, tengah, -1, ufuk) - 2);
        h.solat[1] = (int) ceil(tengah + 3);
        h.solat[2] = (int) ceil(cari(jd, k.tz, lat, transit, tengah, 1, Double.NaN) + 2);
        h.solat[3] = (int) ceil(cari(jd, k.tz, lat, transit, tengah, 1, ufuk) + 2);
        h.solat[4] = (int) ceil(cari(jd, k.tz, lat, transit, tengah, 1, -18 - turun) + 2);
        return h;
    }

    /** Menit saat matahari di ketinggian tertentu. NaN berarti Ashar (bayangan = tinggi benda). */
    private static double cari(double jd, int tz, double lat, double transit, double tengah, int arah, double sudut) {
        double t = tengah + arah * (Double.isNaN(sudut) ? 200 : 380);
        for (int i = 0; i < 4; i++) {
            double[] m = matahari(jd, t, tz);
            double d = m[0];
            double alt = Double.isNaN(sudut) ? atan(1 / (1 + tan(abs(lat - d)))) : toRadians(sudut);
            double ha = acos((sin(alt) - sin(lat) * sin(d)) / (cos(lat) * cos(d)));
            t = transit - m[1] + arah * toDegrees(ha) * 4;
        }
        return t;
    }

    /** Deklinasi (radian) dan perata waktu (menit). */
    private static double[] matahari(double jd, double menit, int tz) {
        double T = (jd + (menit / 60 - tz) / 24 + .0008 - 2451545) / 36525;
        double l0 = 280.46646 + T * (36000.76983 + .0003032 * T);
        double m = toRadians(357.52911 + T * (35999.05029 - .0001537 * T));
        double c = (1.914602 - T * .004817) * sin(m) + (.019993 - .000101 * T) * sin(2 * m) + .000289 * sin(3 * m);
        double om = toRadians(125.04 - 1934.136 * T);
        double lam = toRadians(l0 + c - .00569 - .00478 * sin(om));
        double ep = toRadians(23.4392911 - .0130042 * T + .00256 * cos(om));
        double ra = toDegrees(atan2(cos(ep) * sin(lam), cos(lam)));
        double eq = l0 - .0057183 - .00478 * sin(om) * cos(ep) - ra + 180;
        eq = (eq - 360 * floor(eq / 360) - 180) * 4;
        return new double[]{asin(sin(ep) * sin(lam)), eq};
    }

    static long hariIni(Kota k, long kini) {
        return floorDiv(kini + k.tz * 3600000L, 86400000L);
    }

    static double menitKini(Kota k, long kini) {
        return floorMod(kini + k.tz * 3600000L, 86400000L) / 60000.0;
    }

    /** Hari solat berganti di waktu Subuh, jadi Isya masih bisa dicatat lewat tengah malam. */
    static long hariSolat(Kota k, long kini, boolean subuh18) {
        long h = hariIni(k, kini);
        return kini < hitung(k, h, subuh18).millis(0) ? h - 1 : h;
    }

    static String jam(int menit) {
        int m = floorMod(menit, 1440);
        return String.format(Locale.US, "%02d:%02d", m / 60, m % 60);
    }

    static String tanggal(long hari, String pola) {
        return LocalDate.ofEpochDay(hari).format(DateTimeFormatter.ofPattern(pola, ID));
    }

    static String zona(Kota k) {
        return k.tz == 7 ? "WIB" : k.tz == 8 ? "WITA" : "WIT";
    }

    // --- Kalender Hijriah Global Tunggal (KHGT) Muhammadiyah ---
    // Panjang bulan sejak 1 Muharram 1447 H = 26 Juni 2025. 1 = 30 hari, 0 = 29 hari.
    private static final long KHGT_AWAL = LocalDate.of(2025, 6, 26).toEpochDay();
    private static final String KHGT =
            "10110110101001010111010100101011011010010101011011001010101011100101001101101010100110101101010100101101101010010101110101001010111010100100111011010010011011011001010101011010101010101010110101001011011010100101011101010010101101101001010";
    private static final String[] BULAN = {"Muharam", "Safar", "Rabiulawal", "Rabiulakhir", "Jumadilawal",
            "Jumadilakhir", "Rajab", "Syakban", "Ramadan", "Syawal", "Zulkaidah", "Zulhijah"};

    static String hijriah(long hari) {
        long sisa = hari - KHGT_AWAL;
        if (sisa < 0) return "";
        for (int i = 0; i < KHGT.length(); i++) {
            int n = KHGT.charAt(i) == '1' ? 30 : 29;
            if (sisa < n) return (sisa + 1) + " " + BULAN[i % 12] + " " + (1447 + i / 12) + " H";
            sisa -= n;
        }
        return "";
    }
}
