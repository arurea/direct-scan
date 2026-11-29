package src.detector.image;

import src.model.ImageData;
import src.model.ScanResult;

import java.io.File;
import java.util.ArrayList;
import java.util.Queue;
import java.util.LinkedList;
import java.util.List;

/**
 * Mencari gambar mirip dengan bantuan beberapa Thread.
 */
public class ImageSimilarParallel {

    private static final int MAX_THREAD = 16;
    private static final int SIMILARITY_LIMIT = 15;

    public ScanResult scanFolder(File folder) throws InterruptedException {
        return scanFiles(getImageFiles(folder));
    }

    public ScanResult scanFiles(List<File> imageFiles)
            throws InterruptedException {

        long startTime = System.nanoTime();

        if (imageFiles.isEmpty()) {
            return new ScanResult(
                    0, 0, 0, 0, new ArrayList<List<ImageData>>());
        }

        // 1. Bagi proses membaca gambar dan menghitung pHash.
        int hashThreadCount = Math.min(MAX_THREAD, imageFiles.size());
        ImageData[] data = new ImageData[imageFiles.size()];
        HashWorker[] hashWorkers = new HashWorker[hashThreadCount];

        for (int i = 0; i < hashThreadCount; i++) {
            int from = i * imageFiles.size() / hashThreadCount;
            int to = (i + 1) * imageFiles.size() / hashThreadCount;

            hashWorkers[i] = new HashWorker(imageFiles, data, from, to);
            hashWorkers[i].start();
        }

        // Tunggu sampai semua Thread selesai menghitung pHash.
        for (HashWorker worker : hashWorkers) {
            worker.join();
        }

        List<ImageData> images = new ArrayList<>();
        for (ImageData image : data) {
            if (image != null) {
                images.add(image);
            }
        }

        // 2. Bagi proses perbandingan pasangan gambar ke beberapa Thread.
        int compareThreadCount = MAX_THREAD;
        List<int[]> similarPairs = new ArrayList<>();

        if (compareThreadCount > 0) {
            ImageCompare[] compareWorkers =
                    new ImageCompare[compareThreadCount];

            for (int i = 0; i < compareThreadCount; i++) {
                int from = i * images.size() / compareThreadCount;
                int to = (i + 1) * images.size() / compareThreadCount;

                compareWorkers[i] = new ImageCompare(
                        images, from, to, SIMILARITY_LIMIT);
                compareWorkers[i].start();
            }

            // Ambil hasil perbandingan setelah setiap Thread selesai.
            for (ImageCompare worker : compareWorkers) {
                worker.join();
                similarPairs.addAll(worker.getSimilarPairs());
            }
        }

        // 3. Kelompokkan hasil perbandingan.
        List<List<ImageData>> groups = buildGroups(images, similarPairs);

        long elapsed = (System.nanoTime() - startTime) / 1_000_000;
        int usedThreads = Math.max(hashThreadCount, compareThreadCount);

        return new ScanResult(
                imageFiles.size(), images.size(), usedThreads, elapsed, groups);
    }

    private List<List<ImageData>> buildGroups(
            List<ImageData> images, List<int[]> similarPairs) {

        List<List<ImageData>> groups = new ArrayList<>();
        List<List<Integer>> imageLinks = new ArrayList<>();

        // Buat daftar kosong untuk menyimpan hubungan setiap gambar.
        for (int i = 0; i < images.size(); i++) {
            imageLinks.add(new ArrayList<Integer>());
        }

        for (int[] pair : similarPairs) {
            imageLinks.get(pair[0]).add(pair[1]);
            imageLinks.get(pair[1]).add(pair[0]);
        }

        boolean[] alreadyChecked = new boolean[images.size()];

        // Periksa gambar satu per satu untuk menemukan kelompoknya.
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
