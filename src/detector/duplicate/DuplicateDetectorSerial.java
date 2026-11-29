package src.detector.duplicate;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import src.model.FileMetadata;

/**
 * Mendeteksi file duplikat menggunakan ukuran
 * dan hash SHA-256 secara serial.
 */
public class DuplicateDetectorSerial {

    public List<List<FileMetadata>> findDuplicates(
            List<FileMetadata> files) throws IOException {

        Map<Long, List<FileMetadata>> sizeGroups =
                new LinkedHashMap<>();

        // Tahap 1: Kelompokkan file berdasarkan ukuran.
        for (FileMetadata file : files) {

            sizeGroups.computeIfAbsent(
                    file.getSizeBytes(),
                    key -> new ArrayList<>()
            ).add(file);
        }

        List<List<FileMetadata>> duplicateGroups =
                new ArrayList<>();

        // Tahap 2: Hitung hash untuk kelompok
        // yang memiliki minimal dua file.
        for (List<FileMetadata> group : sizeGroups.values()) {

            if (group.size() < 2) {
                continue;
            }

            Map<String, List<FileMetadata>> hashGroups =
                    new LinkedHashMap<>();

            for (FileMetadata file : group) {

                String hash = calculateHash(file);

                hashGroups.computeIfAbsent(
                        hash,
                        key -> new ArrayList<>()
                ).add(file);
            }

            // Tahap 3: Ambil kelompok dengan hash sama.
            for (List<FileMetadata> hashGroup :
                    hashGroups.values()) {

                if (hashGroup.size() > 1) {
                    duplicateGroups.add(hashGroup);
                }
            }
        }

        return duplicateGroups;
    }

    private String calculateHash(FileMetadata metadata)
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
