package bomberman.model.enemy;

import bomberman.model.Position;
import bomberman.model.enemy.attack.BeamAttack;
import bomberman.model.enemy.attack.GroundSlam;
import bomberman.model.enemy.attack.HeavyPunch;
import bomberman.model.enemy.attack.SpinAttack;
import java.util.Random;

/** F05.3.4: Hades Red Mountain (8 HP, fase 2 ketika HP <= 4). */
public final class Hades extends BossEnemy {
    public static final int INITIAL_HEALTH = 8;
    public static final int DEFEAT_SCORE = 500;

    public Hades(Position spawn) {
        this(spawn, new Random());
    }

    /** Injeksi Random untuk membuat unit test deterministik. */
    public Hades(Position spawn, Random random) {
        super(spawn, INITIAL_HEALTH, 0, DEFEAT_SCORE, random);
        addPattern(new HeavyPunch());
        addPattern(new SpinAttack());
        addPattern(new BeamAttack());
        addPattern(new GroundSlam());
        // ASUMSI INTEGRASI C: Hades tidak berjalan karena F05.3.4 hanya
        // menjabarkan pola serangannya, bukan kecepatan/pergerakan boss.
        // Jika kelompok menentukan boss harus bergerak, tambahkan strateginya.
    }
}
