
package src.detector.document;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import src.model.DocumentData;
import src.model.FileMetadata;
import src.scanner.DirectoryScannerSerial;

public class DocumentSimilarSerial {

    private static final double SIMILARITY_LIMIT = 50.0;

    public List<List<DocumentData>> scanFolder(File folder)
            throws IOException {

        long startTime = System.nanoTime();

        List<FileMetadata> allFiles =
                new DirectoryScannerSerial().scanDirectory(folder);

        List<DocumentData> documents = new ArrayList<>();

        // Tahap 1: Membaca dokumen TXT secara serial.
        for (FileMetadata metadata : allFiles) {

            if (!isTextFile(metadata.getFile())) {
                continue;
            }

            try {
                String content = Files.readString(
                        metadata.getFile().toPath(),
                        StandardCharsets.UTF_8
                );

                documents.add(
                        new DocumentData(metadata.getFile(), content)
                );

            } catch (IOException e) {
                System.err.println(
                        "Gagal membaca "
                        + metadata.getName() + ": "
                        + e.getMessage()
                );
            }
        }

        // Tahap 2: Membandingkan dokumen secara serial.
        List<List<DocumentData>> groups =
                buildSimilarGroups(documents);

        long elapsed =
                (System.nanoTime() - startTime) / 1_000_000;

        System.out.println(
                "Serial document scanning: " + elapsed + " ms"
        );

        return groups;
    }

    private boolean isTextFile(File file) {
        return file.getName()
                .toLowerCase()
                .endsWith(".txt");
    }

    private List<List<DocumentData>> buildSimilarGroups(
            List<DocumentData> documents) {

        List<List<DocumentData>> result = new ArrayList<>();

        int count = documents.size();

        if (count < 2) {
            return result;
        }

        int[] parent = new int[count];

        for (int i = 0; i < count; i++) {
            parent[i] = i;
        }

        for (int i = 0; i < count; i++) {

            for (int j = i + 1; j < count; j++) {

                double similarity =
                        DocumentData.calculateSimilarity(
                                documents.get(i).getWords(),
                                documents.get(j).getWords()
                        );

                if (similarity >= SIMILARITY_LIMIT) {
                    union(parent, i, j);
                }
            }
        }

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

