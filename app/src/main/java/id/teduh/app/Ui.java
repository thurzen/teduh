package id.teduh.app;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Interpolator;
import android.view.animation.PathInterpolator;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Potongan tampilan yang dipakai bersama. */
final class Ui {
    static final Interpolator HALUS = new PathInterpolator(.2f, 0, 0, 1);
    static final Typeface SEDANG = Typeface.create("sans-serif-medium", Typeface.NORMAL);
    private static final int RIAK = 0x246E9CD6;

    static int dp(Context c, float v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    static TextView teks(Context c, CharSequence s, float sp, int warna) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(c.getColor(warna));
        return t;
    }

    static TextView tebal(Context c, CharSequence s, float sp, int warna) {
        TextView t = teks(c, s, sp, warna);
        t.setTypeface(SEDANG);
        return t;
    }

    static GradientDrawable kotak(int warna, float r) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(warna);
        g.setCornerRadius(r);
        return g;
    }

    static Drawable riak(Context c, int isi, float rdp) {
        float r = dp(c, rdp);
        return new RippleDrawable(ColorStateList.valueOf(RIAK), isi == 0 ? null : kotak(c.getColor(isi), r), kotak(-1, r));
    }

    static LinearLayout tegak(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }

    static LinearLayout datar(Context c) {
        LinearLayout l = new LinearLayout(c);
        l.setGravity(Gravity.CENTER_VERTICAL);
        return l;
    }

    static LinearLayout.LayoutParams lp(int w, int h) {
        return new LinearLayout.LayoutParams(w, h);
    }

    static LinearLayout.LayoutParams sisa() {
        return new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
    }

    static ImageView ikon(Context c, int res, int warna, String ket) {
        ImageView i = new ImageView(c);
        i.setImageResource(res);
        i.setImageTintList(ColorStateList.valueOf(c.getColor(warna)));
        i.setScaleType(ImageView.ScaleType.CENTER);
        if (ket != null) {
            i.setContentDescription(ket);
            i.setBackground(riak(c, 0, 24));
        }
        return i;
    }

    static TextView tombol(Context c, String s, boolean utama) {
        TextView t = tebal(c, s, 15, utama ? R.color.di_utama : R.color.utama);
        t.setGravity(Gravity.CENTER);
        t.setMinHeight(dp(c, 48));
        t.setPadding(dp(c, 20), 0, dp(c, 20), 0);
        t.setBackground(riak(c, utama ? R.color.utama : R.color.lembut, 16));
        t.setClickable(true);
        t.setFocusable(true);
        return t;
    }

    static void muncul(View v, float dariX, float dariY) {
        v.setAlpha(0);
        v.setTranslationX(dariX);
        v.setTranslationY(dariY);
        v.animate().alpha(1).translationX(0).translationY(0).setDuration(260).setInterpolator(HALUS).withLayer();
    }
}
