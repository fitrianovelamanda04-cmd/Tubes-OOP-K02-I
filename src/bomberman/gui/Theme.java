package bomberman.gui;

import java.awt.Color;

/** Palet warna satu tema tampilan. Ganti tema dengan membuat CartoonPainter dan GamePanel dengan Theme lain. */
record Theme(Color bg, Color floorA, Color floorB, Color wall, Color wallTop,
             Color crate, Color crateLine, Color reinforced,
             Color lavaDormant, Color lavaCrack, Color lavaWarning, Color lavaErupting,
             Color playerTop, Color playerBottom, Color enemyTop, Color enemyBottom,
             Color bossTop, Color bossBottom, boolean pixelated, boolean oblique) {

    private static Color c(int rgb) { return new Color(rgb); }

    /** Tema awal: cerah dan ceria. */
    static final Theme JELLY = new Theme(c(0x2B2D42), c(0xFFF1D6), c(0xFFE5B8), c(0x8D99AE), c(0xB8C0D0),
            c(0xF4A261), c(0xE76F51), c(0x4895EF),
            c(0x6D2E2E), c(0xE63946), c(0xFFB703), c(0xFF3D00),
            c(0x80ED99), c(0x57CC99), c(0xC77DFF), c(0x9D4EDD),
            c(0xFF4D4D), c(0xC1121F), false, false);

    /** Red Mountain: batu basalt gelap, lava menyala, peti tambang karatan. */
    static final Theme VOLCANO = new Theme(c(0x1B1215), c(0x4E3F3F), c(0x463838), c(0x3B2A2E), c(0x6B4F55),
            c(0xB5651D), c(0x6B3A12), c(0x6C7A89),
            c(0x7A1F0F), c(0xFF6B1A), c(0xFFC300), c(0xFF2B00),
            c(0xFFD166), c(0xE09F3E), c(0x8FB339), c(0x5B7B1F),
            c(0xD4552B), c(0x8A2A12), false, false);

    /** Retro: palet terbatas, dirender kecil lalu diperbesar tanpa penghalusan. */
    static final Theme PIXEL = new Theme(c(0x0F0F1B), c(0x2D3A5A), c(0x283452), c(0x8892B0), c(0xB9C2DA),
            c(0xC8782A), c(0x7A4015), c(0x3FA7D6),
            c(0x7A1F3D), c(0xFF4D6D), c(0xFFD23F), c(0xFF3B30),
            c(0x6BF178), c(0x2FAE5A), c(0xB57BFF), c(0x6C3FC9),
            c(0xFF6B6B), c(0xB0202F), true, false);

    /** Red Mountain dalam tampilan 2.5D: blok tebal, bayangan, lava bercahaya. */
    static final Theme VOLCANO_25D = new Theme(c(0x1B1215), c(0x4E3F3F), c(0x463838), c(0x3B2A2E), c(0x6B4F55),
            c(0xB5651D), c(0x6B3A12), c(0x6C7A89),
            c(0x7A1F0F), c(0xFF6B1A), c(0xFFC300), c(0xFF2B00),
            c(0xFFD166), c(0xE09F3E), c(0x8FB339), c(0x5B7B1F),
            c(0xD4552B), c(0x8A2A12), false, true);
}
