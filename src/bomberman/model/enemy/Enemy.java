package bomberman.model.enemy;

import bomberman.model.Position;
import bomberman.model.map.GameMap;

import java.util.Objects;

public abstract class Enemy {
    protected volatile Position position;
    protected volatile int health;
    protected final double speed;
    protected final int scoreValue;
    protected volatile boolean active;

    protected Enemy(Position spawn, int health, double speed, int scoreValue) {
        this.position = Objects.requireNonNull(spawn, "spawn tidak boleh null");
        if (health <= 0 || !Double.isFinite(speed) || speed < 0 || scoreValue < 0) {
            throw new IllegalArgumentException("Atribut enemy tidak valid");
        }
        this.health = health;
        this.speed = speed;
        this.scoreValue = scoreValue;
        this.active = true;
    }

    public final Position getPosition() { return position; }
    public final int getHealth() { return health; }
    public final double getSpeed() { return speed; }
    public final int getScoreValue() { return scoreValue; }
    public final boolean isActive() { return active; }

    public boolean isVulnerable() { return active; }

    public synchronized void takeDamage(int amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Damage harus positif");
        }
        if (!active) {
            return;
        }
        health = Math.max(0, health - amount);
        if (health == 0) {
            active = false;
            onDefeated();
        }
    }

    protected void onDefeated() {
    }

    public boolean isTouching(Position playerPos) {
        return active && position.equals(playerPos);
    }

    public abstract void update(double dt, GameMap map, Position playerPos);

    protected static void validateDeltaTime(double dt) {
        if (!Double.isFinite(dt) || dt < 0) {
            throw new IllegalArgumentException("dt harus finite dan tidak negatif");
        }
    }
}
