package com.lanshare.ui;

import com.lanshare.network.MessageType;
import com.lanshare.services.MaterialsSender;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class ClassroomDetailPanel extends JPanel {

    private static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)
                    .withZone(ZoneId.systemDefault());

    private final AppSession session;
    private final String classroomId;

    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"Student", "Joined"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };

    private final JTable table = new JTable(model);
    private final List<Map<String, Object>> students = new ArrayList<>();

    private final JLabel countLabel =
            AppTheme.label(" ", 13, Font.PLAIN, AppTheme.MUTED);
    private final JButton removeButton =
            AppTheme.dangerButton("Remove student");

    private final CardLayout cards = new CardLayout();
    private final JPanel body = new JPanel(cards);

    public ClassroomDetailPanel(AppSession session,
                                Map<String, Object> classroom,
                                Runnable onBack) {

        super(new BorderLayout(0, 16));
        this.session = session;
        this.classroomId = String.valueOf(classroom.get("classroomId"));
        setOpaque(false);

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(AppTheme.font(14, Font.BOLD));
        tabs.addTab("Students", buildStudentsCard());
        tabs.addTab("Sessions", new SessionsPanel(session, classroomId));
        tabs.addTab("Assignments", new AssignmentsPanel(session, classroomId));
        MaterialsPanelFactory.addInstructorTab(tabs, new MaterialsSender(session.getRequestService()), classroomId);

        add(buildHeader(classroom, onBack), BorderLayout.NORTH);
        add(tabs, BorderLayout.CENTER);

        AppTables.style(table);
        table.getColumnModel().getColumn(0)
                .setCellRenderer(new AppTables.PersonRenderer());
        table.getColumnModel().getColumn(1)
                .setCellRenderer(new AppTables.TextRenderer());
        table.getColumnModel().getColumn(0).setPreferredWidth(420);
        table.getColumnModel().getColumn(1).setPreferredWidth(160);

        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                removeButton.setEnabled(selectedStudent() != null);
            }
        });
        removeButton.addActionListener(e -> removeStudent());
        removeButton.setEnabled(false);

        loadStudents();
    }

    // ---------------------------------------------------------
    // Layout
    // ---------------------------------------------------------

    private JPanel buildHeader(Map<String, Object> classroom, Runnable onBack) {
        JButton back = AppTheme.linkButton("\u2190  Back to classrooms");
        back.addActionListener(e -> onBack.run());

        JPanel backRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        backRow.setOpaque(false);
        backRow.add(back);

        String name = str(classroom.get("name"));
        String description = str(classroom.get("description"));
        String code = str(classroom.get("joinCode"));

        AppTheme.RoundedPanel card = new AppTheme.RoundedPanel(
                new BorderLayout(18, 0), 16, AppTheme.SURFACE, AppTheme.BORDER);
        card.setBorder(new EmptyBorder(16, 18, 16, 18));

        JPanel chipHolder = new JPanel(new GridBagLayout());
        chipHolder.setOpaque(false);
        chipHolder.add(new AppTheme.IconChip(
                Icons.of(Icons.Kind.BOOK, 24, AppTheme.PRIMARY),
                AppTheme.PRIMARY, 54));

        JLabel nameLabel = AppTheme.label(name, 20, Font.BOLD, AppTheme.TEXT);
        nameLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel descriptionLabel = AppTheme.label(
                description.isEmpty() ? "No description" : description,
                13, Font.PLAIN, AppTheme.MUTED);
        descriptionLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        text.add(nameLabel);
        text.add(Box.createVerticalStrut(4));
        text.add(descriptionLabel);

        JPanel textHolder = new JPanel(new GridBagLayout());
        textHolder.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.anchor = GridBagConstraints.WEST;
        c.weightx = 1;
        textHolder.add(text, c);

        card.add(chipHolder, BorderLayout.WEST);
        card.add(textHolder, BorderLayout.CENTER);
        card.add(buildTicket(code), BorderLayout.EAST);

        JPanel header = new JPanel(new BorderLayout(0, 10));
        header.setOpaque(false);
        header.add(backRow, BorderLayout.NORTH);
        header.add(card, BorderLayout.CENTER);

        return header;
    }

    private JPanel buildTicket(String code) {
        JLabel caption = AppTheme.label("JOIN CODE", 11, Font.BOLD, AppTheme.MUTED);
        caption.setHorizontalAlignment(SwingConstants.CENTER);

        String shown = code.length() == 8
                ? code.substring(0, 4) + " " + code.substring(4) : code;
        JLabel codeLabel = AppTheme.label(shown, 22, Font.BOLD, AppTheme.PURPLE);
        codeLabel.setHorizontalAlignment(SwingConstants.CENTER);

        JButton copy = AppTheme.secondaryButton("Copy code");
        copy.addActionListener(e -> {
            Toolkit.getDefaultToolkit().getSystemClipboard()
                    .setContents(new StringSelection(code), null);

            copy.setText("Copied!");
            Timer reset = new Timer(1500, ev -> copy.setText("Copy code"));
            reset.setRepeats(false);
            reset.start();
        });

        AppTheme.RoundedPanel ticket = new AppTheme.RoundedPanel(
                new GridLayout(0, 1, 0, 6), 14,
                new Color(0xF3F6FF), null, false);
        ticket.setBorder(new EmptyBorder(10, 18, 12, 18));
        ticket.add(caption);
        ticket.add(codeLabel);
        ticket.add(copy);

        return ticket;
    }

    private JPanel buildStudentsCard() {
        AppTheme.RoundedPanel card = new AppTheme.RoundedPanel(
                new BorderLayout(0, 12), 16, AppTheme.SURFACE, AppTheme.BORDER);
        card.setBorder(new EmptyBorder(16, 16, 12, 16));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(AppTheme.label("Students", 16, Font.BOLD, AppTheme.TEXT),
                BorderLayout.WEST);
        top.add(countLabel, BorderLayout.EAST);

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(AppTheme.BORDER));
        scroll.getViewport().setBackground(Color.WHITE);

        JPanel empty = new JPanel();
        empty.setOpaque(false);
        empty.setLayout(new BoxLayout(empty, BoxLayout.Y_AXIS));

        JLabel emptyTitle = AppTheme.label(
                "No students yet", 18, Font.BOLD, AppTheme.TEXT);
        JLabel emptyText = AppTheme.label(
                "Share the join code above and students will appear here.",
                13, Font.PLAIN, AppTheme.MUTED);
        emptyTitle.setAlignmentX(Component.CENTER_ALIGNMENT);
        emptyText.setAlignmentX(Component.CENTER_ALIGNMENT);

        empty.add(Box.createVerticalGlue());
        empty.add(emptyTitle);
        empty.add(Box.createVerticalStrut(6));
        empty.add(emptyText);
        empty.add(Box.createVerticalGlue());

        body.setOpaque(false);
        body.add(scroll, "table");
        body.add(empty, "empty");

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        footer.setOpaque(false);
        footer.add(removeButton);

        card.add(top, BorderLayout.NORTH);
        card.add(body, BorderLayout.CENTER);
        card.add(footer, BorderLayout.SOUTH);

        return card;
    }

    // ---------------------------------------------------------
    // Data and actions
    // ---------------------------------------------------------

    private void loadStudents() {
        Map<String, Object> payload = new HashMap<>();
        payload.put("classroomId", classroomId);

        session.request(this, MessageType.GET_CLASSROOM_MEMBERS, payload,
                response -> {

                    List<Map<String, Object>> loaded = new ArrayList<>();

                    if (response.get("members") instanceof List<?> raw) {
                        for (Object item : raw) {
                            if (item instanceof Map<?, ?> map) {
                                Map<String, Object> row = new HashMap<>();
                                map.forEach((k, v) -> row.put(String.valueOf(k), v));
                                loaded.add(row);
                            }
                        }
                    }

                    loaded.sort(Comparator.comparing(
                            (Map<String, Object> m) ->
                                    str(m.get("fullName")).toLowerCase()));

                    students.clear();
                    students.addAll(loaded);
                    model.setRowCount(0);

                    for (Map<String, Object> student : students) {
                        model.addRow(new Object[]{
                                student,
                                formatDate(str(student.get("joinedAt")))
                        });
                    }

                    countLabel.setText(students.size() == 1
                            ? "1 student" : students.size() + " students");
                    cards.show(body, students.isEmpty() ? "empty" : "table");
                    removeButton.setEnabled(false);
                });
    }

    private Map<String, Object> selectedStudent() {
        int row = table.getSelectedRow();
        return row < 0 || row >= students.size() ? null : students.get(row);
    }

    private void removeStudent() {
        Map<String, Object> student = selectedStudent();
        if (student == null) {
            return;
        }

        int choice = JOptionPane.showConfirmDialog(
                this,
                "Remove " + student.get("fullName")
                        + " from this classroom? They can rejoin with the code.",
                "Remove student",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.WARNING_MESSAGE);

        if (choice != JOptionPane.OK_OPTION) {
            return;
        }

        Map<String, Object> payload = new HashMap<>();
        payload.put("classroomId", classroomId);
        payload.put("studentId", student.get("studentId"));

        session.request(this, MessageType.REMOVE_CLASSROOM_MEMBER, payload,
                response -> loadStudents());
    }

    // ---------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------

    private static String str(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private static String formatDate(String iso) {
        try {
            return DATE.format(Instant.parse(iso));
        } catch (RuntimeException e) {
            return "";
        }
    }
}