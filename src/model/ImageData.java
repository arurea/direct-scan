
package src.model;

import java.awt.image.BufferedImage;
import java.io.File;

public class ImageData {

    private final File file;
    private final BufferedImage image;
    private final long perceptualHash;

    public ImageData(
            File file,
            BufferedImage image,
            long perceptualHash) {

        this.file = file;
        this.image = image;
        this.perceptualHash = perceptualHash;
    }

    public File getFile() {
        return file;
    }

    public BufferedImage getImage() {
        return image;
    }

    public long getPerceptualHash() {
        return perceptualHash;
    }
}
