package id.teduh.app;

import android.Manifest;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity implements SharedPreferences.OnSharedPreferenceChangeListener {
    private static final int MP = ViewGroup.LayoutParams.MATCH_PARENT, WC = ViewGroup.LayoutParams.WRAP_CONTENT;
    private static final int[] IKON = {R.drawable.t_solat, R.drawable.t_quran, R.drawable.t_kiblat, R.drawable.t_setelan};
    private static final String[] TAB = {"Solat", "Qur'an", "Kiblat", "Setelan"};
    private static final int MINTA_LOKASI = 1, MINTA_NOTIF = 2;

    private final Halaman[] hal = new Halaman[4];
    private final ImageView[] ikon = new ImageView[4];
    private final TextView[] label = new TextView[4];
    private final View[] tombol = new View[4];
    private Data data;
    private SharedPreferences catatan;
    private FrameLayout akar, isi;
    private View pil, pilihan;
    private TextView pesanLokasi;
    private int tab = -1;
    private boolean tampak;
    private final Handler h = new Handler(Looper.getMainLooper());
    private LocationListener pendengar;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        data = new Data(this);
        catatan = getSharedPreferences("catatan", MODE_PRIVATE);
        Jadwal.saluran(this);
        akar = new FrameLayout(this);
        LinearLayout l = Ui.tegak(this);
        isi = new FrameLayout(this);
        l.addView(isi, new LinearLayout.LayoutParams(MP, 0, 1));
        l.addView(buatTab(), MP, Ui.dp(this, 68));
        akar.addView(l, MP, MP);
        setContentView(akar);
        pindah(b == null ? 0 : b.getInt("tab", 0));
        if (data.kota() == null) pilihKota();
    }

    private View buatTab() {
        FrameLayout f = new FrameLayout(this);
        f.setBackgroundColor(getColor(R.color.kertas));
        pil = new View(this);
        pil.setBackground(Ui.kotak(getColor(R.color.lembut), Ui.dp(this, 16)));
        FrameLayout.LayoutParams pp = new FrameLayout.LayoutParams(Ui.dp(this, 60), Ui.dp(this, 32));
        pp.topMargin = Ui.dp(this, 8);
        f.addView(pil, pp);
        LinearLayout l = new LinearLayout(this);
        for (int i = 0; i < 4; i++) {
            final int ke = i;
            LinearLayout t = Ui.tegak(this);
            t.setGravity(Gravity.CENTER_HORIZONTAL);
            t.setPadding(0, Ui.dp(this, 8), 0, 0);
            ikon[i] = Ui.ikon(this, IKON[i], R.color.redup, null);
            t.addView(ikon[i], Ui.dp(this, 60), Ui.dp(this, 32));
            label[i] = Ui.tebal(this, TAB[i], 12, R.color.redup);
            label[i].setPadding(0, Ui.dp(this, 2), 0, 0);
            t.addView(label[i], Ui.lp(WC, WC));
            t.setOnClickListener(v -> pindah(ke));
            t.setContentDescription(TAB[i]);
            tombol[i] = t;
            l.addView(t, new LinearLayout.LayoutParams(0, MP, 1));
        }
        f.addView(l, MP, MP);
        f.addOnLayoutChangeListener((v, x, y, x2, y2, a, b, c, d) -> {
            if (x2 - x != c - a) pil.setTranslationX(pilX(tab));
        });
        return f;
    }

    private float pilX(int i) {
        float w = ((View) pil.getParent()).getWidth() / 4f;
        return w * i + (w - Ui.dp(this, 60)) / 2;
    }

    private Halaman buat(int i) {
        if (hal[i] == null)
            hal[i] = i == 0 ? new HalSolat(this) : i == 1 ? new HalQuran(this) : i == 2 ? new HalKiblat(this) : new HalSetelan(this);
        return hal[i];
    }

    private void pindah(int i) {
        if (i == tab) return;
        int lama = tab;
        tab = i;
        Halaman baru = buat(i);
        if (lama >= 0) {
            if (tampak) hal[lama].hilang();
            isi.removeView(hal[lama].view());
        }
        isi.addView(baru.view(), MP, MP);
        for (int j = 0; j < 4; j++) {
            int w = getColor(j == i ? R.color.utama : R.color.redup);
            ikon[j].setImageTintList(ColorStateList.valueOf(w));
            label[j].setTextColor(w);
            tombol[j].setSelected(j == i);
        }
        if (tampak) baru.tampil();
        if (lama >= 0) {
            Ui.muncul(baru.view(), Ui.dp(this, i > lama ? 28 : -28), 0);
            pil.animate().translationX(pilX(i)).setDuration(300).setInterpolator(Ui.HALUS);
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle b) {
        super.onSaveInstanceState(b);
        b.putInt("tab", tab);
    }

    @Override
    protected void onResume() {
        super.onResume();
        tampak = true;
        catatan.registerOnSharedPreferenceChangeListener(this);
        Jadwal.segarkan(this);
        hal[tab].tampil();
    }

    @Override
    protected void onPause() {
        tampak = false;
        catatan.unregisterOnSharedPreferenceChangeListener(this);
        hal[tab].hilang();
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        berhentiCari();
        super.onDestroy();
    }

    @Override
    public void onSharedPreferenceChanged(SharedPreferences p, String k) {
        if (hal[0] != null && tab == 0) ((HalSolat) hal[0]).berubah();
    }

    @Override
    public void onBackPressed() {
        if (pilihan != null) {
            if (data.kota() == null) super.onBackPressed();
            else tutupPilihan();
        } else if (!hal[tab].kembali()) {
            if (tab != 0) pindah(0);
            else super.onBackPressed();
        }
    }

    void bukaAman(Intent in) {
        try {
            startActivity(in);
        } catch (ActivityNotFoundException e) {
            startActivity(new Intent(Settings.ACTION_SETTINGS));
        }
    }

    // --- Pilih kota ---

    void pilihKota() {
        if (pilihan != null) return;
        boolean pertama = data.kota() == null;
        LinearLayout l = Ui.tegak(this);
        l.setBackgroundColor(getColor(R.color.dasar));
        l.setClickable(true);
        l.setPadding(Ui.dp(this, 20), Ui.dp(this, pertama ? 32 : 12), Ui.dp(this, 20), 0);
        if (!pertama) {
            ImageView x = Ui.ikon(this, R.drawable.i_kembali, R.color.teks, "Kembali");
            x.setOnClickListener(v -> tutupPilihan());
            LinearLayout.LayoutParams xp = Ui.lp(Ui.dp(this, 48), Ui.dp(this, 48));
            xp.leftMargin = -Ui.dp(this, 14);
            l.addView(x, xp);
        }
        l.addView(Ui.tebal(this, pertama ? "Kamu di mana?" : "Ganti kota", 26, R.color.teks));
        pesanLokasi = Ui.teks(this, "Jadwal mengikuti Kemenag untuk tiap kabupaten dan kota.", 15, R.color.redup);
        pesanLokasi.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 18));
        l.addView(pesanLokasi);
        TextView gps = Ui.tombol(this, "Pakai lokasiku", true);
        gps.setOnClickListener(v -> mintaLokasi());
        l.addView(gps, MP, Ui.dp(this, 52));

        EditText cari = new EditText(this);
        cari.setHint("Atau ketik nama kota");
        cari.setHintTextColor(getColor(R.color.redup));
        cari.setTextColor(getColor(R.color.teks));
        cari.setTextSize(16);
        cari.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        cari.setBackground(Ui.kotak(getColor(R.color.kertas), Ui.dp(this, 16)));
        cari.setPadding(Ui.dp(this, 18), 0, Ui.dp(this, 18), 0);
        LinearLayout.LayoutParams cp = Ui.lp(MP, Ui.dp(this, 52));
        cp.setMargins(0, Ui.dp(this, 12), 0, Ui.dp(this, 8));
        l.addView(cari, cp);

        List<Kota> semua = Kota.semua(this), tampil = new ArrayList<>(semua);
        BaseAdapter ad = new BaseAdapter() {
            @Override public int getCount() { return tampil.size(); }
            @Override public Object getItem(int i) { return tampil.get(i); }
            @Override public long getItemId(int i) { return i; }
            @Override public View getView(int i, View v, ViewGroup p) {
                LinearLayout r = (LinearLayout) v;
                if (r == null) {
                    r = Ui.tegak(MainActivity.this);
                    r.setGravity(Gravity.CENTER_VERTICAL);
                    r.setMinimumHeight(Ui.dp(MainActivity.this, 60));
                    r.setPadding(Ui.dp(MainActivity.this, 14), 0, Ui.dp(MainActivity.this, 14), 0);
                    r.addView(Ui.teks(MainActivity.this, "", 16, R.color.teks));
                    r.addView(Ui.teks(MainActivity.this, "", 13, R.color.redup));
                }
                Kota k = tampil.get(i);
                ((TextView) r.getChildAt(0)).setText(k.nama);
                ((TextView) r.getChildAt(1)).setText(k.provinsi);
                return r;
            }
        };
        ListView lv = new ListView(this);
        lv.setDivider(null);
        lv.setSelector(Ui.riak(this, 0, 16));
        lv.setVerticalScrollBarEnabled(false);
        TextView kosong = Ui.teks(this, "Kota itu tidak ada di daftar Kemenag. Coba nama kabupatennya.", 15, R.color.redup);
        kosong.setPadding(Ui.dp(this, 14), Ui.dp(this, 16), Ui.dp(this, 14), 0);
        FrameLayout bawah = new FrameLayout(this);
        bawah.addView(lv, MP, MP);
        bawah.addView(kosong);
        lv.setEmptyView(kosong);
        lv.setAdapter(ad);
        lv.setOnItemClickListener((p, v, i, id) -> {
            data.kota(tampil.get(i));
            selesaiPilih();
        });
        cari.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence c, int x, int y, int z) {}
            @Override public void onTextChanged(CharSequence c, int x, int y, int z) {}
            @Override public void afterTextChanged(Editable e) {
                String q = e.toString().trim().toLowerCase(Locale.ROOT);
                tampil.clear();
                for (Kota k : semua)
                    if (k.nama.toLowerCase(Locale.ROOT).contains(q) || k.provinsi.toLowerCase(Locale.ROOT).contains(q)) tampil.add(k);
                // "Jakarta Selatan" tidak ada di Kemenag, jadi tampilkan yang cocok dengan kata pertama.
                int sp = q.indexOf(' ');
                if (tampil.isEmpty() && sp > 2)
                    for (Kota k : semua) if (k.nama.toLowerCase(Locale.ROOT).contains(q.substring(0, sp))) tampil.add(k);
                ad.notifyDataSetChanged();
                lv.setSelection(0);
            }
        });
        l.addView(bawah, new LinearLayout.LayoutParams(MP, 0, 1));
        pilihan = l;
        akar.addView(l, MP, MP);
        if (!pertama) Ui.muncul(l, 0, Ui.dp(this, 40));
    }

    private void selesaiPilih() {
        berhentiCari();
        Jadwal.segarkan(this);
        hal[tab].tampil();
        tutupPilihan();
        if (Build.VERSION.SDK_INT >= 33 && !data.p.getBoolean("tanyaNotif", false)
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            data.p.edit().putBoolean("tanyaNotif", true).apply();
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, MINTA_NOTIF);
        }
    }

    private void tutupPilihan() {
        View v = pilihan;
        if (v == null) return;
        pilihan = null;
        berhentiCari();
        getSystemService(InputMethodManager.class).hideSoftInputFromWindow(v.getWindowToken(), 0);
        v.animate().alpha(0).translationY(Ui.dp(this, 40)).setDuration(220).setInterpolator(Ui.HALUS).withLayer()
                .withEndAction(() -> akar.removeView(v));
    }

    void mintaNotifikasi() {
        if (Build.VERSION.SDK_INT >= 33 && (!data.p.getBoolean("tanyaNotif", false)
                || shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS))) {
            data.p.edit().putBoolean("tanyaNotif", true).apply();
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, MINTA_NOTIF);
        } else {
            bukaAman(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName()));
        }
    }

    private void mintaLokasi() {
        if (checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{Manifest.permission.ACCESS_COARSE_LOCATION}, MINTA_LOKASI);
        else cariLokasi();
    }

    @Override
    public void onRequestPermissionsResult(int kode, String[] p, int[] g) {
        boolean ya = g.length > 0 && g[0] == PackageManager.PERMISSION_GRANTED;
        if (kode == MINTA_LOKASI) {
            if (ya) cariLokasi();
            else lapor("Izin lokasi ditolak. Tidak apa-apa, pilih kotamu dari daftar.");
        } else if (kode == MINTA_NOTIF && tampak) {
            hal[tab].tampil();
        }
    }

    private void lapor(String s) {
        if (pilihan != null) pesanLokasi.setText(s);
    }

    private void berhentiCari() {
        h.removeCallbacksAndMessages(null);
        if (pendengar != null) getSystemService(LocationManager.class).removeUpdates(pendengar);
        pendengar = null;
    }

    @SuppressWarnings("MissingPermission")
    private void cariLokasi() {
        berhentiCari();
        LocationManager lm = getSystemService(LocationManager.class);
        Location terbaik = null;
        List<String> aktif = lm.getProviders(true);
        for (String s : aktif) {
            try {
                Location x = lm.getLastKnownLocation(s);
                if (x != null && (terbaik == null || x.getTime() > terbaik.getTime())) terbaik = x;
            } catch (SecurityException ignored) {
                // GPS butuh izin lokasi presisi di Android lama. Sumber lain tetap dicoba.
            }
        }
        if (terbaik != null && System.currentTimeMillis() - terbaik.getTime() < 3600000L) {
            dapat(terbaik);
            return;
        }
        lapor("Mencari lokasi");
        boolean jalan = false;
        pendengar = new LocationListener() {
            @Override public void onLocationChanged(Location x) { dapat(x); }
            @Override public void onStatusChanged(String s, int i, Bundle b) {}
            @Override public void onProviderEnabled(String s) {}
            @Override public void onProviderDisabled(String s) {}
        };
        for (String s : aktif) {
            if (s.equals(LocationManager.PASSIVE_PROVIDER)) continue;
            try {
                lm.requestLocationUpdates(s, 0, 0, pendengar, Looper.getMainLooper());
                jalan = true;
            } catch (SecurityException ignored) {
                // Sama seperti di atas.
            }
        }
        Location cadangan = terbaik;
        if (!jalan) {
            if (cadangan != null) dapat(cadangan);
            else lapor("Lokasi HP sedang mati. Nyalakan dulu, atau pilih kotamu dari daftar.");
            return;
        }
        h.postDelayed(() -> {
            berhentiCari();
            if (cadangan != null) dapat(cadangan);
            else lapor("Lokasi belum ketemu. Coba lagi di dekat jendela, atau pilih kotamu dari daftar.");
        }, 20000);
    }

    private void dapat(Location x) {
        berhentiCari();
        if (pilihan == null) return;
        Kota k = Kota.terdekat(this, x.getLatitude(), x.getLongitude());
        if (k.jarakKm(x.getLatitude(), x.getLongitude()) > 200) {
            lapor("Lokasimu di luar Indonesia. Pilih kota dari daftar.");
            return;
        }
        data.kota(k);
        data.titik(x.getLatitude(), x.getLongitude());
        selesaiPilih();
    }
}
