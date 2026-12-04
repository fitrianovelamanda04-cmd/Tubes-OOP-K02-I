package bomberman.gui;

import bomberman.model.Position;
import bomberman.view.AnsiColor;
import bomberman.view.Sprite;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/*
 * Pengujian tanpa framework untuk bagian GUI co-op dan pemilihan map:
 * - P1 dan P2 di petak yang sama digambar berdampingan (posisi game tidak berubah);
 * - animasi P1 dan P2 dilacak terpisah (P2 tidak "mencuri" arah hadap P1);
 * - awalan status "P1: "/"P2: " dipisahkan dengan benar untuk toast dan SFX;
 * - MapLibrary membaca map bawaan sebagai valid dan menolak map rusak beserta alasannya.
 */
public class CoopAndMapGuiTest {
    private static int passed = 0;

    public static void main(String[] args) throws Exception {
        pemainBertumpukDigeserBerlawanan();
        pemainTerpisahTidakDigeser();
        animasiP1DanP2Terpisah();
        awalanStatusPemain();
        mapBawaanValid();
        mapRusakDitolakDenganAlasan();
        namaMapDibatasi();
        System.out.println("Semua " + passed + " pengujian lulus.");
    }

    private static void check(boolean condition, String name) {
        if (!condition) {
            throw new AssertionError("GAGAL: " + name);
        }
        passed++;
    }

    private static Sprite p1(int r, int c) {
        return new Sprite(new Position(r, c), 'P', AnsiColor.GREEN, Sprite.LAYER_PLAYER);
    }

    private static Sprite p2(int r, int c) {
        return new Sprite(new Position(r, c), '2', AnsiColor.BLUE, Sprite.LAYER_PLAYER);
    }

    private static void pemainBertumpukDigeserBerlawanan() {
        Sprite a = p1(1, 1);
        Sprite b = new Sprite(new Position(1, 1), '@', AnsiColor.BLUE, Sprite.LAYER_PLAYER); // P2 kebal
        List<Sprite> all = List.of(a, b);
        double na = GamePanel.coopNudge(a, all);
        double nb = GamePanel.coopNudge(b, all);
        check(na < 0 && nb > 0, "P1 bergeser ke kiri, P2 ke kanan saat satu petak");
        check(GamePanel.playerIndex('Q') == 0 && GamePanel.playerIndex('@') == 1, "simbol kebal tetap dikenali per pemain");
    }

    private static void pemainTerpisahTidakDigeser() {
        Sprite a = p1(1, 1);
        Sprite b = p2(1, 2);
        Sprite enemy = new Sprite(new Position(1, 1), 'E', AnsiColor.RED, Sprite.LAYER_ENEMY);
        check(GamePanel.coopNudge(a, List.of(a, b, enemy)) == 0, "P1 tidak digeser jika P2 di petak lain");
        check(GamePanel.coopNudge(enemy, List.of(a, enemy)) == 0, "musuh tidak pernah digeser");
    }

    private static void animasiP1DanP2Terpisah() {
        MotionSmoother m = new MotionSmoother();
        m.update(List.of(p1(1, 1), p2(1, 1)));
        Sprite p1Down = p1(2, 1);
        Sprite p2Right = p2(1, 2);
        m.update(List.of(p1Down, p2Right)); // P1 turun, P2 ke kanan
        m.step();
        PlayerAnim a1 = m.playerAnim(p1Down);
        PlayerAnim a2 = m.playerAnim(p2Right);
        check(a1.fy() == 1 && a1.fx() == 0, "P1 menghadap bawah");
        check(a2.fx() == 1 && a2.fy() == 0, "P2 menghadap kanan");
    }

    private static void awalanStatusPemain() {
        String[] two = ToastCenter.splitPlayerPrefix("P2: Bom ditendang ke arah UP!");
        check(two[0].equals("P2: ") && two[1].startsWith("Bom ditendang"), "awalan P2 dipisahkan");
        String[] none = ToastCenter.splitPlayerPrefix("Bom NORMAL dipasang!");
        check(none[0].isEmpty() && none[1].equals("Bom NORMAL dipasang!"), "status 1 pemain tidak berubah");
    }

    private static void mapBawaanValid() {
        MapLibrary.Entry e = MapLibrary.read(MapLibrary.DEFAULT_MAP);
        check(e.valid(), "map bawaan valid: " + e.error());
        check(e.lines().size() == 10 && e.lines().get(0).length() == 14, "map bawaan 14 x 10");
        check(e.builtIn() && e.name().equals("Red Mountain"), "map bawaan dikenali");
    }

    private static void mapRusakDitolakDenganAlasan() throws Exception {
        Path dir = Files.createTempDirectory("nangor-map-test");
        Path file = dir.resolve("kosong.txt");
        StringBuilder sb = new StringBuilder();
        for (int r = 0; r < 10; r++) {
            sb.append(r == 0 || r == 9 ? "##############" : (r == 1 ? "#P...........#" : "#............#")).append('\n');
        }
        Files.writeString(file, sb.toString());
        try {
            MapLibrary.Entry e = MapLibrary.read(file.toString());
            check(!e.valid(), "map tanpa musuh/boss/pintu ditolak");
            check(e.lines() != null, "map rusak tetap bisa dipreview");
            check(e.error().contains("pintu keluar"), "alasan menyebut pintu keluar");
            check(e.name().equals("kosong"), "nama map dari nama file");
            MapLibrary.Entry missing = MapLibrary.read(dir.resolve("tidak-ada.txt").toString());
            check(!missing.valid() && missing.lines() == null, "file hilang tidak membuat crash");
        } finally {
            Files.deleteIfExists(file);
            Files.deleteIfExists(dir);
        }
    }

    private static void namaMapDibatasi() {
        check(MapLibrary.validName("arena_lava-2"), "nama huruf/angka/-/_ diterima");
        check(!MapLibrary.validName("../rahasia") && !MapLibrary.validName("") && !MapLibrary.validName("a b"),
                "nama berbahaya atau kosong ditolak");
        check(MapLibrary.pathFor("arena").toString().replace('\\', '/').equals("config/custom/arena.txt"),
                "map disimpan di config/custom");
    }
}
