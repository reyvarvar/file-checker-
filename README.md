# DocuRadar

Aplikasi desktop Java Swing untuk mengaudit folder kuliah. Scan menampilkan usulan kategori, skor, dan alasan untuk setiap file. File baru berpindah saat Anda memilih **Rapikan Sekarang** atau **Pindahkan ke Karantina**.

## Menjalankan

Gunakan JDK 17 atau lebih baru. Dari direktori proyek, jalankan perintah berikut di terminal.

```sh
javac --release 17 -encoding UTF-8 -d out -sourcepath src src/Main.java
java -ea -cp out Main
```

Jalankan aplikasi dari direktori yang sama setiap kali agar aturan dan riwayat Undo tetap tersedia. Opsi `-ea` mengaktifkan pemeriksaan internal dengan `assert`.

## Alur kerja

1. Di **Scan & Rapikan**, pilih folder atau tekan **Downloads**, atur pemindaian subfolder, lalu tekan **Scan Sekarang**. Hasil dengan skor di bawah 55 atau selisih dua kategori teratas kurang dari 15 poin ditandai **Perlu Dicek**. Periksa alasan dan ubah **Folder Tujuan** lewat dropdown.
2. **Rapikan Sekarang** memproses hasil scan, termasuk baris yang tersembunyi oleh filter. File yang masih diusulkan sebagai sampah menunggu pilihan Anda di **Duplikat & 0 KB**. Jika nama sudah terpakai, DocuRadar menambahkan `_1`, `_2`, dan seterusnya.
3. Di **Cari Cepat**, ketik satu atau beberapa kata lengkap dari nama atau isi file. Pilih hasil untuk membaca cuplikan, membuka file, atau membuka foldernya.
4. Di **Duplikat & 0 KB**, centang file yang ingin dipindahkan ke `_Karantina_Sampah`. Satu file acuan per kelompok SHA-256 tetap di tempat. **Undo Terakhir** mengembalikan satu batch, termasuk bagian yang selesai sebelum pembatalan. Jika lokasi asal terisi atau isi file tujuan berubah, Undo berhenti dan riwayat yang tersisa dapat dicoba kembali. Scan ulang setelah memindahkan atau mengembalikan file.
5. Di **Aturan Kategori**, masukkan nama dan pasangan seperti `router=85,jaringan komputer=95`. Gunakan **Tambah** untuk kategori baru atau pilih baris lalu **Ubah Terpilih**. Ekspor/impor menggunakan format UTF-8 yang sama dengan `data/rules.txt`. Aturan baru berlaku pada scan berikutnya.
6. **Statistik & Laporan** menampilkan audit terakhir, distribusi kategori, dan ukuran total salinan yang dapat dibersihkan. CSV, HTML, dan LaTeX mencantumkan lokasi saat scan, usulan tujuan, dan lokasi setelah tindakan. Karantina menggunakan ruang disk selama file masih disimpan.

## Cara deteksi

Nama file dipecah menjadi token, termasuk pemisahan camelCase. Aturan isi membaca hingga 8 KiB teks/kode, hingga 512 KiB XML utama DOCX, dan ASCII yang terbaca dalam 32 KiB awal PDF, termasuk metadata judul atau subjek yang tersimpan sebagai teks biasa. PDF hasil pindai memerlukan petunjuk lain seperti nama atau waktu unduh. File ambigu mendapat bonus 18 poin jika waktu modifikasinya berjarak paling jauh 10 menit dari file berkategori kuat. Folder hasil kategori di tingkat teratas dilewati saat scan rekursif.

## Pengujian

```sh
javac --release 17 -encoding UTF-8 -Xlint:all -Werror -d out -sourcepath src src/Main.java tests/FunctionalTest.java tests/SwingFlowTest.java
java -ea -cp out FunctionalTest
java -ea -cp out SwingFlowTest
```

Uji fungsional membuat folder sementara untuk klasifikasi, pencarian, ekspor, benturan nama, pembatalan, dan pemulihan batch. Uji Swing membuka jendela desktop dan menjalankan alur pengguna pada folder contoh.

## Pemetaan konsep PBO

| Konsep | Implementasi |
| --- | --- |
| Enkapsulasi | Record model memvalidasi data di konstruktor. Koleksi bobot kategori disalin saat dibuat. |
| Abstraksi dan pewarisan | Empat turunan `ClassificationRule` memisahkan bukti nama, isi, konteks waktu, dan media/sampah. |
| Polimorfisme | Layanan memanggil `evaluate` lewat tipe aturan dasar. Tiga pengekspor mengimplementasikan `ReportExporter`. |
| Generics dan koleksi | `FileStorage<T>` menyimpan aturan dan jurnal. Indeks terbalik memetakan kata ke daftar file. |
| I/O, exception, dan assertion | Jurnal UTF-8 di `data/history.csv` menyimpan batch, URI asal/tujuan, dan SHA-256. `DocuRadarException` membawa kesalahan operasi ke antarmuka. |
| Multithreading | `SwingWorker` memindai dan memindahkan file di latar belakang. Pembaruan tampilan berjalan di event dispatch thread Swing. |
