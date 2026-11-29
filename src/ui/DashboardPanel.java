package src.ui;

import java.awt.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

public class DashboardPanel extends JPanel {

    private JLabel labelFolder;
    private JButton btnScan;

    public DashboardPanel() {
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
        JPanel folderPanel = new JPanel();
        folderPanel.setLayout(
            new BoxLayout(folderPanel, BoxLayout.Y_AXIS)
        );

        folderPanel.setBorder(
            BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder("Pemindaian Folder"),
                new EmptyBorder(15, 15, 15, 15)
            )
        );

        labelFolder = new JLabel("Belum ada folder dipilih");

        btnScan = new JButton("PILIH FOLDER & MULAI SCAN");
        btnScan.setFont(new Font("Segoe UI", Font.BOLD, 13));

        btnScan.addActionListener(e -> {
            JOptionPane.showMessageDialog(
                this,
                "Fitur pemilihan folder dan scanning akan diintegrasikan pada tahap berikutnya."
            );
        });

        folderPanel.add(labelFolder);
        folderPanel.add(Box.createVerticalStrut(15));
        folderPanel.add(btnScan);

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