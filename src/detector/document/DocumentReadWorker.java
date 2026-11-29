package src.detector.document;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import src.model.DocumentData;
import src.model.FileMetadata;

/**
 * Thread yang membaca file TXT dan mengubahnya menjadi DocumentData.
 * Hasil ditulis ke array pada indeks yang sama dengan daftar file,
 * sehingga urutan hasil sama dengan versi serial.
 */
public class DocumentReadWorker extends Thread {

    private final List<FileMetadata> files;
    private final DocumentData[] results;
    private final AtomicInteger nextIndex;

    public DocumentReadWorker(
            List<FileMetadata> files,
            DocumentData[] results,
            AtomicInteger nextIndex) {

        this.files = files;
        this.results = results;
        this.nextIndex = nextIndex;
    }

    @Override
    public void run() {

        while (true) {

            int index = nextIndex.getAndIncrement();

            if (index >= files.size()) {
                return;
            }

            FileMetadata metadata = files.get(index);

            try {
                String content = Files.readString(
                        metadata.getFile().toPath(),
                        StandardCharsets.UTF_8
                );

                results[index] = new DocumentData(
                        metadata.getFile(), content
                );

            } catch (Exception e) {
                System.err.println(
                        "Gagal membaca "
                        + metadata.getName() + ": "
                        + e.getMessage()
                );
            }
        }
    }
}
