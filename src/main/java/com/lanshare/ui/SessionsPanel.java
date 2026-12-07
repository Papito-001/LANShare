package com.lanshare.ui;

import com.lanshare.network.MessageType;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;
import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class SessionsPanel extends JPanel {

    private static final DateTimeFormatter TIME =
            DateTimeFormatter.ofPattern("d MMM yyyy, h:mm a", Locale.ENGLISH)
                    .withZone(ZoneId.systemDefault());

    private final AppSession session;
    private final String classroomId;

    private final CardLayout statusCards = new CardLayout();
    private final JPanel statusHolder = new JPanel(statusCards);

    private final JLabel activeCodeLabel =
            AppTheme.label(" ", 26, Font.BOLD, AppTheme.PURPLE);
    private final JLabel activeSinceLabel =
            AppTheme.label(" ", 12, Font.PLAIN, AppTheme.MUTED);

    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"Code", "Status", "Started", "Ended"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };

    private final JTable table = new JTable(model);
    private String activeSessionId;

    public SessionsPanel(AppSession session, String classroomId) {
        super(new BorderLayout(0, 16));
        this.session = session;
        this.classroomId = classroomId;
        setOpaque(false);

        add(buildStatusCard(), BorderLayout.NORTH);
        add(buildHistoryCard(), BorderLayout.CENTER);

        AppTables.style(table);
        table.getColumnModel().getColumn(0)
                .setCellRenderer(new AppTables.TextRenderer());
        table.getColumnModel().getColumn(1)
                .setCellRenderer(new StatusPillRenderer());
        table.getColumnModel().getColumn(2)
                .setCellRenderer(new AppTables.TextRenderer());
        table.getColumnModel().getColumn(3)
                .setCellRenderer(new AppTables.TextRenderer());

        load();
    }

    // ---------------------------------------------------------
    // Layout
    // ---------------------------------------------------------

    private JPanel buildStatusCard() {
        statusHolder.setOpaque(false);
        statusHolder.add(buildIdleCard(), "idle");
        statusHolder.add(buildActiveCard(), "active");

        return statusHolder;
    }

    private JPanel buildIdleCard() {
        AppTheme.RoundedPanel card = new AppTheme.RoundedPanel(
                new BorderLayout(18, 0), 16, AppTheme.SURFACE, AppTheme.BORDER);
        card.setBorder(new EmptyBorder(18, 20, 18, 20));

        JPanel chipHolder = new JPanel(new GridBagLayout());
        chipHolder.setOpaque(false);
        chipHolder.add(new AppTheme.IconChip(
                Icons.of(Icons.Kind.CAP, 22, AppTheme.MUTED), AppTheme.MUTED, 50));

        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        text.add(AppTheme.label("No active session", 16, Font.BOLD, AppTheme.TEXT));
        text.add(Box.createVerticalStrut(2));
        text.add(AppTheme.label(
                "Start a session to generate a code your students can join with.",
                12, Font.PLAIN, AppTheme.MUTED));

        JPanel textHolder = new JPanel(new GridBagLayout());
        textHolder.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.anchor = GridBagConstraints.WEST;
        c.weightx = 1;
        textHolder.add(text, c);

        JButton start = AppTheme.primaryButton("Start session");
        start.addActionListener(e -> createAndStartSession());

        card.add(chipHolder, BorderLayout.WEST);
        card.add(textHolder, BorderLayout.CENTER);
        card.add(start, BorderLayout.EAST);

        return card;
    }

    private JPanel buildActiveCard() {
        AppTheme.RoundedPanel card = new AppTheme.RoundedPanel(
                new BorderLayout(18, 0), 16,
                new Color(0xF0FBF5), new Color(0xBEE8CC));
        card.setBorder(new EmptyBorder(18, 20, 18, 20));

        JPanel chipHolder = new JPanel(new GridBagLayout());
        chipHolder.setOpaque(false);
        chipHolder.add(new AppTheme.IconChip(
                Icons.of(Icons.Kind.CAP, 22, AppTheme.SUCCESS), AppTheme.SUCCESS, 50));

        AppTheme.Pill live = new AppTheme.Pill();
        live.setPill("Live", AppTheme.SUCCESS, AppTheme.SUCCESS_BG);

        JPanel titleRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        titleRow.setOpaque(false);
        titleRow.add(AppTheme.label("Session in progress", 16, Font.BOLD, AppTheme.TEXT));
        titleRow.add(live);
        titleRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        activeSinceLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        text.add(titleRow);
        text.add(Box.createVerticalStrut(2));
        text.add(activeSinceLabel);

        JPanel textHolder = new JPanel(new GridBagLayout());
        textHolder.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.anchor = GridBagConstraints.WEST;
        c.weightx = 1;
        textHolder.add(text, c);

        JLabel caption = AppTheme.label("SESSION CODE", 11, Font.BOLD, AppTheme.MUTED);
        caption.setHorizontalAlignment(SwingConstants.CENTER);
        caption.setAlignmentX(Component.CENTER_ALIGNMENT);

        activeCodeLabel.setHorizontalAlignment(SwingConstants.CENTER);
        activeCodeLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JButton copy = AppTheme.secondaryButton("Copy code");
        copy.setAlignmentX(Component.CENTER_ALIGNMENT);
        copy.addActionListener(e -> {
            Toolkit.getDefaultToolkit().getSystemClipboard()
                    .setContents(new StringSelection(activeCodeLabel.getText()), null);
            copy.setText("Copied!");
            Timer reset = new Timer(1500, ev -> copy.setText("Copy code"));
            reset.setRepeats(false);
            reset.start();
        });

        JPanel codeBox = new JPanel();
        codeBox.setOpaque(false);
        codeBox.setLayout(new BoxLayout(codeBox, BoxLayout.Y_AXIS));
        codeBox.add(caption);
        codeBox.add(activeCodeLabel);
        codeBox.add(Box.createVerticalStrut(4));
        codeBox.add(copy);

        JButton end = AppTheme.dangerButton("End session");
        end.setAlignmentX(Component.CENTER_ALIGNMENT);
        end.addActionListener(e -> endSession());

        JPanel right = new JPanel();
        right.setOpaque(false);
        right.setLayout(new BoxLayout(right, BoxLayout.Y_AXIS));
        right.add(codeBox);
        right.add(Box.createVerticalStrut(10));
        right.add(end);

        card.add(chipHolder, BorderLayout.WEST);
        card.add(textHolder, BorderLayout.CENTER);
        card.add(right, BorderLayout.EAST);

        return card;
    }

    private JPanel buildHistoryCard() {
        AppTheme.RoundedPanel card = new AppTheme.RoundedPanel(
                new BorderLayout(0, 12), 16, AppTheme.SURFACE, AppTheme.BORDER);
        card.setBorder(new EmptyBorder(16, 16, 12, 16));

        card.add(AppTheme.label("Session history", 16, Font.BOLD, AppTheme.TEXT),
                BorderLayout.NORTH);

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(AppTheme.BORDER));
        scroll.getViewport().setBackground(Color.WHITE);

        card.add(scroll, BorderLayout.CENTER);

        return card;
    }

    // ---------------------------------------------------------
    // Data and actions
    // ---------------------------------------------------------

    private void load() {
        Map<String, Object> payload = new HashMap<>();
        payload.put("classroomId", classroomId);

        session.request(this, MessageType.GET_SESSIONS, payload, response -> {

            List<Map<String, Object>> items = new ArrayList<>();

            if (response.get("sessions") instanceof List<?> raw) {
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
        model.setRowCount(0);

        Map<String, Object> active = null;

        for (Map<String, Object> item : items) {
            String status = str(item.get("status"));

            model.addRow(new Object[]{
                    str(item.get("sessionCode")),
                    status,
                    formatTime(str(item.get("startedAt"))),
                    formatTime(str(item.get("endedAt")))
            });

            if ("ACTIVE".equals(status)) {
                active = item;
            }
        }

        if (active != null) {
            activeSessionId = str(active.get("sessionId"));
            activeCodeLabel.setText(str(active.get("sessionCode")));
            activeSinceLabel.setText(
                    "Started " + formatTime(str(active.get("startedAt"))));
            statusCards.show(statusHolder, "active");
        } else {
            activeSessionId = null;
            statusCards.show(statusHolder, "idle");
        }
    }

    private void createAndStartSession() {
        Map<String, Object> payload = new HashMap<>();
        payload.put("classroomId", classroomId);

        session.request(this, MessageType.CREATE_SESSION, payload, response -> {
            if (response.get("session") instanceof Map<?, ?> created) {

                Map<String, Object> startPayload = new HashMap<>();
                startPayload.put("sessionId", String.valueOf(created.get("sessionId")));

                session.request(this, MessageType.START_SESSION, startPayload,
                        startResponse -> load());
            }
        });
    }

    private void endSession() {
        if (activeSessionId == null) {
            return;
        }

        int choice = JOptionPane.showConfirmDialog(
                this,
                "End the current session? Students will no longer be able "
                        + "to join with this code.",
                "End session",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.WARNING_MESSAGE);

        if (choice != JOptionPane.OK_OPTION) {
            return;
        }

        Map<String, Object> payload = new HashMap<>();
        payload.put("sessionId", activeSessionId);

        session.request(this, MessageType.END_SESSION, payload, response -> load());
    }

    // ---------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------

    private static String str(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private static String formatTime(String iso) {
        try {
            return TIME.format(Instant.parse(iso));
        } catch (RuntimeException e) {
            return "\u2014";
        }
    }

    private static final class StatusPillRenderer implements TableCellRenderer {

        private final JPanel panel = new JPanel(new GridBagLayout());
        private final AppTheme.Pill pill = new AppTheme.Pill();

        StatusPillRenderer() {
            GridBagConstraints c = new GridBagConstraints();
            c.anchor = GridBagConstraints.WEST;
            c.weightx = 1;
            c.insets = new Insets(0, 14, 0, 0);
            panel.add(pill, c);
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean isSelected,
                boolean hasFocus, int row, int column) {

            String text = String.valueOf(value);

            switch (text) {
                case "ACTIVE" -> pill.setPill("Active",
                        AppTheme.SUCCESS, AppTheme.SUCCESS_BG);
                case "SCHEDULED" -> pill.setPill("Scheduled",
                        AppTheme.MUTED, AppTheme.BORDER);
                default -> pill.setPill("Ended",
                        new Color(0x3F3F46), new Color(0xE4E4E7));
            }

            panel.setBackground(isSelected ? AppTheme.SELECTION
                    : (row % 2 == 0 ? Color.WHITE : AppTheme.STRIPE));

            return panel;
        }
    }
}