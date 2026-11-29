package src.scanner;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import src.model.FileMetadata;

/**
 * Melakukan scanning direktori secara paralel
 * menggunakan beberapa Thread biasa.
 *
 * Cara kerja:
 * - Semua folder yang menunggu diproses disimpan dalam satu antrian bersama.
 * - Setiap worker mengambil satu folder, membaca isinya, lalu memasukkan
 *   subfolder yang ditemukan kembali ke antrian.
 * - Counter "unfinished" menghitung folder yang belum selesai diproses.
 *   Jika counter = 0 dan antrian kosong, berarti seluruh pohon folder selesai.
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

        LinkedBlockingQueue<File> pendingFolders =
                new LinkedBlockingQueue<>();

        ConcurrentLinkedQueue<FileMetadata> results =
                new ConcurrentLinkedQueue<>();

        // Folder root dihitung sebagai 1 pekerjaan yang belum selesai.
        AtomicInteger unfinished = new AtomicInteger(1);
        pendingFolders.add(folder);

        ScanWorker[] workers = new ScanWorker[threadCount];

        for (int i = 0; i < threadCount; i++) {
            workers[i] = new ScanWorker(
                    pendingFolders, unfinished, results
            );
            workers[i].start();
        }

        try {
            for (ScanWorker worker : workers) {
                worker.join();
            }
        } catch (InterruptedException e) {
            for (ScanWorker worker : workers) {
                worker.interrupt();
            }
            Thread.currentThread().interrupt();
            throw new IOException("Proses scanning terganggu.", e);
        }

        List<FileMetadata> list = new ArrayList<>(results);

        // Urutan hasil antar-thread tidak pasti, jadi diurutkan
        // agar hasilnya stabil dan mudah dibandingkan dengan versi serial.
        list.sort(Comparator.comparing(
                (FileMetadata m) -> m.getFile().getPath()
        ));

        return list;
    }

    /**
     * Worker yang mengambil folder dari antrian bersama
     * dan memprosesnya sampai seluruh pekerjaan selesai.
     */
    private static class ScanWorker extends Thread {

        private final LinkedBlockingQueue<File> pendingFolders;
        private final AtomicInteger unfinished;
        private final ConcurrentLinkedQueue<FileMetadata> results;

        ScanWorker(
                LinkedBlockingQueue<File> pendingFolders,
                AtomicInteger unfinished,
                ConcurrentLinkedQueue<FileMetadata> results) {

            this.pendingFolders = pendingFolders;
            this.unfinished = unfinished;
            this.results = results;
        }

        @Override
        public void run() {

            System.out.println(Thread.currentThread().getName() + " mulai melakukan scanning folder.");

            while (true) {

                File folder;

                try {
                    folder = pendingFolders.poll(
                            20, TimeUnit.MILLISECONDS
                    );
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }

                if (folder == null) {
                    // Antrian kosong. Selesai hanya jika tidak ada
                    // worker lain yang masih memproses folder.
                    if (unfinished.get() == 0) {
                        return;
                    }
                    continue;
                }

                try {
                    scanOneFolder(folder);
                } finally {
                    unfinished.decrementAndGet();
                }
            }
        }

        private void scanOneFolder(File directory) {

            File[] contents = directory.listFiles();

            if (contents == null) {
                System.err.println(
                        "Tidak dapat mengakses: " + directory
                );
                return;
            }

            for (File item : contents) {

                if (Files.isRegularFile(
                        item.toPath(), LinkOption.NOFOLLOW_LINKS)) {

                    try {
                        results.add(new FileMetadata(item));
                    } catch (IllegalArgumentException e) {
                        // File hilang/berubah saat proses scanning.
                        System.err.println(
                                "File dilewati: " + item
                        );
                    }

                } else if (Files.isDirectory(
                        item.toPath(), LinkOption.NOFOLLOW_LINKS)) {

                    // Naikkan counter SEBELUM folder induk dinyatakan
                    // selesai, supaya counter tidak turun ke 0 terlalu cepat.
                    unfinished.incrementAndGet();
                    pendingFolders.add(item);
                }
            }
        }
    }
}
