package src.ui;

import java.awt.Component;
import java.awt.Desktop;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.JOptionPane;
import javax.swing.SwingWorker;

/**
 * Menghapus file yang dipilih pengguna.
 *
 * - Jika sistem mendukung, file dipindahkan ke Recycle Bin / Trash
 *   sehingga masih bisa dikembalikan.
 * - Jika tidak didukung, file dihapus permanen (pengguna diperingatkan).
 * - Selalu ada dialog konfirmasi sebelum file dihapus.
 */
public final class FileDeleter {

    private FileDeleter() {}

    public static boolean isTrashSupported() {
        try {
            return Desktop.isDesktopSupported()
                    && Desktop.getDesktop()
                            .isSupported(Desktop.Action.MOVE_TO_TRASH);
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Meminta konfirmasi, menghapus di background, lalu memanggil
     * onFinished dengan daftar file yang benar-benar sudah hilang.
     * onFinished dipanggil di Event Dispatch Thread.
     */
    public static void confirmAndDelete(
            Component parent,
            List<File> files,
            Consumer<List<File>> onFinished) {

        if (files.isEmpty()) {
            JOptionPane.showMessageDialog(
                    parent,
                    "Belum ada file yang dipilih.",
                    "Informasi",
                    JOptionPane.INFORMATION_MESSAGE
            );
            return;
        }

        long totalBytes = 0;
        for (File file : files) {
            totalBytes += file.length();
        }

        boolean trash = isTrashSupported();

        String message = "Hapus " + files.size() + " file ("
                + FormatUtil.formatSize(totalBytes) + ")?\n\n"
                + (trash
                    ? "File akan dipindahkan ke Recycle Bin / Trash."
                    : "PERHATIAN: File akan dihapus PERMANEN "
                      + "dan tidak bisa dikembalikan.");

        Object[] options = {"Hapus", "Batal"};

        int choice = JOptionPane.showOptionDialog(
                parent,
                message,
                "Konfirmasi Hapus",
                JOptionPane.DEFAULT_OPTION,
                JOptionPane.WARNING_MESSAGE,
                null,
                options,
                options[1]
        );

        if (choice != 0) {
            return;
        }

        SwingWorker<List<File>, Void> worker =
                new SwingWorker<List<File>, Void>() {

            @Override
            protected List<File> doInBackground() {

                List<File> deleted = new ArrayList<>();

                for (File file : files) {
                    if (deleteOne(file, trash)) {
                        deleted.add(file);
                    }
                }

                return deleted;
            }

            @Override
            protected void done() {

                try {
                    List<File> deleted = get();

                    onFinished.accept(deleted);

                    int failed = files.size() - deleted.size();

                    if (failed > 0) {
                        JOptionPane.showMessageDialog(
                                parent,
                                failed + " file gagal dihapus "
                                + "(sedang dipakai atau tidak ada izin).",
                                "Sebagian Gagal",
                                JOptionPane.WARNING_MESSAGE
                        );
                    }

                } catch (Exception e) {
                    JOptionPane.showMessageDialog(
                            parent,
                            "Gagal menghapus file: " + e.getMessage(),
                            "Error",
                            JOptionPane.ERROR_MESSAGE
                    );
                }
            }
        };

        worker.execute();
    }

    // Mengembalikan true jika file sudah tidak ada setelah operasi.
    private static boolean deleteOne(File file, boolean trash) {

        // File mungkin sudah dihapus lewat tab lain.
        if (!file.exists()) {
            return true;
        }

        try {
            if (trash) {
                Desktop.getDesktop().moveToTrash(file);
            } else {
                file.delete();
            }
        } catch (Exception e) {
            System.err.println(
                    "Gagal menghapus " + file + ": " + e.getMessage()
            );
        }

        return !file.exists();
    }
}
