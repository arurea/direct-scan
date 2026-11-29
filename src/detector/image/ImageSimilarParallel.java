
package src.detector.image;

import src.model.ImageData;
import src.model.ScanResult;

import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ImageSimilarParallel {

    // Pengaturan jumlah Thread
    private static final int PHASH_THREAD = 16;
    private static final int COMPARE_THREAD = 16;

    private static final int SIMILARITY_LIMIT = 15;

    // Hanya membaca gambar di level folder yang dipilih (tidak rekursif).
    public ScanResult scanFolder(File folder)
            throws InterruptedException {

        return scanFiles(getImageFiles(folder));
    }

    // Memproses daftar gambar yang sudah dikumpulkan scanner (rekursif).
    public ScanResult scanFiles(List<File> imageFiles)
            throws InterruptedException {

        long startTime = System.nanoTime();

        if (imageFiles.isEmpty()) {
            return new ScanResult(
                    0, 0, 0, 0,
                    new ArrayList<List<ImageData>>()
            );
        }

        // Jumlah Thread untuk menghitung pHash.
        int hashThreadCount = Math.min(
                PHASH_THREAD,
                imageFiles.size()
        );

        // Tahap 1: Membaca gambar dan menghitung pHash.
        ImageData[] data =
                new ImageData[imageFiles.size()];

        HashWorker[] hashWorkers =
                new HashWorker[hashThreadCount];

        for (int i = 0; i < hashThreadCount; i++) {

            int from =
                    i * imageFiles.size() / hashThreadCount;

            int to =
                    (i + 1) * imageFiles.size() / hashThreadCount;

            hashWorkers[i] = new HashWorker(
                    imageFiles, data, from, to
            );

            hashWorkers[i].start();
        }

        for (HashWorker worker : hashWorkers) {
            worker.join();
        }

        List<ImageData> images = new ArrayList<>();

        for (ImageData item : data) {
            if (item != null) {
                images.add(item);
            }
        }

        // Jumlah Thread untuk membandingkan gambar.
        int compareThreadCount = Math.min(
                COMPARE_THREAD,
                Math.max(0, images.size() - 1)
        );

        // Tahap 2: Membandingkan gambar secara paralel.
        List<List<ImageData>> groups =
                buildSimilarGroups(images, compareThreadCount);

        long elapsed =
                (System.nanoTime() - startTime) / 1_000_000;

        return new ScanResult(
                imageFiles.size(),
                images.size(),
                Math.max(hashThreadCount, compareThreadCount),
                elapsed,
                groups
        );
    }

    private List<File> getImageFiles(File folder) {

        List<File> images = new ArrayList<>();

        if (folder == null || !folder.isDirectory()) {
            return images;
        }

        File[] files = folder.listFiles();

        if (files == null) {
            return images;
        }

        for (File file : files) {
            if (file.isFile() && isImageFile(file)) {
                images.add(file);
            }
        }

        return images;
    }

    private boolean isImageFile(File file) {

        String name = file.getName().toLowerCase();

        return name.endsWith(".jpg")
                || name.endsWith(".jpeg")
                || name.endsWith(".png")
                || name.endsWith(".bmp")
                || name.endsWith(".gif");
    }

    private List<List<ImageData>> buildSimilarGroups(
            List<ImageData> images,
            int threadCount) throws InterruptedException {

        List<List<ImageData>> result = new ArrayList<>();

        int count = images.size();

        if (count < 2) {
            return result;
        }

        int workerCount = Math.min(threadCount, count - 1);

        ImageCompare[] workers =
                new ImageCompare[workerCount];

        for (int i = 0; i < workerCount; i++) {

            int from = i * count / workerCount;
            int to = (i + 1) * count / workerCount;

            workers[i] = new ImageCompare(
                    images,
                    from,
                    to,
                    SIMILARITY_LIMIT
            );

            workers[i].start();
        }

        int[] parent = new int[count];

        for (int i = 0; i < count; i++) {
            parent[i] = i;
        }

        for (ImageCompare worker : workers) {

            worker.join();

            for (int[] pair : worker.getSimilarPairs()) {
                union(parent, pair[0], pair[1]);
            }
        }

        Map<Integer, List<ImageData>> groups =
                new LinkedHashMap<>();

        for (int i = 0; i < count; i++) {

            int root = find(parent, i);

            groups.computeIfAbsent(
                    root,
                    key -> new ArrayList<>()
            ).add(images.get(i));
        }

        for (List<ImageData> group : groups.values()) {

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
