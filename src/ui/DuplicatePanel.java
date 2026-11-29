package src.ui;

import java.awt.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

public class DuplicatePanel extends JPanel {

    public DuplicatePanel() {

        setLayout(new BorderLayout(15, 15));
        setBorder(new EmptyBorder(25, 30, 25, 30));

        JLabel title = new JLabel("File Duplikat");
        title.setFont(new Font("Segoe UI", Font.BOLD, 26));

        JLabel description = new JLabel(
            "Daftar file yang teridentifikasi sebagai duplikat."
        );

        description.setFont(
            new Font("Segoe UI", Font.PLAIN, 14)
        );

        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));

        header.add(title);
        header.add(Box.createVerticalStrut(5));
        header.add(description);

        JLabel empty = new JLabel(
            "Belum ada hasil pemindaian.",
            SwingConstants.CENTER
        );

        empty.setFont(new Font("Segoe UI", Font.PLAIN, 16));

        add(header, BorderLayout.NORTH);
        add(empty, BorderLayout.CENTER);
    }
}