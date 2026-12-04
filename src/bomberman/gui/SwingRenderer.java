package bomberman.gui;

import bomberman.view.GameRenderer;
import bomberman.view.RenderSnapshot;
import javax.swing.SwingUtilities;

/**
 * Renderer versi GUI. Dipanggil dari thread game, jadi hanya menyimpan snapshot terbaru
 * lalu meminta Swing menggambar ulang di thread UI (EDT). Tidak pernah menyentuh komponen Swing
 * langsung dari thread game.
 */
public final class SwingRenderer implements GameRenderer {
    private final GamePanel panel;

    public SwingRenderer(GamePanel panel) {
        this.panel = panel;
    }

    @Override
    public void init() {
        // Jendela dibuat oleh GameWindow; tidak ada yang perlu disiapkan.
    }

    @Override
    public void render(RenderSnapshot snapshot) {
        panel.setSnapshot(snapshot);
        SwingUtilities.invokeLater(panel::repaint);
    }

    @Override
    public void close() {
        // Jendela tetap terbuka walau game berhenti (pause, menu, game over).
    }
}
