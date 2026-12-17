# Teduh

Aplikasi solat ringan untuk Android, dengan widget 4x2 untuk mencatat apakah kamu sudah solat. Selesai solat, pencet tombol di bawah jamnya. Tidak perlu membuka aplikasi.

**[Unduh APK terbaru](https://github.com/thurzen/teduh/releases/latest)** (1,5 MB, Android 8 ke atas)

<img src="docs/widget.png" width="480" alt="Widget berisi lima waktu solat dengan tombol centang di bawahnya">

| Beranda | Qur'an | Kiblat |
|---|---|---|
| <img src="docs/beranda.png" width="240" alt="Jadwal solat hari ini"> | <img src="docs/quran.png" width="240" alt="Ayat dengan tulisan Arab, latin, dan terjemahan"> | <img src="docs/kiblat.png" width="240" alt="Kompas arah kiblat"> |

> Teduh baru diuji di emulator Android 14, belum di HP sungguhan. Kalau ada yang tidak jalan, [laporkan di sini](https://github.com/thurzen/teduh/issues) dengan menyebut tipe HP dan versi Android-nya.

## Isinya

- **Jadwal solat** untuk 517 kabupaten dan kota, dihitung di HP tanpa internet.
- **Widget 4x2** dengan jadwal tombol "sudah solat" untuk kelima waktu, tanggal masehi dan hijriah, serta nama daerahmu. Centang berarti sudah, silang berarti terlewat, strip berarti belum masuk waktunya. Yang terlewat tetap bisa dicentang.
- **Notifikasi adzan.** Suaranya bisa diganti nada singkat atau senyap, dan tiap waktu bisa dimatikan sendiri.
- **Pengingat** kalau solatnya belum dicatat 30 menit setelah adzan. Jedanya bisa diubah atau dimatikan.
- **Al-Qur'an** 30 juz dengan latin dan terjemahan, semuanya tersimpan di HP. Cari dengan nama surah, nomor ayat (`yasin 12` atau `2:255`), atau kata dalam terjemahan.
- **Kompas kiblat.**
- **Tanggal hijriah** menurut Kalender Hijriah Global Tunggal (KHGT) Muhammadiyah.

Tidak ada iklan, akun, atau pelacak. Catatan solatmu disimpan di HP.

## Cara memasang

1. Unduh APK dari [halaman rilis](https://github.com/thurzen/teduh/releases/latest), lalu pasang. Android mungkin meminta izin memasang aplikasi dari browser.
2. Buka Teduh, pilih kotamu, lalu izinkan notifikasi.
3. Tekan lama layar utama HP, pilih **Widget**, lalu cari **Teduh**.

Untuk memperbarui, buka **Setelan** lalu ketuk **Update terbaru**.

## Soal ketepatan jadwal

Teduh menghitung dengan kriteria Kemenag: Subuh 20°, Isya 18°, ditambah ihtiyat. Hasilnya dicocokkan dengan jadwal Bimas Islam untuk 517 kabupaten dan kota pada tiga bulan sampel (Desember 2026, Maret dan Juni 2027). Sebanyak 97,5% waktunya sama persis, sisanya berbeda 1 menit.

Muhammadiyah memakai 18° untuk Subuh, jadi waktunya lebih siang sekitar 8 menit. Kalau mau mengikuti itu, nyalakan **Subuh versi Muhammadiyah** di Setelan.

## Izin yang dipakai

| Izin | Gunanya |
|---|---|
| Notifikasi | Adzan dan pengingat |
| Alarm tepat waktu, jalan saat HP menyala | Supaya adzan tidak telat dan tetap aktif setelah HP dinyalakan ulang |
| Lokasi perkiraan | Memilih kota terdekat. Hanya diminta kalau kamu menekan tombol lokasi |
| Internet, pasang aplikasi | Hanya dipakai saat kamu menekan **Update terbaru** |

## Kalau ada masalah

- **Adzan telat atau tidak muncul:** atur baterai Teduh ke "Tanpa batasan" di info aplikasi. Di Xiaomi, Poco, Oppo, dan Vivo, nyalakan juga "Mulai otomatis".
- **Adzan tidak bersuara:** suaranya mengikuti volume notifikasi, jadi ikut diam saat HP dalam mode getar, senyap, atau Jangan Ganggu.
- **Adzan berhenti di tengah:** Android menghentikan suara notifikasi saat panel notifikasi dibuka.
- **Arah kiblat melenceng:** jauhkan HP dari logam dan magnet, lalu gerakkan membentuk angka 8.

## Sumber data

- Teks Al-Qur'an, latin, dan terjemahan Kementerian Agama RI, lewat [equran.id](https://equran.id).
- Koordinat kota dan jadwal pembanding Bimas Islam Kemenag, lewat [myQuran](https://api.myquran.com).
- Suara adzan: [The Adhan oleh Aaqib Azeez](https://commons.wikimedia.org/wiki/File:The_Adhan_-_Muslim_Call_to_Prayer_-_Aaqib_Azeez.mp3), CC0.
- Huruf Arab: [Scheherazade New](https://software.sil.org/scheherazade/) dari SIL, [OFL 1.1](lisensi/ScheherazadeNew-OFL.txt).

Teduh bukan aplikasi resmi Kemenag atau Muhammadiyah.

## Build sendiri

Perlu JDK 17 dan Android SDK 34.

```
./gradlew assembleRelease
```

Hasilnya ada di `app/build/outputs/apk/release/`. Build buatanmu ditandatangani dengan kunci lain, jadi tidak bisa dipasang di atas APK dari halaman rilis. Teduh ditulis dengan Java tanpa pustaka tambahan.

## Lisensi

Kodenya [MIT](LICENSE). Teks Al-Qur'an, suara adzan, dan huruf mengikuti ketentuan sumbernya masing-masing.
