package src.detector.image;

import java.awt.image.BufferedImage;
import java.io.File;
import java.util.List;
import javax.imageio.ImageIO;
import src.detector.ImageHash;
import src.model.ImageData;

public class HashWorker extends Thread {

    private final List<File> files;
    private final ImageData[] results;
    private final int start;
    private final int end;

    public HashWorker(
            List<File> files,
            ImageData[] results,
            int start,
            int end) {

        this.files = files;
        this.results = results;
        this.start = start;
        this.end = end;
    }

    @Override
    public void run() {

        System.out.println(Thread.currentThread().getName() + " mulai menghitung pHash.");

        for (int i = start; i < end; i++) {

            File file = files.get(i);

            try {
                BufferedImage image = ImageIO.read(file);

                if (image != null) {
                    long pHash =
                            ImageHash.calculatePHash(image);

                    results[i] =
                            new ImageData(file, image, pHash);
                }

            } catch (Exception e) {
                System.err.println(
                        "Gagal memproses " + file.getName()
                        + ": " + e.getMessage()
                );
            }
        }

        System.out.println(Thread.currentThread().getName() + " selesai menghitung pHash.");

    }
}
