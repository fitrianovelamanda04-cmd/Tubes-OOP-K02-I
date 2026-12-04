package bomberman.gui;

import bomberman.model.Position;
import bomberman.view.Sprite;
import java.util.List;

/*
 * Pengujian MotionSmoother tanpa framework.
 * Meniru kondisi nyata: thread game mengirim snapshot baru saat layar masih
 * menggambar snapshot lama. Sprite lama harus tetap dikenali supaya player tidak
 * berkedip ke petak asli dan tidak tiba-tiba menghadap bawah.
 */
public class MotionSmootherTest {
    private static int passed = 0;

    public static void main(String[] args) {
        spriteSnapshotLamaTetapDikenali();
        spriteTertinggalDuaSnapshotTetapDikenali();
        arahHadapMengikutiLangkah();
        teleportTidakDianimasikan();
        System.out.println("Semua " + passed + " pengujian lulus.");
    }

    private static void check(boolean condition, String name) {
        if (!condition) {
            throw new AssertionError("GAGAL: " + name);
        }
        passed++;
    }

    private static Sprite player(int row, int col) {
        return Sprite.player(new Position(row, col));
    }

    private static void spriteSnapshotLamaTetapDikenali() {
        MotionSmoother m = new MotionSmoother();
        m.update(List.of(player(1, 1)));
        Sprite lama = player(1, 2);
        m.update(List.of(lama));           // player melangkah ke kanan
        m.update(List.of(player(1, 2)));   // snapshot baru, posisi sama (mis. dari loop musuh)

        PlayerAnim anim = m.playerAnim(lama);
        check(anim.fx() == 1 && anim.fy() == 0, "sprite snapshot sebelumnya tetap menghadap kanan");
        double[] v = m.visual(lama);
        check(v[1] < 2.0, "sprite snapshot sebelumnya tetap dihaluskan, tidak lompat ke petak");
    }

    private static void spriteTertinggalDuaSnapshotTetapDikenali() {
        MotionSmoother m = new MotionSmoother();
        m.update(List.of(player(3, 3)));
        Sprite lama = player(3, 2);
        m.update(List.of(lama));           // melangkah ke kiri
        m.update(List.of(player(3, 2)));
        m.update(List.of(player(3, 2)));   // EDT tertinggal dua snapshot

        PlayerAnim anim = m.playerAnim(lama);
        check(anim.fx() == -1 && anim.fy() == 0, "sprite tertinggal dua snapshot tetap menghadap kiri");
    }

    private static void arahHadapMengikutiLangkah() {
        MotionSmoother m = new MotionSmoother();
        m.update(List.of(player(5, 5)));
        Sprite atas = player(4, 5);
        m.update(List.of(atas));
        m.step(); // satu frame gambar
        PlayerAnim anim = m.playerAnim(atas);
        check(anim.fx() == 0 && anim.fy() == -1, "melangkah ke atas menghadap atas");
        check(anim.walking(), "langsung terhitung berjalan setelah melangkah");
    }

    private static void teleportTidakDianimasikan() {
        MotionSmoother m = new MotionSmoother();
        m.update(List.of(player(1, 1)));
        Sprite jauh = player(8, 8);        // respawn atau game baru
        m.update(List.of(jauh));
        double[] v = m.visual(jauh);
        check(v[0] == 8.0 && v[1] == 8.0, "lompatan jauh langsung di petak tujuan");
    }
}
