package bomberman.gui;

import bomberman.view.Sprite;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * Menghaluskan gerak di layar. Logika game memindahkan player/musuh/boss per petak
 * (maksimal ~10 kali per detik), sehingga gambar yang mengikuti posisi petak apa adanya terlihat
 * melompat. Kelas ini hanya menggeser posisi GAMBAR secara bertahap menuju petak tujuan; posisi,
 * tabrakan, dan hitbox di game tidak berubah.
 */
final class MotionSmoother {
    /** Konstanta waktu pendekatan (detik): makin kecil makin cepat menyusul. */
    private static final double TAU_SECONDS = 0.07;
    /** Lompatan lebih jauh dari ini dianggap teleport (respawn, game baru): tidak dianimasikan. */
    private static final int MAX_STEP = 2;

    private static final class Track {
        final char cls;
        double row;
        double col;
        int targetRow;
        int targetCol;
        boolean matched;
        // animasi player
        int faceRow = 1;
        int faceCol = 0;
        long lastMove = Long.MIN_VALUE / 2;
        boolean walking;
        long startMillis = Long.MIN_VALUE / 2;
        long stopMillis = Long.MIN_VALUE / 2;
        long placeMillis = Long.MIN_VALUE / 2;
        double phase;

        Track(char cls, int row, int col) {
            this.cls = cls;
            this.row = row;
            this.col = col;
            this.targetRow = row;
            this.targetCol = col;
        }
    }

    private final List<Track> tracks = new ArrayList<>();
    private final Map<Sprite, Track> bySprite = new IdentityHashMap<>();
    // Peta snapshot sebelumnya. Thread game bisa mengirim snapshot baru saat EDT masih
    // menggambar snapshot lama; tanpa peta ini sprite lama tidak dikenali sehingga gambar
    // melompat ke petak aslinya dan player kembali menghadap bawah (glitch arah).
    private Map<Sprite, Track> previousBySprite = new IdentityHashMap<>();
    private long lastStep = System.nanoTime();
    private java.util.Set<Long> bombCells = new java.util.HashSet<>();
    private static final long WALK_HOLD_MS = 300;
    private static final long PLACE_MS = 320;

    private static char classOf(Sprite s) {
        return switch (s.symbol()) {
            case 'P', 'Q' -> 'P';
            case '2', '@' -> '2';
            case 'E' -> 'E';
            case 'C' -> 'C';
            case 'B' -> 'B';
            case 'o', 'u', 'm' -> 'o'; // bom: supaya bom yang ditendang meluncur halus
            default -> 0;
        };
    }

    private static boolean isPlayer(char cls) {
        return cls == 'P' || cls == '2';
    }

    /** Dipanggil setiap ada snapshot baru dari game. */
    synchronized void update(List<Sprite> sprites) {
        for (Track t : tracks) {
            t.matched = false;
        }
        previousBySprite = new IdentityHashMap<>(bySprite);
        bySprite.clear();
        long nowMs = System.currentTimeMillis();
        java.util.Set<Long> bombsNow = new java.util.HashSet<>();
        for (Sprite s : sprites) {
            if (s.symbol() == 'o' || s.symbol() == 'u' || s.symbol() == 'm') {
                bombsNow.add(((long) s.position().row() << 32) ^ s.position().col());
            }
        }
        List<Track> next = new ArrayList<>();
        for (Sprite s : sprites) {
            char cls = classOf(s);
            if (cls == 0) {
                continue;
            }
            int r = s.position().row();
            int c = s.position().col();
            Track best = null;
            int bestDist = Integer.MAX_VALUE;
            for (Track t : tracks) {
                if (t.matched || t.cls != cls) {
                    continue;
                }
                int d = Math.abs(t.targetRow - r) + Math.abs(t.targetCol - c);
                if (d < bestDist) {
                    bestDist = d;
                    best = t;
                }
            }
            // bom hanya meluncur satu petak per langkah; lompatan lebih jauh berarti bom lain
            if (best == null || bestDist > (cls == 'o' ? 1 : MAX_STEP)) {
                best = new Track(cls, r, c);
            } else {
                best.matched = true;
            }
            best.matched = true;
            if (isPlayer(cls)) {
                int dr = r - best.targetRow;
                int dc = c - best.targetCol;
                if (Math.abs(dr) + Math.abs(dc) == 1) {
                    best.faceRow = dr;
                    best.faceCol = dc;
                    best.lastMove = nowMs;
                }
                long cell = ((long) r << 32) ^ c;
                if (bombsNow.contains(cell) && !bombCells.contains(cell)) {
                    best.placeMillis = nowMs;
                }
            }
            best.targetRow = r;
            best.targetCol = c;
            bySprite.put(s, best);
            next.add(best);
        }
        tracks.clear();
        tracks.addAll(next);
        bombCells = bombsNow;
    }

    /** Memajukan animasi sesuai waktu yang berlalu. Panggil sekali per frame gambar. */
    synchronized void step() {
        long now = System.nanoTime();
        double dt = Math.min(0.1, (now - lastStep) / 1e9);
        lastStep = now;
        double k = 1.0 - Math.exp(-dt / TAU_SECONDS);
        long nowMs = System.currentTimeMillis();
        for (Track t : tracks) {
            if (isPlayer(t.cls)) {
                boolean walkingNow = nowMs - t.lastMove < WALK_HOLD_MS;
                if (walkingNow && !t.walking) {
                    t.startMillis = nowMs;
                } else if (!walkingNow && t.walking) {
                    t.stopMillis = nowMs;
                }
                t.walking = walkingNow;
                if (walkingNow) {
                    t.phase += dt * 13.0;
                } else {
                    // kembalikan ayunan ke posisi netral (kelipatan PI) dengan halus
                    double rest = Math.round(t.phase / Math.PI) * Math.PI;
                    t.phase += (rest - t.phase) * (1.0 - Math.exp(-dt / 0.06));
                }
            }
            t.row += (t.targetRow - t.row) * k;
            t.col += (t.targetCol - t.col) * k;
            if (Math.abs(t.targetRow - t.row) < 0.01) {
                t.row = t.targetRow;
            }
            if (Math.abs(t.targetCol - t.col) < 0.01) {
                t.col = t.targetCol;
            }
        }
    }

    /**
     * Mencari track untuk sprite yang sedang digambar: snapshot terbaru, lalu snapshot sebelumnya,
     * lalu track sejenis terdekat (jika EDT tertinggal lebih dari satu snapshot).
     */
    private Track trackOf(Sprite s) {
        Track t = bySprite.get(s);
        if (t == null) {
            t = previousBySprite.get(s);
        }
        if (t != null) {
            return t;
        }
        char cls = classOf(s);
        if (cls == 0) {
            return null;
        }
        int bestDist = MAX_STEP + 1;
        for (Track candidate : tracks) {
            if (candidate.cls != cls) {
                continue;
            }
            int d = Math.abs(candidate.targetRow - s.position().row()) + Math.abs(candidate.targetCol - s.position().col());
            if (d < bestDist) {
                bestDist = d;
                t = candidate;
            }
        }
        return t;
    }

    /** @return {baris, kolom} posisi gambar sprite (pecahan petak); sprite diam mengembalikan posisi petaknya. */
    synchronized double[] visual(Sprite s) {
        Track t = trackOf(s);
        if (t == null) {
            return new double[] {s.position().row(), s.position().col()};
        }
        return new double[] {t.row, t.col};
    }

    /** Animasi player untuk sprite P1 ('P'/'Q') dan P2 ('2'/'@'). */
    synchronized PlayerAnim playerAnim(Sprite s) {
        Track t = trackOf(s);
        if (t == null || !isPlayer(t.cls)) {
            return PlayerAnim.IDLE;
        }
        long now = System.currentTimeMillis();
        double stretch = 0.0;
        long sinceStart = now - t.startMillis;
        if (sinceStart >= 0 && sinceStart < 140) {
            stretch += 0.8 * (1.0 - sinceStart / 140.0);
        }
        long sinceStop = now - t.stopMillis;
        if (!t.walking && sinceStop >= 0 && sinceStop < 220) {
            double d = 1.0 - sinceStop / 220.0;
            stretch -= 0.9 * d * Math.cos((1 - d) * Math.PI * 1.5);
        }
        double place = -1.0;
        long sincePlace = now - t.placeMillis;
        if (sincePlace >= 0 && sincePlace < PLACE_MS) {
            place = sincePlace / (double) PLACE_MS;
            stretch -= 0.9 * Math.sin(place * Math.PI);
        }
        return new PlayerAnim(t.faceCol, t.faceRow, t.walking, t.phase, stretch, place);
    }
}
