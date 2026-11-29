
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
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import src.model.FileMetadata;

/**
 * Mendeteksi file duplikat menggunakan SHA-256
 * dengan proses perhitungan hash secara paralel.
 */
public class DuplicateDetectorParallel {

    private final int threadCount;

    public DuplicateDetectorParallel(int threadCount) {
        if (threadCount < 1) {
            throw new IllegalArgumentException(
                    "Jumlah thread minimal 1."
            );
        }

        this.threadCount = threadCount;
    }

    public List<List<FileMetadata>> findDuplicates(
            List<FileMetadata> files) throws IOException {

        if (files == null) {
            throw new IllegalArgumentException(
                    "Daftar file tidak boleh null."
            );
        }

        // Tahap 1: Kelompokkan file berdasarkan ukuran.
        Map<Long, List<FileMetadata>> sizeGroups =
                new LinkedHashMap<>();

        for (FileMetadata file : files) {

            sizeGroups.computeIfAbsent(
                    file.getSizeBytes(),
                    key -> new ArrayList<>()
            ).add(file);
        }

        // Tahap 2: Siapkan pekerjaan hashing.
        ExecutorService executor =
                Executors.newFixedThreadPool(threadCount);

        List<Future<HashResult>> futures =
                new ArrayList<>();

        try {
            for (List<FileMetadata> group : sizeGroups.values()) {

                if (group.size() < 2) {
                    continue;
                }

                for (FileMetadata file : group) {

                    Callable<HashResult> task = () -> {
                        String hash = calculateHash(file);
                        return new HashResult(hash, file);
                    };

                    futures.add(executor.submit(task));
                }
            }

            // Tahap 3: Kumpulkan hasil hashing.
            Map<String, List<FileMetadata>> hashGroups =
                    new LinkedHashMap<>();

            for (Future<HashResult> future : futures) {

                HashResult result = future.get();

                hashGroups.computeIfAbsent(
                        result.getHash(),
                        key -> new ArrayList<>()
                ).add(result.getFile());
            }

            // Tahap 4: Ambil kelompok file duplikat.
            List<List<FileMetadata>> duplicateGroups =
                    new ArrayList<>();

            for (List<FileMetadata> group :
                    hashGroups.values()) {

                if (group.size() > 1) {
                    duplicateGroups.add(group);
                }
            }

            return duplicateGroups;

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

            throw new IOException(
                    "Proses deteksi duplikat terganggu.", e
            );

        } catch (ExecutionException e) {

            Throwable cause = e.getCause();

            if (cause instanceof IOException) {
                throw (IOException) cause;
            }

            throw new IOException(
                    "Terjadi kesalahan saat menghitung hash.", cause
            );

        } finally {
            executor.shutdownNow();
        }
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

    /**
     * Menyimpan hasil hashing dari satu file.
     */
    private static class HashResult {

        private final String hash;
        private final FileMetadata file;

        public HashResult(String hash, FileMetadata file) {
            this.hash = hash;
            this.file = file;
        }

        public String getHash() {
            return hash;
        }

        public FileMetadata getFile() {
            return file;
        }
    }
}

