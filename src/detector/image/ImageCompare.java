package src.detector.image;

import java.util.ArrayList;
import java.util.List;
import src.detector.ImageHash;
import src.model.ImageData;

/**
 * Membandingkan bagian pasangan gambar yang menjadi tugas Thread ini.
 */
public class ImageCompare extends Thread {

    private final List<ImageData> images;
    private final long startPair;
    private final long endPair;
    private final int similarityLimit;

    private final List<int[]> similarPairs = new ArrayList<>();

    public ImageCompare(
            List<ImageData> images,
            long startPair,
            long endPair,
            int similarityLimit) {

        this.images = images;
        this.startPair = startPair;
        this.endPair = endPair;
        this.similarityLimit = similarityLimit;
    }

    @Override
    public void run() {

        System.out.println(Thread.currentThread().getName()
                + " mulai membandingkan pasangan gambar ");

        // Setiap nomor pasangan mewakili satu perbandingan dua gambar.
        for (long pairNumber = startPair;
                pairNumber < endPair; pairNumber++) {

            int[] pair = getImageIndexes(pairNumber, images.size());
            int firstIndex = pair[0];
            int secondIndex = pair[1];

            long firstHash =
                    images.get(firstIndex).getPerceptualHash();
            long secondHash =
                    images.get(secondIndex).getPerceptualHash();

            int distance = ImageHash.hammingDistance(
                    firstHash, secondHash);

            if (distance <= similarityLimit) {
                similarPairs.add(new int[]{firstIndex, secondIndex});
            }
        }

        System.out.println(Thread.currentThread().getName()
                + " selesai membandingkan gambar.");
    }

    /**
     * Mengubah nomor pasangan menjadi indeks dua gambar.
     * Urutannya: (0,1), (0,2), ... (1,2), (1,3), dan seterusnya.
     */
    private int[] getImageIndexes(long pairNumber, int imageCount) {

        int low = 0;
        int high = imageCount - 1;

        // Cari baris pasangan yang memuat nomor pasangan tersebut.
        while (low < high) {
            int middle = (low + high + 1) / 2;
            long pairsBeforeMiddle =
                    (long) middle * (2L * imageCount - middle - 1) / 2;

            if (pairsBeforeMiddle <= pairNumber) {
                low = middle;
            } else {
                high = middle - 1;
            }
        }

        int firstIndex = low;
        long pairsBeforeRow =
                (long) firstIndex * (2L * imageCount - firstIndex - 1) / 2;
        int secondIndex = firstIndex + 1
                + (int) (pairNumber - pairsBeforeRow);

        return new int[]{firstIndex, secondIndex};
    }

    public List<int[]> getSimilarPairs() {
        return similarPairs;
    }
}
