package id.teduh.app;

import android.app.AlertDialog;
import android.app.NotificationManager;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.net.Uri;
import android.os.PowerManager;
import android.provider.Settings;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

final class HalSetelan implements Halaman {
    private static final int MP = ViewGroup.LayoutParams.MATCH_PARENT, WC = ViewGroup.LayoutParams.WRAP_CONTENT;
    private static final String[] BUNYI = {"Suara adzan", "Nada singkat", "Tanpa suara"},
            HURUF = {"Kecil", "Sedang", "Besar"},
            INGAT = {"Mati", "15 menit setelah adzan", "30 menit setelah adzan", "60 menit setelah adzan"};
    private static final int[] MENIT = {0, 15, 30, 60};

    private final MainActivity a;
    private final Data d;
    private final ScrollView akar;
    private final LinearLayout l;
    private final TextView kota, izin, bunyi, waktu, ingat, huruf, baru;
    private final View barisIzin, barisBaterai;
    private Runnable lanjut;
    private boolean sibuk;

    HalSetelan(MainActivity a) {
        this.a = a;
        d = new Data(a);
        akar = new ScrollView(a);
        akar.setVerticalScrollBarEnabled(false);
        l = Ui.tegak(a);
        l.setPadding(Ui.dp(a, 16), Ui.dp(a, 8), Ui.dp(a, 16), Ui.dp(a, 24));
        akar.addView(l);

        bagian("Jadwal");
        kota = baris("Kota", v -> a.pilihKota());
        saklar("Subuh versi Muhammadiyah", "Pakai sudut 18°, sekitar 8 menit lebih lambat dari Kemenag", "subuh18", false);

        bagian("Notifikasi");
        izin = baris("Izin notifikasi belum aktif", v -> a.mintaNotifikasi());
        izin.setText("Ketuk untuk mengizinkan. Tanpa ini adzan tidak muncul.");
        barisIzin = (View) izin.getParent().getParent();
        bunyi = baris("Bunyi", v -> pilih("Bunyi saat waktu solat masuk", BUNYI, d.bunyi(), i -> d.p.edit().putInt("bunyi", i).apply()));
        waktu = baris("Waktu yang diberi tahu", v -> pilihWaktu());
        ingat = baris("Ingatkan kalau belum dicatat", v -> {
            int kini = 0;
            for (int i = 0; i < MENIT.length; i++) if (MENIT[i] == d.ingat()) kini = i;
            pilih("Ingatkan kalau belum dicatat", INGAT, kini, i -> d.p.edit().putInt("ingat", MENIT[i]).apply());
        });
        TextView bt = baris("Adzan sering telat?", v -> a.bukaAman(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)));
        bt.setText("Keluarkan Teduh dari penghemat baterai HP");
        barisBaterai = (View) bt.getParent().getParent();

        bagian("Al-Qur'an");
        huruf = baris("Ukuran huruf Arab", v -> pilih("Ukuran huruf Arab", HURUF, d.p.getInt("huruf", 1), i -> d.p.edit().putInt("huruf", i).apply()));
        saklar("Bacaan latin", null, "latin", true);
        saklar("Terjemahan", null, "arti", true);

        bagian("Aplikasi");
        baris("Pasang widget", v -> pasangWidget()).setText("Jadwal dan tombol catat solat di layar utama, ukuran 4x2");
        Pembaruan p = new Pembaruan(a, this::kabar);
        baru = baris("Update terbaru", v -> {
            if (sibuk) return;
            Runnable r = lanjut;
            if (r != null) r.run();
            else p.cek();
        });
        baru.setText("Terpasang versi " + BuildConfig.VERSION_NAME);
        baris("Tentang dan sumber data", v -> new AlertDialog.Builder(a).setTitle("Teduh " + BuildConfig.VERSION_NAME).setMessage(
                "Jadwal dihitung di HP dengan aturan Kemenag dan dicocokkan ke jadwal Bimas Islam. Selisihnya paling banyak 1 menit.\n\n"
                        + "Teks Arab, latin, dan terjemahan Al-Qur'an berasal dari Kemenag RI, diambil lewat equran.id.\n\n"
                        + "Tanggal Hijriah mengikuti Kalender Hijriah Global Tunggal (KHGT) yang dipakai Muhammadiyah.\n\n"
                        + "Huruf Arab: Scheherazade New, SIL Global (OFL 1.1). Suara adzan: Atcovi, Wikimedia Commons (CC0).\n\n"
                        + "Catatan solat dan lokasi tidak pernah dikirim ke mana pun.")
                .setPositiveButton("Tutup", null)
                .setNeutralButton("Buka GitHub", (x, y) -> a.bukaAman(new Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/" + Pembaruan.REPO))))
                .show()).setVisibility(View.GONE);
    }

    private void kabar(String t, boolean sibuk, Runnable lanjut) {
        this.sibuk = sibuk;
        this.lanjut = lanjut;
        baru.setText(t);
    }

    private void bagian(String s) {
        TextView t = Ui.tebal(a, s, 14, R.color.utama);
        t.setPadding(Ui.dp(a, 12), Ui.dp(a, 20), 0, Ui.dp(a, 4));
        if (android.os.Build.VERSION.SDK_INT >= 28) t.setAccessibilityHeading(true);
        l.addView(t);
    }

    private LinearLayout wadah(String judul, TextView ket) {
        LinearLayout b = Ui.datar(a);
        b.setMinimumHeight(Ui.dp(a, 58));
        b.setPadding(Ui.dp(a, 12), Ui.dp(a, 8), Ui.dp(a, 12), Ui.dp(a, 8));
        b.setBackground(Ui.riak(a, 0, 16));
        LinearLayout t = Ui.tegak(a);
        t.addView(Ui.teks(a, judul, 16, R.color.teks));
        if (ket != null) t.addView(ket);
        b.addView(t, Ui.sisa());
        l.addView(b, Ui.lp(MP, WC));
        return b;
    }

    /** Mengembalikan teks keterangan di bawah judul. */
    private TextView baris(String judul, View.OnClickListener aksi) {
        TextView k = Ui.teks(a, "", 14, R.color.redup);
        LinearLayout b = wadah(judul, k);
        b.setOnClickListener(aksi);
        return k;
    }

    private void saklar(String judul, String ket, String kunci, boolean awal) {
        LinearLayout b = wadah(judul, ket == null ? null : Ui.teks(a, ket, 14, R.color.redup));
        Switch s = new Switch(a);
        int[][] st = {{android.R.attr.state_checked}, {}};
        s.setThumbTintList(new ColorStateList(st, new int[]{a.getColor(R.color.utama), a.getColor(R.color.cincin)}));
        s.setTrackTintList(new ColorStateList(st, new int[]{a.getColor(R.color.utama), a.getColor(R.color.cincin)}));
        s.setChecked(d.p.getBoolean(kunci, awal));
        s.setClickable(false);
        s.setFocusable(false);
        b.addView(s);
        b.setOnClickListener(v -> {
            s.toggle();
            d.p.edit().putBoolean(kunci, s.isChecked()).apply();
            ubah();
        });
    }

    private interface Pilihan {
        void pilih(int i);
    }

    private void pilih(String judul, String[] opsi, int kini, Pilihan p) {
        new AlertDialog.Builder(a).setTitle(judul).setSingleChoiceItems(opsi, kini, (dg, i) -> {
            p.pilih(i);
            ubah();
            dg.dismiss();
        }).show();
    }

    private void pilihWaktu() {
        boolean[] c = new boolean[5];
        for (int i = 0; i < 5; i++) c[i] = d.notif(i);
        new AlertDialog.Builder(a).setTitle("Waktu yang diberi tahu")
                .setMultiChoiceItems(Waktu.NAMA, c, (dg, i, ya) -> c[i] = ya)
                .setPositiveButton("Simpan", (x, y) -> {
                    int v = 0;
                    for (int i = 0; i < 5; i++) if (c[i]) v |= 1 << i;
                    d.p.edit().putInt("notif", v).apply();
                    ubah();
                }).setNegativeButton("Batal", null).show();
    }

    private void pasangWidget() {
        AppWidgetManager m = a.getSystemService(AppWidgetManager.class);
        if (m.isRequestPinAppWidgetSupported()) m.requestPinAppWidget(new ComponentName(a, WidgetSolat.class), null, null);
        else Toast.makeText(a, "Tahan layar utama, pilih Widget, lalu cari Teduh", Toast.LENGTH_LONG).show();
    }

    private void ubah() {
        Jadwal.segarkan(a);
        tampil();
    }

    @Override public View view() { return akar; }

    @Override
    public void tampil() {
        Kota k = d.kota();
        if (k != null) kota.setText(k.nama + ", " + k.provinsi);
        barisIzin.setVisibility(a.getSystemService(NotificationManager.class).areNotificationsEnabled() ? View.GONE : View.VISIBLE);
        barisBaterai.setVisibility(a.getSystemService(PowerManager.class).isIgnoringBatteryOptimizations(a.getPackageName()) ? View.GONE : View.VISIBLE);
        bunyi.setText(BUNYI[d.bunyi()]);
        StringBuilder w = new StringBuilder();
        int n = 0;
        for (int i = 0; i < 5; i++) if (d.notif(i)) {
            w.append(n++ == 0 ? "" : ", ").append(Waktu.NAMA[i]);
        }
        waktu.setText(n == 5 ? "Semua" : n == 0 ? "Tidak ada" : w);
        for (int i = 0; i < MENIT.length; i++) if (MENIT[i] == d.ingat()) ingat.setText(INGAT[i]);
        huruf.setText(HURUF[d.p.getInt("huruf", 1)]);
    }
}
