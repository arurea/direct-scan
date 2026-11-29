package src.detector;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.Arrays;

public final class ImageHash {
    private static final int SIZE = 32;
    private static final int DCT_SIZE = 8;

    private ImageHash() {}

    public static long calculatePHash(BufferedImage source) {
        BufferedImage gray = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_BYTE_GRAY);
        Graphics2D g = gray.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(source, 0, 0, SIZE, SIZE, null);
        g.dispose();

        double[][] pixels = new double[SIZE][SIZE];
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                pixels[y][x] = gray.getRaster().getSample(x, y, 0);
            }
        }

        double[][] dct = new double[DCT_SIZE][DCT_SIZE];
        for (int u = 0; u < DCT_SIZE; u++) {
            for (int v = 0; v < DCT_SIZE; v++) {
                double sum = 0.0;
                for (int x = 0; x < SIZE; x++) {
                    for (int y = 0; y < SIZE; y++) {
                        sum += pixels[x][y]
                                * Math.cos(((2 * x + 1) * u * Math.PI) / (2.0 * SIZE))
                                * Math.cos(((2 * y + 1) * v * Math.PI) / (2.0 * SIZE));
                    }
                }
                double cu = (u == 0) ? Math.sqrt(1.0 / SIZE) : Math.sqrt(2.0 / SIZE);
                double cv = (v == 0) ? Math.sqrt(1.0 / SIZE) : Math.sqrt(2.0 / SIZE);
                dct[u][v] = cu * cv * sum;
            }
        }

        double[] values = new double[DCT_SIZE * DCT_SIZE];
        int index = 0;
        for (int u = 0; u < DCT_SIZE; u++) {
            for (int v = 0; v < DCT_SIZE; v++) {
                values[index++] = dct[u][v];
            }
        }

        double[] medianValues = Arrays.copyOfRange(values, 1, values.length);
        Arrays.sort(medianValues);
        double median = medianValues[medianValues.length / 2];

        long hash = 0L;
        for (int i = 0; i < values.length; i++) {
            if (values[i] > median) hash |= (1L << i);
        }
        return hash;
    }

    public static int hammingDistance(long first, long second) {
        return Long.bitCount(first ^ second);
    }


}
