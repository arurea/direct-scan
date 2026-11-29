package scanner;

import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;

public class DeteksiGambarParallel {
    private static final int SIMILARITY_LIMIT = 15;

    public ScanResult scanFolder(File folder) throws InterruptedException {
        long startTime = System.nanoTime();

        File[] listed = folder.listFiles();
        List<File> imageFiles = new ArrayList<>();
        if (listed != null) {
            for (File file : listed) {
                if (file.isFile() && isImageFile(file)) imageFiles.add(file);
            }
        }

        if (imageFiles.isEmpty()) {
            return new ScanResult(listed == null ? 0 : listed.length, 0, 0,
                    (System.nanoTime() - startTime) / 1_000_000,
                    new ArrayList<List<ImageData>>());
        }

        int threadCount = Math.min(Runtime.getRuntime().availableProcessors(), imageFiles.size());
        ImageData[] data = new ImageData[imageFiles.size()];
        HashWorker[] hashWorkers = new HashWorker[threadCount];

        for (int i = 0; i < threadCount; i++) {
            int from = i * imageFiles.size() / threadCount;
            int to = (i + 1) * imageFiles.size() / threadCount;
            hashWorkers[i] = new HashWorker(imageFiles, data, from, to);
            hashWorkers[i].start();
        }
        for (HashWorker worker : hashWorkers) worker.join();

        List<ImageData> images = new ArrayList<>();
        for (ImageData item : data) if (item != null) images.add(item);

        List<List<ImageData>> similarGroups = buildSimilarGroups(images, threadCount);

        long elapsed = (System.nanoTime() - startTime) / 1_000_000;
        return new ScanResult(imageFiles.size(), images.size(), threadCount,
                elapsed, similarGroups);
    }

    private boolean isImageFile(File file) {
        String name = file.getName().toLowerCase();
        return name.endsWith(".jpg") || name.endsWith(".jpeg")
                || name.endsWith(".png") || name.endsWith(".bmp")
                || name.endsWith(".gif");
    }

    private List<List<ImageData>> buildSimilarGroups(List<ImageData> images, int threadCount)
            throws InterruptedException {
        List<List<ImageData>> result = new ArrayList<>();
        int count = images.size();
        if (count < 2) return result;

        int workersCount = Math.min(threadCount, count - 1);
        CompareWorker[] workers = new CompareWorker[workersCount];

        for (int i = 0; i < workersCount; i++) {
            int from = i * count / workersCount;
            int to = (i + 1) * count / workersCount;
            workers[i] = new CompareWorker(images, from, to, SIMILARITY_LIMIT);
            workers[i].start();
        }

        int[] parent = new int[count];
        for (int i = 0; i < count; i++) parent[i] = i;

        for (CompareWorker worker : workers) {
            worker.join();
            for (int[] pair : worker.getSimilarPairs()) union(parent, pair[0], pair[1]);
        }

        Map<Integer, List<ImageData>> groups = new LinkedHashMap<>();
        for (int i = 0; i < count; i++) {
            int root = find(parent, i);
            groups.computeIfAbsent(root, key -> new ArrayList<>()).add(images.get(i));
        }

        for (List<ImageData> group : groups.values()) {
            if (group.size() > 1) result.add(group);
        }
        return result;
    }

    private int find(int[] parent, int value) {
        if (parent[value] != value) parent[value] = find(parent, parent[value]);
        return parent[value];
    }

    private void union(int[] parent, int a, int b) {
        int rootA = find(parent, a);
        int rootB = find(parent, b);
        if (rootA != rootB) parent[rootB] = rootA;
    }
}
