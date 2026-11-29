package src.scanner;

import java.io.File;
import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.List;

import src.model.FileMetadata;

/**
 * Melakukan scanning seluruh file dalam direktori
 * secara serial dan rekursif.
 */
public class DirectoryScannerSerial {

    public List<FileMetadata> scanDirectory(File folder)
            throws IOException {

        if (folder == null || !folder.exists() || !folder.isDirectory()) {
            throw new IllegalArgumentException(
                    "Folder yang dipilih tidak valid."
            );
        }

        List<FileMetadata> files = new ArrayList<>();

        Path rootPath = folder.toPath();

        Files.walkFileTree(rootPath, new SimpleFileVisitor<Path>() {

            @Override
            public FileVisitResult visitFile(
                    Path filePath,
                    BasicFileAttributes attributes) {

                if (attributes.isRegularFile()) {
                    files.add(new FileMetadata(filePath.toFile()));
                }

                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFileFailed(
                    Path file,
                    IOException exception) {

                System.err.println(
                        "Tidak dapat mengakses: " + file
                );

                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult postVisitDirectory(
                    Path directory,
                    IOException exception) {

                if (exception != null) {
                    System.err.println(
                            "Gagal membaca folder: " + directory
                    );
                }

                return FileVisitResult.CONTINUE;
            }
        });

        return files;
    }
}
