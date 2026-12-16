package id.teduh.app;

import android.view.View;

/** Satu tab. View dibuat sekali, lalu diberi tahu saat tampil dan hilang. */
interface Halaman {
    View view();
    void tampil();
    default void hilang() {}
    default boolean kembali() { return false; }
}
