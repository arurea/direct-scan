package scanner;

import model.ImageData;
import model.ScanResult;
import detector.ImageHash;

import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;

/**
 * Deteksi gambar serupa dengan pemrosesan serial (satu alur kerja).
 */
public class DeteksiGambarSerial {
    private static final int SIMILARITY_LIMIT = 15;

    public ScanResult scanFolder(File folder) {
        long startTime = System.nanoTime();

        File[] listed = folder.listFiles();
        List<File> imageFiles = new ArrayList<>();
        if (listed != null) {
            for (File file : listed) {
                if (file.isFile() && isImageFile(file)) {
                    imageFiles.add(file);
                }
            }
        }

        List<ImageData> images = new ArrayList<>();

        // Tahap 1: membaca gambar dan menghitung hash satu per satu.
        for (File file : imageFiles) {
            try {
                BufferedImage image = ImageIO.read(file);
                if (image != null) {
                    long pHash = ImageHash.calculatePHash(image);
                    images.add(new ImageData(file, image, pHash));
                }
            } catch (Exception ex) {
                System.err.println("Gagal memproses " + file.getName() + ": " + ex.getMessage());
            }
        }

        // Tahap 2: membandingkan setiap pasangan gambar secara serial.
        List<List<ImageData>> similarGroups = buildSimilarGroups(images);

        long elapsedMillis = (System.nanoTime() - startTime) / 1_000_000;
        return new ScanResult(imageFiles.size(), images.size(), 1,
                elapsedMillis, similarGroups);
    }

    private boolean isImageFile(File file) {
        String name = file.getName().toLowerCase();
        return name.endsWith(".jpg") || name.endsWith(".jpeg")
                || name.endsWith(".png") || name.endsWith(".bmp")
                || name.endsWith(".gif");
    }

    private List<List<ImageData>> buildSimilarGroups(List<ImageData> images) {
        List<List<ImageData>> result = new ArrayList<>();
        int count = images.size();
        if (count < 2) return result;

        int[] parent = new int[count];
        for (int i = 0; i < count; i++) parent[i] = i;

        for (int i = 0; i < count; i++) {
            for (int j = i + 1; j < count; j++) {
                int distance = ImageHash.hammingDistance(
                        images.get(i).getPerceptualHash(),
                        images.get(j).getPerceptualHash());
                if (distance <= SIMILARITY_LIMIT) {
                    union(parent, i, j);
                }
            }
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
