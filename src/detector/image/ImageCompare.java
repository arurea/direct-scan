package src.detector.image;

import src.model.ImageData;
import src.detector.ImageHash;

import java.util.ArrayList;
import java.util.List;

public class ImageCompare extends Thread {

    private final List<ImageData> images;
    private final int start;
    private final int end;
    private final int similarityLimit;

    private final List<int[]> similarPairs =
            new ArrayList<>();

    public ImageCompare(
            List<ImageData> images,
            int start,
            int end,
            int similarityLimit) {

        this.images = images;
        this.start = start;
        this.end = end;
        this.similarityLimit = similarityLimit;
    }

    @Override
    public void run() {

        for (int i = start; i < end; i++) {

            long firstHash =
                    images.get(i).getPerceptualHash();

            for (int j = i + 1; j < images.size(); j++) {

                long secondHash =
                        images.get(j).getPerceptualHash();

                int distance =
                        ImageHash.hammingDistance(
                                firstHash, secondHash
                        );

                if (distance <= similarityLimit) {
                    similarPairs.add(new int[]{i, j});
                }
            }
        }
    }

    public List<int[]> getSimilarPairs() {
        return similarPairs;
    }
}
