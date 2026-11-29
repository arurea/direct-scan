package src.detector.duplicate;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import src.model.FileMetadata;

/**
 * Mendeteksi file duplikat menggunakan SHA-256
 * dengan perhitungan hash dibagi ke beberapa Thread.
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

        // Tahap 2: Kumpulkan kandidat (file yang ukurannya
        // dimiliki minimal satu file lain).
        List<FileMetadata> candidates = new ArrayList<>();

        for (List<FileMetadata> group : sizeGroups.values()) {
            if (group.size() >= 2) {
                candidates.addAll(group);
            }
        }

        List<List<FileMetadata>> duplicateGroups =
                new ArrayList<>();

        if (candidates.isEmpty()) {
            return duplicateGroups;
        }

        // Tahap 3: Hitung hash kandidat secara paralel.
        String[] hashes = new String[candidates.size()];
        AtomicInteger nextIndex = new AtomicInteger(0);

        int workerCount = Math.min(threadCount, candidates.size());

        DuplicateHashWorker[] workers =
                new DuplicateHashWorker[workerCount];

        for (int i = 0; i < workerCount; i++) {
            workers[i] = new DuplicateHashWorker(
                    candidates, hashes, nextIndex
            );
            workers[i].start();
        }

        try {
            for (DuplicateHashWorker worker : workers) {
                worker.join();
            }
        } catch (InterruptedException e) {

            for (DuplicateHashWorker worker : workers) {
                worker.interrupt();
            }

            Thread.currentThread().interrupt();

            throw new IOException(
                    "Proses deteksi duplikat terganggu.", e
            );
        }

        for (DuplicateHashWorker worker : workers) {
            if (worker.getError() != null) {
                throw worker.getError();
            }
        }

        // Tahap 4: Kelompokkan berdasarkan hash.
        Map<String, List<FileMetadata>> hashGroups =
                new LinkedHashMap<>();

        for (int i = 0; i < candidates.size(); i++) {

            hashGroups.computeIfAbsent(
                    hashes[i],
                    key -> new ArrayList<>()
            ).add(candidates.get(i));
        }

        // Tahap 5: Ambil kelompok dengan hash sama.
        for (List<FileMetadata> group : hashGroups.values()) {

            if (group.size() > 1) {
                duplicateGroups.add(group);
            }
        }

        return duplicateGroups;
    }
}
