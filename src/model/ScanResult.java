
package src.model;

import java.util.List;

public class ScanResult {

    private final int totalFiles;
    private final int totalImages;
    private final int threadCount;
    private final long executionTimeMillis;
    private final List<List<ImageData>> similarGroups;

    public ScanResult(
            int totalFiles,
            int totalImages,
            int threadCount,
            long executionTimeMillis,
            List<List<ImageData>> similarGroups) {

        this.totalFiles = totalFiles;
        this.totalImages = totalImages;
        this.threadCount = threadCount;
        this.executionTimeMillis = executionTimeMillis;
        this.similarGroups = similarGroups;
    }

    public int getTotalFiles() {
        return totalFiles;
    }

    public int getTotalImages() {
        return totalImages;
    }

    public int getThreadCount() {
        return threadCount;
    }

    public long getExecutionTimeMillis() {
        return executionTimeMillis;
    }

    public List<List<ImageData>> getSimilarGroups() {
        return similarGroups;
    }
}
