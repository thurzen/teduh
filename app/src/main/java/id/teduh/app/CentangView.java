package id.teduh.app;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PathMeasure;
import android.view.View;

/** Lingkaran status: kosong, strip (belum waktunya), silang (terlewat), atau centang. Sama bentuknya dengan yang di widget. */
final class CentangView extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path utuh = new Path(), potong = new Path();
    private final PathMeasure ukur = new PathMeasure();
    private final int cincin, utama, centang, silang;
    private float maju;
    private boolean nanti, lewat, isi;
    private ValueAnimator anim;

    CentangView(Context c) {
        super(c);
        cincin = c.getColor(R.color.cincin);
        utama = c.getColor(R.color.utama);
        centang = c.getColor(R.color.di_utama);
        silang = c.getColor(R.color.lewat);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
    }

    void atur(boolean ya, boolean belumWaktu, boolean terlewat, boolean gerak) {
        nanti = belumWaktu;
        lewat = terlewat;
        if (anim != null) anim.cancel();
        if (!gerak || ya == isi) {
            isi = ya;
            maju = ya ? 1 : 0;
            invalidate();
            return;
        }
        isi = ya;
        anim = ValueAnimator.ofFloat(maju, ya ? 1 : 0).setDuration(ya ? 340 : 200);
        anim.setInterpolator(Ui.HALUS);
        anim.addUpdateListener(a -> {
            maju = (float) a.getAnimatedValue();
            invalidate();
        });
        anim.start();
    }

    @Override
    protected void onDraw(Canvas k) {
        float s = Math.min(getWidth(), getHeight()) / 28f, x = getWidth() / 2f, y = getHeight() / 2f;
        k.translate(x - 14 * s, y - 14 * s);
        k.scale(s, s);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1.8f);
        p.setColor(lewat ? silang : cincin);
        if (nanti) p.setAlpha(166);
        k.drawCircle(14, 14, 11, p);
        p.setStrokeWidth(2.2f);
        if (nanti) k.drawLine(10, 14, 18, 14, p);
        else if (lewat) {
            k.drawLine(10.4f, 10.4f, 17.6f, 17.6f, p);
            k.drawLine(17.6f, 10.4f, 10.4f, 17.6f, p);
        }
        if (maju <= 0) return;
        p.setStyle(Paint.Style.FILL);
        p.setColor(utama);
        k.drawCircle(14, 14, 11.9f * Math.min(1, maju * 1.5f), p);
        float g = Math.max(0, (maju - .4f) / .6f);
        if (g > 0) {
            if (utuh.isEmpty()) {
                utuh.moveTo(8.8f, 14.4f);
                utuh.rLineTo(3.6f, 3.6f);
                utuh.rLineTo(7, -7.6f);
                ukur.setPath(utuh, false);
            }
            potong.rewind();
            ukur.getSegment(0, ukur.getLength() * g, potong, true);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(2.4f);
            p.setColor(centang);
            k.drawPath(potong, p);
        }
    }
}
