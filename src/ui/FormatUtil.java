package src.ui;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Fungsi bantu untuk menampilkan ukuran file dan tanggal.
 */
public final class FormatUtil {

    private FormatUtil() {}

    public static String formatSize(long bytes) {

        if (bytes < 1024) {
            return bytes + " B";
        }

        String[] units = {"KB", "MB", "GB", "TB"};
        double value = bytes;
        int unit = -1;

        do {
            value /= 1024.0;
            unit++;
        } while (value >= 1024.0 && unit < units.length - 1);

        return String.format(Locale.ROOT, "%.1f %s", value, units[unit]);
    }

    public static String formatDate(long millis) {
        return new SimpleDateFormat("dd MMM yyyy HH:mm")
                .format(new Date(millis));
    }
}
