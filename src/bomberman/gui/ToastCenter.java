package bomberman.gui;

import bomberman.view.HudInfo;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;

/**
 * Notifikasi singkat di bagian atas layar. Setiap perubahan status permainan
 * (bom dipasang, mati, power-up, dll) dan beberapa kejadian lain (boss kena,
 * waktu hampir habis) muncul sebagai kartu kecil yang memudar sendiri.
 */
final class ToastCenter {
    enum Kind { BOMB, PUMPED, REMOTE, DANGER, HEART, POWER, KILL, CLOCK, BOSS, WARN, INFO }

    private record Toast(String text, Kind kind, long start) { }

    private static final long LIFETIME_MS = 3000;
    private static final long FADE_IN_MS = 180;
    private static final long FADE_OUT_MS = 600;
    private static final int MAX_VISIBLE = 3;
    private static final Color INK = new Color(0x1B1215);

    private final List<Toast> toasts = new ArrayList<>();
    private long lastSeq = -1;
    private int lastBossHp = -1;
    private boolean hadBoss;
    private boolean wasVulnerable;
    private String lastBossState = "";
    private long lastTimingHint = Long.MIN_VALUE / 2;
    private long readySince;
    private long lastHint = Long.MIN_VALUE / 2;
    private int lastTime = Integer.MAX_VALUE;

    /** Dipanggil saat game baru dimulai supaya status lama tidak menjadi notifikasi. */
    synchronized void reset(HudInfo hud) {
        toasts.clear();
        lastSeq = hud.statusSeq();
        lastBossHp = hud.hasBoss() ? hud.bossHealth() : -1;
        hadBoss = hud.hasBoss();
        if (!hud.hasBoss()) {
            wasVulnerable = false;
        }
        lastTime = hud.timeLeftSeconds();
        readySince = 0;
        lastHint = Long.MIN_VALUE / 2;
    }

    /** Membandingkan HUD baru dengan sebelumnya dan membuat notifikasi yang diperlukan. */
    synchronized void observe(HudInfo hud, long now) {
        if (hud.statusSeq() > lastSeq) {
            lastSeq = hud.statusSeq();
            classify(hud.status(), now);
        }
        if (hud.hasBoss()) {
            if (!hadBoss) {
                add("Boss Hades muncul!", Kind.BOSS, now);
            } else if (lastBossHp >= 0 && hud.bossHealth() < lastBossHp) {
                add("Boss kena! HP " + hud.bossHealth() + "/" + hud.bossMaxHealth(), Kind.BOSS, now);
            }
            lastBossHp = hud.bossHealth();
            if (hud.bossVulnerable() && !wasVulnerable) {
                add("Boss rentan! Ledakkan bom di petaknya", Kind.BOSS, now);
            }
            wasVulnerable = hud.bossVulnerable();
            // Punch/Spin membuka celah setelah serangan selesai: ingatkan memasang bom SAAT peringatan,
            // karena sumbu bom (3 dtk) membuatnya meledak tepat di jendela rentan.
            String bs = hud.bossView() == null ? "" : hud.bossView().state();
            if ("WARNING".equals(bs) && !"WARNING".equals(lastBossState) && now - lastTimingHint > 12000) {
                String atk = hud.bossView().attack();
                if ("HeavyPunch".equals(atk) || "SpinAttack".equals(atk)) {
                    add("Pasang bom SEKARANG, meledak saat Hades rentan", Kind.INFO, now);
                    lastTimingHint = now;
                }
            }
            lastBossState = bs;
            // Hades tidak bergerak dan baru menyerang bila pemain dalam jangkauan serangannya:
            // beri petunjuk bila ia diam terlalu lama.
            boolean idle = hud.bossView() != null && "READY".equals(hud.bossView().state());
            if (idle) {
                if (readySince == 0) {
                    readySince = now;
                } else if (now - readySince > 5000 && now - lastHint > 30000) {
                    add("Hades diam. Dekati dia agar menyerang, bom saat RENTAN", Kind.INFO, now);
                    lastHint = now;
                }
            } else {
                readySince = 0;
            }
        } else if (hadBoss && hud.timeLeftSeconds() > 0) {
            add("Boss Hades kalah!", Kind.KILL, now);
            lastBossHp = -1;
        }
        hadBoss = hud.hasBoss();
        int t = hud.timeLeftSeconds();
        if (lastTime > 30 && t <= 30 && t > 0) {
            add("Waktu tinggal 30 detik!", Kind.CLOCK, now);
        } else if (lastTime > 10 && t <= 10 && t > 0) {
            add("Waktu tinggal 10 detik!", Kind.CLOCK, now);
        }
        lastTime = t;
    }

    // Awalan pemain ("P1: " / "P2: ") dari pesan status mode 2 pemain; ditempel lagi di depan notifikasi.
    private String who = "";

    private void say(String text, Kind kind, long now) {
        add(who + text, kind, now);
    }

    /** Memisahkan awalan "P1: " / "P2: " dari pesan status. */
    static String[] splitPlayerPrefix(String s) {
        if (s.startsWith("P1: ") || s.startsWith("P2: ")) {
            return new String[] {s.substring(0, 4), s.substring(4)};
        }
        return new String[] {"", s};
    }

    private void classify(String status, long now) {
        if (status == null || status.isBlank()) {
            return;
        }
        String[] parts = splitPlayerPrefix(status);
        who = parts[0];
        String s = parts[1];
        if (s.startsWith("Bom ditendang")) {
            say("Bom ditendang!", Kind.BOMB, now);
        } else if (s.startsWith("Power-Up didapat: ")) {
            switch (s.substring("Power-Up didapat: ".length()).trim()) {
                case "HEART" -> say("Dapat nyawa! +1", Kind.HEART, now);
                case "BOMB_UP" -> say("Kapasitas bom +1", Kind.POWER, now);
                case "FIRE_UP" -> say("Ledakan lebih luas!", Kind.POWER, now);
                case "SPEED_UP" -> say("Kecepatan naik!", Kind.POWER, now);
                case "REMOTE_DETONATOR" -> say("Remote Bomb terbuka! (tekan " + ("P2: ".equals(who) ? "9" : "3") + ")", Kind.REMOTE, now);
                default -> say(s, Kind.POWER, now);
            }
        } else if (s.startsWith("Bom ") && s.endsWith(" dipasang!")) {
            String type = s.substring(4, s.length() - " dipasang!".length());
            say("Bom " + pretty(type) + " dipasang", kindOf(type), now);
        } else if (s.startsWith("Tipe bom dipilih: ")) {
            String type = s.substring("Tipe bom dipilih: ".length()).trim();
            say("Bom " + pretty(type) + " dipilih", kindOf(type), now);
        } else if (s.startsWith("Remote Bomb diledakkan")) {
            say("Remote Bomb meledak!", Kind.REMOTE, now);
        } else if (s.startsWith("Tidak ada Remote Bomb")) {
            say("Belum ada Remote Bomb terpasang", Kind.WARN, now);
        } else if (s.startsWith("Remote Bomb belum terbuka")) {
            say("Remote Bomb terkunci, cari Remote Detonator", Kind.WARN, now);
        } else if (s.startsWith("Kapasitas bom penuh")) {
            say("Kapasitas bom penuh!", Kind.WARN, now);
        } else if (s.startsWith("Sudah ada bom")) {
            say("Sudah ada bom di sini", Kind.WARN, now);
        } else if (s.startsWith("Musuh dikalahkan!")) {
            say("Musuh kalah!" + s.substring("Musuh dikalahkan!".length()), Kind.KILL, now);
        } else if (s.startsWith("Terkena serangan!")) {
            say((who.isEmpty() ? "Kamu mati! " : "Mati! ") + s.substring("Terkena serangan! ".length()), Kind.DANGER, now);
        } else if (s.startsWith("Respawn!")) {
            say("Hidup lagi! Kebal sementara", Kind.INFO, now);
        } else {
            say(s, Kind.INFO, now);
        }
    }

    private static Kind kindOf(String type) {
        return switch (type.trim()) {
            case "PUMPED" -> Kind.PUMPED;
            case "REMOTE" -> Kind.REMOTE;
            default -> Kind.BOMB;
        };
    }

    private static String pretty(String type) {
        String t = type.trim().toLowerCase();
        return t.isEmpty() ? t : Character.toUpperCase(t.charAt(0)) + t.substring(1);
    }

    private void add(String text, Kind kind, long now) {
        // pesan yang sama berturut-turut diperbarui, bukan ditumpuk
        if (!toasts.isEmpty()) {
            Toast last = toasts.get(toasts.size() - 1);
            if (last.text().equals(text) && now - last.start() < 800) {
                toasts.set(toasts.size() - 1, new Toast(text, kind, now));
                return;
            }
        }
        toasts.add(new Toast(text, kind, now));
        while (toasts.size() > MAX_VISIBLE + 2) {
            toasts.remove(0);
        }
    }

    /** Menggambar notifikasi, rata tengah di atas map mulai dari koordinat y. */
    void paint(Graphics2D g, int centerX, int y, long now) {
        List<Toast> live;
        synchronized (this) {
            toasts.removeIf(t -> now - t.start() > LIFETIME_MS);
            int from = Math.max(0, toasts.size() - MAX_VISIBLE);
            live = new ArrayList<>(toasts.subList(from, toasts.size()));
        }
        int cy = y;
        for (int i = live.size() - 1; i >= 0; i--) {
            Toast t = live.get(i);
            long age = now - t.start();
            float a = 1f;
            if (age < FADE_IN_MS) {
                a = age / (float) FADE_IN_MS;
            } else if (age > LIFETIME_MS - FADE_OUT_MS) {
                a = Math.max(0f, (LIFETIME_MS - age) / (float) FADE_OUT_MS);
            }
            int slide = age < FADE_IN_MS ? (int) ((1 - a) * -10) : 0;
            draw(g, t, centerX, cy + slide, a);
            cy += 38;
        }
    }

    private void draw(Graphics2D g, Toast t, int cx, int y, float alpha) {
        java.awt.Composite old = g.getComposite();
        g.setComposite(java.awt.AlphaComposite.SrcOver.derive(Math.min(1f, Math.max(0f, alpha))));
        g.setFont(Fonts.display(17));
        FontMetrics fm = g.getFontMetrics();
        int h = 32;
        int w = fm.stringWidth(t.text()) + 54;
        int x = cx - w / 2;
        Color accent = accent(t.kind());
        RoundRectangle2D box = new RoundRectangle2D.Double(x, y, w, h, 18, 18);
        g.setPaint(new GradientPaint(0, y, new Color(0x4A363A), 0, y + h, new Color(0x2A1D20)));
        g.fill(box);
        g.setColor(accent);
        g.setStroke(new BasicStroke(2.6f));
        g.draw(box);
        icon(g, t.kind(), x + 18, y + h / 2, accent);
        g.setColor(Color.WHITE);
        g.drawString(t.text(), x + 36, y + h / 2 + fm.getAscent() / 2 - 2);
        g.setComposite(old);
    }

    private static Color accent(Kind k) {
        return switch (k) {
            case DANGER -> new Color(0xFF5964);
            case HEART -> new Color(0xFF8FA3);
            case POWER -> new Color(0x6BE675);
            case KILL -> new Color(0xFFD166);
            case CLOCK -> new Color(0xFF9F1C);
            case BOSS -> new Color(0xFF3D3D);
            case WARN -> new Color(0xADB5BD);
            case PUMPED -> new Color(0xFF7B2C);
            case REMOTE -> new Color(0xB388FF);
            case BOMB -> new Color(0xFFB703);
            default -> new Color(0x8ECAE6);
        };
    }

    private void icon(Graphics2D g, Kind k, int cx, int cy, Color c) {
        g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        switch (k) {
            case HEART -> {
                Path2D h = new Path2D.Double();
                double s = 15;
                double x = cx - s / 2, y = cy - s / 2;
                h.moveTo(x + s / 2, y + s * 0.95);
                h.curveTo(x - s * 0.25, y + s * 0.45, x + s * 0.05, y - s * 0.20, x + s / 2, y + s * 0.25);
                h.curveTo(x + s * 0.95, y - s * 0.20, x + s * 1.25, y + s * 0.45, x + s / 2, y + s * 0.95);
                g.setColor(c);
                g.fill(h);
                g.setColor(INK);
                g.draw(h);
            }
            case DANGER, BOSS -> {
                g.setColor(c);
                g.fill(new Ellipse2D.Double(cx - 9, cy - 9, 18, 18));
                g.setColor(INK);
                g.draw(new Ellipse2D.Double(cx - 9, cy - 9, 18, 18));
                g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(new Line2D.Double(cx, cy - 5, cx, cy + 1));
                g.fill(new Ellipse2D.Double(cx - 1.5, cy + 3.5, 3, 3));
            }
            case POWER -> {
                g.setColor(c);
                g.fill(new Ellipse2D.Double(cx - 9, cy - 9, 18, 18));
                g.setColor(INK);
                g.draw(new Ellipse2D.Double(cx - 9, cy - 9, 18, 18));
                g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(new Line2D.Double(cx - 4, cy, cx + 4, cy));
                g.draw(new Line2D.Double(cx, cy - 4, cx, cy + 4));
            }
            case KILL -> {
                Path2D st = new Path2D.Double();
                for (int i = 0; i < 10; i++) {
                    double r = i % 2 == 0 ? 10 : 4.5;
                    double ang = -Math.PI / 2 + i * Math.PI / 5;
                    double px = cx + Math.cos(ang) * r, py = cy + Math.sin(ang) * r;
                    if (i == 0) {
                        st.moveTo(px, py);
                    } else {
                        st.lineTo(px, py);
                    }
                }
                st.closePath();
                g.setColor(c);
                g.fill(st);
                g.setColor(INK);
                g.draw(st);
            }
            case CLOCK -> {
                g.setColor(Color.WHITE);
                g.fill(new Ellipse2D.Double(cx - 9, cy - 9, 18, 18));
                g.setColor(c);
                g.draw(new Ellipse2D.Double(cx - 9, cy - 9, 18, 18));
                g.setColor(INK);
                g.draw(new Line2D.Double(cx, cy, cx, cy - 5));
                g.draw(new Line2D.Double(cx, cy, cx + 4, cy + 1));
            }
            case WARN, INFO -> {
                g.setColor(c);
                g.fill(new Ellipse2D.Double(cx - 9, cy - 9, 18, 18));
                g.setColor(INK);
                g.draw(new Ellipse2D.Double(cx - 9, cy - 9, 18, 18));
                g.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                if (k == Kind.WARN) {
                    g.draw(new Line2D.Double(cx - 4, cy - 4, cx + 4, cy + 4));
                    g.draw(new Line2D.Double(cx + 4, cy - 4, cx - 4, cy + 4));
                } else {
                    g.draw(new Line2D.Double(cx, cy - 1, cx, cy + 5));
                    g.fill(new Ellipse2D.Double(cx - 1.5, cy - 6, 3, 3));
                }
            }
            default -> HudPainter.paintBombIcon(g, k == Kind.PUMPED ? 1 : k == Kind.REMOTE ? 2 : 0, cx, cy, 0.62, true);
        }
    }
}
