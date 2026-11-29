package src.detector.image;

import src.detector.ImageHash;
import src.model.ImageData;
import src.model.ScanResult;

import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.Queue;
import java.util.LinkedList;
import java.util.List;
import javax.imageio.ImageIO;

/**
 * Mencari gambar yang mirip dengan proses satu per satu.
 */
public class ImageSimilarSerial {

    // Dua gambar dianggap serupa jika jarak Hamming <= 15.
    private static final int SIMILARITY_LIMIT = 15;

    public ScanResult scanFolder(File folder) {
        return scanFiles(getImageFiles(folder));
    }

    public ScanResult scanFiles(List<File> imageFiles) {
        long startTime = System.nanoTime();
        List<ImageData> images = new ArrayList<>();

        // 1. Baca gambar dan hitung pHash satu per satu.
        for (File file : imageFiles) {
            try {
                BufferedImage image = ImageIO.read(file);

                if (image != null) {
                    long hash = ImageHash.calculatePHash(image);
                    images.add(new ImageData(file, image, hash));
                }
            } catch (Exception e) {
                System.err.println("Gagal memproses " + file.getName()
                        + ": " + e.getMessage());
            }
        }

        // 2. Bandingkan setiap pasangan gambar.
        List<int[]> similarPairs = new ArrayList<>();

        for (int i = 0; i < images.size(); i++) {
            for (int j = i + 1; j < images.size(); j++) {
                long hash1 = images.get(i).getPerceptualHash();
                long hash2 = images.get(j).getPerceptualHash();

                int distance = ImageHash.hammingDistance(hash1, hash2);

                if (distance <= SIMILARITY_LIMIT) {
                    similarPairs.add(new int[]{i, j});
                }
            }
        }

        // 3. Kelompokkan gambar yang saling terhubung.
        List<List<ImageData>> groups = buildGroups(images, similarPairs);

        long elapsed = (System.nanoTime() - startTime) / 1_000_000;

        return new ScanResult(
                imageFiles.size(), images.size(), 1, elapsed, groups);
    }

    private List<List<ImageData>> buildGroups(
            List<ImageData> images, List<int[]> similarPairs) {

        List<List<ImageData>> groups = new ArrayList<>();
        List<List<Integer>> imageLinks = new ArrayList<>();

        // Buat daftar kosong untuk menyimpan hubungan setiap gambar.
        for (int i = 0; i < images.size(); i++) {
            imageLinks.add(new ArrayList<Integer>());
        }

        // Simpan hubungan dua gambar yang terdeteksi serupa.
        for (int[] pair : similarPairs) {
            imageLinks.get(pair[0]).add(pair[1]);
            imageLinks.get(pair[1]).add(pair[0]);
        }

        boolean[] alreadyChecked = new boolean[images.size()];

        // Cari kelompok gambar menggunakan Queue (antrean).
        for (int i = 0; i < images.size(); i++) {
            if (alreadyChecked[i] || imageLinks.get(i).isEmpty()) {
                continue;
            }

            List<ImageData> group = new ArrayList<>();
            Queue<Integer> queue = new LinkedList<>();

            queue.offer(i); // Masukkan gambar pertama ke antrean.
            alreadyChecked[i] = true; // Tandai agar tidak diproses dua kali.

            while (!queue.isEmpty()) {
                int current = queue.poll(); // Ambil gambar paling depan.
                group.add(images.get(current)); // Masukkan ke kelompok.

                for (int connectedImage : imageLinks.get(current)) {
                    if (!alreadyChecked[connectedImage]) {
                        alreadyChecked[connectedImage] = true; // Tandai sudah ditemukan.
                        queue.offer(connectedImage); // Periksa nanti.
                    }
                }
            }

            if (group.size() > 1) {
                groups.add(group);
            }
        }

        return groups;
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
}
