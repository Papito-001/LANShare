package com.lanshare.ui;

import com.lanshare.network.MessageType;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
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

public final class ClassroomsPanel extends JPanel {

    private static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)
                    .withZone(ZoneId.systemDefault());

    private final AppSession session;

    private final CardList list = new CardList();
    private final CardLayout cards = new CardLayout();
    private final JPanel body = new JPanel(cards);
    private final JLabel countLabel =
            AppTheme.label(" ", 13, Font.PLAIN, AppTheme.MUTED);

    // Switches between the classroom list and one classroom's detail page.
    private final CardLayout rootCards = new CardLayout();
    private final JPanel root = new JPanel(rootCards);
    private final JPanel main = new JPanel(new BorderLayout(0, 16));
    private final JPanel detailHolder = new JPanel(new BorderLayout());

    public ClassroomsPanel(AppSession session) {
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
                        "No classrooms yet",
                        "Click New classroom to create your first one. "
                                + "Students join with the code you share."),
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
    public void promptCreateClassroom() {
        createClassroom();
    }

    // ---------------------------------------------------------
    // Layout
    // ---------------------------------------------------------

    private JPanel buildToolbar() {
        JButton refresh = AppTheme.secondaryButton("Refresh");
        JButton create = AppTheme.primaryButton("New classroom");
        create.setIcon(Icons.of(Icons.Kind.PLUS, 16, Color.WHITE));
        create.setIconTextGap(8);

        refresh.addActionListener(e -> load());
        create.addActionListener(e -> createClassroom());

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

    private JPanel buildCard(Map<String, Object> classroom) {
        String name = str(classroom.get("name"));
        String description = str(classroom.get("description"));
        String code = str(classroom.get("joinCode"));
        boolean active = Boolean.TRUE.equals(classroom.get("active"));

        AppTheme.RoundedPanel card = new AppTheme.RoundedPanel(
                new BorderLayout(18, 0), 16, AppTheme.SURFACE, AppTheme.BORDER);
        card.setBorder(new EmptyBorder(16, 18, 16, 18));

        JPanel chipHolder = new JPanel(new GridBagLayout());
        chipHolder.setOpaque(false);
        chipHolder.add(new AppTheme.IconChip(
                Icons.of(Icons.Kind.BOOK, 24, AppTheme.PRIMARY),
                AppTheme.PRIMARY, 54));

        AppTheme.Pill status = new AppTheme.Pill();
        if (active) {
            status.setPill("Active", AppTheme.SUCCESS, AppTheme.SUCCESS_BG);
        } else {
            status.setPill("Inactive", AppTheme.DANGER, AppTheme.DANGER_BG);
        }

        JPanel nameRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        nameRow.setOpaque(false);
        nameRow.add(AppTheme.label(name, 17, Font.BOLD, AppTheme.TEXT));
        nameRow.add(status);
        nameRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        String shortDescription = description.isEmpty()
                ? "No description"
                : (description.length() > 90
                ? description.substring(0, 90) + "..." : description);

        JLabel descriptionLabel = AppTheme.label(
                shortDescription, 13, Font.PLAIN, AppTheme.MUTED);
        descriptionLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel created = AppTheme.label(
                "Created " + formatDate(str(classroom.get("createdAt"))),
                12, Font.PLAIN, AppTheme.MUTED);
        created.setAlignmentX(Component.LEFT_ALIGNMENT);

        JButton manage = AppTheme.secondaryButton("Manage classroom");
        manage.setAlignmentX(Component.LEFT_ALIGNMENT);
        manage.addActionListener(e -> openClassroom(classroom));

        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        text.add(nameRow);
        text.add(Box.createVerticalStrut(4));
        text.add(descriptionLabel);
        text.add(Box.createVerticalStrut(6));
        text.add(created);
        text.add(Box.createVerticalStrut(10));
        text.add(manage);

        JPanel textHolder = new JPanel(new GridBagLayout());
        textHolder.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.anchor = GridBagConstraints.WEST;
        c.weightx = 1;
        textHolder.add(text, c);

        JLabel codeCaption = AppTheme.label(
                "JOIN CODE", 11, Font.BOLD, AppTheme.MUTED);
        codeCaption.setHorizontalAlignment(SwingConstants.CENTER);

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
        ticket.add(codeCaption);
        ticket.add(codeLabel);
        ticket.add(copy);

        card.add(chipHolder, BorderLayout.WEST);
        card.add(textHolder, BorderLayout.CENTER);
        card.add(ticket, BorderLayout.EAST);

        return card;
    }

    // ---------------------------------------------------------
    // Navigation
    // ---------------------------------------------------------

    private void openClassroom(Map<String, Object> classroom) {
        detailHolder.removeAll();
        detailHolder.add(
                new ClassroomDetailPanel(session, classroom, this::showMain),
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

                    // Newest first (ISO timestamps sort correctly as text).
                    items.sort(Comparator
                            .comparing((Map<String, Object> m) ->
                                    str(m.get("createdAt")))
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

    private void createClassroom() {
        Map<String, Object> data = ClassroomDialog.show(this);

        if (data != null) {
            session.request(this, MessageType.CREATE_CLASSROOM, data,
                    response -> load());
        }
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