ALVYRON TOOLS - ANDROID BUILD PROJECT

Isi:
- app/src/main/assets/index.html : file HTML ALVYRON TOOLS asli.
- Android WebView wrapper untuk menjalankan HTML sebagai aplikasi Android.
- JavaScript, DOM storage, audio autoplay, dan koneksi internet diaktifkan.

CARA BUILD APK:
1. Ekstrak ZIP ini.
2. Buka folder ALVYRON-TOOLS melalui Android Studio.
3. Tunggu Gradle Sync selesai. Pastikan Android SDK Platform 35 terpasang.
4. Pilih Build > Build Bundle(s) / APK(s) > Build APK(s).
5. APK debug biasanya berada di app/build/outputs/apk/debug/app-debug.apk.

Catatan:
- Project ini adalah project sumber untuk di-build, bukan file APK yang sudah dikompilasi.
- Fitur yang memanggil API/server eksternal tetap membutuhkan internet dan server API tersebut aktif.
- Audio autoplay dapat tetap dibatasi oleh kebijakan Android/WebView atau sistem perangkat.
- Nama package: com.alvyron.tools
- Versi awal: 1.0.0

PERUBAHAN v1.0.1
- Tombol BYPASS LINK / TikTok downloader: request API sekarang lewat native Android (bebas blokir CORS WebView).
- Aplikasi tidak muat ulang saat keluar lalu masuk lagi. Halaman baru dimuat ulang jika ditinggalkan lebih dari 10 menit
  (ubah RELOAD_AFTER_MS di MainActivity.java; 5 menit = 5 * 60 * 1000L).
- Tombol Back di halaman utama memindahkan aplikasi ke latar belakang (tidak menutup), jadi halaman tetap tersimpan.

Update Fake MLBB: menggunakan endpoint https://api.nexray.eu.cc/maker/fakelobyml dengan parameter avatar (URL foto) dan nickname.


PERUBAHAN v1.0.2 - BACKGROUND MUSIC
- Menambahkan foreground service Android untuk menjaga sesi musik saat aplikasi di latar belakang.
- Menambahkan notifikasi media dengan kontrol Play/Pause dan lock-screen media session.
- Kontrol notifikasi terhubung ke pemutar musik di halaman WebView.
- Android 13+ mungkin meminta izin notifikasi; izinkan agar kontrol musik terlihat.


PERUBAHAN v1.0.3
- Perbaikan error saat ganti icon: icon aplikasi sekarang HANYA lewat mipmap/ic_launcher.png
  (AndroidManifest memakai @mipmap/ic_launcher; drawable/ic_launcher.xml dihapus agar tidak bentrok/duplikat resource).
  Untuk ganti icon, timpa file ic_launcher.png di folder mipmap-mdpi/hdpi/xhdpi/xxhdpi/xxxhdpi.
- YT Play: hasil kini menampilkan detail video (thumbnail, judul, channel, durasi, views) + pemutar audio + tombol Download audio.
- Semua tombol "Lihat respons API / respons mentah" dihapus di semua menu.
- Fake MLBB & Fake Story: bisa pilih foto dari Galeri / Album (foto diunggah otomatis ke hosting gambar sementara agar bisa dipakai API).

PERUBAHAN v1.0.4
- Tombol "Download file" (MediaFire) kini memakai download native Android (DownloadManager), file masuk folder Download.
- Link yang dibuka di jendela baru (target=_blank, mis. "Buka di YouTube") kini dibuka di browser/aplikasi luar.
- Notifikasi musik mengikuti sumber yang sedang aktif: musik Home atau lagu YT Play (judul + channel). Tombol Play/Pause dan Tutup (X).
- Pengaturan > "Notifikasi kontrol musik" untuk mengaktifkan/menonaktifkan notifikasi.
- Jika aplikasi dihapus dari Recent/latar belakang, notifikasi, service, dan musik ikut berhenti.

PERUBAHAN v1.0.5
- Notifikasi musik dikirim ulang otomatis saat aplikasi dibuka lagi (setelah dihapus dari Recent), saat layar kembali aktif,
  setelah izin notifikasi diberikan, dan tiap 15 detik selama musik diputar.
- Judul notifikasi mengikuti lagu yang diputar: judul asli dari hasil YT Play, dan untuk musik Home dari TRACK_TITLES
  (edit di index.html, cari "TRACK_TITLES", urutan sama dengan daftar tracks).


PERUBAHAN v1.0.6
- Menu BYPASS kini punya fitur baru: SFL (sfl.gl). Endpoint: https://api.izzxd.my.id/api/bypass/sfl (parameter url + apikey).
- Request lewat native Android seperti Move2Link; hasil masuk ke Riwayat dengan judul "Bypass SFL".

PERUBAHAN v1.0.7
- Menu DOWNLOADER kini punya fitur baru: AIO. Endpoint: https://api.izzxd.my.id/api/downloader/aio-v5 (parameter url + apikey).
- Mendukung YouTube (youtu.be / youtube.com) dan platform lain yang didukung API. Hasil menampilkan thumbnail, judul, dan daftar pilihan unduhan
  (video / audio / gambar) dengan tombol Download native Android, Salin link, dan Buka.
- Hasil tersimpan di Riwayat dengan judul "Downloader · AIO" (bisa diambil ulang).


PERUBAHAN v1.0.8
- Menu FAKE/MAKER kini punya fitur baru: AUVALYS V2. Endpoint: POST https://api.izzxd.my.id/api/maker/auvalys-v2
  (field file: media + audio; parameter: spotify1-4, audio_song, model, ratio, duration, apikey).
- Foto/video dipilih dari Galeri / Album / Foto (pemilih native Android), audio dipilih lewat file (mp3, m4a, wav, dll).
  Batas ukuran: media 150 MB, audio 50 MB. File disalin sementara ke cache aplikasi dan dihapus saat aplikasi dibuka lagi.
- Upload dilakukan native Android (streaming, tanpa base64) sehingga aman untuk video besar dan bebas blokir CORS.
- Hasil (video/audio/gambar) bisa diputar di halaman dan disimpan ke folder Download.
- Pemilih file bawaan WebView kini mengikuti jenis file input (gambar, video, audio), tidak lagi hanya gambar.


PERUBAHAN v1.0.9
- AIO Downloader: label jenis file diperbaiki. Sebelumnya hampir semua hasil tertulis "Audio" karena pengenalan jenis ikut mencocokkan
  teks acak di dalam URL. Sekarang berdasarkan kualitas (mis. 720p), ekstensi (mp4/m4a/mp3), dan mime.
- Hasil dikelompokkan: Video -> Audio -> Gambar -> File, penomoran per jenis (Video 1, Video 2, Audio 1, ...), duplikat persis dibuang.
- Video "(No Audio)" kini tertulis "(tanpa suara)" disertai catatan; itu video-only (format asli YouTube), unduh file Audio terpisah untuk suaranya.
- Nama file download memuat jenis + kualitas dan tidak menimpa file lama (sebelumnya nama sama bisa membuat download gagal).
- Setelah download selesai/gagal, muncul pesan Toast berisi penyebab (mis. HTTP 403 = link kedaluwarsa/ditolak server).


PERUBAHAN v1.0.10
- Musik Home bertambah 2 lagu: "Dengarlah Kesayanganku X Ada Apa Dengan Cinta" dan "Teri Meri" (file di app/src/main/assets/music/).
- Urutan putar: Musik Latar 1 -> Musik Latar 2 -> Dengarlah Kesayanganku X Ada Apa Dengan Cinta -> Teri Meri -> ulang.
- Judul di notifikasi musik mengikuti lagu yang diputar. Untuk menambah lagu lagi: taruh file mp3 di assets/music/,
  tambahkan path-nya di daftar "tracks" dan judulnya di "TRACK_TITLES" (cari di index.html, urutan harus sama).


PERUBAHAN v1.0.11
- Fake MLBB: request ke API kini lewat native Android (bebas blokir CORS), gambar hasil disimpan ke cache, dan otomatis mencoba ulang
  (maks 3x) jika server sibuk/timeout. Pesan error kini jelas (timeout / koneksi gagal / HTTP xxx beserta pesan dari API).
- Upload foto ke hosting sementara: timeout dipersingkat (host yang diblokir cepat berpindah ke cadangan) dan ditambah cadangan tmpfiles.org.
- Auvalys V2: foto besar dari galeri otomatis dikecilkan (maks 1920 px, JPEG) sebelum upload sehingga jauh lebih cepat.
- Auvalys V2: tampil persentase upload, penanda "Upload selesai, server sedang membuat video", dan timer waktu berjalan.
  Waktu pembuatan video sendiri ditentukan server API (biasanya 1-3 menit); video besar di galeri membuat upload lama.


PERUBAHAN v1.0.12
- Dihapus: fitur HASIL DOWNLOAD, ANICHIN, AIO, dan YTMP4 (kartu menu, halaman, dan kode-nya).
  Menu Downloader kini berisi: TikTok, YT Play, MediaFire.
- Tombol "Download" kini memakai download bawaan Android (DownloadManager): progres tampil di notifikasi sistem,
  file masuk folder Download, dan muncul Toast saat selesai/gagal.
- Riwayat lama bertipe AIO / Anichin / YTMP4 otomatis dibersihkan dari Activity.
- ALVYRON AI: bar "Tulis pesan..." + tombol Kirim kini menempel tepat di atas tombol navigasi (Home, ALVYRON AI, Activity, Developer).
  Tombol "Hapus Percakapan" dipindah ke atas daftar chat.
- Tombol MUSIC ON / PLAY MUSIC dipindah ke menu garis tiga (tampilan tombol tidak diubah).
- Tombol baru "Ganti Tema" di menu garis tiga: Gelap <-> Terang. Pilihan tema tersimpan di perangkat.
- Perbaikan bug lama: hasil TikTok Downloader tidak tampil karena nama fungsi dlRender bentrok dengan Hasil Download.


PERUBAHAN v1.0.13
- Fitur Alight Premium: bagian "Tentang" (teks SC, tombol @alsajalahh, dan tombol Channel) dihapus.


UPDATE v1.0.23 - LIQUID GLASS / YOUTUBE MP4 / OUO
- Menu Downloader: YouTube MP4 dengan resolusi 360p, 480p, dan 720p.
- Menu Bypass: OUO (ouo.io).
- Tema Liquid Glass ditambahkan dan memakai token warna tema aplikasi.
- Kontainer menu Alight Premium mengikuti tema aplikasi; isi iframe pihak ketiga hanya dapat mengikuti tema jika penyedia iframe mendukungnya.
- API Theresav menggunakan header x-apikey melalui koneksi native Android dan fallback browser.


UPDATE v1.0.24 - GITHUB APK BUILDER
- Build APK diperbarui mengikuti alur ZIP To APK BUILD 1.0.
- Token GitHub dimasukkan oleh pengguna dan diverifikasi melalui API GitHub; username terdeteksi otomatis.
- Daftar repository dan branch dimuat otomatis setelah akun terhubung.
- Mendukung pemilihan repository yang sudah ada atau pembuatan repository privat baru.
- ZIP proyek Android Gradle / Web HTML diunggah ke branch build terpisah.
- Workflow Build APK disiapkan pada default branch lalu dijalankan melalui workflow_dispatch.
- Status GitHub Actions dipantau sampai selesai; artifact APK diunduh dan ditawarkan untuk Instal / Simpan.
- Token GitHub tidak lagi ditanam di source code dan tidak disimpan otomatis.
- Izin token yang diperlukan: Contents read/write, Actions read/write, Workflows read/write (fine-grained PAT); atau repo + workflow (classic PAT).
