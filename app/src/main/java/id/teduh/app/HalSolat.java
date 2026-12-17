package id.teduh.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

final class HalSolat implements Halaman {
    private static final int MP = ViewGroup.LayoutParams.MATCH_PARENT, WC = ViewGroup.LayoutParams.WRAP_CONTENT;
    private final MainActivity a;
    private final Data d;
    private final ScrollView akar;
    private final TextView kota, tanggal, judul, jam, sisa, info, rekap;
    private final LangitView langit;
    private final LinearLayout pekan;
    private final View[] baris = new View[5];
    private final TextView[] jamBaris = new TextView[5], ketBaris = new TextView[5];
    private final CentangView[] cek = new CentangView[5];
    private final Handler h = new Handler(Looper.getMainLooper());
    private final Runnable detak = this::berdetak;
    private long lihat = -1, hariSolat;

    HalSolat(MainActivity a) {
        this.a = a;
        d = new Data(a);
        akar = new ScrollView(a);
        akar.setVerticalScrollBarEnabled(false);
        LinearLayout l = Ui.tegak(a);
        int s = Ui.dp(a, 16);
        l.setPadding(s, Ui.dp(a, 12), s, s);
        akar.addView(l);

        kota = Ui.tebal(a, "", 18, R.color.teks);
        kota.setCompoundDrawablePadding(Ui.dp(a, 6));
        android.graphics.drawable.Drawable pin = a.getDrawable(R.drawable.i_lokasi).mutate();
        pin.setTint(a.getColor(R.color.utama));
        pin.setBounds(0, 0, Ui.dp(a, 20), Ui.dp(a, 20));
        kota.setCompoundDrawablesRelative(pin, null, null, null);
        kota.setGravity(Gravity.CENTER_VERTICAL);
        kota.setMinHeight(Ui.dp(a, 48));
        kota.setPadding(Ui.dp(a, 8), 0, Ui.dp(a, 12), 0);
        kota.setBackground(Ui.riak(a, 0, 16));
        kota.setOnClickListener(v -> a.pilihKota());
        l.addView(kota, Ui.lp(WC, WC));
        tanggal = Ui.teks(a, "", 14, R.color.redup);
        tanggal.setPadding(Ui.dp(a, 8), 0, 0, Ui.dp(a, 12));
        l.addView(tanggal);

        FrameLayout kartu = new FrameLayout(a);
        langit = new LangitView(a);
        kartu.addView(langit, new FrameLayout.LayoutParams(MP, Ui.dp(a, 204)));
        LinearLayout isi = Ui.tegak(a);
        isi.setPadding(Ui.dp(a, 22), Ui.dp(a, 18), Ui.dp(a, 22), 0);
        judul = Ui.tebal(a, "", 15, R.color.teks);
        jam = Ui.teks(a, "", 46, R.color.teks);
        jam.setTypeface(Typeface.create("sans-serif-light", Typeface.NORMAL));
        jam.setIncludeFontPadding(false);
        sisa = Ui.teks(a, "", 14, R.color.teks);
        isi.addView(judul);
        isi.addView(jam);
        isi.addView(sisa);
        kartu.addView(isi);
        l.addView(kartu);

        pekan = Ui.datar(a);
        LinearLayout.LayoutParams pp = Ui.lp(MP, WC);
        pp.topMargin = Ui.dp(a, 12);
        l.addView(pekan, pp);

        rekap = Ui.tebal(a, "", 15, R.color.teks);
        rekap.setPadding(Ui.dp(a, 8), Ui.dp(a, 12), 0, Ui.dp(a, 6));
        l.addView(rekap);

        for (int i = 0; i < 5; i++) {
            final int ke = i;
            LinearLayout b = Ui.datar(a);
            b.setPadding(Ui.dp(a, 16), 0, Ui.dp(a, 10), 0);
            LinearLayout kiri = Ui.tegak(a);
            kiri.setGravity(Gravity.CENTER_VERTICAL);
            kiri.addView(Ui.tebal(a, Waktu.NAMA[i], 17, R.color.teks));
            ketBaris[i] = Ui.teks(a, "", 13, R.color.redup);
            kiri.addView(ketBaris[i]);
            b.addView(kiri, new LinearLayout.LayoutParams(0, MP, 1));
            jamBaris[i] = Ui.teks(a, "", 20, R.color.teks);
            jamBaris[i].setFontFeatureSettings("tnum");
            b.addView(jamBaris[i]);
            cek[i] = new CentangView(a);
            LinearLayout.LayoutParams cp = Ui.lp(Ui.dp(a, 32), Ui.dp(a, 32));
            cp.setMargins(Ui.dp(a, 16), 0, Ui.dp(a, 6), 0);
            b.addView(cek[i], cp);
            b.setOnClickListener(v -> ketuk(ke));
            baris[i] = b;
            LinearLayout.LayoutParams bp = Ui.lp(MP, Ui.dp(a, 58));
            bp.bottomMargin = Ui.dp(a, 2);
            l.addView(b, bp);
        }
        info = Ui.teks(a, "", 13, R.color.redup);
        info.setPadding(Ui.dp(a, 16), Ui.dp(a, 10), Ui.dp(a, 8), Ui.dp(a, 8));
        l.addView(info);
    }

    @Override public View view() { return akar; }

    @Override
    public void tampil() {
        lihat = -1;
        isi(false);
        langit.mainkan();
        jadwalkan();
    }

    @Override public void hilang() { h.removeCallbacks(detak); }

    private void jadwalkan() {
        h.removeCallbacks(detak);
        h.postDelayed(detak, 60000 - System.currentTimeMillis() % 60000 + 50);
    }

    private void berdetak() {
        isi(false);
        jadwalkan();
    }

    /** Catatan berubah dari widget atau notifikasi saat aplikasi terbuka. */
    void berubah() { isi(true); }

    private void ketuk(int ke) {
        Kota k = d.kota();
        if (k == null) return;
        if (System.currentTimeMillis() < Waktu.hitung(k, lihat, d.subuh18()).millis(ke)) {
            Toast.makeText(a, Waktu.NAMA[ke] + " belum masuk waktu", Toast.LENGTH_SHORT).show();
            return;
        }
        boolean ya = !d.sudah(lihat, ke);
        baris[ke].performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
        Jadwal.catat(a, lihat, ke, ya);
        isi(true);
    }

    private void isi(boolean gerak) {
        Kota k = d.kota();
        if (k == null) return;
        boolean s18 = d.subuh18();
        long kini = System.currentTimeMillis();
        long hs = Waktu.hariSolat(k, kini, s18);
        if (lihat < 0 || (lihat == hariSolat && hs != hariSolat)) lihat = hs;
        hariSolat = hs;
        Waktu.Hari w = Waktu.hitung(k, lihat, s18), hariH = lihat == hs ? w : Waktu.hitung(k, hs, s18);
        int aktif = 0;
        for (int i = 0; i < 5; i++) if (kini >= hariH.millis(i)) aktif = i;

        kota.setText(k.nama);
        kota.setContentDescription(k.nama + ", ganti kota");
        long kalender = Waktu.hariIni(k, kini), tampilHari = lihat == hs ? kalender : lihat;
        String hj = Waktu.hijriah(tampilHari);
        tanggal.setText(Waktu.tanggal(tampilHari, "EEEE, d MMMM yyyy") + (hj.isEmpty() ? "" : ", " + hj));

        // Kartu atas selalu tentang waktu berikutnya.
        int lanjut = (aktif + 1) % 5;
        Waktu.Hari wl = lanjut == 0 ? Waktu.hitung(k, hs + 1, s18) : hariH;
        long menit = (wl.millis(lanjut) - kini + 59999) / 60000;
        judul.setText("Menuju " + Waktu.NAMA[lanjut]);
        jam.setText(Waktu.jam(wl.solat[lanjut]));
        sisa.setText((menit >= 60 ? menit / 60 + " jam " : "") + (menit % 60 > 0 || menit == 0 ? menit % 60 + " menit " : "") + "lagi");
        double mk = Waktu.menitKini(k, kini);
        Waktu.Hari hariK = kalender == hs ? hariH : wl;
        boolean malam = mk < hariK.terbit || mk >= hariK.solat[3];
        int wt = malam ? 0xFFFFFFFF : 0xFF16294A;
        judul.setTextColor(wt);
        jam.setTextColor(wt);
        sisa.setTextColor(wt);
        langit.atur(hariH, d.catatan(hs), mk, malam);

        int n = Integer.bitCount(d.catatan(lihat));
        String hariApa = lihat == hs && hs == kalender ? "Hari ini" : Waktu.tanggal(lihat, "EEEE, d MMM");
        rekap.setText(hariApa + ", " + (n == 5 ? "lima waktu lengkap" : n == 0 ? "belum ada yang dicatat" : n + " dari 5 tercatat"));
        for (int i = 0; i < 5; i++) {
            boolean masuk = kini >= w.millis(i), ya = d.sudah(lihat, i), lewat = masuk && w.lewat(i, kini), ini = lihat == hs && i == aktif && !lewat;
            jamBaris[i].setText(Waktu.jam(w.solat[i]));
            String ket = ya ? "Sudah solat" : !masuk ? "" : lewat ? "Terlewat, ketuk kalau sudah" : "Sekarang, ketuk kalau sudah";
            ketBaris[i].setText(ket);
            ketBaris[i].setVisibility(ket.isEmpty() ? View.GONE : View.VISIBLE);
            cek[i].atur(ya, !masuk, lewat, gerak);
            if (baris[i].getTag() == null || (boolean) baris[i].getTag() != ini) {
                baris[i].setBackground(Ui.riak(a, ini ? R.color.lembut : 0, 18));
                baris[i].setTag(ini);
            }
            baris[i].setContentDescription(Waktu.NAMA[i] + " " + Waktu.jam(w.solat[i]) + ", " + (ket.isEmpty() ? "belum masuk waktu" : ket));
        }
        info.setText("Imsak " + Waktu.jam(w.solat[0] - 10) + "   Terbit " + Waktu.jam(w.terbit) + "   " + Waktu.zona(k));

        if (pekan.getChildCount() == 0)
            for (int i = 0; i < 7; i++) {
                HariView v = new HariView(a);
                v.setOnClickListener(x -> {
                    lihat = ((HariView) x).hari;
                    isi(false);
                });
                pekan.addView(v, new LinearLayout.LayoutParams(0, Ui.dp(a, 70), 1));
            }
        for (int i = 0; i < 7; i++) {
            long x = hs - 6 + i;
            ((HariView) pekan.getChildAt(i)).atur(x, Integer.bitCount(d.catatan(x)), x == lihat);
        }
    }

    /** Satu hari di deretan pekan: cincinnya terisi sebanyak solat yang tercatat. */
    private static final class HariView extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float d;
        private String nama = "", tgl = "";
        private float isi, tuju = -1;
        private boolean pilih;
        private android.animation.ValueAnimator an;
        long hari;

        HariView(Context c) {
            super(c);
            d = c.getResources().getDisplayMetrics().density;
            p.setTextAlign(Paint.Align.CENTER);
            p.setStrokeCap(Paint.Cap.ROUND);
            setFocusable(true);
        }

        void atur(long hari, int n, boolean pilih) {
            boolean baru = this.hari != hari || tuju < 0;
            if (this.pilih != pilih || getBackground() == null) setBackground(Ui.riak(getContext(), pilih ? R.color.lembut : 0, 18));
            this.hari = hari;
            this.pilih = pilih;
            nama = Waktu.tanggal(hari, "EEE");
            tgl = Waktu.tanggal(hari, "d");
            setContentDescription(Waktu.tanggal(hari, "EEEE, d MMMM") + ", " + n + " dari 5");
            setSelected(pilih);
            if (tuju != n) {
                tuju = n;
                if (an != null) an.cancel();
                if (baru) isi = n;
                else {
                    an = android.animation.ValueAnimator.ofFloat(isi, n).setDuration(360);
                    an.setInterpolator(Ui.HALUS);
                    an.addUpdateListener(v -> {
                        isi = (float) v.getAnimatedValue();
                        invalidate();
                    });
                    an.start();
                }
            }
            invalidate();
        }

        @Override
        protected void onDraw(Canvas k) {
            Context c = getContext();
            float x = getWidth() / 2f, y = 45 * d, r = 14.5f * d, skala = c.getResources().getDisplayMetrics().scaledDensity;
            p.setStyle(Paint.Style.FILL);
            p.setColor(c.getColor(pilih ? R.color.teks : R.color.redup));
            p.setTypeface(Ui.SEDANG);
            p.setTextSize(Math.min(12 * skala, 15 * d));
            k.drawText(nama, x, 20 * d, p);
            p.setColor(c.getColor(R.color.teks));
            k.drawText(tgl, x, y - (p.ascent() + p.descent()) / 2, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(3 * d);
            p.setColor(c.getColor(R.color.cincin));
            p.setAlpha(70);
            k.drawCircle(x, y, r, p);
            if (isi > 0) {
                p.setColor(c.getColor(R.color.utama));
                k.drawArc(x - r, y - r, x + r, y + r, -90, 72 * isi, false, p);
            }
        }
    }
}
