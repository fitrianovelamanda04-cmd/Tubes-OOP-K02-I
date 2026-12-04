Folder ini opsional. Game memakai suara sintesis dari kode (tidak butuh file apa pun).
Kalau kamu menaruh file WAV dengan nama di bawah, file itu OTOMATIS dipakai menggantikan suara sintesisnya.

Suara boss Hades (rekam sendiri, misalnya "arghhh"):
  boss_roar.wav          raungan saat boss muncul (1-2 detik)
  boss_voice_hit.wav     geraman saat boss kena bom (sekitar 0,5 detik)
  boss_voice_hit2.wav    varian kedua saat kena bom (kalau tidak ada, dipakai boss_voice_hit.wav)
  boss_voice_attack.wav  teriakan saat boss mulai skill (sekitar 0,7 detik)
  boss_voice_die.wav     erangan saat boss kalah (1-2 detik)

Efek lain juga bisa diganti dengan nama yang sama dengan daftar di Sfx.java (huruf kecil), misalnya:
  explode.wav, hurt.wav, death.wav, win.wav, game_over.wav, boss_hit.wav, boss_punch.wav, boss_slam.wav,
  place_bomb.wav, pickup.wav, click.wav

Format: WAV (PCM 16-bit atau 8-bit), mono atau stereo, sample rate bebas (otomatis diubah ke 22,05 kHz).
Pakai rekaman milik sendiri atau yang berlisensi bebas, dan cantumkan kreditnya di README.
Musik gameplay juga bisa diganti: taruh assets/music/game.wav (loop, WAV biasa; sebaiknya mono 22 kHz agar kecil).
