package src.scanner;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.util.List;
import java.util.ArrayList;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Phaser;

import src.model.FileMetadata;

/**
 * Melakukan scanning direktori secara paralel
 * menggunakan beberapa thread.
 */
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

        ExecutorService executor =
                Executors.newFixedThreadPool(threadCount);

        ConcurrentLinkedQueue<FileMetadata> results =
                new ConcurrentLinkedQueue<>();

        Phaser phaser = new Phaser(1);

        try {
            submitDirectory(folder, executor, phaser, results);

            // Menunggu seluruh pekerjaan selesai.
            phaser.arriveAndAwaitAdvance();

        } finally {
            executor.shutdown();
        }

        return new ArrayList<>(results);
    }

    private void submitDirectory(
            File directory,
            ExecutorService executor,
            Phaser phaser,
            ConcurrentLinkedQueue<FileMetadata> results) {

        phaser.register();

        executor.submit(() -> {

            try {
                File[] contents = directory.listFiles();

                if (contents == null) {
                    System.err.println(
                            "Tidak dapat mengakses: " + directory
                    );
                    return;
                }

                for (File item : contents) {

                    if (Files.isRegularFile(
                            item.toPath(),
                            LinkOption.NOFOLLOW_LINKS)) {

                        results.add(new FileMetadata(item));

                    } else if (Files.isDirectory(
                            item.toPath(),
                            LinkOption.NOFOLLOW_LINKS)) {

                        submitDirectory(
                                item,
                                executor,
                                phaser,
                                results
                        );
                    }
                }

            } finally {
                phaser.arriveAndDeregister();
            }
        });
    }
}
