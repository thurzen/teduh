package id.teduh.app;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.media.AudioAttributes;
import android.net.Uri;
import android.os.Build;

/** Satu alarm berantai: hanya kejadian berikutnya yang dipasang, jadi hemat baterai. */
final class Jadwal {
    static final String ALARM = "id.teduh.app.ALARM", CATAT = "id.teduh.app.CATAT";
    static final int ADZAN = 0, INGAT = 1, SEGAR = 2;
    private static final long TELAT = 10 * 60000L;

    /** Segarkan widget dan pasang alarm berikutnya. Aman dipanggil kapan saja. */
    static void segarkan(Context c) {
        WidgetSolat.perbarui(c);
        pasang(c, System.currentTimeMillis());
    }

    static void pasang(Context c, long setelah) {
        Data d = new Data(c);
        Kota k = d.kota();
        if (k == null) return;
        long hari = Waktu.hariIni(k, setelah), pilih = Long.MAX_VALUE, pilihHari = 0;
        int jenis = 0, ke = 0, jeda = d.ingat();
        for (long h = hari - 1; h <= hari + 1; h++) {
            Waktu.Hari w = Waktu.hitung(k, h, d.subuh18());
            // Tengah malam tanggal di widget berganti, dan saat terbit waktu Subuh habis.
            for (int m : new int[]{0, w.terbit}) {
                long t = w.menit(m);
                if (t > setelah && t < pilih) { pilih = t; pilihHari = h; jenis = SEGAR; }
            }
            for (int i = 0; i < 5; i++) {
                long t = w.millis(i);
                if (t > setelah && t < pilih) { pilih = t; pilihHari = h; jenis = ADZAN; ke = i; }
                t += jeda * 60000L;
                if (jeda > 0 && d.notif(i) && !d.sudah(h, i) && t > setelah && t < pilih) {
                    pilih = t; pilihHari = h; jenis = INGAT; ke = i;
                }
            }
        }
        Intent in = new Intent(c, Penerima.class).setAction(ALARM)
                .putExtra("jenis", jenis).putExtra("hari", pilihHari).putExtra("ke", ke).putExtra("pada", pilih);
        PendingIntent pi = PendingIntent.getBroadcast(c, 0, in, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        AlarmManager am = c.getSystemService(AlarmManager.class);
        if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms())
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, pilih, pi);
        else am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, pilih, pi);
    }

    static void berbunyi(Context c, Intent in) {
        long pada = in.getLongExtra("pada", 0), hari = in.getLongExtra("hari", 0);
        int ke = in.getIntExtra("ke", 0), jenis = in.getIntExtra("jenis", 0);
        Data d = new Data(c);
        Kota k = d.kota();
        if (jenis != SEGAR && k != null && d.notif(ke) && System.currentTimeMillis() - pada < TELAT && !d.sudah(hari, ke))
            tampilkan(c, d, k, jenis, hari, ke);
        WidgetSolat.perbarui(c);
        pasang(c, Math.max(pada, System.currentTimeMillis() - TELAT));
    }

    static void saluran(Context c) {
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        NotificationChannel a = new NotificationChannel("adzan", "Adzan", NotificationManager.IMPORTANCE_HIGH);
        a.setDescription("Suara adzan saat waktu solat masuk");
        a.setSound(Uri.parse(ContentResolver.SCHEME_ANDROID_RESOURCE + "://" + c.getPackageName() + "/raw/adzan"),
                new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build());
        nm.createNotificationChannel(a);
        NotificationChannel n = new NotificationChannel("nada", "Waktu solat, nada singkat", NotificationManager.IMPORTANCE_HIGH);
        nm.createNotificationChannel(n);
        NotificationChannel s = new NotificationChannel("senyap", "Waktu solat, tanpa suara", NotificationManager.IMPORTANCE_LOW);
        nm.createNotificationChannel(s);
        NotificationChannel i = new NotificationChannel("ingat", "Pengingat belum dicatat", NotificationManager.IMPORTANCE_DEFAULT);
        nm.createNotificationChannel(i);
    }

    static void tampilkan(Context c, Data d, Kota k, int jenis, long hari, int ke) {
        saluran(c);
        String nama = Waktu.NAMA[ke], ch = jenis == INGAT ? "ingat" : new String[]{"adzan", "nada", "senyap"}[d.bunyi()];
        String jam = Waktu.jam(Waktu.hitung(k, hari, d.subuh18()).solat[ke]);
        PendingIntent buka = PendingIntent.getActivity(c, 1, new Intent(c, MainActivity.class), PendingIntent.FLAG_IMMUTABLE);
        PendingIntent sudah = PendingIntent.getBroadcast(c, 0, niatCatat(c, hari, ke).putExtra("ya", true)
                .setData(Uri.parse("teduh://notif/" + hari + "/" + ke)), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification n = new Notification.Builder(c, ch)
                .setSmallIcon(R.drawable.n_solat)
                .setColor(0xFF24477F)
                .setContentTitle(jenis == INGAT ? "Sudah solat " + nama + "?" : "Waktu " + nama + ", " + jam)
                .setContentText(jenis == INGAT ? nama + " hari ini belum dicatat." : k.nama + " dan sekitarnya")
                .setContentIntent(buka)
                .setGroup("solat" + ke) // supaya tidak ditumpuk sistem dan tombolnya tetap terlihat
                .setAutoCancel(true)
                .setCategory(Notification.CATEGORY_REMINDER)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .addAction(new Notification.Action.Builder(null, "Sudah solat", sudah).build())
                .build();
        c.getSystemService(NotificationManager.class).notify(1 + ke, n);
    }

    static Intent niatCatat(Context c, long hari, int ke) {
        return new Intent(c, Penerima.class).setAction(CATAT).putExtra("hari", hari).putExtra("ke", ke);
    }

    /** Catat dari mana pun (widget, notifikasi, aplikasi). */
    static void catat(Context c, long hari, int ke, boolean ya) {
        new Data(c).catat(hari, ke, ya);
        if (ya) c.getSystemService(NotificationManager.class).cancel(1 + ke);
        segarkan(c);
    }
}
