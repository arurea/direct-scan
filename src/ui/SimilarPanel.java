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
import src.model.ImageData;
import src.model.ScanResult;

public class SimilarPanel extends JPanel {

    private final JPanel resultsPanel;
    private final JLabel summaryLabel;
    private final JLabel selectionLabel;
    private final JButton btnClearSelection;
    private final JButton btnDelete;

    // Kelompok gambar saat ini (salinan milik panel ini).
    private final List<List<ImageData>> groups = new ArrayList<>();

    // Checkbox untuk setiap gambar; indeksnya sejajar dengan 'groups'.
    private final List<List<JCheckBox>> checkBoxes = new ArrayList<>();

    private ScanResult lastResult;
    private String lastMethod = "Serial";
    private int deletedCount = 0;

    private Consumer<List<File>> onFilesDeleted;

    public SimilarPanel() {

        setLayout(new BorderLayout(15, 15));
        setBorder(new EmptyBorder(25, 30, 25, 30));

        JLabel title = new JLabel("File Similar");
        title.setFont(new Font("Segoe UI", Font.BOLD, 26));

        JLabel description = new JLabel(
            "Daftar kelompok gambar yang memiliki kemiripan."
        );
        description.setFont(new Font("Segoe UI", Font.PLAIN, 14));

        summaryLabel = new JLabel("Belum ada hasil pemindaian.");
        summaryLabel.setFont(new Font("Segoe UI", Font.PLAIN, 13));

        btnClearSelection = new JButton("Batal Pilih");
        btnClearSelection.addActionListener(e -> clearSelection());

        btnDelete = new JButton("Hapus Terpilih");
        btnDelete.addActionListener(e -> deleteSelected());

        selectionLabel = new JLabel("Dipilih: 0 gambar");
        selectionLabel.setFont(new Font("Segoe UI", Font.PLAIN, 13));

        JPanel toolbar = new JPanel(
            new FlowLayout(FlowLayout.LEFT, 10, 0)
        );
        toolbar.add(btnClearSelection);
        toolbar.add(btnDelete);
        toolbar.add(selectionLabel);
        toolbar.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.add(title);
        header.add(Box.createVerticalStrut(5));
        header.add(description);
        header.add(Box.createVerticalStrut(10));
        header.add(summaryLabel);
        header.add(Box.createVerticalStrut(10));
        header.add(toolbar);

        resultsPanel = new JPanel();
        resultsPanel.setLayout(new BoxLayout(resultsPanel, BoxLayout.Y_AXIS));
        resultsPanel.setBackground(UIManager.getColor("Panel.background"));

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

    // Menampilkan hasil pemindaian Image Similar
    public void setScanResult(ScanResult result) {
        setScanResult(result, "Serial");
    }

    public void setScanResult(ScanResult result, String method) {

        groups.clear();

        if (result != null) {
            for (List<ImageData> group : result.getSimilarGroups()) {
                groups.add(new ArrayList<>(group));
            }
        }

        lastResult = result;
        lastMethod = method;
        deletedCount = 0;

        render();
    }

    // ---------- Tampilan ----------

    private void render() {

        resultsPanel.removeAll();
        checkBoxes.clear();

        if (lastResult == null) {
            summaryLabel.setText("Belum ada hasil pemindaian.");
            showEmptyMessage("Belum ada hasil pemindaian.");

        } else {
            String text =
                "Total gambar: "
                + (lastResult.getTotalImages() - deletedCount)
                + "  |  Kelompok serupa: " + groups.size()
                + "  |  Metode: " + lastMethod
                + (lastMethod.equals("Parallel")
                    ? "  |  Thread: " + lastResult.getThreadCount()
                    : "")
                + "  |  Waktu: "
                + lastResult.getExecutionTimeMillis() + " ms";

            if (deletedCount > 0) {
                text += "  |  Dihapus: " + deletedCount + " gambar";
            }

            summaryLabel.setText(text);

            if (groups.isEmpty()) {
                showEmptyMessage("Tidak ditemukan gambar yang serupa.");
            } else {
                for (int i = 0; i < groups.size(); i++) {
                    resultsPanel.add(createGroupPanel(i + 1, groups.get(i)));
                    resultsPanel.add(Box.createVerticalStrut(15));
                }
            }
        }

        updateSelectionState();

        resultsPanel.revalidate();
        resultsPanel.repaint();
    }

    private JPanel createGroupPanel(int groupNumber, List<ImageData> images) {

        JPanel groupPanel = new JPanel(new BorderLayout(10, 10));
        groupPanel.setBorder(
            BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(210, 210, 210)),
                new EmptyBorder(12, 12, 12, 12)
            )
        );
        groupPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel groupTitle = new JLabel(
            "Kelompok " + groupNumber + " (" + images.size() + " gambar)"
        );
        groupTitle.setFont(new Font("Segoe UI", Font.BOLD, 16));

        JPanel imageList = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 10));

        List<JCheckBox> boxes = new ArrayList<>();

        for (ImageData imageData : images) {

            JCheckBox box = new JCheckBox("Pilih");
            box.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            box.setAlignmentX(Component.CENTER_ALIGNMENT);
            box.addActionListener(e -> updateSelectionState());
            boxes.add(box);

            imageList.add(createImageCard(imageData, box));
        }

        checkBoxes.add(boxes);

        groupPanel.add(groupTitle, BorderLayout.NORTH);
        groupPanel.add(imageList, BorderLayout.CENTER);

        // Tinggi kelompok mengikuti isinya (tidak diregangkan BoxLayout).
        groupPanel.setMaximumSize(new Dimension(
            Integer.MAX_VALUE, groupPanel.getPreferredSize().height
        ));

        return groupPanel;
    }

    private JPanel createImageCard(ImageData imageData, JCheckBox box) {

        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setPreferredSize(new Dimension(165, 215));
        card.setBorder(
            BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(220, 220, 220)),
                new EmptyBorder(8, 8, 8, 8)
            )
        );

        JLabel imageLabel = new JLabel();
        imageLabel.setPreferredSize(new Dimension(145, 115));
        imageLabel.setMinimumSize(new Dimension(145, 115));
        imageLabel.setMaximumSize(new Dimension(145, 115));
        imageLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        imageLabel.setHorizontalAlignment(SwingConstants.CENTER);

        if (imageData.getImage() != null) {
            Image thumbnail = imageData.getImage().getScaledInstance(
                145, 115, Image.SCALE_SMOOTH
            );
            imageLabel.setIcon(new ImageIcon(thumbnail));
        } else {
            imageLabel.setText("Gambar tidak tersedia");
        }

        String fileName = imageData.getFile().getName();

        JLabel nameLabel = new JLabel(
            "<html><div style='text-align:center;width:140px;'>"
            + escapeHtml(fileName) + "</div></html>"
        );
        nameLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        nameLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        nameLabel.setToolTipText(imageData.getFile().getAbsolutePath());

        card.add(imageLabel);
        card.add(Box.createVerticalStrut(8));
        card.add(nameLabel);
        card.add(Box.createVerticalGlue());
        card.add(box);

        return card;
    }

    private void showEmptyMessage(String message) {

        JLabel empty = new JLabel(message, SwingConstants.CENTER);
        empty.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        empty.setAlignmentX(Component.CENTER_ALIGNMENT);

        resultsPanel.add(Box.createVerticalGlue());
        resultsPanel.add(empty);
        resultsPanel.add(Box.createVerticalGlue());
    }

    private void updateSelectionState() {

        int count = 0;

        for (List<JCheckBox> boxes : checkBoxes) {
            for (JCheckBox box : boxes) {
                if (box.isSelected()) {
                    count++;
                }
            }
        }

        selectionLabel.setText("Dipilih: " + count + " gambar");

        btnClearSelection.setEnabled(!groups.isEmpty());
        btnDelete.setEnabled(count > 0);
    }

    // ---------- Aksi ----------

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

            // Jangan sampai semua gambar dalam satu kelompok terhapus.
            if (selectedInGroup == boxes.size()) {
                JOptionPane.showMessageDialog(
                    this,
                    "Kelompok " + (i + 1) + ": semua gambar terpilih.\n"
                    + "Sisakan minimal satu gambar di setiap kelompok.",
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
     * Membuang gambar yang sudah terhapus dari tampilan.
     * Dipanggil juga oleh panel lain (mis. File Duplikat) agar
     * kedua tab tidak menampilkan file yang sudah tidak ada.
     */
    public void pruneFiles(List<File> deletedFiles) {

        Set<String> deletedPaths = new HashSet<>();

        for (File file : deletedFiles) {
            deletedPaths.add(file.getAbsolutePath());
        }

        for (List<ImageData> group : groups) {

            for (ImageData data : group) {
                if (deletedPaths.contains(data.getFile().getAbsolutePath())) {
                    deletedCount++;
                }
            }

            group.removeIf(data -> deletedPaths.contains(
                    data.getFile().getAbsolutePath()));
        }

        // Kelompok yang tersisa 1 gambar sudah tidak punya pasangan.
        groups.removeIf(group -> group.size() < 2);

        render();
    }

    private String escapeHtml(String value) {
        return value.replace("&", "&amp;")
                    .replace("<", "&lt;")
                    .replace(">", "&gt;")
                    .replace("\"", "&quot;")
                    .replace("'", "&#39;");
    }
}
