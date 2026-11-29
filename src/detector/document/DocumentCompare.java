package src.detector.document;

import java.util.ArrayList;
import java.util.List;

import src.model.DocumentData;

public class DocumentCompare extends Thread {

    private final List<DocumentData> documents;
    private final int start;
    private final int end;
    private final double similarityLimit;

    private final List<int[]> similarPairs =
            new ArrayList<>();

    public DocumentCompare(
            List<DocumentData> documents,
            int start,
            int end,
            double similarityLimit) {

        this.documents = documents;
        this.start = start;
        this.end = end;
        this.similarityLimit = similarityLimit;
    }

    @Override
    public void run() {

        for (int i = start; i < end; i++) {

            for (int j = i + 1; j < documents.size(); j++) {

                double similarity =
                        DocumentData.calculateSimilarity(
                                documents.get(i).getWords(),
                                documents.get(j).getWords()
                        );

                if (similarity >= similarityLimit) {
                    similarPairs.add(new int[]{i, j});
                }
            }
        }
    }

    public List<int[]> getSimilarPairs() {
        return similarPairs;
    }
}
