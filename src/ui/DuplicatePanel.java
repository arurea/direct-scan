package src.ui;

import java.awt.*;
import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

import src.model.FileMetadata;

public class DuplicatePanel extends JPanel {

    private final JPanel resultsPanel;
    private final JLabel summaryLabel;
    private final JLabel selectionLabel;
    private final JButton btnAutoSelect;
    private final JButton btnClearSelection;
    private final JButton btnDelete;

    // Data kelompok duplikat saat ini (salinan milik panel ini).
    private final List<List<FileMetadata>> groups = new ArrayList<>();

    // Checkbox untuk setiap file; indeksnya sejajar dengan 'groups'.
    private final List<List<JCheckBox>> checkBoxes = new ArrayList<>();

    private boolean hasResult = false;
    private String method = "";
    private int threadCount = 1;
    private long executionMillis = 0;

    private int deletedCount = 0;
    private long deletedBytes = 0;

    private Consumer<List<File>> onFilesDeleted;

    public DuplicatePanel() {

        setLayout(new BorderLayout(15, 15));
        setBorder(new EmptyBorder(25, 30, 25, 30));

        JLabel title = new JLabel("File Duplikat");
        title.setFont(new Font("Segoe UI", Font.BOLD, 26));

        JLabel description = new JLabel(
            "Daftar file yang teridentifikasi sebagai duplikat."
        );
        description.setFont(new Font("Segoe UI", Font.PLAIN, 14));

        summaryLabel = new JLabel("Belum ada hasil pemindaian.");
        summaryLabel.setFont(new Font("Segoe UI", Font.PLAIN, 13));

        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.add(title);
        header.add(Box.createVerticalStrut(5));
        header.add(description);
        header.add(Box.createVerticalStrut(10));
        header.add(summaryLabel);

        // Toolbar aksi hapus
        btnAutoSelect = new JButton("Pilih Otomatis");
        btnAutoSelect.setToolTipText(
            "Pilih semua file kecuali file pertama di setiap kelompok"
        );
        btnAutoSelect.addActionListener(e -> autoSelect());

        btnClearSelection = new JButton("Batal Pilih");
        btnClearSelection.addActionListener(e -> clearSelection());

        btnDelete = new JButton("Hapus Terpilih");
        btnDelete.addActionListener(e -> deleteSelected());

        selectionLabel = new JLabel("Dipilih: 0 file");
        selectionLabel.setFont(new Font("Segoe UI", Font.PLAIN, 13));

        JPanel toolbar = new JPanel(
            new FlowLayout(FlowLayout.LEFT, 10, 0)
        );
        toolbar.add(btnAutoSelect);
        toolbar.add(btnClearSelection);
        toolbar.add(btnDelete);
        toolbar.add(selectionLabel);

        header.add(Box.createVerticalStrut(10));
        toolbar.setAlignmentX(Component.LEFT_ALIGNMENT);
        header.add(toolbar);

        resultsPanel = new JPanel();
        resultsPanel.setLayout(
            new BoxLayout(resultsPanel, BoxLayout.Y_AXIS)
        );

        JScrollPane scrollPane = new JScrollPane(resultsPanel);
        scrollPane.setBorder(null);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);

        add(header, BorderLayout.NORTH);
        add(scrollPane, BorderLayout.CENTER);

        render();
    }

    // Dipanggil dashboard setelah ada file yang dihapus.
    public void setOnFilesDeleted(Consumer<List<File>> listener) {
        this.onFilesDeleted = listener;
    }

    // Menampilkan hasil deteksi duplikat.
    public void setResult(
            List<List<FileMetadata>> result,
            String method,
            int threadCount,
            long executionMillis) {

        groups.clear();

        if (result != null) {
            for (List<FileMetadata> group : result) {
                groups.add(new ArrayList<>(group));
            }
        }

        this.hasResult = result != null;
        this.method = method;
        this.threadCount = threadCount;
        this.executionMillis = executionMillis;
        this.deletedCount = 0;
        this.deletedBytes = 0;

        render();
    }

    // ---------- Tampilan ----------

    private void render() {

        resultsPanel.removeAll();
        checkBoxes.clear();

        if (groups.isEmpty()) {
            showEmptyMessage(
                hasResult
                    ? "Tidak ditemukan file duplikat."
                    : "Belum ada hasil pemindaian."
            );
        } else {
            for (int i = 0; i < groups.size(); i++) {
                resultsPanel.add(createGroupPanel(i, groups.get(i)));
                resultsPanel.add(Box.createVerticalStrut(15));
            }
        }

        updateSummary();
        updateSelectionState();

        resultsPanel.revalidate();
        resultsPanel.repaint();
    }

    private JPanel createGroupPanel(
            int index, List<FileMetadata> group) {

        long fileSize = group.get(0).getSizeBytes();
        long wasted = fileSize * (group.size() - 1);

        JPanel groupPanel = new JPanel(new BorderLayout(10, 10));
        groupPanel.setBorder(
            BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(210, 210, 210)),
                new EmptyBorder(12, 12, 12, 12)
            )
        );
        groupPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel groupTitle = new JLabel(
            "Kelompok " + (index + 1) + "  —  " + group.size()
            + " file @ " + FormatUtil.formatSize(fileSize)
            + "  (potensi hemat " + FormatUtil.formatSize(wasted) + ")"
        );
        groupTitle.setFont(new Font("Segoe UI", Font.BOLD, 15));

        JPanel rows = new JPanel();
        rows.setLayout(new BoxLayout(rows, BoxLayout.Y_AXIS));

        List<JCheckBox> boxes = new ArrayList<>();

        for (FileMetadata metadata : group) {

            JCheckBox box = new JCheckBox(
                metadata.getFile().getAbsolutePath()
            );
            box.setToolTipText(metadata.getFile().getAbsolutePath());
            box.setFont(new Font("Segoe UI", Font.PLAIN, 13));
            box.addActionListener(e -> updateSelectionState());
            boxes.add(box);

            JLabel info = new JLabel(
                "Diubah: "
                + FormatUtil.formatDate(metadata.getLastModified())
            );
            info.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            info.setForeground(Color.GRAY);

            JPanel row = new JPanel(new BorderLayout(10, 0));
            row.add(box, BorderLayout.CENTER);
            row.add(info, BorderLayout.EAST);
            row.setAlignmentX(Component.LEFT_ALIGNMENT);
            row.setMaximumSize(new Dimension(
                Integer.MAX_VALUE, row.getPreferredSize().height + 6
            ));

            rows.add(row);
        }

        checkBoxes.add(boxes);

        groupPanel.add(groupTitle, BorderLayout.NORTH);
        groupPanel.add(rows, BorderLayout.CENTER);

        // Tinggi kelompok mengikuti isinya (tidak diregangkan BoxLayout).
        groupPanel.setMaximumSize(new Dimension(
            Integer.MAX_VALUE, groupPanel.getPreferredSize().height
        ));

        return groupPanel;
    }

    private void showEmptyMessage(String message) {

        JLabel empty = new JLabel(message, SwingConstants.CENTER);
        empty.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        empty.setAlignmentX(Component.CENTER_ALIGNMENT);

        resultsPanel.add(Box.createVerticalGlue());
        resultsPanel.add(empty);
        resultsPanel.add(Box.createVerticalGlue());
    }

    private void updateSummary() {

        if (!hasResult) {
            summaryLabel.setText("Belum ada hasil pemindaian.");
            return;
        }

        int totalFiles = 0;
        long wasted = 0;

        for (List<FileMetadata> group : groups) {
            totalFiles += group.size();
            wasted += group.get(0).getSizeBytes() * (group.size() - 1);
        }

        String text = "Kelompok duplikat: " + groups.size()
            + "  |  Total file: " + totalFiles
            + "  |  Potensi hemat: " + FormatUtil.formatSize(wasted)
            + "  |  Metode: " + method
            + (method.equals("Parallel")
                ? "  |  Thread: " + threadCount
                : "")
            + "  |  Waktu: " + executionMillis + " ms";

        if (deletedCount > 0) {
            text += "  |  Dihapus: " + deletedCount + " file ("
                + FormatUtil.formatSize(deletedBytes) + ")";
        }

        summaryLabel.setText(text);
    }

    private void updateSelectionState() {

        int count = 0;
        long bytes = 0;

        for (int i = 0; i < checkBoxes.size(); i++) {
            for (int j = 0; j < checkBoxes.get(i).size(); j++) {
                if (checkBoxes.get(i).get(j).isSelected()) {
                    count++;
                    bytes += groups.get(i).get(j).getSizeBytes();
                }
            }
        }

        selectionLabel.setText(
            "Dipilih: " + count + " file ("
            + FormatUtil.formatSize(bytes) + ")"
        );

        boolean hasData = !groups.isEmpty();
        btnAutoSelect.setEnabled(hasData);
        btnClearSelection.setEnabled(hasData);
        btnDelete.setEnabled(count > 0);
    }

    // ---------- Aksi ----------

    // Pertahankan file pertama di tiap kelompok, pilih sisanya.
    private void autoSelect() {

        for (List<JCheckBox> boxes : checkBoxes) {
            for (int j = 0; j < boxes.size(); j++) {
                boxes.get(j).setSelected(j > 0);
            }
        }

        updateSelectionState();
    }

    private void clearSelection() {

        for (List<JCheckBox> boxes : checkBoxes) {
            for (JCheckBox box : boxes) {
                box.setSelected(false);
            }
        }

        updateSelectionState();
    }

    private void deleteSelected() {

        List<File> toDelete = new ArrayList<>();

        for (int i = 0; i < checkBoxes.size(); i++) {

            List<JCheckBox> boxes = checkBoxes.get(i);
            int selectedInGroup = 0;

            for (int j = 0; j < boxes.size(); j++) {
                if (boxes.get(j).isSelected()) {
                    selectedInGroup++;
                    toDelete.add(groups.get(i).get(j).getFile());
                }
            }

            // Jangan sampai semua salinan dalam satu kelompok terhapus.
            if (selectedInGroup == boxes.size()) {
                JOptionPane.showMessageDialog(
                    this,
                    "Kelompok " + (i + 1) + ": semua file terpilih.\n"
                    + "Sisakan minimal satu file di setiap kelompok.",
                    "Tidak Dapat Menghapus",
                    JOptionPane.WARNING_MESSAGE
                );
                return;
            }
        }

        FileDeleter.confirmAndDelete(this, toDelete, this::onDeleted);
    }

    private void onDeleted(List<File> deletedFiles) {

        pruneFiles(deletedFiles);

        if (onFilesDeleted != null && !deletedFiles.isEmpty()) {
            onFilesDeleted.accept(deletedFiles);
        }
    }

    /**
     * Membuang file yang sudah terhapus dari tampilan.
     * Dipanggil juga oleh panel lain (mis. File Similar) agar
     * kedua tab tidak menampilkan file yang sudah tidak ada.
     */
    public void pruneFiles(List<File> deletedFiles) {

        Set<String> deletedPaths = new HashSet<>();

        for (File file : deletedFiles) {
            deletedPaths.add(file.getAbsolutePath());
        }

        for (List<FileMetadata> group : groups) {

            for (FileMetadata metadata : group) {
                if (deletedPaths.contains(
                        metadata.getFile().getAbsolutePath())) {
                    deletedCount++;
                    deletedBytes += metadata.getSizeBytes();
                }
            }

            group.removeIf(m -> deletedPaths.contains(
                    m.getFile().getAbsolutePath()));
        }

        // Kelompok yang tersisa 1 file sudah tidak duplikat lagi.
        groups.removeIf(group -> group.size() < 2);

        render();
    }
}
