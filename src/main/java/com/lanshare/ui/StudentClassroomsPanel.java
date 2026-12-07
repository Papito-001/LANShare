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

public final class StudentClassroomsPanel extends JPanel {

    private static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)
                    .withZone(ZoneId.systemDefault());

    private final AppSession session;

    private final CardList list = new CardList();
    private final CardLayout cards = new CardLayout();
    private final JPanel body = new JPanel(cards);
    private final CardLayout rootCards = new CardLayout();
    private final JPanel root = new JPanel(rootCards);
    private final JPanel main = new JPanel(new BorderLayout(0, 16));
    private final JPanel detailHolder = new JPanel(new BorderLayout());
    private final JLabel countLabel =
            AppTheme.label(" ", 13, Font.PLAIN, AppTheme.MUTED);

    public StudentClassroomsPanel(AppSession session) {
        super(new BorderLayout());
        this.session = session;
        setOpaque(false);

        JScrollPane scroll = new JScrollPane(list);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(18);

        body.setOpaque(false);
        body.add(scroll, "list");
        body.add(AppTheme.emptyState(
                        "You haven't joined a classroom yet",
                        "Click Join classroom and enter the code your instructor shared with you."),
                "empty");

        main.setOpaque(false);
        main.add(buildToolbar(), BorderLayout.NORTH);
        main.add(body, BorderLayout.CENTER);

        detailHolder.setOpaque(false);

        root.setOpaque(false);
        root.add(main, "main");
        root.add(detailHolder, "detail");

        add(root, BorderLayout.CENTER);

        load();
    }

    // Lets the overview's quick action open the dialog directly.
    public void promptJoin() {
        joinClassroom();
    }

    // ---------------------------------------------------------
    // Layout
    // ---------------------------------------------------------

    private JPanel buildToolbar() {
        JButton refresh = AppTheme.secondaryButton("Refresh");
        JButton join = AppTheme.primaryButton("Join classroom");
        join.setIcon(Icons.of(Icons.Kind.PLUS, 16, Color.WHITE));
        join.setIconTextGap(8);

        refresh.addActionListener(e -> load());
        join.addActionListener(e -> joinClassroom());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttons.setOpaque(false);
        buttons.add(refresh);
        buttons.add(join);

        JPanel toolbar = new JPanel(new BorderLayout());
        toolbar.setOpaque(false);
        toolbar.add(countLabel, BorderLayout.WEST);
        toolbar.add(buttons, BorderLayout.EAST);

        return toolbar;
    }

    private JPanel buildCard(Map<String, Object> classroom) {
        String name = str(classroom.get("name"));
        String description = str(classroom.get("description"));
        String instructor = str(classroom.get("instructorName"));

        AppTheme.RoundedPanel card = new AppTheme.RoundedPanel(
                new BorderLayout(18, 0), 16, AppTheme.SURFACE, AppTheme.BORDER);
        card.setBorder(new EmptyBorder(16, 18, 16, 18));

        JPanel chipHolder = new JPanel(new GridBagLayout());
        chipHolder.setOpaque(false);
        chipHolder.add(new AppTheme.IconChip(
                Icons.of(Icons.Kind.CAP, 24, AppTheme.TEAL),
                AppTheme.TEAL, 54));

        JLabel nameLabel = AppTheme.label(name, 17, Font.BOLD, AppTheme.TEXT);
        nameLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        String shortDescription = description.isEmpty()
                ? "No description"
                : (description.length() > 100
                ? description.substring(0, 100) + "..." : description);

        JLabel descriptionLabel = AppTheme.label(
                shortDescription, 13, Font.PLAIN, AppTheme.MUTED);
        descriptionLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel teacherRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        teacherRow.setOpaque(false);
        teacherRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        teacherRow.add(new AppTheme.Avatar(
                AppTheme.initials(instructor), 26,
                AppTheme.avatarColor(instructor), Color.WHITE));
        teacherRow.add(AppTheme.label(
                "Taught by " + instructor + "  \u00B7  Joined "
                        + formatDate(str(classroom.get("joinedAt"))),
                12, Font.PLAIN, AppTheme.MUTED));

        JButton joinSessionButton = AppTheme.secondaryButton("Join live session");
        joinSessionButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        joinSessionButton.addActionListener(e -> joinSession(name));

        JButton openButton = AppTheme.secondaryButton("View coursework");
        openButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        openButton.addActionListener(e -> openClassroom(classroom));

        JPanel buttonRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        buttonRow.setOpaque(false);
        buttonRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        buttonRow.add(joinSessionButton);
        buttonRow.add(openButton);

        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        text.add(nameLabel);
        text.add(Box.createVerticalStrut(4));
        text.add(descriptionLabel);
        text.add(Box.createVerticalStrut(8));
        text.add(teacherRow);
        text.add(Box.createVerticalStrut(10));
        text.add(buttonRow);

        JPanel textHolder = new JPanel(new GridBagLayout());
        textHolder.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.anchor = GridBagConstraints.WEST;
        c.weightx = 1;
        textHolder.add(text, c);

        card.add(chipHolder, BorderLayout.WEST);
        card.add(textHolder, BorderLayout.CENTER);

        return card;
    }

    // ---------------------------------------------------------
    // Data and actions
    // ---------------------------------------------------------

    public void load() {
        session.request(this, MessageType.GET_CLASSROOMS, new HashMap<>(),
                response -> {

                    List<Map<String, Object>> items = new ArrayList<>();

                    if (response.get("classrooms") instanceof List<?> raw) {
                        for (Object item : raw) {
                            if (item instanceof Map<?, ?> map) {
                                Map<String, Object> row = new HashMap<>();
                                map.forEach((k, v) -> row.put(String.valueOf(k), v));
                                items.add(row);
                            }
                        }
                    }

                    items.sort(Comparator
                            .comparing((Map<String, Object> m) ->
                                    str(m.get("joinedAt")))
                            .reversed());

                    rebuild(items);
                });
    }

    private void rebuild(List<Map<String, Object>> items) {
        list.removeAll();

        for (Map<String, Object> classroom : items) {
            JPanel card = buildCard(classroom);
            card.setAlignmentX(Component.LEFT_ALIGNMENT);
            card.setMaximumSize(new Dimension(
                    Integer.MAX_VALUE, card.getPreferredSize().height));

            list.add(card);
            list.add(Box.createVerticalStrut(12));
        }

        list.revalidate();
        list.repaint();

        countLabel.setText(items.size() == 1
                ? "1 classroom" : items.size() + " classrooms");

        cards.show(body, items.isEmpty() ? "empty" : "list");
    }

    private void joinClassroom() {
        String code = JoinDialog.show(this);

        if (code != null) {
            Map<String, Object> payload = new HashMap<>();
            payload.put("joinCode", code);

            session.request(this, MessageType.JOIN_CLASSROOM, payload,
                    response -> load());
        }
    }

    private void openClassroom(Map<String, Object> classroom) {
        detailHolder.removeAll();
        detailHolder.add(
                new StudentClassroomDetailPanel(session, classroom, this::showMain),
                BorderLayout.CENTER);
        detailHolder.revalidate();
        detailHolder.repaint();

        rootCards.show(root, "detail");
    }

    private void showMain() {
        rootCards.show(root, "main");
        detailHolder.removeAll();
        load();
    }

    private void joinSession(String classroomName) {
        String code = SessionCodeDialog.show(this, classroomName);

        if (code == null) {
            return;
        }

        Map<String, Object> payload = new HashMap<>();
        payload.put("sessionCode", code);

        session.request(this, MessageType.JOIN_SESSION, payload, response ->
                JOptionPane.showMessageDialog(this,
                        "You've joined the live session.",
                        "Joined", JOptionPane.INFORMATION_MESSAGE));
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