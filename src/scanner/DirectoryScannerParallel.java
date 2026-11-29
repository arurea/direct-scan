package src.scanner;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import src.model.FileMetadata;

public class DirectoryScannerParallel {

    private final int threadCount;

    public DirectoryScannerParallel(int threadCount) {
        if (threadCount < 1) {
            throw new IllegalArgumentException(
                    "Jumlah thread minimal 1."
            );
        }

        this.threadCount = threadCount;
    }

    public List<FileMetadata> scanDirectory(File folder)
            throws IOException {

        if (folder == null || !folder.exists()
                || !folder.isDirectory()) {
            throw new IllegalArgumentException(
                    "Folder yang dipilih tidak valid."
            );
        }

        List<Callable<List<FileMetadata>>> tasks =
                new ArrayList<>();

        File[] subFolders = folder.listFiles(File::isDirectory);
        File[] rootFiles = folder.listFiles(File::isFile);

        if (rootFiles != null) {
            for (File file : rootFiles) {
                tasks.add(() -> {
                    List<FileMetadata> result = new ArrayList<>();
                    result.add(new FileMetadata(file));
                    return result;
                });
            }
        }

        if (subFolders != null) {
            for (File subFolder : subFolders) {
                tasks.add(() -> {
                    DirectoryScannerSerial scanner =
                            new DirectoryScannerSerial();

                    return scanner.scanDirectory(subFolder);
                });
            }
        }

        ExecutorService executor =
                Executors.newFixedThreadPool(threadCount);

        List<FileMetadata> allFiles = new ArrayList<>();

        try {
            List<Future<List<FileMetadata>>> results =
                    executor.invokeAll(tasks);

            for (Future<List<FileMetadata>> result : results) {
                allFiles.addAll(result.get());
            }

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException(
                    "Proses scanning terganggu.", e
            );

        } catch (java.util.concurrent.ExecutionException e) {
            throw new IOException(
                    "Terjadi kesalahan saat scanning.", e
            );

        } finally {
            executor.shutdown();
        }

        return allFiles;
    }
}
