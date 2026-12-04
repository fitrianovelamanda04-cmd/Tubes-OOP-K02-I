package bomberman.view;

/**
 * Keadaan boss yang dibutuhkan tampilan (hanya untuk dibaca): tahap serangan, jenis serangan,
 * fase, arah serangan, dan sisa waktu tahap. Tidak berisi logika; diisi GameSystem dari BossEnemy.
 *
 * @param state       READY, WARNING, ATTACKING, atau COOLDOWN
 * @param attack      nama pola serangan: HeavyPunch, SpinAttack, BeamAttack, GroundSlam (kosong jika belum ada)
 * @param phase       fase boss (1 atau 2)
 * @param dRow        arah hadap/serangan: perubahan baris (-1, 0, 1)
 * @param dCol        arah hadap/serangan: perubahan kolom (-1, 0, 1)
 * @param secondsLeft sisa waktu tahap saat ini
 * @param secondsTotal lama tahap saat ini
 */
public record BossView(String state, String attack, int phase, int dRow, int dCol,
                       double secondsLeft, double secondsTotal) {

    /** Kemajuan tahap saat ini, 0.0 (baru mulai) sampai 1.0 (selesai). */
    public double progress() {
        if (secondsTotal <= 0) {
            return 0.0;
        }
        return Math.max(0.0, Math.min(1.0, 1.0 - secondsLeft / secondsTotal));
    }
}
