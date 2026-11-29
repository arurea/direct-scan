
package src.detector.document;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import src.model.DocumentData;
import src.model.FileMetadata;
import src.scanner.DirectoryScannerSerial;

public class DocumentSimilarParallel {

    private static final double SIMILARITY_LIMIT = 50.0;

    private final int threadCount;

    public DocumentSimilarParallel(int threadCount) {

        if (threadCount < 1) {
            throw new IllegalArgumentException(
                    "Jumlah thread minimal 1."
            );
        }

        this.threadCount = threadCount;
    }

    public List<List<DocumentData>> scanFolder(File folder)
            throws IOException, InterruptedException {

        long startTime = System.nanoTime();

        List<FileMetadata> allFiles =
                new DirectoryScannerSerial().scanDirectory(folder);

        List<FileMetadata> textFiles = new ArrayList<>();

        for (FileMetadata metadata : allFiles) {
            if (isTextFile(metadata.getFile())) {
                textFiles.add(metadata);
            }
        }

        List<DocumentData> documents =
                new ArrayList<>();

        // Tahap 1: Membaca dokumen secara paralel.
        ExecutorService executor =
                Executors.newFixedThreadPool(threadCount);

        List<Future<DocumentData>> futures =
                new ArrayList<>();

        try {
            for (FileMetadata metadata : textFiles) {

                futures.add(executor.submit(() -> {

                    String content = Files.readString(
                            metadata.getFile().toPath(),
                            StandardCharsets.UTF_8
                    );

                    return new DocumentData(
                            metadata.getFile(), content
                    );
                }));
            }

            for (Future<DocumentData> future : futures) {

                try {
                    documents.add(future.get());

                } catch (ExecutionException e) {

                    Throwable cause = e.getCause();

                    System.err.println(
                            "Gagal membaca dokumen: "
                            + cause.getMessage()
                    );
                }
            }

        } finally {
            executor.shutdown();
        }

        // Tahap 2: Membandingkan dokumen secara paralel.
        List<List<DocumentData>> groups =
                buildSimilarGroups(documents);

        long elapsed =
                (System.nanoTime() - startTime) / 1_000_000;

        System.out.println(
                "Parallel document scanning: "
                + elapsed + " ms"
        );

        return groups;
    }

    private boolean isTextFile(File file) {
        return file.getName()
                .toLowerCase()
                .endsWith(".txt");
    }

    private List<List<DocumentData>> buildSimilarGroups(
            List<DocumentData> documents)
            throws InterruptedException {

        List<List<DocumentData>> result =
                new ArrayList<>();

        int count = documents.size();

        if (count < 2) {
            return result;
        }

        int workerCount = Math.min(threadCount, count - 1);

        DocumentCompare[] workers =
                new DocumentCompare[workerCount];

        // Membagi pekerjaan perbandingan kepada worker.
        for (int i = 0; i < workerCount; i++) {

            int start = i * count / workerCount;
            int end = (i + 1) * count / workerCount;

            workers[i] = new DocumentCompare(
                    documents,
                    start,
                    end,
                    SIMILARITY_LIMIT
            );

            workers[i].start();
        }

        int[] parent = new int[count];

        for (int i = 0; i < count; i++) {
            parent[i] = i;
        }

        // Mengumpulkan pasangan dokumen yang serupa.
        for (DocumentCompare worker : workers) {

            worker.join();

            for (int[] pair : worker.getSimilarPairs()) {
                union(parent, pair[0], pair[1]);
            }
        }

        // Membentuk kelompok dokumen serupa.
        Map<Integer, List<DocumentData>> groups =
                new LinkedHashMap<>();

        for (int i = 0; i < count; i++) {

            int root = find(parent, i);

            groups.computeIfAbsent(
                    root,
                    key -> new ArrayList<>()
            ).add(documents.get(i));
        }

        for (List<DocumentData> group : groups.values()) {

            if (group.size() > 1) {
                result.add(group);
            }
        }

        return result;
    }

    private int find(int[] parent, int value) {

        if (parent[value] != value) {
            parent[value] = find(parent, parent[value]);
        }

        return parent[value];
    }

    private void union(int[] parent, int a, int b) {

        int rootA = find(parent, a);
        int rootB = find(parent, b);

        if (rootA != rootB) {
            parent[rootB] = rootA;
        }
    }
}
