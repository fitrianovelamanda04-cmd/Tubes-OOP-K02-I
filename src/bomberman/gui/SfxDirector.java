package bomberman.gui;

import bomberman.view.BossView;
import bomberman.view.HudInfo;
import bomberman.view.RenderSnapshot;
import bomberman.view.Sprite;

/**
 * Menerjemahkan perubahan snapshot (HUD, status, sprite) menjadi efek suara.
 * Dipanggil setiap snapshot baru; hanya bereaksi pada perubahan, bukan keadaan.
 */
final class SfxDirector {
    private int lives = -1;
    private int livesP2 = -1;
    private long lastSeq = -1;
    private int bossHp = -1;
    private boolean hadBoss;
    private String bossState = "";
    private int lastExplosions;
    private boolean hitFlip;

    /** Dipanggil saat game baru dimulai supaya keadaan awal tidak dianggap peristiwa. */
    void reset() {
        lives = -1;
        livesP2 = -1;
        lastSeq = -1;
        bossHp = -1;
        hadBoss = false;
        bossState = "";
        lastExplosions = 0;
    }

    void observe(RenderSnapshot snap) {
        HudInfo hud = snap.hud();
        if (hud == null) {
            return;
        }
        // status teks: bom dipasang, power-up, remote, musuh kalah
        if (lastSeq < 0) {
            lastSeq = hud.statusSeq();
        } else if (hud.statusSeq() > lastSeq) {
            lastSeq = hud.statusSeq();
            String s = ToastCenter.splitPlayerPrefix(hud.status() == null ? "" : hud.status())[1];
            if (s.startsWith("Bom ditendang")) {
                Sfx.play(Sfx.Id.KICK);
            } else if (s.startsWith("Power-Up didapat: ")) {
                Sfx.play(s.contains("HEART") ? Sfx.Id.HEART : Sfx.Id.PICKUP);
            } else if (s.startsWith("Bom ") && s.endsWith(" dipasang!")) {
                Sfx.play(Sfx.Id.PLACE_BOMB);
            } else if (s.startsWith("Musuh dikalahkan!")) {
                Sfx.play(Sfx.Id.ENEMY_KILL);
            }
        }
        // nyawa berkurang = kena damage
        if ((lives >= 0 && hud.lives() < lives)
                || (livesP2 >= 0 && hud.playerTwoLives() >= 0 && hud.playerTwoLives() < livesP2)) {
            Sfx.play(Sfx.Id.HURT);
        }
        lives = hud.lives();
        livesP2 = hud.playerTwoLives();
        // ledakan bom muncul
        int explosions = 0;
        for (Sprite sp : snap.sprites()) {
            if (sp.symbol() == '*') {
                explosions++;
            }
        }
        if ((lastExplosions == 0 && explosions > 0) || explosions > lastExplosions + 4) {
            Sfx.play(Sfx.Id.EXPLODE);
        }
        lastExplosions = explosions;
        // boss
        if (hud.hasBoss()) {
            if (!hadBoss) {
                Sfx.play(Sfx.Id.BOSS_ROAR);
            }
            if (bossHp >= 0 && hud.bossHealth() < bossHp) {
                Sfx.play(Sfx.Id.BOSS_HIT);
                Sfx.play(hitFlip ? Sfx.Id.BOSS_VOICE_HIT : Sfx.Id.BOSS_VOICE_HIT2);
                hitFlip = !hitFlip;
            }
            bossHp = hud.bossHealth();
            BossView bv = hud.bossView();
            String st = bv == null ? "" : bv.state();
            if (!st.equals(bossState)) {
                if ("WARNING".equals(st)) {
                    Sfx.play(Sfx.Id.BOSS_WARN);
                } else if ("ATTACKING".equals(st)) {
                    Sfx.play(Sfx.Id.BOSS_VOICE_ATTACK, 0.85);
                    Sfx.play(switch (bv.attack() == null ? "" : bv.attack()) {
                        case "HeavyPunch" -> Sfx.Id.BOSS_PUNCH;
                        case "SpinAttack" -> Sfx.Id.BOSS_SPIN;
                        case "BeamAttack" -> Sfx.Id.BOSS_BEAM;
                        default -> Sfx.Id.BOSS_SLAM;
                    });
                }
                bossState = st;
            }
        } else if (hadBoss && hud.timeLeftSeconds() > 0) {
            Sfx.play(Sfx.Id.BOSS_DEFEAT);
            Sfx.play(Sfx.Id.BOSS_VOICE_DIE);
            bossHp = -1;
        }
        hadBoss = hud.hasBoss();
        // musik makin tegang saat boss ada, dan sedikit saat waktu hampir habis
        GameMusic.setIntensity(hud.hasBoss() ? 1.0 : (hud.timeLeftSeconds() > 0 && hud.timeLeftSeconds() <= 30 ? 0.5 : 0));
    }
}
