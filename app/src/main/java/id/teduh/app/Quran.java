package id.teduh.app;

import android.content.Context;
import android.graphics.Typeface;
import android.text.SpannableString;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Teks Al-Qur'an Kemenag dari aset. Disimpan sebagai byte dan dibaca per ayat supaya hemat memori. */
final class Quran {
    static final int SEMUA = 6236;
    static final String[] NAMA = new String[114], ARAB = new String[114], ARTI = new String[114], TURUN = new String[114];
    private static final String[] KUNCI = new String[114];
    static final int[] JUMLAH = new int[114], AWAL = new int[115];
    private static volatile byte[] isi;
    private static int[] posisi;

    static synchronized void muatSurah(Context c) {
        if (AWAL[114] > 0) return;
        String[] b = new String(baca(c, "surah.txt"), StandardCharsets.UTF_8).split("\n");
        for (int i = 0; i < 114; i++) {
            String[] k = b[i].split("\t");
            ARAB[i] = k[0];
            NAMA[i] = k[1];
            ARTI[i] = k[2];
            TURUN[i] = k[3];
            KUNCI[i] = ringkas(k[1]);
            JUMLAH[i] = Integer.parseInt(k[4]);
        }
        for (int i = 0; i < 114; i++) AWAL[i + 1] = AWAL[i] + JUMLAH[i];
    }

    static synchronized void muat(Context c) {
        if (isi != null) return;
        byte[] b = baca(c, "quran.txt");
        int[] p = new int[SEMUA + 1];
        int n = 0;
        for (int i = 0; i < b.length; i++) if (b[i] == '\n' && n < SEMUA) p[++n] = i + 1;
        posisi = p;
        isi = b;
    }

    static boolean siap() {
        return isi != null;
    }

    /** {arab, latin, terjemahan} untuk nomor ayat global 0..6235. */
    static String[] ayat(int g) {
        return new String(isi, posisi[g], posisi[g + 1] - posisi[g] - 1, StandardCharsets.UTF_8).split("\t");
    }

    static int surahDari(int g) {
        int i = Arrays.binarySearch(AWAL, g);
        return i >= 0 ? i : -i - 2;
    }

    private static byte[] baca(Context c, String nama) {
        try (InputStream s = c.getAssets().open(nama)) {
            ByteArrayOutputStream o = new ByteArrayOutputStream(Math.max(s.available(), 1 << 14));
            byte[] b = new byte[1 << 16];
            for (int n; (n = s.read(b)) > 0; ) o.write(b, 0, n);
            return o.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    // --- Pencarian ---

    static final class Hasil {
        final int g;
        final CharSequence cuplikan;

        Hasil(int g, CharSequence cuplikan) {
            this.g = g;
            this.cuplikan = cuplikan;
        }
    }

    /** Huruf kecil tanpa tanda transliterasi. 0 = dilewati. */
    private static char lipat(char c) {
        if (c >= 'a' && c <= 'z' || c >= '0' && c <= '9' || c == ' ') return c;
        if (c >= 'A' && c <= 'Z') return (char) (c + 32);
        switch (c) {
            case 'ā': case 'Ā': return 'a';
            case 'ê': return 'e';
            case 'ī': case 'Ī': return 'i';
            case 'ū': case 'Ū': return 'u';
            case 'Ż': case 'ż': case 'Ẓ': case 'ẓ': return 'z';
            case 'Ḍ': case 'ḍ': return 'd';
            case 'Ḥ': case 'ḥ': return 'h';
            case 'Ṡ': case 'ṡ': case 'Ṣ': case 'ṣ': return 's';
            case 'Ṭ': case 'ṭ': return 't';
            case '-': return ' ';
            default: return 0;
        }
    }

    /** Nama surah tanpa tanda baca dan huruf ganda, jadi "Yaasiin", "yasin", dan "Ya Sin" ketemu. */
    static String ringkas(String s) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = lipat(s.charAt(i));
            if (c == 0 || c == ' ' || b.length() > 0 && b.charAt(b.length() - 1) == c) continue;
            b.append(c);
        }
        return b.toString().replace("sy", "s").replace("sh", "s").replace("dz", "z").replace("o", "a");
    }

    private static final Pattern RUJUK = Pattern.compile("^(.+?)(?:\\s*[:.,]\\s*|\\s+)(?:(?:ayat|ayah)\\s*)?(\\d{1,3})$");

    static List<Integer> cariSurah(String q) {
        List<Integer> l = new ArrayList<>();
        q = q.trim().toLowerCase(Locale.ROOT).replaceFirst("^(surah|surat|qs\\.?)\\s+", "");
        if (q.matches("\\d{1,3}")) {
            int n = Integer.parseInt(q);
            if (n >= 1 && n <= 114) l.add(n - 1);
            return l;
        }
        String k = ringkas(q);
        if (k.isEmpty()) return l;
        for (int i = 0; i < 114; i++) if (KUNCI[i].equals(k)) l.add(i);
        for (int i = 0; i < 114; i++)
            if (!l.contains(i) && (KUNCI[i].startsWith(k) || KUNCI[i].replaceFirst("^a[ltrnsdz]", "").startsWith(k))) l.add(i);
        for (int i = 0; i < 114; i++) if (!l.contains(i) && k.length() > 2 && KUNCI[i].contains(k)) l.add(i);
        return l;
    }

    /** "2:255", "baqarah 255", "yasin ayat 12" menjadi nomor ayat global, atau -1. */
    static int rujukan(String q) {
        Matcher m = RUJUK.matcher(q.trim().toLowerCase(Locale.ROOT));
        if (!m.matches()) return -1;
        int n = Integer.parseInt(m.group(2));
        for (int i : cariSurah(m.group(1))) if (n >= 1 && n <= JUMLAH[i]) return AWAL[i] + n - 1;
        return -1;
    }

    interface Batal {
        boolean ya();
    }

    static List<Hasil> cariTeks(String q, int maks, int warna, Batal batal) {
        List<Hasil> l = new ArrayList<>();
        char[] buf = new char[4096];
        int[] pos = new int[4096];
        int nq = lipatKe(q.trim(), buf, pos);
        if (nq < 3) return l;
        // Kemenag menulis "salat".
        String kunci = new String(buf, 0, nq).replaceAll("\\b(sholat|shalat|solat)\\b", "salat");
        for (int g = 0; g < SEMUA && l.size() < maks; g++) {
            if ((g & 127) == 0 && batal.ya()) return l;
            String[] a = ayat(g);
            for (int k = 2; k >= 1; k--) {
                if (buf.length < a[k].length()) {
                    buf = new char[a[k].length()];
                    pos = new int[a[k].length()];
                }
                int n = lipatKe(a[k], buf, pos), i = cari(buf, n, kunci);
                if (i < 0) continue;
                l.add(new Hasil(g, cuplik(a[k], pos[i], pos[i + kunci.length() - 1] + 1, warna)));
                break;
            }
        }
        return l;
    }

    private static int lipatKe(String s, char[] b, int[] pos) {
        int n = 0;
        for (int i = 0; i < s.length() && n < b.length; i++) {
            char c = lipat(s.charAt(i));
            if (c == 0 || c == ' ' && n > 0 && b[n - 1] == ' ') continue;
            pos[n] = i;
            b[n++] = c;
        }
        return n;
    }

    private static int cari(char[] b, int n, String k) {
        int m = k.length();
        char c0 = k.charAt(0);
        luar:
        for (int i = 0; i + m <= n; i++) {
            if (b[i] != c0) continue;
            for (int j = 1; j < m; j++) if (b[i + j] != k.charAt(j)) continue luar;
            return i;
        }
        return -1;
    }

    private static CharSequence cuplik(String s, int a, int b, int warna) {
        int dari = Math.max(0, a - 40);
        if (dari > 0) {
            int sp = s.indexOf(' ', dari);
            if (sp > 0 && sp < a) dari = sp + 1;
        }
        String awal = dari > 0 ? "…" : "";
        SpannableString t = new SpannableString(awal + s.substring(dari));
        int g = awal.length() - dari;
        t.setSpan(new StyleSpan(Typeface.BOLD), a + g, b + g, 0);
        t.setSpan(new ForegroundColorSpan(warna), a + g, b + g, 0);
        return t;
    }
}
