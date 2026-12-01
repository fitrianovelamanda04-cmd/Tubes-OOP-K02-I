package bomberman.model.powerup;

/*
 * Pihak yang bisa menerima efek Power-Up (nantinya Player).
 *
 * Power-Up hanya memanggil method di sini; batas maksimum
 * (kapasitas 3, jangkauan 5, speed +100%, nyawa 5) dijaga oleh
 * kelas yang mengimplementasikan interface ini.
 *
 * Interface ini membuat Power-Up tidak bergantung langsung pada
 * isi kelas Player, dan bisa diuji dengan objek palsu.
 */
public interface PowerUpTarget {
    // Bomb Up: bombCapacity + 1, maksimum 3.
    void increaseBombCapacity();

    // Fire Up: blastRange + 1, maksimum 5.
    void increaseBlastRange();

    // Speed Up: kecepatan + 50% dari kecepatan awal, tambahan maksimum 100%.
    void increaseSpeed();

    // Remote Detonator: Remote Bomb boleh dipakai.
    void unlockRemote();

    // Heart: nyawa + 1, maksimum 5.
    void addLife();
}