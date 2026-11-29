package src.ui;

import java.awt.*;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import src.model.ImageData;
import src.model.ScanResult;

public class SimilarPanel extends JPanel {

    private final JPanel resultsPanel;
    private final JLabel summaryLabel;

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

        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.add(title);
        header.add(Box.createVerticalStrut(5));
        header.add(description);
        header.add(Box.createVerticalStrut(10));
        header.add(summaryLabel);

        resultsPanel = new JPanel();
        resultsPanel.setLayout(new BoxLayout(resultsPanel, BoxLayout.Y_AXIS));
        resultsPanel.setBackground(UIManager.getColor("Panel.background"));

        JScrollPane scrollPane = new JScrollPane(resultsPanel);
        scrollPane.setBorder(null);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);

        add(header, BorderLayout.NORTH);
        add(scrollPane, BorderLayout.CENTER);

        showEmptyMessage("Belum ada hasil pemindaian.");
    }

    // Menampilkan hasil pemindaian Image Similar
    public void setScanResult(ScanResult result) {
        setScanResult(result, "Serial");
    }

    public void setScanResult(ScanResult result, String method) {

        resultsPanel.removeAll();

        if (result == null) {
            summaryLabel.setText("Belum ada hasil pemindaian.");
            showEmptyMessage("Belum ada hasil pemindaian.");
            return;
        }

        List<List<ImageData>> groups = result.getSimilarGroups();

        summaryLabel.setText(
            "Total gambar: " + result.getTotalImages()
            + "  |  Kelompok serupa: " + groups.size()
            + "  |  Metode: " + method
            + (method.equals("Parallel")
                ? "  |  Thread: " + result.getThreadCount()
                : "")
            + "  |  Waktu: " + result.getExecutionTimeMillis() + " ms"
        );

        if (groups.isEmpty()) {
            showEmptyMessage("Tidak ditemukan gambar yang serupa.");
        } else {
            for (int i = 0; i < groups.size(); i++) {
                resultsPanel.add(createGroupPanel(i + 1, groups.get(i)));
                resultsPanel.add(Box.createVerticalStrut(15));
            }
        }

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

        for (ImageData imageData : images) {
            imageList.add(createImageCard(imageData));
        }

        groupPanel.add(groupTitle, BorderLayout.NORTH);
        groupPanel.add(imageList, BorderLayout.CENTER);

        return groupPanel;
    }

    private JPanel createImageCard(ImageData imageData) {

        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setPreferredSize(new Dimension(165, 185));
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

        return card;
    }

    private void showEmptyMessage(String message) {

        resultsPanel.removeAll();

        JLabel empty = new JLabel(message, SwingConstants.CENTER);
        empty.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        empty.setAlignmentX(Component.CENTER_ALIGNMENT);

        resultsPanel.add(Box.createVerticalGlue());
        resultsPanel.add(empty);
        resultsPanel.add(Box.createVerticalGlue());

        resultsPanel.revalidate();
        resultsPanel.repaint();
    }

    private String escapeHtml(String value) {
        return value.replace("&", "&amp;")
                    .replace("<", "&lt;")
                    .replace(">", "&gt;")
                    .replace("\"", "&quot;")
                    .replace("'", "&#39;");
    }
}
