
package src.detector.image;

import src.model.ImageData;
import src.model.ScanResult;
import src.detector.ImageHash;

import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;

public class ImageSimilarSerial {

    private static final int SIMILARITY_LIMIT = 15;

    // Hanya membaca gambar di level folder yang dipilih (tidak rekursif).
    public ScanResult scanFolder(File folder) {
        return scanFiles(getImageFiles(folder));
    }

    // Memproses daftar gambar yang sudah dikumpulkan scanner (rekursif).
    public ScanResult scanFiles(List<File> imageFiles) {

        long startTime = System.nanoTime();

        List<ImageData> images = new ArrayList<>();

        // Membaca gambar dan menghitung pHash secara serial.
        for (File file : imageFiles) {

            try {
                BufferedImage image = ImageIO.read(file);

                if (image != null) {
                    long hash =
                            ImageHash.calculatePHash(image);

                    images.add(
                            new ImageData(file, image, hash)
                    );
                }

            } catch (Exception e) {
                System.err.println(
                        "Gagal memproses " + file.getName()
                        + ": " + e.getMessage()
                );
            }
        }

        List<List<ImageData>> groups =
                buildSimilarGroups(images);

        long elapsed =
                (System.nanoTime() - startTime) / 1_000_000;

        return new ScanResult(
                imageFiles.size(),
                images.size(),
                1,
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
            List<ImageData> images) {

        List<List<ImageData>> result = new ArrayList<>();

        int count = images.size();

        if (count < 2) {
            return result;
        }

        int[] parent = new int[count];

        for (int i = 0; i < count; i++) {
            parent[i] = i;
        }

        for (int i = 0; i < count; i++) {

            for (int j = i + 1; j < count; j++) {

                int distance =
                        ImageHash.hammingDistance(
                                images.get(i).getPerceptualHash(),
                                images.get(j).getPerceptualHash()
                        );

                if (distance <= SIMILARITY_LIMIT) {
                    union(parent, i, j);
                }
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
