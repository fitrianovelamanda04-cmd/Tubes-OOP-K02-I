package bomberman.model.enemy;

import bomberman.model.Position;
import bomberman.model.enemy.attack.BeamAttack;
import bomberman.model.enemy.attack.GroundSlam;
import bomberman.model.enemy.attack.HeavyPunch;
import bomberman.model.enemy.attack.SpinAttack;
import java.util.Random;

public final class Hades extends BossEnemy {
    public static final int INITIAL_HEALTH = 8;
    public static final int DEFEAT_SCORE = 500;

    public Hades(Position spawn) {
        this(spawn, new Random());
    }

    public Hades(Position spawn, Random random) {
        super(spawn, INITIAL_HEALTH, 0, DEFEAT_SCORE, random);
        addPattern(new HeavyPunch());
        addPattern(new SpinAttack());
        addPattern(new BeamAttack());
        addPattern(new GroundSlam());
    }
}
