package bomberman.gui;

import bomberman.view.BossView;
import bomberman.view.HudInfo;

/** Keadaan boss untuk menggambar pose dan efeknya (turunan dari HudInfo di snapshot). */
record BossPose(String state, String attack, int dRow, int dCol, double progress,
                boolean vulnerable, double vulnerableLeft, int phase) {

    static final BossPose IDLE = new BossPose("READY", "", 1, 0, 0.0, false, 0.0, 1);

    static BossPose from(HudInfo hud) {
        BossView v = hud.bossView();
        if (v == null) {
            return IDLE;
        }
        return new BossPose(v.state(), v.attack(), v.dRow(), v.dCol(), v.progress(),
                hud.bossVulnerable(), hud.bossVulnerableLeft(), v.phase());
    }

    boolean is(String st) {
        return state.equals(st);
    }
}
