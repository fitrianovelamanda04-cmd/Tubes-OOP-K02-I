package bomberman.gui;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import javax.imageio.ImageIO;

/**
 * Pemuat gambar PNG opsional dari folder assets/. Nama file = nama gambar + ".png",
 * misalnya assets/player.png. Kalau file tidak ada, hasilnya null dan CartoonPainter
 * menggambar bentuknya lewat kode, jadi game tetap jalan tanpa satu pun gambar.
 */
final class SpriteAtlas {
    private static final String DIR = "assets";
    private final Map<String, BufferedImage> cache = new HashMap<>();

    /** @return gambar, atau null kalau filenya tidak ada. */
    synchronized BufferedImage get(String name) {
        if (cache.containsKey(name)) {
            return cache.get(name);
        }
        BufferedImage image = null;
        File file = new File(DIR, name + ".png");
        if (file.isFile()) {
            try {
                image = ImageIO.read(file);
            } catch (IOException e) {
                image = null;
            }
        }
        cache.put(name, image);
        return image;
    }
}
