package com.lanshare.ui;

import com.lanshare.network.MessageType;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class AssignmentsPanel extends JPanel {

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

    public AssignmentsPanel(AppSession session, String classroomId) {
        super(new BorderLayout(0, 16));
        this.session = session;
        this.classroomId = classroomId;
        setOpaque(false);

        add(buildToolbar(), BorderLayout.NORTH);

        JScrollPane scroll = new JScrollPane(list);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(18);

        body.setOpaque(false);
        body.add(scroll, "list");
        body.add(AppTheme.emptyState(
                        "No assignments yet",
                        "Click New assignment to set a title, instructions and deadline."),
                "empty");

        add(body, BorderLayout.CENTER);

        load();
    }

    public void promptCreateAssignment() {
        createAssignment();
    }

    private JPanel buildToolbar() {
        JButton refresh = AppTheme.secondaryButton("Refresh");
        JButton create = AppTheme.primaryButton("New assignment");
        create.setIcon(Icons.of(Icons.Kind.PLUS, 16, Color.WHITE));
        create.setIconTextGap(8);

        refresh.addActionListener(e -> load());
        create.addActionListener(e -> createAssignment());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttons.setOpaque(false);
        buttons.add(refresh);
        buttons.add(create);

        JPanel toolbar = new JPanel(new BorderLayout());
        toolbar.setOpaque(false);
        toolbar.add(countLabel, BorderLayout.WEST);
        toolbar.add(buttons, BorderLayout.EAST);

        return toolbar;
    }

    private JPanel buildCard(Map<String, Object> assignment) {
        String id = str(assignment.get("assignmentId"));
        String title = str(assignment.get("title"));
        String instructions = str(assignment.get("instructions"));
        String status = str(assignment.get("status"));
        long maxBytes = parseLong(assignment.get("maxSubmissionSize"));
        Instant deadline = parseInstant(str(assignment.get("deadline")));

        AppTheme.RoundedPanel card = new AppTheme.RoundedPanel(
                new BorderLayout(18, 0), 16, AppTheme.SURFACE, AppTheme.BORDER);
        card.setBorder(new EmptyBorder(16, 18, 16, 18));

        Color accent = switch (status) {
            case "PUBLISHED" -> AppTheme.SUCCESS;
            case "CLOSED" -> AppTheme.MUTED;
            default -> AppTheme.PURPLE;
        };

        JPanel chipHolder = new JPanel(new GridBagLayout());
        chipHolder.setOpaque(false);
        chipHolder.add(new AppTheme.IconChip(
                Icons.of(Icons.Kind.BOOK, 22, accent), accent, 50));

        AppTheme.Pill pill = new AppTheme.Pill();
        switch (status) {
            case "PUBLISHED" -> pill.setPill("Published", AppTheme.SUCCESS, AppTheme.SUCCESS_BG);
            case "CLOSED" -> pill.setPill("Closed", new Color(0x3F3F46), new Color(0xE4E4E7));
            default -> pill.setPill("Draft", AppTheme.PURPLE, new Color(0xEDE7FF));
        }

        JPanel titleRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        titleRow.setOpaque(false);
        titleRow.add(AppTheme.label(title, 16, Font.BOLD, AppTheme.TEXT));
        titleRow.add(pill);
        titleRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        String shortInstructions = instructions.length() > 100
                ? instructions.substring(0, 100) + "..." : instructions;
        JLabel instructionsLabel = AppTheme.label(
                shortInstructions, 13, Font.PLAIN, AppTheme.MUTED);
        instructionsLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        boolean passed = deadline != null && deadline.isBefore(Instant.now());
        JLabel deadlineLabel = AppTheme.label(
                "Due " + (deadline == null ? "unknown" : TIME.format(deadline))
                        + (passed ? "  (past)" : ""),
                12, Font.PLAIN, passed ? AppTheme.DANGER : AppTheme.MUTED);
        deadlineLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel sizeLabel = AppTheme.label(
                "Max file size: " + (maxBytes / (1024 * 1024)) + " MB",
                12, Font.PLAIN, AppTheme.MUTED);
        sizeLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        text.add(titleRow);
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

        JPanel actions = new JPanel();
        actions.setOpaque(false);
        actions.setLayout(new BoxLayout(actions, BoxLayout.Y_AXIS));

        if ("DRAFT".equals(status)) {
            JButton edit = AppTheme.secondaryButton("Edit");
            edit.setAlignmentX(Component.CENTER_ALIGNMENT);
            edit.addActionListener(e -> editAssignment(assignment));
            actions.add(edit);
            actions.add(Box.createVerticalStrut(6));

            JButton publish = AppTheme.primaryButton("Publish");
            publish.setAlignmentX(Component.CENTER_ALIGNMENT);
            publish.addActionListener(e -> publishAssignment(id));
            actions.add(publish);

        } else if ("PUBLISHED".equals(status)) {
            JButton closeButton = AppTheme.dangerButton("Close");
            closeButton.setAlignmentX(Component.CENTER_ALIGNMENT);
            closeButton.addActionListener(e -> closeAssignment(id));
            actions.add(closeButton);
            actions.add(Box.createVerticalStrut(6));
        }

        JButton submissions = AppTheme.secondaryButton("View submissions");
        submissions.setAlignmentX(Component.CENTER_ALIGNMENT);
        submissions.addActionListener(e -> new SubmissionsDialog(
                SwingUtilities.getWindowAncestor(this), session, id, title)
                .setVisible(true));
        actions.add(submissions);

        card.add(chipHolder, BorderLayout.WEST);
        card.add(textHolder, BorderLayout.CENTER);
        card.add(actions, BorderLayout.EAST);

        return card;
    }

    private void load() {
        Map<String, Object> payload = new HashMap<>();
        payload.put("classroomId", classroomId);

        session.request(this, MessageType.GET_ASSIGNMENTS, payload, response -> {

            List<Map<String, Object>> items = new ArrayList<>();

            if (response.get("assignments") instanceof List<?> raw) {
                for (Object item : raw) {
                    if (item instanceof Map<?, ?> map) {
                        Map<String, Object> row = new HashMap<>();
                        map.forEach((k, v) -> row.put(String.valueOf(k), v));
                        items.add(row);
                    }
                }
            }

            items.sort(Comparator.comparing(
                    (Map<String, Object> m) -> str(m.get("createdAt"))).reversed());

            rebuild(items);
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

    private void createAssignment() {
        Map<String, Object> data = AssignmentDialog.showCreate(this);

        if (data != null) {
            data.put("classroomId", classroomId);
            session.request(this, MessageType.CREATE_ASSIGNMENT, data,
                    response -> load());
        }
    }

    private void editAssignment(Map<String, Object> assignment) {
        Map<String, Object> data = AssignmentDialog.showEdit(
                this,
                str(assignment.get("title")),
                str(assignment.get("instructions")),
                parseInstant(str(assignment.get("deadline"))),
                parseLong(assignment.get("maxSubmissionSize")));

        if (data != null) {
            data.put("assignmentId", assignment.get("assignmentId"));
            session.request(this, MessageType.UPDATE_ASSIGNMENT, data,
                    response -> load());
        }
    }

    private void publishAssignment(String assignmentId) {
        int choice = JOptionPane.showConfirmDialog(
                this,
                "Publish this assignment? Students will be able to see and submit to it.",
                "Publish assignment",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE);

        if (choice != JOptionPane.OK_OPTION) {
            return;
        }

        Map<String, Object> payload = new HashMap<>();
        payload.put("assignmentId", assignmentId);
        session.request(this, MessageType.PUBLISH_ASSIGNMENT, payload,
                response -> load());
    }

    private void closeAssignment(String assignmentId) {
        int choice = JOptionPane.showConfirmDialog(
                this,
                "Close this assignment? Students will no longer be able to submit.",
                "Close assignment",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE);

        if (choice != JOptionPane.OK_OPTION) {
            return;
        }

        Map<String, Object> payload = new HashMap<>();
        payload.put("assignmentId", assignmentId);
        session.request(this, MessageType.CLOSE_ASSIGNMENT, payload,
                response -> load());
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