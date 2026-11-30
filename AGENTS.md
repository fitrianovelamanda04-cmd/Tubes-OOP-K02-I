# Panduan Agen - Nangor Blast

## Lingkup dan cara bekerja

- Berlaku untuk repository ini. Ikuti arahan terbaru pengguna; kerjakan sesuai lingkup yang diminta.
- Pengguna mengerjakan tugas sambil belajar. Jika pengguna meminta penjelasan, jelaskan dahulu; jangan langsung menulis seluruh modul. Untuk implementasi, jelaskan perubahan dan cara memeriksanya dengan bahasa Indonesia yang jelas.
- Sebelum mengubah file, baca `git status --short`, file sasaran, dan dependensinya. Pertahankan perubahan pengguna/anggota lain. Jangan melakukan reset, menghapus pekerjaan, commit, push, atau mengganti branch tanpa instruksi yang sesuai.
- Pengguna memilih bekerja di folder proyek yang sama. Jangan membuat worktree atau salinan repo baru tanpa permintaan.

## Acuan proyek

- Baca `README.md`, `doc/pembagian-tugas.md`, dan `doc/kontrak-antarmodul.md` sebelum mengimplementasikan fitur lintas modul.
- Spesifikasi resmi IF2010 dan klarifikasi resmi menentukan aturan permainan. Kontrak membedakan API Tersedia, Aturan spesifikasi, dan Usulan. Jangan menganggap usulan sebagai persetujuan tim.
- Jika spesifikasi tidak tersedia, cari acuan yang sudah diberikan sebelum meminta informasi. Jangan mengarang nilai atau menyatakan sesuai spesifikasi hanya berdasarkan diagram/README.
- Diagram B dan PDF resmi mungkin masih berada di luar repo. Jangan menaruh path pribadi sebagai dependensi build atau mengklaim semua anggota dapat mengaksesnya.

## Pembagian dan struktur

- A/Khallisa: core, input, game loop, state, score/timer.
- B/Abraham: Player, Bomb, Explosion, Power-Up.
- C/Vandega: Enemy dan Boss.
- D/Fitria Novel Amanda: map, block, environment, renderer/HUD.
- Pertahankan package `bomberman.model.map` dan `bomberman.model.environment` yang ada.
- Gunakan `bomberman.model.Position`, `BombType`, dan `PowerUpType` yang tersedia. Komentar placeholder bukan izin untuk menduplikasi class/enum.
- `Position` adalah record dengan `row()`, `col()`, dan `plus(...)`; koordinat mulai 0.
- Usulan lokasi Player/Direction: `src/bomberman/model/player/`, package `bomberman.model.player`. Pastikan tidak ada class yang sudah dibuat di tempat lain sebelum menambahkan.
- Entity, Damageable, Updatable, dan GameWorld belum tersedia saat panduan disusun. Periksa kondisi terkini sebelum mengimplementasikannya. Perubahan kontrak publik harus menjelaskan modul pemakai dan dampak integrasinya.

## Aturan implementasi

- Target kompatibilitas Java 17; jangan memakai fitur Java yang lebih baru hanya karena JDK lokal lebih baru.
- Ikuti gaya kode sekitar dan hindari dependensi tambahan tanpa kebutuhan yang jelas.
- `GameMap.isWalkable()` hanya memeriksa tile. Pemeriksaan enemy/bom membutuhkan state entitas dari pengelola permainan.
- Ikuti batas tanggung jawab serta siklus hidup dalam kontrak. Jangan menambah input keyboard, sleep, atau thread permainan di kelas model.
- Jangan mengganti API modul teman untuk memudahkan satu fitur tanpa memeriksa pemakainya.
- Jangan memperluas tugas Player menjadi keseluruhan game tanpa arahan pengguna.
- Jangan mengubah struktur, judul bagian, kolom, urutan, atau daftar tugas pada template `doc/pembagian-tugas.md` saat diminta hanya mengisi. Isi data yang diketahui; jangan mengarang target, progres, reviewer baru, atau tanggal kesepakatan.

## Build dan verifikasi

Saat panduan ini dibuat, repo belum memiliki Makefile, entry point aplikasi, atau test runner. README menyebut `make build`/`make run`, tetapi perintah tersebut belum dapat dianggap tersedia. Periksa ulang file aktual pada setiap pekerjaan.

Untuk pemeriksaan kompilasi kode saat ini, jalankan dari root repo (memerlukan Python 3 dan JDK 17+). Hasil kompilasi ditempatkan di folder sementara yang otomatis dibersihkan:

```sh
python3 - <<'PY'
from pathlib import Path
import subprocess
import tempfile

sources = sorted(str(p) for p in Path('src').rglob('*.java'))
if not sources:
    raise SystemExit('Tidak ada sumber Java di src/.')
with tempfile.TemporaryDirectory(prefix='nangor-build-') as build_dir:
    subprocess.run(['javac', '--release', '17', '-d', build_dir, *sources], check=True)
print('Kompilasi Java 17 berhasil.')
PY
```

- Kompilasi berhasil bukan bukti game dapat dimainkan atau seluruh aturan benar.
- Untuk perilaku baru, tambahkan pengujian yang menilai hasil nyata: collision, batas nyawa, waktu kekebalan, dan interaksi relevan. Usulan lokasi: `test/` dengan package mengikuti sumber. Jangan menambah framework semata-mata untuk perubahan dokumentasi.
- Jalankan test runner yang benar-benar tersedia. Jika belum ada, jelaskan cara menjalankan pengujian yang ditambahkan; jangan menyatakan pengujian lulus tanpa menjalankannya.
- Untuk perubahan dokumentasi, periksa isi, tautan relatif, dan `git diff --check`; tidak perlu membuat tes yang hanya mencocokkan kalimat dokumen.
- Sebelum selesai, cek diff dan laporkan file yang berubah, verifikasi yang dilakukan, serta batasan integrasi. Jangan menyebut fitur selesai jika masih berupa kerangka atau usulan.
- Jangan memasukkan `.class`, file hasil build, `.DS_Store`, atau salinan spesifikasi pribadi ke commit tanpa kebutuhan dan instruksi yang jelas.
