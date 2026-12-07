package com.lanshare.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableCellRenderer;
import java.awt.*;
import java.util.Map;

public final class AppTables {

    private AppTables() { }

    public static void style(JTable table) {
        table.setRowHeight(62);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setGridColor(AppTheme.BORDER);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setSelectionBackground(AppTheme.SELECTION);
        table.setSelectionForeground(AppTheme.TEXT);
        table.setFillsViewportHeight(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setDefaultRenderer(new HeaderRenderer());
        table.getTableHeader().setPreferredSize(new Dimension(0, 42));
    }

    private static Color rowColor(boolean selected, int row) {
        return selected ? AppTheme.SELECTION
                : (row % 2 == 0 ? Color.WHITE : AppTheme.STRIPE);
    }

    private static String str(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    public static final class HeaderRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean isSelected,
                boolean hasFocus, int row, int column) {

            super.getTableCellRendererComponent(
                    table, value, false, false, row, column);

            setOpaque(true);
            setBackground(AppTheme.BACKGROUND);
            setForeground(AppTheme.MUTED);
            setFont(AppTheme.font(12, Font.BOLD));
            setHorizontalAlignment(SwingConstants.LEFT);
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, AppTheme.BORDER),
                    new EmptyBorder(0, 14, 0, 14)));

            return this;
        }
    }

    // Plain muted text with striped rows.
    public static final class TextRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean isSelected,
                boolean hasFocus, int row, int column) {

            super.getTableCellRendererComponent(
                    table, value, isSelected, false, row, column);

            setBorder(new EmptyBorder(0, 14, 0, 14));
            setFont(AppTheme.font(13, Font.PLAIN));
            setForeground(AppTheme.MUTED);
            setBackground(rowColor(isSelected, row));

            return this;
        }
    }

    // Avatar, full name and @username. The value is a Map holding
    // fullName, username and userId (or studentId).
    public static final class PersonRenderer implements TableCellRenderer {

        private final JPanel panel = new JPanel(new BorderLayout(12, 0));
        private final AppTheme.Avatar avatar =
                new AppTheme.Avatar("?", 38, AppTheme.PRIMARY, Color.WHITE);
        private final JLabel name =
                AppTheme.label(" ", 13, Font.BOLD, AppTheme.TEXT);
        private final JLabel handle =
                AppTheme.label(" ", 12, Font.PLAIN, AppTheme.MUTED);

        public PersonRenderer() {
            panel.setBorder(new EmptyBorder(0, 14, 0, 14));

            JPanel avatarHolder = new JPanel(new GridBagLayout());
            avatarHolder.setOpaque(false);
            avatarHolder.add(avatar);

            JPanel text = new JPanel();
            text.setOpaque(false);
            text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
            text.add(name);
            text.add(handle);

            JPanel textHolder = new JPanel(new GridBagLayout());
            textHolder.setOpaque(false);
            GridBagConstraints c = new GridBagConstraints();
            c.anchor = GridBagConstraints.WEST;
            c.weightx = 1;
            textHolder.add(text, c);

            panel.add(avatarHolder, BorderLayout.WEST);
            panel.add(textHolder, BorderLayout.CENTER);
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean isSelected,
                boolean hasFocus, int row, int column) {

            Map<?, ?> person = value instanceof Map<?, ?> map ? map : Map.of();

            String fullName = str(person.get("fullName"));
            String username = str(person.get("username"));

            String key = str(person.get("userId"));
            if (key.isEmpty()) {
                key = str(person.get("studentId"));
            }
            if (key.isEmpty()) {
                key = username;
            }

            avatar.setIdentity(AppTheme.initials(fullName),
                    AppTheme.avatarColor(key));
            name.setText(fullName);
            handle.setText("@" + username);

            panel.setBackground(rowColor(isSelected, row));

            return panel;
        }
    }
}