package bomberman.gui;

/** Mode efek rendah. Diaktifkan otomatis oleh GamePanel bila waktu gambar per frame terlalu lama. */
final class GfxQuality {
    static volatile boolean low;

    private GfxQuality() { }
}
