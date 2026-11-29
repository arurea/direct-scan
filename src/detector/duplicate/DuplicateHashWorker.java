package src.detector.duplicate;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import src.model.FileMetadata;

/**
 * Thread yang menghitung hash SHA-256 untuk sebagian file.
 *
 * Semua worker berbagi satu counter (nextIndex). Setiap worker mengambil
 * file berikutnya secara bergantian, sehingga file besar dan kecil
 * terbagi rata ke semua thread.
 */
public class DuplicateHashWorker extends Thread {

    private final List<FileMetadata> files;
    private final String[] hashes;
    private final AtomicInteger nextIndex;

    private volatile IOException error;

    public DuplicateHashWorker(
            List<FileMetadata> files,
            String[] hashes,
            AtomicInteger nextIndex) {

        this.files = files;
        this.hashes = hashes;
        this.nextIndex = nextIndex;
    }

    @Override
    public void run() {

        System.out.println(Thread.currentThread().getName() + " mulai menghitung hash file duplikat.");

        while (true) {

            int index = nextIndex.getAndIncrement();

            if (index >= files.size()) {
                return;
            }

            try {
                hashes[index] = calculateHash(files.get(index));

            } catch (IOException e) {
                error = e;
                // Hentikan worker lain agar tidak membuang waktu.
                nextIndex.set(files.size());
                return;
            }
        }
    }

    public IOException getError() {
        return error;
    }

    // Logika hash sama persis dengan versi serial
    // (buffer 8192 byte) agar perbandingan performa adil.
    private static String calculateHash(FileMetadata metadata)
            throws IOException {

        try {
            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");

            try (InputStream input =
                    Files.newInputStream(metadata.getFile().toPath())) {

                byte[] buffer = new byte[8192];
                int bytesRead;

                while ((bytesRead = input.read(buffer)) != -1) {
                    digest.update(buffer, 0, bytesRead);
                }
            }

            return Base64.getEncoder().encodeToString(
                    digest.digest()
            );

        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(
                    "Algoritma SHA-256 tidak tersedia.", e
            );
        }
    }
}
