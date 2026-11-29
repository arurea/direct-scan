package src.ui;

import java.awt.*;
import java.io.File;
import java.util.concurrent.ExecutionException;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

import src.detector.image.ImageSimilarSerial;
import src.detector.image.ImageSimilarParallel;
import src.model.ScanResult;

public class DashboardPanel extends JPanel {

    private JLabel labelFolder;
    private JButton btnScan;
    private JButton btnMulaiScan;
    private JComboBox<String> comboMetode;
    private File selectedFolder;

    private final SimilarPanel similarPanel;
    private final JTabbedPane tabbedPane;

    public DashboardPanel(SimilarPanel similarPanel, JTabbedPane tabbedPane) {
        this.similarPanel = similarPanel;
        this.tabbedPane = tabbedPane;
        initComponents();
    }

    private void initComponents() {

        setLayout(new BorderLayout(15, 15));
        setBorder(new EmptyBorder(25, 30, 25, 30));

        JLabel title = new JLabel("Dashboard");
        title.setFont(new Font("Segoe UI", Font.BOLD, 26));

        JLabel subtitle = new JLabel(
            "Analisis file dan temukan file duplikat maupun serupa."
        );

        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 14));

        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.add(title);
        header.add(Box.createVerticalStrut(5));
        header.add(subtitle);

        // Panel pemilihan folder
        JPanel folderPanel = new JPanel(new BorderLayout(12, 14));
        folderPanel.setBorder(
            BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder("Pemindaian Folder"),
                new EmptyBorder(15, 15, 15, 15)
            )
        );

        // Informasi folder
        labelFolder = new JLabel("Belum ada folder dipilih");
        labelFolder.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        folderPanel.add(labelFolder, BorderLayout.NORTH);

        // Tombol pemilihan folder
        btnScan = new JButton("PILIH FOLDER");
        btnScan.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnScan.setPreferredSize(new Dimension(160, 36));
        btnScan.addActionListener(e -> pilihFolder());

        // Tombol mulai scan
        btnMulaiScan = new JButton("MULAI SCAN");
        btnMulaiScan.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnMulaiScan.setPreferredSize(new Dimension(160, 36));
        btnMulaiScan.addActionListener(e -> mulaiScan());

        // Panel tombol
        JPanel buttonPanel = new JPanel(
            new FlowLayout(FlowLayout.LEFT, 10, 0)
        );

        buttonPanel.add(btnScan);
        buttonPanel.add(btnMulaiScan);

        // Pilihan metode
        comboMetode = new JComboBox<>(new String[] {"Serial", "Parallel"});
        comboMetode.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        comboMetode.setSelectedItem("Serial");
        comboMetode.setPreferredSize(new Dimension(120, 36));

        JLabel labelMetode = new JLabel("Metode:");
        labelMetode.setFont(new Font("Segoe UI", Font.PLAIN, 13));

        JPanel methodPanel = new JPanel(
            new FlowLayout(FlowLayout.RIGHT, 8, 0)
        );

        methodPanel.add(labelMetode);
        methodPanel.add(comboMetode);

        // Menggabungkan tombol dan pilihan metode
        JPanel actionPanel = new JPanel(new BorderLayout());
        actionPanel.add(buttonPanel, BorderLayout.WEST);
        actionPanel.add(methodPanel, BorderLayout.EAST);

        folderPanel.add(actionPanel, BorderLayout.SOUTH);

        // Panel statistik sementara
        JPanel statistics = new JPanel(new GridLayout(1, 3, 15, 15));

        statistics.add(createStatCard("Total File", "0"));
        statistics.add(createStatCard("File Duplikat", "0"));
        statistics.add(createStatCard("File Similar", "0"));

        JPanel content = new JPanel(new BorderLayout(15, 20));
        content.add(folderPanel, BorderLayout.NORTH);
        content.add(statistics, BorderLayout.CENTER);

        add(header, BorderLayout.NORTH);
        add(content, BorderLayout.CENTER);
    }

    // Memilih folder
    private void pilihFolder() {

        JFileChooser chooser = new JFileChooser();

        chooser.setDialogTitle("Pilih Folder untuk Pemindaian");
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        chooser.setAcceptAllFileFilterUsed(false);

        int result = chooser.showOpenDialog(this);

        if (result == JFileChooser.APPROVE_OPTION) {

            selectedFolder = chooser.getSelectedFile();

            labelFolder.setText(
                "Folder dipilih: " + selectedFolder.getAbsolutePath()
            );

            labelFolder.setToolTipText(
                selectedFolder.getAbsolutePath()
            );
        }
    }

    // Memulai pemindaian
    private void mulaiScan() {

        if (selectedFolder == null) {
            JOptionPane.showMessageDialog(
                this,
                "Silakan pilih folder terlebih dahulu.",
                "Peringatan",
                JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        String metode = getSelectedMethod();

        if (metode.equals("Serial")) {
            scanImageSerial();
        } else {
            scanImageParallel();
        }
    }

    // Proses Image Similar Parallel
    private void scanImageParallel() {

        btnMulaiScan.setEnabled(false);
        btnScan.setEnabled(false);
        comboMetode.setEnabled(false);
        btnMulaiScan.setText("MEMINDAI...");

        File folderToScan = selectedFolder;

        SwingWorker<ScanResult, Void> worker =
            new SwingWorker<ScanResult, Void>() {

            @Override
            protected ScanResult doInBackground() throws Exception {
                ImageSimilarParallel detector = new ImageSimilarParallel();
                return detector.scanFolder(folderToScan);
            }

            @Override
            protected void done() {

                try {
                    ScanResult result = get();

                    // Kirim hasil parallel ke halaman File Similar
                    similarPanel.setScanResult(result, "Parallel");

                    // Pindah otomatis ke tab File Similar
                    tabbedPane.setSelectedComponent(similarPanel);

                } catch (InterruptedException e) {

                    Thread.currentThread().interrupt();

                    JOptionPane.showMessageDialog(
                        DashboardPanel.this,
                        "Pemindaian terganggu.",
                        "Error",
                        JOptionPane.ERROR_MESSAGE
                    );

                } catch (ExecutionException e) {

                    Throwable cause = e.getCause();

                    JOptionPane.showMessageDialog(
                        DashboardPanel.this,
                        "Gagal melakukan pemindaian:\n"
                        + (cause != null ? cause.getMessage() : e.getMessage()),
                        "Error",
                        JOptionPane.ERROR_MESSAGE
                    );

                } finally {
                    btnMulaiScan.setEnabled(true);
                    btnScan.setEnabled(true);
                    comboMetode.setEnabled(true);
                    btnMulaiScan.setText("MULAI SCAN");
                }
            }
        };

        worker.execute();
    }

    // Proses Image Similar Serial
    private void scanImageSerial() {

        btnMulaiScan.setEnabled(false);
        btnScan.setEnabled(false);
        comboMetode.setEnabled(false);
        btnMulaiScan.setText("MEMINDAI...");

        File folderToScan = selectedFolder;

        SwingWorker<ScanResult, Void> worker =
            new SwingWorker<ScanResult, Void>() {

            @Override
            protected ScanResult doInBackground() {
                ImageSimilarSerial detector = new ImageSimilarSerial();
                return detector.scanFolder(folderToScan);
            }

            @Override
            protected void done() {

                try {
                    ScanResult result = get();

                    // Kirim hasil ke halaman File Similar
                    similarPanel.setScanResult(result, "Serial");

                    // Pindah otomatis ke tab File Similar
                    tabbedPane.setSelectedComponent(similarPanel);

                } catch (InterruptedException e) {

                    Thread.currentThread().interrupt();

                    JOptionPane.showMessageDialog(
                        DashboardPanel.this,
                        "Pemindaian terganggu.",
                        "Error",
                        JOptionPane.ERROR_MESSAGE
                    );

                } catch (ExecutionException e) {

                    Throwable cause = e.getCause();

                    JOptionPane.showMessageDialog(
                        DashboardPanel.this,
                        "Gagal melakukan pemindaian:\n"
                        + (cause != null ? cause.getMessage() : e.getMessage()),
                        "Error",
                        JOptionPane.ERROR_MESSAGE
                    );

                } finally {
                    btnMulaiScan.setEnabled(true);
                    btnScan.setEnabled(true);
                    comboMetode.setEnabled(true);
                    btnMulaiScan.setText("MULAI SCAN");
                }
            }
        };

        worker.execute();
    }

    public String getSelectedMethod() {
        return comboMetode.getSelectedItem().toString();
    }

    public File getSelectedFolder() {
        return selectedFolder;
    }

    private JPanel createStatCard(String title, String value) {

        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));

        card.setBorder(
            BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Color.LIGHT_GRAY),
                new EmptyBorder(15, 15, 15, 15)
            )
        );

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(
            new Font("Segoe UI", Font.PLAIN, 14)
        );

        JLabel valueLabel = new JLabel(value);
        valueLabel.setFont(
            new Font("Segoe UI", Font.BOLD, 28)
        );

        card.add(titleLabel);
        card.add(Box.createVerticalStrut(10));
        card.add(valueLabel);

        return card;
    }
}
