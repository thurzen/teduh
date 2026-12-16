package id.teduh.app;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.view.View;

/**
 * Lintasan matahari hari ini. Garis datar adalah ufuk, jadi kurva memotongnya tepat di terbit dan Maghrib.
 * Titik = lima waktu solat, terisi kalau sudah dicatat.
 */
final class LangitView extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path lintas = new Path();
    private final float d;
    private Waktu.Hari w;
    private int log;
    private double kini;
    private float sapu = 1;
    private boolean malam;
    private Shader latar;

    LangitView(Context c) {
        super(c);
        d = c.getResources().getDisplayMetrics().density;
        p.setStrokeCap(Paint.Cap.ROUND);
    }

    /** kini = menit, negatif kalau bukan hari yang sedang berjalan. */
    void atur(Waktu.Hari w, int log, double kini, boolean malam) {
        this.w = w;
        this.log = log;
        this.kini = kini;
        if (this.malam != malam) latar = null;
        this.malam = malam;
        lintas.reset();
        invalidate();
    }

    void mainkan() {
        ValueAnimator a = ValueAnimator.ofFloat(0, 1).setDuration(900);
        a.setInterpolator(Ui.HALUS);
        a.addUpdateListener(v -> {
            sapu = (float) v.getAnimatedValue();
            invalidate();
        });
        a.start();
    }

    @Override
    protected void onSizeChanged(int a, int b, int e, int f) {
        latar = null;
        lintas.reset();
    }

    private float x(double menit) {
        float m = 18 * d;
        return (float) (m + (getWidth() - 2 * m) * menit / 1440);
    }

    private float y(double menit) {
        double ufuk = Math.cos((w.terbit - w.solat[1]) / 1440.0 * 2 * Math.PI);
        double t = Math.cos((menit - w.solat[1]) / 1440 * 2 * Math.PI) - ufuk;
        return (float) (getHeight() - 48 * d - t * 38 * d);
    }

    @Override
    protected void onDraw(Canvas k) {
        int lebar = getWidth(), tinggi = getHeight();
        Context c = getContext();
        if (latar == null)
            latar = new LinearGradient(0, 0, 0, tinggi, c.getColor(malam ? R.color.malam_atas : R.color.siang_atas),
                    c.getColor(malam ? R.color.malam_bawah : R.color.siang_bawah), Shader.TileMode.CLAMP);
        p.setStyle(Paint.Style.FILL);
        p.setAlpha(255);
        p.setShader(latar);
        k.drawRoundRect(0, 0, lebar, tinggi, 28 * d, 28 * d, p);
        p.setShader(null);
        if (w == null) return;

        int garis = malam ? 0xFFC6DFF8 : 0xFF24477F;
        if (lintas.isEmpty()) {
            for (int m = 0; m <= 1440; m += 20) {
                if (m == 0) lintas.moveTo(x(m), y(m));
                else lintas.lineTo(x(m), y(m));
            }
        }
        p.setStyle(Paint.Style.STROKE);
        p.setColor(garis);
        p.setAlpha(70);
        p.setStrokeWidth(1 * d);
        k.drawLine(18 * d, y(w.terbit), lebar - 18 * d, y(w.terbit), p);
        p.setStrokeWidth(2 * d);
        p.setAlpha(110);
        k.drawPath(lintas, p);

        for (int i = 0; i < 5; i++) {
            float px = x(w.solat[i]), py = y(w.solat[i]);
            p.setStyle(Paint.Style.FILL);
            p.setColor((log >> i & 1) == 1 ? garis : c.getColor(malam ? R.color.malam_bawah : R.color.siang_bawah));
            k.drawCircle(px, py, 4.5f * d, p);
            p.setStyle(Paint.Style.STROKE);
            p.setColor(garis);
            p.setStrokeWidth(1.8f * d);
            k.drawCircle(px, py, 4.5f * d, p);
        }
        if (kini >= 0) {
            double m = kini * sapu;
            p.setStyle(Paint.Style.FILL);
            p.setColor(malam ? 0xFFFFFFFF : 0xFF24477F);
            p.setAlpha(50);
            k.drawCircle(x(m), y(m), 13 * d, p);
            p.setAlpha(255);
            k.drawCircle(x(m), y(m), 7.5f * d, p);
        }
    }
}
