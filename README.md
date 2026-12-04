# Nangor Blast

Game Bomberman berbasis terminal (CLI) dan GUI Swing dengan Java. Dibuat untuk Tugas Besar IF2010 Pemrograman Berorientasi Objek 2026/2027 (Kelompok K02-I).

Pemain mengendalikan Deeper untuk menjelajahi Red Mountain: menghancurkan block, mengalahkan 5 Normal Enemy (Golem dan Scorpion) dan boss Hades, lalu mencapai pintu keluar (`X`) sebelum waktu (180 detik) atau nyawa habis.

Map kelompok kami: **Tipe C, Red Mountain** (kawasan vulkanik dengan Lava Tile yang erupsi berkala, boss Hades).

> Status: Milestone 2. Game dapat dimainkan di terminal dan GUI, lengkap dengan bonus Bomb Kick, Map Maker, dan Local Co-op.

## Kebutuhan

- JDK 17 atau lebih baru
- `make`
- Versi GUI butuh layar desktop. Speaker bersifat opsional, tanpa audio game tetap berjalan.

## Kompilasi dan menjalankan

Jalankan semua perintah dari folder root repository (game membaca `config/red-mountain.txt` dengan path relatif).

```bash
make build     # kompilasi seluruh kode di src/ ke folder out/
make run       # menjalankan game versi terminal
make run-gui   # menjalankan game versi GUI (Swing)
make test      # menjalankan semua test di test/
make clean     # menghapus folder out/
```

## Menu terminal

1. **Start Game**: pilih Single Player atau Local Multiplayer
2. **How To Play**
3. **Exit**
4. **Map Maker**: membuat dan mengedit map
5. **Play Custom Map**: memainkan map buatan sendiri

## Kontrol

| Tombol | Fungsi |
|---|---|
| W A S D | Bergerak (P1). Berjalan ke arah bom untuk menendangnya (Bomb Kick) |
| Space atau B | Pasang bom (P1) |
| 1 2 3 | Pilih Normal, Pumped, atau Remote Bomb (P1) |
| R | Ledakkan Remote Bomb (P1) |
| Panah | Bergerak (P2 di mode Local Multiplayer) |
| Enter | Pasang bom (P2) |
| 7 8 9 | Pilih Normal, Pumped, atau Remote Bomb (P2) |
| O | Ledakkan Remote Bomb (P2) |
| P | Pause dan lanjutkan |

Mode Local Multiplayer: pemain boleh saling bertumpuk, semua bom melukai kedua pemain, dan untuk menang cukup satu pemain yang masih hidup mencapai pintu keluar setelah boss dikalahkan.

## Map Maker (B03)

Map Maker dijalankan dari menu utama terminal (pilihan 4). Ukuran map 10 baris x 14 kolom.

Simbol: `#` tembok, `D` blok hancur, `R` blok kuat (hanya hancur oleh Pumped Bomb), `.` lantai, `H` lava, `P` player, `E` musuh patrol, `C` musuh chase (jumlah `E` + `C` harus 5), `B` boss, `X` pintu keluar.

Perintah:

| Perintah | Fungsi |
|---|---|
| `set <baris> <kolom> <simbol>` | Mengubah satu tile |
| `fill <baris1> <kolom1> <baris2> <kolom2> <simbol>` | Mengisi area persegi |
| `check` | Memeriksa apakah map valid |
| `save <nama>` / `load <nama>` / `list` | Menyimpan, memuat, dan melihat daftar map buatan |
| `new` / `help` / `exit` | Map baru, bantuan, keluar |

Map hanya dapat disimpan jika valid. Power-up tersembunyi di blok `D` dibagikan otomatis saat game dimulai.

## Versi GUI (bonus)

Menu GUI: Single Player, Co-op (2 Player), Pilih Map, How to Play, Exit. Pilih Map juga membuka Map Maker versi GUI.

Audio GUI: musik menu (file WAV), musik gameplay prosedural yang makin tegang saat boss muncul, serta efek suara yang disintesis lewat kode. Tombol `M` mematikan atau menyalakan semua suara. Bila perangkat audio atau file musik tidak ada, game tetap berjalan tanpa suara. File WAV buatan sendiri di `assets/sfx/` dan `assets/music/game.wav` otomatis menggantikan suara sintesis (lihat `assets/sfx/README.txt`).

## Kredit

- Font tampilan GUI: Lilita One (SIL Open Font License), lisensi di `assets/fonts/OFL.txt`.
- Musik menu: "Wanderer at Night" oleh Zambolino, dari [Free To Use](https://freetouse.com/music). Aslinya MP3 3:48; di repo disimpan versi WAV mono 22 kHz sepanjang 112 detik (`assets/music/menu.wav`) agar ukuran repo kecil.

## Struktur repository

| Folder / file | Isi |
|---|---|
| `src/bomberman/` | Alur game (`GameSystem`, game loop, menu, input) |
| `src/bomberman/model/` | Model: `map`, `environment`, `player`, `bomb`, `powerup`, `enemy` |
| `src/bomberman/view/` | Renderer terminal dan HUD |
| `src/bomberman/gui/` | Tampilan GUI Swing dan audio |
| `test/` | Test untuk bomb, player, dan power-up |
| `config/` | File map yang dimuat program (`red-mountain.txt`, satu karakter per tile sesuai legenda spesifikasi F07.2) |
| `assets/` | Font, musik, dan efek suara GUI |
| `doc/` | Dokumen kelompok (`pembagian-tugas.md`, `kontrak-antarmodul.md`) |
| `Makefile` | Otomasi build, run, test, clean |
| `README.md` | Dokumen ini |

## Pembagian tugas

| Peran | Anggota | NIM | Tanggung jawab |
|---|---|---|---|
| A | Khallisa Nadya Alqahtani | 18225046 | Core and Game Flow: setup repo, game loop dan thread, input keyboard, menu, game state, score dan timer, logging |
| B | Abraham Handoko | 18225068 | Player, Bomb, Explosion, Power-Up |
| C | Vandega Arozan Musholine | 18223010 | Enemy dan Boss (Hades) |
| D | Fitria Novel Amanda | 18225088 | Map, Block, Environment: block 3 jenis, loader dan validator map, mekanisme lingkungan (Lava Tile), renderer CLI dan HUD, README |

Rincian per task ada di `doc/K2_I_PembagianTugas.pdf`.

## Status fitur

| Fitur | Spek | Status |
|---|---|---|
| Inisialisasi dan validasi map | F00 | Selesai |
| Player | F01 | Selesai |
| Bomb | F02 | Selesai |
| Explosion | F03 | Selesai |
| Block | F04 | Selesai (3 jenis block) |
| Enemy dan Boss | F05 | Selesai (Golem, Scorpion, Hades) |
| Power-Up | F06 | Selesai |
| Map dan mekanisme lingkungan | F07 | Selesai (Red Mountain dan Lava Tile) |
| Score | F08 | Selesai |
| Game Flow (menu, pause, game over) | F09 | Selesai |

### Bonus

| Bonus | Status |
|---|---|
| B02 Bomb Kick | Selesai |
| B03 Map Maker | Selesai |
| B04 Local Co-op (2 pemain) | Selesai |
| Versi GUI (Swing) | Selesai |