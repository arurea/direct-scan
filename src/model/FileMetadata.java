package src.model;

import java.io.File;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Menyimpan metadata dasar dari sebuah file.
 */
public class FileMetadata {

    private static final Set<String> IMAGE_EXTENSIONS = new HashSet<>(Arrays.asList(
            ".jpg", ".jpeg", ".png", ".bmp", ".gif"
    ));

    private static final Set<String> DOCUMENT_EXTENSIONS = new HashSet<>(Arrays.asList(
            ".pdf", ".doc", ".docx", ".txt", ".rtf", ".odt",
            ".xls", ".xlsx", ".csv", ".ppt", ".pptx", ".odp"
    ));

    private final File file;
    private final String name;
    private final String extension;
    private final long sizeBytes;
    private final long lastModified;

    public FileMetadata(File file) {
        if (file == null || !file.isFile()) {
            throw new IllegalArgumentException("File tidak valid.");
        }

        this.file = file;
        this.name = file.getName();
        this.extension = getFileExtension(name);
        this.sizeBytes = file.length();
        this.lastModified = file.lastModified();
    }

    private String getFileExtension(String fileName) {
        int dotIndex = fileName.lastIndexOf('.');

        if (dotIndex <= 0 || dotIndex == fileName.length() - 1) {
            return "(tanpa ekstensi)";
        }

        return fileName.substring(dotIndex).toLowerCase(Locale.ROOT);
    }

    public File getFile() {
        return file;
    }

    public String getName() {
        return name;
    }

    public String getExtension() {
        return extension;
    }

    public long getSizeBytes() {
        return sizeBytes;
    }

    public long getLastModified() {
        return lastModified;
    }

    public boolean isImage() {
        return IMAGE_EXTENSIONS.contains(extension);
    }

    public boolean isDocument() {
        return DOCUMENT_EXTENSIONS.contains(extension);
    }
}

