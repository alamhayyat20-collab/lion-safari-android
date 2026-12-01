# LION SAFARI Android V1.1

Android wrapper rasmi untuk aplikasi Lion Safari sedia ada.

- Nama aplikasi: LION SAFARI
- Versi: 1.1
- Application ID: `com.mamalion.lionsafari`
- Sumber aplikasi: `https://lion-safari-v1.alamhayyat20.chatgpt.site`
- Logo: logo Mama Lion asal

## APK

Buka tab **Actions**, pilih **Build Lion Safari APK**, kemudian muat turun artifak **Lion-Safari-V1.1-APK**.

## King Apps Android

Modul `:king` mempunyai ID aplikasi `com.mamalion.kingapps`. Binaan ujian:

```sh
gradle :king:assembleDebug :king:lintDebug
```

Pasang `king/build/outputs/apk/debug/king-debug.apk` pada peranti ujian.
Pilih Mama Lion atau Lion King. Daftar kenderaan di Kaunter, jalankan
status cuci dan pengeringan di Pekerja, kemudian semak status menggunakan
kod pada tab Pelanggan. Tab Utama memaparkan petak dan tugasan semasa.
Pintasan Safari Watch membuka aplikasi Safari Watch yang terpasang.

Ujian menggunakan empat petak setiap cawangan dan data pada satu peranti.
Tab belum menggunakan akaun staf, akses pelanggan merentas peranti, atau
penyelarasan Firebase. Gunakan data ujian sehingga ciri akses tersedia.
