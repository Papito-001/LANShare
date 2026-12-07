package com.lanshare.ui;

import com.lanshare.network.MessageType;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileSystemView;
import java.awt.*;
import java.io.IOException;
import java.nio.file.Files;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class SubmissionsDialog extends JDialog {

    private static final DateTimeFormatter TIME =
            DateTimeFormatter.ofPattern("d MMM yyyy, h:mm a", Locale.ENGLISH)
                    .withZone(ZoneId.systemDefault());

    private final AppSession session;
    private final String assignmentId;

    private final CardList list = new CardList();
    private final JLabel countLabel =
            AppTheme.label(" ", 13, Font.PLAIN, AppTheme.MUTED);
    private final CardLayout cards = new CardLayout();
    private final JPanel body = new JPanel(cards);

    public SubmissionsDialog(Window owner, AppSession session,
                             String assignmentId, String assignmentTitle) {

        super(owner, "Submissions - " + assignmentTitle,
                ModalityType.APPLICATION_MODAL);

        this.session = session;
        this.assignmentId = assignmentId;

        JPanel content = new JPanel(new BorderLayout(0, 12));
        content.setBorder(new EmptyBorder(22, 24, 20, 24));
        content.setPreferredSize(new Dimension(620, 560));
        content.setBackground(AppTheme.BACKGROUND);

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(AppTheme.label(
                "Submissions", 20, Font.BOLD, AppTheme.TEXT), BorderLayout.WEST);
        header.add(countLabel, BorderLayout.EAST);

        JScrollPane scroll = new JScrollPane(list);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);

        body.setOpaque(false);
        body.add(scroll, "list");
        body.add(AppTheme.emptyState(
                        "No submissions yet",
                        "Submissions will appear here as students turn in their work."),
                "empty");

        JButton close = AppTheme.secondaryButton("Close");
        close.addActionListener(e -> dispose());
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        footer.setOpaque(false);
        footer.add(close);

        content.add(header, BorderLayout.NORTH);
        content.add(body, BorderLayout.CENTER);
        content.add(footer, BorderLayout.SOUTH);

        setContentPane(content);
        pack();
        setLocationRelativeTo(owner);

        load();
    }

    private void load() {
        Map<String, Object> payload = new HashMap<>();
        payload.put("assignmentId", assignmentId);

        session.request(this, MessageType.GET_ASSIGNMENT_SUBMISSIONS, payload,
                response -> {

                    List<Map<String, Object>> items = new ArrayList<>();

                    if (response.get("submissions") instanceof List<?> raw) {
                        for (Object item : raw) {
                            if (item instanceof Map<?, ?> map) {
                                Map<String, Object> row = new HashMap<>();
                                map.forEach((k, v) -> row.put(String.valueOf(k), v));
                                items.add(row);
                            }
                        }
                    }

                    rebuild(items);
                });
    }

    private void rebuild(List<Map<String, Object>> items) {
        list.removeAll();

        for (Map<String, Object> submission : items) {
            JPanel card = buildCard(submission);
            card.setAlignmentX(Component.LEFT_ALIGNMENT);
            card.setMaximumSize(new Dimension(
                    Integer.MAX_VALUE, card.getPreferredSize().height));
            list.add(card);
            list.add(Box.createVerticalStrut(10));
        }

        list.revalidate();
        list.repaint();

        countLabel.setText(items.size() == 1
                ? "1 submission" : items.size() + " submissions");

        cards.show(body, items.isEmpty() ? "empty" : "list");
    }

    private JPanel buildCard(Map<String, Object> submission) {
        String name = str(submission.get("studentName"));
        String username = str(submission.get("studentUsername"));
        String fileName = str(submission.get("fileName"));
        String status = str(submission.get("status"));
        String feedback = str(submission.get("feedback"));

        AppTheme.RoundedPanel card = new AppTheme.RoundedPanel(
                new BorderLayout(14, 0), 14, AppTheme.SURFACE, AppTheme.BORDER);
        card.setBorder(new EmptyBorder(14, 16, 14, 16));

        JPanel avatarHolder = new JPanel(new GridBagLayout());
        avatarHolder.setOpaque(false);
        avatarHolder.add(new AppTheme.Avatar(
                AppTheme.initials(name), 42,
                AppTheme.avatarColor(username), Color.WHITE));

        AppTheme.Pill pill = new AppTheme.Pill();
        switch (status) {
            case "REVIEWED" -> pill.setPill("Reviewed", AppTheme.SUCCESS, AppTheme.SUCCESS_BG);
            case "LATE" -> pill.setPill("Late", new Color(0xB3540A), new Color(0xFCECD8));
            default -> pill.setPill("Submitted", AppTheme.PRIMARY, AppTheme.SELECTION);
        }

        JPanel nameRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        nameRow.setOpaque(false);
        nameRow.add(AppTheme.label(name, 14, Font.BOLD, AppTheme.TEXT));
        nameRow.add(pill);
        nameRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel fileLabel = AppTheme.label(
                fileName + "  \u00B7  submitted "
                        + formatTime(str(submission.get("submittedAt"))),
                12, Font.PLAIN, AppTheme.MUTED);
        fileLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        text.add(nameRow);
        text.add(Box.createVerticalStrut(3));
        text.add(fileLabel);

        if (!feedback.isEmpty()) {
            JLabel feedbackLabel = AppTheme.label(
                    "Feedback: " + feedback, 12, Font.PLAIN, AppTheme.MUTED);
            feedbackLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
            text.add(Box.createVerticalStrut(3));
            text.add(feedbackLabel);
        }

        JPanel textHolder = new JPanel(new GridBagLayout());
        textHolder.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.anchor = GridBagConstraints.WEST;
        c.weightx = 1;
        textHolder.add(text, c);

        JButton download = AppTheme.secondaryButton("Download");
        download.addActionListener(e -> downloadSubmission(submission));

        JButton feedbackButton = AppTheme.secondaryButton(
                "REVIEWED".equals(status) ? "Edit feedback" : "Give feedback");
        feedbackButton.addActionListener(e -> giveFeedback(submission));

        JPanel actions = new JPanel();
        actions.setOpaque(false);
        actions.setLayout(new BoxLayout(actions, BoxLayout.Y_AXIS));
        download.setAlignmentX(Component.CENTER_ALIGNMENT);
        feedbackButton.setAlignmentX(Component.CENTER_ALIGNMENT);
        actions.add(download);
        actions.add(Box.createVerticalStrut(6));
        actions.add(feedbackButton);

        card.add(avatarHolder, BorderLayout.WEST);
        card.add(textHolder, BorderLayout.CENTER);
        card.add(actions, BorderLayout.EAST);

        return card;
    }

    private void downloadSubmission(Map<String, Object> submission) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("submissionId", submission.get("submissionId"));

        session.request(this, MessageType.DOWNLOAD_SUBMISSION, payload, response -> {
            String fileName = str(response.get("fileName"));
            String fileData = str(response.get("fileData"));

            JFileChooser chooser = new JFileChooser(
                    FileSystemView.getFileSystemView().getHomeDirectory());
            chooser.setSelectedFile(new java.io.File(fileName));

            if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
                try {
                    byte[] bytes = Base64.getDecoder().decode(fileData);
                    Files.write(chooser.getSelectedFile().toPath(), bytes);
                    JOptionPane.showMessageDialog(this, "File saved.");
                } catch (IOException | IllegalArgumentException ex) {
                    JOptionPane.showMessageDialog(this,
                            "Could not save the file: " + ex.getMessage(),
                            "Save failed", JOptionPane.ERROR_MESSAGE);
                }
            }
        });
    }

    private void giveFeedback(Map<String, Object> submission) {
        JTextArea feedback = new JTextArea(4, 24);
        feedback.setLineWrap(true);
        feedback.setWrapStyleWord(true);
        feedback.setText(str(submission.get("feedback")));
        feedback.setFont(AppTheme.font(14, Font.PLAIN));
        feedback.setLineWrap(true);
        feedback.setWrapStyleWord(true);
        feedback.setMargin(new Insets(8, 10, 8, 10));

        JScrollPane scroll = new JScrollPane(feedback);

        int choice = JOptionPane.showConfirmDialog(
                this, scroll, "Feedback for " + submission.get("studentName"),
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);

        if (choice != JOptionPane.OK_OPTION) {
            return;
        }

        String text = feedback.getText().trim();

        if (text.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Feedback cannot be empty.");
            return;
        }

        Map<String, Object> payload = new HashMap<>();
        payload.put("submissionId", submission.get("submissionId"));
        payload.put("feedback", text);

        session.request(this, MessageType.REVIEW_SUBMISSION, payload,
                response -> load());
    }

    private static String str(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private static String formatTime(String iso) {
        try {
            return TIME.format(Instant.parse(iso));
        } catch (RuntimeException e) {
            return "";
        }
    }
}