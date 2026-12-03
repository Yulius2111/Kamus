# Kamus Notif

Kamus Inggris–Indonesia lewat tile Quick Settings. Hasil tampil sebagai toast.

## Cara pakai

1. Buka app sekali. Tekan "Izinkan tampil di atas app lain" lalu aktifkan.
2. Tekan "Tambahkan tile ke Quick Settings", atau buka panel cepat → ikon pensil/Edit → tarik tile "Kamus" ke panel (bisa menggantikan Auto-rotate).
3. Ketuk tile → muncul kolom kosong di atas keyboard.
4. Ketik kata (Inggris atau Indonesia, otomatis terdeteksi), tekan Enter → hanya terjemahannya yang muncul sebagai toast (judul bisa dinyalakan di pengaturan).
5. Buka app lagi kapan saja untuk mengatur lama tampil, ukuran font, jenis font, warna teks, warna latar, opasitas, sudut, posisi, serta efek teks (outline, bayangan, atau keduanya).

Tanpa izin "tampil di atas app lain", Android hanya mengizinkan toast standar, jadi pengaturan gaya tidak berlaku.

## Geser dari pojok bawah (ganti Gemini)

Di app, tekan "Jadikan asisten default" lalu pilih Kamus sebagai Aplikasi asisten digital.
Geser dari pojok kiri/kanan bawah (navigasi gestur) akan membuka kolom ketik.
Di sebagian HP, opsinya ada di Pengaturan → Aplikasi default → Asisten.

## Mode kamus (di app)

1. Offline saja (Gidic)
2. Online saja, 3 lapis tanpa API key: Google Translate → MyMemory → Microsoft Edge Translator (urutan bisa diganti)
3. Gabungan: offline dulu, kalau tidak ketemu lanjut ke lapis online

Hasil online bisa digarisbawahi dan diberi keterangan sumber ("via Google"). Tab "Tes sumber"
membandingkan kecepatan dan hasil semua sumber untuk satu kata.

## Data kamus

`app/src/main/assets/`:

- `en-id.tsv` : `kata<TAB>arti` (Inggris → Indonesia), ±107 ribu entri Gidic
- `id-en.tsv` : dibalik otomatis dari data yang sama, jadi kasar

## Build dan update lewat GitHub

1. Taruh `build.yml` di repo pada `.github/workflows/build.yml` (sekali saja).
2. Upload ZIP ke root repo. ZIP pertama = project lengkap.
3. Workflow otomatis mengekstrak ZIP, menimpa hanya file yang ada di ZIP, commit hasilnya
   ke repo (source terlihat di GitHub), menghapus ZIP-nya, lalu build APK.
4. Untuk update berikutnya, cukup upload ZIP berisi file yang berubah saja (struktur folder
   sama seperti project, mis. `app/src/main/java/com/kamus/notif/Dict.kt`).
5. APK ada di tab Releases.
