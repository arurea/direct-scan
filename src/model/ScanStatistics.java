package src.model;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;


// Menyimpan file untuk statistik

public class ScanStatistics {

    private final int totalFiles;
    private final int totalImages;
    private final int totalDocuments;
    private final long totalSizeBytes;
    private final Map<String, Integer> extensionCounts;
    private final Map<String, Long> extensionSizes;

    public ScanStatistics(List<FileMetadata> files) {

        if (files == null) {
            throw new IllegalArgumentException(
                    "Daftar file tidak boleh null.");
        }

        int fileCount = 0;
        int imageCount = 0;
        int documentCount = 0;
        long sizeTotal = 0;

        Map<String, Integer> extensions = new LinkedHashMap<>();
        Map<String, Long> sizes = new LinkedHashMap<>();

        for (FileMetadata metadata : files) {

            if (metadata == null) {
                continue;
            }

            fileCount++;

            if (metadata.isImage()) {
                imageCount++;
            }

            if (metadata.isDocument()) {
                documentCount++;
            }

            sizeTotal += metadata.getSizeBytes();

            String extension = metadata.getExtension();

            int currentCount = extensions.containsKey(extension)
                    ? extensions.get(extension)
                    : 0;

            extensions.put(extension, currentCount + 1);

            long currentSize = sizes.containsKey(extension)
                    ? sizes.get(extension)
                    : 0L;

            sizes.put(extension, currentSize + metadata.getSizeBytes());
        }

        this.totalFiles = fileCount;
        this.totalImages = imageCount;
        this.totalDocuments = documentCount;
        this.totalSizeBytes = sizeTotal;

        this.extensionCounts = Collections.unmodifiableMap(extensions);
        this.extensionSizes = Collections.unmodifiableMap(sizes);
    }

    public int getTotalFiles() {
        return totalFiles;
    }

    public int getTotalImages() {
        return totalImages;
    }

    public int getTotalDocuments() {
        return totalDocuments;
    }

    public long getTotalSizeBytes() {
        return totalSizeBytes;
    }

    public Map<String, Integer> getExtensionCounts() {
        return extensionCounts;
    }

    // Total ukuran (byte) untuk setiap ekstensi.
    public Map<String, Long> getExtensionSizes() {
        return extensionSizes;
    }
}
