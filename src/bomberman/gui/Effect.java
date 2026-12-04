package bomberman.gui;

import bomberman.model.Position;

/** Efek visual sesaat di map (animasi mati dan muncul kembali). Hanya dipakai GUI. */
record Effect(Kind kind, Position position, long startMillis) {
    enum Kind { DEATH, SPAWN }

    static final long DEATH_MILLIS = 900;
    static final long SPAWN_MILLIS = 750;

    long duration() {
        return kind == Kind.DEATH ? DEATH_MILLIS : SPAWN_MILLIS;
    }

    /** Kemajuan animasi 0..1; di atas 1 berarti sudah selesai. */
    double progress(long now) {
        return (now - startMillis) / (double) duration();
    }
}
