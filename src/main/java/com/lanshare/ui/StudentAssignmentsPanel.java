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
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class StudentAssignmentsPanel extends JPanel {

    private static final DateTimeFormatter TIME =
            DateTimeFormatter.ofPattern("d MMM yyyy, h:mm a", Locale.ENGLISH)
                    .withZone(ZoneId.systemDefault());

    private final AppSession session;
    private final String classroomId;

    private final CardList list = new CardList();
    private final CardLayout cards = new CardLayout();
    private final JPanel body = new JPanel(cards);
    private final JLabel countLabel =
            AppTheme.label(" ", 13, Font.PLAIN, AppTheme.MUTED);

    private Map<String, Map<String, Object>> submissionsByAssignment = Map.of();

    public StudentAssignmentsPanel(AppSession session, String classroomId) {
        super(new BorderLayout(0, 16));
        this.session = session;
        this.classroomId = classroomId;
        setOpaque(false);

        JPanel toolbar = new JPanel(new BorderLayout());
        toolbar.setOpaque(false);
        JButton refresh = AppTheme.secondaryButton("Refresh");
        refresh.addActionListener(e -> load());
        toolbar.add(countLabel, BorderLayout.WEST);
        toolbar.add(refresh, BorderLayout.EAST);

        JScrollPane scroll = new JScrollPane(list);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(18);

        body.setOpaque(false);
        body.add(scroll, "list");
        body.add(AppTheme.emptyState(
                        "No assignments published yet",
                        "Your instructor hasn't published any assignments for this classroom."),
                "empty");

        add(toolbar, BorderLayout.NORTH);
        add(body, BorderLayout.CENTER);

        load();
    }

    private void load() {
        Map<String, Object> payload = new HashMap<>();
        payload.put("classroomId", classroomId);

        session.request(this, MessageType.GET_ASSIGNMENTS, payload, assignmentsResponse -> {

            List<Map<String, Object>> assignments = new ArrayList<>();

            if (assignmentsResponse.get("assignments") instanceof List<?> raw) {
                for (Object item : raw) {
                    if (item instanceof Map<?, ?> map) {
                        Map<String, Object> row = new HashMap<>();
                        map.forEach((k, v) -> row.put(String.valueOf(k), v));
                        assignments.add(row);
                    }
                }
            }

            // Fetch this student's submissions so we know which assignments
            // have already been turned in.
            session.request(this, MessageType.GET_MY_SUBMISSIONS, new HashMap<>(),
                    submissionsResponse -> {

                        Map<String, Map<String, Object>> byAssignment = new HashMap<>();

                        if (submissionsResponse.get("submissions") instanceof List<?> raw) {
                            for (Object item : raw) {
                                if (item instanceof Map<?, ?> map) {
                                    Map<String, Object> row = new HashMap<>();
                                    map.forEach((k, v) -> row.put(String.valueOf(k), v));
                                    byAssignment.put(str(row.get("assignmentId")), row);
                                }
                            }
                        }

                        submissionsByAssignment = byAssignment;

                        assignments.sort(Comparator.comparing(
                                (Map<String, Object> m) -> str(m.get("deadline"))));

                        rebuild(assignments);
                    });
        });
    }

    private void rebuild(List<Map<String, Object>> items) {
        list.removeAll();

        for (Map<String, Object> assignment : items) {
            JPanel card = buildCard(assignment);
            card.setAlignmentX(Component.LEFT_ALIGNMENT);
            card.setMaximumSize(new Dimension(
                    Integer.MAX_VALUE, card.getPreferredSize().height));
            list.add(card);
            list.add(Box.createVerticalStrut(12));
        }

        list.revalidate();
        list.repaint();

        countLabel.setText(items.size() == 1
                ? "1 assignment" : items.size() + " assignments");

        cards.show(body, items.isEmpty() ? "empty" : "list");
    }

    private JPanel buildCard(Map<String, Object> assignment) {
        String id = str(assignment.get("assignmentId"));
        String title = str(assignment.get("title"));
        String instructions = str(assignment.get("instructions"));
        long maxBytes = parseLong(assignment.get("maxSubmissionSize"));
        Instant deadline = parseInstant(str(assignment.get("deadline")));
        boolean passed = deadline != null && deadline.isBefore(Instant.now());
        boolean closed = "CLOSED".equals(str(assignment.get("status")));

        Map<String, Object> submission = submissionsByAssignment.get(id);

        AppTheme.RoundedPanel card = new AppTheme.RoundedPanel(
                new BorderLayout(18, 0), 16, AppTheme.SURFACE, AppTheme.BORDER);
        card.setBorder(new EmptyBorder(16, 18, 16, 18));

        JPanel chipHolder = new JPanel(new GridBagLayout());
        chipHolder.setOpaque(false);
        chipHolder.add(new AppTheme.IconChip(
                Icons.of(Icons.Kind.BOOK, 22, AppTheme.PRIMARY),
                AppTheme.PRIMARY, 50));

        JLabel titleLabel = AppTheme.label(title, 16, Font.BOLD, AppTheme.TEXT);
        titleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel instructionsLabel = AppTheme.label(
                instructions.length() > 110
                        ? instructions.substring(0, 110) + "..." : instructions,
                13, Font.PLAIN, AppTheme.MUTED);
        instructionsLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel deadlineLabel = AppTheme.label(
                "Due " + (deadline == null ? "unknown" : TIME.format(deadline)),
                12, Font.PLAIN, passed && submission == null ? AppTheme.DANGER : AppTheme.MUTED);
        deadlineLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel sizeLabel = AppTheme.label(
                "Max file size: " + (maxBytes / (1024 * 1024)) + " MB",
                12, Font.PLAIN, AppTheme.MUTED);
        sizeLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        text.add(titleLabel);
        text.add(Box.createVerticalStrut(4));
        text.add(instructionsLabel);
        text.add(Box.createVerticalStrut(6));
        text.add(deadlineLabel);
        text.add(Box.createVerticalStrut(2));
        text.add(sizeLabel);

        JPanel textHolder = new JPanel(new GridBagLayout());
        textHolder.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.anchor = GridBagConstraints.WEST;
        c.weightx = 1;
        textHolder.add(text, c);

        JPanel right = new JPanel();
        right.setOpaque(false);
        right.setLayout(new BoxLayout(right, BoxLayout.Y_AXIS));

        if (submission != null) {
            String status = str(submission.get("status"));
            AppTheme.Pill pill = new AppTheme.Pill();

            switch (status) {
                case "REVIEWED" -> pill.setPill("Reviewed", AppTheme.SUCCESS, AppTheme.SUCCESS_BG);
                case "LATE" -> pill.setPill("Late", new Color(0xB3540A), new Color(0xFCECD8));
                default -> pill.setPill("Submitted", AppTheme.PRIMARY, AppTheme.SELECTION);
            }

            pill.setAlignmentX(Component.CENTER_ALIGNMENT);
            right.add(pill);

            if ("REVIEWED".equals(status)) {
                JButton viewFeedback = AppTheme.linkButton("View feedback");
                viewFeedback.setAlignmentX(Component.CENTER_ALIGNMENT);
                viewFeedback.addActionListener(e -> JOptionPane.showMessageDialog(
                        this, str(submission.get("feedback")),
                        "Feedback", JOptionPane.INFORMATION_MESSAGE));
                right.add(Box.createVerticalStrut(6));
                right.add(viewFeedback);
            }

        } else if (closed || passed) {
            JLabel passedLabel = AppTheme.label(
                    closed ? "Closed" : "Deadline passed",
                    12, Font.BOLD, AppTheme.DANGER);
            passedLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
            right.add(passedLabel);

        } else {
            JButton submit = AppTheme.primaryButton("Submit work");
            submit.setAlignmentX(Component.CENTER_ALIGNMENT);
            submit.addActionListener(e -> submitAssignment(id, title, maxBytes));
            right.add(submit);
        }

        card.add(chipHolder, BorderLayout.WEST);
        card.add(textHolder, BorderLayout.CENTER);
        card.add(right, BorderLayout.EAST);

        return card;
    }

    private void submitAssignment(String assignmentId, String title, long maxBytes) {
        JFileChooser chooser = new JFileChooser(
                FileSystemView.getFileSystemView().getHomeDirectory());

        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        java.io.File file = chooser.getSelectedFile();

        if (file.length() > maxBytes) {
            JOptionPane.showMessageDialog(this,
                    "That file is larger than the "
                            + (maxBytes / (1024 * 1024))
                            + " MB limit for this assignment.",
                    "File too large", JOptionPane.WARNING_MESSAGE);
            return;
        }

        if (file.length() == 0) {
            JOptionPane.showMessageDialog(this, "That file is empty.");
            return;
        }

        try {
            byte[] bytes = Files.readAllBytes(file.toPath());
            String encoded = Base64.getEncoder().encodeToString(bytes);

            Map<String, Object> payload = new HashMap<>();
            payload.put("assignmentId", assignmentId);
            payload.put("fileName", file.getName());
            payload.put("fileData", encoded);

            session.request(this, MessageType.SUBMIT_ASSIGNMENT, payload,
                    response -> {
                        JOptionPane.showMessageDialog(this,
                                "Your work for \"" + title + "\" has been submitted.");
                        load();
                    });

        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this,
                    "Could not read the selected file: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private static String str(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private static long parseLong(Object value) {
        return value instanceof Number number ? number.longValue() : 0L;
    }

    private static Instant parseInstant(String iso) {
        try {
            return Instant.parse(iso);
        } catch (RuntimeException e) {
            return null;
        }
    }
}