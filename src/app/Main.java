package src.app;

import java.awt.BorderLayout;
import java.awt.Font;
import javax.swing.JFrame;
import javax.swing.JTabbedPane;
import javax.swing.SwingUtilities;
import src.ui.DashboardPanel;
import src.ui.DuplicatePanel;
import src.ui.SimilarPanel;

public class Main extends JFrame {

    private JTabbedPane tabbedPane;

    public Main() {
        initComponents();
    }

    private void initComponents() {

        setTitle("Direct Scan");
        setSize(1100, 760);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        tabbedPane = new JTabbedPane();
        tabbedPane.setFont(new Font("Segoe UI", Font.BOLD, 14));

        // Membuat halaman
        DuplicatePanel duplicate = new DuplicatePanel();
        SimilarPanel similar = new SimilarPanel();
        DashboardPanel dashboard = new DashboardPanel(duplicate, similar);

        // Jika file dihapus di satu tab, tab lain ikut diperbarui
        // dan dashboard diberi tahu bahwa statistiknya sudah usang.
        duplicate.setOnFilesDeleted(files -> {
            similar.pruneFiles(files);
            dashboard.markStale();
        });
        similar.setOnFilesDeleted(files -> {
            duplicate.pruneFiles(files);
            dashboard.markStale();
        });

        // Menambahkan halaman ke navigasi
        tabbedPane.addTab("Dashboard", dashboard);
        tabbedPane.addTab("Duplicate Files", duplicate);
        tabbedPane.addTab("Similar Images", similar);

        add(tabbedPane, BorderLayout.CENTER);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            new Main().setVisible(true);
        });
    }
}
