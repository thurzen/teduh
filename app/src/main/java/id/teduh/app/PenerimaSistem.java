package id.teduh.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Pasang ulang alarm setelah HP menyala, jam diubah, atau aplikasi diperbarui. */
public class PenerimaSistem extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent in) {
        Jadwal.segarkan(c);
    }
}
