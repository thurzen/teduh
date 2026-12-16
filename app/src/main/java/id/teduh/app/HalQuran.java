package id.teduh.app;

import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.AbsListView;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Daftar surah, pencarian, dan halaman baca. */
final class HalQuran implements Halaman {
    private static final int MP = ViewGroup.LayoutParams.MATCH_PARENT, WC = ViewGroup.LayoutParams.WRAP_CONTENT;
    private static final String BASMALAH = "بِسْمِ اللّٰهِ الرَّحْمٰنِ الرَّحِيْمِ";
    private static final ExecutorService KERJA = Executors.newSingleThreadExecutor();

    private final MainActivity a;
    private final Data d;
    private final FrameLayout akar;
    private final LinearLayout depan;
    private final EditText cari;
    private final ListView daftar;
    private final TextView kosong;
    private final Adaptor adaptor = new Adaptor();
    private final Handler h = new Handler(Looper.getMainLooper());
    private final Typeface arab;
    private final List<Baris> baris = new ArrayList<>();
    private volatile int giliran;

    private LinearLayout baca;
    private TextView judulBaca, ketBaca;
    private ListView ayat;
    private int surah;

    /** Satu baris daftar. g >= 0 menunjuk ayat, selain itu surah. */
    private static final class Baris {
        final int surah, g;
        final String judul;
        final CharSequence ket;

        Baris(int surah, int g, String judul, CharSequence ket) {
            this.surah = surah;
            this.g = g;
            this.judul = judul;
            this.ket = ket;
        }
    }

    HalQuran(MainActivity a) {
        this.a = a;
        d = new Data(a);
        arab = a.getResources().getFont(R.font.arab);
        Quran.muatSurah(a);
        KERJA.execute(() -> Quran.muat(a.getApplicationContext()));

        akar = new FrameLayout(a);
        depan = Ui.tegak(a);
        akar.addView(depan, MP, MP);

        LinearLayout kotak = Ui.datar(a);
        kotak.setBackground(Ui.kotak(a.getColor(R.color.kertas), Ui.dp(a, 18)));
        kotak.addView(Ui.ikon(a, R.drawable.i_cari, R.color.redup, null), Ui.dp(a, 48), Ui.dp(a, 52));
        cari = new EditText(a);
        cari.setBackground(null);
        cari.setHint("Yasin, 2:255, atau kata terjemahan");
        cari.setHintTextColor(a.getColor(R.color.redup));
        cari.setTextColor(a.getColor(R.color.teks));
        cari.setTextSize(15);
        cari.setPadding(0, 0, 0, 0);
        cari.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        cari.setImeOptions(EditorInfo.IME_ACTION_SEARCH | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        cari.setOnEditorActionListener((v, i, e) -> {
            tutupKeyboard();
            return true;
        });
        kotak.addView(cari, new LinearLayout.LayoutParams(0, Ui.dp(a, 52), 1));
        ImageView hapus = Ui.ikon(a, R.drawable.i_tutup, R.color.redup, "Hapus pencarian");
        hapus.setVisibility(View.GONE);
        hapus.setOnClickListener(v -> cari.setText(""));
        kotak.addView(hapus, Ui.dp(a, 48), Ui.dp(a, 48));
        int s = Ui.dp(a, 16);
        LinearLayout.LayoutParams kp = Ui.lp(MP, WC);
        kp.setMargins(s, s, s, Ui.dp(a, 8));
        depan.addView(kotak, kp);

        FrameLayout bawah = new FrameLayout(a);
        daftar = new ListView(a);
        siapkan(daftar);
        daftar.setAdapter(adaptor);
        daftar.setOnItemClickListener((p, v, i, id) -> {
            Baris b = baris.get(i);
            tutupKeyboard();
            buka(b.surah, b.g < 0 ? 0 : b.g - Quran.AWAL[b.surah]);
        });
        daftar.setOnScrollListener(gulir(AbsListView.OnScrollListener.SCROLL_STATE_TOUCH_SCROLL, this::tutupKeyboard));
        bawah.addView(daftar, MP, MP);
        kosong = Ui.teks(a, "", 15, R.color.redup);
        kosong.setPadding(Ui.dp(a, 24), Ui.dp(a, 24), Ui.dp(a, 24), 0);
        kosong.setVisibility(View.GONE);
        bawah.addView(kosong);
        depan.addView(bawah, new LinearLayout.LayoutParams(MP, 0, 1));

        cari.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence c, int x, int y, int z) {}
            @Override public void onTextChanged(CharSequence c, int x, int y, int z) {}
            @Override public void afterTextChanged(Editable e) {
                hapus.setVisibility(e.length() > 0 ? View.VISIBLE : View.GONE);
                susun();
                daftar.setSelection(0);
            }
        });
        susun();
    }

    private static AbsListView.OnScrollListener gulir(int saat, Runnable r) {
        return new AbsListView.OnScrollListener() {
            @Override public void onScrollStateChanged(AbsListView v, int st) { if (st == saat) r.run(); }
            @Override public void onScroll(AbsListView v, int x, int y, int z) {}
        };
    }

    private void siapkan(ListView l) {
        l.setDivider(null);
        l.setSelector(Ui.riak(a, 0, 18));
        l.setClipToPadding(false);
        l.setPadding(Ui.dp(a, 8), 0, Ui.dp(a, 8), Ui.dp(a, 16));
        l.setScrollBarStyle(View.SCROLLBARS_OUTSIDE_OVERLAY);
        l.setVerticalScrollBarEnabled(false);
    }

    @Override public View view() { return akar; }

    private boolean membaca() {
        return baca != null && baca.getVisibility() == View.VISIBLE;
    }

    @Override
    public void tampil() {
        if (!membaca()) {
            susun();
            return;
        }
        // Pengaturan huruf, latin, atau terjemahan bisa berubah di tab lain.
        int i = ayat.getFirstVisiblePosition();
        ayat.setAdapter(new AdaptorAyat());
        ayat.setSelection(i);
    }

    @Override public void hilang() { tutupKeyboard(); }

    private void tutupKeyboard() {
        a.getSystemService(InputMethodManager.class).hideSoftInputFromWindow(cari.getWindowToken(), 0);
        cari.clearFocus();
    }

    private static Baris barisSurah(int i) {
        return new Baris(i, -1, Quran.NAMA[i], Quran.ARTI[i] + ", " + Quran.JUMLAH[i] + " ayat");
    }

    private void susun() {
        final int id = ++giliran;
        String q = cari.getText().toString().trim();
        baris.clear();
        kosong.setVisibility(View.GONE);
        if (q.isEmpty()) {
            int g = d.p.getInt("baca", -1);
            if (g >= 0) {
                int s = Quran.surahDari(g);
                baris.add(new Baris(s, g, "Lanjut baca", Quran.NAMA[s] + " ayat " + (g - Quran.AWAL[s] + 1)));
            }
            for (int i = 0; i < 114; i++) baris.add(barisSurah(i));
        } else {
            int g = Quran.rujukan(q);
            if (g >= 0) {
                int s = Quran.surahDari(g);
                baris.add(new Baris(s, g, Quran.NAMA[s] + " ayat " + (g - Quran.AWAL[s] + 1), "Buka ayat ini"));
            } else {
                for (int i : Quran.cariSurah(q)) baris.add(barisSurah(i));
            }
            if (g < 0 && q.length() >= 3 && !q.matches("\\d+")) {
                int warna = a.getColor(R.color.utama);
                h.postDelayed(() -> KERJA.execute(() -> {
                    if (id != giliran) return;
                    Quran.muat(a.getApplicationContext());
                    List<Quran.Hasil> r = Quran.cariTeks(q, 200, warna, () -> id != giliran);
                    h.post(() -> {
                        if (id == giliran) tambah(q, r);
                    });
                }), 180);
            } else if (baris.isEmpty()) {
                tampilKosong(q);
            }
        }
        adaptor.notifyDataSetChanged();
    }

    private void tambah(String q, List<Quran.Hasil> r) {
        for (Quran.Hasil x : r) {
            int s = Quran.surahDari(x.g);
            baris.add(new Baris(s, x.g, Quran.NAMA[s] + " " + (s + 1) + ":" + (x.g - Quran.AWAL[s] + 1), x.cuplikan));
        }
        adaptor.notifyDataSetChanged();
        if (baris.isEmpty()) tampilKosong(q);
    }

    private void tampilKosong(String q) {
        kosong.setText("Tidak ada hasil untuk \"" + q + "\".\n\nCoba nama surah seperti Kahfi, nomor seperti 18:10, atau kata dari terjemahan.");
        kosong.setVisibility(View.VISIBLE);
    }

    private final class Adaptor extends BaseAdapter {
        @Override public int getCount() { return baris.size(); }
        @Override public Object getItem(int i) { return baris.get(i); }
        @Override public long getItemId(int i) { return i; }

        @Override
        public View getView(int i, View v, ViewGroup p) {
            if (v == null) v = baru();
            TextView[] t = (TextView[]) v.getTag();
            Baris b = baris.get(i);
            t[0].setText(String.valueOf(b.surah + 1));
            t[1].setText(b.judul);
            t[2].setText(b.ket);
            t[3].setText(b.g < 0 ? Quran.ARAB[b.surah] : "");
            return v;
        }

        private View baru() {
            LinearLayout l = Ui.datar(a);
            l.setMinimumHeight(Ui.dp(a, 64));
            l.setPadding(Ui.dp(a, 8), Ui.dp(a, 9), Ui.dp(a, 12), Ui.dp(a, 9));
            TextView no = Ui.tebal(a, "", 13, R.color.utama);
            no.setGravity(Gravity.CENTER);
            no.setBackground(Ui.kotak(a.getColor(R.color.lembut), Ui.dp(a, 13)));
            l.addView(no, Ui.dp(a, 40), Ui.dp(a, 40));
            LinearLayout tengah = Ui.tegak(a);
            tengah.setPadding(Ui.dp(a, 14), 0, Ui.dp(a, 10), 0);
            TextView j = Ui.tebal(a, "", 16, R.color.teks), k = Ui.teks(a, "", 13, R.color.redup);
            k.setMaxLines(3);
            k.setEllipsize(TextUtils.TruncateAt.END);
            tengah.addView(j);
            tengah.addView(k);
            l.addView(tengah, Ui.sisa());
            TextView ar = Ui.teks(a, "", 21, R.color.utama);
            ar.setTypeface(arab);
            l.addView(ar);
            l.setTag(new TextView[]{no, j, k, ar});
            return l;
        }
    }

    // --- Halaman baca ---

    private void buka(int s, int ke) {
        if (!Quran.siap()) {
            KERJA.execute(() -> {
                Quran.muat(a.getApplicationContext());
                h.post(() -> buka(s, ke));
            });
            return;
        }
        if (baca == null) buatBaca();
        baca.animate().cancel();
        surah = s;
        judulBaca.setText(Quran.NAMA[s]);
        ketBaca.setText(Quran.ARTI[s] + ", " + Quran.JUMLAH[s] + " ayat, " + (Quran.TURUN[s].startsWith("Mek") ? "Makkiyah" : "Madaniyah"));
        ayat.setAdapter(new AdaptorAyat());
        ayat.setSelection(ke);
        baca.setVisibility(View.VISIBLE);
        Ui.muncul(baca, Ui.dp(a, 56), 0);
        depan.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        ayat.post(this::simpanPosisi);
    }

    @Override
    public boolean kembali() {
        if (membaca()) {
            simpanPosisi();
            susun();
            depan.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);
            baca.animate().alpha(0).translationX(Ui.dp(a, 56)).setDuration(200).setInterpolator(Ui.HALUS).withLayer()
                    .withEndAction(() -> baca.setVisibility(View.GONE));
            return true;
        }
        if (cari.length() > 0) {
            cari.setText("");
            tutupKeyboard();
            return true;
        }
        return false;
    }

    private void simpanPosisi() {
        int akhir = Quran.JUMLAH[surah] - 1, i = Math.max(0, Math.min(ayat.getFirstVisiblePosition(), akhir));
        View v = ayat.getChildAt(0);
        // Ayat yang sudah lewat lebih dari separuh dianggap selesai dibaca.
        if (v != null && v.getBottom() < v.getHeight() / 2 && i < akhir) i++;
        d.p.edit().putInt("baca", Quran.AWAL[surah] + i).apply();
    }

    private void buatBaca() {
        baca = Ui.tegak(a);
        baca.setBackgroundColor(a.getColor(R.color.dasar));
        baca.setClickable(true);
        LinearLayout atas = Ui.datar(a);
        atas.setPadding(Ui.dp(a, 6), Ui.dp(a, 8), Ui.dp(a, 12), Ui.dp(a, 8));
        ImageView balik = Ui.ikon(a, R.drawable.i_kembali, R.color.teks, "Kembali");
        balik.setOnClickListener(v -> kembali());
        atas.addView(balik, Ui.dp(a, 48), Ui.dp(a, 48));
        LinearLayout j = Ui.tegak(a);
        j.setPadding(Ui.dp(a, 6), 0, Ui.dp(a, 8), 0);
        judulBaca = Ui.tebal(a, "", 18, R.color.teks);
        ketBaca = Ui.teks(a, "", 13, R.color.redup);
        j.addView(judulBaca);
        j.addView(ketBaca);
        atas.addView(j, Ui.sisa());
        TextView lompat = Ui.tombol(a, "Ke ayat", false);
        lompat.setOnClickListener(v -> tanyaAyat());
        atas.addView(lompat);
        baca.addView(atas);
        ayat = new ListView(a);
        siapkan(ayat);
        ayat.setFastScrollEnabled(true);
        ayat.setOnScrollListener(gulir(AbsListView.OnScrollListener.SCROLL_STATE_IDLE, this::simpanPosisi));
        ayat.setOnItemLongClickListener((p, v, i, id) -> {
            menuAyat(v, i);
            return true;
        });
        baca.addView(ayat, new LinearLayout.LayoutParams(MP, 0, 1));
        akar.addView(baca, MP, MP);
    }

    private void tanyaAyat() {
        EditText e = new EditText(a);
        e.setInputType(InputType.TYPE_CLASS_NUMBER);
        e.setFilters(new InputFilter[]{new InputFilter.LengthFilter(3)});
        e.setHint("1 sampai " + Quran.JUMLAH[surah]);
        e.setTextColor(a.getColor(R.color.teks));
        e.setHintTextColor(a.getColor(R.color.redup));
        FrameLayout f = new FrameLayout(a);
        f.setPadding(Ui.dp(a, 20), Ui.dp(a, 8), Ui.dp(a, 20), 0);
        f.addView(e);
        AlertDialog dg = new AlertDialog.Builder(a).setTitle("Buka ayat").setView(f)
                .setPositiveButton("Buka", (x, y) -> {
                    String t = e.getText().toString();
                    if (t.isEmpty()) return;
                    int n = Integer.parseInt(t);
                    if (n < 1 || n > Quran.JUMLAH[surah]) {
                        Toast.makeText(a, Quran.NAMA[surah] + " punya " + Quran.JUMLAH[surah] + " ayat", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    ayat.setSelection(n - 1);
                    ayat.post(this::simpanPosisi);
                }).setNegativeButton("Batal", null).create();
        dg.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
        dg.show();
        e.requestFocus();
    }

    private void menuAyat(View v, int i) {
        String[] t = Quran.ayat(Quran.AWAL[surah] + i);
        String teks = t[0] + "\n\n" + t[2] + "\n\nQS. " + Quran.NAMA[surah] + " " + (surah + 1) + ":" + (i + 1);
        PopupMenu m = new PopupMenu(a, v, Gravity.CENTER);
        m.getMenu().add(0, 0, 0, "Salin ayat");
        m.getMenu().add(0, 1, 1, "Bagikan");
        m.setOnMenuItemClickListener(x -> {
            if (x.getItemId() == 0) {
                a.getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("Ayat", teks));
                if (Build.VERSION.SDK_INT < 33) Toast.makeText(a, "Ayat disalin", Toast.LENGTH_SHORT).show();
            } else {
                a.startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, teks), null));
            }
            return true;
        });
        m.show();
    }

    private static String angkaArab(int n) {
        StringBuilder b = new StringBuilder();
        for (char c : Integer.toString(n).toCharArray()) b.append((char) (c - '0' + 0x660));
        return b.toString();
    }

    private final class AdaptorAyat extends BaseAdapter {
        private final int s = surah;
        private final boolean latin = d.p.getBoolean("latin", true), arti = d.p.getBoolean("arti", true);
        private final float besar = new float[]{24, 29, 35}[d.p.getInt("huruf", 1)];

        @Override public int getCount() { return Quran.JUMLAH[s]; }
        @Override public Object getItem(int i) { return i; }
        @Override public long getItemId(int i) { return i; }

        @Override
        public View getView(int i, View v, ViewGroup p) {
            if (v == null) v = baru();
            TextView[] t = (TextView[]) v.getTag();
            String[] x = Quran.ayat(Quran.AWAL[s] + i);
            t[0].setVisibility(i == 0 && s != 0 && s != 8 ? View.VISIBLE : View.GONE);
            t[1].setText(String.valueOf(i + 1));
            t[1].setContentDescription("Ayat " + (i + 1));
            t[2].setText(x[0] + " ۝" + angkaArab(i + 1));
            t[3].setText(x[1]);
            t[4].setText(x[2]);
            return v;
        }

        private View baru() {
            LinearLayout l = Ui.tegak(a);
            l.setPadding(Ui.dp(a, 12), Ui.dp(a, 14), Ui.dp(a, 12), Ui.dp(a, 18));
            TextView bis = teksArab(BASMALAH, 25);
            bis.setGravity(Gravity.CENTER);
            bis.setPadding(0, 0, 0, Ui.dp(a, 18));
            l.addView(bis, Ui.lp(MP, WC));
            TextView no = Ui.tebal(a, "", 13, R.color.utama);
            no.setGravity(Gravity.CENTER);
            no.setMinWidth(Ui.dp(a, 38));
            no.setPadding(Ui.dp(a, 8), 0, Ui.dp(a, 8), 0);
            no.setBackground(Ui.kotak(a.getColor(R.color.lembut), Ui.dp(a, 10)));
            l.addView(no, Ui.lp(WC, Ui.dp(a, 28)));
            TextView ar = teksArab("", besar);
            ar.setPadding(0, Ui.dp(a, 4), 0, Ui.dp(a, 6));
            l.addView(ar, Ui.lp(MP, WC));
            TextView la = Ui.teks(a, "", 15, R.color.redup);
            la.setLineSpacing(0, 1.15f);
            la.setPadding(0, 0, 0, Ui.dp(a, 8));
            la.setVisibility(latin ? View.VISIBLE : View.GONE);
            l.addView(la, Ui.lp(MP, WC));
            TextView te = Ui.teks(a, "", 16, R.color.teks);
            te.setLineSpacing(0, 1.2f);
            te.setVisibility(arti ? View.VISIBLE : View.GONE);
            l.addView(te, Ui.lp(MP, WC));
            l.setTag(new TextView[]{bis, no, ar, la, te});
            return l;
        }

        private TextView teksArab(String s, float sp) {
            TextView t = Ui.teks(a, s, sp, R.color.teks);
            t.setTypeface(arab);
            t.setTextLocale(new Locale("ar"));
            t.setTextDirection(View.TEXT_DIRECTION_RTL);
            t.setGravity(Gravity.RIGHT);
            return t;
        }
    }
}
