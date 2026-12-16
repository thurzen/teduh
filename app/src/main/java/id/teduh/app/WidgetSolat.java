package id.teduh.app;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.RelativeSizeSpan;
import android.text.style.StyleSpan;
import android.view.View;
import android.widget.RemoteViews;

public class WidgetSolat extends AppWidgetProvider {
    private static final int[] KOLOM = {R.id.s0, R.id.s1, R.id.s2, R.id.s3, R.id.s4};

    @Override
    public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        Jadwal.segarkan(c);
    }

    static void perbarui(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        if (m == null) return;
        int[] ids = m.getAppWidgetIds(new ComponentName(c, WidgetSolat.class));
        for (int id : ids) {
            RemoteViews v = buat(c);
            // Pada sel yang pendek, tombol centang lebih penting daripada baris judul.
            int tinggi = m.getAppWidgetOptions(id).getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT);
            v.setViewVisibility(R.id.kepala, tinggi > 0 && tinggi < 137 ? View.GONE : View.VISIBLE);
            // Pada sel yang tinggi, perluas tombolnya supaya gampang dipencet.
            float dp = c.getResources().getDisplayMetrics().density;
            int isi = (int) (dp * (8 + Math.max(0, Math.min(28, (tinggi - 145) / 2))));
            for (int k : KOLOM) v.setViewPadding(k, 0, isi, 0, isi);
            m.updateAppWidget(id, v);
        }
    }

    @Override
    public void onAppWidgetOptionsChanged(Context c, AppWidgetManager m, int id, Bundle o) {
        perbarui(c);
    }

    private static RemoteViews buat(Context c) {
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget);
        v.setOnClickPendingIntent(android.R.id.background,
                PendingIntent.getActivity(c, 2, new Intent(c, MainActivity.class), PendingIntent.FLAG_IMMUTABLE));
        Data d = new Data(c);
        Kota k = d.kota();
        if (k == null) return v;

        long kini = System.currentTimeMillis(), hari = Waktu.hariSolat(k, kini, d.subuh18());
        Waktu.Hari w = Waktu.hitung(k, hari, d.subuh18());
        int aktif = 0;
        for (int i = 0; i < 5; i++) if (kini >= w.millis(i)) aktif = i;
        String lanjut = aktif < 4 ? Waktu.NAMA[aktif + 1] + " " + Waktu.jam(w.solat[aktif + 1])
                : "Subuh " + Waktu.jam(Waktu.hitung(k, hari + 1, d.subuh18()).solat[0]);
        v.setTextViewText(R.id.berikut, "Berikutnya " + lanjut);
        v.setTextViewText(R.id.jumlah, Integer.bitCount(d.catatan(hari)) + " dari 5");

        for (int i = 0; i < 5; i++) {
            int id = KOLOM[i];
            boolean masuk = kini >= w.millis(i), sudah = d.sudah(hari, i);
            String jam = Waktu.jam(w.solat[i]);
            SpannableString s = new SpannableString(Waktu.NAMA[i] + "\n" + jam);
            int a = s.length() - jam.length();
            s.setSpan(new RelativeSizeSpan(1.25f), a, s.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            s.setSpan(new StyleSpan(Typeface.BOLD), a, s.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            v.setTextViewText(id, s);
            v.setContentDescription(id, Waktu.NAMA[i] + " " + jam + (sudah ? ", sudah solat" : masuk ? ", belum dicatat" : ", belum masuk waktu"));
            v.setInt(id, "setBackgroundResource", i == aktif ? R.drawable.w_kini : R.drawable.w_biasa);
            v.setBoolean(id, "setEnabled", masuk);

            Intent in = Jadwal.niatCatat(c, hari, i).setData(Uri.parse("teduh://widget/" + hari + "/" + i));
            if (Build.VERSION.SDK_INT >= 31) {
                v.setCompoundButtonChecked(id, sudah);
                v.setOnCheckedChangeResponse(id, RemoteViews.RemoteResponse.fromPendingIntent(
                        PendingIntent.getBroadcast(c, 0, in, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_MUTABLE)));
            } else {
                v.setTextViewCompoundDrawables(id, 0, 0, 0,
                        sudah ? R.drawable.w_cek_on : masuk ? R.drawable.w_cek_off : R.drawable.w_cek_nanti);
                v.setOnClickPendingIntent(id, PendingIntent.getBroadcast(c, 0, in, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
            }
        }
        return v;
    }
}
