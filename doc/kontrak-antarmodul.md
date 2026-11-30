# Kontrak Antarmodul - Nangor Blast

Status: draf untuk koordinasi kelompok K02-I, disusun 30 November 2026.
Inventaris kode diperiksa pada commit `07f120e`. Dokumen ini tidak menyatakan bahwa seluruh rancangan sudah diterapkan atau disetujui tim.

## 1. Tujuan dan acuan

Kontrak ini menjelaskan batas tanggung jawab, data bersama, serta cara modul berinteraksi. Pembagian anggota tetap mengacu pada [pembagian-tugas.md](pembagian-tugas.md); struktur template tersebut tidak diubah.

Urutan acuan untuk perilaku game: spesifikasi resmi IF2010 dan klarifikasi resmi terbaru, lalu keputusan tim yang sudah dicatat. Kode yang ada menunjukkan kondisi implementasi, bukan bukti bahwa semua aturan spesifikasi sudah terpenuhi. Jika keduanya berbeda, laporkan selisihnya sebelum memperluas perubahan.

Sumber penyusunan:

- `IF2010 Spesifikasi Tugas Besar.pdf`, khususnya F01-F04, F06, dan F07. Salinan yang dibaca berada di luar repo; tautan bersama dan versi resmi masih perlu dicatat tim.
- Kode pada `src/bomberman/model/`.
- `class-diagram-b.md` dan `class-diagram-b-3.drawio` di folder Bagian B di luar repo. Dokumen diagram masih menandai kontrak lintas modul sebagai usulan; jangan menganggapnya API yang sudah tersedia.
- README menyatakan map kelompok adalah tipe C, Red Mountain. Acuan lingkungan: F07.3.3; boss Hades: F05.3.4. Cocokkan kembali jika spesifikasi resmi direvisi.

Label dalam dokumen:

- **Tersedia**: nama dan perilaku sudah ditemukan dalam kode.
- **Aturan spesifikasi**: perilaku yang harus dipenuhi.
- **Usulan**: keputusan implementasi yang perlu disepakati pemilik modul terkait sebelum digunakan sebagai API bersama.

## 2. Pemilik modul dan data

| Modul | Penanggung jawab | Data dan tanggung jawab |
|---|---|---|
| A - Core & Game Flow | Khallisa Nadya Alqahtani | Input, game loop, state, timer, score, inisialisasi, dan restart. Usulan: memiliki GameWorld dan daftar entitas aktif. |
| B - Player, Bomb, Explosion, Power-Up | Abraham Handoko | State pemain, jenis dan siklus bom, perhitungan ledakan, efek serta peluang drop power-up. |
| C - Enemy & Boss | Vandega Arozan Musholine | State enemy, pergerakan/serangan, kesehatan dan kerentanan boss. |
| D - Map, Block, Environment | Fitria Novel Amanda | Grid, tile, loader, validator, lava, renderer dan HUD. |

Usulan: GameWorld mengatur interaksi, sedangkan masing-masing objek mengubah state miliknya melalui method. Renderer hanya membaca data. Hanya game loop yang menerapkan perubahan state; input dari thread lain masuk antrean perintah. Tidak ada thread atau sleep tersendiri pada Player, Bomb, atau Explosion.

## 3. Tipe dan lokasi bersama

| Tipe/package | Kondisi dan aturan |
|---|---|
| `bomberman.model.Position` | Tersedia: record `Position(int row, int col)`, accessor `row()`, `col()`, dan `plus(int dRow, int dCol)`. Indeks mulai 0; atas mengurangi row, kanan menambah col. Jangan membuat Position kedua. |
| `bomberman.model.BombType` | Tersedia: `NORMAL`, `PUMPED`, `REMOTE`; masih berkomentar placeholder, tetapi sudah dipakai Block. Pemilik konsep B; perubahan harus mempertimbangkan D. |
| `bomberman.model.PowerUpType` | Tersedia: `BOMB_UP`, `FIRE_UP`, `SPEED_UP`, `REMOTE_DETONATOR`, `HEART`; dipakai DestructibleBlock. |
| `bomberman.model.map` dan `.environment` | Tersedia. Pertahankan package dan API publik yang sudah digunakan. |
| `bomberman.model.player` | Usulan lokasi Player dan Direction. Direction: UP, DOWN, LEFT, RIGHT. Belum ada implementasinya saat dokumen disusun. |
| Entity, Updatable, Damageable, GameWorld | Baru tercantum pada diagram; belum ada dalam kode. A/B/C perlu menyepakati pemilik, package, dan signature sebelum dibuat bersama. |

Usulan satuan: posisi dalam tile; `deltaTime` dan durasi dalam detik; speed dalam tile/detik. Delta harus finite dan tidak negatif. Nilai kecepatan awal belum disepakati. Jangan mengasumsikan getter `getRow()` atau `getCol()` pada Position.

## 4. API yang sudah tersedia

| Pemilik | API | Pemakai dan ketentuan |
|---|---|---|
| D | `GameMap.inBounds(Position): boolean` | Periksa batas sebelum mengakses tile. |
| D | `GameMap.isWalkable(Position): boolean` | Memeriksa batas dan sifat tile; tidak memeriksa enemy, boss, atau bom. |
| D | `GameMap.getTile(Position): Tile` | Posisi di luar grid melempar exception. Pastikan setiap sel sudah terisi sebelum permainan dimulai. |
| D | `GameMap.blocksExplosion(Position): boolean` | Di luar map dianggap menghalangi. Untuk efek pada block, tetap periksa objek tile. |
| D | `Block.onExplosion(BombType): boolean` | Mengubah block menjadi tidak aktif bila bisa dihancurkan; true hanya pada penghancuran pertama. Tidak otomatis mengganti tile atau membuat power-up. |
| D | `GameMap.removeBlock(Position): void` | Mengganti block dengan FloorTile. Panggil setelah penghancuran berhasil, bukan untuk melewati aturan jenis bom. |
| D | `DestructibleBlock.hiddenPowerUp(): Optional<PowerUpType>` | Baca sebelum mengganti block; drop tidak boleh dibuat dua kali. |
| D | `MapLoader.load(Path): GameMap` | Memeriksa format; dapat melempar MapException. A tetap memanggil MapValidator sebelum memulai sesi. |
| D | `MapValidator.validate(GameMap): void` | Saat ini memeriksa ukuran, jumlah spawn, dan jalur. Belum menjamin penempatan Remote Detonator. |
| D | `RedMountainTiles.registerOn(TileFactory)` | Daftarkan simbol lava sebelum memuat map Red Mountain. |
| D | `EnvironmentManager.updateAll(double)` / `resetAll()` | Dipanggil oleh A; jangan memperbarui tile lingkungan dua kali dalam tick yang sama. |
| D | `LavaTile.isHazardous()` / `eruptionCount()` | Mendeteksi fase berbahaya dan nomor aktivasi; keduanya tidak otomatis mengurangi nyawa Player. |

## 5. Kontrak Player yang diusulkan

Semua method di tabel ini belum diimplementasikan. Rancangan mengikuti diagram B dengan satu tambahan hasil boolean pada takeDamage agar pemanggil mengetahui apakah damage diterima; perubahan signature ini perlu disepakati A/B/C.

| Penyedia | Method usulan | Pemanggil | Hasil dan batas tanggung jawab |
|---|---|---|---|
| A | `GameWorld.tryMovePlayer(Direction): boolean` | Penanganan input A | Memeriksa waktu gerak, tile tujuan, enemy/boss dan bom aktif; true hanya jika posisi berpindah. |
| B | `Player.moveTo(Position): void` | GameWorld | Menerapkan posisi yang telah lolos validasi. Bukan pintu masuk langsung untuk input keyboard. |
| B | `Player.update(double): void` | Game loop A | Memperbarui timer lokal pemain, termasuk invulnerability; tidak membaca keyboard atau menambah loop sendiri. |
| B | `Player.takeDamage(int): boolean` | Pemroses interaksi A/B/C | Menolak damage bila mati atau kebal; true bila nyawa berkurang. Untuk Player, pemanggil mengirim 1, termasuk ketika terkena Pumped Bomb. Tidak langsung mengubah game state. |
| B | `Player.isVulnerable(): boolean` | Pemroses damage | Mengecek kondisi hidup dan kekebalan. Pemroses tetap wajib mencegah hit berulang dari aktivasi yang sama. |
| A | `GameWorld.findRespawnPosition(): Optional<Position>` | Penanganan kehilangan nyawa | Mencari spawn yang dapat dipakai atau tile kosong terdekat. Empty tidak boleh diam-diam diubah menjadi posisi yang terhalang. |
| B | `Player.respawn(Position): void` | GameWorld | Memakai posisi valid dari A dan memberi kekebalan 1,5 detik; efek power-up tetap ada. |
| B | `Player.getPosition()` / `getLives()` | A, C, renderer D | Membaca posisi dan nyawa; renderer tidak mengubah state. Getter HUD lain mengikuti kebutuhan yang disepakati. |

Aturan F01: awal 3 nyawa (maksimum 5), kapasitas bom 1 (maksimum 3), dan blastRange 1 (maksimum 5). Player hanya bergerak empat arah; tidak melewati block, enemy, bom aktif, gate tertutup, atau batas map. Player boleh meninggalkan tile bom yang baru dipasang, tetapi tidak boleh masuk kembali selama bom aktif.

Usulan alur gerak: input arah -> A memeriksa interval gerak -> hitung satu tile tujuan -> periksa map dan entitas -> B menerapkan posisi -> proses pengambilan power-up serta bahaya pada posisi baru. Input gagal tidak memindahkan pemain.

Usulan alur damage: identifikasi sumber/aktivasi -> periksa apakah target sudah terkena -> B menerapkan satu kehilangan nyawa -> catat hit bila diterima -> jika nyawa 0, A mengubah state menjadi LOSE; jika masih hidup, A mencari tempat respawn dan B melakukan respawn. Satu erupsi dibedakan dengan identitas tile dan eruptionCount, bukan hanya nomor erupsi global. Kebijakan aktivasi kontak enemy perlu disepakati C/A/B.

Usulan pencarian respawn: BFS empat arah pada tile yang dapat dilalui, dengan urutan atas, bawah, kiri, kanan untuk hasil yang konsisten. Penanganan ketika tidak ada lokasi tersedia dan aturan tile berbahaya belum final; jangan menambah kehilangan nyawa atau memindahkan pemain secara acak tanpa keputusan tim.

## 6. Bom, ledakan, block, dan power-up

| Interaksi | Aturan dan pembagian tanggung jawab |
|---|---|
| Pemilihan/pemasangan bom | B memeriksa jenis yang terbuka dan kapasitas. A memeriksa tile dan bom yang sudah berada di sana. Usulan: penempatan dan pencatatan activeBombs menjadi satu operasi agar kegagalan tidak menghabiskan kapasitas. |
| Waktu bom | Normal 3 detik; Pumped 4,5 detik; Remote menunggu detonasi atau chain reaction. Normal dipilih saat awal; Pumped tersedia sejak awal; Remote memerlukan Remote Detonator. |
| Ledakan | B menghitung area tengah dan empat arah, durasi 0,5 detik. Setiap bom menghasilkan paling banyak satu Explosion. Usulan: jangkauan disalin dari Player saat bom dipasang agar tidak berubah akibat power-up berikutnya. |
| Penghalang ledakan | B menentukan batas sebelum mengubah block. Indestructible dan Destructible tidak termasuk area api; Destructible tetap menerima efek penghancuran. Semua Reinforced menghentikan rambatan dan hanya Pumped dapat menghancurkannya. Jangan meneruskan ledakan karena block baru saja dihapus. |
| Penghancuran dan drop | B memanggil onExplosion; hanya hasil true memicu penghapusan, drop, dan pemberitahuan score ke A. Ambil hiddenPowerUp sebelum removeBlock. Usulan: item tersembunyi mengalahkan undian acak sehingga satu block menghasilkan paling banyak satu item. |
| Damage target | B mengidentifikasi target dan satu hit per aktivasi. Player kehilangan 1 nyawa; Pumped memberi 2 damage ke boss yang rentan, Normal/Remote 1. C memiliki aturan kerentanan/kesehatan boss. Power-up tidak dihancurkan ledakan. |
| Chain reaction | Usulan: antrean iteratif dengan penanda bom yang telah diproses dan batas kerja per tick. Bom yang sama tidak diproses dua kali; sisa antrean diteruskan, tidak dibuang. Angka batas dan urutan efek simultan perlu disepakati. |
| Kapasitas kembali | Usulan diagram B: setelah Explosion berakhir, GameWorld memanggil Player.onBombFinished() tepat sekali. Jangan mengembalikan kapasitas saat bom baru mulai meledak, atau dari dua pemanggil berbeda. |
| Power-up | B mengelola efek dan drop acak 30% per DestructibleBlock tanpa item terjamin; jika berhasil, pilih satu dari lima jenis. A memicu pickup saat Player memasuki tile; efek diterapkan sekali, lalu item dihapus. |
| Item terjamin | Aturan spesifikasi: minimal satu Remote Detonator dapat diperoleh. Usulan: D menyiapkan lokasi/item tersembunyi; A menginisialisasi; B mewujudkan item/efek. Undian 30% saja tidak cukup menjamin aturan ini. |

Speed Up menambah 50% kecepatan awal per pickup hingga tambahan maksimum 100%. Bomb Up, Fire Up, dan Heart mematuhi batas pada F01. Efek bertahan setelah respawn dan direset pada sesi baru.

## 7. Urutan pembaruan dan restart (usulan A/B/C/D)

Satu game loop menjadi pemilik waktu simulasi. Urutan setiap langkah kecil: proses perintah -> perbarui timer dan lingkungan -> gerakkan entitas -> proses trigger bom dan ledakan -> terapkan interaksi/damage/pickup -> bersihkan objek selesai -> perbarui score dan kondisi akhir -> render.

Delta besar tidak boleh melewati seluruh masa ledakan tanpa pemeriksaan hit. Gunakan langkah simulasi terbatas atau pemrosesan batas waktu peristiwa. Timer objek diperbarui satu kali oleh pemilik yang jelas, bukan sekaligus oleh GameWorld dan renderer.

Saat pause, usulan: hentikan waktu simulasi (timer, fuse, ledakan, kekebalan, dan lingkungan); setelah resume, hitung delta baru tanpa memasukkan waktu pause. Cocokkan perilaku dengan F09 sebelum implementasi core.

Restart membuat sesi baru: muat/validasi map, reset lingkungan, buat state awal Player/Enemy, kosongkan bom/ledakan/power-up lama, antrean, dan catatan hit. Callback dari sesi lama tidak boleh mengubah kapasitas pemain sesi baru.

## 8. Keputusan yang perlu dikonfirmasi

| Keputusan | Pihak terkait | Posisi saat ini |
|---|---|---|
| Package dan API Entity, Damageable, GameWorld; akses method Player | A/B/C | Usulan, belum tersedia. |
| Kecepatan awal, interval gerak, dan arah awal | A/B | Belum ditetapkan dalam kontrak. |
| Respawn tanpa tempat kosong dan pemilihan tile berbahaya | A/B/D | Perlu keputusan eksplisit. |
| Identitas aktivasi kontak enemy dan serangan boss | A/B/C | Mencegah damage berulang dari satu aktivasi. |
| Urutan event simultan dan batas chain reaction | A/B/C/D | Perlu satu kebijakan bersama dan pengujian. |
| Durasi lava ERUPTING | D/asisten | Kode memakai 1 detik sebagai asumsi; komentar meminta konfirmasi. |
| Lokasi Remote Detonator terjamin | A/B/D | Belum dijamin loader/validator yang ada. |
| Spesifikasi dan diagram yang dapat diakses seluruh tim | Semua | Catat versi/tautan bersama; jangan mengandalkan folder pribadi. |

Pemilik modul terkait mencatat keputusan, tanggal, dan API final di bagian yang relevan setelah disepakati. Jangan mengubah label Usulan menjadi Disepakati hanya karena kode berhasil dikompilasi.

## 9. Pemeriksaan integrasi minimum

- Player berhenti di block/batas/enemy/bom; dapat keluar dari tile bomnya sendiri.
- Player kehilangan satu nyawa per aktivasi, kebal 1,5 detik setelah respawn, dan tidak respawn jika nyawa habis.
- Spawn terhalang memilih posisi kosong secara konsisten; kasus tanpa tempat kosong ditangani sesuai keputusan tim.
- Satu bom menghasilkan satu ledakan; chain reaction termasuk Remote selesai tanpa loop tak berujung.
- Ledakan berhenti pada block sesuai F03; penghancuran tidak membuat api melewati batas awal.
- Kapasitas kembali sekali setelah ledakan selesai; tidak ada pengembalian dari sesi lama setelah restart.
- Drop/pickup tidak menggandakan item; efek power-up dibatasi dan tetap ada setelah respawn.
- Pause/resume dan delta besar tidak menghilangkan atau menggandakan efek damage.

Ini adalah skenario penerimaan untuk pengujian berikutnya, bukan laporan bahwa fitur sudah berjalan.
