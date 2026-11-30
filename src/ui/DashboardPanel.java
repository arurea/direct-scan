package src.ui;

import java.awt.*;
import java.io.File;
import java.text.DecimalFormat;
import java.text.AttributedString;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.labels.StandardPieSectionLabelGenerator;
import org.jfree.chart.labels.PieSectionLabelGenerator;
import org.jfree.chart.plot.PiePlot;
import org.jfree.data.general.DefaultPieDataset;

import src.detector.duplicate.DuplicateDetectorParallel;
import src.detector.duplicate.DuplicateDetectorSerial;
import src.detector.image.ImageSimilarParallel;
import src.detector.image.ImageSimilarSerial;
import src.model.FileMetadata;
import src.model.ScanResult;
import src.model.ScanStatistics;
import src.scanner.DirectoryScannerParallel;
import src.scanner.DirectoryScannerSerial;

public class DashboardPanel extends JPanel {

    private JLabel labelFolder;
    private JButton btnScan;
    private JButton btnMulaiScan;
    private JComboBox<String> comboMetode;
    private File selectedFolder;

    // Kartu statistik
    private final JLabel valueTotalFiles = new JLabel("0");
    private final JLabel subTotalFiles = new JLabel(" ");
    private final JLabel valueTotalSize = new JLabel("0 B");
    private final JLabel subTotalSize = new JLabel(" ");
    private final JLabel valueDuplicates = new JLabel("0");
    private final JLabel subDuplicates = new JLabel(" ");
    private final JLabel valueSimilar = new JLabel("0");
    private final JLabel subSimilar = new JLabel(" ");

    // Pie chart dan tabel tipe file
    private final DefaultPieDataset pieDataset = new DefaultPieDataset();
    // Total ukuran file per kategori untuk ditampilkan pada legenda Pie Chart.
    private final Map<String, Long> pieCategorySizes = new HashMap<>();
    private DefaultTableModel tableModel;

    // Status
    private JLabel statusLabel;
    private JProgressBar progressBar;
    private String lastStatus = "Pilih folder dan klik tombol 'Scan'.";

    private final DuplicatePanel duplicatePanel;
    private final SimilarPanel similarPanel;

    public DashboardPanel(
            DuplicatePanel duplicatePanel,
            SimilarPanel similarPanel) {

        this.duplicatePanel = duplicatePanel;
        this.similarPanel = similarPanel;
        initComponents();
    }

    private void initComponents() {

        setLayout(new BorderLayout(15, 15));
        setBorder(new EmptyBorder(25, 30, 25, 30));

        JLabel title = new JLabel("Dashboard");
        title.setFont(new Font("Segoe UI", Font.BOLD, 26));

        JLabel subtitle = new JLabel(
            "Scan direktorimu, ketahui detailnya dan temukan file duplikat serta gambar yang terlihat sama:)"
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
                BorderFactory.createTitledBorder("Scan Folder"),
                new EmptyBorder(10, 15, 10, 15)
            )
        );

        // Informasi folder
        labelFolder = new JLabel("Belum ada folder yang kamu pilih, mohon pilih folder yang ingin di-scan");
        labelFolder.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        folderPanel.add(labelFolder, BorderLayout.NORTH);

        // Tombol pemilihan folder
        btnScan = new JButton("Select a folder");
        btnScan.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btnScan.setPreferredSize(new Dimension(160, 36));
        btnScan.addActionListener(e -> pilihFolder());

        // Tombol mulai scan
        btnMulaiScan = new JButton("Scan");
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

        // Kartu statistik
        JPanel statistics = new JPanel(new GridLayout(1, 4, 15, 15));

        statistics.add(createStatCard(
            "Total File", valueTotalFiles, subTotalFiles));
        statistics.add(createStatCard(
            "Total Ukuran", valueTotalSize, subTotalSize));
        statistics.add(createStatCard(
            "Hasil Scan Duplicate Files", valueDuplicates, subDuplicates));
        statistics.add(createStatCard(
            "Hasil Scan Similar Images", valueSimilar, subSimilar));

        folderPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
        statistics.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel top = new JPanel();
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.add(folderPanel);
        top.add(Box.createVerticalStrut(15));
        top.add(statistics);

        // Pie chart + tabel tipe file
        JPanel center = new JPanel(new GridLayout(1, 2, 15, 0));
        center.add(createChartPanel());
        center.add(createTablePanel());

        // Status + progress bar
        statusLabel = new JLabel(lastStatus);
        statusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 13));

        progressBar = new JProgressBar();
        progressBar.setIndeterminate(true);
        progressBar.setPreferredSize(new Dimension(180, 16));
        progressBar.setVisible(false);

        JPanel bottom = new JPanel(new BorderLayout(10, 0));
        bottom.add(statusLabel, BorderLayout.CENTER);
        bottom.add(progressBar, BorderLayout.EAST);

        JPanel content = new JPanel(new BorderLayout(15, 15));
        content.add(top, BorderLayout.NORTH);
        content.add(center, BorderLayout.CENTER);
        content.add(bottom, BorderLayout.SOUTH);

        add(header, BorderLayout.NORTH);
        add(content, BorderLayout.CENTER);
    }

    // ---------- Pie chart & tabel ----------

    private JPanel createChartPanel() {

        JFreeChart chart = ChartFactory.createPieChart(
            "Distribusi Direktori Berdasarkan Ukuran File", pieDataset, true, true, false
        );

        chart.getTitle().setFont(new Font("Segoe UI", Font.BOLD, 15));

        PiePlot plot = (PiePlot) chart.getPlot();
        plot.setBackgroundPaint(Color.WHITE);
        plot.setOutlineVisible(false);
        plot.setShadowPaint(null);
        plot.setLabelFont(new Font("Segoe UI", Font.PLAIN, 11));
        plot.setNoDataMessage("Belum ada data");

        // Label: nama kategori + persentase berdasarkan total ukuran file.
        plot.setLabelGenerator(new StandardPieSectionLabelGenerator(
            "{0} ({2})",
            new DecimalFormat("0"),
            new DecimalFormat("0.0%")
        ));

        // Legenda bagian bawah: nama kategori + total ukuran file.
        // Legenda menampilkan total ukuran file pada setiap kategori.
        plot.setLegendLabelGenerator(new PieSectionLabelGenerator() {
            @Override
            public String generateSectionLabel(
                    org.jfree.data.general.PieDataset dataset,
                    Comparable key) {
                Long size = pieCategorySizes.get(String.valueOf(key));
                return key + ": " + FormatUtil.formatSize(size == null ? 0L : size);
            }

            @Override
            public AttributedString generateAttributedSectionLabel(
                    org.jfree.data.general.PieDataset dataset,
                    Comparable key) {
                return null;
            }
        });

        ChartPanel chartPanel = new ChartPanel(chart);
        chartPanel.setPreferredSize(new Dimension(420, 300));
        chartPanel.setBorder(
            BorderFactory.createLineBorder(Color.LIGHT_GRAY)
        );

        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.add(chartPanel, BorderLayout.CENTER);
        return wrapper;
    }

    private JPanel createTablePanel() {

        tableModel = new DefaultTableModel(
            new Object[] {"Tipe", "Jumlah", "Ukuran", "Persentase"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        JTable table = new JTable(tableModel);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        table.setRowHeight(24);
        table.getTableHeader().setFont(
            new Font("Segoe UI", Font.BOLD, 13)
        );

        DefaultTableCellRenderer right = new DefaultTableCellRenderer();
        right.setHorizontalAlignment(SwingConstants.RIGHT);

        for (int i = 1; i < table.getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setCellRenderer(right);
        }

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(
            BorderFactory.createTitledBorder("Statistik File")
        );

        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.add(scroll, BorderLayout.CENTER);
        return wrapper;
    }

    private void updateStatistics(ScanStatistics stats) {

        pieDataset.clear();
        pieCategorySizes.clear();
        tableModel.setRowCount(0);

        List<Map.Entry<String, Integer>> entries =
            new ArrayList<>(stats.getExtensionCounts().entrySet());

        // Urutkan tabel berdasarkan jumlah file terbanyak.
        entries.sort((a, b) -> {
            int byCount = Integer.compare(b.getValue(), a.getValue());
            return byCount != 0 ? byCount : a.getKey().compareTo(b.getKey());
        });

        // Gabungkan ukuran ekstensi berdasarkan kategori file.
        // Nilai pada Pie Chart menggunakan total byte, bukan jumlah file.
        for (Map.Entry<String, Integer> entry : entries) {
            String category = getFileCategory(entry.getKey());
            Long extensionSize = stats.getExtensionSizes().get(entry.getKey());
            long currentSize = pieCategorySizes.containsKey(category)
                ? pieCategorySizes.get(category) : 0L;
            pieCategorySizes.put(
                category,
                currentSize + (extensionSize == null ? 0L : extensionSize)
            );
        }

        // Urutkan kategori berdasarkan total ukuran file terbesar.
        List<Map.Entry<String, Long>> categories =
            new ArrayList<>(pieCategorySizes.entrySet());
        categories.sort((a, b) -> Long.compare(b.getValue(), a.getValue()));

        for (Map.Entry<String, Long> category : categories) {
            // Ukuran 0 byte tidak memiliki bagian yang dapat digambar pada pie.
            if (category.getValue() > 0L) {
                pieDataset.setValue(category.getKey(), category.getValue());
            }
        }

        // Tabel tetap menampilkan rincian berdasarkan ekstensi file.
        int total = stats.getTotalFiles();

        for (Map.Entry<String, Integer> entry : entries) {
            String label = displayName(entry.getKey());
            int count = entry.getValue();
            long size = stats.getExtensionSizes().get(entry.getKey());
            double percentage = total == 0 ? 0 : count * 100.0 / total;

            tableModel.addRow(new Object[] {
                label,
                count,
                FormatUtil.formatSize(size),
                String.format("%.1f%%", percentage)
            });
        }
    }

    // Mengelompokkan ekstensi berdasarkan jenis file untuk Pie Chart.
    private String getFileCategory(String extension) {

        switch (extension.toLowerCase()) {
            // Gambar
            case ".jpg":
            case ".jpeg":
            case ".png":
            case ".bmp":
            case ".gif":
            case ".webp":
            case ".tif":
            case ".tiff":
            case ".svg":
            case ".ico":
                return "Gambar";

            // Dokumen dan lembar kerja
            case ".pdf":
            case ".doc":
            case ".docx":
            case ".txt":
            case ".rtf":
            case ".odt":
            case ".xls":
            case ".xlsx":
            case ".csv":
            case ".ppt":
            case ".pptx":
            case ".odp":
                return "Dokumen";

            // Video
            case ".mp4":
            case ".mkv":
            case ".avi":
            case ".mov":
            case ".wmv":
            case ".flv":
            case ".webm":
            case ".mpeg":
            case ".mpg":
                return "Video";

            // Audio
            case ".mp3":
            case ".wav":
            case ".flac":
            case ".aac":
            case ".ogg":
            case ".wma":
            case ".m4a":
                return "Audio";

            // Arsip / file kompresi
            case ".zip":
            case ".rar":
            case ".7z":
            case ".tar":
            case ".gz":
            case ".bz2":
            case ".xz":
                return "Arsip";

            // Program, library, dan script
            case ".exe":
            case ".dll":
            case ".jar":
            case ".bat":
            case ".cmd":
            case ".msi":
            case ".apk":
            case ".app":
            case ".sh":
                return "Program";

            // Font
            case ".ttf":
            case ".otf":
            case ".woff":
            case ".woff2":
                return "Font";

            default:
                return "Lainnya";
        }
    }

    // ".jpg" -> "JPG"
    private String displayName(String extension) {
        return extension.startsWith(".")
            ? extension.substring(1).toUpperCase()
            : extension;
    }

    // ---------- Pemilihan folder ----------

    private void pilihFolder() {

        JFileChooser chooser = new JFileChooser();

        chooser.setDialogTitle("Pilih Folder");
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        chooser.setAcceptAllFileFilterUsed(false);

        int result = chooser.showOpenDialog(this);

        if (result == JFileChooser.APPROVE_OPTION) {

            selectedFolder = chooser.getSelectedFile();

            labelFolder.setText(
                "Folder yang sedang dipilih: " + selectedFolder.getAbsolutePath()
            );

            labelFolder.setToolTipText(
                selectedFolder.getAbsolutePath()
            );
        }
    }

    // ---------- Proses scan ----------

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

        final File folderToScan = selectedFolder;
        final boolean parallel = getSelectedMethod().equals("Parallel");
        final String methodName = parallel ? "Parallel" : "Serial";
        final int threads = parallel
            ? Runtime.getRuntime().availableProcessors()
            : 1;

        setScanning(true);

        SwingWorker<ScanOutcome, String> worker =
            new SwingWorker<ScanOutcome, String>() {

            @Override
            protected ScanOutcome doInBackground() throws Exception {

                ScanOutcome outcome = new ScanOutcome();

                // Tahap 1: scan direktori (rekursif)
                publish("Memindai isi folder...");
                long t = System.nanoTime();

                List<FileMetadata> files = parallel
                    ? new DirectoryScannerParallel(threads)
                        .scanDirectory(folderToScan)
                    : new DirectoryScannerSerial()
                        .scanDirectory(folderToScan);

                outcome.scanMillis = elapsedMillis(t);
                outcome.statistics = new ScanStatistics(files);

                // Tahap 2: deteksi file duplikat
                publish("Mencari file duplikat...");
                t = System.nanoTime();

                outcome.duplicates = parallel
                    ? new DuplicateDetectorParallel(threads)
                        .findDuplicates(files)
                    : new DuplicateDetectorSerial()
                        .findDuplicates(files);

                outcome.duplicateMillis = elapsedMillis(t);

                // Tahap 3: deteksi gambar mirip (dari hasil scan)
                publish("Menganalisis kemiripan gambar...");
                t = System.nanoTime();

                List<File> imageFiles = new ArrayList<>();

                for (FileMetadata metadata : files) {
                    if (metadata.isImage()) {
                        imageFiles.add(metadata.getFile());
                    }
                }

                outcome.images = parallel
                    ? new ImageSimilarParallel().scanFiles(imageFiles)
                    : new ImageSimilarSerial().scanFiles(imageFiles);

                outcome.imageMillis = elapsedMillis(t);

                return outcome;
            }

            @Override
            protected void process(List<String> chunks) {
                setStatus(chunks.get(chunks.size() - 1));
            }

            @Override
            protected void done() {

                try {
                    ScanOutcome outcome = get();
                    showOutcome(outcome, methodName, threads);

                } catch (InterruptedException e) {

                    Thread.currentThread().interrupt();
                    setStatus("Pemindaian terganggu.");

                    JOptionPane.showMessageDialog(
                        DashboardPanel.this,
                        "Pemindaian terganggu.",
                        "Error",
                        JOptionPane.ERROR_MESSAGE
                    );

                } catch (ExecutionException e) {

                    Throwable cause = e.getCause();
                    String message = cause != null
                        ? cause.getMessage()
                        : e.getMessage();

                    setStatus("Pemindaian gagal.");

                    JOptionPane.showMessageDialog(
                        DashboardPanel.this,
                        "Gagal melakukan pemindaian:\n" + message,
                        "Error",
                        JOptionPane.ERROR_MESSAGE
                    );

                } finally {
                    setScanning(false);
                }
            }
        };

        worker.execute();
    }

    private void showOutcome(
            ScanOutcome outcome, String methodName, int threads) {

        ScanStatistics stats = outcome.statistics;

        // Kartu statistik
        valueTotalFiles.setText(String.valueOf(stats.getTotalFiles()));
        subTotalFiles.setText(
            stats.getTotalImages() + " gambar, "
            + stats.getTotalDocuments() + " dokumen"
        );

        valueTotalSize.setText(
            FormatUtil.formatSize(stats.getTotalSizeBytes())
        );
        subTotalSize.setText(
            stats.getExtensionCounts().size() + " tipe file"
        );

        int duplicateFiles = 0;
        long wasted = 0;

        for (List<FileMetadata> group : outcome.duplicates) {
            duplicateFiles += group.size();
            wasted += group.get(0).getSizeBytes() * (group.size() - 1);
        }

        valueDuplicates.setText(String.valueOf(outcome.duplicates.size()));
        subDuplicates.setText(
            duplicateFiles + " file, dengan ukuran "
            + FormatUtil.formatSize(wasted)
        );

        int similarGroups = outcome.images.getSimilarGroups().size();
        int similarFiles = 0;

        for (List<?> group : outcome.images.getSimilarGroups()) {
            similarFiles += group.size();
        }

        valueSimilar.setText(String.valueOf(similarGroups));
        subSimilar.setText(similarFiles + " gambar");

        // Pie chart + tabel
        updateStatistics(stats);

        // Kirim hasil ke tab lain
        duplicatePanel.setResult(
            outcome.duplicates, methodName, threads,
            outcome.duplicateMillis
        );
        similarPanel.setScanResult(outcome.images, methodName);

        long total = outcome.scanMillis
            + outcome.duplicateMillis
            + outcome.imageMillis;

        setStatus(
            "Selesai  |  Metode yang digunakan: " + methodName
            + (methodName.equals("Parallel")
                ? " (" + threads + " thread)"
                : "")
            + "  |  Waktu Scan: " + outcome.scanMillis + " ms"
            + "  |  Waktu cek duplikasi file: " + outcome.duplicateMillis + " ms"
            + "  |  Waktu cek similarity (image): " + outcome.imageMillis + " ms"
            + "  |  Total waktu proses: " + total + " ms"
        );
    }

    // Dipanggil saat pengguna menghapus file dari tab lain.
    public void markStale() {
        statusLabel.setText(
            lastStatus
            + "   |  DISCLAIMER: ada file yang telah dihapus, scan ulang untuk "
            + "mengupdate statistik."
        );
    }

    private void setStatus(String text) {
        lastStatus = text;
        statusLabel.setText(text);
    }

    private void setScanning(boolean scanning) {
        btnMulaiScan.setEnabled(!scanning);
        btnScan.setEnabled(!scanning);
        comboMetode.setEnabled(!scanning);
        btnMulaiScan.setText(scanning ? "SCANNING..." : "Scan");
        progressBar.setVisible(scanning);
    }

    private static long elapsedMillis(long startNanos) {
        return (System.nanoTime() - startNanos) / 1_000_000;
    }

    public String getSelectedMethod() {
        return comboMetode.getSelectedItem().toString();
    }

    public File getSelectedFolder() {
        return selectedFolder;
    }

    private JPanel createStatCard(
            String title, JLabel valueLabel, JLabel subLabel) {

        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));

        card.setBorder(
            BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Color.LIGHT_GRAY),
                new EmptyBorder(12, 15, 12, 15)
            )
        );

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(
            new Font("Segoe UI", Font.PLAIN, 14)
        );

        valueLabel.setFont(
            new Font("Segoe UI", Font.BOLD, 26)
        );

        subLabel.setFont(
            new Font("Segoe UI", Font.PLAIN, 12)
        );
        subLabel.setForeground(Color.GRAY);

        card.add(titleLabel);
        card.add(Box.createVerticalStrut(6));
        card.add(valueLabel);
        card.add(Box.createVerticalStrut(4));
        card.add(subLabel);

        return card;
    }

    // Menampung seluruh hasil satu kali proses scan.
    private static class ScanOutcome {
        ScanStatistics statistics;
        List<List<FileMetadata>> duplicates;
        ScanResult images;
        long scanMillis;
        long duplicateMillis;
        long imageMillis;
    }
}
