package bomberman.gui;

import java.awt.Font;
import java.io.File;

/**
 * Font tampilan GUI. Memakai Lilita One (lisensi SIL OFL, file di assets/fonts/) dan otomatis
 * kembali ke font bold bawaan Java kalau file tidak ditemukan, jadi game tetap jalan.
 */
final class Fonts {
    private static final Font BASE = load();

    private Fonts() { }

    private static Font load() {
        try {
            File file = new File("assets/fonts/LilitaOne-Regular.ttf");
            if (file.isFile()) {
                return Font.createFont(Font.TRUETYPE_FONT, file);
            }
        } catch (Exception ignored) {
            // lanjut ke font cadangan
        }
        return null;
    }

    static Font display(float size) {
        if (BASE != null) {
            return BASE.deriveFont(Font.PLAIN, size);
        }
        return new Font(Font.SANS_SERIF, Font.BOLD, Math.round(size));
    }
}
