package bomberman.gui;

/**
 * Keadaan animasi player untuk menggambar pose: arah hadap, sedang berjalan, fase langkah,
 * squash-stretch, dan kemajuan animasi pasang bom (-1 jika tidak sedang memasang bom).
 *
 * @param fx      arah hadap horizontal (-1 kiri, 0, 1 kanan)
 * @param fy      arah hadap vertikal (-1 atas, 0, 1 bawah)
 * @param walking true bila sedang berjalan
 * @param phase   fase ayunan langkah (radian)
 * @param stretch positif = memanjang (mulai jalan), negatif = memendek (berhenti/jongkok)
 * @param place   0..1 selama animasi pasang bom, -1 bila tidak
 */
record PlayerAnim(int fx, int fy, boolean walking, double phase, double stretch, double place) {
    static final PlayerAnim IDLE = new PlayerAnim(0, 1, false, 0.0, 0.0, -1.0);
}
