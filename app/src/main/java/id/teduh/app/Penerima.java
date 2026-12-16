package id.teduh.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

public class Penerima extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent in) {
        if (Jadwal.ALARM.equals(in.getAction())) {
            Jadwal.berbunyi(c, in);
        } else if (Pembaruan.AKSI.equals(in.getAction())) {
            Pembaruan.hasil(c, in);
        } else if (Jadwal.CATAT.equals(in.getAction())) {
            long hari = in.getLongExtra("hari", -1);
            int ke = in.getIntExtra("ke", -1);
            if (hari < 0 || ke < 0 || ke > 4) return;
            boolean ya;
            if (in.hasExtra("ya")) ya = in.getBooleanExtra("ya", true);
            else if (android.os.Build.VERSION.SDK_INT >= 31 && in.hasExtra(RemoteViews.EXTRA_CHECKED))
                ya = in.getBooleanExtra(RemoteViews.EXTRA_CHECKED, true);
            else ya = !new Data(c).sudah(hari, ke);
            Jadwal.catat(c, hari, ke, ya);
        }
    }
}
