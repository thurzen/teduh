package id.teduh.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.hardware.GeomagneticField;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.Surface;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Kompas kiblat. Sensor hanya hidup selama halaman ini terlihat. */
final class HalKiblat implements Halaman, SensorEventListener {
    private final MainActivity a;
    private final Data d;
    private final LinearLayout akar;
    private final TextView arah, ket, pesan;
    private final Kompas kompas;
    private final SensorManager sm;
    private final Sensor sensor;
    private final float[] r = new float[9], r2 = new float[9], o = new float[3];
    private float kiblat, simpang, halus = Float.NaN;
    private boolean pas;
    private int akurasi = SensorManager.SENSOR_STATUS_ACCURACY_HIGH;

    HalKiblat(MainActivity a) {
        this.a = a;
        d = new Data(a);
        sm = a.getSystemService(SensorManager.class);
        Sensor s = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);
        sensor = s != null ? s : sm.getDefaultSensor(Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR);
        akar = Ui.tegak(a);
        akar.setGravity(Gravity.CENTER_HORIZONTAL);
        int p = Ui.dp(a, 24);
        akar.setPadding(p, p, p, p);
        arah = Ui.tebal(a, "", 24, R.color.teks);
        arah.setGravity(Gravity.CENTER);
        ket = Ui.teks(a, "", 15, R.color.redup);
        ket.setGravity(Gravity.CENTER);
        ket.setPadding(0, Ui.dp(a, 4), 0, 0);
        pesan = Ui.teks(a, "", 14, R.color.redup);
        pesan.setGravity(Gravity.CENTER);
        pesan.setMinLines(2);
        kompas = new Kompas(a);
        akar.addView(arah);
        akar.addView(ket);
        akar.addView(kompas, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        akar.addView(pesan);
    }

    @Override public View view() { return akar; }

    @Override
    public void tampil() {
        Kota k = d.kota();
        if (k == null) return;
        boolean gps = d.p.contains("lat");
        double la = gps ? d.p.getFloat("lat", 0) : k.lat, lo = gps ? d.p.getFloat("lon", 0) : k.lon;
        kiblat = (float) Kota.kiblat(la, lo);
        simpang = new GeomagneticField((float) la, (float) lo, 50, System.currentTimeMillis()).getDeclination();
        ket.setText(Math.round(kiblat) + "° dari utara, dihitung dari " + (gps ? "lokasimu" : k.nama));
        halus = Float.NaN;
        pas = false;
        if (sensor == null) {
            arah.setText("Kiblat di " + Math.round(kiblat) + "°");
            pesan.setText("HP ini tidak punya sensor kompas. Pakai sudut di atas dengan kompas lain, dihitung searah jarum jam dari utara.");
            kompas.atur(0, kiblat, false);
            return;
        }
        arah.setText("Mencari arah");
        pesan.setText("");
        sm.registerListener(this, sensor, SensorManager.SENSOR_DELAY_GAME);
    }

    @Override public void hilang() { sm.unregisterListener(this); }

    @Override
    public void onSensorChanged(SensorEvent e) {
        SensorManager.getRotationMatrixFromVector(r, e.values);
        int x = SensorManager.AXIS_X, y = SensorManager.AXIS_Y;
        switch (a.getWindowManager().getDefaultDisplay().getRotation()) {
            case Surface.ROTATION_90: x = SensorManager.AXIS_Y; y = SensorManager.AXIS_MINUS_X; break;
            case Surface.ROTATION_180: x = SensorManager.AXIS_MINUS_X; y = SensorManager.AXIS_MINUS_Y; break;
            case Surface.ROTATION_270: x = SensorManager.AXIS_MINUS_Y; y = SensorManager.AXIS_X; break;
        }
        SensorManager.remapCoordinateSystem(r, x, y, r2);
        SensorManager.getOrientation(r2, o);
        float az = (float) Math.toDegrees(o[0]) + simpang;
        if (Float.isNaN(halus)) halus = az;
        halus += selisih(az, halus) * .18f;
        float beda = selisih(kiblat, halus);
        boolean kini = Math.abs(beda) < (pas ? 5 : 3);
        if (kini && !pas) akar.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
        pas = kini;
        String t = pas ? "Pas menghadap kiblat" : "Putar ke " + (beda > 0 ? "kanan " : "kiri ") + Math.round(Math.abs(beda)) + "°";
        if (!t.contentEquals(arah.getText())) arah.setText(t);
        boolean datar = Math.abs(Math.toDegrees(o[1])) < 45 && Math.abs(Math.toDegrees(o[2])) < 45;
        String ps = akurasi <= SensorManager.SENSOR_STATUS_ACCURACY_LOW
                ? "Kompas kurang akurat. Gerakkan HP membentuk angka 8."
                : datar ? "Jauhkan dari logam, magnet, dan casing bermagnet." : "Tidurkan HP mendatar supaya arahnya tepat.";
        if (!ps.contentEquals(pesan.getText())) pesan.setText(ps);
        kompas.atur(halus, kiblat, pas);
    }

    private static float selisih(float x, float y) {
        return ((x - y) % 360 + 540) % 360 - 180;
    }

    @Override public void onAccuracyChanged(Sensor s, int n) { akurasi = n; }

    private static final class Kompas extends View {
        private static final String[] MATA = {"U", "T", "S", "B"};
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path panah = new Path();
        private final float d;
        private final int teks, garis, utama, lembut, kertas, diUtama;
        private float az, kiblat;
        private boolean pas;

        Kompas(Context c) {
            super(c);
            d = c.getResources().getDisplayMetrics().density;
            teks = c.getColor(R.color.teks);
            garis = c.getColor(R.color.cincin);
            utama = c.getColor(R.color.utama);
            lembut = c.getColor(R.color.lembut);
            kertas = c.getColor(R.color.kertas);
            diUtama = c.getColor(R.color.di_utama);
            p.setTextAlign(Paint.Align.CENTER);
            p.setTypeface(Ui.SEDANG);
            p.setStrokeCap(Paint.Cap.ROUND);
        }

        void atur(float az, float kiblat, boolean pas) {
            if (Math.abs(az - this.az) < .05f && pas == this.pas && kiblat == this.kiblat) return;
            this.az = az;
            this.kiblat = kiblat;
            this.pas = pas;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas k) {
            float x = getWidth() / 2f, y = getHeight() / 2f, r = Math.min(Math.min(x, y) - 22 * d, 170 * d);
            p.setStyle(Paint.Style.FILL);
            p.setColor(pas ? utama : kertas);
            k.drawCircle(x, y, r, p);
            // Tanda tetap di atas: arah depan HP.
            p.setColor(utama);
            k.drawRoundRect(x - 2 * d, y - r - 18 * d, x + 2 * d, y - r - 5 * d, 2 * d, 2 * d, p);

            k.save();
            k.rotate(-az, x, y);
            p.setStyle(Paint.Style.STROKE);
            for (int i = 0; i < 72; i++) {
                boolean b = i % 6 == 0;
                p.setColor(pas ? diUtama : garis);
                p.setAlpha(b ? 255 : 110);
                p.setStrokeWidth((b ? 2 : 1.2f) * d);
                k.drawLine(x, y - r + 10 * d, x, y - r + (b ? 20 : 15) * d, p);
                k.rotate(5, x, y);
            }
            p.setStyle(Paint.Style.FILL);
            p.setTextSize(16 * d);
            p.setColor(pas ? diUtama : teks);
            for (String s : MATA) {
                k.drawText(s, x, y - r + 42 * d, p);
                k.rotate(90, x, y);
            }
            k.rotate(kiblat, x, y);
            p.setColor(pas ? diUtama : utama);
            float u = y - r * .6f;
            panah.rewind();
            panah.moveTo(x, u);
            panah.lineTo(x + 15 * d, u + 26 * d);
            panah.lineTo(x, u + 19 * d);
            panah.lineTo(x - 15 * d, u + 26 * d);
            panah.close();
            k.drawPath(panah, p);
            k.drawRoundRect(x - 2 * d, u + 24 * d, x + 2 * d, y - 24 * d, 2 * d, 2 * d, p);
            // Ka'bah di pusat.
            float q = 15 * d;
            k.drawRoundRect(x - q, y - q, x + q, y + q, 4 * d, 4 * d, p);
            p.setColor(pas ? utama : lembut);
            k.drawRect(x - q, y - q * .45f, x + q, y - q * .15f, p);
            k.restore();
        }
    }
}
